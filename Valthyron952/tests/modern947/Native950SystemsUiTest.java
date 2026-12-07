package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.After;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * r6 systemsui pure logic: the rejection sentence rule (D11), the bounded tag-22 skybox encoding, and the easy
 * Treasure Trail following a confirmed Destroy now that the shared confirm-destroy box owns clue items.
 * Encrypted routing is covered by Native950SystemsUiAcceptance, Native950DestroyAcceptance and
 * Native950CluesAcceptance.
 */
public final class Native950SystemsUiTest {
    private final List<EmbeddedChannel> channels = new ArrayList<EmbeddedChannel>();
    @After public void cleanup() { for (EmbeddedChannel c : channels) c.finishAndReleaseAll(); }

    @Test public void rejectionsEndInExactlyOneTerminalMark() {
        assertEquals("That NPC action is not available yet.", Native950SystemsUi.sentence("That NPC action is not available yet"));
        assertEquals("Combat is not available for that creature yet.", Native950SystemsUi.sentence("Combat is not available for that creature yet."));
        assertEquals("Stop!", Native950SystemsUi.sentence("Stop!"));
        assertEquals("Really?", Native950SystemsUi.sentence("Really?"));
        assertEquals(".", Native950SystemsUi.sentence(""));
    }

    @Test public void skyboxSettingsRoundTripWithinTheirCacheWidths() {
        int[] values = new int[Native950SkyboxUi.VARBITS.length];
        assertNull("an all-default player carries no tag 22", Native950SkyboxUi.encode(values));
        values[0] = 5; values[1] = 3; values[2] = 2; values[3] = 1; values[4] = 255; values[13] = (1 << 20) - 1;
        values[14] = 1023; values[15] = 4095; values[16] = 1;
        byte[] saved = Native950SkyboxUi.encode(values);
        assertEquals(Native950SkyboxUi.SAVED_LENGTH, saved.length);
        assertEquals(69, saved.length);
        assertArrayEquals(values, Native950SkyboxUi.decode(saved));
    }

    @Test public void corruptOrForeignSkyboxBytesFallBackToDefaults() {
        int[] values = new int[Native950SkyboxUi.VARBITS.length];
        values[0] = 1;
        byte[] good = Native950SkyboxUi.encode(values);
        byte[] version = good.clone(); version[0] = 2;
        assertNull("foreign version", Native950SkyboxUi.decode(version));
        assertNull("short field", Native950SkyboxUi.decode(Arrays.copyOf(good, good.length - 1)));
        byte[] skybox = good.clone(); skybox[4] = 20; // enum 15005 has 20 rows (0..19)
        assertNull("skybox past the list", Native950SkyboxUi.decode(skybox));
        byte[] tab = good.clone(); tab[12] = 3;       // tab is 0..2 although its varbit is two bits wide
        assertNull("tab 3", Native950SkyboxUi.decode(tab));
        byte[] contrast = good.clone(); contrast[68] = 2; // varbit 55460 is one bit
        assertNull("high contrast 2", Native950SkyboxUi.decode(contrast));
        try { values[1] = 16; Native950SkyboxUi.encode(values); fail("filter 16 is past enum 15006"); }
        catch (IllegalArgumentException expected) { }
    }

    @Test public void onlyScript2873sRowsAreLocked() {
        for (int row = 0; row < 20; row++)
            assertEquals("row " + row, Arrays.asList(8, 9, 10, 14, 15, 16, 17, 18, 19).contains(row), Native950SkyboxUi.locked(row));
    }

    @Test public void destroyingTheActiveEasyClueEndsTheTrail() {
        Player player = player("clue-destroy");
        Native950Containers containers = new Native950Containers(player, new Native950ItemCatalog(Arrays.asList(
                new Native950ItemCatalog.Entry(2677, "Clue scroll (easy)", false, new String[] {"Read", null, null, null, "Destroy"}))));
        Native950Clues.State state = new Native950Clues.State();
        state.phase = 1; state.index = 3; state.total = 3; // STEPS[3] is clue 2677
        Native950FeatureState.put(player, Native950Clues.FEATURE_TAG, Native950Clues.encode(state));
        player.getInventory().items.set(4, new Item(2677, 1));
        Native950InventoryDestroy.Plan plan = Native950InventoryDestroy.offer(player, containers, 4, 2677, "Destroy", null).plan;
        assertEquals(1, Native950InventoryDestroy.destroy(player, containers, plan, false).destroyed);
        assertNull(player.getInventory().items.get(4));
        assertEquals("the trail ended with its clue", 0, Native950Clues.read(player).phase);
    }

    @Test public void destroyingCasketsDropsTheirRewardsFirstInFirstOut() {
        // Reward caskets stack in the 950 cache (42001), so Yes takes one from the stack and All the rest.
        Player player = player("casket-destroy");
        Native950Containers containers = new Native950Containers(player, new Native950ItemCatalog(Arrays.asList(
                new Native950ItemCatalog.Entry(Native950Clues.CASKET, "Reward casket (easy)", true, new String[] {"Open", null, null, null, "Destroy"}))));
        Native950Clues.State state = new Native950Clues.State();
        state.completed = 3;
        state.caskets.add(new Item[] {new Item(995, 100), new Item(554, 10)});
        state.caskets.add(new Item[] {new Item(995, 200), new Item(554, 20)});
        state.caskets.add(new Item[] {new Item(995, 300), new Item(554, 30)});
        Native950FeatureState.put(player, Native950Clues.FEATURE_TAG, Native950Clues.encode(state));
        player.getInventory().items.set(0, new Item(Native950Clues.CASKET, 3));
        Native950InventoryDestroy.Plan plan = Native950InventoryDestroy.offer(player, containers, 0, Native950Clues.CASKET, "Destroy", null).plan;
        assertEquals(1, Native950InventoryDestroy.destroy(player, containers, plan, false).destroyed);
        assertEquals(2, player.getInventory().items.get(0).getAmount());
        assertEquals("Yes drops the first queued reward", 200, Native950Clues.read(player).caskets.get(0)[0].getAmount());
        plan = Native950InventoryDestroy.offer(player, containers, 0, Native950Clues.CASKET, "Destroy", null).plan;
        assertTrue(plan.offersAll);
        assertEquals(2, Native950InventoryDestroy.destroy(player, containers, plan, true).destroyed);
        assertNull(player.getInventory().items.get(0));
        assertTrue("All drops the remaining two", Native950Clues.read(player).caskets.isEmpty());
        assertEquals("completed trails survive", 3, Native950Clues.read(player).completed);
    }

    @Test public void anUnreadableTrailRefusesBeforeAnythingIsRemoved() {
        Player player = player("clue-corrupt");
        Native950Containers containers = new Native950Containers(player, new Native950ItemCatalog(Arrays.asList(
                new Native950ItemCatalog.Entry(2677, "Clue scroll (easy)", false, new String[] {"Read", null, null, null, "Destroy"}))));
        Native950FeatureState.put(player, Native950Clues.FEATURE_TAG, new byte[] {9, 9, 9});
        Item clue = new Item(2677, 1);
        player.getInventory().items.set(4, clue);
        Native950InventoryDestroy.Plan plan = Native950InventoryDestroy.offer(player, containers, 4, 2677, "Destroy", null).plan;
        Native950InventoryDestroy.Result result = Native950InventoryDestroy.destroy(player, containers, plan, false);
        assertEquals(0, result.destroyed);
        assertSame(clue, player.getInventory().items.get(4));
        assertArrayEquals(new byte[] {9, 9, 9}, Native950FeatureState.stored(player).get(Native950Clues.FEATURE_TAG));
    }

    private Player player(String name) {
        EmbeddedChannel channel = new EmbeddedChannel(); channels.add(channel);
        Player result = Player.createNative950(name, new WorldTile(3212, 3215, 0), channel);
        result.setActive(true);
        return result;
    }
}
