package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.client.Native950PofData.Breed;
import com.rs.game.player.client.Native950PofData.Food;
import com.rs.game.player.client.Native950PofData.Muck;
import com.rs.game.player.client.Native950PofData.Species;
import com.rs.game.player.client.Native950PofState.Animal;
import com.rs.game.player.client.Native950PofState.Pen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The farm's clock: growth, hourly feeding, breeding attempts and muck, applied for the real time that passed (online or
 * offline) whenever the farm is looked at. Rules from [[Player-owned farm]]:
 * <ul>
 * <li>Animals age only while in a pen, at the Template:Growth stages (Manor Farm) rates; Old at Heart ages 25% faster
 *     (not rabbits), Young at Heart 25% slower. Animals do not need food to grow.</li>
 * <li>Each animal eats one food every hour, counted from when it was put in the pen. Suitable food raises health and
 *     happiness by 5-9%; none (or unsuitable) lowers both by 10% per hour. Immune keeps health at 100%, Robust at 50%,
 *     Joyful keeps happiness at 100%, Jovial at 50%, Charmed both at 50%; Sullen happiness drops even when fed. Eggs do
 *     not eat.</li>
 * <li>Breeding attempts run on a global timer at the species' breeding rate (small pens 1.5x, medium 2x, large 3x
 *     longer, once unlocked); only adults and elders breed, only with room for a child; the breeding pen guarantees a
 *     success after five failures in a row (not for same-gender pairs).</li>
 * <li>Muck: every 10 minutes (5 for rabbits) each animal has a 50% chance to leave a pile (Regular 100%, Constipated
 *     0%); spiders and zygomites leave none. Sheep, cows and yaks leave manure or green manure (75/25 here: the wiki does
 *     not give the split); child dragons green manure, older dragons dragon manure.</li>
 * </ul>
 */
public final class Native950PofFarm {
    private Native950PofFarm() { }

    public static final long MINUTE = 60_000L, HOUR = 60 * MINUTE, DAY = 24 * HOUR, STEP = 5 * MINUTE, MAX_CATCH_UP = 120 * DAY;
    static final double[] PEN_BREED_MULTIPLIER = {1.5, 1.5, 2, 2, 3, 3, 1, 1.5, 2, 3, 3, 1};

    /** Something the player should hear about (births, full pens). */
    public static final class Event {
        public final int pen; public final String text; public final boolean birth;
        Event(int pen, String text, boolean birth) { this.pen = pen; this.text = text; this.birth = birth; }
    }

    /** Advances the farm to {@code now}; a clock that went backwards changes nothing. */
    public static List<Event> advance(Native950PofState s, long now, Random r) {
        List<Event> events = new ArrayList<>();
        if (s.updated <= 0) { s.updated = now; for (Pen p : s.pens) for (Animal a : p.animals) if (a.nextFeed <= 0) a.nextFeed = now + HOUR; return events; }
        if (now <= s.updated) return events;
        long from = Math.max(s.updated, now - MAX_CATCH_UP);
        // Farming Guild rank rewards ([[Farming reputation]]): Expert - less disease, Senior Master - +5% shiny births.
        diseaseFactor = Native950PofGuild.diseaseFactor(s.guildRank); Native950PofGenetics.rankShinyFactor = Native950PofGuild.shinyFactor(s.guildRank);
        try {
            for (long t = from; t < now; ) {
                long next = Math.min(now, t + STEP);
                for (int p = 0; p < s.pens.length; p++) step(s, p, t, next, r, events);
                t = next;
            }
        } finally { diseaseFactor = 1.0; Native950PofGenetics.rankShinyFactor = 1.0; }
        s.updated = now;
        return events;
    }

    private static void step(Native950PofState s, int penIndex, long t, long next, Random r, List<Event> events) {
        Pen pen = s.pens[penIndex];
        if (!s.built(penIndex) || pen.animals.isEmpty()) return;
        long dt = next - t;
        for (Animal a : pen.animals) grow(s, penIndex, a, dt);
        for (Animal a : pen.animals) {
            if (a.nextFeed <= 0) a.nextFeed = t + HOUR;
            while (a.nextFeed <= next) { feed(pen, a, r); a.nextFeed += HOUR; }
        }
        Species species = pen.animals.get(0).speciesDef();
        if (species == null) return;
        if (breedingAllowed(s, penIndex)) {
            long period = (long) (species.breedMinutes * MINUTE * PEN_BREED_MULTIPLIER[penIndex]);
            for (long k = t / period + 1; k * period <= next; k++) breed(s, penIndex, k * period, r, events);
        }
        if (species.mucksEvery > 0) {
            long period = species.mucksEvery * MINUTE;
            for (long k = t / period + 1; k * period <= next; k++) muck(pen, penIndex, r);
        }
    }

    public static boolean breedingAllowed(Native950PofState s, int pen) {
        if (Native950PofData.breedingPen(pen)) return true;
        int size = Native950PofData.PEN_SIZE[pen];
        if (Native950PofData.farmOf(pen) == Native950PofData.ROOT)
            return size == Native950PofData.SMALL && s.has(Native950PofState.U_ROOT_BREED_SMALL) || size == Native950PofData.MEDIUM && s.has(Native950PofState.U_ROOT_BREED_MEDIUM)
                    || size == Native950PofData.LARGE && s.has(Native950PofState.U_ROOT_BREED_LARGE);
        return size == Native950PofData.SMALL && s.has(Native950PofState.U_BREED_SMALL) || size == Native950PofData.MEDIUM && s.has(Native950PofState.U_BREED_MEDIUM)
                || size == Native950PofData.LARGE && s.has(Native950PofState.U_BREED_LARGE);
    }

    static void grow(Animal a, long dt) { grow(null, -1, a, dt); }

    /** A babysitter in the pen holds adolescents back from adulthood, charging its fee once per animal it stops. */
    static void grow(Native950PofState farm, int pen, Animal a, long dt) {
        Species s = a.speciesDef();
        if (s == null || a.stage >= Native950PofData.ELDER) return;
        double speed = 1.0;
        if (a.has(Native950PofData.OLD_AT_HEART) && s.id != Native950PofData.RABBIT) speed = 1.25;
        if (a.has(Native950PofData.YOUNG_AT_HEART)) speed = 0.75;
        long before = a.age;
        a.age += (long) (dt * speed);
        int sitter = farm == null ? -1 : Native950PofFarmhands.sitter(farm, pen);
        if (sitter >= 0 && a.stage == Native950PofData.ADOLESCENT) {
            long cap = s.stageMillis(Native950PofData.ADOLESCENT) - 1;
            if (a.age > cap) {
                if (before >= cap) { a.age = cap; return; }
                int fee = Native950PofFarmhands.FEE[sitter];
                if (farm.beans >= fee) { farm.beans -= fee; a.age = cap; return; }
            }
        }
        while (a.stage < Native950PofData.ELDER && a.age >= s.stageMillis(a.stage)) { a.age -= s.stageMillis(a.stage); a.stage++; }
        if (a.stage >= Native950PofData.ELDER) a.age = 0;
    }

    /** Set by {@link #advance} from the owner's Farming Guild rank. */
    static double diseaseFactor = 1.0;
    /** Set around {@link #advance} while Animal Wrangler is chosen. */
    static boolean leagueAnimals;

    static void feed(Pen pen, Animal a, Random r) {
        if (a.stage == Native950PofData.EGG) return;
        if (leagueAnimals) { a.health = 100; a.happiness = 100; return; }
        Species s = a.speciesDef();
        boolean fed = pen.food > 0 && s.eats(pen.foodType);
        if (fed) {
            pen.food--; if (pen.food == 0) pen.foodType = null;
            a.health = Math.min(100, a.health + 5 + r.nextInt(5));
            a.happiness = a.has(Native950PofData.SULLEN) ? Math.max(0, a.happiness - 10) : Math.min(100, a.happiness + 5 + r.nextInt(5));
        } else {
            a.health = Math.max(0, a.health - 10); a.happiness = Math.max(0, a.happiness - 10);
            // Disease ([[Disease]]): only hungry animals in poor condition fall ill; food lowers the chance, high stats prevent it.
            // The wiki gives no rate: 5% per hungry hour below half condition (Sickly 10%), none for Immune animals.
            if (a.disease == 0 && !a.has(Native950PofData.IMMUNE) && a.health + a.happiness < 100 && r.nextInt(1000) < (int) ((a.has(Native950PofData.SICKLY) ? 100 : 50) * diseaseFactor))
                a.disease = 1 + r.nextInt(Native950PofDisease.DISEASES.size());
        }
        if (a.disease > 0) { a.health = Math.max(0, a.health - 5); a.happiness = Math.max(0, a.happiness - 5); }
        if (a.has(Native950PofData.IMMUNE)) a.health = 100;
        else if (a.has(Native950PofData.ROBUST) || a.has(Native950PofData.CHARMED)) a.health = Math.max(50, a.health);
        if (a.has(Native950PofData.SULLEN)) return;
        if (a.has(Native950PofData.JOYFUL)) a.happiness = 100;
        else if (a.has(Native950PofData.JOVIAL) || a.has(Native950PofData.CHARMED)) a.happiness = Math.max(50, a.happiness);
    }

    static void breed(Native950PofState s, int penIndex, long at, Random r, List<Event> events) {
        Pen pen = s.pens[penIndex];
        int capacity = Native950PofData.PEN_CAPACITY[penIndex];
        if (pen.animals.size() >= capacity) return;
        Animal male = null, female = null, first = null, second = null;
        for (Animal a : pen.animals) {
            if (!a.mature()) continue;
            if (a.female && female == null) female = a; else if (!a.female && male == null) male = a;
            if (first == null) first = a; else if (second == null) second = a;
        }
        Animal x, y;
        if (male != null && female != null) { x = female; y = male; }
        else if (first != null && second != null) { x = first; y = second; }
        else return;
        boolean pair = x.female != y.female;
        int perk = rabbitPerk(s);
        boolean success;
        if (Native950PofData.breedingPen(penIndex) && pair && pen.fails >= 5) success = true;
        else success = r.nextDouble() * 100 < Native950PofGenetics.chance(x, y, perk);
        if (!success) { if (Native950PofData.breedingPen(penIndex) && pair) pen.fails = Math.min(250, pen.fails + 1); return; }
        pen.fails = 0;
        int births = 1;
        int usedBoosts = x.boost | y.boost;
        Species species = x.speciesDef();
        if (pair && pen.animals.size() + 2 <= capacity && r.nextInt(100) < species.twinsPercent) births = 2;
        int multi = multiTraitBoost(s, species);
        for (int b = 0; b < births; b++) {
            Animal child = Native950PofGenetics.child(x, y, r, at, s.has(Native950PofState.U_SEASONALISER) ? s.season : 0, multi);
            child.nextFeed = at + HOUR;
            s.markBred(child.breed);
            if(child.speciesDef().id==Native950PofData.CHICKEN&&child.has(Native950PofData.traitId("Evil")))s.achievementFlags|=2;
            if(child.has(Native950PofData.RAVENSWORN)&&child.speciesDef().id<=9)s.ravenswornBorn|=1<<child.speciesDef().id;
            if(!pair&&child.speciesDef().id==Native950PofData.YAK)s.achievementFlags|=1;
            if (child.shiny || child.breedDef().shinyBreed) s.markShiny(child.speciesDef().id);
            // Callia takes the baby that would fill the breeding pen and stores it unchecked ([[Farmhand#Collector]]).
            if (Native950PofData.breedingPen(penIndex) && pen.animals.size() + 1 >= capacity && Native950PofFarmhands.collect(s, child)) continue;
            pen.animals.add(child);
        }
        if (usedBoosts != 0) { x.boost = 0; y.boost = 0; }
        String where = penIndex == Native950PofData.BREEDING_PEN ? "your breeding pen" : "your " + Native950PofData.PEN_NAMES[penIndex];
        events.add(new Event(penIndex, pair ? "The animals in " + where + " have given birth to a healthy child."
                : "Your animals have decided to raise a child together and have adopted a baby.", true));
        if (pen.animals.size() >= capacity)
            events.add(new Event(penIndex, penIndex == Native950PofData.BREEDING_PEN ? "Your breeding pen is now full. You will need to remove animals if you want to breed more."
                    : "Your " + Native950PofData.PEN_NAMES[penIndex] + " is now full. You will need to remove animals if you want to breed more.", false));
    }

    static int multiTraitBoost(Native950PofState s, Species sp) {
        int size = sp.size;
        return size == Native950PofData.SMALL && s.has(Native950PofState.U_MULTI_SMALL) || size == Native950PofData.MEDIUM && s.has(Native950PofState.U_MULTI_MEDIUM)
                || size == Native950PofData.LARGE && s.has(Native950PofState.U_MULTI_LARGE) ? 15 : 0;
    }

    static void muck(Pen pen, int penIndex, Random r) {
        for (Animal a : pen.animals) {
            if (a.stage == Native950PofData.EGG) continue;
            int chance = a.has(Native950PofData.CONSTIPATED) ? 0 : a.has(Native950PofData.REGULAR) ? 100 : 50;
            if (r.nextInt(100) >= chance) continue;
            Muck kind = muckOf(a, r);
            if (kind == Muck.NONE || Native950PofData.muckValue(penIndex, kind) == 0) continue;
            List<Integer> free = new ArrayList<>();
            for (int i = 0; i < pen.muck.length; i++) if (pen.muck[i] == Muck.NONE) free.add(i);
            if (free.isEmpty()) return;
            int spot=free.get(r.nextInt(free.size()));pen.muck[spot]=kind;pen.cowMuck[spot]=a.speciesDef().id==Native950PofData.COW;
        }
    }

    static Muck muckOf(Animal a, Random r) {
        switch (a.speciesDef().id) {
            case Native950PofData.RABBIT: case Native950PofData.CHINCHOMPA: return Muck.MAMMAL;
            case Native950PofData.CHICKEN: return Muck.BIRD;
            case Native950PofData.SHEEP: case Native950PofData.COW: case Native950PofData.YAK: return r.nextInt(4) == 0 ? Muck.GREEN : Muck.MANURE;
            case Native950PofData.DRAGON: return a.stage <= Native950PofData.CHILD ? Muck.GREEN : Muck.DRAGON;
            default: return Muck.NONE;
        }
    }

    // ------------------------------------------------------------------ totems ([[Perks (player-owned farm)]])

    /** Tier of a pen-species perk: 1 with an elder in one totem pen, 2 with elders in two. Male/female perks count per gender. */
    public static int perkTier(Native950PofState s, int species, int gender) {
        int pens = 0;
        for (int p = 0; p < Native950PofData.PENS; p++) {
            if (Native950PofData.breedingPen(p) || !s.built(p) || !s.pens[p].totem) continue;
            for (Animal a : s.pens[p].animals)
                if (a.stage == Native950PofData.ELDER && a.speciesDef().id == species && (gender < 0 || (gender == 1) == a.female)) { pens++; break; }
        }
        return Math.min(2, pens);
    }
    static int rabbitPerk(Native950PofState s) { int tier = Native950PofPerks.tier(s, Native950PofPerks.Perk.LIKE_RABBITS); return tier == 2 ? 10 : tier == 1 ? 7 : 0; }

    // ------------------------------------------------------------------ produce ([[Produce (player-owned farm)]])

    public static final class Harvest {
        public double xp; public final List<Item> items = new ArrayList<>(); public int stages;
    }

    /**
     * What gathering an animal gives for every stage it grew since it was last gathered: the stage's Farming XP (shiny
     * +25%; Giver/Exalted +3%, Taker/Limited Efficiency/Unlucky for Some -3%, Nice but Dim +14.4%; scaled down to as
     * little as 10% by low health or happiness) and one lot of produce per stage (none for an egg hatching).
     */
    public static Harvest harvest(Animal a, Random r) {
        Harvest h = new Harvest();
        Species s = a.speciesDef(); Breed b = a.breedDef();
        double condition = Math.max(0.10, Math.min(1.0, (a.health + a.happiness) / 200.0) * (a.disease > 0 ? 0.5 : 1.0));
        double traitPct = 3 * a.count(Native950PofData.GIVER) + 3 * a.count(Native950PofData.EXALTED) - 3 * a.count(Native950PofData.TAKER)
                - 3 * a.count(Native950PofData.LIMITED) - 3 * a.count(Native950PofData.UNLUCKY) + 14.4 * a.count(Native950PofData.NICE_BUT_DIM);
        for (int stage = a.claimed + 1; stage <= a.stage; stage++) {
            double xp = s.xp[stage - 1];
            if (a.shiny) xp *= 1.25;
            xp = xp * (100 + traitPct) / 100.0 * condition;
            h.xp += xp; h.stages++;
            if (stage == Native950PofData.CHILD && s.hasEgg()) continue;
            for (Item item : produce(a, b, r)) add(h.items, item);
        }
        return h;
    }

    private static List<Item> produce(Animal a, Breed b, Random r) {
        List<Item> out = new ArrayList<>();
        int sp = b.species;
        if (a.shiny && !b.shinyBreed) {
            switch (sp) {
                case Native950PofData.RABBIT: out.add(new Item(Native950PofData.RABBIT_TEETH, 2)); break;
                case Native950PofData.CHICKEN: out.add(new Item(Native950PofData.SWAMP_TAR, 20)); out.add(new Item(Native950PofData.EGG_ITEM, 1)); break;
                case Native950PofData.CHINCHOMPA: out.add(new Item(Native950PofData.COINS, 20_000)); break;
                case Native950PofData.SHEEP: for (int w : new int[]{Native950PofData.SPRINGSHEARED_WOOL, Native950PofData.SUMMERDOWN_WOOL, Native950PofData.FALLFACED_WOOL, Native950PofData.WINTERWOLD_WOOL}) out.add(new Item(w, 1)); break;
                case Native950PofData.ZYGOMITE: out.add(new Item(Native950PofData.ZYGOMITE_FRUIT, 2)); out.add(new Item(Native950PofData.MORT_MYRE, 2)); out.add(new Item(Native950PofData.MYCELIAL_WEBBING, 4)); break;
                case Native950PofData.COW: {
                    out.add(new Item(Native950PofData.COWHIDE, 1));
                    int milk = r.nextInt(5);
                    int[] milks = {Native950PofData.MILK, Native950PofData.STRAWBERRY_MILK, Native950PofData.VANILLA_MILK, Native950PofData.CHOCOLATEY_MILK};
                    if (milk < 4) out.add(new Item(milks[milk], 1));
                    break;
                }
                case Native950PofData.YAK: out.add(new Item(Native950PofData.YAK_TUFT, 2)); if (r.nextInt(100) == 0) out.add(new Item(Native950PofData.SEALED_CLUE_HARD, 1)); break;
                default: out.addAll(java.util.Arrays.asList(b.produce()));
            }
        } else {
            out.addAll(java.util.Arrays.asList(b.produce()));
            if (b.index == 45 && a.female) out.add(new Item(Native950PofData.YAK_MILK, 2));
            if (b.index == 51 && r.nextInt(100) == 0) out.add(new Item(Native950PofData.DRACONIC_VISAGE, 1));
        }
        if (sp == Native950PofData.RABBIT && !out.isEmpty() && r.nextInt(100) == 0) out.add(new Item(Native950PofData.RABBIT_FOOT, 1));
        // Material traits (the wiki gives no numbers): Producer/Limited Efficiency +1 to a line 25% of the time;
        // Stingy/Nice but Dim/Unlucky for Some -1 from a line 25% of the time; Golden Gift a few coins.
        int more = a.count(Native950PofData.PRODUCER) + a.count(Native950PofData.LIMITED), less = a.count(Native950PofData.STINGY)
                + a.count(Native950PofData.NICE_BUT_DIM) + a.count(Native950PofData.UNLUCKY);
        List<Item> adjusted = new ArrayList<>();
        for (Item item : out) {
            int amount = item.getAmount();
            if (item.getId() != Native950PofData.COINS) {
                for (int i = 0; i < more; i++) if (r.nextInt(4) == 0) amount++;
                for (int i = 0; i < less; i++) if (r.nextInt(4) == 0) amount--;
            }
            if (amount > 0) adjusted.add(new Item(item.getId(), amount));
        }
        if (a.has(Native950PofData.GOLDEN_GIFT)) adjusted.add(new Item(Native950PofData.COINS, 10 + r.nextInt(41)));
        return adjusted;
    }

    static void add(List<Item> list, Item item) {
        for (int i = 0; i < list.size(); i++)
            if (list.get(i).getId() == item.getId()) { list.set(i, new Item(item.getId(), list.get(i).getAmount() + item.getAmount())); return; }
        list.add(item);
    }

    // ------------------------------------------------------------------ selling ([[Player-owned farm#Selling]])

    /** Beans a buyer pays: adolescent base x stage %, plus the additive trait/outfit/preference percentages, rounded down. */
    public static int beans(Animal a, int bonusPercent, boolean preferredBreed, boolean preferredTrait) {
        Species s = a.speciesDef();
        int pct = 100 + bonusPercent + 2 * a.count(Native950PofData.LUCKY) + 3 * a.count(Native950PofData.UNLUCKY) + 5 * a.count(Native950PofData.FORTUNATE)
                - 5 * a.count(Native950PofData.SURLY) - 3 * a.count(Native950PofData.LIMITED) - 10 * a.count(Native950PofData.NICE_BUT_DIM);
        boolean breedMatch = preferredBreed || a.shiny, traitMatch = preferredTrait || a.shiny;
        pct += breedMatch && traitMatch ? 25 : breedMatch || traitMatch ? 10 : 0;
        long value = (long) s.beans * Native950PofData.STAGE_BEAN_PERCENT[a.stage] * Math.max(0, pct) / 10_000L;
        return (int) value;
    }
    /** Baby Shakes: 10% of the species' adolescent base, whatever the animal. */
    public static int babyShakes(Species s) { return s.beans / 10; }

    /** Buyers reset daily (small), every two days (medium) or three (large); period index by UTC day. */
    public static long buyerPeriod(int z, long now) { return now / DAY / Native950PofData.BUYER_RESET_DAYS[z % 3]; }

    public static void refreshBuyers(Native950PofState s, long now, Random r) {
        for (int z = 0; z < s.buyerSpecies.length; z++) {
            long period = buyerPeriod(z, now);
            if (s.buyerPeriod[z] == period && s.buyerSpecies[z] != 0) continue;
            int farm = Native950PofData.buyerFarm(z), size = z % 3 + 1;
            int species = s.advertised[z];
            if (species == 0) {
                List<Integer> present = new ArrayList<>();
                for (int p = 0; p < Native950PofData.PENS; p++) if (Native950PofData.farmOf(p) == farm && Native950PofData.PEN_SIZE[p] == size) { int sp = s.species(p); if (sp != 0 && !present.contains(sp)) present.add(sp); }
                species = !present.isEmpty() ? present.get(r.nextInt(present.size())) : farm == Native950PofData.MANOR
                        ? (size == 1 ? Native950PofData.RABBIT : size == 2 ? Native950PofData.SHEEP : Native950PofData.COW)
                        : (size == 1 ? Native950PofData.FROG : size == 2 ? Native950PofData.JADINKO : Native950PofData.ARCANE);
            }
            s.buyerSpecies[z] = species; s.buyerPeriod[z] = period;
            s.buyerLeft[z] = Native950PofData.BUYER_QUOTA[z % 3] * Native950PofGuild.quotaMultiplier(s.guildRank, size); // Expert/Master/Senior Master: twice as many
            List<Breed> breeds = Native950PofData.breeds(species, -1);
            s.buyerBreed[z] = breeds.get(r.nextInt(breeds.size())).index;
            List<Integer> traits = new ArrayList<>();
            for (Native950PofData.Trait t : Native950PofData.TRAITS)
                if (t.id != Native950PofData.RAVENSWORN && (t.allows(species, 0) || t.allows(species, 1) || t.allows(species, 2))) traits.add(t.id);
            s.buyerTrait[z] = traits.get(r.nextInt(traits.size()));
        }
    }

    // ------------------------------------------------------------------ client variables

    /** Every varbit the farm drives, with the value the player's state implies. */
    public static Map<Integer, Integer> varbits(Native950PofState s) {
        Map<Integer, Integer> out = new LinkedHashMap<>();
        for (int p = 0; p < Native950PofData.PENS; p++) if (Native950PofData.GATE_VARBITS[p] > 0) out.put(Native950PofData.GATE_VARBITS[p], s.built(p) ? 1 : 0);
        for (int p = 0; p < Native950PofData.PENS; p++) {
            Pen pen = s.pens[p];
            out.put(Native950PofData.TROUGH_VARBITS[p], s.built(p) ? Math.min(1000, pen.food) : 0);
            int cap = Native950PofData.PEN_CAPACITY[p];
            for (int i = 0; i < cap; i++) {
                Animal a = s.built(p) && i < pen.animals.size() ? pen.animals.get(i) : null;
                out.put(Native950PofData.SLOT_VARBITS[Native950PofData.SLOT_FIRST[p] + i], a == null ? 0 : a.code());
            }
            for (int i = 0; i < Native950PofData.MANURE_COUNT[p]; i++)
                out.put(Native950PofData.MANURE_VARBIT + Native950PofData.MANURE_FIRST[p] + i, s.built(p) ? Native950PofData.muckValue(p, pen.muck[i]) : 0);
            if (Native950PofData.TOTEM_VARBITS[p] > 0) out.put(Native950PofData.TOTEM_VARBITS[p], s.built(p) && pen.totem ? 1 : 0);
        }
        for (int z = 0; z < Native950PofData.BUYER_VARBITS.length; z++) out.put(Native950PofData.BUYER_VARBITS[z], s.tutorial >= Native950PofTutorial.DONE && s.buyerLeft[z] > 0 ? s.buyerSpecies[z] : 0);
        out.put(Native950PofData.BANK_CHEST_VARBIT, s.has(Native950PofState.U_BANK_CHEST) ? 1 : 0);
        out.put(Native950PofData.SEASONALISER_VARBIT, s.has(Native950PofState.U_SEASONALISER) ? s.season : 0);
        out.put(Native950PofData.JACK_VARBIT, Native950PofTutorial.jackVisible(s) ? 1 : 0);
        out.put(Native950PofData.PREZLEEK_VARBIT, s.tutorial>=Native950PofTutorial.DONE ? 7 : Native950PofTutorial.prezleekVisible(s) ? 2 : 0);
        Native950PofFarmhands.varbits(s, out);
        return out;
    }
}
