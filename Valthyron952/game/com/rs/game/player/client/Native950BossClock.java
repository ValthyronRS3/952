package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.utils.Utils;

/**
 * BOSSES foundation (C0, complete): the one boss clock (FOUNDATION 1.4 R1, 2.2, review E22).
 *
 * <p>Every boss timer - pending hits, DoTs, player statuses, the battle timeline, respawn speed, instance expiry,
 * {@code fight.nextAttackTick} - is on {@link #now()}: {@code World.currentTime}, which {@code Native950World.run}
 * advances by one per world tick (C/Native950World.java:1277), also while the world is empty, and which the test seam
 * {@code tickForTest} advances the same way. The combat owner's private {@code tick} keeps driving only the ordinary
 * profile swing timers.
 *
 * <p>Wall time is never read for game logic. {@link #utcMillis()} ({@code Utils.currentTimeMillis()}, which the
 * acceptance kit moves as a 600 ms virtual clock per tick) exists ONLY for the wiki's date-based rotations (Vorago
 * weekly, Araxxor paths, Rise of the Six daily; FOUNDATION 2.26).
 */
final class Native950BossClock {
    /** One game tick in seconds (wiki "Game tick": 0.6 seconds). */
    static final double TICK_SECONDS = 0.6D;

    private Native950BossClock() { }

    /** The boss clock: {@code World.currentTime}, +1 per world tick. */
    static long now() { return World.currentTime; }

    /** UTC milliseconds ({@code Utils.currentTimeMillis()}); ONLY for wiki date rotations. */
    static long utcMillis() { return Utils.currentTimeMillis(); }

    /**
     * Wiki seconds to ticks: {@code Math.round(seconds / 0.6)}. {@code attacks.tsv} and status durations use it
     * (FOUNDATION 2.2); e.g. 1.8 s = 3 ticks, 72 s = 120 ticks, 50 s = 83 ticks, 27 s = 45 ticks.
     *
     * @throws IllegalArgumentException for a negative, non-finite or out-of-range duration
     */
    static int ticks(double seconds) {
        if (!(seconds >= 0.0D) || Double.isInfinite(seconds))
            throw new IllegalArgumentException("A boss duration must be a finite, non-negative number of seconds: " + seconds);
        long ticks = Math.round(seconds / TICK_SECONDS);
        if (ticks > Integer.MAX_VALUE) throw new IllegalArgumentException("Boss duration too long: " + seconds + " s");
        return (int) ticks;
    }
}
