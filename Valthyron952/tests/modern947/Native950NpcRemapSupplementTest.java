package modern947;

import com.rs.game.player.client.Native950IdValidity;
import com.rs.game.player.client.Native950IdValidity.Kind;
import com.rs.game.player.client.Native950NpcRemap;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.TreeSet;
import java.util.Set;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * The round-3 remap supplement ({@code npc-remap-spawns3-950.tsv}), from the table's side and
 * cache free, held to exactly the invariants {@code Native950NpcRemapTest} holds the shipped table
 * to: seven columns, a target that is pinned with a SHA-256, no pin that names an id no row maps
 * to, no row for an id the validity gate already allows, and no legacy id the shipped table already
 * answers for. The acceptance re-reads each target out of the installed cache.
 */
public class Native950NpcRemapSupplementTest {

    private static final String SHIPPED = "/native950/npc-remap-950.tsv";
    private static final String TABLE = "/native950/npc-remap-spawns3-950.tsv";
    private static final String PINS = "/native950/npc-remap-spawns3-950.properties";

    private static List<String[]> rows(String resource) throws Exception {
        List<String[]> rows = new ArrayList<String[]>();
        InputStream in = Native950NpcRemapSupplementTest.class.getResourceAsStream(resource);
        assertNotNull("must be on the classpath: " + resource, in);
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = reader.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                rows.add(line.split("\t"));
            }
        } finally {
            in.close();
        }
        return rows;
    }

    @Test
    public void theSupplementIsWellFormedAndOnlyAnswersForRefusedIds() throws Exception {
        List<String[]> rows = rows(TABLE);
        assertEquals("the three Prifddinas Waterfall urchin spots", 3, rows.size());
        Set<Integer> legacy = new TreeSet<Integer>();
        for (String[] cell : rows) {
            assertEquals("seven columns: " + cell[0], 7, cell.length);
            int legacyId = Integer.parseInt(cell[0]), targetId = Integer.parseInt(cell[1]);
            assertTrue("inside the wire range", legacyId >= 0 && legacyId <= 65534 && targetId >= 0 && targetId <= 65534);
            assertTrue("no duplicate legacy id", legacy.add(Integer.valueOf(legacyId)));
            // The whole point of the supplement: an identity row, so nothing is substituted.
            assertEquals("an identity row: same creature, same id", legacyId, targetId);
            assertEquals("Fishing spot", cell[2]);
            assertEquals("Fishing spot", cell[3]);
            assertEquals("Fishing spot (Prifddinas Waterfall)", cell[4]);
            assertTrue("the evidence must name the wiki infobox id, never a map pin",
                    cell[6].contains("wiki infobox npcid") && !cell[6].contains("map pin"));
            assertFalse("the remap may only answer for an id the gate refuses",
                    Native950IdValidity.get().verdict(Kind.NPC, legacyId).isSafe());
        }
        assertEquals(new TreeSet<Integer>(java.util.Arrays.asList(
                Integer.valueOf(21778), Integer.valueOf(21779), Integer.valueOf(21780))), legacy);
    }

    @Test
    public void everyTargetIsPinnedAndNoPinIsStale() throws Exception {
        Properties pins = new Properties();
        InputStream in = Native950NpcRemapSupplementTest.class.getResourceAsStream(PINS);
        assertNotNull("the supplement pin file must be on the classpath: " + PINS, in);
        try { pins.load(in); } finally { in.close(); }
        assertEquals("950", pins.getProperty("revision"));
        Set<Integer> targets = new TreeSet<Integer>();
        for (String[] cell : rows(TABLE)) targets.add(Integer.valueOf(Integer.parseInt(cell[1])));
        for (Integer target : targets) {
            String hash = pins.getProperty("npc." + target);
            assertNotNull("unpinned target " + target, hash);
            assertTrue("not a sha256: " + hash, hash.matches("[0-9a-f]{64}"));
        }
        for (String key : pins.stringPropertyNames()) {
            if ("revision".equals(key)) continue;
            assertTrue("unexpected key " + key, key.startsWith("npc."));
            assertTrue("stale pin " + key, targets.contains(Integer.valueOf(Integer.parseInt(key.substring(4)))));
        }
    }

    @Test
    public void theSupplementNeverRepeatsALegacyIdTheShippedTableAlreadyAnswersFor() throws Exception {
        Set<Integer> shipped = new TreeSet<Integer>();
        for (String[] cell : rows(SHIPPED)) shipped.add(Integer.valueOf(Integer.parseInt(cell[0])));
        for (String[] cell : rows(TABLE))
            assertFalse("the shipped table already maps " + cell[0], shipped.contains(Integer.valueOf(Integer.parseInt(cell[0]))));
        assertEquals(TABLE, Native950NpcRemap.SUPPLEMENT_TABLE);
        assertEquals(PINS, Native950NpcRemap.SUPPLEMENT_PINS);
    }
}
