package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/** Black Stone Dragon, current phase thresholds and attack order. See LIMITATIONS for timing/geometry. */
final class Native950LaboratoryDragon extends Native950LaboratoryBoss {
    final List<NPC> hands = new ArrayList<>();
    final Map<Player, Long> adrenalineDebuff = new IdentityHashMap<>();
    final List<Line> lines = new ArrayList<>();
    int phase, rotation, flights;
    boolean outraged;
    long busyUntil, spiralUntil, nextFlight;

    Native950LaboratoryDragon(Native950LaboratoryRun run) {
        super(run, 2, Native950BossAreas.rect(4880, 9004, 4945, 9064, 0));
    }

    void began() { phase = 1; rotation = flights = 0; outraged = false; busyUntil = spiralUntil = nextFlight = 0; say("start", f.target()); }

    /** BOSSAUTH elite: Transcript:Black stone dragon (rev 35271332) lines, overhead and chatbox; dropped when the attempt ends. */
    int say(String event, Player addressed) {
        final int g = generation;
        return Native950BossEliteDungeonsLines.speak(run.KEY, "black-stone-dragon", event, f, this::players, () -> started && !done && g == generation, addressed);
    }
    int sayLine(String event, int set) {
        final int g = generation;
        return Native950BossEliteDungeonsLines.speak(run.KEY, "black-stone-dragon", event, set, f, this::players, () -> started && !done && g == generation, null);
    }
    static int spiralTicks() { return Native950BossAttacks.load(Native950BDragonkinLaboratory.KEY).constant("spiralTicks"); }

    public void died(Native950BossFight fight, Player p) {
        boolean was = done; super.died(fight, p);
        if (!was && done) Native950BossEliteDungeonsLines.speak(run.KEY, "black-stone-dragon", "death", f, this::players, null, null); // "Thank...you."
    }

    final Map<String, Long> reacted = new HashMap<>();
    public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
        super.incoming(f, hit); if (!started) return;
        // BOSSAUTH elite: Transcript:Black stone dragon ability reactions ("Using Corruption Shot/Blast", "Using Rapid Fire", ...).
        if (!done) Native950BossEliteDungeonsLines.react(run.KEY, "black-stone-dragon", f, this::players, reacted, hit,
                Native950BossAttacks.load(run.KEY).constant("abilityLineCooldown"), "Corruption Shot|Corruption Blast", "abilityCorruption",
                "Smoke Tendrils", "abilitySmoke", "Rapid Fire", "abilityRapidFire", "Fury|Mutated Fury", "abilityFury", "Sever", "abilitySever");
        // BOSSAUTH elite: no 260k cap while a Shadowfire Spiral runs ("she won't phase until the attack is over should she fall
        // below 260,000 health, making it a perfect opportunity to deal additional damage well beyond the health cap").
        int floor = phase == 1 ? f.maxLifePoints() * 80 / 100 : phase == 3 && !outraged && f.now() >= spiralUntil ? f.maxLifePoints() * 40 / 100 : 0;
        if (floor > 0) hit.setLifePoints(Math.min(hit.lifePoints(), Math.max(0, f.lifePoints() - floor)));
    }

    void step() {
        if (phase == 1 && f.lifePoints() <= f.maxLifePoints()*80/100) { hands(); return; }
        if (phase == 3 && !outraged && f.now() >= spiralUntil && f.lifePoints() <= f.maxLifePoints()*40/100) { outrage(); return; }
        if (phase == 2 || phase == 4 || f.now() < busyUntil) return;
        f.face(f.target()); f.setNextAttack(4);
        int r = rotation++;
        if (phase == 1) {
            r %= 7;
            if (r == 3) shards();
            else if (r == 6) breath();
            else auto();
        } else {
            // BOSSAUTH elite: Strategies rev 37150811 - group: 3 autos, Spiral, 3 autos, Bomb, 3 autos, Breath, Shards (13 steps);
            // the solo section adds "3 auto-attacks, Shadow Anima Bomb" before repeating (17 steps).
            r %= run.bossTeams[2] == 1 ? 17 : 13;
            if (r == 3) spiral();
            else if (r == 7 || r == 16) bomb();
            else if (r == 11) breath();
            else if (r == 12) shards();
            else auto();
        }
    }

    void auto() {
        int style = f.distance(f.target()) <= 1 ? run.battle.random().between(0, 2) : run.battle.random().between(1, 2);
        Native950BossAttack.Type type = style == 0 ? Native950BossAttack.Type.MELEE : style == 1 ? Native950BossAttack.Type.RANGED : Native950BossAttack.Type.MAGIC;
        if (style == 0) f.hitLater(f.target(), run.attack("Black Stone Dragon bite", type, 0, Native950BossAttacks.load(run.KEY).constant("bsdMeleeMax")).build(), 1);
        else for (Player p : players()) {
            Native950BossAttack.Builder attack = run.attack("Black Stone Dragon " + (style == 1 ? "spikes" : "orbs"), type, 0, Native950BossAttacks.load(run.KEY).constant("bsdRangedMagicMax"));
            if (style == 2) attack.accuracy(Native950BossAttack.Accuracy.ALWAYS);
            f.hitLater(p, attack.build(), 1);
            // Every magic target creates its own splash, so grouped players receive overlapping hits.
            if (style == 2) for (Player q : players()) if (q != p && q.withinDistance(p, 1)) f.hitLater(q, attack.build(), 1);
        }
    }

    void breath() {
        Player p = f.target(); if (p == null) return;
        WorldTile at = new WorldTile(p);
        Native950EliteBossVisuals.play(f, Native950EliteBossVisuals.Role.DRAGONBREATH); // BOSSAUTH elite: guide 28046 (no game message on the wiki)
        busyUntil = f.now() + 4;
        later(3, "Black dragonbreath", () -> {
            for (Player q : players()) if (q.withinDistance(at, 1)) f.hit(q, run.attack("Black stone dragonbreath", Native950BossAttack.Type.MAGIC, 0, 2500)
                    .accuracy(Native950BossAttack.Accuracy.ALWAYS).build());
        });
    }

    void shards() {
        busyUntil = f.now() + 5;
        Native950EliteBossVisuals.play(f, Native950EliteBossVisuals.Role.SHARDS); // BOSSAUTH elite: guide 28047 (no game message on the wiki)
        for (Player p : players()) {
            WorldTile at = new WorldTile(p);
            later(3, "Gemstone shards", () -> {
                if (!players().contains(p) || !p.matches(at)) return;
                Native950BossFight.Result result = achievement.impact(p,3900,run.attack("Gemstone shards", Native950BossAttack.Type.MELEE, 5000, 5000)
                        .accuracy(Native950BossAttack.Accuracy.ALWAYS).build());
                if (result.applied() && !result.missed()) {
                    f.heal(result.lifePoints());
                    Native950Abilities.setAdrenaline(p, 0);
                    adrenalineDebuff.put(p, f.now() + 25); // 15 seconds, one game tick = 0.6 seconds.
                }
            });
        }
    }

    void hands() {
        phase = 2; rotation = 0; f.setInvulnerable(true);
        f.teleport(clearNear(run.tile(new WorldTile(4910, 9030, 0)), 5));
        int[][] positions = {{4905, 9025}, {4916, 9036}, {4905, 9036}, {4916, 9025}};
        for (int[] position : positions) {
            WorldTile at = clearNear(run.tile(new WorldTile(position[0], position[1], 0)), 1);
            NPC n = run.spawn(25663, run.source(at), new Hand());
            hands.add(n); adds.add(n);
        }
        achievement.hands(hands);
        say("hands", null);
    }

    void spiral() {
        // BOSSAUTH elite: "locked in place for 20 seconds while the Shadowfire Spiral mechanic is going on" (attacks.tsv
        // spiralTicks = 33); guide 28105 sequence. The former overhead "The shadows converge!" is not on the wiki.
        spiralUntil = f.now() + spiralTicks();
        busyUntil = spiralUntil;
        Native950EliteBossVisuals.play(f, Native950EliteBossVisuals.Role.SPIRAL);
    }

    void bomb() {
        busyUntil = f.now() + 6;
        // BOSSAUTH elite: "targeting a random section of the room" (group) / "the location is fairly random" (solo).
        WorldTile first = clearNear(run.tile(new WorldTile(4880 + run.battle.random().between(0, 65), 9004 + run.battle.random().between(0, 60), 0)), 1);
        WorldTile second = clearNear(new WorldTile(first.getX() + 6, first.getY(), 0), 1);
        say("bomb", null);
        later(3, "Shadow anima bomb first", () -> explode(first));
        later(5, "Shadow anima bomb second", () -> explode(second));
    }

    void explode(WorldTile at) {
        for (Player p : players()) if (p.withinDistance(at, 2)) f.hit(p,
                run.attack("Shadow anima bomb", Native950BossAttack.Type.TYPELESS, 0, 4000)
                        .hardness(Native950BossAttack.Hardness.HARD).build());
    }

    void outrage() {Native950EliteBossVisuals.play(f,Native950EliteBossVisuals.Role.OUTRAGE);
        outraged = true; phase = 4; flights = 0; nextFlight = f.now(); f.setInvulnerable(true);
        spiralUntil = 0;
    }

    void world() {
        super.world(); if (!started || done) return;
        adrenalineDebuff.keySet().removeIf(p -> !players().contains(p) || adrenalineDebuff.get(p) <= f.now());
        if (phase == 2 && hands.removeIf(n -> n.isDead() || n.hasFinished() || Native950BossBattle.of(n) != run.battle) && hands.isEmpty()) {
            phase = 3; rotation = 0; f.setInvulnerable(false); f.setNextAttack(4);
        }
        // BOSSAUTH elite: the small-hand lines now come with each hand slam (Hand.tick), not from a separate timer.
        if (spiralUntil > f.now()) {
            long duration = spiralTicks(), elapsed = duration - (spiralUntil - f.now());
            WorldTile centre = new WorldTile(f.npc().getX() + 2, f.npc().getY() + 2, 0);
            int radius = (int) Math.max(1, 10 - elapsed * 10 / duration);
            for (int arm = 0; arm < 4; arm++) {
                double angle = elapsed * .45 + arm * Math.PI / 2;
                WorldTile at = new WorldTile(centre.getX() + (int) Math.round(radius * Math.cos(angle)), centre.getY() + (int) Math.round(radius * Math.sin(angle)), 0);
                for (Player p : players()) if (p.matches(at)) achievement.impact(p,1552,run.attack("Shadowfire spiral", Native950BossAttack.Type.TYPELESS, 0, 4500).build());
            }
            if (f.now() % 3 == 0) f.heal(run.battle.random().between(600, 800));
            if (f.now() % 4 == 0) for (Player p : players()) f.hit(p, run.attack("Spiral magic", Native950BossAttack.Type.MAGIC, 0, 300).build());
        }
        if (phase == 4 && f.now() >= nextFlight) {
            List<Player> inRange = new ArrayList<>();
            for (Player p : players()) if (p.withinDistance(f.npc(), 25)) inRange.add(p);
            if (inRange.isEmpty()) {
                Player nearest = f.nearest(players());
                if (nearest != null) f.teleport(clearNear(new WorldTile(nearest.getX() - 2, nearest.getY() - 2, 0), 5));
                nextFlight = f.now() + 4;
            } else {
                for (Player p : inRange) {
                    WorldTile from = new WorldTile(f.npc().getX() + 2, f.npc().getY() + 2, 0);
                    shadowline(from, new WorldTile(p));
                    if (flights > 0) shadowline(clearNear(new WorldTile(p.getX() - 8, p.getY() + 6, 0), 1), new WorldTile(p));
                }
                // BOSSAUTH elite: one "Flying rampage" line per landing for the first six, none for the seventh, and
                // "SHOW ME THE LIGHT!" on the eighth (Strategies: "After the sixth phrase ... fly around two more times").
                int landing = ++flights;
                if (landing <= 6) sayLine("rampage", landing - 1);
                if (landing == 8) { phase = 3; rotation = 3; f.setInvulnerable(false); f.setNextAttack(1); say("light", null); }
                else {
                    WorldTile target = clearNear(run.tile(new WorldTile(4890 + run.battle.random().between(0, 38), 9012 + run.battle.random().between(0, 38), 0)), 5);
                    f.teleport(target); nextFlight = f.now() + 12;
                }
            }
        }
        for (Line line : new ArrayList<>(lines)) {
            if (f.now() > line.expires) { lines.remove(line); continue; }
            WorldTile at = line.next();
            if (!arena(f).contains(at)) { lines.remove(line); continue; }
            int max = phase == 2 ? 3000 : 4500;
            for (Player p : players()) if (p.matches(at)){achievement.impact(p,line.shadowfire?1552:3899,run.attack("Shadow hand line", Native950BossAttack.Type.TYPELESS, 0, max).build());}
        }
    }

    void line(WorldTile from, WorldTile to) { lines.add(new Line(from, to, f.now() + 20)); }
    void shadowline(WorldTile from, WorldTile to) { lines.add(new Line(from, to, f.now() + 20,true)); }
    int adrenalineGain(Player p, int amount) { return adrenalineDebuff.getOrDefault(p, 0L) > f.now() ? amount / 2 : amount; }
    void cleared() { hands.clear(); lines.clear(); adrenalineDebuff.clear(); spiralUntil = 0; phase = 0; }

    final class Hand implements Native950BossEncounter {
        Native950LaboratoryDragon owner(){return Native950LaboratoryDragon.this;}
        public void attached(Native950BossFight hand) { hand.setRespawn(Native950BossFight.Respawn.NEVER); hand.setDefences(Native950BossProfiles.defences(run.KEY, 25663)); }
        public Native950BossAreas.Area arena(Native950BossFight hand) { return Native950LaboratoryDragon.this.arena(f); }
        public boolean move(Native950BossFight hand) { return true; }
        long slamAt;
        public void died(Native950BossFight hand,Player credited){achievement.handDied(hand);
            // BOSSAUTH elite: Transcript "Hands destroyed" (one of four quotes) and "All hands destroyed".
            int alive = 0;
            for (NPC n : hands) if (n != hand.npc() && !n.isDead() && !n.hasFinished() && Native950BossBattle.of(n) == run.battle) alive++;
            say(alive > 0 ? "handDestroyed" : "allHands", null);
        }
        public boolean tick(Native950BossFight hand) {
            Player t = hand.target();
            if (t == null || hand.now() < hand.nextAttackTick()) return false;
            // BOSSAUTH elite: "The black hands attack with melee against anyone standing next to them, but not diagonally"
            // (infobox max_melee 0 = the solo section's "negligible melee attacks"), at the infobox speed 4.
            Native950BossProfiles.Row row = Native950BossProfiles.row(run.KEY, 25663);
            if (t.getPlane() == hand.npc().getPlane() && Math.abs(t.getX() - hand.npc().getX()) + Math.abs(t.getY() - hand.npc().getY()) == 1) {
                hand.setNextAttack(row.speedTicks);
                hand.hit(t, run.attack("Black hand melee", Native950BossAttack.Type.MELEE, 0, row.maxLifePoints[0]).build());
                return false;
            }
            if (hand.now() < slamAt) return false;
            slamAt = hand.now() + 6; hand.setNextAttack(6);
            hand.hitLater(t, run.attack("Black hand shadow projectile", Native950BossAttack.Type.MAGIC, 0, 5500)
                    .accuracy(Native950BossAttack.Accuracy.ALWAYS).build(), 3);
            // "These attacks are always accompanied by the dragon shaking and sending shadow energy to nearby hands, which emits a
            // line of smaller shadow hands" - "They are 1x1 and path in a line to a point past the player's current location".
            line(new WorldTile(hand.npc()), new WorldTile(t));
            return false;
        }
    }

    static final class Line {
        final WorldTile from;
        final double dx, dy;
        final long expires;
        final boolean shadowfire;
        int step;
        Line(WorldTile from, WorldTile to, long expires) {
            this(from,to,expires,false);
        }
        Line(WorldTile from,WorldTile to,long expires,boolean shadowfire){
            this.from = new WorldTile(from); this.expires = expires;this.shadowfire=shadowfire;
            int distance = Math.max(1, Math.max(Math.abs(to.getX() - from.getX()), Math.abs(to.getY() - from.getY())));
            dx = (to.getX() - from.getX()) / (double) distance; dy = (to.getY() - from.getY()) / (double) distance;
        }
        WorldTile next() { step++; return new WorldTile(from.getX() + (int) Math.round(dx * step), from.getY() + (int) Math.round(dy * step), from.getPlane()); }
    }
}
