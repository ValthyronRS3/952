package modern947;

import com.rs.network.protocol.modern950.Native950DynamicScene;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * The REBUILD_REGION palette encoder, asserted against the layout derived from the client in
 * {@code reports/r3-instancing-rebuild-region-derivation.md}.
 *
 * <p>These are wire assertions, not round trips through the encoder's own model: the header bytes
 * are checked one at a time against the parser's reads at {@code 0x1400f6750}, and the bit stream
 * against the entry decode at {@code 0x140316033}.
 */
public class Native950DynamicSceneTest {

    private static Native950DynamicScene.Palette square(int baseChunkX, int baseChunkY) {
        return new Native950DynamicScene.Palette(baseChunkX, baseChunkY, 8, 8);
    }

    // ---------------------------------------------------------------- the 26-bit entry

    @Test public void entryPacksTheFieldsTheClientDecodes() {
        // 0x140316038 >>24 &3 plane, 0x140316054 >>0xe &0x3ff chunkX,
        // 0x140316050 >>3 &0x7ff chunkY, 0x140316041 >>1 &3 rotation.
        int entry = Native950DynamicScene.paletteEntry(401, 404, 2, 3);
        assertEquals((2 << 24) | (401 << 14) | (404 << 3) | (3 << 1), entry);
        assertEquals(401, Native950DynamicScene.entryChunkX(entry));
        assertEquals(404, Native950DynamicScene.entryChunkY(entry));
        assertEquals(2, Native950DynamicScene.entryPlane(entry));
        assertEquals(3, Native950DynamicScene.entryRotation(entry));
        // Bit 0 and bits 26..31 are never read by the client and must be written as zero.
        assertEquals(0, entry & 1);
        assertEquals(0, entry >>> 26);
    }

    @Test public void entryRefusesFieldsWiderThanTheClientReads() {
        // chunkX is 10 bits and chunkY 11; a wider value would silently alias onto another square.
        refuseEntry(1024, 400, 0, 0);
        refuseEntry(400, 2048, 0, 0);
        refuseEntry(400, 400, 4, 0);
        refuseEntry(400, 400, 0, 4);
        refuseEntry(-1, 400, 0, 0);
    }

    private static void refuseEntry(int x, int y, int plane, int rotation) {
        try {
            Native950DynamicScene.paletteEntry(x, y, plane, rotation);
            fail("Accepted an out-of-range palette entry " + x + "," + y + "," + plane + "," + rotation);
        } catch (IllegalArgumentException expected) {
            assertNotNull(expected.getMessage());
        }
    }

    // ---------------------------------------------------------------- the palette

    @Test public void paletteOriginMustBeMapSquareAligned() {
        // The client turns the origin into a square with >>3 (0x1402fdd2a) and then addresses the
        // palette from square*8 - origin, so an unaligned origin shifts the whole palette.
        assertNotNull(square(400, 408));
        try {
            new Native950DynamicScene.Palette(401, 408, 8, 8);
            fail("Accepted an unaligned palette origin");
        } catch (IllegalArgumentException expected) { /* required */ }
    }

    @Test public void paletteStartsEmptyAndRecordsWhatItHolds() {
        Native950DynamicScene.Palette palette = square(400, 408);
        assertEquals(0, palette.mappedCount());
        assertEquals(Native950DynamicScene.SKIP, palette.entry(0, 0, 0));
        palette.put(0, 1, 2, 50, 51, 0, 0);
        assertEquals(1, palette.mappedCount());
        palette.clear(0, 1, 2);
        assertEquals(0, palette.mappedCount());
    }

    @Test public void paletteRefusesOffsetsOutsideItself() {
        Native950DynamicScene.Palette palette = square(400, 408);
        try { palette.put(0, 8, 0, 50, 50, 0, 0); fail("Accepted x == width"); }
        catch (IllegalArgumentException expected) { /* required */ }
        try { palette.entry(4, 0, 0); fail("Accepted plane 4"); }
        catch (IllegalArgumentException expected) { /* required */ }
    }

    // ---------------------------------------------------------------- the frame

    @Test public void headerMatchesTheParsersReads() {
        Native950DynamicScene.Palette palette = square(480, 616);
        palette.put(0, 3, 4, 401, 404, 0, 0);
        Native950Packets.Packet packet =
                Native950DynamicScene.rebuildRegion(402, 407, 7, palette);
        assertEquals(ServerPacket.REBUILD_REGION, packet.type());
        assertEquals(5, ServerPacket.REBUILD_REGION.opcode());
        assertEquals(-2, ServerPacket.REBUILD_REGION.size());
        byte[] body = packet.payload();

        // b0..b1 centre chunk Y, LITTLE endian, no bias (0x1400f67a1).
        assertEquals(407 & 255, body[0] & 255);
        assertEquals(407 >>> 8, body[1] & 255);
        // b2 is never read; b3 is the NPC bit width PLAIN - REBUILD_NORMAL biases it by 128.
        assertEquals(0, body[2] & 255);
        assertEquals(7, body[3] & 255);
        // b4 must be exactly 5 or the parser aborts at 0x1400f683b.
        assertEquals(Native950DynamicScene.MAP_SIZE_MARKER, body[4] & 255);
        // b5 must be 0x81..0x84; 0x81 selects the always-construct kind 4 (0x1400f6b92).
        assertEquals(Native950DynamicScene.KIND_CONSTRUCT, body[5] & 255);
        assertTrue((body[5] & 255) >= 0x81 && (body[5] & 255) <= 0x84);
        // b6..b7 centre chunk X, LITTLE endian, no bias (0x1400f67e2).
        assertEquals(402 & 255, body[6] & 255);
        assertEquals(402 >>> 8, body[7] & 255);
        // b8..b11 palette origin, BIG endian (0x1400f68ba / 0x1400f68d6).
        assertEquals(480 >>> 8, body[8] & 255);
        assertEquals(480 & 255, body[9] & 255);
        assertEquals(616 >>> 8, body[10] & 255);
        assertEquals(616 & 255, body[11] & 255);
        assertEquals(8, body[12] & 255);
        assertEquals(8, body[13] & 255);
    }

    @Test public void bodyLengthIsTheHeaderPlusTheAlignedBitStream() {
        Native950DynamicScene.Palette palette = square(480, 616);
        // Every slot empty: 4*8*8 = 256 single bits = 32 bytes.
        byte[] empty = Native950DynamicScene.rebuildRegion(402, 407, 7, palette).payload();
        assertEquals(Native950DynamicScene.HEADER_BYTES + 32, empty.length);
        // One mapped slot adds 26 more bits, so the stream is 282 bits, i.e. 36 bytes.
        palette.put(0, 0, 0, 401, 404, 0, 0);
        byte[] one = Native950DynamicScene.rebuildRegion(402, 407, 7, palette).payload();
        assertEquals(Native950DynamicScene.HEADER_BYTES + ((256 + 26 + 7) / 8), one.length);
    }

    @Test public void bitStreamIsPlaneMajorThenXThenY() {
        // The client's loops are plane (0x1400f69c0), then x (0x1400f6aa2), then y (0x1400f6ae0),
        // so the FIRST entry in the stream is [0][0][0] and the second is [0][0][1].
        Native950DynamicScene.Palette palette = new Native950DynamicScene.Palette(0, 0, 2, 2);
        palette.put(0, 0, 1, 401, 404, 0, 1);
        byte[] body = Native950DynamicScene.rebuildRegion(402, 407, 7, palette).payload();
        int first = bit(body, Native950DynamicScene.HEADER_BYTES * 8);
        int second = bit(body, Native950DynamicScene.HEADER_BYTES * 8 + 1);
        assertEquals("plane 0, x 0, y 0 must be the first bit and is unmapped", 0, first);
        assertEquals("plane 0, x 0, y 1 must be the second bit and is mapped", 1, second);
        Native950DynamicScene.Decoded decoded = Native950DynamicScene.decode(body);
        assertEquals(Native950DynamicScene.SKIP, decoded.entry(0, 0, 0));
        assertEquals(Native950DynamicScene.paletteEntry(401, 404, 0, 1), decoded.entry(0, 0, 1));
        assertEquals(Native950DynamicScene.SKIP, decoded.entry(3, 1, 1));
    }

    @Test public void continuousLaboratoryPaletteFitsTheVariableShortFrame() {
        Native950DynamicScene.Palette palette = new Native950DynamicScene.Palette(640, 640, 40, 40);
        for (int p = 0; p < 4; p++) for (int x = 0; x < 40; x++) for (int y = 0; y < 40; y++)
            palette.put(p, x, y, 608 + x, 1120 + y, p, 0);
        byte[] body = Native950DynamicScene.rebuildRegion(656, 678, 7, palette).payload();
        assertEquals(40, body[12] & 255);
        assertEquals(40, body[13] & 255);
        assertEquals(Native950DynamicScene.HEADER_BYTES + 4 * 40 * 40 * 27 / 8, body.length);
        assertTrue(body.length < 65536);
        Native950DynamicScene.Decoded decoded = Native950DynamicScene.decode(body);
        assertEquals(Native950DynamicScene.paletteEntry(647, 1159, 3, 0), decoded.entry(3, 39, 39));
    }

    @Test public void bitsAreWrittenMostSignificantFirst() {
        // 0x1400fef30 shifts the remainder of the current byte LEFT and ORs the next byte in, so
        // the encoder has to be MSB-first or every 26-bit word lands byte-reversed.
        Native950DynamicScene.Palette palette = new Native950DynamicScene.Palette(0, 0, 1, 1);
        int entry = Native950DynamicScene.paletteEntry(0x3ff, 0, 0, 0);
        palette.put(0, 0, 0, 0x3ff, 0, 0, 0);
        byte[] body = Native950DynamicScene.rebuildRegion(0, 0, 7, palette).payload();
        int base = Native950DynamicScene.HEADER_BYTES * 8;
        assertEquals(1, bit(body, base));
        for (int i = 0; i < 26; i++)
            assertEquals("bit " + i + " of the 26-bit word", (entry >>> (25 - i)) & 1, bit(body, base + 1 + i));
    }

    @Test public void decodeReadsBackEveryHeaderField() {
        Native950DynamicScene.Palette palette = square(480, 616);
        palette.put(3, 7, 7, 1023, 2047, 3, 3);
        palette.put(1, 0, 0, 0, 0, 0, 0);
        byte[] body = Native950DynamicScene.rebuildRegion(402, 407, 5, palette).payload();
        Native950DynamicScene.Decoded decoded = Native950DynamicScene.decode(body);
        assertEquals(402, decoded.centreChunkX);
        assertEquals(407, decoded.centreChunkY);
        assertEquals(5, decoded.npcBits);
        assertEquals(5, decoded.mapSize);
        assertEquals(0x81, decoded.kind);
        assertEquals(480, decoded.baseChunkX);
        assertEquals(616, decoded.baseChunkY);
        assertEquals(8, decoded.width);
        assertEquals(8, decoded.height);
        assertEquals(1023, Native950DynamicScene.entryChunkX(decoded.entry(3, 7, 7)));
        assertEquals(2047, Native950DynamicScene.entryChunkY(decoded.entry(3, 7, 7)));
        assertEquals(3, Native950DynamicScene.entryPlane(decoded.entry(3, 7, 7)));
        assertEquals(3, Native950DynamicScene.entryRotation(decoded.entry(3, 7, 7)));
        assertEquals(0, decoded.entry(1, 0, 0));
    }

    @Test public void decodeRefusesATruncatedOrOverlongBody() {
        Native950DynamicScene.Palette palette = square(480, 616);
        byte[] body = Native950DynamicScene.rebuildRegion(402, 407, 7, palette).payload();
        byte[] shortened = new byte[body.length - 1];
        System.arraycopy(body, 0, shortened, 0, shortened.length);
        try { Native950DynamicScene.decode(shortened); fail("Accepted a truncated palette"); }
        catch (IllegalArgumentException expected) { /* required */ }
        byte[] padded = new byte[body.length + 1];
        System.arraycopy(body, 0, padded, 0, body.length);
        try { Native950DynamicScene.decode(padded); fail("Accepted trailing bytes after the palette"); }
        catch (IllegalArgumentException expected) { /* required */ }
    }

    @Test public void centreChunkIsCarriedUnchangedSoZonePacketsStillLineUp() {
        // The client computes the scene base as (centreChunk - [world+0x6a0]/16) << 3 in BOTH
        // rebuild packets. Whatever chunk the static scene would have sent, the dynamic one must
        // send the same one, or every zone-relative packet in the scene shifts.
        for (int chunk = 0; chunk <= 2047; chunk += 337) {
            Native950DynamicScene.Palette palette = square(0, 0);
            byte[] dynamic = Native950DynamicScene.rebuildRegion(chunk, chunk, 7, palette).payload();
            Native950DynamicScene.Decoded decoded = Native950DynamicScene.decode(dynamic);
            assertEquals(chunk, decoded.centreChunkX);
            assertEquals(chunk, decoded.centreChunkY);
        }
    }

    @Test public void rebuildRefusesChunksOutsideTheWorld() {
        Native950DynamicScene.Palette palette = square(0, 0);
        try { Native950DynamicScene.rebuildRegion(2048, 0, 7, palette); fail("Accepted chunk X 2048"); }
        catch (IllegalArgumentException expected) { /* required */ }
        try { Native950DynamicScene.rebuildRegion(0, -1, 7, palette); fail("Accepted a negative chunk"); }
        catch (IllegalArgumentException expected) { /* required */ }
        try { Native950DynamicScene.rebuildRegion(0, 0, 256, palette); fail("Accepted npcBits 256"); }
        catch (IllegalArgumentException expected) { /* required */ }
    }

    @Test public void twoIdenticalPalettesProduceIdenticalFrames() {
        Native950DynamicScene.Palette a = square(480, 616);
        Native950DynamicScene.Palette b = square(480, 616);
        for (int plane = 0; plane < 4; plane++)
            for (int x = 0; x < 8; x++)
                for (int y = 0; y < 8; y++) {
                    a.put(plane, x, y, 400 + x, 600 + y, plane, (x + y) & 3);
                    b.put(plane, x, y, 400 + x, 600 + y, plane, (x + y) & 3);
                }
        assertEquals(4 * 8 * 8, a.mappedCount());
        assertArrayEquals(Native950DynamicScene.rebuildRegion(402, 607, 7, a).payload(),
                Native950DynamicScene.rebuildRegion(402, 607, 7, b).payload());
        // A fully mapped square is 256 entries of 27 bits.
        assertEquals(Native950DynamicScene.HEADER_BYTES + ((256 * 27 + 7) / 8),
                Native950DynamicScene.rebuildRegion(402, 607, 7, a).payload().length);
        assertFalse(java.util.Arrays.equals(
                Native950DynamicScene.rebuildRegion(402, 607, 7, a).payload(),
                Native950DynamicScene.rebuildRegion(403, 607, 7, a).payload()));
    }

    private static int bit(byte[] data, int position) {
        return (data[position >>> 3] >>> (7 - (position & 7))) & 1;
    }
}
