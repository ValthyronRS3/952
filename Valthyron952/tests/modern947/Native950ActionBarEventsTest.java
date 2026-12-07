package com.rs.game.player.client;

import com.rs.cache.loaders.IComponentSettings;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The pure arithmetic of the interface event mask, against the gate the 950 client actually
 * executes (reports/r5-abardrag-drag-gate-derivation.md). Round 4's constants passed a version of
 * this test that encoded the wrong layout, so every assertion below is written as the client's own
 * test, not as an equality between two of this server's symbols.
 *
 * <p>The decisive one is {@link #clientBeginDragGate}: it is a literal transcription of
 * {@code test ecx,0x1c0000 / shr ecx,0x17; test cl,1} at 950 {@code 0x1401aa780}, and it fails for
 * the mask round 4 shipped.
 */
public class Native950ActionBarEventsTest {

    /** The 950 begin-drag gate at 0x1401aa780: bits 18..20 non-zero, or bit 23. */
    private static boolean clientStartsADrag(int mask) {
        return (mask & 0x1c0000) != 0 || ((mask >>> 23) & 1) != 0;
    }

    /** The 950 drop-target gate at 0x1401a4fe9: bit 21. */
    private static boolean clientAcceptsADrop(int mask) {
        return ((mask >>> 21) & 1) != 0;
    }

    /** The 950 click gate at 0x14016a752: option n is bit n. */
    private static boolean clientSendsOption(int mask, int option) {
        return ((mask >>> (1 + (option - 1))) & 1) != 0;
    }

    @Test public void optionBitsAreOneThroughTen() {
        // IComponentSettings.unlockedSlot(slot) reads settings >> (1 + slot), i.e. option n is bit n,
        // and it agrees with the client's own shift.
        for (int option = 1; option <= 10; option++) {
            assertTrue("option " + option, new IComponentSettings(1 << option, -1).unlockedSlot(option - 1, (byte) 0));
            assertTrue("option " + option, clientSendsOption(1 << option, option));
        }
        assertFalse("option 1 is not bit 0", new IComponentSettings(1, -1).unlockedSlot(0, (byte) 0));
    }

    @Test public void clientBeginDragGate() {
        assertEquals(0x1c0000, Native950ActionBarEvents.DRAG_DEPTH);
        assertEquals(1 << 23, Native950ActionBarEvents.DRAG_SOURCE);
        assertEquals(1 << 21, Native950ActionBarEvents.DROP_TARGET);
        // Bit 21 alone - what round 4 sent - does not start a drag. This is the regression.
        assertFalse("bit 21 alone cannot start a drag", clientStartsADrag(Native950ActionBarEvents.DROP_TARGET | 2));
        assertFalse("nor can option 1 alone, which is what rounds 1..3 sent", clientStartsADrag(2));
        assertTrue(clientStartsADrag(Native950ActionBarEvents.DRAG_SOURCE));
        assertTrue(clientStartsADrag(1 << 18));
        assertTrue(clientStartsADrag(7 << 18));
    }

    @Test public void aPowersRowIsClickableAndDraggable() {
        assertEquals(0x800002, Native950ActionBarEvents.POWERS_ROW_EVENTS);
        assertTrue("the row can be picked up", clientStartsADrag(Native950ActionBarEvents.POWERS_ROW_EVENTS));
        assertTrue("and still activated with a click", clientSendsOption(Native950ActionBarEvents.POWERS_ROW_EVENTS, 1));
        assertTrue(new IComponentSettings(Native950ActionBarEvents.POWERS_ROW_EVENTS, -1).unlockedSlot(0, (byte) 0));
        assertEquals("rootless: no parent walk, so the drop may be on another interface",
                0, Native950ActionBarEvents.POWERS_ROW_EVENTS & Native950ActionBarEvents.DRAG_DEPTH);
        assertEquals("no use-on window", 0, target(Native950ActionBarEvents.POWERS_ROW_EVENTS));
        assertEquals(0, Native950ActionBarEvents.POWERS_ROW_CLEARED);
        assertFalse(clientStartsADrag(Native950ActionBarEvents.POWERS_ROW_CLEARED));
        assertFalse(clientSendsOption(Native950ActionBarEvents.POWERS_ROW_CLEARED, 1));
    }

    /**
     * Round 2. Five rounds changed the VALUE of the Powers row mask; none proved the KEY it is
     * addressed to. tools/powers_row_slots.py derives it from the cache: script 8423 pre-creates
     * children 0..265 on every Powers grid and script 8426 fills child i from enum key i, so the
     * dynamic slot of an ability row IS its enum row - which is the slot the server arms and the
     * range it clears. These are the pure constants that contract turns on.
     */
    @Test public void thePowersRowSlotIsTheEnumRow() {
        assertEquals("script 8423 pre-creates 266 dynamic children per grid", 266, Native950PowersRows.ROWS);
        assertEquals("so the cleared range is 0..265", 265, Native950PowersRows.LAST_ROW);
        assertEquals(8423, Native950PowersRows.PAGE_LOADER);
        assertEquals(8426, Native950PowersRows.LIST_FILLER);
        assertEquals(10147, Native950PowersRows.MELEE_ENUM);
        assertEquals(100, Native950PowersRows.BASIC_ATTACK_ROW);
        assertEquals(49531, Native950PowersRows.BASIC_ATTACK_STRUCT);
    }

    /**
     * The Basic Attack pays what every other basic row pays, on the same 0..1000 scale: 9%.
     * "Like all other basic abilities, they generate 9% adrenaline per cast" (runescape.wiki,
     * Basic attacks), and this cache is the modernised one (Hurricane 25%, Overpower 60%).
     */
    @Test public void theBasicAttackGeneratesWhatABasicRowGenerates() {
        assertEquals(90, Native950PowersRows.BASIC_ATTACK_GAIN);
        assertEquals("9% of the 0..1000 scale", Native950AbilityBook.MAX * 9 / 100, Native950PowersRows.BASIC_ATTACK_GAIN);
        assertEquals("a capped bar cannot exceed the maximum", Native950AbilityBook.MAX,
                Math.min(Native950AbilityBook.MAX, Native950AbilityBook.MAX - 10 + Native950PowersRows.BASIC_ATTACK_GAIN));
    }

    @Test public void aBarSlotIsADropHostAndTheCacheAlreadySaysSo() {
        assertEquals(0x200000, Native950ActionBarEvents.SLOT_DROP_EVENTS);
        assertEquals(0x200002, Native950ActionBarEvents.SLOT_AUTHORED_USE_EVENTS);
        assertEquals(0xa00002, Native950ActionBarEvents.SLOT_USE_EVENTS);
        assertTrue(clientAcceptsADrop(Native950ActionBarEvents.SLOT_DROP_EVENTS));
        assertTrue(clientAcceptsADrop(Native950ActionBarEvents.SLOT_USE_EVENTS));
        assertTrue("the Use sprite carries option 1, so a click on a filled slot activates it",
                clientSendsOption(Native950ActionBarEvents.SLOT_USE_EVENTS, 1));
        assertFalse("the drop host carries none, which is why the Use sprite must stay its child",
                clientSendsOption(Native950ActionBarEvents.SLOT_DROP_EVENTS, 1));
        assertFalse(clientStartsADrag(Native950ActionBarEvents.SLOT_AUTHORED_USE_EVENTS));
        assertTrue("an unlocked bar slot can be moved without losing its click or drop gates",clientStartsADrag(Native950ActionBarEvents.SLOT_USE_EVENTS));
        assertEquals(0, target(Native950ActionBarEvents.SLOT_USE_EVENTS));
    }

    @Test public void theInventoryMaskThisProjectAlreadyRecordedIsABoundedDragWithADropBit() {
        // HANDOFF-950.md: "Inventory drag parent depth 3 reaches backpack root
        // (item->1473:5->1473:2->1473:0), mask 0x6d37fe". It decodes as depth 3 (a drag bounded to
        // the backpack root) plus the drop bit, not as "bit 21 makes it draggable".
        int inventory = 0x6d37fe;
        assertEquals(3, depth(inventory));
        assertTrue(clientStartsADrag(inventory));
        assertTrue(clientAcceptsADrop(inventory));
        for (int option = 1; option <= 10; option++)
            assertTrue(new IComponentSettings(inventory, -1).unlockedSlot(option - 1, (byte) 0));
    }

    @Test public void theGearMenuOptionsAreTheOnesThisServerRoutes() {
        assertEquals("Auto-setup Action Bar", Native950ActionBarEvents.MENU_OPS[Native950ActionBar.OP_AUTO_SETUP - 1]);
        assertEquals("Clear Action Bar", Native950ActionBarEvents.MENU_OPS[Native950ActionBar.OP_CLEAR_BAR - 1]);
        assertEquals("Combat Mode: Full manual", Native950ActionBarEvents.MENU_OPS[Native950ActionBar.OP_FULL_MANUAL - 1]);
        assertEquals("Combat Mode: Revolution", Native950ActionBarEvents.MENU_OPS[Native950ActionBar.OP_REVOLUTION - 1]);
        assertEquals("Combat Mode: Classic", Native950ActionBarEvents.MENU_OPS[Native950ActionBar.OP_CLASSIC - 1]);
        // 0x2003fe is options 1..9 plus the drop bit and nothing else.
        assertEquals(Native950ActionBarEvents.MENU_EVENTS, Native950ActionBarEvents.DROP_TARGET | 0x3fe);
        for (int option = 1; option <= 9; option++)
            assertTrue(new IComponentSettings(Native950ActionBarEvents.MENU_EVENTS, -1).unlockedSlot(option - 1, (byte) 0));
        assertFalse(new IComponentSettings(Native950ActionBarEvents.MENU_EVENTS, -1).unlockedSlot(9, (byte) 0));
    }

    @Test public void theSidebarLoaderArgumentsAreTheComponentsOwnOnLoadHook() {
        assertEquals(8422, Native950ActionBarEvents.SIDEBAR_LOADER);
        assertArrayEquals(new int[] {(1449 << 16) | 7, (1449 << 16) | 8, (1449 << 16) | 11, 12},
                Native950ActionBarEvents.SIDEBAR_LOAD_ARGS);
    }

    /** Drag parent depth: bits 18..20. */
    private static int depth(int mask) { return (mask >>> 18) & 7; }

    /** The seven-bit use-on window IComponentDefinitions.getTargetMask reads. */
    private static int target(int mask) { return (mask >>> 11) & 0x7f; }
}
