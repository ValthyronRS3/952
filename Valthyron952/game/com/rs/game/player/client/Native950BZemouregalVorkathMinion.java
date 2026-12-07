package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.List;

/**
 * Zemouregal's undead (Strategies rev 37180371, Minions and Places of power): combat minions attack Zemouregal's target with
 * their profile style; ghost healers "heal Vorkath for 1,000 health every few ticks"; empowering zombies walk to Vorkath and
 * raise his power on contact; skeletal shielders stand by Vorkath (each cuts his damage taken by 25 %, applied in Vorkath's
 * incoming); the undead giant of a place of power calls its guards onto whoever damages it ("within a 25-tile radius").
 */
final class Native950BZemouregalVorkathMinion implements Native950BossEncounter {
    enum Role { COMBAT, HEALER, ZOMBIE, SHIELDER, GIANT, GUARD, HORDE }

    final Native950BZemouregalVorkathFight fight;
    final Role role;
    final Native950BZemouregalVorkathFight.Place place;
    int players = 1;
    long siphonUntil, nextHeal;
    boolean struck;
    /** HORDE: the wall tile it marches on (instance coordinates). */
    com.rs.game.WorldTile goal;

    Native950BZemouregalVorkathMinion(Native950BZemouregalVorkathFight fight, Role role, Native950BZemouregalVorkathFight.Place place) {
        this.fight = fight; this.role = role; this.place = place;
    }

    public void attached(Native950BossFight f) {
        f.setDefences(Native950BossProfiles.defences(Native950BZemouregalVorkath.KEY, f.npc().getId()));
        f.setRespawn(Native950BossFight.Respawn.NEVER);
        if (role == Role.GIANT || role == Role.GUARD) f.setProfile(fight.scaled(f.npc().getId(), 1), false);
        if (role == Role.HORDE) f.npc().setRun(false);
        nextHeal = f.now() + fight.c("healerCadenceTicks");
    }

    public boolean aggressive(Native950BossFight f) { return role == Role.COMBAT || role == Role.HEALER || role == Role.SHIELDER; }
    public boolean wantsIdleTicks(Native950BossFight f) { return role == Role.HORDE; }

    public Player selectTarget(Native950BossFight f, List<Player> eligible, Player current, Native950BossFight.Threat threat) {
        if (role == Role.GIANT || role == Role.GUARD || role == Role.HORDE) return current != null ? current : Native950BossEncounter.super.selectTarget(f, eligible, current, threat);
        // "while being able to attack any player in the arena, will generally prioritise whoever Zemouregal is focused on"
        Native950BossFight z = fight.zemouregal == null ? null : fight.battle.fight(fight.zemouregal);
        List<Player> arena = fight.arenaPlayers();
        if (z != null && z.target() != null && arena.contains(z.target())) return z.target();
        if (current != null && arena.contains(current)) return current;
        return arena.isEmpty() ? null : f.nearest(arena);
    }

    public boolean move(Native950BossFight f) {
        NPC v = fight.vorkath;
        if (role == Role.HORDE) {
            // "these undead are attackable and will aggro players if struck"; otherwise they march on the walls.
            if (struck || goal == null) return false;
            if (Math.max(Math.abs(f.npc().getX() - goal.getX()), Math.abs(f.npc().getY() - goal.getY())) <= 1) { fight.battle.remove(f.npc()); return true; }
            if (!f.npc().hasWalkSteps()) route(f.npc(), goal);
            return true;
        }
        if (role == Role.ZOMBIE && fight.vorkathPresent()) {
            if (Native950BZemouregalVorkathZemouregal.gap(f.npc(), v) <= 1) {
                // "If an empowered zombie reaches Vorkath, it will increase its power level by 25% (50% in hard mode)"
                fight.boostPower(fight.hard() ? fight.c("zombieBoostHard") : fight.c("zombieBoost"));
                fight.event("empowered");
                fight.battle.remove(f.npc());
            } else if (!f.npc().hasWalkSteps()) route(f.npc(), new com.rs.game.WorldTile(v.getX() + 2, v.getY() + 2, v.getPlane()));
            return true;
        }
        if (role == Role.SHIELDER || role == Role.HEALER) return true;   // "always spawn around Vorkath"
        if (role == Role.COMBAT && f.now() < siphonUntil && !struck && fight.zemouregal != null) {
            if (Native950BZemouregalVorkathZemouregal.gap(f.npc(), fight.zemouregal) > 1 && !f.npc().hasWalkSteps())
                route(f.npc(), new com.rs.game.WorldTile(fight.zemouregal));
            return true;
        }
        return false;
    }

    /** Walks along a real route (as close as the ground allows) rather than a straight line that stops at the first obstacle. */
    static void route(NPC npc, com.rs.game.WorldTile goal) {
        int count = com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER, npc.getX(), npc.getY(), npc.getPlane(), Math.max(1, npc.getSize()),
                new com.rs.game.route.strategy.FixedTileStrategy(goal.getX(), goal.getY()), true);
        if (count <= 0) return;
        int[] xs = com.rs.game.route.RouteFinder.getLastPathBufferX(), ys = com.rs.game.route.RouteFinder.getLastPathBufferY();
        for (int step = count - 1; step >= 0; step--) if (!npc.addWalkSteps(xs[step], ys[step], 25, true)) break;
    }

    public boolean tick(Native950BossFight f) {
        if (role == Role.HEALER && fight.vorkathPresent() && f.now() >= nextHeal) {
            nextHeal = f.now() + fight.c("healerCadenceTicks");
            f.heal(fight.vorkath, fight.c("healerHeal"));   // "does not scale accordingly to group size"
            fight.event("heal");
        }
        if (role == Role.ZOMBIE) return false;
        // "During the duration of the ability, combat minions will temporarily stop attacking unless struck."
        if (role == Role.COMBAT && f.now() < siphonUntil && !struck) return false;
        if (f.now() >= siphonUntil && role != Role.HORDE) struck = false;
        return f.target() != null;
    }

    public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
        if (hit.source() != null) { struck = true; if (role == Role.HORDE) f.aggress(hit.source()); }
        if (role == Role.GIANT && hit.source() != null && place != null) {
            int radius = fight.c("giantAggroRadius");
            for (NPC guard : place.guards) {
                Native950BossFight gf = fight.battle.fight(guard);
                if (gf == null || guard.isDead() || guard.hasFinished()) continue;
                if (Math.max(Math.abs(guard.getX() - f.npc().getX()), Math.abs(guard.getY() - f.npc().getY())) <= radius && gf.target() == null) {
                    gf.setTarget(hit.source());
                    gf.aggress(hit.source());
                }
            }
        }
    }

    public void died(Native950BossFight f, Player credited) { }   // BOSSAUTH citadel: no invented "giant falls" message
}
