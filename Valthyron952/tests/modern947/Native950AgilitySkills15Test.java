package com.rs.game.player.client;

import static org.junit.Assert.*;

import java.util.*;
import org.junit.Test;

/**
 * SKILLS15 agility: pure table/formula checks against the current RS3 wiki (no cache needed).
 */
public class Native950AgilitySkills15Test {

    /** Module:Skilling success chart: floor(low*(99-L)/98)+floor(high*(L-1)/98) over 255, clamped 0..1. */
    @Test public void publishedChartsMatchTheModuleFormula() {
        // Log balance (Barbarian Outpost Agility Course) 180/260 at 35: (117 + 90) / 255.
        assertEquals((117 + 90) / 255.0, Native950AgilitySkills15.chart(35, 180, 260), 1e-12);
        // Gate (Wilderness Agility Course) 60/250 at 52: (28 + 130) / 255.
        assertEquals((28 + 130) / 255.0, Native950AgilitySkills15.chart(52, 60, 250), 1e-12);
        // Signpost (Gnome Stronghold Agility Course) -1780/496: clamped to [0, 1]; (floor(-1780*14/98) + floor(496*84/98)) / 255 =
        // (-255 + 425) / 255 = 0.667 at 85, below 0 -> 0 at the entry level, certain by 89 ("after level 89 Agility, no obstacles will be failed").
        assertEquals((Math.floor(-1780 * 14 / 98.0) + Math.floor(496 * 84 / 98.0)) / 255.0, Native950AgilitySkills15.chart(85, -1780, 496), 1e-12);
        assertEquals(0, Native950AgilitySkills15.chart(50, -1780, 496), 1e-12);
        assertEquals(1, Native950AgilitySkills15.chart(89, -1780, 496), 1e-12);
        // Burthorpe log beam 153/1263 (Log beam (Burthorpe Agility Course) #Success chance): 0.6 at level 1, 253/255 at 10 and
        // certain from 11 - "these failures only happen during the first few Agility levels" (Burthorpe Agility Course).
        assertEquals(153 / 255.0, Native950AgilitySkills15.chart(1, 153, 1263), 1e-12);
        assertEquals(253 / 255.0, Native950AgilitySkills15.chart(10, 153, 1263), 1e-12);
        assertEquals(1, Native950AgilitySkills15.chart(11, 153, 1263), 1e-12);
    }

    @Test public void everyChartRowIsKeyedAndEveryEvidenceColumnIsPresent() {
        int charts = 0, msgs = 0, lands = 0, pets = 0;
        for (String[] r : Native950AgilityAssets.rows("agility-skills15-950.tsv")) {
            assertTrue("evidence column on " + Arrays.toString(r), r[r.length - 1].length() > 10);
            if (r[0].equals("CHART")) { charts++; assertTrue(Native950AgilitySkills15.hasChart(Integer.parseInt(r[1]), Integer.parseInt(r[2]))); }
            if (r[0].equals("MSG")) msgs++;
            if (r[0].equals("LAND")) lands++;
            if (r[0].equals("PET")) { pets++; assertTrue(Integer.parseInt(r[2]) > 0); }
        }
        assertTrue(charts >= 30 && msgs >= 15 && lands == 4 && pets >= 14);
    }

    /** The shortcut rows added this pass carry the wiki level/XP (Agility #Normal shortcuts and the obstacle infoboxes). */
    @Test public void newShortcutRowsCarryTheirWikiValues() {
        Map<Integer, double[]> expected = new HashMap<>();
        expected.put(2298, new double[] {5, 25});      // Climbing rocks (Yanille)
        expected.put(127852, new double[] {51, 10});   // Crevice (Edgeville Dungeon)
        expected.put(2303, new double[] {40, 22.5});   // Balancing ledge (Yanille Agility dungeon)
        expected.put(35969, new double[] {40, 22.5});
        expected.put(2321, new double[] {57, 20});     // Monkey bars (Yanille Agility dungeon)
        expected.put(2231, new double[] {15, 1});      // Rocks (Cairn Isle)
        expected.put(35391, new double[] {15, 1});     // Rocks (Death Plateau) regular (2)
        Set<Integer> seen = new HashSet<>();
        for (String[] r : Native950AgilityAssets.rows("agility-shortcuts-skills15-950.tsv")) {
            int id = Integer.parseInt(r[2]);
            double[] w = expected.get(id);
            assertNotNull("unexpected row " + id, w);
            assertEquals((int) w[0], Integer.parseInt(r[9]));
            assertEquals(w[1], Double.parseDouble(r[11]), 1e-9);
            assertEquals("-1", r[1]);
            seen.add(id);
        }
        assertEquals(expected.keySet(), seen);
    }

    /** Werewolf Skullball: "1,200 ... under 3 minutes ... 1,000 ... at 3 minutes or above" (300 ticks). */
    @Test public void skullballTiming() {
        assertEquals(1200, Native950AgilitySkullball.experience(100, 399), 0);
        assertEquals(1000, Native950AgilitySkullball.experience(100, 400), 0);
        assertEquals(800, Native950AgilitySkullball.EXPIRE_TICKS);
        assertEquals(1, Native950AgilitySkullball.TAP); assertEquals(4, Native950AgilitySkullball.KICK); assertEquals(9, Native950AgilitySkullball.SHOOT);
    }

    /** Burthorpe transcript lines for the first three laps only. */
    @Test public void forcedPresentationRows() {
        int forced = 0;
        for (Native950AgilityCourses.Obstacle row : Native950AgilityCourses.OBSTACLES) {
            if (!Native950AgilitySkills15.forced(row)) continue;
            forced++;
            assertTrue("arrival after the start delay for " + row.id, Native950AgilitySkills15.forceArrival(row) > Native950AgilitySkills15.forceDelay(row));
        }
        assertTrue("rope swings, jumps, walls, monkey bars, rock climbs and Hefin obstacles are exact moves: " + forced, forced > 60);
    }
}
