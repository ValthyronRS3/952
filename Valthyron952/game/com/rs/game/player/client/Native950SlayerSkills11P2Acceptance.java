package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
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

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS11P2 slayer acceptance (29 Sep 2026): the second RS3-wiki pass in a disposable 950 world, real native combat
 * ticks, rolls pinned.
 * <ol>
 *   <li>[[Mandrith]] ignores the block and prefer lists (other masters honour them).</li>
 *   <li>Finishing blows (Native950SlayerFinishingBlows, the shared capability): a rock slug stays alive at its last unit
 *       without a bag of salt; a bag used too early is used up for nothing; used at the threshold it kills and credits
 *       exactly 34.6 Slayer XP; with Quicker killing blows the slug dies at 0 and the carried bag is spent. Gargoyle
 *       "Smash" with a rock hammer (197.4 XP, hammer kept); fungicide spray loses a charge, an empty spray refuses;
 *       an ice cooler used too early is lost; abyssal beasts/lords count 2/5 on an abyssal demon task.</li>
 *   <li>Newly killable families: Stronghold of Security / Burthorpe Slayer Cave placements in the master pool; a
 *       minotaur fought and credited with exactly 16.6 Slayer XP; a mogre lured from the Mudskipper Point fishing spot
 *       with a fishing explosive, fought and credited with exactly 27 Slayer XP.</li>
 *   <li>Slayer masks (kill count, extra XP, helm at 100 kills, 12.5% on task, forced task once per day).</li>
 *   <li>Slayer master cape 20% task choice; Kuradal's Slayer cape sale (99,000 / 92,000 with charos (a)); ferocious ring
 *       teleports; rings of slaying / ferocious rings fused into a full slayer helmet (f).</li>
 *   <li>Pass-1 fixes: Seeker / Seething Pyrefiend Slayer levels, empty spray, ring of slaying last-charge text,
 *       ring of slaying crafting gated on the Learn unlock.</li>
 * </ol>
 * Fails on master f15ca7d: Mandrith honours the lists, a slug dies without salt, no finishing-blow class, no SoS rows,
 * no mogres, no cape choice.
 */
public final class Native950SlayerSkills11P2Acceptance {
    private static int checks, ticks;
    private static final int MANDRITH = 6537, KURADAL = 9085, VANNAKA = 1597, MAZCHNA = 8464, CHAELDAR = 1598,
            ROCK_SLUG = 1631, GARGOYLE = 1610, ZYGOMITE = 3346, DESERT_LIZARD = 2804, MINOTAUR = 4404, MOGRE = 114;
    private Native950SlayerSkills11P2Acceptance() { }

    public static void main(String[] args) throws Exception {
        try {
            require(args.length == 1, "Usage: Native950SlayerSkills11P2Acceptance <950-flat-cache-directory>");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            Native950World world = Native950World.getInstance();
            world.execute(() -> { run(); return null; }).get(300, TimeUnit.SECONDS);
            require(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler failure");
            System.out.println("PASS Native950SlayerSkills11P2Acceptance: " + checks + " checks, " + ticks
                    + " combat ticks: Mandrith ignores block/prefer, finishing blows + Quicker killing blows, SoS/cave/mogre"
                    + " families killed for exact wiki Slayer XP, Slayer masks, master cape choice, Slayer cape sale, ferocious ring,"
                    + " ring fusing, pass-1 fixes.");
            System.exit(0);
        } catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
    }

    private static void run() throws Exception {
        require(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(), "Fresh disposable JVM required");
        NPCCombatDefinitionsDataParser.init(); NPCStatsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
        if (com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser.native947SpawnRegions() == 0)
            com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser.init();
        Native950Slayer.verifyCacheBindings();
        Native950NativeCombatRows.verifyCacheBindings();
        Native950SlayerSpawns.verifyCacheBindings();

        // --- 5. tables / pass-1 fixes (no world needed) ---------------------------------------------------
        levelXp(10701, 71, 0); levelXp(29274, 30, 0);                   // wiki infobox slaylvl (was 1)
        levelXp(MINOTAUR, 1, 16.6); levelXp(4406, 1, 46.4); levelXp(4389, 1, 50); levelXp(4397, 1, 74.5);
        levelXp(8645, 1, 70.8); levelXp(14849, 1, 19.4); levelXp(MOGRE, 32, 27);
        Native950SlayerAssets.Gear zyg = Native950SlayerAssets.gear(74);
        for (int id : zyg.finishing) require(id != Native950SlayerFinishingBlows.SPRAY_EMPTY, "An empty fungicide spray is still a finishing item");
        require(Native950SlayerTeleports.LAST_CHARGE.equals("The ring collapses into a Slayer gem, which you stow in your pack."),
                "Ring of slaying last-charge text is not the wiki's");
        require(Native950SlayerFinishingBlows.ROCK_SLUG.threshold(4050) == 607 && Native950SlayerFinishingBlows.DESERT_LIZARD.threshold(3600) == 30
                && Native950SlayerFinishingBlows.GARGOYLE.threshold(6700) == 1049 && Native950SlayerFinishingBlows.ZYGOMITE.threshold(3600) == 350,
                "Finishing thresholds are not the creature pages' 607 / 30 / below 1,050 / 350");
        require(Native950Slayer.taskCount(180, 28781) == 2 && Native950Slayer.taskCount(174, 29353) == 5
                && Native950Slayer.taskCount(183, 28783) == 1 && Native950Slayer.taskCount(182, 28781) == 1
                && Native950Slayer.taskCount(180, 1615) == 1, "Abyssal beast/lord task counts (2 / 5 / 1 on their own task)");
        Set<Integer> pool = Native950PlacedCreatureIndex.populatedCategories(120);
        for (int family : new int[] {64, 67, 76, 77, 78, 111})
            require(pool.contains(family), "Family " + family + " is not placed-and-admitted");
        int sos = 0, cave = 0;
        for (Native950SlayerSpawns.Spawn s : Native950SlayerSpawns.spawns()) {
            if (s.npcId == MINOTAUR && s.x >= 1856 && s.x < 1920 && s.y >= 5184 && s.y < 5248) sos++;
            if (s.npcId == 14849 && s.x >= 2176 && s.x < 2240 && s.y >= 4480 && s.y < 4544) cave++;
        }
        require(sos >= 10 && cave >= 10, "Stronghold of Security / Burthorpe Slayer Cave placements missing: " + sos + "/" + cave);

        // --- 1. Mandrith ignores the block and prefer lists ------------------------------------------------
        Native950SlayerAssets.Master mandrith = Native950Slayer.master(MANDRITH), kuradal = Native950Slayer.master(KURADAL);
        require(mandrith != null && kuradal != null, "Mandrith / Kuradal rows missing");
        List<Native950SlayerAssets.Assignment> open = Native950Slayer.eligible(mandrith, 120, 138, pool, Collections.<Integer>emptySet());
        require(open.size() >= 2, "Mandrith has fewer than two assignable rows: " + open.size());
        Native950SlayerAssets.Assignment firstRow = open.get(0), secondRow = open.get(1);
        Native950Slayer.State state = new Native950Slayer.State();
        state.restoreLists(new int[] {firstRow.categoryId}, new int[0], 0, false);
        require(Native950Slayer.assign(state, mandrith, 120, 138, pool, bound -> 0) && state.categoryId() == firstRow.categoryId,
                "Mandrith did not assign a blocked task (wiki: he ignores the block list)");
        Native950SlayerAssets.Master other = kuradal;
        List<Native950SlayerAssets.Assignment> kRows = Native950Slayer.eligible(other, 120, 138, pool, Collections.<Integer>emptySet());
        Native950Slayer.State kState = new Native950Slayer.State();
        kState.restoreLists(new int[] {kRows.get(0).categoryId}, new int[0], 0, false);
        require(Native950Slayer.assign(kState, other, 120, 138, pool, bound -> 0) && kState.categoryId() != kRows.get(0).categoryId,
                "Kuradal assigned a blocked task");
        // Prefer: first draw = row 0 (not preferred), second draw = row 1 (preferred). Mandrith keeps row 0.
        int secondOffset = firstRow.weight;
        Native950Slayer.State pState = new Native950Slayer.State();
        pState.restoreLists(new int[0], new int[] {secondRow.categoryId}, 0, false);
        int[] draw = {0};
        require(Native950Slayer.assign(pState, mandrith, 120, 138, pool, bound -> draw[0]++ == 1 ? secondOffset : 0)
                && pState.categoryId() == firstRow.categoryId, "Mandrith used the prefer list's second roll");

        WorldTile masterTile = new WorldTile(3219, 3258, 0);
        World.getRegion(masterTile.getRegionId(), true);
        WorldTile playerTile = new WorldTile(3218, 3258, 0);
        EmbeddedChannel channel = channel();
        NPC kuradalNpc = NPC.createNative950(KURADAL, masterTile, 1);
        List<NPC> spawned = new ArrayList<>();
        Player player = null;
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        combat.rollsForTest(new Native950MeleeCombat.Rolls() {
            public boolean accurate(long attack, long defence) { return true; }
            public int damage(int maximum) { return maximum; }
        });
        try {
            World.addNative950Npc(kuradalNpc); World.updateEntityRegion(kuradalNpc);
            player = Player.createNative950("slayer11p2", playerTile, channel);
            player.setActive(true); World.addNative950Player(player, 1); World.updateEntityRegion(player); player.loadMapRegions();
            Native950World.installVarpSink(player);
            Native950Skilling.attach(player, new Native950Containers(player, new Native950ItemCatalog(new ArrayList<>(), id -> Native950CacheItems.entry(id))));
            player.setNative950Dialogues(new Native950Dialogues(player, channel, () -> {}));
            for (int skill : new int[] {Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.HITPOINTS, Skills.RANGE, Skills.MAGIC, Skills.PRAYER})
                set(player, skill, 99);
            set(player, Skills.SLAYER, 99);
            player.setHitpoints(9900);
            combat.attach(player);

            // --- 2a. rock slug without salt: never below its last unit, no credit ---------------------------
            player.getNative950Slayer().set(51, MAZCHNA, 60);
            NPC slug = spawn(ROCK_SLUG, freeTile(1, masterTile, playerTile), combat); spawned.add(slug);
            double before = slayerXp(player);
            standBeside(player, slug);
            require(combat.attack(player, slug) == null, "Rock slug attack refused");
            for (int i = 0; i < 300 && slug.getHitpoints() > 1; i++) tick(combat, player, slug, channel);
            for (int i = 0; i < 10; i++) tick(combat, player, slug, channel);
            require(!slug.isDead() && slug.getHitpoints() == 1 && slayerXp(player) == before && remaining(player) == 60,
                    "A rock slug without a bag of salt died or was credited (hp " + slug.getHitpoints() + ")");
            // Rock slug "Salt" (cache op 3) without any salt: the wiki gear line, nothing happens.
            int salt = option(slug, "Salt");
            require(salt > 0 && Native950Slayer.handles(slug, salt), "Rock slug Salt option not routed");
            Native950Slayer.interact(player, slug, salt);
            require(!slug.isDead(), "Salt without a bag of salt killed the slug");
            // Salt used at the threshold: dies through the combat death path, exactly 34.6 XP, one kill.
            player.getInventory().addItem(Native950SlayerFinishingBlows.BAG_OF_SALT, 3);
            Native950Slayer.interact(player, slug, salt);
            require(slug.isDead() && Math.abs(slayerXp(player) - before - 34.6) < 1e-6 && remaining(player) == 59
                    && player.getInventory().getAmountOf(Native950SlayerFinishingBlows.BAG_OF_SALT) == 2,
                    "Salting a weakened rock slug did not kill it for 34.6 XP / one bag");
            // A bag used too early (full health) is used up and has no effect.
            NPC slug2 = spawn(1632, freeTile(1, masterTile, playerTile, slug), combat); spawned.add(slug2);
            standBeside(player, slug2);
            Native950SlayerFinishingBlows.useItem(player, slug2, player.getInventory().getItems().getThisItemSlot(4161), 4161);
            require(!slug2.isDead() && player.getInventory().getAmountOf(4161) == 1, "An early bag of salt was not wasted");
            // Quicker killing blows (400 points): with a bag carried the slug dies at 0 like a normal monster.
            Native950SlayerRewards.set(player, Native950SlayerRewards.Learn.QUICK_BLOWS, true);
            before = slayerXp(player);
            player.setHitpoints(9900);
            require(combat.attack(player, slug2) == null, "Second slug attack refused");
            for (int i = 0; i < 300 && !slug2.isDead(); i++) tick(combat, player, slug2, channel);
            require(slug2.isDead() && Math.abs(slayerXp(player) - before - 34.6) < 1e-6 && remaining(player) == 58
                    && player.getInventory().getAmountOf(4161) == 0, "Quicker killing blows did not let the slug die at 0 (bag spent)");
            Native950SlayerRewards.set(player, Native950SlayerRewards.Learn.QUICK_BLOWS, false);

            // --- 2b. gargoyle Smash with a rock hammer (kept) ---------------------------------------------
            player.getNative950Slayer().set(46, KURADAL, 150);
            player.getInventory().addItem(Native950SlayerFinishingBlows.ROCK_HAMMER, 1);
            NPC garg = spawn(GARGOYLE, freeTile(3, masterTile, playerTile, slug, slug2), combat); spawned.add(garg);
            fightToFloor(player, garg, combat, channel);
            int smash = option(garg, "Smash");
            require(smash > 0, "Gargoyle has no Smash option");
            before = slayerXp(player);
            Native950Slayer.interact(player, garg, smash);
            require(garg.isDead() && Math.abs(slayerXp(player) - before - 197.4) < 1e-6 && remaining(player) == 149
                    && player.getInventory().containsItem(4162, 1), "Gargoyle Smash did not kill for 197.4 XP / keep the hammer");

            // --- 2c. zygomite: fungicide spray charge; empty spray refused --------------------------------
            player.getNative950Slayer().set(74, CHAELDAR, 20);
            NPC zyg1 = spawn(ZYGOMITE, freeTile(1, masterTile, playerTile, slug, slug2, garg), combat); spawned.add(zyg1);
            fightToFloor(player, zyg1, combat, channel);
            player.getInventory().addItem(Native950SlayerFinishingBlows.SPRAY_EMPTY, 1);
            Native950SlayerFinishingBlows.useItem(player, zyg1, player.getInventory().getItems().getThisItemSlot(7431), 7431);
            require(!zyg1.isDead(), "An empty fungicide spray killed a zygomite");
            player.getInventory().addItem(Native950SlayerFinishingBlows.SPRAY_FULL, 1);
            before = slayerXp(player);
            Native950SlayerFinishingBlows.useItem(player, zyg1, player.getInventory().getItems().getThisItemSlot(7421), 7421);
            require(zyg1.isDead() && Math.abs(slayerXp(player) - before - 31) < 1e-6 && remaining(player) == 19
                    && player.getInventory().containsItem(7422, 1) && !player.getInventory().containsItem(7421, 1),
                    "Fungicide spray (10) did not kill the zygomite for 31 XP and drop to 9 charges");

            // --- 2d. desert lizard: ice cooler used too early is lost -----------------------------------
            NPC lizard = spawn(DESERT_LIZARD, freeTile(2, masterTile, playerTile, slug, slug2, garg, zyg1), combat); spawned.add(lizard);
            player.getInventory().addItem(Native950SlayerFinishingBlows.ICE_COOLER, 1);
            standBeside(player, lizard);
            Native950SlayerFinishingBlows.useItem(player, lizard, player.getInventory().getItems().getThisItemSlot(6696), 6696);
            require(!lizard.isDead() && !player.getInventory().containsItem(6696, 1), "An early ice cooler was not wasted");

            // --- 3a. minotaur (Stronghold of Security family), exact 16.6 XP -------------------------------
            player.getNative950Slayer().set(76, VANNAKA, 10);
            NPC mino = spawn(MINOTAUR, freeTile(1, masterTile, playerTile, slug, slug2, garg, zyg1, lizard), combat); spawned.add(mino);
            killFor(player, mino, combat, channel, 16.6, 9);

            // --- 3c. Slayer masks: kill count, extra Slayer XP = the creature's Slayer level, helm at 100 kills --------
            Native950SlayerMasks.Mask fingers = Native950SlayerMasks.byItem(27616);
            require(fingers != null && fingers.helmId == 27617 && fingers.slayerLevel == 5 && fingers.killsToUpgrade == 100
                    && fingers.rechargeDays == 1 && Native950SlayerMasks.masks().size() == 23, "Slayer mask table (wiki: 23 masks)");
            player.getEquipment().getItems().set(Equipment.SLOT_HAT, new Item(27616, 1));
            player.getNative950Slayer().clearTask();
            NPC hand = spawn(1648, freeTile(1, masterTile, playerTile, slug, slug2, garg, zyg1, lizard, mino), combat); spawned.add(hand);
            killFor(player, hand, combat, channel, 5, 0); // no task: only the mask's 5 XP
            require(Native950SlayerMasks.kills(player, fingers) == 1, "Mask kill count did not advance");
            Native950SlayerMasks.write(player, fingers, 99, Native950SlayerMasks.lastForceDay(player, fingers));
            for (int i = 0; i < 200 && hand.isDead(); i++) tick(combat, player, hand, channel);
            killFor(player, hand, combat, channel, 5, 0);
            require(Native950SlayerMasks.kills(player, fingers) == 100 && player.getEquipment().getItem(Equipment.SLOT_HAT).getId() == 27617,
                    "The mask did not become the Helm of the Dead Hand at 100 kills");
            for (int i = 0; i < 200 && hand.isDead(); i++) tick(combat, player, hand, channel);
            killFor(player, hand, combat, channel, 0, 0); // helm: no extra XP
            require(Native950SlayerMasks.kills(player, fingers) == 101, "The helm stopped counting kills");
            require(Native950Slayer.equipmentRefusal(player, 1612) == null, "The helm does not stand in for earmuffs (banshee)");
            // The 12.5% on-task boost: mask (not helm) on a crawling hand task.
            player.getEquipment().getItems().set(Equipment.SLOT_HAT, new Item(28692, 1)); // Mask of Granite
            player.getNative950Slayer().set(46, KURADAL, 100);
            require(Native950SlayerHelmet.accuracy(player, GARGOYLE, Native950CombatStyles.MELEE) == 1.125
                    && Native950SlayerHelmet.damage(player, GARGOYLE, Native950CombatStyles.MELEE, 1000, false, 1) == 1125,
                    "Mask of Granite 12.5% on a gargoyle task");
            require(Native950SlayerHelmet.accuracy(player, MINOTAUR, Native950CombatStyles.MELEE) == 1, "A mask boosted a creature off its family");
            player.getNative950Slayer().clearTask();
            player.getEquipment().getItems().set(Equipment.SLOT_HAT, null);

            // --- 4. master cape choice and Kuradal's cape sale -------------------------------------------
            standBeside(player, kuradalNpc);
            player.getNative950Slayer().clearTask();
            set(player, Skills.SLAYER, 99);
            player.getSkills().setXpWithoutRefresh(Skills.SLAYER, 104273167); // 120 (virtual)
            Native950SlayerRequirements.questSource = name -> true;
            try {
                player.getEquipment().getItems().set(Equipment.SLOT_CAPE, new Item(Native950SlayerCape.MASTER_CAPE, 1));
                Native950SlayerCape.rolls = bound -> 19; // inside the 20%
                List<Native950SlayerAssets.Assignment> choices = Native950SlayerCape.choices(player, kuradalNpc);
                require(choices.size() >= 2, "Master cape choice list is empty");
                for (int i = 1; i < choices.size(); i++)
                    require(Native950Slayer.categoryLabel(choices.get(i - 1).categoryId).compareToIgnoreCase(Native950Slayer.categoryLabel(choices.get(i).categoryId)) <= 0,
                            "Master cape choices are not alphabetical");
                int talk = option(kuradalNpc, "Talk-to", "Talk to");
                Native950Slayer.interact(player, kuradalNpc, talk);
                player.getDialogueManager().continueDialogue(1188, 8); // "I need an assignment." -> the cape choice
                player.getDialogueManager().continueDialogue(1188, 8); // first (alphabetical) task
                require(player.getNative950Slayer().hasTask() && player.getNative950Slayer().categoryId() == choices.get(0).categoryId,
                        "The master cape choice did not assign the chosen task");
                player.getDialogueManager().finishDialogue(); drain(channel);
                player.getNative950Slayer().clearTask();
                Native950SlayerCape.rolls = bound -> 20; // outside the 20%
                require(!Native950SlayerCape.choiceRolled(player), "The cape choice fired outside 20%");
                player.getEquipment().getItems().set(Equipment.SLOT_CAPE, null);
                Native950SlayerCape.rolls = bound -> 0;
                require(!Native950SlayerCape.choiceRolled(player), "The cape choice fired without the master cape");
            } finally { Native950SlayerCape.rolls = null; Native950SlayerRequirements.questSource = null; }
            player.getInventory().addItem(995, 99000);
            String sale = Native950SlayerCape.buyCape(player);
            require(sale.contains("99,000") && player.getInventory().getAmountOf(995) == 0
                    && (player.getInventory().containsItem(9786, 1) || player.getInventory().containsItem(9787, 1))
                    && player.getInventory().containsItem(9788, 1), "Slayer cape sale: " + sale);
            player.getEquipment().getItems().set(Equipment.SLOT_RING, new Item(Native950SlayerCape.CHAROS_A, 1));
            require(Native950SlayerCape.price(player) == 92000, "Ring of charos (a) discount is not 92,000");
            player.getEquipment().getItems().set(Equipment.SLOT_RING, null);

            // --- 4b. ferocious ring teleports: Kuradal (a charge), Morvran only with the upgrade ------------------
            require(Native950Slayer.handlesItem(15398, "Rub") && Native950SlayerTeleports.handlesWorn(15398, "Kuradal")
                    && Native950SlayerTeleports.handlesWorn(15402, "Morvran"), "Ferocious ring options not routed");
            player.setAttackedByDelay(0);
            player.getEquipment().getItems().set(Equipment.SLOT_RING, new Item(15398, 1));
            require(!Native950SlayerTeleports.ferociousTeleport(player, 1) && player.getEquipment().getItem(Equipment.SLOT_RING).getId() == 15398,
                    "Morvran teleport without the ferocious ring upgrade");
            require(Native950SlayerTeleports.ferociousTeleport(player, 0) && player.getEquipment().getItem(Equipment.SLOT_RING).getId() == 15399
                    && player.getNextWorldTile() != null && player.getNextWorldTile().getPlane() == 1
                    && Math.abs(player.getNextWorldTile().getX() - 1689) <= 3 && Math.abs(player.getNextWorldTile().getY() - 5287) <= 3,
                    "Ferocious ring Kuradal teleport (charge 5 -> 4, Kuradal's Dungeon 1689,5287,1)");
            player.processMovement(); player.resetMasks(); player.processMovement(); player.resetMasks();
            player.setNextWorldTile(new WorldTile(kuradalNpc)); player.processMovement(); player.resetMasks(); player.processMovement(); player.resetMasks();
            player.getEquipment().getItems().set(Equipment.SLOT_RING, null);

            // --- 4c. Mask of Granite forces a gargoyle task at Kuradal once per day -------------------------------
            Native950SlayerRequirements.questSource = name -> true;
            try {
                player.getNative950Slayer().clearTask();
                player.getEquipment().getItems().set(Equipment.SLOT_HAT, new Item(28692, 1));
                Native950SlayerMasks.clock = () -> 20000L * 86400000L;
                boolean[] forced = {false};
                String msg = Native950SlayerMasks.force(player, kuradalNpc, forced);
                require(forced[0] && player.getNative950Slayer().categoryId() == 46, "Mask of Granite did not force gargoyles: " + msg);
                player.getNative950Slayer().clearTask();
                forced[0] = false;
                require(Native950SlayerMasks.force(player, kuradalNpc, forced) == null && !forced[0], "The mask forced twice in one day");
                Native950SlayerMasks.clock = () -> 20001L * 86400000L;
                require(Native950SlayerMasks.force(player, kuradalNpc, forced) != null && forced[0], "The mask did not recharge after a day");
                player.getNative950Slayer().clearTask();
                player.getEquipment().getItems().set(Equipment.SLOT_HAT, new Item(27616, 1)); // crawling hands: not Kuradal's
                forced[0] = false;
                msg = Native950SlayerMasks.force(player, kuradalNpc, forced);
                require(!forced[0] && msg != null && msg.contains("can give you"), "A mask at the wrong master was not pointed elsewhere: " + msg);
            } finally { Native950SlayerMasks.clock = null; Native950SlayerRequirements.questSource = null; }
            player.getEquipment().getItems().set(Equipment.SLOT_HAT, null);
            player.getNative950Slayer().clearTask();

            // --- 4d. ring fusing: ring of slaying (8) + ferocious ring (5) into a full slayer helmet -> (f) ----------
            player.getInventory().addItem(15492, 1); player.getInventory().addItem(13281, 1); player.getInventory().addItem(15398, 1);
            require(Native950SlayerHelmetCrafting.handlesPair(13281, 15492) && !Native950SlayerHelmetCrafting.combine(player, 13281, 15492)
                    && player.getInventory().containsItem(15492, 1), "Rings fused without the 500-point unlock");
            Native950SlayerRewards.set(player, Native950SlayerRewards.Learn.FUSE_RINGS, true);
            require(Native950SlayerHelmetCrafting.combine(player, 13281, 15492) && player.getInventory().containsItem(30641, 1)
                    && !player.getInventory().containsItem(13281, 1) && Native950SlayerHelmetFusing.charges(player)[0] == 8,
                    "Ring of slaying (8) did not fuse into a full slayer helmet (f) with 8 teleports");
            set(player, Skills.CRAFTING, 59);
            Native950SlayerRequirements.questSource = name -> true;
            try {
                require(!Native950SlayerHelmetCrafting.combine(player, 15398, 30641), "A ferocious ring fused below 60 Crafting");
                set(player, Skills.CRAFTING, 60);
                require(Native950SlayerHelmetCrafting.combine(player, 15398, 30641) && Native950SlayerHelmetFusing.charges(player)[1] == 5
                        && !player.getInventory().containsItem(15398, 1), "Ferocious ring (5) did not fuse (5 teleports)");
            } finally { Native950SlayerRequirements.questSource = null; }
            player.getInventory().addItem(30656, 1); player.getInventory().addItem(13285, 1);
            require(!Native950SlayerHelmetCrafting.combine(player, 13285, 30656) && player.getInventory().containsItem(30656, 1),
                    "A second fused helm was allowed (wiki: only one fused helm at a time)");
            player.setAttackedByDelay(0);
            require(Native950SlayerTeleports.handlesItem(30641, "Teleport options") && Native950SlayerHelmetFusing.teleport(player, true, 1)
                    && Native950SlayerHelmetFusing.charges(player)[0] == 7, "Fused helm ring of slaying teleport did not use a charge");
            player.processMovement(); player.resetMasks(); player.processMovement(); player.resetMasks();
            player.setNextWorldTile(new WorldTile(kuradalNpc)); player.processMovement(); player.resetMasks(); player.processMovement(); player.resetMasks();
            for (int id : new int[] {30641, 30656, 13285}) player.getInventory().deleteItem(id, 1);

            // --- 5b. ring of slaying crafting needs the Learn unlock ----------------------------------------
            java.util.function.Function<Player, String> ringGate = Native950SlayerRewards.craftingGate(Native950SlayerRewards.RING_BLING_UNLOCK);
            require(ringGate != null && ringGate.apply(player) != null, "Ring of slaying crafting is not gated on the unlock");
            Native950SlayerRewards.set(player, Native950SlayerRewards.Learn.RING_CRAFTING, true);
            require(ringGate.apply(player) == null, "The learned unlock did not open ring of slaying crafting");
            boolean gatedRow = false;
            for (Native950Production.Recipe r : Native950Crafting.recipes())
                if (r.produced()[0].getId() == 13281) gatedRow |= r.gated();
            require(gatedRow, "The ring of slaying Crafting row carries no gate");

            // --- 3b. mogre: fishing explosive on the Mudskipper Point ominous fishing spot ------------------
            WorldTile spotTile = new WorldTile(3005, 3117, 0);
            World.getRegion(spotTile.getRegionId(), true);
            WorldObject spot = null;
            for (int slot = 0; slot < 4 && spot == null; slot++) {
                WorldObject o = World.getRegion(spotTile.getRegionId(), true).getObjectWithSlot(0, 3005 & 63, 3117 & 63, slot);
                if (o != null && o.getId() == 10089) spot = o;
            }
            require(spot != null && Native950SlayerMogres.isSpot(spot) && Native950SlayerMogres.matches(spot, 97175),
                    "Ominous fishing spot 10089 not at 3005,3117");
            WorldTile shore = null;
            for (int r = 1; r <= 4 && shore == null; r++)
                for (int dx = -r; dx <= r && shore == null; dx++) for (int dy = -r; dy <= r && shore == null; dy++)
                    if (World.isFloorFree(0, 3005 + dx, 3117 + dy, 1) && World.isFloorFree(0, 3005 + dx + 1, 3117 + dy, 2))
                        shore = new WorldTile(3005 + dx, 3117 + dy, 0);
            require(shore != null, "No free shore tile by the fishing spot");
            player.setNextWorldTile(shore); player.processMovement(); player.resetMasks(); player.processMovement(); player.resetMasks();
            player.loadMapRegions();
            set(player, Skills.SLAYER, 31);
            player.getInventory().addItem(Native950SlayerMogres.FISHING_EXPLOSIVE, 2);
            require(Native950SlayerMogres.SCARED.equals(Native950SlayerMogres.lure(player, spot, 6664))
                    && player.getInventory().getAmountOf(6664) == 2, "The spot answered below Slayer 32");
            set(player, Skills.SLAYER, 99);
            player.getNative950Slayer().set(67, VANNAKA, 10);
            player.setHitpoints(9900);
            String lured = Native950SlayerMogres.lure(player, spot, 6664);
            NPC mogre = Native950SlayerMogres.mogreOf(player);
            require(lured == null && mogre != null && mogre.getId() == MOGRE && player.getInventory().getAmountOf(6664) == 1,
                    "No mogre came out of the water: " + lured);
            spawned.add(mogre);
            require(combat.attack(player, mogre) == null, "Mogre attack refused");
            before = slayerXp(player);
            for (int i = 0; i < 400 && !mogre.isDead(); i++) { tick(combat, player, mogre, channel); if (player.getHitpoints() < 3000) player.setHitpoints(9900); }
            require(mogre.isDead() && Math.abs(slayerXp(player) - before - 27) < 1e-6 && remaining(player) == 9,
                    "Mogre kill did not pay 27 Slayer XP / one kill: " + (slayerXp(player) - before));
            drain(channel);
        } finally {
            if (player != null) { combat.detach(player); World.removeNative950Player(player); }
            combat.rollsForTest(null);
            for (NPC n : spawned) if (n != null && !n.hasFinished()) World.removeNative950Npc(n);
            if (!kuradalNpc.hasFinished()) World.removeNative950Npc(kuradalNpc);
            channel.finishAndReleaseAll();
        }
    }

    private static int remaining(Player p) { return p.getNative950Slayer().remaining(); }
    private static void levelXp(int npcId, int level, double xp) {
        Native950SlayerAssets.Monster m = Native950SlayerAssets.monster(npcId);
        require(m != null && m.slayerLevel == level && Math.abs(m.baseXp() - xp) < 1e-9,
                "Wiki Slayer level/XP for " + npcId + ": " + (m == null ? null : m.slayerLevel + "/" + m.baseXp()));
    }
    private static void fightToFloor(Player player, NPC npc, Native950MeleeCombat combat, EmbeddedChannel channel) {
        player.setHitpoints(9900);
        standBeside(player, npc);
        String refusal = combat.attack(player, npc);
        require(refusal == null, "Attack on " + npc.getId() + " refused: " + refusal);
        for (int i = 0; i < 400 && npc.getHitpoints() > 1; i++) { tick(combat, player, npc, channel); if (player.getHitpoints() < 3000) player.setHitpoints(9900); }
        require(!npc.isDead() && npc.getHitpoints() == 1, "Finishing-blow creature " + npc.getId() + " not held at its last unit: " + npc.getHitpoints());
    }
    private static void killFor(Player player, NPC npc, Native950MeleeCombat combat, EmbeddedChannel channel, double wikiXp, int left) {
        double before = slayerXp(player);
        player.setHitpoints(9900);
        standBeside(player, npc);
        String refusal = combat.attack(player, npc);
        require(refusal == null, "Attack on " + npc.getId() + " refused: " + refusal);
        for (int i = 0; i < 400 && !npc.isDead(); i++) { tick(combat, player, npc, channel); if (player.getHitpoints() < 3000) player.setHitpoints(9900); }
        require(npc.isDead(), "Native encounter with " + npc.getId() + " did not end in a death");
        require(Math.abs(slayerXp(player) - before - wikiXp) < 1e-6,
                "Kill of " + npc.getId() + " paid " + (slayerXp(player) - before) + " Slayer XP, the wiki says " + wikiXp);
        require(remaining(player) == left, "Kill of " + npc.getId() + " did not credit the task once");
    }
    private static void standBeside(Player player, NPC npc) {
        int size = Math.max(1, npc.getSize());
        for (int x = npc.getX() - 1; x <= npc.getX() + size; x++)
            for (int y = npc.getY() - 1; y <= npc.getY() + size; y++) {
                boolean edge = x == npc.getX() - 1 || x == npc.getX() + size || y == npc.getY() - 1 || y == npc.getY() + size;
                boolean corner = (x == npc.getX() - 1 || x == npc.getX() + size) && (y == npc.getY() - 1 || y == npc.getY() + size);
                if (!edge || corner || !World.isFloorFree(npc.getPlane(), x, y, 1)) continue;
                player.setNextWorldTile(new WorldTile(x, y, npc.getPlane())); player.processMovement(); player.resetMasks();
                player.processMovement(); player.resetMasks();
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
    private static int option(NPC npc, String... labels) {
        for (int o = 1; o <= 5; o++) for (String l : labels) if (l.equalsIgnoreCase(npc.getNative950MenuOption(o))) return o;
        return -1;
    }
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
