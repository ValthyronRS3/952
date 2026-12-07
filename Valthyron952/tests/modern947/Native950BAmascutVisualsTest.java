package com.rs.game.player.client;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

/** BOSSES10-VIS amascut: the presentation role table, its allow-list rows, the profile columns and the projectile geometry. */
public final class Native950BAmascutVisualsTest {
    @Test public void everyWiredRoleIsAllowListedWithItsKind() {
        Set<String> rows = new HashSet<>();
        for (Map<String, String> m : Native950BossDataTable.load(Native950BAmascut.KEY, "presentation.tsv"))
            rows.add(m.get("kind") + ":" + m.get("id"));
        int wired = 0;
        for (Native950BAmascutVisuals.Role r : Native950BAmascutVisuals.roles().values()) {
            if (!r.wired() || "-".equals(r.preview)) continue;
            wired++;
            assertTrue(r.name + " " + r.kind + " " + r.id + " needs a presentation.tsv row", rows.contains(r.kind + ":" + r.id));
            assertFalse(r.name + " is wired, so it is not UNBOUND", Native950BAmascutVisuals.UNBOUND.equals(r.grade));
        }
        assertTrue("the fight wires its attacks (" + wired + ")", wired >= 30);
    }

    @Test public void theBossSequencesAreTheTwentyFourOnHerSkeleton() {
        // skeleton 5286 (render 4807 stand 36857) carries exactly the sequences 36857-36880; every boss.* sequence is one of them
        for (Native950BAmascutVisuals.Role r : Native950BAmascutVisuals.roles().values())
            if (r.name.startsWith("boss.") && "SEQ".equals(r.kind) && r.wired())
                assertTrue(r.name + " " + r.id, r.id >= 36857 && r.id <= 36880);
        assertEquals(36878, Native950BAmascutVisuals.id("boss.death"));
        assertEquals(36879, Native950BAmascutVisuals.id("boss.defeated"));
        assertEquals(-1, Native950BAmascutVisuals.id("scarab.cracks"));
    }

    @Test public void profileColumnsFollowTheRoles() {
        Map<Integer, Map<String, String>> byId = new HashMap<>();
        for (Map<String, String> m : Native950BossDataTable.load(Native950BAmascut.KEY, "profiles.tsv")) byId.put(Integer.parseInt(m.get("npcId")), m);
        assertEquals(Native950BAmascutVisuals.id("boss.death"), Integer.parseInt(byId.get(18879).get("deathAnim")));
        assertEquals(Native950BAmascutVisuals.id("feline.attack"), Integer.parseInt(byId.get(22680).get("attackAnim")));
        assertEquals(Native950BAmascutVisuals.id("feline.death"), Integer.parseInt(byId.get(22680).get("deathAnim")));
        assertEquals(Native950BAmascutVisuals.id("crocodile.death"), Integer.parseInt(byId.get(22684).get("deathAnim")));
        assertEquals(6, Integer.parseInt(byId.get(22684).get("deathTicks")));      // 29368 is 180 client cycles
        assertEquals(Native950BAmascutVisuals.id("devoured.ranger.attack"), Integer.parseInt(byId.get(22690).get("attackAnim")));
    }

    @Test public void projectilesArriveInsideTheDamageTick() {
        for (int ticks = 1; ticks <= 4; ticks++)
            for (int distance = 0; distance <= 30; distance++)
                for (int release = 0; release <= 120; release += 5) {
                    Native950BossPresentation.Geometry g = Native950BAmascutVisuals.geometry(distance, ticks, release, 90, 30);
                    int end = g.launchDelay + distance * 30 / Math.max(1, g.speed / 10);   // the facade's end time
                    assertEquals("distance " + distance + " ticks " + ticks + " release " + release + " " + g, ticks, (end + 29) / 30);
                    assertTrue(g.launchDelay <= Math.max(release, 30 * (ticks - 1) + 1));
                }
    }

    @Test public void attackTimingsAreAlignedWithTheSequences() {
        assertEquals(3, Native950BAmascutData.A.telegraphTicks("Magic orb"));        // 36862 releases the orb at cycle ~54
        assertEquals(4, Native950BAmascutData.A.telegraphTicks("Tri-colour orb"));   // 36865 hit sounds at cycles 134/196/256
        assertEquals(2, Native950BAmascutData.constant("triGap"));                    // "a two-tick gap in between each orb hitting"
        assertEquals(4, Native950BAmascutData.A.telegraphTicks("Triple attack"));    // 36867 hit sounds at cycles 133/194/256
        assertEquals(4, Native950BAmascutData.A.telegraphTicks("Crushing soul"));    // 36866 first impact at cycle 130
        assertEquals(2, Native950BAmascutEncounter.ORB_FLIGHT);
    }

    @Test public void previewListsRolesAndRefusesUnknownOnes() {
        String list = Native950BAmascutVisuals.preview(null, new String[]{"list"});
        assertTrue(list, list.contains("boss.tri=36865") && list.contains("boss.auto.magic.proj=8576"));
        assertTrue(Native950BAmascutVisuals.preview(null, new String[]{"nope"}).startsWith("No Amascut visual role"));
        assertTrue(Native950BAmascutVisuals.preview(null, new String[]{"scarab.cracks"}).contains("UNBOUND"));
    }
}
