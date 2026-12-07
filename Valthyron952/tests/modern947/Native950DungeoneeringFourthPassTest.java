package com.rs.game.player.client;

import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Pure fourth-pass Dungeoneering logic: the wiki floor experience and token formula, the sixty-floor
 * table, the floor-buff cycle that replaced prestige, and the bounded saved state. No cache, no
 * world, no packets.
 */
public final class Native950DungeoneeringFourthPassTest {

    /** Dungeoneering/Winterface: LevelXP = ceil(60 * e^(0.05 * level)), checked against the published rows. */
    @Test public void levelExperienceCurveMatchesEveryPublishedRow() {
        int[][] published = {{1,64},{2,67},{5,78},{10,99},{20,164},{30,269},{40,444},{50,731},
                {60,1206},{70,1987},{80,3276},{90,5402},{99,8471},{100,8905},{110,14682},{120,24206}};
        for (int[] row : published) assertEquals("level " + row[0], row[1], Native950DungeoneeringRewards.levelXp(row[0]));
        assertEquals(Native950DungeoneeringRewards.levelXp(120), Native950DungeoneeringRewards.levelXp(9999));
        assertEquals(Native950DungeoneeringRewards.levelXp(1), Native950DungeoneeringRewards.levelXp(-5));
    }
    @Test public void baseExperienceIsTheFloorHundredsPlusTheLevelCurve() {
        assertEquals(100, Native950DungeoneeringRewards.floorXp(1));
        assertEquals(6000, Native950DungeoneeringRewards.floorXp(60));
        assertEquals(164, Native950DungeoneeringRewards.baseXp(1,1));
        assertEquals(6000 + 24206, Native950DungeoneeringRewards.baseXp(60,120));
    }
    @Test public void floorLevelGateIsTwiceTheFloorMinusOne() {
        assertEquals(1, Native950DungeoneeringRewards.levelForFloor(1));
        assertEquals(21, Native950DungeoneeringRewards.levelForFloor(11));
        assertEquals(69, Native950DungeoneeringRewards.levelForFloor(35));
        assertEquals(119, Native950DungeoneeringRewards.levelForFloor(60));
        for (int floor = 1; floor <= 60; floor++)
            assertEquals(floor, Native950DungeoneeringRewards.highestFloorForLevel(Native950DungeoneeringRewards.levelForFloor(floor)));
        assertEquals(60, Native950DungeoneeringRewards.highestFloorForLevel(120));
        assertEquals(1, Native950DungeoneeringRewards.highestFloorForLevel(0));
    }
    @Test public void floorAndSizeAndComplexityBoundsAreRejectedNotClamped() {
        for (int bad : new int[]{0,-1,61,1000}) {
            assertFalse(Native950DungeoneeringRewards.validFloor(bad));
            try { Native950DungeoneeringRewards.floorXp(bad); fail("accepted floor " + bad); }
            catch (IllegalArgumentException expected) { /* required */ }
        }
        for (int bad : new int[]{-1,3,99}) assertFalse(Native950DungeoneeringRewards.validSize(bad));
        for (int bad : new int[]{-1,2,7}) assertFalse(Native950DungeoneeringRewards.validComplexity(bad));
    }

    /** Size, solo difficulty, bonus rooms, mobs killed and the Floor XP Boost add together. */
    @Test public void additiveModifiersMatchTheWikiPercentages() {
        // Small: +0% size, +75% solo, mobs -10%..+10%, rooms 0..+60%.
        assertEquals(0.75 - 0.10, Native950DungeoneeringRewards.bonusPercent(0,0,0,0,10,0), 1e-9);
        assertEquals(0.75 + 0.10, Native950DungeoneeringRewards.bonusPercent(0,0,0,10,10,0), 1e-9);
        assertEquals(0.75 + 0.10 + 0.60, Native950DungeoneeringRewards.bonusPercent(0,4,4,10,10,0), 1e-9);
        // Medium: +250% size, +150% solo, mobs up to +20%, rooms up to +110%.
        assertEquals(2.50 + 1.50 + 0.20 + 1.10, Native950DungeoneeringRewards.bonusPercent(1,4,4,10,10,0), 1e-9);
        // Large: +500% size, +300% solo, mobs up to +30%, rooms up to +360%.
        assertEquals(5.00 + 3.00 + 0.30 + 3.60, Native950DungeoneeringRewards.bonusPercent(2,4,4,10,10,0), 1e-9);
        // Mobs reach the maximum at 80% of the spawned monsters and never exceed it.
        assertEquals(Native950DungeoneeringRewards.bonusPercent(0,0,0,8,10,0),
                Native950DungeoneeringRewards.bonusPercent(0,0,0,10,10,0), 1e-9);
        // Half the bonus rooms give half the bonus-room percentage.
        assertEquals(0.75 + 0.10 + 0.30, Native950DungeoneeringRewards.bonusPercent(0,2,4,10,10,0), 1e-9);
        // The Floor XP Boost is +25% per stack and caps at +300%.
        assertEquals(0.75 + 0.10 + 0.25, Native950DungeoneeringRewards.bonusPercent(0,0,0,10,10,1), 1e-9);
        assertEquals(0.75 + 0.10 + 3.00, Native950DungeoneeringRewards.bonusPercent(0,0,0,10,10,12), 1e-9);
        assertEquals(Native950DungeoneeringRewards.bonusPercent(0,0,0,10,10,12),
                Native950DungeoneeringRewards.bonusPercent(0,0,0,10,10,500), 1e-9);
    }
    @Test public void complexityAndDeathsAreMultiplicativeAndBounded() {
        assertEquals(0.25, Native950DungeoneeringRewards.complexityFactor(Native950DungeoneeringRewards.COMPLEXITY_LOW), 1e-9);
        assertEquals(1.00, Native950DungeoneeringRewards.complexityFactor(Native950DungeoneeringRewards.COMPLEXITY_HIGH), 1e-9);
        assertEquals(1.00, Native950DungeoneeringRewards.deathFactor(0), 1e-9);
        assertEquals(0.94, Native950DungeoneeringRewards.deathFactor(1), 1e-9);
        assertEquals(0.76, Native950DungeoneeringRewards.deathFactor(4), 1e-9);
        assertEquals(0.76, Native950DungeoneeringRewards.deathFactor(40), 1e-9);
        assertEquals(1.00, Native950DungeoneeringRewards.deathFactor(-3), 1e-9);
        // Current950 scripts3267/3276 apply separate scales; this resolves conflicting main-Wiki algebra.
        assertEquals(-0.81, Native950DungeoneeringRewards.penaltyPercent(Native950DungeoneeringRewards.COMPLEXITY_LOW,4), 1e-9);
        assertEquals(0.19, Native950DungeoneeringRewards.penaltyFactor(Native950DungeoneeringRewards.COMPLEXITY_LOW,4), 1e-9);
        assertEquals(0.25, Native950DungeoneeringRewards.penaltyFactor(Native950DungeoneeringRewards.COMPLEXITY_LOW,0), 1e-9);
        assertEquals(0.76, Native950DungeoneeringRewards.penaltyFactor(Native950DungeoneeringRewards.COMPLEXITY_HIGH,4), 1e-9);
        assertEquals(1.00, Native950DungeoneeringRewards.penaltyFactor(Native950DungeoneeringRewards.COMPLEXITY_HIGH,0), 1e-9);
        // Low complexity and four deaths preserve19% of the total modifier.
        assertEquals((int) Math.floor(164 * 1.85 * 0.19),
                Native950DungeoneeringRewards.finalXp(1,1,0,Native950DungeoneeringRewards.COMPLEXITY_LOW,4,0,0,3,3,0));
    }
    @Test public void tokensAreTwentyPercentOfTheFinalExperienceRoundedDown() {
        assertEquals(200, Native950DungeoneeringRewards.tokens(1000));
        assertEquals(199, Native950DungeoneeringRewards.tokens(999));
        assertEquals(0, Native950DungeoneeringRewards.tokens(4));
        assertEquals(1, Native950DungeoneeringRewards.tokens(5));
        assertEquals(0, Native950DungeoneeringRewards.tokens(0));
        assertEquals(0, Native950DungeoneeringRewards.tokens(-100));
    }
    @Test public void wholeFloorRewardComposesTheDocumentedWorkedExamples() {
        int low = Native950DungeoneeringRewards.COMPLEXITY_LOW, high = Native950DungeoneeringRewards.COMPLEXITY_HIGH;
        // Floor 1, level 1, small, every guardian killed: 164 * 1.85 = 303 at high, a quarter of that at low.
        assertEquals(303, Native950DungeoneeringRewards.finalXp(1,1,0,high,0,0,0,3,3,0));
        assertEquals(75, Native950DungeoneeringRewards.finalXp(1,1,0,low,0,0,0,3,3,0));
        assertEquals(15, Native950DungeoneeringRewards.tokens(Native950DungeoneeringRewards.finalXp(1,1,0,low,0,0,0,3,3,0)));
        // Four deaths remove exactly 24% of the same floor.
        assertEquals((int) Math.floor(164 * 1.85 * 0.76), Native950DungeoneeringRewards.finalXp(1,1,0,high,4,0,0,3,3,0));
        // Large floor 60 at level 120, everything maximal: base 30206 x (1 + 5.00+3.60+3.00+0.30+3.00).
        assertEquals((int) Math.floor(30206 * 15.90), Native950DungeoneeringRewards.finalXp(60,120,2,high,0,4,4,10,10,12));
        assertTrue(Native950DungeoneeringRewards.finalXp(60,120,2,high,0,4,4,10,10,12) > 0);
    }

    /** The sixty-floor table, its themes and the resource dungeon table, loaded from the skill's own files. */
    @Test public void floorTableMatchesTheWikiBands() {
        List<Native950DungeoneeringData.Floor> floors = Native950DungeoneeringData.floors();
        assertEquals(60, floors.size());
        assertEquals(6, Native950DungeoneeringData.themeCount());
        for (Native950DungeoneeringData.Floor f : floors) assertEquals(f.floor * 2 - 1, f.levelRequired);
        assertEquals("Frozen", Native950DungeoneeringData.floor(11).theme);
        assertEquals("Abandoned 1", Native950DungeoneeringData.floor(12).theme);
        assertEquals("Furnished", Native950DungeoneeringData.floor(29).theme);
        assertEquals("Abandoned 2", Native950DungeoneeringData.floor(35).theme);
        assertEquals("Occult", Native950DungeoneeringData.floor(47).theme);
        assertEquals("Warped", Native950DungeoneeringData.floor(60).theme);
        assertFalse(Native950DungeoneeringData.floor(35).members);
        assertTrue(Native950DungeoneeringData.floor(36).members);
        // Dungeoneering floors -> Milestones: 11/17/29/35/47/60 pay 15k/30k/45k/60k/75k/90k tokens once.
        assertEquals(15000, Native950DungeoneeringData.floor(11).themeTokens);
        assertEquals(30000, Native950DungeoneeringData.floor(17).themeTokens);
        assertEquals(45000, Native950DungeoneeringData.floor(29).themeTokens);
        assertEquals(60000, Native950DungeoneeringData.floor(35).themeTokens);
        assertEquals(75000, Native950DungeoneeringData.floor(47).themeTokens);
        assertEquals(90000, Native950DungeoneeringData.floor(60).themeTokens);
    }
    @Test public void resourceDungeonTableTotalsThePublishedOneTimeExperience() {
        List<Native950DungeoneeringData.ResourceDungeon> all = Native950DungeoneeringData.resourceDungeons();
        assertEquals(19, all.size());
        long total = 0;
        for (Native950DungeoneeringData.ResourceDungeon d : all) total += d.oneTimeXp;
        assertEquals(282600L, total);
        Native950DungeoneeringData.ResourceDungeon first = all.get(0);
        assertEquals(0, Native950DungeoneeringData.resourceDungeonIndex(first.objectId,first.x,first.y,first.plane));
        assertEquals(-1, Native950DungeoneeringData.resourceDungeonIndex(first.objectId,first.x + 1,first.y,first.plane));
        assertEquals(-1, Native950DungeoneeringData.resourceDungeonIndex(first.objectId,first.x,first.y,first.plane + 1));
    }
    @Test public void guardianLadderIsDeterministicAndNeverWeakens() {
        int previous = 0;
        for (int floor = 1; floor <= 60; floor++) {
            Native950DungeoneeringData.Monster m = Native950DungeoneeringData.guardianFor(floor);
            assertNotNull(m);
            assertTrue("floor " + floor, m.combatLevel >= previous);
            previous = m.combatLevel;
            assertSame(m, Native950DungeoneeringData.guardianFor(floor));
        }
        assertTrue(Native950DungeoneeringData.guardianFor(60).combatLevel > Native950DungeoneeringData.guardianFor(1).combatLevel);
    }

    /** Dungeoneering Remastered: five buffs in order, one per ticked floor, reset at full progress. */
    @Test public void floorBuffsCycleInTheDocumentedOrder() {
        Native950DungeoneeringProgress progress = new Native950DungeoneeringProgress();
        assertEquals(1, progress.highestUnlocked());
        assertEquals(0, progress.currentProgress());
        assertFalse(progress.highComplexityUnlocked());
        for (int i = 0; i < 5; i++) {
            Native950DungeoneeringProgress.Completion completion = progress.complete(progress.highestUnlocked(), 120);
            assertEquals("buff " + i, i, completion.buffAwarded);
            assertFalse(completion.reset);
        }
        assertTrue(progress.highComplexityUnlocked());
        assertEquals(5, progress.currentProgress());
        assertEquals(1, progress.largeFloorXpStacks());
        for (int slot = 0; slot < Native950DungeoneeringProgress.BUFF_COUNT; slot++) assertEquals(1, progress.buffStacks(slot));
        for (int i = 0; i < 5; i++) progress.complete(progress.highestUnlocked(), 120);
        assertEquals(10, progress.currentProgress());
        assertEquals(2, progress.largeFloorXpStacks());
    }
    @Test public void progressResetsWhenEveryAvailableFloorIsTicked() {
        Native950DungeoneeringProgress progress = new Native950DungeoneeringProgress();
        // At Dungeoneering level 1 only floor 1 is available, so one completion fills the counter.
        Native950DungeoneeringProgress.Completion completion = progress.complete(1, 1);
        assertEquals(1, completion.tickedFloor);
        assertTrue(completion.reset);
        assertEquals(0, progress.currentProgress());
        assertEquals(0, progress.buffsAwarded());
        assertEquals(2, progress.highestUnlocked());
    }
    @Test public void repeatingAFloorTicksTheLowestUntickedFloorOfTheSameTheme() {
        Native950DungeoneeringProgress progress = new Native950DungeoneeringProgress();
        for (int floor = 1; floor <= 5; floor++) progress.complete(floor, 120);
        assertTrue(progress.ticked(1) && progress.ticked(5));
        assertFalse(progress.ticked(6));
        Native950DungeoneeringProgress.Completion repeat = progress.complete(1, 120);
        assertEquals("repeating floor 1 must tick the lowest unticked Frozen floor", 6, repeat.tickedFloor);
        // Five buffs have already been awarded, so the cycle has wrapped back to the first.
        assertEquals(Native950DungeoneeringProgress.BUFF_DEATH_PENALTY, repeat.buffAwarded);
        // That sixth tick also equals the six floors the player has available, so it resets as documented.
        assertTrue(repeat.reset);
        assertEquals(0, progress.currentProgress());
        assertEquals(0, progress.largeFloorXpStacks());
    }
    @Test public void aThemeWithNoUntickedFloorsAwardsNoBuff() {
        Native950DungeoneeringProgress progress = new Native950DungeoneeringProgress();
        for (int floor = 1; floor <= 11; floor++) progress.complete(floor, 120); // every Frozen floor
        int before = progress.buffsAwarded();
        Native950DungeoneeringProgress.Completion completion = progress.complete(3, 120);
        assertEquals(0, completion.tickedFloor);
        assertEquals(-1, completion.buffAwarded);
        assertEquals(before, progress.buffsAwarded());
    }
    @Test public void themeCompletionTokenBonusIsPaidExactlyOnce() {
        Native950DungeoneeringProgress progress = new Native950DungeoneeringProgress();
        int frozen = 0;
        for (int floor = 1; floor <= 11; floor++) frozen += progress.complete(floor, 120).themeTokens;
        assertEquals(15000, frozen);
        assertEquals(0, progress.complete(5, 120).themeTokens);
        int abandoned = 0;
        for (int floor = 12; floor <= 17; floor++) abandoned += progress.complete(floor, 120).themeTokens;
        assertEquals(30000, abandoned);
    }
    /** All six published milestones, including Occult (floor 47) and Warped (floor 60). */
    @Test public void everyThemeMilestoneIsPaidOnceOnItsFinalFloor() {
        Native950DungeoneeringProgress progress = new Native950DungeoneeringProgress();
        int total = 0;
        int[] paidOn = new int[7];
        for (int floor = 1; floor <= 60; floor++) {
            int tokens = progress.complete(floor, 120).themeTokens;
            if (tokens > 0) { total += tokens; paidOn[Native950DungeoneeringData.floor(floor).themeIndex] = floor; }
        }
        assertEquals(15000 + 30000 + 45000 + 60000 + 75000 + 90000, total);
        assertArrayEquals(new int[]{11,17,29,35,47,60,0}, paidOn);
    }
    @Test public void floorSelectionHonoursBothTheLevelGateAndTheUnlockOrder() {
        Native950DungeoneeringProgress progress = new Native950DungeoneeringProgress();
        assertEquals(1, progress.selectableFloors(120));
        assertTrue(progress.canSelect(1,120));
        assertFalse(progress.canSelect(2,120));
        progress.complete(1,120);
        assertEquals(2, progress.selectableFloors(120));
        assertTrue(progress.canSelect(2,120));
        assertFalse(progress.canSelect(3,120));
        assertEquals(1, progress.selectableFloors(1)); // the level gate still wins
        assertFalse(progress.canSelect(2,1));
        assertFalse(progress.canSelect(0,120));
        assertFalse(progress.canSelect(61,120));
    }
    @Test public void resourceDungeonMaskClaimsEachEntranceOnce() {
        Native950DungeoneeringProgress progress = new Native950DungeoneeringProgress();
        assertFalse(progress.resourceDungeonClaimed(0));
        assertTrue(progress.claimResourceDungeon(0));
        assertFalse(progress.claimResourceDungeon(0));
        assertTrue(progress.resourceDungeonClaimed(0));
        assertFalse(progress.resourceDungeonClaimed(1));
        assertFalse(progress.claimResourceDungeon(-1));
        assertFalse(progress.claimResourceDungeon(32));
    }
    @Test public void savedProgressRoundTripsAndRejectsEveryOutOfRangeField() {
        Native950DungeoneeringProgress progress = new Native950DungeoneeringProgress();
        for (int floor = 1; floor <= 13; floor++) progress.complete(floor, 120);
        progress.claimResourceDungeon(3);
        progress.rememberSelection(7, Native950DungeoneeringRewards.COMPLEXITY_LOW, Native950DungeoneeringRewards.LARGE);
        int[] snapshot = progress.snapshot();
        assertEquals(Native950DungeoneeringProgress.SNAPSHOT_LENGTH, snapshot.length);
        Native950DungeoneeringProgress restored = new Native950DungeoneeringProgress();
        restored.restore(snapshot);
        assertArrayEquals(snapshot, restored.snapshot());
        assertEquals(progress.highestUnlocked(), restored.highestUnlocked());
        assertEquals(progress.currentProgress(), restored.currentProgress());
        assertEquals(progress.floorTicks(), restored.floorTicks());
        assertTrue(restored.resourceDungeonClaimed(3));
        assertEquals(7, restored.lastFloor());
        assertEquals(Native950DungeoneeringRewards.LARGE, restored.lastSize());
        int[][] corruptions = {{0,61},{0,0},{3,61},{4,2},{7,0},{7,61},{8,2},{9,3},{5,1 << 6},{6,1 << 19}};
        for (int[] corruption : corruptions) {
            int[] bad = snapshot.clone();
            bad[corruption[0]] = corruption[1];
            try { Native950DungeoneeringProgress.validateSnapshot(bad); fail("accepted field " + corruption[0] + "=" + corruption[1]); }
            catch (IllegalArgumentException expected) { /* required */ }
        }
        int[] wrongLength = new int[Native950DungeoneeringProgress.SNAPSHOT_LENGTH - 1];
        try { Native950DungeoneeringProgress.validateSnapshot(wrongLength); fail("accepted a short snapshot"); }
        catch (IllegalArgumentException expected) { /* required */ }
        assertEquals(0, Native950DungeoneeringProgress.validateSnapshot(new int[0]).length);
        assertEquals(0, Native950DungeoneeringProgress.validateSnapshot(null).length);
    }
}
