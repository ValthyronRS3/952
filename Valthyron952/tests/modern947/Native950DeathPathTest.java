package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.controllers.Controller;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Round 4: the death policy point, and the first-death gate that had no door.
 *
 * <p>Every assertion here is about the DECISION, not the room: no cache is initialised, so
 * {@code Native950DeathsOffice.onRespawn} returns at its {@code Cache.isFlatReadOnly()} guard and
 * the office itself is proved by {@code Native950DeathPathAcceptance}. What is proved here is that
 * the right deaths ask for it, that the gates in front of it are consulted in the ledger's own
 * order, and that the request is consumed exactly once.
 */
public class Native950DeathPathTest {
    /** Native950Death.commit reads the wall clock, so the free-death window is set against it. */
    private static final long HOURS_100 = 100L * 60 * 60 * 1000;
    private EmbeddedChannel channel;
    private Player player;

    @Before public void setup() {
        channel = new EmbeddedChannel();
        player = Player.createNative950("death-path", new WorldTile(3222, 3218, 0), channel);
        player.setActive(true);
        player.setCreationDate(com.rs.utils.Utils.currentTimeMillis() - HOURS_100);
        List<Native950ItemCatalog.Entry> types = new ArrayList<Native950ItemCatalog.Entry>();
        types.add(new Native950ItemCatalog.Entry(995, "Coins", true, new String[]{"Add to pouch"}));
        for (int id = 100; id < 140; id++)
            types.add(new Native950ItemCatalog.Entry(id, "Test item " + id, false, new String[]{"Wear"}, -1, 0));
        Native950ItemCatalog catalog = new Native950ItemCatalog(types);
        Native950Skilling.attach(player, new Native950Containers(player, catalog));
        Native950DeathLedger.binding(player, true);
    }

    @After public void cleanup() { channel.finishAndReleaseAll(); }

    // ------------------------------------------------------------------ the gate that had no door

    /**
     * THE DEFECT. A durable character who has never met Death is owed the tutorial; before round 4
     * nothing ever asked, so the warning was never heard and every death stayed a first death.
     */
    @Test public void aDurableUnwarnedCharacterIsOwedDeathsTutorial() {
        assertFalse(Native950DeathLedger.warned(player));
        assertTrue(Native950DeathPolicy.owesFirstDeathWarning(player));
        assertTrue(Native950Death.owesOffice(player));
    }

    @Test public void acknowledgingClosesTheTutorialForGood() {
        Native950DeathLedger.acknowledge(player);
        assertTrue(Native950DeathLedger.warned(player));
        assertFalse(Native950DeathPolicy.owesFirstDeathWarning(player));
        assertFalse(Native950Death.owesOffice(player));
    }

    /** The 72-hour window sits AFTER the warning in the ledger's order, so it cannot hide the tutorial. */
    @Test public void aBrandNewCharactersFirstDeathStillOwesTheTutorial() {
        player.setCreationDate(com.rs.utils.Utils.currentTimeMillis());
        assertTrue(Native950DeathPolicy.owesFirstDeathWarning(player));
        Native950DeathLedger.acknowledge(player);
        assertFalse(Native950DeathPolicy.owesFirstDeathWarning(player));
    }

    /** A session with no durable store cannot persist the acknowledgement, so it must not ask. */
    @Test public void aSessionThatCannotSaveIsNeverOwedTheTutorial() {
        Native950DeathLedger.binding(player, false);
        assertFalse(Native950DeathPolicy.owesFirstDeathWarning(player));
        assertFalse(Native950Death.owesOffice(player));
    }

    /** A death made safe by content BEFORE the warning gate is that content's death, not the tutorial. */
    @Test public void contentSafeDeathsAreNotTheTutorial() {
        Native950FeatureState.put(player, Native950Tutorial.FEATURE_TAG, new byte[]{1, 1, 0, 0});
        assertFalse("the guided tutorial", Native950DeathPolicy.owesFirstDeathWarning(player));
        Native950FeatureState.put(player, Native950Tutorial.FEATURE_TAG, null);

        player.setLocation(Native950Dungeoneering.entry(0));
        assertFalse("a Daemonheim chamber", Native950DeathPolicy.owesFirstDeathWarning(player));
        player.setLocation(new WorldTile(3222, 3218, 0));

        player.getControlerManager().startControler(new SafeController());
        assertFalse("a safe-death controller", Native950DeathPolicy.owesFirstDeathWarning(player));
        player.getControlerManager().forceStop();

        player.getTemporaryAttributtes().put("safedeath", Boolean.TRUE);
        assertFalse("the legacy safedeath attribute", Native950DeathPolicy.owesFirstDeathWarning(player));
        player.getTemporaryAttributtes().remove("safedeath");

        assertTrue("nothing else is safe any more", Native950DeathPolicy.owesFirstDeathWarning(player));
    }

    @Test public void aRepairNeedingLedgerIsNotOwedTheTutorial() {
        Native950FeatureState.put(player, Native950DeathLedger.TAG, new byte[]{9, 9, 9, 9});
        assertFalse(Native950DeathPolicy.owesFirstDeathWarning(player));
        assertFalse(Native950Death.owesOffice(player));
    }

    // ------------------------------------------------------------------ wealth risked

    /**
     * r6 vitals (live defect D6): this test used to pin the defect - "held rows owe the office". Wiki
     * "Death (mechanic)": the office is for a death where wealth was RISKED; "Spawning": "If they are
     * carrying items that must be paid for to save, they are sent to Death's office". Rows an EARLIER
     * death left do not make this death one; only this death's own escrow (or the first-death
     * tutorial) does.
     */
    @Test public void onlyThisDeathsEscrowOwesTheOfficeNotRowsHeldFromEarlierDeaths() {
        Native950DeathLedger.acknowledge(player);
        assertFalse(Native950Death.owesOffice(player));
        Native950FeatureState.put(player, Native950DeathLedger.TAG, Native950DeathLedger.encode(
                new Native950DeathLedger.State(true, java.util.Collections.singletonList(
                        new Native950DeathLedger.Row(100, 1, 500)))));
        assertFalse("an earlier death's row is not wealth risked now", Native950Death.owesOffice(player));
        assertFalse(Native950Death.owesOffice(player, 0));
        assertTrue("this death escrowed a stack", Native950Death.owesOffice(player, 1));
    }

    // ------------------------------------------------------------------ the one policy point

    @Test public void commitRecordsTheOfficeAndRespawnedConsumesItExactlyOnce() {
        player.getInventory().items.set(0, new Item(100, 1));
        String outcome = Native950Death.commit(player, false);
        assertTrue("the first death keeps everything: " + outcome, outcome.contains("Speak to Death"));
        assertTrue(Native950Death.officePending(player));
        Native950Death.respawned(player);
        assertFalse("a second respawn must not reopen the office", Native950Death.officePending(player));
        Native950Death.respawned(player);
        assertFalse(Native950Death.officePending(player));
    }

    /**
     * A controller-declared safe death is not a death for policy purposes: it keeps everything and
     * must not drag the character to Death. {@code Player.sendDeath} consumes the "safedeath"
     * attribute before its task runs, so the flag has to travel as the argument.
     */
    @Test public void aDeclaredSafeDeathNeverAsksForTheOffice() {
        player.getInventory().items.set(0, new Item(100, 1));
        assertEquals(Native950DeathPolicy.SAFE_AREA, Native950Death.commit(player, true));
        assertFalse(Native950Death.officePending(player));
        assertEquals(1, player.getInventory().items.getUsedSlots());
    }

    @Test public void aStaleOfficeRequestIsClearedByTheNextDeath() {
        Native950Death.commit(player, false);
        assertTrue(Native950Death.officePending(player));
        Native950DeathLedger.acknowledge(player);
        // Nothing carried, warning heard: no wealth risked, so this death owes nothing and must
        // clear the earlier request rather than inherit it.
        assertFalse(Native950Death.commit(player, false).isEmpty());
        assertFalse(Native950Death.officePending(player));
    }

    // ------------------------------------------------------------------ where they wake up

    /** r6 vitals (D7): wiki "Spawning", Lumbridge, x=3221 y=3219 (was 3217,3258). */
    @Test public void theRespawnHubIsLumbridgeUnlessAControllerNamesATile() {
        assertEquals(3221, Native950Death.respawnTile(player, null).getX());
        assertEquals(3219, Native950Death.respawnTile(player, null).getY());
        assertEquals(0, Native950Death.respawnTile(player, null).getPlane());
        WorldTile outside = new WorldTile(1198, 6499, 0);
        assertEquals(1198, Native950Death.respawnTile(player, outside).getX());
        assertEquals(6499, Native950Death.respawnTile(player, outside).getY());
    }

    /**
     * Content that places its own deaths keeps them. Player.sendDeath moved a native character
     * nowhere before round 4, so sending a Daemonheim death to Lumbridge would be a new defect,
     * not a fix.
     */
    @Test public void contentThatOwnsItsDeathPlacementIsNotEjectedToTheHub() {
        player.setLocation(Native950Dungeoneering.entry(0));
        assertNull(Native950Death.respawnTile(player, null));
        // A controller that names a tile still wins, even inside that content.
        assertEquals(1198, Native950Death.respawnTile(player, new WorldTile(1198, 6499, 0)).getX());
        player.setLocation(new WorldTile(3222, 3218, 0));
        assertNotNull(Native950Death.respawnTile(player, null));
    }

    /** The shared constant really is the tile the native combat path has always used. */
    @Test public void bothPathsRecoverOnTheSameTile() {
        WorldTile melee = Native950MeleeCombat.respawnTile();
        assertEquals(Native950Death.RESPAWN.getX(), melee.getX());
        assertEquals(Native950Death.RESPAWN.getY(), melee.getY());
        assertEquals(Native950Death.RESPAWN.getPlane(), melee.getPlane());
        assertNotSame("the shared tile must never be handed out for mutation", Native950Death.RESPAWN, melee);
    }

    private static final class SafeController extends Controller implements Native950DeathPolicy.SafeDeath {
        @Override public void start() { }
        @Override public boolean login() { return false; }
        @Override public boolean logout() { return false; }
    }
}
