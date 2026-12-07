package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Skills;

import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS15 woodcutting acceptance: real encrypted Chop/Identify clicks through a real session and real ticks against the
 * read-only 950.1 cache. Ordered so the first stages only use pre-existing APIs (they fail on master on the wiki texts):
 * level gate text + pop-up, swing text, full-backpack stop text + pop-up, achey one log, wooden knot / army axe XP,
 * special teak log, sealed clue soft cap, arrow tips, chimera/chima moss/Fenn ivy, jungle tree, Grove multiloc trees,
 * nest delivery lines, tier 3 Grove nests with the Imcando sequence, Identify pop-up and the branch line.
 */
public final class Native950WoodcuttingSkills15Acceptance {
    static int checks;
    static void check(boolean v, String label) { checks++; if (!v) throw new AssertionError(label); }

    /** Scripted SKILLS15 rolls by bound: clue (30M), tips (1000), special log (100), knot (6), chimera log (7), tip qty. */
    static int clue = 29_999_999, tips = 999, special = 99, knot = 5, chimera = 0, qty = 0;
    /** Explicit rolls consumed first (eternal-tree stage), then the per-bound defaults (leaves default: none). */
    static final java.util.ArrayDeque<Integer> QUEUE = new java.util.ArrayDeque<>();
    static final IntUnaryOperator SCRIPTED = b -> !QUEUE.isEmpty() ? Math.min(QUEUE.poll(), b - 1) : b == 30_000_000 ? clue : b == 1000 ? tips : b == 100 ? special : b == 6 ? knot : b == 7 ? chimera : b == 50 ? 1 : Math.min(qty, b - 1);

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            try (Native950QuestTestFixture f = new Native950QuestTestFixture("wc-skills15", new WorldTile(3217, 3258, 0))) { run(f); }
            return null;
        }).get(900, TimeUnit.SECONDS);
        System.out.println("PASS: " + checks + " SKILLS15 woodcutting checks (encrypted chops, wiki texts + pop-ups, tertiary drops, new trees, Grove multilocs, nests, Identify, Grove elder)");
        System.exit(0);
    }

    static boolean popup(Native950QuestTestFixture f, String body, boolean warning) {
        return Native950FarmingBinUiAcceptance.script(f, 1211, body, 5, -120, warning ? 1 : 0);
    }

    static void reset(Native950QuestTestFixture f, int level) {
        f.input.walking(); f.player.unlock(); f.player.getActionManager().forceStop(); f.player.getControlerManager().forceStop();
        f.clearInventory();
        for (int i = 0; i < f.player.getEquipment().getItems().getSize(); i++) f.player.getEquipment().getItems().set(i, null);
        f.level(Skills.WOODCUTTING, level); f.level(Skills.FIREMAKING, 1);
        f.player.setNextWorldTile(new WorldTile(3217, 3258, 0)); f.run(2);
        Native950ConstructionFort.state(f.player).built.remove("grove");
        f.frames.clear();
    }

    /** A free spot near the start tile for a test copy of a placed loc (removed again by {@link #clean}). */
    static WorldObject spawn(Native950QuestTestFixture f, int id) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        int[][] spots = {{3, 0}, {0, 3}, {-4, 0}, {0, -4}, {3, 3}, {-4, -4}, {5, 0}, {0, 5}, {-5, 3}, {3, -5}};
        for (int[] s : spots) {
            int x = 3217 + s[0], y = 3258 + s[1];
            boolean free = true;
            for (int dx = 0; dx < d.sizeX; dx++) for (int dy = 0; dy < d.sizeY; dy++)
                free &= World.isFloorFree(0, x + dx, y + dy, 1) && World.getObjectWithType(new WorldTile(x + dx, y + dy, 0), 10) == null;
            if (!free) continue;
            WorldObject o = new WorldObject(id, 10, 0, x, y, 0);
            World.spawnObject(o); f.run(1);
            if (Native950Woodcutting.row(f.player, o) != null) return o;
            World.removeObject(o); f.run(1);
        }
        throw new AssertionError("No free spot for test loc " + id);
    }

    static void clean(Native950QuestTestFixture f, WorldObject o) {
        f.input.walking(); f.player.getActionManager().forceStop();
        WorldObject now = World.getObjectWithType(o, 10);
        if (now != null) World.removeObject(now);
        f.run(1);
    }

    static int option(Native950QuestTestFixture f, WorldObject o) {
        for (int i = 1; i <= 5; i++) if (Native950Woodcutting.accepts(f.player, o, i)) {
            String[] opts = ObjectDefinitions.getObjectDefinitions(Native950Woodcutting.row(f.player, o).objectId).options;
            if (opts != null && opts[i - 1] != null && !"Identify".equalsIgnoreCase(opts[i - 1])) return i;
        }
        throw new AssertionError("No chop option on " + o.getId());
    }

    /** Clicks Chop and runs ticks until the first Woodcutting XP arrives; returns that XP. */
    static double chop(Native950QuestTestFixture f, WorldObject o) {
        f.approach(o); f.run(1);
        double before = f.xp(Skills.WOODCUTTING);
        f.objectClick(o, option(f, o), o.getId());
        for (int i = 0; i < 600 && f.xp(Skills.WOODCUTTING) == before; i++) f.run(1);
        check(f.xp(Skills.WOODCUTTING) > before, "Encrypted chop on " + o.getId() + " yields XP");
        return f.xp(Skills.WOODCUTTING) - before;
    }

    static boolean eq(double a, double b) { return Math.abs(a - b) < 0.0001; }

    static void run(Native950QuestTestFixture f) {
        stage1Texts(f); // pre-existing APIs only: the negative control on master fails here on the wiki texts
        IntUnaryOperator old = Native950WoodcuttingSkills15.random;
        try {
            Native950WoodcuttingSkills15.random = SCRIPTED;
            stage2Drops(f);
            stage3NewTrees(f);
            stage4Grove(f);
            stage5Nests(f);
            stage6Eternal(f);
            stage7Intuition(f);
            stage8Blisterwood(f);
            stage9Bloodwood(f);
            stage10Idols(f);
            stage11GroveElder(f);
        } finally { Native950WoodcuttingSkills15.random = old; QUEUE.clear(); }
    }

    // ------------------------------------------------------------------ 1. wiki texts and pop-ups (pre-existing APIs)

    static void stage1Texts(Native950QuestTestFixture f) {
        Native950Woodcutting.verifyCacheBindings();
        check(true, "950.1 woodcutting pins, tables and new rows verify");
        // Level gate: Transcript:Eternal magic tree "You need Woodcutting level 100." + warning pop-up.
        reset(f, 5); f.give(1351, 1);
        WorldObject oak = spawn(f, 136358);
        f.approach(oak); f.run(1); f.frames.clear();
        f.objectClick(oak, option(f, oak), oak.getId()); f.run(3);
        check(f.said("You need Woodcutting level 10."), "Level gate chat line is the transcript's");
        check(popup(f, "You need Woodcutting level 10.", true), "Level gate warning pop-up (script 1211, red)");
        check(!f.said("You need a woodcutting level of"), "Old level text gone");
        clean(f, oak);
        // Swing line: Transcript:Teak "You swing your hatchet at the tree."
        reset(f, 99); f.give(1351, 1);
        WorldObject tree = spawn(f, 38760);
        f.frames.clear(); chop(f, tree);
        check(f.said("You swing your hatchet at the tree.") && !f.said("at the tree..."), "Swing line has no ellipsis");
        clean(f, tree);
        // Full backpack: the player stops chopping, chat line + warning pop-up.
        WorldObject oak2 = null;
        for (int attempt = 0; attempt < 8; attempt++) { // a felling roll on the filling log ends the action without the line
            reset(f, 99); f.give(1351, 1);
            for (int i = 1; i < 27; i++) f.player.getInventory().items.set(i, new Item(1511, 1));
            oak2 = spawn(f, 136358);
            f.frames.clear(); chop(f, oak2);
            for (int i = 0; i < 6; i++) f.run(1);
            if (Native950Woodcutting.current(oak2)) break;
            clean(f, oak2);
        }
        check(f.player.getInventory().items.getFreeSlots() == 0 && !f.player.getActionManager().hasSkillWorking(), "Full backpack stops the action");
        check(f.said("Your backpack is too full to hold anything more."), "Full backpack chat line");
        check(popup(f, "Your backpack is too full to hold anything more.", true), "Full backpack warning pop-up");
        check(!f.said("Inventory full. To make more room"), "Old full-backpack text gone");
        clean(f, oak2);
        // Achey: "Achey trees only provide one log per tree".
        reset(f, 99); f.give(1351, 1);
        WorldObject achey = spawn(f, 69554);
        chop(f, achey); f.run(2);
        check(f.amount(2862) == 1 && !Native950Woodcutting.current(achey), "Achey tree falls after its single log");
        clean(f, achey);
    }

    // ------------------------------------------------------------------ 2. tertiary drops

    static void stage2Drops(Native950QuestTestFixture f) {
        // Blessed hatchet chops like bronze (Woodcutting Mechanics); Hawthorn's hatchet 1300 / 1320 at 106.
        check(Native950WoodcuttingTables.hatchet(10491).power(99) == 100 && Native950WoodcuttingTables.hatchet(10491).power == 420, "Blessed hatchet effective power 100, cache param 420 kept");
        check(Native950WoodcuttingTables.hatchet(63871).power(105) == 1300 && Native950WoodcuttingTables.hatchet(63871).power(106) == 1320, "Hawthorn's hatchet tier 103 + proficiency");
        reset(f, 99); f.give(10491, 1);
        // A new character's bronze hatchet sits on the tool belt; the carried blessed hatchet is used, at bronze power (420 on master).
        Native950WoodcuttingTables.Hatchet best = Native950Woodcutting.bestHatchet(f.player);
        check(best != null && best.itemId == 10491 && best.power(99) == 100, "Blessed hatchet chops at bronze power: " + (best == null ? "none" : best.itemId + "/" + best.power(99)));
        // Wooden knot (1/6, 25 XP) + dwarven army axe +3 per normal log: 25 + 3 + 25 = 53 ("for 53 experience total").
        reset(f, 99); f.give(Native950WoodcuttingSkills15.DWARVEN_ARMY_AXE, 1); knot = 0;
        WorldObject tree = spawn(f, 38760);
        check(eq(chop(f, tree), 53.0) && f.amount(21343) == 1 && f.amount(1511) >= 1, "Wooden knot + army axe XP = 53");
        knot = 5; clean(f, tree);
        // Special teak log 2/100 replaces the log.
        reset(f, 99); f.give(1351, 1); special = 0;
        WorldObject teak = spawn(f, 9036);
        f.frames.clear();
        check(eq(chop(f, teak), 85.0) && f.amount(15289) == 1 && f.amount(6333) == 0, "Special teak log instead of the log, 85 XP");
        check(f.said("You cut down a special teak log with an interesting grain pattern.") && !f.said("You get some teak logs."), "Special log transcript line");
        special = 99; clean(f, teak);
        // Sealed clue rows and the soft cap of 25.
        Native950WoodcuttingTables.Family yew = Native950WoodcuttingTables.family("yew");
        check(Native950WoodcuttingSkills15.clueRoll(yew, 1999) == 42006 && Native950WoodcuttingSkills15.clueRoll(yew, 2000) == 42007
                && Native950WoodcuttingSkills15.clueRoll(yew, 9979) == 42009 && Native950WoodcuttingSkills15.clueRoll(yew, 9980) == 42010
                && Native950WoodcuttingSkills15.clueRoll(yew, 10000) == -1, "Yew clue rows 20/30/30 per 300k + 1980/20 per 30M");
        check(Native950WoodcuttingSkills15.clueRoll(Native950WoodcuttingTables.family("hollow"), 0) == -1, "Hollow tree has no clue table");
        reset(f, 99); f.give(1351, 1); clue = 0;
        WorldObject t2 = spawn(f, 38760);
        chop(f, t2);
        check(f.amount(42006) == 1, "Normal tree easy clue (7000/30M row) awarded");
        f.player.getInventory().items.set(f.slot(42006), new Item(42006, 25));
        if (!Native950Woodcutting.current(t2)) { clean(f, t2); t2 = spawn(f, 38760); } // the first chop may have felled it (96/256)
        chop(f, t2);
        check(f.amount(42006) == 25, "Soft cap of 25 sealed easy clues");
        clue = 29_999_999; clean(f, t2);
        // Splintering arrow tips with Sana's fyrtorch, quantity per log (oak 1-3).
        reset(f, 99); f.give(1351, 1); tips = 0; qty = 2;
        f.player.getEquipment().getItems().set(5, new Item(Native950WoodcuttingSkills15.SANAS_FYRTORCH));
        WorldObject oak = spawn(f, 136358);
        chop(f, oak);
        check(f.amount(52284) == 3, "Oak arrow tips 7/1000, quantity 1-3 (scripted 3)");
        tips = 999; qty = 0; clean(f, oak);
    }

    // ------------------------------------------------------------------ 3. new trees

    static void stage3NewTrees(Native950QuestTestFixture f) {
        // Chimera tree: 72 / 195 XP, seven log types.
        reset(f, 99); f.give(1351, 1); chimera = 6;
        WorldObject ch = spawn(f, 140891);
        f.frames.clear();
        check(eq(chop(f, ch), 195.0) && f.amount(29556) == 1, "Chimera tree 195 XP and the scripted elder log");
        check(f.said("You get some elder logs."), "Chimera receipt names the log");
        chimera = 0; clean(f, ch);
        // Chima moss: 62 / 86 XP, item 63892, not a wood box item.
        reset(f, 61); f.give(1351, 1);
        WorldObject moss = spawn(f, 140888);
        check(!Native950Woodcutting.start(f.player, moss), "Chima moss needs 62");
        f.level(Skills.WOODCUTTING, 62);
        check(eq(chop(f, moss), 86.0) && f.amount(63892) == 1, "Chima moss 86 XP + chima moss");
        check(!Native950WoodcuttingItems.storable(Native950WoodcuttingTables.box(54913), 63892), "Chima moss stays out of wood boxes");
        clean(f, moss);
        // Fenn ivy: 103 / 410 XP, no item.
        reset(f, 103); f.give(1351, 1);
        WorldObject ivy = spawn(f, 141152);
        check(eq(chop(f, ivy), 410.0) && f.player.getInventory().items.getFreeSlots() == 27, "Fenn ivy 410 XP, no item");
        clean(f, ivy);
        // Jungle tree: "A dwarven army axe cannot be used to cut down these trees."
        reset(f, 99); f.give(Native950WoodcuttingSkills15.DWARVEN_ARMY_AXE, 1);
        WorldObject jungle = spawn(f, 2889);
        check(!Native950Woodcutting.start(f.player, jungle), "Jungle tree refuses the army axe");
        f.clearInventory(); f.give(1351, 1);
        check(eq(chop(f, jungle), 25.0) && f.amount(1511) == 1, "Jungle tree gives normal logs and 25 XP");
        clean(f, jungle);
        // Branching crystal (Tarddiad): 80 / 160 XP, 1-2 crystal fragments (scripted 2).
        reset(f, 80); f.give(1351, 1); qty = 1;
        WorldObject crystal = spawn(f, 98535);
        check(eq(chop(f, crystal), 160.0) && f.amount(35442) == 2, "Branching crystal 160 XP and two crystal fragments");
        qty = 0; clean(f, crystal);
        // Havenhythe oak 136365 (1x1), absent from the fourth-pass table.
        reset(f, 99); f.give(1351, 1);
        WorldObject hav = spawn(f, 136365);
        check(eq(chop(f, hav), 37.5) && f.amount(1521) == 1, "Havenhythe oak 136365 chops for oak logs");
        clean(f, hav);
    }

    // ------------------------------------------------------------------ 4. Woodcutters' Grove multilocs

    static void stage4Grove(Native950QuestTestFixture f) {
        WorldObject parent = null;
        for (int rx = 52; rx <= 53 && parent == null; rx++) for (int ry = 55; ry <= 56 && parent == null; ry++)
            for (WorldObject o : World.getRegion((rx << 8) | ry, true).getAllObjects())
                if (o != null && o.getId() == 125502 && Native950Woodcutting.current(o)) { parent = o; break; }
        check(parent != null, "Mapped Grove multiloc 125502 found");
        reset(f, 99); f.give(1351, 1);
        f.player.setNextWorldTile(new WorldTile(parent.getX() + 1, parent.getY() + 1, 0)); f.run(2);
        f.player.getVarsManager().setVarBit(52991, 0);
        check(Native950Woodcutting.row(f.player, parent) == null, "Unbuilt Grove (varbit 52991 = 0) shows a dead tree: not choppable");
        f.player.getVarsManager().setVarBit(52991, 1);
        Native950WoodcuttingTables.Tree child = Native950Woodcutting.row(f.player, parent);
        check(child != null && child.objectId == 119457 && "tree".equals(child.familyName), "Grove tier 1 resolves the child tree 119457");
        check(eq(chop(f, parent), 25.0) && f.amount(1511) == 1, "Grove tree chops through its multiloc parent");
        f.input.walking(); f.player.getActionManager().forceStop(); f.run(1);
        f.player.getVarsManager().setVarBit(52991, 0);
    }

    // ------------------------------------------------------------------ 5. nests

    static void stage5Nests(Native950QuestTestFixture f) {
        reset(f, 99);
        f.frames.clear();
        Native950WoodcuttingItems.drop(f.player, 5073); f.run(1);
        FloorItem floor = null;
        for (FloorItem it : World.getRegion(f.player.getRegionId()).getGroundItemsSafe()) if (it.getId() == 5073 && it.getTile().matches(f.player)) floor = it;
        check(floor != null && f.said("You find a bird's nest.") && !f.said("place it in"), "No Grove: nest at the feet, plain green line: floor=" + floor + " msgs=" + f.messages() + " grove=" + Native950ConstructionFort.state(f.player).tier("grove"));
        if (floor != null) World.removeGroundItem(floor);
        Native950ConstructionFort.state(f.player).built.put("grove", 1); f.frames.clear();
        Native950WoodcuttingItems.drop(f.player, 5073); f.run(1);
        check(f.amount(5073) == 1 && f.said("You find a bird's nest. You pick it up and place it in your backpack."), "Grove tier 1: backpack line");
        f.clearInventory(); Native950WoodcuttingItems.restore(f.player, new int[0]);
        Native950ConstructionFort.state(f.player).built.put("grove", 2); f.give(54895, 1); f.frames.clear();
        Native950WoodcuttingItems.drop(f.player, 5073); f.run(1);
        check(Native950WoodcuttingItems.stored(f.player, 54895, 5073) == 1 && f.said("You find a bird's nest. You pick it up and place it in your wood box."), "Grove tier 2 + wood box: box line");
        Native950WoodcuttingItems.restore(f.player, new int[0]);
        // Tier 3: improved table, Imcando fragment nests in sequence, then the other tier 3 nests.
        Native950ConstructionFort.state(f.player).built.put("grove", 3);
        Native950FeatureState.put(f.player, Native950WoodcuttingSkills15.IMCANDO_TAG, null);
        int band = 2818 + 1866 + 2286 + 71 + 74 + 62 + 67;
        int[] expect = {54878, 54880, 54882, 54884};
        for (int n = 0; n < 4; n++) check(Native950WoodcuttingSkills15.groveNest(f.player, band) == expect[n], "Imcando nest " + n + " in sequence");
        int after = Native950WoodcuttingSkills15.groveNest(f.player, band);
        check(after > 0 && after != 54878 && after != 54880 && after != 54882 && after != 54884, "After all four fragments the roll gives another tier 3 nest");
        byte[] saved = Native950FeatureState.stored(f.player).get(Native950WoodcuttingSkills15.IMCANDO_TAG);
        check(saved != null && saved.length == 2 && saved[0] == 1 && saved[1] == 4, "Imcando sequence persisted in tag 345");
        check(Native950WoodcuttingSkills15.groveNest(f.player, 0) == 54872 && Native950WoodcuttingSkills15.groveNest(f.player, 2818) == 54874
                && Native950WoodcuttingSkills15.groveNest(f.player, 2818 + 1866) == 54876, "Tier 3 split seeds+/ring+/wood spirits");
        Native950ConstructionFort.state(f.player).built.put("grove", 2);
        check(Native950WoodcuttingSkills15.groveNest(f.player, band) == -1, "Below tier 3 the original table applies");
        // Contents.
        check(Native950WoodcuttingItems.contents(54872, 0)[0].getId() == 5312 && Native950WoodcuttingItems.contents(54872, 1736)[0].getId() == 48770, "Nest+ seeds table incl. money tree seed");
        check(Native950WoodcuttingItems.contents(54874, 0)[0].getId() == 1635 && Native950WoodcuttingItems.contents(54874, 7057)[0].getId() == 6575, "Nest+ ring table gold..onyx");
        Item[] spirits = Native950WoodcuttingItems.contents(54876, 0);
        check(spirits[0].getId() == 54915 && spirits[0].getAmount() == 5 && spirits[1].getId() == 5075, "Wood spirit nest: 5 wood spirits + empty nest");
        check(Native950WoodcuttingItems.contents(11966, 3)[0].getId() == 11964 && Native950WoodcuttingItems.contents(54884, 3)[0].getId() == 54889, "Raven egg and Imcando head nests");
        f.frames.clear(); Native950WoodcuttingSkills15.searched(f.player, Native950WoodcuttingItems.contents(54872, 1736)); f.run(1);
        check(f.said("You've discovered a money tree seed!"), "Money tree seed line");
        // Every new nest/fragment/seed/ring id is the named 950 item.
        for (String kind : new String[]{"grove3", "imcando", "seeds+", "ring+", "spirits"})
            for (Native950WoodcuttingSkills15.NestRow r : Native950WoodcuttingSkills15.nests(kind))
                if (r.itemId > 0) check(r.name.equals(ItemDefinitions.getItemDefinitions(r.itemId).getName()), "950 item " + r.itemId + " is " + r.name);
        // Encrypted Search on a nest+ (seeds): empty nest + one seed.
        f.clearInventory(); f.run(2); f.give(54872, 1); f.run(3); f.frames.clear(); f.itemOption(f.slot(54872), 1); f.run(2);
        check(f.amount(54872) == 0 && f.amount(5075) == 1, "Encrypted Search of a Bird's nest+ (seeds): msgs=" + f.messages() + " inv=" + java.util.Arrays.toString(f.player.getInventory().items.getItems()));
    }

    // ------------------------------------------------------------------ 6. eternal magic Identify, branch line

    static void stage6Eternal(Native950QuestTestFixture f) {
        reset(f, 110);
        WorldObject t = Native950WoodcuttingMasterworkAcceptance.tree();
        f.approach(t); f.run(1); f.frames.clear();
        f.objectClick(t, 5, t.getId()); f.run(2);
        check(popup(f, "<col=5fc707>Eternal magic tree</col><br>Level requirement : <col=5fc707>100</col><br>Max fell time : <col=5fc707>05:00</col><br>Time to felling : <col=5fc707>05:00</col>", false),
                "Identify is the transcript's pop-up");
        check(!f.said("Eternal magic tree - Level requirement"), "Identify no longer a chat line");
        f.frames.clear();
        boolean branch = Native950WoodcuttingMasterwork.branch(f.player, t, n -> 0); f.run(1);
        check(branch && f.said("You find an eternal magic tree branch."), "Branch line from the transcript");
    }

    // ------------------------------------------------------------------ 7. Perfect Cut, Lumberjack's Intuition, sharpening stone, enchanted nests

    static int leafFrames(Native950QuestTestFixture f) {
        int n = 0;
        for (Native950QuestTestFixture.Frame x : f.frames)
            if (x.kind == com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.MAP_ANIM && x.body.length >= 3
                    && ((x.body[1] & 255) << 8 | (x.body[2] & 255)) == Native950WoodcuttingSkills15Eternal.LEAVES_GFX) n++;
        return n;
    }

    static void stop(Native950QuestTestFixture f) { f.input.walking(); f.player.getActionManager().forceStop(); f.run(1); }

    static void stage7Intuition(Native950QuestTestFixture f) {
        WorldObject t = Native950WoodcuttingMasterworkAcceptance.tree();
        // Perfect Cut: forced log, base XP +5% at 100-108 (635 -> 666.75).
        reset(f, 100); f.give(1351, 1); QUEUE.clear(); QUEUE.add(1); QUEUE.add(0);
        check(eq(chop(f, t), 666.75), "Perfect Cut at 100: 635 x 1.05");
        stop(f);
        // Leaves on another side, up to three tiles, one MAP_ANIM 8439 each to this player.
        reset(f, 100); f.give(1351, 1); QUEUE.clear(); QUEUE.add(0); QUEUE.add(0); QUEUE.add(99);
        f.approach(t); f.run(1); f.frames.clear();
        f.objectClick(t, option(f, t), t.getId());
        for (int i = 0; i < 12 && Native950WoodcuttingSkills15Eternal.leafTiles(f.player).isEmpty(); i++) f.run(1);
        java.util.List<WorldTile> leaves = Native950WoodcuttingSkills15Eternal.leafTiles(f.player);
        check(!leaves.isEmpty() && leaves.size() <= 3, "Falling leaves on up to three tiles of one side");
        boolean underMe = false;
        for (WorldTile w : leaves) underMe |= w.matches(f.player);
        check(!underMe, "Leaves fall on a side the player is not using");
        check(leafFrames(f) == leaves.size(), "One MAP_ANIM 8439 per leaf tile (INFERRED falling leaves): " + leafFrames(f) + "/" + leaves.size());
        // Under the leaves within nine seconds: buff, the guaranteed nest line, and the first swing is a Perfect Cut (635 x 1.10).
        stop(f);
        f.player.setNextWorldTile(leaves.get(0)); f.run(2); f.frames.clear();
        QUEUE.clear(); QUEUE.add(0); QUEUE.add(0); QUEUE.add(99); QUEUE.add(99);
        double before = f.xp(Skills.WOODCUTTING);
        f.objectClick(t, option(f, t), t.getId());
        for (int i = 0; i < 40 && f.xp(Skills.WOODCUTTING) == before; i++) f.run(1);
        check(Native950WoodcuttingSkills15Eternal.intuition(f.player), "Lumberjack's Intuition active after chopping from a leaf tile");
        check(f.said("Your quick reflexes guarantee you a bird's nest!"), "Quick-reflexes nest line");
        check(eq(f.xp(Skills.WOODCUTTING) - before, 698.5), "First swing under the buff: Perfect Cut + Intuition 5%: " + (f.xp(Skills.WOODCUTTING) - before));
        // Chopping any other tree ends the buff.
        stop(f);
        f.player.setNextWorldTile(new WorldTile(3217, 3258, 0)); f.run(2);
        WorldObject other = spawn(f, 38760);
        chop(f, other);
        check(!Native950WoodcuttingSkills15Eternal.intuition(f.player), "Chopping another tree ends Lumberjack's Intuition");
        clean(f, other);
        // Sharpening stone: Transcript:Sharpening stone; +5% Perfect Cut (a roll of 9 only succeeds with the stone).
        reset(f, 100); Native950FeatureState.put(f.player, Native950WoodcuttingSkills15Eternal.SHARPEN_TAG, null);
        f.give(Native950WoodcuttingSkills15Eternal.SHARPENING_STONE, 1); f.run(3); f.frames.clear();
        f.itemOption(f.slot(Native950WoodcuttingSkills15Eternal.SHARPENING_STONE), 1); f.run(2);
        check(f.amount(Native950WoodcuttingSkills15Eternal.SHARPENING_STONE) == 0 && Native950WoodcuttingSkills15Eternal.sharpened(f.player)
                && f.said("You run the sharpening stone over your hatchet's edge, increasing your perfect cut chance by 5%."), "Sharpen axe: stone used, buff, transcript line");
        check(Native950FeatureState.stored(f.player).get(Native950WoodcuttingSkills15Eternal.SHARPEN_TAG) != null, "Sharpening stone timer saved in tag 346");
        f.give(1351, 1); QUEUE.clear(); QUEUE.add(1); QUEUE.add(9);
        check(eq(chop(f, t), 666.75), "Sharpened Perfect Cut (base 5% + 5%)");
        stop(f);
        Native950FeatureState.put(f.player, Native950WoodcuttingSkills15Eternal.SHARPEN_TAG, null);
        // Enchanted bird's nest: line and contents.
        reset(f, 100); f.frames.clear();
        Native950WoodcuttingSkills15Eternal.dropEnchanted(f.player); f.run(1);
        check(f.said("You find an enchanted bird's nest!"), "Enchanted nest line");
        Item[] c = Native950WoodcuttingSkills15Eternal.enchantedContents(0, 0);
        check(c[0].getId() == 58255 && c[0].getAmount() == 13 && c[1].getId() == 5075, "Enchanted nest: 13-17 eternal magic wood spirits");
        check(Native950WoodcuttingTables.isNest(58241) && Native950WoodcuttingItems.contents(58241, 0) != null, "Enchanted nest searchable and storable as a nest");
        for (Native950WoodcuttingSkills15Eternal.Row r : Native950WoodcuttingSkills15Eternal.ENCHANTED)
            check(r.name.equals(ItemDefinitions.getItemDefinitions(r.itemId).getName()), "950 item " + r.itemId + " is " + r.name);
    }

    // ------------------------------------------------------------------ 8. Blisterwood Tree (multiloc 61321, varbit 11039)

    static void stage8Blisterwood(Native950QuestTestFixture f) {
        WorldObject parent = null;
        for (WorldObject o : World.getRegion((56 << 8) | 52, true).getAllObjects())
            if (o != null && o.getId() == 61321) { parent = o; break; }
        check(parent != null, "Mapped Blisterwood multiloc 61321 found");
        reset(f, 76);
        f.player.setNextWorldTile(new WorldTile(parent.getX() - 1, parent.getY(), 0)); f.run(2);
        f.player.getVarsManager().setVarBit(Native950WoodcuttingSkills15.BLISTERWOOD_VARBIT, 0);
        check(Native950Woodcutting.row(f.player, parent) == null, "Unhealthy Blisterwood (varbit 0) is not choppable");
        new Native950BSysWoodcutting().onLogin(f.player);
        check(f.player.getVarsManager().getBitValue(Native950WoodcuttingSkills15.BLISTERWOOD_VARBIT) == 1, "Login publishes the healthy tree (quest not native: ungated)");
        Native950WoodcuttingTables.Tree row = Native950Woodcutting.row(f.player, parent);
        check(row != null && row.objectId == 61325 && "blisterwood".equals(row.familyName), "Healthy form 61325 resolves");
        f.give(1351, 1);
        check(eq(chop(f, parent), 265.0) && f.amount(21600) >= 1, "Blisterwood log, 265 XP");
        stop(f);
        check(Native950WoodcuttingSkills15.repairInsteadOfStump(f.player, row.family(), 35), "Felling repairs per player");
        check(f.player.getVarsManager().getBitValue(Native950WoodcuttingSkills15.BLISTERWOOD_VARBIT) == 2 && Native950Woodcutting.row(f.player, parent) == null, "Repairing form 61324 is not choppable");
        for (int i = 0; i < 35; i++) new Native950BSysWoodcutting().playerTick(f.player);
        check(f.player.getVarsManager().getBitValue(Native950WoodcuttingSkills15.BLISTERWOOD_VARBIT) == 1, "Repaired after the 21 s respawn");
        check(Native950WoodcuttingSkills15.clueRoll(row.family(), 0) == -1 && !row.family().nests, "No clue table, no bird's nests");
    }

    // ------------------------------------------------------------------ 9. bloodwood trees (per-player multilocs, six-hour regrowth)

    static WorldObject mapped(int id, int x, int y) {
        for (WorldObject o : World.getRegion(((x >> 6) << 8) | (y >> 6), true).getAllObjects())
            if (o != null && o.getId() == id && o.getX() == x && o.getY() == y) return o;
        throw new AssertionError("Mapped loc " + id + " at " + x + "," + y + " missing");
    }

    static void stage9Bloodwood(Native950QuestTestFixture f) {
        java.util.function.LongSupplier oldClock = Native950WoodcuttingSkills15Bloodwood.wallClock;
        long[] now = {1_000_000L};
        Native950WoodcuttingSkills15Bloodwood.wallClock = () -> now[0];
        try {
            WorldObject chaos = mapped(70003, 3226, 3612), darkmeyer = mapped(70006, 3623, 3357), raw = mapped(4135, 3059, 3517);
            reset(f, 85); Native950FeatureState.put(f.player, Native950WoodcuttingSkills15Bloodwood.TAG, null);
            check(Native950Woodcutting.row(f.player, raw) == null, "A raw bloodwood placement is not a per-player tree");
            f.player.getVarsManager().setVarBit(1706, 0);
            check(Native950Woodcutting.row(f.player, darkmeyer) == null, "Darkmeyer bloodwood shows debris until unlocked");
            new Native950BSysWoodcutting().onLogin(f.player);
            check(f.player.getVarsManager().getBitValue(1703) == 1 && f.player.getVarsManager().getBitValue(1706) == 1, "Login publishes the open trees (non-native quests ungated)");
            Native950WoodcuttingTables.Tree row = Native950Woodcutting.row(f.player, chaos);
            check(row != null && row.objectId == 4135 && row.family().fell256 == 64, "Chaos Temple tree resolves, fell 64/256");
            f.player.setNextWorldTile(new WorldTile(chaos.getX() - 1, chaos.getY(), 0)); f.run(2);
            f.give(1351, 1);
            check(eq(chop(f, chaos), 320.0) && f.amount(Native950WoodcuttingSkills15Bloodwood.LOGS) >= 1, "Bloodwood log, 320 XP");
            stop(f);
            check(Native950WoodcuttingSkills15Bloodwood.fell(f.player, chaos) && f.player.getVarsManager().getBitValue(1703) == 2
                    && Native950Woodcutting.row(f.player, chaos) == null, "Felled: the player's own stump for six hours");
            check(Native950FeatureState.stored(f.player).get(Native950WoodcuttingSkills15Bloodwood.TAG) != null, "Felled timer saved in tag 347");
            now[0] += Native950WoodcuttingSkills15Bloodwood.REGROW_MILLIS - 1; new Native950BSysWoodcutting().playerTick(f.player);
            check(f.player.getVarsManager().getBitValue(1703) == 2, "Still felled before six hours");
            now[0] += 2; new Native950BSysWoodcutting().playerTick(f.player);
            check(f.player.getVarsManager().getBitValue(1703) == 1 && Native950Woodcutting.row(f.player, chaos) != null, "Regrown after six hours");
            // Walking away crumbles the logs.
            f.frames.clear(); f.player.setNextWorldTile(new WorldTile(3217, 3258, 0)); f.run(2);
            new Native950BSysWoodcutting().playerTick(f.player); f.run(1);
            check(f.amount(Native950WoodcuttingSkills15Bloodwood.LOGS) == 0 && f.said("The wood of the bloodwood tree crumbles to sawdust without the magic of the tree to sustain it."), "Logs crumble away from the tree");
            check(Native950WoodcuttingSkills15.clueRoll(row.family(), 1999) == 42007 && Native950WoodcuttingSkills15.drops("bloodwood").tips == 45, "Bloodwood clue rows and arrow tips 45/1000");
        } finally { Native950WoodcuttingSkills15Bloodwood.wallClock = oldClock; Native950FeatureState.put(f.player, Native950WoodcuttingSkills15Bloodwood.TAG, null); }
    }

    // ------------------------------------------------------------------ 10. overgrown idols (Karamja group at 2935,3029)

    static void stage10Idols(Native950QuestTestFixture f) {
        Native950WoodcuttingSkills15Idols.forget();
        WorldObject idol = mapped(111307, 2935, 3029), light = mapped(111302, 2933, 3029);
        reset(f, 110);
        f.player.setNextWorldTile(new WorldTile(2931, 3029, 0)); f.run(2);
        check(!Native950WoodcuttingSkills15Idols.idolOpen(f.player, idol), "Idol closed while the inner ring stands");
        // A real encrypted chop on a light vine: 315 XP per successful cut, five successful cuts clear it.
        f.give(58247, 1);
        check(eq(chop(f, light), 315.0), "Light jungle vine: 315 XP per successful cut");
        stop(f);
        Native950WoodcuttingTables.Family lightFamily = Native950WoodcuttingTables.tree(111302).family();
        for (int i = 0; i < 3; i++) check(!Native950WoodcuttingSkills15Idols.success(f.player, light, lightFamily), "Light vine stands below 5 cuts");
        check(Native950WoodcuttingSkills15Idols.success(f.player, light, lightFamily) && World.getObjectWithType(light, 10) == null, "Fifth successful cut clears the light vine");
        // The inner ring: four medium (10) and four dense (15) vines.
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
            if (dx == 0 && dy == 0) continue;
            WorldObject vine = World.getObjectWithType(new WorldTile(idol.getX() + dx, idol.getY() + dy, 0), 10);
            check(vine != null, "Inner ring vine at " + dx + "," + dy);
            Native950WoodcuttingTables.Family fam = Native950WoodcuttingTables.tree(vine.getId()).family();
            int need = fam.is("vine10") ? 10 : 15;
            for (int i = 1; i < need; i++) Native950WoodcuttingSkills15Idols.success(f.player, vine, fam);
            check(Native950WoodcuttingSkills15Idols.success(f.player, vine, fam), "Inner vine cleared after " + need + " cuts");
        }
        check(Native950WoodcuttingSkills15Idols.idolOpen(f.player, idol), "Idol open once the inner ring is cleared");
        Native950WoodcuttingTables.Family idolFamily = Native950WoodcuttingTables.tree(111307).family();
        QUEUE.clear(); QUEUE.add(4); // buff pick: log banking
        for (int i = 1; i < 25; i++) Native950WoodcuttingSkills15Idols.success(f.player, idol, idolFamily);
        check(Native950WoodcuttingSkills15Idols.success(f.player, idol, idolFamily), "Twenty-fifth cut clears the idol");
        WorldObject cleared = World.getObjectWithType(idol, 10);
        check(cleared != null && cleared.getId() == 111308, "Karamjan idol (cleared form) shown");
        check(Native950WoodcuttingSkills15Idols.active(f.player) == Native950WoodcuttingSkills15Idols.LOG_BANKING && Native950WoodcuttingSkills15Idols.banking(f.player), "Participant receives one of the five buffs");
        f.run(Native950WoodcuttingSkills15Idols.CLEARED_TICKS + 2);
        WorldObject back = World.getObjectWithType(idol, 10);
        check(back != null && back.getId() == 111307 && World.getObjectWithType(light, 10) != null, "Vines and idol grow back after 2 min 24 s");
        // Buff effects.
        Native950WoodcuttingSkills15Idols.grant(f.player, Native950WoodcuttingSkills15Idols.XP_BOOST, 5);
        check(Native950WoodcuttingBoosts.experiencePercent(f.player) == 5, "Idol XP boost +5%");
        Native950WoodcuttingSkills15Idols.grant(f.player, Native950WoodcuttingSkills15Idols.SUCCESS_RATE, 5);
        boolean has = false; for (int m : Native950WoodcuttingBoosts.highMultipliers(f.player)) has |= m == 1100;
        check(has, "Idol success rate x1.1 on the high chance");
        Native950WoodcuttingSkills15Idols.grant(f.player, Native950WoodcuttingSkills15Idols.ADDITIONAL_LOG, 5);
        f.frames.clear(); QUEUE.clear(); QUEUE.add(0);
        check(Native950WoodcuttingSkills15Idols.additional(f.player), "Idol additional log 1/10"); f.run(1);
        check(f.said("Your Karamjan idol boost allows you to cut an extra time!"), "Idol additional-cut line");
        Native950WoodcuttingSkills15Idols.grant(f.player, Native950WoodcuttingSkills15Idols.CUT_RATE, 5);
        check(Native950WoodcuttingSkills15Idols.cutRate(f.player), "Idol cut-rate buff active");
        f.player.getTemporaryAttributtes().remove("native950.woodcutting.skills15.idolBuff");
        Native950WoodcuttingSkills15Idols.forget();
    }

    // ------------------------------------------------------------------ 11. Woodcutters' Grove elder tree (fort varbit 52992)

    /**
     * The Grove elder is the fort multiloc 125533 at 3377,3543 (Elder tree "Locations": Woodcutters' Grove, "Tier 3 of the
     * Grove"). The fort publishes varbit 52992 = 3 (full elder 125584) at Grove tier 3; the per-player elder cycle flips it to
     * 4 (branchless 125585) for the ten-minute regrow and back to 3. Elder tree lead: "players will obtain 425 experience per
     * log" (update history 19 June 2023: "Increased Woodcutting experience from 325 to 425.").
     */
    static void stage11GroveElder(Native950QuestTestFixture f) {
        WorldObject parent = null;
        for (WorldObject o : World.getRegion((52 << 8) | 55, true).getAllObjects())
            if (o != null && o.getId() == 125533 && Native950Woodcutting.current(o)) { parent = o; break; }
        check(parent != null && parent.getX() == 3377 && parent.getY() == 3543, "Mapped Grove elder multiloc 125533 at 3377,3543");
        reset(f, 99); f.give(6739, 1);
        f.player.setNextWorldTile(new WorldTile(parent.getX() - 1, parent.getY() + 2, 0)); f.run(2);
        f.player.getVarsManager().setVarBit(52992, 0);
        check(Native950Woodcutting.row(f.player, parent) == null, "Below Grove tier 3 (varbit 52992 = 0) the Grove elder is not choppable");
        f.player.getVarsManager().setVarBit(52992, 3);
        Native950WoodcuttingTables.Tree row = Native950Woodcutting.row(f.player, parent);
        check(row != null && row.objectId == 125584 && "elder".equals(row.familyName) && row.family().level == 90 && row.family().xp10 == 4250,
                "Grove tier 3 (varbit 52992 = 3) resolves the full elder 125584 at level 90 / 425 XP");
        check(Native950Woodcutting.accepts(f.player, parent, 1), "Grove elder chop option routed through the fort multiloc");
        double xp = chop(f, parent);
        check(eq(xp, 425.0) && f.amount(29556) == 1, "Grove elder chops through its fort multiloc: 425 XP and one elder log (got " + xp + ")");
        // Varp 10897 (bits 4-7 = varbit 52992) is outside the legacy binding table: the form must travel on the fort's direct varp route.
        f.varps.remove(10897);
        Native950ElderTrees.expireActiveWindow(f.player, parent);
        for (int i = 0; i < 40 && !Native950ElderTrees.regrowing(f.player, parent); i++) f.run(1);
        check(Native950ElderTrees.regrowing(f.player, parent), "Grove elder depletes after its five-minute active window");
        check(f.player.getVarsManager().getBitValue(52992) == 4, "Depleted Grove elder shows form 4 (branchless 125585)");
        check(f.varps.get(10897) != null && ((f.varps.get(10897) >> 4) & 15) == 4, "The client received varp 10897 with form 4 (got " + f.varps.get(10897) + ")");
        check(Native950Woodcutting.row(f.player, parent) == null && !Native950Woodcutting.start(f.player, parent), "A regrowing Grove elder is not choppable");
        check(Native950ElderTrees.regrowSeconds(f.player, parent) > 0, "Grove elder regrow countdown");
        f.varps.remove(10897);
        Native950ElderTrees.expireRegrowWindow(f.player, parent);
        check(!Native950ElderTrees.regrowing(f.player, parent) && Native950Woodcutting.row(f.player, parent) != null, "Grove elder regrows");
        check(f.player.getVarsManager().getBitValue(52992) == 3, "Regrown Grove elder shows form 3 again (the fort's tier 3 value)");
        f.run(1); // the regrow publish happens inside row(); the fixture decodes channel frames on the next tick
        check(f.varps.get(10897) != null && ((f.varps.get(10897) >> 4) & 15) == 3, "The client received varp 10897 with form 3 (got " + f.varps.get(10897) + ")");
        stop(f);
        f.player.getVarsManager().setVarBit(52992, 0);
    }
}
