package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * What's Mine is Yours (catalogue key 3, definition 357, varbit 9998: started 4, completed 55). RS3 wiki
 * <a href="https://runescape.wiki/w/What%27s_Mine_is_Yours">What's Mine is Yours</a> and its Quick guide /
 * Transcript, read 29 Oct 2026.
 *
 * <p><b>Stages</b> (monotonic milestones on varbit 9998; sub-progress in flags):
 * <pre>
 *  4  STARTED     gathering high-quality ore (flags: mine bits 0-3, Rimmington cutscene bit 4)
 * 10  SMITH       ores delivered; smelt/smith HQ weapons at Doric's hut
 * 15  FINISH      weapons shown to Doric; take them to Aksel
 * 20  CERLYN      Aksel finished the blades; present them to Cerlyn
 * 25  FAMILY      Boric revealed; reconcile Doric and Boric (calm/anger/picks + FAILED/RECONCILED flags)
 * 30  PARTNER     reconciled; smith ornamentals + clear cave rocks (flags bits 0-3)
 * 55  COMPLETE
 * </pre>
 * Elijah / Sir Amik / opening ceremony use {@link Native950QuestScene} (narrated; no camera packets on this revision).
 * Family conflict: {@link Native950QWhatsMineIsYoursDialogue} random option sets, calm/anger meter, fail/retry.
 */
final class Native950QWhatsMineIsYours extends Native950QuestBase {
    static final int KEY = 3, DEFINITION = 357, QUEST_VARBIT = 9998;
    static final int STARTED = 4, SMITH = 10, FINISH = 15, CERLYN = 20, FAMILY = 25, PARTNER = 30, COMPLETE = 55;

    static final int MINE_DWARVEN = 1, MINE_RIMMINGTON = 2, MINE_VARROCK_W = 4, MINE_VARROCK_E = 8, MINE_ALL = 15, CUTSCENE = 16;
    static final int ORN_PLATE = 1, ORN_CHAIN = 2, ORN_SIGN = 4, ROCKS_CLEAR = 8, ORN_ALL = 7;

    static final int DORIC = 284, DORIC_ALT = 15946, BORIC = 730, AKSEL = 6663, AKSEL_STALE = 5469, CERLYN_NPC = 6512, BRAWLER = 6514;
    static final int ORE_BAG = 25324, MAP = 25325, DIARY = 25326, HQ_TIN = 25327, HQ_COPPER = 25328, HQ_BAR = 25329,
            HQ_DAGGER = 25330, HQ_SWORD = 25331, FIN_DAGGER = 25332, FIN_SWORD = 25333,
            ORN_PLATEBODY = 25334, ORN_CHAINBODY = 25335, SHOP_SIGN = 25336, GOFANNON = 25348, BROKEN_AMULET = 25349, COINS = 995;

    static final int ANVIL = 78040, FURNACE = 78111, STAIRS_DOWN = 78070, STAIRS_UP = 78088, CAVE_ROCKS = 78079;
    static final int[] COPPER_TIN_ROCKS = {113026, 113027, 113028, 113029, 113030, 113031};

    static final WorldTile DORIC_TILE = new WorldTile(2959, 3439, 0), AKSEL_TILE = new WorldTile(3038, 3343, 0),
            CERLYN_TILE = new WorldTile(2960, 3339, 0), BORIC_TILE = new WorldTile(2958, 3439, 0),
            ANVIL_TILE = new WorldTile(2962, 3439, 0), FURNACE_TILE = new WorldTile(2958, 3436, 0),
            STAIRS_DOWN_TILE = new WorldTile(2958, 3444, 0), STAIRS_UP_TILE = new WorldTile(1635, 5988, 0),
            CAVE_ROCKS_TILE = new WorldTile(1633, 5985, 0),
            HUT_ARRIVE = new WorldTile(2959, 3443, 0), CAVE_ARRIVE = new WorldTile(1635, 5987, 0);

    /** Mine boxes: Dwarven underground, Rimmington, Varrock west, Varrock east (x0,y0,x1,y1,plane). */
    static final int[][] MINES = {
            {3010, 9720, 3065, 9850, 0},
            {2960, 3225, 2995, 3255, 0},
            {3170, 3360, 3195, 3385, 0},
            {3280, 3360, 3305, 3385, 0}};
    static final int[] MINE_FLAGS = {MINE_DWARVEN, MINE_RIMMINGTON, MINE_VARROCK_W, MINE_VARROCK_E};
    static final int[] MINE_ORES = {HQ_COPPER, HQ_TIN, HQ_TIN, HQ_COPPER};
    static final String[] MINE_NAMES = {"Dwarven Mine", "Rimmington Mine", "Varrock West Mine", "Varrock East Mine"};

    static final int BRAWLER_LP = 60, BRAWLER_LEVEL = 1, BRAWLER_TAG = 0;
    static final int SMITH_LEVEL = 5;
    static final Object RIM_SEEN = new Object();

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward
            .of(new Item(COINS, 180), new Item(GOFANNON, 1))
            .xp(Skills.MINING, 1000).xp(Skills.SMITHING, 400);

    private static final List<Native950QuestSpawns.Spawn> SPAWNS = Collections.unmodifiableList(Arrays.asList(
            Native950QuestSpawns.at(AKSEL, AKSEL_TILE.getX(), AKSEL_TILE.getY(), 0),
            Native950QuestSpawns.at(BORIC, BORIC_TILE.getX(), BORIC_TILE.getY(), 0)
                    .shownTo((v, n) -> {
                        Native950QWhatsMineIsYours m = module();
                        return m != null && m.valid(v) && m.stage(v) >= FAMILY && m.stage(v) < COMPLETE;
                    })));

    final Native950QWhatsMineIsYoursDialogue talk = new Native950QWhatsMineIsYoursDialogue(this);

    Native950QWhatsMineIsYours() { super(KEY, DEFINITION, "What's Mine is Yours"); }

    static Native950QWhatsMineIsYours module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QWhatsMineIsYours ? (Native950QWhatsMineIsYours) m : null;
    }

    /** Stage/flag write that keeps the quest-helper arrow in sync. */
    void progress(Player p, int nextStage, int nextFlags) {
        set(p, nextStage, nextFlags);
        refreshGuide(p);
    }

    // ================================================================= state
    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0 || stage >= COMPLETE) return flags == 0;
        if (stage == STARTED) return (flags & ~0x1f) == 0;
        if (stage == SMITH || stage == FINISH || stage == CERLYN) return flags == 0;
        if (stage == FAMILY) return Native950QWhatsMineIsYoursDialogue.legalFamily(flags);
        if (stage == PARTNER) return (flags & ~0xf) == 0;
        return false;
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(q.text(7814), q.text(7816));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        List<String> lines = new ArrayList<>();
        if (stage == STARTED) {
            lines.add("Doric needs two high-quality copper ores and two high-quality tin ores.");
            for (int i = 0; i < MINES.length; i++)
                lines.add(((flags & MINE_FLAGS[i]) != 0 ? "<str>" : "") + "Mine at the " + MINE_NAMES[i] + " and defeat the living rock brawler."
                        + ((flags & MINE_FLAGS[i]) != 0 ? "</str>" : ""));
            if ((flags & MINE_ALL) == MINE_ALL) lines.add("Return to Doric with the ores.");
        } else if (stage == SMITH) {
            lines.add("Withdraw the ores from the ore bag, smelt two high-quality bronze bars at Doric's furnace,");
            lines.add("then smith a high-quality bronze dagger and sword on Doric's anvil.");
            lines.add("Show the weapons to Doric.");
        } else if (stage == FINISH) {
            lines.add("Take the high-quality weapons to Aksel at the Artisans' Workshop in south-east Falador.");
        } else if (stage == CERLYN) {
            lines.add("Present the finished weapons to Squire Cerlyn in the west tower of Falador Castle.");
        } else if (stage == FAMILY) {
            int f = flags;
            if (Native950QWhatsMineIsYoursDialogue.failed(f))
                lines.add("Things went poorly. Talk to Doric again once they've cooled down.");
            else if (Native950QWhatsMineIsYoursDialogue.reconciled(f))
                lines.add("Doric and Boric have reconciled. Talk to Doric about joining Doric & Son.");
            else lines.add("Help Doric and Boric reconcile by guiding their conversation carefully.");
        } else {
            lines.add("Smith an ornamental platebody, ornamental chainbody and shop sign on Doric's anvil.");
            lines.add("Climb down the stairs and mine the rocks blocking Doric's cave.");
            lines.add("Talk to Doric when the shop pieces and the passage are ready.");
        }
        return lines;
    }

    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your reward from Doric."; }

    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(2960, 3439, 0); }

    @Override public int[] npcIds() { return new int[]{DORIC, DORIC_ALT, BORIC, AKSEL, AKSEL_STALE, CERLYN_NPC, BRAWLER}; }
    @Override public int[] objectIds() {
        int[] rocks = COPPER_TIN_ROCKS;
        int[] base = {ANVIL, FURNACE, STAIRS_DOWN, STAIRS_UP, CAVE_ROCKS};
        int[] all = new int[rocks.length + base.length];
        System.arraycopy(rocks, 0, all, 0, rocks.length);
        System.arraycopy(base, 0, all, rocks.length, base.length);
        return all;
    }
    @Override public int[] itemIds() {
        return new int[]{ORE_BAG, MAP, DIARY, HQ_TIN, HQ_COPPER, HQ_BAR, HQ_DAGGER, HQ_SWORD, FIN_DAGGER, FIN_SWORD,
                ORN_PLATEBODY, ORN_CHAINBODY, SHOP_SIGN, GOFANNON, BROKEN_AMULET};
    }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }

    @Override public boolean visible(Player viewer, NPC n) {
        if (n != null && n.getId() == AKSEL_STALE && n.withinDistance(AKSEL_TILE, 6)) return false;
        return super.visible(viewer, n);
    }

    // ================================================================= NPCs
    static boolean doric(NPC n) {
        return n != null && (n.getId() == DORIC || n.getId() == DORIC_ALT) && n.getPlane() == 0 && n.withinDistance(DORIC_TILE, 8);
    }
    static boolean aksel(NPC n) { return n != null && n.getId() == AKSEL && n.withinDistance(AKSEL_TILE, 8); }
    static boolean cerlyn(NPC n) { return n != null && n.getId() == CERLYN_NPC && n.withinDistance(CERLYN_TILE, 8); }
    static boolean boric(NPC n) { return n != null && n.getId() == BORIC && n.withinDistance(BORIC_TILE, 8); }
    static boolean talkTo(NPC n, int option) { return n != null && "Talk to".equals(n.getNative950MenuOption(option)); }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (p == null || !talkTo(n, option) || !visible(p, n)) return false;
        if (doric(n)) return true;
        if (aksel(n)) return valid(p) && stage(p) >= FINISH;
        if (cerlyn(n)) return valid(p) && stage(p) == CERLYN;
        if (boric(n)) return valid(p) && stage(p) >= FAMILY && stage(p) < COMPLETE;
        return false;
    }

    @Override public String topic(Player p, NPC n) {
        if (doric(n)) return "What's Mine is Yours";
        if (aksel(n) && stage(p) >= FINISH && stage(p) < CERLYN + 1) return "Doric sent me here with these weapons.";
        return null;
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        if (doric(n)) talk.doric(p, n);
        else if (aksel(n)) talk.aksel(p, n);
        else if (cerlyn(n)) talk.cerlyn(p, n);
        else if (boric(n)) talk.boric(p, n);
    }

    List<Step> giveStarter(Player p, int id) {
        if (Native950QuestExchange.ordinaryHeld(p, ORE_BAG, 1) && Native950QuestExchange.ordinaryHeld(p, MAP, 1))
            return steps(say(id, "You've already got the ore bag and map. Hurry back when you have the ores."));
        if (p.getInventory().getFreeSlots() < 2)
            return steps(say(id, "I have a map and an ore bag to help you collect these ores, but you don't have space at the moment. Talk to me when you have room."));
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(ORE_BAG, 1), new Item(MAP, 1)},
                () -> word(p), () -> at(p, STARTED) && p.getInventory().getFreeSlots() >= 2, () -> {});
        if (!ok) return steps(say(id, "I have a map and an ore bag, but you don't have space right now."));
        refreshGuide(p);
        return steps(item(ORE_BAG, "You receive an ore bag and a mining sites map."),
                say(id, "You can only find these ores in certain places. Take this ore bag and map to gather them; I've marked all the mining sites you'll need to visit."));
    }

    List<Step> giveBars(Player p, int id) {
        int free = p.getInventory().getFreeSlots();
        if (free < 1) return steps(say(id, "You don't have room for the materials. Come back when you do."), END);
        int give = Math.min(8, free);
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(HQ_BAR, give)},
                () -> word(p),
                () -> at(p, FAMILY) && Native950QWhatsMineIsYoursDialogue.reconciled(questFlags(p))
                        && p.getInventory().getFreeSlots() >= give,
                () -> progress(p, PARTNER, 0));
        if (!ok) return steps(say(id, "You don't have room for the materials right now."), END);
        refreshGuide(p);
        return steps(item(HQ_BAR, give == 8 ? "You receive eight high-quality bronze bars." : "You receive some high-quality bronze bars."),
                say(id, "Thanks, partner!"), END);
    }

    // ================================================================= mining sites / brawlers
    static int mineOf(WorldTile t) {
        if (t == null) return -1;
        for (int i = 0; i < MINES.length; i++) {
            int[] b = MINES[i];
            if (t.getPlane() == b[4] && t.getX() >= b[0] && t.getX() <= b[2] && t.getY() >= b[1] && t.getY() <= b[3]) return i;
        }
        return -1;
    }
    static boolean copperTinRock(WorldObject o) {
        if (o == null) return false;
        for (int id : COPPER_TIN_ROCKS) if (o.getId() == id) return true;
        return false;
    }

    @Override public void afterMovement(Player p, int fromX, int fromY, int fromPlane) {
        if (!at(p, STARTED) || mineOf(p) != 1) return;
        if ((questFlags(p) & CUTSCENE) != 0 || p.getTemporaryAttributtes().get(RIM_SEEN) != null) return;
        p.getTemporaryAttributtes().put(RIM_SEEN, Boolean.TRUE);
        progress(p, STARTED, questFlags(p) | CUTSCENE);
        talk.rimmingtonCutscene(p);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null || p == null || option != 1) return false;
        if (copperTinRock(o) && at(p, STARTED) && mineOf(o) >= 0) {
            int mine = mineOf(o);
            return mine >= 0 && (questFlags(p) & MINE_FLAGS[mine]) == 0;
        }
        if (o.getId() == ANVIL && o.getX() == ANVIL_TILE.getX() && o.getY() == ANVIL_TILE.getY())
            return valid(p) && (stage(p) == SMITH || stage(p) == PARTNER);
        if (o.getId() == FURNACE && o.getX() == FURNACE_TILE.getX() && o.getY() == FURNACE_TILE.getY())
            return at(p, SMITH);
        if (o.getId() == STAIRS_DOWN && o.getX() == STAIRS_DOWN_TILE.getX() && o.getY() == STAIRS_DOWN_TILE.getY())
            return valid(p) && stage(p) >= PARTNER;
        if (o.getId() == STAIRS_UP && o.getX() == STAIRS_UP_TILE.getX() && o.getY() == STAIRS_UP_TILE.getY())
            return true;
        if (o.getId() == CAVE_ROCKS && o.getX() == CAVE_ROCKS_TILE.getX() && o.getY() == CAVE_ROCKS_TILE.getY())
            return at(p, PARTNER) && (questFlags(p) & ROCKS_CLEAR) == 0;
        return false;
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) || !Native950QuestReach.ready(p)) return;
        verifyCacheBindings();
        if (copperTinRock(o)) { mineQuestRock(p, o); return; }
        if (o.getId() == FURNACE) { smelt(p); return; }
        if (o.getId() == ANVIL) { smith(p); return; }
        if (o.getId() == STAIRS_DOWN) { p.setNextWorldTile(new WorldTile(CAVE_ARRIVE)); return; }
        if (o.getId() == STAIRS_UP) { p.setNextWorldTile(new WorldTile(HUT_ARRIVE)); return; }
        if (o.getId() == CAVE_ROCKS) mineCaveRocks(p);
    }

    void mineQuestRock(Player p, WorldObject o) {
        if (!Native950QuestReach.beside(p, o)) return;
        int mine = mineOf(o);
        if (mine < 0 || !at(p, STARTED) || (questFlags(p) & MINE_FLAGS[mine]) != 0) return;
        if (liveBrawler(p) != null) { p.sendMessage("You are already fighting a living rock brawler."); return; }
        WorldTile tile = freeTileNear(p);
        NPC n = Native950QuestKills.summonBoss(p, this, BRAWLER_TAG, BRAWLER, tile, brawlerProfile());
        if (n == null) return;
        p.getTemporaryAttributtes().put("wmiy-mine", mine);
        p.sendMessage("A creature stirs into life as you're mining. You notice it is made partly of ore.");
        if (p.getTemporaryAttributtes().get("wmiy-brawler-line") == null) {
            p.getTemporaryAttributtes().put("wmiy-brawler-line", Boolean.TRUE);
            p.getDialogueManager().startDialogue(new Native950QuestScript(
                    () -> steps(me("What is that? It doesn't look too happy to see me."), END),
                    () -> Native950QuestReach.ready(p)));
        }
        n.setTarget(p);
    }

    static Native950NpcCombatProfile brawlerProfile() {
        return Native950QuestKills.bossProfile(BRAWLER, BRAWLER_LP, BRAWLER_LEVEL, BRAWLER_LEVEL, Native950CombatStyles.MELEE, 1);
    }

    NPC liveBrawler(Player p) {
        NPC n = Native950QuestKills.find(p, this, BRAWLER_TAG);
        return n != null && World.containsNPC(n) && !n.hasFinished() && !n.isDead() ? n : null;
    }

    static WorldTile freeTileNear(Player p) {
        int[][] around = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}};
        for (int[] d : around) {
            int x = p.getX() + d[0], y = p.getY() + d[1];
            if (World.isFloorFree(p.getPlane(), x, y, 1)) return new WorldTile(x, y, p.getPlane());
        }
        return new WorldTile(p);
    }

    @Override public void onNpcDeath(Player killer, NPC n) {
        if (n == null || n.getId() != BRAWLER || killer == null) return;
        if (!Native950QuestKills.ownedKill(killer, n, this, BRAWLER_TAG)
                || !Native950QuestKills.creditOnce(this, killer, n, BRAWLER)) return;
        if (!at(killer, STARTED)) return;
        Object raw = killer.getTemporaryAttributtes().remove("wmiy-mine");
        int mine = raw instanceof Integer ? (Integer) raw : mineOf(killer);
        if (mine < 0 || (questFlags(killer) & MINE_FLAGS[mine]) != 0) return;
        killer.sendMessage("The living rock creature drops some ore as it dies.");
        WorldTile feet = new WorldTile(n);
        Native950QuestGroundItems.spawnPrivate(killer, MINE_ORES[mine], 1, feet);
        if (mine == 2) Native950QuestGroundItems.spawnPrivate(killer, BROKEN_AMULET, 1, feet);
        if (mine == 3) Native950QuestGroundItems.spawnPrivate(killer, DIARY, 1, feet);
    }

    @Override public boolean canTake(Player p, FloorItem item) {
        if (item == null) return true;
        int id = item.getId();
        if (id != HQ_COPPER && id != HQ_TIN && id != BROKEN_AMULET && id != DIARY) return true;
        if (!at(p, STARTED)) return true;
        if ((id == HQ_COPPER || id == HQ_TIN) && !Native950QuestExchange.ordinaryHeld(p, ORE_BAG, 1)) {
            p.sendMessage("You need Doric's ore bag to store the high-quality ore.");
            return false;
        }
        return true;
    }

    @Override public void taken(Player p, FloorItem item) {
        if (item == null || !at(p, STARTED)) return;
        int id = item.getId();
        if (id != HQ_COPPER && id != HQ_TIN) {
            if (id == BROKEN_AMULET) p.sendMessage("You find a broken amulet and pick it up alongside some high-quality ore and store it in the ore bag.");
            if (id == DIARY) p.sendMessage("You find a book and pick it up alongside some high-quality ore which you place in the ore bag.");
            return;
        }
        int mine = mineOf(p);
        if (mine < 0) mine = mineForOre(id);
        if (mine < 0 || (questFlags(p) & MINE_FLAGS[mine]) != 0) {
            p.getInventory().deleteItem(id, 1);
            p.sendMessage("The ore crumbles away before you can pick it up.");
            return;
        }
        p.getInventory().deleteItem(id, 1);
        progress(p, STARTED, questFlags(p) | MINE_FLAGS[mine]);
        p.sendMessage("You find some high-quality ore and store it in the ore bag.");
        int count = Integer.bitCount(questFlags(p) & MINE_ALL);
        if (count == 1) p.getDialogueManager().startDialogue(new Native950QuestScript(
                () -> steps(me("That's one ore down. I should use the mining sites map to try to find the rest of the ores."), END),
                () -> Native950QuestReach.ready(p)));
        else if (count == 2 || count == 3) p.getDialogueManager().startDialogue(new Native950QuestScript(
                () -> steps(me("Another ore down! I should head to the next mining site now."), END),
                () -> Native950QuestReach.ready(p)));
        else if (count == 4) p.getDialogueManager().startDialogue(new Native950QuestScript(
                () -> steps(me("That's all the ore! I should head back to Doric now so he can check them."), END),
                () -> Native950QuestReach.ready(p)));
    }

    static int mineForOre(int ore) {
        if (ore == HQ_COPPER) return 0;
        if (ore == HQ_TIN) return 1;
        return -1;
    }

    // ================================================================= furnace / anvil / cave
    void smelt(Player p) {
        if (!at(p, SMITH)) { p.sendMessage("You can't use this forge until you finish helping Doric."); return; }
        int copper = p.getInventory().getNumberOf(HQ_COPPER), tin = p.getInventory().getNumberOf(HQ_TIN);
        if (copper < 1 || tin < 1) {
            p.sendMessage("You need high-quality copper and tin ores to smelt a high-quality bronze bar.");
            return;
        }
        int make = Math.min(2, Math.min(copper, tin));
        if (p.getInventory().getFreeSlots() < 1 && copper + tin <= make * 2) {
            // replacing ores with bars: net free slots ok when copper+tin >= make*2 and result fits
        }
        boolean ok = Native950QuestExchange.exchange(p,
                new Item[]{new Item(HQ_COPPER, make), new Item(HQ_TIN, make)},
                new Item[]{new Item(HQ_BAR, make)},
                () -> word(p),
                () -> at(p, SMITH) && p.getInventory().getNumberOf(HQ_COPPER) >= make && p.getInventory().getNumberOf(HQ_TIN) >= make,
                () -> {});
        if (ok) {
            p.sendMessage("You smelt " + make + " high-quality bronze bar" + (make == 1 ? "" : "s") + ".");
            refreshGuide(p);
        }
    }

    void smith(Player p) {
        int s = stage(p);
        if (s == SMITH) {
            if (p.getInventory().getNumberOf(HQ_BAR) < 1) {
                if (p.getInventory().getNumberOf(HQ_COPPER) > 0 || p.getInventory().getNumberOf(HQ_TIN) > 0)
                    p.sendMessage("You need to purify the high-quality ores first, by smelting it in the furnace.");
                else p.sendMessage("You can't use the anvil until you finish helping Doric.");
                return;
            }
            boolean needDagger = !Native950QuestExchange.ordinaryHeld(p, HQ_DAGGER, 1);
            boolean needSword = !Native950QuestExchange.ordinaryHeld(p, HQ_SWORD, 1);
            if (!needDagger && !needSword) { p.sendMessage("You already have the weapons Doric asked for."); return; }
            int product = needDagger ? HQ_DAGGER : HQ_SWORD;
            String name = needDagger ? "high-quality bronze dagger" : "high-quality bronze sword";
            boolean ok = Native950QuestExchange.exchange(p, new Item[]{new Item(HQ_BAR, 1)}, new Item[]{new Item(product, 1)},
                    () -> word(p),
                    () -> at(p, SMITH) && p.getInventory().getNumberOf(HQ_BAR) >= 1
                            && (product != HQ_DAGGER || !Native950QuestExchange.ordinaryHeld(p, HQ_DAGGER, 1))
                            && (product != HQ_SWORD || !Native950QuestExchange.ordinaryHeld(p, HQ_SWORD, 1)),
                    () -> {});
            if (ok) {
                p.sendMessage("You smith a " + name + ".");
                refreshGuide(p);
            }
            return;
        }
        if (s == PARTNER) {
            int f = questFlags(p);
            int product = -1, cost = 1, flag = 0;
            String name = null;
            if ((f & ORN_PLATE) == 0) { product = ORN_PLATEBODY; cost = 5; flag = ORN_PLATE; name = "ornamental platebody"; }
            else if ((f & ORN_CHAIN) == 0) { product = ORN_CHAINBODY; cost = 3; flag = ORN_CHAIN; name = "ornamental chainbody"; }
            else if ((f & ORN_SIGN) == 0) { product = SHOP_SIGN; cost = 1; flag = ORN_SIGN; name = "shop sign"; }
            else { p.sendMessage("You have already made the ornamental pieces."); return; }
            if (p.getInventory().getNumberOf(HQ_BAR) < cost) {
                p.sendMessage("You need " + cost + " high-quality bronze bar" + (cost == 1 ? "" : "s") + " to smith that.");
                return;
            }
            int next = f | flag;
            final int prod = product, c = cost, fl = flag;
            final String nm = name;
            boolean ok = Native950QuestExchange.exchange(p, new Item[]{new Item(HQ_BAR, c)}, new Item[]{new Item(prod, 1)},
                    () -> word(p),
                    () -> at(p, PARTNER) && (questFlags(p) & fl) == 0 && p.getInventory().getNumberOf(HQ_BAR) >= c,
                    () -> progress(p, PARTNER, next));
            if (ok) {
                p.sendMessage("You smith an " + nm + ".");
                refreshGuide(p);
            }
        }
    }

    void mineCaveRocks(Player p) {
        if (!at(p, PARTNER) || (questFlags(p) & ROCKS_CLEAR) != 0) return;
        if (!p.withinDistance(CAVE_ROCKS_TILE, 2)) return;
        progress(p, PARTNER, questFlags(p) | ROCKS_CLEAR);
        p.sendMessage("You mine away the rocks blocking the passage.");
    }

    // ================================================================= items
    @Override public boolean handlesItem(Player p, int id, String option) {
        if (p == null) return false;
        if (id == ORE_BAG) return "Withdraw".equalsIgnoreCase(option) || "Check".equalsIgnoreCase(option);
        if (id == MAP) return "Read".equalsIgnoreCase(option) || "Toggle arrow".equalsIgnoreCase(option);
        if (id == DIARY) return "Read".equalsIgnoreCase(option);
        if (id == BROKEN_AMULET) return "Investigate".equalsIgnoreCase(option);
        return false;
    }

    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (!handlesItem(p, id, option) || !Native950QuestReach.ready(p)) return;
        verifyCacheBindings();
        if (id == ORE_BAG) {
            if ("Check".equalsIgnoreCase(option)) {
                int have = at(p, STARTED) ? Integer.bitCount(questFlags(p) & MINE_ALL) : (at(p, SMITH) ? 4 : 0);
                StringBuilder left = new StringBuilder();
                if (at(p, STARTED)) {
                    for (int i = 0; i < MINES.length; i++)
                        if ((questFlags(p) & MINE_FLAGS[i]) == 0) {
                            if (left.length() > 0) left.append(", ");
                            left.append(MINE_NAMES[i]);
                        }
                }
                p.sendMessage("Total ore collected so far: " + have + "."
                        + (left.length() == 0 ? "" : " Ore can still be found at: " + left + "."));
                return;
            }
            withdrawBag(p);
            return;
        }
        if (id == MAP) {
            refreshGuide(p);
            p.sendMessage("The map points to the nearest location. A hint arrow has been added to your map.");
            p.sendMessage("By clicking on the mining sites map, you can toggle a hint arrow that will point you to the closest mine or lodestone.");
            return;
        }
        if (id == DIARY) {
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                    box("A dwarf approached me today. Apparently he had heard of my work and wished for me to use my abilities against a smith named Doric."),
                    box("His proposition allows me a chance to experiment with a new spell. There is a cavern within the Dwarven Mine; home to creatures of rock."),
                    box("My spell will allow them to lay in wait until someone disturbs them - then they will attack!"), END), () -> Native950QuestReach.ready(p)));
            return;
        }
        if (id == BROKEN_AMULET)
            p.sendMessage("The amulet has an anvil hanging from it, but it's broken. Could it have a connection with those creatures?");
    }

    void withdrawBag(Player p) {
        if (at(p, STARTED) && (questFlags(p) & MINE_ALL) != MINE_ALL) {
            p.getDialogueManager().startDialogue(new Native950QuestScript(
                    () -> steps(me("I still need to collect all the ore before I try to use them."), END),
                    () -> Native950QuestReach.ready(p)));
            return;
        }
        if (at(p, STARTED) && (questFlags(p) & MINE_ALL) == MINE_ALL) {
            p.getDialogueManager().startDialogue(new Native950QuestScript(
                    () -> steps(me("I need to return to Doric with this ore to find out what needs doing next."), END),
                    () -> Native950QuestReach.ready(p)));
            return;
        }
        if (!at(p, SMITH)) { p.sendMessage("Nothing interesting happens."); return; }
        if (Native950QuestExchange.ordinaryHeld(p, HQ_COPPER, 2) && Native950QuestExchange.ordinaryHeld(p, HQ_TIN, 2)) {
            p.getDialogueManager().startDialogue(new Native950QuestScript(
                    () -> steps(me("I have all the materials I need already."), END),
                    () -> Native950QuestReach.ready(p)));
            return;
        }
        if (p.getInventory().getFreeSlots() < 4) {
            p.sendMessage("You need more space in your inventory to remove that.");
            return;
        }
        boolean ok = Native950QuestExchange.exchange(p, new Item[0],
                new Item[]{new Item(HQ_COPPER, 2), new Item(HQ_TIN, 2)},
                () -> word(p), () -> at(p, SMITH) && p.getInventory().getFreeSlots() >= 4, () -> {});
        if (ok) {
            p.sendMessage("You withdraw the high-quality ores from the ore bag.");
            refreshGuide(p);
        }
    }

    @Override public void playerTick(Player p) { talk.sceneTick(p); }
    @Override public void onLogin(Player p) {
        p.getTemporaryAttributtes().remove("wmiy-brawler-line");
        if (at(p, STARTED)) Native950QuestKills.retire(p, this, BRAWLER_TAG);
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }

    void refreshGuide(Player p) {
        if (p == null || !valid(p)) return;
        int s = stage(p);
        if (s < STARTED || s >= COMPLETE) {
            Native950QuestGuide.clear(p);
            return;
        }
        Native950QuestGuide.aimResolved(p, KEY, this::guideTarget);
    }

    Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p);
        int f = questFlags(p);
        if (s == STARTED) {
            if ((f & MINE_ALL) == MINE_ALL)
                return Native950QuestGuide.Target.npc(DORIC_TILE,
                        "Return to Doric with the high-quality ores.", DORIC, DORIC_ALT)
                        .area(new WorldTile(2957, 3437, 0), 6, 6);
            for (int i = 0; i < MINES.length; i++) {
                if ((f & MINE_FLAGS[i]) != 0) continue;
                int[] b = MINES[i];
                WorldTile mid = new WorldTile((b[0] + b[2]) / 2, (b[1] + b[3]) / 2, b[4]);
                return Native950QuestGuide.Target.tile(mid,
                        "Mine high-quality ore at the " + MINE_NAMES[i] + " and defeat the living rock brawler.")
                        .area(new WorldTile(b[0], b[1], b[4]), Math.max(1, b[2] - b[0] + 1), Math.max(1, b[3] - b[1] + 1));
            }
            return Native950QuestGuide.Target.npc(DORIC_TILE, "Talk to Doric.", DORIC, DORIC_ALT);
        }
        if (s == SMITH) {
            boolean dagger = Native950QuestExchange.ordinaryHeld(p, HQ_DAGGER, 1);
            boolean sword = Native950QuestExchange.ordinaryHeld(p, HQ_SWORD, 1);
            if (dagger && sword)
                return Native950QuestGuide.Target.npc(DORIC_TILE,
                        "Show the high-quality bronze dagger and sword to Doric.", DORIC, DORIC_ALT)
                        .area(new WorldTile(2957, 3437, 0), 6, 6);
            if (p.getInventory().getNumberOf(HQ_BAR) >= 1 || dagger || sword)
                return Native950QuestGuide.Target.object(ANVIL_TILE, ANVIL,
                        "Smith a high-quality bronze dagger and sword on Doric's anvil.")
                        .area(new WorldTile(2959, 3437, 0), 5, 5);
            if (p.getInventory().getNumberOf(HQ_COPPER) >= 1 && p.getInventory().getNumberOf(HQ_TIN) >= 1)
                return Native950QuestGuide.Target.object(FURNACE_TILE, FURNACE,
                        "Smelt high-quality bronze bars at Doric's furnace.")
                        .area(new WorldTile(2956, 3434, 0), 5, 5);
            return Native950QuestGuide.Target.npc(DORIC_TILE,
                    "Withdraw the ores from the ore bag, then smelt them at Doric's furnace.", DORIC, DORIC_ALT)
                    .area(new WorldTile(2957, 3437, 0), 6, 6);
        }
        if (s == FINISH)
            return Native950QuestGuide.Target.npc(AKSEL_TILE,
                    "Take the high-quality weapons to Aksel at the Artisans' Workshop.", AKSEL)
                    .area(new WorldTile(3036, 3341, 0), 5, 5);
        if (s == CERLYN)
            return Native950QuestGuide.Target.npc(CERLYN_TILE,
                    "Present the finished weapons to Squire Cerlyn in Falador Castle.", CERLYN_NPC)
                    .area(new WorldTile(2958, 3337, 0), 5, 5);
        if (s == FAMILY) {
            if (Native950QWhatsMineIsYoursDialogue.failed(f))
                return Native950QuestGuide.Target.npc(DORIC_TILE,
                        "Talk to Doric again once he and Boric have cooled down.", DORIC, DORIC_ALT)
                        .area(new WorldTile(2957, 3437, 0), 6, 6);
            if (Native950QWhatsMineIsYoursDialogue.reconciled(f))
                return Native950QuestGuide.Target.npc(DORIC_TILE,
                        "Talk to Doric about joining Doric & Son.", DORIC, DORIC_ALT)
                        .area(new WorldTile(2957, 3437, 0), 6, 6);
            return Native950QuestGuide.Target.npc(DORIC_TILE,
                    "Help Doric and Boric reconcile by guiding their conversation carefully.", DORIC, DORIC_ALT, BORIC)
                    .area(new WorldTile(2957, 3437, 0), 6, 6);
        }
        if (s == PARTNER) {
            boolean inCave = p.getPlane() == CAVE_ARRIVE.getPlane()
                    && Math.abs(p.getX() - CAVE_ARRIVE.getX()) <= 24
                    && Math.abs(p.getY() - CAVE_ARRIVE.getY()) <= 24;
            if ((f & ROCKS_CLEAR) == 0) {
                if (!inCave)
                    return Native950QuestGuide.Target.object(STAIRS_DOWN_TILE, STAIRS_DOWN,
                            "Climb down into Doric's cave and clear the rocks blocking the passage.")
                            .area(new WorldTile(2956, 3442, 0), 4, 4);
                return Native950QuestGuide.Target.object(CAVE_ROCKS_TILE, CAVE_ROCKS,
                        "Mine the rocks blocking Doric's cave.")
                        .area(new WorldTile(1631, 5983, 0), 5, 5);
            }
            if ((f & ORN_ALL) != ORN_ALL) {
                if (inCave)
                    return Native950QuestGuide.Target.object(STAIRS_UP_TILE, STAIRS_UP,
                            "Climb up and smith the ornamental pieces at Doric's anvil.")
                            .area(new WorldTile(1633, 5986, 0), 4, 4);
                return Native950QuestGuide.Target.object(ANVIL_TILE, ANVIL,
                        "Smith an ornamental platebody, chainbody and shop sign on Doric's anvil.")
                        .area(new WorldTile(2959, 3437, 0), 5, 5);
            }
            return Native950QuestGuide.Target.npc(DORIC_TILE,
                    "Talk to Doric to open Doric & Son.", DORIC, DORIC_ALT)
                    .area(new WorldTile(2957, 3437, 0), 6, 6);
        }
        return null;
    }
    @Override public void onLogout(Player p) {
        talk.endScene(p);
        Native950QuestKills.retire(p, this, BRAWLER_TAG);
    }
    @Override public void onPlayerDeath(Player p) {
        talk.endScene(p);
        Native950QuestKills.retire(p, this, BRAWLER_TAG);
    }

    // ================================================================= cache
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE || q.points != 1 || q.members)
            throw new IllegalStateException("What's Mine is Yours var row changed");
        if (q.skills.size() != 1 || q.skills.get(0)[0] != Skills.SMITHING || q.skills.get(0)[1] != SMITH_LEVEL)
            throw new IllegalStateException("What's Mine is Yours Smithing requirement changed");
        if (!"1,000 Mining XP<br>400 Smithing XP".equals(q.text(7818)))
            throw new IllegalStateException("What's Mine is Yours reward text changed: " + q.text(7818));
        if (!"Doric".equals(NPCDefinitions.getNPCDefinitions(DORIC).name)) throw new IllegalStateException("Doric changed");
        if (!"Talk to".equals(NPCDefinitions.getNPCDefinitions(DORIC).menuOptions[0])) throw new IllegalStateException("Doric options changed");
        if (!"Aksel".equals(NPCDefinitions.getNPCDefinitions(AKSEL).name)) throw new IllegalStateException("Aksel changed");
        if (!"Squire Cerlyn".equals(NPCDefinitions.getNPCDefinitions(CERLYN_NPC).name)) throw new IllegalStateException("Cerlyn changed");
        if (!"Living rock brawler".equals(NPCDefinitions.getNPCDefinitions(BRAWLER).name)
                || NPCDefinitions.getNPCDefinitions(BRAWLER).combatLevel != 1)
            throw new IllegalStateException("Living rock brawler changed");
        if (!"Anvil".equals(ObjectDefinitions.getObjectDefinitions(ANVIL).name)) throw new IllegalStateException("Doric anvil changed");
        if (!"Furnace".equals(ObjectDefinitions.getObjectDefinitions(FURNACE).name)) throw new IllegalStateException("Doric furnace changed");
        if (!"Stairs".equals(ObjectDefinitions.getObjectDefinitions(STAIRS_DOWN).name)) throw new IllegalStateException("Hut stairs changed");
        if (!"Rocks".equals(ObjectDefinitions.getObjectDefinitions(CAVE_ROCKS).name)) throw new IllegalStateException("Cave rocks changed");
        String[] names = {"Ore bag", "Mining sites map", "Wizard's diary", "High-quality tin ore", "High-quality copper ore",
                "High-quality bronze bar", "High-quality bronze dagger", "High-quality bronze sword", "Finished bronze dagger",
                "Finished bronze sword", "Ornamental platebody", "Ornamental chainbody", "Shop sign", "Gofannon amulet", "Broken anvil amulet"};
        int[] ids = {ORE_BAG, MAP, DIARY, HQ_TIN, HQ_COPPER, HQ_BAR, HQ_DAGGER, HQ_SWORD, FIN_DAGGER, FIN_SWORD,
                ORN_PLATEBODY, ORN_CHAINBODY, SHOP_SIGN, GOFANNON, BROKEN_AMULET};
        for (int i = 0; i < ids.length; i++)
            if (!names[i].equals(ItemDefinitions.getItemDefinitions(ids[i]).getName()))
                throw new IllegalStateException("What's Mine is Yours item changed " + ids[i]);
    }
}
