package modern947;

import com.rs.game.player.client.Native950Cities;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * The row validator for the round-2 countryside NPC tables, applied to the shipped files.
 *
 * <p>Cache free on purpose. {@link Native950Cities} refuses to read anything at all without the
 * paired read-only cache, so the loader's own checks only run inside an acceptance; this test
 * applies the <b>same rules</b> to the checked-in bytes, which is what a reviewer or a merge can
 * run in seconds. Anything that needs the cache - the decoded definition's name, the SHA-256 of
 * its raw bytes, whether the tile's map square exists - is the acceptance's job
 * ({@code Native950WorldNpcTablesAcceptance}).</p>
 *
 * <p>The rules, one per failure this pass actually hit while building the tables:</p>
 * <ul>
 *   <li>seven tab-separated columns, every numeric column numeric;</li>
 *   <li>plane 0-3 and the tile inside the 14-bit wire range, because the NPC_INFO coordinate
 *       fields cannot carry anything else;</li>
 *   <li>wander 0-8, the bound {@code Native950World.addAuthoredNpc} enforces;</li>
 *   <li>the area column equals the file's own area, so a row cannot be attributed to a block it
 *       does not stand in, and the tile really is inside that block's 512x512 square;</li>
 *   <li>no duplicate (npcId, x, y, plane) anywhere across every shipped table;</li>
 *   <li>no countryside row on a tile a city or dungeon table already owns;</li>
 *   <li>the .properties file pins exactly the ids the .tsv places, and each pin is a SHA-256.</li>
 * </ul>
 */
public class Native950WorldNpcTableTest {

    /** The shipped city and dungeon tables, whose tiles the countryside tables may not reuse. */
    private static final String[] TAKEOVER_AREAS = {
        "alkharid", "ardougne", "edgeville", "falador", "havenhythe", "lumbridge", "rellekka",
        "taverley", "varrock", "yanille",
        "draynor", "portsarim", "catherby", "seers", "camelot", "burthorpe", "canifis",
        "brimhaven", "musapoint", "shilo", "nardah", "pollnivneach", "barbarian", "rimmington",
        "witchaven", "lletya", "mosleharmless", "taibwowannai", "etceteria", "neitiznot",
        "jatizso", "lunarisle", "apeatoll", "gutanoth", "prifddinas",
        // NPCSPAWNS menaphos-sophanem: Sophanem surface (was doubled: world-6-5 pins + 910 rows).
        "sophanem",
        // NPCSPAWNS2 keldagrim-barbarian: Keldagrim (had no owner: 12 stacked Traders + 1 world-5-19 pin).
        "keldagrim",
        "taverleydungeon", "gwd1", "gwd2", "edgevilledungeon", "lumbridgeswampcaves",
        "mosleharmlesscaves", "kalphitehive", "senntisten", "brimhavendungeon",
    };

    static final class Row {
        int npcId, x, y, plane, wander;
        String name, area;
        String tile() { return x + ":" + y + ":" + plane; }
        String identity() { return npcId + ":" + x + ":" + y + ":" + plane; }
    }

    private static List<Row> read(String area) throws Exception {
        List<Row> rows = new ArrayList<Row>();
        InputStream in = Native950WorldNpcTableTest.class.getResourceAsStream(
                "/native950/" + area + "-npcs-950.tsv");
        assertNotNull("Missing table for area " + area, in);
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = reader.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] cell = line.split("\t");
                assertEquals("Seven columns in " + area + ": " + line, 7, cell.length);
                Row row = new Row();
                row.npcId = Integer.parseInt(cell[0]);
                row.x = Integer.parseInt(cell[1]);
                row.y = Integer.parseInt(cell[2]);
                row.plane = Integer.parseInt(cell[3]);
                row.wander = Integer.parseInt(cell[4]);
                row.name = cell[5];
                row.area = cell[6];
                rows.add(row);
            }
        } finally {
            in.close();
        }
        return rows;
    }

    private static Properties pins(String area) throws Exception {
        Properties pins = new Properties();
        InputStream in = Native950WorldNpcTableTest.class.getResourceAsStream(
                "/native950/" + area + "-npcs-950.properties");
        assertNotNull("Missing pin file for area " + area, in);
        try {
            pins.load(in);
        } finally {
            in.close();
        }
        return pins;
    }

    @Test
    public void everyCountrysideRowIsValid() throws Exception {
        String[] areas = Native950Cities.supplementAreas();
        assertTrue("The countryside blocks must exist", areas.length > 0);
        int total = 0;
        for (String area : areas) {
            String[] part = area.split("-");
            assertTrue("A countryside area is world-<blockX>-<blockY> or world-scattered: " + area,
                    part.length == 3 || (part.length == 2 && "scattered".equals(part[1])));
            assertEquals("world", part[0]);
            // "world-scattered" is the one file that is not a block: it collects every block
            // that held fewer than twenty rows, so its rows come from all over the map.
            boolean block = !"scattered".equals(part[1]);
            int blockX = block ? Integer.parseInt(part[1]) : -1;
            int blockY = block ? Integer.parseInt(part[2]) : -1;
            List<Row> rows = read(area);
            assertTrue("A shipped table must place at least one row: " + area, rows.size() > 0);
            for (Row row : rows) {
                total++;
                assertTrue("npc id inside the wire range in " + area + ": " + row.npcId,
                        row.npcId >= 0 && row.npcId <= 65534);
                assertTrue("plane 0-3 in " + area + ": " + row.plane, row.plane >= 0 && row.plane <= 3);
                assertTrue("tile inside the 14-bit wire range in " + area + ": " + row.tile(),
                        row.x >= 1 && row.y >= 1 && row.x <= 16383 && row.y <= 16383);
                assertTrue("wander 0-8 in " + area + ": " + row.wander,
                        row.wander >= 0 && row.wander <= 8);
                assertEquals("The area column must be the file's own area", area, row.area);
                if (block) {
                    assertEquals("The row must stand inside its own block, x: " + row.tile(),
                            blockX, row.x >> 9);
                    assertEquals("The row must stand inside its own block, y: " + row.tile(),
                            blockY, row.y >> 9);
                }
                assertFalse("A cache name may not be empty in " + area, row.name.isEmpty());
            }
        }
        assertTrue("The countryside tables must place a meaningful population, not a token one",
                total >= 1000);
    }

    /** The wander radius is derived, not authored: 0 or the data-driven 5, never anything else. */
    @Test
    public void wanderIsTheDataDrivenRule() throws Exception {
        for (String area : Native950Cities.supplementAreas())
            for (Row row : read(area))
                assertTrue("wander is 0 or 5 (Attack option) in " + area + ": " + row.wander,
                        row.wander == 0 || row.wander == 5);
    }

    @Test
    public void noRowIsPlacedTwiceAnywhere() throws Exception {
        Set<String> identities = new TreeSet<String>();
        for (String area : Native950Cities.supplementAreas())
            for (Row row : read(area))
                assertTrue("Duplicate (npcId,x,y,plane) across the countryside tables: " + row.identity(),
                        identities.add(row.identity()));
        assertTrue(identities.size() > 0);
    }

    /**
     * The wiki draws Anachronia and the Herblore Habitat in a frame offset from this cache's by
     * (+1536,-1920) - {@code tools/npcplace/ModernAreaTableGenerator.java} recorded the offset and
     * {@code Native950ModernAreas} ships those NPCs in the real frame. The pins declare the
     * ordinary surface map id, so no per-map-id test can see it, and a tile in the wrong frame is
     * dangerous precisely because it is still a legal, walkable tile somewhere else. Three whole
     * blocks were removed in verification for standing here; nothing may come back.
     */
    @Test
    public void noRowStandsInTheWikiAnachroniaFrame() throws Exception {
        for (String area : Native950Cities.supplementAreas())
            for (Row row : read(area))
                assertFalse("Row " + row.identity() + " in " + area + " stands in the wiki's"
                                + " Anachronia frame, not this cache's",
                        row.x >= 3648 && row.x <= 4223 && row.y >= 3968 && row.y <= 4543);
    }

    /** A countryside table adds to the world; it never stands a creature where a city table does. */
    @Test
    public void noCountrysideRowTakesACityTile() throws Exception {
        Map<String, String> claimed = new TreeMap<String, String>();
        for (String area : TAKEOVER_AREAS)
            for (Row row : read(area)) claimed.put(row.tile(), area);
        for (String area : Native950Cities.supplementAreas())
            for (Row row : read(area))
                assertFalse("Countryside row " + row.identity() + " stands on a tile "
                                + claimed.get(row.tile()) + " already owns",
                        claimed.containsKey(row.tile()));
    }

    @Test
    public void pinsAndRowsCoverExactlyTheSameIds() throws Exception {
        for (String area : Native950Cities.supplementAreas()) {
            Properties pins = pins(area);
            assertEquals("Pin file must declare revision 950 for " + area,
                    "950", pins.getProperty("revision"));
            Set<Integer> ids = new TreeSet<Integer>();
            for (Row row : read(area)) ids.add(Integer.valueOf(row.npcId));
            for (Integer id : ids)
                assertNotNull(area + " places unpinned id " + id, pins.getProperty("npc." + id));
            int pinned = 0;
            for (String key : pins.stringPropertyNames()) {
                if ("revision".equals(key)) continue;
                assertTrue("Unexpected key in " + area + " pins: " + key, key.startsWith("npc."));
                assertTrue(area + " pins an id no row places: " + key,
                        ids.contains(Integer.valueOf(key.substring(4))));
                assertEquals("A SHA-256 pin is 64 hex characters: " + area + " " + key,
                        64, pins.getProperty(key).trim().length());
                assertTrue("A pin must be hexadecimal: " + area + " " + key,
                        pins.getProperty(key).trim().matches("[0-9a-fA-F]{64}"));
                pinned++;
            }
            assertEquals("Pins and placed ids must be the same set in " + area, ids.size(), pinned);
        }
    }

    /**
     * One identity may be pinned by two blocks - a creature stands in more than one place - but
     * the two blocks must agree about its bytes, or the loader's answer would depend on which
     * file it read last.
     */
    @Test
    public void blocksAgreeAboutEveryIdentityTheyShare() throws Exception {
        Map<String, String> merged = new TreeMap<String, String>();
        Map<String, String> owner = new TreeMap<String, String>();
        for (String area : Native950Cities.supplementAreas()) {
            Properties pins = pins(area);
            for (String key : pins.stringPropertyNames()) {
                if ("revision".equals(key)) continue;
                String previous = merged.put(key, pins.getProperty(key));
                if (previous != null)
                    assertEquals("Blocks " + owner.get(key) + " and " + area + " disagree about " + key,
                            previous, pins.getProperty(key));
                owner.put(key, area);
            }
        }
        assertTrue(merged.size() > 0);
    }

    // ------------------------------------------------------------------ the authored ceiling

    /**
     * Nothing frees an authored NPC, so {@code MAX_AUTHORED_NPCS} bounds the whole authored corpus
     * rather than one region: a world tour eventually asks for every shipped overlay row at once.
     * Counting the checked-in rows here means the next stream to add a few thousand of them cannot
     * quietly push the corpus past the ceiling and truncate the world - this fails first, with no
     * cache and in a second.
     */
    @Test
    public void theAuthoredCeilingClearsEveryShippedOverlayRow() throws Exception {
        java.net.URL directory = Native950WorldNpcTableTest.class.getResource("/native950/");
        assertNotNull("resources/native950 is not on the test classpath", directory);
        java.io.File[] files = new java.io.File(directory.toURI()).listFiles();
        assertNotNull(files);
        int rows = 0, tables = 0;
        for (java.io.File file : files) {
            String name = file.getName();
            if (!name.endsWith("-npcs-950.tsv") && !name.equals("necromancy-spawns-950.tsv")) continue;
            tables++;
            BufferedReader reader = new BufferedReader(new InputStreamReader(
                    new java.io.FileInputStream(file), StandardCharsets.ISO_8859_1));
            try {
                for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                    line = line.trim();
                    if (line.isEmpty() || line.charAt(0) == '#') continue;
                    rows++;
                }
            } finally { reader.close(); }
        }
        assertTrue("no overlay table was read at all", tables >= 44);
        assertTrue("the shipped overlay corpus shrank unexpectedly: " + rows, rows > 13000);
        // 39 more come from the single-NPC authored owners (piers, canoe and charter crews, the
        // miller, the tutorial guide, the clue targets, Fred, Hetty, Harlow, the guild staff, the
        // Hefin light creature, Aereck and Urhney), counted in Native950WorldNpcTablesAcceptance.
        int corpus = rows + 39;
        assertTrue("MAX_AUTHORED_NPCS " + com.rs.game.player.client.Native950World.MAX_AUTHORED_NPCS
                        + " is below the shipped authored corpus " + corpus,
                com.rs.game.player.client.Native950World.MAX_AUTHORED_NPCS >= corpus);
        assertTrue("the ceiling has stopped leaving the legacy channel half the EntityList",
                com.rs.game.player.client.Native950World.MAX_AUTHORED_NPCS <= com.rs.Settings.SV_NPCS_LIMIT / 2);
    }

    /**
     * The one refusal {@code Native950AuthoredSources.placeAuthored} absorbs has to be the one
     * {@code Native950World.addAuthoredNpc} actually raises, and nothing else: the channel throws
     * {@code IllegalStateException} for the wrong thread too, and swallowing that would hide a
     * real programming error behind a missing NPC.
     */
    @Test
    public void theRosterFullRefusalIsTheOneTheChannelRaises() {
        String raised = "The world already holds "
                + com.rs.game.player.client.Native950World.MAX_AUTHORED_NPCS
                + " authored population NPCs.";
        assertTrue(com.rs.game.player.client.Native950AuthoredSources.isRosterFull(
                new IllegalStateException(raised)));
        assertFalse(com.rs.game.player.client.Native950AuthoredSources.isRosterFull(
                new IllegalStateException("Authored populations belong to the native world thread.")));
        assertFalse(com.rs.game.player.client.Native950AuthoredSources.isRosterFull(
                new IllegalStateException("Transport pier changed: Taverley")));
        assertFalse(com.rs.game.player.client.Native950AuthoredSources.isRosterFull(
                new IllegalStateException()));
        assertFalse(com.rs.game.player.client.Native950AuthoredSources.isRosterFull(null));
    }
}
