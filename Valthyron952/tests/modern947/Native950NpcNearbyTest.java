package modern947;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950NpcViewport;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

/** Candidate collection must distinguish entities even when WorldTile.equals does not. */
public final class Native950NpcNearbyTest {
    @Test public void distinctNpcsSharingOneTileBothReachThePublishedViewport() {
        try (Fixture fixture = new Fixture()) {
            NPC first = fixture.npc(3217, 3257);
            NPC second = fixture.npc(3217, 3257);
            assertNotSame(first, second);
            assertEquals("The regression requires inherited coordinate equality", first, second);
            List<NPC> nearby = Native950NpcViewport.nearbyNpcs(fixture.player);
            assertEquals("An occupied tile must not hide another entity", 2, nearby.size());
            assertSame(first, nearby.get(0));
            assertSame(second, nearby.get(1));
            Native950NpcViewport viewport = fixture.viewport();
            viewport.frame(fixture.player, 7, false, nearby);
            assertArrayEquals(new int[]{first.getIndex(), second.getIndex()}, viewport.snapshot().indices);
            viewport.frame(fixture.player, 7, false, Native950NpcViewport.nearbyNpcs(fixture.player));
            assertArrayEquals(new int[]{first.getIndex(), second.getIndex()}, viewport.snapshot().indices);
        }
    }

    @Test public void repeatedRegionReferencesPublishEachEntityOnlyOnceInFirstSeenOrder() {
        try (Fixture fixture = new Fixture()) {
            NPC first = fixture.npc(3217, 3257);
            NPC second = fixture.npc(3218, 3257);
            // A repeated reference within one region and stale references in another must collapse.
            World.getRegion(fixture.region).addNPCIndex(first.getIndex());
            World.getRegion(fixture.otherRegion).addNPCIndex(second.getIndex());
            World.getRegion(fixture.otherRegion).addNPCIndex(first.getIndex());
            List<NPC> nearby = Native950NpcViewport.nearbyNpcs(fixture.player);
            assertEquals(2, nearby.size());
            assertSame(first, nearby.get(0));
            assertSame(second, nearby.get(1));
            Native950NpcViewport viewport = fixture.viewport();
            viewport.frame(fixture.player, 7, false, nearby);
            assertArrayEquals(new int[]{first.getIndex(), second.getIndex()}, viewport.snapshot().indices);
        }
    }

    private static final class Fixture implements AutoCloseable {
        final EmbeddedChannel channel = new EmbeddedChannel();
        final Player player = Player.createNative950("npc-nearby", new WorldTile(3217, 3257, 0), channel);
        final int region = player.getRegionId();
        final int otherRegion = region + 1;
        final List<NPC> npcs = new ArrayList<NPC>();
        final List<Native950NpcViewport> viewports = new ArrayList<Native950NpcViewport>();

        Fixture() {
            player.getMapRegionsIds().clear();
            player.getMapRegionsIds().add(region);
            player.getMapRegionsIds().add(otherRegion);
        }

        NPC npc(int x, int y) {
            NPC npc = NPC.createNative950(494, new WorldTile(x, y, 0), 1);
            World.addNative950Npc(npc);
            npcs.add(npc);
            World.updateEntityRegion(npc);
            return npc;
        }

        Native950NpcViewport viewport() {
            Native950NpcViewport viewport = new Native950NpcViewport(15, 250, Native950NpcViewport.NO_MASKS);
            viewports.add(viewport);
            return viewport;
        }

        @Override public void close() {
            for (Native950NpcViewport viewport : viewports) viewport.close();
            for (NPC npc : npcs) {
                for (int regionId : new int[]{region, otherRegion}) {
                    while (World.getRegion(regionId).removeNPCIndex(Integer.valueOf(npc.getIndex()))) {
                        // Remove every deliberate duplicate before releasing the shared registry slot.
                    }
                }
                World.removeNative950Npc(npc);
            }
            channel.finishAndReleaseAll();
        }
    }
}
