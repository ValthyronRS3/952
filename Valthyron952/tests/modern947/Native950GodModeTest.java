package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/** ;;god: no life point loss and no death while on; outgoing damage untouched; session-only. */
public class Native950GodModeTest {
    private EmbeddedChannel channel;
    private Player player;

    @Before public void login() {
        channel = new EmbeddedChannel();
        player = Player.createNative950("god-mode", new WorldTile(3222, 3218, 0), channel);
    }

    @After public void logout() { channel.finishAndReleaseAll(); }

    @Test public void isADevelopmentCommand() {
        assertTrue(Native950DevelopmentCommands.isCommand(";;god"));
        assertTrue(Native950DevelopmentCommands.isCommand(";;god off"));
    }

    @Test public void offByDefaultAndDamageApplies() {
        assertFalse(Native950GodMode.active(player));
        int max = player.getMaxHitpoints();
        player.setHitpoints(max);
        player.setHitpoints(max - 50);
        assertEquals(max - 50, player.getHitpoints());
    }

    @Test public void onBlocksEveryLossAndDeath() {
        player.setHitpoints(10);
        assertTrue(Native950GodMode.command(player, new String[0]).startsWith("God mode ON"));
        assertTrue(Native950GodMode.active(player));
        int max = player.getMaxHitpoints();
        assertEquals("turning it on heals to full", max, player.getHitpoints());
        player.setHitpoints(0); // direct native write (melee/boss damage, scripted kills)
        assertEquals(max, player.getHitpoints());
        player.removeHitpoints(new Hit(player, max * 3, Hit.HitLook.REGULAR_DAMAGE)); // legacy/applyHit path
        assertEquals(max, player.getHitpoints());
        assertFalse(player.isDead());
        player.setHitpoints(max + 100); // healing and boosts above the cap still work
        assertEquals(max + 100, player.getHitpoints());
    }

    @Test public void offRestoresNormalDamage() {
        Native950GodMode.command(player, new String[] {"on"});
        assertTrue(Native950GodMode.command(player, new String[] {"off"}).startsWith("God mode OFF"));
        int max = player.getMaxHitpoints();
        player.setHitpoints(max - 70);
        assertEquals(max - 70, player.getHitpoints());
        assertTrue(Native950GodMode.command(player, new String[] {"bogus"}).startsWith("Usage"));
    }

    @Test public void damageMultiplierScalesOutgoingHitsOnly() {
        assertEquals(1, Native950GodMode.damageMultiplier(player));
        assertEquals(250, Native950GodMode.scaleOutgoing(player, 250));
        assertTrue(Native950GodMode.command(player, new String[] {"dmg", "50"}).startsWith("Damage multiplier x50"));
        assertEquals(12500, Native950GodMode.scaleOutgoing(player, 250));
        assertEquals(0, Native950GodMode.scaleOutgoing(player, 0));
        assertTrue(Native950GodMode.command(player, new String[] {"dmg", "x2000"}).startsWith("Damage multiplier x" + Native950GodMode.MAX_DAMAGE_MULTIPLIER));
        assertEquals(Integer.MAX_VALUE, Native950GodMode.scaleOutgoing(player, Integer.MAX_VALUE));
        assertFalse("the multiplier does not turn on god mode", Native950GodMode.active(player));
        assertTrue(Native950GodMode.command(player, new String[] {"dmg", "banana"}).startsWith("Usage"));
        assertTrue(Native950GodMode.command(player, new String[] {"dmg", "off"}).startsWith("Damage multiplier OFF"));
        assertEquals(250, Native950GodMode.scaleOutgoing(player, 250));
    }

    @Test public void aNewLoginStartsWithGodModeOff() {
        Native950GodMode.set(player, true);
        EmbeddedChannel other = new EmbeddedChannel();
        try {
            Player next = Player.createNative950("god-mode", new WorldTile(3222, 3218, 0), other);
            assertFalse(Native950GodMode.active(next));
        } finally { other.finishAndReleaseAll(); }
    }
}
