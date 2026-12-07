package com.rs.game.player.client;

import com.rs.utils.data.parsers.misc.pojos.ShopCurrency;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The bounded currency policy of the native shop and the restock arithmetic, without a cache:
 * which engine currencies map to a client code the 1265 screen prints (script 12750's switch), the
 * item and display varp of each, what is never stock, and the "1% per minute, at least 1" step.
 */
public final class Native950ShopCurrencyPolicyTest {

    @Test
    public void theFiveBoundClientCurrenciesAreTheOnlyFamilies() {
        Native950ShopCurrencies.Family coins = Native950ShopCurrencies.of(ShopCurrency.GP);
        assertNotNull(coins);
        assertTrue(coins.coins());
        assertEquals(0, coins.code);
        assertEquals(995, coins.itemId);
        assertEquals("the coin path keeps the live-tested -1 in varp 306", -1, coins.varpValue());

        Native950ShopCurrencies.Family tokkul = Native950ShopCurrencies.of(ShopCurrency.TOKKUL);
        assertNotNull(tokkul);
        assertFalse(tokkul.coins());
        assertEquals("script 12750 case 2 reads varp 6526", 2, tokkul.code);
        assertEquals(6529, tokkul.itemId);
        assertEquals(6526, tokkul.balanceVarp);
        assertEquals(2, tokkul.varpValue());

        Native950ShopCurrencies.Family sticks = Native950ShopCurrencies.of(ShopCurrency.TRADING_STICKS);
        assertNotNull(sticks);
        assertEquals("script 12750 case 1 counts item 6306 in the backpack", 1, sticks.code);
        assertEquals(6306, sticks.itemId);
        assertEquals("no display varp: the client counts the backpack", -1, sticks.balanceVarp);
        assertEquals(1, sticks.varpValue());

        // Round 3: script 12750's cases 4 and 5 are inv_getnum(93, 31337) and inv_getnum(93, 34338),
        // so both read the backpack like trading sticks and neither has a balance varp to publish.
        Native950ShopCurrencies.Family beans = Native950ShopCurrencies.of(ShopCurrency.MAGIC_BEANS);
        assertNotNull(beans);
        assertEquals("script 12750 case 4 counts item 31337 in the backpack", 4, beans.code);
        assertEquals(31337, beans.itemId);
        assertEquals("no display varp: the client counts the backpack", -1, beans.balanceVarp);
        assertEquals(4, beans.varpValue());

        Native950ShopCurrencies.Family zemomark = Native950ShopCurrencies.of(ShopCurrency.ZEMOMARK);
        assertNotNull(zemomark);
        assertEquals("script 12750 case 5 counts item 34338 in the backpack", 5, zemomark.code);
        assertEquals(34338, zemomark.itemId);
        assertEquals("no display varp: the client counts the backpack", -1, zemomark.balanceVarp);
        assertEquals(5, zemomark.varpValue());

        for (ShopCurrency other : ShopCurrency.values()) {
            if (other == ShopCurrency.GP || other == ShopCurrency.TOKKUL || other == ShopCurrency.TRADING_STICKS
                    || other == ShopCurrency.MAGIC_BEANS || other == ShopCurrency.ZEMOMARK) {
                assertTrue(other.name(), Native950ShopCurrencies.supported(other));
                continue;
            }
            assertNull(other + " is not a 1265 client currency", Native950ShopCurrencies.of(other));
            assertFalse(Native950ShopCurrencies.supported(other));
        }
        assertEquals("one family per bound client code", 5, Native950ShopCurrencies.families().length);
    }

    @Test
    public void clientCodesRoundTrip() {
        assertSame(Native950ShopCurrencies.of(ShopCurrency.GP), Native950ShopCurrencies.byCode(0));
        assertSame(Native950ShopCurrencies.of(ShopCurrency.TRADING_STICKS), Native950ShopCurrencies.byCode(1));
        assertSame(Native950ShopCurrencies.of(ShopCurrency.TOKKUL), Native950ShopCurrencies.byCode(2));
        assertSame(Native950ShopCurrencies.of(ShopCurrency.MAGIC_BEANS), Native950ShopCurrencies.byCode(4));
        assertSame(Native950ShopCurrencies.of(ShopCurrency.ZEMOMARK), Native950ShopCurrencies.byCode(5));
        // 3, 6 and 7 read saved balances this server does not keep; 8 is not a case of script 12750.
        for (int code : new int[]{-1, 3, 6, 7, 8}) assertNull("code " + code, Native950ShopCurrencies.byCode(code));
        assertNull(Native950ShopCurrencies.of(null));
    }

    @Test
    public void currencyItemsAreNeverStock() {
        for (int id : new int[]{995, 6529, 6306, 8951, 31337, 34338, 37753}) assertTrue("item " + id, Native950ShopCurrencies.isCurrencyItem(id));
        for (int id : new int[]{554, 1349, 1931, 6313, 1625, 0, -1}) assertFalse("item " + id, Native950ShopCurrencies.isCurrencyItem(id));
    }

    @Test
    public void restockMovesOnePercentPerMinuteAtLeastOne() {
        assertEquals("one minute of the in-game clock", 100, Native950ShopStock.RESTOCK_TICKS);
        assertEquals(1, Native950ShopStock.step(0));
        assertEquals(1, Native950ShopStock.step(1));
        assertEquals(1, Native950ShopStock.step(99));
        assertEquals(1, Native950ShopStock.step(199));
        assertEquals(2, Native950ShopStock.step(200));
        assertEquals(21, Native950ShopStock.step(2100));
        assertEquals(70, Native950ShopStock.step(7000));
        assertTrue(Native950ShopStock.PLAYER_SHELVES > 0 && Native950ShopStock.TOTAL_SHELVES >= Native950ShopStock.PLAYER_SHELVES);
    }
}
