package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Read-only probe for the one question the first Destroy pass guessed at: how a 1183 button asks
 * the client to submit a click.
 *
 * <p>An IF3 component ends with a fixed run of fields, in this order: the 3-byte native
 * {@code optionMask}, a key-rate byte, the {@code opBase} string, a nibble-packed menu-option
 * count, that many option strings, the {@code pauseText}, three drag bytes, {@code targetVerb},
 * and finally the 2-byte mouse-over cursor. The 910-era reader in this tree decodes that run
 * correctly for a format-5 layer (1370:30, 1370:32) but desynchronises on a 950 format-11 type-10
 * button (1183:6/7/8) because it has no body reader for type 10, so the fields have to be read
 * back from the tail instead.
 *
 * <p>This probe does both and cross-checks them: it anchors on the terminated-empty targetVerb and
 * the 0xffff mouse-over cursor at the end of that run, walks backwards through pauseText, the menu
 * options, opBase and the key-rate byte to the optionMask, and then - for every component the
 * stock reader can decode - requires the two to agree. 1370:30 (mask 1, pauseText "Select") and
 * 1370:32 (mask 2, op "Close") are the calibration pair: both are already live-verified in this
 * project, 30 as a pause target answered on dialogue opcode 101 and 32 as an ordinary IF_BUTTON.
 *
 * <p>Usage: {@code s4_probe destroyfix tools/DestroyEventMaskProbe.java
 * com.rs.game.player.client.DestroyEventMaskProbe}
 */
public final class DestroyEventMaskProbe {

    private static final int[][] TARGETS = {
        {1183, 6}, {1183, 7}, {1183, 8},   // the confirm-destroy button row
        {1186, 8}, {1184, 15}, {1191, 15}, // the chatbox continue targets on the same 1477:750 host
        {1370, 30}, {1370, 32},            // the live-verified calibration pair
    };

    private DestroyEventMaskProbe() { }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int agreed = 0;
        for (int[] target : TARGETS) {
            byte[] raw = Cache.STORE.getIndexes()[3].getFile(target[0], target[1]);
            if (raw == null) { System.out.println(target[0] + ":" + target[1] + " absent"); continue; }
            Tail tail = readTail(raw);
            Reference reference = reference(raw, target[0], target[1]);
            System.out.println(target[0] + ":" + target[1]
                    + " len=" + raw.length
                    + " optionMask=" + tail.optionMask
                    + " ops=" + tail.ops
                    + " pauseText=" + quote(tail.pauseText)
                    + "  -> submits " + verdict(tail)
                    + "   [stock reader: " + reference + "]");
            if (reference.usable) {
                require(reference.optionMask == tail.optionMask,
                        "Tail parse disagrees with the stock reader on the optionMask of "
                                + target[0] + ":" + target[1]);
                require(String.valueOf(reference.pauseText).equals(String.valueOf(tail.pauseText)),
                        "Tail parse disagrees with the stock reader on the pauseText of "
                                + target[0] + ":" + target[1]);
                agreed++;
            }
        }
        System.out.println("PASS: tail parse agrees with the stock IF3 reader on " + agreed
                + " calibration component(s); mask 1 + pauseText means dialogue opcode 101, mask 2 means IF_BUTTON");
    }

    /** What the component asks the client to send, from its native mask alone. */
    private static String verdict(Tail tail) {
        if ((tail.optionMask & 1) != 0) return "dialogue opcode 101 (pause button, slot -1)";
        if ((tail.optionMask & 2) != 0) return "IF_BUTTON option 1";
        return "nothing (no pause bit, no op1)";
    }

    private static final class Tail {
        int optionMask;
        String pauseText;
        List<String> ops = new ArrayList<String>();
    }

    private static final class Reference {
        boolean usable;
        int optionMask = -1;
        String pauseText;
        public String toString() { return usable ? "optionMask=" + optionMask + " pauseText=" + quote(pauseText)
                : "desynchronised, cannot be trusted"; }
    }

    /**
     * Walk the fixed tail backwards from the mouse-over cursor. The anchor is unambiguous for
     * these components: an empty targetVerb and three zero drag bytes immediately before a 0xffff
     * cursor, with a string terminator in front of them.
     */
    private static Tail readTail(byte[] data) {
        // The run appears once, near the end; everything after it is the params/hook block. Walk
        // the candidate anchors from the back and keep the last one that parses self-consistently.
        for (int i = data.length - 2; i >= 6; i--) {
            if ((data[i] & 255) != 0xff || (data[i + 1] & 255) != 0xff) continue;
            if (data[i - 1] != 0 || data[i - 2] != 0 || data[i - 3] != 0 || data[i - 4] != 0) continue;
            if (data[i - 5] != 0) continue; // the pauseText terminator
            Tail tail = readTailAt(data, i);
            if (tail != null) return tail;
        }
        throw new AssertionError("No IF3 tail anchor (empty targetVerb + 0xffff cursor) in this component");
    }

    /** One attempt at the backward walk; null when the bytes do not line up as that run. */
    private static Tail readTailAt(byte[] data, int cursor) {
        Tail tail = new Tail();
        int at = cursor - 5;               // the pauseText terminator
        int start = stringStart(data, at);
        tail.pauseText = at == start ? null
                : new String(data, start, at - start, java.nio.charset.Charset.forName("windows-1252"));
        // The menu-option count is packed in the low nibble of the byte in front of the option
        // strings, so how far back that byte sits depends on the count itself. Try each count and
        // keep the one whose own nibble agrees with the number of strings that were walked.
        for (int count = 0; count <= 10; count++) {
            List<String> ops = new ArrayList<String>();
            int at2 = start;
            boolean ok = true;
            for (int i = 0; i < count && ok; i++) {
                int end = at2 - 1;         // the previous option string's terminator
                if (end < 1 || data[end] != 0) { ok = false; break; }
                int from = stringStart(data, end);
                if (from == end) { ok = false; break; } // an option with no text is not this run
                ops.add(0, new String(data, from, end - from, java.nio.charset.Charset.forName("windows-1252")));
                at2 = from;
            }
            if (!ok) continue;
            int menuMaskAt = at2 - 1;
            if (menuMaskAt < 5 || (data[menuMaskAt] & 0xf) != count) continue;
            int opBaseEnd = menuMaskAt - 1;                 // opBase's terminator
            if (opBaseEnd < 4 || data[opBaseEnd] != 0) continue;
            int rateAt = stringStart(data, opBaseEnd) - 1;
            if (rateAt < 3 || data[rateAt] != 0) continue;  // no option-key rate block in these rows
            tail.ops = ops;
            tail.optionMask = ((data[rateAt - 3] & 255) << 16) | ((data[rateAt - 2] & 255) << 8)
                    | (data[rateAt - 1] & 255);
            return tail;
        }
        return null;
    }

    /** The first byte of the terminated string whose terminator sits at {@code terminator}. */
    private static int stringStart(byte[] data, int terminator) {
        int start = terminator;
        while (start > 0) {
            int b = data[start - 1] & 255;
            if (b < 32 || b > 126) break;
            start--;
        }
        return start;
    }

    /**
     * The stock 910 IF3 reader, trustworthy only where it was actually written for the bytes: the
     * component format must be one it knows (the 950 cache also ships format 11, which adds fields
     * it never reads) and the type must be one it has a body reader for (type 10 has none).
     */
    private static Reference reference(byte[] raw, int group, int file) {
        Reference out = new Reference();
        int format = raw.length == 0 ? -1 : raw[0] & 255;
        if (format > 5 && format != 255) return out;
        IComponentDefinitions component = new IComponentDefinitions();
        component.ihash = file + (group << 16);
        try { component.decode(new com.rs.network.io.InputStream(raw)); }
        catch (RuntimeException | Error broken) { return out; }
        // Types 0/3/4/5/6/9 are the ones this reader has a body for; anything else desynchronises
        // before the option mask and its fields are meaningless.
        if (component.type != 0 && component.type != 3 && component.type != 4
                && component.type != 5 && component.type != 6 && component.type != 9) return out;
        if (component.activeProperties == null) return out;
        out.usable = true;
        out.optionMask = component.activeProperties.settings;
        out.pauseText = component.pauseText;
        return out;
    }

    private static String quote(String value) { return value == null ? "(none)" : "\"" + value + "\""; }
    private static void require(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
