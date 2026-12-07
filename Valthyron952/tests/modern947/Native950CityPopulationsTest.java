package com.rs.game.player.client;

import org.junit.Test;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * The eleven wiki overlay tables and the rules {@link Native950CityPopulations} applies to them,
 * checked without a cache.
 *
 * <p>Everything that needs the installed 950 cache - identity hashes, definition names, collision,
 * the real region-load hook and the published NPC_INFO frame - is asserted by
 * {@link Native950CityPopulationAcceptance}. What is asserted here is the part a regenerated table
 * can silently break: the schema, the corpus size against the authored ceiling, the cross-table
 * duplicate set the dedupe exists to resolve, the determinism of that resolution under the
 * documented placement order, the injectivity of the dedupe key, and the promise that the dedupe
 * is completely inert while the overlays are switched off.</p>
 */
public class Native950CityPopulationsTest {

    /**
     * The documented placement order: the shipped modern-area table first (a contested tile keeps
     * the population it already had), then the hand-authored single-area tables, then the bulk
     * loader. This must stay in step with {@code Native950CityPopulations.AREAS}.
     */
    private static final String[] ORDER = {
        "modern-area", "lumbridge", "varrock", "falador", "ardougne", "alkharid", "edgeville",
        "taverley", "yanille", "rellekka", "havenhythe", "cities"
    };

    /** The 34 areas the bulk loader owned before round 2, in {@code Native950Cities.AREAS} order. */
    private static final String[] ORIGINAL_CITY_AREAS = {
        "draynor", "portsarim", "catherby", "seers", "camelot", "burthorpe", "canifis",
        "brimhaven", "musapoint", "shilo", "nardah", "pollnivneach", "barbarian", "rimmington",
        "witchaven", "lletya", "mosleharmless", "taibwowannai", "etceteria", "neitiznot",
        "jatizso", "lunarisle", "apeatoll", "gutanoth", "prifddinas",
        "taverleydungeon", "gwd1", "gwd2", "edgevilledungeon", "lumbridgeswampcaves",
        "mosleharmlesscaves", "kalphitehive", "senntisten", "brimhavendungeon",
    };

    /**
     * Every area the bulk loader owns, read from the loader itself rather than copied here.
     * Merge round 2: r2/npcwiki added its countryside blocks as a second array
     * ({@code SUPPLEMENT_AREAS}), so a hand-copied list of the original 34 silently stopped
     * measuring most of the corpus this test is named for. It now asks the loader for both.
     */
    private static final String[] CITY_AREAS = allAreas();

    private static String[] allAreas() {
        String[] base = ORIGINAL_CITY_AREAS, extra = Native950Cities.supplementAreas();
        String[] merged = new String[base.length + extra.length];
        System.arraycopy(base, 0, merged, 0, base.length);
        System.arraycopy(extra, 0, merged, base.length, extra.length);
        return merged;
    }

    private static final class Row {
        final int npcId, x, y, plane, wander;
        final String name, area, table;
        Row(String[] cell, String table) {
            npcId = Integer.parseInt(cell[0]); x = Integer.parseInt(cell[1]);
            y = Integer.parseInt(cell[2]); plane = Integer.parseInt(cell[3]);
            wander = Integer.parseInt(cell[4]); name = cell[5]; area = cell[6];
            this.table = table;
        }
        long key() { return Native950CityPopulations.key(npcId, x, y, plane); }
        String tile() { return npcId + ":" + x + ":" + y + ":" + plane; }
    }

    private static List<Row> read(String table) throws Exception {
        String resource = "/native950/" + table + "-npcs-950.tsv";
        InputStream in = Native950CityPopulationsTest.class.getResourceAsStream(resource);
        assertNotNull("Missing resource " + resource, in);
        List<Row> rows = new ArrayList<Row>();
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            for (String line; (line = reader.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] cell = line.split("\t");
                assertEquals("Row of " + table + " must carry seven columns: " + line, 7, cell.length);
                rows.add(new Row(cell, table));
            }
        } finally { in.close(); }
        assertFalse(table + " must carry rows", rows.isEmpty());
        return rows;
    }

    /** Every table of one wired overlay, keyed by the order name. */
    private static Map<String, List<Row>> corpus() throws Exception {
        Map<String, List<Row>> tables = new LinkedHashMap<String, List<Row>>();
        for (String name : ORDER) {
            if ("cities".equals(name)) {
                // The bulk loader's own global dedupe drops a boundary row two of its areas pin.
                List<Row> combined = new ArrayList<Row>();
                Set<String> tiles = new HashSet<String>();
                for (String area : CITY_AREAS)
                    for (Row row : read(area)) {
                        assertEquals("Area column mismatch in " + area, area, row.area);
                        if (tiles.add(row.tile())) combined.add(row);
                    }
                tables.put(name, combined);
            } else {
                tables.put(name, read(name));
            }
        }
        return tables;
    }

    @Test public void everyRowIsInsideTheBoundsAddAuthoredNpcEnforces() throws Exception {
        for (Map.Entry<String, List<Row>> table : corpus().entrySet())
            for (Row row : table.getValue()) {
                assertTrue(table.getKey() + " npc id out of range: " + row.npcId,
                        row.npcId >= 0 && row.npcId <= 65534);
                assertTrue(table.getKey() + " x out of range: " + row.x, row.x >= 1 && row.x <= 16383);
                assertTrue(table.getKey() + " y out of range: " + row.y, row.y >= 1 && row.y <= 16383);
                assertTrue(table.getKey() + " plane out of range: " + row.plane, row.plane >= 0 && row.plane <= 3);
                // addAuthoredNpc rejects anything outside 0..8, so a bad wander is a region that
                // silently loses its whole population at run time.
                assertTrue(table.getKey() + " wander out of range: " + row.wander,
                        row.wander >= 0 && row.wander <= 8);
                assertFalse(table.getKey() + " row has no cache name", row.name.isEmpty());
            }
    }

    @Test public void eachTableDedupesItsOwnTiles() throws Exception {
        for (Map.Entry<String, List<Row>> table : corpus().entrySet()) {
            Set<String> tiles = new HashSet<String>();
            for (Row row : table.getValue())
                assertTrue(table.getKey() + " places the same NPC on one tile twice: " + row.tile(),
                        tiles.add(row.tile()));
        }
    }

    @Test public void everyRowIdIsPinnedExactlyOnceAndNoPinIsOrphaned() throws Exception {
        Map<String, Set<Integer>> ids = new LinkedHashMap<String, Set<Integer>>();
        for (Map.Entry<String, List<Row>> table : corpus().entrySet()) {
            Set<Integer> used = new TreeSet<Integer>();
            for (Row row : table.getValue()) used.add(Integer.valueOf(row.npcId));
            ids.put(table.getKey(), used);
        }
        for (String name : ORDER) {
            if ("cities".equals(name)) {
                // The bulk loader keeps one pin file per area.
                for (String area : CITY_AREAS) {
                    Set<Integer> used = new TreeSet<Integer>();
                    for (Row row : read(area)) used.add(Integer.valueOf(row.npcId));
                    checkPins(area, used);
                }
            } else {
                checkPins(name, ids.get(name));
            }
        }
    }

    private static void checkPins(String table, Set<Integer> used) throws Exception {
        String resource = "/native950/" + table + "-npcs-950.properties";
        InputStream in = Native950CityPopulationsTest.class.getResourceAsStream(resource);
        assertNotNull("Missing pin file " + resource, in);
        Properties pins = new Properties();
        try { pins.load(in); } finally { in.close(); }
        assertEquals(table + " pins are not revision 950", "950", pins.getProperty("revision"));
        Set<Integer> pinned = new TreeSet<Integer>();
        for (String key : pins.stringPropertyNames()) {
            if ("revision".equals(key) || "suppressedIds".equals(key)) continue;
            assertTrue(table + " has a pin key that is not an npc pin: " + key, key.startsWith("npc."));
            assertEquals(table + " pin " + key + " is not a SHA-256", 64, pins.getProperty(key).length());
            pinned.add(Integer.valueOf(key.substring(4)));
        }
        assertEquals(table + " pins and rows disagree", used, pinned);
    }

    /**
     * The dedupe's reason to exist: twelve independently generated tables claim fifteen tiles
     * twice. A regenerated table that adds a sixteenth must be looked at, not silently absorbed.
     */
    @Test public void theCrossTableDuplicateSetIsTheKnownFifteen() throws Exception {
        Map<String, List<String>> owners = new LinkedHashMap<String, List<String>>();
        for (Map.Entry<String, List<Row>> table : corpus().entrySet())
            for (Row row : table.getValue()) {
                List<String> claiming = owners.get(row.tile());
                if (claiming == null) owners.put(row.tile(), claiming = new ArrayList<String>());
                claiming.add(table.getKey());
            }
        List<String> contested = new ArrayList<String>();
        for (Map.Entry<String, List<String>> entry : owners.entrySet())
            if (entry.getValue().size() > 1) contested.add(entry.getKey() + " " + entry.getValue());
        assertEquals("The cross-table duplicate set changed: " + contested, 14, contested.size()); // NPCSPAWNS merge: burthorpe-taverley dropped the Taverley copy of the Falador west-bank banker
    }

    /** The documented order must resolve every contested tile to exactly one deterministic winner. */
    @Test public void theDocumentedOrderResolvesEveryContestedTile() throws Exception {
        Map<String, Set<String>> owners = new LinkedHashMap<String, Set<String>>();
        for (Map.Entry<String, List<Row>> table : corpus().entrySet())
            for (Row row : table.getValue()) {
                Set<String> claiming = owners.get(row.tile());
                if (claiming == null) owners.put(row.tile(), claiming = new LinkedHashSet<String>());
                claiming.add(table.getKey());
            }
        Map<String, Integer> rank = new HashMap<String, Integer>();
        for (int index = 0; index < ORDER.length; index++) rank.put(ORDER[index], Integer.valueOf(index));
        for (Map.Entry<String, Set<String>> entry : owners.entrySet()) {
            if (entry.getValue().size() < 2) continue;
            int best = Integer.MAX_VALUE, winners = 0;
            for (String table : entry.getValue()) {
                int position = rank.get(table).intValue();
                if (position < best) { best = position; winners = 1; }
                else if (position == best) winners++;
            }
            assertEquals("Contested tile " + entry.getKey() + " has no single winner under the"
                    + " documented order " + entry.getValue(), 1, winners);
        }
    }

    /**
     * The cap regression. This assertion fails at {@code bf168e8}, where
     * {@code MAX_AUTHORED_NPCS} was 2,048 and the whole authored corpus is 5,177 placeable rows.
     */
    @Test public void theAuthoredCeilingHoldsTheWholeCorpus() throws Exception {
        Set<String> tiles = new HashSet<String>();
        int rows = 0, placeable = 0;
        for (Map.Entry<String, List<Row>> table : corpus().entrySet())
            for (Row row : table.getValue()) { rows++; if (tiles.add(row.tile())) placeable++; }
        // Merge round 2: re-measured after r2/npcwiki merged its countryside blocks into the
        // bulk loader. 5,192/5,177 was the eleven tables before those blocks existed.
        // NPCSPAWNS seers-catherby: +11 wiki rows (6 Seers bankers, Merlin, 4 Keep Le Faye renegade knights; the
        // courthouse guard is re-id'd in place).
        // NPCSPAWNS merge: re-measured after all ten city branches (29 Sep).
        // NPCSPAWNS2 nardah-shantay: +1 (Irena 835 at Shantay Pass, world-6-6).
        // NPCSPAWNS2 merge: re-measured after all ten round-2 branches (29 Sep; Keldagrim takeover +141, Oo'glog +37, etc.).
        // NPCSPAWNS3 morytania: +114 wiki rows (Mort'ton Loar shadows, Burgh de Rott citizens, pointed Blamish snails,
        // Darkmeyer juvinates/prisoners etc. in world-6-6/world-7-6), -1 (Veliaf Hurtz off the Canifis table).
        // NPCSPAWNS3 merge: re-measured after the ten follow-up branches (29 Sep).
        // 3 Oct: Duke Horacio (741, 3212,3220,1) adds one unique Lumbridge row and region/id pair.
        assertEquals("The overlay corpus changed size", 13670, rows);
        assertEquals("The placeable corpus changed size", 13656, placeable); // Brimhaven Dungeon: the 7 blocked rows replaced by 43 legacy positions (+36)

        assertTrue("MAX_AUTHORED_NPCS " + Native950World.MAX_AUTHORED_NPCS
                + " cannot hold the " + placeable + " placeable authored rows",
                Native950World.MAX_AUTHORED_NPCS >= placeable);
        // It must stay a ceiling, not become the EntityList's problem.
        assertTrue("MAX_AUTHORED_NPCS has stopped being a ceiling against the EntityList capacity",
                // Merge round 2: the bound moved from a quarter of the EntityList to a half.
                // The authored channel is now the larger of the two, and half the roster still
                // leaves the legacy spawns.json channel its own half.
                Native950World.MAX_AUTHORED_NPCS <= com.rs.Settings.SV_NPCS_LIMIT / 2);
        // Real headroom for the per-player authored content a populated world adds on top.
        assertTrue("No headroom left above the authored corpus",
                Native950World.MAX_AUTHORED_NPCS - placeable >= 1024);
    }

    /** Two different rows must never collide on one dedupe key, or one of them silently vanishes. */
    @Test public void theDedupeKeyIsInjectiveOverTheWholeCorpus() throws Exception {
        Map<Long, String> byKey = new TreeMap<Long, String>();
        for (Map.Entry<String, List<Row>> table : corpus().entrySet())
            for (Row row : table.getValue()) {
                String previous = byKey.put(Long.valueOf(row.key()), row.tile());
                assertTrue("Dedupe key collision between " + previous + " and " + row.tile(),
                        previous == null || previous.equals(row.tile()));
            }
        assertEquals("Distinct tiles must produce distinct keys", distinctTiles(), byKey.size());
    }

    private int distinctTiles() throws Exception {
        Set<String> tiles = new HashSet<String>();
        for (Map.Entry<String, List<Row>> table : corpus().entrySet())
            for (Row row : table.getValue()) tiles.add(row.tile());
        return tiles.size();
    }

    /**
     * With every overlay flag off - which is how every other acceptance, smoke and JUnit test in
     * the tree runs - the dedupe names no rows at all, so {@code addAuthoredNpc} behaves exactly
     * as it did before this pass and no existing expectation moves.
     */
    @Test public void theDedupeIsInertWhileTheOverlaysAreOff() {
        for (String property : new String[] {
                Native950Cities.OVERLAY_PROPERTY, Native950Lumbridge.OVERLAY_PROPERTY,
                Native950Ardougne.OVERLAY_PROPERTY, Native950Falador.OVERLAY_PROPERTY,
                Native950Varrock.OVERLAY_PROPERTY, Native950Havenhythe.OVERLAY_PROPERTY,
                Native950Rellekka.OVERLAY_PROPERTY, Native950Yanille.OVERLAY_PROPERTY,
                Native950Taverley.OVERLAY_PROPERTY, Native950AlKharid.OVERLAY_PROPERTY,
                Native950Edgeville.OVERLAY_PROPERTY }) {
            assertFalse("Overlay property " + property + " must be off by default",
                    Boolean.getBoolean(property));
        }
        assertEquals("The dedupe must name no rows with every overlay off",
                0, Native950CityPopulations.namedRows());
        assertTrue("Nothing may be refused while the dedupe is inert",
                Native950CityPopulations.claimAuthoredRow(null));
        assertFalse("No region may be suppressed with every overlay off and no cache",
                Native950CityPopulations.covered(12850));
        assertFalse("No legacy row may be suppressed with every overlay off and no cache",
                Native950CityPopulations.suppresses(12850, 278));
        // The hybrid takeover rule is part of the same inert surface.
        assertFalse("The whole-region takeover must be off by default",
                Native950CityPopulations.strictTakeover());
        assertFalse("No identity may be re-placed with every overlay off",
                Native950CityPopulations.replaces(12850, 1));
        assertEquals("No identity may be re-placed with every overlay off",
                0, Native950CityPopulations.replacedIdentityCount());
        assertEquals("No overlay row may be named with every overlay off",
                0, Native950CityPopulations.overlayRowCount());
    }

    /**
     * The hybrid takeover's input, straight from the tables: which identities each region's
     * overlay re-places. A legacy {@code spawns.json} row is refused only when its id is in its
     * region's set here, so if the corpus changes shape this is the number that has to move with
     * it. Region ids are derived the same way {@code Spawn.regionId()} does.
     *
     * <p>The eleven tables cover <b>197</b> regions - the union {@code Native950CityPopulations
     * .covered(int)} builds - and re-place <b>2,223</b> distinct (region, identity) pairs across
     * them. The whole-region rule the tables document removed every legacy creature in all 197;
     * this set is the part of that which is genuinely a replacement.
     */
    @Test public void theHybridTakeoverReplacesOnlyTheIdentitiesTheTablesName() throws Exception {
        Map<Integer, Set<Integer>> byRegion = new TreeMap<Integer, Set<Integer>>();
        int pairs = 0;
        for (Map.Entry<String, List<Row>> table : corpus().entrySet()) {
            if ("modern-area".equals(table.getKey())) continue; // its own regions, its own wiring
            for (Row row : table.getValue()) {
                Integer region = Integer.valueOf(((row.x >> 6) << 8) + (row.y >> 6));
                Set<Integer> ids = byRegion.get(region);
                if (ids == null) byRegion.put(region, ids = new TreeSet<Integer>());
                if (ids.add(Integer.valueOf(row.npcId))) pairs++;
            }
        }
        // Merge round 2: re-measured with the countryside blocks in (was 197 regions, 2,223 pairs).
        // NPCSPAWNS merge: re-measured after all ten city branches (world-4-6 rows moved into the Prifddinas table, etc.).
        assertEquals("The eleven overlays' region cover changed", 682, byRegion.size());
        // NPCSPAWNS seers-catherby: +3 (494/495 bankers in Seers 10806, Merlin 249 in 11062; 9 -> 6183 is net 0).
        // NPCSPAWNS2 nardah-shantay: +1 (Irena 835 in Shantay Pass region 13104).
        // NPCSPAWNS3 morytania: +49 region/id pairs from the same rows (new ids in Mort'ton, Burgh, Mort Myre, Darkmeyer).
        assertEquals("The identities the eleven overlays re-place changed", 5391, pairs); // Brimhaven Dungeon region 10644: greater demon, fire giant, moss giant, wild dog. The four greater-demon variants left that region.

        // Safecracking guild: actual Chief Thief Robin, separate from the castle form.
        boolean guildRobin = false;
        for (Row row : corpus().get("cities"))
            if (row.npcId == 11280 && row.x == 4761 && row.y == 5776 && row.plane == 0) guildRobin = true;
        assertTrue("Guild Robin must be reachable at his authored underground guild position", guildRobin);
        assertTrue("Guild region must include actual Robin11280", byRegion.get(Integer.valueOf((4761 >> 6) * 256 + (5776 >> 6))).contains(Integer.valueOf(11280)));
        // Lumbridge's own region is the worked example in the report: the table re-places 25 of
        // the identities the 910 data puts there and leaves every other creature alone.
        Set<Integer> lumbridge = byRegion.get(Integer.valueOf(12850));
        assertNotNull("Region 12850 must be covered", lumbridge);
        assertTrue("The Lumbridge table must re-place the town's own residents",
                lumbridge.contains(Integer.valueOf(1)));      // Man
        assertFalse("The Lumbridge table must not name the Cook, whose 910 row is exempt",
                lumbridge.contains(Integer.valueOf(278)));
    }

    /** Each overlay owns its own distinct flag, so one area can be switched off on its own. */
    @Test public void everyOverlayHasItsOwnFlag() {
        Set<String> flags = new LinkedHashSet<String>();
        String[] properties = {
            Native950Cities.OVERLAY_PROPERTY, Native950Lumbridge.OVERLAY_PROPERTY,
            Native950Ardougne.OVERLAY_PROPERTY, Native950Falador.OVERLAY_PROPERTY,
            Native950Varrock.OVERLAY_PROPERTY, Native950Havenhythe.OVERLAY_PROPERTY,
            Native950Rellekka.OVERLAY_PROPERTY, Native950Yanille.OVERLAY_PROPERTY,
            Native950Taverley.OVERLAY_PROPERTY, Native950AlKharid.OVERLAY_PROPERTY,
            Native950Edgeville.OVERLAY_PROPERTY };
        for (String property : properties) {
            assertTrue("An overlay flag must be an valthyron952 property: " + property,
                    property.startsWith("valthyron952."));
            assertTrue("Duplicate overlay flag " + property, flags.add(property));
        }
        assertEquals(11, flags.size());
    }
}
