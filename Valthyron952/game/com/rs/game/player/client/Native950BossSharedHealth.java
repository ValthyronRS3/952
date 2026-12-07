package com.rs.game.player.client;

import com.rs.game.npc.NPC;

import java.util.List;

/**
 * BOSSES foundation (C0 skeleton; combat-mechanics fills): one health pool shared by N battle NPCs (FOUNDATION 2.7 -
 * Twin Furies, Dagannoth-style shared pools where a dossier cites one). A hit on any member reduces the pool and sets
 * every member's HP (each queues a hitbar; only the struck member shows a splat); pool death = {@code lethal}/{@code died}
 * on the member struck last; DoT poison is excluded from the pool where the dossier cites that rule (wiki "Poison").
 *
 * <p><b>C0 behaviour.</b> FOUNDATION section 2 fixes no signature for this class; C0 declares the minimal provisional
 * shape below (the stream may add overloads). {@link #pool} throws "combat-mechanics not landed"; {@link #of} answers null
 * (no NPC shares a pool).
 */
final class Native950BossSharedHealth {
    private Native950BossSharedHealth() { }

    /** Creates a pool of {@code lifePoints} LP over {@code members} of one battle. */
    static Native950BossSharedHealth pool(Native950BossBattle battle, int lifePoints, NPC... members) {
        throw new IllegalStateException("combat-mechanics not landed: Native950BossSharedHealth.pool");
    }

    /** The pool an NPC belongs to, or null. */
    static Native950BossSharedHealth of(NPC npc) { return null; }

    int lifePoints() { throw new IllegalStateException("combat-mechanics not landed"); }
    int maxLifePoints() { throw new IllegalStateException("combat-mechanics not landed"); }
    List<NPC> members() { throw new IllegalStateException("combat-mechanics not landed"); }
    /** Exclude DoT poison from the pool (dossier citation required). */
    void excludePoison(boolean on) { throw new IllegalStateException("combat-mechanics not landed"); }
}
