package com.rs.game.player.client;

import com.rs.game.player.client.Native950DivinationHall.Memory;
import com.rs.game.player.client.Native950DivinationHall.State;
import org.junit.Test;

import static org.junit.Assert.*;

/** SKILLS11 divination: the Hall of Memories tables against the RS3 wiki ("Hall of Memories" #Fill rates, bot pages). */
public class Native950DivinationHallTest {
    @Test public void energyAndCoreMemoryTableMatchesWiki() {
        // Memory type / XP / level / fill per splash in tenths of a percent (wiki Hall of Memories #Fill rates).
        Object[][] rows = {
                {Memory.FADED, 25540, 12.0, 70, 10}, {Memory.LUSTROUS, 25541, 16.0, 70, 14}, {Memory.BRILLIANT, 25543, 18.0, 80, 18},
                {Memory.RADIANT, 25545, 20.0, 85, 23}, {Memory.LUMINOUS, 25547, 22.0, 90, 29}, {Memory.INCANDESCENT, 25549, 24.0, 95, 38},
                {Memory.AAGI, 25551, 24.0, 70, 14}, {Memory.SEREN, 25552, 24.0, 80, 18}, {Memory.JUNA, 25553, 24.0, 85, 23},
                {Memory.EDICTS, 25554, 24.0, 90, 29}, {Memory.CRES, 25555, 24.0, 95, 38}};
        assertEquals(rows.length, Memory.values().length);
        for (Object[] r : rows) {
            Memory m = (Memory) r[0];
            assertEquals(m.name(), (int) (Integer) r[1], m.npc);
            assertEquals(m.name(), (Double) r[2], m.xp, 0);
            assertEquals(m.name(), (int) (Integer) r[3], m.level);
            assertEquals(m.name(), (int) (Integer) r[4], m.fill);
            assertSame(m, Memory.of(m.npc));
        }
        // The size-2 forms of the energy memories resolve to the same tier.
        assertSame(Memory.LUSTROUS, Memory.of(25542)); assertSame(Memory.INCANDESCENT, Memory.of(25550)); assertNull(Memory.of(25556));
        // Fill rate (jar XP) column: 1.4% of 3,400 = 47.6.
        assertEquals(47.6, Memory.LUSTROUS.fill / 1000.0 * Native950DivinationHall.JAR_XP, 1e-9);
        assertEquals(129.2, Memory.INCANDESCENT.fill / 1000.0 * Native950DivinationHall.JAR_XP, 1e-9);
        // Splash timings: 1.8 s, faded 3.0 s; rift 2.4 s; rotation 24 s.
        assertEquals(3, Memory.LUSTROUS.ticks()); assertEquals(5, Memory.FADED.ticks());
        assertEquals(4, Native950DivinationHall.RIFT_TICKS); assertEquals(40, Native950DivinationHall.ROTATE_TICKS);
        assertEquals(3400.0, Native950DivinationHall.JAR_XP, 0); assertEquals(1000.0, Native950DivinationHall.PLINTH_XP, 0);
        assertEquals(70, Native950DivinationHall.LEVEL);
    }

    @Test public void storageBotsMatchWiki() {
        assertArrayEquals(new double[]{10000, 20000, 30000, 40000, 50000}, Native950DivinationHall.NAMED_BOT_XP, 0);
        assertArrayEquals(new Memory[]{Memory.LUSTROUS, Memory.BRILLIANT, Memory.RADIANT, Memory.LUMINOUS, Memory.INCANDESCENT}, Native950DivinationHall.BOT_MEMORY);
        assertEquals(250, Native950DivinationHall.NAMED_BOT_TARGET); assertEquals(50, Native950DivinationHall.BACKUP_BOT_TARGET);
        assertEquals(10000.0, Native950DivinationHall.BACKUP_BOT_XP, 0);
        assertArrayEquals(new int[]{42902, 42903, 42904, 42905, 42906}, Native950DivinationHall.NAMED_BOTS);
        State s = new State();
        assertFalse(Native950DivinationHall.botCharged(s));
        s.botCount[0] = 250; assertTrue(Native950DivinationHall.botCharged(s));
        s.botsDone = 5; java.util.Arrays.fill(s.botCount, 50); assertTrue(Native950DivinationHall.botCharged(s));
        s.botCount[4] = 49; assertFalse(Native950DivinationHall.botCharged(s));
        assertEquals(Native950DivinationHall.BACKUP_BOT, Native950DivinationHall.currentBotItem(s));
    }

    @Test public void knowledgeFragmentsPayFiveTimesLevelCappedAt99() {
        assertEquals(350.0, Native950DivinationHall.knowledgeXp(70), 0);
        assertEquals(495.0, Native950DivinationHall.knowledgeXp(99), 0);
        assertEquals(495.0, Native950DivinationHall.knowledgeXp(120), 0);
    }

    @Test public void successChanceIsBoundedAndCoreMemoriesAreKinder() {
        for (Memory m : Memory.values()) for (int level = 1; level <= 120; level++) {
            double c = Native950DivinationHall.successChance(level, m);
            assertTrue(c >= 0.2 && c <= 1.0);
        }
        assertTrue(Native950DivinationHall.successChance(80, Memory.SEREN) > Native950DivinationHall.successChance(80, Memory.BRILLIANT));
        assertTrue(Native950DivinationHall.successChance(99, Memory.LUSTROUS) > Native950DivinationHall.successChance(70, Memory.LUSTROUS));
    }

    @Test public void stateRoundTripsAndRejectsCorruption() throws Exception {
        State s = new State(); s.welcomed = true; s.botIssued = true; s.jarProgress = 999; s.botsDone = 3; s.botCount[3] = 120; s.backupBots = 7; s.coresSeen = 21;
        State back = State.decode(s.encode());
        assertTrue(back.welcomed && back.botIssued); assertEquals(999, back.jarProgress); assertEquals(3, back.botsDone);
        assertEquals(120, back.botCount[3]); assertEquals(7, back.backupBots); assertEquals(21, back.coresSeen);
        assertTrue(Native950DivinationHall.validSaved(s.encode()));
        byte[] bad = s.encode(); bad[0] = 9; assertFalse(Native950DivinationHall.validSaved(bad));
        byte[] range = s.encode(); range[2] = (byte) 0x03; range[3] = (byte) 0xE8; assertFalse(Native950DivinationHall.validSaved(range)); // jar progress 1000
        assertFalse(Native950DivinationHall.validSaved(new byte[0]));
        assertEquals(155, Native950DivinationHall.TAG);
    }
}
