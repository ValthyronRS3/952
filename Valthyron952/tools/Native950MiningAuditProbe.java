package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;

import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Fourth-pass Mining audit probe (read-only). Usage:
 *   Native950MiningAuditProbe <950-flat-cache-directory> <output-directory>
 * Writes:
 *   mining-objects-950.tsv    every object definition carrying a Mine or Prospect option
 *   mining-items-950.tsv      every candidate item (pickaxes, ore boxes, spirits, geodes, ores, gems) with params
 *   mining-sequences-950.tsv  every sequence whose held item is one of the pickaxes
 *   mining-pins-candidate.properties  SHA-256 pins for the above (item 19/8, object 16/8, sequence 20/7)
 * Nothing here is trusted by the runtime; the implementation stage re-generates pins into its own file.
 */
public final class Native950MiningAuditProbe {
    private static final int[] PICKAXES = {
        1265, 1267, 1269, 1271, 1273, 1275, 13480, 13661, 14099, 14107, 15259,
        20780, 20781, 20782, 20783, 20784, 20785, 20786, 21340, 21405, 22407, 29522, 29654, 29662, 32646, 44834,
        45068, 45069, 45072, 45075, 45154, 45156, 45158, 45160, 45162, 45434, 45467, 45494, 45521, 45548,
        45642, 45644, 45646, 45648, 45650, 45652, 45951, 45952, 46287, 46288, 46291, 46372, 46374, 46376, 46378, 46380,
        46578, 46581, 46584, 46587, 46942, 46945, 46948, 47062, 47063, 57195, 57391, 57393, 57395, 57397, 57399, 57401,
        50487, 55901, 59630, 63580, 36537, 36539, 36541, 36547, 44835, 57196, 16295, 16315
    };
    private static final int[] OTHER_ITEMS = {
        // ore boxes
        44779, 44781, 44783, 44785, 44787, 44789, 44791, 44793, 44795, 44797, 57172, 47067,
        // stone spirits
        44799, 44800, 44801, 44802, 44803, 44804, 44805, 44806, 44807, 44808, 44809, 44810, 44811, 44812, 44813, 44814, 44815, 57174, 59209,
        // geodes
        44816, 44817, 44818, 29558,
        // ores / products
        434, 436, 438, 440, 442, 444, 447, 449, 451, 453, 1761, 3211, 6971, 6973, 6975, 6977, 6979, 6981, 6983, 6985, 6986,
        44820, 44822, 44824, 44826, 44828, 44830, 44832, 21778,
        57175, 57177, 57179, 57181, 57183, 57185, 57187, 57189, 57191, 57193, 59207, 59205, 58997, 60295,
        668, 1436, 7936, 32262, 32847, 23194, 35442, 37772, 37773, 38595, 52306, 35012, 25627, 25630, 20903, 44599,
        // gems
        1617, 1619, 1621, 1623, 1625, 1627, 1629, 1631, 6571, 21345, 23056, 44776
    };

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Path out = Paths.get(args[1]);
        Files.createDirectories(out);
        Map<String, String> pins = new TreeMap<>();

        // 1. Objects with a Mine or Prospect option.
        List<String> objects = new ArrayList<>();
        objects.add("id\tname\toptions\tsizeX\tsizeY\tclipType\ttransforms\tconfigFileId\tconfigId");
        Index objectIndex = Cache.STORE.getIndexes()[16];
        int mineObjects = 0;
        for (int archive = 0; archive <= objectIndex.getLastArchiveId(); archive++) {
            if (!objectIndex.archiveExists(archive)) continue;
            for (int file = 0; file < 256; file++) {
                if (!objectIndex.fileExists(archive, file)) continue;
                int id = (archive << 8) | file;
                ObjectDefinitions d;
                try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (RuntimeException invalid) { continue; }
                if (d == null || !d.loaded || d.options == null) continue;
                boolean mine = false;
                for (String o : d.options) mine |= o != null && (o.equalsIgnoreCase("Mine") || o.equalsIgnoreCase("Prospect"));
                if (!mine) continue;
                mineObjects++;
                objects.add(id + "\t" + d.name + "\t" + Arrays.toString(d.options) + "\t" + d.sizeX + "\t" + d.sizeY + "\t" + d.clipType
                        + "\t" + (d.transforms == null ? "-" : Arrays.toString(d.transforms)) + "\t" + d.configFileId + "\t" + d.configId);
                if (d.transforms == null) pin(pins, "object", id, 16, 8);
            }
        }
        Files.write(out.resolve("mining-objects-950.tsv"), objects, StandardCharsets.UTF_8);

        // 2. Items with params.
        List<String> items = new ArrayList<>();
        items.add("id\tname\tinventoryOptions\tstackable\tcert\tlend\tbind\tshard\tequipSlot\tparams");
        TreeSet<Integer> all = new TreeSet<>();
        for (int id : PICKAXES) all.add(id);
        for (int id : OTHER_ITEMS) all.add(id);
        for (int id : all) {
            ItemDefinitions d;
            try { d = ItemDefinitions.decodeStrict947(id, Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255), null); }
            catch (RuntimeException invalid) { items.add(id + "\tINVALID:" + invalid); continue; }
            if (d == null) { items.add(id + "\tMISSING"); continue; }
            StringBuilder params = new StringBuilder();
            if (d.clientScriptData != null) {
                TreeMap<Integer, Object> sorted = new TreeMap<>(d.clientScriptData);
                for (Map.Entry<Integer, Object> e : sorted.entrySet()) params.append(e.getKey()).append('=').append(e.getValue()).append(' ');
            }
            items.add(id + "\t" + d.name + "\t" + Arrays.toString(d.inventoryOptions) + "\t" + d.isStackable() + "\t" + d.certTemplateId
                    + "\t" + d.lendTemplateId + "\t" + d.bindTemplateId + "\t" + d.shardTemplateId + "\t" + d.equipSlot + "\t" + params.toString().trim());
            if (d.certTemplateId == -1 && d.lendTemplateId == -1 && d.bindTemplateId == -1 && d.shardTemplateId == -1) pin(pins, "item", id, 19, 8);
        }
        Files.write(out.resolve("mining-items-950.tsv"), items, StandardCharsets.UTF_8);

        // 3. Sequences whose held item is any pickaxe.
        TreeSet<Integer> picks = new TreeSet<>();
        for (int id : PICKAXES) picks.add(id);
        List<String> sequences = new ArrayList<>();
        sequences.add("sequenceId\tleftHandItem\trightHandItem\temoteTimeMs");
        Index seqIndex = Cache.STORE.getIndexes()[20];
        for (int archive = 0; archive <= seqIndex.getLastArchiveId(); archive++) {
            if (!seqIndex.archiveExists(archive)) continue;
            for (int file = 0; file < 128; file++) {
                if (!seqIndex.fileExists(archive, file)) continue;
                int id = (archive << 7) | file;
                AnimationDefinitions s;
                try { s = AnimationDefinitions.getAnimationDefinitions(id); } catch (RuntimeException invalid) { continue; }
                if (s == null) continue;
                if (picks.contains(s.leftHandItem) || picks.contains(s.rightHandItem)) {
                    sequences.add(id + "\t" + s.leftHandItem + "\t" + s.rightHandItem + "\t" + s.getEmoteTime());
                    pin(pins, "sequence", id, 20, 7);
                }
            }
        }
        Files.write(out.resolve("mining-sequences-950.tsv"), sequences, StandardCharsets.UTF_8);

        List<String> lines = new ArrayList<>();
        lines.add("# Candidate 950 mining pins generated by Native950MiningAuditProbe (audit stage; not loaded by the runtime).");
        for (Map.Entry<String, String> e : pins.entrySet()) lines.add(e.getKey() + "=" + e.getValue());
        Files.write(out.resolve("mining-pins-candidate.properties"), lines, StandardCharsets.UTF_8);
        try (PrintWriter w = new PrintWriter(System.out)) {
            w.println("objects with Mine/Prospect: " + mineObjects + "; items: " + (items.size() - 1) + "; pickaxe sequences: " + (sequences.size() - 1) + "; pins: " + pins.size());
        }
    }

    private static void pin(Map<String, String> pins, String kind, int id, int index, int shift) throws Exception {
        byte[] data = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
        if (data == null) return;
        StringBuilder hex = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) hex.append(String.format("%02x", b & 255));
        pins.put(kind + "." + id, hex.toString());
    }
}
