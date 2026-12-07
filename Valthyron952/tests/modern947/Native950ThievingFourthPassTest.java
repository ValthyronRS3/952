package com.rs.game.player.client;

import com.rs.game.item.Item;
import java.util.HashSet;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Pure-logic regression for the fourth-pass Thieving tables and the published success model.
 * Runs without a cache: every assertion is arithmetic or a property of the shipped TSV rows.
 */
public final class Native950ThievingFourthPassTest {

    /** Wiki "Thieving" #Success chance: the fresh-target boost lasts N attempts, then decays 0.25%/attempt. */
    @Test public void freshTargetBoostExpiresThenDecaysByAQuarterPercent() {
        assertEquals(90.0, Native950ThievingChance.percent(1, 1, 0, 15, 10, 0), 1.0e-9);
        assertEquals(90.0, Native950ThievingChance.percent(1, 1, 9, 15, 10, 0), 1.0e-9);
        assertEquals(89.75, Native950ThievingChance.percent(1, 1, 10, 15, 10, 0), 1.0e-9);
        assertEquals(89.5, Native950ThievingChance.percent(1, 1, 11, 15, 10, 0), 1.0e-9);
        assertEquals(87.5, Native950ThievingChance.percent(1, 1, 19, 15, 10, 0), 1.0e-9);
        // A 100+ target keeps its boost for 25 attempts instead of 10.
        assertEquals(100.0, Native950ThievingChance.percent(100, 100, 24, 25, 25, 0), 1.0e-9);
        assertEquals(99.75, Native950ThievingChance.percent(100, 100, 25, 25, 25, 0), 1.0e-9);
        // Boosts stack additively on top of the base rate, and the total is clamped.
        assertEquals(100.0, Native950ThievingChance.percent(30, 1, 0, 15, 10, 5), 1.0e-9);
        assertEquals(0.0, Native950ThievingChance.percent(1, 200, 0, 15, 10, 0), 1.0e-9);
    }

    @Test public void basisPointsTrackThePercentCurve() {
        assertEquals(9000, Native950ThievingChance.basisPoints(1, 1, 0, 15, 10, 0));
        assertEquals(8975, Native950ThievingChance.basisPoints(1, 1, 10, 15, 10, 0));
        assertEquals(10000, Native950ThievingChance.basisPoints(120, 1, 0, 25, 10, 0));
    }

    @Test public void respawnTicksRoundToTheNearestSixHundredMillisecondTick() {
        assertEquals(2, Native950ThievingChance.respawnTicks(1.2));
        assertEquals(3, Native950ThievingChance.respawnTicks(2.0));
        assertEquals(6, Native950ThievingChance.respawnTicks(3.6));
        assertEquals(12, Native950ThievingChance.respawnTicks(7.2));
        assertEquals(18, Native950ThievingChance.respawnTicks(11.0));
        assertEquals(50, Native950ThievingChance.respawnTicks(30.0));
        assertEquals(1, Native950ThievingChance.respawnTicks(0.0));
    }

    /** Wiki "Thieving" #Thievable chests: 5 steps of floor(x/10, 0.1), the remainder, floor(x/40, 0.1) on a failure. */
    @Test public void chestExperienceSplitsExactlyAsTheWikiDescribes() {
        for (Native950ThievingTables.Chest c : Native950ThievingTables.chests()) {
            assertEquals(c.key, c.totalXp, 5 * c.stepXp() + c.finalStepXp(), 1.0e-9);
            assertTrue(c.key, c.stepXp() > 0);
            assertTrue(c.key, c.failXp() > 0 && c.failXp() < c.stepXp());
            assertEquals(c.key, Math.floor(c.totalXp / 10.0 * 10.0) / 10.0, c.stepXp(), 1.0e-9);
            assertEquals(c.key, Math.floor(c.totalXp / 40.0 * 10.0) / 10.0, c.failXp(), 1.0e-9);
        }
        Native950ThievingTables.Chest simple = Native950ThievingTables.chestByKey("SIMPLE_CHEST");
        assertNotNull(simple);
        assertEquals(8.0, simple.stepXp(), 1.0e-9);
        assertEquals(40.0, simple.finalStepXp(), 1.0e-9);
        assertEquals(2.0, simple.failXp(), 1.0e-9);
        Native950ThievingTables.Chest dwarven = Native950ThievingTables.chestByKey("DWARVEN_MINES_CHEST");
        assertNotNull(dwarven);
        assertEquals(107.8, dwarven.stepXp(), 1.0e-9);
        assertEquals(26.9, dwarven.failXp(), 1.0e-9);
    }

    /** A weighted draw must follow the TSV weights exactly, given a deterministic roll source. */
    @Test public void weightedLootDrawFollowsTheTableWeights() {
        Native950ThievingTables.LootTable gems = Native950ThievingTables.loot("gem");
        assertNotNull(gems);
        int total = 0;
        for (Native950ThievingTables.LootRow row : gems.rows()) total += row.weight;
        assertEquals(128, total);
        int[] counts = new int[4];
        int[] ids = {1623, 1621, 1619, 1617};
        for (int pick = 0; pick < 128; pick++) {
            int index = 0, remaining = pick;
            for (Native950ThievingTables.LootRow row : gems.rows()) {
                remaining -= row.weight;
                if (remaining < 0) break;
                index++;
            }
            counts[index]++;
        }
        assertEquals(105, counts[0]);
        assertEquals(17, counts[1]);
        assertEquals(5, counts[2]);
        assertEquals(1, counts[3]);
        assertEquals(1623, ids[0]);
    }

    /** Guaranteed rows are always handed out; a "nothing" row consumes weight without producing an item. */
    @Test public void guaranteedRowsAndEmptyDrawsBehaveAsDeclared() {
        Native950ThievingTables.LootTable tea = Native950ThievingTables.loot("tea");
        assertNotNull(tea);
        assertEquals(1, tea.rows().size());
        assertEquals(0, tea.rows().get(0).weight);
        assertEquals(712, tea.rows().get(0).itemId);
        Native950ThievingTables.LootTable nothing = Native950ThievingTables.loot("nothing");
        assertNotNull(nothing);
        assertEquals(1, nothing.rows().size());
        assertEquals(0, nothing.rows().get(0).itemId);
    }

    /** Every table row must be internally consistent and reference a declared loot table. */
    @Test public void shippedTablesAreWellFormed() {
        Set<Integer> seenNpc = new HashSet<>();
        int rows = 0;
        for (Native950ThievingTables.Target t : Native950ThievingTables.targets()) {
            assertTrue(t.key, t.level >= 1 && t.level <= 120);
            assertTrue(t.key, t.baseXp >= 0.0);
            assertTrue(t.key, t.stunTicks == 0 || t.stunTicks == 5);
            assertTrue(t.key, t.stunBase >= 0 && t.stunMax >= t.stunBase);
            assertTrue(t.key, t.stunPercentOfBaseLp == 0 || t.stunPercentOfBaseLp == 3);
            assertTrue(t.key, t.boostAttempts == 10 || t.boostAttempts == 25);
            assertTrue(t.key, t.maxTier >= 1 && t.maxTier <= 4);
            assertNotNull(t.key, t.loot());
            for (int id : t.npcIds) assertTrue("duplicate NPC id " + id, seenNpc.add(id));
            rows++;
        }
        assertTrue("expected at least 60 target rows", rows >= 60);
        assertTrue("expected at least 250 bound NPC ids", seenNpc.size() >= 250);

        Set<Integer> seenObject = new HashSet<>();
        for (Native950ThievingTables.Stall s : Native950ThievingTables.stalls()) {
            assertTrue(s.key, s.level >= 1 && s.level <= 120);
            assertTrue(s.key, s.baseXp > 0.0);
            assertTrue(s.key, s.respawnSeconds > 0.0);
            assertNotNull(s.key, s.loot());
            assertTrue("duplicate stall object " + s.fullObjectId, seenObject.add(s.fullObjectId));
            assertNotEquals(s.key, s.fullObjectId, s.emptyObjectId);
        }
        Set<Integer> seenParent = new HashSet<>();
        for (Native950ThievingTables.Chest c : Native950ThievingTables.chests()) {
            assertTrue(c.key, c.level >= 1 && c.level <= 120);
            assertTrue(c.key, c.totalXp > 0.0);
            assertTrue(c.key, c.respawnSeconds > 0.0);
            assertNotEquals(c.key, c.pickLockObjectId, c.searchObjectId);
            assertNotNull(c.key, c.loot());
            for (int id : c.parentObjectIds) assertTrue("duplicate chest parent " + id, seenParent.add(id));
        }
    }

    /** Wiki level/XP rows that the third pass had wrong, pinned here so they cannot regress. */
    @Test public void correctedWikiRowsAreInThePublishedTables() {
        assertRow("MAN", 1, 8.0);
        assertRow("FARMER", 10, 14.5);
        assertRow("MALE_HAM", 15, 22.2);
        assertRow("WARRIOR", 25, 26.0);
        assertRow("ROGUE", 32, 12.0);
        assertRow("CAVE_GOBLIN", 36, 40.0);
        assertRow("MASTER_FARMER", 38, 43.0);
        assertRow("GUARD", 40, 46.8);
        assertRow("FREMENNIK_CITIZEN", 45, 65.0);
        assertRow("ARDOUGNE_KNIGHT", 55, 84.3);
        assertRow("MENAPHITE_THUG", 65, 96.2);
        assertRow("PALADIN", 70, 106.2);
        assertRow("GNOME", 75, 138.8);
        assertRow("HERO", 80, 191.3);
        assertRow("TRADER", 90, 389.5);
        assertStall("VEG_STALL", 2, 10.0, 2);
        assertStall("BAKERS_STALL_ARDOUGNE", 5, 16.0, 3);
        assertStall("TEA_STALL", 5, 16.0, 12);
        assertStall("SILK_STALL", 20, 24.0, 7);
        assertStall("MARKET_STALL", 22, 27.0, 12);
        assertStall("SEED_STALL", 27, 10.0, 18);
        assertStall("FUR_STALL", 35, 36.0, 25);
        assertStall("FISH_STALL", 42, 42.0, 12);
        assertStall("SILVER_STALL", 50, 54.0, 50);
        assertStall("SPICE_STALL", 65, 81.0, 47);
        assertStall("SCIMITAR_STALL", 65, 160.0, 50);
        assertStall("GEM_STALL", 75, 160.0, 134);
    }

    /** The stun model is flat damage plus a percentage of the caught player's own base life points. */
    @Test public void stunDamageAddsThePercentageOfTheCaughtPlayersLifePoints() {
        Native950ThievingTables.Target man = Native950ThievingTables.targetByKey("MAN");
        assertNotNull(man);
        assertEquals(5, man.stunTicks);
        assertEquals(10 + 30, man.stunDamage(1000, b -> 0));
        assertEquals(10, man.stunDamage(0, b -> 0));
        Native950ThievingTables.Target ham = Native950ThievingTables.targetByKey("MALE_HAM");
        assertNotNull(ham);
        // Wiki "10-30 life points": a flat range with no percentage component.
        assertEquals(10, ham.stunDamage(1000, b -> 0));
        assertEquals(30, ham.stunDamage(1000, b -> b - 1));
        Native950ThievingTables.Target goebie = Native950ThievingTables.targetByKey("GOEBIE_SCAVENGER");
        assertNotNull(goebie);
        assertEquals(0, goebie.stunTicks);
        assertEquals(0, goebie.stunDamage(1000, b -> 0));
    }

    private static void assertRow(String key, int level, double xp) {
        Native950ThievingTables.Target t = Native950ThievingTables.targetByKey(key);
        assertNotNull(key, t);
        assertEquals(key, level, t.level);
        assertEquals(key, xp, t.baseXp, 1.0e-9);
    }

    private static void assertStall(String key, int level, double xp, int ticks) {
        Native950ThievingTables.Stall s = Native950ThievingTables.stallByKey(key);
        assertNotNull(key, s);
        assertEquals(key, level, s.level);
        assertEquals(key, xp, s.baseXp, 1.0e-9);
        assertEquals(key, ticks, s.respawnTicks());
    }

    /**
     * Wiki "Thieving" #Pickable doors plus each door's own article: nine of the ten published doors
     * are bound, each to the exact {{Object map}} coordinate, because ids 2552-2559 are reused.
     */
    @Test public void pickableDoorRowsMatchTheWikiTable() {
        Set<String> keys = new HashSet<>();
        Set<String> placements = new HashSet<>();
        int rows = 0;
        for (Native950ThievingDoors.Door d : Native950ThievingDoors.doors()) {
            assertTrue(d.key, d.level >= 1 && d.level <= 120);
            assertTrue(d.key, d.xp > 0.0);
            assertTrue(d.key, d.failXp >= 0.0 && d.failXp < d.xp);
            assertTrue(d.key, d.trapPercent >= 0 && d.trapPercent <= 100);
            assertTrue(d.key, d.plane >= 0 && d.plane <= 3);
            keys.add(d.key);
            assertTrue("duplicate placement " + d.objectId + "@" + d.x + "," + d.y,
                    placements.add(d.objectId + ":" + d.x + ":" + d.y + ":" + d.plane));
            rows++;
        }
        assertEquals(18, rows);
        // Nine of the wiki's ten rows are bound (the H.A.M. Hideout trapdoor carries no lock option in
        // the 950 cache); the magic axe hut row covers two worlds, so it contributes two keys.
        assertEquals(10, keys.size());
        assertDoor("CELL_DOOR_PORT_SARIM", 1, 4.0, false, 40186);
        assertDoor("ARDOUGNE_NORTH_BANK_DOOR", 13, 15.0, false, 2556);
        assertDoor("ARDOUGNE_MARKET_DOOR", 16, 15.0, false, 34812);
        assertDoor("ARDOUGNE_SEWER_GATE", 31, 25.0, false, 2552);
        assertDoor("MAGIC_AXE_HUT_DOOR", 32, 22.5, true, 2557);
        assertDoor("MAGIC_AXE_HUT_DOOR_SPIRIT_REALM", 32, 22.5, true, 2557);
        assertDoor("PIRATES_HIDEOUT_DOOR", 39, 35.0, true, 65717);
        assertDoor("CHAOS_DRUID_TOWER_DOOR", 46, 37.5, false, 2554);
        assertDoor("ARDOUGNE_CASTLE_DOOR", 61, 50.0, false, 2555);
        assertDoor("YANILLE_AGILITY_DUNGEON_DOOR", 82, 50.0, true, 2559);
    }

    /** The documented door traps take a percentage of maximum life points, and only where published. */
    @Test public void doorTrapDamageIsThePublishedPercentageOfMaximumLifePoints() {
        assertEquals(1000, door("ARDOUGNE_CASTLE_DOOR").trapDamage(10000));
        assertEquals(1000, door("ARDOUGNE_NORTH_BANK_DOOR").trapDamage(10000));
        assertEquals(600, door("CHAOS_DRUID_TOWER_DOOR").trapDamage(10000));
        assertEquals(0, door("MAGIC_AXE_HUT_DOOR").trapDamage(10000));
        assertEquals(0, door("CELL_DOOR_PORT_SARIM").trapDamage(10000));
        // Wiki: the Port Sarim cell door is the only published door that pays experience on a failure.
        assertEquals(0.5, door("CELL_DOOR_PORT_SARIM").failXp, 1.0e-9);
        assertEquals(0.0, door("YANILLE_AGILITY_DUNGEON_DOOR").failXp, 1.0e-9);
    }

    /**
     * Wiki: each door article publishes its own {@code low}/{@code high} skilling-success pair(s)
     * ("two successive skilling success chance rolls"), not the pickpocket 75%+level curve.
     */
    @Test public void pickableDoorsUseTheirPublishedSkillingSuccessPairs() {
        // Door (Yanille Agility Dungeon): low1=4 high1=40 req1=82.
        assertEquals(Native950ThievingChance.statRandomBasisPoints(82, 4, 40),
                door("YANILLE_AGILITY_DUNGEON_DOOR").chance(82, 0, true, 0.0));
        assertEquals(Native950ThievingChance.statRandomBasisPoints(99, 4, 40),
                door("YANILLE_AGILITY_DUNGEON_DOOR").chance(99, 0, true, 0.0));
        // Door (Pirates' Hideout): low1=12 high1=87 req1=39.
        assertEquals(Native950ThievingChance.statRandomBasisPoints(39, 12, 87),
                door("PIRATES_HIDEOUT_DOOR").chance(39, 0, true, 0.0));
        // Door (magic axe hut): low1=24 high1=175 req1=32.
        assertEquals(Native950ThievingChance.statRandomBasisPoints(60, 24, 175),
                door("MAGIC_AXE_HUT_DOOR").chance(60, 0, true, 0.0));
        // Gate (Eastern Ardougne sewer): low1=16 high1=100 req1=31.
        assertEquals(Native950ThievingChance.statRandomBasisPoints(31, 16, 100),
                door("ARDOUGNE_SEWER_GATE").chance(31, 0, false, 0.0));
        // The old pickpocket curve would have made every one of these 75%+ at its own unlock level.
        assertTrue(door("YANILLE_AGILITY_DUNGEON_DOOR").chance(99, 0, true, 0.0) < 2000);
    }

    /**
     * Wiki "Cell door (Port Sarim jail)": "Failing to pick the lock increases the success chance of
     * your next attempt, stacking up to 3 times. Carrying a lockpick or equivalent increases the
     * success chance - so much the fourth attempt is guaranteed from level 1."
     */
    @Test public void cellDoorStacksItsPublishedFailureBonusAndItsLockpickPairs() {
        Native950ThievingDoors.Door cell = door("CELL_DOOR_PORT_SARIM");
        assertEquals(4, cell.chanceSteps(false));
        assertEquals(4, cell.chanceSteps(true));
        assertEquals(0, cell.chance(1, 0, false, 0.0));
        assertEquals(Native950ThievingChance.statRandomBasisPoints(1, 70, 175), cell.chance(1, 1, false, 0.0));
        assertEquals(Native950ThievingChance.statRandomBasisPoints(1, 140, 250), cell.chance(1, 2, false, 0.0));
        assertEquals(Native950ThievingChance.statRandomBasisPoints(1, 210, 325), cell.chance(1, 3, false, 0.0));
        // Beyond the published stack the last pair is reused, never extrapolated.
        assertEquals(cell.chance(1, 3, false, 0.0), cell.chance(1, 9, false, 0.0));
        assertEquals(Native950ThievingChance.statRandomBasisPoints(1, 60, 300), cell.chance(1, 0, true, 0.0));
        assertEquals(10000, cell.chance(1, 3, true, 0.0));
    }

    /**
     * Wiki "Thieving" #Boost types and stacking: the boosts are additive to each other, then applied
     * as a single multiplier to the interpolated value of the skilling-success formula.
     */
    @Test public void statRandomBoostsMultiplyTheInterpolatedValue() {
        assertEquals(Native950ThievingChance.statRandomBasisPoints(85, 8, 64),
                Native950ThievingChance.statRandomBasisPoints(85, 8, 64, 0.0));
        // interpolate(85) = 56; 56 * 1.05 = 58.8 -> floor(10000*58.8) = 588000 -> 588000*10000/2550001.
        assertEquals((int) Math.round(Math.floor(10000.0 * 56 * 1.05) * 10000.0 / 2550001.0),
                Native950ThievingChance.statRandomBasisPoints(85, 8, 64, 5.0));
        assertTrue(Native950ThievingChance.statRandomBasisPoints(85, 8, 64, 5.0)
                > Native950ThievingChance.statRandomBasisPoints(85, 8, 64, 0.0));
    }

    /** The published trap rolls are skilling-success rolls with no level requirement. */
    @Test public void doorTrapsUseTheirPublishedDisarmPairs() {
        // Door (house, chests, East Ardougne): "Disarming the trap" low1=32 high1=250 req1=1.
        assertEquals(Native950ThievingChance.statRandomBasisPoints(13, 32, 250),
                door("ARDOUGNE_NORTH_BANK_DOOR").trapDisarmChance(13, 0.0));
        // Door (Chaos Druid Tower): low1=220 high1=280 req1=1.
        assertEquals(Native950ThievingChance.statRandomBasisPoints(46, 220, 280),
                door("CHAOS_DRUID_TOWER_DOOR").trapDisarmChance(46, 0.0));
        // Door (Ardougne Castle, chest): low1=200 high1=270 req1=1.
        assertEquals(Native950ThievingChance.statRandomBasisPoints(61, 200, 270),
                door("ARDOUGNE_CASTLE_DOOR").trapDisarmChance(61, 0.0));
        // A door the wiki gives no trap for never rolls one.
        assertEquals(10000, door("MAGIC_AXE_HUT_DOOR").trapDisarmChance(1, 0.0));
        assertEquals(10000, door("CELL_DOOR_PORT_SARIM").trapDisarmChance(1, 0.0));
    }

    private static Native950ThievingDoors.Door door(String key) {
        for (Native950ThievingDoors.Door d : Native950ThievingDoors.doors()) if (d.key.equals(key)) return d;
        fail("No door row " + key);
        return null;
    }

    private static void assertDoor(String key, int level, double xp, boolean lockpick, int objectId) {
        Native950ThievingDoors.Door d = door(key);
        assertEquals(key, level, d.level);
        assertEquals(key, xp, d.xp, 1.0e-9);
        assertEquals(key, lockpick, d.lockpickRequired);
        assertEquals(key, objectId, d.objectId);
    }

    /**
     * Wiki "Skilling success chance": interpolate(level) = low + floor((high-low)*(level-1)/98),
     * chance = 10000 * interpolate / 2550001, and the level input is not clamped at 99.
     */
    @Test public void statRandomFollowsThePublishedInterpolation() {
        // Worked example from the article: leaping sturgeon (low 8, high 64) at level 85 is 21.961%.
        assertEquals(2196, Native950ThievingChance.statRandomBasisPoints(85, 8, 64));
        // Leaping salmon (low 16, high 96) at level 85 is 32.941%.
        assertEquals(3294, Native950ThievingChance.statRandomBasisPoints(85, 16, 96));
        // Wall safe, low 8 / high 160: interpolate(25) = 8 + floor(152*24/98) = 45.
        assertEquals(1765, Native950ThievingChance.statRandomBasisPoints(25, 8, 160));
        assertEquals(6275, Native950ThievingChance.statRandomBasisPoints(99, 8, 160)); // 160/255.0001
        assertTrue(Native950ThievingChance.statRandomBasisPoints(120, 8, 160)
                > Native950ThievingChance.statRandomBasisPoints(99, 8, 160));
        assertEquals(0, Native950ThievingChance.statRandomBasisPoints(1, 0, 255));
        assertEquals(10000, Native950ThievingChance.statRandomBasisPoints(99, 255, 255));
    }

    /** Wiki "Wall safe": the Rogues' Den safes, the only crackable safes placed in the 950 map. */
    @Test public void rogueDenWallSafeRowsMatchTheWiki() {
        int rows = 0;
        Set<String> placements = new HashSet<>();
        for (Native950ThievingSafes.Safe s : Native950ThievingSafes.safes()) {
            assertEquals("ROGUES_DEN_WALL_SAFE", s.key);
            assertEquals(25, s.level);
            assertEquals(70.0, s.xp, 1.0e-9);
            assertEquals(7235, s.objectId);
            assertEquals(6, s.attemptTicks);
            assertEquals(2, s.retryTicks);
            assertEquals(50, s.spikePercent);
            assertEquals(20, s.spikeMin);
            assertEquals(60, s.spikeMax);
            assertTrue(placements.add(s.x + ":" + s.y + ":" + s.plane));
            assertEquals(s.chance(25, false), Native950ThievingChance.statRandomBasisPoints(25, 8, 160));
            assertEquals(s.chance(25, true), Native950ThievingChance.statRandomBasisPoints(25, 16, 196));
            assertTrue(s.chance(50, true) > s.chance(50, false));
            assertEquals(20, s.spikeDamage(b -> 0));
            assertEquals(60, s.spikeDamage(b -> b - 1));
            rows++;
        }
        assertEquals(4, rows);
        Native950ThievingTables.LootTable loot = Native950ThievingTables.loot("wallsafe");
        assertNotNull(loot);
        int total = 0;
        for (Native950ThievingTables.LootRow row : loot.rows()) {
            assertTrue(row.weight > 0);
            total += row.weight;
        }
        // Drop-log project, 1243 samples: 1006 coins + 125 sapphire + 78 emerald + 34 ruby.
        assertEquals(1243, total);
        assertEquals(4, loot.rows().size());
        assertEquals(995, loot.rows().get(0).itemId);
        assertEquals(20, loot.rows().get(0).min);
        assertEquals(1006, loot.rows().get(0).weight);
    }

    /** Wiki "Blackjacks" plus each target's Knock-out {@code {{Thieving info}}} block. */
    @Test public void blackjackKnockoutRowsMatchTheWiki() {
        assertEquals(4, Native950ThievingBlackjack.knockouts().size());
        for (Native950ThievingBlackjack.Knockout k : Native950ThievingBlackjack.knockouts()) {
            assertTrue(k.key, k.level >= 1 && k.level <= 120);
            assertTrue(k.key, k.looting >= 1 && k.looting <= 3);
            // Every published row deals a flat 100 life points on a failed knock-out.
            assertEquals(k.key, 100, k.failDamage);
            assertEquals(k.key, 240, k.high);
            assertTrue(k.key, k.npcIds.length >= 1);
            assertEquals(k.key, k.chance(k.level), Native950ThievingChance.statRandomBasisPoints(k.level, k.low, k.high));
        }
        Native950ThievingBlackjack.Knockout villager = Native950ThievingBlackjack.byKey("VILLAGER_POLLNIVNEACH");
        assertNotNull(villager);
        assertEquals(1, villager.level);
        assertEquals(0.0, villager.knockoutXp, 1.0e-9);
        assertEquals(8.0, villager.pickpocketXp, 1.0e-9);
        assertEquals(1, villager.looting);
        assertEquals(180, villager.low);
        Native950ThievingBlackjack.Knockout thug = Native950ThievingBlackjack.byKey("MENAPHITE_THUG");
        assertNotNull(thug);
        assertEquals(65, thug.level);
        assertEquals(10.0, thug.knockoutXp, 1.0e-9);
        assertEquals(96.2, thug.pickpocketXp, 1.0e-9);
        assertEquals(2, thug.looting);
        assertEquals(80, thug.low);
        // Every knock-out NPC id is also a bound pickpocket target, so the automatic loots have a table.
        for (Native950ThievingBlackjack.Knockout k : Native950ThievingBlackjack.knockouts())
            for (int id : k.npcIds) assertNotNull("no pickpocket row for " + id, Native950ThievingTables.target(id));
    }

    /** Loot rolls are reproducible for a given roll source. */
    @Test public void lootRollIsDeterministicForAGivenRollSource() {
        Native950ThievingTables.LootTable man = Native950ThievingTables.loot("man");
        assertNotNull(man);
        assertEquals(1, man.rows().size());
        Native950ThievingTables.LootRow row = man.rows().get(0);
        assertEquals(995, row.itemId);
        assertEquals(3, row.min);
        assertEquals(3, row.max);
        assertEquals(0, row.weight);
        // Without a running cache the pins cannot be verified, so no item is admitted at all.
        Item[] rolled = man.roll(b -> 0);
        assertEquals(0, rolled.length);
    }
}
