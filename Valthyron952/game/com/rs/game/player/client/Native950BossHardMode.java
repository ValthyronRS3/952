package com.rs.game.player.client;

import com.rs.game.player.Player;

import java.util.function.Predicate;

/**
 * BOSSES foundation (C0 skeleton; instances fills): hard mode (FOUNDATION 2.11). A hard-mode battle
 * ({@code setHardMode(true)} before the first spawn) spawns HM forms and uses HM profiles/attacks/drops, HM pet
 * denominators and HM KC (tag 40); solo-only specs refuse a second member.
 *
 * <p><b>C0 behaviour.</b> {@link #registerUnlock} throws "instances not landed" (a rule silently dropped would look
 * registered); {@link #available} answers false; {@link #form} reads the identity's {@code hardMode.<id>=<hmId>} map
 * (pure data, -1 when none).
 */
final class Native950BossHardMode {
    private Native950BossHardMode() { }

    /** E.g. Vorago: all six rotations mauled. */
    static void registerUnlock(String key, Predicate<Player> rule) { throw new IllegalStateException("instances not landed: hard-mode unlock of " + key); }
    /** Unlock rule + spec.hardMode allowed. */
    static boolean available(Player p, String key) { return false; }
    /** Identity {@code hardMode.<id>=<hmId>}; -1 when the key or the mapping is absent. */
    static int form(String key, int normalNpcId) {
        Native950BossKey identity = Native950BossKey.of(key);
        return identity == null ? -1 : identity.hardModeForm(normalNpcId);
    }
}
