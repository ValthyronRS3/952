package com.rs.game.player.client;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class Native950BrimhavenVinesTest {
    @Test public void eachVineAsksForItsLevelOnlyWhenHeadingFurtherIn() {
        assertEquals(10, Native950BrimhavenVines.level(77371));
        assertTrue(Native950BrimhavenVines.headingIn(77371, 2691, 9564));
        assertFalse(Native950BrimhavenVines.headingIn(77371, 2689, 9564));

        assertEquals(27, Native950BrimhavenVines.level(77373));
        assertTrue(Native950BrimhavenVines.headingIn(77373, 2683, 9568));
        assertFalse(Native950BrimhavenVines.headingIn(77373, 2683, 9570));

        assertEquals(22, Native950BrimhavenVines.level(77375));
        assertTrue(Native950BrimhavenVines.headingIn(77375, 2672, 9499));
        assertFalse(Native950BrimhavenVines.headingIn(77375, 2674, 9499));

        assertEquals(34, Native950BrimhavenVines.level(77377));
        assertTrue(Native950BrimhavenVines.headingIn(77377, 2674, 9479));
        assertEquals(34, Native950BrimhavenVines.level(77379));
        assertTrue(Native950BrimhavenVines.headingIn(77379, 2693, 9482));
        assertFalse(Native950BrimhavenVines.headingIn(77379, 2695, 9482));
    }
}
