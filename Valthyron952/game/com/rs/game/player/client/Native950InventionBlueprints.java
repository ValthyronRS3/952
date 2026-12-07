package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.InventionDefinitions;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The 159 Invention blueprints of enum 10743, as a pinned table.
 *
 * Everything except the discovery XP is read back out of the cache and re-verified at boot: the DB row of
 * each blueprint (index 2, group 41), its column 0 id, column 7 kind, column 9 level and column 12
 * prerequisite. The discovery XP is not stored anywhere in the 950 cache (probe: DB columns 0..31 hold no
 * XP field), so it ships from the wiki Blueprints table as the "Perfect" optimisation value.
 */
public final class Native950InventionBlueprints {
    /** DB column 7: 0 research, 1 material, 2 device, 3 machine. */
    public static final int KIND_RESEARCH = 0, KIND_MATERIAL = 1, KIND_DEVICE = 2, KIND_MACHINE = 3;
    /** Wiki Discovery: the six optimisation levels and the fraction of the perfect XP each awards. */
    public static final double[] OPTIMISATION = {0.20, 0.40, 0.60, 0.70, 0.80, 1.00};
    public static final String[] OPTIMISATION_NAME = {"Poor", "Satisfactory", "Good", "Very good", "Excellent", "Perfect"};
    /** Enum indices of the nine junk-chance-reduction blueprints, which Native950InventionResearch owns. */
    public static final int JUNK_FIRST = 59, JUNK_LAST = 67;

    public static final class Blueprint {
        public final int index, dbRow, id, kind, level, prerequisiteId;
        public final double perfectXp;
        public final String name;
        Blueprint(int index, int dbRow, int id, int kind, int level, int prerequisiteId, double perfectXp, String name) {
            this.index = index; this.dbRow = dbRow; this.id = id; this.kind = kind; this.level = level;
            this.prerequisiteId = prerequisiteId; this.perfectXp = perfectXp; this.name = name;
        }
        public String label() {
            return (kind == KIND_MATERIAL ? "Material: " : kind == KIND_MACHINE ? "Machine: " : kind == KIND_DEVICE ? "Device: " : "Research: ") + name;
        }
    }

    private static List<Blueprint> table;
    private static Map<Integer, Blueprint> byId;
    private static Object verifiedStore;

    private Native950InventionBlueprints() {}

    public static synchronized List<Blueprint> table() {
        if (table != null) return table;
        List<Blueprint> rows = new ArrayList<Blueprint>();
        Map<Integer, Blueprint> ids = new HashMap<Integer, Blueprint>();
        try (Reader r = Native950InventionPins.reader("invention-blueprints-950.tsv")) {
            BufferedReader in = new BufferedReader(r);
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] c = line.split("\t");
                if (c.length != 8) throw new IllegalStateException("Malformed blueprint row: " + line);
                Blueprint b = new Blueprint(Integer.parseInt(c[0]), Integer.parseInt(c[1]), Integer.parseInt(c[2]),
                        Integer.parseInt(c[3]), Integer.parseInt(c[4]), Integer.parseInt(c[5]),
                        Double.parseDouble(c[6]), c[7]);
                if (b.index != rows.size() || b.level < 1 || b.level > 120 || b.kind < 0 || b.kind > 3 || !(b.perfectXp > 0))
                    throw new IllegalStateException("Invalid blueprint row: " + line);
                rows.add(b);
                if (ids.put(b.id, b) != null) throw new IllegalStateException("Duplicate blueprint id " + b.id);
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        if (rows.size() != 159) throw new IllegalStateException("Expected 159 blueprints, got " + rows.size());
        for (Blueprint b : rows)
            if (b.prerequisiteId >= 0 && !ids.containsKey(b.prerequisiteId))
                throw new IllegalStateException("Unresolved blueprint prerequisite " + b.prerequisiteId);
        byId = Collections.unmodifiableMap(ids);
        table = Collections.unmodifiableList(rows);
        return table;
    }

    public static int size() { return table().size(); }
    public static Blueprint byIndex(int index) { List<Blueprint> t = table(); return index < 0 || index >= t.size() ? null : t.get(index); }
    public static Blueprint byId(int id) { table(); return byId.get(id); }

    /** The blueprint a manufacture recipe requires, or null when the id is unknown. */
    public static Blueprint required(int blueprintId) { return blueprintId < 0 ? null : byId(blueprintId); }

    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("Blueprints require the paired 950 cache");
        if (verifiedStore == Cache.STORE) return;
        List<Blueprint> rows = table();
        if (!Native950InventionPins.pin("enum", 10743)) throw new IllegalStateException("Invention blueprint enum changed");
        ClientScriptMap map = ClientScriptMap.getMap(10743);
        if (map.getSize() != rows.size()) throw new IllegalStateException("Blueprint enum size changed: " + map.getSize());
        for (Blueprint b : rows) {
            if (map.getIntValue(b.index) != b.dbRow) throw new IllegalStateException("Blueprint row moved: " + b.index);
            if (!Native950InventionPins.pin("blueprint", b.dbRow)) throw new IllegalStateException("Blueprint bytes changed: " + b.dbRow);
            InventionDefinitions d = InventionDefinitions.getData(b.dbRow);
            Object kind = d.getDataInIndex(7), level = d.getDataInIndex(9), pre = d.getDataInIndex(12);
            if (!Integer.valueOf(b.id).equals(d.getDataInIndex(0)) || !b.name.equals(d.getDataInIndex(1))
                    || !Integer.valueOf(b.kind).equals(kind) || !Integer.valueOf(b.level).equals(level)
                    || (b.prerequisiteId < 0 ? pre != null : !Integer.valueOf(b.prerequisiteId).equals(pre)))
                throw new IllegalStateException("Blueprint data changed: " + b.dbRow + " " + b.name);
        }
        verifiedStore = Cache.STORE;
    }
}
