package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.List;

/**
 * BOSSES10 zamorak: encounters of Zamorak's adds. Wiki: {@code Chaos witch channeler} rev 37141364 (six level-143
 * channellers before the fight, level-147 witches in Infernus), {@code Chaos Demon} rev 37141366 (walks to the portal,
 * doubles its life points and fixates when it escapes; "Provoke Immune"), {@code Lifeweaver} rev 37141368 / {@code
 * Protector} rev 37141370 (Coven hex; they do not attack players), {@code Rune (The Zamorakian Undercity)} rev 37141371.
 *
 * <p>LIMIT: the witches' abilities (Impact/Asphyxiate/Omnipower openers, adrenaline = enrage/10) are not native NPC
 * behaviour; they use their wiki profile auto-attacks.
 */
final class Native950BZamorakAdds {
    private Native950BZamorakAdds() { }

    /** A level-143 channeller standing on its pad before the fight. */
    static final class Channeller implements Native950BossEncounter {
        final Native950BZamorakFight z;
        Channeller(Native950BZamorakFight z) { this.z = z; }
        public void attached(Native950BossFight f) {
            f.setRespawn(Native950BossFight.Respawn.NEVER);
            f.setDefences(Native950BossProfiles.defences(Native950BZamorakRules.KEY, f.npc().getId()));
        }
        public boolean move(Native950BossFight f) { if (f.target() != null) f.face(f.target()); return true; }   // "stand at each of the pads"
        public Player selectTarget(Native950BossFight f, List<Player> eligible, Player current, Native950BossFight.Threat threat) {
            if (current != null && z.inCrater(current) && f.distance(current) <= 16) return current;
            Player best = null;
            for (Player p : eligible) if (z.inCrater(p) && f.distance(p) <= 16 && (best == null || f.distance(p) < f.distance(best))) best = p;
            return best;
        }
        public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
            hit.setLifePoints(z.mech.outgoing(hit.source(), hit.lifePoints(), false));
            if (hit.lifePoints() > 0 && f.npc().getNextAnimation() == null) Native950BZamorakVisuals.channellerBlock(f);   // BOSSES10-VIS: 18292 (struct 14938 p2917)
        }
        public void died(Native950BossFight f, Player credited) { z.channellerDied(f.npc()); }
    }

    /** The level-147 channeler Zamorak calls into Infernus at each threshold. */
    static final class Witch implements Native950BossEncounter {
        final Native950BZamorakFight z;
        Witch(Native950BZamorakFight z) { this.z = z; }
        public void attached(Native950BossFight f) {
            f.setRespawn(Native950BossFight.Respawn.NEVER);
            f.setDefences(Native950BossProfiles.defences(Native950BZamorakRules.KEY, f.npc().getId()));
        }
        public Player selectTarget(Native950BossFight f, List<Player> eligible, Player current, Native950BossFight.Threat threat) {
            if (current != null && z.inInfernus(current)) return current;
            Player best = null;
            for (Player p : eligible) if (z.inInfernus(p) && (best == null || f.distance(p) < f.distance(best))) best = p;
            return best;
        }
        public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) { hit.setLifePoints(z.mech.outgoing(hit.source(), hit.lifePoints(), false)); }
        public void died(Native950BossFight f, Player credited) { z.mech.witchDied(f.npc()); }
    }

    /** A Chaos Demon: in Infernus it walks to the portal; in the crater it fixates on one player. */
    static final class Demon implements Native950BossEncounter {
        final Native950BZamorakFight z;
        final boolean infernus;
        Player fixated;
        int hits;
        long nextSwing;
        boolean escaped;
        Demon(Native950BZamorakFight z, boolean infernus, Player fixated) { this.z = z; this.infernus = infernus; this.fixated = fixated; }
        public void attached(Native950BossFight f) {
            f.setRespawn(Native950BossFight.Respawn.NEVER);
            f.setDefences(Native950BossProfiles.defences(Native950BZamorakRules.KEY, f.npc().getId()));
            f.setRun(!infernus || z.enrage >= z.c("enrageDemonRun"));   // "capable of running regardless of enrage" outside the Tomb
            if (!infernus && fixated != null && z.live(fixated)) f.aggress(fixated);
            f.faceTile(z.tile(Native950BZamorakArena.INFERNUS_PORTAL));
        }
        public boolean wantsIdleTicks(Native950BossFight f) { return true; }
        public boolean aggressive(Native950BossFight f) { return !infernus; }
        public boolean provokable(Native950BossFight f, Player p) { return false; }   // "Provoke Immune"
        public Player selectTarget(Native950BossFight f, List<Player> eligible, Player current, Native950BossFight.Threat threat) {
            if (infernus) return null;
            if (fixated == null || !z.live(fixated) || !eligible.contains(fixated)) fixated = eligible.isEmpty() ? null : f.randomOf(eligible);
            return fixated;
        }
        public boolean move(Native950BossFight f) {
            if (!infernus) return false;
            NPC n = f.npc();
            if (n.isDead() || n.isFrozen() || n.isStunned() || escaped) return true;
            WorldTile portal = z.tile(Native950BZamorakArena.INFERNUS_PORTAL);
            if (Native950BZamorakArena.chebyshev(n, portal) <= 1) { escaped = true; z.mech.demonEscaped(n); return true; }
            boolean shuffle = z.enrage < z.c("enrageDemonWalk");   // "shuffle (half a tile)" below 500 %
            if (!shuffle || (z.now() & 1) == 0) n.addWalkSteps(portal.getX(), portal.getY(), 1, true);
            return true;
        }
        public boolean tick(Native950BossFight f) {
            if (infernus) return false;
            Player t = f.target();
            if (t == null || f.now() < nextSwing || f.npc().isStunned() || !f.inMelee(t)) return false;
            nextSwing = f.now() + f.profile().attackSpeed;
            double growth = 1 + z.c("demonGrowthPercent") * hits++ / 100.0;   // "Each consequtive hit will make the demons stronger."
            final double scale = Native950BZamorakRules.damageScale(z.mode, z.enrage) * growth;
            Native950BZamorakVisuals.demonAttack(f);   // BOSSES10-VIS: 34824 (demon rig skeleton 5183)
            f.hit(t, Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Chaos Demon claw")
                .lifePoints((l, r) -> r.between(0, 2212) * scale * z.mech.taken(l.target())).oversized().build());
            return false;
        }
        public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
            hit.setLifePoints(z.mech.outgoing(hit.source(), hit.lifePoints(), false));
            if (hit.lifePoints() > 0 && f.npc().getNextAnimation() == null) Native950BZamorakVisuals.demonBlock(f);   // BOSSES10-VIS: 34823
        }
        public void died(Native950BossFight f, Player credited) { Native950BZamorakVisuals.demonDeath(f); z.mech.demonDied(f.npc()); }   // BOSSES10-VIS: 34828 + 7661
    }

    /** Lifeweaver (heals Zamorak) or Protector (-25 % damage): they head for Zamorak once a player is in minimap range. */
    static final class Coven implements Native950BossEncounter {
        final Native950BZamorakFight z;
        final boolean protector;
        boolean woken;
        Coven(Native950BZamorakFight z, boolean protector) { this.z = z; this.protector = protector; }
        public void attached(Native950BossFight f) {
            f.setRespawn(Native950BossFight.Respawn.NEVER);
            f.setDefences(Native950BossProfiles.defences(Native950BZamorakRules.KEY, f.npc().getId()));
            woken = protector;   // the Protector "will immediately rush to Zamorak"
        }
        public boolean wantsIdleTicks(Native950BossFight f) { return true; }
        public boolean aggressive(Native950BossFight f) { return false; }
        public Player selectTarget(Native950BossFight f, List<Player> eligible, Player current, Native950BossFight.Threat threat) { return null; }
        public boolean move(Native950BossFight f) {
            NPC n = f.npc();
            if (!woken) for (Player p : z.crater()) if (f.distance(p) <= 20) woken = true;   // "mini-map range" (APPROXIMATED 20 tiles)
            if (!woken || n.isFrozen() || n.isStunned() || n.isDead()) return true;
            WorldTile home = z.tile(Native950BZamorakArena.BOSS_HOME);
            if (Native950BZamorakArena.toFootprint(n, home, 5) > 2) n.addWalkSteps(home.getX() + 2, home.getY() - 1, 2, true);
            return true;
        }
        public boolean tick(Native950BossFight f) { return false; }   // "She does not attack players."
        public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) { hit.setLifePoints(z.mech.outgoing(hit.source(), hit.lifePoints(), false)); }
    }

    /** A phase-7 rune: disrupting it (0 LP) never kills it - it revives with more life points. */
    static final class Rune implements Native950BossEncounter {
        final Native950BZamorakFight z;
        final int index;
        Rune(Native950BZamorakFight z, int index) { this.z = z; this.index = index; }
        public void attached(Native950BossFight f) {
            f.setRespawn(Native950BossFight.Respawn.NEVER);
            f.setDefences(Native950BossProfiles.defences(Native950BZamorakRules.KEY, f.npc().getId()));
            f.graphic(Native950BZamorakArena.SYMBOL_LOOP[index]);
        }
        public boolean wantsIdleTicks(Native950BossFight f) { return true; }
        public boolean aggressive(Native950BossFight f) { return false; }
        public Player selectTarget(Native950BossFight f, List<Player> eligible, Player current, Native950BossFight.Threat threat) { return null; }
        public boolean move(Native950BossFight f) { if ((z.now() % 8) == index) f.graphic(Native950BZamorakArena.SYMBOL_LOOP[index]); return true; }
        public boolean tick(Native950BossFight f) { return false; }
        public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) { hit.setLifePoints(z.mech.outgoing(hit.source(), hit.lifePoints(), false)); }
        public int lethal(Native950BossFight f, Native950BossFight.Incoming hit) { z.mech.runeDisrupted(index); return 1; }
    }
}
