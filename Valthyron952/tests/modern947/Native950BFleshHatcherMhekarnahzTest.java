package com.rs.game.player.client;

import com.rs.game.item.Item;
import org.junit.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/** Pure mechanics of Flesh-hatcher Mhekarnahz (BOSSES10 module 144): cycle, zones, series order, loot tables, pet, XP, messages. */
public final class Native950BFleshHatcherMhekarnahzTest {
    static final String KEY = Native950BFleshHatcherMhekarnahz.KEY;

    /** Strategies "Attack rotation": 4 autos | Square | 4 autos | 1st 2nd 3rd telegraph | ... | Minions; repeating. */
    @Test public void rotationFollowsTheWikiCycle() {
        Native950BFleshHatcherMhekarnahzEncounter.Rotation r = new Native950BFleshHatcherMhekarnahzEncounter.Rotation();
        String a = Native950BFleshHatcherMhekarnahzEncounter.Rotation.AUTO;
        List<String> expected = Arrays.asList(a, a, a, a, "square", a, a, a, a, "series", a, a, a, a, "minions", a, a, a, a, "square");
        for (String step : expected) assertEquals(step, r.next(4));
    }

    /** VISUALS pass: the zones are the cache telegraph shapes - 11x11 ring round the 5x5, 17x17 ring round it, four 3x17 strips. */
    @Test public void zonesPartitionTheArenaAroundTheFootprint() {
        Native950BossAttacks a = Native950BossAttacks.load(KEY);
        int inner = a.constant("innerMaxDistance"), middle = a.constant("middleMaxDistance"), outer = a.constant("outerMaxDistance");
        assertEquals(3, inner); assertEquals(6, middle); assertEquals(9, outer);
        assertEquals(-1, Native950BFleshHatcherMhekarnahzEncounter.zoneOf(0, 0, 3, 6, 9));
        assertEquals(0, Native950BFleshHatcherMhekarnahzEncounter.zoneOf(1, 0, 3, 6, 9));
        assertEquals(0, Native950BFleshHatcherMhekarnahzEncounter.zoneOf(3, 3, 3, 6, 9));
        assertEquals(1, Native950BFleshHatcherMhekarnahzEncounter.zoneOf(4, 0, 3, 6, 9));
        assertEquals(1, Native950BFleshHatcherMhekarnahzEncounter.zoneOf(6, 6, 3, 6, 9));
        assertEquals(2, Native950BFleshHatcherMhekarnahzEncounter.zoneOf(7, 6, 3, 6, 9));
        assertEquals(2, Native950BFleshHatcherMhekarnahzEncounter.zoneOf(0, 9, 3, 6, 9));
        assertEquals("a corner (7+ on both axes) is outside every telegraph", -1, Native950BFleshHatcherMhekarnahzEncounter.zoneOf(7, 7, 3, 6, 9));
        assertEquals(-1, Native950BFleshHatcherMhekarnahzEncounter.zoneOf(10, 0, 3, 6, 9));
        int[] counts = new int[3]; int none = 0;
        for (int x = Native950BFleshHatcherMhekarnahz.ARENA_X1; x <= Native950BFleshHatcherMhekarnahz.ARENA_X2; x++)
            for (int y = Native950BFleshHatcherMhekarnahz.ARENA_Y1; y <= Native950BFleshHatcherMhekarnahz.ARENA_Y2; y++) {
                int[] d = Native950BFleshHatcherMhekarnahzEncounter.axisDistance(x, y,
                    Native950BFleshHatcherMhekarnahz.HOME.getX(), Native950BFleshHatcherMhekarnahz.HOME.getY(), 5);
                int zone = Native950BFleshHatcherMhekarnahzEncounter.zoneOf(d[0], d[1], inner, middle, outer);
                if (zone < 0) none++; else counts[zone]++;
            }
        assertEquals(24 * 23, none + counts[0] + counts[1] + counts[2]);
        assertEquals("inner = 11x11 - 5x5", 96, counts[0]);
        assertEquals("middle = 17x17 - 11x11", 168, counts[1]);
        assertEquals("outer = four whole 3x17 strips inside the arena", 4 * 3 * 17, counts[2]);
        assertEquals("under the boss (25) + corners (4 x 9) + the east column 10 tiles out (23)", 25 + 36 + 23, none);
    }

    /** VISUALS pass: each zone's telegraph pieces (tile, spot, angle) cover exactly that zone's tiles. */
    @Test public void telegraphPiecesCoverExactlyTheirZone() {
        Native950BossAttacks a = Native950BossAttacks.load(KEY);
        int inner = a.constant("innerMaxDistance"), middle = a.constant("middleMaxDistance"), outer = a.constant("outerMaxDistance");
        int hx = Native950BFleshHatcherMhekarnahz.HOME.getX(), hy = Native950BFleshHatcherMhekarnahz.HOME.getY();
        int cx = hx + Native950BFleshHatcherMhekarnahzVisuals.FOOTPRINT_HALF, cy = hy + Native950BFleshHatcherMhekarnahzVisuals.FOOTPRINT_HALF;
        // Model widths measured from the cache (report): 8918 11x11 hole 5x5, 8919 17x17 hole 11x11, 8916/8917 3x17 (N/S turned).
        String[] zones = {Native950BFleshHatcherMhekarnahzEncounter.INNER, Native950BFleshHatcherMhekarnahzEncounter.MIDDLE, Native950BFleshHatcherMhekarnahzEncounter.OUTER};
        for (int z = 0; z < 3; z++) {
            java.util.Set<String> drawn = new java.util.HashSet<String>(), hit = new java.util.HashSet<String>();
            for (int x = cx - 12; x <= cx + 12; x++) for (int y = cy - 12; y <= cy + 12; y++) {
                int ox = x - cx, oy = y - cy;
                boolean in;
                if (z == 0) in = Math.max(Math.abs(ox), Math.abs(oy)) <= 5 && Math.max(Math.abs(ox), Math.abs(oy)) > 2;
                else if (z == 1) in = Math.max(Math.abs(ox), Math.abs(oy)) <= 8 && Math.max(Math.abs(ox), Math.abs(oy)) > 5;
                else in = Math.abs(Math.abs(ox) - Native950BFleshHatcherMhekarnahzVisuals.EDGE_OFFSET) <= 1 && Math.abs(oy) <= 8
                       || Math.abs(Math.abs(oy) - Native950BFleshHatcherMhekarnahzVisuals.EDGE_OFFSET) <= 1 && Math.abs(ox) <= 8;
                if (in) drawn.add(x + "," + y);
                int[] d = Native950BFleshHatcherMhekarnahzEncounter.axisDistance(x, y, hx, hy, 5);
                if (Native950BFleshHatcherMhekarnahzEncounter.zoneOf(d[0], d[1], inner, middle, outer) == z) hit.add(x + "," + y);
            }
            assertEquals(zones[z] + ": the drawn telegraph is the damage area", drawn, hit);
        }
    }

    /** W: "The 3 telegraphs will change what order they go in, but the zones will not repeat during a single rotation." */
    @Test public void seriesOrderIsAUniformPermutation() {
        Native950BossRandom random = Native950BossRandom.seeded(20260927L);
        Map<String, Integer> seen = new HashMap<String, Integer>();
        int n = 60000;
        for (int i = 0; i < n; i++) {
            List<String> order = Native950BFleshHatcherMhekarnahzEncounter.seriesOrder(random);
            assertEquals(3, order.size());
            assertEquals(3, new java.util.HashSet<String>(order).size());
            seen.merge(order.toString(), 1, Integer::sum);
        }
        assertEquals(6, seen.size());
        for (int count : seen.values()) assertEquals(1.0 / 6, count / (double) n, 0.01);
    }

    @Test public void attackTableCarriesTheWikiNumbers() {
        Native950BossAttacks a = Native950BossAttacks.load(KEY);
        assertEquals(1750, a.attack("Magic auto-attack").maxLifePoints());
        assertEquals(Native950BossAttack.Type.MAGIC, a.attack("Magic auto-attack").type());
        assertEquals(5, a.cooldownTicks("Magic auto-attack"));
        assertEquals(4000, a.attack("Square telegraph").maxLifePoints());
        assertEquals(Native950BossAttack.Type.RANGED, a.attack("Square telegraph").type());
        for (String zone : new String[]{"Inner telegraph", "Middle telegraph", "Outer telegraph"}) {
            assertEquals(4000, a.attack(zone).maxLifePoints());
            assertEquals(Native950BossAttack.Type.TYPELESS, a.attack(zone).type());
            assertEquals(Native950BossAttack.Hardness.SOFT, a.attack(zone).hardness());
        }
        assertEquals(1250, a.attack("Warped Seeker magic").maxLifePoints());
        assertEquals(4, a.constant("autosPerSpecial"));
        assertEquals(1, a.constant("squareRadius"));
        assertEquals(3, a.constant("sacsPerPlayer"));
        assertEquals(Native950BossClock.ticks(10), a.constant("sacTimerTicks"));
        assertEquals(6500, a.constant("seekerLifePoints"));
        assertEquals(7, a.constant("lootRolls"));
        assertEquals(50, a.constant("xpBoostPercent"));
        assertEquals(40, a.constant("dungeoneeringLevel"));
    }

    @Test public void identityNamesTheKillIdAndBeastsRecord() {
        Native950BossKey k = Native950BossKey.of(KEY);
        assertArrayEquals(new int[]{30823}, k.killIds);
        assertEquals(52661, k.beastsStruct);
        assertEquals(17384, k.log);
    }

    @Test public void dropTablesAreCompleteAndExactWhereTheWikiIsNumeric() throws Exception {
        Native950DropTables.Data data;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                Native950BFleshHatcherMhekarnahzTest.class.getResourceAsStream(Native950BossDataTable.path(KEY, "drops.tsv")), StandardCharsets.UTF_8))) {
            data = Native950DropTables.parse(r, false);
        }
        Map<String, Native950DropTables.Table> byGroup = new HashMap<String, Native950DropTables.Table>();
        for (Native950DropTables.Table t : data.byKey.values()) byGroup.put(t.group, t);
        double main = 0; for (Native950DropTables.Row row : byGroup.get("main").main) main += row.chance;
        assertEquals(1.0, main, 1e-9);
        assertEquals(25, byGroup.get("main").main.size());
        double charms = 0; for (Native950DropTables.Row row : byGroup.get("charms").main) charms += row.chance;
        assertEquals(1.0, charms, 1e-9);
        Map<Integer, Double> pre = new HashMap<Integer, Double>();
        for (Native950DropTables.Row row : byGroup.get("pre").pre) pre.put(row.itemId, row.chance);
        assertEquals(1.0 / 128, pre.get(60101), 1e-12);
        assertEquals(1.0 / 128, pre.get(60088), 1e-12);
        Map<Integer, Double> tert = new HashMap<Integer, Double>();
        for (List<Native950DropTables.Row> group : byGroup.get("tertiary").tertiary.values()) for (Native950DropTables.Row row : group) tert.put(row.itemId, row.chance);
        assertEquals(1.0 / 1000000, tert.get(41582), 1e-15);
        assertEquals(1.0 / 500, tert.get(63514), 1e-12);
        assertSame(byGroup.get("main"), data.byNpc.get(30823));
    }

    /** Mhekarnahz's eye: "base drop rate of 1/800 and a threshold of 200" (Alt rarity 10/800 at the cap). */
    @Test public void petThresholdFollowsTheEyePage() {
        assertEquals(1.0 / 800, Native950BossPets.chanceWithThreshold(0, 0, 800, 200), 0);
        assertEquals(1.0 / 800, Native950BossPets.chanceWithThreshold(199, 0, 800, 200), 0);
        assertEquals(2.0 / 800, Native950BossPets.chanceWithThreshold(200, 0, 800, 200), 0);
        assertEquals(10.0 / 800, Native950BossPets.chanceWithThreshold(100000, 0, 800, 200), 0);
    }

    @Test public void xpBoostAddsHalfOfTheKillPool() {
        assertEquals(275, Native950BFleshHatcherMhekarnahzEncounter.bonusShare(550, 50));
        // awardKill pays half the credited engine damage; paying it for the bonus share adds exactly 50 %.
        assertEquals(550 * 0.5 * 0.5, Native950MeleeFormulas.killExperience(12500, Native950BFleshHatcherMhekarnahzEncounter.bonusShare(550, 50)), 1e-9);
    }

    /** BOSSAUTH solak: Transcript "Defeating" colours - a record line in #F8D918, otherwise "Completion Time:" in #2DBA14. */
    @Test public void completionMessagesFollowTheTranscript() {
        assertEquals("<col=f8d918>Completion Time: 1:00.0 - New Personal Record!</col>", Native950BFleshHatcherMhekarnahzEncounter.completionMessage(100, -1));
        assertEquals("<col=f8d918>Completion Time: 1:00.0 - New Personal Record! An improvement of 6 seconds!</col>", Native950BFleshHatcherMhekarnahzEncounter.completionMessage(100, 110));
        assertEquals("<col=2dba14>Completion Time:</col> 1:06.0", Native950BFleshHatcherMhekarnahzEncounter.completionMessage(110, 100));
    }

    @Test public void repeatedRowsStackIntoOneCorpseEntry() {
        List<Item> merged = Native950BFleshHatcherMhekarnahzRewards.merge(Arrays.asList(new Item(9194, 2), new Item(12158, 8), new Item(9194, 2)));
        assertEquals(2, merged.size());
        assertEquals(9194, merged.get(0).getId());
        assertEquals(4, merged.get(0).getAmount());
    }
}
