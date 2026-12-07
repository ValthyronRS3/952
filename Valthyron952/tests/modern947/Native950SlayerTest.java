package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.actions.slayer.SlayerMasterData;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

/** Pure-logic cover for the fourth-pass Slayer tables: no cache and no packets. */
public final class Native950SlayerTest {
    @Rule public final TemporaryFolder temporary = new TemporaryFolder();

    private static final int TURAEL = 8461, SPRIA = 8462, VANNAKA = 1597, MAZCHNA = 8464,
            CHAELDAR = 1598, SUMONA = 7780, DURADEL = 8466, KURADAL = 9085, MORVRAN = 20112, LANIAKEA = 26558;
    private static final int BIRDS = 5, COWS = 6, WOLVES = 9, ZOMBIES = 10, SKELETONS = 11, TROLLS = 18,
            TUROTH = 36, BANSHEES = 38, CRAWLING_HANDS = 39, BASILISKS = 43, COCKATRICE = 44, KURASK = 45,
            GARGOYLES = 46, DUST_DEVILS = 49, ROCKSLUGS = 51, CAVE_BUGS = 63, DESERT_LIZARDS = 68,
            CAVE_CRAWLERS = 37,
            GELATINOUS = 111;

    @Test public void currentMasterMenusWithSpacesAndHyphensRemainStrictlyVerified() {
        com.rs.cache.loaders.NPCDefinitions d = com.rs.cache.loaders.NPCDefinitions.decodeStrict947(8461,new byte[]{0},null);
        d.name="Turael";d.models=new int[]{130884};d.size=1;
        for(String option:new String[]{"Talk to","Talk-to","Get task","Get-task","Assignment"}) {
            d.menuOptions=new String[]{option,null,null,null,null};
            assertTrue(option,Native950Slayer.verifiedMaster(8461,d));
        }
        d.menuOptions=new String[]{"Talk to",null,"Get task","Trade","Rewards"};
        d.transformTo=new int[]{8461};assertFalse(Native950Slayer.verifiedMaster(8461,d));d.transformTo=null;
        d.name="Fake Turael";assertFalse(Native950Slayer.verifiedMaster(8461,d));d.name="Turael";
        d.menuOptions[1]="Attack";assertFalse(Native950Slayer.verifiedMaster(8461,d));
        d.menuOptions=new String[]{"Trade",null,null,null,null};assertFalse(Native950Slayer.verifiedMaster(8461,d));
        assertFalse(Native950Slayer.isTalkOption("Talk to someone"));assertFalse(Native950Slayer.isAssignmentOption("Get reward"));
        // The Raptor ships disabled, so nothing may route to him. npccombat (round 6): Jacquelyn 27734 is
        // enabled - the pinned Lumbridge wiki table places her, which is her 950 identity - so she is the
        // retail free-to-play master again (RS3 wiki Jacquelyn; 1 point per task).
        assertNotNull(Native950Slayer.master(27734));assertNull(Native950Slayer.master(13955));
        assertEquals(1, Native950Slayer.master(27734).pointsPerTask);
        assertNotNull(Native950Slayer.master(SPRIA));assertNotNull(Native950Slayer.master(LANIAKEA));
    }

    @Test public void retailMasterRosterCarriesTheWikiRequirementsAndPointRates() {
        // [[Template:Slayer masters table]] and [[Slayer points]].
        assertMaster(TURAEL, 0, 0, 0);
        assertMaster(VANNAKA, 30, 0, 2);
        assertMaster(MAZCHNA, 50, 0, 4);
        assertMaster(CHAELDAR, 75, 0, 10);
        assertMaster(SUMONA, 90, 35, 12);
        assertMaster(DURADEL, 100, 50, 15);
        assertMaster(KURADAL, 110, 75, 18);
        assertMaster(MORVRAN, 120, 85, 20);
        assertMaster(LANIAKEA, 120, 90, 22);
        Native950SlayerAssets.Master mazchna = Native950Slayer.master(MAZCHNA);
        assertEquals(0, mazchna.points(4));
        assertEquals(4, mazchna.points(5));
        assertEquals(20, mazchna.points(10));
        assertEquals(60, mazchna.points(50));
        assertEquals(4, mazchna.points(51));
        Native950SlayerAssets.Master vannaka = Native950Slayer.master(VANNAKA);
        assertEquals(2, vannaka.points(5));
        assertEquals(10, vannaka.points(20));
        assertEquals(30, vannaka.points(100));
        assertTrue(Native950Slayer.master(TURAEL).novice());
        assertTrue(Native950Slayer.master(SPRIA).novice());
        assertEquals(0, Native950Slayer.master(TURAEL).points(50));
        // The legacy 910 enum is corrected to match (A2-A6).
        assertEquals(50, SlayerMasterData.MAZCHNA.getCombatRequirement());
        assertEquals(4, SlayerMasterData.MAZCHNA.getPointsPerTask());
        assertEquals(30, SlayerMasterData.VANNAKA.getCombatRequirement());
        assertEquals(2, SlayerMasterData.VANNAKA.getPointsPerTask());
        assertEquals(60, SlayerMasterData.MAZCHNA.get50thTaskPoints());
    }
    private static void assertMaster(int npcId, int combat, int slayer, int points) {
        Native950SlayerAssets.Master master = Native950Slayer.master(npcId);
        assertNotNull("master " + npcId, master);
        assertEquals(combat, master.combatRequirement);
        assertEquals(slayer, master.slayerRequirement);
        assertEquals(points, master.pointsPerTask);
    }

    @Test public void cacheCategoryTableAndMonsterRowsMatchTheAuditedValues() {
        // Current cache enum 1563 adds Sanguine werewolves and Ravenous strigoi.
        assertEquals(183, Native950SlayerAssets.categories().size());
        assertEquals("Banshees", Native950SlayerAssets.categoryName(BANSHEES));
        assertEquals("Rockslugs", Native950SlayerAssets.categoryName(ROCKSLUGS));
        assertEquals("TzHaar", Native950SlayerAssets.categoryName(101));
        assertEquals("Monkeys", Native950SlayerAssets.categoryName(1));
        assertNull(Native950SlayerAssets.categoryName(107));
        // Cache category (param 50) and RS3 {{Infobox Monster}} slaylvl/slayxp per id.
        assertMonster(1612, BANSHEES, 15, 29.2);
        assertMonster(1623, TUROTH, 55, 70.8);
        assertMonster(1611, TUROTH, 55, 10.0);
        assertMonster(1610, GARGOYLES, 75, 197.4);
        assertMonster(1620, COCKATRICE, 25, 23.4);
        assertMonster(1616, BASILISKS, 40, 79.6);
        assertMonster(2804, DESERT_LIZARDS, 22, 21.6);
        assertMonster(1624, DUST_DEVILS, 65, 192.8);
        assertMonster(1608, KURASK, 70, 115.0);
        assertMonster(1637, 50, 52, 93.2);
        assertMonster(1615, 42, 85, 277.2);
        assertMonster(6276, 90, 63, 229.0);
        assertMonster(81, COWS, 1, 19.4);
        assertMonster(41, BIRDS, 1, 19.4);
        // A non-assignable NPC carries no Slayer category at all.
        assertNull(Native950SlayerAssets.monster(1));
        assertEquals(0.0, Native950SlayerAssets.baseXp(1), 0.0);
        assertEquals(0, Native950SlayerAssets.slayerLevel(1));
    }
    private static void assertMonster(int npcId, int category, int level, double baseXp) {
        Native950SlayerAssets.Monster monster = Native950SlayerAssets.monster(npcId);
        assertNotNull("npc " + npcId, monster);
        assertEquals("category " + npcId, category, monster.categoryId);
        assertEquals("level " + npcId, level, monster.slayerLevel);
        // The wiki values are tenths and reach Skills.addXp unrounded.
        assertEquals("xp " + npcId, baseXp, monster.baseXp(), 1.0E-9);
    }

    @Test public void everyTableRowStaysInsideItsRetailBoundsAndPointsToAKnownCategory() {
        int rows = 0;
        for (Native950SlayerAssets.Master master : Native950SlayerAssets.masters().values()) {
            for (Native950SlayerAssets.Assignment row : Native950SlayerAssets.assignments(master.npcId)) {
                rows++;
                assertTrue(row.weight > 0);
                assertTrue(row.minAmount >= 1 && row.minAmount <= row.maxAmount);
                assertTrue(row.maxAmount <= Native950SlayerAssets.MAX_AMOUNT);
                assertTrue(row.slayerRequirement >= 0 && row.slayerRequirement <= 120);
                assertTrue(Native950SlayerAssets.isCategory(row.categoryId));
            }
        }
        assertTrue("assignment rows " + rows, rows > 400);
        for (Native950SlayerAssets.Monster monster : Native950SlayerAssets.monsters().values()) {
            assertTrue(monster.slayerLevel >= 1 && monster.slayerLevel <= 120);
            assertTrue(monster.baseXpTimes10 >= 0);
            assertTrue(Native950SlayerAssets.isCategory(monster.categoryId));
        }
        assertEquals(7, Native950SlayerAssets.assignments(TURAEL).size());
        assertEquals(26, Native950SlayerAssets.assignments(VANNAKA).size());
        assertEquals(37, Native950SlayerAssets.assignments(MAZCHNA).size());
    }

    @Test public void noviceAssignmentsUseRetailWeightsCountsAndOnlyPopulatedFamilies() {
        Set<Integer> populated = categories(BIRDS, COWS, WOLVES, TROLLS);
        List<Native950SlayerAssets.Assignment> eligible =
                Native950Slayer.eligible(Native950Slayer.master(TURAEL), 1, 3, populated, null);
        // Wolves need combat 8; at combat 3 only Birds, Cows and Trolls remain.
        assertEquals(Arrays.asList(BIRDS, COWS, TROLLS), ids(eligible));
        for (int weightOffset = 0; weightOffset < 30; weightOffset++) {
            Native950Slayer.State state = new Native950Slayer.State();
            final int value = weightOffset;
            final int[] calls = {0};
            assertTrue(Native950Slayer.assign(state, Native950Slayer.master(TURAEL), 1, 3, populated,
                    bound -> calls[0]++ == 0 ? value : 0));
            int expected = weightOffset < 10 ? BIRDS : weightOffset < 20 ? COWS : TROLLS;
            assertEquals(expected, state.categoryId());
            // [[Module:Slayer assignments/Turael]]: Birds 10-20, Cows 10-25, Trolls 10-20.
            assertEquals(10, state.remaining());
            assertEquals(state.remaining(), state.initialAmount());
            assertEquals(TURAEL, state.masterNpcId());
        }
        // A Turael roll never exceeds the retail maximum of 25.
        for (int seed = 0; seed < 40; seed++) {
            Native950Slayer.State state = new Native950Slayer.State();
            final int value = seed;
            assertTrue(Native950Slayer.assign(state, Native950Slayer.master(TURAEL), 1, 3, populated,
                    bound -> value % bound));
            assertTrue("amount " + state.remaining(), state.remaining() >= 10 && state.remaining() <= 25);
        }
    }

    @Test public void noUnloadedTasksNoBypassedRequirementsAndNoBlockedAssignments() {
        assertTrue(Native950Slayer.eligible(Native950Slayer.master(TURAEL), 120, 152, categories(), null).isEmpty());
        // Mazchna needs combat 50, Sumona Slayer 35.
        assertTrue(Native950Slayer.eligible(Native950Slayer.master(MAZCHNA), 120, 49, categories(CAVE_CRAWLERS), null).isEmpty());
        assertTrue(Native950Slayer.eligible(Native950Slayer.master(SUMONA), 34, 152, categories(CAVE_CRAWLERS), null).isEmpty());
        // Cave bugs need Slayer 7 ([[Module:Slayer assignments/Turael]]).
        assertTrue(Native950Slayer.eligible(Native950Slayer.master(TURAEL), 6, 152, categories(CAVE_BUGS), null).isEmpty());
        assertEquals(Collections.singletonList(CAVE_BUGS),
                ids(Native950Slayer.eligible(Native950Slayer.master(TURAEL), 7, 152, categories(CAVE_BUGS), null)));
        // A blocked family is never rolled.
        assertTrue(Native950Slayer.eligible(Native950Slayer.master(TURAEL), 7, 152,
                categories(CAVE_BUGS), categories(CAVE_BUGS)).isEmpty());
        Native950Slayer.State state = new Native950Slayer.State();
        assertFalse(Native950Slayer.assign(state, Native950Slayer.master(TURAEL), 1, 3, categories(),
                bound -> {fail("No random draw without candidates");return 0;}));
        assertFalse(state.hasTask());
        // The 12 families the third pass suppressed are ordinary assignments again (A21).
        for (int category : new int[]{BANSHEES, BASILISKS, COCKATRICE, DESERT_LIZARDS, DUST_DEVILS,
                GARGOYLES, KURASK, TUROTH, GELATINOUS, ROCKSLUGS}) {
            boolean offered = false;
            for (Native950SlayerAssets.Master master : Native950SlayerAssets.masters().values())
                if (master.enabled && Native950SlayerAssets.assignment(master.npcId, category) != null) offered = true;
            assertTrue("category " + category, offered);
        }
    }

    @Test public void preferredFamiliesWinTheSecondRollAndActiveTasksAreNeverRerolled() {
        Set<Integer> populated = categories(BIRDS, COWS, TROLLS);
        Native950Slayer.State state = new Native950Slayer.State();
        state.restoreLists(new int[0], new int[]{TROLLS}, 0, false);
        // First roll lands on Birds, the silent second roll lands on the preferred Trolls.
        final int[] calls = {0};
        assertTrue(Native950Slayer.assign(state, Native950Slayer.master(TURAEL), 1, 3, populated,
                bound -> calls[0]++ == 0 ? 0 : (calls[0] == 2 ? 25 : 0)));
        assertEquals(TROLLS, state.categoryId());
        Map<String,Integer> before = snapshot(state);
        assertFalse(Native950Slayer.assign(state, Native950Slayer.master(MAZCHNA), 120, 152,
                categories(CAVE_CRAWLERS), bound -> 0));
        assertEquals(before, snapshot(state));
    }

    @Test public void killsAreCreditedByCacheCategoryWithTheWikiBaseExperience() {
        Native950Slayer.State state = task(TURAEL, BIRDS, 3, 0, 0, 0);
        assertFalse(state.killed(COWS, 19.4).matched);
        assertFalse(state.killed(BIRDS, -1).matched);
        assertEquals(3, state.remaining());
        Native950Slayer.Kill kill = state.killed(BIRDS, 19.4);
        assertTrue(kill.matched); assertFalse(kill.completed); assertEquals(19.4, kill.baseXp, 1.0E-9);
        assertEquals(2, state.remaining());
        assertTrue(state.killed(BIRDS, 19.4).matched);
        kill = state.killed(BIRDS, 19.4);
        assertTrue(kill.completed); assertEquals(0, kill.points); assertEquals(1, state.completed());
        assertEquals(0, state.streak()); assertFalse(state.hasTask());
        assertFalse(state.killed(BIRDS, 19.4).matched);
        assertEquals(1, state.completed());
        // Regression for A13: the dead "Mighty turoth" alias is gone; every cache id in the family
        // credits the task because the match is by category, not by English name.
        assertEquals(TUROTH, Native950SlayerAssets.monster(1611).categoryId);
        assertEquals(TUROTH, Native950SlayerAssets.monster(1623).categoryId);
        assertEquals(TUROTH, Native950SlayerAssets.monster(1626).categoryId);
        Native950Slayer.State turoth = task(MAZCHNA, TUROTH, 3, 0, 0, 0);
        assertTrue(turoth.killed(TUROTH, Native950SlayerAssets.baseXp(1611)).matched);
        assertTrue(turoth.killed(TUROTH, Native950SlayerAssets.baseXp(1623)).matched);
        assertEquals(1, turoth.remaining());
        // The cache still names the family "Rockslugs", which the module spells "Rock slugs".
        assertNotNull(Native950SlayerAssets.assignment(MAZCHNA, ROCKSLUGS));
    }

    @Test public void pointWarmupAndTenthFiftiethMilestonesFollowTheWikiRates() {
        for (int prior : new int[] {0, 4, 9, 49}) {
            Native950Slayer.State state = task(MAZCHNA, CAVE_CRAWLERS, 1, prior, prior, 100);
            Native950Slayer.Kill kill = state.killed(CAVE_CRAWLERS, 24);
            int expected = prior == 49 ? 60 : prior == 9 ? 20 : prior < 4 ? 0 : 4;
            assertTrue(kill.completed); assertEquals(expected, kill.points);
            assertEquals(100 + expected, state.points()); assertEquals(prior + 1, state.streak());
            assertEquals(prior + 1, state.completed());
        }
        Native950Slayer.State turael = task(TURAEL, COWS, 1, 9, 9, 100);
        assertEquals(0, turael.killed(COWS, 19).points);
        assertEquals(9, turael.streak()); assertEquals(10, turael.completed()); assertEquals(100, turael.points());
    }

    @Test public void pointsSaturateAtTheRetailSixtyFourThousandCap() {
        Native950Slayer.State state = task(MAZCHNA, CAVE_CRAWLERS, 1, 9, 9, Native950SlayerAssets.POINT_CAP - 1);
        // A task completed at 63,999 still pays, but the balance stops at the cap.
        assertEquals(1, state.killed(CAVE_CRAWLERS, 24).points);
        assertEquals(Native950SlayerAssets.POINT_CAP, state.points());
        Native950Slayer.State full = task(MAZCHNA, CAVE_CRAWLERS, 1, 9, 9, Native950SlayerAssets.POINT_CAP);
        assertEquals(0, full.killed(CAVE_CRAWLERS, 24).points);
        assertEquals(Native950SlayerAssets.POINT_CAP, full.points());
    }

    @Test public void rewardShopSpendsOnlyWhatThePlayerCanAffordAndRespectsTheSlotCap() {
        Native950Slayer.State poor = task(MAZCHNA, CAVE_CRAWLERS, 40, 6, 6, 29);
        assertFalse(poor.cancelForPoints());
        assertEquals(29, poor.points()); assertTrue(poor.hasTask());
        Native950Slayer.State rich = task(MAZCHNA, CAVE_CRAWLERS, 40, 6, 6, 300);
        assertTrue(rich.cancelForPoints());
        assertEquals(270, rich.points()); assertFalse(rich.hasTask()); assertEquals(6, rich.streak());
        // Block costs 100, clears the task and fills one of eight slots.
        Native950Slayer.State blocker = task(MAZCHNA, CAVE_CRAWLERS, 40, 6, 6, 100);
        assertEquals(Native950Slayer.State.LIST_OK, blocker.blockCurrent());
        assertEquals(0, blocker.points()); assertFalse(blocker.hasTask());
        assertTrue(blocker.blockedSet().contains(CAVE_CRAWLERS));
        Native950Slayer.State full = task(MAZCHNA, CAVE_CRAWLERS, 40, 6, 6, 1000);
        full.restoreLists(new int[]{BIRDS, COWS, WOLVES, TROLLS, TUROTH, BANSHEES, CRAWLING_HANDS, SKELETONS},
                new int[0], 40, false);
        assertEquals(Native950Slayer.State.LIST_FULL, full.blockCurrent());
        assertEquals(1000, full.points());
        // Prefer costs 100 and keeps the task.
        Native950Slayer.State prefer = task(MAZCHNA, CAVE_CRAWLERS, 40, 6, 6, 100);
        assertEquals(Native950Slayer.State.LIST_OK, prefer.preferCurrent());
        assertEquals(0, prefer.points()); assertTrue(prefer.hasTask());
        assertEquals(Native950Slayer.State.LIST_DUPLICATE, prefer.preferCurrent());
        Native950Slayer.State broke = task(MAZCHNA, CAVE_CRAWLERS, 40, 6, 6, 99);
        assertEquals(Native950Slayer.State.LIST_POOR, broke.preferCurrent());
        assertEquals(Native950Slayer.State.LIST_POOR, broke.blockCurrent());
        assertEquals(99, broke.points()); assertTrue(broke.hasTask());
        // Extend adds exactly 20% of the initial amount, once ([[Slayer Rewards]]).
        Native950Slayer.State extend = task(MAZCHNA, CAVE_CRAWLERS, 40, 6, 6, 100);
        assertEquals(8, extend.extendCurrent());
        assertEquals(48, extend.remaining()); assertEquals(70, extend.points()); assertTrue(extend.extended());
        assertEquals(Native950Slayer.State.LIST_DUPLICATE, extend.extendCurrent());
        assertEquals(48, extend.remaining());
    }

    @Test public void purchasedExperienceScalesWithSlayerLevelUpToTenThousand() {
        // [[Slayer Rewards]] Slayer XP reward breakdown.
        assertEquals(250, Native950Slayer.purchasedExperience(1));
        assertEquals(250, Native950Slayer.purchasedExperience(6));
        assertEquals(290, Native950Slayer.purchasedExperience(7));
        assertEquals(357, Native950Slayer.purchasedExperience(8));
        assertEquals(1076, Native950Slayer.purchasedExperience(15));
        assertEquals(5964, Native950Slayer.purchasedExperience(30));
        assertEquals(9026, Native950Slayer.purchasedExperience(34));
        assertEquals(10000, Native950Slayer.purchasedExperience(35));
        assertEquals(10000, Native950Slayer.purchasedExperience(99));
        assertEquals(10000, Native950Slayer.purchasedExperience(120));
        assertEquals(250, Native950Slayer.purchasedExperience(0));
    }

    @Test public void malformedActiveTupleClearsTogetherWhileCountersAreBounded() {
        Native950Slayer.State state = task(MAZCHNA, CAVE_CRAWLERS, 40, 12, 8, 25);
        Map<String,Integer> settings = snapshot(state);
        settings.put(Native950Slayer.REMAINING, 9000);
        state.restore(settings); assertFalse(state.hasTask()); assertEquals(0, state.remaining());
        assertEquals(12, state.completed()); assertEquals(25, state.points());
        // Mazchna does not assign Gelatinous abominations, so the tuple is rejected.
        settings.put(Native950Slayer.REMAINING, 40);
        settings.put(Native950Slayer.TASK, GELATINOUS);
        state.restore(settings); assertFalse(state.hasTask());
        settings.put(Native950Slayer.TASK, -1); settings.put(Native950Slayer.POINTS, -1);
        settings.put(Native950Slayer.COMPLETED, 3); settings.put(Native950Slayer.STREAK, 99);
        state.restore(settings); assertFalse(state.hasTask()); assertEquals(0, state.points()); assertEquals(3, state.streak());
        settings.put(Native950Slayer.POINTS, Integer.MAX_VALUE);
        state.restore(settings); assertEquals(Native950SlayerAssets.POINT_CAP, state.points());
        state.restore(null); assertFalse(state.hasTask()); assertEquals(0, state.completed());
        // An old save holding a String.hashCode task code is not a category id and clears cleanly.
        Map<String,Integer> legacy = new LinkedHashMap<>();
        legacy.put(Native950Slayer.TASK, "GOBLINS".hashCode() & Integer.MAX_VALUE);
        legacy.put(Native950Slayer.MASTER, TURAEL); legacy.put(Native950Slayer.REMAINING, 20);
        legacy.put(Native950Slayer.COMPLETED, 5); legacy.put(Native950Slayer.STREAK, 2);
        legacy.put(Native950Slayer.POINTS, 40);
        state.restore(legacy);
        assertFalse(state.hasTask()); assertEquals(5, state.completed()); assertEquals(40, state.points());
    }

    @Test public void slayerListsRejectUnknownCategoriesDuplicatesAndOverlongPayloads() {
        Native950Slayer.State state = task(MAZCHNA, CAVE_CRAWLERS, 40, 6, 6, 0);
        state.restoreLists(new int[]{BANSHEES, 64000, BANSHEES, 107}, new int[]{TUROTH}, 40, true);
        assertEquals(Collections.singleton(BANSHEES), state.blockedSet());
        assertEquals(Collections.singleton(TUROTH), state.preferredSet());
        assertEquals(40, state.initialAmount()); assertTrue(state.extended());
        assertArrayEquals(new int[]{BANSHEES}, state.blockedIds());
        try {
            Native950SlayerProgress.validateCategories(new int[]{1,2,3,4,5,6,7,8,9});
            fail("Nine blocked categories must be rejected");
        } catch (IllegalArgumentException expected) { /* bounded */ }
        try {
            Native950SlayerProgress.validateAmount(Native950SlayerAssets.MAX_AMOUNT + 1);
            fail("Oversized initial amount must be rejected");
        } catch (IllegalArgumentException expected) { /* bounded */ }
        assertArrayEquals(new int[]{BANSHEES}, Native950SlayerProgress.validateCategories(new int[]{BANSHEES, 107}));
    }

    @Test public void nativeAttackRequirementsUseThePerNpcWikiLevelAndNeverLoosenTheLegacyGate() {
        assertEquals(1,Native950Slayer.requiredLevel(12353,"Goblin"));
        assertEquals(15,Native950Slayer.requiredLevel(1612,"Banshee"));
        assertEquals(40,Native950Slayer.requiredLevel(1616,"Basilisk"));
        assertEquals(75,Native950Slayer.requiredLevel(1610,"Gargoyle"));
        assertEquals(63,Native950Slayer.requiredLevel(6276,"Spiritual ranger"));
        assertEquals(55,Native950Slayer.requiredLevel(1623,"Turoth"));
        assertEquals(85,Native950Slayer.requiredLevel(1615,"Abyssal demon"));
        // Ids the original 22-entry switch gated stay gated at least as hard.
        assertEquals(101,Native950Slayer.requiredLevel(24172,"Hydrix dragon"));
        assertEquals(1,Native950Slayer.requiredLevel(999999,"Unknown creature"));
    }

    @Test public void protectiveAndFinishingGearRowsCoverTheRetailFamilies() {
        assertGear(BANSHEES, 4166, 13263);
        assertGear(DUST_DEVILS, 4164, 13263);
        assertGear(BASILISKS, 4156, -1);
        assertGear(COCKATRICE, 4156, -1);
        assertFalse("mirror shield has no Slayer helmet substitute",
                contains(Native950SlayerAssets.gear(BASILISKS).protective, 13263));
        Native950SlayerAssets.Gear gargoyle = Native950SlayerAssets.gear(GARGOYLES);
        assertEquals(0, gargoyle.protective.length);
        assertTrue(contains(gargoyle.finishing, 4162));
        Native950SlayerAssets.Gear lizard = Native950SlayerAssets.gear(DESERT_LIZARDS);
        assertTrue(contains(lizard.finishing, 6696) && contains(lizard.finishing, 34961));
        assertNull(Native950SlayerAssets.gear(COWS));
        assertNull(Native950SlayerAssets.gear(ZOMBIES));
    }
    private static void assertGear(int category, int required, int substitute) {
        Native950SlayerAssets.Gear gear = Native950SlayerAssets.gear(category);
        assertNotNull("gear " + category, gear);
        assertTrue(contains(gear.protective, required));
        if (substitute > 0) assertTrue(contains(gear.protective, substitute));
        assertFalse(gear.message.isEmpty());
    }
    private static boolean contains(int[] values, int value) {
        for (int candidate : values) if (candidate == value) return true;
        return false;
    }

    @Test public void persistentRemainingRewardsAndListsRoundTripThroughPlayerBinderAndSaveStore() throws Exception {
        EmbeddedChannel channel1 = new EmbeddedChannel(), channel2 = new EmbeddedChannel();
        try {
            Player player = Player.createNative950("slayerprobe", new WorldTile(3217,3258,0), channel1);
            int[] ids = new int[28]; Arrays.fill(ids, -1);
            Native950Save base = new Native950Save("slayerprobe",3217,3258,0,ids,new int[28],new int[0],new int[0]);
            Native950Save before = Native950PlayerBinder.capture(player,base,1234L);
            player.getNative950Slayer().restore(snapshot(task(MAZCHNA,CAVE_CRAWLERS,40,9,4,437)));
            player.getNative950Slayer().restoreLists(new int[]{BANSHEES,TUROTH},new int[]{GARGOYLES},40,false);
            player.getNative950Slayer().killed(CAVE_CRAWLERS,24);
            Native950Save after = Native950PlayerBinder.capture(player,base,1234L);
            assertEquals(java.util.EnumSet.of(Native950Save.Section.SETTINGS,Native950Save.Section.SKILL_PROGRESS),
                    after.changedSections(before));
            assertArrayEquals(before.inventoryIds(),after.inventoryIds()); assertArrayEquals(before.bankIds(),after.bankIds());
            Native950SaveStore store = new Native950SaveStore(temporary.newFolder("profiles").toPath());
            store.save(after);
            Player restored = Player.createNative950("slayerprobe",new WorldTile(3217,3258,0),channel2);
            Native950PlayerBinder.restore(restored,store.load("slayerprobe"));
            assertEquals(39,restored.getNative950Slayer().remaining());
            assertEquals(437,restored.getNative950Slayer().points());
            assertEquals(new HashSet<>(Arrays.asList(BANSHEES,TUROTH)),restored.getNative950Slayer().blockedSet());
            assertEquals(Collections.singleton(GARGOYLES),restored.getNative950Slayer().preferredSet());
            assertEquals(snapshot(player.getNative950Slayer()),snapshot(restored.getNative950Slayer()));
            restored.applyNativeSettings(Collections.<String,Integer>emptyMap());
            assertFalse(restored.getNative950Slayer().hasTask()); assertEquals(0,restored.getNative950Slayer().points());
        } finally {channel1.finishAndReleaseAll();channel2.finishAndReleaseAll();}
    }

    @Test public void skillProgressStillDecodesEveryOlderSchemaVersion() throws Exception {
        Native950SkillProgress fifth = new Native950SkillProgress(new int[128],new int[64],
                Collections.<Native950Farming.Plot>emptyList(),0,0,false,new int[2],0,new boolean[12],new int[2],
                new int[0],Native950SkillProgress.V5.create()
                        .slayerLists(new int[]{BANSHEES},new int[]{TUROTH},40,true));
        byte[] encoded = fifth.encode();
        assertEquals(5, ((encoded[0]&255)<<24)|((encoded[1]&255)<<16)|((encoded[2]&255)<<8)|(encoded[3]&255));
        Native950SkillProgress round = Native950SkillProgress.decode(
                new java.io.DataInputStream(new java.io.ByteArrayInputStream(encoded)));
        assertArrayEquals(new int[]{BANSHEES}, round.slayerBlocked());
        assertArrayEquals(new int[]{TUROTH}, round.slayerPreferred());
        assertEquals(40, round.slayerInitialAmount());
        assertTrue(round.slayerExtended());
        assertEquals(fifth, round);
        // Version4 payloads (no Slayer block) still decode, with empty lists.
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        java.io.DataOutputStream out = new java.io.DataOutputStream(bytes);
        out.writeInt(4);
        for (int i = 0; i < 128 + 64 + 2; i++) out.writeInt(0);
        out.writeInt(0); out.writeInt(0); out.writeBoolean(false); out.writeInt(0);
        out.writeByte(0); out.writeShort(0); out.writeInt(0); out.writeInt(0);
        out.writeShort(0);
        out.flush();
        Native950SkillProgress legacy = Native950SkillProgress.decode(
                new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray())));
        assertEquals(0, legacy.slayerBlocked().length);
        assertEquals(0, legacy.slayerPreferred().length);
        assertEquals(0, legacy.slayerInitialAmount());
        assertFalse(legacy.slayerExtended());
    }

    static Native950Slayer.State task(int masterNpcId,int categoryId,int remaining,int completed,int streak,int points) {
        Map<String,Integer> settings = new LinkedHashMap<>();
        settings.put(Native950Slayer.TASK, categoryId);settings.put(Native950Slayer.MASTER,masterNpcId);
        settings.put(Native950Slayer.REMAINING,remaining);settings.put(Native950Slayer.COMPLETED,completed);
        settings.put(Native950Slayer.STREAK,streak);settings.put(Native950Slayer.POINTS,points);
        Native950Slayer.State state = new Native950Slayer.State();state.restore(settings);assertTrue(state.hasTask());return state;
    }
    static Map<String,Integer> snapshot(Native950Slayer.State state) {
        Map<String,Integer> settings = new LinkedHashMap<>();state.writeSettings(settings);return settings;
    }
    private static Set<Integer> categories(int... ids) {
        Set<Integer> result = new HashSet<>();
        for (int id : ids) result.add(id);
        return result;
    }
    private static List<Integer> ids(List<Native950SlayerAssets.Assignment> rows) {
        List<Integer> result = new java.util.ArrayList<>();
        for (Native950SlayerAssets.Assignment row : rows) result.add(row.categoryId);
        return result;
    }
}
