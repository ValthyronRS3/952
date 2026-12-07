package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.util.List;

/**
 * BOSSAUTH vorago: a spinolyp in the water around the Kings' islet (the first pass left them out). Wiki Spinolyp (revid
 * 37143989): level 75, 1,000 LP, "Their ranged attacks can also cause poison, which starts at 68 life points. Their magic
 * attacks can drain prayer by 10 if they hit"; "Spinolyps will turn into level 15 suspicious water when dealt enough damage";
 * Dagannoth Kings/Strategies (37112626): "numerous spinolyps near the water in the chamber. These can attack the player with
 * weak magic and poisoned ranged attacks. In an instance, spinolyps appear as normal but tend to completely despawn after
 * 5-10 minutes have passed in the instance without leaving." Ability guide struct 30627: attack sequence 2868; "Spinyolps can
 * also dive and disappear into the water for a short time before re-emerging." Unpublished numbers (ranged max, attack
 * choice, range, dive threshold/duration) are APX-dk-spinolyp rows in attacks.tsv.
 */
final class Native950BDagannothKingSpinolyp implements Native950BossEncounter {
    static final Native950BossAttacks A = Native950BossAttacks.load(Native950BDagannothKings.KEY);
    /** The wiki's ten pins (Spinolyp LocLine, mapID 16) with the lair offset (+2664,+4424) that places the three Kings' pins. */
    static final int[][] PINS = {{2894, 2898, 4455}, {2894, 2900, 4435}, {2892, 2903, 4464}, {2894, 2906, 4432}, {2894, 2910, 4432},
            {2894, 2916, 4466}, {2892, 2919, 4466}, {2892, 2922, 4466}, {2896, 2929, 4462}, {2892, 2932, 4459}};
    final int id;
    boolean dived, hasDived, diveNext;
    long emergeAt = -1, despawnAt = -1;

    Native950BDagannothKingSpinolyp(int id) {
        if (id != 2892 && id != 2894 && id != 2896) throw new IllegalArgumentException("Not a spinolyp: " + id);
        this.id = id;
    }
    static int k(String name) { return A.constant(name); }

    /** Spinolyps live on water tiles (blocked floor): an authored stationary aquatic actor. */
    @Override public boolean allowsBlockedHome() { return true; }
    @Override public void attached(Native950BossFight f) {
        f.setDefences(Native950BossProfiles.defences(Native950BDagannothKings.KEY, id));
        f.setRespawn(Native950BossFight.Respawn.ENGINE);
        f.setNextAttack(f.random().between(1, 4));
        if (f.battle() != null && f.battle().instance() != null && despawnAt < 0)
            despawnAt = f.now() + f.random().between(k("spinolypDespawnMinTicks"), k("spinolypDespawnMaxTicks"));
    }
    /** Dive, re-emerge and the instance despawn run whether or not anyone is fighting. */
    @Override public boolean wantsIdleTicks(Native950BossFight f) { return true; }
    /** Stationary in the water. */
    @Override public boolean move(Native950BossFight f) { if (f.target() != null) f.face(f.target()); return true; }
    @Override public Player selectTarget(Native950BossFight f, List<Player> eligible, Player current, Native950BossFight.Threat threat) {
        int range = k("spinolypRange");
        if (current != null && eligible.contains(current) && reach(f, current, range)) return current;
        Player best = null;
        for (Player p : eligible) if (reach(f, p, range) && (best == null || f.distance(p) < f.distance(best))) best = p;
        return best;
    }
    private static boolean reach(Native950BossFight f, Player p, int range) { int d = f.distance(p); return d >= 0 && d <= range && f.lineOfSight(p, range); }
    @Override public boolean tick(Native950BossFight f) {
        if (despawnAt >= 0 && f.now() >= despawnAt) { despawnAt = -1; f.battle().remove(f.npc()); return false; }
        if (diveNext && !dived) dive(f);
        if (dived) {
            if (f.now() >= emergeAt) { dived = false; f.transform(id, true); f.setUntargetable(false); f.setNextAttack(2); }
            return false;
        }
        if (f.state() == Native950BossFight.State.DYING || f.state() == Native950BossFight.State.HIDDEN || f.now() < f.nextAttackTick()) return false;
        Player t = f.target();
        if (t == null || !reach(f, t, k("spinolypRange"))) return false;
        String attack = A.pick(f.random(), "spinolyp");
        f.setNextAttack(A.cooldownTicks(attack));
        f.face(t);
        Native950BDagannothKingFx.spinolyp(f);
        f.hitLater(t, A.attack(attack), A.telegraphTicks(attack));
        return false;
    }
    /** "turn into level 15 suspicious water when dealt enough damage": once per life, at or below the APPROXIMATED threshold. */
    @Override public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
        if (dived) { hit.setLifePoints(0); return; }
        double after = f.lifePoints() - hit.lifePoints();
        if (!hasDived && after > 0 && after * 100 <= (double) f.maxLifePoints() * k("spinolypDivePercent")) diveNext = true;
    }
    private void dive(Native950BossFight f) {
        diveNext = false; dived = true; hasDived = true;
        f.setUntargetable(true);
        f.transform(id - 1, true);
        emergeAt = f.now() + f.random().between(k("spinolypDiveMinTicks"), k("spinolypDiveMaxTicks"));
    }
    @Override public void died(Native950BossFight f, Player credited) { dived = false; diveNext = false; }
    @Override public void respawned(Native950BossFight f) { dived = false; hasDived = false; diveNext = false; f.setUntargetable(false); }
}
