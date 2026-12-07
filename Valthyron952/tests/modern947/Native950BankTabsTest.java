package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.After;
import org.junit.Test;
import static org.junit.Assert.*;

/** Regression coverage for the 950 client's optimistic drag actors and tab-boundary semantics. */
public class Native950BankTabsTest {
    private final EmbeddedChannel channel = new EmbeddedChannel();
    private final Player player = Player.createNative950("tab-quality-test", new WorldTile(3222, 3222, 0), channel);
    private static final int A = 1511, B = 1521, C = 1519, D = 1515, E = 995;

    @After public void release() { channel.finishAndReleaseAll(); }

    @Test public void swapsUsePredictedActorsAndCannotBeReplayed() {
        seed(A, B, C);
        Native950Actions.DragAction packet = drag(0, C, 201, 2, A);
        assertNull(Native950BankTabs.drag(player, packet));
        assertArrayEquals(new int[]{C, B, A}, ids());
        assertNotNull(Native950BankTabs.drag(player, packet));
        assertArrayEquals(new int[]{C, B, A}, ids());
    }

    @Test public void unpredictedOrMissingSwapPairIsRejected() {
        seed(A, B);
        assertNotNull(Native950BankTabs.drag(player, drag(0, A, 201, 1, B)));
        assertNotNull(Native950BankTabs.drag(player, drag(0, B, 201, 1, -1)));
        assertArrayEquals(new int[]{A, B}, ids());
    }

    @Test public void insertsUseRotatedActorsInBothDirections() {
        seed(A, B, C, D);
        Native950Actions.DragAction backwards = drag(2, B, 217, 0, -1);
        assertNull(Native950BankTabs.drag(player, backwards));
        assertArrayEquals(new int[]{C, A, B, D}, ids());
        assertNotNull(Native950BankTabs.drag(player, backwards));
        Native950Actions.DragAction forwards = drag(0, A, 217, 4, -1);
        assertNull(Native950BankTabs.drag(player, forwards));
        assertArrayEquals(new int[]{A, B, D, C}, ids());
        assertNotNull(Native950BankTabs.drag(player, forwards));
    }

    @Test public void tabHeaderDropsAppendInsteadOfSortingAtTheFront() {
        seed(A, B, C, D, E);
        tab(1, A, B); tab(2, C, D); normalize();
        Item moved = player.getBank().bankTabs[0][0];
        assertNull(Native950BankTabs.drag(player, drag(0, B, 169, 3, -1)));
        assertArrayEquals(new int[]{B, C, D, A, E}, ids());
        assertEquals(2, Native950BankTabs.tabOf(player, A));
        assertSame(moved, player.getBank().bankTabs[0][3]);
        // Dropping an item on its own tab header moves it to that tab's end as well.
        assertNull(Native950BankTabs.drag(player, drag(1, D, 169, 3, -1)));
        assertArrayEquals(new int[]{B, D, A, C, E}, ids());
    }

    @Test public void adjacentGapStillTransfersMembership() {
        seed(A, B, C);
        tab(1, A); tab(2, B); normalize();
        assertNull(Native950BankTabs.drag(player, drag(0, A, 217, 1, -1)));
        assertArrayEquals(new int[]{A, B, C}, ids());
        assertEquals(1, Native950BankTabs.tabs(player));
        assertEquals(Native950BankTabs.tabOf(player, B), Native950BankTabs.tabOf(player, A));
    }

    @Test public void finalGapInViewedTabDoesNotLeakIntoTheNextTab() {
        seed(A, B, C, D);
        tab(1, A, B); tab(2, C); normalize();
        Native950BankTabs.state(player).viewing = 1;
        assertEquals(1, Native950BankTabs.insertionTab(player, 2));
        assertNull(Native950BankTabs.drag(player, drag(0, B, 217, 2, -1)));
        assertArrayEquals(new int[]{B, A, C, D}, ids());
        assertEquals(1, Native950BankTabs.tabOf(player, A));
        assertEquals(2, Native950BankTabs.tabOf(player, C));
    }

    @Test public void onlyVisibleAddTabCanCreateATab() {
        seed(A, B, C);
        assertEquals(-1, Native950BankTabs.dropTab(player, 169, 9));
        assertNotNull(Native950BankTabs.drag(player, drag(2, B, 169, 9, -1)));
        assertEquals(0, Native950BankTabs.tabs(player));
        assertNull(Native950BankTabs.drag(player, drag(2, B, 169, 2, -1)));
        assertArrayEquals(new int[]{C, A, B}, ids());
        assertEquals(1, Native950BankTabs.tabs(player));
    }

    @Test public void customiseSelectionAndMetadataFollowCollapsedTabs() {
        seed(A, B, C);
        tab(1, A); tab(2, B); normalize();
        Native950BankTabs.State state = Native950BankTabs.state(player);
        state.customising = state.viewing = 2;
        state.icon[2] = 42;
        int creation = state.created[2];
        Native950BankTabs.button(player, Native950BankTabsAcceptance.click(169, 2, 2));
        assertEquals(1, state.customising);
        assertEquals(1, state.viewing);
        assertEquals(42, state.icon[1]);
        assertEquals(creation, state.created[1]);
        Native950BankTabs.button(player, Native950BankTabsAcceptance.click(169, 2, 2));
        assertEquals(0, state.customising);
        assertEquals(0, state.viewing);
    }

    @Test public void droppingATabOnAHeaderSwapsBothTabsAndTheirMetadata() {
        seed(A, B, C, D);
        tab(1, A); tab(2, B); tab(3, C); normalize();
        Native950BankTabs.State state = Native950BankTabs.state(player);
        state.icon[1] = 11; state.icon[3] = 33;
        state.viewing = state.customising = 1;
        Native950BankTabs.varbits(player);
        Native950Actions.DragAction packet = tabDrag(2, 169, 4);
        assertTrue(Native950BankTabs.handlesDrag(packet));
        assertNull(Native950BankTabs.drag(player, packet));
        assertArrayEquals(new int[]{C, B, A, D}, ids());
        assertEquals(3, state.viewing);
        assertEquals(3, state.customising);
        assertEquals(33, state.icon[1]);
        assertEquals(11, state.icon[3]);
        java.util.List<Native950Packets.Packet> packets = Native950BankTabs.varbits(player);
        for (int k = 0; k < Native950BankTabs.MAX_TABS; k++) {
            assertTrue(Native950BankTabsAcceptance.has(packets, Native950Packets.varbitLarge(45161 + k, 0)));
            assertTrue(Native950BankTabsAcceptance.has(packets, Native950Packets.varbitLarge(45175 + k, 0)));
        }
        // Equal-size tabs still need a redraw after restoring the client permutation.
        assertTrue(Native950BankTabsAcceptance.has(packets, Native950Packets.varbitLarge(45143, 1)));
        assertTrue(Native950BankTabs.varbits(player).isEmpty());
    }

    @Test public void tabSeparatorsInsertBeforeTheGapAndAllInsertsFirst() {
        seed(A, B, C, D);
        tab(1, A); tab(2, B); tab(3, C); normalize();
        Native950Actions.DragAction end = tabDrag(2, 171, 5);
        assertTrue(Native950BankTabs.handlesDrag(end));
        assertNull(Native950BankTabs.drag(player, end));
        assertArrayEquals(new int[]{B, C, A, D}, ids());
        Native950Actions.DragAction all = tabDrag(4, 165, -1);
        assertTrue(Native950BankTabs.handlesDrag(all));
        assertNull(Native950BankTabs.drag(player, all));
        assertArrayEquals(new int[]{A, B, C, D}, ids());
        assertNull(Native950BankTabs.drag(player, tabDrag(2, 171, 3)));
        assertArrayEquals(new int[]{A, B, C, D}, ids());
    }

    @Test public void reopenAndRejectedTabDragRestoreClientPositionMaps() {
        seed(A, B);
        tab(1, A); normalize();
        Native950BankTabs.varbits(player);
        Native950BankTabs.forgetSent(player);
        assertTrue(Native950BankTabsAcceptance.has(Native950BankTabs.varbits(player), Native950Packets.varbitLarge(45161, 0)));
        Native950BankTabs.drag(player, tabDrag(2, 169, 9));
        assertTrue(Native950BankTabsAcceptance.has(Native950BankTabs.varbits(player), Native950Packets.varbitLarge(45161, 0)));
        assertArrayEquals(new int[]{A, B}, ids());
        assertTrue(Native950BankTabsAcceptance.has(Native950BankTabs.openEvents(),
                Native950Packets.interfaceEvents(517, 171, 0, 16, Native950ActionBarEvents.DROP_TARGET)));
    }

    @Test public void tabIconsAreDragSourcesAndHeadersAreDropTargets() {
        java.util.List<Native950Packets.Packet> events = Native950BankTabs.openEvents();
        assertTrue(Native950BankTabsAcceptance.has(events,
                Native950Packets.interfaceEvents(517, 170, 0, 16, Native950ActionBarEvents.DRAG_SOURCE)));
        assertTrue(Native950BankTabsAcceptance.has(events,
                Native950Packets.interfaceEvents(517, 169, 0, 16, 14 | Native950ActionBarEvents.DROP_TARGET)));
        assertFalse(Native950BankTabs.handlesDrag(drag(0, A, 170, 2, -1)));
        assertTrue(Native950BankTabs.handlesDrag(drag(0, A, 169, 2, -1)));
    }

    @Test public void sectionHeadingDropsAppendIntoThatSection() {
        seed(A, B, C);
        tab(1, A); normalize();
        assertTrue(Native950BankTabs.handlesDrag(drag(2, B, 205, 2, -1)));
        assertNull(Native950BankTabs.drag(player, drag(2, B, 205, 2, -1)));
        assertArrayEquals(new int[]{A, C, B}, ids());
        assertEquals(1, Native950BankTabs.tabOf(player, C));
        assertNull(Native950BankTabs.drag(player, drag(0, C, 206, 1, -1)));
        assertArrayEquals(new int[]{C, B, A}, ids());
        assertEquals(0, Native950BankTabs.tabOf(player, A));
        assertEquals(-1, Native950BankTabs.dropTab(player, 205, 3));
        for (int component : new int[]{205, 206}) assertTrue(Native950BankTabsAcceptance.has(Native950BankTabs.openEvents(),
                Native950Packets.interfaceEvents(517, component, 0, 15, Native950ActionBarEvents.DROP_TARGET)));
    }

    @Test public void explicitMainTabDepositDoesNotRejoinTheViewedTab() {
        seed(A, B);
        tab(1, A); normalize();
        Native950BankTabs.state(player).viewing = 1;
        player.getBank().bankTabs = new Item[][]{{player.getBank().bankTabs[0][0], player.getBank().bankTabs[0][1], new Item(C, 1)}};
        assertNull(Native950BankTabs.placeInTab(player, 2, 0));
        assertEquals(0, Native950BankTabs.tabOf(player, C));
        assertArrayEquals(new int[]{A, B, C}, ids());
    }

    @Test public void compactingHolesPreservesPlaceholdersAndModifiedItemObjects() {
        Item charged = new Item(A, 1, false, 35);
        Item placeholder = new Item(B, 0);
        player.getBank().bankTabs = new Item[][]{{null, charged, null, placeholder, null}};
        tab(1, B); normalize();
        assertArrayEquals(new int[]{B, A}, ids());
        assertSame(placeholder, player.getBank().bankTabs[0][0]);
        assertSame(charged, player.getBank().bankTabs[0][1]);
        assertEquals(0, player.getBank().bankTabs[0][0].getAmount());
        assertEquals(1, Native950BankTabs.tabs(player));
        assertNull(Native950BankTabs.drag(player, drag(1, B, 217, 0, -1)));
        assertSame(charged, player.getBank().bankTabs[0][0]);
        assertSame(placeholder, player.getBank().bankTabs[0][1]);
    }

    private void seed(int... ids) {
        Item[] rows = new Item[ids.length];
        for (int i = 0; i < ids.length; i++) rows[i] = new Item(ids[i], i + 1);
        player.getBank().bankTabs = new Item[][]{rows};
        normalize();
    }
    private void tab(int tab, int... ids) { for (int id : ids) Native950BankTabs.state(player).tabOf.put(id, tab); }
    private void normalize() { Native950BankTabs.normalize(player); }
    private int[] ids() { return Native950BankTabsAcceptance.ids(player); }
    private static Native950Actions.DragAction drag(int from, int predictedSource, int component, int to, int predictedTarget) {
        return Native950BankTabsAcceptance.drag(from, predictedSource, component, to, predictedTarget);
    }
    private static Native950Actions.DragAction tabDrag(int from, int component, int to) {
        return Native950BankTabsAcceptance.drag(170, from, -1, component, to, -1);
    }
}
