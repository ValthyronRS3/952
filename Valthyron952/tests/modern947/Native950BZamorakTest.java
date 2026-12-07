package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.client.Native950BZamorakRules.Band;
import com.rs.game.player.client.Native950BZamorakRules.Mode;
import com.rs.game.player.client.Native950BZamorakRules.Special;
import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

/** BOSSES10 zamorak: the pure rules against the wiki (Module:Zamorak LP, Strategies rotation/timing, drop mechanics). */
public final class Native950BZamorakTest {

    @Test public void lifePointsMatchModuleZamorakLp() {
        // Module:Zamorak LP rev 36749778: floor(teamsize*min(300000+750*enrage, 1600000))
        assertEquals(300000, Native950BZamorakRules.phaseOneLp(Mode.NORMAL, 0, 1));
        assertEquals(375000, Native950BZamorakRules.phaseOneLp(Mode.HARD, 100, 1));
        assertEquals(1600000, Native950BZamorakRules.phaseOneLp(Mode.HARD, 1740, 1));
        assertEquals(1600000, Native950BZamorakRules.phaseOneLp(Mode.HARD, 60000, 1));
        assertEquals(2 * 675000, Native950BZamorakRules.phaseOneLp(Mode.HARD, 500, 2));
        assertEquals(150000, Native950BZamorakRules.phaseOneLp(Mode.STORY, 0, 1));
        // phases 2..6 = 0.84/0.68/0.52/0.36/0.20; cache struct 46256 p8853..8857 = 84/68/52/36/20
        int p1 = 300000;
        assertEquals(252000, Native950BZamorakRules.phaseFloor(p1, 1));
        assertEquals(204000, Native950BZamorakRules.phaseFloor(p1, 2));
        assertEquals(156000, Native950BZamorakRules.phaseFloor(p1, 3));
        assertEquals(108000, Native950BZamorakRules.phaseFloor(p1, 4));
        assertEquals(60000, Native950BZamorakRules.phaseFloor(p1, 5));
        assertEquals(0, Native950BZamorakRules.phaseFloor(p1, 6));
        assertEquals(252000, Native950BZamorakRules.phaseStart(p1, 2));
        // grey = floor(teamsize*(75000+min(enrage,750)*100))
        assertEquals(75000, Native950BZamorakRules.greyLp(0, 1));
        assertEquals(150000, Native950BZamorakRules.greyLp(750, 1));
        assertEquals(150000, Native950BZamorakRules.greyLp(4000, 1));
        assertEquals(3 * 85000, Native950BZamorakRules.greyLp(100, 3));
        // witch = floor(33000+enrage*13.2); demon = min(floor(15000+37.5*enrage),70000)
        assertEquals(33000, Native950BZamorakRules.witchLp(0));
        assertEquals(34320, Native950BZamorakRules.witchLp(100));
        assertEquals(33013, Native950BZamorakRules.witchLp(1));
        assertEquals(15000, Native950BZamorakRules.demonLp(0));
        assertEquals(15037, Native950BZamorakRules.demonLp(1));
        assertEquals(70000, Native950BZamorakRules.demonLp(1470));
        assertEquals(70000, Native950BZamorakRules.demonLp(10000));
        // phase 7 = floor(1000*teamsize*(100+(min(enrage,1000)-100)/6)), none below 100 %
        assertEquals(-1, Native950BZamorakRules.phaseSevenLp(99, 1));
        assertEquals(100000, Native950BZamorakRules.phaseSevenLp(100, 1));
        assertEquals(250000, Native950BZamorakRules.phaseSevenLp(1000, 1));
        assertEquals(250000, Native950BZamorakRules.phaseSevenLp(5000, 1));
        assertEquals((int) Math.floor(1000.0 * 2 * (100 + 100 / 6.0)), Native950BZamorakRules.phaseSevenLp(200, 2));
        // channellers: 7,500 + 7,500 per extra player; runes 12,500 solo / 25,000 group, revive cap 30,000 at 3,500 %+
        assertEquals(7500, Native950BZamorakRules.channellerLp(1));
        assertEquals(37500, Native950BZamorakRules.channellerLp(5));
        assertEquals(12500, Native950BZamorakRules.runeLp(1));
        assertEquals(25000, Native950BZamorakRules.runeLp(3));
        assertEquals(30000, Native950BZamorakRules.runeReviveLp(3, 10, 3500));
        assertTrue(Native950BZamorakRules.runeReviveLp(3, 10, 3499) > 30000);
    }

    @Test public void rotationFollowsTheWikiTable() {
        // P1 F T - - D ; P2 F T C - - ; P3 - T C B - ; P4 - - C B D ; P5 F - - B D ; P6 F T - - D
        assertEquals(Special.FLAMES, Native950BZamorakRules.next(null, 1));
        assertEquals(Special.TOMB, Native950BZamorakRules.next(Special.FLAMES, 1));
        assertEquals(Special.DESTRUCTION, Native950BZamorakRules.next(Special.TOMB, 1));
        assertEquals(Special.FLAMES, Native950BZamorakRules.next(Special.DESTRUCTION, 1));
        assertEquals(Special.CAGE, Native950BZamorakRules.next(Special.TOMB, 2));
        assertEquals(Special.FLAMES, Native950BZamorakRules.next(Special.CAGE, 2));
        assertEquals(Special.TOMB, Native950BZamorakRules.next(Special.DESTRUCTION, 3));
        assertEquals(Special.DECIMATE, Native950BZamorakRules.next(Special.CAGE, 3));
        // "If the last used special attack was Flames of Zamorak ... phase 4 ... skip ahead to Adrenaline Cage"
        assertEquals(Special.CAGE, Native950BZamorakRules.next(Special.FLAMES, 4));
        // "... phase 5 ... skip further ahead to Chaos Blast"
        assertEquals(Special.DECIMATE, Native950BZamorakRules.next(Special.FLAMES, 5));
        assertEquals(Special.TOMB, Native950BZamorakRules.next(Special.FLAMES, 6));
        int[] perPhase = {3, 3, 3, 3, 3, 3};
        for (int phase = 1; phase <= 6; phase++) {
            int n = 0; for (Special s : Special.values()) if (Native950BZamorakRules.available(phase, s)) n++;
            assertEquals("three specials in phase " + phase, perPhase[phase - 1], n);
        }
        // timing: phase 1 first red special after 5; later 5 - autos since the last special at the green->grey change (1..5)
        assertEquals(5, Native950BZamorakRules.firstRedSpecialAfter(1, 3));
        assertEquals(2, Native950BZamorakRules.firstRedSpecialAfter(2, 3));
        assertEquals(1, Native950BZamorakRules.firstRedSpecialAfter(4, 9));
        assertEquals(5, Native950BZamorakRules.firstRedSpecialAfter(3, 0));
    }

    @Test public void padStacksMatchTheRunePadsCalculator() {
        // Module:Rune pads calculator: pad chosen in phase i has j-i+1 stacks in phase j
        assertEquals(0, Native950BZamorakRules.stacks(0, 6));
        assertEquals(1, Native950BZamorakRules.stacks(1, 1));
        assertEquals(6, Native950BZamorakRules.stacks(1, 6));
        assertEquals(0, Native950BZamorakRules.stacks(4, 3));
        assertEquals(3, Native950BZamorakRules.stacks(4, 6));
        // Choking: minimum 300 + 45 per stack, maximum 110 %
        int[] r = Native950BZamorakRules.chokingRange(4);
        assertEquals(480, r[0]);
        assertEquals(528, r[1]);
    }

    @Test public void rewardBandsMatchTheDropMechanicsTables() {
        assertEquals(5, Native950BZamorakRules.band(Mode.STORY, 0).points);
        assertEquals(500, Native950BZamorakRules.band(Mode.STORY, 0).denominator);
        assertEquals(100, Native950BZamorakRules.band(Mode.NORMAL, 0).denominator);
        assertEquals(15, Native950BZamorakRules.band(Mode.HARD, 19).points);
        assertEquals(18, Native950BZamorakRules.band(Mode.HARD, 20).points);
        assertEquals(33, Native950BZamorakRules.band(Mode.HARD, 149).points);
        assertEquals(80, Native950BZamorakRules.band(Mode.HARD, 149).denominator);
        assertEquals(60, Native950BZamorakRules.band(Mode.HARD, 749).points);
        assertEquals(140, Native950BZamorakRules.band(Mode.HARD, 60000).points);
        assertEquals(28, Native950BZamorakRules.band(Mode.HARD, 2000).denominator);
        assertEquals(225, Native950BZamorakRules.band(Mode.HARD, 2000).bowPermille);
        assertEquals(125, Native950BZamorakRules.band(Mode.HARD, 99).bowPermille);
        assertEquals(350, Native950BZamorakRules.band(Mode.HARD, 99).codexPermille);
        // every band splits uniques to 100 %: bow + codex + 36 % havoc + 16.5 % Chaos Roar
        for (Band b : Native950BZamorakRules.bands()) assertEquals(1000, b.bowPermille + b.codexPermille + 360 + 165);
        assertEquals(4000, Native950BZamorakRules.selectableMax(0));
        assertEquals(4000, Native950BZamorakRules.selectableMax(3999));
        assertEquals(4100, Native950BZamorakRules.selectableMax(4000));
        assertEquals(60000, Native950BZamorakRules.selectableMax(60000));
    }

    /** The mitigation rule reproduces every average unique rate the wiki publishes (Bad luck mitigation table). */
    @Test public void badLuckMitigationReproducesTheWikiAverages() {
        int[] enrages = {100, 150, 200, 300, 400, 500, 750, 900, 1000, 1250, 1500, 2000};
        double[] wiki = {46.85, 45.41, 43.03, 40.65, 38.30, 30.10, 28.59, 26.47, 18.68, 18.23, 17.29, 12.92};
        for (int i = 0; i < enrages.length; i++) {
            Band b = Native950BZamorakRules.band(Mode.HARD, enrages[i]);
            double expected = 0, survive = 1;
            int dry = 0, mitigation = 0;
            for (int kill = 1; kill < 5000; kill++) {
                double p = 1.0 / Native950BZamorakRules.signatureDenominator(b, mitigation);
                expected += kill * survive * p;
                survive *= 1 - p;
                mitigation = Native950BZamorakRules.mitigationAfterDry(b, dry, mitigation);
                dry++;
            }
            assertEquals("average at " + enrages[i] + "%", wiki[i], expected, 0.006);
        }
        // below 100 % there is no mitigation
        Band low = Native950BZamorakRules.band(Mode.HARD, 50);
        assertEquals(97, Native950BZamorakRules.signatureDenominator(low, 50));
    }

    @Test public void commonLootSpendsExactlyThePointsOnWikiItems() {
        Set<Integer> table = new HashSet<Integer>();
        for (Native950BZamorakRewards.Row r : Native950BZamorakRewards.rows()) { table.add(r.itemId); table.add(Native950BZamorakRewards.noted(r.itemId, 2).getId()); }
        assertEquals(13, Native950BZamorakRewards.sections().size());   // "an equal 1/13 chance of hitting each section"
        Native950BossRandom random = Native950BossRandom.seeded(1);
        for (int trial = 0; trial < 200; trial++) {
            List<Item> loot = Native950BZamorakRewards.commonLoot(33, random);
            assertFalse(loot.isEmpty());
            for (Item item : loot) assertTrue(table.contains(item.getId()));
        }
        // costs: relic 6 ... dwarf weed 1; quantities from the wiki
        assertEquals(6, Native950BZamorakRewards.cost("relic"));
        assertEquals(1, Native950BZamorakRewards.cost("dwarfweed"));
        // W: every section is drawn about equally (1/13) when points are plentiful
        Map<String, Integer> hits = new HashMap<String, Integer>();
        Native950BossRandom r2 = Native950BossRandom.seeded(7);
        int draws = 0;
        for (int i = 0; i < 20000; i++) {
            String s = Native950BZamorakRewards.sections().get(r2.between(0, 12));
            hits.merge(s, 1, Integer::sum); draws++;
        }
        for (int n : hits.values()) assertEquals(1.0 / 13, n / (double) draws, 0.01);
    }

    @Test public void uniqueSplitAndBowProgression() {
        Band band = Native950BZamorakRules.band(Mode.HARD, 0);
        Native950BossRandom random = Native950BossRandom.seeded(11);
        Map<Integer, Integer> counts = new HashMap<Integer, Integer>();
        int n = 40000;
        for (int i = 0; i < n; i++) counts.merge(Native950BZamorakRewards.unique(null, band, random), 1, Integer::sum);
        int bow = 0; for (int id : Native950BZamorakRewards.BOW_PIECES) bow += counts.getOrDefault(id, 0);
        assertEquals(0.125, bow / (double) n, 0.01);
        assertEquals(0.35, counts.get(Native950BZamorakRewards.CODEX_LOST) / (double) n, 0.01);
        assertEquals(0.165, counts.get(Native950BZamorakRewards.CHAOS_ROAR) / (double) n, 0.01);
        for (int id : Native950BZamorakRewards.HAVOC) assertEquals(0.09, counts.get(id) / (double) n, 0.01);
    }

    @Test public void enrageDamageScaleIsMonotonicAndStoryDealsTenPercent() {
        assertEquals(0.1, Native950BZamorakRules.damageScale(Mode.STORY, 0), 1e-9);
        assertEquals(1.0, Native950BZamorakRules.damageScale(Mode.NORMAL, 0), 1e-9);
        assertTrue(Native950BZamorakRules.damageScale(Mode.HARD, 500) > Native950BZamorakRules.damageScale(Mode.HARD, 100));
    }
}
