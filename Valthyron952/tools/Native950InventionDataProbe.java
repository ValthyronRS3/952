package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.InventionDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/**
 * Fourth-pass data generator. Read-only against the 950 cache; writes the three pinned tables and the
 * SHA-256 pin file that Native950Invention's verifyCacheBindings() re-checks at boot.
 *
 * Usage: Native950InventionDataProbe &lt;cache&gt; &lt;worktree&gt;
 *   reads   &lt;worktree&gt;/reports/invention-wiki-blueprints.tsv   (level + perfect discovery XP per blueprint)
 *   writes  &lt;worktree&gt;/resources/native950/invention-blueprints-950.tsv
 *           &lt;worktree&gt;/resources/native950/invention-manufacture-950.tsv
 *           &lt;worktree&gt;/resources/native950/invention-energies-950.tsv
 *           &lt;worktree&gt;/resources/native950/invention-fourthpass-950.properties
 */
public class Native950InventionDataProbe {

    /** Struct 32945 only carries 10 of the wiki's 14 energies; the rest are shipped as a pinned table. */
    static final int[][] EXTRA_ENERGY = {{29313, 2000}, {29314, 1000}, {31312, 500}, {38622, 100}};
    static final int[] STATIONS = {100873, 100874, 100875, 100876, 125056, 125057, 133383, 133384};
    /** Wiki Junk refiner infobox: id1 = 39659 is the "unused" variant, id2 = 36388 the live one. */
    static final int UNUSED_JUNK_REFINER = 39659;
    static final int[] EXTRA_ITEMS = {36365, 36375, 36388, 36719, 36720, 36721, 36722, 36723, 36724};

    static final TreeMap<String, String> PINS = new TreeMap<String, String>();

    static String sha(byte[] raw) throws Exception {
        StringBuilder h = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) h.append(String.format("%02x", b & 255));
        return h.toString();
    }

    static void pin(String kind, int id) throws Exception {
        String key = kind + "." + id;
        if (PINS.containsKey(key)) return;
        int idx, group, file;
        if (kind.equals("item")) { idx = 19; group = id >>> 8; file = id & 255; }
        else if (kind.equals("object")) { idx = 16; group = id >>> 8; file = id & 255; }
        else if (kind.equals("struct")) { idx = 22; group = id >>> 5; file = id & 31; }
        else if (kind.equals("enum")) { idx = 17; group = id >>> 8; file = id & 255; }
        else if (kind.equals("sequence")) { idx = 20; group = id >>> 7; file = id & 127; }
        else if (kind.equals("blueprint")) { idx = 2; group = 41; file = id; }
        else throw new IllegalArgumentException(kind);
        byte[] raw = Cache.STORE.getIndexes()[idx].getFile(group, file);
        if (raw == null) throw new IllegalStateException("No cache file for " + key);
        PINS.put(key, sha(raw));
    }

    static boolean plainItem(int id) {
        if (id < 1 || id > 65534) return false;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        return d != null && d.loaded && d.name != null && !d.name.equals("null")
                && d.certTemplateId < 0 && d.lendTemplateId < 0 && d.bindTemplateId < 0 && d.shardTemplateId < 0;
    }

    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Path wt = Paths.get(a[1]);
        Path res = wt.resolve("resources/native950");

        // ---------------------------------------------------------------- blueprints
        Map<String, double[]> wiki = new LinkedHashMap<String, double[]>();  // name -> {level, perfectXp}
        for (String line : Files.readAllLines(wt.resolve("reports/invention-wiki-blueprints.tsv"), StandardCharsets.UTF_8)) {
            String[] c = line.split("\t");
            if (c.length < 3 || c[0].equals("level")) continue;
            String name = c[2];
            int colon = name.indexOf(": ");
            if (colon >= 0) name = name.substring(colon + 2);
            if (wiki.put(name, new double[]{Double.parseDouble(c[0]), Double.parseDouble(c[1])}) != null)
                throw new IllegalStateException("Duplicate wiki blueprint " + name);
        }
        System.out.println("wiki blueprint rows=" + wiki.size());

        ClientScriptMap bp = ClientScriptMap.getMap(10743);
        StringBuilder blueprints = new StringBuilder("# index\tdbRow\tblueprintId\tkind\tlevel\tprerequisiteId\tperfectXp\tname\n");
        Set<String> used = new HashSet<String>();
        for (int i = 0; i < bp.getSize(); i++) {
            int row = bp.getIntValue(i);
            InventionDefinitions d = InventionDefinitions.getData(row);
            int id = (Integer) d.getDataInIndex(0);
            String name = (String) d.getDataInIndex(1);
            Object kindV = d.getDataInIndex(7), levelV = d.getDataInIndex(9), preV = d.getDataInIndex(12);
            int kind = kindV == null ? -1 : (Integer) kindV;
            int level = levelV == null ? -1 : (Integer) levelV;
            int pre = preV == null ? -1 : (Integer) preV;
            double[] w = wiki.get(name);
            if (w == null) throw new IllegalStateException("No wiki row for blueprint '" + name + "' (index " + i + ")");
            if ((int) w[0] != level) throw new IllegalStateException("Level mismatch for " + name + ": cache " + level + " wiki " + (int) w[0]);
            used.add(name);
            if (InventionDefinitions.getBluePrintIndex(id) != i) throw new IllegalStateException("Blueprint index mismatch " + id);
            pin("blueprint", row);
            blueprints.append(i).append('\t').append(row).append('\t').append(id).append('\t').append(kind)
                    .append('\t').append(level).append('\t').append(pre).append('\t').append(w[1]).append('\t').append(name).append('\n');
        }
        if (used.size() != wiki.size()) {
            Set<String> left = new LinkedHashSet<String>(wiki.keySet());
            left.removeAll(used);
            throw new IllegalStateException("Unjoined wiki blueprints: " + left);
        }
        Files.write(res.resolve("invention-blueprints-950.tsv"), blueprints.toString().getBytes(StandardCharsets.UTF_8));
        System.out.println("blueprints written=" + bp.getSize());

        // ---------------------------------------------------------------- manufacture
        StringBuilder man = new StringBuilder("# itemId\tlevel\tquantity\tinventionXp\tsecondarySkillParam\tsecondaryXp\tblueprintId\tticks\tname\n");
        int rows = 0;
        int max = com.rs.utils.Utils.getItemDefinitionsSize();
        for (int id = 0; id < max; id++) {
            ItemDefinitions d;
            try { d = ItemDefinitions.getItemDefinitions(id); } catch (Exception ex) { continue; }
            if (d == null || !d.loaded || d.name == null || d.name.equals("null")) continue;
            if (d.getCSOpcode(2640, 0) != 27 || d.getCSOpcode(2696, 0) != 27) continue;
            if (d.name.startsWith("Augmented ")) continue;   // augmentation results, not workbench products
            if (!plainItem(id)) continue;                    // drops the 13 noted duplicates
            if (id == UNUSED_JUNK_REFINER) continue;
            int blueprint = -1;
            for (int i = 0; i < 5; i++) if (d.getCSOpcode(2640 + i, 0) == 63) blueprint = d.getCSOpcode(2645 + i, 0);
            if (blueprint < 0) continue;                     // un-gated rows: protean cogs, crates, backpack combines
            int level = d.getCSOpcode(2645, 0), qty = d.getCSOpcode(2653, 1), ticks = d.getCSOpcode(5446, -1);
            double inv = d.getCSOpcode(2697, -1) / 10.0;
            if (level < 1 || level > 120 || qty < 1 || qty > 1000 || inv <= 0 || ticks < 2 || ticks > 5) {
                System.out.println("SKIP " + id + " " + d.name + " level=" + level + " qty=" + qty + " xp=" + inv + " ticks=" + ticks);
                continue;
            }
            int secondSkill = d.getCSOpcode(2698, 0);
            double secondXp = d.getCSOpcode(2699, 0) / 10.0;
            if (d.getCSOpcode(2700, 0) != 0) throw new IllegalStateException("Third XP award on " + id);
            pin("item", id);
            for (int i = 0; i < 10; i++) {
                int item = d.getCSOpcode(2655 + i, 0);
                if (item == 0 || item == 36365) continue;
                if (!plainItem(item)) throw new IllegalStateException("Unusable input " + item + " for " + id);
                pin("item", item);
            }
            int struct = d.getCSOpcode(2675, 0);
            if (struct != 0) {
                pin("struct", struct);
                RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(struct);
                for (int i = 0; i < 10; i++) {
                    int item = m.getIntValue(2655 + i);
                    if (item > 0 && plainItem(item)) pin("item", item);
                }
            }
            man.append(id).append('\t').append(level).append('\t').append(qty).append('\t').append(inv)
                    .append('\t').append(secondSkill).append('\t').append(secondXp).append('\t').append(blueprint)
                    .append('\t').append(ticks).append('\t').append(d.name).append('\n');
            rows++;
        }
        Files.write(res.resolve("invention-manufacture-950.tsv"), man.toString().getBytes(StandardCharsets.UTF_8));
        System.out.println("manufacture rows=" + rows);

        // ---------------------------------------------------------------- energies
        StringBuilder energy = new StringBuilder("# itemId\tamount\tname\n");
        for (int[] e : EXTRA_ENERGY) {
            if (!plainItem(e[0])) throw new IllegalStateException("Energy " + e[0]);
            pin("item", e[0]);
            energy.append(e[0]).append('\t').append(e[1]).append('\t').append(ItemDefinitions.getItemDefinitions(e[0]).name).append('\n');
        }
        Files.write(res.resolve("invention-energies-950.tsv"), energy.toString().getBytes(StandardCharsets.UTF_8));

        // ---------------------------------------------------------------- remaining pins
        for (int id : EXTRA_ITEMS) { if (!plainItem(id)) throw new IllegalStateException("Item " + id); pin("item", id); }
        for (int id : STATIONS) {
            ObjectDefinitions o = ObjectDefinitions.getObjectDefinitions(id);
            if (o == null || !o.loaded || !"Inventor's workbench".equals(o.name) || o.transforms != null)
                throw new IllegalStateException("Workbench " + id);
            pin("object", id);
        }
        pin("enum", 10742);
        pin("enum", 10743);
        pin("sequence", 27997);

        StringBuilder props = new StringBuilder("# Invention fourth pass - SHA-256 of the raw 950 cache definitions this skill depends on.\n");
        props.append("# item.<id> index19 group id>>>8 file id&255; object.<id> index16 id>>>8/id&255;\n");
        props.append("# struct.<id> index22 id>>>5/id&31; enum.<id> index17 id>>>8/id&255; sequence.<id> index20 id>>>7/id&127;\n");
        props.append("# blueprint.<dbRow> index2 group41 file <dbRow>.\n");
        for (Map.Entry<String, String> e : PINS.entrySet()) props.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        Files.write(res.resolve("invention-fourthpass-950.properties"), props.toString().getBytes(StandardCharsets.UTF_8));
        System.out.println("pins=" + PINS.size());
    }
}
