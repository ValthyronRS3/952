package com.rs.game.player.client;

import org.junit.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * BOSSAUTH zaros: pure rules and cited numbers of Nex and Nex, Angel of Death (nex/attacks.tsv, nex-angel-of-death/attacks.tsv),
 * checked against the wiki's own worked examples (Nex/Strategies 37179727; Nex, Angel of Death/Strategies 37188148).
 */
public class Native950BNexAuthenticityTest {
    private static final Native950BossAttacks NEX = Native950BossAttacks.load("nex"), AOD = Native950BossAttacks.load("nex-angel-of-death");

    /** "a 6,000 damage hit would be reduced to 5,500 damage" (phases 1-4) and "a 6,000-damage hit would be reduced to 3,000" (Zaros). */
    @Test public void nexSoftCapsReproduceTheWikiExamples() {
        for (int phase = 0; phase < 4; phase++) {
            assertEquals(5500, Native950NexEncounter.softCap(phase, 6000), 1e-9);
            assertEquals(5000, Native950NexEncounter.softCap(phase, 5000), 1e-9);
            assertEquals(1250, Native950NexEncounter.softCap(phase, 1250), 1e-9);
        }
        assertEquals(3000, Native950NexEncounter.softCap(4, 6000), 1e-9);
        assertEquals(2000, Native950NexEncounter.softCap(4, 2000), 1e-9);
    }

    /** "any excess damage over 1,000 being reduced by 80-100%": a 3,000 hit keeps 1,000 + 0-400. */
    @Test public void mageCapReducesTheExcessByEightyToOneHundredPercent() {
        assertEquals(1400, Native950NexEncounter.mageCap(3000, 0), 1e-9);
        assertEquals(1000, Native950NexEncounter.mageCap(3000, 1 - 1e-12), 1e-6);
        assertEquals(1200, Native950NexEncounter.mageCap(3000, .5), 1e-9);
        assertEquals(900, Native950NexEncounter.mageCap(900, .3), 1e-9);
        for (int i = 0; i < 1000; i++) { double kept = Native950NexEncounter.mageCap(11000, i / 1000.0) - 1000; assertTrue(kept >= 0 && kept <= 2000 + 1e-9); }
    }

    /** Strategies "The phases": the opening special of each phase follows the previous phase's special. */
    @Test public void phaseOpenersFollowThePreviousPhase() {
        assertEquals("Shadow after No Escape opens with the trap", 0, Native950NexEncounter.opener(1, 1, false));
        assertEquals("Shadow after the virus opens with Darkness", 1, Native950NexEncounter.opener(1, 0, false));
        assertEquals("Blood after a Shadow phase that used Darkness opens with the siphon, even if a trap came last", 0, Native950NexEncounter.opener(2, 0, true));
        assertEquals("Blood after a Shadow phase without Darkness opens with the sacrifice", 1, Native950NexEncounter.opener(2, 0, false));
        assertEquals("Ice after the siphon opens with the prison", 0, Native950NexEncounter.opener(3, 0, false));
        assertEquals("Ice after the sacrifice opens with Contain", 1, Native950NexEncounter.opener(3, 1, false));
    }

    /** Every changed Nex number lives in the cited data, with its wiki value. */
    @Test public void nexConstantsAreTheWikiNumbers() {
        assertEquals(1250, NEX.constant("autoMax"));          // max_magic = 1,250
        assertEquals(5500, NEX.constant("zarosMagicMax"));    // up to 5,500 if not protected against
        assertEquals(600, NEX.constant("bloodHeal"));         // around 600 life points per attack
        assertEquals(92, NEX.constant("reaverHeal"));         // 92 life points for every successful attack
        assertEquals(2500, NEX.constant("soulSplitHeal"));    // 2,500 life points ... capping at 3 players
        assertEquals(3, NEX.constant("soulSplitCap"));
        assertEquals(360, NEX.constant("poisonStart"));       // poisonous = 360
        assertEquals(Native950BossClock.ticks(10), NEX.constant("poisonInterval"));        // every 10 seconds
        assertEquals(Native950BossClock.ticks(5), NEX.constant("darknessExposureTicks")); // at least five seconds
        assertTrue(NEX.constant("darknessResetTicks") >= Native950BossClock.ticks(10) && NEX.constant("darknessResetTicks") <= Native950BossClock.ticks(15)); // 10-15 seconds
    }

    @Test public void angelOfDeathConstantsAreTheWikiNumbers() {
        assertEquals(Native950BossClock.ticks(30), AOD.constant("enrageClearTicks"));     // 30 seconds after the last successful melee attack
        assertEquals(Native950BossClock.ticks(15), AOD.constant("icicleMobilityTicks"));  // placed on a 15 second cooldown
        assertEquals(1600, AOD.constant("crystalPoisonStart"));                          // around 1600 damage per poison hit at maximum
        assertEquals(Native950BossClock.ticks(10), AOD.constant("poisonInterval"));
    }

    /** Every voice line the encounters play has a pinned SOUND row (presentation.tsv), and no id is shared by two lines. */
    @Test public void everyVoiceLineIsAPinnedSoundRow() {
        assertVoices("nex", Native950NexEncounter.VOICE.values());
        Set<Integer> aod = new HashSet<Integer>(); for (int[] v : Native950AodRun.VOICE.values()) aod.add(v[0]);
        assertEquals("one id per AoD line", Native950AodRun.VOICE.size(), aod.size());
        assertVoices("nex-angel-of-death", aod);
        assertTrue("\"Feel the uncontrollable nature of it overcome you\" is 21921 (duration 5.835 s), not the Bucket's 21926",
                Native950AodRun.VOICE.get("Feel the uncontrollable nature of it overcome you")[0] == 21921);
        for (Map.Entry<String, int[]> e : Native950AodRun.VOICE.entrySet()) assertTrue(e.getKey() + " lasts at least one tick", e.getValue()[1] >= 1);
    }

    private static void assertVoices(String key, Iterable<Integer> ids) {
        Set<Integer> rows = new HashSet<Integer>();
        for (Map<String, String> row : Native950BossDataTable.load(key, "presentation.tsv"))
            if ("SOUND".equals(row.get("kind"))) rows.add(Integer.parseInt(row.get("id")));
        for (int id : ids) assertTrue(key + " voice " + id + " has a SOUND row", rows.contains(id));
    }
}
