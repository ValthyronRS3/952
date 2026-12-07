package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

/**
 * Stream {@code npccombat} (round 6): legacy {@code spawns.json} rows that stand down for a stated
 * reason, not because a wiki overlay re-places them.
 *
 * <p>The one row today is the development Turael (8461) at 3219,3258 in Lumbridge. The hybrid
 * takeover ({@link Native950CityPopulations#suppresses(int, int)}) keeps every legacy row whose
 * identity no table re-places in its region, which is right for creatures and wrong for this one:
 * retail Turael stands only in Burthorpe (the master table's own spawn), and Lumbridge's Slayer master
 * is Jacquelyn, whom the Lumbridge table places at 3221,3221.</p>
 *
 * <p>Each row is keyed by identity and tile. {@link #verifyCacheBindings()} requires the legacy data to
 * hold exactly that row and no second row of the same identity in the same map region - the
 * stand-down is asked per region and identity by the spawn path, so this is what keeps it from ever
 * reaching a row it was not written for - and the identity's definition to hash to its pin.</p>
 */
public final class Native950SpawnSuppressions {

    private Native950SpawnSuppressions() { }

    public static final String TABLE = "/native950/npccombat-spawn-suppressions-950.tsv";

    /** One suppressed legacy row. */
    public static final class Row {
        public final int npcId, x, y, plane;
        public final String name, reason;
        Row(int npcId, int x, int y, int plane, String name, String reason) {
            this.npcId = npcId; this.x = x; this.y = y; this.plane = plane; this.name = name; this.reason = reason;
        }
        public int regionId() { return ((x >> 6) << 8) + (y >> 6); }
    }

    private static final List<Row> ROWS = load();
    private static volatile Object verifiedStore;

    /** Every suppressed row, in table order. */
    public static List<Row> rows() { return ROWS; }

    /**
     * True when the legacy row for {@code npcId} in {@code regionId} is one this table stands down.
     * Pure table lookup, independent of the overlay flags: the dev row is wrong in every world.
     */
    public static boolean suppresses(int regionId, int npcId) {
        for (Row row : ROWS) if (row.npcId == npcId && row.regionId() == regionId) return true;
        return false;
    }

    /** The reason for the stand-down, or null when the row is not suppressed here. */
    public static String reason(int regionId, int npcId) {
        for (Row row : ROWS) if (row.npcId == npcId && row.regionId() == regionId) return row.reason;
        return null;
    }

    private static List<Row> load() {
        List<Row> rows = new ArrayList<Row>();
        try (InputStream in = Native950SpawnSuppressions.class.getResourceAsStream(TABLE)) {
            if (in == null) throw new IllegalStateException("Missing 950 spawn-suppression table");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] p = line.split("\t", -1);
                if (p.length != 6) throw new IllegalStateException("Malformed spawn-suppression row: " + line);
                Row row = new Row(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]),
                        Integer.parseInt(p[3]), p[4], p[5]);
                if (row.npcId < 0 || row.x < 1 || row.y < 1 || row.x > 16383 || row.y > 16383
                        || row.plane < 0 || row.plane > 3 || row.name.isEmpty() || row.reason.isEmpty())
                    throw new IllegalStateException("Invalid spawn-suppression row: " + line);
                rows.add(row);
            }
        } catch (IOException broken) { throw new IllegalStateException(broken); }
        return Collections.unmodifiableList(rows);
    }

    /**
     * Re-checks each row: the identity hashes to its npccombat-950 pin and keeps its cache name, and
     * the legacy data (when loaded) holds exactly this row and no other row of the identity in the
     * region. Throws on the first disagreement.
     */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("950 spawn suppressions require the paired read-only cache");
        if (verifiedStore == Cache.STORE) return;
        Properties pins = new Properties();
        try (InputStream in = Native950SpawnSuppressions.class.getResourceAsStream(Native950NativeCombatRows.PINS)) {
            if (in == null) throw new IllegalStateException("Missing npccombat-950 pins");
            pins.load(in);
        } catch (IOException broken) { throw new IllegalStateException(broken); }
        for (Row row : ROWS) {
            String pin = pins.getProperty("npc." + row.npcId);
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(row.npcId >>> 7, row.npcId & 127);
            if (pin == null || raw == null || !pin.equals(Native950NativeCombatRows.hash(raw)))
                throw new IllegalStateException("Changed or unpinned suppressed identity " + row.npcId);
            NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(row.npcId);
            if (definition == null || !row.name.equals(definition.name))
                throw new IllegalStateException("Suppressed identity " + row.npcId + " is no longer " + row.name);
            if (NPCSpawnsDataParser.native947SpawnRegions() > 0) {
                int exact = 0, sameIdentity = 0;
                for (NPCSpawnsDataParser.Native950Spawn spawn : NPCSpawnsDataParser.native947Spawns(row.regionId())) {
                    if (spawn.npcId != row.npcId) continue;
                    sameIdentity++;
                    if (spawn.x == row.x && spawn.y == row.y && spawn.plane == row.plane) exact++;
                }
                if (exact != 1 || sameIdentity != 1)
                    throw new IllegalStateException("Suppressed legacy row " + row.npcId + " at " + row.x + ","
                            + row.y + "," + row.plane + " is not the only row of its identity in its region ("
                            + exact + " exact, " + sameIdentity + " in region)");
            }
        }
        verifiedStore = Cache.STORE;
    }
}
