package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/**
 * Kerapac hard-mode phase 4 ("Echoes of Kerapac" / "Player clones", Strategies 37174287; Echo of Kerapac 37142857; Player
 * clone 37143925; Kerapac's Fury 36255476): three echoes (28076) north, west and south, one player clone per echo for every
 * player present (28073/28074/28075, visible only to their owner), Kerapac invulnerable until all three are restrained, and
 * the Fury stacks: +25 for Kerapac and the echoes per dead clone, +50 for Kerapac and the unrestrained echoes per restrained
 * echo, +25 for Kerapac once all three are restrained.
 */
final class Native950BKerapacTimeThreads {
    static final Native950BossAttacks A = Native950BKerapacMechanics.A;
    static final int ECHO = 28076, CLONE_BASE = 28073;
    /** North, west, south echo tiles and their clone rows (source; APPROXIMATED - "each echo in the north, west and southern sections"). */
    static final int[][] ECHO_AT = {{350, 173}, {337, 159}, {350, 145}};
    static final int[][] CLONE_AT = {{349, 169}, {341, 158}, {349, 149}};
    static final int[][] CLONE_STEP = {{1, 0}, {0, 1}, {1, 0}};

    final Native950BKerapacEncounter e;
    final EchoFight[] echoes = new EchoFight[3];
    final List<Clone> clones = new ArrayList<Clone>();
    /** The clone (echo index) each player last entered; absent = not "in sync". */
    final Map<Player, Integer> entered = new IdentityHashMap<Player, Integer>();
    int restrained;

    Native950BKerapacTimeThreads(Native950BKerapacEncounter e) { this.e = e; }

    void start(List<Player> players) {
        for (int i = 0; i < 3; i++) {
            echoes[i] = new EchoFight(i);
            e.battle.spawn(ECHO, new WorldTile(ECHO_AT[i][0], ECHO_AT[i][1], 0), echoes[i]);
        }
        int slot = 0;
        for (Player p : players) {
            for (int i = 0; i < 3; i++) {
                int x = CLONE_AT[i][0] + CLONE_STEP[i][0] * slot, y = CLONE_AT[i][1] + CLONE_STEP[i][1] * slot;
                int[] at = e.freeNear(x, y, 1);
                Clone c = new Clone(i, p);
                clones.add(c);
                c.npc = e.battle.spawn(CLONE_BASE + i, new WorldTile(at[0], at[1], 0), c);
                e.module.ownClone(c.npc, p);
            }
            slot++;
        }
    }
    boolean kerapacVulnerable() { return restrained >= 3; }
    boolean synced(Player p) { return entered.containsKey(p); }

    /** "Enter time thread": swap life points with the clone and snap to its position. */
    boolean enter(Player p, NPC npc) {
        Clone c = clone(npc);
        if (c == null || c.owner != p || c.dead || npc.isDead() || npc.hasFinished()) return false;
        int player = p.getHitpoints(), clone = npc.getHitpoints();
        npc.setHitpoints(Math.max(1, player));
        p.setHitpoints(Math.max(1, clone));
        entered.put(p, c.index);
        e.achievementThread.add(p);
        Native950BossFight cf = e.battle.fight(npc);
        if (cf != null) cf.relocate(p, new WorldTile(npc), Native950BossFight.Relocate.TELEPORT);
        return true;
    }
    Clone clone(NPC npc) { for (Clone c : clones) if (c.npc == npc) return c; return null; }
    void forget(Player p) { entered.remove(p); }

    void addFury(int stacks, boolean kerapac, EchoFight except) {
        if (kerapac) e.fury += stacks;
        for (EchoFight f : echoes) if (f != null && f != except && !f.restrained) f.fury += stacks;
    }
    void cloneKilled(Clone c) {
        c.dead = true;
        addFury(A.constant("furyCloneKilled"), true, null);
        EchoFight owner = echoes[c.index];
        if (owner != null && !owner.restrained && owner.berserkAfter < 0) owner.berserkAfter = 1; // "one more auto-attack before attacking everyone"
    }
    void echoRestrained(EchoFight f) {
        f.restrained = true;
        restrained++;
        addFury(A.constant("furyEchoRestrained"), true, f);
        for (Clone c : clones) if (c.index == f.index && !c.dead && c.npc != null && !c.npc.hasFinished()) Native950BossPresentation.say(c.npc, "We did it! He's dead!", e.battle);
        if (restrained >= 3) {
            e.fury += A.constant("furyAllRestrained");
            e.fight.setInvulnerable(false);
        }
    }
    void tick() { }
    void clear() {
        for (Clone c : clones) if (c.npc != null && Native950BossBattle.of(c.npc) == e.battle && !c.npc.hasFinished()) e.battle.remove(c.npc);
        for (EchoFight f : echoes) if (f != null && f.fight != null && Native950BossBattle.of(f.fight.npc()) == e.battle && !f.fight.npc().hasFinished()) e.battle.remove(f.fight.npc());
        clones.clear();
    }
    String describe() {
        StringBuilder s = new StringBuilder("threads[restrained=" + restrained);
        for (EchoFight f : echoes) if (f != null) s.append(" echo").append(f.index).append(":fury=").append(f.fury).append(f.restrained ? ",restrained" : "");
        return s.append(" clones=").append(clones.size()).append(']').toString();
    }

    Native950BossAttack echoAttack(int fury) {
        Native950BossAttack base = A.attack("Echo magic attack");
        return Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name(base.name())
                .range(0, Native950BKerapacMechanics.furyDamage(base.maxLifePoints(), fury))
                .prayer(Native950BKerapacMechanics.furyPrayer(base.prayer(), fury))
                .accuracy(Native950BossAttack.Accuracy.ROLL).telegraphTicks(base.telegraphTicks()).build();
    }

    /** One hard-mode phase-4 echo (100,000 LP). */
    final class EchoFight implements Native950BossEncounter {
        final int index;
        Native950BossFight fight;
        int fury, berserkAfter = -1;
        boolean restrained;
        final Set<Player> attackers = Collections.newSetFromMap(new IdentityHashMap<Player, Boolean>());
        EchoFight(int index) { this.index = index; }
        public void attached(Native950BossFight f) {
            fight = f;
            f.setDefences(Native950BossProfiles.defences(Native950BKerapacMechanics.KEY, ECHO));
            f.setRespawn(Native950BossFight.Respawn.NEVER);
            f.setNextAttack(A.cooldownTicks("Echo magic attack"));
        }
        public boolean aggressive(Native950BossFight f) { return false; }
        public boolean move(Native950BossFight f) { return true; }
        /** "While not immune to stuns, they will ignore them." */
        public void statusApplied(Native950BossFight f, Player source, Native950BossFight.StatusKind kind, int ticks) { f.npc().setStunDelay(0); f.npc().unFreeze(); }
        public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
            Player p = hit.source();
            if (p == null) return;
            attackers.add(p);
            if (!synced(p)) hit.setLifePoints(hit.lifePoints() * A.constant("unsyncedPercent") / 100D);
        }
        public boolean tick(Native950BossFight f) {
            if (restrained || f.now() < f.nextAttackTick()) return false;
            f.setNextAttack(A.cooldownTicks("Echo magic attack"));
            Set<Player> targets = Collections.newSetFromMap(new IdentityHashMap<Player, Boolean>());
            if (berserkAfter == 0) targets.addAll(e.players());
            else {
                for (Player p : attackers) if (e.players().contains(p)) targets.add(p);
                for (Map.Entry<Player, Integer> in : entered.entrySet()) if (in.getValue() == index && e.players().contains(in.getKey())) targets.add(in.getKey());
            }
            Native950BossAttack attack = echoAttack(fury);
            boolean cast = !targets.isEmpty();
            for (Player p : targets) f.hitLater(p, attack, attack.telegraphTicks());
            // its clones: "Kerapac's echoes will damage all player clones assigned to them"; the one a player occupies is spared
            for (Clone c : clones) {
                if (c.index != index || c.dead || c.npc == null || c.npc.isDead() || c.npc.hasFinished()) continue;
                Integer in = entered.get(c.owner);
                if (in != null && in == index) continue;
                int lp = Native950BKerapacMechanics.furyDamage(f.random().between(A.constant("echoCloneMin"), A.constant("echoCloneMax")), fury);
                f.damageNpc(c.npc, lp, Hit.HitLook.CRITICAL_DAMAGE);
                cast = true;
            }
            // BOSSES10 visuals: the echo casts with Kerapac's own auto-attack sequence (same render 4538 / skeleton 5007)
            if (cast) f.animate(Native950BKerapacVisuals.SEQ_AUTO);
            if (berserkAfter > 0) berserkAfter--;
            return false;
        }
        public int lethal(Native950BossFight f, Native950BossFight.Incoming hit) { return 0; }
        public void died(Native950BossFight f, Player credited) { echoRestrained(this); }
    }

    /** One player's clone for one echo (10,000 LP, "incredibly weak"). */
    final class Clone implements Native950BossEncounter {
        final int index;
        final Player owner;
        NPC npc;
        boolean dead;
        Clone(int index, Player owner) { this.index = index; this.owner = owner; }
        public void attached(Native950BossFight f) {
            f.setDefences(Native950BossProfiles.defences(Native950BKerapacMechanics.KEY, CLONE_BASE + index));
            f.setRespawn(Native950BossFight.Respawn.NEVER);
            f.setNextAttack(4);
        }
        public boolean aggressive(Native950BossFight f) { return false; }
        public boolean move(Native950BossFight f) { return true; }
        public String attackRequested(Native950BossFight f, Player p) { return "You cannot attack a player clone."; }
        public boolean tick(Native950BossFight f) {
            if (dead || f.now() < f.nextAttackTick()) return false;
            f.setNextAttack(f.profile().attackSpeed);
            EchoFight target = echoes[index];
            if (target != null && !target.restrained && target.fight != null && !target.fight.npc().isDead())
                f.damageNpc(target.fight.npc(), f.random().between(0, A.constant("cloneShotMax")), Hit.HitLook.RANGE_DAMAGE);
            return false;
        }
        public void died(Native950BossFight f, Player credited) { if (!dead) cloneKilled(this); }
    }
}
