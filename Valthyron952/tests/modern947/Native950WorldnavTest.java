package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.content.SpiritTree;
import org.junit.Test;

import java.io.InputStream;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Cacheless checks of the r6/worldnav tables and constants: the crossing table is two-way, carries
 * the wiki values and matches its pin; every identity the owners name is pinned; the eight
 * top/bottom spellings map to the stack climb; the four new fairy rings and the invalid-code landing;
 * the Prifddinas spirit-tree plane; the pickable and mill constants.
 */
public final class Native950WorldnavTest {

    private static Properties pins() throws Exception {
        Properties pins = new Properties();
        try (InputStream in = Native950WorldNav.class.getResourceAsStream(Native950WorldNav.PINS)) {
            assertNotNull("worldnav pin file missing", in);
            pins.load(in);
        }
        return pins;
    }

    @Test public void crossingTableIsTwoWayAndCarriesTheWikiValues() {
        int stiles = 0, walls = 0, tunnels = 0;
        Set<String> directions = new HashSet<String>();
        for (Native950Crossings.Row row : Native950Crossings.ROWS)
            assertTrue("duplicate direction", directions.add(row.id + "@" + row.x + "," + row.y + ":" + row.from + ">" + row.to));
        for (Native950Crossings.Row row : Native950Crossings.ROWS) {
            if (!"TUNNEL".equals(row.kind))
                assertTrue("no reverse row for " + row.id + "@" + row.x + "," + row.y,
                        directions.contains(row.id + "@" + row.x + "," + row.y + ":" + row.to + ">" + row.from));
            assertEquals("a crossing stays on its plane", row.plane, row.to.getPlane());
            if ("STILE".equals(row.kind)) {
                stiles++;
                assertEquals("Climb over", row.option);
                assertEquals("stile experience (RS3 wiki Agility info)", 2.0, row.xp, 0);
                boolean river = row.id == 91457 && row.x == 2380 && row.y == 3467;
                assertEquals("stile level", river ? 61 : 1, row.level);
                assertFalse(row.warn);
            } else if ("WALL".equals(row.kind)) {
                walls++;
                assertEquals("Cross", row.option);
                assertEquals(0, row.xp, 0);
                assertEquals("only the northward crossing enters the Wilderness", row.to.getY() > row.from.getY(), row.warn);
                assertEquals(3, Math.abs(row.to.getY() - row.from.getY()));
            } else {
                tunnels++;
                assertEquals("Climb-into", row.option);
                assertEquals("Agility 21 (RS3 wiki Underwall tunnel (Grand Exchange))", 21, row.level);
                assertEquals("no experience", 0, row.xp, 0);
            }
        }
        assertEquals(62, stiles);
        assertEquals(318, walls);
        assertEquals(2, tunnels);
    }

    @Test public void crossingTableMatchesItsPinAndEveryIdentityIsPinned() throws Exception {
        Properties pins = pins();
        byte[] table = Native950WorldNav.stripped(Native950Crossings.TABLE);
        assertEquals(pins.getProperty("crossings.sha256"), Native950WorldNav.hex(MessageDigest.getInstance("SHA-256").digest(table)));
        Native950Crossings.requirePinnedKeysOnly(pins);
        for (Native950SpiritTrees.Tree tree : Native950SpiritTrees.TREES) assertNotNull("tree " + tree.id, pins.getProperty("object." + tree.id));
        for (Native950Pickables.Plant plant : Native950Pickables.PLANTS) {
            for (int id : plant.ids) assertNotNull("plant " + id, pins.getProperty("object." + id));
            assertNotNull("item " + plant.item, pins.getProperty("item." + plant.item));
        }
        assertNotNull(pins.getProperty("seq." + Native950Pickables.PICK_SEQUENCE));
        for (Native950QuestIngredients.Mill mill : Native950QuestIngredients.MILLS) {
            if (mill.bin == 36880) continue; // Mill Lane Mill stays pinned in quest-ingredients-950.properties
            for (int id : new int[] { mill.bin, mill.empty, mill.full, mill.hopper, mill.controls })
                assertNotNull(mill.name + " " + id, pins.getProperty("object." + id));
        }
        assertNotNull(pins.getProperty("object." + Native950QuestIngredients.PRIZED_COW));
        for (String key : new String[] { "iface.382.10", "iface.382.11", "iface.382.12", "iface.382.15" }) assertNotNull(key, pins.getProperty(key));
    }

    @Test public void topAndBottomSpellingsClimbTheStack() {
        for (String top : new String[] { "Climb top", "Climb-top", "Climb top floor", "Top floor", "CLIMB TOP" })
            assertEquals(top, Native950ObjectNavigation.Kind.TOP, Native950ObjectNavigation.climbKind(top));
        for (String bottom : new String[] { "Climb bottom", "Climb-bottom", "Climb bottom floor", "Bottom floor" })
            assertEquals(bottom, Native950ObjectNavigation.Kind.BOTTOM, Native950ObjectNavigation.climbKind(bottom));
        assertEquals(Native950ObjectNavigation.Kind.UP, Native950ObjectNavigation.climbKind("Climb-up"));
        assertEquals(Native950ObjectNavigation.Kind.AMBIGUOUS_CLIMB, Native950ObjectNavigation.climbKind("Climb"));
        assertEquals(Native950ObjectNavigation.Kind.NONE, Native950ObjectNavigation.climbKind("Climb over"));
        assertEquals(1, Native950ObjectNavigation.direction("Climb top"));
        assertEquals(-1, Native950ObjectNavigation.direction("Climb bottom floor"));
        assertEquals(2, Native950ObjectNavigation.direction("Climb"));
        assertEquals(0, Native950ObjectNavigation.direction("Enter"));
        assertEquals(6400, Native950ObjectNavigation.UNDERGROUND_Y);
    }

    @Test public void theFourWikiFairyRingsAndTheInvalidCodeLanding() {
        assertEquals(46, Native950FairyRings.NODES.size());
        ring("DIS", 14082, 3092, 3137, 0);
        ring("DLS", 14058, 3501, 9821, 3);
        ring("DJS", 14115, 2130, 3369, 1);
        ring("AIS", 14091, 2030, 5982, 2);
        WorldTile landing = Native950FairyRings.INVALID_LANDING;
        WorldTile hub = Native950FairyRings.HUB.pin;
        assertTrue("a few squares from the Zanaris ring", Math.max(Math.abs(landing.getX() - hub.getX()), Math.abs(landing.getY() - hub.getY())) <= 4);
        assertFalse("not the ordinary hub arrival", landing.matches(Native950FairyRings.HUB.arrival));
    }

    private static void ring(String code, int id, int x, int y, int plane) {
        Native950FairyRings.Node node = Native950FairyRings.NODES.get(code);
        assertNotNull(code, node);
        assertEquals(id, node.pin.getId());
        assertTrue(code + " placement", node.pin.getX() == x && node.pin.getY() == y && node.pin.getPlane() == plane);
        assertTrue(code + " arrival south of the ring on its plane", node.arrival.getX() == x && node.arrival.getY() == y - 1 && node.arrival.getPlane() == plane);
        assertTrue(code + " offers the Zanaris option", node.zanaris);
    }

    @Test public void prifddinasSpiritTreeArrivalIsOnTheCityFloor() {
        String[] names = SpiritTree.names();
        WorldTile[] tiles = SpiritTree.teleports();
        assertEquals(names.length, tiles.length);
        for (int i = 0; i < names.length; i++) if ("Prifddinas".equals(names[i])) {
            assertEquals(1, tiles[i].getPlane());
            assertEquals(2275, tiles[i].getX());
            assertEquals(3371, tiles[i].getY());
            return;
        }
        fail("Prifddinas row missing");
    }

    @Test public void pickablesUseTheWikiValues() {
        assertEquals(1779, Native950Pickables.FLAX.item);
        assertEquals("1 Farming XP (RS3 wiki Flax (scenery))", 1.0, Native950Pickables.FLAX.xp, 0);
        assertEquals("3/16 chance to disappear", 3, Native950Pickables.FLAX.depleteIn16);
        assertEquals("respawn after 10 ticks", 10, Native950Pickables.FLAX.respawnTicks);
        assertEquals("30 seconds (RS3 wiki Potato (scenery))", 50, Native950Pickables.POTATO.respawnTicks);
        assertEquals(16, Native950Pickables.POTATO.depleteIn16);
        assertEquals(0, Native950Pickables.POTATO.xp, 0);
        assertEquals(0, Native950Pickables.CABBAGE.xp, 0);
        assertEquals("Draynor Manor cabbage", 1967, Native950Pickables.MANOR_CABBAGE.item);
    }

    @Test public void millsAreExactPlacements() {
        Set<Integer> bins = new HashSet<Integer>();
        for (Native950QuestIngredients.Mill mill : Native950QuestIngredients.MILLS) assertTrue(bins.add(mill.bin));
        assertEquals(5, Native950QuestIngredients.MILLS.length);
        assertEquals(1, Native950QuestIngredients.millOf(new WorldObject(24071, 10, 0, 3142, 3452, 2)));
        assertEquals(1, Native950QuestIngredients.millOf(new WorldObject(954, 10, 1, 3140, 3449, 0)));
        assertEquals("wrong plane", -1, Native950QuestIngredients.millOf(new WorldObject(24071, 10, 0, 3142, 3452, 0)));
        assertEquals("Taverley is not linked", -1, Native950QuestIngredients.millOf(new WorldObject(67774, 10, 2, 2893, 3426, 1)));
        assertEquals(0, Native950QuestIngredients.millOf(new WorldObject(2718, 10, 0, 3165, 3305, 2)));
    }
}
