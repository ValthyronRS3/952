package com.rs.game.player.client;

import com.rs.game.player.client.Native950DivinationMemorial.Engram;
import com.rs.game.player.client.Native950DivinationMemorial.State;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * SKILLS11P2 divination: the Memorial to Guthix tables against the RS3 wiki ("Memorial to Guthix" #Locations and buffs,
 * #Charging, #Prestige; "Template:Engram benefits and charging"; "Memory strand" #Gathering; "Guthixian butterfly"
 * #Experience; "Divine egg"), fetched 29 Sep 2026.
 */
public class Native950DivinationMemorialTest {
    @Test public void engramBuffEnergyAndCostTableMatchesWiki() {
        // {buff, energy item, energy x1, strands x1, charging level, map x, map y}
        Object[][] rows = {
                {Engram.NARAGI, "Harmony of Naragun", 29313, 500, 80, 1, 1993, 6007},
                {Engram.ELDER_SWORD, "Time-worn Memories", 29314, 400, 100, 10, 2676, 2648},
                {Engram.SWORD_OF_EDICTS, "Decree of Mortality", 29315, 450, 120, 20, 3144, 3710},
                {Engram.GUARDIANS_OF_GUTHIX, "Guardian of Life", 29316, 500, 140, 30, 3242, 9499},
                {Engram.WORLD_GATE, "Ethereal Connection", 29317, 400, 160, 40, 2376, 3374},
                {Engram.DRUID, "Shared Knowledge", 29318, 350, 180, 50, 2923, 3480},
                {Engram.BALANCE_ELEMENTAL, "Abyssal Transit", 29319, 500, 200, 60, 3038, 3399},
                {Engram.SHEEP, "Wisp Herder", 29320, 300, 220, 70, 3203, 3292},
                {Engram.TIME, "Sempiternal Souvenirs", 29321, 250, 240, 80, 2555, 3440},
                {Engram.FAIRY, "Fairy Fire", 29322, 300, 260, 85, 2438, 4444},
                {Engram.GNOME, "Argento's Kindness", 29323, 250, 280, 90, 2530, 3148},
                {Engram.STONE_OF_JAS, "Stored Power", 29324, 150, 300, 95, 1699, 5606}};
        assertEquals(12, Engram.values().length);
        int strands = 0, energy = 0;
        for (Object[] r : rows) {
            Engram e = (Engram) r[0];
            assertEquals(e.name(), r[1], e.buff);
            assertEquals(e.name(), (int) (Integer) r[2], e.energy);
            assertEquals(e.name(), (int) (Integer) r[3], e.energyCost(0));
            assertEquals(e.name(), (int) (Integer) r[4], e.strandCost(0));
            assertEquals(e.name(), (int) (Integer) r[5], e.level);
            assertEquals(e.name(), (int) (Integer) r[6], e.x);
            assertEquals(e.name(), (int) (Integer) r[7], e.y);
            // "The second time, the cost will be 140% of these values. Any later times, the cost will be 180%."
            assertEquals(e.baseEnergy * 14 / 10, e.energyCost(1)); assertEquals(e.baseEnergy * 18 / 10, e.energyCost(2));
            assertEquals(e.energyCost(2), e.energyCost(10)); assertEquals(e.strandCost(2), e.strandCost(250));
            assertSame(e, Engram.ofItem(e.item)); assertSame(e, Engram.ofItem(e.charged)); assertSame(e, Engram.ofObject(e.object));
            strands += e.strandCost(0); energy += e.energyCost(0);
        }
        // Totals row: 2,280 strands and 4,350 energy; 3,192 / 6,090 second time; 4,104 / 7,830 later.
        assertEquals(2280, strands); assertEquals(4350, energy);
        int s1 = 0, e1 = 0, s2 = 0, e2 = 0;
        for (Engram e : Engram.values()) { s1 += e.strandCost(1); e1 += e.energyCost(1); s2 += e.strandCost(2); e2 += e.energyCost(2); }
        assertEquals(3192, s1); assertEquals(6090, e1); assertEquals(4104, s2); assertEquals(7830, e2);
        // Naragi 500/700/900 pale energy and 80/112/144 strands (template rows).
        assertEquals(700, Engram.NARAGI.energyCost(1)); assertEquals(900, Engram.NARAGI.energyCost(2));
        assertEquals(112, Engram.NARAGI.strandCost(1)); assertEquals(144, Engram.NARAGI.strandCost(2));
    }

    @Test public void buffSlotsFollowThePrestigeTable() {
        State s = new State();
        assertEquals(0, Native950DivinationMemorial.buffSlots(s, false));
        s.unlocked = Engram.NARAGI.bit();
        assertEquals(1, Native950DivinationMemorial.buffSlots(s, false)); assertEquals(2, Native950DivinationMemorial.buffSlots(s, true));
        s.prestige = 1; assertEquals(2, Native950DivinationMemorial.buffSlots(s, false));
        s.prestige = 2; assertEquals(3, Native950DivinationMemorial.buffSlots(s, false));
        s.prestige = 3; assertEquals(4, Native950DivinationMemorial.buffSlots(s, false)); assertEquals(5, Native950DivinationMemorial.buffSlots(s, true));
        s.prestige = 40; assertEquals(4, Native950DivinationMemorial.buffSlots(s, false)); assertEquals(5, Native950DivinationMemorial.buffSlots(s, true));
    }

    @Test public void strandBatchesAndXpNumbers() {
        // "17-31 strands ... the upper limit increases by four each time, excluding the fourth prestige ... up to 47"; Seren +5.
        assertEquals(17, Native950DivinationMemorial.strandLow(false)); assertEquals(22, Native950DivinationMemorial.strandLow(true));
        int[] high = {31, 35, 39, 43, 43, 47, 47};
        for (int p = 0; p < high.length; p++) assertEquals("prestige " + p, high[p], Native950DivinationMemorial.strandHigh(p, false));
        assertEquals(52, Native950DivinationMemorial.strandHigh(5, true));
        assertEquals(0.20, Native950DivinationMemorial.STRAND_CHANCE, 0); assertEquals(60_000L, Native950DivinationMemorial.STRAND_INTERVAL_MS);
        assertEquals(10_000, Native950DivinationMemorial.POUCH_CAP);
        // 68,769.1 per engram and 40,512 per prestige at 99; 12 x 68,769.1 = 825,229.2 ("825,229").
        assertEquals(68769.1, Native950DivinationMemorial.engramXp(99), 1e-9); assertEquals(68769.1, Native950DivinationMemorial.engramXp(120), 1e-9);
        assertEquals(40512, Native950DivinationMemorial.prestigeXp(99), 1e-9);
        assertEquals(825229, Math.floor(12 * Native950DivinationMemorial.engramXp(99)), 0);
        // Guthixian butterflies: 6/16/22 x level; 13 at 99 = 28,314 and at 120 = 34,320 (Memorial to Guthix#Maximising experience).
        assertEquals(28314, 13 * Native950DivinationMemorial.butterflyXp(99), 0); assertEquals(34320, 13 * Native950DivinationMemorial.butterflyXp(120), 0);
        assertEquals(6, Native950DivinationMemorial.butterflyXp(1), 0); assertEquals(174, Native950DivinationMemorial.butterflyXp(29), 0); assertEquals(480, Native950DivinationMemorial.butterflyXp(30), 0);
    }

    @Test public void weeklyResetIsWednesdayMidnightUtc() {
        long tuesday = java.time.LocalDateTime.of(2026, 9, 29, 23, 59).toInstant(java.time.ZoneOffset.UTC).toEpochMilli();
        long wednesday = java.time.LocalDateTime.of(2026, 9, 30, 0, 0).toInstant(java.time.ZoneOffset.UTC).toEpochMilli();
        long nextTuesday = java.time.LocalDateTime.of(2026, 10, 6, 23, 59).toInstant(java.time.ZoneOffset.UTC).toEpochMilli();
        assertEquals(Native950DivinationMemorial.week(tuesday) + 1, Native950DivinationMemorial.week(wednesday));
        assertEquals(Native950DivinationMemorial.week(wednesday), Native950DivinationMemorial.week(nextTuesday));
    }

    @Test public void stateCodecRoundTripsAndRejectsCorruption() throws Exception {
        State s = new State();
        s.tutorial = Native950DivinationMemorial.T_DONE; s.prestige = 3; s.echoes = 0x0F0; s.collected = 0x0FF; s.unlocked = 0xFFF; s.active = 0x013;
        s.plinths = 0x0000_0C0B_0A09_0807L; s.lockWeek = 2958; s.pouch = 9999; s.flags = 0x13;
        State back = State.decode(s.encode());
        assertEquals(s.tutorial, back.tutorial); assertEquals(s.prestige, back.prestige); assertEquals(s.echoes, back.echoes);
        assertEquals(s.collected, back.collected); assertEquals(s.unlocked, back.unlocked); assertEquals(s.active, back.active);
        assertEquals(s.plinths, back.plinths); assertEquals(s.lockWeek, back.lockWeek); assertEquals(s.pouch, back.pouch); assertEquals(s.flags, back.flags);
        assertTrue(Native950DivinationMemorial.validSaved(s.encode()));
        s.active = 0x3F; s.unlocked = 0xFFF; assertFalse("six active buffs", Native950DivinationMemorial.validSaved(s.encode()));
        s.active = 1; s.unlocked = 0; assertFalse("active but locked", Native950DivinationMemorial.validSaved(s.encode()));
        s.unlocked = 1; s.pouch = 10_001; assertFalse("pouch above cap", Native950DivinationMemorial.validSaved(s.encode()));
        s.pouch = 0; s.plinths = 13L; assertFalse("plinth value 13", Native950DivinationMemorial.validSaved(s.encode()));
        byte[] bad = new State().encode(); bad[0] = 3; assertFalse("version", Native950DivinationMemorial.validSaved(bad));
        assertEquals(157, Native950DivinationMemorial.TAG);
    }

    @Test public void divineEggTableIsTheWikiTable() {
        int total = 0; for (int[] row : Native950DivinationBuffs.EGG_TABLE) total += row[3];
        assertEquals(128, total);
        assertEquals(19, Native950DivinationBuffs.EGG_TABLE[12][3]); // pale energy 50-100, 19/128
        assertEquals(50, Native950DivinationBuffs.EGG_TABLE[12][1]); assertEquals(100, Native950DivinationBuffs.EGG_TABLE[12][2]);
        assertEquals(430, Native950DivinationBuffs.EGG_XP_99, 0);
        assertEquals(Native950DivinationBuffs.SPIRIT_TABLE.length, Native950DivinationBuffs.SPIRIT_NAMES.length);
        assertEquals(Native950DivinationBuffs.EGG_TABLE.length, Native950DivinationBuffs.EGG_NAMES.length);
    }
}
