package com.rs.game.player.client;

import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

public final class Native950ChatToolbarTest {
    @Test public void missingSaveShowsEveryIconOn() {
        assertArrayEquals(new byte[Native950ChatToolbar.CELLS], Native950ChatToolbar.modes(null));
        assertArrayEquals(new byte[Native950ChatToolbar.CELLS], Native950ChatToolbar.modes(new byte[] {9}));
    }

    @Test public void chosenModeSurvivesTheSave() {
        byte[] modes = new byte[Native950ChatToolbar.CELLS];
        modes[4] = Native950ChatToolbar.OFF;
        modes[6] = Native950ChatToolbar.FRIENDS;
        modes[1] = Native950ChatToolbar.HIDE;
        assertArrayEquals(modes, Native950ChatToolbar.modes(Native950ChatToolbar.encode(modes)));
    }

    @Test public void allChatClanIconIsTheClanVarbit() {
        assertEquals(18803, Native950ChatToolbar.enabledBit(0, 4));
        assertEquals(0, Native950ChatToolbar.hideValue(0));
        assertEquals(1, Native950ChatToolbar.hideValue(1));
    }
}
