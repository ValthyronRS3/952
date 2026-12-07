package com.rs.game.player.client;

import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Player;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.utils.Utils;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * r6 drops regressions written only against APIs that exist on the 029136b baseline, so the same file shows the
 * baseline failing: one charm per kill (runescape.wiki/w/Charms) and the 100 + 200 tick ground lifetime
 * (runescape.wiki/w/Drops, /w/Drop) through the real World/FloorItem timers.
 */
public final class Native950DropsRegressionTest {
    private EmbeddedChannel channel;
    private Player owner;
    private Region region;
    private WorldTile tile;
    private Queue<Object> active, ready;
    private List<Object> savedActive, savedReady;
    private List<FloorItem> savedItems;

    @SuppressWarnings("unchecked")
    private static Queue<Object> tasks(String name) throws Exception {
        Field field = WorldTasksManager.class.getDeclaredField(name); field.setAccessible(true);
        return (Queue<Object>) field.get(null);
    }
    @Before public void setup() throws Exception {
        active = tasks("activeTasks"); ready = tasks("ready");
        savedActive = new ArrayList<Object>(active); savedReady = new ArrayList<Object>(ready);
        active.clear(); ready.clear();
        channel = new EmbeddedChannel(); tile = new WorldTile(14510, 14510, 0);
        owner = Player.createNative950("drops-timer", tile, channel);
        region = World.getRegion(tile.getRegionId()); savedItems = new ArrayList<FloorItem>(region.getGroundItemsSafe());
        region.getGroundItemsSafe().clear();
    }
    @After public void cleanup() {
        if (region != null) { region.getGroundItemsSafe().clear(); region.getGroundItemsSafe().addAll(savedItems); }
        if (channel != null) channel.finishAndReleaseAll();
        if (active != null) { active.clear(); active.addAll(savedActive); }
        if (ready != null) { ready.clear(); ready.addAll(savedReady); }
    }

    @Test public void lootIsPrivateForOneHundredTicksThenPublicForTwoHundred() {
        assertEquals("private window (wiki: first 100 ticks)", 100, Utils.secondsToTicks(Native950Loot.PRIVATE_SECONDS));
        assertEquals("public window (wiki: another 200 ticks)", 200, Utils.secondsToTicks(Native950Loot.PUBLIC_SECONDS));
        FloorItem floor = World.addGroundItem(new Item(526, 1), tile, owner, true, Native950Loot.PRIVATE_SECONDS, 2,
                Native950Loot.PUBLIC_SECONDS, false);
        drain(100); assertTrue(floor.isInvisible()); assertTrue(stored(floor));
        drain(1); assertFalse("turns public after 100 ticks", floor.isInvisible()); assertTrue(stored(floor));
        drain(199); assertTrue("still on the ground 299 ticks after the kill", stored(floor));
        drain(2); assertFalse("gone once the 200 public ticks have elapsed", stored(floor));
    }

    @Test public void atMostOneCharmPerKillForEveryRowTheWikiLogFitsInOneRoll() {
        Random always = new Random() { private static final long serialVersionUID = 1L; @Override public int nextInt(int bound) { return 0; } };
        int single = 0;
        for (Native950SummoningCharms.Row row : Native950SummoningCharms.rows()) {
            int total = 0;
            for (int colour = 0; colour < 4; colour++) total += row.chance(colour);
            if (total > Native950SummoningCharms.SCALE) continue;
            single++;
            assertEquals("row " + row.npcId + " (" + row.name + ")", 1, Native950SummoningCharms.roll(row.npcId, always).size());
        }
        assertTrue(single >= 450);
    }

    @Test public void oneRollReproducesTheLoggedColourRates() {
        Native950SummoningCharms.Row spectre = null;
        for (Native950SummoningCharms.Row row : Native950SummoningCharms.rows())
            if (row.name.equalsIgnoreCase("Aberrant spectre")) { spectre = row; break; }
        assertNotNull(spectre);
        Random random = new Random(950);
        int kills = 200000, multiple = 0; int[] seen = new int[4];
        int[] ids = {12158, 12159, 12160, 12163};
        for (int k = 0; k < kills; k++) {
            List<Item> charms = Native950SummoningCharms.roll(spectre.npcId, random);
            if (charms.size() > 1) multiple++;
            for (Item charm : charms) for (int c = 0; c < 4; c++) if (charm.getId() == ids[c]) seen[c]++;
        }
        assertEquals("kills with more than one charm", 0, multiple);
        for (int c = 0; c < 4; c++) {
            double p = spectre.chance(c) / (double) Native950SummoningCharms.SCALE, mean = kills * p, sd = Math.sqrt(kills * p * (1 - p));
            assertTrue("colour " + c + " seen " + seen[c] + " expected " + mean, Math.abs(seen[c] - mean) <= 5 * sd);
        }
    }

    private boolean stored(FloorItem expected) {
        for (FloorItem item : region.getGroundItemsSafe()) if (item == expected) return true;
        return false;
    }
    private static void drain(int count) { for (int i = 0; i < count; i++) WorldTasksManager.processTasks(); }
}
