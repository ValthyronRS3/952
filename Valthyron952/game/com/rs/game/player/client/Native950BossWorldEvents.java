package com.rs.game.player.client;

import com.rs.game.WorldTile;

import java.util.List;
import java.util.function.Consumer;

/**
 * BOSSES foundation (C0 skeleton; the world-event-scheduler wave-6 pre-step fills; API fixed now, FOUNDATION 2.26):
 * scheduled world boss events (Demon Flash Mob, if its dossier confirms it is still live; DECISIONS #3).
 *
 * <p><b>C0 behaviour.</b> {@link #register}, {@link #next} and {@link #nextStartMillis} throw
 * "world-event-scheduler not landed". {@link Event} is a plain mutable description.
 */
final class Native950BossWorldEvents {
    static final class Event {
        List<WorldTile> locations;
        int intervalMinutes, warningMinutes;
        Consumer<WorldTile> spawn;
    }

    private Native950BossWorldEvents() { }
    private static IllegalStateException notLanded(String key) { return new IllegalStateException("world-event-scheduler not landed: " + key); }

    static void register(String key, Event e) { throw notLanded(key); }
    static WorldTile next(String key) { throw notLanded(key); }
    static long nextStartMillis(String key) { throw notLanded(key); }
}
