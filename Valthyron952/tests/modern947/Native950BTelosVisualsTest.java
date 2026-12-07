package com.rs.game.player.client;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

/** BOSSAV av-telos: the Telos role table, its allow-list rows, the profile columns, the HUD/buff rows and the landing geometry. */
public final class Native950BTelosVisualsTest {
    private static Set<String> rows() {
        Set<String> rows = new HashSet<>();
        for (Map<String, String> m : Native950BossDataTable.load(Native950BTelos.KEY, "presentation.tsv")) rows.add(m.get("kind") + ":" + m.get("id"));
        return rows;
    }

    @Test public void everyWiredRoleIsAllowListedWithItsKind() {
        Set<String> rows = rows();
        int wired = 0, unbound = 0;
        for (Native950BTelosVisuals.Role r : Native950BTelosVisuals.roles().values()) {
            if (!r.wired()) { unbound++; assertEquals(r.name, Native950BTelosVisuals.UNBOUND, r.grade); assertEquals("-", r.preview); continue; }
            wired++;
            assertTrue(r.name + " " + r.kind + " " + r.id + " needs a presentation.tsv row", rows.contains(r.kind + ":" + r.id));
            assertTrue(r.name + " has a live-check command", r.preview.startsWith(";;nxt boss telosfx "));
        }
        assertTrue("the fight wires its attacks and phases (" + wired + ")", wired >= 60);
        assertEquals("only the platform collapse is unbound", 1, unbound);
    }

    @Test public void telosSequencesAreInHisAllocationBlock() {
        for (Native950BTelosVisuals.Role r : Native950BTelosVisuals.roles().values())
            if ((r.name.startsWith("boss.") || r.name.startsWith("golem.")) && "SEQ".equals(r.kind))
                assertTrue(r.name + " " + r.id, r.id >= 28925 && r.id <= 29012);
        assertEquals(28935, Native950BTelosVisuals.id("boss.stun"));
        assertEquals(28942, Native950BTelosVisuals.id("boss.smp"));
        assertEquals(28932, Native950BTelosVisuals.id("boss.grip.release"));
    }

    @Test public void profileColumnsFollowTheRoles() {
        Map<Integer, Map<String, String>> byId = new HashMap<>();
        for (Map<String, String> m : Native950BossDataTable.load(Native950BTelos.KEY, "profiles.tsv")) byId.put(Integer.parseInt(m.get("npcId")), m);
        assertEquals(Native950BTelosVisuals.id("boss.melee"), Integer.parseInt(byId.get(22891).get("attackAnim")));
        assertEquals(Native950BTelosVisuals.id("boss.fall"), Integer.parseInt(byId.get(22891).get("deathAnim")));
        assertEquals(Native950BTelosVisuals.id("boss.p5.magic"), Integer.parseInt(byId.get(22908).get("attackAnim")));
        assertEquals(Native950BTelosVisuals.id("boss.death.p5"), Integer.parseInt(byId.get(22908).get("deathAnim")));
        for (int golem : new int[]{22905, 22906, 22907, 22918}) {
            assertEquals(Native950BTelosVisuals.id("golem.attack"), Integer.parseInt(byId.get(golem).get("attackAnim")));
            assertEquals(Native950BTelosVisuals.id("golem.death"), Integer.parseInt(byId.get(golem).get("deathAnim")));
        }
        for (Map<String, String> m : byId.values()) assertEquals("RS3 removed Telos's defend animations (no block animation on any form)", "-1", m.get("blockAnim"));
    }

    @Test public void hudAndBuffRowsExist() {
        Set<String> rows = rows();
        for (int s : new int[]{Native950BTelosVisuals.HUD_MAIN, Native950BTelosVisuals.HUD_FINAL}) assertTrue("HUD " + s, rows.contains("HUD:" + s));
        assertTrue(rows.contains("IFACE:" + Native950BTelosVisuals.HUD_OVERLAY));
        for (int v : new int[]{Native950BTelosVisuals.VARBIT_ANIMA, Native950BTelosVisuals.VARBIT_PHASE, Native950BTelosVisuals.VARBIT_ENRAGE, Native950BTelosVisuals.VARBIT_ARMOUR_STACKS})
            assertTrue("VARBIT " + v, rows.contains("VARBIT:" + v));
        assertTrue(rows.contains("BUFF:" + Native950BTelosVisuals.ARMOUR_BREAK));
        for (int i = 0; i < 3; i++) { assertTrue(rows.contains("BUFF:" + Native950BTelosVisuals.STREAM_BUFF[i])); assertTrue(rows.contains("BUFF:" + Native950BTelosVisuals.VIRUS_BUFF[i])); }
    }

    @Test public void projectilesArriveInsideTheDamageTick() {
        for (int ticks = 1; ticks <= 3; ticks++)
            for (int distance = 0; distance <= 20; distance++)
                for (int release = 0; release <= 60; release += 5) {
                    Native950BossPresentation.Geometry g = Native950BTelosVisuals.landing(distance, ticks, release);
                    int end = g.launchDelay + distance * 30 / Math.max(1, g.speed / 10);
                    assertEquals("distance " + distance + " ticks " + ticks + " release " + release + " " + g, ticks, (end + 29) / 30);
                }
    }
}
