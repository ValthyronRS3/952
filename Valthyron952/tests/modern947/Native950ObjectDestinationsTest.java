package com.rs.game.player.client;

import com.rs.game.WorldObject;
import org.junit.Test;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Cacheless checks of the destination-table parser and lookup: the shipped table parses and keys are
 * unique, lookups match by placement and option (case-insensitive), and every malformed shape the
 * validator can produce is refused with its line number rather than silently skipped.
 */
public final class Native950ObjectDestinationsTest {

    private static final String HEADER = "# id\tname\ttype\trot\tx\ty\tplane\toption\tkind\tdestX\tdestY\tdestPlane\treplace\tapproachX\tapproachY\trequirement\tsource\n";
    private static final String TRAPDOOR_CLOSED = "5267\tTrapdoor\t22\t0\t3653\t3519\t0\tOpen\tOPEN\t\t\t\t5268\t3654\t3519\t\twiki\n";
    private static final String TRAPDOOR_DOWN = "5268\tTrapdoor\t22\t0\t3653\t3519\t0\tClimb-down\tDOWN\t3669\t9888\t3\t\t3654\t3519\t\twiki\n";
    private static final String STAIRS_UP = "36773\tStaircase\t10\t3\t3204\t3207\t0\tClimb-up\tUP\t3206\t3208\t1\t\t\t\t\twiki\n";
    private static final String GATED = "2113\tLadder\t10\t1\t3019\t3338\t0\tClimb-down\tDOWN\t3019\t9737\t0\t\t\t\tskill:mining:60\twiki\n";
    /** The two sides of the God Wars Dungeon deep chasm: one placement, one option, two rows. */
    private static final String CROSS_IN = "75463\tDeep chasm\t10\t0\t2872\t5276\t0\tCross\tENTER\t2872\t5272\t0\t\t2872\t5280\tskill:ranged:70\twiki\n";
    private static final String CROSS_OUT = "75463\tDeep chasm\t10\t0\t2872\t5276\t0\tCross\tEXIT\t2872\t5280\t0\t\t2872\t5272\t\twiki\n";

    private static Native950ObjectDestinations.Table parse(String text) throws Exception {
        return Native950ObjectDestinations.parse(new BufferedReader(new StringReader(text)));
    }

    @Test public void shippedTableParsesWithUniquePlacementKeys() throws Exception {
        try (InputStream in = Native950ObjectDestinations.class.getResourceAsStream(Native950ObjectDestinations.TABLE)) {
            assertNotNull("table resource missing", in);
            Native950ObjectDestinations.Table table = Native950ObjectDestinations.parse(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)));
            assertTrue("expected the validated table, found " + table.size() + " rows", table.size() >= 150);
            Set<String> keys = new HashSet<String>();
            Set<String> opened = new HashSet<String>(), climbs = new HashSet<String>();
            int open = 0, close = 0, approaches = 0;
            for (Native950ObjectDestinations.Row row : table.rows()) {
                assertTrue(keys.add(row.key()));
                if (row.kind == Native950ObjectDestinations.Kind.OPEN) {
                    open++;
                    opened.add(row.replace + "/" + row.x + "/" + row.y + "/" + row.plane);
                }
                if (row.kind == Native950ObjectDestinations.Kind.CLOSE) close++;
                if (row.kind.movement() && row.id != 0) climbs.add(row.id + "/" + row.x + "/" + row.y + "/" + row.plane);
                if (row.hasApproach()) approaches++;
                if (row.kind.movement()) { assertNotNull(row.destination()); assertEquals(-1, row.replace); }
                else { assertNull(row.destination()); assertTrue(row.replace > 0); }
            }
            // An opened variant that carries no Close option in the cache gets no CLOSE row (it still
            // reverts on its own timer), so Close rows are a subset of Open rows - but every Open row
            // must have the movement row that makes opening worth anything.
            assertTrue("Close rows cannot outnumber Open rows", close <= open);
            for (Native950ObjectDestinations.Row row : table.rows())
                if (row.kind == Native950ObjectDestinations.Kind.CLOSE)
                    assertTrue("a Close row restores a placement that some Open row opens: " + row.key(),
                            opened.contains(row.id + "/" + row.x + "/" + row.y + "/" + row.plane));
            for (String placement : opened)
                assertTrue("an opened variant is climbable: " + placement, climbs.contains(placement));
            assertTrue("clipped trapdoors carry explicit approach tiles", approaches >= 5);
        }
    }

    @Test public void lookupMatchesPlacementAndOptionCaseInsensitively() throws Exception {
        Native950ObjectDestinations.Table table = parse(HEADER + TRAPDOOR_CLOSED + TRAPDOOR_DOWN + STAIRS_UP);
        assertEquals(3, table.size());
        WorldObject opened = new WorldObject(5268, 22, 0, 3653, 3519, 0);
        Native950ObjectDestinations.Row row = table.find(opened, "climb-DOWN");
        assertNotNull(row);
        assertEquals(Native950ObjectDestinations.Kind.DOWN, row.kind);
        assertEquals(3669, row.destination().getX()); assertEquals(9888, row.destination().getY()); assertEquals(3, row.destination().getPlane());
        assertEquals(3654, row.approach().getX()); assertEquals(3519, row.approach().getY()); assertEquals(0, row.approach().getPlane());
        assertNull("Close is not in this table", table.find(opened, "Close"));
        assertNull("another rotation is another placement", table.find(new WorldObject(5268, 22, 1, 3653, 3519, 0), "Climb-down"));
        assertNull("another type is another placement", table.find(new WorldObject(5268, 10, 0, 3653, 3519, 0), "Climb-down"));
        assertNull("another plane is another placement", table.find(new WorldObject(5268, 22, 0, 3653, 3519, 1), "Climb-down"));
        assertNull("another tile is another placement", table.find(new WorldObject(5268, 22, 0, 3654, 3519, 0), "Climb-down"));
        assertNull("the closed id does not carry the opened option", table.find(new WorldObject(5267, 22, 0, 3653, 3519, 0), "Climb-down"));
        Native950ObjectDestinations.Row closed = table.find(new WorldObject(5267, 22, 0, 3653, 3519, 0), "Open");
        assertNotNull(closed); assertEquals(Native950ObjectDestinations.Kind.OPEN, closed.kind); assertEquals(5268, closed.replace); assertNull(closed.destination());
        Native950ObjectDestinations.Row stairs = table.find(new WorldObject(36773, 10, 3, 3204, 3207, 0), "Climb-up");
        assertNotNull(stairs); assertFalse(stairs.hasApproach()); assertNull(stairs.approach());
        assertNull(table.find(null, "Climb-up")); assertNull(table.find(opened, null));
    }

    @Test public void requirementColumnParsesOnlyEvaluableGates() throws Exception {
        Native950ObjectDestinations.Row gated = parse(HEADER + GATED).find(new WorldObject(2113, 10, 1, 3019, 3338, 0), "Climb-down");
        assertNotNull(gated);
        assertTrue("the Mining Guild ladder keeps its gate", gated.requirement.any());
        assertEquals("skill:mining:60", gated.requirement.toString());
        assertFalse("an ungated row carries no requirement", parse(HEADER + STAIRS_UP).rows().get(0).requirement.any());
        assertEquals("skill:mining:60+skill:agility:71",
                Native950ObjectDestinations.Requirement.parse("skill:Mining:60+skill:Agility:71", 1).toString());
        assertEquals("item:954:1", Native950ObjectDestinations.Requirement.parse("item:954:1", 1).toString());
        // A quest gate names a catalogue key and the state the registry reports: 1 started, 2 complete.
        assertEquals("quest:116:1", Native950ObjectDestinations.Requirement.parse("quest:116:1", 1).toString());
        assertEquals("quest:136:2", Native950ObjectDestinations.Requirement.parse("QUEST:136:2", 1).toString());
        assertEquals("quest:25:1+item:2376:1",
                Native950ObjectDestinations.Requirement.parse("quest:25:1+item:2376:1", 1).toString());
        assertEquals("skill:agility:70+item:954:2",
                Native950ObjectDestinations.Requirement.parse("skill:Agility:70+item:954:2", 1).toString());
        assertEquals("boostedskill:mining:60+skill:ranged:70",
                Native950ObjectDestinations.Requirement.parse("BoostedSkill:Mining:60+skill:Ranged:70", 1).toString());
        assertFalse(Native950ObjectDestinations.Requirement.parse("   ", 1).any());
    }

    @Test public void shippedTableWiresNoGateItCannotEvaluate() throws Exception {
        try (InputStream in = Native950ObjectDestinations.class.getResourceAsStream(Native950ObjectDestinations.TABLE)) {
            assertNotNull("table resource missing", in);
            Native950ObjectDestinations.Table table = Native950ObjectDestinations.parse(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)));
            int gated = 0, items = 0, quests = 0;
            for (Native950ObjectDestinations.Row row : table.rows())
                if (row.requirement.any()) {
                    gated++;
                    assertTrue("a gate only ever sits on a movement row", row.kind.movement());
                    for (String term : row.requirement.toString().split("\\+"))
                        assertTrue("only evaluable gate kinds ship: " + term,
                                term.startsWith("skill:") || term.startsWith("boostedskill:") || term.startsWith("item:") || term.startsWith("quest:"));
                    if (row.requirement.toString().contains("item:")) items++;
                    if (row.requirement.toString().contains("quest:")) quests++;
                }
            assertTrue("the gated legacy sites are wired with their gates, found " + gated, gated >= 5);
            assertTrue("the rope-gated Lumbridge Swamp dark hole is wired with its rope", items >= 2);
            // The six Skavid caves carry the Skavid map (2376) retail asks for, and the quest-locked
            // sites found by the area screen carry the quest state the registry can answer.
            assertTrue("the Skavid caves are wired with their map gate, found " + items, items >= 8);
            assertTrue("the quest-locked sites are wired with a quest gate, found " + quests, quests >= 4);
        }
    }

    @Test public void commentsAndBlankLinesAreIgnored() throws Exception {
        assertEquals(1, parse("# comment\n\n   \n" + STAIRS_UP + "# trailing\n").size());
    }

    private static void refused(String text, String expectedFragment) throws Exception {
        try { parse(text); fail("accepted: " + text); }
        catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage(), expected.getMessage().startsWith("line "));
            assertTrue(expected.getMessage(), expected.getMessage().contains(expectedFragment));
        }
    }

    @Test public void malformedRowsAreRefusedWithLineNumbers() throws Exception {
        refused("36773\tStaircase\t10\t3\t3204\t3207\t0\tClimb-up\tUP\t3206\t3208\t1\n", "expected 17 columns");
        refused(STAIRS_UP.replace("\tUP\t", "\tSIDEWAYS\t"), "unknown kind");
        refused(STAIRS_UP.replace("\t3207\t0\t", "\t3207\t4\t"), "plane 4 outside");
        refused(STAIRS_UP.replace("\t3208\t1\t", "\t3208\t7\t"), "destPlane 7 outside");
        refused(STAIRS_UP.replace("36773", "x"), "id is not a number");
        refused(STAIRS_UP + STAIRS_UP, "duplicate row");
        refused(STAIRS_UP + STAIRS_UP.replace("Climb-up", "CLIMB-UP"), "duplicate row");
        refused(STAIRS_UP.replace("\t1\t\t\t\t\twiki", "\t1\t\t3206\t\t\twiki"), "approach needs both coordinates");
        refused(STAIRS_UP.replace("\t1\t\t\t\t\twiki", "\t1\t\t3216\t3208\t\twiki"), "approach is not beside the object");
        refused(STAIRS_UP.replace("\t1\t\t\t\t\twiki", "\t1\t99\t\t\t\twiki"), "movement row carries a replace id");
        refused(GATED.replace("skill:mining:60", "skill:mining"), "is not <kind>:<name>:<value>");
        refused(GATED.replace("skill:mining:60", "quest:cooks assistant:complete"), "requirement quest key is not a number");
        refused(GATED.replace("skill:mining:60", "quest:25:0"), "requirement quest state 0 outside 1..2");
        refused(GATED.replace("skill:mining:60", "quest:25:3"), "requirement quest state 3 outside 1..2");
        refused(GATED.replace("skill:mining:60", "quest:70000:1"), "requirement quest key 70000 outside");
        refused(GATED.replace("skill:mining:60", "controller:wilderness:1"), "requirement kind 'controller' is not evaluable");
        refused(GATED.replace("skill:mining:60", "item:0:1"), "requirement item 0 outside");
        refused(GATED.replace("skill:mining:60", "item:954:0"), "requirement count 0 outside");
        refused(GATED.replace("skill:mining:60", "skill:spelunking:60"), "unknown skill 'spelunking'");
        refused(GATED.replace("skill:mining:60", "skill:mining:0"), "requirement level 0 outside");
        refused(GATED.replace("skill:mining:60", "skill:mining:121"), "requirement level 121 outside");
        refused(GATED.replace("skill:mining:60", "boostedskill:mining:0"), "requirement level 0 outside");
        refused(GATED.replace("skill:mining:60", "boostedskill:spelunking:60"), "unknown skill 'spelunking'");
        refused(TRAPDOOR_CLOSED.replace("\t3519\t\twiki", "\t3519\tskill:mining:60\twiki"), "open/close row carries no requirement");
        refused(STAIRS_UP.replace("\t3206\t3208\t1\t", "\t3204\t3207\t0\t"), "destination is the object tile");
        refused(TRAPDOOR_CLOSED.replace("\tOPEN\t\t\t\t5268", "\tOPEN\t1\t2\t0\t5268"), "open/close row carries a destination");
        refused(TRAPDOOR_CLOSED.replace("\t5268\t", "\t\t"), "replace is not a number");
        refused(STAIRS_UP.replace("Staircase", ""), "empty name");
        refused(STAIRS_UP.replace("Climb-up", ""), "empty option");
        refused(STAIRS_UP.replace("\t10\t3\t", "\t23\t3\t"), "type 23 outside");
    }

    @Test public void placementMatchIsExact() {
        Native950ObjectDestinations.Row row = new Native950ObjectDestinations.Row(881, "Manhole", 10, 0, 3237, 3458, 0, "Open",
                Native950ObjectDestinations.Kind.OPEN, -1, -1, -1, 882, -1, -1, Native950ObjectDestinations.Requirement.NONE, "wiki");
        assertTrue(row.placed(new WorldObject(881, 10, 0, 3237, 3458, 0)));
        assertFalse(row.placed(new WorldObject(882, 10, 0, 3237, 3458, 0)));
        assertFalse(row.placed(new WorldObject(881, 11, 0, 3237, 3458, 0)));
        assertFalse(row.placed(new WorldObject(881, 10, 2, 3237, 3458, 0)));
        assertFalse(row.placed(null));
        assertEquals("881/3237/3458/0/open", row.placementKey());
        assertEquals("881/3237/3458/0/open/-1,-1", row.key());
        assertFalse(row.kind.movement());
    }

    /**
     * Two rows on one placement are only legal as the two sides of a crossing, and the parser holds
     * the same invariants the validator proved against the map: both sides name their own bank, the
     * banks are far enough apart for "which bank is the player on" to be unambiguous, and each side
     * arrives at the other's bank.
     */
    @Test public void twoEndedCrossingParsesAsTwoSidesOfOnePlacement() throws Exception {
        Native950ObjectDestinations.Table table = parse(HEADER + CROSS_IN + CROSS_OUT);
        assertEquals(2, table.size());
        Native950ObjectDestinations.Row in = table.rows().get(0), out = table.rows().get(1);
        assertEquals(in.placementKey(), out.placementKey());
        assertNotEquals(in.key(), out.key());
        assertTrue("only the way in is gated", in.requirement.any());
        assertFalse("the way out is never gated", out.requirement.any());
        assertEquals(2872, in.destination().getX()); assertEquals(5272, in.destination().getY());
        assertEquals(2872, out.destination().getX()); assertEquals(5280, out.destination().getY());
        // With no player the lookup keeps its old behaviour: the first row for that placement.
        assertSame(in, table.find(new WorldObject(75463, 10, 0, 2872, 5276, 0), "Cross"));
        assertSame(in, table.find(new WorldObject(75463, 10, 0, 2872, 5276, 0), "cross", null));
        assertNull(table.find(new WorldObject(75463, 10, 0, 2872, 5277, 0), "Cross"));
    }

    @Test public void malformedCrossingsAreRefused() throws Exception {
        // A second row on one placement that names no bank is a duplicate, not a crossing.
        refused(CROSS_IN + CROSS_OUT.replace("\t2872\t5272\t\twiki", "\t\t\t\twiki"),
                "do not both name an approach tile");
        // Banks a tile apart: "nearest approach" would be a coin toss.
        refused(CROSS_IN.replace("\t2872\t5280\tskill", "\t2872\t5273\tskill") + CROSS_OUT, "tiles apart");
        // Two destinations that are not each other's bank are two contradictory rows.
        refused(CROSS_IN + CROSS_OUT.replace("\tEXIT\t2872\t5280\t0", "\tEXIT\t2872\t5281\t0"),
                "do not arrive at each other");
        // An open/close row can never be a crossing side.
        refused(CROSS_IN + CROSS_OUT.replace("\tEXIT\t2872\t5280\t0\t\t", "\tOPEN\t\t\t\t75463\t"),
                "crossing side is not a movement row");
    }
}
