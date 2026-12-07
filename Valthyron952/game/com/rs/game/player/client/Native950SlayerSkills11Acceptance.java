package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS11 slayer acceptance (28 Sep 2026): the RS3-wiki authenticity pass in a disposable 950 world.
 *
 * <ol>
 *   <li>Families the masters assign that no creature could be fought before this pass (green dragons, rock slugs,
 *       jungle strykewyrms) are assigned and killed through the real native combat path; each kill pays exactly the
 *       wiki Slayer XP ({{Infobox Monster}} slayxp) and credits the task.</li>
 *   <li>Slayer Rewards Buy/Learn: exact point debits, items granted, level gates, persistence (tag 120) across a
 *       save round-trip; assignment toggles and the ice strykewyrm fire-cape/technique requirement.</li>
 *   <li>Slayer helmet assembly, the full helmet, the reinforced upgrade (100 points, re-upgrade 10) and its wiki
 *       passive (13% accuracy on task).</li>
 *   <li>Ring of slaying Rub teleport with a charge used; the wiki |slayercat= task credit (onyx dragons) and the
 *       authored Slayer placements (Beastmaster's hounds) feed the master pool.</li>
 * </ol>
 * Fails on master 9158f99: no green dragon / rock slug / strykewyrm combat rows, no rewards, no helmet line.
 */
public final class Native950SlayerSkills11Acceptance {
    private static int checks, ticks;
    private static final int MAZCHNA = 8464, KURADAL = 9085, GREEN_DRAGON = 941, ROCK_SLUG = 1631, JUNGLE_MOUND = 9466,
            JUNGLE_WYRM = 9467, GREEN_DRAGONS = 24, ROCKSLUGS = 51, JUNGLE_WYRMS = 103, AQUANITES = 95, ICE_WYRMS = 105;
    private Native950SlayerSkills11Acceptance() { }

    public static void main(String[] args) throws Exception {
        try {
            require(args.length == 1, "Usage: Native950SlayerSkills11Acceptance <950-flat-cache-directory>");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            Native950World world = Native950World.getInstance();
            world.execute(() -> { run(); return null; }).get(300, TimeUnit.SECONDS);
            require(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler failure");
            System.out.println("PASS Native950SlayerSkills11Acceptance: " + checks + " checks, " + ticks
                    + " combat ticks: previously unkillable families killed with exact wiki Slayer XP, Slayer Rewards Buy/Learn"
                    + " with exact debits and tag-120 persistence, helmet assembly + upgrade line, ring of slaying teleport,"
                    + " wiki task credit and authored Slayer placements.");
            System.exit(0);
        } catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
    }

    private static void run() throws Exception {
        require(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(), "Fresh disposable JVM required");
        NPCCombatDefinitionsDataParser.init(); NPCStatsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
        // The legacy spawns.json rows (strykewyrm mounds, dragons) are shipped content the Slayer pool indexes.
        if (com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser.native947SpawnRegions() == 0)
            com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser.init();
        Native950Slayer.verifyCacheBindings();
        Native950NativeCombatRows.verifyCacheBindings();
        Native950SlayerSpawns.verifyCacheBindings();

        // --- tables: wiki values the pass authored ------------------------------------------------
        xp(GREEN_DRAGON, 68.6, 1); xp(ROCK_SLUG, 34.6, 20); xp(JUNGLE_WYRM, 249.8, 73);
        xp(1604, 109.4, 60);            // Aberrant spectre: was level 1 / 0 XP before the refresh
        xp(32221, 118.8, 43);           // Beastmaster's hound, new in cache 2721
        require(Native950SlayerTaskCredit.credits(137, 24171) && Native950SlayerTaskCredit.credits(182, 28781)
                && !Native950SlayerTaskCredit.credits(137, 24172), "Wiki |slayercat= credit rows (onyx 137, abyssal beast 182)");
        Set<Integer> pool = Native950PlacedCreatureIndex.populatedCategories(120);
        for (int family : new int[] {GREEN_DRAGONS, ROCKSLUGS, JUNGLE_WYRMS, 137, 182, 194, 59, 123, 139})
            require(pool.contains(family), "Family " + family + " is not placed-and-admitted: " + family);
        boolean hound = false;
        for (Native950SlayerSpawns.Spawn s : Native950SlayerSpawns.spawns()) hound |= s.npcId == 32221;
        require(hound, "Beastmaster's hounds are not placed");

        WorldTile masterTile = new WorldTile(3219, 3258, 0);
        World.getRegion(masterTile.getRegionId(), true);
        WorldTile playerTile = new WorldTile(3218, 3258, 0);
        EmbeddedChannel channel = channel(), restoredChannel = channel();
        NPC master = NPC.createNative950(MAZCHNA, masterTile, 1);
        NPC kuradal = null, dragon = null, slug = null, mound = null;
        Player player = null;
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        combat.rollsForTest(new Native950MeleeCombat.Rolls() {
            public boolean accurate(long attack, long defence) { return true; }
            public int damage(int maximum) { return maximum; }
        });
        try {
            World.addNative950Npc(master); World.updateEntityRegion(master);
            player = Player.createNative950("slayer11", playerTile, channel);
            player.setActive(true); World.addNative950Player(player, 1); World.updateEntityRegion(player); player.loadMapRegions();
            Native950World.installVarpSink(player);
            Native950Skilling.attach(player, new Native950Containers(player, new Native950ItemCatalog(new java.util.ArrayList<>(), id -> Native950CacheItems.entry(id))));
            player.setNative950Dialogues(new Native950Dialogues(player, channel, () -> {}));
            for (int skill : new int[] {Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.HITPOINTS, Skills.RANGE, Skills.MAGIC, Skills.PRAYER})
                set(player, skill, 99);
            set(player, Skills.SLAYER, 99); set(player, Skills.CRAFTING, 60);
            player.setHitpoints(9900);
            combat.attach(player);
            int talk = option(master, "Talk-to", "Talk to");
            require(talk > 0, "Mazchna has no Talk-to option");

            // --- 1a. green dragons: assigned by Mazchna through the dialogue, killed natively -------------
            Native950Slayer.rollSource = pin(player, Native950Slayer.master(MAZCHNA), GREEN_DRAGONS);
            try {
                Native950Slayer.interact(player, master, talk);
                player.getDialogueManager().continueDialogue(1188, 8); // "I need an assignment."
            } finally { Native950Slayer.rollSource = null; }
            require(player.getNative950Slayer().categoryId() == GREEN_DRAGONS, "Mazchna did not assign green dragons");
            int remaining = player.getNative950Slayer().remaining();
            // Module:Slayer assignments/Mazchna: Green dragons 35-55.
            require(remaining >= 35 && remaining <= 55, "Mazchna green dragon amount outside 35-55: " + remaining);
            player.getDialogueManager().continueDialogue(1186, 8); drain(channel);
            dragon = spawn(GREEN_DRAGON, freeTile(4, masterTile, playerTile), combat);
            killFor(player, dragon, combat, channel, 68.6, remaining - 1);

            // --- 1b. rock slugs: need a bag of salt carried (finishing item), then pay 34.6 ----------------
            player.getNative950Slayer().set(ROCKSLUGS, MAZCHNA, 60);
            slug = spawn(ROCK_SLUG, freeTile(1, masterTile, playerTile, dragon), combat);
            double before = slayerXp(player);
            standBeside(player, slug);
            require(combat.attack(player, slug) == null, "Rock slug attack refused");
            // SKILLS11P2 slayer: [[Rock slug]] "can only be successfully killed with a bag of salt" - without one it
            // no longer dies (pass 1 let it die uncredited); the bag of salt is USED on it (Native950SlayerFinishingBlows).
            for (int i = 0; i < 300 && slug.getHitpoints() > 1; i++) tick(combat, player, slug, channel);
            require(!slug.isDead() && slug.getHitpoints() == 1 && slayerXp(player) == before && player.getNative950Slayer().remaining() == 60,
                    "A rock slug without a bag of salt died or was credited");
            player.getInventory().addItem(4161, 1); // Bag of salt
            Native950SlayerFinishingBlows.useItem(player, slug, player.getInventory().getItems().getThisItemSlot(4161), 4161);
            require(slug.isDead() && Math.abs(slayerXp(player) - before - 34.6) < 1e-6 && player.getNative950Slayer().remaining() == 59,
                    "A salted rock slug did not die for 34.6 Slayer XP and one kill");

            // --- 1c. jungle strykewyrm: Investigate the mound, the wyrm emerges and dies to the investigator --
            player.getNative950Slayer().set(JUNGLE_WYRMS, 1598, 90);
            mound = NPC.createNative950(JUNGLE_MOUND, freeTile(3, masterTile, playerTile, dragon, slug), 3);
            World.addNative950Npc(mound); World.updateEntityRegion(mound);
            int investigate = option(mound, "Investigate");
            require(investigate > 0 && Native950Slayer.handles(mound, investigate), "Mound Investigate is not routed");
            set(player, Skills.SLAYER, 72);
            Native950Slayer.interact(player, mound, investigate);
            require(Native950SlayerStrykewyrms.wyrmOf(player) == null, "A strykewyrm emerged below Slayer 73");
            set(player, Skills.SLAYER, 99);
            standBeside(player, mound);
            String emerged = Native950SlayerStrykewyrms.investigate(player, mound);
            NPC wyrm = Native950SlayerStrykewyrms.wyrmOf(player);
            require(emerged == null && wyrm != null && wyrm.getId() == JUNGLE_WYRM && combat.supports(wyrm),
                    "The jungle strykewyrm did not emerge: " + emerged);
            Native950Slayer.interact(player, mound, investigate);
            require(Native950SlayerStrykewyrms.wyrmOf(player) == wyrm, "A second strykewyrm emerged for the same player");
            killFor(player, wyrm, combat, channel, 249.8, 89);

            // --- 2. Slayer Rewards: Learn / Buy with exact debits -------------------------------------
            standBeside(player, master);
            points(player, 5000);
            require(Native950SlayerRewards.learn(player, master, Native950SlayerRewards.Learn.AQUANITES).contains("50 Slayer points")
                    && points(player) == 4950, "Aquanite toggle is not 50 points");
            require(Native950SlayerRewards.learn(player, master, Native950SlayerRewards.Learn.AQUANITES).contains("already")
                    && points(player) == 4950, "A learned toggle was charged twice");
            require(Native950SlayerRewards.learn(player, master, Native950SlayerRewards.Learn.HELM_CRAFTING).contains("400")
                    && points(player) == 4550, "Helm crafting is not 400 points");
            require(Native950SlayerRewards.learn(player, master, Native950SlayerRewards.Learn.QUICK_BLOWS).contains("400")
                    && points(player) == 4150, "Quicker killing blows is not 400 points");
            set(player, Skills.SLAYER, 92);
            require(Native950SlayerRewards.learn(player, master, Native950SlayerRewards.Learn.ICE_WYRM).contains("93")
                    && points(player) == 4150, "The ice strykewyrm technique ignored its Slayer 93 requirement");
            set(player, Skills.SLAYER, 99);
            require(Native950SlayerRewards.learn(player, master, Native950SlayerRewards.Learn.ICE_WYRM).contains("2000")
                    && points(player) == 2150, "The ice strykewyrm technique is not 2,000 points");
            // Buy: ring of slaying 75; broad arrows 35 for 250 at Slayer 35+.
            String bought = Native950SlayerRewards.buy(player, master, Native950SlayerRewards.Buy.RING_OF_SLAYING);
            require(bought.contains("75") && points(player) == 2075 && player.getInventory().containsItem(13281, 1),
                    "Ring of slaying purchase: " + bought + " points=" + points(player));
            require(Native950SlayerRewards.buy(player, master, Native950SlayerRewards.Buy.BROAD_ARROWS).contains("250")
                    && points(player) == 2040 && player.getInventory().getAmountOf(4160) == 250, "Broad arrows purchase");
            require(Native950SlayerRewards.bundle(1) == 50 && Native950SlayerRewards.bundle(5) == 100 && Native950SlayerRewards.bundle(34) == 200,
                    "Level-scaled Buy bundle sizes");
            // The dialogue route: Talk-to -> Rewards -> More rewards -> Buy, Learn and helmet upgrades.
            Native950Slayer.interact(player, master, talk);
            player.getDialogueManager().continueDialogue(1188, 18);
            player.getDialogueManager().continueDialogue(1188, 28);
            player.getDialogueManager().continueDialogue(1188, 28);
            require(player.getDialogueManager().getDialogue() instanceof Native950SlayerRewardsDialogue, "Rewards dialogue not reachable");
            player.getDialogueManager().continueDialogue(1188, 8);  // Buy items.
            player.getDialogueManager().continueDialogue(1188, 18); // runes for Slayer Dart
            player.getDialogueManager().continueDialogue(1188, 13); // decline
            require(points(player) == 2040, "A declined purchase moved points");
            player.getDialogueManager().finishDialogue(); drain(channel);

            // --- 2b. assignment requirements ------------------------------------------------------------
            kuradal = NPC.createNative950(KURADAL, freeTile(1, masterTile, playerTile, dragon, slug, mound), 1);
            Native950SlayerAssets.Master kuradalRow = Native950Slayer.master(KURADAL);
            Native950SlayerRequirements.questSource = name -> true;
            try {
                require(!Native950SlayerRequirements.locked(player, kuradalRow).contains(AQUANITES), "Unlocked aquanites stayed locked");
                require(!Native950SlayerRequirements.locked(player, kuradalRow).contains(ICE_WYRMS), "The ice wyrm technique did not open ice strykewyrms");
                Native950SlayerRewards.set(player, Native950SlayerRewards.Learn.ICE_WYRM, false);
                require(Native950SlayerRequirements.locked(player, kuradalRow).contains(ICE_WYRMS), "Ice strykewyrms rolled without a fire cape");
                player.getInventory().addItem(6570, 1); // Fire cape
                require(!Native950SlayerRequirements.locked(player, kuradalRow).contains(ICE_WYRMS), "A carried fire cape did not open ice strykewyrms");
                player.getInventory().deleteItem(6570, 1);
                Native950SlayerRewards.set(player, Native950SlayerRewards.Learn.ICE_WYRM, true);
                require(Native950SlayerRewards.toggleOff(player, master, Native950SlayerRewards.Learn.AQUANITES).contains("no longer")
                        && Native950SlayerRequirements.locked(player, kuradalRow).contains(AQUANITES) && points(player) == 2040,
                        "Toggling aquanites off is not free / does not lock the row");
                require(Native950SlayerRequirements.row(7780, AQUANITES) == null, "Sumona's aquanites must not need the toggle");
            } finally { Native950SlayerRequirements.questSource = null; }

            // --- 3. helmet assembly, full helmet, upgrade -------------------------------------------------
            for (int id : Native950SlayerHelmetCrafting.HELMET_PARTS) player.getInventory().addItem(id, 1);
            require(Native950SlayerHelmetCrafting.combine(player, 4551, 8921) && player.getInventory().containsItem(13263, 1)
                    && !player.getInventory().containsItem(4168, 1), "Slayer helmet assembly");
            player.getInventory().addItem(15488, 1); player.getInventory().addItem(15490, 1);
            require(Native950SlayerHelmetCrafting.combine(player, 15488, 13263) && player.getInventory().containsItem(15492, 1),
                    "Full slayer helmet assembly");
            player.getInventory().deleteItem(15492, 1);
            player.getEquipment().getItems().set(Equipment.SLOT_HAT, new Item(15492, 1));
            player.getNative950Slayer().set(GREEN_DRAGONS, MAZCHNA, 40);
            require(Native950SlayerHelmet.accuracy(player, GREEN_DRAGON, Native950CombatStyles.MAGIC) == 1.125, "Full helmet 12.5%");
            require(Native950SlayerRewards.nextTier(player) == 1 && Native950SlayerRewards.upgradeCost(player, 1) == 100, "Tier 1 price");
            require(Native950SlayerRewards.upgradeHelmet(player, master).contains("100") && points(player) == 1940
                    && player.getEquipment().getItem(Equipment.SLOT_HAT).getId() == 30656, "Reinforced upgrade");
            require(Native950SlayerHelmet.accuracy(player, GREEN_DRAGON, Native950CombatStyles.MELEE) == 1.13
                    && Native950SlayerHelmet.damage(player, GREEN_DRAGON, Native950CombatStyles.MELEE, 1000, false, 1) == 1080,
                    "Reinforced helmet wiki passive 13% / 8%");
            player.getEquipment().getItems().set(Equipment.SLOT_HAT, new Item(15492, 1));
            require(Native950SlayerRewards.upgradeCost(player, 1) == 10, "Re-upgrade is not 10% of the price");
            require(Native950SlayerRewards.nextTier(player) == 1, "Next tier after reset");

            // --- 4. persistence of tag 120 --------------------------------------------------------------
            int[] empty = new int[28]; Arrays.fill(empty, -1);
            Native950Save base = new Native950Save("slayer11", 3218, 3258, 0, empty, new int[28], new int[0], new int[0]);
            Path folder = Files.createTempDirectory("native950-slayer11-acceptance-");
            Native950SaveStore store = new Native950SaveStore(folder);
            store.save(Native950PlayerBinder.capture(player, base, 4321L));
            Player restored = Player.createNative950("slayer11", playerTile, restoredChannel);
            Native950PlayerBinder.restore(restored, store.load("slayer11"));
            require(Native950SlayerRewards.learned(restored, Native950SlayerRewards.Learn.HELM_CRAFTING)
                    && Native950SlayerRewards.learned(restored, Native950SlayerRewards.Learn.QUICK_BLOWS)
                    && Native950SlayerRewards.learned(restored, Native950SlayerRewards.Learn.ICE_WYRM)
                    && Native950SlayerRewards.learned(restored, Native950SlayerRewards.Learn.HELM_T1)
                    && !Native950SlayerRewards.learned(restored, Native950SlayerRewards.Learn.AQUANITES),
                    "Slayer Rewards unlocks did not survive the save");
            require(restored.getNative950Slayer().points() == 1940, "Slayer points did not survive the save");
            require(!Native950SlayerRewards.validSaved(new byte[] {2, 0, 0, 0, 0, 0, 0, 0, 0}) && !Native950SlayerRewards.validSaved(new byte[3]),
                    "A corrupt tag-120 field must be dropped");

            // --- 5. ring of slaying Rub -> teleport, one charge used ------------------------------------
            require(Native950Slayer.handlesItem(13281, "Rub") && Native950Slayer.handlesItem(9786, "Teleport"), "Ring/cape options not routed");
            player.setAttackedByDelay(0); // out of combat (the wyrm fight above)
            require(Native950SlayerTeleports.ringTeleport(player, 1), "Ring teleport refused");
            require(player.getInventory().containsItem(13282, 1) && !player.getInventory().containsItem(13281, 1), "Ring charge not used");
            require(player.getNextWorldTile() != null && Math.abs(player.getNextWorldTile().getX() - 3420) <= 8
                    && Math.abs(player.getNextWorldTile().getY() - 3525) <= 8, "Ring did not teleport to the Slayer Tower");
            drain(channel); drain(restoredChannel);
        } finally {
            if (player != null) { combat.detach(player); World.removeNative950Player(player); }
            combat.rollsForTest(null);
            for (NPC n : new NPC[] {dragon, slug, mound, kuradal, master}) if (n != null && !n.hasFinished()) World.removeNative950Npc(n);
            channel.finishAndReleaseAll(); restoredChannel.finishAndReleaseAll();
        }
    }

    private static void xp(int npcId, double wikiXp, int level) {
        Native950SlayerAssets.Monster m = Native950SlayerAssets.monster(npcId);
        require(m != null && Math.abs(m.baseXp() - wikiXp) < 1e-9 && m.slayerLevel == level,
                "Wiki Slayer XP/level for " + npcId + ": " + (m == null ? null : m.baseXp() + "/" + m.slayerLevel));
    }
    private static void killFor(Player player, NPC npc, Native950MeleeCombat combat, EmbeddedChannel channel, double wikiXp, int left) {
        double before = slayerXp(player);
        player.setHitpoints(9900);
        require(combat.supports(npc), "No native combat for " + npc.getId());
        standBeside(player, npc);
        String refusal = combat.attack(player, npc);
        require(refusal == null, "Attack on " + npc.getId() + " refused: " + refusal);
        for (int i = 0; i < 400 && !npc.isDead(); i++) { tick(combat, player, npc, channel); if (player.getHitpoints() < 3000) player.setHitpoints(9900); }
        require(npc.isDead(), "Native encounter with " + npc.getId() + " did not end in a death");
        require(Math.abs(slayerXp(player) - before - wikiXp) < 1e-6,
                "Kill of " + npc.getId() + " paid " + (slayerXp(player) - before) + " Slayer XP, the wiki says " + wikiXp);
        require(player.getNative950Slayer().remaining() == left, "Kill of " + npc.getId() + " did not credit the task once");
    }
    /** Moves the player onto a free tile touching the creature's footprint (melee reach). */
    private static void standBeside(Player player, NPC npc) {
        int size = Math.max(1, npc.getSize());
        for (int x = npc.getX() - 1; x <= npc.getX() + size; x++)
            for (int y = npc.getY() - 1; y <= npc.getY() + size; y++) {
                boolean edge = x == npc.getX() - 1 || x == npc.getX() + size || y == npc.getY() - 1 || y == npc.getY() + size;
                boolean corner = (x == npc.getX() - 1 || x == npc.getX() + size) && (y == npc.getY() - 1 || y == npc.getY() + size);
                if (!edge || corner || !World.isFloorFree(0, x, y, 1)) continue;
                player.setNextWorldTile(new WorldTile(x, y, 0)); player.processMovement(); player.resetMasks();
                player.processMovement(); player.resetMasks(); // a second tick clears the teleported flag
                return;
            }
        throw new IllegalStateException("No free tile beside " + npc.getId());
    }
    private static NPC spawn(int id, WorldTile tile, Native950MeleeCombat combat) {
        NPC npc = NPC.createNative950(id, tile, com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(id).size);
        World.addNative950Npc(npc); World.updateEntityRegion(npc); combat.register(npc);
        require(combat.supports(npc), "Creature " + id + " has no native combat profile");
        return npc;
    }
    private static java.util.function.IntUnaryOperator pin(Player player, Native950SlayerAssets.Master master, int family) {
        int slayer = player.getSkills().getLevelForXp(Skills.SLAYER);
        int offset = -1, weight = 0;
        for (Native950SlayerAssets.Assignment row : Native950Slayer.eligible(master, slayer, player.getSkills().getCombatLevelWithSummoning(),
                Native950Slayer.pool(player, master, slayer), player.getNative950Slayer().blockedSet())) {
            if (row.categoryId == family) offset = weight;
            weight += row.weight;
        }
        require(offset >= 0, "Master " + master.name + " cannot roll family " + family);
        final int pinned = offset; final int[] draws = {0};
        return bound -> draws[0]++ < 2 ? pinned : bound / 2;
    }
    private static int option(NPC npc, String... labels) {
        for (int o = 1; o <= 5; o++) for (String l : labels) if (l.equalsIgnoreCase(npc.getNative950MenuOption(o))) return o;
        return -1;
    }
    private static void points(Player p, int n) {
        Map<String, Integer> s = new LinkedHashMap<>(); p.getNative950Slayer().writeSettings(s);
        s.put(Native950Slayer.POINTS, n); p.getNative950Slayer().restore(s);
    }
    private static int points(Player p) { return p.getNative950Slayer().points(); }
    private static double slayerXp(Player p) { return p.getSkills().getXp(Skills.SLAYER); }
    private static void set(Player p, int skill, int level) {
        p.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level));
        p.getSkills().setLevelWithoutRefresh(skill, level);
    }
    private static WorldTile freeTile(int size, Object... occupied) {
        for (int y = 3240; y <= 3262; y++)
            for (int x = 3195; x <= 3258; x++) {
                if (!World.isFloorFree(0, x, y, size)) continue;
                boolean clash = false;
                for (Object o : occupied) {
                    if (o == null) continue;
                    WorldTile t = (WorldTile) o;
                    if (Math.abs(t.getX() - x) <= size + 4 && Math.abs(t.getY() - y) <= size + 4) clash = true;
                }
                if (!clash) return new WorldTile(x, y, 0);
            }
        throw new IllegalStateException("No free " + size + "x" + size + " block in the loaded region");
    }
    private static void tick(Native950MeleeCombat combat, Player player, NPC npc, EmbeddedChannel channel) {
        ticks++; combat.beforeMovement(); player.processMovement(); npc.processNative950Movement(); combat.afterMovement();
        player.resetMasks(); npc.resetMasks(); drain(channel);
    }
    private static EmbeddedChannel channel() {
        return new EmbeddedChannel(new Native950GameTransport(new Native950Isaac(new int[] {9, 5, 0, 8}),
                new Native950Isaac(new int[] {59, 55, 50, 58}), Thread.currentThread()));
    }
    private static void drain(EmbeddedChannel channel) {
        channel.flush(); channel.runPendingTasks(); Object message;
        while ((message = channel.readOutbound()) != null) ReferenceCountUtil.release(message);
        channel.checkException();
    }
    private static void require(boolean value, String message) { checks++; if (!value) throw new IllegalStateException(message); }
}
