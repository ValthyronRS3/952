// The pass's tools run tests/modern947/<Name>.java as com.rs.game.player.client.<Name>; 75 of the existing
// test classes in this directory already declare that package, and the shared brief prescribes it.
package com.rs.game.player.client;

import com.rs.game.item.Item;
import org.junit.Test;

import java.util.List;
import java.util.Random;

import static org.junit.Assert.*;

/** Pure Summoning logic: the charm table, per-colour rolls and the bounded familiar-storage save block. */
public class Native950SummoningTest {

    private static Random always() { return new Random() { @Override public int nextInt(int bound) { return 0; } }; }
    private static Random never() { return new Random() { @Override public int nextInt(int bound) { return bound - 1; } }; }

    @Test public void charmTableIsLoadedAndBounded() {
        assertTrue("charm table too small: " + Native950SummoningCharms.size(), Native950SummoningCharms.size() >= 500);
        for (Native950SummoningCharms.Row row : Native950SummoningCharms.rows()) {
            assertTrue(row.npcId >= 1 && row.npcId <= 65534);
            assertNotNull(row.name);
            assertFalse(row.source.isEmpty());
            int total = 0;
            for (int colour = 0; colour < 4; colour++) {
                int chance = row.chance(colour);
                assertTrue("chance out of range for " + row.npcId, chance >= 0 && chance <= Native950SummoningCharms.SCALE);
                total += chance;
            }
            assertTrue("a listed monster must drop something: " + row.npcId, total > 0);
        }
    }

    @Test public void chancesAreSharedByEveryIdOfOneWikiRow() {
        Native950SummoningCharms.Row first = null;
        for (Native950SummoningCharms.Row row : Native950SummoningCharms.rows())
            if (row.source.equals("Hellhound")) { first = row; break; }
        assertNotNull("the charm log lists hellhounds", first);
        for (Native950SummoningCharms.Row row : Native950SummoningCharms.rows())
            if (row.source.equals(first.source)) assertArrayEquals(first.chances(), row.chances());
    }

    /** r6 drops: "With a few exceptions, monsters will only drop one charm at a time" (runescape.wiki/w/Charms). */
    @Test public void oneCharmPerKillUnlessTheLoggedRatesExceedOneHundredPercent() {
        for (Native950SummoningCharms.Row row : Native950SummoningCharms.rows()) {
            List<Item> all = Native950SummoningCharms.roll(row.npcId, always());
            int colours = 0, total = 0;
            for (int colour = 0; colour < 4; colour++) { if (row.chance(colour) > 0) colours++; total += row.chance(colour); }
            assertEquals("row " + row.npcId, total <= Native950SummoningCharms.SCALE ? 1 : colours, all.size());
            for (Item item : all) assertEquals(1, item.getAmount());
            assertTrue(Native950SummoningCharms.roll(row.npcId, never()).isEmpty());
        }
    }

    @Test public void unlistedMonstersNeverDropCharms() {
        assertTrue(Native950SummoningCharms.roll(0, always()).isEmpty());
        assertTrue(Native950SummoningCharms.roll(65535, always()).isEmpty());
        assertTrue(Native950SummoningCharms.roll(-1, always()).isEmpty());
    }

    @Test public void charmRollNeedsARandomSource() {
        Native950SummoningCharms.Row row = Native950SummoningCharms.rows().iterator().next();
        assertTrue(Native950SummoningCharms.roll(row.npcId, null).isEmpty());
    }

    @Test public void familiarStorageSnapshotsAreBoundedAndCopied() {
        int[] valid = { 30, 12158, 50, 12183, 1000 };
        int[] copy = Native950FamiliarStorage.validateSnapshot(valid);
        assertArrayEquals(valid, copy);
        copy[1] = 1;
        assertEquals(12158, valid[1]);
    }

    @Test public void familiarStorageRejectsMalformedSaves() {
        int[][] bad = {
                null,
                {},                                                   // no special-point byte
                { -1 },                                               // negative special points
                { Native950Familiars.MAX_SPECIAL + 1 },               // above the 60-point cap
                { 0, 12158 },                                         // an id with no amount
                { 0, 0, 5 },                                          // item id 0
                { 0, 12158, 0 },                                      // amount 0
                { 0, 65535, 1 },                                      // id above the item range
        };
        for (int[] sample : bad) {
            try {
                Native950FamiliarStorage.validateSnapshot(sample);
                fail("malformed familiar storage accepted: " + java.util.Arrays.toString(sample));
            } catch (IllegalArgumentException expected) { /* required */ }
        }
        int[] tooMany = new int[1 + (Native950FamiliarStorage.MAX_SLOTS + 1) * 2];
        for (int i = 1; i < tooMany.length; i += 2) { tooMany[i] = 12158; tooMany[i + 1] = 1; }
        try {
            Native950FamiliarStorage.validateSnapshot(tooMany);
            fail("more carried items than any familiar can hold");
        } catch (IllegalArgumentException expected) { /* required */ }
    }

    @Test public void specialPointBoundsMatchTheWiki() {
        assertEquals(60, Native950Familiars.MAX_SPECIAL);
        assertEquals(15, Native950Familiars.SPECIAL_RECHARGE);
        assertEquals(50, Native950Familiars.SPECIAL_INTERVAL);
        assertEquals(32, Native950FamiliarStorage.MAX_SLOTS);
    }
}
