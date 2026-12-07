package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;

/** SKILLS11 slayer (28 Sep 2026): pure table/formula cover for the wiki pass; no cache. */
public final class Native950SlayerSkills11Test {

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

    /** RS3 wiki {{Infobox Monster}} values (Bucket infobox_monster, 28 Sep 2026). */
    @Test public void newCombatRowsCarryTheWikiInfoboxValues() {
        row(941, 4500, 297, 45, 1, 45, 45, false, "Green dragon#1");
        row(1631, 4050, 375, 15, 1, 1, 25, false, "Rock slug");
        row(9467, 8500, 643, 67, 67, 67, 67, false, "Jungle strykewyrm");
        row(9463, 25000, 729, 76, 76, 76, 76, false, "Ice strykewyrm");
        row(20630, 30000, 1788, 85, 85, 85, 80, false, "Lava strykewyrm");
        row(8349, 20000, 950, 85, 85, 85, 70, true, "Tormented demon#Standard");
        row(21812, 22500, 1310, 91, 91, 91, 85, true, "Wyvern");
        row(24172, 60000, 1745, 95, 95, 95, 95, true, "Hydrix dragon");
        row(32221, 7050, 860, 48, 1, 1, 50, false, "Beastmaster's hound");
        row(28781, 39000, 1415, 85, 1, 1, 85, true, "Abyssal beast");
        row(23696, 35000, 1324, 92, 92, 92, 92, false, "Nightmare");
        // APPROX: the engine stores life points in tens (wiki 32,812 and 20,125).
        assertEquals(32810, Native950NativeCombatRows.row(21135).lifePoints);
        assertEquals(20120, Native950NativeCombatRows.row(22001).lifePoints);
        // Elvarg is a quest encounter: deliberately no generic row.
        assertNull(Native950NativeCombatRows.row(742));
    }

    @Test public void refreshedMonsterTableCarriesWikiSlayerXpAndLevels() {
        double[][] rows = {{1604, 60, 109.4}, {941, 1, 68.6}, {1591, 1, 245}, {9467, 73, 249.8}, {9465, 77, 376.6},
                {9463, 93, 693.2}, {20630, 94, 1896.8}, {24172, 101, 4768.8}, {32221, 43, 118.8}, {1612, 15, 29.2}, {1610, 75, 197.4}};
        for (double[] r : rows) {
            Native950SlayerAssets.Monster m = Native950SlayerAssets.monster((int) r[0]);
            assertNotNull("monster " + (int) r[0], m);
            assertEquals("level " + (int) r[0], (int) r[1], m.slayerLevel);
            assertEquals("xp " + (int) r[0], r[2], m.baseXp(), 1e-9);
        }
    }

    /** [[Slayer Rewards]] (Template:Slayer Rewards stock). */
    @Test public void rewardPricesMatchTheWikiStock() {
        assertEquals(50, Native950SlayerRewards.Learn.AQUANITES.cost);
        assertEquals(50, Native950SlayerRewards.Learn.MUSPAH.cost);
        assertEquals(50, Native950SlayerRewards.Learn.NIHIL.cost);
        assertEquals(50, Native950SlayerRewards.Learn.GLACORS.cost);
        assertEquals(50, Native950SlayerRewards.Learn.TORMENTED.cost);
        assertEquals(50, Native950SlayerRewards.Learn.NIGHTMARE.cost);
        assertEquals(300, Native950SlayerRewards.Learn.RING_CRAFTING.cost);
        assertEquals(400, Native950SlayerRewards.Learn.QUICK_BLOWS.cost);
        assertEquals(400, Native950SlayerRewards.Learn.HELM_CRAFTING.cost);
        assertEquals(500, Native950SlayerRewards.Learn.FUSE_RINGS.cost);
        assertEquals(2000, Native950SlayerRewards.Learn.ICE_WYRM.cost);
        assertEquals(100, Native950SlayerRewards.Learn.FEROCIOUS.cost);
        assertEquals(78, Native950SlayerRewards.Learn.AQUANITES.slayerLevel);
        assertEquals(76, Native950SlayerRewards.Learn.MUSPAH.slayerLevel);
        assertEquals(93, Native950SlayerRewards.Learn.ICE_WYRM.slayerLevel);
        assertEquals(35, Native950SlayerRewards.Buy.BROAD_ARROWS.cost);
        assertEquals(35, Native950SlayerRewards.Buy.BROAD_BOLTS.cost);
        assertEquals(35, Native950SlayerRewards.Buy.DART_RUNES.cost);
        assertEquals(75, Native950SlayerRewards.Buy.RING_OF_SLAYING.cost);
        assertEquals(20, Native950SlayerRewards.Buy.USHABTI.cost);
        assertArrayEquals(new int[] {100, 400, 600, 1000}, Native950SlayerRewards.UPGRADE_COST);
        int[][] bundles = {{1, 50}, {4, 50}, {5, 100}, {15, 150}, {25, 200}, {34, 200}, {35, 250}, {99, 250}};
        for (int[] b : bundles) assertEquals("bundle at " + b[0], b[1], Native950SlayerRewards.bundle(b[0]));
        assertEquals(30, Native950Slayer.CANCEL_COST); assertEquals(100, Native950Slayer.BLOCK_COST);
        assertEquals(100, Native950Slayer.PREFER_COST); assertEquals(30, Native950Slayer.EXTEND_COST);
        assertEquals(400, Native950Slayer.XP_COST);
        assertEquals(10, Native950SlayerRewards.TAG / 12); // 120, inside the SKILLS11 slayer range 120-124
        assertTrue(Native950SlayerRewards.validSaved(new byte[] {1, 0, 0, 0, 0, 0, 0, 0, 1}));
        assertFalse(Native950SlayerRewards.validSaved(new byte[] {1, 0}));
    }

    @Test public void helmetTiersAndUpgradeLine() {
        assertEquals(0, Native950SlayerHelmet.tier("Slayer helmet"));
        assertEquals(1, Native950SlayerHelmet.tier("Full slayer helmet"));
        assertEquals(1, Native950SlayerHelmet.tier("Full slayer helmet (f)"));
        assertEquals(2, Native950SlayerHelmet.tier("Reinforced slayer helmet"));
        assertEquals(3, Native950SlayerHelmet.tier("Strong slayer helmet (f)"));
        assertEquals(4, Native950SlayerHelmet.tier("Mighty slayer helmet"));
        assertEquals(5, Native950SlayerHelmet.tier("Corrupted slayer helmet"));
        assertEquals(-1, Native950SlayerHelmet.tier("Masked earmuffs"));
        assertArrayEquals(new double[] {1.125, 1.125, 1.13, 1.135, 1.14, 1.145}, Native950SlayerHelmet.ACCURACY, 0);
        assertArrayEquals(new double[] {1.075, 1.075, 1.08, 1.085, 1.09, 1.095}, Native950SlayerHelmet.DAMAGE, 0);
        assertEquals(30656, Native950SlayerRewards.upgradeOf(15492));
        assertEquals(30686, Native950SlayerRewards.upgradeOf(30656));
        assertEquals(30716, Native950SlayerRewards.upgradeOf(30686));
        assertEquals(40377, Native950SlayerRewards.upgradeOf(30716));
        assertEquals(30671, Native950SlayerRewards.upgradeOf(30641));
        assertEquals(-1, Native950SlayerRewards.upgradeOf(40377));
        assertTrue(Native950SlayerHelmetCrafting.handlesPair(4551, 8921));
        assertTrue(Native950SlayerHelmetCrafting.handlesPair(15488, 13263));
        assertFalse(Native950SlayerHelmetCrafting.handlesPair(8901, 4551)); // a charged black mask is not a part
    }

    @Test public void assignmentRequirementsAndTaskCreditFollowTheWikiModules() {
        // Module:Slayer assignments/Kuradal: aquanites "toggled on for a cost of 50", ice strykewyrms fire cape/technique.
        assertEquals("AQUANITES", Native950SlayerRequirements.row(9085, 95).unlock);
        assertEquals("ICE_WYRM", Native950SlayerRequirements.row(9085, 105).unlock);
        assertEquals("MUSPAH", Native950SlayerRequirements.row(26558, 119).unlock);
        assertTrue(Native950SlayerRequirements.row(9085, 119).quests.contains("Fate of the Gods"));
        assertNull("Sumona's aquanites need no toggle", Native950SlayerRequirements.row(7780, 95));
        // "What Lies Below or partial completion of Desert Treasure" is any-of.
        assertTrue(Native950SlayerRequirements.row(1598, 49).anyOf);
        assertTrue(Native950SlayerRequirements.size() > 200);
        // Wiki |slayercat=: onyx dragons (family 139) count for Mandrith's "Onyx dragons" (137).
        assertTrue(Native950SlayerTaskCredit.credits(137, 24171));
        assertTrue(Native950SlayerTaskCredit.credits(138, 24172));
        assertTrue(Native950SlayerTaskCredit.credits(177, 9463));
        assertTrue(Native950SlayerTaskCredit.tasksFor(28781).contains(182));
        assertFalse(Native950SlayerTaskCredit.credits(137, 24172));
        // Mounds count as their wyrm.
        assertEquals(9463, Native950SlayerStrykewyrms.combatForm(9462));
        assertEquals(20630, Native950SlayerStrykewyrms.combatForm(2417));
        assertEquals(41, Native950SlayerStrykewyrms.combatForm(41));
        assertEquals(3347, Native950SlayerStrykewyrms.combatForm(3345)); // Fungi -> mutated zygomite (Pick)
    }

    @Test public void ringOfSlayingOptionsMatchTheCacheAndWiki() {
        assertTrue(Native950SlayerTeleports.handlesItem(13281, "Rub"));
        assertTrue(Native950SlayerTeleports.handlesItem(13288, "Rub"));
        assertFalse(Native950SlayerTeleports.handlesItem(13289, "Rub"));
        assertTrue(Native950SlayerTeleports.handlesWorn(13281, "Morytania Slayer Tower"));
        assertTrue(Native950SlayerTeleports.handlesWorn(9786, "Teleport"));
        assertTrue(Native950SlayerTeleports.handlesItem(9787, "Activate"));
        assertEquals(3420, Native950SlayerTeleports.RING_TILES[1].getX());
        assertEquals(3525, Native950SlayerTeleports.RING_TILES[1].getY());
    }
}
