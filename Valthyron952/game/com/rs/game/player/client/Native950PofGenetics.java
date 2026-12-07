package com.rs.game.player.client;

import com.rs.game.player.client.Native950PofData.Breed;
import com.rs.game.player.client.Native950PofData.Species;
import com.rs.game.player.client.Native950PofData.Trait;
import com.rs.game.player.client.Native950PofState.Animal;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Breeding outcomes ([[Player-owned farm#Breeding]], [[Breeding]]).
 *
 * <p>Published rules applied exactly: shiny base 1/1,000, replaced by the sum of Sparkling 2% / Glistening 3% / Radiant 5%
 * over both parents and the offspring; dragons breed the same or the next tier (green, blue, red, black) and a royal
 * needs Frost, Poisonous and Shock Breath between the parents plus a black child (extra 5% base); two common brown rabbits
 * only breed common brown; chinchompas only breed their parents' breeds; two spirit yaks never breed a Fremennik yak;
 * sheep and spider breeds follow the farm season (or 21:00-09:00 UTC night breeds); flavour traits raise the matching
 * cow; same-gender pairs adopt at 1/100 of the chance; the breeding pen guarantees a success after five straight failures.
 *
 * <p>Unpublished odds (the wiki gives only the direction) use these documented values: Studly +10 and Virile +5 points
 * of breeding chance per instance, Stressed -5 (six Studly traits then all but guarantee a rabbit birth, as the wiki
 * notes); health and happiness scale the chance between 50% and 100% of itself; a second trait 10% (+10 per Genetic
 * Mutation, -10 per Genetic Inferiority, +15 with the Farmers' Market boost), a third trait 10% of those (+15 per Genetic
 * Instability, +15 with the boost); each trait slot inherits a fitting parent trait half the time; parent breeds 45%/45%
 * with 10% any breed of the species (Good Breeding triples, Strong Genes thirds the 10%); twins at 30/10/10/3/1% for
 * rabbits/chickens/chinchompas/zygomites/dragons.
 */
public final class Native950PofGenetics {
    private Native950PofGenetics() { }

    public static final double SHINY_BASE = 0.001;

    /** Fills {@code a.traits}: parents may be null (checking an unchecked animal rolls fresh traits). */
    public static void rollTraits(Animal a, Animal mother, Animal father, Random r, int multiTraitBonus, boolean born) {
        int mutation = count(mother, father, Native950PofData.GENETIC_MUTATION), instability = count(mother, father, Native950PofData.GENETIC_INSTABILITY),
                inferiority = count(mother, father, Native950PofData.GENETIC_INFERIORITY);
        int second = 10 + 10 * mutation - 10 * inferiority + multiTraitBonus, third = 10 + 15 * instability + multiTraitBonus;
        int traits = 1;
        if (r.nextInt(100) < second) { traits = 2; if (r.nextInt(100) < third) traits = 3; }
        java.util.Arrays.fill(a.traits, 0);
        List<Integer> parentTraits = new ArrayList<>();
        for (Animal p : new Animal[]{mother, father}) if (p != null) for (int t : p.traits) if (t != 0) parentTraits.add(t);
        // Slot 1 always holds the first trait; slots 2 and 3 follow in order (some traits only fit later slots).
        for (int slot = 0; slot < traits; slot++) {
            int chosen = 0;
            if (!parentTraits.isEmpty() && r.nextBoolean()) {
                List<Integer> fit = new ArrayList<>();
                for (int t : parentTraits) if (fits(a, slot, t, born)) fit.add(t);
                if (!fit.isEmpty()) chosen = fit.get(r.nextInt(fit.size()));
            }
            if (chosen == 0) {
                List<Integer> fit = new ArrayList<>();
                for (Trait t : Native950PofData.TRAITS) if (fits(a, slot, t.id, born)) fit.add(t.id);
                if (!fit.isEmpty()) chosen = fit.get(r.nextInt(fit.size()));
            }
            a.traits[slot] = chosen;
        }
    }

    private static boolean fits(Animal a, int slot, int trait, boolean born) {
        Trait t = Native950PofData.trait(trait);
        Species s = a.speciesDef();
        if (t == null || s == null || !t.allows(s.id, slot)) return false;
        if (trait == Native950PofData.RAVENSWORN) return false; // needs the Ravensworn title, never rolled here
        for (int i = 0; i < 3; i++) if (i != slot && a.traits[i] != 0 && Native950PofData.conflicts(a.traits[i], trait)) return false;
        return true;
    }

    static int count(Animal a, Animal b, int trait) { return (a == null ? 0 : a.count(trait)) + (b == null ? 0 : b.count(trait)); }

    /** Breeding chance in percent (before the breeding pen's failure mitigation) for a pair. */
    public static double chance(Animal a, Animal b, int rabbitPerkPercent) {
        Species s = a.speciesDef();
        double base = s.breedChance + 10 * ((a.boost & 1) + (b.boost & 1)) + 10 * count(a, b, Native950PofData.STUDLY) + 5 * count(a, b, Native950PofData.VIRILE) - 5 * count(a, b, Native950PofData.STRESSED);
        double condition = (a.health + a.happiness + b.health + b.happiness) / 400.0;
        double chance = base * (0.5 + 0.5 * condition);
        if (a.female == b.female) chance /= 100.0; // "100 times less as a base chance"
        chance *= 1 + rabbitPerkPercent / 100.0;   // Like Rabbits perk is multiplicative (80% -> 88%)
        return Math.max(0, Math.min(100, chance));
    }

    public static double shinyChance(Animal mother, Animal father, Animal child) {
        double sum = 0;
        for (Animal x : new Animal[]{mother, father, child}) if (x != null)
            sum += 0.02 * x.count(Native950PofData.SPARKLING) + 0.03 * x.count(Native950PofData.GLISTENING) + 0.05 * x.count(Native950PofData.RADIANT);
        return sum > 0 ? sum : SHINY_BASE;
    }

    /** The owner's Farming Guild shiny factor (Senior Master Farmer 1.05), set by the farm clock around a birth. */
    static double rankShinyFactor = 1.0;

    /** A child of two animals of the same species. */
    public static Animal child(Animal a, Animal b, Random r, long now, int season, int multiTraitBonus) {
        Animal mother = a.female ? a : b, father = a.female ? b : a;
        Species s = a.speciesDef();
        Animal c = new Animal();
        c.female = r.nextBoolean();
        c.breed = childBreed(s.id, mother, father, c.female, r, now, season).index;
        c.stage = s.firstStage(); c.claimed = c.stage; c.name = r.nextInt(Native950PofData.NAMES); c.seed = r.nextInt(0x10000);
        c.health = 100; c.happiness = 100;
        int boosts = mother.boost | father.boost;
        rollTraits(c, mother, father, r, multiTraitBonus + ((boosts & 8) != 0 ? 20 : 0), true);
        // Candied / nutritious honeycombs: a better chance of a Joyful / Immune child (50% here; the wiki gives no number).
        if ((boosts & 2) != 0 && r.nextBoolean()) give(c, Native950PofData.JOYFUL);
        if ((boosts & 4) != 0 && r.nextBoolean()) give(c, Native950PofData.IMMUNE);
        double shiny = (shinyChance(mother, father, c) + ((boosts & 16) != 0 ? 0.05 : 0)) * rankShinyFactor;
        if (s.id == Native950PofData.DRAGON) {
            boolean breaths = count(mother, father, Native950PofData.FROST_BREATH) > 0 && count(mother, father, Native950PofData.POISONOUS_BREATH) > 0
                    && count(mother, father, Native950PofData.SHOCK_BREATH) > 0;
            boolean black = c.breed == 50;
            if (breaths && black && r.nextDouble() < shiny + 0.05) { c.breed = 51; c.shiny = true; }
        } else if (r.nextDouble() < shiny) {
            if (s.id == Native950PofData.SPIDER) { c.breed = 35; c.shiny = true; }
            else c.shiny = true;
        }
        return c;
    }

    /** Puts a trait into the first slot it fits (an empty slot first, else replacing that slot's trait). */
    static void give(Animal c, int trait) {
        if (c.has(trait)) return;
        for (int pass = 0; pass < 2; pass++)
            for (int slot = 0; slot < 3; slot++) {
                if (pass == 0 && c.traits[slot] != 0) continue;
                if (!Native950PofData.trait(trait).allows(c.speciesDef().id, slot)) continue;
                int old = c.traits[slot]; c.traits[slot] = 0;
                boolean clash = false; for (int o = 0; o < 3; o++) if (c.traits[o] != 0 && Native950PofData.conflicts(c.traits[o], trait)) clash = true;
                if (clash) { c.traits[slot] = old; continue; }
                if (slot > 0 && c.traits[slot - 1] == 0) { c.traits[slot] = old; continue; }
                c.traits[slot] = trait; return;
            }
    }

    static Breed childBreed(int species, Animal mother, Animal father, boolean female, Random r, long now, int season) {
        Breed m = mother.breedDef(), f = father.breedDef();
        int goodBreeding = count(mother, father, Native950PofData.GOOD_BREEDING), strongGenes = count(mother, father, Native950PofData.STRONG_GENES);
        int wild = Math.max(1, Math.min(60, 10 * (goodBreeding > 0 ? 3 : 1) / (strongGenes > 0 ? 3 : 1)));
        switch (species) {
            case Native950PofData.RABBIT: {
                int mb = m.index == 1 ? 0 : m.index, fb = f.index == 1 ? 0 : f.index;
                if (mb == 0 && fb == 0) return Native950PofData.breed(0);
                return pick(r, wild, mb, fb, Native950PofData.breeds(species, -1));
            }
            case Native950PofData.CHICKEN: {
                if (!female) return Native950PofData.breed(Native950PofData.BREED_ROOSTER);
                int hen = m.gender == 1 ? m.index : Native950PofData.BREED_WHITE_HEN;
                return r.nextInt(100) < 100 - wild * 3 ? Native950PofData.breed(hen) : random(r, Native950PofData.breeds(species, 1));
            }
            case Native950PofData.CHINCHOMPA: return r.nextBoolean() ? m : f;
            case Native950PofData.SHEEP: {
                String variety = variety(r.nextBoolean() ? m : f);
                if (r.nextBoolean()) variety = seasonalSheep(now, season);
                return sheep(variety, female);
            }
            case Native950PofData.SPIDER: {
                Breed parent = r.nextBoolean() ? m : f;
                if (parent.shinyBreed) parent = Native950PofData.breed(29);
                return r.nextBoolean() ? parent : Native950PofData.breed(seasonalSpider(now, season));
            }
            case Native950PofData.ZYGOMITE: return pick(r, wild, m.index, f.index, Native950PofData.breeds(species, -1));
            case Native950PofData.COW: {
                if (!female) return Native950PofData.breed(44);
                int strawberry = 5 + 10 * count(mother, father, Native950PofData.STRAWBERRY), vanilla = 5 + 10 * count(mother, father, Native950PofData.VANILLA),
                        chocolate = 5 + 10 * count(mother, father, Native950PofData.CHOCOLATEY);
                int roll = r.nextInt(100);
                if (roll < strawberry) return Native950PofData.breed(41);
                if (roll < strawberry + vanilla) return Native950PofData.breed(43);
                if (roll < strawberry + vanilla + chocolate) return Native950PofData.breed(42);
                return m.gender == 1 ? m : Native950PofData.breed(40);
            }
            case Native950PofData.YAK:
                if (m.index == 46 && f.index == 46) return m;
                return r.nextBoolean() ? m : f;
            case Native950PofData.DRAGON: {
                int tier = Math.min(50, (r.nextBoolean() ? m : f).index); // royal breeds as black
                if (tier < 50 && r.nextInt(100) < 20) tier++;
                return Native950PofData.breed(tier);
            }
            default: return m;
        }
    }

    private static Breed pick(Random r, int wildPercent, int a, int b, List<Breed> all) {
        int roll = r.nextInt(100);
        if (roll < wildPercent) return random(r, all);
        return Native950PofData.breed(roll % 2 == 0 ? a : b);
    }
    private static Breed random(Random r, List<Breed> list) { return list.get(r.nextInt(list.size())); }

    static String variety(Breed sheep) { return sheep.name.substring(0, sheep.name.indexOf(' ')); }
    static Breed sheep(String variety, boolean female) {
        for (Breed b : Native950PofData.BREEDS)
            if (b.species == Native950PofData.SHEEP && b.name.startsWith(variety + " ") && (b.gender == 1) == female) return b;
        return Native950PofData.breed(female ? 17 : 23);
    }

    /** 1 spring, 2 summer, 3 autumn, 4 winter; a turned-on seasonaliser overrides the natural season. */
    public static int season(long now, int seasonaliser) {
        if (seasonaliser >= 1 && seasonaliser <= 4) return seasonaliser;
        LocalDate d = Instant.ofEpochMilli(now).atZone(ZoneOffset.UTC).toLocalDate();
        int md = d.getMonthValue() * 100 + d.getDayOfMonth();
        if (md >= 320 && md < 621) return 1;
        if (md >= 621 && md < 923) return 2;
        if (md >= 923 && md < 1221) return 3;
        return 4;
    }
    public static boolean night(long now) {
        int h = ZonedDateTime.ofInstant(Instant.ofEpochMilli(now), ZoneOffset.UTC).getHour();
        return h >= 21 || h < 9;
    }
    public static String seasonName(int s) { return s == 1 ? "spring" : s == 2 ? "summer" : s == 3 ? "autumn" : "winter"; }
    static String seasonalSheep(long now, int seasonaliser) {
        if (night(now)) return "Black";
        switch (season(now, seasonaliser)) { case 1: return "Springsheared"; case 2: return "Summerdown"; case 3: return "Fallfaced"; default: return "Winterwold"; }
    }
    static int seasonalSpider(long now, int seasonaliser) {
        if (night(now)) return 30;
        switch (season(now, seasonaliser)) { case 1: return 32; case 2: return 34; case 3: return 33; default: return 31; }
    }
}
