package com.rs.game.player.client;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * BOSSAUTH gwd1: pure checks of the cited data and formulas behind General Graardor, Commander Zilyana, K'ril Tsutsaroth
 * and the boss instance timer - the attacks.tsv citations and wiki numbers, the selection weights (seeded frequency,
 * obligation W), the front/under geometry, the timer's varp 9925 arithmetic and the Bandos Battalion area.
 */
public class Native950BGwdGeneralAuthenticityTest {
    private static final String[] KEYS = {"general-graardor", "commander-zilyana", "kril-tsutsaroth"};

    @Test public void everyRowIsCitedAndApproximationsAreFlagged() throws Exception {
        for (String key : KEYS) {
            List<Map<String, String>> rows = Native950BossDataTable.load(key, "attacks.tsv");
            assertFalse(key, rows.isEmpty());
            for (Map<String, String> r : rows) {
                String name = r.get("attack");
                assertTrue(key + " " + name + " revid", Long.parseLong(r.get("revid")) > 36000000L);
                assertFalse(key + " " + name + " quote", r.get("quote").equals("-") || r.get("quote").length() < 12);
                assertTrue(key + " " + name + " page", Arrays.asList("General Graardor", "General Graardor/Strategies", "Commander Zilyana", "Commander Zilyana/Strategies",
                        "K'ril Tsutsaroth", "K'ril Tsutsaroth/Strategies", "Instance", "God Wars Dungeon", "Bind", "Earth spikes", "The World Wakes",
                        "These Boots Are Made For Kicking...K'ril").contains(r.get("page")));
                assertTrue(key + " " + name + " approx", r.get("approx").equals("-") || r.get("approx").matches("APX-gwd1-[a-z0-9-]+"));
            }
            Native950BossAttacks.parse(rows);                                   // the loader's own validation
        }
    }

    @Test public void wikiNumbers() {
        Native950BossAttacks g = Native950BossAttacks.load("general-graardor"), z = Native950BossAttacks.load("commander-zilyana"), k = Native950BossAttacks.load("kril-tsutsaroth");
        // General Graardor (rev 37171419 / Strategies 37170751)
        assertEquals(3000, g.attack("Melee arm thrust").maxLifePoints());
        assertEquals(1676, g.attack("Ranged shockwave").maxLifePoints());
        assertEquals(Native950BossAttack.Type.RANGED, g.attack("Ranged shockwave").type());
        assertEquals(250, g.attack("Standing-under bind").minLifePoints()); assertEquals(250, g.attack("Standing-under bind").maxLifePoints());
        assertEquals(3, g.constant("standUnderBindTicks"));
        assertEquals(5, g.constant("madHits")); assertEquals(2, g.constant("madInterval")); assertEquals(2, g.constant("madReach"));
        assertEquals(110, g.constant("madDamageTakenPercent")); assertEquals(125, g.constant("protectTakenPermille")); assertEquals(50, g.constant("protectReflectPercent"));
        assertEquals(2, g.constant("protectDelay")); assertEquals(125, g.constant("smashDamageTakenPercent"));
        assertEquals(Native950BossAttack.Accuracy.ALWAYS, g.attack("Graardor smash!").accuracy());
        assertEquals(600, g.attack("Falling rock").minLifePoints()); assertEquals(1000, g.attack("Falling rock").maxLifePoints());
        assertEquals(Native950BossAttack.Hardness.HARD, g.attack("Falling rock").hardness());
        assertEquals(4, g.constant("rocksPerWave")); assertEquals(7, g.constant("rockWaves"));
        assertEquals(9, g.constant("rockAreaWidth")); assertEquals(11, g.constant("rockAreaHeight")); assertEquals(1, g.constant("rockRadius"));
        // Commander Zilyana (rev 37171420 / Strategies 37137174)
        assertEquals(1800, z.attack("Sword slash").maxLifePoints()); assertEquals(2200, z.attack("Lightning").maxLifePoints());
        assertEquals(1900, z.attack("Sword slash (hard mode)").maxLifePoints()); assertEquals(1990, z.attack("Lightning (hard mode)").maxLifePoints());
        assertEquals(2, z.cooldownTicks("Sword slash")); assertEquals(3, z.cooldownTicks("Sword slash (hard mode)"));
        assertEquals(200, z.attack("Lightning storm").minLifePoints()); assertEquals(1700, z.attack("Lightning storm").maxLifePoints());
        assertEquals(Native950BossAttack.Hardness.HARD, z.attack("Lightning storm").hardness()); assertEquals(2, z.cooldownTicks("Lightning storm"));
        assertEquals(2, z.constant("stormFirstAutos")); assertEquals(8, z.constant("stormNextAutosMin")); assertEquals(10, z.constant("stormNextAutosMax"));
        assertEquals(17, z.constant("transitionTicks")); assertEquals(17, z.constant("ultimateDeathTicks")); assertEquals(25000, z.constant("ultimateDeathRestoreLp"));
        // K'ril Tsutsaroth (rev 37171422 / Strategies 37144702; Bind 36991033; Earth spikes 36505331)
        assertEquals(1500, k.attack("Twin scimitar slice").maxLifePoints()); assertEquals(1500, k.attack("Orange flame shockwave").maxLifePoints());
        assertEquals(6600, k.attack("Prayer destruction").maxLifePoints()); assertEquals(Native950BossAttack.Hardness.SOFT, k.attack("Prayer destruction").hardness());
        assertEquals(34, k.constant("prayerDestructionAfterTicks")); assertEquals(50, k.constant("prayerDrainPercent")); assertEquals(1, k.constant("prayerSplitRadius"));
        assertEquals(6, k.constant("standUnderBindTicks"));
        assertEquals(900, k.attack("Earth spike").minLifePoints()); assertEquals(1200, k.attack("Earth spike").maxLifePoints()); assertEquals(2, k.cooldownTicks("Earth spike"));
        assertEquals(17, k.constant("spikeLifetimeTicks")); assertEquals(100, k.constant("spikeSelfMinLp")); assertEquals(500, k.constant("spikeSelfMaxLp"));
        assertEquals(2500, k.attack("Enrage cleave").maxLifePoints()); assertEquals(Native950BossAttack.Accuracy.ALWAYS, k.attack("Enrage cleave").accuracy());
        assertEquals(8, k.constant("enrageTicks")); assertEquals(4, k.cooldownTicks("Twin scimitar slice (hard mode)"));
        // wiki Instance: Standard 72 s, Fast 50 s, Fastest 27 s
        for (Native950BossAttacks a : Arrays.asList(g, z, k)) {
            assertEquals(120, a.constant("respawnStandard")); assertEquals(83, a.constant("respawnFast")); assertEquals(45, a.constant("respawnFastest"));
        }
    }

    @Test public void selectionWeightsSeededFrequency() {
        Native950BossRandom r = Native950BossRandom.seeded(950L);
        assertFrequency(Native950BossAttacks.load("general-graardor"), r, "inReach", map("Melee arm thrust", 2.0 / 3, "Ranged shockwave", 1.0 / 3));
        assertFrequency(Native950BossAttacks.load("general-graardor"), r, "outOfReach", map("Ranged shockwave", 1.0));
        assertFrequency(Native950BossAttacks.load("commander-zilyana"), r, "inReach", map("Sword slash", 0.5, "Lightning", 0.5));
        assertFrequency(Native950BossAttacks.load("kril-tsutsaroth"), r, "early", map("Twin scimitar slice", 0.5, "Orange flame shockwave", 0.5));
        assertFrequency(Native950BossAttacks.load("kril-tsutsaroth"), r, "praying", map("Twin scimitar slice", 1.0 / 3, "Orange flame shockwave", 1.0 / 3, "Prayer destruction", 1.0 / 3));
        assertFrequency(Native950BossAttacks.load("kril-tsutsaroth"), r, "notPraying", map("Twin scimitar slice", 0.4, "Orange flame shockwave", 0.4, "Prayer destruction", 0.2));
    }
    private static Map<String, Double> map(Object... kv) { Map<String, Double> m = new HashMap<String, Double>(); for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], ((Number) kv[i + 1]).doubleValue()); return m; }
    private static void assertFrequency(Native950BossAttacks a, Native950BossRandom r, String pool, Map<String, Double> expected) {
        int n = 30000; Map<String, Integer> seen = new HashMap<String, Integer>();
        for (int i = 0; i < n; i++) { String name = a.pick(r, pool); seen.put(name, seen.containsKey(name) ? seen.get(name) + 1 : 1); }
        assertEquals(pool + " members " + seen, expected.keySet(), seen.keySet());
        for (Map.Entry<String, Double> e : expected.entrySet()) assertEquals(pool + " " + e.getKey(), e.getValue(), seen.get(e.getKey()) / (double) n, 0.012);
    }

    @Test public void frontAndUnderGeometry() {
        // size 3 (Graardor) at 100,100: the 3x3 in front toward the west is x 97..99, y 100..102
        int dx = Native950BGwdGeneralEncounter.axis(100, 3, 99), dy = Native950BGwdGeneralEncounter.axis(100, 3, 101);
        assertEquals(-1, dx); assertEquals(0, dy);
        for (int x = 95; x <= 105; x++) for (int y = 95; y <= 105; y++)
            assertEquals(x + "," + y, x >= 97 && x <= 99 && y >= 100 && y <= 102, Native950BGwdGeneralEncounter.inFront(100, 100, 3, dx, dy, 3, x, y));
        // a player 2 off the front band (98,103) is not in front even though Chebyshev 2 from the footprint
        assertFalse(Native950BGwdGeneralEncounter.inFront(100, 100, 3, -1, 0, 3, 98, 103));
        // diagonal (south-west corner) -> the 3x3 corner block
        assertTrue(Native950BGwdGeneralEncounter.inFront(100, 100, 3, -1, -1, 3, 97, 97));
        assertFalse(Native950BGwdGeneralEncounter.inFront(100, 100, 3, -1, -1, 3, 99, 100));
        // Mad: 2 tiles in front toward the main target (north)
        assertTrue(Native950BGwdGeneralEncounter.inFront(100, 100, 3, 0, 1, 2, 101, 104));
        assertFalse(Native950BGwdGeneralEncounter.inFront(100, 100, 3, 0, 1, 2, 101, 105));
        // a side-adjacent player off the centre line still faces the boss's side, not a diagonal
        assertEquals(0, Native950BGwdGeneralEncounter.axis(100, 3, 100));
        assertEquals(1, Native950BGwdGeneralEncounter.axis(100, 5, 105));
        assertEquals(0, Native950BGwdGeneralEncounter.axis(100, 5, 104));
    }

    @Test public void timerVarpArithmetic() {
        long now = 1790000000000L + 12345L;                                  // a 2026 instant
        int varp = (int) ((now + 3600L * 1000L) / 60000L);                    // a fresh one-hour instance
        assertEquals(59, Native950BossInstanceUi.shownMinutes(varp, now));     // "the timer will show 59 minutes and X seconds"
        assertEquals(-1, Native950BossInstanceUi.shownMinutes((int) (now / 60000L), now));   // expired: CS2 15915 prints "00:00"
        assertEquals(29, Native950BossInstanceUi.shownMinutes((int) ((now + 30L * 60000L) / 60000L), now));
    }

    /** Reward data the branch changed: Graardor's hard-mode effigy and K'ril's own charm log. */
    @Test public void rewardRowsFollowTheWiki() throws Exception {
        // wiki Bucket dropsline (4 Oct 2026): "General Graardor#Hard mode" Starved ancient effigy 1/462 (DropsLineEffigy, level 624),
        // "General Graardor#Normal mode" 1/128.
        Map<String, String> effigy = new HashMap<String, String>();
        try (InputStream raw = Native950BGwdGeneralAuthenticityTest.class.getResourceAsStream("/native950/bosses/general-graardor/drops.tsv");
             BufferedReader in = new BufferedReader(new InputStreamReader(raw, StandardCharsets.ISO_8859_1))) {
            for (String line; (line = in.readLine()) != null; ) {
                String[] f = line.split("\t");
                if (f.length >= 12 && f[0].equals("R") && f[9].equals("Starved ancient effigy")) effigy.put(f[1], f[8]);
            }
        }
        assertEquals("1/462", effigy.get("hard:main"));
        assertEquals("1/128", effigy.get("main"));
        // wiki K'ril Tsutsaroth rev 37171422 {{CharmDataTable}}: 249,103 logged kills - gold 25,440, green 12,787, crimson 24,697,
        // blue 40,230 (the table stores rates per million, rounded to the nearest).
        java.util.Properties charms = new java.util.Properties();
        try (InputStream in = Native950BGwdGeneralAuthenticityTest.class.getResourceAsStream("/native950/bosses/kril-tsutsaroth/charms.properties")) { charms.load(in); }
        long kills = 249103L;
        assertEquals(Math.round(25440L * 1e6 / kills), Long.parseLong(charms.getProperty("gold")));
        assertEquals(Math.round(12787L * 1e6 / kills), Long.parseLong(charms.getProperty("green")));
        assertEquals(Math.round(24697L * 1e6 / kills), Long.parseLong(charms.getProperty("crimson")));
        assertEquals(Math.round(40230L * 1e6 / kills), Long.parseLong(charms.getProperty("blue")));
    }

    @Test public void bandosBattalionArea() {
        assertTrue(Native950BGwdGeneralMusic.stronghold(2850, 5334, 0));      // camp side of the gong door
        assertFalse(Native950BGwdGeneralMusic.stronghold(2851, 5334, 0));     // main-hall side
        assertTrue(Native950BGwdGeneralMusic.stronghold(2856, 5357, 0));      // camp side of the lobby door
        assertTrue(Native950BGwdGeneralMusic.stronghold(2860, 5357, 0));      // lobby
        assertTrue(Native950BGwdGeneralMusic.stronghold(2872, 5358, 0));      // Graardor's home tile
        assertFalse(Native950BGwdGeneralMusic.stronghold(2870, 5320, 0));     // main hall
        assertFalse(Native950BGwdGeneralMusic.stronghold(2872, 5358, 1));
        assertFalse(Native950BGwdGeneralMusic.stronghold(2832, 5302, 0));     // Kree'arra's chamber (Armadyl Alliance)
    }
}
