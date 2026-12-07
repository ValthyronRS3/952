package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.ByteBuffer;
import org.junit.*;
import static org.junit.Assert.*;

/**
 * SKILLS15 firemaking: the incense effect formulas (Template:Incense sticks effects, Incense sticks#Multiple effects,
 * Fellstalk incense sticks#Effect) and the tag-181 version-2 save block.
 */
public class Native950FiremakingIncenseTest {
    private EmbeddedChannel channel;
    private Player p;
    @Before public void setUp() {
        channel = new EmbeddedChannel();
        p = Player.createNative950("incense-test", new WorldTile(3217, 3258, 0), channel);
    }
    @After public void close() { channel.finishAndReleaseAll(); }

    /** Burn block: herbs given as {herb, potency}, each with 500 ticks left. */
    private static byte[] block(int[]... rows) {
        ByteBuffer out = ByteBuffer.allocate(1 + rows.length * 6).put((byte) rows.length);
        for (int[] r : rows) out.put((byte) (r[0] + 1)).putShort((short) 500).put((byte) r[1]).putShort((short) 0);
        return out.array();
    }
    private void burn(Native950FiremakingIncense.Herb herb, int potency) {
        Native950FiremakingIncense.restore(p, block(new int[]{herb.ordinal(), potency}), 0);
    }

    @Test public void chanceHerbsMatchTheTemplateMaxima() {
        Object[][] maxima = { {Native950FiremakingIncense.Herb.GUAM, 4000}, {Native950FiremakingIncense.Herb.TARROMIN, 10000},
                {Native950FiremakingIncense.Herb.TOADFLAX, 5000}, {Native950FiremakingIncense.Herb.WERGALI, 200},
                {Native950FiremakingIncense.Herb.AVANTOE, 2000}, {Native950FiremakingIncense.Herb.BLOODWEED, 1000},
                {Native950FiremakingIncense.Herb.CADANTINE, 1000}, {Native950FiremakingIncense.Herb.DWARF_WEED, 800} };
        for (Object[] row : maxima) {
            Native950FiremakingIncense.Herb herb = (Native950FiremakingIncense.Herb) row[0];
            assertEquals(herb + " not burning", 0, Native950FiremakingIncense.chanceBasisPoints(p, herb));
            burn(herb, 1);
            assertEquals(herb + " potency 1", (int) (Integer) row[1] / 4, Native950FiremakingIncense.chanceBasisPoints(p, herb));
            burn(herb, 4);
            assertEquals(herb + " potency 4 (template maximum)", (int) (Integer) row[1], Native950FiremakingIncense.chanceBasisPoints(p, herb));
        }
    }

    @Test public void rollsUseTheChance() {
        burn(Native950FiremakingIncense.Herb.GUAM, 2); // 20 %
        java.util.function.IntUnaryOperator old = Native950FiremakingIncense.rolls;
        try {
            Native950FiremakingIncense.rolls = n -> 1999;
            assertTrue(Native950FiremakingIncense.guamExtraLog(p));
            Native950FiremakingIncense.rolls = n -> 2000;
            assertFalse(Native950FiremakingIncense.guamExtraLog(p));
            assertFalse("not burning: no effect", Native950FiremakingIncense.toadflaxAvoidFail(p));
        } finally { Native950FiremakingIncense.rolls = old; }
    }

    @Test public void multipliersAndFlatValues() {
        Native950FiremakingIncense.restore(p, block(new int[]{Native950FiremakingIncense.Herb.IRIT.ordinal(), 3},
                new int[]{Native950FiremakingIncense.Herb.MARRENTILL.ordinal(), 2}), 0);
        // Incense sticks#Multiple effects: potency 3 irit (75%) + potency 2 marrentill (25%) = 81.25 % reduction.
        assertEquals(0.1875, Native950FiremakingIncense.poisonDamageFactor(p), 1e-9);
        burn(Native950FiremakingIncense.Herb.IRIT, 4);
        assertEquals("irit maximum 100 % reduction", 0.0, Native950FiremakingIncense.poisonDamageFactor(p), 1e-9);
        burn(Native950FiremakingIncense.Herb.MARRENTILL, 4);
        assertEquals("marrentill maximum 50 %", 0.5, Native950FiremakingIncense.poisonDamageFactor(p), 1e-9);
        burn(Native950FiremakingIncense.Herb.KWUARM, 4);
        assertEquals(1.10, Native950FiremakingIncense.weaponPoisonFactor(p), 1e-9);
        burn(Native950FiremakingIncense.Herb.RANARR, 4);
        assertEquals(4, Native950FiremakingIncense.prayerBonus(p));
        burn(Native950FiremakingIncense.Herb.HARRALANDER, 4);
        assertEquals(2.0, Native950FiremakingIncense.restRunEnergyFactor(p), 1e-9);
        burn(Native950FiremakingIncense.Herb.SNAPDRAGON, 4);
        assertEquals("restores stats ... up to a maximum 200% increase", 3.0, Native950FiremakingIncense.statRestoreFactor(p), 1e-9);
        burn(Native950FiremakingIncense.Herb.SPIRIT_WEED, 4);
        assertEquals(1.4, Native950FiremakingIncense.familiarPointsFactor(p), 1e-9);
        burn(Native950FiremakingIncense.Herb.TORSTOL, 4);
        assertEquals("up to a maximum 2% increase", 1.02, Native950FiremakingIncense.xpFactor(p), 1e-9);
        burn(Native950FiremakingIncense.Herb.LANTADYME, 4);
        assertEquals("2 minute maximum (200 ticks)", 200, Native950FiremakingIncense.potionExtensionTicks(p, 600));
        assertEquals("under 6 minutes: no extension", 0, Native950FiremakingIncense.potionExtensionTicks(p, 599));
        assertEquals(480000L, Native950PotionEffects.duration(p, 360000L));
        assertEquals(800, Native950PotionEffects.durationTicks(p, 600));
        assertEquals(300, Native950PotionEffects.durationTicks(p, 300));
        double[] fellstalk = {1.0, 1.01, 1.0201, 1.030301, 1.04060401}; // +1%, +2.01%, +3.03%, +4.06%
        for (int potency = 1; potency <= 4; potency++) {
            burn(Native950FiremakingIncense.Herb.FELLSTALK, potency);
            assertEquals(fellstalk[potency], Native950FiremakingIncense.eliteSpawnFactor(p), 1e-9);
        }
        Native950FiremakingIncense.forget(p);
        assertEquals(1.0, Native950FiremakingIncense.xpFactor(p), 0);
        assertEquals(0, Native950FiremakingIncense.prayerBonus(p));
    }

    @Test public void saveBlockRoundTripsAndRejectsCorruption() {
        Native950FiremakingIncense.restore(p, block(new int[]{0, 2}, new int[]{16, 4}), 0);
        byte[] saved = Native950FiremakingState.capture(p);
        assertNotNull(saved);
        assertEquals("incense makes the record version 2", 2, saved[0]);
        assertTrue(Native950FiremakingState.validSaved(saved));
        Native950FiremakingIncense.forget(p);
        Native950FiremakingState.restore(p, saved);
        assertEquals(2, Native950FiremakingIncense.potency(p, Native950FiremakingIncense.Herb.GUAM));
        assertEquals(4, Native950FiremakingIncense.potency(p, Native950FiremakingIncense.Herb.TORSTOL));
        assertEquals(500, Native950FiremakingIncense.remainingTicks(p, Native950FiremakingIncense.Herb.TORSTOL));
        // Without incense the record stays the original 6-byte version 1 layout.
        Native950FiremakingIncense.forget(p);
        byte[] v1 = Native950FiremakingState.encode(300000, 2);
        assertEquals(6, v1.length);
        assertEquals(1, v1[0]);
        long now = 1700000000000L;
        Native950FiremakingState.restore(p, v1, now);
        assertArrayEquals(v1, Native950FiremakingState.capture(p, now));
        // Corrupt blocks grant nothing: duplicate herb, potency 5, over-cap time, wrong length.
        byte[] head = java.util.Arrays.copyOf(v1, 6); head[0] = 2;
        for (byte[] bad : new byte[][]{ block(new int[]{0, 1}, new int[]{0, 2}), block(new int[]{0, 5}),
                ByteBuffer.allocate(7).put((byte) 1).put((byte) 1).putShort((short) 6001).put((byte) 1).putShort((short) 0).array(),
                new byte[]{1, 1, 0} }) {
            byte[] record = new byte[6 + bad.length];
            System.arraycopy(head, 0, record, 0, 6); System.arraycopy(bad, 0, record, 6, bad.length);
            assertFalse(Native950FiremakingState.validSaved(record));
            Native950FiremakingState.restore(p, record);
            assertTrue(Native950FiremakingIncense.burning(p).isEmpty());
        }
    }
}
