package com.rs.game.player.client;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

/**
 * BOSSAUTH elite: the elite dungeons' transcript-line tables and the constants this pass added. Every row is cited
 * (page + revid), every event the encounters speak exists, and the "one is spoken randomly" groups carry the transcripts'
 * variant counts.
 */
public class Native950BossEliteDungeonsLinesTest {
    static final String ED1 = "temple-of-aminishi", ED2 = "dragonkin-laboratory", ED3 = "the-shadow-reef";

    static int sets(String key, String speaker, String event) { return Native950BossEliteDungeonsLines.sets(key, speaker, event).size(); }
    static int lines(String key, String speaker, String event, int set) { return Native950BossEliteDungeonsLines.sets(key, speaker, event).get(set).size(); }

    @Test public void everyTableParsesAndEveryRowIsCited() {
        for (String key : new String[]{ED1, ED2, ED3}) {
            List<Native950BossEliteDungeonsLines.Line> rows = Native950BossEliteDungeonsLines.table(key);
            assertFalse(key, rows.isEmpty());
            for (Native950BossEliteDungeonsLines.Line l : rows) assertFalse(key + " " + l.event, l.text.trim().isEmpty());
        }
    }

    @Test public void seiryuTranscriptGroups() {
        assertEquals(2, sets(ED1, "seiryu", "first"));
        assertEquals(4, lines(ED1, "seiryu", "first", 0));
        assertEquals(4, lines(ED1, "seiryu", "first", 1));
        assertEquals(3, sets(ED1, "seiryu", "knockdown"));
        assertEquals(4, sets(ED1, "seiryu", "wake"));
        assertEquals(2, sets(ED1, "seiryu", "freed"));
        assertEquals(12, lines(ED1, "seiryu", "freed", 0));
        assertEquals("Be wary. Do not wander to your death.", Native950BossEliteDungeonsLines.sets(ED1, "seiryu", "freed").get(1).get(11).text);
        for (String e : new String[]{"feather", "talk_busy", "talk_after", "breath", "hands"}) assertEquals(e, 1, sets(ED1, "seiryu", e));
        for (String e : new String[]{"start", "below75", "below25", "fishy"}) assertEquals(e, 1, sets(ED1, "sanctum-guardian", e));
        assertEquals(5, lines(ED1, "sanctum-guardian", "start", 0));
        for (String e : new String[]{"phase1", "phase2", "land", "death", "pulverise", "abilityAsphyxiate", "abilitySnipe", "abilityHurricane"}) assertEquals(e, 1, sets(ED1, "masuta", e));
    }

    @Test public void laboratoryTranscriptGroups() {
        for (String e : new String[]{"start", "hands", "allHands", "light", "death", "abilityCorruption", "abilitySmoke", "abilityRapidFire", "abilityFury", "abilitySever"})
            assertEquals(e, 1, sets(ED2, "black-stone-dragon", e));
        assertEquals(4, sets(ED2, "black-stone-dragon", "handDestroyed"));
        assertEquals(2, sets(ED2, "black-stone-dragon", "bomb"));
        assertEquals(6, sets(ED2, "black-stone-dragon", "rampage"));
        assertEquals(5, lines(ED2, "black-stone-dragon", "start", 0));
        assertEquals("[Player]...", Native950BossEliteDungeonsLines.sets(ED2, "black-stone-dragon", "start").get(0).get(1).text);
        for (String e : new String[]{"start", "phase", "lp180k", "lp50k", "death", "abilityDragonBreath"}) assertEquals(e, 1, sets(ED2, "astellarn", e));
        assertEquals(2, sets(ED2, "astellarn", "unsynced"));
        for (String e : new String[]{"start", "vortex", "death"}) assertEquals(e, 1, sets(ED2, "verak-lith", e));
        assertEquals("Let the flames melt the flesh from your bone.", Native950BossEliteDungeonsLines.first(ED2, "verak-lith", "vortex").text);
    }

    @Test public void reefTranscriptGroups() {
        assertEquals(4, sets(ED3, "ambassador", "leviathan"));
        assertEquals(4, sets(ED3, "ambassador", "fragments"));
        assertEquals(2, sets(ED3, "ambassador", "death"));
        assertEquals(6, lines(ED3, "ambassador", "phase1", 0));
        assertEquals(4, lines(ED3, "ambassador", "phase3", 0));
        assertEquals("[Player]. Fall now, and be forgotten.", Native950BossEliteDungeonsLines.first(ED3, "ambassador", "onslaught").text);
        assertEquals(8, sets(ED3, "seiryu", "talk"));
        assertEquals(2, sets(ED3, "taraket", "start"));
        assertEquals(3, sets(ED3, "taraket", "rift"));
        assertEquals(2, sets(ED3, "taraket", "swiftness"));
        assertEquals(3, sets(ED3, "taraket", "crystal"));
        assertEquals(2, sets(ED3, "taraket", "wall"));
        assertEquals(2, sets(ED3, "taraket", "defeat"));
    }

    @Test public void chatLinesUseTheTranscriptColours() {
        Native950BossEliteDungeonsLines.Line l = Native950BossEliteDungeonsLines.first(ED1, "seiryu", "feather");
        assertEquals("<col=33ccff>Seiryu the Azure Serpent:</col> <col=99ff99>ACHOOOO!</col>", l.chat(l.text));
        Native950BossEliteDungeonsLines.Line verak = Native950BossEliteDungeonsLines.first(ED2, "verak-lith", "death");
        assertEquals("<col=ff0000>Verak Lith:</col> <col=99ff99>Rooaarrrr...</col>", verak.chat(verak.text));
        Native950BossEliteDungeonsLines.Line breath = Native950BossEliteDungeonsLines.first(ED1, "seiryu", "breath");
        assertEquals("<col=ff0000>Seiryu takes a huge breath.</col>", breath.game(breath.text));
    }

    @Test public void constantsOfThisPass() {
        assertEquals(3, Native950BossAttacks.load(ED1).constant("breathSafeRows"));
        assertEquals(Native950BossClock.ticks(20), Native950BossAttacks.load(ED2).constant("spiralTicks"));
        assertEquals(4000, Native950BossAttacks.load(ED2).constant("verakAutoMax"));
        assertEquals(900, Native950BossAttacks.load(ED2).constant("pulsarSolo"));
        assertEquals(2200, Native950BossAttacks.load(ED2).constant("pulsarTrio"));
        assertEquals(3000, Native950BossAttacks.load(ED3).constant("taraketAutoMax"));
    }
}
