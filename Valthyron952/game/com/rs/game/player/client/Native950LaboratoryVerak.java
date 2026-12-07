package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/** Current Wiki rotation and damage; unpublished delays and egg positions are provisional. */
final class Native950LaboratoryVerak extends Native950LaboratoryBoss {
    final List<NPC> spires = new ArrayList<>();
    final List<Energy> energies = new ArrayList<>();
    final Map<Player, Energy> carried = new IdentityHashMap<>();
    final List<Native950BossObjects.Handle> eggs = new ArrayList<>();
    NPC vortex;
    WorldTile vortexOrigin;
    long busyUntil, vortexStarts, vortexEnds;
    int autos, special;

    Native950LaboratoryVerak(Native950LaboratoryRun run) {
        super(run, 1, Native950BossAreas.rect(5104, 9009, 5148, 9049, 0));
    }

    /** BOSSAUTH elite: Transcript:Verak Lith (rev 36581824), overhead and chatbox. */
    int say(String event) {
        final int g = generation;
        return Native950BossEliteDungeonsLines.speak(run.KEY, "verak-lith", event, f, this::players, () -> started && !done && g == generation, null);
    }
    public void died(Native950BossFight fight, Player p) {
        boolean was = done; super.died(fight, p);
        if (!was && done) Native950BossEliteDungeonsLines.speak(run.KEY, "verak-lith", "death", f, this::players, null, null);
    }

    void began() {
        autos = special = 0;
        busyUntil = 0;
        say("start");
        int[][] positions = {{5113, 9020}, {5137, 9019}, {5139, 9038}};
        for (int i = 0; i < positions.length; i++) {
            WorldTile at = clearNear(run.tile(new WorldTile(positions[i][0], positions[i][1], 0)), 1);
            eggs.add(run.battle.placeObject(111769 + i, 10, 0, run.source(at), 0));
        }
    }

    void step() {
        if (f.now() < busyUntil || !spires.isEmpty()) return;
        f.face(f.target());
        f.setNextAttack(Native950BossProfiles.row(run.KEY, 25656).speedTicks); // BOSSAUTH elite: infobox "speed = 6" (was 4)
        if (autos++ < 4) {
            if (f.distance(f.target()) <= 2) {
                f.hitLater(f.target(), run.attack("Verak Lith bite", Native950BossAttack.Type.MELEE, 0, Native950BossAttacks.load(run.KEY).constant("verakAutoMax")).build(), 1);
            } else {
                for (Player p : players()) f.hitLater(p, run.attack("Verak Lith fireball", Native950BossAttack.Type.MAGIC, 0, Native950BossAttacks.load(run.KEY).constant("verakAutoMax")).build(), 1);
            }
            return;
        }
        autos = 0;
        int next = special++ % 8;
        if ((next & 1) == 0) spires();
        else if (next == 1 || next == 5) elements();
        else if (next == 3) dive(f.target());
        else vortex(f.target());
    }

    void spires() {
        for (Player p : players()) p.sendMessage("Verak Lith slams his tail against the ground, and the earth shakes beneath your feet!");
        busyUntil = f.now() + 5;
        for (Player p : players()) {
            WorldTile at = clearNear(new WorldTile(p.getX() + 1, p.getY(), p.getPlane()), 1);
            NPC n = run.spawn(25657, run.source(at), new Passive());
            adds.add(n);
            spires.add(n);
            f.hitLater(p, run.attack("Magma spire", Native950BossAttack.Type.MELEE, 0, 2500)
                    .accuracy(Native950BossAttack.Accuracy.ALWAYS).build(), 2);
        }
        f.setInvulnerable(!spires.isEmpty());
    }

    void elements() {
        busyUntil = f.now() + 8;
        for (Player p : players()) {
            int type = run.battle.random().between(0, 2);
            String name = new String[]{"poison", "shock", "ice"}[type];
            p.sendMessage("Verak Lith's " + name + " energy ricochets off you and launches into the air!");
            f.hit(p, run.attack("Ricochet energy", Native950BossAttack.Type.TYPELESS, 0, 2000).build());
            WorldTile at = clearNear(new WorldTile(p.getX() + 2, p.getY(), p.getPlane()), 1);
            Energy energy=new Energy(type, at, f.now() + 8);energies.add(energy);achievement.created(energy);
        }
    }

    void take(Player p, Energy energy) {
        if (!started||done||energy==null||carried.containsKey(p)||!players().contains(p)||f.now()>=energy.expires||!p.withinDistance(energy.tile,1)||!energies.remove(energy)) return;
        energy.expires = f.now() + 12;
        carried.put(p, energy);
        achievement.absorbed(energy);
        p.sendMessage("You absorb Verak Lith's " + new String[]{"poison", "shock", "ice"}[energy.type] + " energy and feel it building up inside you. Find something to disperse it quickly!");
    }

    boolean accepts(WorldObject object, int option) {
        if (!started || done || option != 2) return false;
        for (Native950BossObjects.Handle egg : eggs) if (egg.object().getId() == object.getId() && egg.object().matches(object)) return true;
        return false;
    }

    void deposit(Player p, WorldObject egg) {
        if(p==null||egg==null||!accepts(egg,2)||!players().contains(p)||!p.withinDistance(egg,2))return;
        Energy energy = carried.get(p);
        if (energy == null) { p.sendMessage("You are not carrying elemental energy."); return; }
        if(f.now()>=energy.expires)return;
        if (energy.type == egg.getId() - 111769) {
            p.sendMessage("The egg cannot absorb energy of its own element!");
            return;
        }
        carried.remove(p);
        achievement.dispersed(energy);
        p.sendMessage("The egg absorbs the elemental energy.");
    }

    void dive(Player p) {
        if (p == null) return;
        busyUntil = f.now() + 8;
        p.sendMessage("A black dragon is dive bombing you! Watch out!");
        later(4, "Dive target lock", () -> {
            WorldTile target = new WorldTile(p);
            later(2, "Black dragon dive bomb", () -> {
                for (Player q : players()) if (q.withinDistance(target, 1)) {
                    achievement.impact(q,3892,run.attack("Black dragon dive bomb", Native950BossAttack.Type.MAGIC, 0, 6500)
                            .accuracy(Native950BossAttack.Accuracy.ALWAYS).build());
                    // The exact direct-line damage is unpublished; the same published upper bound is provisional.
                    if (q.getX() == target.getX()) f.hit(q, run.attack("Black dragon flight path", Native950BossAttack.Type.TYPELESS, 0, 6500).build());
                }
            });
        });
    }

    void vortex(Player p) {
        if (p == null) return;
        if (vortex != null) run.battle.remove(vortex);
        say("vortex"); // BOSSAUTH elite: transcript text "...from your bone."
        vortexOrigin = clearNear(new WorldTile(p), 1);
        vortex = run.battle.place(25661, run.source(vortexOrigin));
        adds.add(vortex);
        vortexStarts = f.now() + 5;
        vortexEnds = f.now() + 30;
        busyUntil = f.now() + 8;
    }

    void world() {
        super.world();
        if (!started || done) return;
        if (spires.removeIf(n -> n.isDead() || n.hasFinished() || Native950BossBattle.of(n) != run.battle) && spires.isEmpty()) {
            f.setInvulnerable(false);
            f.setNextAttack(4);
        }
        for (Energy energy : new ArrayList<>(energies)) {
            Player pickup = null;
            for (Player p : players()) if (!carried.containsKey(p) && p.withinDistance(energy.tile, 1)) { pickup = p; break; }
            if (pickup != null&&f.now()<energy.expires) take(pickup, energy);
            else if (f.now() >= energy.expires) {
                energies.remove(energy);
                for (Player p : players()) f.hit(p, run.attack("Unclaimed elemental energy", Native950BossAttack.Type.TYPELESS, 3900, 3900).build());
            }
        }
        for (Player p : new ArrayList<>(carried.keySet())) {
            if (!players().contains(p)) carried.remove(p);
            else if (f.now() >= carried.get(p).expires) {
                carried.remove(p);
                f.hit(p, run.attack("Undispersed elemental energy", Native950BossAttack.Type.TYPELESS, 9000, 9000).build());
            }
        }
        if (vortex != null) {
            if (f.now() >= vortexEnds) { run.battle.remove(vortex); vortex = null; }
            else if (f.now() >= vortexStarts) {
                if (f.now() % 2 == 0) {
                    WorldTile next = new WorldTile(vortexOrigin.getX() + run.battle.random().between(-3, 4), vortexOrigin.getY() + run.battle.random().between(-3, 4), 0);
                    if (arena(f).contains(next) && Native950BossAreas.floorFree(next, 1)) vortex.setNextWorldTile(next);
                }
                for (Player p : players()) if (p.withinDistance(vortex, 1)) achievement.impact(p,3893,run.attack("Flame vortex", Native950BossAttack.Type.TYPELESS, 0, 3100).build());
            }
        }
    }

    void cleared() {
        spires.clear(); energies.clear(); carried.clear();
        for (Native950BossObjects.Handle egg : eggs) egg.remove();
        eggs.clear(); vortex = null; vortexOrigin = null;
    }

    static final class Energy {
        final int type;
        final WorldTile tile;
        long expires;
        Energy(int type, WorldTile tile, long expires) { this.type = type; this.tile = tile; this.expires = expires; }
    }
}
