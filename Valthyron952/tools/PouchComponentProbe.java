package com.rs.game.player.client;

import com.rs.cache.Cache;

import java.nio.charset.Charset;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * The half of a 950 component the stock reader cannot reach: its params, its CS2 hooks and its
 * varp/inv/stat transmit lists.
 *
 * <p>A format-11 component cannot be walked forwards from byte 0 - the 910-era reader in this tree
 * has no body decoder for the extra format-11 fields and desynchronises well before the option run
 * (proved below: on 1473:7 the forward walk reads an {@code opBase} of four 0xff bytes). Everything
 * AFTER the option run can be walked forwards perfectly well, though, because the run ends at an
 * unambiguous anchor: an empty {@code targetVerb}, three zero drag bytes and a 0xffff mouse-over
 * cursor. {@link PouchPanelProbe#readTail} already locates that anchor by walking backwards; this
 * probe restarts a forward walk immediately after it and decodes:
 *
 * <pre>  u8 numInts,  numInts x (u24 key, i32 value)
 *  u8 numObjs,  numObjs x (u24 key, versioned string)
 *  21 hooks     (u8 count; each arg u8 type: 0 = i32, 1 = string)
 *  varp / inv / stat / varc / varcstr transmit lists (u8 count; count x i32)</pre>
 *
 * <p>Self-check: the walk must land exactly on the end of the file. A component that does not is
 * printed as DESYNC and its fields must not be believed. 1370:32 - a format-5 component the stock
 * reader decodes correctly and whose live behaviour this project already established - is the
 * calibration row.
 *
 * <p>Usage: {@code s4_probe pouchui tools/PouchComponentProbe.java
 * com.rs.game.player.client.PouchComponentProbe <group>:<file> [...]}
 */
public final class PouchComponentProbe {

    private static final Charset CP1252 = Charset.forName("windows-1252");

    /**
     * The 910 reader's 21 hooks, then the four extra slots a format-11 component carries. The four
     * are named by position only: what they are is not established here, but their presence is -
     * without them the walk stops exactly four bytes short of EOF on every format-11 component and
     * lands exactly on EOF on every format-5 one (see {@code PouchTailCalibration}).
     */
    static final String[] HOOKS = {"onLoad", "onMouseOver", "onMouseLeave", "onTargetLeave",
            "onTargetEnter", "onVarpTransmit", "onInvTransmit", "onStatTransmit", "onTimer", "onOp",
            "onUseOnObj", "onMouseRepeat", "onClick", "onClickRepeat", "onRelease", "onHold", "onDrag",
            "onDragComplete", "onScrollWheel", "onVarcTransmit", "onVarcstrTransmit",
            "format11Hook21", "format11Hook22", "format11Hook23", "format11Hook24"};

    private static final String[] LISTS = {"varpTransmitList", "invTransmitList", "statTransmitList",
            "varcTransmitList", "varcstrTransmitList"};

    private PouchComponentProbe() { }

    private static int p;

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int a = 1; a < args.length; a++) {
            String[] parts = args[a].split(":");
            int group = Integer.parseInt(parts[0]), file = Integer.parseInt(parts[1]);
            byte[] raw = Cache.STORE.getIndexes()[3].getFile(group, file);
            if (raw == null) { System.out.println(group + ":" + file + " absent"); continue; }
            PouchPanelProbe.Head head = PouchPanelProbe.head(raw);
            System.out.println("=== " + group + ":" + file + " len=" + raw.length + " format=" + head.format
                    + " type=" + head.type + " x=" + head.x + " y=" + head.y + " w=" + head.w + " h=" + head.h
                    + " parent=" + head.parent + " hidden=" + head.hidden);
            int anchor;
            try { anchor = anchor(raw); }
            catch (Throwable broken) { System.out.println("  no tail anchor: " + broken); continue; }
            PouchPanelProbe.Tail tail = PouchPanelProbe.readTail(raw);
            System.out.println("  optionMask=" + tail.optionMask + " ops=" + tail.ops
                    + " pause=" + PouchPanelProbe.q(tail.pauseText));
            try { after(raw, anchor); }
            catch (Throwable broken) { System.out.println("  DESYNC after the anchor: " + broken); }
        }
    }

    /** Everything a component declares after its option run. */
    public static final class Decoded {
        public boolean complete;
        public int consumed;
        /** varp, inv, stat, varc, varcstr - in that order, never null. */
        public final int[][] lists = new int[5][];
        public final List<List<Object>> hooks = new ArrayList<List<Object>>();
    }

    /** Parse the params/hooks/transmit-list block that follows the option run. */
    public static Decoded decodeAfterAnchor(byte[] d, int start, boolean print) {
        int format = d[0] & 255;
        // Formats up to 6 carry the 910 reader's 21 hook slots; 9 and 11 carry four more. Both
        // counts are validated by the exact-EOF rate PouchContainerScan prints per format.
        return decodeAfterAnchor(d, start, print, format <= 6 && format != 255 ? 21 : HOOKS.length);
    }

    /** As above, with an explicit hook-slot count (the calibration sweeps both). */
    public static Decoded decodeAfterAnchor(byte[] d, int start, boolean print, int hookCount) {
        Decoded out = new Decoded();
        p = start;
        try {
            int ints = u8(d);
            for (int i = 0; i < ints; i++) {
                int key = u24(d), value = i32(d);
                if (print) System.out.println("  param int " + key + " = " + value);
            }
            int objs = u8(d);
            for (int i = 0; i < objs; i++) {
                int key = u24(d); p++;
                String value = str(d);
                if (print) System.out.println("  param str " + key + " = " + q(value));
            }
            for (int i = 0; i < hookCount; i++) {
                List<Object> args = hook(d);
                out.hooks.add(args);
                if (args != null && print) System.out.println("  " + HOOKS[i] + " = " + args);
            }
            for (int i = 0; i < LISTS.length; i++) {
                out.lists[i] = list(d);
                if (out.lists[i].length > 0 && print)
                    System.out.println("  " + LISTS[i] + " = " + java.util.Arrays.toString(out.lists[i]));
            }
        } catch (Throwable broken) {
            out.consumed = p;
            return out;
        }
        out.consumed = p;
        out.complete = p == d.length;
        return out;
    }

    /** Index just past the 0xffff mouse-over cursor of the option run. */
    public static int anchor(byte[] data) {
        for (int i = data.length - 2; i >= 6; i--) {
            if ((data[i] & 255) != 0xff || (data[i + 1] & 255) != 0xff) continue;
            if (data[i - 1] != 0 || data[i - 2] != 0 || data[i - 3] != 0 || data[i - 4] != 0) continue;
            if (data[i - 5] != 0) continue;
            return i + 2;
        }
        throw new AssertionError("no anchor");
    }

    private static void after(byte[] d, int start) {
        Decoded decoded = decodeAfterAnchor(d, start, true);
        System.out.println(decoded.complete ? "  OK: consumed exactly " + d.length + " bytes"
                : "  DESYNC: stopped at " + decoded.consumed + " of " + d.length);
    }

    private static List<Object> hook(byte[] d) {
        int count = u8(d);
        if (count == 0) return null;
        List<Object> args = new ArrayList<Object>();
        for (int i = 0; i < count; i++) {
            int kind = u8(d);
            if (kind == 0) {
                int value = i32(d);
                args.add(value == -2147483647 ? "<mouse-x>" : value == -2147483646 ? "<mouse-y>"
                        : value == -2147483645 ? "<self>" : value == -2147483644 ? "<op>"
                        : value == -2147483643 ? "<opbase>" : value == -2147483642 ? "<key>"
                        : (Object) Integer.valueOf(value));
            } else if (kind == 1) {
                args.add(q(str(d)));
            } else {
                throw new AssertionError("unknown hook argument type " + kind + " at " + p);
            }
        }
        return args;
    }

    private static int[] list(byte[] d) {
        int count = u8(d);
        int[] out = new int[count];
        for (int i = 0; i < count; i++) out[i] = i32(d);
        return out;
    }

    private static int u8(byte[] d) { return d[p++] & 255; }
    private static int u24(byte[] d) { return (u8(d) << 16) | (u8(d) << 8) | u8(d); }
    private static int i32(byte[] d) { return (u8(d) << 24) | (u8(d) << 16) | (u8(d) << 8) | u8(d); }
    private static String str(byte[] d) {
        int from = p;
        while (d[p] != 0) p++;
        String out = new String(d, from, p - from, CP1252);
        p++;
        return out.isEmpty() ? null : out;
    }
    private static String q(String v) { return v == null ? "<null>" : "\"" + v + "\""; }
}
