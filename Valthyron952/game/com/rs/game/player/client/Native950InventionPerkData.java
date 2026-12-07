package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.network.io.InputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The current Invention perk-generation data, read straight out of the 950 cache.
 *
 * <p>DB table 8 (index 2, group 41) holds the 85 perks: column 0 id, 1 name, 6 = 2 for the two-slot perks,
 * 7 the rank rows (rank, threshold, cost, ancientOnly) and 8 = 1 when the perk is one of the "helpful" perks
 * that activate 10% more often on a level-20 item. DB table 4 holds the materials (enum 10742 maps the
 * material index onto the row): column 0 id, 1 name, 7 category (1 junk, 2 common part, 3 uncommon, 4 rare,
 * 5 ancient, 6 refined), 9 the blueprint id that unlocks it, and 10/11/12 the weapon/armour/tool perk
 * contributions (perkId, base, roll). Probe dump + cross-check: every perk rank row and every material
 * contribution equals the RS3 wiki perk calculator data (MediaWiki:Gadget-perkcalc-data.js), 0 differences.
 *
 * <p>The per-slot gizmo experience is not in the cache; it ships from the wiki "Materials" table
 * (invention-material-xp-950.tsv, joined by exact material name, all 82 materials + Junk).
 */
public final class Native950InventionPerkData {
    public static final int WEAPON = 0, ARMOUR = 1, TOOL = 2;
    public static final int CATEGORY_JUNK = 1, CATEGORY_COMMON = 2, CATEGORY_UNCOMMON = 3, CATEGORY_RARE = 4,
            CATEGORY_ANCIENT = 5, CATEGORY_REFINED = 6;
    static final int MATERIAL_ENUM = 10742, PERK_TABLE = 8, MATERIAL_TABLE = 4;

    public static final class Rank {
        public final int rank, threshold, cost;
        public final boolean ancientOnly;
        Rank(int rank, int threshold, int cost, boolean ancientOnly) {
            this.rank = rank; this.threshold = threshold; this.cost = cost; this.ancientOnly = ancientOnly;
        }
    }

    public static final class PerkDef {
        public final int id, dbRow;
        public final String name;
        public final boolean twoSlot, level20Boost, live;
        public final List<Rank> ranks;
        PerkDef(int id, int dbRow, String name, boolean twoSlot, boolean level20Boost, boolean live, List<Rank> ranks) {
            this.id = id; this.dbRow = dbRow; this.name = name; this.twoSlot = twoSlot; this.level20Boost = level20Boost;
            this.live = live; this.ranks = Collections.unmodifiableList(ranks);
        }
        /** Highest rank a normal (non-ancient) gizmo can hold. */
        public int maxStandardRank() { int max = 0; for (Rank r : ranks) if (!r.ancientOnly) max = Math.max(max, r.rank); return max; }
        public int maxRank() { int max = 0; for (Rank r : ranks) max = Math.max(max, r.rank); return max; }
    }

    public static final class Contribution {
        public final int perkId, base, roll;
        Contribution(int perkId, int base, int roll) { this.perkId = perkId; this.base = base; this.roll = roll; }
    }

    public static final class MaterialDef {
        public final int index, dbRow, id, category, blueprintId;
        public final String name;
        public final double xp;
        final List<List<Contribution>> byType;
        MaterialDef(int index, int dbRow, int id, String name, int category, int blueprintId, double xp, List<List<Contribution>> byType) {
            this.index = index; this.dbRow = dbRow; this.id = id; this.name = name; this.category = category;
            this.blueprintId = blueprintId; this.xp = xp; this.byType = byType;
        }
        public List<Contribution> contributions(int gizmoType) { return byType.get(gizmoType); }
        /** Wiki Perks: "Common materials require 5 materials to occupy a slot. All other materials (including junk) take 1". */
        public int slotCost() { return category == CATEGORY_COMMON ? 5 : 1; }
        public boolean ancientOnly() { return category == CATEGORY_ANCIENT; }
    }

    private static Object loadedStore;
    private static Map<Integer, PerkDef> perks;
    private static List<MaterialDef> materials;

    private Native950InventionPerkData() {}

    /** Decoded DB row: column -> list of tuples (each an Object[]), plus the table id. */
    static final class Row {
        int table = -1;
        final Map<Integer, List<Object[]>> columns = new HashMap<>();
        List<Object[]> column(int c) { List<Object[]> v = columns.get(c); return v == null ? Collections.<Object[]>emptyList() : v; }
        int integer(int c, int fallback) { List<Object[]> v = column(c); return v.isEmpty() ? fallback : (Integer) v.get(0)[0]; }
        String string(int c) { List<Object[]> v = column(c); return v.isEmpty() ? null : (String) v.get(0)[0]; }
    }

    /** DB row format: opcode 4 = table id byte, opcode 3 = typed columns (types: 36 string, 35/110 long, else int). */
    static Row decode(int dbRow) {
        byte[] raw = Cache.STORE.getIndexes()[2].getFile(41, dbRow);
        if (raw == null) throw new IllegalStateException("Missing Invention DB row " + dbRow);
        InputStream in = new InputStream(raw);
        Row row = new Row();
        for (;;) {
            int op = in.readUnsignedByte();
            if (op == 0) break;
            if (op == 4) { row.table = in.readUnsignedByte(); continue; }
            if (op != 3) throw new IllegalStateException("Unknown DB row opcode " + op + " in " + dbRow);
            in.readUnsignedByte(); // column count
            for (int c = in.readUnsignedByte(); c != 255; c = in.getRemaining() > 0 ? in.readUnsignedByte() : 255) {
                int width = in.readUnsignedByte();
                int[] types = new int[width];
                for (int i = 0; i < width; i++) types[i] = in.readUnsignedSmart();
                int count = in.readUnsignedSmart();
                List<Object[]> tuples = new ArrayList<>(count);
                for (int k = 0; k < count; k++) {
                    Object[] tuple = new Object[width];
                    for (int i = 0; i < width; i++)
                        tuple[i] = types[i] == 36 ? in.readString() : types[i] == 35 || types[i] == 110 ? (Object) in.readLong() : (Object) in.readInt();
                    tuples.add(tuple);
                }
                row.columns.put(c, tuples);
            }
        }
        return row;
    }

    private static synchronized void load() {
        if (Cache.STORE == null) throw new IllegalStateException("Perk data requires the 950 cache");
        if (loadedStore == Cache.STORE && perks != null) return;
        Map<Integer, PerkDef> perkMap = new LinkedHashMap<>();
        try (BufferedReader in = new BufferedReader(Native950InventionPins.reader("invention-perks-950.tsv"))) {
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] c = line.split("\t");
                if (c.length != 4) throw new IllegalStateException("Malformed perk row: " + line);
                int id = Integer.parseInt(c[0]), dbRow = Integer.parseInt(c[1]);
                Row row = decode(dbRow);
                if (row.table != PERK_TABLE || row.integer(0, -1) != id || !c[2].equals(row.string(1)))
                    throw new IllegalStateException("Perk row changed: " + line);
                List<Rank> ranks = new ArrayList<>();
                for (Object[] t : row.column(7))
                    ranks.add(new Rank((Integer) t[0], (Integer) t[1], (Integer) t[2], ((Integer) t[3]) == 1));
                if (ranks.isEmpty()) throw new IllegalStateException("Perk without ranks: " + line);
                if (perkMap.put(id, new PerkDef(id, dbRow, c[2], row.integer(6, 1) == 2, row.integer(8, 0) == 1,
                        "1".equals(c[3]), ranks)) != null) throw new IllegalStateException("Duplicate perk " + id);
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        Map<String, double[]> xp = new HashMap<>();
        try (BufferedReader in = new BufferedReader(Native950InventionPins.reader("invention-material-xp-950.tsv"))) {
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] c = line.split("\t");
                xp.put(c[0], new double[]{Integer.parseInt(c[1]), Double.parseDouble(c[2])});
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        ClientScriptMap map = ClientScriptMap.getMap(MATERIAL_ENUM);
        List<MaterialDef> mats = new ArrayList<>();
        for (int index = 0; index < map.getSize(); index++) {
            int dbRow = map.getIntValue(index);
            Row row = decode(dbRow);
            String name = row.string(1);
            if (row.table != MATERIAL_TABLE || name == null) throw new IllegalStateException("Material row changed: " + index);
            double[] x = xp.get(name);
            if (x == null) throw new IllegalStateException("No wiki experience for material " + name);
            List<List<Contribution>> byType = new ArrayList<>();
            for (int col = 10; col <= 12; col++) {
                List<Contribution> list = new ArrayList<>();
                for (Object[] t : row.column(col)) {
                    int perk = (Integer) t[0];
                    if (!perkMap.containsKey(perk)) throw new IllegalStateException("Material " + name + " names unknown perk " + perk);
                    list.add(new Contribution(perk, (Integer) t[1], (Integer) t[2]));
                }
                byType.add(Collections.unmodifiableList(list));
            }
            mats.add(new MaterialDef(index, dbRow, row.integer(0, -1), name, row.integer(7, 0), row.integer(9, -1), x[1],
                    Collections.unmodifiableList(byType)));
        }
        perks = Collections.unmodifiableMap(perkMap);
        materials = Collections.unmodifiableList(mats);
        loadedStore = Cache.STORE;
    }

    public static PerkDef perk(int id) { load(); return perks.get(id); }
    public static Map<Integer, PerkDef> perks() { load(); return perks; }
    public static List<MaterialDef> materials() { load(); return materials; }
    public static MaterialDef material(int index) { load(); return index < 0 || index >= materials.size() ? null : materials.get(index); }
    public static String perkName(int id) { PerkDef d = perk(id); return d == null ? "perk " + id : d.name; }
    public static int perkId(String name) { load(); for (PerkDef d : perks.values()) if (d.name.equalsIgnoreCase(name)) return d.id; return -1; }

    /** Boot/acceptance check: the shape the generator depends on. */
    public static void verify() {
        load();
        if (perks.size() != 85) throw new IllegalStateException("Expected 85 perks, got " + perks.size());
        if (materials.size() != 83) throw new IllegalStateException("Expected 83 materials, got " + materials.size());
        if (materials.get(Native950Invention.JUNK_SLOT).category != CATEGORY_JUNK) throw new IllegalStateException("Junk moved");
        int twoSlot = 0, ancientMats = 0;
        for (PerkDef d : perks.values()) if (d.twoSlot) twoSlot++;
        for (MaterialDef m : materials) if (m.ancientOnly()) ancientMats++;
        if (twoSlot != 2 || ancientMats != 4) throw new IllegalStateException("Perk data shape changed");
        if (!"Enhanced Efficient".equals(perkName(64)) || !"Eruptive".equals(perkName(4)) || !"Equilibrium".equals(perkName(76)))
            throw new IllegalStateException("Perk ids changed");
    }
}
