package com.rs.game.player.client;

import org.junit.Test;

import static com.rs.game.player.client.Native950QBarCrawl.*;
import static com.rs.game.player.client.Native950QBarCrawlBars.*;
import static org.junit.Assert.*;

/**
 * Bar Crawl (miniquest) rules that need no cache: the legal rows (stage 0 bare, any subset of the ten signatures while
 * started, all ten at completion), the wiki's ten prices adding up to 208 coins, the bar tables' shape, and the drink
 * damage maths in engine units of 10 LP.
 */
public final class Native950QBarCrawlTest {
    private final Native950QBarCrawl q = new Native950QBarCrawl();

    @Test public void legalRows() {
        assertTrue(q.legal(0, 0));
        assertFalse(q.legal(0, 1));
        for (int flags = 0; flags <= ALL; flags++) assertTrue("started " + flags, q.legal(STARTED, flags));
        assertFalse(q.legal(STARTED, ALL + 1));
        assertFalse(q.legal(STARTED, 1 << 29));
        assertTrue(q.legal(COMPLETE, ALL));
        for (int flags = 0; flags < ALL; flags++) assertFalse("completed " + flags, q.legal(COMPLETE, flags));
        assertFalse(q.legal(3, ALL));
        assertEquals(1023, ALL);
        assertArrayEquals(new int[]{COMPLETE, ALL | Native950QuestRewards.DELIVERED}, q.completedState());
    }

    @Test public void tables() {
        int total = 0;
        for (int price : PRICES) total += price;
        assertEquals("the wiki's 208 coins", 208, total);
        assertEquals(COUNT, BAR_NAMES.length);
        assertEquals(COUNT, PLACES.length);
        assertEquals(COUNT, DRINKS.length);
        assertEquals(COUNT, SERVERS.length);
        assertEquals(COUNT, HOMES.length);
        for (int bar = 0; bar < COUNT; bar++) assertEquals("bar " + bar, SERVERS[bar].length, HOMES[bar].length);
        int[] ids = npcIds();
        for (int i = 0; i < ids.length; i++) for (int j = i + 1; j < ids.length; j++) assertNotEquals(ids[i], ids[j]);
        assertEquals(50, PRICES[BLUE_MOON]);
        assertEquals(70, PRICES[RISING_SUN]);
    }

    @Test public void signatures() {
        for (int bar = 0; bar < COUNT; bar++) {
            assertFalse(Native950QBarCrawl.signed(0, bar));
            assertTrue(Native950QBarCrawl.signed(1 << bar, bar));
            assertTrue(Native950QBarCrawl.signed(ALL, bar));
        }
    }

    @Test public void damage() {
        assertEquals("5 x Constitution 10 = 50 LP = 5 units", 5, fireToadDamage(10));
        assertEquals("5 x 99 = 495 LP, floored to 49 units", 49, fireToadDamage(99));
        assertEquals("a quarter of 100 units", 25, heartStopperDamage(100));
        assertEquals("never lethal", 9, nonLethal(10, 26));
        assertEquals(26, nonLethal(100, 26));
        assertEquals(0, nonLethal(1, 26));
        assertEquals(0, nonLethal(0, 5));
    }
}
