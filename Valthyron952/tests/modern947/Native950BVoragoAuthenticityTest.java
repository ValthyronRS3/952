package com.rs.game.player.client;

import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * BOSSAUTH vorago: the cited Vorago numbers (vorago/attacks.tsv const rows) and the pure rules built on them. Wiki: Vorago/Strategies
 * 37175872, Vorago/Strategies/Hard mode 37175836, Scopulus 37144491.
 */
public final class Native950BVoragoAuthenticityTest {

    @Test public void citedConstantsMatchTheWiki() {
        assertEquals("melee distance only", 1, Native950BVoragoEncounter.k("swipeReach"));
        assertEquals(2000, Native950BVoragoEncounter.k("redBase")); assertEquals(1000, Native950BVoragoEncounter.k("redPerPlayer")); assertEquals(7000, Native950BVoragoEncounter.k("redCap"));
        assertEquals(3000, Native950BVoragoEncounter.k("redBaseHard")); assertEquals(1500, Native950BVoragoEncounter.k("redPerPlayerHard")); assertEquals(10500, Native950BVoragoEncounter.k("redCapHard"));
        assertEquals(5, Native950BVoragoEncounter.k("redNearRadius")); assertEquals(2, Native950BVoragoEncounter.k("redSplash"));
        assertEquals("5 % adrenaline", 50, Native950BVoragoEncounter.k("redAdrenalineTenths")); assertEquals("4.8 s", 8, Native950BVoragoEncounter.k("redDefensiveTicks"));
        assertEquals(2, Native950BVoragoEncounter.k("scopulusEnragedSpeed")); assertEquals(15000, Native950BVoragoEncounter.k("scopulusEnrageHeal"));
        assertEquals(4, Native950BVoragoEncounter.k("finaleRedEdgeAutos")); assertEquals(3, Native950BVoragoEncounter.k("hardCloneMinAutos"));
        assertEquals("20 s", Native950BossClock.ticks(20), Native950BVoragoEncounter.k("hardCloneHoldTicks"));
    }

    @Test public void redBombFormulaCapsAtTheWikiMaximum() {
        // "base damage of 2000 and increases by 1000 for every player within a 5 square radius ... capping at 7000" (hard 3000/1500/10500)
        for (int near = 0; near <= 10; near++) {
            assertEquals(Math.min(7000, 2000 + near * 1000), Math.min(Native950BVoragoEncounter.k("redCap"), Native950BVoragoEncounter.k("redBase") + near * Native950BVoragoEncounter.k("redPerPlayer")));
            assertEquals(Math.min(10500, 3000 + near * 1500), Math.min(Native950BVoragoEncounter.k("redCapHard"), Native950BVoragoEncounter.k("redBaseHard") + near * Native950BVoragoEncounter.k("redPerPlayerHard")));
        }
    }

    @Test public void theEndDamageTakenFollowsTheCornersBomb() {
        // Corner | Damage taken: Initial 1 (full), Blue bomb 1/2, Red bomb 1/3, Purple bomb 1/4
        assertEquals(1, Native950BVoragoMechanics.divisor(-1));
        assertEquals(2, Native950BVoragoMechanics.divisor(Native950BVoragoMechanics.BLUE_BOMB));
        assertEquals(3, Native950BVoragoMechanics.divisor(Native950BVoragoMechanics.RED_BOMB));
        assertEquals(4, Native950BVoragoMechanics.divisor(Native950BVoragoMechanics.PURPLE_BOMB));
        assertEquals("Magic bomb", 95043, Native950BVoragoMechanics.BLUE_BOMB);
        assertEquals("Explosive bomb", 95042, Native950BVoragoMechanics.RED_BOMB);
        assertEquals("Vitalis bomb", 95044, Native950BVoragoMechanics.PURPLE_BOMB);
    }

    @Test public void everyConstantRowIsCitedAndApproximationsAreFlagged() {
        int approximated = 0;
        for (Map<String, String> row : Native950BossDataTable.load("vorago", "attacks.tsv")) {
            assertTrue(row.get("attack"), row.get("attack").startsWith("const:"));
            assertTrue("revid " + row.get("attack"), Long.parseLong(row.get("revid")) > 0);
            assertFalse("quote " + row.get("attack"), "-".equals(row.get("quote")));
            if (!"-".equals(row.get("approx"))) { approximated++; assertTrue(row.get("approx").matches("APX-vorago-\\d+")); }
        }
        assertEquals("destroy threshold + finale edge distance + finale centre boxes", 3, approximated);
    }
}
