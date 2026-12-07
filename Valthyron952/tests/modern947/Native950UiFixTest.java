package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * r7 uifix: the skybox half of ENVIRONMENT_OVERRIDE (bits 15/16 and the 8 bytes the client's reader skips after
 * bit 16, parser 0x1404025A0) and its composition with the lighting modes in Native950Environment.
 */
public final class Native950UiFixTest {
    private static byte[] b(int... v) { byte[] out = new byte[v.length]; for (int i = 0; i < v.length; i++) out[i] = (byte) v[i]; return out; }

    @Test public void skyOnlyOverrideIsMaskTextureSkyboxEightSkippedBytesAndTransition() {
        byte[] expected = b(0, 0, 0, 0, 0, 1, 0x80, 0, 0x35, 0xeb, 0, 0x6a, 0, 0, 0, 0, 0, 0, 0, 0, 0x13, 0x88);
        assertArrayEquals(expected, Native950Packets.environmentOverride(false, 0, 0, 0, 0, 13803, 106, 5000).payload());
    }

    @Test public void lightingAndSkyTravelInFieldOrder() {
        byte[] expected = b(0, 0, 0, 0, 0, 1, 0x80, 0xc3, 0, 0x11, 0x22, 0x33, 0x3f, 0x80, 0, 0, 0, 0xaa, 0xbb, 0xcc, 0x12, 0x34,
                0x35, 0x2c, 0, 0x94, 0, 0, 0, 0, 0, 0, 0, 0, 0x56, 0x78);
        assertArrayEquals(expected, Native950Packets.environmentOverride(true, 0x112233, 1.0f, 0xaabbcc, 0x1234, 13612, 148, 0x5678).payload());
        // With no sky selected it is byte-for-byte the pre-existing lighting override.
        assertArrayEquals(Native950Packets.environmentLighting(0x112233, 1.0f, 0xaabbcc, 0x1234, 5000).payload(),
                Native950Packets.environmentOverride(true, 0x112233, 1.0f, 0xaabbcc, 0x1234, -1, -1, 5000).payload());
        assertArrayEquals(Native950Packets.clearEnvironment(5000).payload(),
                Native950Packets.environmentOverride(false, 0, 0, 0, 0, -1, -1, 5000).payload());
    }

    @Test public void outOfRangeSkyFieldsNeverReachTheWire() {
        for (int[] bad : new int[][] {{65536, 106, 0}, {13803, 65536, 0}, {13803, 106, -1}, {13803, 106, 65536}}) {
            try { Native950Packets.environmentOverride(false, 0, 0, 0, 0, bad[0], bad[1], bad[2]); fail("accepted " + java.util.Arrays.toString(bad)); }
            catch (IllegalArgumentException expected) { }
        }
    }

    @Test public void onlyTheCacheDerivedRowsHaveAnOverride() {
        assertArrayEquals(new int[] {13612, 148}, Native950UiFix.sky(3));
        assertArrayEquals(new int[] {13813, 98}, Native950UiFix.sky(4));
        assertArrayEquals(new int[] {13803, 106}, Native950UiFix.sky(5));
        assertArrayEquals(new int[] {13812, 93}, Native950UiFix.sky(7));
        assertArrayEquals(new int[] {-1, 104}, Native950UiFix.sky(11));
        assertArrayEquals(new int[] {13810, 163}, Native950UiFix.sky(12));
        java.util.List<Integer> derived = java.util.Arrays.asList(3, 4, 5, 7, 11, 12);
        for (int row = 0; row < 20; row++) if (!derived.contains(row)) assertNull("row " + row, Native950UiFix.sky(row));
    }

    @Test public void onlyTheCacheIdentifiedFiltersHaveAColourRemap() {
        assertEquals(28655, Native950UiFix.remap(5)); assertEquals(0.70f, Native950UiFix.remapWeight(5), 0f);
        assertEquals(16902, Native950UiFix.remap(14)); assertEquals(1f, Native950UiFix.remapWeight(14), 0f);
        assertEquals(16903, Native950UiFix.remap(15)); assertEquals(1f, Native950UiFix.remapWeight(15), 0f);
        for (int row = 0; row < 16; row++) if (row != 5 && row != 14 && row != 15) assertEquals("row " + row, -1, Native950UiFix.remap(row));
    }

    @Test public void colourRemapIsBit17AfterTheSkyboxAsU16AndBigEndianFloat() {
        // mask 0x38000, texture 13803, skybox 106 + 8 skipped bytes, remap 16903 (0x4207), weight 1.0f, transition 5000
        byte[] expected = b(0, 0, 0, 0, 0, 3, 0x80, 0, 0x35, 0xeb, 0, 0x6a, 0, 0, 0, 0, 0, 0, 0, 0, 0x42, 0x07, 0x3f, 0x80, 0, 0, 0x13, 0x88);
        assertArrayEquals(expected, Native950Packets.environmentOverride(false, 0, 0, 0, 0, 13803, 106, 16903, 1f, 5000).payload());
        // A filter alone: mask 0x20000, remap 28655 (0x6fef), weight 0.7f (0x3f333333).
        assertArrayEquals(b(0, 0, 0, 0, 0, 2, 0, 0, 0x6f, 0xef, 0x3f, 0x33, 0x33, 0x33, 0x13, 0x88),
                Native950Packets.environmentOverride(false, 0, 0, 0, 0, -1, -1, 28655, 0.7f, 5000).payload());
        // The skybox alone (Shattered Worlds) leaves bit 15 off.
        assertArrayEquals(b(0, 0, 0, 0, 0, 1, 0, 0, 0, 0x68, 0, 0, 0, 0, 0, 0, 0, 0, 0x13, 0x88),
                Native950Packets.environmentOverride(false, 0, 0, 0, 0, -1, 104, 5000).payload());
        for (float bad : new float[] {0f, -0.5f, 1.5f, Float.NaN})
            try { Native950Packets.environmentOverride(false, 0, 0, 0, 0, -1, -1, 16903, bad, 5000); fail("accepted weight " + bad); }
            catch (IllegalArgumentException expectedFailure) { }
        try { Native950Packets.environmentOverride(false, 0, 0, 0, 0, -1, -1, 65536, 1f, 5000); fail("accepted remap 65536"); }
        catch (IllegalArgumentException expectedFailure) { }
    }

    @Test public void aFilterTravelsWithTheSkyboxAndTheLightingAndClearsAlone() {
        assertArrayEquals(Native950Packets.environmentOverride(false, 0, 0, 0, 0, 13803, 106, 16902, 1f, 5000).payload(),
                Native950Environment.packet(0, 5, 14).payload());
        assertArrayEquals(Native950Packets.environmentOverride(false, 0, 0, 0, 0, -1, -1, 16903, 1f, 5000).payload(),
                Native950Environment.packet(0, 0, 15).payload());
        byte[] night = Native950Environment.packet(5, 0, 5).payload();
        assertEquals(2, night[5] & 255); assertEquals(0xc3, night[7] & 255); // bits 0/1/6/7 and 17
        assertArrayEquals(Native950Packets.clearEnvironment(5000).payload(), Native950Environment.packet(0, 0, 3).payload());
        assertArrayEquals(Native950Packets.clearEnvironment(5000).payload(), Native950Environment.packet(0, 1, 0).payload());
    }

    @Test public void aSavedFilterIsSentAtTheFirstTickAndWhenItChanges() {
        try (Fixture f = new Fixture(5, 15)) {
            Native950Environment.tick(f.player, false, 0);
            assertArrayEquals(Native950Packets.environmentOverride(false, 0, 0, 0, 0, 13803, 106, 16903, 1f, 5000).payload(), f.next().payload());
            Native950Environment.tick(f.player, false, 0); assertNull(f.next());
            Native950Environment.tick(f.player, true, 0);
            assertArrayEquals(Native950Packets.environmentOverride(false, 0, 0, 0, 0, 13803, 106, 16903, 1f, 5000).payload(), f.next().payload());
        }
        try (Fixture f = new Fixture(1, 3)) { // an underived skybox and an underived filter send nothing
            Native950Environment.tick(f.player, true, 0); assertNull(f.next());
        }
    }

    @Test public void aSavedSkyboxIsSentAtTheFirstTickAndAfterARebuildButNotEveryTick() {
        try (Fixture f = new Fixture(5)) {
            Native950Environment.tick(f.player, false, 0);
            assertArrayEquals(Native950Packets.environmentOverride(false, 0, 0, 0, 0, 13803, 106, 5000).payload(), f.next().payload());
            Native950Environment.tick(f.player, false, 0); assertNull(f.next());
            Native950Environment.tick(f.player, true, 0);
            assertArrayEquals(Native950Packets.environmentOverride(false, 0, 0, 0, 0, 13803, 106, 5000).payload(), f.next().payload());
        }
    }

    @Test public void lightingModesKeepTheSkyboxAndDefaultKeepsItToo() {
        try (Fixture f = new Fixture(3)) {
            Native950Environment.tick(f.player, false, 0); f.next();
            Native950Environment.command(f.player, new String[] {"night"});
            byte[] night = f.next().payload();
            assertEquals(0x80, night[6] & 255); assertEquals(0xc3, night[7] & 255); assertEquals(1, night[5] & 255);
            Native950Environment.command(f.player, new String[] {"default"});
            assertArrayEquals(Native950Packets.environmentOverride(false, 0, 0, 0, 0, 13612, 148, 5000).payload(), f.next().payload());
        }
    }

    @Test public void anUnderivedRowSendsNothing() {
        try (Fixture f = new Fixture(1)) {
            Native950Environment.tick(f.player, true, 0); assertNull(f.next());
        }
    }

    private static final class Fixture implements AutoCloseable {
        final EmbeddedChannel channel = new EmbeddedChannel();
        final Player player = Player.createNative950("uifix-test", new WorldTile(3222, 3222, 0), channel);
        Fixture(int skyboxRow) { this(skyboxRow, 0); }
        Fixture(int skyboxRow, int filterRow) {
            player.setActive(true);
            int[] values = new int[Native950SkyboxUi.VARBITS.length];
            values[0] = skyboxRow; // varbit 28041 is the first tag-22 value
            values[1] = filterRow; // varbit 42883 the second
            Native950FeatureState.put(player, Native950SkyboxUi.FEATURE_TAG, Native950SkyboxUi.encode(values));
            while (channel.readOutbound() != null) { }
        }
        Native950Packets.Packet next() { channel.flush(); return channel.readOutbound(); }
        @Override public void close() { Native950Environment.close(player); channel.finishAndReleaseAll(); }
    }
}
