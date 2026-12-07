package modern947;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950EntityFrames;
import com.rs.game.player.client.Native950Frames;
import com.rs.game.player.client.Native950World;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Collections;
import java.util.List;
import org.junit.After;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * DGMAP (28 September live bug, "the world is no longer loaded after leaving the dungeon"): a
 * character moved by a plain {@code setLocation} - what {@code Native950Instances.evacuate} does
 * to everyone standing in a released square - must still reach the client as a move.
 *
 * <p>Every PLAYER_INFO local movement form is a delta the client adds to the position it already
 * holds (950 0x14012664c..0x1401266e0: the 30-bit form's x, y and plane offsets are added to the
 * current position, not assigned). Before the fix the relocation tick carried no movement at all,
 * so the client kept its player on the instance tile, the following teleport delta was applied
 * from there, and the player spent the rest of the session in an unloaded void while the scene
 * was rebuilt around the real position.
 */
public final class Native950SilentRelocationFrameTest {
    private final EmbeddedChannel channel = new EmbeddedChannel();
    private final Player player = Player.createNative950("dgmap-relocation", new WorldTile(81, 114, 0), channel);
    private final List<Player> world = Collections.singletonList(player);
    private final Native950EntityFrames frames = new Native950EntityFrames();

    @After public void release() { channel.finishAndReleaseAll(); }

    private void admit() {
        player.setIndex(1);
        frames.admit(player, new Native950World.SceneConfig(81, 114, 0, 1, 7, 474, 0, 0), world);
        drain();
    }

    /** One world tick's PLAYER_INFO for the only character, as the session encodes it. */
    private int[] tick() {
        frames.beginFrames(world);
        frames.encode(new Native950Frames.Frame(player, channel, world, Collections.emptyList(), null,
                false, 7, player.getX(), player.getY(), player.getPlane()));
        channel.flush();
        Object message = channel.readOutbound();
        assertTrue("one PLAYER_INFO per tick", message instanceof Native950Packets.Packet);
        assertNull("nothing but PLAYER_INFO without an NPC view", channel.readOutbound());
        return localMovement(((Native950Packets.Packet) message).payload());
    }

    private void drain() { channel.flush(); while (channel.readOutbound() != null) { } }

    @Test public void aSilentRelocationIsPublishedAsATeleportFromTheTileTheClientHolds() {
        admit();
        assertArrayEquals("settled: the local player is idle", new int[] {IDLE}, tick());
        // Native950Instances.evacuate: setLocation, no processMovement, no teleport flag.
        player.setLocation(new WorldTile(3453, 3722, 0));
        assertArrayEquals("the relocation tick moves the local player by the absolute form with the teleport speed index,"
                        + " by exactly the displacement from the tile the client holds",
                new int[] {ABSOLUTE_LONG, TELEPORT_SPEED, 3453 - 81, 3722 - 114, 0}, tick());
        assertArrayEquals("published once: the next tick is idle again", new int[] {IDLE}, tick());
    }

    @Test public void aRelocationAcrossPlanesCarriesThePlaneOffset() {
        admit();
        tick();
        player.setLocation(new WorldTile(1084, 1768, 1));
        assertArrayEquals(new int[] {ABSOLUTE_LONG, TELEPORT_SPEED, 1084 - 81, 1768 - 114, 1}, tick());
        player.setLocation(new WorldTile(1085, 1768, 1));
        assertArrayEquals("a one-tile relocation is still a teleport, never a walk the client would animate",
                new int[] {ABSOLUTE_SHORT, TELEPORT_SPEED, 1, 0, 0}, tick());
    }

    // ------------------------------------------------------------------ the client's reader

    static final int IDLE = 0, MASK_ONLY = 1, WALK = 2, RUN = 3, ABSOLUTE_SHORT = 4, ABSOLUTE_LONG = 5;
    static final int TELEPORT_SPEED = 4;

    /**
     * The first local entry of the first pass - the viewer itself in a one-character world - read the
     * way 0x140125xxx reads it: active bit, mask bit, 2 form bits, then the form's own fields.
     */
    static int[] localMovement(byte[] body) {
        int[] at = {0};
        if (bits(body, at, 1) == 0) return new int[] {IDLE};
        bits(body, at, 1);
        int form = bits(body, at, 2);
        if (form == 0) return new int[] {MASK_ONLY};
        if (form == 1) return new int[] {WALK, bits(body, at, 3)};
        if (form == 2) return new int[] {RUN, bits(body, at, 4)};
        if (bits(body, at, 1) == 0) {
            int v = bits(body, at, 15);
            return new int[] {ABSOLUTE_SHORT, (v >> 12) & 7, signed((v >> 5) & 31, 5), signed(v & 31, 5), (v >> 10) & 3};
        }
        int speed = bits(body, at, 3), v = bits(body, at, 30);
        return new int[] {ABSOLUTE_LONG, speed, signed((v >> 14) & 0x3fff, 14), signed(v & 0x3fff, 14), (v >>> 28) & 3};
    }

    private static int signed(int value, int width) { return value >= 1 << (width - 1) ? value - (1 << width) : value; }

    private static int bits(byte[] data, int[] at, int count) {
        int value = 0;
        for (int i = 0; i < count; i++, at[0]++) value = (value << 1) | ((data[at[0] >> 3] >> (7 - (at[0] & 7))) & 1);
        return value;
    }
}
