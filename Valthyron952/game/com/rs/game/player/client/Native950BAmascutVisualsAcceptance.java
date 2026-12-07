package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import java.io.ByteArrayOutputStream;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BOSSES10-VIS amascut acceptance: two real sessions (encrypted inputs, real ticks) fight Amascut, and every frame each client
 * receives is decrypted and decoded here - independently of the mask/packet builders - to prove that the wired presentation
 * reaches the wire on the right tick:
 * <ul>
 *   <li>NPC_INFO animation blocks (bit 3: four smart2or4null ids + delay) for every phase-1 attack on the tick it starts,
 *       the phase-2 channel, stagger and recovery, the phase-5 snuff and assault, the death, and the minions' sequences;</li>
 *   <li>MAP_PROJANIM (20 bytes) for the magic orbs, the ricochet spike, the three tri-colour orbs and the crushing soul, with
 *       the decoded end time landing in the damage tick;</li>
 *   <li>PLAYER_INFO spotanim records (bit 0x4000000) for the impacts on the damage tick;</li>
 *   <li>the damage itself on those ticks (both players are topped up before every tick; a drop is a landed hit).</li>
 * </ul>
 * The ids are pinned here (not read from visuals.tsv) and only master APIs are used, so the same program runs against master's
 * classes as the negative control, where no Amascut animation, projectile or impact is ever sent.
 */
public final class Native950BAmascutVisualsAcceptance {
    static int checks;
    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); System.out.println("ok " + checks + " " + why); }

    // ---------------------------------------------------------------- pinned ids (visuals.tsv / presentation.tsv)
    static final int MAGIC = 36862, MELEE = 36863, SWIPES = 36864, TRI = 36865, CRUSH = 36866, TRIPLE = 36867, SCARAB = 36868,
        DRAG = 36880, CHANNEL = 36860, STAGGER = 36873, RECOVER = 36869, SNUFF = 36876, ASSAULT = 36875, DEATH = 36878,
        FELINE_ATTACK = 27636, FELINE_DEATH = 27637, SCARAB_FLIP = 30699, CROC_MELEE = 29367, CROC_DEATH = 29368, RANGER = 37462;
    static final int ORB = 8576, ORB_HIT = 8579, SPIKE = 8585, CRUSH_ORB = 8581, CRUSH_HIT = 8584;
    /** Tri-colour orb and impact per style index (MELEE 0, RANGED 1, MAGIC 2). */
    static final int[] TRI_ORB = {8563, 8566, 8561}, TRI_HIT = {8564, 8565, 8562};
    /** Damage ticks after the attack starts (attacks.tsv telegraphs as aligned by this pass). */
    static final int ORB_TICKS = 3, SPIKE_TICKS = 1, TRI_FIRST = 4, GAP = 2, CRUSH_TICKS = 4, TRIPLE_FIRST = 4, FLIGHT = 2;

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true"); System.setProperty(Native950World.SPAWNS_PROPERTY, "true"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            double unit = Double.parseDouble(System.getProperty("amascut.unit", "0.5"));   // a second live seed: -Damascut.unit=0.3
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(unit));
            Native950World w = Native950World.getInstance(); w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-amascut-visuals-"));
            w.execute(() -> { run(w, store); return null; }).get(1800, TimeUnit.SECONDS);
            System.out.println("PASS Native950BAmascutVisualsAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
    }

    static Native950BossSeamAcceptance.Client a, b;
    static final int TOP = 50000;

    /** One real tick; the frames each client decrypted during it and whether each player took damage in it. */
    static final class Tick {
        int n; List<Native950BossSeamAcceptance.Frame> fa, fb; boolean hurtA, hurtB;
        /** The sequence reached a viewer: either client's NPC_INFO carries the block (the one who stands in view). */
        boolean npcAnim(int seq) { return anyBody(fa, ServerPacket.NPC_INFO, animationBlock(seq)) || anyBody(fb, ServerPacket.NPC_INFO, animationBlock(seq)); }
        boolean spotOnPlayers(int spot) { return spotIn(fa, spot) || spotIn(fb, spot); }
        List<int[]> projectiles(int graphic) { List<int[]> out = new ArrayList<>(); for (int[] p : decodeProjectiles(fa)) if (p[0] == graphic) out.add(p); return out; }
    }
    static int tickNo;
    static final Map<Integer, List<java.util.function.Consumer<Tick>>> DUE = new HashMap<>();
    static void at(int tick, java.util.function.Consumer<Tick> check) { DUE.computeIfAbsent(tick, k -> new ArrayList<>()).add(check); }
    /** A deferred check that only applies while the fight is still in the epoch (phase) the attack started in. */
    static void atSame(Native950BAmascutEncounter e, int ep, int tick, java.util.function.Consumer<Tick> check) {
        at(tick, u -> { if (e.epoch == ep) check.accept(u); else System.out.println("skip tick " + u.n + ": the phase changed before this check"); });
    }

    static Tick step() {
        top(a.player); top(b.player);
        int ma = a.frames.size(), mb = b.frames.size();
        Native950BossSeamAcceptance.tick(1);
        Tick t = new Tick();
        t.n = ++tickNo;
        t.fa = new ArrayList<>(a.frames.subList(ma, a.frames.size()));
        t.fb = new ArrayList<>(b.frames.subList(mb, b.frames.size()));
        t.hurtA = a.player.getHitpoints() < TOP; t.hurtB = b.player.getHitpoints() < TOP;
        List<java.util.function.Consumer<Tick>> due = DUE.remove(t.n);
        if (due != null) for (java.util.function.Consumer<Tick> c : due) c.accept(t);
        return t;
    }
    static void steps(int n) { for (int i = 0; i < n; i++) step(); }
    static void top(Player p) { if (p != null && !p.isDead()) { p.setHitpoints(TOP); p.getPrayer().restorePrayer(990); } }

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        Native950BAmascut m = (Native950BAmascut) Native950BossRegistry.module("amascut");
        check(m != null, "Amascut module registered " + Native950BossRegistry.failures());
        m.verifyCacheBindings();
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0)); w.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(w, "amascutvisa", 1, new int[]{37, 41, 43, 47}, Native950BAmascut.OUTSIDE, content, store, bank);
        b = new Native950BossSeamAcceptance.Client(w, "amascutvisb", 2, new int[]{53, 59, 61, 67}, new WorldTile(3158, 2730, 0), content, store, bank);
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        try {
            Native950BAmascutAcceptance.prepare(a.player); Native950BAmascutAcceptance.prepare(b.player);
            Native950BAmascutEncounter e = enter(m);
            phaseOne(e);
            prisons(e);
            dragAndMinions(w, e);
            phaseFive(w, e);
            check(Native950BossHooks.failures().isEmpty(), "no isolated hook failures " + Native950BossHooks.failures());
            a.healthy("Amascut visuals"); b.healthy("Amascut visuals");
        } finally {
            w.releaseForTest(a.session); a.released = true;
            w.releaseForTest(b.session); b.released = true;
        }
    }

    static Native950BAmascutEncounter enter(Native950BAmascut m) {
        WorldObject door = Native950BossSeamAcceptance.objectAt(Native950BAmascut.DOOR, Native950BAmascut.DOOR_TILE);
        Native950BAmascutAcceptance.privateEncounter(a, 0); steps(2);   // BOSSAUTH zamorak: transcript menus + 1591
        Native950BAmascutEncounter e = m.encounter(a.player);
        check(e != null && e.npc != null && e.npc.getId() == 18879 && e.enrage == 0, "encrypted Private encounter builds a normal-mode Amascut instance");
        b.object(door, 3, Native950BAmascut.DOOR_OPEN); steps(3);
        b.text("amascutvisa"); steps(6);
        check(Native950BossInstances.of(b.player) == Native950BossInstances.of(a.player), "the second player joins by name");
        steps(24);
        return e;
    }

    // =====================================================================================================================
    /** Phase 1, the whole wiki rotation: each attack's sequence on its start tick, projectiles, impacts and damage ticks. */
    static void phaseOne(Native950BAmascutEncounter e) {
        b.player.setNextWorldTile(e.tile(2256, 1932)); steps(2);                        // six tiles from the tank: ricochet, no splash
        a.player.setNextWorldTile(e.tile(2262, 1932)); steps(1);                        // within ten squares: Amascut wakes
        for (int i = 0; i < 3 && e.phase == 0; i++) steps(1);
        check(e.phase == 1 && e.tank == a.player, "the first player within ten squares starts phase 1 as the base tank");
        check(Native950BossHud.shownStruct(a.player) == 51839, "Amascut's combat HUD uses the Beasts-linked retail struct");
        Map<String, Integer> seen = new TreeMap<>();
        int history = e.history.size();
        boolean channel = false;
        for (int i = 0; i < 240 && (e.phase == 1 || i < 400 && !DUE.isEmpty() && DUE.keySet().stream().anyMatch(k -> k > tickNo)); i++) {
            int before = e.phase;
            Tick t = step();
            if (before != 2 && e.phase == 2) { channel = true; check(t.npcAnim(CHANNEL), "tick " + t.n + ": 'Bring forth Crondis and Apmeken' - the channel 36860 starts with phase 2"); }
            List<String> added = new ArrayList<>(e.history.subList(Math.min(history, e.history.size()), e.history.size()));
            history = e.history.size();
            for (String h : added) {
                if (e.phase != 1) continue;
                String kind = h.startsWith("swipes:") ? "swipes" : h;
                seen.merge(kind, 1, Integer::sum);
                attackStarted(e, t, h);
            }
        }
        for (int i = 0; i < 4 && !channel; i++) { Tick t = step(); if (e.phase == 2 && t.npcAnim(CHANNEL)) channel = true; }
        check(channel, "phase 2 began with the channel sequence");
        check(DUE.isEmpty() || DUE.keySet().stream().allMatch(k -> k > tickNo), "every scheduled phase-1 visual check ran " + DUE.keySet());
        for (String k : new String[]{"auto:2", "auto:0", "swipes", "special:tri", "special:scarab", "special:crush", "special:triple"})
            check(seen.getOrDefault(k, 0) > 0, "phase 1 exercised " + k + " (" + seen + ")");
    }

    static void attackStarted(Native950BAmascutEncounter e, Tick t, String h) {
        int n = t.n;
        final int ep = e.epoch;                                                            // checks after a phase change are void (the attack was cancelled)
        if (h.equals("auto:2")) {
            check(t.npcAnim(MAGIC), "tick " + n + ": the magic auto plays 36862 on its start tick");
            List<int[]> orbs = t.projectiles(ORB);
            check(orbs.size() >= 2, "tick " + n + ": one magic orb (8576) per player " + describe(orbs));
            for (int[] o : orbs) check(flightTicks(o) == ORB_TICKS, "tick " + n + ": the magic orb lands in its damage tick (+" + ORB_TICKS + ") " + Arrays.toString(o));
            atSame(e, ep, n + ORB_TICKS, u -> {
                check(u.spotOnPlayers(ORB_HIT), "tick " + u.n + ": the orb impact 8579 shows on the damage tick");
                check(u.hurtA && u.hurtB, "tick " + u.n + ": the magic orbs hit both players on that tick (a " + u.hurtA + ", b " + u.hurtB + ")");
            });
            atSame(e, ep, n + ORB_TICKS - 1, u -> check(!u.spotOnPlayers(ORB_HIT), "tick " + u.n + ": no orb impact before the damage tick"));
        } else if (h.equals("auto:0")) {
            check(t.npcAnim(MELEE), "tick " + n + ": the melee auto plays 36863 on its start tick");
            check(t.hurtA, "tick " + n + ": the melee swipe hits the tank at once");
            List<int[]> spikes = t.projectiles(SPIKE);
            check(!spikes.isEmpty(), "tick " + n + ": the ricochet spike 8585 flies to the other player " + describe(spikes));
            for (int[] s : spikes) check(flightTicks(s) == SPIKE_TICKS, "tick " + n + ": the spike lands in the ricochet's damage tick " + Arrays.toString(s));
            atSame(e, ep, n + SPIKE_TICKS, u -> check(u.hurtB, "tick " + u.n + ": the ricochet hits the second player on that tick"));
        } else if (h.startsWith("swipes:")) {
            check(t.npcAnim(SWIPES), "tick " + n + ": rapid swipes play 36864 on the start tick");
            check(!t.hurtA, "tick " + n + ": no swipe lands before the first slash frame");
            for (int k = 1; k <= 3; k++) { final int kk = k; atSame(e, ep, n + k, u -> check(u.hurtA, "tick " + u.n + ": swipe set lands +" + kk + " (36864 hit sounds at cycles 24/52/102)")); }
        } else if (h.equals("special:tri")) {
            check(t.npcAnim(TRI), "tick " + n + ": the tri-colour attack plays 36865");
            final int[] launched = new int[3];
            for (int i = 0; i < 3; i++) {
                final int orb = i, launch = n + TRI_FIRST + i * GAP - FLIGHT, land = n + TRI_FIRST + i * GAP;
                atSame(e, ep, launch, u -> {
                    int found = -1;
                    for (int s = 0; s < 3; s++) for (int[] p : u.projectiles(TRI_ORB[s])) { found = s; check(flightTicks(p) == FLIGHT, "tick " + u.n + ": tri-colour orb " + (orb + 1) + " (" + TRI_ORB[s] + ") flies two ticks " + Arrays.toString(p)); }
                    check(found >= 0, "tick " + u.n + ": tri-colour orb " + (orb + 1) + " is launched two ticks before its hit");
                    launched[orb] = found;
                });
                atSame(e, ep, land, u -> {
                    check(u.hurtA, "tick " + u.n + ": tri-colour hit " + (orb + 1) + " lands (two-tick gaps from +" + TRI_FIRST + ")");
                    check(u.spotOnPlayers(TRI_HIT[launched[orb]]), "tick " + u.n + ": its impact " + TRI_HIT[launched[orb]] + " matches the orb " + TRI_ORB[launched[orb]]);
                });
            }
            atSame(e, ep, n + TRI_FIRST + 2 * GAP, u -> check(launched[0] != launched[1] && launched[1] != launched[2] && launched[0] != launched[2], "the three tri-colour orbs are three different styles " + Arrays.toString(launched)));
        } else if (h.equals("special:scarab")) {
            check(t.npcAnim(SCARAB), "tick " + n + ": the scarab summon plays 36868");
            e.clearCracks();                                                               // the team covers the cracks ("Standing within a 3x3 area of the crack prevents the scarab from spawning"): no explosions blur the damage-tick checks
        } else if (h.equals("special:crush")) {
            check(t.npcAnim(CRUSH), "tick " + n + ": the crushing soul plays 36866");
            atSame(e, ep, n + CRUSH_TICKS - FLIGHT, u -> {
                List<int[]> p = u.projectiles(CRUSH_ORB);
                check(p.size() == 1 && flightTicks(p.get(0)) == FLIGHT, "tick " + u.n + ": the crushing-soul orb 8581 comes down in two ticks " + describe(p));
                check(p.get(0)[3] == 127 && p.get(0)[4] == 0, "tick " + u.n + ": it falls from above (start height 127, end 0) " + Arrays.toString(p.get(0)));
            });
            atSame(e, ep, n + CRUSH_TICKS, u -> {
                check(u.hurtA, "tick " + u.n + ": the crushing soul lands on the tank");
                check(u.spotOnPlayers(CRUSH_HIT), "tick " + u.n + ": its impact 8584 shows on the damage tick");
            });
        } else if (h.equals("special:triple")) {
            check(t.npcAnim(TRIPLE), "tick " + n + ": the triple attack plays 36867");
            for (int k = 0; k < 3; k++) { final int kk = k; atSame(e, ep, n + TRIPLE_FIRST + k * GAP, u -> check(u.hurtA, "tick " + u.n + ": triple-attack hit " + (kk + 1) + " lands (36867 hit sounds at 4.4/6.5/8.5 ticks)")); }
            atSame(e, ep, n + TRIPLE_FIRST + 1, u -> check(!u.hurtA, "tick " + u.n + ": no triple-attack hit between the two-tick gaps"));
        }
    }

    // =====================================================================================================================
    /** Phase 2: the channel on the phase tick; a stagger and the recovery back into the channel. */
    static void prisons(Native950BAmascutEncounter e) {
        boolean channelled = false;
        check(e.phase == 2, "phase 2 began after the forced 160-tick phase " + e.describe());
        Tick t;
        e.prisons.stagger();                                                               // the empower route is covered by Native950BAmascutAcceptance
        t = step();
        check(t.npcAnim(STAGGER), "tick " + t.n + ": the stagger (EURGH) plays 36873");
        for (int i = 0; i < 40 && e.prisons.staggered(); i++) t = step();
        check(!e.prisons.staggered() && t.npcAnim(RECOVER), "tick " + t.n + ": the recovery (Ugh...) plays 36869");
        for (int i = 0; i < 3; i++) { t = step(); if (t.npcAnim(CHANNEL)) channelled = true; }
        check(channelled, "three ticks after the recovery Amascut returns to the channel 36860");
    }

    // =====================================================================================================================
    /** Phase 3 stun drag (the tank walks away) and the minions' sequences. */
    static void dragAndMinions(Native950World w, Native950BAmascutEncounter e) {
        // back to the rotation: the phase-2 fixture ends like the second stagger does
        e.afterPrisons(); steps(2);
        check(e.phase == 3, "phase 3 resumes the rotation " + e.describe());
        // the tank walks more than fifteen squares away: "You dare turn your back on me?"
        a.player.setNextWorldTile(e.tile(2248, 1924)); b.player.setNextWorldTile(e.tile(2250, 1924));
        boolean drag = false; int before = e.history.size();
        for (int i = 0; i < 12 && !drag; i++) {
            step();
            if (e.history.size() > before && e.history.get(e.history.size() - 1).equals("drag")) drag = true;
            before = e.history.size();
        }
        check(drag, "the stun drag fired " + e.history.subList(Math.max(0, e.history.size() - 5), e.history.size()));
        Tick dragged = step();
        check(Native950BAmascutEncounter.distance(e.source(a.player), Native950BAmascutEncounter.HOME) <= 3, "the team is dragged in front of her " + e.source(a.player));
        check(dragged.npcAnim(DRAG) && dragged.hurtA, "tick " + dragged.n + ": in front of her, the dragged tank sees the stun drag 36880 with the first rapid hit");
        // the live-check command: ;;nxt boss amascutfx <role> replays one role inside the caller's instance
        String said = Native950BossDevCommand.run(a.player, new String[]{"amascutfx", "boss.tri"});
        Tick fx = step();
        check(said.startsWith("Played SEQ 36865") && fx.npcAnim(TRI), "';;nxt boss amascutfx boss.tri' replays 36865 on Amascut: " + said);
        said = Native950BossDevCommand.run(a.player, new String[]{"amascutfx", "boss.auto.magic.impact"});
        fx = step();
        check(said.startsWith("Played SPOT 8579") && fx.spotOnPlayers(ORB_HIT), "';;nxt boss amascutfx boss.auto.magic.impact' shows 8579 on the caller: " + said);
        said = Native950BossDevCommand.run(a.player, new String[]{"amascutfx", "boss.crush.proj"});
        fx = step();
        check(said.startsWith("Played PROJ 8581") && !fx.projectiles(CRUSH_ORB).isEmpty(), "';;nxt boss amascutfx boss.crush.proj' launches 8581: " + said);
        // minions next to the tank (HARMLESS player rolls; the kills go through the real combat owner)
        WorldTile at = e.source(a.player);
        Native950BAmascutAdd feline = e.spawnAdd(Native950BAmascutAdd.Kind.FELINE, new WorldTile(at.getX() + 1, at.getY(), 0), -1);
        Native950BAmascutAdd croc = e.spawnAdd(Native950BAmascutAdd.Kind.CROCODILE, new WorldTile(at.getX() - 1, at.getY(), 0), -1);
        boolean felineSwing = false, crocSwing = false;
        for (int i = 0; i < 20 && !(felineSwing && crocSwing); i++) {
            Tick t = step();
            if (t.npcAnim(FELINE_ATTACK)) felineSwing = true;
            if (t.npcAnim(CROC_MELEE)) crocSwing = true;
        }
        check(felineSwing, "the Feline guard akh swings with 27636 (910 Feline akh row, same render)");
        check(crocSwing, "the Modest crocodile demon swings with 29367 in melee (Dagannoth Rex rig)");
        feline.npc.setHitpoints(1); Native950BAmascutAcceptance.hit(w, a, feline.npc, 1000);
        Tick t = step();
        check(t.npcAnim(FELINE_DEATH), "tick " + t.n + ": the feline dies with 27637");
        croc.npc.setHitpoints(1); Native950BAmascutAcceptance.hit(w, a, croc.npc, 1000);
        t = step();
        check(t.npcAnim(CROC_DEATH), "tick " + t.n + ": the crocodile dies with 29368");
        Native950BAmascutAdd scarab = e.spawnAdd(Native950BAmascutAdd.Kind.EXPLOSIVE, new WorldTile(at.getX(), at.getY() + 1, 0), -1);
        steps(2);
        scarab.npc.setHitpoints(1); Native950BAmascutAcceptance.hit(w, a, scarab.npc, 1000);
        t = step();
        check(scarab.subdued && t.npcAnim(SCARAB_FLIP), "tick " + t.n + ": a killed explosive scarab flips over with 30699");
        // a devoured ranger (phase-6 minion) shoots with its weapon struct's attack 37462
        Native950BAmascutAdd ranger = new Native950BAmascutAdd(e, Native950BAmascutAdd.Kind.DEVOURED, -1);
        e.adds.add(ranger);
        ranger.npc = e.battle.spawn(22690, new WorldTile(at.getX() + 4, at.getY() + 2, 0), ranger);
        boolean shot = false;
        for (int i = 0; i < 20 && !shot; i++) if (step().npcAnim(RANGER)) shot = true;
        check(shot, "the Devoured ranger shoots with 37462 (param 2816 -> struct 14940 -> 2914)");
        e.removeAdd(ranger);
        steps(1);
    }

    // =====================================================================================================================
    /** Phase 5: the snuff strike, a God of Destruction assault, and the death on the kill. */
    static void phaseFive(Native950World w, Native950BAmascutEncounter e) {
        e.prisons.end();
        e.phase = 5; e.battle.setPhase(5); e.finale.beginP5(); steps(3);
        check(e.phase == 5 && e.finale.tumeken != null, "phase 5 fixture: Tumeken waits to be reformed");
        e.finale.snuff(1);
        Tick t = step();
        check(t.npcAnim(SNUFF), "tick " + t.n + ": 'Your light will be snuffed out' plays 36876");
        steps(6);
        for (int i = 0; i < 4; i++) e.finale.charge[i] = 100;
        Native950BAmascutAcceptance.goTo(a, e, 2268, 1936); a.npc(e.finale.tumeken, 1);
        boolean assault = false;
        for (int i = 0; i < 12 && !assault; i++) { guard(e); t = step(); if (e.finale.assaulting && t.npcAnim(ASSAULT)) assault = true; }
        check(e.finale.reformed && assault, "Reform: the first God of Destruction assault plays 36875 on its tick");
        for (int i = 0; i < 8; i++) { guard(e); step(); }
        NPC boss = e.npc;
        boss.setHitpoints(1500);
        Native950BAmascutAcceptance.hit(w, a, boss, 1000); Native950BAmascutAcceptance.hit(w, b, boss, 1000);
        boolean died = false;
        for (int i = 0; i < 30 && !e.complete; i++) { guard(e); t = step(); if (t.npcAnim(DEATH)) died = true;
            if (e.complete) check(!t.npcAnim(ASSAULT), "tick " + t.n + ": no God of Destruction assault starts on the killing tick (it would replace the death sequence)"); }
        check(e.complete && died, "the kill plays 36878 (the kneel that the defeated Amascut's stand 36879 continues) " + e.describe());
        check(e.kneeling != null && e.kneeling.getId() == 17206, "the kneeling Amascut 17206 (render 4808, stand 36879) takes her place");
    }

    /** Tumeken's called player stands in the assault's path, the other behind the pyramid (as Native950BAmascutAcceptance). */
    static void guard(Native950BAmascutEncounter e) {
        if (e.finale.chosen == null || !e.finale.assaulting) return;
        List<WorldTile> line = e.finale.assaultLine();
        Native950BossSeamAcceptance.Client chosen = e.finale.chosen == a.player ? a : b, other = chosen == a ? b : a;
        if (!chosen.player.matches(e.tile(line.get(line.size() / 2)))) chosen.player.setNextWorldTile(e.tile(line.get(line.size() / 2)));
        if (!other.player.matches(e.tile(2250, 1925))) other.player.setNextWorldTile(e.tile(2250, 1925));
    }

    // ---------------------------------------------------------------- independent wire decoding
    /** NPC mask bit 3 as the 950 parser walks it: four smart2or4null sequence ids, then a plain delay byte (0). */
    static byte[] animationBlock(int sequence) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int slot = 0; slot < 4; slot++) {
            if (sequence < 0x7FFF) { out.write(sequence >>> 8); out.write(sequence & 255); }
            else { int v = sequence | 0x80000000; out.write(v >>> 24); out.write((v >>> 16) & 255); out.write((v >>> 8) & 255); out.write(v & 255); }
        }
        out.write(0);
        return out.toByteArray();
    }
    /** PLAYER_INFO spotanim record (0x14012C9BB): 128-slot, LE short with +128 low byte, packed int 0 (height/delay), rotation 0. */
    static boolean spotIn(List<Native950BossSeamAcceptance.Frame> fs, int spot) {
        for (int slot = 0; slot < 4; slot++) {
            byte[] needle = {(byte) (128 - slot), (byte) ((spot + 128) & 255), (byte) (spot >>> 8), 0, 0, 0, 0, 0};
            if (anyBody(fs, ServerPacket.PLAYER_INFO, needle)) return true;
        }
        return false;
    }
    /** MAP_PROJANIM, 20 bytes (parser 0x140141040): {graphic, startTime, endTime, startHeight, endHeight, dx, dy}. */
    static List<int[]> decodeProjectiles(List<Native950BossSeamAcceptance.Frame> fs) {
        List<int[]> out = new ArrayList<>();
        for (Native950BossSeamAcceptance.Frame f : fs) {
            if (f.kind != ServerPacket.MAP_PROJANIM) continue;
            byte[] b = f.body;
            if (b.length != 20) throw new AssertionError("MAP_PROJANIM must be twenty bytes, got " + b.length);
            out.add(new int[]{((b[6] & 255) << 8) | (b[7] & 255), ((b[10] & 255) << 8) | (b[11] & 255), ((b[12] & 255) << 8) | (b[13] & 255), b[8], b[9], b[1], b[2]});
        }
        return out;
    }
    /** Ticks until the client's end time (20 ms cycles, 30 per tick), rounded up: the tick the orb arrives in. */
    static int flightTicks(int[] projectile) { return (projectile[2] + 29) / 30; }
    static String describe(List<int[]> ps) { StringBuilder s = new StringBuilder("["); for (int[] p : ps) s.append(Arrays.toString(p)); return s.append(']').toString(); }
    static boolean anyBody(List<Native950BossSeamAcceptance.Frame> fs, ServerPacket kind, byte[] needle) {
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == kind && contains(f.body, needle)) return true;
        return false;
    }
    static boolean contains(byte[] hay, byte[] needle) {
        outer:
        for (int i = 0; i + needle.length <= hay.length; i++) {
            for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer;
            return true;
        }
        return false;
    }
}
