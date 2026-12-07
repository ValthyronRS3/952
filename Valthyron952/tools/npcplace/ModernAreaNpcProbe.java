import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.client.Native950MeleeReach;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Phase-2 validation probe for the modern-area NPC placement pass.
 *
 * <p>Reads the four phase-1 TSVs, dedupes on (npcId, x, y, plane) and, for every surviving row,
 * reports what the <b>live 950 cache</b> says rather than what the harvest said: the definition
 * name, size, combat level, menu options, transform target and varbit/varp, whether
 * {@code NPC.createNative950Diagnostic} would accept the id at all, the footprint collision
 * result for the NPC's own cache size, the map-mask density on that plane (the
 * {@code isFloorFree}-on-an-unbuilt-plane trap), and the SHA-256 of the raw index-18 file so the
 * pin table can be generated from the same run.
 *
 * <p>Usage: {@code ModernAreaNpcProbe <cache-dir> <tsv...>}
 */
public final class ModernAreaNpcProbe {

    private static final String[] COLS = {"area", "npcId", "cacheName", "wikiName", "x", "y", "plane",
            "wander", "combat", "standable", "source", "confidence"};

    static final class Row {
        String area, wikiName, source, confidence, harvestCombat, harvestStandable;
        int npcId, x, y, plane, wander;
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) throw new IllegalArgumentException("Usage: ModernAreaNpcProbe <cache> <tsv...>");
        Cache.initFlatReadOnly(Paths.get(args[0]));

        List<Row> rows = new ArrayList<Row>();
        Set<String> seen = new LinkedHashSet<String>();
        int read = 0, duplicates = 0;
        for (int file = 1; file < args.length; file++) {
            BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(args[file]), "UTF-8"));
            for (String line; (line = in.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] cell = line.split("\t");
                if (cell.length != COLS.length) throw new IllegalStateException("Bad row: " + line);
                if ("area".equals(cell[0])) continue;
                read++;
                Row row = new Row();
                row.area = cell[0]; row.npcId = Integer.parseInt(cell[1]); row.wikiName = cell[3];
                row.x = Integer.parseInt(cell[4]); row.y = Integer.parseInt(cell[5]);
                row.plane = Integer.parseInt(cell[6]); row.wander = Integer.parseInt(cell[7]);
                row.harvestCombat = cell[8]; row.harvestStandable = cell[9];
                row.source = cell[10]; row.confidence = cell[11];
                String key = row.npcId + ":" + row.x + ":" + row.y + ":" + row.plane;
                if (!seen.add(key)) { duplicates++; System.out.println("DUPLICATE\t" + key + "\t" + row.area + "\t" + row.wikiName); continue; }
                rows.add(row);
            }
            in.close();
        }
        System.out.println("READ\t" + read + "\tDEDUPED\t" + rows.size() + "\tDROPPED\t" + duplicates);

        // ---------------------------------------------------------------- identity
        Map<Integer, String> hashes = new LinkedHashMap<Integer, String>();
        Set<Integer> distinct = new LinkedHashSet<Integer>();
        for (Row row : rows) distinct.add(Integer.valueOf(row.npcId));
        System.out.println("DISTINCT_IDS\t" + distinct.size());
        for (Integer id : distinct) {
            int npcId = id.intValue();
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(npcId >>> 7, npcId & 127);
            String name = "-", transform = "-", options = "-", flags = "-";
            int size = -1, level = -1, models = -1;
            boolean strict = false, diagnostic = false;
            String diagnosticReason = "";
            if (raw != null) {
                hashes.put(id, sha256(raw));
                try {
                    NPCDefinitions def = NPCDefinitions.decodeStrict947(npcId, raw, null);
                    strict = true;
                    name = def.name == null ? "<null>" : def.name;
                    size = def.size; level = def.combatLevel;
                    models = def.models == null ? 0 : def.models.length;
                    if (def.transformTo != null) {
                        StringBuilder sb = new StringBuilder();
                        for (int child : def.transformTo) {
                            if (sb.length() > 0) sb.append(',');
                            sb.append(child);
                            if (child >= 0 && child <= 65534) sb.append('=').append(nameOf(child));
                        }
                        transform = sb.toString();
                    }
                    flags = "varbit=" + def.varbitId + " varp=" + def.varId;
                    StringBuilder opt = new StringBuilder();
                    if (def.menuOptions != null) for (String o : def.menuOptions) if (o != null) {
                        if (opt.length() > 0) opt.append('|'); opt.append(o);
                    }
                    options = opt.length() == 0 ? "<none>" : opt.toString();
                } catch (RuntimeException bad) { diagnosticReason = "strict-decode:" + bad.getMessage(); }
            } else diagnosticReason = "absent-from-index-18";
            try {
                NPC probe = NPC.createNative950Diagnostic(npcId, new WorldTile(3222, 3218, 0));
                diagnostic = probe != null;
            } catch (RuntimeException refused) { diagnosticReason = refused.getMessage(); }
            System.out.println("ID\t" + npcId + "\tname=" + name + "\tsize=" + size + "\tlevel=" + level
                    + "\tmodels=" + models + "\tstrict=" + strict + "\tdiagnostic=" + diagnostic
                    + "\treason=" + diagnosticReason + "\ttransform=" + transform + "\t" + flags
                    + "\toptions=" + options + "\tsha256=" + hashes.get(id));
        }

        // ---------------------------------------------------------------- tiles
        int clear = 0, blocked = 0;
        for (Row row : rows) {
            NPCDefinitions def = NPCDefinitions.getNPCDefinitions(row.npcId);
            int size = def == null || def.size < 1 ? 1 : def.size;
            WorldTile tile = new WorldTile(row.x, row.y, row.plane);
            World.getRegion(tile.getRegionId(), true);
            World.getRegion(new WorldTile(row.x + size, row.y + size, row.plane).getRegionId(), true);
            boolean standable;
            try { standable = Native950MeleeReach.clearFootprint(tile, size); }
            catch (RuntimeException failure) { standable = false; }
            if (standable) clear++; else blocked++;
            String nearest = standable ? "-" : nearestClear(tile, size);
            System.out.println("TILE\t" + row.area + "\t" + row.npcId + "\t" + row.wikiName + "\t" + row.x + ","
                    + row.y + "," + row.plane + "\tsize=" + size + "\tstandable=" + standable
                    + "\tharvest=" + row.harvestStandable + "\tnearest=" + nearest
                    + "\tdensity=" + density(row.x, row.y, row.plane));
        }
        System.out.println("TILES\tclear=" + clear + "\tblocked=" + blocked);

        // ---------------------------------------------------------------- pins
        System.out.println("# --- pin block ---");
        System.out.println("revision=950");
        for (Map.Entry<Integer, String> pin : hashes.entrySet())
            System.out.println("npc." + pin.getKey() + "=" + pin.getValue());
    }

    static String nameOf(int id) {
        try {
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            if (raw == null) return "<absent>";
            NPCDefinitions def = NPCDefinitions.decodeStrict947(id, raw, null);
            return def.name == null ? "<unnamed>" : def.name;
        } catch (RuntimeException bad) { return "<undecodable>"; }
    }

    /**
     * Non-zero clipping masks in a 32x32 sample around the tile on that plane. {@code isFloorFree}
     * answers "yes" for a plane that was never built, so a bare collision pass is not evidence the
     * NPC is standing on floor; this is the density test the Um harvest settled it with.
     */
    static int density(int x, int y, int plane) {
        int hits = 0;
        for (int dx = -16; dx < 16; dx++) for (int dy = -16; dy < 16; dy++) {
            int tx = x + dx, ty = y + dy;
            if (tx < 0 || ty < 0) continue;
            World.getRegion(new WorldTile(tx, ty, plane).getRegionId(), true);
            if (World.getMask(plane, tx, ty) != 0) hits++;
        }
        return hits;
    }

    static String nearestClear(WorldTile tile, int size) {
        for (int radius = 1; radius <= 8; radius++)
            for (int dx = -radius; dx <= radius; dx++) for (int dy = -radius; dy <= radius; dy++) {
                if (Math.max(Math.abs(dx), Math.abs(dy)) != radius) continue;
                WorldTile candidate = new WorldTile(tile.getX() + dx, tile.getY() + dy, tile.getPlane());
                World.getRegion(candidate.getRegionId(), true);
                if (Native950MeleeReach.clearFootprint(candidate, size))
                    return candidate.getX() + "," + candidate.getY() + "(d=" + radius + ")";
            }
        return "none<=8";
    }

    static String sha256(byte[] data) throws Exception {
        StringBuilder hex = new StringBuilder();
        for (byte v : MessageDigest.getInstance("SHA-256").digest(data)) hex.append(String.format("%02x", v & 255));
        return hex.toString();
    }
}
