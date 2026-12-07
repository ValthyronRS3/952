package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/**
 * BIG8P2 invention: the spring cleaner and native bonus experience (RS3 wiki "Spring cleaner", "Bonus experience").
 * Springs are added and the cleaner operated through encrypted backpack options; research, dismantle (success, partial,
 * failure), the 200-spring upgrade, quick upgrade, high alch and disassembly of salvage from a real adamant dragon kill
 * (its wiki table always drops medium plated adamant salvage) through the native loot path; dismantle rolls pinned.
 * Fails on master: there is no spring cleaner or bonus experience there.
 */
public final class Native950InventionSpringCleanerAcceptance {
    private static int checks;

    /** A pinned roll: nextInt(n) answers {@code roll} (capped to n-1), nextBoolean answers {@code partial}. */
    static Random pinned(int roll, boolean partial) {
        return new Random(7) {
            @Override public int nextInt(int bound) { return Math.min(roll, bound - 1); }
            @Override public boolean nextBoolean() { return partial; }
        };
    }

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950InventionSpringCleanerAcceptance <950-flat-cache>");
        require(NativeCacheVerification.isEnforced(), "Cache verification must remain enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            Native950InventionSpringCleaner.verifyCacheBindings();
            try (Native950InventionP2Fixture f = new Native950InventionP2Fixture("inv-spring")) { run(f); }
            return null;
        }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler failed");
        System.out.println("PASS: " + checks + " checks");
        System.out.println("Native1615 configuration verified separately by SpringUiAcceptance.");
    }

    static int id(String name) { return Native950InventionSpringCleaner.itemNamed(name); }

    static void run(Native950InventionP2Fixture f) throws Exception {
        f.inventor();
        Native950InventionDiscovery.discoverAll(f.player);
        Native950InventionDeviceState.forget(f.player);
        Native950InventionDeviceState s = Native950InventionDeviceState.of(f.player);
        require(s.springs == 0 && s.springsUsed == 0, "Fresh cleaner state is not empty");

        // ---- Springs: "Add to spring cleaner" adds one, "Add all to spring cleaner" the rest (one charge per spring).
        f.give(Native950InventionSpringCleaner.CLEANERS[0], 1);
        f.give(Native950InventionSpringCleaner.SPRING, 300); f.run(2);
        require(f.amount(Native950InventionSpringCleaner.SPRING) == 300, "Springs did not stack");
        int addOne = f.option(Native950InventionSpringCleaner.SPRING, "Add to spring cleaner"), addAll = f.option(Native950InventionSpringCleaner.SPRING, "Add all to spring cleaner");
        require(addOne > 0 && addAll > 0, "Spring options missing");
        f.item(Native950InventionSpringCleaner.SPRING, addOne); f.run(1);
        require(s.springs == 1 && f.amount(Native950InventionSpringCleaner.SPRING) == 299, "Add to spring cleaner did not add one spring: " + s.springs);
        f.item(Native950InventionSpringCleaner.SPRING, addAll); f.run(1);
        require(s.springs == 300 && f.amount(Native950InventionSpringCleaner.SPRING) == 0, "Add all did not add every spring: " + s.springs);
        // Springs used on the cleaner (item on item) route through the same owner.
        require(Native950InventionItems.handlesUse(Native950InventionSpringCleaner.TIGHT_SPRING, Native950InventionSpringCleaner.CLEANERS[0]), "Tight spring on cleaner not routed");
        f.give(Native950InventionSpringCleaner.TIGHT_SPRING, 1); f.run(1);
        Native950InventionItems.use(f.player, f.slot(Native950InventionSpringCleaner.TIGHT_SPRING), Native950InventionSpringCleaner.TIGHT_SPRING,
                f.slot(Native950InventionSpringCleaner.CLEANERS[0]), Native950InventionSpringCleaner.CLEANERS[0]);
        require(s.springs == 301 && f.amount(Native950InventionSpringCleaner.TIGHT_SPRING) == 0, "Tight spring did not charge the cleaner");

        // ---- Operate opens the mode configuration (native1615).
        int operate = f.option(Native950InventionSpringCleaner.CLEANERS[0], "Operate");
        require(operate > 0, "Spring cleaner has no Operate option");
        f.item(Native950InventionSpringCleaner.CLEANERS[0], operate); f.run(1);
        require(Native950InventionSpringUi.opened(f.player), "Operate did not open the spring cleaner configuration");
        Native950InventionSpringUi.close(f.player);

        WorldTile tile = new WorldTile(f.player);
        // ---- Modes off: drops are untouched.
        int body = id("Black dragonhide body");
        require(!Native950InventionSpringCleaner.consume(f.player, new Item(body, 1), tile), "A cleaner with every mode off consumed a drop");

        // ---- Research: floor(258 x 0.75) = 193.5 bonus Crafting XP per body at the base tier; one spring each.
        s.modes[0] = Native950InventionSpringCleaner.MODE_RESEARCH;
        require(Native950InventionSpringCleaner.consume(f.player, new Item(body, 2), tile), "Research did not consume the bodies");
        require(s.springs == 299 && s.springsUsed == 2, "Research did not use one spring per item: " + s.springs + "/" + s.springsUsed);
        require(Math.abs(Native950InventionBonusXp.pool(f.player, Skills.CRAFTING) - 387.0) < 1e-9, "Research bonus XP wrong: " + Native950InventionBonusXp.pool(f.player, Skills.CRAFTING));
        // Bonus XP doubles ordinary awards until spent (the native XP owner draws it).
        double before = f.player.getSkills().getXp(Skills.CRAFTING);
        f.player.getSkills().addXp(Skills.CRAFTING, 100);
        require(Math.abs(f.player.getSkills().getXp(Skills.CRAFTING) - before - 200) < 1e-6, "Bonus XP did not double the award: " + (f.player.getSkills().getXp(Skills.CRAFTING) - before));
        require(Math.abs(Native950InventionBonusXp.pool(f.player, Skills.CRAFTING) - 287.0) < 1e-9, "Bonus pool not drawn down");
        before = f.player.getSkills().getXp(Skills.CRAFTING);
        f.player.getSkills().addXp(Skills.CRAFTING, 1000);
        require(Math.abs(f.player.getSkills().getXp(Skills.CRAFTING) - before - 1287) < 1e-6, "Bonus XP beyond the pool was granted");
        require(Native950InventionBonusXp.pool(f.player, Skills.CRAFTING) == 0, "Bonus pool not emptied");
        // Bows research into Fletching.
        s.modes[1] = Native950InventionSpringCleaner.MODE_RESEARCH;
        require(Native950InventionSpringCleaner.consume(f.player, new Item(id("Magic longbow"), 1), tile), "Bow research failed");
        require(Math.abs(Native950InventionBonusXp.pool(f.player, Skills.FLETCHING) - 68.6) < 1e-9, "Bow research is floor(91.5 x 0.75 to a tenth) Fletching: " + Native950InventionBonusXp.pool(f.player, Skills.FLETCHING));
        // Noted drops are only cleaned by the 9001.
        int noted = Native950InventionMachines.noted(body);
        require(noted > 0 && !Native950InventionSpringCleaner.consume(f.player, new Item(noted, 5), tile), "A base cleaner handled noted drops");

        // ---- Upgrade at 200 springs used: the carried cleaner becomes the 2000, and research doubles.
        require(Native950InventionSpringCleaner.consume(f.player, new Item(body, 197), tile), "Bulk research failed");
        require(s.springsUsed == 200, "Springs used " + s.springsUsed);
        require(f.amount(Native950InventionSpringCleaner.CLEANERS[1]) == 1 && f.amount(Native950InventionSpringCleaner.CLEANERS[0]) == 0, "The cleaner did not upgrade to the 2000");
        double pool = Native950InventionBonusXp.pool(f.player, Skills.CRAFTING);
        require(Native950InventionSpringCleaner.consume(f.player, new Item(body, 1), tile), "2000 research failed");
        require(Math.abs(Native950InventionBonusXp.pool(f.player, Skills.CRAFTING) - pool - 387.0) < 1e-9, "The 2000 does not double research XP");

        // ---- Dismantle: battlestaves (core Battlestaff) to the bank. 70% success at the 2000.
        s.modes[2] = Native950InventionSpringCleaner.MODE_DISMANTLE;
        int staff = id("Water battlestaff"), core = id("Battlestaff"), orb = id("Unpowered orb"), water = id("Water rune"), cosmic = id("Cosmic rune");
        int springs = s.springs;
        Native950InventionSpringCleaner.random = pinned(0, false);
        require(Native950InventionSpringCleaner.consume(f.player, new Item(staff, 1), tile), "Dismantle success refused");
        require(f.player.getBank().containsItem(core, 1) && f.player.getBank().containsItem(orb, 1) && f.player.getBank().containsItem(water, 30) && f.player.getBank().containsItem(cosmic, 3), "Dismantled materials not banked");
        require(s.springs == springs - 1, "Dismantle did not use a spring");
        require(Native950InventionSpringCleaner.dismantleChance(1) == 70 && Native950InventionSpringCleaner.dismantleChance(2) == 72
                && Native950InventionSpringCleaner.dismantleChance(3) == 74 && Native950InventionSpringCleaner.dismantleChance(4) == 75, "Dismantle chances differ from the wiki");
        // Partial: the core survives, at least one other material is destroyed.
        int cores = f.player.getBank().getItem(core).getAmount();
        Native950InventionSpringCleaner.random = pinned(99, true);
        require(Native950InventionSpringCleaner.consume(f.player, new Item(staff, 1), tile), "Partial dismantle refused");
        require(f.player.getBank().getItem(core).getAmount() == cores + 1, "Partial success lost the core material");
        require(s.springs == springs - 2, "Partial success did not use a spring");
        // Full failure: the item stays a drop and no spring is used.
        Native950InventionSpringCleaner.random = pinned(99, false);
        require(!Native950InventionSpringCleaner.consume(f.player, new Item(staff, 1), tile), "A failed dismantle consumed the drop");
        require(s.springs == springs - 2 && f.player.getBank().getItem(core).getAmount() == cores + 1, "A failed dismantle used a spring or banked materials");

        // ---- High alch mode (2000+): a real adamant dragon kill's salvage becomes 6,000 coins and uses a spring.
        s.salvageMode = Native950InventionSpringCleaner.SALVAGE_MODE_ALCH;
        f.player.getInventory().items.set(f.slot(Native950InventionSpringCleaner.CLEANERS[1]), null);
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_POCKET, new Item(Native950InventionSpringCleaner.CLEANERS[1], 1));
        require(Native950InventionSpringCleaner.carriedTier(f.player) == 1, "The 2000 in the pocket slot is not carried");
        int coins = f.amount(995), salvage = 47270;
        springs = s.springs;
        List<FloorItem> floor = kill(f);
        require(f.amount(995) == coins + 6000, "Salvage was not alchemised for 6,000 coins: " + (f.amount(995) - coins));
        require(s.springs == springs - 1, "High alch did not use a spring");
        for (FloorItem it : floor) require(it.getId() != salvage, "The salvage still reached the floor");
        require(!floor.isEmpty(), "The hardened dragon bones did not drop");
        // An unupgraded cleaner in the pocket does nothing ("cannot be worn in the pocket slot until it has been upgraded").
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_POCKET, new Item(Native950InventionSpringCleaner.CLEANERS[0], 1));
        require(Native950InventionSpringCleaner.carriedTier(f.player) == -1, "A base cleaner worked from the pocket slot");
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_POCKET, null);

        // ---- Quick upgrade: 400 backpack springs take the 2000 to the 3000 (no charges gained).
        f.give(Native950InventionSpringCleaner.CLEANERS[1], 1);
        f.give(Native950InventionSpringCleaner.SPRING, 450); f.run(1);
        springs = s.springs;
        int usedBefore = s.springsUsed;
        require(Native950InventionSpringCleaner.quickUpgrade(f.player) == 600 - usedBefore, "Quick upgrade did not spend exactly the springs to the 3000");
        require(f.amount(Native950InventionSpringCleaner.SPRING) == 450 - (600 - usedBefore), "Quick upgrade took the wrong number of springs");
        require(s.springsUsed == 600 && s.springs == springs, "Quick upgrade changed charges or missed the target: " + s.springsUsed);
        require(f.amount(Native950InventionSpringCleaner.CLEANERS[2]) == 1, "Quick upgrade did not make the 3000");

        // ---- Disassembly mode (3000+): no springs, the salvage becomes Invention materials and XP.
        s.salvageMode = Native950InventionSpringCleaner.SALVAGE_MODE_DISASSEMBLE;
        springs = s.springs;
        int[] mats = Native950Invention.materials(f.player);
        long matsBefore = 0; for (int m : mats) matsBefore += m;
        double inv = f.player.getSkills().getXp(Skills.INVENTION);
        floor = kill(f);
        long matsAfter = 0; for (int m : Native950Invention.materials(f.player)) matsAfter += m;
        require(matsAfter > matsBefore, "Disassembly mode added no materials");
        require(f.player.getSkills().getXp(Skills.INVENTION) > inv, "Disassembly mode awarded no Invention XP");
        require(s.springs == springs, "Disassembly mode used a spring");
        for (FloorItem it : floor) require(it.getId() != salvage, "The salvage still reached the floor in disassembly mode");

        // ---- Tag 79 round trip.
        byte[] saved = s.encode();
        Native950InventionDeviceState back = Native950InventionDeviceState.decode(saved);
        require(back.springs == s.springs && back.springsUsed == 600 && back.modes[0] == 1 && back.modes[2] == 2 && back.salvageMode == 2
                && back.bonusTenths[Skills.CRAFTING] == s.bonusTenths[Skills.CRAFTING], "Device state did not round-trip");
        Native950InventionDeviceState.save(f.player);
        Native950InventionDeviceState.forget(f.player);
        require(Native950InventionDeviceState.of(f.player).springs == back.springs, "Device state not restored from feature tag 79");
        require(Native950InventionDeviceState.decode(new byte[]{9, 1, 2}).springs == 0, "A foreign version did not reset");
    }

    /** The kill's wiki-table roll is pinned: u = 0.99 lands the main roll on Coins (124/128..128/128, dropped to the floor)
     *  and misses every pre-roll and tertiary row, so the only salvage is the Always medium plated adamant salvage.
     *  Unpinned, the main roll can add medium bladed / huge plated adamant or medium bladed rune salvage (~23%), which the
     *  cleaner rightly alchemises too (6,000 + 10,000 = 16,000 for the huge plated). */
    static final Native950DropTables.Rolls KILL_ROLLS = new Native950DropTables.Rolls() {
        public double unit() { return 0.99; }
        public int between(int low, int high) { return low; }
    };

    static List<FloorItem> kill(Native950InventionP2Fixture f) {
        com.rs.game.npc.NPC npc = com.rs.game.npc.NPC.createNative950(21135, new WorldTile(f.player.getX() + 1, f.player.getY(), f.player.getPlane()), 1);
        require(npc != null, "Adamant dragon not created");
        Native950NpcDrops.wikiRolls = KILL_ROLLS;
        try { return Native950Loot.createDeathDrops(npc, f.player); } finally { Native950NpcDrops.wikiRolls = Native950DropTables.LIVE; npc.finish(); }
    }

    static void require(boolean value, String message) { checks++; if (!value) throw new AssertionError(message); }
}
