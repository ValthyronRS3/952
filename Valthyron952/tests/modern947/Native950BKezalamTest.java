package com.rs.game.player.client;

import com.rs.game.item.Item;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

/** BOSSES10 kezalam: pure mechanics of Kezalam, the Wanderer (rotation, geometry, loot, frequency tests W). */
public class Native950BKezalamTest {
    static final Native950BossAttacks A = Native950BossAttacks.load("kezalam");

    @Test public void rotationTablesMatchTheWiki() {
        Native950BKezalamEncounter.Special[][] r = Native950BKezalamEncounter.ROTATION;
        assertEquals(3, r.length);
        assertEquals("[SCATTERED, PRISON, TARGETED, SCATTERED, SCARABS, TARGETED]", Arrays.toString(r[0]));
        assertEquals("[TARGETED, PRISON, LINE, TARGETED, SCARABS, LINE]", Arrays.toString(r[1]));
        assertEquals("[SCATTERED_OR_TARGETED, PRISON, LINE, SCATTERED_OR_TARGETED, PRISON, LINE]", Arrays.toString(r[2]));
    }

    @Test public void wikiNumbersAreData() {
        assertEquals(2500, A.attack("Melee auto").maxLifePoints());
        assertEquals(3000, A.attack("Magic auto").maxLifePoints());
        assertEquals(9079, A.attack("Sanctum Blast (line)").maxLifePoints());
        assertEquals(8000, A.attack("Soul Bomb").maxLifePoints());
        assertEquals(6300, A.attack("Scarab explosion").maxLifePoints());
        assertEquals(Native950BossAttack.Type.TYPELESS, A.attack("Soul Bomb").type());
        assertEquals(Native950BossAttack.Hardness.SOFT, A.attack("Soul Bomb").hardness());
        assertEquals(0.5, A.attack("Melee auto").prayer(), 1e-9);
        assertEquals(5, A.constant("autoTicks")); assertEquals(4, A.constant("autoTicksHard"));
        assertEquals(4, A.constant("blastTelegraphTicks")); assertEquals(3, A.constant("blastTelegraphTicksHard"));
        assertEquals(6, A.constant("targetedGap")); assertEquals(5, A.constant("targetedGapHard"));
        assertEquals(50, A.constant("scarabChargeTicks")); assertEquals(25, A.constant("scarabChargeTicksHard"));
        assertEquals(40, A.constant("obeliskTimerTicks")); assertEquals(6000, A.constant("obeliskHeal"));
    }

    @Test public void phaseThresholdsAreThirds() {
        int d = A.constant("phaseDivisor");
        for (int players = 1; players <= 4; players++) {
            int max = 600000 * players;
            assertEquals(400000 * players, (int) ((long) max * (d - 1) / d));
            assertEquals(200000 * players, max / d);
            int hard = A.constant("lifePointsHard") * players;
            assertEquals(600000 * players, (int) ((long) hard * (d - 1) / d));
            assertEquals(300000 * players, hard / d);
        }
    }

    @Test public void targetedSquaresHaveTheWikiSizes() {
        int[] graaah = Native950BKezalamEncounter.square(5471, 1504, 10);
        assertEquals(10, graaah[2] - graaah[0] + 1); assertEquals(10, graaah[3] - graaah[1] + 1);
        assertTrue("covers everything within 2 tiles of the 5x5 footprint 5469-5473", graaah[0] <= 5467 && graaah[2] >= 5475 - 1);
        int[] seven = Native950BKezalamEncounter.square(5464, 1504, 7);
        assertArrayEquals(new int[]{5461, 1501, 5467, 1507}, seven);
    }

    @Test public void scatteredGridLeavesWideningGaps() {
        List<int[]> squares = Native950BKezalamEncounter.scatteredSquares();
        assertEquals(15, squares.size());
        for (int[] q : squares) { assertEquals(7, q[2] - q[0] + 1); assertEquals(7, q[3] - q[1] + 1); }
        // one-tile gap next to the boss, two-tile gap further out (y 1508 and 1516-1517)
        Set<Integer> coveredY = new TreeSet<Integer>();
        for (int[] q : squares) if (q[0] <= 5471 && q[2] >= 5471) for (int y = q[1]; y <= q[3]; y++) coveredY.add(y);
        assertFalse(coveredY.contains(1508)); assertTrue(coveredY.contains(1509)); assertFalse(coveredY.contains(1516)); assertFalse(coveredY.contains(1517));
        assertFalse("the landing column x=5459 is a safe lane", covers(squares, 5459, 1504));
    }

    @Test public void lineGoesFromBothEdgesToTheMiddle() {
        List<List<int[]>> column = Native950BKezalamEncounter.lineSteps(5463, 1510, false);
        assertEquals(6, column.size());                            // 11 squares: 5 pairs + the middle
        for (int i = 0; i < 5; i++) assertEquals(2, column.get(i).size());
        assertEquals(1, column.get(5).size());
        assertArrayEquals(new int[]{5462, 1488, 5464, 1490}, column.get(0).get(0));
        assertArrayEquals(new int[]{5462, 1518, 5464, 1520}, column.get(0).get(1));
        assertArrayEquals(new int[]{5462, 1503, 5464, 1505}, column.get(5).get(0));
        List<List<int[]>> row = Native950BKezalamEncounter.lineSteps(5463, 1510, true);
        assertEquals(5, row.size());                               // 9 squares: 4 pairs + the middle
        assertArrayEquals(new int[]{5458, 1509, 5460, 1511}, row.get(0).get(0));
        assertArrayEquals(new int[]{5482, 1509, 5484, 1511}, row.get(0).get(1));
    }

    @Test public void beastOfDarknessDenominatorFallsToGuaranteed() {
        assertEquals(16, Native950BKezalamLoot.beastBookDenominator(16, 1));
        assertEquals(15, Native950BKezalamLoot.beastBookDenominator(16, 2));
        assertEquals(1, Native950BKezalamLoot.beastBookDenominator(16, 16));
        assertEquals(1, Native950BKezalamLoot.beastBookDenominator(16, 40));
    }

    @Test public void lootTablesSumToTheirDenominators() {
        int relic = 0, common = 0, rare = 0;
        for (Native950BKezalamLoot.Row r : Native950BKezalamLoot.ROWS) {
            if (r.group.equals("relic")) relic += r.weight;
            if (r.group.equals("common")) common += r.weight;
            if (r.group.equals("rare")) rare += r.weight;
        }
        assertEquals(100, relic); assertEquals(2000, common); assertEquals(100, rare);
    }

    @Test public void boundaryRollsPickFirstAndLastRows() {
        assertEquals(57117, Native950BKezalamLoot.weighted("relic", Native950BossRandom.scripted(0)).item);
        assertEquals(57113, Native950BKezalamLoot.weighted("relic", Native950BossRandom.scripted(0.9999)).item);
        assertEquals(1395, Native950BKezalamLoot.weighted("common", Native950BossRandom.scripted(0)).item);
        assertEquals(0, Native950BKezalamLoot.weighted("common", Native950BossRandom.scripted(0.9999)).item);
        assertEquals(42893, Native950BKezalamLoot.weighted("rare", Native950BossRandom.scripted(0.9999)).item);
    }

    @Test public void normalKillAlwaysHasARelicAndTwoCommonRolls() {
        List<Item> items = Native950BKezalamLoot.roll(Native950BossRandom.scripted(0.5), false, 1, false);
        int relics = 0; for (Item i : items) if (i.getId() == 57113 || i.getId() == 57115 || i.getId() == 57117) relics++;
        assertEquals(1, relics);
        assertTrue(items.size() >= 2);
    }

    /** W: seeded frequency of the weighted pools. */
    @Test public void seededFrequencies() {
        Native950BossRandom r = Native950BossRandom.seeded(950147);
        int n = 200000, uniquesNormal = 0, uniquesHard = 0, relicCommon = 0, battlestaff = 0, scattered = 0, rows = 0;
        for (int i = 0; i < n; i++) {
            if (r.between(0, A.constant("uniqueRate") - 1) == 0) uniquesNormal++;
            if (r.between(0, A.constant("uniqueRateHard") - 1) == 0) uniquesHard++;
            if (Native950BKezalamLoot.weighted("relic", r).item == 57117) relicCommon++;
            if (Native950BKezalamLoot.weighted("common", r).item == 1395) battlestaff++;
            if ("Sanctum Blast (scattered)".equals(A.pick(r, "phase3"))) scattered++;
            if (r.chance(0.5)) rows++;
        }
        assertEquals(1.0 / 125, uniquesNormal / (double) n, 0.0015);
        assertEquals(1.0 / 100, uniquesHard / (double) n, 0.0015);
        assertEquals(0.58, relicCommon / (double) n, 0.01);
        assertEquals(0.065, battlestaff / (double) n, 0.005);
        assertEquals(0.5, scattered / (double) n, 0.01);
        assertEquals(0.5, rows / (double) n, 0.01);
    }

    @Test public void runWordRoundTrips() {
        int w = Native950BKezalamSanctum.word(Native950BKezalamSanctum.MODE_HARD, Native950BKezalamSanctum.STAGE_NAKATRA);
        assertEquals(0x22, w);
        assertEquals(0x11, Native950BKezalamSanctum.word(Native950BKezalamSanctum.MODE_NORMAL, Native950BKezalamSanctum.STAGE_KEZALAM));
        assertEquals(0, Native950BKezalamSanctum.word(0, 5));
    }

    static boolean covers(List<int[]> squares, int x, int y) { for (int[] q : squares) if (x >= q[0] && x <= q[2] && y >= q[1] && y <= q[3]) return true; return false; }
}
