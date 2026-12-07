package com.rs.game.player.client;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.*;

/** big8: the pure Daemonheim floor generator and the party form of the floor XP formula. */
public final class Native950DgLayoutTest {
    private static final Native950DgLayout.SkillDoors SKILLS = new Native950DgLayout.SkillDoors() {
        public int count() { return 16; }
        public boolean available(int index) { return index != 9; }
        public int level(int index, boolean crit, Random random) { return 1 + random.nextInt(99); }
    };

    @Test public void everySizeStaysInsideTheWikiRoomCountsAndIsSolvable() {
        for (int size = 0; size < 3; size++) for (long seed = 0; seed < 400; seed++) {
            Native950DgLayout l = Native950DgLayout.generate(size, seed % 2 == 0, seed, false, seed % 2 == 0 ? SKILLS : null);
            assertNull(l.render(), l.validate());
            assertTrue(l.rooms().size() >= Native950DgLayout.MIN_ROOMS[size] && l.rooms().size() <= Native950DgLayout.MAX_ROOMS[size]);
        }
    }

    @Test public void keysAreUniqueNeverTheRemovedGoldShieldAndOpenExactlyOneDoor() {
        for (long seed = 0; seed < 300; seed++) {
            Native950DgLayout l = Native950DgLayout.generate(Native950DgLayout.LARGE, true, seed, false, SKILLS);
            Set<Integer> keys = new HashSet<Integer>(), locks = new HashSet<Integer>();
            for (Native950DgLayout.Room r : l.rooms()) {
                if (r.key() >= 0) { assertTrue(r.key() < 63); assertTrue(keys.add(r.key())); }
                if (r.lock() >= 0) { assertTrue(locks.add(r.lock())); assertFalse(r.start()); }
            }
            assertEquals(keys, locks);
        }
    }

    @Test public void lowComplexityHasNoSkillDoorsAndTheStartRoomNoGuardianDoor() {
        for (long seed = 0; seed < 300; seed++) {
            Native950DgLayout low = Native950DgLayout.generate(Native950DgLayout.SMALL, false, seed, true, SKILLS);
            for (Native950DgLayout.Room r : low.rooms()) {
                assertFalse(r.puzzle());
                for (int d = 0; d < 4; d++) {
                    assertNotEquals(Native950DgLayout.DOOR_SKILL, r.door(d));
                    if (r.start()) assertNotEquals(Native950DgLayout.DOOR_GUARDIAN, r.door(d));
                }
            }
            Native950DgLayout high = Native950DgLayout.generate(Native950DgLayout.MEDIUM, true, seed, false, SKILLS);
            for (Native950DgLayout.Room r : high.rooms()) for (int d = 0; d < 4; d++)
                if (r.door(d) == Native950DgLayout.DOOR_SKILL) { assertNotEquals(9, r.skillDoor(d)); assertTrue(r.skillLevel(d) >= 1); }
        }
    }

    @Test public void theBossRoomIsADeadEndOnTheCriticalPath() {
        for (long seed = 0; seed < 300; seed++) {
            Native950DgLayout l = Native950DgLayout.generate(Native950DgLayout.MEDIUM, true, seed, false, SKILLS);
            assertTrue(l.boss().children().isEmpty());
            assertTrue(l.boss().crit());
            assertTrue(l.start().crit());
            assertEquals(1, Integer.bitCount(l.boss().doorMask()));
            assertTrue(l.critCount() + l.bonusCount() == l.rooms().size());
        }
    }

    @Test public void theSameSeedRebuildsTheSameFloor() {
        assertEquals(Native950DgLayout.generate(2, true, 99, false, SKILLS).render(), Native950DgLayout.generate(2, true, 99, false, SKILLS).render());
    }

    @Test public void roomRotationTurnsDoorsClockwiseFromWest() {
        assertEquals(1 << Native950DgLayout.N, Native950DgRooms.rotate(1 << Native950DgLayout.W, 1));
        assertEquals(1 << Native950DgLayout.E, Native950DgRooms.rotate(1 << Native950DgLayout.N, 1));
        assertEquals(1 << Native950DgLayout.S, Native950DgRooms.rotate(1 << Native950DgLayout.E, 1));
        assertArrayEquals(new int[]{7, 15}, Native950DgRooms.doorTile(Native950DgLayout.N));
        assertArrayEquals(new int[]{1, 7}, Native950DgRooms.frontTile(Native950DgLayout.W));
        assertArrayEquals(new int[]{0, 1}, Native950DgRooms.chunkOffset(0, 0, 1));
    }

    @Test public void partyDifficultyFollowsTheWinterfaceTable() {
        assertEquals(0.75, Native950DungeoneeringRewards.difficultyBonus(0, 1, 1), 1e-9);
        assertEquals(3.00, Native950DungeoneeringRewards.difficultyBonus(2, 1, 1), 1e-9);
        assertEquals(0.20, Native950DungeoneeringRewards.difficultyBonus(1, 4, 4), 1e-9);
        assertEquals(-0.50, Native950DungeoneeringRewards.difficultyBonus(0, 5, 3), 1e-9);
        assertEquals(-4.00, Native950DungeoneeringRewards.difficultyBonus(2, 5, 1), 1e-9);
        assertEquals(Native950DungeoneeringRewards.finalXp(20, 40, 2, 1, 1, 10, 20, 30, 40, 4),
                Native950DungeoneeringRewards.finalXp(20, 40, 2, 1, 1, 10, 20, 30, 40, 4, 1, 1));
    }
}
