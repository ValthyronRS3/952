package com.rs.game.player.client;

import com.rs.cache.Cache;

import java.nio.charset.Charset;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Raw-byte dump of an interface group's components for the 950 cache.
 *
 * <p>{@code IComponentDefinitions.getInterface} refuses every 950 group whose files are format 11
 * ("if1"), and the stock reader has no body decoder for a type-10 button, so neither can be used to
 * look at the backpack pane. This probe reads the header forwards (everything up to the body is
 * type-independent) and the fixed option run backwards from the {@code targetVerb} /
 * mouse-over-cursor anchor, exactly as {@code DestroyEventMaskProbe} does, and prints both.
 *
 * <p>Usage: {@code s4_probe pouchui tools/PouchPanelProbe.java
 * com.rs.game.player.client.PouchPanelProbe <group> [<group> ...]}
 */
public final class PouchPanelProbe {

    private static final Charset CP1252 = Charset.forName("windows-1252");

    private PouchPanelProbe() { }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int a = 1; a < args.length; a++) {
            int group = Integer.parseInt(args[a]);
            int last = Cache.STORE.getIndexes()[3].getLastFileId(group);
            System.out.println("=== group " + group + " files=0.." + last);
            for (int file = 0; file <= last; file++) {
                byte[] raw;
                try { raw = Cache.STORE.getIndexes()[3].getFile(group, file); }
                catch (RuntimeException missing) { continue; }
                if (raw == null) continue;
                Head head = head(raw);
                Tail tail;
                try { tail = readTail(raw); } catch (Throwable broken) { tail = null; }
                System.out.println(group + ":" + file + " len=" + raw.length
                        + " format=" + head.format + " type=" + head.type + " content=" + head.contentType
                        + " name=" + q(head.name)
                        + " x=" + head.x + " y=" + head.y + " w=" + head.w + " h=" + head.h
                        + " parent=" + head.parent + " hidden=" + head.hidden
                        + (tail == null ? "  [tail unreadable]"
                        : "  optionMask=" + tail.optionMask + " opBase=" + q(tail.opBase)
                        + " ops=" + tail.ops + " pause=" + q(tail.pauseText)
                        + " verb=" + q(tail.targetVerb) + " -> " + verdict(tail)));
            }
        }
    }

    /** What the component asks the client to send, from its native mask alone. */
    static String verdict(Tail tail) {
        if ((tail.optionMask & 1) != 0) return "dialogue opcode 101 (pause button, slot -1)";
        StringBuilder out = new StringBuilder();
        for (int op = 1; op <= 10; op++) if ((tail.optionMask & (1 << op)) != 0) out.append(out.length() == 0 ? "" : "+").append("IF_BUTTON op").append(op);
        return out.length() == 0 ? "nothing (no pause bit, no op bits)" : out.toString();
    }

    static final class Head {
        int format, type, contentType, x, y, w, h, parent;
        boolean hidden;
        String name;
    }

    static final class Tail {
        int optionMask;
        String opBase, pauseText, targetVerb;
        List<String> ops = new ArrayList<String>();
    }

    /** Everything before the type-specific body; identical for every component format/type. */
    static Head head(byte[] d) {
        Head h = new Head();
        int p = 0;
        h.format = d[p++] & 255;
        if (h.format == 255) h.format = -1;
        h.type = d[p++] & 255;
        if ((h.type & 0x80) != 0) {
            h.type &= 0x7f;
            int start = p;
            while (d[p] != 0) p++;
            h.name = new String(d, start, p - start, CP1252);
            p++;
        }
        h.contentType = u16(d, p); p += 2;
        h.x = s16(d, p); p += 2;
        h.y = s16(d, p); p += 2;
        h.w = u16(d, p); p += 2;
        h.h = u16(d, p); p += 2;
        p += 4; // the four aspect bytes
        int parent = u16(d, p); p += 2;
        h.parent = parent == 65535 ? -1 : parent;
        h.hidden = ((d[p] & 255) & 1) != 0;
        return h;
    }

    /**
     * Walk the fixed option run backwards. The anchor is an empty targetVerb plus three zero drag
     * bytes immediately before a 0xffff mouse-over cursor, with a string terminator in front.
     * Identical to DestroyEventMaskProbe.readTail, extended to report opBase and targetVerb.
     */
    static Tail readTail(byte[] data) {
        for (int i = data.length - 2; i >= 6; i--) {
            if ((data[i] & 255) != 0xff || (data[i + 1] & 255) != 0xff) continue;
            if (data[i - 1] != 0 || data[i - 2] != 0 || data[i - 3] != 0 || data[i - 4] != 0) continue;
            if (data[i - 5] != 0) continue; // the pauseText terminator
            Tail tail = readTailAt(data, i);
            if (tail != null) { tail.targetVerb = ""; return tail; }
        }
        throw new AssertionError("No IF3 tail anchor (empty targetVerb + 0xffff cursor) in this component");
    }

    private static Tail readTailAt(byte[] data, int cursor) {
        Tail tail = new Tail();
        int at = cursor - 5;
        int start = stringStart(data, at);
        tail.pauseText = at == start ? null : new String(data, start, at - start, CP1252);
        for (int count = 0; count <= 10; count++) {
            List<String> ops = new ArrayList<String>();
            int at2 = start;
            boolean ok = true;
            for (int i = 0; i < count && ok; i++) {
                int end = at2 - 1;
                if (end < 1 || data[end] != 0) { ok = false; break; }
                int from = stringStart(data, end);
                if (from == end) { ok = false; break; }
                ops.add(0, new String(data, from, end - from, CP1252));
                at2 = from;
            }
            if (!ok) continue;
            int menuMaskAt = at2 - 1;
            if (menuMaskAt < 5 || (data[menuMaskAt] & 0xf) != count) continue;
            int opBaseEnd = menuMaskAt - 1;
            if (opBaseEnd < 4 || data[opBaseEnd] != 0) continue;
            int opBaseStart = stringStart(data, opBaseEnd);
            int rateAt = opBaseStart - 1;
            if (rateAt < 3 || data[rateAt] != 0) continue;
            tail.ops = ops;
            tail.opBase = opBaseEnd == opBaseStart ? null
                    : new String(data, opBaseStart, opBaseEnd - opBaseStart, CP1252);
            tail.optionMask = ((data[rateAt - 3] & 255) << 16) | ((data[rateAt - 2] & 255) << 8)
                    | (data[rateAt - 1] & 255);
            return tail;
        }
        return null;
    }

    static int stringStart(byte[] data, int terminator) {
        int start = terminator;
        while (start > 0) {
            int b = data[start - 1] & 255;
            if (b < 32 || b > 126) break;
            start--;
        }
        return start;
    }

    private static int u16(byte[] d, int p) { return ((d[p] & 255) << 8) | (d[p + 1] & 255); }
    private static int s16(byte[] d, int p) { int v = u16(d, p); return v > 32767 ? v - 65536 : v; }
    static String q(String value) { return value == null ? "<null>" : "\"" + value + "\""; }
}
