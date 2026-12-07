package com.rs.game.player.client;

import com.rs.game.Hit;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * BOSSES foundation (C0, complete): the display kind of a boss hit (FOUNDATION 2.5 "Hit display", reviews E14/F4).
 *
 * <p>The damage chain marks every hitsplat it queues for a boss hit with its display kind; {@code Native950Hits.from}
 * (data-presentation, R-H) admits a marked hit with the hitmark bound for its kind, while REGULAR_DAMAGE from other
 * content (Agility, implings, Retribution, recoil, quests) stays refused. The table is keyed by the {@link Hit}
 * object's identity (never {@code equals}) and cleared at the start of the next world tick's H23
 * ({@code Native950BossHooks.worldTick}), after the frames that carried the hit were written.
 */
final class Native950BossHitDisplay {
    enum Kind { MELEE, RANGED, MAGIC, NECROMANCY, CONJURE, TYPELESS, POISON, HEAL, CRITICAL, BLOCKED, DODGED, CONJURE_DURATION, IMMUNE /* BOSSAUTH citadel: the "Immune" hitsplat */, MINING_CRITICAL, MINING_ROCKERTUNITY /* SKILLS15 mining: hitmarks 243 "Critical swing!" / 239 "x%1 damage!" */ }

    private static final Map<Hit, Kind> MARKS = new IdentityHashMap<Hit, Kind>();

    private Native950BossHitDisplay() { }

    /** Marks one queued hit with its display kind (identity). */
    static synchronized void mark(Hit hit, Kind kind) {
        if (hit == null || kind == null) throw new IllegalArgumentException("A boss hit mark needs a hit and a kind");
        MARKS.put(hit, kind);
    }

    /** Cache496 is a duration notification, with raw seconds rather than engine HP units. */
    static void conjureDuration(com.rs.game.player.Player owner,com.rs.game.npc.NPC spirit,int seconds){
        if(owner==null||spirit==null||seconds<=0||seconds>32767)throw new IllegalArgumentException("Invalid conjure duration display");
        Hit hit=new Hit(owner,seconds,Hit.HitLook.REGULAR_DAMAGE,0);
        mark(hit,Kind.CONJURE_DURATION);spirit.getNextHits().add(hit);
    }

    /** The kind this exact hit object was marked with this tick, or null for every unmarked hit. */
    static synchronized Kind kind(Hit hit) { return hit == null || MARKS.isEmpty() ? null : MARKS.get(hit); }

    /** How many hits are marked (tests, audits). */
    static synchronized int size() { return MARKS.size(); }

    /** H23: forget the previous tick's marks. */
    static synchronized void clear() { if (!MARKS.isEmpty()) MARKS.clear(); }

    /** The display kind that follows an attack type (a typeless hit shows the typeless kind). */
    static Kind of(Native950BossAttack.Type type) {
        if (type == null) throw new IllegalArgumentException("null attack type");
        switch (type) {
            case MELEE: return Kind.MELEE;
            case RANGED: return Kind.RANGED;
            case MAGIC: return Kind.MAGIC;
            case NECROMANCY: return Kind.NECROMANCY;
            default: return Kind.TYPELESS;
        }
    }
}
