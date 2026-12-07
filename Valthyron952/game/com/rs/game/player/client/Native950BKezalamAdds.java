package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;

/** BOSSES10 kezalam: the Moonstone Obelisks, volatile scarab akhs and moonstone shards of Kezalam's arena. */
final class Native950BKezalamAdds {
    private Native950BKezalamAdds() { }

    static void sickness(Native950BossFight.Incoming hit) {
        if (Native950BKezalamSanctum.sick(hit.source()))
            hit.setLifePoints(hit.lifePoints() * (100 - Native950BKezalamEncounter.A.constant("sicknessPercent")) / 100.0);
    }

    /**
     * Moonstone Obelisk (rev 37144580): "They are immune to all damage outside the mechanic" - hittable for 0 (Invoke Death
     * can be applied before the fight, Strategies "Arena") until Kezalam siphons from them.
     */
    static final class Obelisk implements Native950BossEncounter {
        final Native950BKezalamEncounter kezalam; final int index;
        Obelisk(Native950BKezalamEncounter kezalam, int index) { this.kezalam = kezalam; this.index = index; }
        public boolean allowsBlockedHome() { return true; }   // the obelisk base tile is blocked in the map (floor decoration 130532)
        public void attached(Native950BossFight f) {
            f.setRespawn(Native950BossFight.Respawn.NEVER);
            f.setInvulnerable(true);
        }
        public boolean aggressive(Native950BossFight f) { return false; }
        public boolean move(Native950BossFight f) { return true; }
        public boolean tick(Native950BossFight f) { return false; }
        public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) { sickness(hit); }
        public void died(Native950BossFight f, Player credited) { kezalam.obeliskDestroyed(index); }
    }

    /**
     * Volatile scarab akh (rev 37143227): "immune to damage unless hit with a stun beforehand"; charges for 50 ticks (hard
     * mode 25) starting 2 ticks after it spawns, then explodes for every player in the arena ("not proximity-based").
     */
    static final class Scarab implements Native950BossEncounter {
        final Native950BKezalamEncounter kezalam;
        Native950BossFight fight;
        long spawned;
        boolean susceptible, exploded, winding;
        Scarab(Native950BKezalamEncounter kezalam) { this.kezalam = kezalam; }
        public void attached(Native950BossFight f) {
            fight = f; spawned = f.now();
            f.setRespawn(Native950BossFight.Respawn.NEVER);
        }
        public boolean aggressive(Native950BossFight f) { return false; }
        public boolean move(Native950BossFight f) { return true; }   // movement unpublished; the explosion reaches the whole arena anyway
        long explodesAt() { return spawned + Native950BKezalamEncounter.A.constant("scarabDelayTicks") + kezalam.scarabChargeTicks(); }
        public boolean tick(Native950BossFight f) {
            if (exploded || f.npc().isDead() || f.npc().hasFinished()) return false;
            // BOSSAUTH sanctum: "2 ticks after spawning, they will start to charge a blue bar" - the charge on headbar 49 (INFERRED)
            long charging = spawned + Native950BKezalamEncounter.A.constant("scarabDelayTicks");
            if (f.now() >= charging) Native950BossPresentation.bar(f.npc(), Native950BKezalamEncounter.CHARGE_BAR, (int) Math.min(255, (f.now() - charging) * 255 / Math.max(1, kezalam.scarabChargeTicks())));
            // BOSSES10-VIS kezalam: the explosion sequence (visuals.tsv scarab.explode, 52 cycles) leads into the blast.
            int explode = Native950BKezalamVisuals.id("scarab.explode");
            if (explode >= 0 && !winding && f.now() >= explodesAt() - Native950BKezalamVisuals.ticks(explode)) { winding = true; f.animate(explode); }
            if (f.now() < explodesAt()) return false;
            exploded = true;
            // The charge bar above the scarab is a LIMIT (bars refused until the boss HUD lands).
            for (Player p : kezalam.arenaPlayers()) kezalam.hit(f, p, "Scarab explosion");
            kezalam.scarabs.remove(f.npc());
            f.battle().remove(f.npc());
            return false;
        }
        public void statusApplied(Native950BossFight f, Player source, Native950BossFight.StatusKind kind, int ticks) {
            if (kind != Native950BossFight.StatusKind.STUN || susceptible) return;
            susceptible = true;
            // Transcript:Kezalam, the Wanderer rev 36477222 ("Unstable Scarabs attack").
            if (source != null) source.sendMessage("Stunning the Volatile scarab akh has made it susceptible to damage.");
        }
        public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
            if (!susceptible) { hit.setLifePoints(0); return; }
            sickness(hit);
            // BOSSES10-VIS kezalam: a damaging hit plays the scarab's block (visuals.tsv scarab.block; battle NPCs get no
            // profile block sequence from the combat owner). A killing hit's death sequence replaces it on the same tick.
            if (hit.lifePoints() > 0 && !winding) Native950BKezalamVisuals.animate(f, "scarab.block");
        }
        public void died(Native950BossFight f, Player credited) { kezalam.scarabs.remove(f.npc()); }
    }

    /** Moonstone shards (rev 37144579): block their square, never retaliate ("would retaliate" fix, 5 Aug 2024). */
    static final class Shard implements Native950BossEncounter {
        final Native950BKezalamEncounter kezalam; final WorldTile source;
        Shard(Native950BKezalamEncounter kezalam, WorldTile source) { this.kezalam = kezalam; this.source = new WorldTile(source); }
        public void attached(Native950BossFight f) {
            f.setRespawn(Native950BossFight.Respawn.NEVER);
            f.setBlocksTiles(true);   // "NPCs that block game squares"
        }
        public boolean aggressive(Native950BossFight f) { return false; }
        public boolean move(Native950BossFight f) { return true; }
        public boolean tick(Native950BossFight f) { return false; }
        public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) { sickness(hit); }
        public void died(Native950BossFight f, Player credited) { kezalam.shardGone(source, f.npc()); }
    }
}
