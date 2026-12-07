package com.rs.game.player.client;

import java.util.HashMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * SKILLS11 construction: the Fort Forinthry blueprint table against the RS3 wiki (hermetic, no cache). Expected values are
 * typed from the wiki's "Template:Workshop tiers", "Template:Town Hall tiers", "Template:Chapel tiers", "Template:Command
 * Centre tiers", "Template:Kitchen tiers", "Template:Guardhouse tiers", "Template:Grove tiers", "Template:Ranger's
 * Workroom tiers", "Template:Botanist's Workbench tiers", "Fort Forinthry/Walls and gates", "Fort Forinthry lodestone",
 * "Side gate", "Eastern border wall" and "Eternal reinforcement" (28 Sep 2026).
 */
public class Native950ConstructionFortTest {
    // item, level, xp, frame (unnoted id), frame qty, segments
    private static final int[][] BUILDINGS = {
        {54419, 1, 2304, 54452, 8}, {54420, 35, 17280, 54456, 20}, {54421, 75, 110592, 54854, 48},     // Workshop
        {54422, 10, 4320, 54454, 10}, {54423, 45, 25344, 54850, 22}, {54424, 80, 167040, 54856, 60},  // Town Hall
        {54425, 15, 4320, 54454, 10}, {54426, 55, 35712, 54852, 24}, {54427, 90, 165600, 54858, 50},  // Chapel
        {54428, 25, 7488, 54848, 12}, {54429, 70, 59904, 54854, 26}, {54430, 99, 264960, 54858, 80},  // Command Centre
        {54541, 25, 7488, 54848, 12}, {54542, 50, 32736, 54852, 22}, {54543, 85, 139200, 54856, 50},  // Kitchen
        {54722, 40, 16128, 54850, 14}, {54723, 65, 48672, 54458, 26}, {54724, 95, 231840, 54858, 70}, // Guardhouse
        {54831, 50, 2304, 54452, 8}, {54832, 50, 17280, 54456, 20}, {54833, 60, 89856, 54458, 48},    // Grove
        {55159, 50, 20832, 54852, 14}, {55160, 65, 44928, 54458, 24}, {55161, 80, 116928, 54856, 42}, // Ranger's Workroom
        {55933, 54, 5952, 54852, 4}, {55934, 78, 18432, 54854, 8}, {55935, 92, 39744, 54858, 12},     // Botanist's Workbench
    };
    // Walls and gates: item, segments, planks
    private static final int[][] WALLS = {
        {54431, 6, 10}, {54432, 6, 10}, {54433, 10, 0}, {54434, 5, 0}, {54435, 10, 0}, {54436, 10, 0},
        {54437, 5, 0}, {54438, 10, 0}, {54439, 5, 0}, {54440, 5, 0}, {54441, 5, 0}, {54442, 5, 0},
    };

    private static Map<Integer, Integer> mats(Native950ConstructionFort.Plan p) {
        Map<Integer, Integer> m = new HashMap<>();
        for (int[] row : p.materials) { assertEquals("noted form follows the item", row[0] + 1, row[1]); m.put(row[0], row[2]); }
        return m;
    }

    @Test public void buildingTiersMatchTheWiki() {
        for (int[] b : BUILDINGS) {
            Native950ConstructionFort.Plan p = Native950ConstructionFort.plan(b[0]);
            assertNotNull("plan " + b[0], p);
            assertEquals(p.name + " level", b[1], p.level);
            assertEquals(p.name + " xp", b[2], p.xp, 0);
            Map<Integer, Integer> m = mats(p);
            assertEquals(p.name + " materials", 2, m.size());
            assertEquals(p.name + " frames", Integer.valueOf(b[4]), m.get(b[3]));
            assertEquals(p.name + " stone wall segments", Integer.valueOf(6), m.get(54460));
            assertEquals(Native950ConstructionFort.Kind.BUILDING, p.kind);
        }
    }

    @Test public void wallsAndGatesMatchTheWiki() {
        double total = 0;
        for (int[] w : WALLS) {
            Native950ConstructionFort.Plan p = Native950ConstructionFort.plan(w[0]);
            assertEquals(p.name + " level", 1, p.level);
            assertEquals(p.name + " xp", 3360, p.xp, 0);
            Map<Integer, Integer> m = mats(p);
            assertEquals(p.name + " segments", Integer.valueOf(w[1]), m.get(54460));
            assertEquals(p.name + " planks", w[2] == 0 ? null : Integer.valueOf(w[2]), m.get(960));
            assertEquals(p.name + " 160 base batches", 160, p.batches());
            total += p.xp;
        }
        assertEquals("Walls and gates total", 40320, total, 0);
        Native950ConstructionFort.Plan border = Native950ConstructionFort.plan(54834);
        assertEquals(50, border.level); assertEquals(3360, border.xp, 0);
        assertEquals(Integer.valueOf(6), mats(border).get(54460)); assertEquals(Integer.valueOf(6), mats(border).get(1511));
        Native950ConstructionFort.Plan lode = Native950ConstructionFort.plan(54443);
        assertEquals(1, lode.level); assertEquals(1100, lode.xp, 0); assertEquals(Integer.valueOf(10), mats(lode).get(3420)); assertEquals(50, lode.batches());
        Native950ConstructionFort.Plan gate = Native950ConstructionFort.plan(54835);
        assertEquals(50, gate.level); assertEquals(1100, gate.xp, 0); assertEquals(Integer.valueOf(5), mats(gate).get(54460));
        Native950ConstructionFort.Plan eternal = Native950ConstructionFort.plan(63411);
        assertEquals(105, eternal.level); assertEquals(499200, eternal.xp, 0);
        assertEquals(Integer.valueOf(65), mats(eternal).get(63439)); assertEquals(Integer.valueOf(6), mats(eternal).get(54460));
        assertEquals("eternal reinforcement 1,120 progress (27 July 2026)", 1120, eternal.batches());
        assertEquals(43, Native950ConstructionFort.plans().size());
    }

    @Test public void totalsMatchTheFortPage() {
        // Fort Forinthry "Buildings" table: 16 wooden, 20 oak, 24 willow, 40 teak, 36 maple, 64 acadia, 98 mahogany,
        // 82 yew, 152 magic, 212 elder frames and 162 stone wall segments for every building tier.
        int[][] expected = {{54452, 16}, {54454, 20}, {54848, 24}, {54456, 40}, {54850, 36}, {54852, 64}, {54458, 98},
                {54854, 82}, {54856, 152}, {54858, 212}, {54460, 162}};
        Map<Integer, Integer> sum = new HashMap<>();
        for (Native950ConstructionFort.Plan p : Native950ConstructionFort.plans())
            if (p.kind == Native950ConstructionFort.Kind.BUILDING) for (int[] m : p.materials) sum.merge(m[0], m[2], Integer::sum);
        for (int[] e : expected) assertEquals("total of " + e[0], Integer.valueOf(e[1]), sum.get(e[0]));
    }

    @Test public void experienceFormula() {
        Native950ConstructionFort.State s = new Native950ConstructionFort.State();
        s.perfect = 100;
        assertEquals("Perfect Build 100% = +60%", 1.6, Native950ConstructionFort.multiplier(s), 1e-12);
        s.perfect = 99; assertEquals("99% counts 19 steps of 5%", 1.57, Native950ConstructionFort.multiplier(s), 1e-12);
        s.built.put("workshop", 3); s.perfect = 0;
        assertEquals("Workshop tier 3 +15%", 1.15, Native950ConstructionFort.multiplier(s), 1e-12);
        assertEquals("optimal +40% progress", Native950ConstructionFort.PROGRESS_REGULAR * 1.4, Native950ConstructionFort.PROGRESS_OPTIMAL, 1e-12);
        assertEquals("1.8 s batches", 3, Native950ConstructionFort.BATCH_TICKS);
    }

    @Test public void stateRoundTripAndValidation() throws Exception {
        Native950ConstructionFort.State s = new Native950ConstructionFort.State();
        s.built.put("workshop", 2); s.built.put("frontgate", 1);
        s.active = 54422; s.progress = 35; s.perfect = 88; s.target = "townhall";
        byte[] bytes = s.encode();
        Native950ConstructionFort.State back = Native950ConstructionFort.State.decode(bytes);
        assertEquals(2, back.tier("workshop")); assertEquals(1, back.tier("frontgate")); assertEquals(0, back.tier("chapel"));
        assertEquals(54422, back.active()); assertEquals(35, back.progress()); assertEquals(88, back.perfect()); assertEquals("townhall", back.target());
        assertTrue(Native950ConstructionFort.validSaved(bytes));
        assertFalse(Native950ConstructionFort.validSaved(new byte[] {1, 1, 0, 3, 'x', 'y', 'z', 1}));
        byte[] trailing = java.util.Arrays.copyOf(bytes, bytes.length + 1);
        assertFalse(Native950ConstructionFort.validSaved(trailing));
    }

    @Test public void everySiteHasHotspotsAndEveryPlanASite() {
        for (Native950ConstructionFort.Site site : Native950ConstructionFort.sites()) assertTrue(site.key, site.hotspots.length > 0);
        for (Native950ConstructionFort.Plan p : Native950ConstructionFort.plans())
            if (p.kind != Native950ConstructionFort.Kind.ETERNAL) assertNotNull(p.name, Native950ConstructionFort.site(p.site));
        assertEquals(6, Native950ConstructionFort.site("workshop").hotspots.length);
        assertEquals("single-hotspot lodestone", 1, Native950ConstructionFort.site("lodestone").hotspots.length);
        assertEquals("eastern border wall: two hotspots (wiki)", 2, Native950ConstructionFort.site("borderwall").hotspots.length);
    }
}
