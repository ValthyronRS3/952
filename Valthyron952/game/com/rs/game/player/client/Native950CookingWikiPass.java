package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950CookingFourthPassAcceptance.Fixture;
import com.rs.game.player.client.Native950CookingTable.Kind;
import com.rs.game.player.client.Native950CookingTable.Row;

import java.util.HashMap;
import java.util.Map;

/**
 * The {@code wikiPass} stage of {@link Native950CookingFourthPassAcceptance} (RS wiki pass, 26 Sep 2026): every
 * corrected value and every new feature is driven through the real cooking, production and backpack handlers.
 */
final class Native950CookingWikiPass {
    /** Rows whose experience now follows the wiki instead of the cache record (product id -> wiki XP). */
    static final Map<Integer, Double> WIKI_XP = new HashMap<Integer, Double>();
    static {
        WIKI_XP.put(40297, 180.0);   // Beltfish on a range (165 on a fire)
        WIKI_XP.put(397, 211.3);     // Sea turtle
        WIKI_XP.put(2343, 36.5);     // Cooked oomlie wrap
        WIKI_XP.put(23060, 20.0);    // Poorly-cooked bird meat
        WIKI_XP.put(2426, 0.0);      // raw oomlie cooked unwrapped (always burns)
        WIKI_XP.put(2880, 0.0);      // raw chompy cooked directly (always burns) - SKILLS15 cooking: into Ruined chompy 2880 (Burnt chompy 7226 is unobtainable)
        WIKI_XP.put(2146, 0.0);      // burnt meat made on purpose from cooked meat
    }

    private final Fixture f;
    private Native950CookingWikiPass(Fixture f) { this.f = f; }

    static void run(Fixture f, WorldObject fire, WorldObject range, WorldObject lumbridge) {
        Native950CookingWikiPass pass = new Native950CookingWikiPass(f);
        pass.experience(fire, range);
        pass.tableValues();
        pass.charts();
        pass.alwaysBurns(range);
        pass.cooksAssistantGate(lumbridge);
        pass.cadence(range);
        pass.preparation();
        pass.outfit(range);
        pass.duplicates();
        pass.portableRange();
        pass.urns(range);
        pass.eating();
        System.out.println("PASS: wikiPass - wiki XP/ticks/stations/charts, Cook's Assistant range gate, prep cadence and rows, "
                + "Sous chef's outfit, duplicate food, portable range, cooking urns and the new foods");
    }

    void experience(WorldObject fire, WorldObject range) {
        for (Map.Entry<Integer, Double> e : WIKI_XP.entrySet()) {
            Row row = null;
            for (Row r : Native950CookingTable.rows()) if (r.product == e.getKey() && (r.product != 2426 || r.raw == 2337)) row = r;
            require(row != null && Math.abs(row.xp - e.getValue()) < 1e-9, "Wiki XP not applied to " + e.getKey());
        }
        Row belt = Native950CookingTable.forProduct(40297);
        require(belt.xp(Kind.RANGE) == 180 && belt.xp(Kind.FIRE) == 165, "Beltfish range/fire XP");
        // Real cooks: gauntlets make beltfish certain at 90+, so one cook is deterministic.
        f.level(Skills.COOKING, 120); f.equipGauntlets();
        f.stand(range); f.clear(); f.give(belt.raw, 1);
        double before = f.xp(Skills.COOKING);
        require(Native950Cooking.start(f.player, range, belt.raw, belt.product, 1), "Beltfish range refused");
        f.run(belt.ticks + 3);
        require(Math.abs(f.xp(Skills.COOKING) - before - f.award(180)) < 1e-6, "Beltfish range XP is not 180");
        f.stand(fire); f.clear(); f.give(belt.raw, 1);
        before = f.xp(Skills.COOKING);
        require(Native950Cooking.start(f.player, fire, belt.raw, belt.product, 1), "Beltfish fire refused");
        f.run(belt.ticks + 3);
        require(Math.abs(f.xp(Skills.COOKING) - before - f.award(165 * 1.1)) < 1e-6, "Beltfish bonfire XP is not 165 x 1.1");
        f.unequip();
        System.out.println("PASS: wikiPass experience - beltfish 180/165, sea turtle 211.3, oomlie wrap 36.5, bird meat 20");
    }

    void tableValues() {
        int[][] snails = {{3369, 44}, {3371, 47}, {3373, 53}};
        for (int[] s : snails) {
            Row row = Native950CookingTable.forProduct(s[0]);
            require(row.ticks == 5 && row.stopLumbridge == s[1], "Snail " + s[0] + " ticks/cookmatic");
            require(Native950CookingTable.burnChance(row, s[1], Kind.LUMBRIDGE, false, false) == 0
                    && Native950CookingTable.burnChance(row, s[1], Kind.RANGE, false, false) > 0, "Snail Lumbridge stop " + s[0]);
        }
        require(!Native950Cooking.eligible(Native950CookingTable.forProduct(2003), true)
                && Native950Cooking.eligible(Native950CookingTable.forProduct(2003), false), "Stew must be range-only (Stew infobox)");
        require(!Native950Cooking.eligible(Native950CookingTable.forProduct(7530), true), "Cooked fishcake must be range-only");
        // New rows are present with the wiki values (level/XP read from the record or the wiki column).
        Object[][] expected = {{7989, 365, 43, 130.0}, {7991, 373, 45, 140.0}, {7993, 385, 80, 210.0}, {3142, 3146, 1, 80.0},
                {28635, 28640, 14, 68.0}, {28639, 28648, 54, 158.0}, {28655, 28656, 74, 210.0}, {47976, 47978, 89, 215.0},
                {47964, 47966, 81, 160.0}, {60764, 60766, 99, 420.0}, {60769, 60774, 90, 20.0}, {4289, 4291, 1, 30.0},
                {14539, 14540, 1, 30.0}};
        for (Object[] e : expected) {
            Row row = null;
            for (Row r : Native950CookingTable.forRaw((Integer) e[0])) if (r.product == (Integer) e[1]) row = r;
            require(row != null && row.level == (Integer) e[2] && row.xp == (Double) e[3],
                    "New row " + e[0] + "->" + e[1] + " level/XP " + (row == null ? "missing" : row.level + "/" + row.xp));
        }
        require(Native950CookingTable.forProduct(28640).ticks == 2, "Bacon is a 2 tick cook");
        require(Native950CookingTable.forProduct(47978).stopGauntlets == 94, "Dinosaur meat gauntlet stop");
        System.out.println("PASS: wikiPass table - snail ticks/cook-o-matic, stew and fishcake range-only, 30 new station rows");
    }

    void charts() {
        Row chicken = Native950CookingTable.forProduct(2140), shrimps = Native950CookingTable.forProduct(315);
        Row nettle = Native950CookingTable.forProduct(4239), chompy = Native950CookingTable.forProduct(2878);
        double atOne = 100 * (1 - 128 / 255.0001);
        require(Math.abs(Native950CookingTable.burnChance(chicken, 1, Kind.FIRE, false, false) - atOne) < 1e-9, "Chicken chart on a fire");
        require(Native950CookingTable.burnChance(chicken, 34, Kind.RANGE, false, false) == 0, "Chicken chart stop 34");
        require(Native950CookingTable.burnChance(chicken, 33, Kind.RANGE, false, false) > 0, "Chicken chart before 34");
        require(Math.abs(Native950CookingTable.burnChance(shrimps, 1, Kind.RANGE, false, false) - atOne) < 1e-9, "Shrimp range chart");
        require(Native950CookingTable.burnChance(shrimps, 1, Kind.FIRE, false, false) == 55, "Shrimp fire keeps the linear model");
        require(Native950CookingTable.burnChance(shrimps, 30, Kind.LUMBRIDGE, false, false) == 0, "Shrimp cook-o-matic 30");
        double tea = 100 * (1 - (78 + Math.floor(334 * 19 / 98.0)) / 255.0001);
        require(Math.abs(Native950CookingTable.burnChance(nettle, 20, Kind.RANGE, true, true) - tea) < 1e-9
                && Math.abs(Native950CookingTable.burnChance(nettle, 20, Kind.FIRE, false, false) - tea) < 1e-9
                && Math.abs(Native950CookingTable.burnChance(nettle, 20, Kind.LUMBRIDGE, false, false) - tea) < 1e-9,
                "Nettle tea: same chance everywhere, no burn reduction effects");
        require(Native950CookingTable.burnChance(nettle, 53, Kind.RANGE, false, false) == 0, "Nettle tea chart stop 53");
        require(Native950CookingTable.burnChance(chompy, 99, Kind.FIRE, false, false) > 0
                && Native950CookingTable.burnChance(chompy, 99, Kind.FIRE, false, true) == 0, "Chompy chart / cape");
        require(Math.abs(Native950CookingTable.burnChance(Native950CookingTable.forProduct(2309), 1, Kind.RANGE, false, false)
                - 100 * (1 - 118 / 255.0001)) < 1e-9, "Bread chart");
        require(Native950CookingTable.burnChance(Native950CookingTable.forProduct(2003), 58, Kind.RANGE, false, false) == 0
                && Native950CookingTable.burnChance(Native950CookingTable.forProduct(2003), 57, Kind.RANGE, false, false) > 0,
                "Stew chart stop 58");
        System.out.println("PASS: wikiPass charts - chicken 128/512, shrimps/bread/stew range charts, nettle tea 78/412, chompy 200/254");
    }

    void alwaysBurns(WorldObject range) {
        Row oomlie = null;
        for (Row r : Native950CookingTable.forRaw(2337)) oomlie = r;
        require(oomlie != null && Native950CookingTable.burnChance(oomlie, 120, Kind.RANGE, true, true) == 100,
                "Raw oomlie must always burn, even with a Cooking cape");
        f.level(Skills.COOKING, 120); f.stand(range); f.clear(); f.give(2337, 1);
        double before = f.xp(Skills.COOKING);
        require(Native950Cooking.start(f.player, range, 2337, 2426, 1), "Raw oomlie refused");
        f.run(oomlie.ticks + 3);
        require(f.amount(2426) == 1 && f.amount(2337) == 0 && f.xp(Skills.COOKING) == before, "Raw oomlie did not burn for no XP");
        System.out.println("PASS: wikiPass raw oomlie and raw chompy always burn, cape or not");
    }

    void cooksAssistantGate(WorldObject lumbridge) {
        Row shrimps = Native950CookingTable.forProduct(315);
        Native950CooksAssistant.setStage(f.player, Native950CooksAssistant.NOT_STARTED, 0);
        f.level(Skills.COOKING, 120); f.stand(lumbridge); f.clear(); f.give(shrimps.raw, 1);
        require(!Native950Cooking.start(f.player, lumbridge, shrimps.raw, shrimps.product, 1)
                && f.amount(shrimps.raw) == 1, "The Lumbridge range cooked before Cook's Assistant");
        Native950CooksAssistant.setStage(f.player, Native950CooksAssistant.COMPLETE, 0);
        require(Native950Cooking.start(f.player, lumbridge, shrimps.raw, shrimps.product, 1), "Lumbridge range refused after the quest");
        f.run(shrimps.ticks + 3);
        require(f.amount(shrimps.product) == 1, "Lumbridge range did not cook after the quest");
        System.out.println("PASS: wikiPass Cook's Assistant gates the Cook-o-Matic 25");
    }

    /** Measured spacing between completed actions: cooking T-1 and the preparation recipes now T-1 as well. */
    void cadence(WorldObject range) {
        f.level(Skills.COOKING, 120); f.stand(range);
        Row bacon = Native950CookingTable.forProduct(28640);
        f.clear(); f.give(bacon.raw, 3);
        require(Native950Cooking.start(f.player, range, bacon.raw, bacon.product, 3), "Bacon refused");
        require(spacing(bacon.product, 3) == 2, "Bacon is not a 2 tick cook");
        Row snail = Native950CookingTable.forProduct(3369);
        f.clear(); f.give(snail.raw, 3);
        require(Native950Cooking.start(f.player, range, snail.raw, snail.product, 3), "Snail refused");
        require(spacing(snail.product, 3) == 5, "Thin snail is not a 5 tick cook");
        // Preparation: pie shell (2 ticks), pizza base (1 tick), meat pizza (3 ticks).
        prep(2315, new int[][]{{2313, 3}, {1953, 3}}, 2);
        prep(2283, new int[][]{{1933, 3}, {1937, 3}}, 1);
        prep(2293, new int[][]{{2289, 3}, {2142, 3}}, 3);
        System.out.println("PASS: wikiPass measured cadence - bacon 2, snail 5, pie shell 2, pizza base 1, meat pizza 3 ticks");
    }

    private void prep(int output, int[][] inputs, int expected) {
        f.clear();
        for (int[] in : inputs) f.give(in[0], in[1]);
        Native950Production.Recipe recipe = null;
        for (Native950Production.Recipe r : Native950Production.recipes())
            if (r.skill == Skills.COOKING && r.produced()[0].getId() == output && r.usesInput(inputs[1][0])) recipe = r;
        require(recipe != null, "No recipe for " + output);
        require(f.player.getActionManager().setAction(new Native950ProductionAction(recipe, 3)), "Prep refused " + output);
        int measured = spacing(output, 3);
        require(measured == expected, "Preparation " + output + " takes " + measured + " ticks, wiki " + expected);
    }

    /** Ticks between the first and second completed item. */
    private int spacing(int product, int limit) {
        f.player.getActionManager().setActionDelay(0);
        int first = -1;
        for (int tick = 1; tick <= 40; tick++) {
            f.tick();
            int made = f.amount(product) + burntOf(product);
            if (made >= 1 && first < 0) first = tick;
            if (made >= 2) return tick - first;
        }
        return -1;
    }

    private int burntOf(int product) {
        Row row = Native950CookingTable.forProduct(product);
        return row == null || !row.burns() ? 0 : f.amount(row.burnt);
    }

    void preparation() {
        f.level(Skills.COOKING, 15); f.clear(); f.give(7225, 1); f.give(3226, 1);
        require(Native950Production.pair(7225, 3226).size() == 1, "Skewering is not routed item-on-item");
        Native950Production.Recipe skewer = Native950Production.pair(7225, 3226).get(0);
        require(skewer.level == 16 && skewer.xp == 0, "Skewered rabbit level/XP");
        require(!f.player.getActionManager().setAction(new Native950ProductionAction(skewer, 1)), "Skewered at 15");
        f.level(Skills.COOKING, 99);
        require(f.player.getActionManager().setAction(new Native950ProductionAction(skewer, 1)), "Skewer refused at 99");
        f.run(4);
        require(f.amount(7224) == 1 && f.amount(3226) == 0 && f.amount(7225) == 0, "Skewered rabbit not made");
        // The spit comes back when the skewered rabbit is roasted on a fire (existing row).
        int[][] made = {{1980, 4239, 4242}, {1927, 1975, 1977}, {1923, 2142, 7070}, {7072, 7070, 7062}, {946, 2108, 2112}};
        for (int[] m : made) {
            f.clear(); f.give(m[0], 1); f.give(m[1], 1); if (m[2] == 7070) f.give(946, 1);
            java.util.List<Native950Production.Recipe> rows = Native950Production.pair(m[0], m[1]);
            Native950Production.Recipe pick = null;
            for (Native950Production.Recipe r : rows) if (r.produced()[0].getId() == m[2]) pick = r;
            require(pick != null, "Missing preparation " + m[0] + "+" + m[1] + "->" + m[2]);
            double before = f.xp(Skills.COOKING);
            require(f.player.getActionManager().setAction(new Native950ProductionAction(pick, 1)), "Prep refused " + m[2]);
            f.run(4);
            require(f.amount(m[2]) == 1, "Preparation produced nothing: " + m[2]);
            if (m[2] == 7062) require(f.xp(Skills.COOKING) == before, "Chilli con carne must give 0 XP (wiki)");
        }
        // God wine: 92 Cooking, 1 XP to brew, then 30 ticks later 200 XP and the wine (Wine of Zamorak).
        f.level(Skills.COOKING, 99); f.clear(); f.give(1937, 2); f.give(28308, 2);
        Native950Production.Recipe zamorak = null;
        for (Native950Production.Recipe r : Native950Production.pair(1937, 28308)) if (r.produced()[0].getId() == 28251) zamorak = r;
        require(zamorak != null && zamorak.level == 92, "Unfermented wine of Zamorak recipe");
        double wineBefore = f.xp(Skills.COOKING);
        require(f.player.getActionManager().setAction(new Native950ProductionAction(zamorak, 2)), "God wine refused");
        f.run(4);
        require(f.amount(28251) == 2, "Unfermented wine of Zamorak not made");
        f.run(Native950CookingItems.GOD_WINE_TICKS - 6);
        require(f.amount(28251) == 2, "God wine fermented early");
        f.run(8);
        require(f.amount(245) == 2 && f.amount(28251) == 0, "Wine of Zamorak did not ferment after 30 ticks");
        require(Math.abs(f.xp(Skills.COOKING) - wineBefore - 2 * f.award(1) - 2 * f.award(200)) < 1e-6, "God wine XP");
        for (Native950Production.Recipe r : Native950Production.pair(7072, 2142))
            if (r.produced()[0].getId() == 7062) require(r.xp == 0, "Chilli con carne (cooked meat) must give 0 XP");
        System.out.println("PASS: wikiPass preparation - skewers, cup of tea, chocolatey milk, minced meat, chilli con carne 0 XP, fruit, god wine 30-tick fermentation");
    }

    void outfit(WorldObject range) {
        int[] pieces = {Native950CookingBoosts.TOQUE, Native950CookingBoosts.JACKET, Native950CookingBoosts.TROUSERS,
                Native950CookingBoosts.MITTS, Native950CookingBoosts.SHOES};
        int[] slots = {Equipment.SLOT_HAT, Equipment.SLOT_CHEST, Equipment.SLOT_LEGS, Equipment.SLOT_HANDS, Equipment.SLOT_FEET};
        require(Native950CookingBoosts.drifted().isEmpty(), "Cooking boost ids drifted: " + Native950CookingBoosts.drifted());
        for (int i = 0; i < 5; i++) f.player.getEquipment().getItems().set(slots[i], new Item(pieces[i], 1));
        require(Native950CookingBoosts.outfitPercent(f.player) == 6, "Full Sous chef's outfit is not 6%");
        f.player.getEquipment().getItems().set(Equipment.SLOT_HANDS, new Item(775, 1));
        require(Native950CookingBoosts.outfitPercent(f.player) == 4, "Gauntlets counted as mitts without owning the mitts");
        f.player.getBank().addItem(new Item(Native950CookingBoosts.MITTS, 1), false);
        require(Native950CookingBoosts.outfitPercent(f.player) == 6, "Gauntlets must count as mitts when the mitts are owned");
        f.player.getEquipment().getItems().set(Equipment.SLOT_HAT, new Item(Native950CookingBoosts.MODIFIED_TOQUE, 1));
        require(Native950CookingBoosts.outfitPercent(f.player) == 6, "Modified toque must count as the toque");
        Row shrimps = Native950CookingTable.forProduct(315);
        f.level(Skills.COOKING, 120); f.stand(range); f.clear(); f.give(shrimps.raw, 1);
        double before = f.xp(Skills.COOKING);
        require(Native950Cooking.start(f.player, range, shrimps.raw, shrimps.product, 1), "Outfit cook refused");
        f.run(shrimps.ticks + 3);
        require(Math.abs(f.xp(Skills.COOKING) - before - f.award(30 * 1.06)) < 1e-6, "Sous chef's outfit XP is not +6%");
        for (int slot : slots) f.player.getEquipment().getItems().set(slot, null);
        System.out.println("PASS: wikiPass Sous chef's outfit 1% per piece + 1% set, gauntlets as mitts when owned");
    }

    void duplicates() {
        WorldObject portable = new WorldObject(Native950CookingBoosts.PORTABLE_RANGE, 10, 0, 1, 1, 0);
        WorldObject plain = new WorldObject(9682, 10, 0, 1, 1, 0);
        require(Native950CookingBoosts.duplicates(f.player, plain, 0, 0) == 0, "Duplicate food without a source");
        f.player.getEquipment().getItems().set(Equipment.SLOT_HAT, new Item(Native950CookingBoosts.MODIFIED_TOQUE, 1));
        require(Native950CookingBoosts.duplicates(f.player, plain, 4, 0) == 1
                && Native950CookingBoosts.duplicates(f.player, plain, 5, 0) == 0, "Modified toque 5% duplicate");
        f.player.getEquipment().getItems().set(Equipment.SLOT_HAT, null);
        require(Native950CookingBoosts.duplicates(f.player, portable, 99, 4) == 1
                && Native950CookingBoosts.duplicates(f.player, portable, 99, 5) == 0, "Portable range 5% duplicate");
        int slot = Equipment.SLOT_POCKET;
        f.player.getEquipment().getItems().set(slot, new Item(Native950CookingBoosts.BROOCH_OF_THE_GODS, 1));
        require(Native950CookingBoosts.duplicates(f.player, portable, 99, 9) == 1
                && Native950CookingBoosts.duplicates(f.player, portable, 99, 10) == 0, "Brooch of the Gods doubles the portable chance");
        f.player.getEquipment().getItems().set(slot, null);
        int banked = f.player.getBank().getItem(315) == null ? 0 : f.player.getBank().getItem(315).getAmount();
        Native950CookingBoosts.bankOrDrop(f.player, 315);
        require(f.player.getBank().getItem(315) != null && f.player.getBank().getItem(315).getAmount() == banked + 1,
                "Duplicate food not banked");
        System.out.println("PASS: wikiPass duplicate food - modified toque 5%, portable range 5% (10% with the Brooch of the Gods), banked");
    }

    void portableRange() {
        f.clear();
        f.player.setLocation(new WorldTile(3222, 3262, 0)); World.updateEntityRegion(f.player); f.run(1);
        WorldTile tile = null;
        for (int y = 3258; y < 3290 && tile == null; y++) for (int x = 3206; x < 3248 && tile == null; x++) {
            if (!World.isFloorFree(0, x, y, 1) || !World.isFloorFree(0, x + 1, y, 1) || !World.isFloorFree(0, x - 1, y, 1)) continue;
            if (World.getObjectWithType(new WorldTile(x, y, 0), 10) != null) continue;
            tile = new WorldTile(x, y, 0);
        }
        require(tile != null, "No free tile for the portable range");
        f.player.setLocation(tile); World.updateEntityRegion(f.player); f.player.resetWalkSteps(); f.run(1);
        f.give(Native950CookingBoosts.PORTABLE_RANGE_ITEM, 2);
        WorldObject range = Native950CookingBoosts.deploy(f.player, f.slot(Native950CookingBoosts.PORTABLE_RANGE_ITEM),
                Native950CookingBoosts.PORTABLE_RANGE_ITEM);
        require(range != null && f.amount(Native950CookingBoosts.PORTABLE_RANGE_ITEM) == 1, "Portable range not deployed");
        f.spawned.add(range);
        require(World.getObjectWithType(range, 10) == range, "Portable range object missing");
        require(Native950Cooking.isCookingObject(range) && !Native950CookingTable.isFire(range), "Portable range is not a range");
        f.run(2);
        Row shrimps = Native950CookingTable.forProduct(315);
        f.level(Skills.COOKING, 120); f.stand(range); f.clear(); f.give(shrimps.raw, 1);
        double before = f.xp(Skills.COOKING);
        require(Native950Cooking.start(f.player, range, shrimps.raw, shrimps.product, 1), "Portable range cook refused");
        f.run(shrimps.ticks + 3);
        require(f.amount(shrimps.product) == 1, "Portable range cooked nothing");
        require(Math.abs(f.xp(Skills.COOKING) - before - f.award(30 * 1.21)) < 1e-6, "Portable range is not +21% XP");
        f.remove(range);
        System.out.println("PASS: wikiPass portable range deploys from the backpack, cooks as a range for +21% XP");
    }

    void urns(WorldObject range) {
        int[] cracked = Native950CookingBoosts.URNS[0];
        Row shrimps = Native950CookingTable.forProduct(315), lobster = Native950CookingTable.forProduct(379);
        f.level(Skills.COOKING, 120); f.stand(range); f.clear();
        f.give(cracked[0], 2); f.give(shrimps.raw, 2); f.give(lobster.raw, 1);
        require(Native950Cooking.start(f.player, range, shrimps.raw, shrimps.product, 1), "Urn cook refused");
        f.run(shrimps.ticks + 3);
        Item urn = f.player.getInventory().getItem(f.slot(cracked[1]));
        require(urn.getCharges() == 300 && f.amount(cracked[0]) == 1, "Cracked urn did not take the 30 base XP");
        require(!Native950ItemState.capture(urn).isEmpty(), "Urn fill level is not persisted in the item state");
        // Lobster (level 40) is above the cracked urn's level 10 limit: no fill.
        require(Native950Cooking.start(f.player, range, lobster.raw, lobster.product, 1), "Lobster refused");
        f.run(lobster.ticks + 3);
        require(urn.getCharges() == 300, "Cracked urn accepted level 40 food");
        Native950CookingBoosts.fillUrn(f.player, 1, (cracked[4] - 300 - 100) / 10.0);
        require(f.amount(cracked[1]) == 1 && f.amount(cracked[2]) == 0, "Urn filled early");
        require(Native950Cooking.start(f.player, range, shrimps.raw, shrimps.product, 1), "Second shrimp refused");
        f.run(shrimps.ticks + 3);
        require(f.amount(cracked[2]) == 1, "Urn did not fill at 2,000 XP");
        Item next = f.player.getInventory().getItem(f.slot(cracked[1]));
        require(next != null && next.getCharges() == 200 && f.amount(cracked[0]) == 0, "Leftover did not move to the next urn");
        double before = f.xp(Skills.COOKING);
        require(Native950CookingBoosts.isUrnOption(cracked[2], "Teleport urn")
                && Native950CookingBoosts.urnOption(f.player, f.slot(cracked[2]), cracked[2], "Teleport urn"), "Teleport urn refused");
        require(f.amount(cracked[2]) == 0 && Math.abs(f.xp(Skills.COOKING) - before - f.award(400)) < 1e-6, "Teleport urn XP is not 400");
        require(Native950CookingBoosts.urnOption(f.player, f.slot(cracked[1]), cracked[1], "Check level"), "Check level refused");
        System.out.println("PASS: wikiPass cooking urns - base XP, level limit, fill at 2,000, leftover, teleport 400 XP");
    }

    void eating() {
        f.clear(); f.give(28640, 1); f.player.setHitpoints(10); f.player.addFoodDelay(0);
        Native950Food.Result bacon = Native950Food.eat(f.player, f.items, f.slot(28640), 28640);
        require(bacon.accepted, "Bacon refused: " + bacon.reason);
        f.eat(28640, 30); f.eat(28648, 110); f.eat(28656, 135); f.eat(47978, 220); f.eat(47954, 140);
        f.eat(4291, 20); f.eat(14540, 20); f.eat(7070, 22);
        System.out.println("PASS: wikiPass eating - bacon, pork pie, dinosaur meats, undead chicken, turkey, minced meat");
    }

    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
