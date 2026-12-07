package com.rs.game.player.client;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

/**
 * Pure-logic cover for the fourth-pass Woodcutting tables and the current wiki success mechanic.
 * Nothing here opens the cache: the TSV tables and the integer formula must be correct on their own.
 */
public class Native950WoodcuttingTablesTest {

    /** reports/woodcutting-audit.md section D3, recomputed from Module:SkillUtils. */
    @Test public void wikiSuccessFormulaMatchesEveryPublishedFixture() {
        int[][] rows = {
            {640000, 31250, 100, 1, 640000}, {640000, 31250, 100, 99, 2000000},
            {320000, 31250, 200, 10, 573673}, {160000, 31250, 300, 20, 451836},
            {150000, 31250, 420, 30, 635241}, {125000, 31250, 525, 40, 720961},
            {160000, 31250, 630, 50, 1204500}, {95000, 31250, 800, 60, 974415},
            {70000, 18500, 800, 68, 498052}, {60000, 31250, 800, 75, 703239},
            {30000, 31250, 910, 80, 411020}, {90000, 15000, 910, 90, 660879},
            {25000, 31250, 1300, 99, 546875}, {25000, 31250, 1320, 106, 581628},
            {32000, 31250, 1320, 110, 764190},
        };
        for (int[] row : rows)
            assertEquals("chance " + row[0] + " level " + row[3], row[4],
                    Native950WoodcuttingRates.roll(row[0], row[1], row[2], row[3]));
    }

    @Test public void theLowHighPairFollowsTheWikiTierIncrement() {
        assertEquals(640000, Native950WoodcuttingRates.low(640000, 100));
        assertEquals(2000000, Native950WoodcuttingRates.high(640000, 31250, 100));
        assertEquals(480000, Native950WoodcuttingRates.low(320000, 200));
        assertEquals(1500000, Native950WoodcuttingRates.high(320000, 31250, 200));
        // Power below the bronze baseline never lowers the roll.
        assertEquals(Native950WoodcuttingRates.low(320000, 100), Native950WoodcuttingRates.low(320000, 0));
    }

    @Test public void probabilityIsBoundedAndRisesWithLevelAndPower() {
        for (Native950WoodcuttingTables.Family family : Native950WoodcuttingTables.families())
            for (int level : new int[]{-5, 0, 1, 50, 99, 106, 120, 500})
                for (int power : new int[]{-1, 100, 630, 1320, 100000}) {
                    double chance = Native950WoodcuttingRates.chance(family.chance10000, family.ratio10000, power, level);
                    assertTrue(family.name + " probability out of range: " + chance, chance > 0.0 && chance <= 1.0);
                }
        Native950WoodcuttingTables.Family yew = Native950WoodcuttingTables.family("yew");
        assertTrue(Native950WoodcuttingRates.roll(yew.chance10000, yew.ratio10000, 800, 99)
                > Native950WoodcuttingRates.roll(yew.chance10000, yew.ratio10000, 800, 70));
        assertTrue(Native950WoodcuttingRates.roll(yew.chance10000, yew.ratio10000, 1300, 80)
                > Native950WoodcuttingRates.roll(yew.chance10000, yew.ratio10000, 100, 80));
        assertTrue(Native950WoodcuttingRates.chance(Native950WoodcuttingTables.family("magic").chance10000, 31250, 630, 80)
                < Native950WoodcuttingRates.chance(Native950WoodcuttingTables.family("tree").chance10000, 31250, 630, 80));
    }

    /** Level, XP and produce for every family the wiki documents for ordinary training. */
    @Test public void familyLevelsAndExperienceMatchTheWiki() {
        Object[][] rows = {
            {"tree", 1, 250, 640000, 31250, 1511}, {"achey", 1, 250, 640000, 31250, 2862},
            {"oak", 10, 375, 320000, 31250, 1521}, {"willow", 20, 675, 160000, 31250, 1519},
            {"teak", 30, 850, 150000, 31250, 6333}, {"creeping_ivy", 35, 1625, 70000, 18500, -1},
            {"maple", 40, 1000, 125000, 31250, 1517}, {"hollow", 45, 825, 120000, 31250, -1},
            {"acadia", 50, 800, 160000, 31250, 40285}, {"arctic_pine", 54, 1450, 80000, 31250, 10810},
            {"eucalyptus", 58, 1650, 70000, 31250, 12581}, {"mahogany", 60, 1250, 95000, 31250, 6332},
            {"choking_ivy", 68, 3325, 70000, 18500, -1}, {"yew", 70, 1875, 60000, 31250, 1515},
            {"magic", 80, 3650, 30000, 31250, 1513}, {"elder", 90, 4250, 25000, 31250, 29556},
            {"crystal", 94, 3500, 70000, 18500, -1},
            {"bamboo", 90, 2025, 90000, 15000, 37770}, {"eternal_magic", 100, 6350, 32000, 31250, 58250},
            // SKILLS15: Jungle Tree (normal-tree equivalent), Fenmoor chima moss 62/86, chimera tree 72/195, Fenn ivy 103/410.
            {"jungle_tree", 1, 250, 640000, 31250, 1511}, {"chima_moss", 62, 860, 70000, 18500, 63892},
            {"chimera", 72, 1950, 60000, 31250, 1511}, {"fenn_ivy", 103, 4100, 70000, 18500, -1},
            {"blisterwood", 76, 2650, 40000, 31250, 21600}, {"bloodwood", 85, 3200, 120000, 31250, 24121},
            {"idol_light", 81, 3150, 40000, 31250, -1}, {"idol_medium", 81, 3150, 40000, 31250, -1},
            {"idol_dense", 81, 3150, 40000, 31250, -1}, {"overgrown_idol", 81, 3150, 40000, 31250, -1},
            {"branching_crystal", 80, 1600, 70000, 31250, 35442},
        };
        assertEquals(rows.length, Native950WoodcuttingTables.families().size());
        for (Object[] row : rows) {
            Native950WoodcuttingTables.Family family = Native950WoodcuttingTables.family((String) row[0]);
            assertNotNull((String) row[0], family);
            assertEquals(row[0] + " level", ((Integer) row[1]).intValue(), family.level);
            assertEquals(row[0] + " xp", ((Integer) row[2]).intValue(), family.xp10);
            assertEquals(row[0] + " chance", ((Integer) row[3]).intValue(), family.chance10000);
            assertEquals(row[0] + " ratio", ((Integer) row[4]).intValue(), family.ratio10000);
            assertEquals(row[0] + " log", ((Integer) row[5]).intValue(), family.logId);
        }
        assertEquals(4, Native950WoodcuttingRates.ATTEMPT_TICKS);
    }

    @Test public void everyLocRowNamesAKnownFamilyAndAMatchingStump() {
        List<Native950WoodcuttingTables.Tree> trees = Native950WoodcuttingTables.trees();
        assertTrue("loc table looks truncated: " + trees.size(), trees.size() > 200);
        for (Native950WoodcuttingTables.Tree tree : trees) {
            assertNotNull("loc " + tree.objectId, tree.family());
            assertTrue("loc " + tree.objectId + " id", tree.objectId > 0);
            assertTrue("loc " + tree.objectId + " stump", tree.stumpId == -1 || tree.stumpId > 0);
            assertSame(tree, Native950WoodcuttingTables.tree(tree.objectId));
        }
        assertEquals("oak", Native950WoodcuttingTables.tree(38731).familyName);
        assertEquals(38741, Native950WoodcuttingTables.tree(38731).stumpId);
        assertEquals(9037, Native950WoodcuttingTables.tree(9036).stumpId);
        assertEquals(54766, Native950WoodcuttingTables.tree(51843).stumpId);
        assertEquals(38759, Native950WoodcuttingTables.tree(38755).stumpId);
        assertEquals(131908, Native950WoodcuttingTables.tree(131907).stumpId);
        assertEquals("elder", Native950WoodcuttingTables.tree(87508).familyName);
    }

    @Test public void everyElderParentDrivesOneVarbitAndTwoChildren() {
        // SKILLS15: + the Woodcutters' Grove elder (parent 125533, fort varbit 52992 forms 3 full / 4 branchless; Elder tree "Tier 3 of the Grove").
        assertEquals(11, Native950WoodcuttingTables.elders().size());
        Native950WoodcuttingTables.Elder grove = Native950WoodcuttingTables.elder(125533);
        assertEquals(52992, grove.varbit); assertEquals(125584, grove.fullId); assertEquals(125585, grove.depletedId);
        assertEquals(3, grove.fullValue); assertEquals(4, grove.depletedValue); assertEquals(10897, grove.varp);
        int varbit = 20594;
        for (Native950WoodcuttingTables.Elder elder : Native950WoodcuttingTables.elders()) {
            if (elder == grove) continue;
            assertEquals(varbit++, elder.varbit);
            assertEquals(87508, elder.fullId);
            assertEquals(87509, elder.depletedId);
        }
        assertNotNull(Native950WoodcuttingTables.elder(87528));
        assertNull(Native950WoodcuttingTables.elder(87508));
    }

    /** Item params 771/485 and the level-106 proficiency step. */
    @Test public void hatchetTiersCoverEveryLevelBandAndOrderByPower() {
        int[][] rows = {{1351,1,100},{1349,10,200},{1353,20,300},{1361,25,350},{1355,30,420},{1357,40,525},
                {1359,50,630},{58073,60,770},{6739,60,800},{13661,60,800},{58075,70,880},{32645,70,910},
                {58077,80,990},{54890,80,1070},{58079,90,1150},{58244,90,1185},{58081,100,1265},{58247,100,1300},
                {21340,1,100},{10491,30,420},{63871,100,1300},{14108,50,630},{29663,50,630},{14100,50,630},{29655,50,630}};
        assertEquals(rows.length, Native950WoodcuttingTables.hatchets().size());
        for (int[] row : rows) {
            Native950WoodcuttingTables.Hatchet hatchet = Native950WoodcuttingTables.hatchet(row[0]);
            assertNotNull("hatchet " + row[0], hatchet);
            assertEquals("hatchet " + row[0] + " level", row[1], hatchet.level);
            assertEquals("hatchet " + row[0] + " power", row[2], hatchet.power);
            // SKILLS15: the blessed hatchet chops like bronze (Woodcutting Mechanics: "equivalent to a bronze hatchet").
            assertEquals("hatchet " + row[0] + " base power", row[0] == 10491 ? 100 : row[2], hatchet.power(hatchet.level));
        }
        assertEquals(1320, Native950WoodcuttingTables.hatchet(63871).power(106));
        assertEquals(1285, Native950WoodcuttingTables.hatchet(58081).power(106));
        assertEquals(1265, Native950WoodcuttingTables.hatchet(58081).power(105));
        assertEquals(1320, Native950WoodcuttingTables.hatchet(58247).power(110));
        assertEquals(800, Native950WoodcuttingTables.hatchet(6739).power(120));
        int previous = 0;
        for (Native950WoodcuttingTables.Hatchet hatchet : Native950WoodcuttingTables.hatchets()) {
            assertTrue("hatchet order", hatchet.effectivePower >= previous);
            previous = hatchet.effectivePower;
        }
        assertFalse("the inferno adze is not beltable", Native950WoodcuttingTables.hatchet(13661).beltable);
        assertTrue(Native950WoodcuttingTables.hatchet(58247).beltable);
    }

    @Test public void birdsNestTablesNormaliseAndPickDeterministically() {
        assertEquals(1000, Native950WoodcuttingTables.weightTotal(Native950WoodcuttingTables.nestTypes()));
        assertEquals(1000, Native950WoodcuttingTables.weightTotal(Native950WoodcuttingTables.nestSeeds()));
        assertEquals(100, Native950WoodcuttingTables.weightTotal(Native950WoodcuttingTables.nestRings()));
        assertEquals(5073, Native950WoodcuttingItems.pickNestType(0));
        assertEquals(5073, Native950WoodcuttingItems.pickNestType(634));
        assertEquals(5074, Native950WoodcuttingItems.pickNestType(635));
        assertEquals(5074, Native950WoodcuttingItems.pickNestType(959));
        assertEquals(5070, Native950WoodcuttingItems.pickNestType(960));
        assertEquals(5072, Native950WoodcuttingItems.pickNestType(999));
        assertEquals(5073, Native950WoodcuttingItems.pickNestType(1000));
        assertEquals(5312, Native950WoodcuttingTables.pick(Native950WoodcuttingTables.nestSeeds(), 0).itemId);
        assertEquals(5317, Native950WoodcuttingTables.pick(Native950WoodcuttingTables.nestSeeds(), 999).itemId);
        assertEquals(1635, Native950WoodcuttingTables.pick(Native950WoodcuttingTables.nestRings(), 0).itemId);
        assertEquals(1643, Native950WoodcuttingTables.pick(Native950WoodcuttingTables.nestRings(), 99).itemId);
        // Searching a nest always leaves an empty nest behind.
        for (int nest : new int[]{5073, 5074, 5070, 5071, 5072})
            assertEquals(5075, Native950WoodcuttingItems.contents(nest, 11)[1].getId());
        assertEquals(5076, Native950WoodcuttingItems.contents(5070, 3)[0].getId());
        assertNull(Native950WoodcuttingItems.contents(1511, 3));
        assertEquals(256, Native950WoodcuttingItems.NEST_DENOMINATOR);
        assertEquals(120, Native950WoodcuttingItems.NEST_GROUND_SECONDS);
    }

    @Test public void woodBoxCapacityFollowsTheWikiMilestones() {
        int[][] rows = {{54895,1,10,70},{54897,10,20,80},{54899,20,30,90},{54901,30,40,100},{54903,40,50,110},
                {54905,50,60,120},{54907,60,70,130},{54909,70,80,140},{54911,80,90,150},{54913,90,100,160},
                {58253,100,110,170}};
        assertEquals(rows.length, Native950WoodcuttingTables.boxes().size());
        for (int[] row : rows) {
            Native950WoodcuttingTables.Box box = Native950WoodcuttingTables.box(row[0]);
            assertNotNull("box " + row[0], box);
            assertEquals(row[1], box.level);
            assertEquals(row[2], box.maxTreeLevel);
            assertEquals(row[3], box.baseCapacity);
            assertEquals(row[3], box.capacity(1));
            assertEquals(row[3] + 110, box.capacity(110));
            assertEquals(row[3] + 110, box.maximumCapacity());
        }
        Native950WoodcuttingTables.Box basic = Native950WoodcuttingTables.box(54895);
        assertEquals(80, basic.capacity(5));
        assertEquals(80, basic.capacity(14));
        assertEquals(90, basic.capacity(15));
        assertEquals(170, basic.capacity(99));
    }

    @Test public void woodBoxesOnlyAcceptTheirOwnTreeLevelsAndNests() {
        Native950WoodcuttingTables.Box oak = Native950WoodcuttingTables.box(54897);
        assertTrue(Native950WoodcuttingItems.storable(oak, 1511));
        assertTrue(Native950WoodcuttingItems.storable(oak, 1521));
        // Item param 8836 is the NEXT tier's level, so it is an exclusive ceiling: the oak box
        // (8836 = 20) stops at oak logs and refuses willow (level 20), exactly as
        // Template:Wood box types lists it.
        assertFalse(Native950WoodcuttingItems.storable(oak, 1519));
        assertFalse(Native950WoodcuttingItems.storable(oak, 6333));
        // The two multi-log rows of that table pin the reading down: the acadia box (8836 = 60)
        // holds acadia 50, arctic pine 54 and eucalyptus 58 but not mahogany 60, and the yew box
        // (8836 = 80) holds yew 70 and blisterwood 76 but not magic 80.
        Native950WoodcuttingTables.Box acadia = Native950WoodcuttingTables.box(54905);
        assertTrue(Native950WoodcuttingItems.storable(acadia, 40285));
        assertTrue(Native950WoodcuttingItems.storable(acadia, 10810));
        assertTrue(Native950WoodcuttingItems.storable(acadia, 12581));
        assertFalse(Native950WoodcuttingItems.storable(acadia, 6332));
        Native950WoodcuttingTables.Box yew = Native950WoodcuttingTables.box(54909);
        assertTrue(Native950WoodcuttingItems.storable(yew, 1515));
        assertFalse(Native950WoodcuttingItems.storable(yew, 1513));
        assertFalse(Native950WoodcuttingItems.storable(oak, 1513));
        assertTrue(Native950WoodcuttingItems.storable(oak, 5073));
        assertTrue(Native950WoodcuttingItems.storable(oak, 5075));
        assertFalse(Native950WoodcuttingItems.storable(oak, 995));
        assertTrue(Native950WoodcuttingItems.storable(Native950WoodcuttingTables.box(58253), 58250));
        assertFalse(Native950WoodcuttingItems.storable(null, 1511));
    }

    /** The version-5 save block must refuse anything it could not have written. */
    @Test public void savedWoodBoxContentsAreBounded() {
        int[] valid = {54897, 2, 1511, 5, 1521, 80};
        assertArrayEquals(valid, Native950WoodcuttingItems.validateSnapshot(valid));
        assertArrayEquals(new int[0], Native950WoodcuttingItems.validateSnapshot(null));
        int[][] invalid = {
            {54896, 1, 1511, 1},        // unknown box
            {54897, 1, 6333, 1},        // log above the box's tree level
            {54897, 1, 1511, 0},        // empty row
            {54897, 1, 1511, 100000},   // above the maximum capacity
            {54897, 2, 1511, 1},        // truncated
            {54897, 0},                 // no types
            {54899, 1, 1519, 1, 54897, 1, 1511, 1}, // boxes out of order
            {54897, 2, 1521, 1, 1511, 1},           // items out of order
        };
        for (int[] row : invalid) {
            try {
                Native950WoodcuttingItems.validateSnapshot(row);
                fail("accepted invalid saved wood box state " + java.util.Arrays.toString(row));
            } catch (IllegalArgumentException expected) { /* required */ }
        }
    }
}
