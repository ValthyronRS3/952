package com.rs.game.player.client;
import org.junit.Test;
import static org.junit.Assert.*;

public final class Native950WeeklyShopStockTest {
    @Test public void accumulatesOnlyCrossedDaysAndCapsSafely() {
        assertEquals(0, Native950WeeklyShopStock.accumulate(0,2100,300,0));
        assertEquals(300, Native950WeeklyShopStock.accumulate(0,2100,300,1));
        assertEquals(900, Native950WeeklyShopStock.accumulate(0,2100,300,3));
        assertEquals(2100, Native950WeeklyShopStock.accumulate(2000,2100,300,1));
        assertEquals(2100, Native950WeeklyShopStock.accumulate(0,2100,300,Integer.MAX_VALUE));
        assertEquals(2100, Native950WeeklyShopStock.accumulate(Integer.MAX_VALUE,2100,300,1));
    }
    @Test public void clockCountsBoundariesWithoutStartupOrRollbackRefills() {
        final long[] now={10*Native950ShopRestock.DAY_MILLIS-1};
        Native950ShopRestock.clock(()->now[0]);
        try {
            assertEquals(0,Native950ShopRestock.consumeElapsedDays());
            now[0]++;assertEquals(1,Native950ShopRestock.consumeElapsedDays());
            assertEquals(0,Native950ShopRestock.consumeElapsedDays());
            now[0]-=Native950ShopRestock.DAY_MILLIS;assertEquals(0,Native950ShopRestock.consumeElapsedDays());
            now[0]+=Native950ShopRestock.DAY_MILLIS;assertEquals(0,Native950ShopRestock.consumeElapsedDays());
            now[0]+=3*Native950ShopRestock.DAY_MILLIS;assertEquals(3,Native950ShopRestock.consumeElapsedDays());
            now[0]+=30*Native950ShopRestock.DAY_MILLIS;assertEquals(7,Native950ShopRestock.consumeElapsedDays());
        } finally {Native950ShopRestock.clock(null);}
    }
}
