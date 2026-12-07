package modern947;

import com.rs.game.WorldTile;
import com.rs.game.player.content.FairyRing;
import com.rs.game.player.content.SpiritTree;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Pure transport tables for the native fairy-ring / spirit-tree menus. No cache is required:
 * these are the legacy destination tables the native dialogues read.
 */
public final class Native950TransportNetworksTest {

    @Test
    public void fairyRingCodesResolveToTheWikiDestinationTiles() {
        assertTile(2996, 3114, FairyRing.ringTile("AIQ"));
        assertTile(2513, 3884, FairyRing.ringTile("CIP"));
        assertTile(3501, 9821, FairyRing.ringTile("DLS"));
        assertTile(2213, 3099, FairyRing.ringTile("dlr")); // codes are case-insensitive
        assertTile(3347, 3540, FairyRing.ringTile("BJP")); // post-910 wiki code
        assertTile(2130, 3369, FairyRing.ringTile("DJS"));
    }

    @Test
    public void missingOrEmptyFairyRingCodesResolveToNothing() {
        assertNull(FairyRing.ringTile(null));
        assertNull(FairyRing.ringTile(""));
        assertNull(FairyRing.ringTile("ZZZ"));
        assertNull(FairyRing.ringTile("AIS")); // present in the enum but has no tile
        assertNull(FairyRing.ringTile("AKP"));
    }

    @Test
    public void spiritTreeTablesExposeTheWikiDestinations() {
        WorldTile[] destinations = SpiritTree.teleports();
        assertEquals(11, destinations.length);
        assertEquals(destinations.length, SpiritTree.names().length);
        assertTile(2542, 3169, destinations[0]); // Tree Gnome Village
        assertTile(3185, 3511, destinations[3]); // Grand Exchange
        assertTile(2661, 3383, destinations[10]); // Manor Farm
        // The dialogue must not be able to mutate the shared tables.
        destinations[0] = new WorldTile(0, 0, 0);
        assertTile(2542, 3169, SpiritTree.teleports()[0]);
    }

    private static void assertTile(int x, int y, WorldTile tile) {
        assertNotNull(tile);
        assertEquals(x, tile.getX());
        assertEquals(y, tile.getY());
        assertEquals(0, tile.getPlane());
    }
}
