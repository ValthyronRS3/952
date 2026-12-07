package com.rs.game.player.client;

import org.junit.Test;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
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
 * The shipped modern-area placement table and its pin file, checked without a cache.
 *
 * <p>These are the invariants a regenerated table must not break: the schema, the dedupe this
 * pass exists to perform, the bounds {@code addAuthoredNpc} enforces, one-to-one pin coverage, the
 * twenty varbit shells staying out, and no collision with the City of Um rows Necromancy owns on
 * the same channel. Everything that needs the 950 cache - identity hashes, names, collision,
 * combat resolution and the live spawn - is asserted by
 * {@link Native950ModernAreaAcceptance} instead.</p>
 */
public class Native950ModernAreasTest {

    private static final String TABLE = "/native950/modern-area-npcs-950.tsv";
    private static final String PINS = "/native950/modern-area-npcs-950.properties";
    private static final String NECROMANCY = "/native950/necromancy-spawns-950.tsv";

    /** The twenty Anachronia varbit transform bases; none may appear in the table. */
    private static final int[] SHELLS = {26426, 26428, 26398, 26400, 26418, 26420, 26422, 26424,
            26407, 26411, 26413, 26416, 26728, 13109, 13121, 13122, 13133, 13134, 13145, 13146};
    /** The transform children placed instead; every one must appear. */
    private static final int[] CHILDREN = {26427, 26429, 26399, 26402, 26419, 26421, 26423, 26425,
            26408, 26412, 26414, 26417, /* NPCSPAWNS3 anachronia: 26743 Steven dropped - the buyer shell 26728 is Native950Pof's */ 13119, 13130, 13131, 13142, 13143, 13154, 13155};

    private static final class Row {
        int npcId, x, y, plane, wander;
        String name, area;
    }

    private static List<String[]> read(String resource, int columns) throws Exception {
        List<String[]> rows = new ArrayList<String[]>();
        InputStream in = Native950ModernAreasTest.class.getResourceAsStream(resource);
        assertNotNull("Missing resource " + resource, in);
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            for (String line; (line = reader.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] cell = line.split("\t");
                assertEquals("Wrong column count in " + resource + ": " + line, columns, cell.length);
                rows.add(cell);
            }
        } finally { in.close(); }
        return rows;
    }

    private static List<Row> table() throws Exception {
        List<Row> rows = new ArrayList<Row>();
        for (String[] cell : read(TABLE, 7)) {
            Row row = new Row();
            row.npcId = Integer.parseInt(cell[0]); row.x = Integer.parseInt(cell[1]);
            row.y = Integer.parseInt(cell[2]); row.plane = Integer.parseInt(cell[3]);
            row.wander = Integer.parseInt(cell[4]); row.name = cell[5]; row.area = cell[6];
            rows.add(row);
        }
        return rows;
    }

    @Test public void tableHasTheShippedShape() throws Exception {
        List<Row> rows = table();
        assertEquals("row count", 685, rows.size()); // NPCSPAWNS3 anachronia: 669 -1 Steven +1 Laniakea (Swamp Fortress) +13 Ruby harvest +Goob +Tool leprechaun +Liara
        Map<String, Integer> perArea = new TreeMap<String, Integer>();
        for (Row row : rows) {
            Integer count = perArea.get(row.area);
            perArea.put(row.area, Integer.valueOf(count == null ? 1 : count.intValue() + 1));
        }
        Map<String, Integer> expected = new TreeMap<String, Integer>();
        expected.put("um", Integer.valueOf(57));
        expected.put("anachronia", Integer.valueOf(301)); // NPCSPAWNS3 anachronia: was 285 (+16, see generator ADDED/SUPERSEDED)
        expected.put("menaphos", Integer.valueOf(247));
        expected.put("digsites", Integer.valueOf(80));
        assertEquals("rows per area", expected, perArea);
    }

    /** The dedupe: no (npcId, x, y, plane) may repeat, across areas or within one. */
    @Test public void noRowIsPlacedTwice() throws Exception {
        Set<String> seen = new HashSet<String>();
        for (Row row : table())
            assertTrue("Duplicate " + row.npcId + " at " + row.x + "," + row.y + "," + row.plane,
                    seen.add(row.npcId + ":" + row.x + ":" + row.y + ":" + row.plane));
        assertEquals(685, seen.size()); // NPCSPAWNS3 anachronia: was 669
    }

    /**
     * Giles 26406 and Sharrigan 27287 are byte-identical in the anachronia and digsites harvest
     * files; each must survive exactly once, at the Anachronia base camp.
     */
    @Test public void theTwoKnownCrossAreaDuplicatesAreGone() throws Exception {
        int giles = 0, sharrigan = 0;
        for (Row row : table()) {
            if (row.npcId == 26406) { giles++; assertEquals("anachronia", row.area); }
            if (row.npcId == 27287) { sharrigan++; assertEquals("anachronia", row.area); }
        }
        assertEquals("Giles 26406", 1, giles);
        assertEquals("Sharrigan 27287", 1, sharrigan);
    }

    /** Cyrisus, Duradel, Ghommal, Sloane and Turael share one tile; retail shows one per world. */
    @Test public void oneFallenHeroHoldsTheSharedTile() throws Exception {
        Set<Integer> heroes = new TreeSet<Integer>();
        for (Row row : table())
            if (row.npcId >= 30318 && row.npcId <= 30322) {
                heroes.add(Integer.valueOf(row.npcId));
                assertEquals("the surviving hero must keep the published tile", 1161, row.x);
                assertEquals(1845, row.y);
                assertEquals(1, row.plane);
            }
        assertEquals("exactly one fallen hero", 1, heroes.size());
        assertTrue("the choice is the lowest cache id", heroes.contains(Integer.valueOf(30318)));
    }

    /** Every value the loader and {@code addAuthoredNpc} bound must already be inside its bound. */
    @Test public void everyRowIsInsideTheEngineBounds() throws Exception {
        Set<String> areas = new HashSet<String>();
        areas.add("um"); areas.add("anachronia"); areas.add("menaphos"); areas.add("digsites");
        for (Row row : table()) {
            assertTrue("npcId " + row.npcId, row.npcId >= 0 && row.npcId <= 65534);
            assertTrue("plane " + row.plane, row.plane >= 0 && row.plane <= 3);
            assertTrue("wander " + row.wander, row.wander >= 0 && row.wander <= 8);
            assertTrue("x " + row.x, row.x > 0 && row.x < 16384);
            assertTrue("y " + row.y, row.y > 0 && row.y < 16384);
            assertTrue("area " + row.area, areas.contains(row.area));
            assertFalse("empty name on " + row.npcId, row.name.trim().isEmpty());
        }
    }

    /**
     * The whole authored population - this table, Necromancy's City of Um rows and Agility's Hefin
     * light creature - must fit inside the raised ceiling, and the ceiling must stay well under the
     * {@code EntityList} capacity that is the real structural limit.
     */
    @Test public void theRaisedCeilingHoldsTheWholeAuthoredPopulation() throws Exception {
        int shipped = table().size() + read(NECROMANCY, 6).size() + 1;
        assertEquals(705, shipped); // NPCSPAWNS3 anachronia: was 689 (+16 Anachronia rows)
        // r2/npcwiki raised the ceiling from 2,048 to 16,383. Nothing frees an authored NPC, so a
        // world tour reaches the whole authored corpus at once, and AuthoredCeilingProbe measures
        // that corpus at 13,569 table rows plus 39 single-NPC owners. The bound below moved from a
        // quarter of the EntityList to a half for the same reason: the authored channel is now the
        // larger of the two, and half the roster still leaves the legacy spawns.json channel
        // (7,796 spawnable rows world-wide) its own half.
        assertEquals(16383, Native950World.MAX_AUTHORED_NPCS);
        assertTrue("ceiling must hold the shipped population",
                Native950World.MAX_AUTHORED_NPCS >= shipped);
        assertTrue("ceiling must stay a ceiling against the EntityList capacity",
                Native950World.MAX_AUTHORED_NPCS <= com.rs.Settings.SV_NPCS_LIMIT / 2);
        assertTrue("ceiling must leave room for another area",
                Native950World.MAX_AUTHORED_NPCS >= shipped * 2);
    }

    /** One pin per placed identity, no more and no fewer, all revision 950 and all SHA-256. */
    @Test public void pinFileCoversExactlyThePlacedIdentities() throws Exception {
        Properties pins = new Properties();
        InputStream in = Native950ModernAreasTest.class.getResourceAsStream(PINS);
        assertNotNull(PINS, in);
        try { pins.load(in); } finally { in.close(); }
        assertEquals("950", pins.getProperty("revision"));
        Set<Integer> placed = new TreeSet<Integer>();
        for (Row row : table()) placed.add(Integer.valueOf(row.npcId));
        assertEquals("distinct identities", 365, placed.size()); // NPCSPAWNS3 anachronia: was 362: -26743 +5085 +5156 +7564 +17489
        Set<Integer> pinned = new TreeSet<Integer>();
        for (String key : pins.stringPropertyNames()) {
            if ("revision".equals(key)) continue;
            assertTrue("unexpected key " + key, key.startsWith("npc."));
            pinned.add(Integer.valueOf(key.substring(4)));
            assertTrue("not a sha256: " + key, pins.getProperty(key).matches("[0-9a-f]{64}"));
        }
        assertEquals("the pin file must name exactly the placed identities", placed, pinned);
    }

    /** One id must never carry two different names in the table. */
    @Test public void everyIdentityHasOneName() throws Exception {
        Map<Integer, String> names = new HashMap<Integer, String>();
        for (Row row : table()) {
            String previous = names.put(Integer.valueOf(row.npcId), row.name);
            assertTrue("id " + row.npcId + " is named both " + previous + " and " + row.name,
                    previous == null || previous.equals(row.name));
        }
    }

    /**
     * A varbit transform base cannot be created by the authored channel at all, so the table names
     * the child instead. If a regenerated table ever puts a shell back, the rows would be silently
     * refused at spawn time and the city would be missing its staff.
     */
    @Test public void varbitShellsAreReplacedByTheirTransformChildren() throws Exception {
        Set<Integer> placed = new TreeSet<Integer>();
        for (Row row : table()) placed.add(Integer.valueOf(row.npcId));
        for (int shell : SHELLS)
            assertFalse("the table still names varbit shell " + shell, placed.contains(Integer.valueOf(shell)));
        for (int child : CHILDREN)
            assertTrue("the table does not name transform child " + child, placed.contains(Integer.valueOf(child)));
    }

    /**
     * Necromancy's City of Um rows sit on the same authored channel, so a row that repeated one of
     * them would put two identical NPCs on one tile. Also pins the three rows this pass reconciled
     * onto the wiki's own tiles.
     */
    @Test public void nothingCollidesWithTheNecromancyCityOfUmRows() throws Exception {
        List<String[]> necromancy = read(NECROMANCY, 6);
        assertEquals("Necromancy row count", 19, necromancy.size());
        Set<String> theirs = new HashSet<String>();
        Map<String, String> tileOf = new HashMap<String, String>();
        for (String[] row : necromancy) {
            theirs.add(row[0] + ":" + row[1] + ":" + row[2] + ":" + row[3]);
            tileOf.put(row[0] + "/" + row[5], row[1] + "," + row[2] + "," + row[3]);
        }
        for (Row row : table())
            assertFalse("row duplicates a Necromancy authored row: " + row.npcId,
                    theirs.contains(row.npcId + ":" + row.x + ":" + row.y + ":" + row.plane));
        // The reconciliation: both zombie bankers in the Zom-Bank, Sostratus at Buried Bargains.
        assertEquals("1105,1737,1", tileOf.get("30303/Zombie banker"));
        assertEquals("1108,1737,1", tileOf.get("30304/Zombie banker"));
        assertEquals("1065,1726,1", tileOf.get("30314/Sostratus"));
        // ... with Zanker, who this table places, standing between the two bankers.
        boolean zanker = false;
        for (Row row : table())
            if (row.npcId == 30299 && row.x == 1107 && row.y == 1737 && row.plane == 1) zanker = true;
        assertTrue("Zanker must stand between the two zombie bankers", zanker);
    }

    /**
     * Wander is an authoring choice, not wiki data. Only the two groups the harvest argued for
     * carry one: creature spawn points (2) and the Big Game Hunter arena centres (8, the engine's
     * maximum). Everything with a dialogue, shop or trade option stays put.
     */
    @Test public void wanderRadiiAreOnlyTheTwoArguedGroups() throws Exception {
        Map<Integer, Integer> counts = new TreeMap<Integer, Integer>();
        for (Row row : table()) {
            Integer key = Integer.valueOf(row.wander);
            Integer count = counts.get(key);
            counts.put(key, Integer.valueOf(count == null ? 1 : count.intValue() + 1));
        }
        Map<Integer, Integer> expected = new TreeMap<Integer, Integer>();
        // NPCSPAWNS menaphos-sophanem: +42 Menaphos crowd rows (38 Menaphite citizen, 4 Menaphite
        // worker) moved 0 -> 2; was 525 / 135.
        // NPCSPAWNS3 anachronia: 0: +Goob +Tool leprechaun +Liara +Laniakea (Swamp Fortress) -Steven; 2: +13 Ruby harvest. Was 483 / 177.
        expected.put(Integer.valueOf(0), Integer.valueOf(486));
        expected.put(Integer.valueOf(2), Integer.valueOf(190));
        expected.put(Integer.valueOf(8), Integer.valueOf(9));
        assertEquals(expected, counts);
    }

    /**
     * Anachronia's rows must already carry the frame transform {@code real = wiki + (1536,-1920)}.
     * Applying it twice - the single most likely mistake when this table is regenerated - lands
     * them at x 6700-7300, and not applying it at all leaves them in the wiki's 3600-4300 display
     * box, which holds real terrain belonging to something else entirely.
     */
    @Test public void anachroniaRowsAreInTheIslandsRealCoordinateBox() throws Exception {
        int rows = 0;
        for (Row row : table()) {
            if (!"anachronia".equals(row.area)) continue;
            rows++;
            assertTrue("Anachronia row outside the island box: " + row.npcId + " at " + row.x + "," + row.y,
                    row.x >= 5150 && row.x <= 5780 && row.y >= 2050 && row.y <= 2620);
        }
        assertEquals(301, rows); // NPCSPAWNS3 anachronia: was 285
    }
}
