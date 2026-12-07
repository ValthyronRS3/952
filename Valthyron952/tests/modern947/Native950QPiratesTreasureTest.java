package com.rs.game.player.client;

import org.junit.Test;

import static com.rs.game.player.client.Native950QPiratesTreasure.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Pirate's Treasure pure rules (no cache): the legal (stage, flags) rows, the Karamja the rum may not leave and the jump rule. */
public class Native950QPiratesTreasureTest {
    private final Native950QPiratesTreasure q = new Native950QPiratesTreasure();

    @Test public void stageZeroCarriesNoSubState() {
        assertTrue(q.legal(0, 0));
        for (int bit : new int[]{1, RUM_STASHED, EMPLOYED, RUM_SHIPPED, HIRED, GARDENER_MET}) assertFalse("stage 0 with " + bit, q.legal(0, bit));
    }

    @Test public void everyWrittenRowIsLegal() {
        for (int stage = STARTED; stage <= COMPLETE; stage++) {
            assertTrue(q.legal(stage, 0));
            assertTrue(q.legal(stage, EMPLOYED));
            assertTrue(q.legal(stage, EMPLOYED | HIRED));
            for (int n = 0; n <= CRATE_CAPACITY; n++) {
                assertTrue(q.legal(stage, EMPLOYED | n));
                assertTrue(q.legal(stage, EMPLOYED | RUM_STASHED | n));
                assertTrue(q.legal(stage, EMPLOYED | RUM_SHIPPED | RUM_STASHED | n | HIRED));
            }
        }
        assertTrue(q.legal(KEY_GIVEN, EMPLOYED | HIRED | GARDENER_MET));
        assertTrue(q.legal(MESSAGE_READ, EMPLOYED | HIRED | GARDENER_MET));
    }

    @Test public void malformedRowsAreRefused() {
        assertFalse(q.legal(COMPLETE + 1, 0));
        assertFalse(q.legal(-1, 0));
        assertFalse(q.legal(STARTED, EMPLOYED | (CRATE_CAPACITY + 1)));   // more than ten bananas
        assertFalse(q.legal(STARTED, 1));                                  // a banana in a crate nobody was hired to fill
        assertFalse(q.legal(STARTED, RUM_STASHED));
        assertFalse(q.legal(STARTED, RUM_SHIPPED));
        assertFalse(q.legal(STARTED, GARDENER_MET));                       // the gardener rises only once the message is found
        assertFalse(q.legal(COMPLETE, GARDENER_MET));
        assertFalse(q.legal(STARTED, 1 << 9));
        assertEquals(10, bananas(EMPLOYED | RUM_STASHED | 10));
    }

    @Test public void karamjaMap() {
        int[][] on = {
                {2926, 3145, 0}, {2952, 3147, 0}, {2772, 3225, 0},   // Zembo's bar, the Musa Point pier, Brimhaven's docks
                {2738, 3176, 0}, {2735, 3160, 0}, {2704, 3154, 0},   // Brimhaven west of the old x=2740 edge (verifier round 1)
                {2764, 3243, 0}, {2765, 3121, 1}, {2926, 3145, 1},   // Brimhaven's north shore; upper floors (a ladder at 2766,3121)
                {2971, 2908, 0}, {2945, 2887, 0}, {2759, 2973, 0},   // the Herblore Habitat, its south end, Cairn Isle
                {2852, 2955, 0}, {2757, 2916, 0}, {2945, 3034, 0},   // Shilo Village, the Kharazi jungle, the Ship Yard
                {2690, 3204, 0}, {2850, 3270, 0}, {2814, 3266, 0},   // Brimhaven's west islet; Crandor (joined by the secret wall)
                {2856, 9570, 0}, {2836, 9599, 0}, {2836, 9600, 0},   // under the volcano, both sides of the secret wall
                {2834, 9657, 0}, {2805, 9589, 3}, {2710, 9563, 0},   // Elvarg's lair, the Brimhaven Agility Arena, the Brimhaven Dungeon
                {4667, 5059, 0}, {4700, 5120, 0}};                  // TzHaar
        for (int[] t : on) assertTrue(t[0] + "," + t[1] + "," + t[2], karamja(t[0], t[1], t[2]));
        int[][] off = {
                {3027, 3216, 0}, {2968, 3206, 0}, {2945, 3196, 0},   // Port Sarim's pier, Hetty and Rommik in Rimmington
                {2940, 3219, 0}, {2943, 3207, 1}, {2995, 3115, 0},   // Rimmington (and upstairs), Mudskipper Point
                {3009, 9550, 0}, {2624, 3071, 0}, {2624, 2944, 0},   // the Asgarnian Ice Dungeon; the Ardougne and Feldip coasts
                {2757, 3279, 0}, {2834, 3335, 0}, {2919, 3291, 0},   // the fishing platform, Entrana, the Crafting Guild
                {3054, 2867, 0}, {3014, 3215, 0}, {3222, 3218, 0},   // east of the Habitat, Port Sarim lodestone, Lumbridge
                {2760, 9150, 0}};                                   // Ape Atoll's caves
        for (int[] t : off) assertFalse(t[0] + "," + t[1] + "," + t[2], karamja(t[0], t[1], t[2]));
        assertTrue(tzhaar(4667, 5059));
        assertFalse(tzhaar(2856, 9570));
    }

    @Test public void onlyAJumpCanLeave() {
        assertFalse(jump(2740, 3176, 0, 2739, 3176, 0));   // a walk step
        assertFalse(jump(2740, 3176, 0, 2738, 3178, 0));   // a run step
        assertTrue(jump(2740, 3176, 0, 2737, 3176, 0));    // three tiles in a tick: a teleport or a transport
        assertTrue(jump(2766, 3121, 0, 2765, 3121, 1));    // stairs
        assertTrue(jump(2856, 3168, 0, 2856, 9570, 0));    // down the volcano
    }
}
