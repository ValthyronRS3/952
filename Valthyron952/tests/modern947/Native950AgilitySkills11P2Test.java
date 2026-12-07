package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.After;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

/**
 * SKILLS11P2 agility tables against the current RS3 wiki: "Shortcuts" (List of current shortcuts) + each obstacle's Agility info
 * for the pass-2 rows, "Dorgesh-Kaan Agility Course" (380 per Agility-route direction; pylons 18 out / 36 back; Turgall 4,740 /
 * 1,142 / 2,370 + 571), "Serenity posts" (9.9-19.3 per 2 ticks, a tenth off-pose), "Toy mouse"/"Clockwork suit" (3 / 12.5 XP,
 * charts 60/250 and 180/250), "Collector's insignia" (+10% / +5% lap XP) and the three re-decided pass-1 conflicts.
 */
public final class Native950AgilitySkills11P2Test {
    private final EmbeddedChannel channel = new EmbeddedChannel();
    private final Player player = Player.createNative950("agilityp2test", new WorldTile(2755, 2742, 0), channel);
    @After public void cleanup() { channel.finishAndReleaseAll(); }

    private static List<Native950AgilityCourses.Obstacle> p2Rows() {
        Set<String> keys = new HashSet<>();
        for (String[] r : Native950AgilityAssets.rows("agility-shortcuts-skills11p2-950.tsv")) keys.add(r[2] + "@" + r[3] + "," + r[4] + "," + r[5]);
        List<Native950AgilityCourses.Obstacle> out = new ArrayList<>();
        for (Native950AgilityCourses.Obstacle r : Native950AgilityCourses.OBSTACLES)
            if (r.course == Native950AgilityCourses.SHORTCUT && keys.contains(r.id + "@" + r.x + "," + r.y + "," + r.plane)) out.add(r);
        return out;
    }

    /** {object id, level, XP} from the Shortcuts table (Wall (Falador) jump 4 and the Trollheim cliffside 8 from their infoboxes). */
    private static final double[][] WIKI = {
        {213,11,0},{214,11,0},{17051,4,0},{17052,4,0},{17042,32,0},{78599,1,3},{78597,1,3},{112526,1,0},{37703,28,0},
        {73657,54,0},{20419,55,0},{20420,79,0},{35390,60,0},{26323,60,0},{26324,60,0},{26327,60,0},{26328,60,0},
        {34889,64,8},{34878,64,0},{615,64,0},{102085,65,0},{106643,94,0},{106644,94,0},
    };

    @Test public void pass2ShortcutRowsCarryTheWikiLevelAndExperience() {
        Map<Integer, double[]> wiki = new HashMap<>(); for (double[] w : WIKI) wiki.put((int) w[0], w);
        int n = 0;
        for (Native950AgilityCourses.Obstacle row : p2Rows()) {
            assertEquals(-1, row.stage); assertEquals(Native950AgilityFailure.NONE, row.fail);
            n++;
            if (row.id == 12127) { assertEquals("jutting wall west 46 / east 66", row.x == 2400 ? 46 : 66, row.level); assertEquals(10, row.xp, 1e-9); continue; }
            if (row.id == 84715) {
                int level = row.x < 1080 ? 60 : row.x < 1110 ? 70 : row.x < 1140 ? 80 : 90;
                assertEquals("monastery level " + row.x, level, row.level);
                assertEquals("monastery xp " + row.x, level == 60 ? 10 : level == 70 ? 15 : level == 80 ? 20 : 25, row.xp, 1e-9);
                continue;
            }
            double[] w = wiki.get(row.id);
            assertNotNull("unexpected pass-2 row " + row.id, w);
            assertEquals("level " + row.id, (int) w[1], row.level);
            assertEquals("xp " + row.id, w[2], row.xp, 1e-9);
        }
        assertEquals(57, n);
    }

    @Test public void theGodWarsBoulderIsAnOptionTwoRow() {
        for (Native950AgilityCourses.Obstacle row : p2Rows()) if (row.id == 35390) assertEquals("Squeeze past", row.option);
    }

    @Test public void passOneConflictsFollowTheNewerInfoboxes() {
        Map<Integer, Double> want = new HashMap<>(); want.put(127964, 7.5); want.put(127966, 7.5); want.put(10536, 1.3); want.put(251, 0.0);
        int seen = 0;
        for (Native950AgilityCourses.Obstacle r : Native950AgilityCourses.OBSTACLES)
            if (r.course == Native950AgilityCourses.SHORTCUT && want.containsKey(r.id)) { assertEquals("xp " + r.id, want.get(r.id), r.xp, 1e-9); seen++; }
        assertTrue(seen >= 5);
    }

    @Test public void dorgeshKaanRoutesMatchTheWiki() {
        double out = 0, back = 0, gOut = 0, gBack = 0;
        for (Native950AgilityCourses.Obstacle r : Native950AgilityCourses.OBSTACLES) {
            if (r.course != Native950AgilityCourses.DORGESH_KAAN) continue;
            if (r.stage != 90) assertEquals("level " + r.stage, 80, r.level);
            if (r.stage < 10) out += r.xp; else if (r.stage < 20) back += r.xp; else if (r.stage < 30) gOut += r.xp; else if (r.stage < 90) gBack += r.xp;
            else assertEquals(0, r.xp, 1e-9);
        }
        assertEquals(380, out, 1e-9); assertEquals(380, back, 1e-9); assertEquals(54, gOut, 1e-9); assertEquals(108, gBack, 1e-9);
        assertEquals(5500, out + back + Native950AgilityDorgeshKaan.AGILITY_BOTH, 1e-9);
        assertEquals(1250, 54 + 54 + Native950AgilityDorgeshKaan.RANGED_BOTH, 1e-9);
        assertEquals(2370, Native950AgilityDorgeshKaan.MIXED_AGILITY, 1e-9); assertEquals(571, Native950AgilityDorgeshKaan.MIXED_RANGED, 1e-9);
        assertEquals(80, Native950AgilityCourses.course(Native950AgilityCourses.DORGESH_KAAN).required);
    }

    @Test public void serenityPostExperience() {
        assertEquals(9.9, Native950AgilitySerenity.xp(75, true), 1e-9);
        assertEquals(19.3, Native950AgilitySerenity.xp(99, true), 1e-9);
        assertEquals(0.99, Native950AgilitySerenity.xp(75, false), 1e-9);
        assertEquals(1.93, Native950AgilitySerenity.xp(99, false), 1e-9);
        assertEquals(2, Native950AgilitySerenity.INTERVAL_TICKS);
    }

    @Test public void clockworkToys() {
        assertEquals(3, Native950AgilityToys.MOUSE_XP, 1e-9); assertEquals(12.5, Native950AgilityToys.SUIT_XP, 1e-9);
        assertEquals(30, Native950AgilityToys.SUIT_LEVEL);
        assertEquals(Native950AgilityFailure.chartSuccess(50, 60, 250), Native950AgilityToys.success(false, 50), 1e-12);
        assertEquals(Native950AgilityFailure.chartSuccess(50, 180, 250), Native950AgilityToys.success(true, 50), 1e-12);
        assertTrue(Native950AgilityToys.handlesItem(7767, "Wind") && Native950AgilityToys.handlesItem(10596, "Release") && Native950AgilityToys.handlesItem(30915, "Charge boots"));
    }

    @Test public void collectorsInsigniaLapBonus() {
        assertEquals(65, Native950AgilitySkills11P2.lapBonus(player, 65), 1e-9); // not worn
        assertEquals(1000, Native950AgilitySkills11P2.pyramidTopCoins(player));
    }

    @Test public void lapCounterSlotsStayWithinTheSaveBlock() {
        assertTrue(Native950AgilityDorgeshKaan.SLOT_DELICATE < Native950AgilityProgress.SLOTS);
        assertTrue(Native950AgilityToys.SILVERHAWK_SLOT < Native950AgilityProgress.SLOTS);
        assertTrue(Native950AgilitySkills11P2.INSIGNIA_SLOT < Native950AgilityProgress.SLOTS);
        assertEquals(17, Native950AgilityDorgeshKaan.COURSE);
    }
}
