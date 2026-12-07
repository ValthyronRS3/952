package com.rs.game.player.client;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class Native950PriceCheckerTest {
    @Test public void menuChoicesMatchTheRetailAddOptions() {
        assertEquals(1, Native950PriceChecker.choice(1, 40));
        assertEquals(5, Native950PriceChecker.choice(2, 40));
        assertEquals(10, Native950PriceChecker.choice(3, 40));
        assertEquals(3, Native950PriceChecker.choice(2, 3));
        assertEquals(40, Native950PriceChecker.choice(4, 40));
        assertEquals(40, Native950PriceChecker.choice(7, 40));
        assertEquals(0, Native950PriceChecker.choice(10, 40));
        assertEquals(0, Native950PriceChecker.choice(5, 40));
    }

    @Test public void pricesAboveMaxCashStayExact() {
        long workbench = 87_444_063_650L;
        assertEquals(1, Native950PriceChecker.shownAmount(workbench, 1));
        assertEquals(2147483647, Native950PriceChecker.shownAmount(Integer.MAX_VALUE, 1));
        String line = Native950PriceChecker.priceText(workbench);
        assertTrue(line.contains("87,444,063,650"));
        assertFalse(line.contains("2,147,483,647"));
    }

    @Test public void anEmptySheetAcceptsAChosenStackAndGivesItBack() {
        Native950PriceChecker.Sheet sheet = new Native950PriceChecker.Sheet();
        assertEquals(0, occupied(sheet));
        assertEquals(5, Native950PriceChecker.store(sheet, 1511, 5));
        assertEquals(7, Native950PriceChecker.store(sheet, 1511, 7));
        assertEquals(1, occupied(sheet));
        assertEquals(12, sheet.amounts[0]);
        assertEquals(2, Native950PriceChecker.store(sheet, 995, 2));
        assertEquals(5, Native950PriceChecker.withdraw(sheet, 0, 5));
        assertEquals(7, sheet.amounts[0]);
        assertEquals(7, Native950PriceChecker.withdraw(sheet, 0, 100));
        assertEquals(-1, sheet.ids[0]);
        assertEquals(995, sheet.ids[1]);
    }

    @Test public void theTwentyNinthDifferentItemDoesNotFit() {
        Native950PriceChecker.Sheet sheet = new Native950PriceChecker.Sheet();
        for (int id = 1; id <= 28; id++) assertEquals(1, Native950PriceChecker.store(sheet, id, 1));
        assertEquals(-1, Native950PriceChecker.store(sheet, 29, 1));
        assertEquals(4, Native950PriceChecker.store(sheet, 1, 4));
    }

    private static int occupied(Native950PriceChecker.Sheet sheet) {
        int count = 0;
        for (int id : sheet.ids) if (id >= 0) count++;
        return count;
    }
}
