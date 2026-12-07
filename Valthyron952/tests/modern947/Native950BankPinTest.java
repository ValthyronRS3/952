package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.*;
import static org.junit.Assert.*;

/** BIG8P2 bankui: Bank PIN rules (wiki "Bank PIN") and the tag 101 / tag 102 encodings, on a temporary player. */
public class Native950BankPinTest {
    private EmbeddedChannel channel; private Player p; private final long[] now = {1_800_000_000_000L};
    private java.util.function.LongSupplier saved;

    @Before public void setup() {
        channel = new EmbeddedChannel(); p = Player.createNative950("pin-test", new WorldTile(3222, 3222, 0), channel); p.setActive(true);
        saved = Native950BankPin.clock; Native950BankPin.clock = () -> now[0];
    }
    @After public void close() { Native950BankPin.clock = saved; channel.finishAndReleaseAll(); }

    @Test public void forbiddenPinsFollowTheWiki() {
        assertNotNull(Native950BankPin.invalidNewPin(new int[]{4, 4, 4, 4}));
        assertNotNull(Native950BankPin.invalidNewPin(new int[]{3, 4, 5, 6}));
        assertNotNull(Native950BankPin.invalidNewPin(new int[]{8, 7, 6, 5}));
        assertNotNull(Native950BankPin.invalidNewPin(new int[]{1, 2, 3}));
        assertNull(Native950BankPin.invalidNewPin(new int[]{1, 3, 5, 7}));
        assertNull(Native950BankPin.invalidNewPin(new int[]{0, 0, 1, 0}));
    }

    @Test public void aNewPinWaitsForTheRecoveryDelayThenLocksTheBank() {
        assertFalse(Native950BankPin.locked(p));
        assertNull(Native950BankPin.set(p, new int[]{2, 4, 6, 8}));
        assertEquals(Native950BankPin.PENDING_SET, Native950BankPin.status(p));
        assertFalse("A pending PIN does not lock the bank", Native950BankPin.locked(p));
        now[0] += 7 * Native950BankPin.DAY - 1;
        assertFalse(Native950BankPin.locked(p));
        now[0] += 2;
        assertTrue(Native950BankPin.locked(p));
        assertEquals(Native950BankPin.ACTIVE, Native950BankPin.status(p));
        assertNull(Native950BankPin.attempt(p, new int[]{2, 4, 6, 8}));
        assertFalse(Native950BankPin.locked(p));
    }

    @Test public void lockoutsAreTenSecondsFifteenSecondsThenTenMinutes() {
        Native950BankPin.State s = Native950BankPin.state(p); s.status = Native950BankPin.ACTIVE; s.pin = 1357; Native950BankPin.save(p, s);
        int[] wrong = {9, 9, 9, 1};
        assertNotNull(Native950BankPin.attempt(p, wrong)); assertEquals(0, Native950BankPin.lockout(p));
        assertNotNull(Native950BankPin.attempt(p, wrong)); assertEquals(10 * Native950BankPin.SECOND, Native950BankPin.lockout(p));
        assertNotNull("Locked out even with the right PIN", Native950BankPin.attempt(p, new int[]{1, 3, 5, 7}));
        now[0] += 10 * Native950BankPin.SECOND;
        assertNotNull(Native950BankPin.attempt(p, wrong)); assertEquals(15 * Native950BankPin.SECOND, Native950BankPin.lockout(p));
        now[0] += 15 * Native950BankPin.SECOND;
        assertNotNull(Native950BankPin.attempt(p, wrong)); assertEquals(10 * Native950BankPin.MINUTE, Native950BankPin.lockout(p));
        now[0] += 10 * Native950BankPin.MINUTE;
        assertNull(Native950BankPin.attempt(p, new int[]{1, 3, 5, 7}));
        assertEquals(0, Native950BankPin.state(p).failures);
    }

    @Test public void theLogoutGraceIsTenMinutesAndTheSessionLimitSixHours() {
        Native950BankPin.State s = Native950BankPin.state(p); s.status = Native950BankPin.ACTIVE; s.pin = 1357; Native950BankPin.save(p, s);
        assertNull(Native950BankPin.attempt(p, new int[]{1, 3, 5, 7}));
        Native950BankPin.forgetSession(p); now[0] += 10 * Native950BankPin.MINUTE;
        assertFalse(Native950BankPin.locked(p));
        Native950BankPin.forgetSession(p); now[0] += Native950BankPin.MINUTE;
        assertTrue(Native950BankPin.locked(p));
        assertNull(Native950BankPin.attempt(p, new int[]{1, 3, 5, 7}));
        now[0] += 6 * Native950BankPin.HOUR - 1; assertFalse(Native950BankPin.locked(p));
        now[0] += 1; assertTrue(Native950BankPin.locked(p));
    }

    @Test public void deletionAndRecoveryDelay() {
        Native950BankPin.State s = Native950BankPin.state(p); s.status = Native950BankPin.ACTIVE; s.pin = 1357; Native950BankPin.save(p, s);
        assertEquals(3, Native950BankPin.toggleDelay(p));
        assertEquals(1, Native950BankPin.varc(p));
        assertNull(Native950BankPin.requestDeletion(p));
        assertEquals(2, Native950BankPin.varc(p));
        assertNotNull("Already pending", Native950BankPin.requestDeletion(p));
        assertNull(Native950BankPin.cancelPending(p)); assertEquals(Native950BankPin.ACTIVE, Native950BankPin.status(p));
        assertNull(Native950BankPin.requestDeletion(p));
        now[0] += 3 * Native950BankPin.DAY;
        assertEquals(Native950BankPin.NONE, Native950BankPin.status(p));
        assertFalse(Native950BankPin.locked(p));
        assertEquals(0, Native950BankPin.varc(p));
    }

    @Test public void tag101RoundTripsAndRejectsGarbage() {
        Native950BankPin.State s = Native950BankPin.state(p); s.status = Native950BankPin.PENDING_DELETE; s.pin = 42; s.delayDays = 3;
        s.effectiveAt = 123; s.failures = 2; s.lockedUntil = 456; s.unlockedAt = 789; s.heartbeat = 1011;
        Native950BankPin.State back = Native950BankPin.decode(Native950BankPin.encode(s));
        assertEquals(Native950BankPin.PENDING_DELETE, back.status); assertEquals(42, back.pin); assertEquals(3, back.delayDays);
        assertEquals(123, back.effectiveAt); assertEquals(2, back.failures); assertEquals(456, back.lockedUntil); assertEquals(1011, back.heartbeat);
        assertEquals(Native950BankPin.NONE, Native950BankPin.decode(new byte[]{1, 2, 3}).status);
        byte[] bad = Native950BankPin.encode(s); bad[4] = 5; // byte 4 is the delay: 5 days is not a setting
        assertEquals(Native950BankPin.NONE, Native950BankPin.decode(bad).status);
        assertNull("No PIN, defaults: nothing to save", Native950BankPin.encode(new Native950BankPin.State()));
    }

    @Test public void familiarPresetTag102RoundTrips() {
        Native950BankFamiliarPreset.State s = new Native950BankFamiliarPreset.State();
        s.saved = true; s.enabled = 1 | 1 << 17; s.rows.add(new com.rs.game.item.Item(1511, 1)); s.rows.add(new com.rs.game.item.Item(995, 25));
        Native950BankFamiliarPreset.write(p, s);
        Native950BankFamiliarPreset.State back = Native950BankFamiliarPreset.read(p);
        assertTrue(back.saved); assertEquals(s.enabled, back.enabled); assertEquals(2, back.rows.size()); assertEquals(25, back.rows.get(1).getAmount());
        assertTrue(Native950BankFamiliarPreset.enabled(p, 0)); assertTrue(Native950BankFamiliarPreset.enabled(p, 17)); assertFalse(Native950BankFamiliarPreset.enabled(p, 1));
        Native950BankFamiliarPreset.toggle(p, 0); assertFalse(Native950BankFamiliarPreset.enabled(p, 0));
        Native950FeatureState.put(p, Native950BankFamiliarPreset.TAG, new byte[]{1, 1, 0, 0, 0, 0, 9});
        assertFalse("A truncated tag reads as no preset", Native950BankFamiliarPreset.read(p).saved);
    }
}
