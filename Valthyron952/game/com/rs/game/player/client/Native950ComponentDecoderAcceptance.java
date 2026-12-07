package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.network.io.InputStream;
import com.rs.utils.Utils;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

/**
 * TOP50 #2: strict read-only component audit through the production accessor. Every record of
 * index 3 must decode completely (no partial records), the five native widget types must be
 * present in their audited numbers, and fixtures for each new layout plus the pre-existing
 * ordinary-type fixtures must hold. Independent oracle: tools/verify_950_components.py.
 */
public final class Native950ComponentDecoderAcceptance {
    private static int checks;

    private static void check(boolean ok, String why) {
        checks++;
        if (!ok) throw new AssertionError(why);
    }

    /** Every fixture record below is SHA-256 pinned in resources/native950/decoder-950.properties. */
    private static void verifyPins() throws Exception {
        Properties pins = new Properties();
        try (java.io.InputStream in = Native950ComponentDecoderAcceptance.class.getResourceAsStream("/native950/decoder-950.properties")) {
            check(in != null, "decoder pin file present");
            pins.load(in);
        }
        check(pins.size() == 15, "15 decoder pins (14 component fixtures + script 6793)");
        for (String key : pins.stringPropertyNames()) {
            String[] f = key.split("\\.");
            byte[] raw = Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]), Integer.parseInt(f[2]));
            check(raw != null, "pinned record present " + key);
            StringBuilder hash = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
            check(pins.getProperty(key).equals(hash.toString()), "pinned record unchanged " + key);
        }
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        verifyPins();
        int size = Utils.getInterfaceDefinitionsSize();
        long total = 0, complete = 0, partial = 0, emptySlots = 0, interfaces = 0;
        Map<String, Integer> coverage = new TreeMap<String, Integer>();
        Map<Integer, Integer> nativeTypes = new TreeMap<Integer, Integer>();
        Map<String, Integer> reasons = new TreeMap<String, Integer>();
        int wideOptionMasks = 0;
        java.util.List<String> wideOptionMaskIds = new java.util.ArrayList<String>();
        for (int id = 0; id < size; id++) {
            IComponentDefinitions[] defs = IComponentDefinitions.getInterface(id);
            if (defs == null) continue;
            interfaces++;
            for (IComponentDefinitions d : defs) {
                if (d == null) { emptySlots++; continue; }
                total++;
                byte[] raw = Cache.STORE.getIndexes()[3].getFile(id, d.ihash & 0xffff);
                String key = (raw[0] & 255) + ":" + d.type;
                if (d.decodeIncomplete) {
                    partial++;
                    reasons.put(d.decodeFailureReason, reasons.containsKey(d.decodeFailureReason) ? reasons.get(d.decodeFailureReason) + 1 : 1);
                    key += ":partial";
                } else {
                    complete++;
                    key += ":complete";
                }
                coverage.put(key, coverage.containsKey(key) ? coverage.get(key) + 1 : 1);
                if (d.type == 11 || d.type == 12 || d.type == 13 || d.type == 15 || d.type == 16)
                    nativeTypes.put(d.type, nativeTypes.containsKey(d.type) ? nativeTypes.get(d.type) + 1 : 1);
                // The option mask is a 32-bit field for format >= 6 (client-derived); count the
                // components that actually set a bit the previous 24-bit reading dropped.
                if (d.activeProperties != null && (d.activeProperties.settings & 0xff000000) != 0) {
                    wideOptionMasks++;
                    wideOptionMaskIds.add(id + ":" + (d.ihash & 0xffff) + "/type" + d.type
                            + "/0x" + Integer.toHexString(d.activeProperties.settings));
                }
            }
        }
        System.out.println("interfaces=" + interfaces + " total=" + total + " complete=" + complete + " partial=" + partial
                + " emptySlots=" + emptySlots + " incompleteDecodes=" + IComponentDefinitions.incompleteDecodes()
                + " decodeFailures=" + IComponentDefinitions.decodeFailures());
        System.out.println("nativeWidgetTypes=" + nativeTypes);
        System.out.println("coverage=" + coverage);
        if (!reasons.isEmpty()) System.out.println("partialReasons=" + reasons);
        // OpenRS2 2721: 104,227 (2691: 104,285 - the 21 Sep 2026 UI pass removed and reworked interfaces).
        check(total == 104227, "paired-cache component count " + total);
        check(complete == 104227 && partial == 0, "every component decodes completely (partial=" + partial + ")");
        check(IComponentDefinitions.incompleteDecodes() == 0, "no retained partial decode");
        check(IComponentDefinitions.decodeFailures() == 0, "no escaped decode failure");
        check(Integer.valueOf(54).equals(nativeTypes.get(11)), "54 type-11 widgets");
        check(Integer.valueOf(16).equals(nativeTypes.get(12)), "16 type-12 widgets");
        check(Integer.valueOf(8).equals(nativeTypes.get(13)), "8 type-13 widgets");
        check(Integer.valueOf(57).equals(nativeTypes.get(15)), "57 type-15 widgets");
        check(Integer.valueOf(8).equals(nativeTypes.get(16)), "8 type-16 widgets");
        check(Integer.valueOf(467).equals(coverage.get("11:10:complete")) || coverage.get("11:10:complete") + coverage.get("9:10:complete") + coverage.get("6:10:complete") == 467, "467 type-10 widgets complete");
        System.out.println("optionMasksAbove24Bits=" + wideOptionMasks + " " + wideOptionMaskIds);
        check(wideOptionMasks == 10, "10 components set option-mask bits above 24 (" + wideOptionMasks + ")");
        check(fixture(1438, 18).activeProperties.settings == 0x01000000
                && fixture(590, 7).activeProperties.settings == 0x01000000, "32-bit option mask on the pinned type-16 records");

        // Native widget fixtures; expected values come from the independent Python oracle.
        IComponentDefinitions quest = fixture(190, 17);
        check(quest.type == 12 && "Show Locked".equals(quest.nativeLabelText) && quest.nativeLabelFont == -1 && quest.nativeLabelFlag == 1, "quest filter label");
        check(Arrays.equals(new String[]{"Select"}, quest.ops) && quest.opCursors != null && quest.opCursors[0] == 46, "quest filter option and cursor");
        check(Arrays.equals(new Object[]{10642, -2147483645}, quest.onLoadHook), "quest filter load hook");
        check(quest.onMouseRepeatHook != null && quest.onMouseRepeatHook.length == 4 && ((Integer) quest.onMouseRepeatHook[0]) == 8799
                && "Filter quests you cannot start due to unmet requirements.".equals(quest.onMouseRepeatHook[1]), "quest filter tooltip hook");
        check(quest.nativeWidgetPrefix.length == 33 && quest.nativeWidgetSuffix.length == 10 && Arrays.equals(new byte[]{0, 0, 0, 0x7d, 0}, quest.modernFormatExtension), "type-12 block boundaries");
        IComponentDefinitions input = fixture(105, 225);
        check(input.type == 13 && input.nativeLabelFont == 207 && "".equals(input.nativeLabelText) && input.nativeWidgetPrefix.length == 39 && input.nativeWidgetSuffix.length == 86, "type-13 block boundaries");
        check(Arrays.equals(new String[]{"Enter Text"}, input.ops) && Arrays.equals(new Object[]{15029}, input.onOptHook), "type-13 option and op hook");
        check(input.additionalHooks != null && Arrays.equals(new Object[]{20894, "event_text", -2147483647}, input.additionalHooks[1]), "type-13 extra hook carries event_text");
        IComponentDefinitions grid = fixture(590, 12);
        check(grid.type == 15 && hex(grid.nativeWidgetBlock).equals("00000000050028002801"), "type-15 block");
        check(Arrays.equals(new Object[]{18270, -2147483645}, grid.onLoadHook) && Arrays.equals(new Object[]{18271, -2147483645}, grid.onVarpTransmitHook), "type-15 hooks");
        check(Arrays.equals(new int[]{461, 11456, 11471}, grid.varpTransmitList), "type-15 varp triggers");
        check(hex(fixture(828, 6).nativeWidgetBlock).equals("000027100800b000b001"), "type-15 non-zero block");
        IComponentDefinitions bar = fixture(1438, 18);
        check(bar.type == 16 && bar.nativeType16Bytes.length == 10 && bar.nativeType16Ints.length == 10 && bar.nativeType16Middle.length == 87 && bar.nativeLabelFont == -1, "type-16 counted arrays");
        check(Arrays.equals(new Object[]{3391, -2147483645}, bar.onLoadHook) && bar.additionalHooks[2] != null && ((Integer) bar.additionalHooks[2][0]) == 3553, "type-16 hooks after the arrays");
        IComponentDefinitions plain = fixture(590, 7);
        check(plain.nativeType16Bytes.length == 0 && plain.nativeType16Ints.length == 0 && Arrays.equals(new Object[]{3391, -2147483645}, plain.onLoadHook), "type-16 without arrays");
        // OpenRS2 2721 reworked edit-mode 1475:41 (baseHeight, ten zero ints dropped); font 207 still decodes.
        check(fixture(1475, 41).nativeLabelFont == 207 && fixture(1475, 41).nativeType16Ints.length == 0, "type-16 font 207");
        IComponentDefinitions older = fixture(1026, 3);
        check(older.type == 11 && hex(older.nativeWidgetBlock).equals("000000000105") && ((Integer) older.onLoadHook[0]) == 16791 && older.ops == null, "format-9 type-11 with load hook");
        check(hex(fixture(280, 3).nativeWidgetBlock).equals("000000000002"), "format-9 type-11 block");
        check(hex(fixture(300, 14).nativeWidgetBlock).equals("00000000000001000300"), "format-9 type-15 block");
        check(((Integer) fixture(1055, 11).onLoadHook[0]) == 16886, "type-11 load hook");

        // Ordinary-type fixtures from the previous audit must not drift.
        IComponentDefinitions prayer = fixture(1458, 40);
        check(Arrays.equals(new Object[]{1236, (1458 << 16) | 40}, prayer.onVarpTransmitHook) && Arrays.equals(new int[]{12219, 12219}, prayer.varpTransmitList), "prayer hooks");
        check("Confirm".equals(fixture(729, 8).text) && fixture(729, 8).nativeTextButtonPrefix.length == 38, "type-10 Confirm");
        check(Arrays.equals(new Object[]{10896, -2147483645, -1, 2824}, fixture(15, 9).onLoadHook), "version-six load hook");
        check(fixture(641, 135).graphicId == 6897 && fixture(641, 135).parentLayer == ((641 << 16) | 131), "aspect sprite");
        check(Arrays.equals(new Object[]{8181, -2147483645, -2147483644}, fixture(1433, 72).onOptHook), "native logout hook");
        check(Arrays.equals(new int[]{858}, fixture(37, 20).invTransmitList), "forge inventory trigger");

        // Malformed records stay explicitly partial and never escape the accessor contract.
        byte[] raw = Cache.STORE.getIndexes()[3].getFile(190, 17);
        for (int cut : new int[]{19, 40, 52, 70, raw.length - 1})
            check(decode(190, 17, Arrays.copyOf(raw, cut)).decodeIncomplete, "truncated type-12 " + cut);
        check(decode(190, 17, Arrays.copyOf(raw, raw.length + 1)).decodeIncomplete, "trailing byte flagged");
        byte[] format6 = raw.clone(); format6[0] = 6;
        IComponentDefinitions bad = decode(190, 17, format6);
        check(bad.decodeIncomplete && bad.decodeFailureReason.contains("Unsupported native widget format"), "unproven format refused explicitly");
        byte[] hostile = Cache.STORE.getIndexes()[3].getFile(1438, 18).clone();
        hostile[19 + 5] = 0x7f; hostile[19 + 6] = (byte) 0xff; hostile[19 + 7] = (byte) 0xff; hostile[19 + 8] = (byte) 0xff;
        bad = decode(1438, 18, hostile);
        check(bad.decodeIncomplete && bad.decodeFailureReason.contains("type-16 byte count"), "hostile type-16 count refused");
        byte[] before = Cache.STORE.getIndexes()[3].getFile(1438, 18);
        check(Arrays.equals(before, Cache.STORE.getIndexes()[3].getFile(1438, 18)) && !IComponentDefinitions.getInterface(1438)[18].decodeIncomplete, "cached record untouched by hostile copy");
        System.out.println("PASS native component decoder: " + checks + " checks; " + total + "/" + total
                + " components complete through getInterface (143 native widgets of types 11/12/13/15/16 now decode), 0 partial, 0 failures.");
    }

    private static IComponentDefinitions decode(int id, int component, byte[] data) {
        IComponentDefinitions d = new IComponentDefinitions();
        d.ihash = (id << 16) | component;
        d.decode(new InputStream(data, true));
        return d;
    }

    private static IComponentDefinitions fixture(int id, int component) {
        IComponentDefinitions d = IComponentDefinitions.getInterface(id)[component];
        check(d != null && !d.decodeIncomplete, "complete fixture " + id + ":" + component);
        return d;
    }

    private static String hex(byte[] data) {
        StringBuilder b = new StringBuilder();
        for (byte x : data) b.append(String.format("%02x", x & 0xff));
        return b.toString();
    }
}
