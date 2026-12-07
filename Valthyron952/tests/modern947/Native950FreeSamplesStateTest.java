package com.rs.game.player.client;

import org.junit.Test;

import java.io.IOException;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.Assert.*;

/**
 * Feature tag 24 (round 6, economy): the per-player free-sample block, the clock arithmetic and the
 * container stock decoder, without a cache. The acceptance {@code Native950EconomyAcceptance} drives the
 * same code through encrypted inputs; this pins the byte layout and the bounds.
 */
public class Native950FreeSamplesStateTest {

    private static byte[] hex(String h) {
        byte[] out = new byte[h.length() / 2];
        for (int i = 0; i < out.length; i++) out[i] = (byte) Integer.parseInt(h.substring(2 * i, 2 * i + 2), 16);
        return out;
    }

    @Test
    public void aSampleRestocksOneItemAMinuteOrOnePercentOfItsBase() {
        // Wiki "General stores": 1% of the number of items, with a minimum of 1 item, each minute.
        Native950FreeSamples.Entry taken = new Native950FreeSamples.Entry(0, 1000);
        assertEquals(0, Native950FreeSamples.current(taken, 1, 1000));
        assertEquals(1, Native950FreeSamples.current(taken, 1, 1001));
        assertEquals(1, Native950FreeSamples.current(taken, 1, 5000));
        assertEquals(5, Native950FreeSamples.current(taken, 30, 1005));
        assertEquals(30, Native950FreeSamples.current(taken, 30, 1100));
        // 300 bronze bolts: 1% is 3 a minute.
        assertEquals(9, Native950FreeSamples.current(taken, 300, 1003));
        // A clock that went backwards restores nothing and never goes negative.
        assertEquals(0, Native950FreeSamples.current(taken, 30, 900));
        assertEquals(7, Native950FreeSamples.current(null, 7, 0));
    }

    @Test
    public void theBlockRoundTripsAndIsBounded() throws IOException {
        Map<Integer, Native950FreeSamples.Entry> rows = new TreeMap<Integer, Native950FreeSamples.Entry>();
        rows.put(Native950FreeSamples.rowKey(2100, 2), new Native950FreeSamples.Entry(0, 29_600_000));
        rows.put(Native950FreeSamples.rowKey(3100, 0), new Native950FreeSamples.Entry(1, 29_600_001));
        byte[] block = Native950FreeSamples.encode(rows);
        assertEquals(2 + 2 * Native950FreeSamples.ROW_BYTES, block.length);
        Native950FreeSamples.validateSaved(block);
        Map<Integer, Native950FreeSamples.Entry> back = Native950FreeSamples.decode(block);
        assertEquals(2, back.size());
        assertEquals(0, back.get(Native950FreeSamples.rowKey(2100, 2)).amount);
        assertEquals(29_600_001, back.get(Native950FreeSamples.rowKey(3100, 0)).minute);
        assertNull("no rows below base means no block", Native950FreeSamples.encode(new TreeMap<Integer, Native950FreeSamples.Entry>()));
    }

    @Test
    public void malformedBlocksAreRefusedAndReadAsBase() {
        Map<Integer, Native950FreeSamples.Entry> rows = new TreeMap<Integer, Native950FreeSamples.Entry>();
        rows.put(Native950FreeSamples.rowKey(2100, 2), new Native950FreeSamples.Entry(0, 5));
        rows.put(Native950FreeSamples.rowKey(2100, 3), new Native950FreeSamples.Entry(0, 5));
        byte[] good = Native950FreeSamples.encode(rows);
        byte[][] bad = new byte[5][];
        bad[0] = good.clone(); bad[0][0] = 2;                                  // unknown version
        bad[1] = java.util.Arrays.copyOf(good, good.length - 1);             // truncated
        bad[2] = good.clone(); bad[2][1] = 0;                                  // no rows
        bad[3] = good.clone();                                                 // rows out of order
        System.arraycopy(good, 2 + Native950FreeSamples.ROW_BYTES, bad[3], 2, Native950FreeSamples.ROW_BYTES);
        System.arraycopy(good, 2, bad[3], 2 + Native950FreeSamples.ROW_BYTES, Native950FreeSamples.ROW_BYTES);
        bad[4] = good.clone(); bad[4][5] = (byte) 0x80;                        // negative amount
        for (byte[] block : bad) {
            boolean refused = false;
            try { Native950FreeSamples.validateSaved(block); } catch (IOException expected) { refused = true; }
            assertTrue("refused " + java.util.Arrays.toString(block), refused);
            assertTrue("a refused block reads as every sample at base", Native950FreeSamples.decode(block).isEmpty());
        }
        byte[] tooMany = new byte[2 + 65 * Native950FreeSamples.ROW_BYTES];
        tooMany[0] = 1; tooMany[1] = (byte) 65;
        boolean refused = false;
        try { Native950FreeSamples.validateSaved(tooMany); } catch (IOException expected) { refused = true; }
        assertTrue("more than " + Native950FreeSamples.MAX_ROWS + " rows is refused", refused);
    }

    @Test
    public void theContainerStockDecoderReadsOpcode21() {
        // Container 553 as the 950 cache stores it (tools/EconomyInvRawDump.java): size 4, then the
        // stock list tinderbox, hammer, bronze dagger, off-hand bronze dagger, one each.
        byte[] raw = hex("020004" + "1504" + "00024e0001" + "00092b0001" + "0004b50001" + "00645c0001" + "00");
        int[] stock = Native950FreeSamples.decodeContainer(raw, 553);
        assertArrayEquals(new int[]{4, 590, 1, 2347, 1, 1205, 1, 25692, 1}, stock);
        try { Native950FreeSamples.decodeContainer(hex("02000404000000"), 1); fail("opcode 4 is not the 950 stock list"); } catch (IllegalStateException expected) { }
        try { Native950FreeSamples.decodeContainer(hex("0200040000"), 1); fail("bytes after the terminator"); } catch (IllegalStateException expected) { }
        try { Native950FreeSamples.decodeContainer(hex("020004"), 1); fail("no terminator"); } catch (IllegalStateException expected) { }
    }
}
