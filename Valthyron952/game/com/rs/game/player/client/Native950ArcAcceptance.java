package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Actions;
import io.netty.channel.embedded.EmbeddedChannel;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

/**
 * big8 arc pass: The Arc on the paired 950 cache and map, driven through the real {@code sys:the-arc} boss-seam
 * module (Native950BossHooks), headless. Prints one PASS line per stage and exits 0.
 */
public final class Native950ArcAcceptance {
    static int checks;

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(600, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Native scheduler failed");
        System.out.println("PASS: The Arc - " + checks + " checks");
        System.exit(0);
    }

    static void run() throws Exception {
        registry();
        List<NPC> placed = population();
        Player p = player(new WorldTile(3053, 3247, 0));
        travel(p, placed);
        currency(p, placed);
        gathering(p, placed);
        contracts(p, placed);
        stage2(p, placed);
    }

    /** Hook for later stages (fishing/hunter tables, cooking); kept separate so each stage prints its own PASS. */
    static void stage2(Player p, List<NPC> placed) throws Exception { Native950ArcAcceptanceStages.run(p, placed); }

    // ------------------------------------------------------------------ registry and population

    static void registry() {
        Native950BossModule m = Native950BossRegistry.module(Native950BSysTheArc.KEY);
        require(m instanceof Native950BSysTheArc, "sys:the-arc module registered");
        require(!Native950BossRegistry.failures().containsKey(Native950BSysTheArc.KEY), "sys:the-arc loaded without failure");
        require(Native950BossRegistry.moduleId(Native950BSysTheArc.KEY) == 65, "module id 65");
        m.verifyCacheBindings();
        System.out.println("PASS: registry - sys:the-arc (id 65) loaded and its cache bindings verify");
    }

    static List<NPC> population() {
        Set<Integer> regions = new TreeSet<>();
        for (Native950ArcPopulation.Row r : Native950ArcPopulation.rows()) regions.add(r.regionId());
        int reported = 0;
        for (int region : regions) { World.getRegion(region, true); reported += Native950BossHooks.populateRegion(region); }
        List<NPC> placed = Native950ArcPopulation.placed();
        require(placed.size() == Native950ArcPopulation.standing(), "every standing Arc row placed (island birds come and go): " + placed.size() + "/" + Native950ArcPopulation.standing());
        for (int region : regions) Native950BossHooks.populateRegion(region);
        require(Native950ArcPopulation.placed().size() == placed.size(), "populateRegion is idempotent");
        for (Native950ArcPopulation.Row r : Native950ArcPopulation.rows())
            require(Native950BossHooks.isAuthoredRow(r.npcId, r.x, r.y, r.plane), "authored row answered " + r.npcId);
        System.out.println("PASS: population - " + placed.size() + " wiki-pinned NPCs over " + regions.size() + " regions (" + reported + " reported by the seam), idempotent, authored");
        return placed;
    }

    static NPC find(List<NPC> placed, int id, WorldTile near) {
        NPC best = null; int bestD = Integer.MAX_VALUE;
        for (NPC n : placed) if (n.getId() == id) {
            int d = near == null ? 0 : Math.max(Math.abs(n.getX() - near.getX()), Math.abs(n.getY() - near.getY()));
            if (d < bestD) { bestD = d; best = n; }
        }
        require(best != null, "placed NPC " + id);
        return best;
    }

    static int option(NPC n, String label) {
        for (int i = 1; i <= 5; i++) if (label.equalsIgnoreCase(n.getNative950MenuOption(i))) return i;
        throw new IllegalStateException("FAIL: " + n.getId() + " has no " + label);
    }

    static Player player(WorldTile at) {
        com.rs.network.modern.Native950GameTransport transport = new com.rs.network.modern.Native950GameTransport(() -> 0, () -> 0, Thread.currentThread());
        EmbeddedChannel channel = new EmbeddedChannel(transport);
        Player p = Player.createNative950("arc-probe", at, channel);
        p.setActive(true); Native950World.installVarpSink(p); World.addNative950Player(p, 1); World.updateEntityRegion(p);
        p.loadMapRegions(); p.setClientHasLoadedMapRegion(); p.resetMasks();
        Native950Skilling.attach(p, new Native950Containers(p, new Native950ItemCatalog(new ArrayList<>()).withLegacyDrops()));
        p.setNative950Dialogues(new Native950Dialogues(p, channel, () -> {}));
        for (int s = 0; s < 29; s++) { p.getSkills().setXp(s, Skills.getXPForLevel(s, 99)); p.getSkills().set(s, 99); }
        return p;
    }

    static void moveTo(Player p, WorldTile t) {
        p.setNextWorldTile(null); p.resetWalkSteps(); p.setLocation(new WorldTile(t)); World.getRegion(p.getRegionId(), true); World.updateEntityRegion(p); p.resetMasks();
    }

    static void ticks(Player p, int n) { for (int i = 0; i < n; i++) { WorldTasksManager.processTasks(); p.processEntity(); Native950BossHooks.worldTick(); p.resetMasks(); } }

    static void settle(Player p) {
        if (p.getNextWorldTile() != null) { WorldTile t = p.getNextWorldTile(); p.setNextWorldTile(null); moveTo(p, t); }
        p.unlock(); // headless: the lock's wall-clock expiry never passes
    }

    static Native950Actions.InterfaceAction click(int inter, int comp, int slot, int option) {
        int h = inter << 16 | comp;
        byte[] b = {(byte) 255, (byte) 255, (byte) 255, (byte) (h >> 16), (byte) (h >> 24), (byte) h, (byte) (h >> 8), (byte) (slot >> 8), (byte) slot};
        return (Native950Actions.InterfaceAction) Native950Actions.decode(option == 1 ? 18 : 122, b);
    }

    /** Picks the option whose label starts with {@code prefix} on the open chatbox menu. */
    static void choose(Player p, String prefix) {
        Dialogue d = p.getDialogueManager().getDialogue();
        require(d instanceof Native950QuestScript, "a conversation is open");
        for (int guard = 0; guard < 12; guard++) {
            String[] labels = Native950ArcAcceptanceStages.labels((Native950QuestScript) p.getDialogueManager().getDialogue());
            if (labels == null) { p.getDialogueManager().continueDialogue(Native950ArcAcceptanceStages.waitingFace((Native950QuestScript) p.getDialogueManager().getDialogue()), Native950ArcAcceptanceStages.continueComponent((Native950QuestScript) p.getDialogueManager().getDialogue())); continue; }
            for (int i = 0; i < labels.length; i++) if (labels[i].startsWith(prefix)) { p.getDialogueManager().continueDialogue(1188, Dialogue.OPTION_1 + i * 5); return; }
            throw new IllegalStateException("FAIL: no option starting '" + prefix + "' in " + java.util.Arrays.toString(labels));
        }
        throw new IllegalStateException("FAIL: menu never reached for " + prefix);
    }

    static void finishDialogue(Player p) {
        for (int guard = 0; guard < 12 && p.getDialogueManager().getDialogue() instanceof Native950QuestScript; guard++) {
            Native950QuestScript d = (Native950QuestScript) p.getDialogueManager().getDialogue();
            if (Native950ArcAcceptanceStages.labels(d) != null) { p.getDialogueManager().finishDialogue(); return; }
            p.getDialogueManager().continueDialogue(Native950ArcAcceptanceStages.waitingFace(d), Native950ArcAcceptanceStages.continueComponent(d));
        }
    }

    // ------------------------------------------------------------------ travel

    static void travel(Player p, List<NPC> placed) {
        for (Native950ArcTravel.Island i : Native950ArcTravel.Island.values()) {
            WorldTile a = Native950ArcTravel.arrival(i);
            require(World.isFloorFree(0, a.getX(), a.getY(), 1) && a.withinDistance(i.gully, 3), "arrival beside the quartermaster at " + i.label + " " + a);
            if (i.teleport != null) { World.getRegion(i.teleport.getRegionId(), true); require(World.isFloorFree(0, i.teleport.getX(), i.teleport.getY(), 1), "teletab landing free " + i.label); }
        }
        NPC sarimGully = find(placed, Native950ArcTravel.QUARTERMASTER, Native950ArcTravel.Island.PORT_SARIM.gully);
        require(sarimGully.withinDistance(Native950ArcTravel.Island.PORT_SARIM.gully, 0), "Quartermaster Gully on the Port Sarim quay");
        int travel = option(sarimGully, "Travel");
        require(Native950BossHooks.handlesNpc(p, sarimGully, travel), "seam claims Travel");
        Native950BossHooks.interactNpc(p, sarimGully, travel);
        require(Native950ArcTravel.mapOpen(p), "travel map 1776 opened");
        require(Native950BossHooks.handleButton(p, click(1776, 2, -1, 1)), "map click Waiko consumed by the seam");
        require(!Native950ArcTravel.mapOpen(p), "map closes on departure");
        ticks(p, 4); settle(p);
        require(p.withinDistance(Native950ArcTravel.arrival(Native950ArcTravel.Island.WAIKO), 0), "sailed to Waiko: " + p);
        // Waiko -> Aminishi by the chatbox (Talk to)
        NPC waikoGully = find(placed, Native950ArcTravel.QUARTERMASTER, Native950ArcTravel.Island.WAIKO.gully);
        ticks(p, 3);
        require(Native950ArcTravel.refusal(p) == null, "free to sail again: " + Native950ArcTravel.refusal(p) + " locked=" + p.isLocked());
        Native950BossHooks.interactNpc(p, waikoGully, option(waikoGully, "Talk to"));
        require(p.getDialogueManager().getDialogue() instanceof Native950QuestScript, "quartermaster conversation open");
        choose(p, "Aminishi");
        ticks(p, 4); settle(p);
        require(p.withinDistance(Native950ArcTravel.arrival(Native950ArcTravel.Island.AMINISHI), 0), "sailed to Aminishi by Talk-to: " + p);
        // Teletab: Tuai Leit
        Native950Skilling.giveItem(p, 38578, 2);
        int slot = p.getInventory().getItems().getThisItemSlot(38578);
        require(Native950BossHooks.handlesItem(p, 38578, "Break"), "teletab claimed");
        Native950BossHooks.useInventory(p, slot, 38578, "Break");
        ticks(p, 6); settle(p);
        require(p.withinDistance(Native950ArcTravel.Island.TUAI_LEIT.teleport, 0), "Tuai Leit teletab lands: " + p);
        require(p.getInventory().getAmountOf(38578) == 1, "one tab used");
        // Journal teleport (Waiko) and a glider hop from Kai-Undri
        Native950Skilling.giveItem(p, Native950ArcTravel.JOURNAL, 1);
        Native950BossHooks.useInventory(p, p.getInventory().getItems().getThisItemSlot(Native950ArcTravel.JOURNAL), Native950ArcTravel.JOURNAL, "Teleport");
        ticks(p, 6); settle(p);
        require(p.withinDistance(Native950ArcJournal.PORT_SARIM_DOCK, 0), "journal teleport to the Port Sarim dock (PASS 2, wiki): " + p);
        Native950ArcState s = Native950ArcState.get(p);
        require((s.islandsVisited & 0x7F) == ((1 << Native950ArcTravel.Island.WAIKO.ordinal()) | (1 << Native950ArcTravel.Island.AMINISHI.ordinal()) | (1 << Native950ArcTravel.Island.TUAI_LEIT.ordinal())), "journal records the islands visited");
        NPC azalea = find(placed, Native950Arc.AZALEA, null);
        Native950Gliders.Stop kai = Native950Gliders.stopFor(Native950Arc.AZALEA);
        require(kai != null && kai.departs && "Kai-Undri".equals(kai.name) && Native950Gliders.landable(kai.arrival), "Kai-Undri glider stop");
        require(Native950Gliders.handles(azalea, option(azalea, "Glider")), "Azalea Oakheart flies");
        System.out.println("PASS: travel - Port Sarim -> Waiko by the travel map, Waiko -> Aminishi by Talk-to, Tuai Leit teletab, journal teleport, Kai-Undri glider stop");
    }

    // ------------------------------------------------------------------ chimes, merchants, Rosie, Boni

    static void currency(Player p, List<NPC> placed) {
        moveTo(p, new WorldTile(1826, 11598, 0));
        Native950Skilling.giveItem(p, Native950ArcChimes.CHIMES, 5000);
        Native950BossHooks.useInventory(p, p.getInventory().getItems().getThisItemSlot(Native950ArcChimes.CHIMES), Native950ArcChimes.CHIMES, "Convert");
        require(Native950ArcChimes.balance(p) == 5000 && p.getInventory().getAmountOf(Native950ArcChimes.CHIMES) == 0, "chimes converted into the pouch");
        // PASS 2: selling moved to the retail shop screen (Native950ArcPass2Acceptance drives it through encrypted input);
        // here the wiki price table and the client-formula agree, and the tier prices hold.
        require(Native950ArcShop.unexplainedWikiDifferences().isEmpty(), "shop prices match the wiki tables (five documented rounding cells excepted)");
        Native950ArcState s = Native950ArcState.get(p);
        s.commodityTier = 2; s.save(p);
        require(Native950ArcMerchants.price(p, 22981, 37744) == 12 && Native950ArcMerchants.price(p, 22980, 37734) == 11, "tier-2 commodity prices");
        require(Native950ArcShop.sellPrice(800, 37744, 2) == 12 && Native950ArcShop.sellPrice(798, 37734, 2) == 11, "client formula agrees at tier 2");
        s = Native950ArcState.get(p); s.commodityTier = 0; s.save(p);
        // daily reset
        s = Native950ArcState.get(p); s.tradedToday = 12_000; s.save(p);
        java.util.function.LongSupplier real = Native950ArcState.clock;
        Native950ArcState.clock = () -> real.getAsLong() + 86_400_000L;
        require(Native950ArcState.get(p).tradedToday == 0, "the daily trade counter resets at 00:00 UTC");
        Native950ArcState.clock = real;
        s = Native950ArcState.get(p); s.tradedToday = 0; s.save(p);
        // Free bait and traps are the shop screen's Free! rows (pass-2 acceptance); the hunting stages need traps.
        Native950Skilling.giveItem(p, 37761, 100); Native950Skilling.giveItem(p, 37775, 5);
        // Rosie: free supplies once a day, then buy
        WorldObject crate = World.getObjectWithId(new WorldTile(1813, 11611, 0), Native950ArcRewards.ROSIE_CRATE);
        require(crate == null || Native950BossHooks.acceptsObject(p, crate, 1), "Rosie's crate claimed");
        require(Native950ArcRewards.freeSupplies(p) == 5 && Native950ArcRewards.freeSupplies(p) == 0, "5 free supplies once a day");
        long before = Native950ArcChimes.balance(p);
        NPC rosie = find(placed, Native950ArcRewards.ROSIE, null); moveTo(p, rosie.transform(0, -1, 0));
        Native950BossHooks.interactNpc(p, rosie, option(rosie, "Buy 1"));
        require(Native950ArcState.get(p).supplies == 6 && Native950ArcChimes.balance(p) == before - 25, "Buy 1 supply for 25 chimes");
        // Boni: an upgrade and a teletab pack
        Native950ArcChimes.grant(p, 20_000); Native950ArcChimes.grantTaijitu(p, 10);
        NPC boni = find(placed, Native950ArcRewards.BONI, null); moveTo(p, boni.transform(0, -1, 0));
        // PASS 2: Boni's whole shop (the chatbox pages are driven through encrypted input in Native950ArcPass2Acceptance).
        require(Native950ArcRewards.buy(p, Native950ArcRewards.offer(33811), 1), "buy Supplies cost reduction");
        s = Native950ArcState.get(p);
        require(s.supplyCostTier == 1 && s.supplyPrice() == 22 && s.taijitu == 7, "Supplies cost reduction tier 1 (3,000 chimes + 3 taijitu)");
        require(Native950ArcRewards.buy(p, Native950ArcRewards.offer(33924), 10), "buy ten Waiko teletabs");
        require(p.getInventory().getAmountOf(37903) == 10, "ten Waiko teletabs");
        require(Native950ArcRewards.buy(p, Native950ArcRewards.offer(33814), 1), "buy the Waiko grill");
        require(Native950ArcState.get(p).unlocked(Native950ArcState.UNLOCK_GRILL), "Waiko grill unlocked");

        System.out.println("PASS: currency - Convert, shop prices = wiki tables, tier prices, daily reset, Rosie supplies, Boni upgrade/teletabs/grill");
    }

    // ------------------------------------------------------------------ gathering

    static void gathering(Player p, List<NPC> placed) {
        Native950ArcGathering.random = bound -> 0; // every roll succeeds, rare kinds first
        Native950Mining.PickaxeDef best = null; // the pickaxe that best penetrates hardness 185
        for (Native950Mining.PickaxeDef d : Native950Mining.PICKAXES) if (d.level <= 99 && (best == null || d.penetration > best.penetration)) best = d;
        p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON, new Item(best.itemId, 1)); // equipped beats the belt's bronze
        NPC crab = find(placed, Native950ArcGathering.CRABLETINE, new WorldTile(2260, 11215, 0));
        moveTo(p, crab.transform(1, 0, 0));
        double xp0 = p.getSkills().getXp(Skills.MINING);
        require(Native950BossHooks.handlesNpc(p, crab, option(crab, "Mine")), "crabletine Mine claimed");
        require(Native950Mining.bestPickaxe(p) != null, "pickaxe recognised");
        require(Native950Mining.bestPickaxe(p).itemId == best.itemId, "the equipped pickaxe is used");
        Native950BossHooks.interactNpc(p, crab, option(crab, "Mine"));
        require(p.getActionManager().getAction() instanceof Native950ArcGathering.CrabletineAction, "mining action running: " + p.getActionManager().getAction());
        ticks(p, 30);
        require(p.getInventory().getAmountOf(37772) >= 1, "sea salt mined: " + p.getInventory().getAmountOf(37772));
        require(p.getSkills().getXp(Skills.MINING) > xp0, "Mining XP from swings");
        p.getActionManager().forceStop();
        NPC spring = find(placed, Native950ArcGathering.POSITIVE, null);
        moveTo(p, spring.transform(1, 0, 0));
        Native950BossHooks.interactNpc(p, spring, option(spring, "Harvest"));
        ticks(p, 7);
        require(p.getInventory().getAmountOf(38612) >= 1, "positive energy harvested");
        p.getActionManager().forceStop();
        Native950Skilling.giveItem(p, 38617, 1);
        require(Native950ArcGathering.harvestOnce(p, Native950ArcGathering.POSITIVE) && p.getInventory().getAmountOf(38622) == 1 && p.getInventory().getAmountOf(38617) == 0,
                "positive harvest with negative energy carried makes ancestral energy");
        WorldObject cluster = World.getObjectWithId(new WorldTile(2103, 11428, 0), Native950ArcGathering.CLUSTER_TURTLES);
        require(cluster != null, "Turtles mushroom cluster in the cache map");
        moveTo(p, cluster.transform(1, 0, 0));
        require(Native950BossHooks.acceptsObject(p, cluster, 1), "Forage claimed");
        Native950BossHooks.useObject(p, cluster, 1);
        ticks(p, 6);
        require(p.getInventory().getAmountOf(Native950ArcGathering.TOASTOOL) >= 1, "mushroom foraged (rare with forced rolls)");
        p.getActionManager().forceStop();
        WorldObject bush = World.getObjectWithId(new WorldTile(1751, 11954, 0), Native950ArcGathering.RUMBERRY_BUSH);
        require(bush != null, "rumberry bush in the cache map");
        moveTo(p, bush.transform(1, 0, 0));
        double f0 = p.getSkills().getXp(Skills.FARMING);
        Native950BossHooks.useObject(p, bush, 1);
        ticks(p, 7);
        require(p.getSkills().getXp(Skills.FARMING) >= f0 + 25, "rumberry foraging XP");
        require(p.getInventory().getAmountOf(Native950ArcGathering.RUMBERRY_SEED) + p.getInventory().getAmountOf(Native950ArcGathering.RUMBERRY) >= 1, "berry or seed foraged");
        p.getActionManager().forceStop();
        require(Math.abs(Native950ArcGathering.chart(99, 44, 74) - 74 / 255.0001) < 1e-9, "skilling success chart at 99");
        Native950ArcGathering.random = bound -> java.util.concurrent.ThreadLocalRandom.current().nextInt(bound);
        System.out.println("PASS: gathering - crabletine sea salt, positive energy + ancestral combine, mushroom cluster, rumberry bush");
    }

    // ------------------------------------------------------------------ contracts

    static void contracts(Player p, List<NPC> placed) {
        Native950ArcState s = Native950ArcState.get(p);
        s.contractGiver = 0; s.contractsToday = 0; s.save(p);
        java.util.function.IntUnaryOperator first = bound -> 0;
        require(Native950ArcContracts.assign(p, Native950ArcContracts.GIVER_SOJOBO, first) == null, "Sojobo gives a contract");
        s = Native950ArcState.get(p);
        require(s.contractKind == 0 && s.contractRequired == 35, "bamboo x35 (first row, minimum)");
        // bamboo arriving while skilling in the Arc counts
        moveTo(p, new WorldTile(1845, 11589, 0));
        Native950ArcContracts.tick(p);
        p.getActionManager().setAction(new com.rs.game.player.actions.Action() {
            public boolean start(Player x) { return true; } public boolean process(Player x) { return true; }
            public int processWithDelay(Player x) { return 0; } public void stop(Player x) { } });
        Native950Skilling.giveItem(p, 38744, 20); // noted bamboo counts too (the backpack is too full for 35 unnoted)
        Native950ArcContracts.tick(p);
        Native950Skilling.giveItem(p, 38744, 15);
        Native950ArcContracts.tick(p);
        p.getActionManager().forceStop();
        s = Native950ArcState.get(p);
        require(s.contractProgress == 35, "35 bamboo counted: " + s.contractProgress);
        double wc = p.getSkills().getXp(Skills.WOODCUTTING); long chimes = s.chimes;
        String msg = Native950ArcContracts.handIn(p, Native950ArcContracts.GIVER_SOJOBO, bound -> 1);
        s = Native950ArcState.get(p);
        require(msg != null && msg.startsWith("Contract complete") && s.contractsToday == 1 && s.contractGiver == 0, "handed in: " + msg);
        require(Math.abs(p.getSkills().getXp(Skills.WOODCUTTING) - Math.min(200_000_000, wc + 35 * 360)) < 1e-6 || wc + 35 * 360 > 200_000_000, "35 x 360 Woodcutting XP");
        require(s.chimes == chimes + 150, "150 chimes");
        require(Native950ArcContracts.rerollCost(s) == 10, "reroll costs 10 after one contract");
        // Ling: acolyte kills and Slayer points
        require(Native950ArcContracts.assign(p, Native950ArcContracts.GIVER_LING, first) == null, "Ling gives an acolyte contract");
        s = Native950ArcState.get(p);
        require(s.contractKind == 13 && s.contractRequired == 35 && s.contractTarget == 2, "35 acolytes for 2 Slayer points");
        NPC monk = find(placed, 23069, null);
        for (int i = 0; i < 35; i++) Native950BossHooks.onNpcDeath(p, monk);
        int points = p.getNative950Slayer().points();
        msg = Native950ArcContracts.handIn(p, Native950ArcContracts.GIVER_LING, bound -> 1);
        require(msg != null && msg.startsWith("Contract complete") && p.getNative950Slayer().points() == points + 2, "Ling pays 2 Slayer points: " + msg);
        // daily limit
        s = Native950ArcState.get(p); s.contractsToday = 3; s.save(p);
        require(Native950ArcContracts.assign(p, Native950ArcContracts.GIVER_SOJOBO, first) != null, "three contracts a day");
        s = Native950ArcState.get(p); s.contractsToday = 0; s.unchartedOnly = true; s.save(p);
        for (int i = 0; i < 20; i++) {
            final int pick = i;
            require(Native950ArcContracts.assign(p, Native950ArcContracts.GIVER_SOJOBO, bound -> pick % bound) == null, "uncharted-only contract");
            s = Native950ArcState.get(p);
            require(Native950ArcContracts.unchartedRow(s.contractKind), "uncharted-only board offers only uncharted rows: " + s.contractKind);
            s.contractGiver = 0; s.save(p);
        }
        s = Native950ArcState.get(p); s.unchartedOnly = false; s.save(p);
        System.out.println("PASS: contracts - Sojobo bamboo (observed progress, 12,600 XP, 150 chimes), Ling acolytes (+2 Slayer points), reroll price, daily limit");
    }

    static void require(boolean ok, String what) { checks++; if (!ok) throw new IllegalStateException("FAIL: " + what); }
}
