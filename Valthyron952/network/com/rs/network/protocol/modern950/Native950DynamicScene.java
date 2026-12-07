package com.rs.network.protocol.modern950;

import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.util.Objects;

/**
 * The 950 dynamic map region: server opcode 5, size -2.
 *
 * <p>Derived from the client binary in {@code reports/r3-instancing-rebuild-region-derivation.md}.
 * The parser is {@code 0x1400f6750}; it is the only registered handler that reaches the palette
 * scene loader {@code 0x1402fdce0}, which is in turn the only caller of the scene constructor
 * {@code 0x1402ff360} that leaves the map-source slot empty and fills the chunk-palette slot.
 *
 * <p>Body layout (after the optional login player bit stream, which this class never writes):
 * <pre>
 *   b0..b1   centre chunk Y, LITTLE-endian u16, no bias      0x1400f67a1
 *   b2       unused; the parser advances over it, never reads it
 *   b3       NPC index bit width, PLAIN (REBUILD_NORMAL biases this by 128)
 *   b4       map size marker; the parser aborts unless it is exactly 5   0x1400f683b
 *   b5       scene kind; only 0x81..0x84 are accepted, mapping to 4..7   0x1400f6804
 *   b6..b7   centre chunk X, LITTLE-endian u16, no bias      0x1400f67e2
 *   b8..b9   palette origin chunk X, BIG-endian u16          0x1400f68ba
 *   b10..b11 palette origin chunk Y, BIG-endian u16          0x1400f68d6
 *   b12      palette width in chunks                         0x1400f68f9
 *   b13      palette height in chunks                        0x1400f690a
 *   bits     for plane 0..3, x 0..width-1, y 0..height-1:
 *              1 bit; when set, 26 more bits holding the source chunk
 * </pre>
 *
 * <p>The centre chunk fields feed exactly the same scene-base arithmetic as
 * {@code REBUILD_NORMAL} ({@code chunk - [world+0x6a0]/16}, then {@code <<3}, into
 * {@code [world+0x698]} and {@code [world+0x69c]}), so every zone-relative packet in the scene -
 * ground items, objects, projectiles - keeps working unchanged inside an instance.
 *
 * <p>This class is pure: no world, no session, no cache. {@link #decode} exists so tests and
 * acceptances can read a frame back without duplicating the layout.
 */
public final class Native950DynamicScene {

    /** The palette value for "this chunk has no source": the client stores -1 and skips it. */
    public static final int SKIP = -1;

    /** b4. The parser aborts on any other value, exactly as REBUILD_NORMAL's own size byte does. */
    public static final int MAP_SIZE_MARKER = 5;

    /**
     * b5. Wire {@code 0x81} selects internal scene kind 4, which is the branch at
     * {@code 0x1400f6b92} that ALWAYS constructs a fresh scene. Kinds 5 and 7 (wire 0x82/0x84)
     * re-apply a palette to an existing scene and are deliberately not emitted: nothing this
     * project can test distinguishes them from 4 and 6.
     */
    public static final int KIND_CONSTRUCT = 0x81;

    /** The header is 14 bytes; the palette bit stream starts immediately after it. */
    public static final int HEADER_BYTES = 14;

    /** b12/b13 are unsigned bytes, and a dimension of 0 would publish an empty scene. */
    public static final int MAX_DIMENSION = 255;

    private Native950DynamicScene() { }

    // ------------------------------------------------------------------ palette entry

    /**
     * {@code (plane<<24) | (chunkX<<14) | (chunkY<<3) | (rotation<<1)}. Decoded by the client at
     * {@code 0x140316033}: {@code >>24 &3}, {@code >>14 &0x3ff}, {@code >>3 &0x7ff},
     * {@code >>1 &3}. Bit 0 and bits 26..31 are not read; they are written as zero.
     */
    public static int paletteEntry(int sourceChunkX, int sourceChunkY, int sourcePlane, int rotation) {
        if (sourceChunkX < 0 || sourceChunkX > 0x3ff)
            throw new IllegalArgumentException("Source chunk X must fit the client's 10 bits: " + sourceChunkX);
        if (sourceChunkY < 0 || sourceChunkY > 0x7ff)
            throw new IllegalArgumentException("Source chunk Y must fit the client's 11 bits: " + sourceChunkY);
        if (sourcePlane < 0 || sourcePlane > 3)
            throw new IllegalArgumentException("Source plane 0..3 required: " + sourcePlane);
        if (rotation < 0 || rotation > 3)
            throw new IllegalArgumentException("Rotation 0..3 required: " + rotation);
        return (sourcePlane << 24) | (sourceChunkX << 14) | (sourceChunkY << 3) | (rotation << 1);
    }

    public static int entryChunkX(int entry) { return (entry >>> 14) & 0x3ff; }

    public static int entryChunkY(int entry) { return (entry >>> 3) & 0x7ff; }

    public static int entryPlane(int entry) { return (entry >>> 24) & 3; }

    public static int entryRotation(int entry) { return (entry >>> 1) & 3; }

    // ------------------------------------------------------------------ palette

    /**
     * A rectangle of chunk slots in absolute chunk space, four planes deep.
     *
     * <p>The origin must be a multiple of 8. The client turns the origin into a map square with
     * {@code >>3} ({@code 0x1402fdd2a}) and then addresses the palette from
     * {@code square*8 - origin}, so an unaligned origin silently shifts the whole palette under
     * the square it belongs to.
     */
    public static final class Palette {
        private final int baseChunkX;
        private final int baseChunkY;
        private final int width;
        private final int height;
        private final int[][][] entries;

        public Palette(int baseChunkX, int baseChunkY, int width, int height) {
            if (baseChunkX < 0 || baseChunkX > 65535 || baseChunkY < 0 || baseChunkY > 65535)
                throw new IllegalArgumentException("Palette origin must fit the unsigned short wire fields");
            if ((baseChunkX & 7) != 0 || (baseChunkY & 7) != 0)
                throw new IllegalArgumentException("Palette origin must be map-square aligned (a multiple of 8 chunks)");
            if (width < 1 || width > MAX_DIMENSION || height < 1 || height > MAX_DIMENSION)
                throw new IllegalArgumentException("Palette dimensions must be 1.." + MAX_DIMENSION + " chunks");
            this.baseChunkX = baseChunkX;
            this.baseChunkY = baseChunkY;
            this.width = width;
            this.height = height;
            this.entries = new int[4][width][height];
            for (int plane = 0; plane < 4; plane++)
                for (int x = 0; x < width; x++)
                    for (int y = 0; y < height; y++) entries[plane][x][y] = SKIP;
        }

        public int baseChunkX() { return baseChunkX; }
        public int baseChunkY() { return baseChunkY; }
        public int width() { return width; }
        public int height() { return height; }

        /** @return the raw 26-bit entry, or {@link #SKIP}. */
        public int entry(int plane, int offsetX, int offsetY) {
            check(plane, offsetX, offsetY);
            return entries[plane][offsetX][offsetY];
        }

        /** Points one destination slot at a source chunk. Offsets are relative to the origin. */
        public void put(int plane, int offsetX, int offsetY,
                        int sourceChunkX, int sourceChunkY, int sourcePlane, int rotation) {
            check(plane, offsetX, offsetY);
            entries[plane][offsetX][offsetY] = paletteEntry(sourceChunkX, sourceChunkY, sourcePlane, rotation);
        }

        public void clear(int plane, int offsetX, int offsetY) {
            check(plane, offsetX, offsetY);
            entries[plane][offsetX][offsetY] = SKIP;
        }

        /** How many slots carry a source chunk; a scene with none would be a void square. */
        public int mappedCount() {
            int count = 0;
            for (int plane = 0; plane < 4; plane++)
                for (int x = 0; x < width; x++)
                    for (int y = 0; y < height; y++) if (entries[plane][x][y] != SKIP) count++;
            return count;
        }

        private void check(int plane, int offsetX, int offsetY) {
            if (plane < 0 || plane > 3) throw new IllegalArgumentException("Plane 0..3 required: " + plane);
            if (offsetX < 0 || offsetX >= width || offsetY < 0 || offsetY >= height)
                throw new IllegalArgumentException("Palette offset " + offsetX + "," + offsetY
                        + " outside " + width + "x" + height);
        }
    }

    // ------------------------------------------------------------------ encoder

    /**
     * @param centreChunkX the player's own chunk, exactly as {@code Native950Packets.rebuildScene}
     *                     sends it; the client derives the scene origin from it
     * @param npcBits      the NPC index bit width; written PLAIN, not biased by 128
     */
    public static Native950Packets.Packet rebuildRegion(int centreChunkX, int centreChunkY,
                                                        int npcBits, Palette palette) {
        Objects.requireNonNull(palette, "palette");
        if (centreChunkX < 0 || centreChunkX > 2047 || centreChunkY < 0 || centreChunkY > 2047)
            throw new IllegalArgumentException("Scene chunk coordinates must fit the 14-bit world");
        if (npcBits < 0 || npcBits > 255) throw new IllegalArgumentException("npcBits must fit a byte");
        BitWriter out = new BitWriter(HEADER_BYTES + ((4 * palette.width * palette.height * 27) / 8) + 2);
        out.u8(centreChunkY);
        out.u8(centreChunkY >>> 8);
        out.u8(0);
        out.u8(npcBits);
        out.u8(MAP_SIZE_MARKER);
        out.u8(KIND_CONSTRUCT);
        out.u8(centreChunkX);
        out.u8(centreChunkX >>> 8);
        out.u8(palette.baseChunkX >>> 8);
        out.u8(palette.baseChunkX);
        out.u8(palette.baseChunkY >>> 8);
        out.u8(palette.baseChunkY);
        out.u8(palette.width);
        out.u8(palette.height);
        for (int plane = 0; plane < 4; plane++) {
            for (int x = 0; x < palette.width; x++) {
                for (int y = 0; y < palette.height; y++) {
                    int entry = palette.entries[plane][x][y];
                    if (entry == SKIP) {
                        out.bits(1, 0);
                    } else {
                        out.bits(1, 1);
                        out.bits(26, entry);
                    }
                }
            }
        }
        return Native950Packets.packet(ServerPacket.REBUILD_REGION, out.bytes());
    }

    // ------------------------------------------------------------------ decoder (tests only)

    /** A frame read back field by field, so a test asserts the wire and not the encoder's own model. */
    public static final class Decoded {
        public final int centreChunkX, centreChunkY, npcBits, mapSize, kind, baseChunkX, baseChunkY, width, height;
        public final int[][][] entries;
        Decoded(int centreChunkX, int centreChunkY, int npcBits, int mapSize, int kind,
                int baseChunkX, int baseChunkY, int width, int height, int[][][] entries) {
            this.centreChunkX = centreChunkX; this.centreChunkY = centreChunkY; this.npcBits = npcBits;
            this.mapSize = mapSize; this.kind = kind; this.baseChunkX = baseChunkX; this.baseChunkY = baseChunkY;
            this.width = width; this.height = height; this.entries = entries;
        }
        public int entry(int plane, int offsetX, int offsetY) { return entries[plane][offsetX][offsetY]; }
    }

    /** Reads a REBUILD_REGION body the way {@code 0x1400f6750} reads it. */
    public static Decoded decode(byte[] body) {
        Objects.requireNonNull(body, "body");
        if (body.length < HEADER_BYTES) throw new IllegalArgumentException("REBUILD_REGION body shorter than its header");
        int centreChunkY = (body[0] & 255) | ((body[1] & 255) << 8);
        int npcBits = body[3] & 255;
        int mapSize = body[4] & 255;
        int kind = body[5] & 255;
        int centreChunkX = (body[6] & 255) | ((body[7] & 255) << 8);
        int baseChunkX = ((body[8] & 255) << 8) | (body[9] & 255);
        int baseChunkY = ((body[10] & 255) << 8) | (body[11] & 255);
        int width = body[12] & 255;
        int height = body[13] & 255;
        int[][][] entries = new int[4][Math.max(width, 1)][Math.max(height, 1)];
        int bit = HEADER_BYTES * 8;
        for (int plane = 0; plane < 4; plane++) {
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    int present = readBits(body, bit, 1); bit += 1;
                    if (present == 0) { entries[plane][x][y] = SKIP; continue; }
                    entries[plane][x][y] = readBits(body, bit, 26); bit += 26;
                }
            }
        }
        int consumed = (bit + 7) / 8;
        if (consumed != body.length)
            throw new IllegalArgumentException("REBUILD_REGION body is " + body.length
                    + " bytes but its palette ends at " + consumed);
        return new Decoded(centreChunkX, centreChunkY, npcBits, mapSize, kind,
                baseChunkX, baseChunkY, width, height, entries);
    }

    private static int readBits(byte[] data, int bitPosition, int count) {
        int value = 0;
        for (int i = 0; i < count; i++) {
            int position = bitPosition + i;
            int index = position >>> 3;
            if (index >= data.length) throw new IllegalArgumentException("REBUILD_REGION palette is truncated");
            int bit = (data[index] >>> (7 - (position & 7))) & 1;
            value = (value << 1) | bit;
        }
        return value;
    }

    /**
     * Most-significant-bit-first, matching the client reader at {@code 0x1400fef30} and the
     * engine's own {@code OutputStream.writeBits}. The byte cursor the client resumes at is
     * {@code (bitPosition+7)/8} ({@code 0x1400f6b3d}), so the stream is flushed to a byte boundary.
     */
    private static final class BitWriter {
        private byte[] data;
        private int bitPosition;
        BitWriter(int capacity) { data = new byte[Math.max(capacity, 16)]; }
        void u8(int value) { bits(8, value & 255); }
        void bits(int count, int value) {
            ensure(bitPosition + count);
            for (int i = count - 1; i >= 0; i--) {
                int bit = (value >>> i) & 1;
                int index = bitPosition >>> 3;
                if (bit != 0) data[index] |= (byte) (1 << (7 - (bitPosition & 7)));
                bitPosition++;
            }
        }
        private void ensure(int bits) {
            int needed = (bits + 7) / 8;
            if (needed <= data.length) return;
            byte[] grown = new byte[Math.max(needed, data.length * 2)];
            System.arraycopy(data, 0, grown, 0, data.length);
            data = grown;
        }
        byte[] bytes() {
            int length = (bitPosition + 7) / 8;
            byte[] result = new byte[length];
            System.arraycopy(data, 0, result, 0, length);
            return result;
        }
    }
}
