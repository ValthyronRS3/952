package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;

import java.util.Collections;
import java.util.List;

/** SKILLS11P2 slayer (29 Sep 2026): pure table/formula cover for the second wiki pass; no cache. */
public final class Native950SlayerSkills11P2Test {

    private static void row(int id, int lp, int maxLp, int attack, int ranged, int magic, int defence, boolean aggressive, String page) {
        Native950NativeCombatRows.Row r = Native950NativeCombatRows.row(id);
        assertNotNull("combat row " + id, r);
        assertEquals("LP " + id, lp, r.lifePoints);
        assertEquals("max hit " + id, maxLp, r.maxHitLifePoints);
        assertEquals("attack " + id, attack, r.attack);
        assertEquals("ranged " + id, ranged, r.ranged);
        assertEquals("magic " + id, magic, r.magic);
        assertEquals("defence " + id, defence, r.defence);
        assertEquals("aggressive " + id, aggressive, r.aggressive);
        assertEquals("wiki page " + id, page, r.wikiPage);
    }

    /** RS3 wiki {{Infobox Monster}} (Bucket infobox_monster, 29 Sep 2026) for the families made killable this pass. */
    @Test public void newFamilyRowsCarryTheWikiInfoboxValues() {
        row(114, 6300, 625, 25, 1, 1, 39, true, "Mogre");
        row(4404, 1750, 200, 10, 1, 1, 8, false, "Minotaur#Level 12");
        row(4406, 2000, 240, 12, 1, 1, 10, false, "Minotaur#Level 15");
        row(4391, 3600, 320, 1, 16, 1, 22, false, "Flesh Crawler");
        row(4399, 4500, 700, 24, 1, 35, 28, false, "Catablepon");
        row(8645, 7250, 600, 30, 1, 1, 44, false, "Shade");
        row(14849, 500, 60, 1, 1, 3, 1, false, "Gelatinous abomination");
    }

    /** Monster table values re-checked against the wiki (Bucket, 29 Sep 2026). */
    @Test public void slayerLevelsAndXpOfTheNewFamiliesAndSweepFixes() {
        double[][] rows = {{10701, 71, 0}, {29274, 30, 0}, {114, 32, 27}, {4404, 1, 16.6}, {4406, 1, 46.4}, {4389, 1, 50},
                {4397, 1, 74.5}, {8645, 1, 70.8}, {14849, 1, 19.4}};
        for (double[] r : rows) {
            Native950SlayerAssets.Monster m = Native950SlayerAssets.monster((int) r[0]);
            assertNotNull("monster " + (int) r[0], m);
            assertEquals("level " + (int) r[0], (int) r[1], m.slayerLevel);
            assertEquals("xp " + (int) r[0], r[2], m.baseXp(), 1e-9);
        }
    }

    /** The finishing-blow table: creature pages' thresholds, items and cache NPC options. */
    @Test public void finishingBlowTable() {
        assertSame(Native950SlayerFinishingBlows.ROCK_SLUG, Native950SlayerFinishingBlows.spec(1631));
        assertSame(Native950SlayerFinishingBlows.ROCK_SLUG, Native950SlayerFinishingBlows.spec(1632));
        for (int id = 2803; id <= 2808; id++) assertSame(Native950SlayerFinishingBlows.DESERT_LIZARD, Native950SlayerFinishingBlows.spec(id));
        assertSame(Native950SlayerFinishingBlows.GARGOYLE, Native950SlayerFinishingBlows.spec(1610));
        assertSame(Native950SlayerFinishingBlows.ZYGOMITE, Native950SlayerFinishingBlows.spec(3347));
        assertNull(Native950SlayerFinishingBlows.spec(941));
        assertEquals(607, Native950SlayerFinishingBlows.ROCK_SLUG.threshold(4050));   // 15% of 4,050
        assertEquals(30, Native950SlayerFinishingBlows.DESERT_LIZARD.threshold(3600));
        assertEquals(1049, Native950SlayerFinishingBlows.GARGOYLE.threshold(6700));   // "below 1,050"
        assertEquals(350, Native950SlayerFinishingBlows.ZYGOMITE.threshold(4200));
        assertEquals("Salt", Native950SlayerFinishingBlows.ROCK_SLUG.option);
        assertEquals("Cool off", Native950SlayerFinishingBlows.DESERT_LIZARD.option);
        assertEquals("Smash", Native950SlayerFinishingBlows.GARGOYLE.option);
        assertEquals("Spray fungicide", Native950SlayerFinishingBlows.ZYGOMITE.option);
        assertTrue(Native950SlayerFinishingBlows.usable(Native950SlayerFinishingBlows.ROCK_SLUG, 4161));
        assertFalse(Native950SlayerFinishingBlows.usable(Native950SlayerFinishingBlows.ROCK_SLUG, 6696));
        assertTrue(Native950SlayerFinishingBlows.usable(Native950SlayerFinishingBlows.ZYGOMITE, 7430));
        assertEquals(10, Native950SlayerFinishingBlows.sprayCharges(7421));
        assertEquals(0, Native950SlayerFinishingBlows.sprayCharges(7431));
        assertEquals(-1, Native950SlayerFinishingBlows.sprayCharges(4161));
        assertTrue(Native950SlayerFinishingBlows.creditNeedsNoItem(1631));
        assertFalse(Native950SlayerFinishingBlows.creditNeedsNoItem(941));
        // Quicker killing blows: 400 points ({{Slayer Rewards stock}}).
        assertEquals(400, Native950SlayerRewards.Learn.QUICK_BLOWS.cost);
    }

    /** [[Abyssal beast]] 2 / [[Abyssal lord]] 5 on an abyssal demon or demon task, 1 on their own ([[Mandrith]]). */
    @Test public void abyssalTaskCounts() {
        assertEquals(2, Native950Slayer.taskCount(180, 28781));
        assertEquals(2, Native950Slayer.taskCount(174, 29351));
        assertEquals(5, Native950Slayer.taskCount(180, 28783));
        assertEquals(5, Native950Slayer.taskCount(174, 29353));
        assertEquals(1, Native950Slayer.taskCount(183, 28783));
        assertEquals(1, Native950Slayer.taskCount(182, 28781));
        assertEquals(1, Native950Slayer.taskCount(180, 1615));
        Native950Slayer.State s = new Native950Slayer.State();
        s.set(180, 9085, 7);
        assertTrue(s.killed(180, 144.84, 5).matched);
        assertEquals(2, s.remaining());
        Native950Slayer.Kill last = s.killed(180, 144.84, 5); // never below zero
        assertTrue(last.completed);
        assertFalse(s.hasTask());
    }

    /** [[Mandrith]] ignores both lists; everyone else honours the block list. */
    @Test public void mandrithIgnoresBlockAndPrefer() {
        Native950SlayerAssets.Master mandrith = Native950SlayerAssets.master(6537), kuradal = Native950SlayerAssets.master(9085);
        assertTrue(Native950Slayer.ignoresLists(mandrith));
        assertFalse(Native950Slayer.ignoresLists(kuradal));
        Native950Slayer.State s = new Native950Slayer.State();
        s.restoreLists(new int[] {46}, new int[0], 0, false);
        assertTrue(Native950Slayer.blockedFor(s, mandrith).isEmpty());
        assertEquals(Collections.singleton(46), Native950Slayer.blockedFor(s, kuradal));
        List<Native950SlayerAssets.Assignment> rows = Native950Slayer.eligible(kuradal, 120, 138,
                Collections.singleton(46), Native950Slayer.blockedFor(s, kuradal));
        assertTrue(rows.isEmpty());
    }

    /** [[Slayer cape]] / [[Slayer master cape]] prices and ids; the master cape choice is 20%. */
    @Test public void capeSaleAndPerk() {
        assertEquals(99000, Native950SlayerCape.PRICE);
        assertEquals(92000, Native950SlayerCape.CHAROS_PRICE);
        assertEquals(120000, Native950SlayerCape.MASTER_PRICE);
        assertEquals(20, Native950SlayerCape.CHOICE_PERCENT);
        assertEquals(31282, Native950SlayerCape.MASTER_CAPE);
        assertEquals(9085, Native950SlayerCape.KURADAL);
    }

    /** [[Slayer mask]] list: 23 masks, wiki Slayer level / kills to upgrade / recharge; tag 121 layout. */
    @Test public void slayerMaskTable() {
        assertEquals(23, Native950SlayerMasks.masks().size());
        Native950SlayerMasks.Mask granite = Native950SlayerMasks.byItem(28692);
        assertEquals(28693, granite.helmId);
        assertEquals(75, granite.slayerLevel);
        assertEquals(800, granite.killsToUpgrade);
        assertEquals(1, granite.rechargeDays);
        assertArrayEquals(new int[] {46}, granite.categories);
        Native950SlayerMasks.Mask white = Native950SlayerMasks.byItem(31098);
        assertEquals(93, white.slayerLevel);
        assertEquals(3, white.rechargeDays);
        assertEquals("wyrm", white.group);
        assertSame(white, Native950SlayerMasks.byItem(31097));
        assertEquals(1, Native950SlayerMasks.byItem(35279).slayerLevel);   // Mask of the Troll
        assertEquals(1000, Native950SlayerMasks.byItem(35281).killsToUpgrade); // Ganodermic
        assertNull(Native950SlayerMasks.byItem(13263));
        assertEquals(121, Native950SlayerMasks.TAG);
        byte[] ok = new byte[Native950SlayerMasks.bytes()]; ok[0] = 1;
        assertTrue(Native950SlayerMasks.validSaved(ok));
        assertFalse(Native950SlayerMasks.validSaved(new byte[] {1, 0, 0}));
        byte[] v2 = ok.clone(); v2[0] = 2;
        assertFalse(Native950SlayerMasks.validSaved(v2));
    }

    /** Fused helmets: every tier's (f) form by cache id (colour k = +3k), caps and the tag-122 layout. */
    @Test public void helmetFusing() {
        assertEquals(30641, Native950SlayerHelmetFusing.fusedOf(15492));
        assertEquals(30671, Native950SlayerHelmetFusing.fusedOf(30656));
        assertEquals(30674, Native950SlayerHelmetFusing.fusedOf(30659));
        assertEquals(30701, Native950SlayerHelmetFusing.fusedOf(30686));
        assertEquals(30731, Native950SlayerHelmetFusing.fusedOf(30716));
        assertEquals(40392, Native950SlayerHelmetFusing.fusedOf(40377));
        assertEquals(40404, Native950SlayerHelmetFusing.fusedOf(40389));
        assertEquals(-1, Native950SlayerHelmetFusing.fusedOf(13263));
        assertTrue(Native950SlayerHelmetFusing.fused(30653));
        assertFalse(Native950SlayerHelmetFusing.fused(30656));
        assertEquals(8, Native950SlayerHelmetFusing.ringCharges(13281));
        assertEquals(1, Native950SlayerHelmetFusing.ringCharges(13288));
        assertEquals(5, Native950SlayerHelmetFusing.ringCharges(15398));
        assertEquals(40, Native950SlayerHelmetFusing.SLAYING_CAP);  // up to 5 rings of slaying
        assertEquals(30, Native950SlayerHelmetFusing.FEROCIOUS_CAP); // six ferocious rings (30 teleports)
        assertTrue(Native950SlayerHelmetFusing.validSaved(new byte[] {1, 0, 0, 0, 8, 0, 0, 0, 5}));
        assertFalse(Native950SlayerHelmetFusing.validSaved(new byte[] {1, 0, 0, 0, 41, 0, 0, 0, 5}));
        assertFalse(Native950SlayerHelmetFusing.validSaved(new byte[] {2, 0, 0, 0, 8, 0, 0, 0, 5}));
        assertTrue(Native950SlayerHelmetCrafting.handlesPair(13281, 15492));
        assertTrue(Native950SlayerHelmetCrafting.handlesPair(30641, 15400));
    }

    /** [[Ominous Fishing Spot]] multilocs and [[Mogre]] requirements. */
    @Test public void mogreSpots() {
        assertEquals(3, Native950SlayerMogres.SPOTS.length);
        assertEquals(32, Native950SlayerMogres.SLAYER_LEVEL);
        assertEquals(150, Native950SlayerMogres.SUPER_DAMAGE_LP);
        assertTrue(Native950SlayerMogres.isSpot(new com.rs.game.WorldObject(10089, 10, 0, 3005, 3117, 0)));
        assertFalse(Native950SlayerMogres.isSpot(new com.rs.game.WorldObject(10089, 10, 0, 3006, 3117, 0)));
        assertTrue(Native950SlayerMogres.acceptsItem(new com.rs.game.WorldObject(10087, 10, 0, 2982, 3113, 0), 6664));
        assertTrue(Native950SlayerMogres.acceptsItem(new com.rs.game.WorldObject(10088, 10, 0, 2996, 3106, 0), 12633));
        assertFalse(Native950SlayerMogres.acceptsItem(new com.rs.game.WorldObject(10088, 10, 0, 2996, 3106, 0), 4161));
    }
}
