package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;

import static com.rs.game.player.client.Native950ArcAcceptance.moveTo;
import static com.rs.game.player.client.Native950ArcAcceptance.require;
import static com.rs.game.player.client.Native950ArcAcceptance.ticks;

/** Test-only helpers and the later stages of {@link Native950ArcAcceptance}. */
final class Native950ArcAcceptanceStages {
    private Native950ArcAcceptanceStages() { }

    /** The open menu's labels, or null when the script waits on a speech/box page. */
    static String[] labels(Native950QuestScript d) {
        try {
            Field f = Native950QuestScript.class.getDeclaredField("pending"); f.setAccessible(true);
            Object menu = f.get(d);
            if (menu == null) return null;
            Field l = menu.getClass().getDeclaredField("labels"); l.setAccessible(true);
            return (String[]) l.get(menu);
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    static int waitingFace(Native950QuestScript d) {
        try { Field f = Native950QuestScript.class.getDeclaredField("waitingFace"); f.setAccessible(true); return f.getInt(d); }
        catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    static int continueComponent(Native950QuestScript d) {
        int face = waitingFace(d);
        return face == 1186 ? 8 : face == 1189 ? 20 : 15;
    }

    static void run(Player p, List<NPC> placed) throws Exception {
        clear(p);
        fishing(p, placed);
        clear(p);
        tortles(p, placed);
        clear(p);
        cooking(p);
        clear(p);
        monsters(p);
        clear(p);
        banking(p);
        clear(p);
        uncharted(p);
        clear(p);
        portalsAndEggs(p);
        clear(p);
        kami(p);
        clear(p);
        berries(p);
    }

    static void berries(Player p) {
        WorldObject a = World.getObjectWithId(new WorldTile(1792, 11955, 0), Native950ArcBerries.SPOT_A);
        WorldObject b = World.getObjectWithId(new WorldTile(1793, 11955, 0), Native950ArcBerries.SPOT_B);
        require(a != null && b != null, "the two berry planter spots in the cache map");
        require(Native950BossHooks.matches(a, 104710, p) && Native950BossHooks.matches(a, 104662, p), "planter multiloc forms matched");
        Native950ArcState s = Native950ArcState.get(p); s.berrySlots = 0; s.berriesFound = 0; s.save(p);
        moveTo(p, a.transform(0, -1, 0));
        Native950Skilling.giveItem(p, 38643, 1); Native950Skilling.giveItem(p, 38644, 1);
        require(Native950BossHooks.acceptsItemOnObject(p, a, 38643), "seed on planter claimed");
        Native950BossHooks.useItemOnObject(p, a, p.getInventory().getItems().getThisItemSlot(38643), 38643);
        Native950BossHooks.useItemOnObject(p, b, p.getInventory().getItems().getThisItemSlot(38644), 38644);
        s = Native950ArcState.get(p);
        require(s.berry(0) == 0 && s.berry(1) == 1 && Native950ArcBerries.state(s, 0) == 1, "rumberry and exuberry planted");
        java.util.function.LongSupplier real = Native950ArcState.clock;
        long start = real.getAsLong();
        Native950ArcState.clock = () -> start + 20L * 3_600_000L;
        require(Native950ArcBerries.state(Native950ArcState.get(p), 0) == 2, "sprouted after 20 hours");
        Native950ArcState.clock = () -> start + 35L * 3_600_000L;
        require(Native950ArcBerries.state(Native950ArcState.get(p), 0) == 3, "growing rumberry bush after 35 hours");
        Native950ArcState.clock = () -> start + 43L * 3_600_000L;
        require(Native950ArcBerries.state(Native950ArcState.get(p), 0) == 19 && Native950ArcBerries.state(Native950ArcState.get(p), 1) == 20, "ready after 42 hours");
        double xp = p.getSkills().getXp(Skills.FARMING);
        Native950BossHooks.useObject(p, a, 1);
        require(p.getInventory().getAmountOf(38627) == 175 && p.getInventory().getAmountOf(38645) == 1, "rumberries and a cross-pollinated fireberry seed");
        require(Math.abs(p.getSkills().getXp(Skills.FARMING) - Math.min(2e8, xp + 2000)) < 1e-6 || xp + 2000 > 2e8, "2,000 Farming XP");
        require(Native950ArcState.get(p).berry(0) < 0 && (Native950ArcState.get(p).berriesFound & 1) != 0, "bush destroyed, rumberry recorded");
        Native950ArcState.clock = real;
        s = Native950ArcState.get(p); s.berriesFound = 0xFFFF; s.berrySlots = 0; s.save(p);
        require(Native950ArcBerries.aniReward(p) && !Native950ArcBerries.aniReward(p), "Ani's reward once for all sixteen berries");
        System.out.println("PASS: berries - planter spots, planting, 42-hour growth stages, harvest (175 berries, seeds), cross-pollination, Ani's reward");
    }

    static void kami(Player p) {
        List<NPC> spirits = Native950ArcKami.wanderers();
        require(spirits.size() == 8, "eight bakami placed with the island regions: " + spirits.size());
        NPC spirit = spirits.get(0);
        require(Native950ArcKami.isKami(spirit.getId()) && !Native950ArcKami.orokami(spirit.getId()), "a bakami");
        Native950ArcState s = Native950ArcState.get(p); s.kamiCaught = 0; s.save(p);
        Native950ArcGathering.random = bound -> 0;
        moveTo(p, standBeside(spirit));
        require(Native950BossHooks.handlesNpc(p, spirit, 1), "Catch claimed");
        double xp = p.getSkills().getXp(Skills.HUNTER);
        Native950BossHooks.interactNpc(p, spirit, 1);
        s = Native950ArcState.get(p);
        require(Integer.bitCount(s.kamiCaught & 0xFFFF) == 1, "journal records the kami");
        require(p.getSkills().getXp(Skills.HUNTER) > xp || xp >= 2e8, "Hunter XP for the catch");
        require(spirit.hasFinished() && Native950ArcKami.wanderers().size() == 8, "the spirit re-appears elsewhere");
        s.kamiCaught = 0xFFFF; s.save(p);
        Native950ArcKami.choose(p, Native950ArcKami.REWARD_TRIPLE_XP);
        require((Native950ArcState.get(p).kamiCaught & Native950ArcKami.REWARD_TRIPLE_XP) != 0, "Seaworth's triple-XP reward");
        Native950ArcGathering.random = bound -> java.util.concurrent.ThreadLocalRandom.current().nextInt(bound);
        boolean orokami = false;
        for (long seed = 1; seed < 50 && !orokami; seed++) for (int[] n : Native950ArcUncharted.generate(seed, 0).npcs) orokami |= Native950ArcKami.orokami(n[0]) && Native950ArcKami.isKami(n[0]);
        require(orokami, "orokami spawn on uncharted isles");
        s = Native950ArcState.get(p); s.freeSuppliesPending = 0; s.freeSuppliesDay = Native950ArcState.today() - 20; s.save(p);
        require(Native950ArcState.get(p).freeSuppliesPending == 50, "Rosie holds up to 50 unclaimed free supplies");
        System.out.println("PASS: kami - 8 bakami wander the named islands, caught barehanded (loot, XP, journal, relocation), orokami on uncharted isles, Seaworth reward; Rosie's 50-supply hold");
    }

    static void portalsAndEggs(Player p) {
        Native950ArcState s = Native950ArcState.get(p); s.portalTier = 0; s.save(p);
        WorldObject fort = World.getObjectWithId(new WorldTile(2251, 11432, 0), Native950ArcPortals.FORT);
        WorldObject west = World.getObjectWithId(new WorldTile(2091, 11453, 0), Native950ArcPortals.WEST_WAIKO);
        require(fort != null && west != null, "tortle portals in the cache map");
        require(Native950BossHooks.matches(fort, Native950ArcPortals.UNPOWERED, p) && Native950BossHooks.matches(fort, 112045, p), "portal multiloc forms matched");
        moveTo(p, Native950ArcPortals.beside(fort));
        require(Native950BossHooks.acceptsObject(p, west, 1), "portal claimed");
        Native950BossHooks.useObject(p, west, 1);
        require(Native950ArcState.get(p).portalTier == 0, "the Waiko portal cannot be charged first");
        Native950BossHooks.useObject(p, fort, 1);
        require(Native950ArcState.get(p).portalTier == 1, "fort portal charged with Divination 90, no energy");
        Native950BossHooks.useObject(p, fort, 1);
        ticks(p, 3); Native950ArcAcceptance.settle(p);
        require(p.withinDistance(new WorldTile(2217, 11482, 0), 2), "fort portal carries to the middle island: " + p);
        Native950Skilling.giveItem(p, Native950ArcPortals.ANCESTRAL, 100);
        WorldObject midWest = World.getObjectWithId(new WorldTile(2190, 11475, 0), Native950ArcPortals.MIDDLE_WEST);
        Native950BossHooks.useObject(p, midWest, 1);
        Native950BossHooks.useObject(p, west, 1);
        s = Native950ArcState.get(p);
        require(s.portalTier == 3 && p.getInventory().getAmountOf(Native950ArcPortals.ANCESTRAL) == 0, "west and Waiko portals charged for 50 ancestral energy each");
        moveTo(p, Native950ArcPortals.beside(west));
        Native950BossHooks.useObject(p, west, 1);
        ticks(p, 3); Native950ArcAcceptance.settle(p);
        require(p.withinDistance(Native950ArcTravel.Island.WAIKO.teleport, 0), "Waiko portal: " + p);
        Native950ArcGathering.random = bound -> 0;
        int laid = Native950ArcGathering.layEggs();
        Native950ArcGathering.random = bound -> java.util.concurrent.ThreadLocalRandom.current().nextInt(bound);
        require(laid == 6, "each of the six Waiko pekins lays an egg on a forced roll: " + laid);
        System.out.println("PASS: portals and eggs - tortle portal charging order (Div 90, then 50+50 ancestral energy), fort -> middle, west -> Waiko; pekin eggs");
    }

    static void uncharted(Player p) {
        moveTo(p, Native950ArcTravel.arrival(Native950ArcTravel.Island.WAIKO));
        Native950ArcState s = Native950ArcState.get(p); s.supplies = 100; s.claimSeed = 0; s.save(p);
        long seed = 1;
        Native950ArcUncharted.Plan plan = null;
        for (; seed < 5000; seed++) {
            plan = Native950ArcUncharted.generate(seed, 2);
            boolean golden = false, alaea = false;
            for (int[] o : plan.objects) golden |= o[0] == Native950ArcUncharted.GOLDEN_BAMBOO;
            for (int[] n : plan.npcs) alaea |= n[0] == Native950ArcUncharted.ALAEA_CRABLET;
            if (golden && alaea) break;
        }
        require(plan != null && seed < 5000, "a long-voyage seed with golden bamboo and alaea crablets");
        require(plan.specials.size() >= 3 && plan.specials.size() <= 5, "a long voyage has 3-5 special resources: " + plan.specials);
        require(Native950ArcUncharted.generate(seed, 2).objects.size() == plan.objects.size(), "the seed fully determines the island");
        require(Native950ArcUncharted.voyage(p, 2, seed), "long voyage sets out");
        require(Native950ArcState.get(p).supplies == 80, "20 supplies spent");
        Native950ArcUncharted.Visit v = Native950ArcUncharted.visit(p);
        require(v != null, "visit registered");
        Native950ArcAcceptance.settle(p);
        require(v.instance.containsTile(p), "landed on the uncharted isle instance: " + p);
        WorldTile boatTile = v.instance.localTile(plan.rowboatX, plan.rowboatY, 0);
        WorldObject boat = World.getObjectWithId(boatTile, Native950ArcUncharted.ROWBOAT);
        require(boat != null, "rowboat on the island");
        require(com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(Native950ArcUncharted.ROWBOAT).getOption(2).equals("Bank"), "rowboat banks (generic banker path)");
        // golden bamboo
        Native950ArcGathering.random = bound -> 0;
        WorldObject golden = null;
        for (int[] o : plan.objects) if (o[0] == Native950ArcUncharted.GOLDEN_BAMBOO) golden = World.getObjectWithId(v.instance.localTile(o[1], o[2], 0), o[0]);
        require(golden != null, "golden bamboo placed");
        moveTo(p, golden.transform(1, 0, 0));
        require(Native950BossHooks.acceptsObject(p, golden, 1), "golden bamboo Chop down claimed");
        Native950BossHooks.useObject(p, golden, 1);
        ticks(p, 12);
        require(p.getInventory().getAmountOf(37771) >= 1, "golden bamboo chopped (655.5 XP each)");
        p.getActionManager().forceStop();
        // alaea crablet
        NPC alaea = null;
        for (NPC n : v.instance.npcs()) if (n.getId() == Native950ArcUncharted.ALAEA_CRABLET) alaea = n;
        require(alaea != null, "alaea crablet spawned");
        Native950Mining.PickaxeDef best = null;
        for (Native950Mining.PickaxeDef d : Native950Mining.PICKAXES) if (d.level <= 99 && (best == null || d.penetration > best.penetration)) best = d;
        p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON, new Item(best.itemId, 1));
        moveTo(p, standBeside(alaea));
        Native950BossHooks.interactNpc(p, alaea, 1);
        ticks(p, 30);
        require(p.getInventory().getAmountOf(37773) >= 1, "alaea sea salt mined");
        p.getActionManager().forceStop();
        Native950ArcGathering.random = bound -> java.util.concurrent.ThreadLocalRandom.current().nextInt(bound);
        // claim it, leave by the rowboat, come back for 3 supplies
        Native950Skilling.giveItem(p, Native950ArcUncharted.CLAIM_FLAG, 1);
        Native950BossHooks.useInventory(p, p.getInventory().getItems().getThisItemSlot(Native950ArcUncharted.CLAIM_FLAG), Native950ArcUncharted.CLAIM_FLAG, "Plant");
        require(Native950ArcState.get(p).claimSeed == seed && Native950ArcState.get(p).claimKind == 2, "island claimed");
        moveTo(p, boatTile.transform(0, -1, 0));
        require(Native950BossHooks.acceptsObject(p, boat, 5), "rowboat Leave claimed");
        Native950BossHooks.useObject(p, boat, 5);
        Native950ArcAcceptance.settle(p);
        Native950Instances.sweep(p);
        require(!v.instance.containsTile(p) && Native950Instances.of(p) == null && Native950ArcUncharted.visit(p) == null, "left the island; instance released");
        require(Native950ArcUncharted.voyage(p, 3), "claimed-island voyage");
        Native950ArcUncharted.Visit again = Native950ArcUncharted.visit(p);
        require(again != null && again.plan.seed == seed && Native950ArcState.get(p).supplies == 77, "the claimed island is rebuilt for 3 supplies");
        Native950ArcAcceptance.settle(p);
        Native950ArcUncharted.leave(p); Native950ArcAcceptance.settle(p); Native950Instances.sweep(p);
        System.out.println("PASS: uncharted isles - long voyage (" + String.join(", ", plan.specials) + "), golden bamboo, alaea crablet, flag claim, rowboat Leave, claimed revisit");
    }

    static void monsters(Player p) {
        Native950NativeCombatRows.verifyCacheBindings();
        Native950DropTables.verifyCacheBindings();
        for (int id : new int[]{23069, 23070, 23071, 23072, 23073, 23074, 23362, 23363, 23364, 23365, 23366})
            require(Native950NpcCombatCatalog.fromRunningCache(id) != null && Native950DropTables.table(id) != null, "combat profile and drop table for " + id);
        Native950NpcCombatProfile soto = Native950NpcCombatCatalog.fromRunningCache(23069);
        require(soto.hp == 1800, "Sotapanna 18,000 life points (engine 1800): " + soto.hp);
        List<Item> pekin = Native950DropTables.roll(Native950DropTables.table(23362), Native950DropTables.LIVE, false);
        boolean raw = false, bones = false;
        for (Item i : pekin) { raw |= i.getId() == 38608; bones |= i.getId() == 526; }
        require(raw && bones, "pekin always drops bones and raw pekin: " + pekin);
        Native950DropTables.Rolls chimes = new Native950DropTables.Rolls() {
            public double unit() { return 0.0; } public int between(int low, int high) { return low; } };
        boolean found = false;
        for (Item i : Native950DropTables.roll(Native950DropTables.table(23069), chimes, false)) found |= i.getId() == 37753 && i.getAmount() == 25;
        require(found, "Sotapanna's tertiary chimes (25-50, 1/100)");
        System.out.println("PASS: monsters - 11 Arc monsters fight (wiki Infobox Monster rows) and drop (wiki DropsLine tables: pekin raw pekin, acolyte chimes)");
    }

    static void banking(Player p) {
        com.rs.cache.loaders.ObjectDefinitions chest = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(Native950ArcTravel.BANK_CHEST);
        require("Bank chest".equals(chest.name) && "Use".equals(chest.getOption(2)), "Arc bank chest is a 'Bank chest' with option 2 'Use' (the router's chest path)");
        for (WorldTile t : new WorldTile[]{new WorldTile(1831, 11615, 0), new WorldTile(1796, 11959, 0)})
            require(World.getObjectWithId(t, Native950ArcTravel.BANK_CHEST) != null, "bank chest at " + t);
        WorldObject box = World.getObjectWithId(new WorldTile(2058, 11780, 0), Native950ArcGathering.DEPOSIT_BOX);
        require(box != null && Native950BossHooks.acceptsObject(p, box, 2), "Whale's Maw deposit box claimed");
        Native950ArcState s = Native950ArcState.get(p); s.unlocks &= ~Native950ArcState.UNLOCK_DEPOSIT_BOX; s.save(p);
        Native950Skilling.giveItem(p, 37766, 3); Native950Skilling.giveItem(p, 305, 1);
        Native950BossHooks.useObject(p, box, 1);
        require(p.getInventory().getAmountOf(37766) == 3, "locked deposit box refuses");
        s = Native950ArcState.get(p); s.unlocks |= Native950ArcState.UNLOCK_DEPOSIT_BOX; s.save(p);
        int banked = p.getBank().getItem(37766) == null ? 0 : p.getBank().getItem(37766).getAmount();
        // Unlocked, the box is an ordinary bank deposit box (wiki): Deposit opens the retail window (interface 11), where the
        // player picks what to bank - here the sillago (grid Deposit-All on its slot), keeping the net.
        Native950BossHooks.useObject(p, box, 1);
        require(Native950BankDepositBox.isOpen(p) && p.getInventory().getAmountOf(37766) == 3, "Deposit opens the deposit box window (interface 11), nothing banked yet");
        int sillagoSlot = p.getInventory().getItems().getThisItemSlot(37766);
        Native950BankDepositBox.deposit(p, sillagoSlot, Integer.MAX_VALUE);
        require(p.getInventory().getAmountOf(37766) == 0 && p.getInventory().getAmountOf(305) == 1, "Deposit banks the Arc resources, keeps the net");
        require(p.getBank().getItem(37766) != null && p.getBank().getItem(37766).getAmount() == banked + 3, "sillago in the bank");
        Native950BankDepositBox.close(p);
        require(!Native950BankDepositBox.isOpen(p), "deposit box window closed");
        int nets = p.getBank().getItem(305) == null ? 0 : p.getBank().getItem(305).getAmount();
        Native950BossHooks.useObject(p, box, 2);
        require(p.getInventory().getAmountOf(305) == 0 && p.getBank().getItem(305) != null && p.getBank().getItem(305).getAmount() == nets + 1
                && !Native950BankDepositBox.isOpen(p), "Deposit-All banks the whole backpack without a window");
        System.out.println("PASS: banking - Waiko/Tuai Leit bank chests routed as chests, Whale's Maw deposit box (locked, then the interface-11 window deposits the sillago, Deposit-All the rest)");
    }

    static void clear(Player p) {
        p.getActionManager().forceStop();
        for (int slot = 0; slot < 28; slot++) {
            Item i = p.getInventory().getItem(slot);
            if (i != null) Native950Skilling.exchangeSlot(p, slot, i.getId(), i.getAmount(), new Item[0]);
        }
    }

    static NPC nearest(List<NPC> placed, int id, int x, int y) { return Native950ArcAcceptance.find(placed, id, new WorldTile(x, y, 0)); }

    static WorldTile standBeside(NPC n) {
        for (int[] d : new int[][]{{0, 1}, {0, -1}, {1, 0}, {-1, 0}}) {
            WorldTile t = n.transform(d[0], d[1], 0);
            if (World.isFloorFree(t.getPlane(), t.getX(), t.getY(), 1)) return t;
        }
        return n.transform(0, 1, 0);
    }

    static void fishing(Player p, List<NPC> placed) {
        NPC bait = nearest(placed, 23132, 1821, 11571);
        require(Native950Fishing.isFishingSpot(bait, 1) && !Native950BossHooks.handlesNpc(p, bait, 1), "Waiko Bait spot is a Fishing-table spot (not claimed by the Arc module)");
        Native950Skilling.giveItem(p, 307, 1); Native950Skilling.giveItem(p, 37761, 50);
        moveTo(p, standBeside(bait));
        require(Native950Fishing.start(p, bait, 1), "bait fishing starts");
        ticks(p, 120);
        int tarpon = p.getInventory().getAmountOf(37762), seer = p.getInventory().getAmountOf(37764);
        require(tarpon + seer > 0 && p.getInventory().getAmountOf(37761) == 50 - tarpon - seer, "tarpon/seerfish caught with bait spent: " + tarpon + "/" + seer);
        p.getActionManager().forceStop();
        clear(p);
        NPC net = nearest(placed, 23133, 2010, 11827);
        Native950Skilling.giveItem(p, 305, 1);
        moveTo(p, standBeside(net));
        require(Native950Fishing.start(p, net, 1), "net fishing starts at Whale's Maw");
        ticks(p, 120);
        int sillago = p.getInventory().getAmountOf(37766), netSeer = p.getInventory().getAmountOf(37764);
        require(sillago + netSeer > 0, "seerfish/sillago netted");
        p.getActionManager().forceStop();
        System.out.println("PASS: fishing - Waiko bait spot (tarpon " + tarpon + ", seerfish " + seer + ") and Whale's Maw net spot (seerfish "
                + netSeer + ", sillago " + sillago + ") through the Fishing tables");
    }

    static void tortles(Player p, List<NPC> placed) {
        NPC tortle = nearest(placed, 22997, 1955, 11796);
        Native950Skilling.giveItem(p, 37775, 1);
        WorldTile stand = standBeside(tortle);
        moveTo(p, stand);
        int slot = p.getInventory().getItems().getThisItemSlot(37775);
        require(Native950HunterTraps.isTrapItem(37775), "tortle trap is a Hunter trap item");
        require(Native950HunterTraps.lay(p, slot, 37775, 1), "tortle trap laid");
        ticks(p, 5);
        WorldObject trap = World.getObjectWithId(stand, 104012);
        require(trap != null, "set tortle trap 104012 on the ground");
        moveTo(p, stand.transform(2, 0, 0));
        WorldObject sprung = null;
        for (int i = 0; i < 80 && sprung == null; i++) {
            if (!tortle.hasFinished()) { tortle.setNextWorldTile(null); tortle.setLocation(stand.transform(1, 0, 0)); World.updateEntityRegion(tortle); } // SKILLS15 hunter: a caught tortle has left the world while the trap plays its trigger loc (104014..) for 2 ticks
            Native950HunterTraps.tick(Collections.singletonList(tortle));
            sprung = World.getObjectWithId(stand, 104015);
        }
        require(sprung != null, "a tortle springs the trap (104015 Check)");
        double xp = p.getSkills().getXp(Skills.HUNTER);
        moveTo(p, stand.transform(1, 0, 0));
        require(Native950HunterTraps.interact(p, sprung, 1), "Check the trap");
        ticks(p, 5);
        require(p.getInventory().getAmountOf(37776) == 1 && p.getInventory().getAmountOf(37775) == 1, "shell chippings and the trap back");
        require(Math.abs(p.getSkills().getXp(Skills.HUNTER) - Math.min(2e8, xp + 329)) < 1e-6 || xp + 329 > 2e8, "329 Hunter XP");
        System.out.println("PASS: tortles - tortle trap laid (104012), sprung by a tortle (104015), checked: shell chippings + 329 Hunter XP");
    }

    static void cooking(Player p) {
        WorldObject grill = World.getObjectWithId(new WorldTile(1815, 11594, 0), Native950ArcGathering.GRILL);
        require(grill != null, "Waiko grill in the cache map");
        require(!Native950BossHooks.acceptsObject(p, grill, 1), "unlocked grill is left to the cooking router");
        Native950ArcState s = Native950ArcState.get(p); s.unlocks &= ~Native950ArcState.UNLOCK_GRILL; s.save(p);
        require(Native950BossHooks.acceptsObject(p, grill, 1), "locked grill is refused by the Arc module");
        s = Native950ArcState.get(p); s.unlocks |= Native950ArcState.UNLOCK_GRILL; s.save(p);
        for (int i = 0; i < 9; i++) Native950Skilling.giveItem(p, 37762, 1);
        require(Native950Cooking.supportsRaw(37762), "raw tarpon is a cooking input");
        List<Native950ProductionMenu.Choice> choices = Native950Cooking.choices(p, grill);
        Native950ProductionMenu.Choice oil = null;
        for (Native950ProductionMenu.Choice c : choices) if (c.label.startsWith("Fish oil")) oil = c;
        require(oil != null, "fish oil offered at the grill: " + choices.size());
        moveTo(p, grill.transform(-1, 0, 0));
        double xp = p.getSkills().getXp(Skills.COOKING);
        oil.start(1);
        ticks(p, 8);
        require(p.getInventory().getAmountOf(37734) == 1 && p.getInventory().getAmountOf(37762) == 0, "9 tarpon -> 1 fish oil");
        require(Math.abs(p.getSkills().getXp(Skills.COOKING) - Math.min(2e8, xp + 120)) < 1e-6 || xp + 120 > 2e8, "120 Cooking XP");
        for (int id : new int[]{37744, 37745, 38627, 37772}) Native950Skilling.giveItem(p, id, 1);
        int bowl = p.getInventory().getItems().getThisItemSlot(37745);
        require(Native950BossHooks.handlesItem(p, 37745, "Mix"), "bowl Mix claimed");
        Native950BossHooks.useInventory(p, bowl, 37745, "Mix");
        ticks(p, 3);
        require(p.getInventory().getAmountOf(37747) == 1, "uncooked arc gumbo mixed");
        Native950Skilling.giveItem(p, 38723, 10); Native950Skilling.giveItem(p, 38728, 1);
        require(Native950BossHooks.handlesItem(p, 38723, "Slice"), "Slice claimed");
        double herb = p.getSkills().getXp(Skills.HERBLORE);
        Native950BossHooks.useInventory(p, p.getInventory().getItems().getThisItemSlot(38723), 38723, "Slice");
        ticks(p, 4);
        require(p.getInventory().getAmountOf(37760) == 2 && p.getInventory().getAmountOf(38723) == 0, "10 wushrooms -> 2 sliced mushrooms");
        require(p.getSkills().getXp(Skills.HERBLORE) > herb || herb >= 2e8, "Herblore XP for slicing");
        System.out.println("PASS: cooking - grill gate, 9 raw tarpon -> fish oil (120 XP) through Native950Cooking, bowl Mix -> uncooked arc gumbo");
    }
}
