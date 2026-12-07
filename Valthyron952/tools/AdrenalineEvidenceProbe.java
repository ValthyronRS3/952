package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;

import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;

/**
 * Read-only evidence probe for the r5 adrenaline round.
 *
 * (1) The exact bytes of the Basic Attack row name (the dumps render a non-breaking space).
 * (2) The kind census of the five ability books: the 2026 Combat Style Modernisation removed the
 *     threshold type (2799 == 3) from melee/ranged/magic and kept it on Defence/Constitution, so
 *     a census that matches it dates this cache after 2 March 2026 - which is what licenses the
 *     current wiki "Basic attacks" page as the mechanics source for this revision.
 * (3) Every basic row's 2800 gain, i.e. what this cache calls "9%".
 * (4) The adrenaline meter band of 1430 and script 8125: does it read varp 679 against 1000?
 * (5) SHA-256 of everything worth pinning.
 */
public final class AdrenalineEvidenceProbe {
    private AdrenalineEvidenceProbe() { }

    private static final int[][] BOOKS = {{1, 10147, 0}, {3, 6736, 0}, {4, 6737, 0}, {5, 6738, 0}, {6, 6740, 0}};

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));

        System.out.println("=== (1) Basic Attack row names, char by char ===");
        for (int struct : new int[] {49531, 52795}) {
            Object name = GeneralRequirementMap.getMap(struct).getValue(2794);
            String s = String.valueOf(name);
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < s.length(); i++) b.append(' ').append((int) s.charAt(i));
            System.out.println("  struct " + struct + " 2794 length=" + s.length() + " chars:" + b);
        }

        System.out.println("=== (2) kind census per book (2799) ===");
        for (int[] book : BOOKS) {
            int[] kinds = new int[16];
            int rows = 0;
            StringBuilder thresholds = new StringBuilder();
            RS3ClientScriptMap map = RS3ClientScriptMap.getMap(book[1]);
            for (int row = 0; row < 512; row++) {
                Object v = map.getValue(row);
                if (!(v instanceof Integer)) continue;
                rows++;
                GeneralRequirementMap p = GeneralRequirementMap.getMap((Integer) v);
                Object kind = p.getValue(2799);
                int k = kind instanceof Integer ? (Integer) kind : -1;
                if (k >= 0 && k < kinds.length) kinds[k]++;
                if (k == 3) thresholds.append(' ').append(p.getValue(2794));
            }
            System.out.println("  enum " + book[1] + " rows=" + rows + " kinds=" + Arrays.toString(kinds)
                    + " thresholds:" + (thresholds.length() == 0 ? " none" : thresholds));
        }

        System.out.println("=== (3) basic rows (2799==1) and their 2800 gain ===");
        int nineties = 0, other = 0;
        StringBuilder odd = new StringBuilder();
        for (int[] book : BOOKS) {
            RS3ClientScriptMap map = RS3ClientScriptMap.getMap(book[1]);
            for (int row = 0; row < 512; row++) {
                Object v = map.getValue(row);
                if (!(v instanceof Integer)) continue;
                GeneralRequirementMap p = GeneralRequirementMap.getMap((Integer) v);
                Object kind = p.getValue(2799);
                if (!(kind instanceof Integer) || (Integer) kind != 1) continue;
                Object gain = p.getValue(2800);
                int g = gain instanceof Integer ? (Integer) gain : -1;
                if (g == 90) nineties++;
                else { other++; odd.append("    enum ").append(book[1]).append(" row ").append(row)
                        .append(" '").append(p.getValue(2794)).append("' 2800=").append(gain).append('\n'); }
            }
        }
        System.out.println("  basics with 2800=90: " + nineties + "; other: " + other);
        System.out.print(odd);

        System.out.println("=== (4) the meter band of 1430 and script 8125 ===");
        IComponentDefinitions[] bar = IComponentDefinitions.getInterface(1430);
        for (int i : new int[] {55, 56, 57, 59}) {
            IComponentDefinitions c = bar[i];
            System.out.println("  1430:" + i + " type=" + c.type
                    + " mask=0x" + Integer.toHexString(c.activeProperties == null ? 0 : c.activeProperties.settings)
                    + " ops=" + Arrays.toString(c.ops)
                    + " varpTransmit=" + Arrays.toString(c.varpTransmitList)
                    + " onVarpTransmit=" + Arrays.toString(c.onVarpTransmitHook)
                    + " onLoad=" + Arrays.toString(c.onLoadHook)
                    + " onOp=" + Arrays.toString(c.onOptHook));
        }
        byte[] s8125 = Cache.STORE.getIndexes()[12].getFile(8125, 0);
        System.out.println("  script 8125 length=" + s8125.length + " readsVarp679=" + readsVarp(s8125, 679)
                + " pushes1000=" + pushesInt(s8125, 1000) + " sha=" + sha(s8125));
        byte[] s8110 = Cache.STORE.getIndexes()[12].getFile(8110, 0);
        System.out.println("  script 8110 length=" + s8110.length + " references8125=" + pushesInt(s8110, 8125)
                + " references1430_55=" + pushesInt(s8110, (1430 << 16) | 55));
        System.out.println("  script 8125 contains literal 679=" + pushesInt(s8125, 679)
                + " contains (679<<8)=" + pushesInt(s8125, 679 << 8));
        // The repaint path: 1430:57's own onVarpTransmit hook, which is what makes a varp 679 frame
        // redraw the meter. Disassembled it is exactly "iload 0; push 1; gosub 8125; return".
        byte[] s8121 = Cache.STORE.getIndexes()[12].getFile(8121, 0);
        System.out.println("  script 8121 length=" + s8121.length + " calls8125=" + pushesInt(s8121, 8125)
                + " sha=" + sha(s8121));
        System.out.println("=== (4b) the kind-0 rows of every book ===");
        for (int[] book : BOOKS) {
            RS3ClientScriptMap map = RS3ClientScriptMap.getMap(book[1]);
            for (int row = 0; row < 512; row++) {
                Object v = map.getValue(row);
                if (!(v instanceof Integer)) continue;
                GeneralRequirementMap p = GeneralRequirementMap.getMap((Integer) v);
                Object kind = p.getValue(2799);
                if (!(kind instanceof Integer) || (Integer) kind != 0) continue;
                System.out.println("  enum " + book[1] + " row " + row + " struct " + v + " '" + p.getValue(2794)
                        + "' 2796=" + p.getValue(2796) + " 2800=" + p.getValue(2800) + " 2807=" + p.getValue(2807)
                        + " 8170=" + p.getValue(8170) + " 5542=" + p.getValue(5542));
            }
        }

        System.out.println("=== (5) SHA-256 pins ===");
        for (int i : new int[] {55, 56, 57, 59})
            System.out.println("  iface.1430." + i + "=" + sha(Cache.STORE.getIndexes()[3].getFile(1430, i)));
        for (int id : new int[] {8110, 8125})
            System.out.println("  script." + id + "=" + sha(Cache.STORE.getIndexes()[12].getFile(id, 0)));
        for (int struct : new int[] {49531, 52795})
            System.out.println("  struct." + struct + "=" + sha(structFile(struct)));
        for (int en : new int[] {10147, 6738})
            System.out.println("  enum." + en + "=" + sha(enumFile(en)));
    }

    /** Structs live in index 22, archive id / 32, file id &amp; 31 (the existing readers' split). */
    private static byte[] structFile(int id) { return Cache.STORE.getIndexes()[22].getFile(id / 32, id & 31); }
    private static byte[] enumFile(int id) { return Cache.STORE.getIndexes()[17].getFile(id >>> 8, id & 0xff); }

    /**
     * r5 verification fix: this scanned for the <b>947</b> opcodes 0x1ca (getvar) and 0x195 (setvar)
     * in <b>950</b> bytes, so it printed a false {@code readsVarp679=false} that contradicted the
     * class it was evidence for. The 950 opcodes are 0x5d7 and 0x3e5 -
     * {@code opcodeMap947to950} of {@code protocol-analysis/ui-scripts-950-evidence.json}, the same
     * map {@code tools/verify_950_ui_scripts.py} decodes with (support 16609 and 7162 pairs).
     */
    private static final int GETVAR_950 = 0x5d7, SETVAR_950 = 0x3e5;

    private static boolean readsVarp(byte[] d, int varp) {
        for (int i = 0; i + 5 < d.length; i++) {
            int op = ((d[i] & 255) << 8) | (d[i + 1] & 255);
            if (op != GETVAR_950 && op != SETVAR_950) continue;
            int operand = ((d[i + 2] & 255) << 24) | ((d[i + 3] & 255) << 16) | ((d[i + 4] & 255) << 8) | (d[i + 5] & 255);
            if ((operand >>> 8) == varp) return true;
        }
        return false;
    }

    private static boolean pushesInt(byte[] d, int value) {
        for (int i = 0; i + 3 < d.length; i++) {
            int v = ((d[i] & 255) << 24) | ((d[i + 1] & 255) << 16) | ((d[i + 2] & 255) << 8) | (d[i + 3] & 255);
            if (v == value) return true;
        }
        return false;
    }

    private static String sha(byte[] raw) throws Exception {
        if (raw == null) return "ABSENT";
        StringBuilder hex = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
        return hex.toString();
    }
}
