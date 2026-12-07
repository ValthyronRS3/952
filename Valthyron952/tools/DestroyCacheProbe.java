package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.filestore.store.Index;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Fourth-pass Destroy-option probe. Answers three questions from the read-only 950 cache:
 *   1. what the backpack menu of a known Destroy item (2677 easy clue scroll) actually carries,
 *   2. whether the 910-era confirm-destroy group 1183 exists in index 3 and what it holds,
 *   3. which index-3 groups and index-12 scripts mention "destroy" at all.
 * Nothing here mutates the cache; it only reads and prints.
 */
public final class DestroyCacheProbe {

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        if (args.length > 1 && "hex".equals(args[1])) {
            int group = Integer.parseInt(args[2]);
            for (int i = 3; i < args.length; i++) hexFile(3, group, Integer.parseInt(args[i]));
            return;
        }
        if (args.length > 1 && "scan".equals(args[1])) {
            for (int index = 0; index < Cache.STORE.getIndexes().length; index++) {
                if (Cache.STORE.getIndexes()[index] == null) continue;
                try { scanIndexForText(index, args[2]); }
                catch (RuntimeException | Error broken) { System.out.println("== INDEX " + index + " unreadable: " + broken); }
            }
            return;
        }
        if (args.length > 1 && "decode".equals(args[1])) {
            for (int i = 2; i < args.length; i++) decodeInterface(Integer.parseInt(args[i]));
            return;
        }
        if (args.length > 1 && "strings".equals(args[1])) {
            for (int i = 2; i < args.length; i++) dumpRawInterface(Integer.parseInt(args[i]));
            return;
        }
        if (args.length > 2 && "items".equals(args[1])) {
            int[] ids = new int[args.length - 2];
            for (int i = 2; i < args.length; i++) ids[i - 2] = Integer.parseInt(args[i]);
            dumpItems(ids);
            return;
        }
        dumpItems(new int[] {2677, 2801, 2722, 995, 526});
        dumpInterface(1183);
        dumpInterface(1184);
        dumpInterface(1186);
        dumpInterface(1188);
        scanIndexForText(3, "destroy");
        scanIndexForText(12, "destroy");
    }

    private static void dumpItems(int[] ids) {
        System.out.println("== ITEM DEFINITIONS");
        for (int id : ids) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            if (d == null) { System.out.println("ITEM " + id + " MISSING"); continue; }
            System.out.println("ITEM " + id + " name=" + d.getName()
                    + " stackable=" + d.stackable
                    + " options=" + Arrays.toString(d.inventoryOptions)
                    + " groundOptions=" + Arrays.toString(d.groundOptions)
                    + " category=" + d.itemCategory
                    + " certTemplate=" + d.certTemplateId + " certId=" + d.certId);
            if (d.clientScriptData == null) { System.out.println("   params: none"); continue; }
            Map<Integer, Object> sorted = new TreeMap<Integer, Object>(d.clientScriptData);
            for (Map.Entry<Integer, Object> e : sorted.entrySet())
                System.out.println("   param " + e.getKey() + " = "
                        + (e.getValue() instanceof String ? "\"" + e.getValue() + "\"" : e.getValue()));
        }
    }

    private static void dumpInterface(int id) {
        Index index = Cache.STORE.getIndexes()[3];
        System.out.println("== INTERFACE " + id + " exists=" + index.archiveExists(id)
                + " validFiles=" + (index.archiveExists(id) ? index.getValidFilesCount(id) : -1)
                + " lastFile=" + (index.archiveExists(id) ? index.getLastFileId(id) : -1));
        if (!index.archiveExists(id)) return;
        IComponentDefinitions[] components;
        try { components = IComponentDefinitions.getInterface(id); }
        catch (RuntimeException | Error broken) { System.out.println("   decode failed: " + broken); return; }
        if (components == null) { System.out.println("   no components"); return; }
        for (int i = 0; i < components.length; i++) {
            IComponentDefinitions c = components[i];
            if (c == null) continue;
            System.out.println("   [" + i + "] type=" + c.type + " contentType=" + c.contentType
                    + " hidden=" + c.hidden + " parent=" + c.parentLayer
                    + " w=" + c.width + " h=" + c.height
                    + (c.text != null && !c.text.isEmpty() ? " text=\"" + c.text + "\"" : "")
                    + (c.name != null && !c.name.isEmpty() ? " name=\"" + c.name + "\"" : "")
                    + (c.ops != null ? " ops=" + Arrays.toString(c.ops) : "")
                    + (c.opBase != null && !c.opBase.isEmpty() ? " opBase=\"" + c.opBase + "\"" : ""));
        }
    }

    /**
     * The 910 loader refuses any group whose first byte is not 255, so it never reaches the
     * IF3 branch of its own decoder. Feed each file to that decoder directly instead; the
     * fields it fills are the evidence, and a decode failure is reported rather than hidden.
     */
    private static void decodeInterface(int id) {
        Index index = Cache.STORE.getIndexes()[3];
        System.out.println("== DECODED INTERFACE " + id + " exists=" + index.archiveExists(id));
        if (!index.archiveExists(id)) return;
        int last = index.getLastFileId(id);
        for (int file = 0; file <= last; file++) {
            byte[] data = index.getFile(id, file);
            if (data == null) { System.out.println("  [" + file + "] absent"); continue; }
            IComponentDefinitions c = new IComponentDefinitions();
            c.ihash = file + (id << 16);
            try { c.decode(new com.rs.network.io.InputStream(data)); }
            catch (RuntimeException | Error broken) {
                System.out.println("  [" + file + "] decode failed: " + broken); continue;
            }
            System.out.println("  [" + file + "] type=" + c.type + " contentType=" + c.contentType
                    + " hidden=" + c.hidden + " parent=" + (c.parentLayer & 0xffff)
                    + " x=" + c.basePositionX + " y=" + c.basePositionY
                    + " w=" + c.baseWidth + " h=" + c.baseHeight
                    + (c.text != null && !c.text.isEmpty() ? " text=\"" + c.text + "\"" : "")
                    + (c.name != null && !c.name.isEmpty() ? " name=\"" + c.name + "\"" : "")
                    + (c.ops != null ? " ops=" + Arrays.toString(c.ops) : "")
                    + (c.opBase != null && !c.opBase.isEmpty() ? " opBase=\"" + c.opBase + "\"" : "")
                    + " optionMask=" + c.anInt1133
                    + (c.onOptHook != null ? " onOpt=" + Arrays.toString(c.onOptHook) : "")
                    + (c.onClickHook != null ? " onClick=" + Arrays.toString(c.onClickHook) : ""));
        }
    }

    private static void hexFile(int index, int group, int file) {
        byte[] data = Cache.STORE.getIndexes()[index].getFile(group, file);
        System.out.println("== HEX " + index + "/" + group + "/" + file + " len=" + (data == null ? -1 : data.length));
        if (data == null) return;
        for (int row = 0; row < data.length; row += 16) {
            StringBuilder hex = new StringBuilder(), ascii = new StringBuilder();
            for (int i = row; i < Math.min(row + 16, data.length); i++) {
                int b = data[i] & 255;
                hex.append(String.format("%02x ", b));
                ascii.append(b >= 32 && b < 127 ? (char) b : '.');
            }
            System.out.println(String.format("  %04d  %-48s %s", row, hex, ascii));
        }
    }

    /** Header bytes plus every embedded printable string, for a group the 910 IF1 decoder rejects. */
    private static void dumpRawInterface(int id) {
        Index index = Cache.STORE.getIndexes()[3];
        System.out.println("== RAW INTERFACE " + id + " exists=" + index.archiveExists(id));
        if (!index.archiveExists(id)) return;
        int last = index.getLastFileId(id);
        for (int file = 0; file <= last; file++) {
            byte[] data = index.getFile(id, file);
            if (data == null) { System.out.println("  [" + file + "] absent"); continue; }
            StringBuilder head = new StringBuilder();
            for (int i = 0; i < Math.min(24, data.length); i++) head.append(String.format("%02x ", data[i] & 255));
            System.out.println("  [" + file + "] len=" + data.length + " head=" + head);
            for (String s : strings(data)) System.out.println("        \"" + s + "\"");
        }
    }

    private static List<String> strings(byte[] data) {
        List<String> out = new ArrayList<String>();
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < data.length; i++) {
            int b = data[i] & 255;
            if (b >= 32 && b < 127) { current.append((char) b); continue; }
            if (current.length() >= 2) out.add(current.toString());
            current.setLength(0);
        }
        if (current.length() >= 2) out.add(current.toString());
        return out;
    }

    /** Raw byte scan; no decode required, so a malformed group cannot hide a match. */
    private static void scanIndexForText(int indexId, String needle) {
        Index index = Cache.STORE.getIndexes()[indexId];
        byte[] pattern = needle.toLowerCase().getBytes();
        List<String> hits = new ArrayList<String>();
        int last = index.getLastArchiveId();
        for (int group = 0; group <= last; group++) {
            if (!index.archiveExists(group)) continue;
            int lastFile = index.getLastFileId(group);
            for (int file = 0; file <= lastFile; file++) {
                byte[] data;
                try { data = index.getFile(group, file); }
                catch (RuntimeException | Error broken) { continue; }
                if (data == null) continue;
                int at = indexOfIgnoreCase(data, pattern);
                if (at < 0) continue;
                hits.add(indexId + "/" + group + "/" + file + " @" + at + " :: " + excerpt(data, at));
            }
        }
        System.out.println("== INDEX " + indexId + " groups mentioning \"" + needle + "\": " + hits.size());
        for (String hit : hits) System.out.println("   " + hit);
    }

    private static int indexOfIgnoreCase(byte[] data, byte[] pattern) {
        outer:
        for (int i = 0; i + pattern.length <= data.length; i++) {
            for (int j = 0; j < pattern.length; j++) {
                int b = data[i + j] & 255;
                if (b >= 'A' && b <= 'Z') b += 32;
                if (b != (pattern[j] & 255)) continue outer;
            }
            return i;
        }
        return -1;
    }

    private static String excerpt(byte[] data, int at) {
        int start = Math.max(0, at - 60), end = Math.min(data.length, at + 120);
        StringBuilder out = new StringBuilder();
        for (int i = start; i < end; i++) {
            int b = data[i] & 255;
            out.append(b >= 32 && b < 127 ? (char) b : '.');
        }
        return out.toString();
    }
}
