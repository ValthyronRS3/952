package com.rs.game.player.client;

import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

/** BOSSES10-VIS kezalam: the visuals.tsv role table against presentation.tsv, profiles.tsv and the telegraph rules (no cache). */
public class Native950BKezalamVisualsTest {
    static final Native950BossAttacks A = Native950BossAttacks.load("kezalam");

    static Map<String, String> presentation() {
        Map<String, String> rows = new HashMap<String, String>();
        for (Map<String, String> r : Native950BossDataTable.load("kezalam", "presentation.tsv")) rows.put(r.get("kind") + ":" + r.get("id"), r.get("evidence"));
        return rows;
    }

    @Test public void everyWiredRoleIsAPinnedPresentationRowOrADrivenBuff() {
        Map<String, String> rows = presentation();
        int wired = 0, unbound = 0;
        for (Native950BKezalamVisuals.Role r : Native950BKezalamVisuals.roles().values()) {
            assertTrue(r.name + " preview", !r.preview.isEmpty());
            if (!r.wired()) { unbound++; assertEquals(r.name, Native950BKezalamVisuals.UNBOUND, r.grade); continue; }
            wired++;
            if ("BUFF".equals(r.kind)) { assertTrue(r.name, Native950BuffBar.driven(r.id)); continue; }
            assertTrue(r.name + " " + r.kind + " " + r.id + " has a presentation row", rows.containsKey(r.kind + ":" + r.id));
        }
        assertEquals("12 Kezalam sequences + 7 telegraph spots + 4 add sequences + 4 buff rows", 27, wired);
        assertEquals("unbound roles are listed with a reason", 5, unbound);
    }

    @Test public void telegraphRolesCoverEverySquareAndLeadTime() {
        // sizes from attacks.tsv, lead times telegraph -> damage (NM 4, HM 3, line 2)
        int nm = A.constant("blastTelegraphTicks"), hm = A.constant("blastTelegraphTicksHard"), line = A.constant("lineTelegraphTicks");
        for (int size : new int[]{A.constant("hrrrrSize"), A.constant("kyaaaSize"), A.constant("scatteredSize"), A.constant("graaahSize")}) {
            assertTrue("normal mode " + size, Native950BKezalamVisuals.telegraph(size, nm) >= 0);
            assertTrue("hard mode " + size, Native950BKezalamVisuals.telegraph(size, hm) >= 0);
        }
        assertEquals(8239, Native950BKezalamVisuals.telegraph(A.constant("lineSize"), line));
        assertEquals(8286, Native950BKezalamVisuals.telegraph(10, 4));
        assertEquals(8283, Native950BKezalamVisuals.telegraph(7, 4));
        assertEquals(8281, Native950BKezalamVisuals.telegraph(5, 4));
        assertEquals(8266, Native950BKezalamVisuals.telegraph(10, 3));
        assertEquals(-1, Native950BKezalamVisuals.telegraph(9, 4));
    }

    @Test public void profileSequencesAgreeWithTheRoles() {
        assertEquals(Native950BKezalamVisuals.id("boss.death"), Native950BossProfiles.row("kezalam", 31100).deathAnim);
        assertEquals(Native950BKezalamVisuals.id("scarab.death"), Native950BossProfiles.row("kezalam", 31097).deathAnim);
        assertEquals(Native950BKezalamVisuals.id("scarab.block"), Native950BossProfiles.row("kezalam", 31097).blockAnim);
        assertEquals(Native950BKezalamVisuals.id("obelisk.death"), Native950BossProfiles.row("kezalam", 31101).deathAnim);
        assertEquals(Native950BKezalamVisuals.id("obelisk.death"), Native950BossProfiles.row("kezalam", 31102).deathAnim);
    }

    @Test public void theLineDelayCoversItsSequence() {
        assertEquals(7, A.constant("lineAttackDelayTicks"));
        assertTrue(A.constant("lineAttackDelayTicks") > A.constant("autoTicks"));
    }

    @Test public void kezalamSequencesAreHerOwnBlock() {
        for (Native950BKezalamVisuals.Role r : Native950BKezalamVisuals.roles().values())
            if (r.wired() && "SEQ".equals(r.kind) && r.name.startsWith("boss.")) assertTrue(r.name + " " + r.id, r.id >= 36028 && r.id <= 36039);
    }
}
