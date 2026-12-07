package com.rs.game.player.client;

import com.rs.game.item.Item;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

/**
 * BOSSAUTH telos: pure Telos rules against the current RS3 wiki (fetched 4 Oct 2026).
 * <ul>
 *   <li>Phase 5 golem sets: "All three golem sets must be cycled before it can resummon them ... The golems may not be summoned
 *       back-to-back either" (Telos, the Warden/Strategies, Phase 5) - seeded frequency over every valid order (obligation W).</li>
 *   <li>Unique chance: Module:Telos calculator calculateDroprateInverse (enrage, streak including this kill, tier-4 luck +25
 *       enrage before the silver/bronze penalties, 1/15 cap).</li>
 *   <li>Death retention: 5% at a streak of 1, +5% per kill, 75% from 15, whole items per stack ("16 uncut onyxes ... killstreak of
 *       58, then 4 ... lost ... 12 kept", Telos, the Warden, Drop mechanics).</li>
 * </ul>
 */
public final class Native950BTelosAuthenticityTest {
    @Test public void golemSetsCycleEveryTypeAndNeverRepeatAcrossTheSeam() {
        Native950BossRandom r = Native950BossRandom.seeded(950L);
        Map<String, Integer> afterNone = new TreeMap<>();
        Map<Integer, Map<String, Integer>> after = new TreeMap<>();
        for (int i = 0; i < 6000; i++) {
            int last = i % 4 - 1; // -1 (first set of the phase), 0, 1, 2
            List<Integer> set = Native950BTelosMechanics.golemSet(last, r);
            assertEquals("a set holds all three types: " + set, new TreeSet<>(Arrays.asList(0, 1, 2)), new TreeSet<>(set));
            assertEquals(3, set.size());
            assertNotEquals("no back-to-back summon across sets: last " + last + " set " + set, Integer.valueOf(last), set.get(0));
            Map<String, Integer> tally = last < 0 ? afterNone : after.computeIfAbsent(last, k -> new TreeMap<>());
            tally.merge(set.toString(), 1, Integer::sum);
        }
        assertEquals("the first set of the phase can be any of the six orders " + afterNone, 6, afterNone.size());
        for (int n : afterNone.values()) assertTrue("first sets are uniform " + afterNone, Math.abs(n - 1500 / 6.0) < 1500 / 6.0 * 0.25);
        for (Map.Entry<Integer, Map<String, Integer>> row : after.entrySet()) {
            assertEquals("after a set ending in " + row.getKey() + " the four orders not starting with it all occur " + row.getValue(), 4, row.getValue().size());
            for (int n : row.getValue().values()) assertTrue("uniform over the valid orders " + row.getValue(), Math.abs(n - 1500 / 4.0) < 1500 / 4.0 * 0.2);
        }
    }

    @Test public void uniqueChanceFollowsTheWikiCalculator() {
        // floor(max(1/p, 15)), p = (1000 + 25e' + 300s) / 1e6, /10 below 100%, /3 more below 25%; e' = e + 25 with tier-4 luck
        assertEquals(23076, Native950BTelosRewards.inverse(0, 1, false));     // 1300/1e6/30
        assertEquals(263, Native950BTelosRewards.inverse(100, 1, false));     // 3800/1e6
        assertEquals(225, Native950BTelosRewards.inverse(100, 1, true));      // 4425/1e6
        assertEquals(2272, Native950BTelosRewards.inverse(99, 1, true));      // (1000+3100+300)/1e6/10 -> the luck stack is penalised too
        assertEquals(15, Native950BTelosRewards.inverse(4000, 200, false));   // the 1/15 cap
        assertEquals(15, Native950BTelosRewards.inverse(2449, 200, false));   // "start your streak at 2449% enrage ... for the same results" as 4000%
    }

    @Test public void deathKeepsFiveToSeventyFivePercentInWholeItems() {
        List<Item> chest = Arrays.asList(new Item(6571, 16), new Item(995, 1000));
        assertEquals(12, amount(Native950BTelosRewards.retained(chest, 58), 6571));   // the wiki's 16 onyx at streak 58
        assertEquals(50, amount(Native950BTelosRewards.retained(chest, 1), 995));     // 5% at streak 1
        assertEquals(0, amount(Native950BTelosRewards.retained(chest, 1), 6571));     // 5% of 16 onyx is under one whole item
        assertEquals(750, amount(Native950BTelosRewards.retained(chest, 15), 995));   // 75% from 15 kills
        assertEquals(700, amount(Native950BTelosRewards.retained(chest, 14), 995));
        assertTrue("nothing kept without a streak", Native950BTelosRewards.retained(chest, 0).isEmpty());
    }
    private static int amount(List<Item> items, int id) { int n = 0; for (Item i : items) if (i.getId() == id) n += i.getAmount(); return n; }
}
