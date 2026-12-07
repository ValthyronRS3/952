package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950CookingTable.Churn;
import com.rs.game.player.client.Native950CookingTable.Kind;
import com.rs.game.player.client.Native950CookingTable.Row;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Fourth-pass Cooking acceptance: every table row cooks at the right station for the wiki base
 * experience, the burn model honours the per-station stop levels, gauntlets, a Cooking cape and the
 * Lumbridge range, the dairy churn, cheese slicing and wine fermentation work, and the new eating
 * values are applied. Read-only cache, embedded channel, no listener and no account file.
 */
public final class Native950CookingFourthPassAcceptance {
    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: Native950CookingFourthPassAcceptance <cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            Native950CookingAssets.verifyCacheBindings();
            try (Fixture f = new Fixture()) { f.check(); }
            return null;
        }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failed");
        System.out.println("PASS: fourth-pass Cooking tables, stations, burn model, churn, cheese, wine and eating");
    }

    static final class Fixture implements AutoCloseable {
        final EmbeddedChannel channel = new EmbeddedChannel();
        final Player player = Player.createNative950("cook4", new WorldTile(3217, 3258, 0), channel);
        final Native950Containers items;
        final List<WorldObject> spawned = new ArrayList<WorldObject>();

        Fixture() {
            player.setActive(true); player.setRunning(true); Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            items = new Native950Containers(player,
                    new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops());
            Native950Skilling.attach(player, items);
        }

        void check() {
            List<Row> rows = Native950CookingTable.rows();
            require(rows.size() >= 85, "Too few Cooking rows: " + rows.size());
            // SKILLS15 cooking: + the four cream cheeses (Cream cheese pages: Dairy churn, 8 ticks, bucket back) the 6-row pin lacked
            require(Native950CookingTable.churns().size() == 10, "Expected 10 churn rows");
            checkTableAgainstCache(rows);
            checkOptionSpellings();
            WorldObject fire = station(70755), range = station(9682), lumbridge = station(114), churn = station(35931);
            require(Native950Cooking.isCookingObject(fire) && Native950Cooking.isCookingObject(range)
                    && Native950Cooking.isCookingObject(lumbridge), "Station not admitted");
            require(Native950Churning.isChurn(churn), "Dairy churn not admitted");
            checkEveryRow(fire, range);
            checkExperience(range, fire);
            checkBurnModel(range, fire, lumbridge);
            checkCadence(range);
            checkChurn(churn);
            checkCheese();
            checkWine();
            checkEating();
            checkCancellation(range);
            // RS wiki pass (26 Sep 2026): corrected values and new features through the real handlers.
            Native950CookingWikiPass.run(this, fire, range, lumbridge);
        }

        /** Level and experience must be exactly what the 950 cache production record stores. */
        void checkTableAgainstCache(List<Row> rows) {
            for (Row row : rows) {
                com.rs.cache.loaders.ItemDefinitions d = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(row.record);
                require(d.getCSOpcode(2645, 0) == row.level, "Level drift for " + row.product);
                // RS wiki pass (26 Sep 2026): the wiki wins over the cache; the rows it re-prices are checked
                // against their wiki value in the wikiPass stage instead.
                require(Native950CookingWikiPass.WIKI_XP.containsKey(row.product)
                        || d.getCSOpcode(2697, -1) == (int) Math.round(row.xp * 10), "XP drift for " + row.product);
                require(Native950CookingAssets.item(row.raw) && Native950CookingAssets.item(row.product)
                        && Native950CookingAssets.item(row.record), "Unpinned row " + row.product);
                require(row.burnt == 0 || Native950CookingAssets.item(row.burnt), "Unpinned burnt " + row.burnt);
            }
            System.out.println("PASS: " + rows.size() + " cooking rows match the 950 cache level and base XP records");
        }

        void checkOptionSpellings() {
            for (String option : new String[]{"Cook", "Cook-at", "Cook at", "Cook-on", "Cook on"})
                require(Native950Cooking.isCookOption(option), "Rejected retail Cook spelling " + option);
            for (String option : new String[]{"Use", "Light", "Cook something", null})
                require(!Native950Cooking.isCookOption(option), "Accepted non-Cook option " + option);
            // The Al Kharid range ("Cook at") and the eternal fires ("Cook at") are ordinary stations.
            for (int id : new int[]{76295, 2732, 43897, 21285, 24283, 12269}) {
                WorldObject object = station(id);
                require(Native950Cooking.isCookingObject(object), "Natural station " + id + " not routed");
                remove(object);
            }
            System.out.println("PASS: every 950 Cook option spelling and the natural stations route");
        }

        /** Every row cooks one item at the right station and is refused at the wrong one. */
        void checkEveryRow(WorldObject fire, WorldObject range) {
            level(Skills.COOKING, 120);
            int cooked = 0;
            for (Row row : Native950CookingTable.rows()) {
                boolean fireOk = Native950Cooking.eligible(row, true);
                WorldObject station = fireOk ? fire : range;
                clear(); give(row.raw, 1); stand(station);
                require(Native950Cooking.start(player, station, row.raw, row.product, 1),
                        "Cannot cook " + row.product + " at " + (fireOk ? "a fire" : "a range"));
                run(row.ticks + 3);
                // Foods that never stop burning keep a small residual chance even at 120.
                boolean certain = Native950CookingTable.burnChance(row, 120, fireOk ? Kind.FIRE : Kind.RANGE, false, false) == 0;
                int made = amount(row.product) + (row.burns() && row.burnt != row.product ? amount(row.burnt) : 0);
                require(made == 1, "Nothing made for " + row.product + " (row raw " + row.raw + ")");
                if (certain) require(amount(row.product) == 1, "Burnt " + row.product + " above its stop level");
                for (int extra : row.extra()) require(amount(extra) >= 1, "Lost extra output " + extra);
                if (row.station != Native950CookingTable.Station.ANY) {
                    WorldObject wrong = row.station == Native950CookingTable.Station.RANGE ? fire : range;
                    clear(); give(row.raw, 1); stand(wrong);
                    Native950Cooking.start(player, wrong, row.raw, row.product, 1);
                    run(row.ticks + 3);
                    require(amount(row.product) == 0 && amount(row.raw) == 1,
                            "Wrong station accepted for " + row.product);
                }
                cooked++;
            }
            System.out.println("PASS: " + cooked + " rows cooked at their correct station and refused at the wrong one");
        }

        /** The base experience passed to Skills.addXp must be the wiki/cache value, not 40% of it. */
        void checkExperience(WorldObject range, WorldObject fire) {
            Row shark = Native950CookingTable.forProduct(385);
            require(shark != null && shark.xp == 210, "Shark base XP is not 210");
            level(Skills.COOKING, 120);
            // Merge round 2: the range sample needs the same treatment the bonfire sample below already
            // has. Shark has no burn stop level, so Native950CookingTable keeps its documented
            // NEVER_STOP_FLOOR of 1% even at Cooking 120 and one cook in about a hundred burns and
            // pays nothing. Cook until one does not burn; the assertion itself is unchanged.
            double before = 0, cooked = 0;
            for (int attempt = 0; attempt < 8 && cooked == 0; attempt++) {
                stand(range); clear(); give(shark.raw, 1);
                before = xp(Skills.COOKING);
                require(Native950Cooking.start(player, range, shark.raw, shark.product, 1), "Shark cook refused");
                run(shark.ticks + 3);
                cooked = xp(Skills.COOKING) - before;
            }
            double base = award(shark.xp), old = award(shark.xp * 0.4);
            require(Math.abs(cooked - base) < 1e-6, "Cooking awarded " + cooked + " instead of the base " + base);
            require(Math.abs(cooked - old) > 1e-6, "The inherited 0.4 Cooking XP multiplier is still applied");
            // Player-lit fires (bonfires) pay a tenth more; every other station pays the base value.
            // Shark has no burn stop level on a fire, so Native950CookingTable keeps the documented
            // NEVER_STOP_FLOOR of 1% even at level 120: a single cook burns about once in a hundred
            // runs and pays nothing. Cook until one does not burn instead of asserting on one roll -
            // the assertion itself is unchanged, it is the sampling that was unsound.
            double bonfire = 0;
            for (int attempt = 0; attempt < 8 && bonfire == 0; attempt++) {
                stand(fire); clear(); give(shark.raw, 1);
                before = xp(Skills.COOKING);
                require(Native950Cooking.start(player, fire, shark.raw, shark.product, 1), "Bonfire cook refused");
                run(shark.ticks + 3);
                bonfire = xp(Skills.COOKING) - before;
            }
            require(Math.abs(bonfire - award(shark.xp * 1.1)) < 1e-6, "Bonfire bonus missing: " + bonfire);
            // A burnt item awards nothing.
            Row sailfish = Native950CookingTable.forProduct(42251);
            level(Skills.COOKING, 99);
            stand(range); clear(); give(sailfish.raw, 20);
            before = xp(Skills.COOKING);
            require(Native950Cooking.start(player, range, sailfish.raw, sailfish.product, 20), "Sailfish cook refused");
            run(20 * sailfish.ticks + 30);
            int good = amount(sailfish.product), bad = amount(sailfish.burnt);
            require(good + bad == 20, "Sailfish batch lost items");
            require(Math.abs((xp(Skills.COOKING) - before) - award(sailfish.xp) * good) < 1e-3,
                    "Burnt sailfish awarded experience");
            System.out.println("PASS: base XP without the 0.4 multiplier, +10% on a player fire, none for burnt food");
        }

        void checkBurnModel(WorldObject range, WorldObject fire, WorldObject lumbridge) {
            Row lobster = Native950CookingTable.forProduct(379);
            Row shark = Native950CookingTable.forProduct(385);
            Row trout = Native950CookingTable.forProduct(333);
            require(Native950CookingTable.burnChance(lobster, 74, Kind.RANGE, false, false) == 0, "Lobster still burns at 74");
            require(Native950CookingTable.burnChance(lobster, 64, Kind.RANGE, false, false) > 0, "Lobster stops too early");
            require(Native950CookingTable.burnChance(lobster, 64, Kind.RANGE, true, false) == 0, "Gauntlets ignored for lobster");
            require(Native950CookingTable.burnChance(lobster, 73, Kind.LUMBRIDGE, false, false) == 0, "Lumbridge range bonus missing");
            require(Native950CookingTable.burnChance(lobster, 73, Kind.RANGE, false, false) > 0, "Ordinary range stopped at the Lumbridge level");
            require(Native950CookingTable.burnChance(trout, 46, Kind.LUMBRIDGE, false, false) == 0, "Lumbridge trout bonus missing");
            require(Native950CookingTable.burnChance(shark, 120, Kind.RANGE, false, false) > 0, "Shark stops burning without gauntlets");
            require(Native950CookingTable.burnChance(shark, 94, Kind.RANGE, true, false) == 0, "Gauntlets ignored for shark");
            require(Native950CookingTable.burnChance(shark, 80, Kind.RANGE, false, true) == 0, "Cooking cape ignored");
            require(Native950CookingTable.burnChance(Native950CookingTable.forProduct(2149), 53, Kind.FIRE, false, false) == 0,
                    "Lava eel must never burn");
            // 200 live attempts at the stop level must produce no burnt item at all.
            level(Skills.COOKING, 74);
            stand(range);
            int burnt = 0;
            for (int batch = 0; batch < 8; batch++) {
                clear(); give(lobster.raw, 25);
                require(Native950Cooking.start(player, range, lobster.raw, lobster.product, 25), "Lobster batch refused");
                run(25 * lobster.ticks + 30);
                burnt += amount(lobster.burnt);
            }
            require(burnt == 0, "Lobster burnt " + burnt + " times at its stop level");
            // Without gauntlets a shark can still burn at 99; with them it never does at 94.
            level(Skills.COOKING, 99);
            int sharkBurnt = 0;
            for (int batch = 0; batch < 12; batch++) {
                clear(); give(shark.raw, 25);
                require(Native950Cooking.start(player, range, shark.raw, shark.product, 25), "Shark batch refused");
                run(25 * shark.ticks + 30);
                sharkBurnt += amount(shark.burnt);
            }
            require(sharkBurnt > 0, "Shark never burnt in 300 attempts at 99 without gauntlets");
            equipGauntlets();
            level(Skills.COOKING, 94);
            int gauntletBurnt = 0;
            for (int batch = 0; batch < 8; batch++) {
                clear(); give(shark.raw, 25);
                require(Native950Cooking.start(player, range, shark.raw, shark.product, 25), "Gauntlet shark batch refused");
                run(25 * shark.ticks + 30);
                gauntletBurnt += amount(shark.burnt);
            }
            require(gauntletBurnt == 0, "Cooking gauntlets did not stop shark burning at 94");
            unequip();
            System.out.println("PASS: per-station burn stops, Cooking gauntlets, Cooking cape and the Lumbridge range");
        }

        void checkCadence(WorldObject range) {
            level(Skills.COOKING, 120);
            stand(range);
            Row shrimps = Native950CookingTable.forProduct(315);
            clear(); give(shrimps.raw, 3);
            require(Native950Cooking.start(player, range, shrimps.raw, shrimps.product, 3), "Cadence fixture refused");
            player.getActionManager().setActionDelay(0);
            run(1);
            require(amount(shrimps.product) == 1, "First shrimp did not cook immediately");
            run(3);
            require(amount(shrimps.product) == 1, "Shrimps cooked faster than the wiki's 4 ticks");
            run(1);
            require(amount(shrimps.product) == 2, "Shrimps did not cook on the fourth tick");
            System.out.println("PASS: the wiki 4 tick cooking cadence");
        }

        void checkChurn(WorldObject churn) {
            level(Skills.COOKING, 120);
            stand(churn);
            for (Churn row : Native950CookingTable.churns()) {
                clear(); give(row.input, 1);
                double before = xp(Skills.COOKING);
                require(Native950Churning.start(player, churn, row.record, 1), "Churn refused for " + row.product);
                run(row.ticks + 3);
                require(amount(row.product) == 1, "Churn produced nothing for " + row.product);
                if (row.returns > 0) require(amount(row.returns) == 1, "Churn kept the bucket for " + row.product);
                require(Math.abs((xp(Skills.COOKING) - before) - award(row.xp)) < 1e-6, "Churn XP wrong for " + row.product);
            }
            // A full backpack of milk cannot churn: the returned bucket has nowhere to go.
            clear();
            for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, new Item(1927, 1));
            double before = xp(Skills.COOKING);
            Native950Churning.start(player, churn, 2130, 1);
            run(12);
            require(amount(1927) == 28 && xp(Skills.COOKING) == before, "Full backpack churn mutated the backpack");
            // A removed churn cancels the action without consuming anything.
            clear(); give(1927, 2);
            require(Native950Churning.start(player, churn, 2130, 2), "Churn cancellation fixture refused");
            World.removeObject(churn); spawned.remove(churn);
            run(12);
            require(amount(1927) == 2, "Removed churn kept churning");
            System.out.println("PASS: all 6 dairy churn rows, bucket return, full backpack and stale object safety");
        }

        void checkCheese() {
            level(Skills.COOKING, 47);
            clear(); give(18789, 1); give(946, 1);
            require(!Native950CookingItems.slice(player, slot(18789), 18789, "Slice"), "Cheese slicing ignored level 48");
            level(Skills.COOKING, 99);
            clear(); give(18789, 1);
            Native950Toolbelt.restore(player, new int[0]);
            require(Native950Toolbelt.has(player, 946), "Fixture tool belt has no knife");
            double before = xp(Skills.COOKING);
            require(Native950CookingItems.slice(player, slot(18789), 18789, "Slice"), "Cheese slicing refused with a belt knife");
            run(3);
            require(amount(1985) == 1, "Cheese slicing produced no wedge");
            require(Math.abs((xp(Skills.COOKING) - before) - award(4)) < 1e-6, "Cheese wedge XP is not 4");
            clear(); give(18789, 1);
            require(Native950CookingItems.slice(player, slot(18789), 18789, "Slice-all"), "Slice-all refused");
            run(400);
            require(amount(18789) == 0, "Slice-all never used up the wheel");
            require(amount(1985) >= 1 && amount(1985) <= 27, "Slice-all wedge count out of range: " + amount(1985));
            require(Native950CookingItems.successChance(40, 175, 99) > Native950CookingItems.successChance(40, 175, 48),
                    "Cheese life chart does not improve with level");
            System.out.println("PASS: cheese wheel slicing, level gate, belt knife, 4 XP per wedge and the three lives");
        }

        void checkWine() {
            level(Skills.COOKING, 68);
            clear(); give(1995, 10);
            double before = xp(Skills.COOKING);
            Native950CookingItems.schedule(player);
            run(Native950CookingItems.WINE_FERMENT_TICKS - 1);
            require(amount(1995) == 10, "Wine fermented before 26 ticks");
            run(3);
            require(amount(1995) == 0, "Wine did not ferment after 26 ticks");
            require(amount(1993) == 10 && amount(1991) == 0, "Level 68 still produced bad wine");
            require(Math.abs((xp(Skills.COOKING) - before) - award(Native950CookingItems.WINE_XP) * 10) < 1e-3,
                    "Jug of wine XP is not 200 each");
            level(Skills.COOKING, 35);
            clear(); give(1995, 20);
            Native950CookingItems.schedule(player);
            run(Native950CookingItems.WINE_FERMENT_TICKS + 3);
            require(amount(1995) == 0, "Low level wine did not resolve");
            require(amount(1993) + amount(1991) == 20, "Wine batch lost jugs");
            require(amount(1991) > 0, "Level 35 never produced bad wine in 20 rolls");
            System.out.println("PASS: wine fermentation timer, per jug roll, 200 XP each and the level 68 stop");
        }

        void checkEating() {
            clear();
            player.getSkills().setLevelWithoutRefresh(Skills.HITPOINTS, 99);
            player.getSkills().setXpWithoutRefresh(Skills.HITPOINTS, 13034431);
            eat(385, 200); eat(315, 20); eat(40293, 145); eat(42251, 240);
            eat(5988, 20); eat(2011, 150); eat(1885, Math.min(player.getMaxHitpoints() / 4, 175));
            // Per bite values corrected in the verify stage; each is the item page's own number.
            eat(2325, 12); eat(2327, 25); eat(2323, 37); eat(7188, 58); eat(7198, 87); eat(7208, 106);
            eat(7072, 20); eat(7064, 46);
            // Three bite jellyfish leave the next portion behind.
            clear(); give(42267, 1);
            player.setHitpoints(10); player.addFoodDelay(0);
            require(Native950Food.eat(player, items, slot(42267), 42267).accepted, "Blue blubber jellyfish refused");
            require(amount(42269) == 1, "Jellyfish did not leave its second bite");
            // A pie is eaten in 0.6 seconds per bite and leaves the half.
            clear(); give(2325, 1);
            player.setHitpoints(10); player.addFoodDelay(0);
            require(Native950Food.eat(player, items, slot(2325), 2325).accepted, "Redberry pie refused");
            require(amount(2333) == 1, "Redberry pie did not leave a half");
            System.out.println("PASS: wiki healing values, overheal foods, jellyfish portions and pie bites");
        }

        void eat(int id, int expected) {
            clear(); give(id, 1);
            player.setHitpoints(10); player.addFoodDelay(0);
            Native950Food.Result result = Native950Food.eat(player, items, slot(id), id);
            require(result.accepted, "Eating " + id + " refused");
            int healed = player.getHitpoints() - 10;
            require(healed == expected, "Item " + id + " healed " + healed + " instead of " + expected);
        }

        void checkCancellation(WorldObject range) {
            level(Skills.COOKING, 120);
            stand(range);
            Row bread = Native950CookingTable.forProduct(2309);
            clear(); give(bread.raw, 4);
            require(Native950Cooking.start(player, range, bread.raw, bread.product, 4), "Cancellation fixture refused");
            player.setNextWorldTile(player.transform(2, 0, 0));
            run(10);
            require(amount(bread.raw) >= 3, "Walking did not cancel baking");
            player.setLocation(new WorldTile(3217, 3258, 0)); World.updateEntityRegion(player);
            // A full backpack of uncooked cake cannot bake: the cake tin has nowhere to go.
            clear();
            for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, new Item(1889, 1));
            double before = xp(Skills.COOKING);
            require(!Native950Cooking.start(player, station(9682), 1889, 1891, 1), "Full cake backpack accepted");
            require(amount(1889) == 28 && xp(Skills.COOKING) == before, "Full cake backpack mutated");
            System.out.println("PASS: walking cancellation and full backpack safety for a two output bake");
        }

        void equipGauntlets() {
            player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HANDS, new Item(775, 1));
            require(Native950CookingTable.gauntlets(player), "Fixture could not wear Cooking gauntlets");
        }

        void unequip() {
            player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HANDS, null);
        }

        /** Stations are kept three tiles apart so one never blocks another's approach tiles. */
        final List<int[]> reserved = new ArrayList<int[]>();
        WorldObject station(int id) {
            com.rs.cache.loaders.ObjectDefinitions d = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(id);
            for (int y = 3255; y < 3295; y++) for (int x = 3205; x < 3250; x++) {
                boolean clear = true;
                for (int dx = -2; dx <= d.sizeX + 1; dx++) for (int dy = -2; dy <= d.sizeY + 1; dy++)
                    if (!World.isFloorFree(0, x + dx, y + dy, 1)) clear = false;
                for (int[] taken : reserved)
                    if (x + d.sizeX + 2 > taken[0] && x - 2 < taken[2] && y + d.sizeY + 2 > taken[1] && y - 2 < taken[3]) clear = false;
                if (!clear) continue;
                WorldObject object = new WorldObject(id, 10, 0, x, y, 0);
                World.spawnObject(object); spawned.add(object);
                reserved.add(new int[]{x, y, x + d.sizeX, y + d.sizeY});
                stand(object);
                return object;
            }
            throw new AssertionError("Cannot place station " + id);
        }

        /** Every station test needs the player standing beside that exact object. */
        void stand(WorldObject object) {
            com.rs.cache.loaders.ObjectDefinitions d = object.getDefinitions();
            for (int dx = -1; dx <= d.sizeX; dx++) for (int dy = -1; dy <= d.sizeY; dy++) {
                int x = object.getX() + dx, y = object.getY() + dy;
                player.resetWalkSteps(); player.setNextWorldTile(null);
                player.setLocation(new WorldTile(x, y, 0)); World.updateEntityRegion(player); player.resetMasks();
                if (Native950Woodcutting.current(object) && Native950Woodcutting.inReach(player, object)
                        && Native950Mining.inReach(player, object)) { run(1); return; }
            }
            throw new AssertionError("Cannot stand beside " + object.getId());
        }

        void remove(WorldObject object) { World.removeObject(object); spawned.remove(object); }

        void give(int id, int n) { require(Native950Skilling.giveItem(player, id, n), "Cannot grant probe item " + id); }
        void clear() { player.getActionManager().forceStop(); for (int i = 0; i < 28; i++) player.getInventory().items.set(i, null); }
        void level(int skill, int level) {
            player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, Math.min(level, 99)));
            player.getSkills().setLevelWithoutRefresh(skill, level);
        }
        double xp(int skill) { return player.getSkills().getXp(skill); }
        int amount(int id) { return player.getInventory().items.getNumberOf(id); }
        int slot(int id) { int slot = player.getInventory().items.lookupSlot(id); require(slot >= 0, "Missing item " + id); return slot; }
        /** The experience Skills would commit for this base value at the current account rate. */
        double award(double base) {
            double before = player.getSkills().getXp(Skills.COOKING);
            player.getSkills().addXp(Skills.COOKING, base);
            double awarded = player.getSkills().getXp(Skills.COOKING) - before;
            player.getSkills().setXpWithoutRefresh(Skills.COOKING, before);
            return awarded;
        }
        void run(int count) { for (int i = 0; i < count; i++) tick(); }
        void tick() {
            com.rs.game.tasks.WorldTasksManager.processTasks();
            player.processEntity(); player.processEntityUpdate(); player.resetMasks();
            channel.flush(); channel.runPendingTasks();
            while (channel.readOutbound() != null) { }
            channel.checkException();
        }
        public void close() {
            player.getActionManager().forceStop();
            for (WorldObject object : new ArrayList<WorldObject>(spawned)) World.removeObject(object);
            World.removeNative950Player(player); Native950Skilling.detach(player); channel.finishAndReleaseAll();
        }
    }

    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
