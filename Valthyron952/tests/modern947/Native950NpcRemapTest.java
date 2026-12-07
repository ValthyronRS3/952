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
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.Map;
import java.util.Set;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * The 910 -&gt; 950 NPC identity remap, from the table's side. Cache free: every case here reads
 * the two shipped resources and the shipped validity table, which are all plain files, so the
 * test says what the checked-in data claims rather than what a cache happens to hold. The
 * acceptance ({@code Native950WorldNpcTablesAcceptance}) is what re-reads every target out of the
 * installed cache and re-checks its SHA-256.
 *
 * <p>The invariant this file exists to hold is the narrow one: the remap may only ever answer for
 * an id {@link Native950IdValidity} <b>refuses</b>. The moment a row appears for an id the gate
 * already allows, the remap has become a way to override the gate instead of a way to explain it.
 */
public class Native950NpcRemapTest {

    private static final String TABLE = "/native950/npc-remap-950.tsv";
    private static final String PINS = "/native950/npc-remap-950.properties";

    static final class Row {
        int legacyId, targetId;
        String legacyName, cacheName, page, verdictWas, evidence;
    }

    private static List<Row> rows() throws Exception {
        List<Row> rows = new ArrayList<Row>();
        InputStream in = Native950NpcRemapTest.class.getResourceAsStream(TABLE);
        assertNotNull("The remap table must be on the classpath: " + TABLE, in);
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = reader.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] cell = line.split("\t");
                assertEquals("Every remap row has seven columns: " + line, 7, cell.length);
                Row row = new Row();
                row.legacyId = Integer.parseInt(cell[0]);
                row.targetId = Integer.parseInt(cell[1]);
                row.legacyName = cell[2];
                row.cacheName = cell[3];
                row.page = cell[4];
                row.verdictWas = cell[5];
                row.evidence = cell[6];
                rows.add(row);
            }
        } finally {
            in.close();
        }
        return rows;
    }

    private static Properties pins() throws Exception {
        Properties pins = new Properties();
        InputStream in = Native950NpcRemapTest.class.getResourceAsStream(PINS);
        assertNotNull("The remap pin file must be on the classpath: " + PINS, in);
        try {
            pins.load(in);
        } finally {
            in.close();
        }
        return pins;
    }

    @Test
    public void tableIsWellFormed() throws Exception {
        List<Row> rows = rows();
        assertTrue("The remap table must not be empty", rows.size() > 0);
        Map<Integer, Integer> seen = new TreeMap<Integer, Integer>();
        for (Row row : rows) {
            assertTrue("legacy id inside the wire range: " + row.legacyId,
                    row.legacyId >= 0 && row.legacyId <= 65534);
            assertTrue("target id inside the wire range: " + row.targetId,
                    row.targetId >= 0 && row.targetId <= 65534);
            assertNotNull(seen);
            assertTrue("No duplicate legacy id: " + row.legacyId,
                    seen.put(Integer.valueOf(row.legacyId), Integer.valueOf(row.targetId)) == null);
            assertFalse("Every row names the creature it came from", row.legacyName.isEmpty());
            assertFalse("Every row names the creature it maps to", row.cacheName.isEmpty());
            assertFalse("Every row cites a wiki page", row.page.isEmpty());
            assertFalse("Every row records its evidence", row.evidence.isEmpty());
            assertFalse("A row may never cite the id it is rescuing as its own evidence",
                    row.evidence.contains("map pin"));
        }
    }

    /**
     * The one rule that keeps the remap from becoming a gate override: every legacy id it answers
     * for is an id the shipped validity table refuses, and the verdict recorded in the row is the
     * verdict that table actually gives.
     */
    @Test
    public void onlyRescuesIdsTheValidityGateRefuses() throws Exception {
        Native950IdValidity validity = Native950IdValidity.get();
        for (Row row : rows()) {
            assertFalse("Remap row for an id the gate already allows: " + row.legacyId,
                    validity.isSafe(Kind.NPC, row.legacyId));
            assertEquals("Recorded verdict must be the shipped table's verdict for " + row.legacyId,
                    validity.verdict(Kind.NPC, row.legacyId).name().toLowerCase(), row.verdictWas);
        }
    }

    /** Pins and rows cover exactly the same set of target ids, in both directions. */
    @Test
    public void everyTargetIsPinnedAndEveryPinIsUsed() throws Exception {
        Properties pins = pins();
        assertEquals("The pin file must declare revision 950", "950", pins.getProperty("revision"));
        Set<Integer> targets = new TreeSet<Integer>();
        for (Row row : rows()) targets.add(Integer.valueOf(row.targetId));
        for (Integer target : targets)
            assertNotNull("Target " + target + " is not pinned", pins.getProperty("npc." + target));
        int pinned = 0;
        for (String key : pins.stringPropertyNames()) {
            if ("revision".equals(key)) continue;
            assertTrue("Unexpected key in the remap pin file: " + key, key.startsWith("npc."));
            assertTrue("A pin names an id no row maps to: " + key,
                    targets.contains(Integer.valueOf(key.substring(4))));
            assertEquals("A SHA-256 pin is 64 hex characters: " + key,
                    64, pins.getProperty(key).trim().length());
            pinned++;
        }
        assertEquals("Pins and targets must be the same set", targets.size(), pinned);
    }

    /**
     * Fails closed. Without the paired read-only cache nothing has been verified, so the remap
     * must answer {@link Native950NpcRemap#NONE} for everything rather than substitute a creature
     * on evidence it has not checked.
     */
    @Test
    public void answersNoneUntilTheCacheHasBeenVerified() throws Exception {
        for (Row row : rows())
            assertEquals("A cacheless remap must not resolve " + row.legacyId,
                    Native950NpcRemap.NONE, Native950NpcRemap.target(row.legacyId));
        assertEquals(Native950NpcRemap.NONE, Native950NpcRemap.target(42));
        assertEquals(Native950NpcRemap.NONE, Native950NpcRemap.target(-1));
        assertEquals(Native950NpcRemap.NONE, Native950NpcRemap.target(70000));
        assertFalse(Native950NpcRemap.isTarget(1));
    }

    /**
     * NPC 42 is the case the validity gate exists to catch - "Sheep" in the 910 cache, "Bill" in
     * the 950 one - and 5077 is the biggest single hole in the legacy file (311 placements) with
     * no named definition in either cache. Neither may ever appear in this table.
     */
    @Test
    public void neverRescuesTheCasesThatCannotBeResolved() throws Exception {
        for (Row row : rows()) {
            assertFalse("The remap must never rescue NPC 42", row.legacyId == 42);
            assertFalse("The remap must never rescue NPC 5077", row.legacyId == 5077);
            assertFalse("The remap must never rescue NPC 5078", row.legacyId == 5078);
        }
    }
}
