package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import java.io.ByteArrayOutputStream;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAV av-telos: the Telos fight's animations, effects, HUD and buff-bar entries on the decoded wire. One real session
 * (encrypted inputs, real ticks) enters through the sigil door and the roots, and every frame the client decrypts is decoded
 * here from the 950 parser layouts: NPC_INFO / PLAYER_INFO animation blocks (four sequence slots + delay), NPC and player
 * spotanim records, MAP_PROJANIM (graphic), MAP_ANIM (graphic), LOC_ANIM (sequence), IF_OPENSUB / IF_CLOSESUB, VARP_LARGE,
 * VARBIT_LARGE and RUNCLIENTSCRIPT 10624 (buff bar). Checked per tick: the wake, both autos, grip / release (+ tendril
 * retract), uppercut, Hold Still, So Much Power (no auto overwrite on any hidden-auto special), the platform jump / landing
 * (Telos and player), the stream and virus buff entries, virus DoT and burst, the barrage, the P3 golem collapse / rise, Armour
 * Break with its stack number, the font bomb, the sub-100 death, the P4 -> P5 fall with the splash, the emerge, the P5 auto
 * and anima bomb, the P5 death; the retail boss bar (1181 in 1477:571, structs 21174 / 31380, life points) and the Telos HUD
 * 1770 in 1477:639 (anima, phase, enrage varbits). Only master APIs and ids are used, so the same program is the negative
 * control against master's classes.
 */
public final class Native950BTelosVisualsAcceptance {
    static int checks;
    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); System.out.println("ok " + checks + " " + why); }
    /** -Dtelos.visuals.animOnly=true skips the HUD / buff-bar checks (the animation half of the negative control on master). */
    static final boolean ANIM_ONLY = Boolean.getBoolean("telos.visuals.animOnly");
    static void ui(boolean ok, String why) { if (ANIM_ONLY) { System.out.println("skip (animOnly) " + why); return; } check(ok, why); }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true"); System.setProperty(Native950World.SPAWNS_PROPERTY, "true"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.9));
            Native950World w = Native950World.getInstance(); w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-telos-visuals-"));
            w.execute(() -> { run(w, store); return null; }).get(1800, TimeUnit.SECONDS);
            System.out.println("PASS Native950BTelosVisualsAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
    }

    static Native950BossSeamAcceptance.Client a;
    static Native950World world;
    static int tickNo;
    static final int TOP = 50000;

    /** One real tick and the frames the client decrypted during it. */
    static final class Tick {
        int n; List<Native950BossSeamAcceptance.Frame> f;
        boolean npcAnim(int seq) { return any(f, ServerPacket.NPC_INFO, anim(seq)); }
        boolean plrAnim(int seq) { return any(f, ServerPacket.PLAYER_INFO, anim(seq)); }
        boolean npcSpot(int spot) { for (int s = 0; s < 4; s++) if (any(f, ServerPacket.NPC_INFO, new byte[]{(byte) s, (byte) (spot >>> 8), (byte) ((spot + 128) & 255), 0, 0, 0, 0})) return true; return false; }
        boolean plrSpot(int spot) { for (int s = 0; s < 4; s++) if (any(f, ServerPacket.PLAYER_INFO, new byte[]{(byte) (128 - s), (byte) ((spot + 128) & 255), (byte) (spot >>> 8), 0, 0, 0, 0})) return true; return false; }
        boolean proj(int g) { for (byte[] b : bodies(f, ServerPacket.MAP_PROJANIM)) if ((((b[6] & 255) << 8) | (b[7] & 255)) == g) return true; return false; }
        /** MAP_PROJANIM end time (b12..13, client cycles) of graphic g rounded up to ticks: the tick the projectile arrives in; -1 absent. */
        int flight(int g) { for (byte[] b : bodies(f, ServerPacket.MAP_PROJANIM)) if ((((b[6] & 255) << 8) | (b[7] & 255)) == g) return ((((b[12] & 255) << 8) | (b[13] & 255)) + 29) / 30; return -1; }
        boolean mapAnim(int g) { for (byte[] b : bodies(f, ServerPacket.MAP_ANIM)) if ((((b[1] & 255) << 8) | (b[2] & 255)) == g) return true; return false; }
        /** LOC_ANIM (7): sequence bytes b1..b4 = (>>8, >>0, >>24, >>16). */
        boolean locAnim(int seq) { for (byte[] b : bodies(f, ServerPacket.LOC_ANIM)) if ((((b[3] & 255) << 24) | ((b[4] & 255) << 16) | ((b[1] & 255) << 8) | (b[2] & 255)) == seq) return true; return false; }
        int count(ServerPacket k) { return bodies(f, k).size(); }
        boolean opened(int component, int child) { for (byte[] b : bodies(f, ServerPacket.IF_OPENSUB)) if (be32(b, 0) == ((1477 << 16) | component) && (((b[16] - 128) & 255) | ((b[17] & 255) << 8)) == child) return true; return false; }
        boolean closed(int component) { for (byte[] b : bodies(f, ServerPacket.IF_CLOSESUB)) if ((((b[1] & 255) << 24) | ((b[0] & 255) << 16) | ((b[3] & 255) << 8) | (b[2] & 255)) == ((1477 << 16) | component)) return true; return false; }
        Integer varp(int id) { Integer v = null; for (byte[] x : bodies(f, ServerPacket.VARP_LARGE)) if ((((x[0] - 128) & 255) | ((x[1] & 255) << 8)) == id) v = ((x[4] & 255) << 24) | ((x[5] & 255) << 16) | ((x[2] & 255) << 8) | (x[3] & 255); return v; }
        Integer varbit(int id) { Integer v = null; for (byte[] x : bodies(f, ServerPacket.VARBIT_LARGE)) if (((x[4] & 255) | ((x[5] & 255) << 8)) == id) v = be32(x, 0); return v; }
        /** RUNCLIENTSCRIPT 10624(struct, on): types "ii", args reversed as BE ints, script id last. */
        boolean buff(int struct, int on) { for (byte[] x : bodies(f, ServerPacket.RUNCLIENTSCRIPT)) if (x.length == 15 && x[0] == 'i' && x[1] == 'i' && x[2] == 0 && be32(x, 11) == 10624 && be32(x, 7) == struct && be32(x, 3) == on) return true; return false; }
    }
    static Tick step() {
        if (!a.player.isDead()) a.player.setHitpoints(TOP);
        int from = a.frames.size();
        Native950BossSeamAcceptance.tick(1);
        Tick t = new Tick(); t.n = ++tickNo; t.f = new ArrayList<>(a.frames.subList(from, a.frames.size()));
        return t;
    }
    static List<Tick> steps(int n) { List<Tick> out = new ArrayList<>(); for (int i = 0; i < n; i++) out.add(step()); return out; }
    /** Steps until {@code done}, returning every tick taken (cap {@code max}). */
    static List<Tick> until(java.util.function.BooleanSupplier done, int max, String what) {
        List<Tick> out = new ArrayList<>(); for (int i = 0; i < max && !done.getAsBoolean(); i++) out.add(step());
        check(done.getAsBoolean(), what); return out;
    }
    /** Like until, but always takes at least one tick: a hit applied between ticks (abilityHit) changes the state at once and its
     *  presentation goes out with the next tick. The last tick returned is the one that carried it. */
    static List<Tick> next(java.util.function.BooleanSupplier done, int max, String what) {
        List<Tick> out = new ArrayList<>(); out.add(step()); out.addAll(until(done, max, what)); return out;
    }
    static boolean anyTick(List<Tick> ts, java.util.function.Predicate<Tick> p) { for (Tick t : ts) if (p.test(t)) return true; return false; }

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        world = w;
        Native950BossHooks.preload(); w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0)); w.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(w, "telosvis", 1, new int[]{41, 43, 47, 53}, Native950BTelos.OUT, content, store, bank);
        try {
            Native950BTelos m = (Native950BTelos) Native950BossRegistry.module("telos");
            check(m != null, "Telos module registered " + Native950BossRegistry.failures());
            m.verifyCacheBindings();
            for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(a.player, skill, 99);
            a.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(861)); a.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS, new Item(882, 10000));
            a.player.getAppearence().generateAppearenceData(); a.player.getCombatDefinitions().setAutoRetaliate(false);
            Native950BuffBar.attach(a.player); Native950BuffBar.bootstrap(a.player);
            WorldObject door = Native950BossSeamAcceptance.objectAt(103559, new WorldTile(3199, 6962, 1));
            for (int id = 37615; id <= 37618; id++) a.give(id, 1); steps(2); a.itemOption(a.slot(37615), 1); steps(3);
            a.object(door, 1, 103559); steps(6);
            WorldObject roots = Native950BossSeamAcceptance.objectAt(103521, new WorldTile(3813, 7053, 0));
            a.object(roots, 1, 103521); steps(8); Native950BTelosAcceptance.reply(a, 8); steps(8);
            Native950BTelosEncounter e = m.encounter(a.player);
            check(e != null && e.npc.getId() == 22892 && !e.awake, "the solo room begins with dormant Telos");
            wake(e);
            phaseOne(w, e);
            phaseTwo(w, e);
            phaseThree(w, e);
            phaseFour(w, e);
            fullEnrage(w, m, roots);
            check(Native950BossHooks.failures().isEmpty(), "no isolated hook failures " + Native950BossHooks.failures());
            a.healthy("Telos visuals");
        } finally { w.releaseForTest(a.session); a.released = true; }
    }

    // =====================================================================================================================
    static void wake(Native950BTelosEncounter e) {
        a.player.setNextWorldTile(e.tile(3802, 7060, 0));
        List<Tick> ts = until(() -> e.awake && !e.transition, 8, "approaching wakes Telos");
        check(anyTick(ts, t -> t.npcAnim(28962)), "the wake plays 28962 ('You have made a grave mistake.')");
        ui(anyTick(ts, t -> t.opened(571, 1181) && Integer.valueOf(21174).equals(t.varp(10946)) && Integer.valueOf(400000).equals(t.varbit(53294)) && Integer.valueOf(400000).equals(t.varbit(53292))),
                "the retail boss bar opens: 1181 in 1477:571 with struct 21174 (Telos, marks 75/50/25) and 400,000/400,000 life points");
        ui(anyTick(ts, t -> t.opened(639, 1770)), "the Telos HUD 1770 opens in the HUD-overlay slot 1477:639 (struct 21174 param 8865)");
        ui(anyTick(ts, t -> Integer.valueOf(0).equals(t.varbit(32640)) && Integer.valueOf(0).equals(t.varbit(32626)) && Integer.valueOf(0).equals(t.varbit(32639)) && Integer.valueOf(0).equals(t.varp(10949))),
                "phase 1 (varbit 32640 = 0, varp 10949 = 0), enrage 0 (32626) and an empty anima bar (32639) " + vars(ts) + " refusals " + Native950BossPresentation.refusalReasons(e.battle) + " hooks " + Native950BossHooks.failures());
        e.fight.setNextAttack(10000);
    }

    static void adjacent(Native950BTelosEncounter e) {
        WorldTile s = e.source(e.npc);
        WorldTile to = e.battle.tile(e.mechanics.free(new WorldTile(s.getX() - 1, s.getY() + 2, s.getPlane()), 1));
        a.player.setNextWorldTile(to); step(); step();
    }
    static void far(Native950BTelosEncounter e, int dx) {
        WorldTile s = e.source(e.npc);
        WorldTile to = e.battle.tile(e.mechanics.free(new WorldTile(s.getX() + e.npc.getSize() + dx, s.getY(), s.getPlane()), 1));
        a.player.setNextWorldTile(to); step(); step();
    }

    // =====================================================================================================================
    static void phaseOne(Native950World w, Native950BTelosEncounter e) {
        adjacent(e);
        e.fight.setNextAttack(10000);
        Tick t = autoNow(e);
        check(t.npcAnim(28973), "tick " + t.n + ": the melee auto plays 28973");
        far(e, 8);
        check(e.fight.distance(a.player) > 5, "the player stands out of melee reach (Telos runs two tiles a tick)");
        t = autoNow(e);
        check(t.npcAnim(28959) && t.proj(6261), "tick " + t.n + ": the magic auto plays 28959 and launches 6261");
        check(t.flight(6261) == 2, "the 6261 orb arrives in the damage tick (+2): end time rounds to " + t.flight(6261) + " ticks");
        // life points on the bar
        adjacent(e);
        a.npc(e.npc, 2); step(); e.fight.setNextAttack(10000);
        int before = e.fight.lifePoints();
        w.nativeCombat().abilityHit(a.player, e.npc, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1);
        List<Tick> ts = steps(3);
        ui(e.fight.lifePoints() < before && anyTick(ts, x -> Integer.valueOf(e.fight.lifePoints()).equals(x.varbit(53292))), "damage updates varbit 53292 to " + e.fight.lifePoints());
        e.mechanics.anima = 37; t = step();
        ui(Integer.valueOf(37).equals(t.varbit(32639)), "tick " + t.n + ": the anima bar (1770, varbit 32639) shows 37");
        e.mechanics.anima = 0; step();
        // grip (fired by Telos's own rotation inside a tick): 28931, tendrils placed; broken by damage: 28932 (not the hidden
        // auto's 28973) and the tendrils retract 28934 before the loc is removed
        t = fire(e, Native950BTelosEncounter.GRIP);
        check(t.npcAnim(28931) && t.count(ServerPacket.LOC_ADD_CHANGE) > 0, "tick " + t.n + ": the grip plays 28931 and places the Tendrils loc");
        w.nativeCombat().abilityHit(a.player, e.npc, 3500, false, Hit.HitLook.RANGE_DAMAGE, 1);
        ts = next(() -> e.gripUntil == 0, 4, "damage breaks the tendrils");
        Tick rel = ts.get(ts.size() - 1);
        check(rel.npcAnim(28932) && !rel.npcAnim(28973), "tick " + rel.n + ": the release plays 28932 and the hidden auto does not replace it");
        check(anyTick(ts, x -> x.locAnim(28934)), "the tendrils retract with LOC_ANIM 28934 before the loc goes");
        List<Tick> gone = steps(3);
        check(!anyTick(ts, x -> x.count(ServerPacket.LOC_DEL) > 0) && anyTick(gone, x -> x.count(ServerPacket.LOC_DEL) > 0), "the tendrils loc is removed only after its retract has played (LOC_DEL later) " + kinds(gone));
        e.fight.setNextAttack(10000); steps(2);
        // uppercut: 28938 on its tick, the marker 6246 three ticks later
        ts = new ArrayList<>(); ts.add(fire(e, Native950BTelosEncounter.UPPER)); ts.addAll(steps(3));
        check(ts.get(0).npcAnim(28938), "tick " + ts.get(0).n + ": 'Gielinor, give me strength!' plays 28938");
        check(ts.get(3).mapAnim(6246) && !ts.get(2).mapAnim(6246), "tick " + ts.get(3).n + ": the uppercut marker 6246 lands on the aimed tile 3 ticks later");
        steps(4); e.fight.setNextAttack(10000);
        // Hold Still: 28935 with 6245 on Telos; the hidden auto does not replace it; the stomp 6244 eight ticks later
        // BOSSAUTH telos: re-timed to 28935's frame sounds (land 5094 @7.73 t) - was 5 ticks (legacy estimate)
        adjacent(e);
        ts = new ArrayList<>(); ts.add(fire(e, Native950BTelosEncounter.STUN)); ts.addAll(steps(8));
        check(ts.get(0).npcAnim(28935) && !ts.get(0).npcAnim(28973) && ts.get(0).npcSpot(6245), "tick " + ts.get(0).n + ": 'Hold still, invader.' plays 28935 + 6245 and the hidden auto keeps it (no 28973)");
        check(ts.get(8).mapAnim(6244) && !ts.get(7).mapAnim(6244), "tick " + ts.get(8).n + ": the stomp 6244 lands 8 ticks later (28935 landing frame 76 @7.73 t)");
        steps(3); e.fight.setNextAttack(10000);
        // So Much Power (the full anima bar in phase 1): 28942, launch 6247 on Telos, orb 6248, impact 6249 two ticks later
        far(e, 4);
        e.mechanics.anima = 100;
        ts = new ArrayList<>(); ts.add(fire(e, Native950BTelosEncounter.SKIP)); ts.addAll(steps(2));
        check(ts.get(0).npcAnim(28942) && !ts.get(0).npcAnim(28959) && ts.get(0).npcSpot(6247) && ts.get(0).proj(6248), "tick " + ts.get(0).n + ": 'SO. MUCH. POWER!' plays 28942 with launch 6247 and orb 6248; the hidden auto keeps it");
        check(ts.get(2).plrSpot(6249) && !ts.get(1).plrSpot(6249), "tick " + ts.get(2).n + ": the impact 6249 shows on the player on the damage tick");
        check(ts.get(0).flight(6248) == 2, "the 6248 orb arrives with the impact (+2): " + ts.get(0).flight(6248));
        steps(3); e.fight.setNextAttack(10000);
    }
    /** Lets Telos's own tick run one auto next and returns that tick. */
    static Tick autoNow(Native950BTelosEncounter e) { e.autos = 1; e.busyUntil = 0; e.fight.setNextAttack(0); Tick t = step(); e.fight.setNextAttack(10000); return t; }
    /** Lets Telos's own tick run {@code special} next (its rotation, inside the combat pass) and returns that tick. */
    static Tick fire(Native950BTelosEncounter e, int special) {
        e.autos = 0; e.rotation = new int[]{special}; e.rotationAt = 0; e.busyUntil = 0; e.fight.setNextAttack(0);
        Tick t = step(); e.fight.setNextAttack(10000); return t;
    }

    /** The platform transition, tick by tick: Telos 28963 and the player's jump 29009, then the landings 29010 / 28930. */
    static List<Tick> transition(Native950World w, Native950BTelosEncounter e, int nextPhase, boolean fall) {
        e.fight.setNextAttack(10000);
        adjacent(e); a.npc(e.npc, 2); step(); e.fight.setNextAttack(10000);
        e.npc.setHitpoints(nextPhase == 5 ? 1 : e.pool * (4 - e.phase) / 40 + 1);
        w.nativeCombat().abilityHit(a.player, e.npc, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1);
        List<Tick> ts = next(() -> e.transition, 4, "the phase " + (nextPhase - 1) + " floor is reached");
        Tick t0 = ts.get(ts.size() - 1);
        check(t0.npcAnim(fall ? 28964 : 28963) && t0.plrAnim(29009), "tick " + t0.n + ": Telos " + (fall ? "falls into the pool (28964)" : "smashes the platform (28963)") + " and the player jumps (29009)");
        if (fall) check(t0.mapAnim(6260), "tick " + t0.n + ": the splash 6260 on Telos's centre tile");
        ts = until(() -> e.phase == nextPhase, 8, "phase " + nextPhase + " begins");
        Tick land = ts.get(ts.size() - 1);
        check(land.plrAnim(29010), "tick " + land.n + ": the player lands with 29010");
        if (!fall) {
            check(land.npcAnim(28930), "tick " + land.n + ": Telos lands with 28930");
            ui(Integer.valueOf(nextPhase - 1).equals(land.varp(10949)) && Integer.valueOf(nextPhase - 1).equals(land.varbit(32640)), "tick " + land.n + ": the bar and the HUD show phase " + nextPhase + " (varp 10949 / varbit 32640 = " + (nextPhase - 1) + ")");
        }
        e.fight.setNextAttack(10000);
        return ts;
    }

    // =====================================================================================================================
    static void phaseTwo(Native950World w, Native950BTelosEncounter e) {
        transition(w, e, 2, false);
        steps(2); e.fight.setNextAttack(10000);
        check(!e.mechanics.streams.isEmpty() && e.mechanics.streams.get(0).colour == 1, "phase two starts the black stream");
        WorldTile onStream = e.mechanics.streams.get(0).path.get(0);
        a.player.setNextWorldTile(onStream);
        List<Tick> ts = until(() -> e.mechanics.playerStream == 1, 3, "standing in the black stream");
        ts.addAll(steps(1));
        ui(anyTick(ts, x -> x.buff(33653, 1)), "the debuff bar shows 'Black stream' 33653 (RUNCLIENTSCRIPT 10624)");
        WorldTile s0 = e.source(e.npc);
        a.player.setNextWorldTile(e.battle.tile(e.mechanics.free(new WorldTile(s0.getX() - 1, s0.getY() + 2, s0.getPlane()), 1)));
        ts = steps(3);
        ui(anyTick(ts, x -> x.buff(33653, 0)) && Native950BuffBar.shown(a.player, 33653) < 0, "leaving the stream removes 33653");
        // virus: cast 28959 + black orb 6263, entry 33656, DoT 6281, burst 6284 at expiry
        e.mechanics.virus(1); ts = steps(3);
        check(ts.get(0).npcAnim(28959) && ts.get(0).proj(6263), "tick " + ts.get(0).n + ": the black virus is cast with 28959 and the orb 6263");
        check(ts.get(0).flight(6263) == 2, "the virus orb arrives when the virus starts ticking (+2)");
        ui(anyTick(ts, x -> x.buff(33656, 1)), "the debuff bar shows the black virus 33656");
        check(anyTick(ts, x -> x.plrSpot(6281)), "the virus damage shows 6281 on the player");
        e.mechanics.virusUntil = e.now(); ts = steps(3);
        check(anyTick(ts, x -> x.plrSpot(6284)) && e.mechanics.virus < 0, "the unremoved virus bursts with 6284 (the 10x hit)");
        ui(anyTick(ts, x -> x.buff(33656, 0)), "and its entry is removed");
        e.fight.setNextAttack(10000);
        // barrage: two shots with the first projectile colour
        far(e, 4);
        e.mechanics.anima = 30; ts = new ArrayList<>(); ts.add(fire(e, Native950BTelosEncounter.ONSLAUGHT)); ts.addAll(steps(3));
        check(ts.get(0).npcAnim(28959) && ts.get(0).proj(5700) && ts.get(2).npcAnim(28959) && ts.get(2).proj(5700), "the barrage fires 5700 on ticks " + ts.get(0).n + " and " + ts.get(2).n);
        check(ts.get(0).flight(5700) == 1 && ts.get(2).flight(5700) == 1, "each barrage shot arrives with its hit (+1)");
        steps(2); e.fight.setNextAttack(10000);
    }

    static void phaseThree(Native950World w, Native950BTelosEncounter e) {
        transition(w, e, 3, false);
        List<Tick> ts = until(() -> !e.mechanics.adds.isEmpty() && e.mechanics.adds.get(0).fight != null, 4, "the first anima-golem arrives");
        e.fight.setNextAttack(10000);
        Native950BTelosMechanics.Add add = e.mechanics.adds.get(0);
        ts.addAll(steps(1));
        check(anyTick(ts, x -> x.npcAnim(29000)), "the anima-golem appears with 29000");
        WorldTile s = e.source(add.npc);
        a.player.setNextWorldTile(e.battle.tile(e.mechanics.free(new WorldTile(s.getX() - 1, s.getY(), s.getPlane()), 1))); steps(2);
        a.npc(add.npc, 2); step();
        add.npc.setHitpoints(1);
        w.nativeCombat().abilityHit(a.player, add.npc, 10000, false, Hit.HitLook.RANGE_DAMAGE, 1);
        ts = next(() -> add.collapsed, 4, "the anima-golem collapses");
        check(ts.get(ts.size() - 1).npcAnim(29004), "tick " + ts.get(ts.size() - 1).n + ": the collapse plays 29004 as it becomes 22919");
        ts = until(() -> !add.collapsed, 32, "the anima-golem rises");
        check(ts.get(ts.size() - 1).npcAnim(29005), "tick " + ts.get(ts.size() - 1).n + ": it rises with 29005");
        e.fight.setNextAttack(10000);
        e.mechanics.marker = 63; Tick m = step();
        ui(Integer.valueOf(e.mechanics.marker).equals(m.varbit(32639)), "tick " + m.n + ": phase 3 shows the marker (" + e.mechanics.marker + ") on the Telos HUD bar (varbit 32639)");
        ui(e.mechanics.redEdge() == 20, "the red end zones are the HUD's own 20% at 0% enrage (1770 script 12564)");
    }

    static void phaseFour(Native950World w, Native950BTelosEncounter e) {
        transition(w, e, 4, false);
        e.fight.setNextAttack(10000);
        e.mechanics.armourBreak(); List<Tick> ts = steps(2);
        ui(anyTick(ts, x -> x.buff(33651, 1)) && anyTick(ts, x -> Integer.valueOf(5).equals(x.varbit(32623))), "Armour Break shows 33651 with its stack number 5 (varbit 32623)");
        // fonts: the siphon channel, the bomb 28966 + 6276 and its impact 6277 two ticks later
        for (int font = 0; font < 3; font++) {
            e.fight.setNextAttack(10000);
            e.npc.setHitpoints(e.pool * (3 - font) / 160 + 1);
            adjacent(e); a.npc(e.npc, 2); step(); e.fight.setNextAttack(10000);
            w.nativeCombat().abilityHit(a.player, e.npc, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1);
            final int f = font;
            ts = next(() -> e.siphoning && e.mechanics.drainingFont == f, 4, "Telos siphons font " + font);
            ts.addAll(steps(1));
            NPC n = e.mechanics.fonts.get(font); WorldTile fs = e.source(n);
            a.player.setNextWorldTile(e.battle.tile(e.mechanics.free(new WorldTile(fs.getX() - 1, fs.getY(), 1), 1)));
            ts.addAll(steps(22));
            if (font == 0) {
                check(anyTick(ts, x -> x.npcAnim(28931)), "the font siphon plays 28931");
                check(anyTick(ts, x -> x.npcAnim(28966) && x.proj(6276) && x.flight(6276) == 2), "the font bomb is thrown with 28966 and 6276, arriving with the detonation (+2)");
                check(anyTick(ts, x -> x.plrSpot(6277)), "the font bomb impact 6277 shows on the player");
                check(anyTick(ts, x -> x.mapAnim(3810)), "the drained font raises its shield 3810");
            }
            check(e.fontsDone == font + 1 && !a.player.isDead(), "font " + font + " survived");
        }
        e.mechanics.clearPlayer(); steps(2);
        e.fight.setNextAttack(10000);
        adjacent(e); a.npc(e.npc, 2); step(); e.fight.setNextAttack(10000);
        e.npc.setHitpoints(1);
        w.nativeCombat().abilityHit(a.player, e.npc, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1);
        ts = next(() -> e.complete, 6, "the sub-100 kill");
        ts.addAll(steps(1));
        check(anyTick(ts, x -> x.npcAnim(28964)), "the phase-4 death plays 28964 (22891 deathAnim)");
        ui(anyTick(ts, x -> x.closed(571)) && anyTick(ts, x -> x.closed(639)), "the kill closes the boss bar (1477:571) and the Telos HUD (1477:639)");
        ui(anyTick(ts, x -> x.buff(33651, 0)) || Native950BuffBar.shown(a.player, 33651) < 0, "Armour Break's entry is gone after the kill");
    }

    // =====================================================================================================================
    static void fullEnrage(Native950World w, Native950BTelos m, WorldObject roots) {
        Native950BTelosRewards.claim(a.player); steps(3);
        a.object(roots, 1, 103521); steps(8); Native950BTelosAcceptance.reply(a, 13); steps(2); a.text("100"); steps(8);
        Native950BTelosEncounter e = m.encounter(a.player);
        check(e != null && e.enrage == 100, "a 100% enrage instance");
        a.player.setNextWorldTile(e.tile(3802, 7060, 0));
        List<Tick> ts = until(() -> e.awake && !e.transition, 8, "Telos wakes at 100%");
        ui(anyTick(ts, x -> Integer.valueOf(100).equals(x.varbit(32626))), "the HUD shows 'Enrage: 100%' (varbit 32626)");
        e.fight.setNextAttack(10000);
        for (int next = 2; next <= 4; next++) { transition(w, e, next, false); e.mechanics.clearPlayer(); steps(1); }
        for (int font = 0; font < 3; font++) {
            e.fight.setNextAttack(10000); e.npc.setHitpoints(e.pool * (3 - font) / 160 + 1);
            adjacent(e); a.npc(e.npc, 2); step(); e.fight.setNextAttack(10000);
            w.nativeCombat().abilityHit(a.player, e.npc, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1);
            steps(2); NPC n = e.mechanics.fonts.get(font); WorldTile fs = e.source(n);
            a.player.setNextWorldTile(e.battle.tile(e.mechanics.free(new WorldTile(fs.getX() - 1, fs.getY(), 1), 1))); steps(22);
            check(e.fontsDone == font + 1, "100%: font " + font);
        }
        ts = transition(w, e, 5, true);
        ts.addAll(until(() -> e.npc.getId() == 22908 && e.fight != null && e.fight.npc() == e.npc, 4, "the phase-5 Telos emerges"));
        ts.addAll(steps(2));
        check(anyTick(ts, x -> x.npcAnim(28941)), "phase 5: Telos emerges with 28941");
        ui(anyTick(ts, x -> Integer.valueOf(31380).equals(x.varp(10946)) && Integer.valueOf(100000).equals(x.varbit(53294))), "the bar switches to struct 31380 with 100,000 life points");
        ui(anyTick(ts, x -> Integer.valueOf(4).equals(x.varbit(32640))), "the HUD shows phase 5 (varbit 32640 = 4)");
        e.mechanics.clearPhase(); e.mechanics.rockAt = Long.MAX_VALUE; e.fight.setNextAttack(10000); steps(1);
        far(e, 3);
        e.p5Step = 1;                                      // past the golem wave, into its autos
        Tick t = autoNow(e);
        check(t.npcAnim(28950) && t.npcSpot(6250) && t.proj(6248) && t.flight(6248) == 2, "tick " + t.n + ": the phase-5 auto plays 28950 with 6250 and 6248, arriving on the damage tick (+2)");
        e.fight.setNextAttack(10000); steps(2);
        e.mechanics.finalBomb(); t = step();
        int c = e.mechanics.bombColour;
        check(t.npcAnim(28952) && t.npcSpot(6257 + c) && t.mapAnim(6251 + c), "tick " + t.n + ": the anima bomb charges with 28952, " + (6257 + c) + " on Telos and the orb " + (6251 + c));
        e.bombCharging = false; steps(2); e.busyUntil = e.now(); e.fight.setNextAttack(10000);
        // the fx preview command (registered by the module; on master the subcommand does not exist)
        String said = Native950BossDevCommand.run(a.player, new String[]{"telosfx", "boss.smp"});
        t = step();
        check(said != null && said.startsWith("Played SEQ 28942") && t.npcAnim(28942), "';;nxt boss telosfx boss.smp' replays 28942: " + said);
        check(String.valueOf(Native950BossDevCommand.run(a.player, new String[]{"telosfx", "list"})).contains("boss.smp=28942"), "';;nxt boss telosfx list' lists the roles");
        e.fight.setNextAttack(10000);
        adjacent(e); a.npc(e.npc, 2); step(); e.fight.setNextAttack(10000);
        e.npc.setHitpoints(1);
        w.nativeCombat().abilityHit(a.player, e.npc, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1);
        ts = next(() -> e.complete, 6, "the phase-5 kill");
        ts.addAll(steps(1));
        check(anyTick(ts, x -> x.npcAnim(28957)), "the final death plays 28957");
        ui(anyTick(ts, x -> x.closed(571)), "the bar closes on the kill");
    }

    // ------------------------------------------------------------------ decoding helpers
    /** NPC/PLAYER_INFO animation block: four 2-byte sequence slots, then the delay byte 0. */
    static byte[] anim(int sequence) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int slot = 0; slot < 4; slot++) { out.write(sequence >>> 8); out.write(sequence & 255); }
        out.write(0); return out.toByteArray();
    }
    static String kinds(List<Tick> ts) { StringBuilder o = new StringBuilder(); for (Tick t : ts) { o.append(" t").append(t.n).append(':'); for (Native950BossSeamAcceptance.Frame f : t.f) o.append(f.kind.name()).append(','); } return o.toString(); }
    static String vars(List<Tick> ts) {
        StringBuilder out = new StringBuilder();
        for (Tick t : ts) {
            out.append(" t").append(t.n).append(":");
            for (byte[] x : bodies(t.f, ServerPacket.VARP_LARGE)) out.append(" varp").append(((x[0] - 128) & 255) | ((x[1] & 255) << 8)).append('=').append(((x[4] & 255) << 24) | ((x[5] & 255) << 16) | ((x[2] & 255) << 8) | (x[3] & 255));
            for (byte[] x : bodies(t.f, ServerPacket.VARP_SMALL)) out.append(" varpS").append(((x[1] & 255) << 8) | ((x[2] - 128) & 255)).append('=').append((int) x[0]);
            for (byte[] x : bodies(t.f, ServerPacket.VARBIT_LARGE)) out.append(" varbit").append((x[4] & 255) | ((x[5] & 255) << 8)).append('=').append(be32(x, 0));
            for (byte[] x : bodies(t.f, ServerPacket.VARBIT_SMALL)) out.append(" varbitS").append((x[1] & 255) | ((x[2] & 255) << 8)).append('=').append((x[0] - 128) & 255);
        }
        return out.toString();
    }
    static int be32(byte[] x, int o) { return ((x[o] & 255) << 24) | ((x[o + 1] & 255) << 16) | ((x[o + 2] & 255) << 8) | (x[o + 3] & 255); }
    static List<byte[]> bodies(List<Native950BossSeamAcceptance.Frame> fs, ServerPacket kind) { List<byte[]> out = new ArrayList<>(); for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == kind) out.add(f.body); return out; }
    static boolean any(List<Native950BossSeamAcceptance.Frame> fs, ServerPacket kind, byte[] needle) { for (byte[] b : bodies(fs, kind)) if (contains(b, needle)) return true; return false; }
    static boolean contains(byte[] hay, byte[] needle) {
        outer: for (int i = 0; i + needle.length <= hay.length; i++) { for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer; return true; }
        return false;
    }
}
