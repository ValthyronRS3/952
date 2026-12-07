package com.rs.game.player.client;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.rs.game.player.client.Native950HunterCreatures.Reward;
import com.rs.game.player.client.Native950HunterCreatures.Row;
import com.rs.game.player.client.Native950HunterCreatures.Trap;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/** SKILLS11 hunter (28 Sep 2026): the new techniques' tables against the current RS3 wiki. */
public class Native950HunterSkills11Test {

    private static Row row(String name) {
        for (Row r : Native950HunterCreatures.rows()) if (r.name.equals(name)) return r;
        throw new AssertionError(name);
    }

    private static List<Integer> ids(List<Reward> rewards) {
        List<Integer> out = new ArrayList<Integer>();
        for (Reward r : rewards) { out.add(r.id); assertEquals(1, r.min); assertEquals(1, r.max); }
        return out;
    }

    /** Wiki "Tracking" table + kebbit pages: level, XP; bones 526 + raw beast meat 9986 + fur/spike. */
    @Test public void trackingAreasMatchTheWiki() {
        Object[][] wiki = {
                {"polar", "Polar kebbit", 1, 17.5, 10117}, {"common", "Common kebbit", 3, 41.0, 10121},
                {"feldip", "Feldip weasel", 7, 54.5, 10119}, {"uzer", "Desert devil", 13, 93.0, 10123},
                {"razor", "Razor-backed kebbit", 49, 470.0, 10107},
                {"taverley", "Polar kebbit", 1, 17.5, 10117}}; // SKILLS11P2 hunter: Taverley Hunter area polar kebbits
        assertEquals(6, Native950HunterTracking.areas().size());
        for (Object[] w : wiki) {
            Native950HunterTracking.Area a = Native950HunterTracking.areas().get(w[0]);
            assertNotNull((String) w[0], a);
            assertEquals(w[1], a.kebbit);
            assertEquals(((Integer) w[2]).intValue(), a.level);
            assertEquals((Double) w[3], a.xp, 0.0);
            List<Integer> loot = ids(a.rewards);
            assertEquals(3, loot.size());
            assertTrue(loot.contains(526) && loot.contains(9986) && loot.contains((Integer) w[4]));
        }
    }

    /** Every burrow of every area yields a trail that ends in a hiding place (Bush/Snow drift/Disturbed sand). */
    @Test public void everyBurrowHasATrailToAHidingPlace() {
        int burrows = 0;
        for (Native950HunterTracking.Area a : Native950HunterTracking.areas().values()) {
            for (Native950HunterTracking.Spot s : a.spots.values()) {
                if (s.role != Native950HunterTracking.Role.BURROW) continue;
                burrows++;
                for (int pick = 0; pick < 3; pick++) {
                    final int p = pick;
                    Native950HunterTracking.Trail t = Native950HunterTracking.plan(a, s, bound -> p % bound);
                    assertNotNull(a.id + " burrow " + s.x + "," + s.y, t);
                    assertEquals(s, t.path.get(0));
                    assertEquals(Native950HunterTracking.Role.HIDE, t.hide().role);
                    assertEquals(t.path.size() - 1, t.edges.size());
                    for (int i = 0; i < t.edges.size(); i++) assertEquals(t.path.get(i + 1), t.edges.get(i).other(t.path.get(i)));
                }
            }
        }
        assertEquals(14, burrows); // SKILLS11P2 hunter: +2 Taverley holes
    }

    /** Wiki "Pitfall trapping" table + creature pages. */
    @Test public void pitfallCreaturesMatchTheWiki() {
        Native950HunterPitfall.Beast larupia = Native950HunterPitfall.beastForNpc(5104);
        Native950HunterPitfall.Beast graahk = Native950HunterPitfall.beastForNpc(5105);
        Native950HunterPitfall.Beast kyatt = Native950HunterPitfall.beastForNpc(5103);
        assertEquals(31, larupia.level); assertEquals(165.0, larupia.xp, 0.0); assertEquals(10093, larupia.tatty); assertEquals(10095, larupia.perfect);
        assertEquals(41, graahk.level); assertEquals(231.0, graahk.xp, 0.0); assertEquals(10097, graahk.tatty); assertEquals(10099, graahk.perfect);
        assertEquals(55, kyatt.level); assertEquals(315.0, kyatt.xp, 0.0); assertEquals(10101, kyatt.tatty); assertEquals(10103, kyatt.perfect);
        assertEquals(kyatt, Native950HunterPitfall.beastForPit(19253));
        assertEquals(larupia, Native950HunterPitfall.beastForPit(19261));
        assertEquals(graahk, Native950HunterPitfall.beastForPit(19268));
        // "perfect fur approximately one-fourth of the time"
        assertEquals(10095, Native950HunterPitfall.fur(larupia, b -> 0));
        assertEquals(10093, Native950HunterPitfall.fur(larupia, b -> 3));
    }

    /** Wiki "Magic box" (71 / 450, Imp-in-a-box (2)) and "Rabbit snaring" (27 / 144, raw rabbit + bones + rabbit foot). */
    @Test public void magicBoxAndRabbitRows() {
        Row imp = row("Imp");
        assertEquals(Trap.MAGIC_BOX, imp.trap); assertEquals(71, imp.level); assertEquals(450.0, imp.xp, 0.0);
        assertEquals(19226, imp.caught); assertEquals(10027, imp.rewards.get(0).id);
        assertEquals(imp, Native950HunterCreatures.forNpc(708));
        Row rabbit = row("White rabbit");
        assertEquals(Trap.RABBIT_SNARE, rabbit.trap); assertEquals(27, rabbit.level); assertEquals(144.0, rabbit.xp, 0.0);
        assertEquals(0, rabbit.npcIds.length);
        List<Integer> loot = ids(rabbit.rewards);
        assertTrue(loot.contains(3226) && loot.contains(526) && loot.contains(10134));
        assertEquals(71, Native950HunterTraps.layLevel(Trap.MAGIC_BOX));
        assertEquals(27, Native950HunterTraps.layLevel(Trap.RABBIT_SNARE));
        assertTrue(Trap.MAGIC_BOX.isItem() && Trap.RABBIT_SNARE.isItem());
        assertEquals(10025, Native950HunterCreatures.forTrap(Trap.MAGIC_BOX).get(0).trapItem);
        assertEquals(10031, Native950HunterCreatures.forTrap(Trap.RABBIT_SNARE).get(0).trapItem);
        assertTrue(Native950HunterTraps.baitMatches(imp, 1474) && Native950HunterTraps.baitMatches(imp, 1476) && Native950HunterTraps.baitMatches(imp, 1472));
    }

    /** Wiki "Implings" table + creature/jar pages: level, Gielinor XP, jar; each MAIN table sums to its common denominator. */
    @Test public void rareImplingsMatchTheWiki() {
        Object[][] wiki = {{7845, 13337, 76, 497.0, 16160}, {14932, 31335, 79, 520.0, 101}, {7902, 15515, 87, 585.0, 3000},
                {20102, 32272, 95, 820.0, 1000}, {30175, 55195, 68, 442.0, 256}};
        for (Object[] w : wiki) {
            Native950HunterRareImplings.Kind k = Native950HunterRareImplings.forNpc((Integer) w[0]);
            assertNotNull(k);
            assertEquals(((Integer) w[1]).intValue(), k.jar);
            assertEquals(((Integer) w[2]).intValue(), k.level);
            assertEquals((Double) w[3], k.xp, 0.0);
            assertEquals(((Integer) w[4]).intValue(), k.total);
        }
        assertEquals(29313, Native950HunterRareImplings.ENERGY[Native950HunterRareImplings.energyTier(1)]);
        assertEquals(31312, Native950HunterRareImplings.ENERGY[Native950HunterRareImplings.energyTier(75)]);
        assertEquals(29324, Native950HunterRareImplings.ENERGY[Native950HunterRareImplings.energyTier(99)]);
        assertEquals(29257, Native950HunterRareImplings.tiered(Native950HunterRareImplings.RESTORATION, 99));
        assertEquals(29239, Native950HunterRareImplings.tiered(Native950HunterRareImplings.RESTORATION, 1));
    }

    /** Wiki "Charming moth": gold 4/10, green 3/10, crimson 2/10, blue 1/10; 88 Hunter, 83 Agility, 570 + 90 XP. */
    @Test public void charmingMothTable() {
        int[] counts = new int[4];
        int[] ids = {12158, 12159, 12160, 12163};
        for (int r = 0; r < 10; r++) for (int i = 0; i < 4; i++) if (Native950HunterCharmingMoths.charm(r) == ids[i]) counts[i]++;
        assertEquals(4, counts[0]); assertEquals(3, counts[1]); assertEquals(2, counts[2]); assertEquals(1, counts[3]);
        assertEquals(88, Native950HunterCharmingMoths.HUNTER); assertEquals(83, Native950HunterCharmingMoths.AGILITY);
        assertEquals(570.0, Native950HunterCharmingMoths.HUNTER_XP, 0.0); assertEquals(90.0, Native950HunterCharmingMoths.AGILITY_XP, 0.0);
    }

    /** Wiki "Skilling success chance": interpolate = low + floor((high-low)(level-1)/98), out of 2,550,001 after x10,000. */
    @Test public void skillingSuccessFunction() {
        assertEquals(56, Native950HunterChance.interpolate(56, 368, 1));
        assertEquals(368, Native950HunterChance.interpolate(56, 368, 99));
        assertEquals(56 + (312 * 26) / 98, Native950HunterChance.interpolate(56, 368, 27));
        assertEquals(1380000L, Native950HunterChance.threshold(56, 368, 27, 0));
        assertEquals(192 + (64 * 26) / 98, Native950HunterChance.interpolate(192, 256, 27));
        assertEquals(1.0, Native950HunterChance.chance(56, 368, 99), 0.0); // 368/255 > 1: certain at 99
        assertEquals(1380000.0 / 2550001.0, Native950HunterChance.chance(56, 368, 27), 1e-12);
        assertEquals(1449000L, Native950HunterChance.threshold(56, 368, 27, 5));
    }
}
