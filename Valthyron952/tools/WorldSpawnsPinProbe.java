package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.route.Flags;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

/**
 * Audits every row of data/items/worldSpawns.json against the read-only 950 cache and writes
 * resources/native950/world-spawns-950.properties: SHA-256 of the raw index-19 item definition of
 * every item id the table places, with the decoded 950 name as a comment. Also reports, per row,
 * whether the tile is walkable, adjacent-only (table/crate/drawers/floor decoration, taken from one
 * step away) or has no collision map at all (excluded at seed time). An adjacent-only row with no
 * walkable neighbour from which {@code Native950GroundPickup.reaches} is true is listed as UNREACHABLE:
 * it is seeded and published but the one-step Take rule can never admit it.
 *
 * <pre>t5_probe spawns tools/WorldSpawnsPinProbe.java com.rs.game.player.client.WorldSpawnsPinProbe &lt;pin file&gt;</pre>
 */
public final class WorldSpawnsPinProbe {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        final String pinPath = args[1];
        Native950World.getInstance().execute(() -> {
            Native950WorldSpawns.Loaded table = Native950WorldSpawns.loaded();
            List<Native950WorldSpawns.Row> rows = table.rows;
            TreeMap<Integer, String> names = new TreeMap<Integer, String>();
            TreeMap<Integer, Integer> counts = new TreeMap<Integer, Integer>();
            int unnamed = 0;
            for (Native950WorldSpawns.Row r : rows) {
                Integer count = counts.get(r.itemId);
                counts.put(r.itemId, Integer.valueOf(count == null ? 1 : count.intValue() + 1));
                if (!names.containsKey(r.itemId)) {
                    Native950ItemCatalog.Entry e = Native950CacheItems.entry(r.itemId);
                    names.put(r.itemId, e == null ? null : e.name);
                    if (e == null) unnamed++;
                }
            }
            TreeSet<Integer> regions = new TreeSet<Integer>();
            for (Native950WorldSpawns.Row r : rows) regions.add(r.regionId());
            // Neighbouring squares too: World.getMask answers -1 for an unloaded region, so a row on a region
            // edge would otherwise be measured as having no walkable neighbour. In production the player's own
            // scene has those squares loaded.
            TreeSet<Integer> loadedRegions = new TreeSet<Integer>(regions);
            for (int region : regions)
                for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
                    int sx = (region >> 8) + dx, sy = (region & 255) + dy;
                    if (sx >= 0 && sy >= 0 && sx <= 255 && sy <= 255) loadedRegions.add((sx << 8) + sy);
                }
            for (int region : loadedRegions) World.getRegion(region, true);
            int walkable = 0, adjacentOnly = 0, noCollision = 0, unreachable = 0;
            List<String> adjacentRows = new ArrayList<String>(), noCollisionRows = new ArrayList<String>(), unreachableRows = new ArrayList<String>();
            for (Native950WorldSpawns.Row r : rows) {
                int mask = World.getMask(r.plane, r.x, r.y);
                if (mask == -1) { noCollision++; noCollisionRows.add(r + " " + names.get(r.itemId)); continue; }
                if ((mask & (Flags.FLOOR_BLOCKSWALK | Flags.FLOORDECO_BLOCKSWALK | Flags.OBJ)) == 0) { walkable++; continue; }
                adjacentOnly++;
                com.rs.game.WorldObject o = World.getObjectWithSlot(new WorldTile(r.x, r.y, r.plane), com.rs.game.Region.OBJECT_SLOT_FLOOR);
                adjacentRows.add(r + " " + names.get(r.itemId) + " mask=0x" + Integer.toHexString(mask)
                        + (o == null ? "" : " on " + o.getId() + "/" + o.getDefinitions().getName()));
                boolean reachable = false;
                WorldTile tile = new WorldTile(r.x, r.y, r.plane);
                // The reach rule is one step, or any tile touching the scenery the item stands on, so the
                // search ring is the widest footprint Native950GroundPickup considers plus one.
                int ring = Native950GroundPickup.MAX_OBJECT_SIZE + 1;
                for (int dx = -ring; dx <= ring && !reachable; dx++) for (int dy = -ring; dy <= ring && !reachable; dy++) {
                    if (dx == 0 && dy == 0) continue;
                    int nx = r.x + dx, ny = r.y + dy;
                    reachable = World.getMask(r.plane, nx, ny) != -1 && World.isFloorFree(r.plane, nx, ny)
                            && Native950GroundPickup.reaches(nx, ny, r.plane, tile);
                }
                if (!reachable) { unreachable++; unreachableRows.add(r + " " + names.get(r.itemId) + " mask=0x" + Integer.toHexString(mask)
                        + (Native950GroundPickup.standsOn(tile) == null ? " standsOn=none" : " standsOn=" + Native950GroundPickup.standsOn(tile).getId())); }
            }
            System.out.println("rows=" + rows.size() + " (file exclusions " + table.excluded + ") ids=" + names.size()
                    + " regions=" + regions.size() + " unnamed=" + unnamed + " walkable=" + walkable
                    + " adjacentOnly=" + adjacentOnly + " (unreachable within one step: " + unreachable + ") noCollision=" + noCollision);
            for (String s : adjacentRows) System.out.println("ADJACENT " + s);
            for (String s : unreachableRows) System.out.println("UNREACHABLE " + s);
            for (String s : noCollisionRows) System.out.println("NOCOLLISION " + s);
            for (Map.Entry<Integer, String> e : names.entrySet()) if (e.getValue() == null) System.out.println("UNNAMED " + e.getKey());
            StringBuilder out = new StringBuilder();
            out.append("# World item spawns (roadmap #14/#15): SHA-256 of the raw 950 item definition (index 19) of every\n");
            out.append("# item id that data/items/worldSpawns.json places. Generated by tools/WorldSpawnsPinProbe.java against\n");
            out.append("# the read-only 950 cache on 2026-09-20; verified at startup by Native950WorldSpawns.verifyCacheBindings()\n");
            out.append("# (Native950CachePreflight). The comment above each pin is the decoded 950 name (matches dumps/items.txt)\n");
            out.append("# and the number of spawn rows that place it.\n");
            out.append("format=1\nrevision=950\n");
            for (Map.Entry<Integer, String> e : names.entrySet()) {
                if (e.getValue() == null) continue;
                byte[] raw = Cache.STORE.getIndexes()[19].getFile(e.getKey() >>> 8, e.getKey() & 255);
                int n = counts.get(e.getKey()).intValue();
                out.append("# ").append(e.getKey()).append(' ').append(e.getValue()).append(" (").append(n).append(n == 1 ? " spawn)\n" : " spawns)\n");
                out.append("item.").append(e.getKey()).append('=').append(Native950WorldSpawns.sha256(raw)).append('\n');
            }
            Files.write(Paths.get(pinPath), out.toString().getBytes("ISO-8859-1"));
            System.out.println("wrote " + pinPath + " with " + (names.size() - unnamed) + " pins");
            return null;
        }).get(600, TimeUnit.SECONDS);
        System.exit(0);
    }
}
