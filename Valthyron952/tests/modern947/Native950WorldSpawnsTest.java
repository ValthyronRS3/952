package com.rs.game.player.client;

import com.rs.game.WorldTile;
import org.junit.Test;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import static org.junit.Assert.*;

/** Cacheless: row validation, region bucketing, the real table, the pin file and the respawn timer. */
public final class Native950WorldSpawnsTest {
    private static Native950WorldSpawns.Row row(int item, int x, int y, int plane) { return new Native950WorldSpawns.Row(item, x, y, plane); }

    @Test public void structuralValidationExcludesEachBadRowWithItsReasonAndKeepsOrder() {
        List<Native950WorldSpawns.Row> raw = Arrays.asList(
                row(1944, 3229, 3299, 0), null, row(-1, 3229, 3299, 0), row(Native950ItemCatalog.MAX_ITEM_ID + 1, 3229, 3299, 0),
                row(1944, 3229, 3299, 4), row(1944, 3229, 3299, -1), row(1944, -1, 3299, 0), row(1944, 3229, 16384, 0),
                row(1205, 3213, 3216, 1), row(1944, 3229, 3299, 0), row(1944, 3226, 3301, 0));
        Native950WorldSpawns.Loaded loaded = Native950WorldSpawns.validate(raw);
        assertEquals(3, loaded.rows.size());
        assertSame(raw.get(0), loaded.rows.get(0)); assertSame(raw.get(8), loaded.rows.get(1)); assertSame(raw.get(10), loaded.rows.get(2));
        assertEquals(8, loaded.excludedCount());
        Map<String, Integer> reasons = loaded.excluded;
        assertEquals(Integer.valueOf(1), reasons.get("missing row"));
        assertEquals(Integer.valueOf(2), reasons.get("item id outside the wire range"));
        assertEquals(Integer.valueOf(2), reasons.get("plane outside 0-3"));
        assertEquals(Integer.valueOf(2), reasons.get("tile outside the map"));
        assertEquals(Integer.valueOf(1), reasons.get("duplicate row"));
        assertEquals("duplicate row: item 1944 @ 3229,3299,0", loaded.excludedRows.get(7));
        try { loaded.rows.add(row(1, 1, 1, 0)); fail("kept rows must be read-only"); } catch (UnsupportedOperationException expected) { }
    }

    @Test public void emptyAndNullTablesAreEmptyNotFatal() {
        assertTrue(Native950WorldSpawns.validate(null).rows.isEmpty());
        assertTrue(Native950WorldSpawns.validate(new ArrayList<Native950WorldSpawns.Row>()).excluded.isEmpty());
    }

    @Test public void regionBucketingUsesTheWorldTileRegionIdAndKeepsFileOrder() {
        Native950WorldSpawns.Row a = row(1944, 3229, 3299, 0), b = row(1205, 3213, 3216, 1), c = row(1931, 3167, 3310, 0), d = row(1944, 3226, 3301, 0);
        assertEquals(new WorldTile(3229, 3299, 0).getRegionId(), a.regionId());
        assertEquals(12851, a.regionId()); assertEquals(12850, b.regionId()); assertEquals(12595, c.regionId());
        assertEquals(new WorldTile(3213, 3216, 1).getRegionId(), b.regionId());
        Map<Integer, List<Native950WorldSpawns.Row>> buckets = Native950WorldSpawns.bucket(Arrays.asList(a, b, c, d));
        assertEquals(3, buckets.size());
        assertEquals(Arrays.asList(a, d), buckets.get(12851));
        assertEquals(Arrays.asList(b), buckets.get(12850));
        assertEquals(1, a.tile().getPlane() + 1); assertEquals(1, b.tile().getPlane());
    }

    @Test public void theHarvestedTableLoadsCompletelyAndHoldsTheWikiLumbridgeSpawns() {
        Native950WorldSpawns.Loaded loaded = Native950WorldSpawns.loaded();
        assertEquals(1007, loaded.rows.size());
        assertEquals(0, loaded.excludedCount());
        assertEquals(178, Native950WorldSpawns.regionCount());
        // wiki "Egg" ItemSpawnLines: Fred's pen 3209,3286; the Groats' farm 3226,3301 and 3229,3299
        assertTrue(holds(1944, 3209, 3286, 0)); assertTrue(holds(1944, 3226, 3301, 0)); assertTrue(holds(1944, 3229, 3299, 0));
        // wiki "Bronze dagger": Sigmund's room, second floor of Lumbridge Castle, 3213,3216 plane 1
        assertTrue(holds(1205, 3213, 3216, 1));
        // wiki "Cook's Assistant": empty pot on the table on the ground floor of the mill; bucket near the prized dairy cow
        assertTrue(holds(1931, 3167, 3310, 0)); assertTrue(holds(1925, 3225, 3294, 0));
        assertEquals(6, Native950WorldSpawns.rowsFor(12851).size());
        assertTrue(Native950WorldSpawns.rowsFor(65535).isEmpty());
        assertEquals(15, count(1944));
        Set<Integer> ids = new HashSet<Integer>();
        for (Native950WorldSpawns.Row row : loaded.rows) { ids.add(row.itemId); assertTrue(row.plane >= 0 && row.plane <= 3); }
        assertEquals(192, ids.size());
    }

    @Test public void everyPlacedItemIdIsPinnedWithASha256() throws Exception {
        Properties pins = new Properties();
        try (InputStream in = Native950WorldSpawns.class.getResourceAsStream("/native950/world-spawns-950.properties")) {
            assertNotNull("pin file", in); pins.load(in);
        }
        assertEquals("950", pins.getProperty("revision"));
        int pinned = 0;
        Set<Integer> ids = new HashSet<Integer>();
        for (Native950WorldSpawns.Row row : Native950WorldSpawns.spawns()) ids.add(row.itemId);
        for (Integer id : ids) {
            String hash = pins.getProperty("item." + id);
            assertNotNull("unpinned item " + id, hash);
            assertTrue("not a sha256: " + hash, hash.matches("[0-9a-f]{64}"));
            pinned++;
        }
        assertEquals(192, pinned);
        for (String key : pins.stringPropertyNames()) if (key.startsWith("item.")) assertTrue("stale pin " + key, ids.contains(Integer.parseInt(key.substring(5))));
    }

    @Test public void respawnTimerIsTheEngineForeverItemTimer() {
        // World.addGroundItemForever's pickup path: WorldTasksManager.schedule(..., 100) = 100 ticks = 60 s
        assertEquals(100, Native950WorldSpawns.RESPAWN_TICKS);
        assertEquals(16383, Native950WorldSpawns.MAX_COORDINATE);
    }

    @Test public void theWikiFrameCorrectionMovesOnlyRowsDrawnOnThatCanvas() {
        Native950WorldSpawns.Row inside = row(1607, 4121, 3414, 0);   // wiki "Sapphire", Wendlewick line
        Native950WorldSpawns.Row outside = row(1944, 3229, 3299, 0);  // wiki "Egg", the Groats' farm
        Native950WorldSpawns.Row edge = row(401, Native950WorldSpawns.FRAME_X1, Native950WorldSpawns.FRAME_Y0, 0);
        Native950WorldSpawns.Loaded loaded = Native950WorldSpawns.validate(Arrays.asList(inside, outside, edge));
        assertEquals(2, loaded.framed);
        assertEquals(3, loaded.rows.size());
        assertEquals(4121 + Native950WorldSpawns.FRAME_DX, loaded.rows.get(0).x);
        assertEquals(3414 + Native950WorldSpawns.FRAME_DY, loaded.rows.get(0).y);
        assertSame("a row outside the canvas is kept untouched", outside, loaded.rows.get(1));
        assertTrue(Native950WorldSpawns.inWikiFrame(Native950WorldSpawns.FRAME_X0, Native950WorldSpawns.FRAME_Y1));
        assertFalse(Native950WorldSpawns.inWikiFrame(Native950WorldSpawns.FRAME_X0 - 1, Native950WorldSpawns.FRAME_Y0));
        assertFalse(Native950WorldSpawns.inWikiFrame(3229, 3299));
    }

    @Test public void theHarvestedTableCorrectsEightySevenHavenhytheRowsAndPinsTheirMapSquares() throws Exception {
        Native950WorldSpawns.Loaded loaded = Native950WorldSpawns.loaded();
        assertEquals(87, loaded.framed);
        int corrected = 0;
        Set<String> squares = new HashSet<String>();
        for (Native950WorldSpawns.Row row : loaded.rows) {
            assertFalse("a corrected row is still on the wiki canvas: " + row, Native950WorldSpawns.inWikiFrame(row.x, row.y));
            if (Native950WorldSpawns.inWikiFrame(row.x - Native950WorldSpawns.FRAME_DX, row.y - Native950WorldSpawns.FRAME_DY)) {
                corrected++;
                squares.add((row.x >> 6) + "_" + (row.y >> 6));
            }
        }
        assertEquals(87, corrected);
        assertEquals(22, squares.size());
        Properties pins = new Properties();
        try (InputStream in = Native950WorldSpawns.class.getResourceAsStream("/native950/world-spawn-frames-950.properties")) {
            assertNotNull("frame pin file", in); pins.load(in);
        }
        assertEquals("950", pins.getProperty("revision"));
        assertEquals(Native950WorldSpawns.FRAME_X0 + "," + Native950WorldSpawns.FRAME_X1 + ","
                + Native950WorldSpawns.FRAME_Y0 + "," + Native950WorldSpawns.FRAME_Y1, pins.getProperty("frame.havenhythe.box"));
        assertEquals(Native950WorldSpawns.FRAME_DX + "," + Native950WorldSpawns.FRAME_DY, pins.getProperty("frame.havenhythe.offset"));
        assertEquals("87", pins.getProperty("frame.havenhythe.rows"));
        int mapPins = 0;
        for (String key : pins.stringPropertyNames()) {
            if (!key.startsWith("frame.havenhythe.map.")) continue;
            assertTrue("not a sha256: " + key, pins.getProperty(key).matches("[0-9a-f]{64}"));
            assertTrue("stale frame pin " + key, squares.contains(key.substring("frame.havenhythe.map.".length())));
            mapPins++;
        }
        assertEquals(22, mapPins);
    }

    @Test public void publishedRespawnRatesAreTheWikiSecondsRoundedToWholeTicks() {
        Map<String, Integer> rates = Native950WorldSpawns.respawnRates();
        assertEquals("only the spawns whose own wiki page publishes a rate", 7, rates.size());
        // wiki "Super antipoison": "It respawns once every 49 seconds." - the page's only ItemSpawnLine,
        // the Observatory goblin house at 2467,3176, which this table holds as Super antipoison (1) 185.
        assertEquals(82, Native950WorldSpawns.publishedRespawnTicks(185, new WorldTile(2467, 3176, 0)));
        // wiki "Snape grass": "The snape grass in Hobgoblin Peninsula location spawns every 10 seconds."
        assertEquals(17, Native950WorldSpawns.publishedRespawnTicks(231, new WorldTile(2906, 3297, 0)));
        assertEquals(17, Native950WorldSpawns.publishedRespawnTicks(231, new WorldTile(2907, 3295, 0)));
        assertEquals(17, Native950WorldSpawns.publishedRespawnTicks(231, new WorldTile(2917, 3274, 0)));
        // wiki "Papyrus": "spawns every 45 seconds on the desk in Radimus Erkle's office"
        assertEquals(75, Native950WorldSpawns.publishedRespawnTicks(970, new WorldTile(2724, 3367, 0)));
        // wiki "Wooden shield": "north of the Varrock city wall where it respawns every 29 seconds"
        assertEquals(48, Native950WorldSpawns.publishedRespawnTicks(1171, new WorldTile(3204, 3515, 0)));
        // wiki "Grapes": "... and in the Cooks' Guild (every 45 seconds)"
        assertEquals(75, Native950WorldSpawns.publishedRespawnTicks(1987, new WorldTile(3144, 3450, 2)));
        // the Waterbirth snape grass, the Desert Mining Camp papyrus and the Wilderness sapphire publish none
        assertEquals(-1, Native950WorldSpawns.publishedRespawnTicks(231, new WorldTile(2500, 3730, 0)));
        assertEquals(-1, Native950WorldSpawns.publishedRespawnTicks(970, new WorldTile(3290, 3033, 1)));
        assertEquals(-1, Native950WorldSpawns.publishedRespawnTicks(1944, new WorldTile(3229, 3299, 0)));
        assertEquals(Native950WorldSpawns.RESPAWN_TICKS, Native950WorldSpawns.respawnTicks(row(1944, 3229, 3299, 0)));
        assertEquals(48, Native950WorldSpawns.respawnTicks(row(1171, 3204, 3515, 0)));
        for (Map.Entry<String, Integer> entry : rates.entrySet())
            assertTrue("rate out of range: " + entry, entry.getValue().intValue() >= 1 && entry.getValue().intValue() <= 6000);
    }

    private static boolean holds(int item, int x, int y, int plane) {
        for (Native950WorldSpawns.Row row : Native950WorldSpawns.spawns())
            if (row.itemId == item && row.x == x && row.y == y && row.plane == plane) return true;
        return false;
    }

    private static int count(int item) {
        int count = 0;
        for (Native950WorldSpawns.Row row : Native950WorldSpawns.spawns()) if (row.itemId == item) count++;
        return count;
    }
}
