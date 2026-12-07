package com.rs.game.player.client;

import com.rs.game.item.Item;
import org.junit.Test;

import static com.rs.game.player.client.Native950QPriestInPeril.*;
import static org.junit.Assert.*;

/** Priest in Peril's pure rules (no cache): the legal rows, the flag windows, the essence arithmetic and the tables. */
public class Native950QPriestInPerilTest {
    private final Native950QPriestInPeril quest = new Native950QPriestInPeril();

    @Test public void stagesAreTheChosenValuesOnly() {
        for (int s = -1; s <= 70; s++) {
            boolean expected = s >= 0 && s <= COFFIN_SEALED || s >= ESSENCE && s <= COMPLETE;
            assertEquals("stage " + s, expected, quest.legal(s, 0));
        }
        assertEquals("the cache's completed value", 60, COMPLETE);
        assertEquals("50 essence end exactly on the completed value", COMPLETE, ESSENCE + ESSENCE_NEEDED);
    }

    @Test public void flagsOnlyInsideTheirWindow() {
        assertTrue(quest.legal(0, 0));
        assertFalse("stage 0 carries nothing", quest.legal(0, GOLD_MASK));
        assertTrue("golden tools once started", quest.legal(STARTED, GOLD_MASK));
        assertFalse("the cell talk before the king sends the player back", quest.legal(DOG_KILLED, CELL_TALKED));
        assertTrue(quest.legal(RETURN, CELL_TALKED | KEY_SWAPPED | GOLD_MASK));
        assertFalse("Drezel's post-rescue line before the coffin", quest.legal(CELL_OPEN, DREZEL_TOLD));
        assertTrue(quest.legal(COFFIN_SEALED, DREZEL_TOLD | CELL_TALKED));
        assertFalse("the post-quest talk before completion", quest.legal(59, POST_TALKED));
        assertTrue(quest.legal(COMPLETE, POST_TALKED | DREZEL_TOLD | CELL_TALKED | KEY_SWAPPED | GOLD_MASK));
        assertFalse("an unknown bit", quest.legal(COMPLETE, 1 << 12));
        assertFalse("negative flags", quest.legal(RETURN, -1));
        assertEquals("flags stay below bit 30 (DELIVERED)", 0, allowed(COMPLETE) & Native950QuestRewards.DELIVERED);
        assertEquals("flags fit in bits 0-9", 0, allowed(COMPLETE) & ~0x3ff);
    }

    @Test public void everyEssenceStageIsLegalAndCarriesTheRescueFlags() {
        for (int given = 0; given < ESSENCE_NEEDED; given++) assertTrue("10 + " + given, quest.legal(ESSENCE + given, CELL_TALKED | KEY_SWAPPED | DREZEL_TOLD | GOLD_MASK));
        for (int s = COFFIN_SEALED + 1; s < ESSENCE; s++) assertFalse("unused value " + s, quest.legal(s, 0));
    }

    @Test public void pureEssenceCountsTwo() {
        assertEquals(20, value(new Item[]{new Item(RUNE_ESSENCE, 20)}));
        assertEquals(18, value(new Item[]{new Item(PURE_ESSENCE, 9)}));
        assertEquals(50, value(new Item[]{new Item(RUNE_ESSENCE, 10), new Item(PURE_ESSENCE, 20)}));
    }

    @Test public void monumentsAreTheWikiTable() {
        assertEquals(7, MONUMENTS.length);
        int bits = 0;
        for (Monument m : MONUMENTS) { assertEquals("one bit each", 0, bits & m.bit); bits |= m.bit; assertTrue(m.inscription.startsWith("Saradomin is the ")); }
        assertEquals(KEY_SWAPPED | GOLD_MASK, bits);
        assertEquals(IRON_KEY, MONUMENTS[0].held); assertEquals(GOLDEN_KEY, MONUMENTS[0].swap);
        assertEquals("iron key", MONUMENTS[0].heldName); assertEquals("golden key", MONUMENTS[0].swapName);
        assertEquals("golden needle", MONUMENTS[1].heldName); assertEquals("needle", MONUMENTS[1].swapName);
    }

    @Test public void spawnsNeedNoCacheAndAreFourteenRows() {
        java.util.List<Native950QuestSpawns.Spawn> rows = quest.spawns();
        assertEquals(14, rows.size());
        assertSame("a constant list", rows, quest.spawns());
        int monks = 0;
        for (Native950QuestSpawns.Spawn s : rows) if (s.profile != null) { monks++; assertEquals(425, s.profile.hp); assertEquals(0, s.dedupeRadius); }
        assertEquals(MONK_ROWS.length, monks);
    }

    @Test public void monkLootIsTheWikiTable() {
        int top = 0, bottom = 0;
        for (int roll = 0; roll < MONK_MAIN_ROLL; roll++) {
            int[] loot = monkLoot(roll);
            assertEquals("Bones always, first", BONES, loot[0]);
            if (loot.length > 1) { if (loot[1] == ZAMORAK_ROBE_TOP) top++; else if (loot[1] == ZAMORAK_ROBE_BOTTOM) bottom++; else fail("unexpected " + loot[1]); }
            assertTrue(loot.length <= 2);
        }
        assertEquals("Zamorak robe (top) 1/22", 1, top);
        assertEquals("Zamorak robe (bottom) 1/22", 1, bottom);
        assertEquals(22, MONK_MAIN_ROLL);
    }

    @Test public void onlyTheQuestsItemsAreClaimedOnItsScenery() {
        com.rs.game.WorldObject door = new com.rs.game.WorldObject(CELL_DOOR, 0, 2, 3412, 3484, 2), coffin = new com.rs.game.WorldObject(COFFIN, 10, 0, 3410, 3485, 2);
        com.rs.game.WorldObject keyMonument = new com.rs.game.WorldObject(MONUMENTS[0].object, 10, 0, MONUMENTS[0].x, MONUMENTS[0].y, 0);
        com.rs.game.WorldObject needleMonument = new com.rs.game.WorldObject(MONUMENTS[1].object, 10, 0, MONUMENTS[1].x, MONUMENTS[1].y, 0);
        com.rs.game.WorldObject well = new com.rs.game.WorldObject(WELL, 10, 0, 3422, 9889, 0);
        assertTrue(quest.acceptsItemOnObject(null, door, IRON_KEY)); assertTrue(quest.acceptsItemOnObject(null, door, GOLDEN_KEY)); assertFalse(quest.acceptsItemOnObject(null, door, BUCKET));
        for (int id : new int[]{BLESSED_WATER, MURKY_WATER, BUCKET_OF_WATER}) assertTrue(quest.acceptsItemOnObject(null, coffin, id));
        assertFalse(quest.acceptsItemOnObject(null, coffin, BONES));
        assertTrue(quest.acceptsItemOnObject(null, keyMonument, GOLDEN_KEY)); assertTrue(quest.acceptsItemOnObject(null, keyMonument, IRON_KEY)); assertFalse(quest.acceptsItemOnObject(null, keyMonument, NEEDLE));
        assertTrue(quest.acceptsItemOnObject(null, needleMonument, NEEDLE)); assertTrue(quest.acceptsItemOnObject(null, needleMonument, GOLDEN_NEEDLE)); assertFalse(quest.acceptsItemOnObject(null, needleMonument, GOLDEN_KEY));
        assertFalse("the well's lines need a quest row", quest.acceptsItemOnObject(null, well, BUCKET));
    }

    @Test public void staircaseRowsLandOnTheNextPlane() {
        for (int[] r : STAIRS) assertEquals("stair " + r[0] + " changes plane by one", 1, Math.abs(r[8] - r[3]));
    }
}
