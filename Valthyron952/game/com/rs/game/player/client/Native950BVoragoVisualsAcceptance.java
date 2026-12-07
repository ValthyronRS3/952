package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Vorago VISUALS (BOSS AV pass, av-vorago). One real encrypted session enters the Borehole (object click + dialogue
 * replies), crosses the lobby gaps, talks to and challenges the face, and fights on real world ticks in normal and hard
 * mode; every wired presentation role is asserted on the DECODED wire on its tick: NPC_INFO (sequence and spot blocks,
 * additions, removals and walk steps of Vorago's index, tracked with an independent client-side model of the retained
 * list), PLAYER_INFO (sequence and spot blocks), MAP_PROJANIM (graphic + the landing cycle = the damage/impact tick),
 * MAP_ANIM tile graphics and LOC_ADD_CHANGE scenery. Every decoder here is written from the 950 layouts, never the
 * server's encoders. The ids are literals on purpose (they are the cache facts under test), so this program compiles
 * against master, where it fails on its first visual check (negative control); {@code -Dvorago.visuals.soft=true}
 * reports every failed check instead of stopping.
 *
 * <p>Covered: the phase-one landing, explosive + non-homing blue bombs, magic bombs, no player-skeleton block sequence on
 * damaging hits (root cause 1), the climb and jump onto Vorago's back, the three jump-smashes (take-off, shadow, landing on
 * the re-add tick), the floor giving way and the fall, destroy tank smashes with the silent blue bomb, target link,
 * gravity fields flying into Vorago, Bring him down!, the destroy form and getting up; then every weekly special (ceiling
 * collapse, vitalis orb, green bomb, TeamSplit, The End, purple bombs, Scopulus enrage, stone clones) and the waterfall;
 * the final platform's pushes as walk steps (no removal) and the maul; hard mode's welcome bomb, all six weekly phases
 * opening on their own rotation special on real ticks, the hard waterfall and the first maul.
 */
public final class Native950BVoragoVisualsAcceptance {
    static int checks;
    static final boolean SOFT = Boolean.getBoolean("vorago.visuals.soft");
    static final boolean DEBUG = Boolean.getBoolean("vorago.visuals.debug");
    static final List<String> FAILED = new ArrayList<String>();
    static void check(boolean ok, String why) {
        checks++;
        if (!ok) { if (!SOFT) throw new AssertionError(why); FAILED.add(checks + " " + why); System.out.println("FAIL " + checks + " " + why); return; }
        System.out.println("ok " + checks + " " + why);
    }

    // Cache facts under test (fx.properties / presentation.tsv; guide = Beasts struct 28659 p4831 enum 9805).
    static final int VORAGO = 17182, DESTROY_FORM = 17184, SCOPULUS = 17185, VITALIS = 17157, CLONE = 17158;
    static final int MELEE = 20355, MAGIC = 20356, EXPLOSIVE = 20371, DESTROY_TANK = 20363, LINK = 20319, JUMP = 20365, LAND = 20367,
            CEILING = 20369, VITALIS_ORB = 20328, CHARGE = 20322, BLAST = 20323, BRING_DOWN = 20382, PULLED_DOWN = 20383, GET_UP = 20362,
            JUMPED_ON = 20376, MAUL_DEATH = 20352, HARD_MAUL = 25432, THE_END = 25434, END_SLAM = 25435, END_LEFT = 25436, END_LEFT_HOLD = 25437,
            END_RIGHT = 25438, END_RIGHT_HOLD = 25439, END_RELEASE = 25440, FACE_TALK = 20335, SCOPULUS_ENRAGE = 20344, VITALIS_RISE = 20381,
            CLONE_RISE = 18015, PLAYER_BLOCK_SEQ = 20338;
    static final int P_KNOCKBACK = 20338, P_FALL = 20402, P_FALL_LAND = 20401, P_JUMP_ON = 20311, P_MAUL = 20387, P_HARD_MAUL = 25433,
            P_BRING_DOWN = 20394, P_LET_GO = 20400;
    static final int S_MAGIC_LAUNCH = 4015, S_EXPLOSIVE_LAUNCH = 4022, S_DESTROY_TANK = 4018, S_LINK = 4011, S_JUMP = 4019, S_LAND = 4020,
            S_CEILING = 4021, S_VITALIS_LAUNCH = 4026, S_GREEN_LAUNCH = 4268, S_BLAST = 4013, S_GRAVITY_IMPACT = 4030, S_JUMPED_ON = 4032,
            S_DEATH = 4036, S_MAGIC_IMPACT = 4017, S_EXPLOSIVE_IMPACT = 4024, S_GREEN_IMPACT = 4270, S_VITALIS_IMPACT = 4028, S_LINKED = 4012,
            S_CEILING_SHADOW = 4025, S_JUMP_SHADOW = 4037, S_EXPLOSION = 3522, S_MAUL = 4035;
    static final int P_MAGIC = 4016, P_EXPLOSIVE = 4023, P_GREEN = 4269, P_PURPLE = 5326, P_VITALIS = 4027, P_GRAVITY = 4029;
    static final int L_CRACK_CENTRE = 84869, L_CRACK_EDGE = 84871, L_CRACK_CORNER = 84873, L_FALLING_ROCK = 84963, L_DEBRIS = 84962,
            L_GRAVITY = 84959, L_WATERFALL = 84967;
    static final int NPC_BITS = 7, HP = 50000;

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.9));
            Native950World world = Native950World.getInstance();
            world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-vorago-visuals-"));
            world.execute(() -> { run(world, store); return null; }).get(1800, TimeUnit.SECONDS);
            if (!FAILED.isEmpty()) { System.out.println("FAILED " + FAILED.size() + " of " + checks + " checks: " + FAILED); System.exit(1); }
            System.out.println("PASS Native950BVoragoVisualsAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); if (!FAILED.isEmpty()) System.out.println("FAILED " + FAILED.size() + " of " + checks + " checks: " + FAILED); System.exit(1); }
    }

    // ------------------------------------------------------------------ frames per tick, and an independent NPC list model

    static Native950BossSeamAcceptance.Client a;
    static int tickNo;
    static final Map<Integer, List<Native950BossSeamAcceptance.Frame>> BY_TICK = new HashMap<Integer, List<Native950BossSeamAcceptance.Frame>>();
    /** The player's tile after each tick. */
    static final Map<Integer, WorldTile> WHERE = new HashMap<Integer, WorldTile>();
    /** The client's retained NPC list (indexes, in order), rebuilt from every NPC_INFO the session received. */
    static final List<Integer> LOCAL = new ArrayList<Integer>();
    /** Per tick: NPC index -> events "add:<type>", "remove", "walk", "run", "step". */
    static final Map<Integer, Map<Integer, List<String>>> EVENTS = new HashMap<Integer, Map<Integer, List<String>>>();
    static int frameCursor;

    static List<Native950BossSeamAcceptance.Frame> tick() {
        a.player.setHitpoints(HP);
        return rawTick();
    }
    static List<Native950BossSeamAcceptance.Frame> rawTick() {
        int from = a.frames.size();
        Native950BossSeamAcceptance.tick(1);
        tickNo++;
        List<Native950BossSeamAcceptance.Frame> got = new ArrayList<Native950BossSeamAcceptance.Frame>(a.frames.subList(from, a.frames.size()));
        BY_TICK.put(tickNo, got);
        WHERE.put(tickNo, new WorldTile(a.player));
        model(tickNo, got);
        frameCursor = a.frames.size();
        if (DEBUG) System.out.println("tick " + tickNo + " " + describe(got));
        return got;
    }
    static void ticks(int n) { for (int i = 0; i < n; i++) tick(); }
    static List<Native950BossSeamAcceptance.Frame> at(int t) { List<Native950BossSeamAcceptance.Frame> f = BY_TICK.get(t); return f == null ? Collections.<Native950BossSeamAcceptance.Frame>emptyList() : f; }

    static void model(int t, List<Native950BossSeamAcceptance.Frame> frames) {
        for (Native950BossSeamAcceptance.Frame f : frames) {
            if (f.kind != ServerPacket.NPC_INFO) continue;
            Map<Integer, List<String>> ev = EVENTS.get(t);
            if (ev == null) EVENTS.put(t, ev = new HashMap<Integer, List<String>>());
            Bits r = new Bits(f.body);
            int retained = r.read(8);
            List<Integer> kept = new ArrayList<Integer>();
            for (int i = 0; i < retained; i++) {
                int index = i < LOCAL.size() ? LOCAL.get(i) : -1;
                if (r.read(1) == 0) { kept.add(index); continue; }
                int selector = r.read(2);
                if (selector == 0) { kept.add(index); continue; }
                if (selector == 1) { r.read(3); r.read(1); event(ev, index, "walk"); kept.add(index); continue; }
                if (selector == 2) {
                    if (r.read(1) == 0) { r.read(3); r.read(1); event(ev, index, "step"); }
                    else { r.read(3); r.read(3); r.read(1); event(ev, index, "run"); }
                    kept.add(index); continue;
                }
                event(ev, index, "remove");
            }
            for (int i = retained; i < LOCAL.size(); i++) event(ev, LOCAL.get(i), "remove");
            LOCAL.clear(); LOCAL.addAll(kept);
            while (r.remaining() >= 16) {
                int index = r.read(16);
                if (index == 65535) break;
                r.read(NPC_BITS); r.read(1); r.read(3);
                int type = r.read(16);
                r.read(2); r.read(1); r.read(NPC_BITS);
                LOCAL.add(index);
                event(ev, index, "add:" + type);
            }
        }
    }
    static void event(Map<Integer, List<String>> ev, int index, String what) { List<String> l = ev.get(index); if (l == null) ev.put(index, l = new ArrayList<String>()); l.add(what); }
    static List<String> events(int t, NPC n) { Map<Integer, List<String>> ev = EVENTS.get(t); List<String> l = ev == null || n == null ? null : ev.get(n.getIndex()); return l == null ? Collections.<String>emptyList() : l; }
    static boolean added(int t, NPC n, int type) { return events(t, n).contains("add:" + type); }
    static boolean removed(int t, NPC n) { return events(t, n).contains("remove"); }
    static boolean walked(int t, NPC n) { return events(t, n).contains("walk") || events(t, n).contains("step") || events(t, n).contains("run"); }
    static final class Bits {
        final byte[] data; int pos;
        Bits(byte[] data) { this.data = data; }
        int remaining() { return data.length * 8 - pos; }
        int read(int n) { int v = 0; for (int i = 0; i < n; i++, pos++) v = (v << 1) | ((data[pos >>> 3] >>> (7 - (pos & 7))) & 1); return v; }
    }

    // ------------------------------------------------------------------ independent block encoders / packet decoders

    static void smart(ByteArrayOutputStream out, int value) {
        if (value < 0x7FFF) { out.write(value >>> 8 & 255); out.write(value & 255); return; }
        int v = value | 0x80000000; out.write(v >>> 24 & 255); out.write(v >>> 16 & 255); out.write(v >>> 8 & 255); out.write(v & 255);
    }
    /** NPC_INFO bit 3 / PLAYER_INFO animation: four smart ids (new Animation(id) fills every slot), then delay 0. */
    static byte[] seqBlock(int seq) { ByteArrayOutputStream o = new ByteArrayOutputStream(); for (int i = 0; i < 4; i++) smart(o, seq); o.write(0); return o.toByteArray(); }
    /** NPC_INFO spot addition record: slot, id BE with +128 on the low byte, height/delay 0, rotation 128 - 0. */
    static byte[] npcSpotRecord(int slot, int id) { return new byte[]{(byte) slot, (byte) (id >>> 8), (byte) (id + 128), 0, 0, 0, 0, (byte) 0x80}; }
    /** PLAYER_INFO spot record: 128 - slot, id LE with +128 on the low byte, packed 0, rotation 0. */
    static byte[] playerSpotRecord(int slot, int id) { return new byte[]{(byte) (128 - slot), (byte) (id + 128), (byte) (id >>> 8), 0, 0, 0, 0, 0}; }
    static boolean contains(byte[] hay, byte[] needle) { outer: for (int i = 0; i + needle.length <= hay.length; i++) { for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer; return true; } return false; }
    static boolean any(List<Native950BossSeamAcceptance.Frame> fs, ServerPacket kind, byte[] needle) { for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == kind && contains(f.body, needle)) return true; return false; }
    static boolean npcSeq(List<Native950BossSeamAcceptance.Frame> fs, int seq) { return any(fs, ServerPacket.NPC_INFO, seqBlock(seq)); }
    static boolean playerSeq(List<Native950BossSeamAcceptance.Frame> fs, int seq) { return any(fs, ServerPacket.PLAYER_INFO, seqBlock(seq)); }
    static boolean npcSpot(List<Native950BossSeamAcceptance.Frame> fs, int id) { for (int s = 0; s < 4; s++) if (any(fs, ServerPacket.NPC_INFO, npcSpotRecord(s, id))) return true; return false; }
    static boolean playerSpot(List<Native950BossSeamAcceptance.Frame> fs, int id) { for (int s = 0; s < 4; s++) if (any(fs, ServerPacket.PLAYER_INFO, playerSpotRecord(s, id))) return true; return false; }
    /** MAP_PROJANIM: graphic at bytes 6-7, start/end client cycles at 10-11 / 12-13; returns {start, end} per shot. */
    static List<int[]> proj(List<Native950BossSeamAcceptance.Frame> fs, int gfx) {
        List<int[]> out = new ArrayList<int[]>();
        for (Native950BossSeamAcceptance.Frame f : fs)
            if (f.kind == ServerPacket.MAP_PROJANIM && ((f.body[6] & 255) << 8 | (f.body[7] & 255)) == gfx)
                out.add(new int[]{(f.body[10] & 255) << 8 | (f.body[11] & 255), (f.body[12] & 255) << 8 | (f.body[13] & 255)});
        return out;
    }
    static boolean projEnds(List<Native950BossSeamAcceptance.Frame> fs, int gfx, int ticks) { for (int[] p : proj(fs, gfx)) if (p[1] == ticks * 30) return true; return false; }
    static String ends(List<Native950BossSeamAcceptance.Frame> fs, int gfx) { StringBuilder b = new StringBuilder("["); for (int[] p : proj(fs, gfx)) b.append(p[0]).append("->").append(p[1]).append(' '); return b.append(']').toString(); }
    /** MAP_ANIM: graphic BE at bytes 1-2. */
    static int mapAnims(List<Native950BossSeamAcceptance.Frame> fs, int gfx) { int n = 0; for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.MAP_ANIM && ((f.body[1] & 255) << 8 | (f.body[2] & 255)) == gfx) n++; return n; }
    /** LOC_ADD_CHANGE: offset, id bits 16-23, 24-31, 0-7, 8-15, shape/rotation+128. */
    static int locAdds(List<Native950BossSeamAcceptance.Frame> fs, int id) {
        int n = 0;
        for (Native950BossSeamAcceptance.Frame f : fs)
            if (f.kind == ServerPacket.LOC_ADD_CHANGE && f.body.length >= 6 && ((f.body[2] & 255) << 24 | (f.body[1] & 255) << 16 | (f.body[4] & 255) << 8 | (f.body[3] & 255)) == id) n++;
        return n;
    }
    /** CLIENT_SETVARC_SMALL (id LE, 128 - value) / _LARGE (id>>>8, id+128, v>>>16, v>>>24, v, v>>>8): the last value of varc {@code id}, or null. */
    static Integer varc(List<Native950BossSeamAcceptance.Frame> fs, int id) {
        Integer out = null;
        for (Native950BossSeamAcceptance.Frame f : fs) {
            if (f.kind == ServerPacket.CLIENT_SETVARC_SMALL && ((f.body[0] & 255) | (f.body[1] & 255) << 8) == id) out = 128 - (f.body[2] & 255);
            if (f.kind == ServerPacket.CLIENT_SETVARC_LARGE && ((f.body[0] & 255) << 8 | ((f.body[1] - 128) & 255)) == id)
                out = (f.body[3] & 255) << 24 | (f.body[2] & 255) << 16 | (f.body[5] & 255) << 8 | (f.body[4] & 255);
        }
        return out;
    }
    /** IF_OPENSUB: parent u32 BE at 0-3, interface id+128 / id>>>8 at 16-17. */
    static boolean opened(List<Native950BossSeamAcceptance.Frame> fs, int parent, int component, int iface) {
        for (Native950BossSeamAcceptance.Frame f : fs)
            if (f.kind == ServerPacket.IF_OPENSUB && ((f.body[0] & 255) << 24 | (f.body[1] & 255) << 16 | (f.body[2] & 255) << 8 | (f.body[3] & 255)) == (parent << 16 | component)
                    && (((f.body[16] - 128) & 255) | (f.body[17] & 255) << 8) == iface) return true;
        return false;
    }
    /** IF_CLOSESUB: hash (b0 = h>>>16, b1 = h>>>24, b2 = h, b3 = h>>>8). */
    static boolean closed(List<Native950BossSeamAcceptance.Frame> fs, int parent, int component) {
        for (Native950BossSeamAcceptance.Frame f : fs)
            if (f.kind == ServerPacket.IF_CLOSESUB && ((f.body[1] & 255) << 24 | (f.body[0] & 255) << 16 | (f.body[3] & 255) << 8 | (f.body[2] & 255)) == (parent << 16 | component)) return true;
        return false;
    }
    static String describe(List<Native950BossSeamAcceptance.Frame> fs) {
        StringBuilder d = new StringBuilder();
        int[] seqs = {MELEE, MAGIC, EXPLOSIVE, DESTROY_TANK, LINK, JUMP, LAND, CEILING, VITALIS_ORB, CHARGE, BLAST, BRING_DOWN, PULLED_DOWN, GET_UP, JUMPED_ON,
                MAUL_DEATH, HARD_MAUL, THE_END, END_SLAM, END_LEFT, END_LEFT_HOLD, END_RIGHT, END_RIGHT_HOLD, END_RELEASE, FACE_TALK, SCOPULUS_ENRAGE, VITALIS_RISE, CLONE_RISE, PLAYER_BLOCK_SEQ};
        for (int s : seqs) if (npcSeq(fs, s)) d.append(" npc").append(s);
        for (int s : new int[]{P_KNOCKBACK, P_FALL, P_FALL_LAND, P_JUMP_ON, P_MAUL, P_HARD_MAUL, P_BRING_DOWN, P_BRING_DOWN + 1, P_BRING_DOWN + 2, P_BRING_DOWN + 3, P_BRING_DOWN + 4, P_BRING_DOWN + 5, P_LET_GO})
            if (playerSeq(fs, s)) d.append(" plr").append(s);
        for (int s : new int[]{S_MAGIC_LAUNCH, S_EXPLOSIVE_LAUNCH, S_DESTROY_TANK, S_LINK, S_JUMP, S_LAND, S_CEILING, S_VITALIS_LAUNCH, S_GREEN_LAUNCH, S_BLAST, S_GRAVITY_IMPACT, S_JUMPED_ON, S_DEATH})
            if (npcSpot(fs, s)) d.append(" nspot").append(s);
        for (int s : new int[]{S_MAGIC_IMPACT, S_EXPLOSIVE_IMPACT, S_GREEN_IMPACT, S_VITALIS_IMPACT, S_LINKED, S_EXPLOSION, S_MAUL})
            if (playerSpot(fs, s)) d.append(" pspot").append(s);
        for (int g : new int[]{P_MAGIC, P_EXPLOSIVE, P_GREEN, P_PURPLE, P_VITALIS, P_GRAVITY}) if (!proj(fs, g).isEmpty()) d.append(" proj").append(g).append(ends(fs, g));
        for (int g : new int[]{S_CEILING_SHADOW, S_JUMP_SHADOW, S_EXPLOSION, S_MAGIC_IMPACT, S_VITALIS_IMPACT}) if (mapAnims(fs, g) > 0) d.append(" map").append(g).append('x').append(mapAnims(fs, g));
        for (int l : new int[]{L_CRACK_CENTRE, L_CRACK_EDGE, L_CRACK_CORNER, L_FALLING_ROCK, L_DEBRIS, L_GRAVITY, L_WATERFALL}) if (locAdds(fs, l) > 0) d.append(" loc").append(l).append('x').append(locAdds(fs, l));
        Map<Integer, List<String>> ev = EVENTS.get(tickNo);
        if (ev != null && e != null && e.npc != null && ev.get(e.npc.getIndex()) != null) d.append(" vorago").append(ev.get(e.npc.getIndex()));
        return d.toString();
    }

    // ------------------------------------------------------------------ fixture helpers (server-side setup only)

    static Native950BVoragoEncounter e;
    static void hold() { if (e.fight != null) e.fight.setNextAttack(10000); e.busyUntil = Long.MAX_VALUE; }
    static void release() { e.busyUntil = 0; if (e.fight != null) e.fight.setNextAttack(0); }
    /** Starts a mechanic inside the next world tick (a battle timer runs with the fight, as the encounter itself does). */
    static void inTick(Runnable r) { e.battle.after(0, "visuals acceptance", b -> r.run()); }
    /** Runs up to {@code max} ticks until {@code seq} is on NPC_INFO; returns that tick or -1. */
    static int untilNpcSeq(int seq, int max) { for (int i = 0; i < max; i++) { if (npcSeq(tick(), seq)) return tickNo; } return -1; }
    static int untilPlayerSeq(int seq, int max) { for (int i = 0; i < max; i++) { if (playerSeq(tick(), seq)) return tickNo; } return -1; }
    static int untilProj(int gfx, int max) { for (int i = 0; i < max; i++) { if (!proj(tick(), gfx).isEmpty()) return tickNo; } return -1; }
    static int firstNpcSeq(int from, int to, int seq) { for (int t = from; t <= to; t++) if (npcSeq(at(t), seq)) return t; return -1; }
    static List<Integer> npcSeqTicks(int from, int to, int seq) { List<Integer> out = new ArrayList<Integer>(); for (int t = from; t <= to; t++) if (npcSeq(at(t), seq)) out.add(t); return out; }
    static void move(WorldTile t) { a.player.resetWalkSteps(); a.player.setNextWorldTile(new WorldTile(t)); for (int i = 0; i < 3 && !a.player.matches(t); i++) tick(); }
    static void killPhase(Native950World world) {
        hold();
        WorldTile s = e.source(e.npc);
        move(e.tile(s.getX() - 1, s.getY() + 2));
        ticks(1);
        e.npc.setHitpoints(1);
        world.nativeCombat().abilityHit(a.player, e.npc, 100000, false, Hit.HitLook.RANGE_DAMAGE, 1);
    }
    /** Kills the current phase and runs the real transition; holds Vorago on the tick the next phase begins. Returns the kill tick. */
    static int advance(Native950World world) {
        int phase = e.phase;
        killPhase(world);
        int t0 = tickNo;
        for (int i = 0; i < 40 && e.phase == phase; i++) tick();
        check(e.phase == phase + 1, "phase " + phase + " ends: the transition reaches phase " + (phase + 1));
        hold();
        ticks(3);
        return t0;
    }
    /** Engages an add with the encrypted Attack and kills it with one ability hit. */
    static void killAdd(Native950World world, Native950BVoragoMechanics.Add ad) {
        WorldTile s = e.source(ad.npc);
        move(e.tile(s.getX() - 1, s.getY()));
        ticks(1);
        a.npc(ad.npc, 2);
        ticks(2);
        ad.npc.setHitpoints(1);
        world.nativeCombat().abilityHit(a.player, ad.npc, 200000, false, Hit.HitLook.RANGE_DAMAGE, 1);
    }
    static final Native950MeleeCombat.Rolls HITTING = new Native950MeleeCombat.Rolls() {
        public boolean accurate(long attack, long defence) { return true; }
        public int damage(int maximum) { return Math.max(1, maximum / 4); }
    };

    static void run(Native950World world, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        world.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(world, "voragovis", 1, new int[]{19, 29, 43, 47}, Native950BVorago.OUT, content, store, bank);
        try {
            Native950BVorago m = (Native950BVorago) Native950BossRegistry.module("vorago");
            check(m != null, "Vorago module registered " + Native950BossRegistry.failures());
            m.verifyCacheBindings();
            check(true, "fx roles verified: presentation.tsv kinds, Vorago skeleton 3855 / Scopulus-Vitalis 3856 / player 0, Vorago's profile sequences on his own skeleton");
            for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(a.player, skill, 99);
            a.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(861));
            a.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS, new Item(882, 10000));
            a.player.getAppearence().generateAppearenceData();
            a.player.getCombatDefinitions().setAutoRetaliate(false);
            normalMode(world, m);
            hardMode(world, m);
            check(Native950BossHooks.failures().isEmpty(), "no isolated boss hook failures " + Native950BossHooks.failures());
            a.healthy("Vorago visuals");
        } finally {
            world.releaseForTest(a.session); a.released = true;
        }
    }

    static Native950BVoragoEncounter enter(Native950BVorago m, boolean hard) {
        WorldObject door = Native950BossSeamAcceptance.objectAt(17819, new WorldTile(2972, 3433, 0));
        check(door != null, "the real Borehole entrance 17819");
        a.object(door, 3, 17819);
        ticks(4);
        Native950BossInstanceWindowAcceptance.awaitWindow(a); if (hard) Native950BossInstanceWindowAcceptance.press(a, 4); Native950BossInstanceWindowAcceptance.startOpen(a);
        ticks(8);
        Native950BVoragoEncounter enc = m.encounter(a.player);
        check(enc != null && enc.hard() == hard && enc.face != null, "encrypted Private encounter + " + (hard ? "Hard" : "Normal") + " mode reply builds the instance with the lobby face");
        return enc;
    }
    /** Talks to the face (face-talk sequence), challenges, and waits for the phase-one landing; returns Vorago's arrival tick. */
    static int challenge(boolean talk) {
        move(e.tile(3043, 6129));
        ticks(1);
        Native950BVorago.setFlags(a.player, 0, Native950BVorago.flags(a.player, 0) | 3); // BOSSAUTH vorago: eligible (Challenge needs it)
        a.npc(e.face, talk ? 1 : 3);
        int talked = -1;
        for (int i = 0; i < 3; i++) if (npcSeq(tick(), FACE_TALK)) talked = tickNo;
        if (talk) {
            check(talked > 0, "the lobby face speaks: NPC_INFO sequence " + FACE_TALK + " (skeleton 3855, face sound block) on the Talk-to tick");
            // BOSSAUTH vorago: the face now speaks Transcript:Vorago - an eligible player walks "What are you doing here?" ->
            // "Can I face you?" -> "So, do we fight?" -> "We fight." (hard mode: the three-line greeting, then "We fight.")
            Native950BVorago.setFlags(a.player, 0, Native950BVorago.flags(a.player, 0) | 3);
            if (e.hard()) Native950BVoragoAcceptance.walk(a, 1); else Native950BVoragoAcceptance.walk(a, 2, 2, 1);
        }
        int arrival = -1, landed = -1;
        for (int i = 0; i < 40 && arrival < 0; i++) { tick(); if (landed < 0 && playerSeq(at(tickNo), P_FALL_LAND)) landed = tickNo; if (e.npc != null) arrival = tickNo; }
        check(arrival > 0 && e.phase == 1, "the challenge admits the player and Vorago arrives in phase one");
        check(landed > 0 && e.source(WHERE.get(landed)).matches(new WorldTile(3104, 6105, 0)) && !e.source(WHERE.get(landed - 1)).matches(new WorldTile(3104, 6105, 0)),
                "the challenger drops into the arena and lands (" + P_FALL_LAND + ") on the tick they arrive (" + (landed < 0 ? null : e.source(WHERE.get(landed))) + ")");
        return arrival;
    }

    // ------------------------------------------------------------------ normal mode

    static void normalMode(Native950World world, Native950BVorago m) {
        e = enter(m, false);
        int[][] gaps = {{3043, 6103}, {3044, 6107}, {3047, 6112}};
        for (int[] g : gaps) { WorldObject gap = Native950BossSeamAcceptance.objectAt(84826, e.tile(g[0], g[1])); a.object(gap, 1, 84826); ticks(10); }
        int arrival = challenge(true);
        List<Native950BossSeamAcceptance.Frame> f = at(arrival);
        check(added(arrival, e.npc, VORAGO) && npcSeq(f, LAND) && npcSpot(f, S_LAND),
                "phase one: Vorago's addition record carries the landing " + LAND + " + spot " + S_LAND + " (tick " + arrival + ": " + describe(f) + ")");

        // ---- the phase-one rotation on real ticks: explosive bomb first, then magic bombs
        int red = untilNpcSeq(EXPLOSIVE, 12);
        check(red > 0, "phase one opens with the explosive bomb: sequence " + EXPLOSIVE + " (guide 30715)");
        f = at(red);
        check(npcSpot(f, S_EXPLOSIVE_LAUNCH), "explosive bomb: launch spot " + S_EXPLOSIVE_LAUNCH + " (guide p4836 20372 / p4837 86775) with the cast");
        check(projEnds(f, P_EXPLOSIVE, 4), "explosive bomb: MAP_PROJANIM " + P_EXPLOSIVE + " lands at 120 cycles = the 4-tick explosion " + ends(f, P_EXPLOSIVE));
        check(projEnds(f, P_MAGIC, 2), "explosive bomb: the non-homing blue bomb " + P_MAGIC + " lands on the ground tile at 60 cycles = its 2-tick hit " + ends(f, P_MAGIC));
        List<Native950BossSeamAcceptance.Frame> f2 = tick(), f3 = tick(), f4 = tick(), f5 = tick();
        check(mapAnims(f3, S_MAGIC_IMPACT) == 1 && mapAnims(f2, S_MAGIC_IMPACT) == 0, "the ground blue bomb explodes (MAP_ANIM " + S_MAGIC_IMPACT + ") on its landing tick +2");
        check(playerSpot(f5, S_EXPLOSIVE_IMPACT) && mapAnims(f5, S_EXPLOSION) == 1 && !playerSpot(f4, S_EXPLOSIVE_IMPACT),
                "the explosive bomb bursts on the player (spot " + S_EXPLOSIVE_IMPACT + ") with the explosion " + S_EXPLOSION + " on its tile at +4");
        int blue = untilNpcSeq(MAGIC, 8);
        check(blue > 0, "then a magic bomb: sequence " + MAGIC + " (guide 30714)");
        f = at(blue);
        check(npcSpot(f, S_MAGIC_LAUNCH) && projEnds(f, P_MAGIC, 3), "magic bomb: launch spot " + S_MAGIC_LAUNCH + " and MAP_PROJANIM " + P_MAGIC + " landing at 90 cycles = the 3-tick explosion " + ends(f, P_MAGIC));
        List<Native950BossSeamAcceptance.Frame> b1 = tick(), b2 = tick();
        a.player.setHitpoints(HP);
        List<Native950BossSeamAcceptance.Frame> b3 = rawTick();
        int after3 = a.player.getHitpoints();
        a.player.setHitpoints(HP);
        rawTick();
        int after4 = a.player.getHitpoints();
        check(playerSpot(b3, S_MAGIC_IMPACT) && !playerSpot(b2, S_MAGIC_IMPACT) && !playerSpot(b1, S_MAGIC_IMPACT),
                "magic bomb: the explosion spot " + S_MAGIC_IMPACT + " on the player on the landing tick (+3)");
        check(after3 == HP && after4 < HP, "the magic damage registers one tick after the explosion starts (wiki), " + after3 + " -> " + after4);

        // ---- root cause 1: damaging hits no longer play the player-skeleton knockback 20338 on Vorago
        hold();
        world.nativeCombat().rollsForTest(HITTING);
        WorldTile s = e.source(e.npc);
        move(e.tile(s.getX() - 1, s.getY() + 2));
        ticks(2);
        int hp = e.fight.lifePoints();
        a.clearSaid();
        a.npc(e.npc, 2);
        boolean block = false;
        int from = tickNo + 1;
        for (int i = 0; i < 12; i++) block |= npcSeq(tick(), PLAYER_BLOCK_SEQ);
        world.nativeCombat().cancelAttack(a.player);
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        ticks(2);
        check(e.fight.lifePoints() < hp, "the encrypted Attack lands damaging hits on Vorago (" + hp + " -> " + e.fight.lifePoints() + ") " + a.messages());
        check(!block, "root cause 1: no NPC_INFO between ticks " + from + " and " + tickNo + " carries the player-skeleton sequence 20338 on Vorago (profiles.tsv blockAnim -1)");

        // ---- the live-check previews: ;;nxt boss voragofx list | <role> | seq <id> (visual only, allow-listed ids)
        String list = Native950BossDevCommand.run(a.player, new String[]{"voragofx", "list"});
        check(list.contains("jumpGfx") && list.contains("theEndRightArm") && list.contains("crackCentre"), "voragofx list names the roles: " + list.substring(0, Math.min(80, list.length())) + "...");
        String said = Native950BossDevCommand.run(a.player, new String[]{"voragofx", "jumpGfx"});
        f = tick();
        check(said.startsWith("Played jumpGfx = 4019") && npcSpot(f, S_JUMP), "voragofx jumpGfx plays spot 4019 on Vorago (" + said + ")");
        said = Native950BossDevCommand.run(a.player, new String[]{"voragofx", "seq", "20360"});
        f = tick();
        check(npcSeq(f, 20360), "voragofx seq 20360 previews an UNBOUND Vorago-skeleton candidate (" + said + ")");
        said = Native950BossDevCommand.run(a.player, new String[]{"voragofx", "seq", "20338"});
        f = tick();
        check(playerSeq(f, 20338) && !npcSeq(f, 20338), "a player-skeleton id previews on the player, never on Vorago (" + said + ")");
        check(Native950BossDevCommand.run(a.player, new String[]{"voragofx", "spot", "1"}).contains("not a Vorago presentation.tsv row"), "an unlisted id is refused");

        // ---- the climb and the jump onto Vorago's back (first weapon piece)
        WorldObject squeeze = Native950BossSeamAcceptance.objectAt(84828, e.tile(3091, 6110));
        move(e.tile(3092, 6110)); a.object(squeeze, 1, 84828); ticks(4);
        a.object(Native950BossSeamAcceptance.objectAt(84827, e.tile(3087, 6110)), 1, 84827); ticks(10);
        a.object(Native950BossSeamAcceptance.objectAt(84827, e.tile(3086, 6119)), 1, 84827); ticks(14);
        a.object(Native950BossSeamAcceptance.objectAt(84826, e.tile(3090, 6131)), 1, 84826); ticks(8);
        check(e.climbers.get(a.player) != null && e.climbers.get(a.player) == 3, "the player climbs to the ledge");
        a.object(Native950BossSeamAcceptance.objectAt(84958, e.tile(3099, 6123)), 1, 84825);
        int jumped = untilPlayerSeq(P_JUMP_ON, 12);
        check(jumped > 0 && e.pieceA, "jump on Vorago's back: PLAYER_INFO sequence " + P_JUMP_ON + " (holding the piece 28600)");
        f = at(jumped);
        check(npcSeq(f, JUMPED_ON) && npcSpot(f, S_JUMPED_ON), "the same tick Vorago plays " + JUMPED_ON + " with the weapon-piece spot " + S_JUMPED_ON);
        WorldTile ledge = new WorldTile(a.player);
        ticks(15);
        check(a.player.matches(ledge), "the jumper stays on Vorago's back while the 17-tick sequence plays");
        ticks(3);
        check(e.source(a.player).matches(new WorldTile(3099, 6117, 0)), "and dismounts beside Vorago when it ends (" + e.source(a.player) + ")");

        // ---- three jump-smashes, the floor gives way, everyone falls; Vorago crashes down on the next floor
        int t0 = advance(world);
        List<Integer> jumps = npcSeqTicks(t0, tickNo, JUMP);
        check(jumps.size() == 3 && jumps.get(1) - jumps.get(0) >= 5 && jumps.get(2) - jumps.get(1) >= 5, "three jump-smash take-offs (sequence " + JUMP + ", guide 30717), each clear of the previous landing " + jumps);
        for (int j : jumps) {
            f = at(j);
            check(npcSpot(f, S_JUMP) && mapAnims(f, S_JUMP_SHADOW) == 1, "take-off at " + j + ": jump spot " + S_JUMP + " (guide p4836 20366 / 86779) and the landing shadow " + S_JUMP_SHADOW);
            check(removed(j + 3, e.npc) && added(j + 4, e.npc, VORAGO) && npcSeq(at(j + 4), LAND) && npcSpot(at(j + 4), S_LAND),
                    "landing: the teleport removes Vorago at " + (j + 3) + " and his re-addition at " + (j + 4) + " carries " + LAND + " + " + S_LAND);
        }
        int crack = -1;
        for (int t = t0; t <= tickNo && crack < 0; t++) if (locAdds(at(t), L_CRACK_CENTRE) > 0) crack = t;
        check(crack > 0 && locAdds(at(crack), L_CRACK_CENTRE) == 1 && locAdds(at(crack), L_CRACK_EDGE) == 4 && locAdds(at(crack), L_CRACK_CORNER) == 4,
                "the floor gives way: 1 centre + 4 edge + 4 corner crack locs (84869/84871/84873) at " + crack);
        check(playerSeq(at(crack), P_FALL) && playerSeq(at(crack + 2), P_FALL_LAND) && e.source(WHERE.get(crack + 2)).getDistance(e.source(WHERE.get(crack + 1))) > 20,
                "the player falls (" + P_FALL + ") and lands (" + P_FALL_LAND + ") on the tick they arrive on the next floor");
        check(removed(crack + 2, e.npc) && added(crack + 3, e.npc, VORAGO) && npcSeq(at(crack + 3), LAND) && npcSpot(at(crack + 3), S_LAND),
                "Vorago crashes down on the next floor: moved as the players land, re-added with " + LAND + " + " + S_LAND + " at " + (crack + 3));

        // ---- phase two on real ticks: destroy tank smashes (with the silent magic bomb), target link and the gravity field
        move(e.tile(e.source(e.npc).getX() - 1, e.source(e.npc).getY() + 2));
        release();
        int smash = untilNpcSeq(DESTROY_TANK, 10);
        check(smash > 0 && npcSpot(at(smash), S_DESTROY_TANK), "destroy tank: sequence " + DESTROY_TANK + " + spot " + S_DESTROY_TANK + " (guide 30718)");
        ticks(18);
        List<Integer> smashes = npcSeqTicks(smash, tickNo, DESTROY_TANK);
        check(smashes.equals(Arrays.asList(smash, smash + 2, smash + 8, smash + 10, smash + 16)), "five smashes at 0/2/8/10/16 " + smashes);
        check(!proj(at(smash + 2), P_MAGIC).isEmpty() && !npcSpot(at(smash + 2), S_MAGIC_LAUNCH) && !npcSeq(at(smash + 2), MAGIC),
                "the magic bomb between smashes 2 and 3 flies without a cast (wiki: 'It has no animation')");
        int link = untilNpcSeq(LINK, 24);
        check(link > 0 && npcSpot(at(link), S_LINK) && playerSpot(at(link), S_LINKED), "target link: " + LINK + " + " + S_LINK + " (guide 30719) and the link spot " + S_LINKED + " on the player");
        check(locAdds(at(link), L_GRAVITY) == 1 && e.gravity != null && e.gravity.live(), "a gravity field appears with the link");
        hold();
        for (int field = 0; field < 2; field++) {
            if (field == 1) { e.gravity(); tick(); }
            WorldTile g = e.source(e.gravity.object());
            e.fight.teleport(e.battle.tile(e.mechanics.free(new WorldTile(g.getX() - 5, g.getY(), 0), 5)));
            move(e.tile(g.getX(), g.getY() - 1));
            ticks(2);
            a.object(e.gravity.object(), 1, 84959);
            int fired = untilProj(P_GRAVITY, 4);
            check(fired > 0 && projEnds(at(fired), P_GRAVITY, 2), "gravity field " + (field + 1) + ": the field flies into Vorago (MAP_PROJANIM " + P_GRAVITY + " lands at 60 cycles) " + ends(at(fired), P_GRAVITY));
            ticks(2);
            check(npcSpot(at(fired + 2), S_GRAVITY_IMPACT), "and bursts on him (spot " + S_GRAVITY_IMPACT + ") when it lands");
            if (field == 1) {
                check(npcSeq(at(fired + 2), BRING_DOWN) && e.bringDown, "the second field destabilises him: collapse " + BRING_DOWN);
                check(opened(at(fired), 1477, 639, 1413) && Integer.valueOf(0).equals(varc(at(fired), 2770)),
                        "UI: the retail Bring him down! bar (interface 1413) opens in the HUD Overlays slot 1477:639 with varc 2770 = 0");
            }
        }
        // ---- Bring him down! then the destroy form and getting up
        move(e.tile(e.source(e.npc).getX() - 1, e.source(e.npc).getY()));
        int[] wanted = {0, 1, 1, 2, 3, 3, 4, 4, 5};
        for (int click = 1; click <= 10; click++) {
            a.npc(e.npc, 2);
            List<Native950BossSeamAcceptance.Frame> c = tick();
            check(Integer.valueOf(click * 20).equals(varc(c, 2770)), "Bring him down! click " + click + " fills the bar: varc 2770 = " + varc(c, 2770));
            if (click < 10) check(playerSeq(c, P_BRING_DOWN + wanted[click - 1]), "Bring him down! click " + click + ": pulling sequence " + (P_BRING_DOWN + wanted[click - 1]));
            else check(npcSeq(c, PULLED_DOWN) && playerSeq(c, P_LET_GO) && e.destroy && e.npc.getId() == DESTROY_FORM,
                    "the last click pulls him into the floor (" + PULLED_DOWN + "), the player lets go (" + P_LET_GO + "), destroy form 17184 (stand 20361, guide 30722)");
            if (click == 10) check(closed(c, 1477, 639), "UI: the full bar closes (IF_CLOSESUB 1477:639)");
        }
        world.nativeCombat().abilityHit(a.player, e.npc, 20000, false, Hit.HitLook.RANGE_DAMAGE, 1);
        int up = untilNpcSeq(GET_UP, 24);
        check(up > 0 && e.pieceB && e.npc.getId() == VORAGO, "the destroy window ends: Vorago gets up (" + GET_UP + ") as 17182");

        // ---- every weekly special (the rotation methods, started inside a world tick)
        advance(world);
        specials(world, false);

        // ---- phase four's waterfall
        e.pieceA = e.pieceB = true;
        e.mechanics.clearPhase();
        advance(world);
        check(e.phase == 4 && e.waterfallPhase(), "phase four");
        waterfall(false);

        // ---- the final platform: pushes are walk steps, then the maul
        e.handle = true;
        advance(world);
        check(e.phase == 5 && e.finale(), "phase five: the final platform");
        pushes(world, 1, 7);
        a.give(28606, 1);
        tick();
        a.itemOption(a.slot(28606), 3);
        int mauled = untilPlayerSeq(P_MAUL, 4);
        check(mauled > 0 && e.complete, "the Maul of Omens finishes him: PLAYER_INFO " + P_MAUL + " (holding 28606)");
        f = at(mauled);
        check(playerSpot(f, S_MAUL) && npcSeq(f, MAUL_DEATH) && npcSpot(f, S_DEATH), "maul spot " + S_MAUL + " on the player; Vorago " + MAUL_DEATH + " with the death spot " + S_DEATH);
        NPC dead = e.npc;
        int index = dead.getIndex();
        ticks(19);
        check(!dead.hasFinished() && !removedIndex(mauled, tickNo, index), "Vorago stays for his 611-cycle death sequence (not removed by tick " + tickNo + ")");
        ticks(4);
        check(dead.hasFinished() && removedIndex(mauled, tickNo, index), "then leaves (NPC_INFO removes index " + index + ")");
        Native950BVoragoEncounter old = e;
        m.leave(a.player);
        old.battle.close();
        ticks(2);
    }
    static boolean removedBetween(int from, int to, NPC n) { for (int t = from; t <= to; t++) if (removed(t, n)) return true; return false; }
    static boolean removedIndex(int from, int to, int index) {
        for (int t = from; t <= to; t++) { Map<Integer, List<String>> ev = EVENTS.get(t); if (ev != null && ev.get(index) != null && ev.get(index).contains("remove")) return true; }
        return false;
    }

    static void specials(Native950World world, boolean hard) {
        // Ceiling collapse (guide 30724): cast + projectile at the sky, shadow; rock falls 3..10; Vorago jumps at 7 and lands
        inTick(() -> e.mechanics.ceiling());
        int c0 = untilNpcSeq(CEILING, 2);
        check(c0 > 0 && npcSpot(at(c0), S_CEILING) && mapAnims(at(c0), S_CEILING_SHADOW) == 1,
                "ceiling collapse: " + CEILING + " + spot " + S_CEILING + " (guide 30724) and the falling shadow " + S_CEILING_SHADOW);
        ticks(12);
        check(locAdds(at(c0 + 3), L_FALLING_ROCK) == 1, "the rock falls (loc 84963, its 210-cycle fall = the shadow) at +3");
        check(npcSeq(at(c0 + 7), JUMP) && npcSpot(at(c0 + 7), S_JUMP) && mapAnims(at(c0 + 7), S_JUMP_SHADOW) == 1, "Vorago jumps as the rock falls (+7) with the landing shadow");
        check(locAdds(at(c0 + 10), L_DEBRIS) == 1 && removed(c0 + 10, e.npc) && added(c0 + 11, e.npc, VORAGO) && npcSeq(at(c0 + 11), LAND),
                "the rock lands as debris 84962 at +10 while Vorago lands (re-added with " + LAND + " at +11)");
        e.mechanics.clearPhase();
        ticks(2);

        // Vitalis orb (guide 30728): cast + launch spot + the shockwave to the landing; the burst and the risen vitalii
        inTick(() -> e.mechanics.vitalis());
        int v0 = untilNpcSeq(VITALIS_ORB, 2);
        check(v0 > 0 && npcSpot(at(v0), S_VITALIS_LAUNCH) && projEnds(at(v0), P_VITALIS, 5),
                "vitalis orb: " + VITALIS_ORB + " + spot " + S_VITALIS_LAUNCH + " (guide p4836 20329 / 86774), shockwave " + P_VITALIS + " lands at 150 cycles " + ends(at(v0), P_VITALIS));
        ticks(6);
        boolean rose = false;
        for (int t = v0 + 5; t <= v0 + 6; t++) for (Native950BVoragoMechanics.Add ad : e.mechanics.adds) if (ad.id == VITALIS && added(t, ad.npc, VITALIS)) rose |= npcSeq(at(t), VITALIS_RISE);
        check(mapAnims(at(v0 + 5), S_VITALIS_IMPACT) == 1 && rose, "the orb bursts (" + S_VITALIS_IMPACT + ") at +5 and vitalii rise (" + VITALIS_RISE + ") on their addition");
        e.mechanics.clearPhase();
        ticks(2);

        // Green bomb (guide 30730): the gas bomb flies to the mist square, then to its target; the burst on the player
        inTick(() -> e.mechanics.green());
        int g0 = untilNpcSeq(MAGIC, 2);
        check(g0 > 0 && npcSpot(at(g0), S_GREEN_LAUNCH) && projEnds(at(g0), P_GREEN, 1) && projEnds(at(g0), P_GREEN, 3),
                "green bomb: " + MAGIC + " + launch spot " + S_GREEN_LAUNCH + " (guide p4837 89920); to the mist (30 cycles) then to the player (90) " + ends(at(g0), P_GREEN));
        ticks(3);
        check(playerSpot(at(g0 + 3), S_GREEN_IMPACT), "the green bomb bursts on its target (" + S_GREEN_IMPACT + ") on the bounce tick");
        e.mechanics.clearPhase();
        ticks(2);

        // TeamSplit (guide 30732): the charge, then the explosion with the guide's blast pair
        inTick(() -> e.mechanics.teamSplit());
        int s0 = untilNpcSeq(CHARGE, 2);
        int charge = hard ? 10 : 13;
        check(s0 > 0, "TeamSplit: the charge " + CHARGE + " (guide 30732)");
        ticks(charge + 1);
        check(npcSeq(at(s0 + charge), BLAST) && npcSpot(at(s0 + charge), S_BLAST), "TeamSplit explodes after " + charge + " ticks: " + BLAST + " + " + S_BLAST);
        e.mechanics.clearPhase();
        ticks(2);

        // The End (guide 32140): raise arms, slam, the left/right arm cycle, stand up and release the bombs
        inTick(() -> e.mechanics.theEnd());
        int e0 = untilNpcSeq(THE_END, 2);
        check(e0 > 0, "The End: arms raised " + THE_END + " (guide 32140)");
        ticks(66);
        check(npcSeq(at(e0 + 7), END_SLAM), "the arms slam down (" + END_SLAM + ") at +7");
        for (int i = 0; i < 4; i++) check(npcSeq(at(e0 + 13 + 14 * i), END_LEFT) && npcSeq(at(e0 + 16 + 14 * i), END_LEFT_HOLD), "left arm moves (" + END_LEFT + ") at +" + (13 + 14 * i) + " and holds (" + END_LEFT_HOLD + ")");
        for (int i = 1; i < 4; i++) check(npcSeq(at(e0 + 7 + 14 * i), END_RIGHT) && npcSeq(at(e0 + 8 + 14 * i), END_RIGHT_HOLD), "right arm closes the corner (" + END_RIGHT + ") at +" + (7 + 14 * i) + " and holds (" + END_RIGHT_HOLD + ")");
        check(npcSeq(at(e0 + 63), END_RELEASE) && !proj(at(e0 + 63), P_MAGIC).isEmpty() && !proj(at(e0 + 63), P_EXPLOSIVE).isEmpty(),
                "he stands up (" + END_RELEASE + ") and fires the remaining magic and explosive bombs at +63");
        ticks(4);
        check(playerSpot(at(e0 + 65), S_EXPLOSIVE_IMPACT), "a released explosive bomb bursts on the player when it lands (+2)");
        e.mechanics.clearPhase();
        ticks(2);

        // Vitalis (purple) bombs: the bomb flies to the player; it detonates on the countdown
        inTick(() -> e.mechanics.purple(false));
        int p0 = untilProj(P_PURPLE, 2);
        check(p0 > 0 && projEnds(at(p0), P_PURPLE, 2), "vitalis bomb: MAP_PROJANIM " + P_PURPLE + " to the player (60 cycles) " + ends(at(p0), P_PURPLE));
        int boom = -1;
        for (int i = 0; i < 45 && boom < 0; i++) if (playerSpot(tick(), S_EXPLOSION)) boom = tickNo;
        check(boom > 0 && e.mechanics.purple.isEmpty(), "and detonates on the player (spot " + S_EXPLOSION + ") when the countdown ends");
        e.mechanics.clearPhase();
        ticks(2);

        // Scopulus week: two (three in hard mode) Scopuli rise; killing one enrages the other (guide 30727)
        e.mechanics.scopuli();
        List<Native950BossSeamAcceptance.Frame> rise = tick();
        int risen = 0;
        for (Native950BVoragoMechanics.Add ad : e.mechanics.adds) if (ad.id == SCOPULUS && added(tickNo, ad.npc, SCOPULUS)) risen++;
        check(risen == 2 && npcSeq(rise, 20350) && npcSpot(rise, 4034), "two Scopuli rise: their additions carry 20350 + spot 4034 (INFERRED)");
        ticks(1);
        Native950BVoragoMechanics.Add first = e.mechanics.adds.get(0);
        killAdd(world, first);
        int enraged = untilNpcSeq(SCOPULUS_ENRAGE, 8);
        check(enraged > 0, "a Scopulus dies and its partner enrages: " + SCOPULUS_ENRAGE + " (guide 30727)");
        e.mechanics.clearPhase();
        ticks(2);

        // Stone clones (guide 30734): Vorago swipes; a clone rises with 18015
        Native950BVoragoMechanics.Add clone = e.mechanics.spawnAdd(CLONE, e.source(a.player), a.player, 0);
        List<Native950BossSeamAcceptance.Frame> cf = tick();
        check(added(tickNo, clone.npc, CLONE) && npcSeq(cf, CLONE_RISE), "a stone clone rises: its addition carries " + CLONE_RISE + " (guide 30734, NPC 17158)");
        e.mechanics.clearPhase();
        ticks(2);
    }

    static void waterfall(boolean hard) {
        inTick(() -> e.mechanics.waterfall());
        int w0 = untilNpcSeq(CHARGE, 3);
        int charge = hard ? 13 : 17;
        check(w0 > 0, "waterfall: Vorago charges (" + CHARGE + ") in the centre");
        boolean loc = false;
        for (int t = w0 - 2; t <= w0; t++) loc |= locAdds(at(t), L_WATERFALL) == 1;
        check(loc, "a waterfall (loc 84967) covers a corner");
        ticks(charge + 2);
        int blast = firstNpcSeq(w0, tickNo, BLAST);
        check(blast > 0 && npcSpot(at(blast), S_BLAST), "the waterfall blast: " + BLAST + " + " + S_BLAST + " (guide 30733) at +" + (blast - w0));
        e.mechanics.clearPhase();
        ticks(2);
    }

    /** Damaging hits push Vorago back one tile per tick: NPC_INFO walk steps for his index, never a removal. */
    static void pushes(Native950World world, int direction, int count) {
        int x0 = e.source(e.npc).getX(), start = tickNo + 1, walks = 0;
        for (int i = 0; i < count; i++) {
            WorldTile s = e.source(e.npc);
            move(e.tile(s.getX() + (direction > 0 ? -1 : 5), s.getY() + 2));
            world.nativeCombat().abilityHit(a.player, e.npc, 100, false, Hit.HitLook.RANGE_DAMAGE, 1);
            tick();
            tick();
        }
        for (int t = start; t <= tickNo; t++) if (walked(t, e.npc)) walks++;
        check(e.push >= count, "damage pushed Vorago " + e.push + " tiles");
        check(e.source(e.npc).getX() == x0 + direction * count, "Vorago slid " + count + " tiles (" + x0 + " -> " + e.source(e.npc).getX() + ")");
        check(walks == count && !removedBetween(start, tickNo, e.npc), "each push is a walk step in NPC_INFO (" + walks + "), never a teleport removal");
    }

    // ------------------------------------------------------------------ hard mode

    static void hardMode(Native950World world, Native950BVorago m) {
        Native950BVorago.setFlags(a.player, 0, 1);
        Native950BVorago.setFlags(a.player, 1, 63);
        e = enter(m, true);
        int arrival = challenge(false);
        int welcome = untilNpcSeq(EXPLOSIVE, 4);
        check(welcome == arrival + 2 && npcSpot(at(welcome), S_EXPLOSIVE_LAUNCH) && projEnds(at(welcome), P_EXPLOSIVE, 4),
                "hard mode welcome: explosive bomb " + EXPLOSIVE + " + " + S_EXPLOSIVE_LAUNCH + " two ticks after the arrival, flight 120 cycles " + ends(at(welcome), P_EXPLOSIVE));
        hold();
        ticks(5);
        check(playerSpot(at(welcome + 4), S_EXPLOSIVE_IMPACT) && mapAnims(at(welcome + 4), S_EXPLOSION) == 1, "the welcome bomb bursts on the player at +4");
        e.pieceA = true;
        advance(world);
        e.pieceB = true;
        advance(world);
        // phases 3..8 visit every weekly rotation in order; each opens on its own special on real ticks
        String[] names = {"Ceiling collapse", "Scopulus", "Vitalis", "Green bomb", "TeamSplit", "The End"};
        int[] opener = {CEILING, -1, VITALIS_ORB, MAGIC, CHARGE, THE_END};
        for (int phase = 3; phase <= 8; phase++) {
            check(e.phase == phase && e.weekly() == phase - 3, "hard phase " + phase + " = weekly " + names[phase - 3]);
            int w = phase - 3;
            if (w == 1) {
                ticks(2);
                int scopuli = 0;
                for (Native950BVoragoMechanics.Add ad : e.mechanics.adds) if (ad.id == SCOPULUS && !ad.dead) scopuli++;
                check(scopuli == 3, "hard Scopulus week: three Scopuli attack (profile sequences 20342/20343/20341 on skeleton 3856)");
                for (Native950BVoragoMechanics.Add ad : new ArrayList<Native950BVoragoMechanics.Add>(e.mechanics.adds)) if (!ad.dead) { killAdd(world, ad); ticks(6); }
                for (int i = 0; i < 40 && e.phase == phase; i++) tick();
                hold();
                ticks(3);
                continue;
            }
            release();
            int t = untilNpcSeq(opener[w], 10);
            check(t > 0, "hard " + names[w] + " opens with its special on real ticks: " + opener[w]);
            if (w == 3) check(npcSpot(at(t), S_GREEN_LAUNCH), "the hard green bomb launch spot " + S_GREEN_LAUNCH);
            if (w == 4) { ticks(11); check(npcSeq(at(t + 10), BLAST), "hard TeamSplit charges 10 ticks, then " + BLAST); }
            hold();
            e.mechanics.clearPhase();
            advance(world);
        }
        check(e.phase == 9 && e.waterfallPhase(), "hard phase nine: the waterfall");
        waterfall(true);
        e.handle = true;
        advance(world);
        check(e.phase == 10 && e.finale(), "hard phase ten: the first platform");
        pushes(world, 1, 7);
        a.give(28606, 1);
        tick();
        a.itemOption(a.slot(28606), 3);
        int mauled = untilPlayerSeq(P_HARD_MAUL, 4);
        check(mauled > 0 && e.phase == 11, "the first hard maul: PLAYER_INFO " + P_HARD_MAUL + " and phase eleven");
        check(removed(mauled, e.npc), "Vorago leaps to the far end (teleport removal at " + mauled + ")");
        tick();
        check(added(mauled + 1, e.npc, VORAGO) && npcSeq(at(mauled + 1), HARD_MAUL), "his re-addition carries the mauled sequence " + HARD_MAUL + " (690 = the player's " + P_HARD_MAUL + ")");
        check(e.busyUntil >= e.fight.now() + 18, "he recovers for the 23-tick sequence before attacking");
        hold();
        pushes(world, -1, 3);
        Native950BVoragoEncounter old = e;
        m.leave(a.player);
        old.battle.close();
        ticks(2);
    }
}
