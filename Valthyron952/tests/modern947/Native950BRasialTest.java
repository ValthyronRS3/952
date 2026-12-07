package com.rs.game.player.client;

import org.junit.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.Assert.*;

/** BOSSES10 rasial: pure mechanics of Rasial, the First Necromancer (attack table, selection weights, rotation, drops). */
public class Native950BRasialTest {
    private static final Native950BossAttacks A = Native950BossAttacks.load("rasial");

    @Test public void everyWikiNumberIsInTheAttackTable() {
        assertEquals(13, A.names().size());
        int[][] max = {{0, 2300}, {1, 2300}, {2, 2300}, {3, 4600}, {4, 6900}, {5, 2300}, {6, 1840}, {8, 2300}, {9, 4000}, {10, 4500}, {11, 1008}, {12, 857}};
        String[] names = {"Necromancy", "Touch of Death", "Soul Sap", "Death Spark", "Finger of Death", "Volley of Souls", "Spectral Scythe", "Dive",
            "Shadow Step", "Ghost wall", "Necrotic explosion", "Skeleton warrior", "Putrid zombie"};
        for (int[] row : max) assertEquals(names[row[0]], row[1], A.attack(names[row[0]]).maxLifePoints());
        // "max_spec = 11,500": five souls of 2,300
        assertEquals(11500, A.constant("volleyHits") * A.attack("Volley of Souls").maxLifePoints());
        // Rasial "cannot miss"; his conjures can be dodged
        for (String n : Arrays.asList("Necromancy", "Touch of Death", "Soul Sap", "Death Spark", "Finger of Death", "Volley of Souls", "Spectral Scythe", "Shadow Step"))
            assertEquals(n, Native950BossAttack.Accuracy.ALWAYS, A.attack(n).accuracy());
        assertEquals(Native950BossAttack.Accuracy.ROLL, A.attack("Skeleton warrior").accuracy());
        assertEquals(Native950BossAttack.Type.NECROMANCY, A.attack("Necromancy").type());
        assertEquals(0.5, A.attack("Volley of Souls").prayer(), 1e-9);
        // "soft typeless" ghosts: never reduced by prayer
        assertEquals(Native950BossAttack.Type.TYPELESS, A.attack("Ghost wall").type());
        assertEquals(Native950BossAttack.Hardness.SOFT, A.attack("Ghost wall").hardness());
        assertEquals(0.0, A.attack("Ghost wall").prayer(), 1e-9);
        assertEquals(3, A.cooldownTicks("Necromancy"));
        // BOSSAUTH citadel: the phase-4 eruptions "deal up to 4,500 necromancy damage, but can be mitigated with defensive
        // abilities and prayers/curses" (achievement "Connection lost...", rev 36774850): Necromancy, protect halves it.
        assertEquals(Native950BossAttack.Type.NECROMANCY, A.attack("Necrotic explosion").type());
        assertEquals(0.5, A.attack("Necrotic explosion").prayer(), 1e-9);
        assertEquals(Native950BossAttack.Accuracy.ALWAYS, A.attack("Necrotic explosion").accuracy());
    }

    /** BOSSAUTH citadel: struct 47800 allows spawn speeds; wiki "Instance": Standard 72 s, Fast 50 s, Fastest 27 s. */
    @Test public void respawnFollowsTheInstanceSpawnSpeed() {
        assertEquals(Native950BossClock.ticks(72), Native950BRasial.respawnTicks(0));
        assertEquals(Native950BossClock.ticks(50), Native950BRasial.respawnTicks(1));
        assertEquals(Native950BossClock.ticks(27), Native950BRasial.respawnTicks(2));
    }

    @Test public void phaseThresholdsAndTimersFollowTheWiki() {
        assertEquals(700000, Native950BRasialEncounter.threshold(2));
        assertEquals(400000, Native950BRasialEncounter.threshold(3));
        assertEquals(200000, Native950BRasialEncounter.threshold(4));
        assertEquals(6, Native950BRasialEncounter.SPARK);
        // BOSSAUTH citadel: "Protection prayers and deflection curses disabled" (rev 36991144) lists Death Spark and Shadow
        // Step at 2.4 seconds, as does "Death Spark (Rasial)" (rev 36995411); the Strategies' "1 second" / "3 seconds" lose.
        assertEquals(Native950BossClock.ticks(2.4), Native950BRasialEncounter.SPARK_PRAYER);
        assertEquals(4, Native950BRasialEncounter.SPARK_PRAYER);
        assertEquals(Native950BossClock.ticks(2.4), Native950BRasialEncounter.SHADOW_PRAYER);
        assertEquals(Native950BossClock.ticks(26), Native950BRasialEncounter.CONJURE_FIRST);
        assertEquals(Native950BossClock.ticks(78), Native950BRasialEncounter.SHADOW);
        assertEquals(7, Native950BRasialEncounter.GHOSTS);
        assertEquals(5, Native950BRasialEncounter.VOLLEY_SOULS);
    }

    /** Obligation W: the "near" pool (Spectral Scythe 1 : Dive 3, "Rasial will usually dive away rather than use the scythe"). */
    @Test public void nearPoolFrequency() {
        Native950BossRandom r = Native950BossRandom.seeded(950L);
        int dives = 0, n = 40000;
        for (int i = 0; i < n; i++) if ("Dive".equals(A.pick(r, "near"))) dives++;
        assertEquals(0.75, dives / (double) n, 0.01);
    }

    /** One Soul Sap per rotation cycle: five Residual Souls "around the 1 minute mark" at three ticks per attack. */
    @Test public void rotationFillsFiveSoulsAroundOneMinute() {
        List<String> rot = Arrays.asList(Native950BRasialEncounter.ROTATION);
        assertEquals(1, rot.stream().filter("Soul Sap"::equals).count());
        assertEquals(1, rot.stream().filter("Touch of Death"::equals).count());
        int attacks = 0, souls = 0, autos = 0, necrosis = 0, since = 0, tick = 0;
        while (souls < 5) {
            attacks++;
            tick += A.cooldownTicks("Necromancy");
            if (necrosis > 0 && since >= 2) { necrosis = 0; since = 0; continue; }       // Finger of Death
            String name = rot.get(autos++ % rot.size());
            if ("Touch of Death".equals(name)) { necrosis += 2; since = 0; }
            else if ("Soul Sap".equals(name)) souls++;
            else if (necrosis > 0) since++;
        }
        double seconds = tick * 0.6;
        assertTrue("first volley at " + seconds + " s", seconds >= 45 && seconds <= 75);
    }

    @Test public void derivedAttacksKeepTheirTableEffects() {
        Native950BossAttack base = A.attack("Shadow Step");
        Native950BossAttack d = Native950BRasialEncounter.derive(base, l -> { });
        assertEquals(base.onLand().size() + 1, d.onLand().size());
        assertEquals(base.maxLifePoints(), d.maxLifePoints());
        assertEquals(base.telegraphTicks(), d.telegraphTicks());
        assertEquals(base.accuracy(), d.accuracy());
    }

    /** One common roll, a 1/320 weapon roll and a 1/128 armour roll (wiki "Unique items"), plus Rasial's crown. */
    @Test public void dropTableShape() throws Exception {
        Native950DropTables.Data data;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                Native950BRasialTest.class.getResourceAsStream("/native950/bosses/rasial/drops.tsv"), StandardCharsets.UTF_8))) {
            data = Native950DropTables.parse(r, false);
        }
        Native950DropTables.Table t = data.byNpc.get(30165);
        assertNotNull(t);
        assertEquals(1.0, t.mainTotal(), 1e-9);
        assertEquals(1 / 320.0, t.tertiary.get("weapons").stream().mapToDouble(x -> x.chance).sum(), 1e-12);
        assertEquals(1 / 128.0, t.tertiary.get("armour").stream().mapToDouble(x -> x.chance).sum(), 1e-12);
        assertEquals(1 / 500.0, t.tertiary.get("crown").get(0).chance, 1e-12);
        assertEquals(63526, t.tertiary.get("crown").get(0).itemId);
    }

    @Test public void rasialFilesUseOnlyTheBossClockAndBossRandom() throws Exception {
        Path dir = Paths.get("game", "com", "rs", "game", "player", "client");
        String[] banned = {"ThreadLocalRandom", "Math.random", "new Random(", "Utils.random", "Thread.sleep", "WorldTasksManager", "CoresManager",
            "spawnTemporaryObject", "new Thread(", "System.currentTimeMillis", "setNextAnimation", "setNextGraphics", "applyHit"};
        List<Path> files;
        try (Stream<Path> s = Files.list(dir)) { files = s.filter(p -> p.getFileName().toString().startsWith("Native950BRasial")).collect(Collectors.toList()); }
        assertTrue(files.size() >= 3);
        for (Path f : files) {
            if (f.getFileName().toString().endsWith("Acceptance.java")) continue;
            String text = new String(Files.readAllBytes(f), StandardCharsets.ISO_8859_1);
            for (String token : banned) assertFalse(f + " uses " + token, text.contains(token));
        }
    }

    /** v-rasial: the volley projectile's flight (the facade's launch + distance * 30 / (speed / 10)) ends on the telegraph tick. */
    @Test public void volleyFlightEndsOnTheDamageTick() {
        int ticks = A.telegraphTicks("Volley of Souls");
        assertEquals(2, ticks);
        for (int d = 0; d <= 40; d++) {
            int speed = Native950BRasialEncounter.volleySpeed(d, ticks);
            assertTrue(speed >= 10 && speed % 10 == 0);
            int end = Native950BRasialEncounter.VOLLEY_LAUNCH_CYCLES + d * 30 / Math.max(1, speed / 10);
            int flight = (end + 29) / 30;
            assertTrue("distance " + d + " flight " + flight, flight <= ticks);
            if (d >= 1) assertEquals("distance " + d, ticks, flight);
        }
    }

    /** v-rasial: every emitted id has an evidenced, graded presentation row; the gated legacy body set has none. */
    @Test public void everyWiredVisualHasAnEvidencedPresentationRow() throws Exception {
        java.util.Map<String, String[]> rows = new java.util.HashMap<String, String[]>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                Native950BRasialTest.class.getResourceAsStream("/native950/bosses/rasial/presentation.tsv"), StandardCharsets.UTF_8))) {
            r.readLine();
            for (String line; (line = r.readLine()) != null; ) {
                if (line.trim().isEmpty()) continue;
                String[] c = line.split("	", -1);
                assertEquals(line, 6, c.length);
                rows.put(c[0] + ":" + c[1], c);
            }
        }
        int[] spots = {Native950BRasialEncounter.GFX_AUTO, Native950BRasialEncounter.GFX_AUTO_HIT, Native950BRasialEncounter.GFX_SPARK,
            Native950BRasialEncounter.GFX_SPARK_HIT, Native950BRasialEncounter.GFX_TOUCH, Native950BRasialEncounter.GFX_TOUCH_HIT,
            Native950BRasialEncounter.GFX_SAP, Native950BRasialEncounter.GFX_SAP_HIT, Native950BRasialEncounter.GFX_FINGER,
            Native950BRasialEncounter.GFX_FINGER_HIT, Native950BRasialEncounter.GFX_VOLLEY_HIT, Native950BRasialEncounter.GFX_SCYTHE,
            Native950BRasialEncounter.GFX_CONJURE, Native950BRasialEncounter.GFX_SKELETON_SPAWN, Native950BRasialEncounter.GFX_SKELETON_DEATH,
            Native950BRasialEncounter.GFX_ZOMBIE_SPAWN, Native950BRasialEncounter.GFX_GHOST_FADE};
        int[] seqs = {Native950BRasialEncounter.SEQ_SKELETON_SPAWN, Native950BRasialEncounter.SEQ_SKELETON_ATTACK, Native950BRasialEncounter.SEQ_ZOMBIE_SPAWN,
            Native950BRasialEncounter.SEQ_ZOMBIE_ATTACK, Native950BRasialEncounter.SEQ_GHOST_SPAWN};
        List<String> wanted = new java.util.ArrayList<String>();
        for (int id : spots) wanted.add("SPOT:" + id);
        for (int id : seqs) wanted.add("SEQ:" + id);
        wanted.add("PROJ:" + Native950BRasialEncounter.PROJ_VOLLEY);
        // the adds' death sequences are profiles.tsv deathAnim values
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                Native950BRasialTest.class.getResourceAsStream("/native950/bosses/rasial/profiles.tsv"), StandardCharsets.UTF_8))) {
            List<String> header = Arrays.asList(r.readLine().split("	", -1));
            int id = header.indexOf("npcId"), death = header.indexOf("deathAnim"), ticks = header.indexOf("deathTicks");
            java.util.Map<String, int[]> expect = new java.util.HashMap<String, int[]>();
            expect.put("30165", new int[]{-1, 5}); expect.put("30166", new int[]{35206, 6}); expect.put("30167", new int[]{35251, 5});
            expect.put("30168", new int[]{24727, 2}); expect.put("30169", new int[]{-1, 3});
            for (String line; (line = r.readLine()) != null; ) {
                if (line.trim().isEmpty()) continue;
                String[] c = line.split("	", -1);
                int[] e = expect.get(c[id]);
                assertNotNull(c[id], e);
                assertEquals(c[id] + " deathAnim", e[0], Integer.parseInt(c[death]));
                assertEquals(c[id] + " deathTicks (sequence length / 30 cycles)", e[1], Integer.parseInt(c[ticks]));
                if (e[0] >= 0) wanted.add("SEQ:" + e[0]);
            }
        }
        for (String k : wanted) {
            String[] c = rows.get(k);
            assertNotNull("presentation row " + k, c);
            assertTrue(k, c[2].matches("[0-9a-f]{64}") && "a".equals(c[3]) && !"-".equals(c[4]));
            assertTrue(k + " is graded", c[5].startsWith("CACHE-PROVEN") || c[5].startsWith("INFERRED"));
        }
        for (int seq = 35632; seq <= 35644; seq++) assertFalse("gated legacy sequence " + seq + " is not allow-listed", rows.containsKey("SEQ:" + seq));
    }
}
