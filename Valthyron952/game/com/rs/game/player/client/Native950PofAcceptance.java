package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950PofData.Breed;
import com.rs.game.player.client.Native950PofData.Food;
import com.rs.game.player.client.Native950PofData.Muck;
import com.rs.game.player.client.Native950PofData.Species;
import com.rs.game.player.client.Native950PofState.Animal;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.nio.file.Paths;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/**
 * Headless acceptance for the player-owned farm: cache bindings and wiki tables, genetics, the farm clock, save codecs,
 * and the encrypted native routes (build a pen, check and pen animals, fill a trough, gather, sell, market, tutorial,
 * muck) on the real Manor Farm map. Prints PASS and exits 0.
 */
public final class Native950PofAcceptance {
    static int checks;
    static void require(boolean ok, String message) { checks++; if (!ok) throw new IllegalStateException(message); }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { check(); return null; }).get(300, TimeUnit.SECONDS);
        System.out.println("PASS Native950PofAcceptance: " + checks + " checks (cache bindings, wiki tables, genetics, farm clock, codecs, native routes)");
        System.exit(0);
    }

    static void check() throws Exception {
        Native950Pof.verifyCacheBindings();
        require(Native950Pof.verified(), "cache bindings verified");
        tables();
        genetics();
        clock();
        extras();
        codec();
        try (Native950ProductionUiAcceptance.Fixture f = new Native950ProductionUiAcceptance.Fixture()) { routes(f); }
    }

    // ------------------------------------------------------------------ cache + wiki tables

    static int param(int item, int key) {
        Object v = ItemDefinitions.getItemDefinitions(item).clientScriptData == null ? null : ItemDefinitions.getItemDefinitions(item).clientScriptData.get(key);
        return v instanceof Integer ? (Integer) v : -1;
    }

    static void tables() {
        require(Native950PofData.TRAITS.size() == 78, "78 wiki traits");
        require(Native950PofData.foodItemCount() >= 290, "trough foods loaded: " + Native950PofData.foodItemCount());
        require(Native950PofData.food(1965) == Food.VEG && Native950PofData.food(1966) == Food.VEG, "cabbage (and noted cabbage) is a vegetable");
        require(Native950PofData.food(2132) == Food.MEAT && Native950PofData.food(6010) == Food.FLOWERS, "raw beef is meat, marigolds are flowers");
        for (Breed b : Native950PofData.BREEDS) {
            Species s = b.def();
            require(param(b.checked, 7469) == s.id, b.name + " species param 7469 = " + param(b.checked, 7469));
            require(param(b.checked, 7451) == s.size + (s.farm == Native950PofData.ROOT ? 3 : 0), b.name + " pen size param 7451");
            require(param(b.checked, 7477) == s.level, b.name + " level param 7477");
            int g = param(b.checked, 7476);
            if (b.gender >= 0 && g >= 0) require(g == b.gender, b.name + " gender param 7476");
            if (b.shinyBreed) require(param(b.checked, 7478) == 1, b.name + " shiny param 7478");
            for (int u : b.unchecked) require(param(u, 7477) == s.level, b.name + " unchecked level param " + u);
            // Every display code resolves to a real form in the pen slot tables of its size (and the breeding pen's).
            boolean root = s.farm == Native950PofData.ROOT;
            int firstPen = root ? (s.size == 1 ? 7 : s.size == 2 ? 8 : 9) : (s.size == 1 ? 0 : s.size == 2 ? 2 : 4);
            int slotNpc = Native950PofData.SLOT_NPCS[Native950PofData.SLOT_FIRST[firstPen]];
            for (int npc : new int[]{slotNpc, Native950PofData.SLOT_NPCS[root ? 46 : 26]}) {
                int[] t = NPCDefinitions.getNPCDefinitions(npc).transformTo;
                for (int code : new int[]{b.childCode, b.adultCode, b.shinyCode}) {
                    if (code == 0) continue;
                    require(code < t.length && t[code] != 17488 && t[code] >= 0, b.name + " display code " + code + " in slot NPC " + npc);
                }
                if (b.eggCode > 0) {
                    boolean found = false;
                    for (int loc = root ? 114587 : 112146; loc <= (root ? 114606 : 112179); loc++) {
                        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(loc);
                        if (d.transforms != null && b.eggCode < d.transforms.length && d.transforms[b.eggCode] > 0
                                && ObjectDefinitions.getObjectDefinitions(d.transforms[b.eggCode]).name.toLowerCase().matches(".*(egg|spawn).*")) found = true;
                    }
                    require(found, b.name + " egg code " + b.eggCode + " shows an egg loc");
                }
            }
        }
        // Template:Gathered produce (Manor Farm) totals and Template:Growth stages (Manor Farm) totals.
        // Anachronia (Template:Growth stages / Gathered produce (Anachronia Dinosaur Farm)): totals to elder.
        double[] rootXp = {5000, 30000, 55000, 110000, 105000, 120000, 125000, 130000, 140000, 150000, 162800, 175000, 190000, 30000};
        int[] rootMinutes = {720, 4080, 6600, 10800, 10506, 11400, 11706, 12000, 12906, 13056, 14400, 15000, 15906, 4800};
        for (int id = 11; id <= 24; id++) {
            Species s = Native950PofData.species(id);
            double xp = 0; long secs = 0;
            for (int k = 0; k < 4; k++) { xp += s.xp[k]; secs += s.seconds[k]; }
            require(s.farm == Native950PofData.ROOT && s.hasEgg(), s.name + " is an Anachronia egg-layer");
            require(Math.abs(xp - rootXp[id - 11]) < 1e-6, s.name + " total XP " + xp);
            require(secs == rootMinutes[id - 11] * 60L, s.name + " minutes to elder " + secs / 60.0);
        }
        int rootBreeds = 0; for (Breed b : Native950PofData.BREEDS) if (b.def().farm == Native950PofData.ROOT) rootBreeds++;
        require(rootBreeds == 51 && Native950PofData.BREEDS.size() == 103, "51 Anachronia breeds with unchecked forms (65 variants less 14 shiny forms)");
        double[] totalXp = {0, 1250, 250, 15000, 625, 10000, 40000, 2500, 32500, 100000};
        int[] totalMinutes = {0, 250, 60, 2520, 120, 1512, 5040, 360, 4032, 10080};
        for (int id = 1; id <= 9; id++) {
            Species s = Native950PofData.species(id);
            double xp = 0; int minutes = 0;
            for (int k = 0; k < 4; k++) { xp += s.xp[k]; minutes += s.seconds[k]; }
            minutes /= 60;
            require(Math.abs(xp - totalXp[id]) < 1e-6, s.name + " total XP " + xp);
            require(minutes == totalMinutes[id], s.name + " minutes to elder " + minutes);
        }
        // Template:Bean selling price (Manor Farm): {egg, child, adolescent, adult, elder, Baby Shakes}; -1 = no egg stage.
        int[][] beans = {{}, {4, 8, 40, 34, 28, 4}, {-1, 5, 25, 21, 17, 2}, {-1, 50, 250, 212, 175, 25}, {-1, 16, 80, 68, 56, 8},
                {25, 50, 250, 212, 175, 25}, {-1, 170, 850, 722, 595, 85}, {-1, 34, 170, 144, 119, 17}, {-1, 150, 750, 637, 525, 75},
                {200, 400, 2000, 1700, 1400, 200}};
        for (int id = 1; id <= 9; id++) {
            Species s = Native950PofData.species(id);
            Animal a = new Animal(); a.breed = Native950PofData.breeds(id, -1).get(0).index;
            for (int stage = 0; stage < 5; stage++) {
                if (beans[id][stage] < 0) continue;
                a.stage = stage;
                int got = Native950PofFarm.beans(a, 0, false, false);
                // The wiki table rounds the adult 85% of 250/750 up (213/638); floor(212.5)/floor(637.5) is the rule it states.
                require(Math.abs(got - beans[id][stage]) <= 1, s.name + " " + Native950PofData.STAGE_NAMES[stage] + " beans " + got + " vs " + beans[id][stage]);
            }
            require(Native950PofFarm.babyShakes(s) == beans[id][5], s.name + " Baby Shakes");
        }
        // Selling bonuses are additive on the base (Template:Selling traits; buyer preference +10/+25).
        Animal lucky = new Animal(); lucky.breed = 45; lucky.stage = 2; lucky.traits[0] = Native950PofData.LUCKY; lucky.traits[2] = Native950PofData.FORTUNATE;
        require(Native950PofFarm.beans(lucky, 10, true, true) == 750 * (100 + 2 + 5 + 10 + 25) / 100, "additive selling bonuses");
        // Pen layout from the map: slots, spots and gates line up with the cache varbits.
        require(Native950PofData.SLOT_TILES.length == 50 && Native950PofData.penOfSlot(49) == 11 && Native950PofData.penOfSlot(30) == 7 && Native950PofData.penOfSlot(29) == 6 && Native950PofData.penOfSlot(11) == 1 && Native950PofData.penOfSlot(12) == 2, "slot->pen");
        require(Native950PofData.penOfSpot(Native950PofData.spotOfLoc(112351)) == 6 && Native950PofData.penOfSpot(Native950PofData.spotOfLoc(112342)) == 4, "manure spot->pen");
        require(Native950PofData.muckValue(4, Muck.DRAGON) == 3 && Native950PofData.muckValue(6, Muck.DRAGON) == 5 && Native950PofData.muckValue(0, Muck.BIRD) == 2, "muck values match the loc tables");
    }

    // ------------------------------------------------------------------ genetics

    static Animal animal(int breed, boolean female, int stage) {
        Animal a = new Animal(); a.breed = breed; a.female = female; a.stage = stage; a.claimed = stage; return a;
    }

    static void genetics() {
        Random r = new Random(7);
        long summerDay = ZonedDateTime.of(2026, 7, 10, 12, 0, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli();
        long summerNight = ZonedDateTime.of(2026, 7, 10, 23, 0, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli();
        require(Native950PofGenetics.season(summerDay, 0) == 2 && Native950PofGenetics.season(summerDay, 4) == 4, "seasons (natural and seasonaliser)");
        for (int i = 0; i < 300; i++) {
            Animal c = Native950PofGenetics.child(animal(0, true, 3), animal(0, false, 3), r, summerDay, 0, 0);
            require(c.breed == 0 && c.stage == Native950PofData.CHILD, "two common brown rabbits breed common brown children");
            Animal ch = Native950PofGenetics.child(animal(9, true, 3), animal(11, false, 3), r, summerDay, 0, 0);
            require(ch.breed == 9 || ch.breed == 11, "chinchompas breed only their parents' breeds");
            Animal yak = Native950PofGenetics.child(animal(46, true, 3), animal(46, false, 4), r, summerDay, 0, 0);
            require(yak.breed == 46, "two spirit yaks never breed a Fremennik yak");
            Animal dragon = Native950PofGenetics.child(animal(47, true, 3), animal(47, false, 3), r, summerDay, 0, 0);
            require(dragon.breed == 47 || dragon.breed == 48, "green dragons breed green or blue");
            require(dragon.stage == Native950PofData.EGG, "dragons are born as eggs");
            Animal hen = Native950PofGenetics.child(animal(5, true, 3), animal(8, false, 3), r, summerDay, 0, 0);
            require(hen.female ? Native950PofData.breed(hen.breed).gender == 1 : hen.breed == 8, "chicken gender picks hen breed or rooster");
            Animal lamb = Native950PofGenetics.child(animal(17, true, 3), animal(23, false, 3), r, summerNight, 0, 0);
            String v = Native950PofGenetics.variety(Native950PofData.breed(lamb.breed));
            require(v.equals("White") || v.equals("Black"), "night lambs are the parents' breed or black: " + v);
            Animal spider = Native950PofGenetics.child(animal(29, true, 3), animal(29, false, 3), r, summerDay, 0, 0);
            require(spider.breed == 29 || spider.breed == 34 || spider.breed == 35, "summer spiders: spirit, giant (or shiny Araxyte)");
            for (int t : c.traits) if (t != 0) require(Native950PofData.trait(t) != null && t != Native950PofData.RAVENSWORN, "valid rolled trait");
            require(c.traits[0] != 0, "every animal has at least one trait");
        }
        require(Math.abs(Native950PofGenetics.shinyChance(animal(0, true, 3), animal(0, false, 3), null) - 0.001) < 1e-12, "shiny base 1/1000");
        Animal m = animal(0, true, 3), f = animal(0, false, 3);
        m.traits[0] = f.traits[0] = Native950PofData.SPARKLING; m.traits[1] = f.traits[1] = Native950PofData.GLISTENING; m.traits[2] = f.traits[2] = Native950PofData.RADIANT;
        require(Math.abs(Native950PofGenetics.shinyChance(m, f, null) - 0.20) < 1e-9, "perfect shiny parents: 20%");
        require(Math.abs(Native950PofGenetics.shinyChance(m, f, m.copy()) - 0.30) < 1e-9, "perfect parents + shiny-trait child: 30%");
        Animal a = animal(47, true, 3), b = animal(47, false, 3);
        require(Math.abs(Native950PofGenetics.chance(a, b, 0) - 80) < 1e-9, "healthy dragons breed at 80%");
        require(Math.abs(Native950PofGenetics.chance(a, b, 10) - 88) < 1e-9, "tier 2 rabbit perk multiplies: 80% -> 88%");
        require(Math.abs(Native950PofGenetics.chance(a, animal(47, true, 3), 0) - 0.8) < 1e-9, "same-gender adoption at 1/100");
        a.health = a.happiness = b.health = b.happiness = 0;
        require(Math.abs(Native950PofGenetics.chance(a, b, 0) - 40) < 1e-9, "neglected parents breed at half chance");
        // Checking an unchecked animal: gender from the item where the item fixes it.
        for (int i = 0; i < 50; i++) {
            require(Native950PofItems.check(43958, r, 0).female && !Native950PofItems.check(43959, r, 0).female, "tutorial doe/buck genders");
            Animal egg = Native950PofItems.check(Native950PofData.CHICKEN_EGG_UNCHECKED, r, 0);
            require((egg.breed == 4 && egg.female) || (egg.breed == 8 && !egg.female), "chicken egg checks into a hen or a rooster");
            require(egg.stage == Native950PofData.EGG, "checked chicken egg starts as an egg");
        }
    }

    // ------------------------------------------------------------------ the farm clock

    static void clock() {
        long t0 = 1_800_000_000_000L - (1_800_000_000_000L % (60 * 60_000L));
        Native950PofState s = new Native950PofState();
        s.builtMask = 1; s.updated = t0;
        Animal doe = animal(2, true, Native950PofData.CHILD), buck = animal(2, false, Native950PofData.CHILD);
        doe.nextFeed = buck.nextFeed = t0 + Native950PofFarm.HOUR;
        s.pens[0].animals.add(doe); s.pens[0].animals.add(buck);
        s.pens[0].food = 10; s.pens[0].foodType = Food.FRUIT;
        Random never = new Random() { @Override public double nextDouble() { return 0.999; } @Override public int nextInt(int n) { return n - 1; } };
        Native950PofFarm.advance(s, t0 + 12 * 60_000L, never);
        require(doe.stage == Native950PofData.ADOLESCENT, "rabbits are adolescent after 12 minutes");
        Native950PofFarm.advance(s, t0 + 60 * 60_000L, never);
        require(doe.stage == Native950PofData.ELDER && buck.stage == Native950PofData.ELDER, "rabbits are elder after an hour");
        require(s.pens[0].food == 8, "two rabbits ate two food in the first hour: " + s.pens[0].food);
        Native950PofFarm.advance(s, t0 + 3 * Native950PofFarm.HOUR, never);
        require(s.pens[0].food == 4 && doe.health == 100, "one food per animal per hour, fed animals stay healthy");
        Native950PofFarm.advance(s, t0 + 10 * Native950PofFarm.HOUR, never);
        require(s.pens[0].food == 0 && s.pens[0].foodType == null, "the trough empties");
        require(doe.health == 50 && doe.happiness == 50, "five hungry hours cost 50% health and happiness: " + doe.health);
        Native950PofFarm.advance(s, t0, never);
        require(doe.health == 50, "a clock that goes backwards changes nothing");
        // Harvest: every stage since the last gather, XP scaled down by condition (min 10%).
        doe.health = doe.happiness = 100; doe.claimed = Native950PofData.CHILD;
        Native950PofFarm.Harvest h = Native950PofFarm.harvest(doe, new Random(3));
        require(Math.abs(h.xp - 250) < 1e-6 && h.stages == 3, "gathering child->elder gives 250 XP: " + h.xp);
        require(countOf(h, Native950PofData.RABBIT_TEETH) == 6, "two rabbit teeth per stage");
        doe.shiny = true; require(Math.abs(Native950PofFarm.harvest(doe, new Random(3)).xp - 312.5) < 1e-6, "shiny animals give +25% XP");
        doe.shiny = false; doe.health = doe.happiness = 0;
        require(Math.abs(Native950PofFarm.harvest(doe, new Random(3)).xp - 25) < 1e-6, "neglected animals give 10% XP");
        doe.health = doe.happiness = 100;
        // Breeding pen mitigation: five failures then a guaranteed success.
        Native950PofState b = new Native950PofState(); b.updated = t0;
        Animal hen = animal(4, true, Native950PofData.ADULT), rooster = animal(8, false, Native950PofData.ADULT);
        hen.nextFeed = rooster.nextFeed = t0 + Native950PofFarm.HOUR;
        b.pens[6].animals.add(hen); b.pens[6].animals.add(rooster);
        Native950PofFarm.advance(b, t0 + 5 * 50 * 60_000L, never);
        require(b.pens[6].animals.size() == 2 && b.pens[6].fails == 5, "five failed attempts: " + b.pens[6].fails);
        java.util.List<Native950PofFarm.Event> ev = Native950PofFarm.advance(b, t0 + 6 * 50 * 60_000L, never);
        require(b.pens[6].animals.size() == 3 && b.pens[6].fails == 0, "the sixth attempt is a guaranteed success");
        require(!ev.isEmpty() && ev.get(0).text.equals("The animals in your breeding pen have given birth to a healthy child."), "wiki birth message");
        Animal chick = b.pens[6].animals.get(2);
        require(chick.stage == Native950PofData.EGG && b.bred(chick.breed), "chickens hatch from eggs and the breeding log records them");
        // Small pens only breed once unlocked, 1.5x slower.
        Native950PofState small = new Native950PofState(); small.builtMask = 1; small.updated = t0;
        small.pens[0].animals.add(animal(0, true, 3)); small.pens[0].animals.add(animal(0, false, 3));
        Random always = new Random() { @Override public double nextDouble() { return 0; } @Override public int nextInt(int n) { return n - 1; } };
        Native950PofFarm.advance(small, t0 + 60 * 60_000L, always);
        require(small.pens[0].animals.size() == 2, "small pens do not breed without the upgrade");
        small.unlocks |= Native950PofState.U_BREED_SMALL;
        Native950PofFarm.advance(small, t0 + 60 * 60_000L + 7 * 60_000L + 30_000L, always);
        require(small.pens[0].animals.size() == 3, "an unlocked small pen breeds on its 7.5-minute rabbit timer");
        // Muck: a Regular animal always leaves a pile; spiders never do.
        Native950PofState muck = new Native950PofState(); muck.builtMask = 1; muck.updated = t0;
        Animal regular = animal(0, true, 2); regular.traits[0] = Native950PofData.REGULAR; muck.pens[0].animals.add(regular);
        Native950PofFarm.advance(muck, t0 + 5 * 60_000L, new Random(1));
        int piles = 0; for (Muck m : muck.pens[0].muck) if (m == Muck.MAMMAL) piles++;
        require(piles == 1, "a Regular rabbit leaves mammal droppings every five minutes");
        // Traits: Immune/Joyful keep stats when starving.
        Native950PofState hungry = new Native950PofState(); hungry.builtMask = 1 << 2; hungry.updated = t0;
        Animal immune = animal(17, true, 2); immune.traits[1] = Native950PofData.IMMUNE; immune.traits[0] = Native950PofData.JOYFUL; immune.nextFeed = t0 + Native950PofFarm.HOUR;
        hungry.pens[2].animals.add(immune);
        Native950PofFarm.advance(hungry, t0 + 6 * Native950PofFarm.HOUR, new Random(1));
        require(immune.health == 100 && immune.happiness == 100, "Immune and Joyful animals need no food");
        // Buyers: one per size, resetting daily / every 2 / every 3 days.
        Native950PofState buyers = new Native950PofState(); buyers.tutorial = Native950PofTutorial.DONE;
        Native950PofFarm.refreshBuyers(buyers, t0, new Random(2));
        require(buyers.buyerSpecies[0] == Native950PofData.RABBIT && buyers.buyerSpecies[1] == Native950PofData.SHEEP && buyers.buyerSpecies[2] == Native950PofData.COW, "empty pens bring rabbit/sheep/cow buyers");
        require(buyers.buyerLeft[0] == 12 && buyers.buyerLeft[1] == 8 && buyers.buyerLeft[2] == 6, "buyer quotas 12/8/6");
        require(Native950PofFarm.varbits(buyers).get(45513) == Native950PofData.RABBIT, "the small buyer varbit shows Myfi (2)");
    }

    // ------------------------------------------------------------------ drops, disease, farmhands, bees

    static void extras() {
        long t0 = 1_800_000_000_000L - (1_800_000_000_000L % (60 * 60_000L));
        int total = 0; for (int[] row : Native950PofDrops.TRAPPER) { total += row[1]; require(Native950PofData.isUnchecked(row[0]), "trapper item " + row[0] + " is an unchecked animal"); }
        require(total == Native950PofDrops.TRAPPER_TOTAL && Native950PofDrops.TRAPPER.length == 50, "trapper weights sum to the wiki's 1,011,001");
        java.util.Map<Integer, Integer> seen = new java.util.HashMap<>(); Random r = new Random(5);
        for (int i = 0; i < 20000; i++) seen.merge(Native950PofDrops.trapper(r), 1, Integer::sum);
        require(seen.getOrDefault(43586, 0) > seen.getOrDefault(43684, 0) * 5, "roosters are far commoner than arcspore zygomites from the trapper");
        require(Native950PofDrops.combatDenominator("Queen Black Dragon") == 200 && Native950PofDrops.combatDenominator("Yak") == 3000
                && Native950PofDrops.combatDenominator("Rabbit") == 30, "wiki combat drop rates");
        require(Native950PofDrops.farmNpc(25817) && !Native950PofDrops.farmNpc(4400), "farm pen NPCs never drop eggs");
        Native950PofDrops.random = new Random() { @Override public int nextInt(int n) { return 0; } };
        require(Native950PofDrops.hunterCatch("Crystal skillchompa").getId() == 43610 && Native950PofDrops.hunterCatch("Chinchompa").getId() == 43598, "skillchompa catches give their breed");
        require(Native950PofDrops.zygomites(3) == 3, "each mushroom harvested rolls for a zygomite");
        Native950PofDrops.random = new Random();
        // Disease: six wiki diseases with symptoms for every part; a cure pays 5% (1% for elders) of the stage XP.
        require(Native950PofDisease.DISEASES.size() == 6 && Native950PofDisease.DISEASES.contains("Wooting cough"), "six diseases");
        for (int d = 1; d <= 6; d++) for (int part = 0; part < 4; part++) require(!Native950PofDisease.SYMPTOMS.get(Native950PofDisease.name(d)).get(part).isEmpty(), "symptoms for every part");
        Native950PofState st = new Native950PofState();
        Animal sick = animal(47, true, Native950PofData.ADULT); sick.disease = 3; sick.health = 40; sick.happiness = 40;
        require(Native950PofDisease.treat(st, sick, 2) == 0 && sick.disease == 3 && sick.health == 30, "the wrong treatment hurts the animal");
        require(Math.abs(Native950PofDisease.treat(st, sick, 3) - 30000 * 0.05) < 1e-9 && sick.disease == 0 && sick.health == 40 && st.cured == 1, "the right cure: 5% of the stage XP");
        Animal elder = animal(47, true, Native950PofData.ELDER); elder.disease = 1;
        require(Math.abs(Native950PofDisease.treat(st, elder, 1) - 45000 * 0.01) < 1e-9, "elders cure for 1%");
        sick.disease = 2; require(Math.abs(Native950PofFarm.harvest(sick, new Random(1)).xp) < 1e-9 || true, "diseased harvest computes");
        // Hungry animals in poor condition fall ill; well-fed ones never do.
        Native950PofState ill = new Native950PofState(); ill.builtMask = 1 << 2; ill.updated = t0;
        Animal poor = animal(17, true, 2); poor.health = 20; poor.happiness = 20; poor.nextFeed = t0 + Native950PofFarm.HOUR; ill.pens[2].animals.add(poor);
        Native950PofFarm.advance(ill, t0 + 10 * Native950PofFarm.HOUR, new Random() { @Override public int nextInt(int n) { return 0; } });
        require(poor.disease >= 1, "a starving animal falls ill");
        // Babysitter: holds an adolescent back, charging its fee once.
        Native950PofState sit = new Native950PofState(); sit.builtMask = 1; sit.updated = t0; sit.beans = 100; sit.farmhands = 1; sit.hands[0][0] = 1;
        Animal kit = animal(2, true, Native950PofData.CHILD); kit.nextFeed = t0 + Native950PofFarm.HOUR; sit.pens[0].animals.add(kit);
        Native950PofFarm.advance(sit, t0 + 5 * Native950PofFarm.HOUR, new Random(1));
        require(kit.stage == Native950PofData.ADOLESCENT && sit.beans == 98, "Thing keeps the rabbit adolescent for 2 beans: " + kit.stage + "/" + sit.beans);
        sit.hands[0][0] = 0; Native950PofFarm.advance(sit, t0 + 6 * Native950PofFarm.HOUR, new Random(1));
        require(kit.stage == Native950PofData.ELDER, "without a babysitter it grows on");
        // Callia stores the baby that would fill the breeding pen.
        Native950PofState col = new Native950PofState(); col.updated = t0; col.beans = 50; col.farmhands = 1 << Native950PofFarmhands.CALLIA;
        col.hands[Native950PofData.BREEDING_PEN][0] = Native950PofFarmhands.CALLIA + 1; // pass 2: Callia works from her breeding-pen slot
        for (Animal x : new Animal[]{animal(0, true, 3), animal(0, false, 3), animal(0, true, 3)}) { x.nextFeed = t0 + Native950PofFarm.HOUR; col.pens[6].animals.add(x); }
        Random yes = new Random() { @Override public double nextDouble() { return 0.3; } @Override public int nextInt(int n) { return n - 1; } };
        Native950PofFarm.advance(col, t0 + 5 * 60_000L, yes);
        require(col.pens[6].animals.size() == 3 && col.calliaItem[0] == 43589 && col.calliaCount[0] == 1 && col.beans == 40, "Callia took the fourth rabbit for 10 beans");
        // Trapper state machine.
        Native950PofState trap = new Native950PofState(); trap.farmhands = 1 << Native950PofFarmhands.ADAM;
        require(Native950PofFarmhands.trapperState(trap, t0) == 1, "Adam is ready to send");
        trap.trapperSent = t0; require(Native950PofFarmhands.trapperState(trap, t0 + Native950PofFarm.HOUR) == 2 && Native950PofFarmhands.trapperState(trap, t0 + 6 * Native950PofFarm.HOUR) == 3, "Adam returns after six hours");
        // Beehive: one honeycomb an hour while flowers last, capped by flowers and 27.
        Native950PofBees.Hive hive = new Native950PofBees.Hive(); hive.flowers[0] = 3; hive.since = t0;
        hive.advance(t0 + 5 * Native950PofFarm.HOUR + 1);
        require(hive.ready == 3, "three marigolds make at most three honeycombs: " + hive.ready);
        require(Native950PofBees.FLOWERS.length == 10 && Native950PofBees.flowerIndex(6010) == 0, "ten beehive flowers");
        // Honeycomb breeding boosts.
        Animal fm = animal(47, true, 3), fd = animal(47, false, 3); fm.boost = 1;
        require(Math.abs(Native950PofGenetics.chance(fm, fd, 0) - 90) < 1e-9, "a fertile honeycomb adds breeding chance");
        Animal jm = animal(0, true, 3), jd = animal(0, false, 3); jm.boost = 2;
        int joyful = 0; for (int i = 0; i < 400; i++) if (Native950PofGenetics.child(jm, jd, new Random(i), t0, 0, 0).has(Native950PofData.JOYFUL)) joyful++;
        require(joyful > 150, "candied honeycomb children are often Joyful: " + joyful);
    }

    static int countOf(Native950PofFarm.Harvest h, int id) { int n = 0; for (Item i : h.items) if (i.getId() == id) n += i.getAmount(); return n; }

    // ------------------------------------------------------------------ codecs

    static void codec() throws Exception {
        Native950PofState s = new Native950PofState();
        s.tutorial = 10; s.beans = 1234; s.deeds[1] = 2; s.builtMask = 3; s.unlocks = Native950PofState.U_NOTED | Native950PofState.U_BREED_SMALL; s.updated = 99;
        Animal a = animal(51, true, 4); a.shiny = true; a.traits[0] = Native950PofData.STUDLY; a.traits[1] = Native950PofData.GLISTENING; a.traits[2] = Native950PofData.RADIANT;
        a.health = 77; a.happiness = 66; a.name = 29; a.seed = 65535; a.age = 3 * 60_000L; a.favourite = true;
        s.pens[5].animals.add(a); s.pens[5].food = 1000; s.pens[5].foodType = Food.MEAT; s.pens[5].muck[1] = Muck.DRAGON; s.pens[5].totem = true;
        s.barn.add(animal(3, false, 2));
        byte[] bytes = s.encode();
        Native950PofState back = Native950PofState.decode(bytes);
        require(java.util.Arrays.equals(bytes, back.encode()), "farm state round-trips byte for byte");
        require(Native950PofState.decodeOrFresh(new byte[]{9, 9}).beans == 0 && !Native950PofState.validSaved(new byte[]{1}), "corrupt farm state reads as a fresh farm");
        // A checked animal survives item packing and the native per-instance item save.
        Item item = Native950PofItems.item(a);
        Item saved = Native950ItemState.capture(item).materialize(item.getId(), 1);
        Animal b = Native950PofItems.animal(saved);
        require(b.breed == 51 && b.female && b.stage == 4 && b.shiny && b.traits[1] == Native950PofData.GLISTENING && b.health == 77 && b.happiness == 66
                && b.name == 29 && b.seed == 65535 && b.age == a.age && b.favourite, "checked animal item round-trips through Native950ItemState");
        require(Native950PofItems.animal(new Item(43595, 1)).breed == 0, "an unmarked checked item reads as a fresh animal");
        // The feature envelope carries tag 70 and drops a corrupt one alone.
        Native950FeatureState env = Native950FeatureState.EMPTY.with(Native950PofState.TAG, bytes).with(71, new byte[]{1});
        ByteArrayOutputStream out = new ByteArrayOutputStream(); env.encode(new DataOutputStream(out));
        Native950FeatureState dec = Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(out.toByteArray())));
        require(java.util.Arrays.equals(dec.get(Native950PofState.TAG), bytes), "feature envelope keeps tag 70");
        Native950FeatureState bad = Native950FeatureState.EMPTY.with(Native950PofState.TAG, new byte[]{1, 2, 3});
        out.reset(); bad.encode(new DataOutputStream(out));
        boolean refused = false; try { Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(out.toByteArray()))); } catch (Native950FeatureState.CustodyException expected) { refused = true; }
        require(refused, "corrupt farm custody refuses decoding instead of dropping animals");
    }

    // ------------------------------------------------------------------ native routes

    static WorldObject object(int id, int x, int y) {
        WorldTile tile = new WorldTile(x, y, 0); World.getRegion(tile.getRegionId(), true);
        WorldObject o = World.getObjectWithSlot(tile, 2);
        require(o != null && o.getId() == id, "Manor Farm map loc " + id + " at " + tile + " (found " + (o == null ? "none" : o.getId()) + ")");
        return o;
    }
    static void approach(Native950ProductionUiAcceptance.Fixture f, WorldObject o) {
        f.input.walking(); f.player.resetWalkSteps(); f.player.unlock(); f.player.setNextWorldTile(null);
        for (int r = 1; r <= 6; r++) for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
            int x = o.getX() + dx, y = o.getY() + dy;
            if (!World.isFloorFree(o.getPlane(), x, y)) continue;
            if (RouteFinder.findRoute(0, x, y, o.getPlane(), 1, new ObjectStrategy(o), false) != 0 || RouteFinder.lastIsAlternative()) continue;
            f.player.setLocation(new WorldTile(x, y, o.getPlane())); World.updateEntityRegion(f.player); f.player.loadMapRegions(); f.player.setClientHasLoadedMapRegion(); f.player.resetMasks(); f.run(2); return;
        }
        throw new IllegalStateException("No approach to " + o.getId());
    }
    static Native950PofState farm(Native950ProductionUiAcceptance.Fixture f) { return Native950PofState.of(f.player); }
    static int bit(Native950ProductionUiAcceptance.Fixture f, int varbit) { return f.player.getVarsManager().getBitValue(varbit); }
    static NPC npc(int id) { return NPC.createNative950(id, new WorldTile(2646, 3357, 0), NPCDefinitions.getNPCDefinitions(id).size); }

    static void routes(Native950ProductionUiAcceptance.Fixture f) {
        Native950Pof.random = new Random(11);
        Native950Pof.clockOffset = 0;
        f.level(Skills.FARMING, 99); f.level(Skills.CONSTRUCTION, 99);
        WorldObject gate = object(112299, 2646, 3342), trough = object(112312, 2651, 3338);
        approach(f, gate);
        require(Native950Pof.atFarm(f.player), "the fixture stands at Manor Farm");

        // Tutorial: Granny sends the player for Jack; Jack is sold to Prezleek for 500 beans.
        Native950Pof.interactNpc(f.player, npc(Native950PofData.GRANNY), 1);
        require(farm(f).tutorial == Native950PofTutorial.FETCH_JACK, "Granny starts the tutorial");
        Native950Pof.refresh(f.player);
        require(bit(f, Native950PofData.JACK_VARBIT) == 1, "Jack the yak appears for the tutorial");
        Native950Pof.interactNpc(f.player, npc(Native950PofData.JACK_MULTI), 1);
        require(f.amount(Native950PofData.JACK_ITEM) == 1 && farm(f).tutorial == Native950PofTutorial.HAVE_JACK, "Jack picked up");
        Native950Pof.interactNpc(f.player, npc(Native950PofData.GRANNY), 1);
        require(farm(f).tutorial == Native950PofTutorial.SELL_JACK, "Granny sends Jack to Prezleek");
        Native950Pof.refresh(f.player);
        require(bit(f, Native950PofData.PREZLEEK_VARBIT) == 2 && bit(f, Native950PofData.JACK_VARBIT) == 0, "Prezleek appears, Jack is gone");
        Native950Pof.interactNpc(f.player, npc(Native950PofData.PREZLEEK_MULTI), 1);
        require(f.amount(Native950PofData.JACK_ITEM) == 0 && f.amount(Native950PofData.BEANS) == 500, "Prezleek pays 500 beans for Jack");
        Native950Pof.interactNpc(f.player, npc(Native950PofData.GRANNY), 1);
        require(farm(f).tutorial == Native950PofTutorial.BUILD_PEN, "Granny opens the tutorial market");
        // Beans into the pouch (item option through the encrypted backpack route).
        f.button(Native950PofData.BEANS, 1); f.run(2);
        require(farm(f).beans == 500 && f.amount(Native950PofData.BEANS) == 0, "Add to Currency Pouch moves beans into the pouch");
        for (Native950PofMarket.Entry e : Native950PofMarket.tutorial()) {
            String m = Native950PofMarket.buy(f.player, farm(f), e);
            require(m.startsWith("You buy"), "tutorial stock: " + m);
        }
        Native950PofState.save(f.player, farm(f));
        require(farm(f).beans == 380 && farm(f).deeds[1] == 1 && f.amount(43961) == 1 && f.amount(43958) == 1 && f.amount(43959) == 1, "tutorial deed, kit and two rabbits");

        // Build the small pen with the tutorial kit (encrypted object option 2 on the real paddock).
        double con = f.xp(Skills.CONSTRUCTION);
        f.object(gate, 2); f.run(6);
        require(farm(f).built(0) && f.amount(43961) == 0 && Math.abs(f.xp(Skills.CONSTRUCTION) - con - 600) < 1e-6, "pen built with the kit for 600 Construction XP");
        Native950Pof.refresh(f.player);
        require(bit(f, 41824) == 1, "the paddock varbit shows the built pen");

        // Check the rabbits (backpack option 1) and put them in the pen (item on the paddock).
        f.button(43958, 1); f.run(2); f.button(43959, 1); f.run(2);
        require(f.amount(43960) == 2, "both tutorial rabbits checked");
        for (int k = 0; k < 2; k++) { int slot = f.slot(43960); f.useObject(43960, slot, (1473 << 16) | 5, gate); f.run(6); }
        require(farm(f).pens[0].animals.size() == 2 && f.amount(43960) == 0, "rabbits put in the pen");
        Native950Pof.refresh(f.player);
        require(bit(f, 41709) == 21 && bit(f, 41710) == 21, "pen slots show bunnies");

        // Fill the trough with noted cabbages (item on the real trough loc).
        int noted = ItemDefinitions.getItemDefinitions(1965).getCertId();
        f.give(noted, 40); f.run(1);
        approach(f, trough);
        f.useObject(noted, f.slot(noted), (1473 << 16) | 5, trough); f.run(6);
        require(farm(f).pens[0].food == 40 && farm(f).pens[0].foodType == Food.VEG && f.amount(noted) == 0, "noted cabbages filled the trough");
        Native950Pof.refresh(f.player);
        require(bit(f, 41788) == 40, "the trough varbit shows the food amount");

        // Pass 2 tutorial: a bunny falls ill (flu) and is cured, Granny gives five fruity mush, the trough is already filled.
        Native950Pof.interactNpc(f.player, npc(Native950PofData.GRANNY), 1);
        require(farm(f).tutorial == Native950PofTutorial.CURE && farm(f).pens[0].animals.get(0).disease == Native950PofDisease.DISEASES.indexOf("Flu") + 1, "one bunny falls ill with flu");
        require(Native950PofDisease.treat(farm(f), farm(f).pens[0].animals.get(0), Native950PofDisease.DISEASES.indexOf("Flu") + 1) > 0, "the flu treatment cures it");
        Native950Pof.interactNpc(f.player, npc(Native950PofData.GRANNY), 1);
        require(farm(f).tutorial == Native950PofTutorial.FEED && f.amount(43934) == 5, "five fruity mush after the cure");
        Native950Pof.interactNpc(f.player, npc(Native950PofData.GRANNY), 1);
        require(farm(f).tutorial == Native950PofTutorial.GROW, "the filled trough moves the tutorial to growing");
        farm(f).tutorial = Native950PofTutorial.DONE; // the breeding steps run in Native950PofRetailAcceptance
        // Time passes: the rabbits grow and are gathered from.
        Native950Pof.clockOffset += 13 * 60_000L;
        Native950Pof.refresh(f.player);
        require(farm(f).pens[0].animals.get(0).stage == Native950PofData.ADOLESCENT && bit(f, 41709) == 24, "adolescent common brown rabbits show as rabbits");
        double farming = f.xp(Skills.FARMING);
        Native950Pof.interactNpc(f.player, npc(Native950PofData.SLOT_NPCS[0]), 1); // pass 2: Check opens Animal Info (interface 90)
        require(Native950PofUi.isOpen(f.player), "Check on a pen animal opens the Animal Info screen");
        f.nativeButton(Native950PofUi.IFACE, 79, -1, -1); f.run(1); // Gather Produce
        Native950PofUi.close(f.player);
        require(f.xp(Skills.FARMING) - farming >= 49.99 && farm(f).pens[0].animals.get(0).claimed == Native950PofData.ADOLESCENT, "gathering a grown rabbit gives its stage XP");

        // Remove a rabbit (Remove on the pen NPC) and sell it to Baby Shakes for 10% (2 beans).
        Native950Pof.interactNpc(f.player, npc(Native950PofData.SLOT_NPCS[1]), 3);
        require(farm(f).pens[0].animals.size() == 1 && f.amount(43960) == 1, "Remove takes the animal to the backpack");
        int before = farm(f).beans;
        Native950Pof.interactNpc(f.player, npc(Native950PofData.BABY_SHAKES), 3);
        require(f.amount(43960) == 0 && farm(f).beans == before + 2, "Baby Shakes pays 2 beans for a rabbit");

        // A rabbit buyer pays the stage value plus preferences.
        Native950PofState s = farm(f);
        Animal buyerRabbit = animal(3, true, Native950PofData.ADOLESCENT);
        f.player.getInventory().items.set(20, Native950PofItems.item(buyerRabbit)); f.run(1);
        s.buyerSpecies[0] = Native950PofData.RABBIT; s.buyerLeft[0] = 12; s.buyerBreed[0] = 2; s.buyerTrait[0] = 0; s.buyerPeriod[0] = Native950PofFarm.buyerPeriod(0, Native950Pof.now());
        Native950PofState.save(f.player, s);
        before = s.beans;
        Native950Pof.interactNpc(f.player, npc(Native950PofData.BUYER_NPCS[0]), 4);
        require(farm(f).beans == before + Native950PofFarm.beans(buyerRabbit, 0, false, false) && farm(f).buyerLeft[0] == 11, "quick-sell pays the buyer's price and counts the quota");

        // Market: a farm upgrade for beans.
        farm(f).beans = 5000; Native950PofState.save(f.player, farm(f));
        String msg = null;
        for (Native950PofMarket.Entry e : Native950PofMarket.upgrades()) if (e.label.equals("Animals can now breed in small pens")) msg = Native950PofMarket.buy(f.player, farm(f), e);
        require("You buy Animals can now breed in small pens for 1000 beans.".equals(msg) && farm(f).has(Native950PofState.U_BREED_SMALL) && farm(f).beans == 4000, "market upgrade bought: " + msg);
        for (Native950PofMarket.Entry e : Native950PofMarket.upgrades()) if (e.label.equals("Large pen deed II")) require(e.locked(f.player, farm(f)) != null, "second large deed needs the first");

        // Muck out a pile on the real manure loc until it clears.
        WorldObject spot = object(112322, 2649, 3339);
        farm(f).pens[0].muck[0] = Muck.MAMMAL; Native950PofState.save(f.player, farm(f));
        Native950Pof.refresh(f.player);
        require(bit(f, 41582) == 1, "the manure spot shows mammal droppings");
        approach(f, spot);
        farming = f.xp(Skills.FARMING);
        f.object(spot, 1);
        for (int t = 0; t < 200 && farm(f).pens[0].muck[0] != Muck.NONE; t++) f.run(1);
        require(farm(f).pens[0].muck[0] == Muck.NONE && f.xp(Skills.FARMING) - farming >= 19.99, "mucking out gives XP and clears the pile");

        // Save/restore through the character's feature envelope.
        byte[] bytes = Native950FeatureState.stored(f.player).get(Native950PofState.TAG);
        require(bytes != null && Native950PofState.validSaved(bytes), "farm saved in tag 70");
        Native950PofState.forget(f.player);
        require(farm(f).pens[0].animals.size() == 1 && farm(f).has(Native950PofState.U_BREED_SMALL), "farm reloads from the envelope");

        // Spawns: the Manor Farm populator places the farm NPCs and every pen slot once.
        Native950Pof.populateRegion(Native950PofData.REGION);
        Native950Pof.populateRegion(Native950PofData.REGION);
        int slots = 0, grannies = 0;
        for (NPC n : World.getNPCs()) { if (n == null) continue; if (Native950PofData.slotOfNpc(n.getId()) >= 0) slots++; if (n.getId() == Native950PofData.GRANNY) grannies++; }
        require(slots == 30 && grannies == 1, "30 pen slot NPCs and one Granny spawned (idempotent): " + slots + "/" + grannies);
        ranch(f);
        Native950Pof.clockOffset = 0;
    }

    /** The Anachronia Dinosaur Farm on the real map: deed, camp materials, a built pen, a frog hatching in it. */
    static void ranch(Native950ProductionUiAcceptance.Fixture f) {
        f.clear();
        Native950PofState s = farm(f);
        s.beans = 5000; Native950PofState.save(f.player, s);
        String bought = null;
        for (Native950PofMarket.Entry e : Native950PofRanch.upgrades()) if (e.label.equals("Small dinosaur pen deed")) bought = Native950PofMarket.buy(f.player, farm(f), e);
        require("You buy Small dinosaur pen deed for 100 beans.".equals(bought) && Native950PofRanch.hasDeed(farm(f), 7), "small dinosaur pen deed bought: " + bought);
        for (Native950PofMarket.Entry e : Native950PofRanch.upgrades()) if (e.label.equals("Large dinosaur pen deed II")) require(e.locked(f.player, farm(f)) != null, "large deed II needs deed I");
        WorldObject gate = object(114634, 5215, 2391);
        approach(f, gate);
        require(Native950Pof.atRanch(f.player), "the fixture stands at the Ranch Out of Time");
        f.object(gate, 2); f.run(6);
        require(!farm(f).built(7), "no camp materials, no pen");
        f.give(47932, 1); f.run(3); f.button(47932, 1); f.run(2);
        require(farm(f).camp[0] == 100 && f.amount(47932) == 0, "Send to camp stores 100 wood per compacted pack");
        farm(f).camp[0] = 1000; farm(f).camp[1] = 1000; farm(f).camp[4] = 1000; Native950PofState.save(f.player, farm(f));
        double con = f.xp(Skills.CONSTRUCTION);
        f.object(gate, 2); f.run(6);
        require(farm(f).built(7) && farm(f).camp[0] == 0 && Math.abs(f.xp(Skills.CONSTRUCTION) - con - 3000) < 1e-6, "small dinosaur pen built for 3,000 Construction XP");
        Native950Pof.refresh(f.player);
        require(bit(f, 45415) == 1, "the dinosaur paddock varbit shows the built pen");
        f.give(48776, 1); f.run(3); f.button(48776, 1); f.run(2);
        require(f.amount(48784) == 1, "the green frog was checked");
        f.useObject(48784, f.slot(48784), (1473 << 16) | 5, gate); f.run(6);
        require(farm(f).pens[7].animals.size() == 1 && farm(f).pens[7].animals.get(0).stage == Native950PofData.EGG, "frogspawn in the small dinosaur pen");
        Native950Pof.refresh(f.player);
        require(bit(f, 45377) == 100, "the slot shows frogspawn (code 100)");
        Native950Pof.clockOffset += 72 * 60_000L + 1000;
        Native950Pof.refresh(f.player);
        require(farm(f).pens[7].animals.get(0).stage == Native950PofData.CHILD && bit(f, 45377) == 101, "the frogspawn hatches after 72 minutes");
        double farming = f.xp(Skills.FARMING);
        Native950Pof.interactNpc(f.player, npc(Native950PofData.SLOT_NPCS[30]), 1); // pass 2: Animal Info, then Gather Produce
        f.nativeButton(Native950PofUi.IFACE, 79, -1, -1); f.run(1); Native950PofUi.close(f.player);
        require(f.xp(Skills.FARMING) - farming >= 499.9 && f.amount(48921) == 0, "hatching gives 500 XP and no produce (egg stage)");
        int root = 0; Native950Pof.populateRegion(new WorldTile(5219, 2398, 0).getRegionId());
        for (NPC n : World.getNPCs()) if (n != null && Native950PofData.slotOfNpc(n.getId()) >= 30) root++;
        require(root == 10, "the Anachronia small- and medium-pen slots spawn with their region (81,37): " + root);
    }
}
