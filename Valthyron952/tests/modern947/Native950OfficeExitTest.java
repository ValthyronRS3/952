package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * r5/officeexit: the pure-logic half of the way out of Death's office.
 *
 * <p>No cache is initialised here, so nothing can build a room: what is proved is that the exit
 * predicate is <b>fail-closed</b> - a character who owns no office can never make one of these locs
 * behave like a door, wherever they are standing and whatever option they send - and that the set of
 * ids the exit trusts is exactly the set the office already pins and re-hashes at startup. The
 * positive path (an encrypted Enter inside a real instance actually leaving the room) needs the real
 * cache and lives in {@code Native950DeathsOfficeAcceptance}.
 */
public class Native950OfficeExitTest {
    private EmbeddedChannel channel;
    private Player player;

    @Before public void setup() {
        channel = new EmbeddedChannel();
        player = Player.createNative950("office-exit", new WorldTile(3222, 3218, 0), channel);
        player.setActive(true);
    }

    @After public void cleanup() { channel.finishAndReleaseAll(); }

    private static WorldObject loc(int id) { return new WorldObject(id, 10, 0, 78, 85, 0); }

    // ------------------------------------------------------------------ fail-closed

    /**
     * THE RULE. These are real locs on the live map square 6,10 as well as in the copy, and the
     * authored ones must keep behaving exactly as they did. Ownership of a live office is the first
     * thing the predicate asks, before it looks at the id or the cache at all.
     */
    @Test public void noOfficeMeansNoDoor() {
        assertNull("this test requires a character who owns no instance", Native950Instances.of(player));
        for (int id : Native950DeathsOffice.EXIT_IDS)
            for (int option = 1; option <= 5; option++)
                assertFalse("id " + id + " option " + option,
                        Native950DeathsOffice.acceptsExit(player, loc(id), option));
    }

    @Test public void theArgumentsThemselvesAreGuarded() {
        assertFalse(Native950DeathsOffice.acceptsExit(null, loc(Native950DeathsOffice.WARS_PORTAL_ID), 1));
        assertFalse(Native950DeathsOffice.acceptsExit(player, null, 1));
        assertFalse(Native950DeathsOffice.acceptsExit(player, loc(Native950DeathsOffice.WARS_PORTAL_ID), 0));
        assertFalse(Native950DeathsOffice.acceptsExit(player, loc(Native950DeathsOffice.WARS_PORTAL_ID), 2));
    }

    /** An unclaimed click must refuse in words and move nobody, not throw and not teleport. */
    @Test public void useExitRefusesWhatAcceptsExitDidNotClaim() {
        WorldTile before = new WorldTile(player);
        String refusal = Native950DeathsOffice.useExit(player, loc(Native950DeathsOffice.WARS_PORTAL_ID));
        assertNotNull("an unclaimed doorway must be refused", refusal);
        assertNull(player.getNextWorldTile());
        assertTrue(player.matches(before));
    }

    /** leaveIfInside is the shared body of every exit, and it is safe to call at any time. */
    @Test public void leavingWithoutAnOfficeIsANoOp() {
        assertFalse(Native950DeathsOffice.leaveIfInside(player));
        assertNull(player.getNextWorldTile());
    }

    // ------------------------------------------------------------------ the trusted id set

    /**
     * Every id the exit trusts must be an id {@code verifyCacheBindings} re-hashes at startup.
     * Adding a fourth doorway without pinning it would let a cache change move a door the player's
     * only way out depends on, without anything noticing.
     */
    @Test public void everyExitIdIsPinned() throws Exception {
        Properties pins = new Properties();
        InputStream in = Native950DeathsOffice.class.getResourceAsStream("/native950/instancing-950.properties");
        assertNotNull("the office pin file must be on the classpath", in);
        try { pins.load(in); } finally { in.close(); }
        for (int id : Native950DeathsOffice.EXIT_IDS)
            assertNotNull("exit " + id + " is not pinned in instancing-950.properties",
                    pins.getProperty("object." + id));
    }

    /** The three doorways the office names, each exactly once. */
    @Test public void theExitSetIsTheThreeNamedDoorways() {
        Set<Integer> ids = new HashSet<Integer>();
        for (int id : Native950DeathsOffice.EXIT_IDS) assertTrue("duplicate exit id " + id, ids.add(id));
        assertEquals(3, ids.size());
        assertTrue(ids.contains(Native950DeathsOffice.WARS_PORTAL_ID));
        assertTrue(ids.contains(Native950DeathsOffice.CLOSURE_DOOR_ID));
        assertTrue(ids.contains(Native950DeathsOffice.DOOR_ID));
        assertFalse("the bank chest is furniture, not a way out",
                ids.contains(Native950DeathsOffice.BANK_CHEST_ID));
        assertFalse("the collection log is furniture, not a way out",
                ids.contains(Native950DeathsOffice.COLLECTION_LOG_ID));
        assertEquals("Enter", Native950DeathsOffice.EXIT_OPTION);
    }

    // ------------------------------------------------------------------ dying in the room

    /**
     * The office is a conversation room, not content that owns its own death placement, so a death
     * inside it resolves to the hub. Outside an instance the answer is unchanged, and Daemonheim -
     * which really does place its own deaths - still answers null.
     */
    @Test public void aDeathOutsideAnInstanceIsUnchangedAndDaemonheimStillOwnsItsOwn() {
        assertNull(Native950Instances.of(player));
        assertEquals(Native950Death.RESPAWN.getX(), Native950Death.respawnTile(player, null).getX());
        assertEquals(Native950Death.RESPAWN.getY(), Native950Death.respawnTile(player, null).getY());
        player.setLocation(Native950Dungeoneering.entry(0));
        assertNull("a Daemonheim chamber still places its own deaths",
                Native950Death.respawnTile(player, null));
        player.setLocation(new WorldTile(3222, 3218, 0));
    }
}
