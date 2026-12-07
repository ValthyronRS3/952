package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.GraphicDefinitions;
import com.rs.cache.loaders.RenderAnimDefinitions;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

/**
 * BOSSES10 VISUALS pass (mhekarnahz): Flesh-hatcher Mhekarnahz as the client sees it. Real encrypted sessions and real
 * ticks (the {@code Native950BossSeamAcceptance.Client} harness), boss randomness pinned; every expectation is decoded from
 * the decrypted frames with decoders transcribed here from the client parser notes (NPC mask animation block = four
 * {@code smart2or4null} + delay, NPC/player spotanim additions, UPDATE_ZONE_PARTIAL_FOLLOWS + MAP_ANIM / MAP_PROJANIM),
 * never by calling the server's encoders.
 *
 * <p>Checked per attack: the boss sequence on the tick the attack starts, projectiles launched that tick and drawn to land
 * on the damage tick, the impact / blast on the damage tick, every floor telegraph on the tick its zone is chosen with the
 * spot id and MAP_ANIM angle of each piece, and - from the telegraph models' own vertex bounds in the 950 cache - that the
 * drawn pieces cover exactly the tiles the zone damages. Also: the minion summon, the sac burst + Warped Seeker cast, the
 * death sequence, members-only delivery while a second player's copy shares the arena, and no presentation refusals.
 * Ids and keys only (O'): on master (no visuals) the first wire check fails.
 */
public final class Native950BFleshHatcherMhekarnahzVisualsAcceptance {
    static int checks;
    static final String KEY = "flesh-hatcher-mhekarnahz";
    // presentation.tsv (VISUALS pass)
    static final int SEQ_CAST = 37211, SEQ_MARK = 37213, SEQ_THROW = 37208, SEQ_SLAM = 37210, SEQ_SUMMON = 37206, SEQ_DEATH = 37209;
    static final int PROJ_ORB = 8909, PROJ_MARKER = 8910, SPOT_HATCH = 8908, SPOT_BLAST = 8911, SPOT_ORB_HIT = 8912, SPOT_TILE = 8914,
        SPOT_EDGE_WE = 8916, SPOT_EDGE_NS = 8917, SPOT_INNER = 8918, SPOT_MIDDLE = 8919;
    static final int SKELETON = 5202;
    static final WorldTile LEDGE = new WorldTile(2592, 6164, 0);

    static void check(boolean value, String label) { if (!value) throw new AssertionError(label); System.out.println("ok " + (++checks) + " " + label); }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.5));
            Native950World w = Native950World.getInstance();
            w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-mhekarnahz-visuals-"));
            w.execute(() -> { run(w, store); return null; }).get(900, TimeUnit.SECONDS);
            System.out.println("PASS Native950BFleshHatcherMhekarnahzVisualsAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable failure) {
            failure.printStackTrace();
            System.exit(1);
        }
    }

    // ------------------------------------------------------------------ per-tick capture

    /** One world tick: the frames each client received, and the owner's life points lost on it. */
    static final class Tick {
        final long tick; final List<Native950BossSeamAcceptance.Frame> a, b; final int lost;
        Tick(long tick, List<Native950BossSeamAcceptance.Frame> a, List<Native950BossSeamAcceptance.Frame> b, int lost) { this.tick = tick; this.a = a; this.b = b; this.lost = lost; }
    }

    static Native950BossSeamAcceptance.Client A, B;

    static List<Tick> record(int n) {
        List<Tick> out = new ArrayList<Tick>();
        for (int i = 0; i < n; i++) {
            A.player.setHitpoints(A.player.getMaxHitpoints());
            if (B != null) B.player.setHitpoints(B.player.getMaxHitpoints());
            int fa = A.frames.size(), fb = B == null ? 0 : B.frames.size(), hp = A.player.getHitpoints();
            Native950BossSeamAcceptance.tick(1);
            out.add(new Tick(Native950BossClock.now(), new ArrayList<Native950BossSeamAcceptance.Frame>(A.frames.subList(fa, A.frames.size())),
                B == null ? new ArrayList<Native950BossSeamAcceptance.Frame>() : new ArrayList<Native950BossSeamAcceptance.Frame>(B.frames.subList(fb, B.frames.size())),
                Math.max(0, hp - A.player.getHitpoints())));
        }
        A.player.setHitpoints(A.player.getMaxHitpoints());
        return out;
    }

    /** Index of the first recorded tick whose NPC_INFO carries {@code seq}, or -1. */
    static int firstAnim(List<Tick> ts, int seq) { for (int i = 0; i < ts.size(); i++) if (hasAnim(ts.get(i).a, seq)) return i; return -1; }

    // ------------------------------------------------------------------ independent decoders

    /** 950 NPC mask animation block: four inline smart2or4null ids then a delay byte (Native950NpcAttackAnimationsAcceptance). */
    static byte[] animationBlock(int seq) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int slot = 0; slot < 4; slot++) {
            if (seq < 0x7fff) { out.write(seq >>> 8); out.write(seq); }
            else { int v = seq | 0x80000000; out.write(v >>> 24); out.write(v >>> 16); out.write(v >>> 8); out.write(v); }
        }
        out.write(0);
        return out.toByteArray();
    }

    /** NPC spotanim addition (npc-masks-950-derived.md, bit 24): id ushort128, packed [v>>16,v>>24,v,v>>8] = 0, rotation 128-0, offsets 0/0 = 0x1ffbff as [v>>8,v>>16,v]. */
    static byte[] npcSpot(int id) { return new byte[]{(byte) (id >>> 8), (byte) (id + 128), 0, 0, 0, 0, (byte) 0x80, (byte) 0xfb, 0x1f, (byte) 0xff}; }

    /** Player spotanim addition (player-masks-950-derived.md, 0x4000000): id LE+128, packed LE i32 0, rotation 0, offsets LE u24 0x1ffbff. */
    static byte[] playerSpot(int id) { return new byte[]{(byte) ((id & 255) + 128), (byte) (id >>> 8), 0, 0, 0, 0, 0, (byte) 0xff, (byte) 0xfb, 0x1f}; }

    static boolean contains(byte[] hay, byte[] needle) {
        outer:
        for (int i = 0; i + needle.length <= hay.length; i++) { for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer; return true; }
        return false;
    }

    static boolean has(List<Native950BossSeamAcceptance.Frame> fs, ServerPacket kind, byte[] needle) {
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == kind && contains(f.body, needle)) return true;
        return false;
    }

    static boolean hasAnim(List<Native950BossSeamAcceptance.Frame> fs, int seq) { return has(fs, ServerPacket.NPC_INFO, animationBlock(seq)); }

    static int[] base(Player p) {
        WorldTile loaded = p.getLastLoadedMapRegionTile();
        int half = Native950Packets.SCENE_SIZE >> 4;
        return new int[]{(loaded.getChunkX() - half) << 3, (loaded.getChunkY() - half) << 3};
    }

    /** MAP_ANIM (0x140114d40) after its zone selection (0x140141040): {x, y, id, angle}. */
    static List<int[]> mapAnims(List<Native950BossSeamAcceptance.Frame> fs, Player viewer) {
        List<int[]> out = new ArrayList<int[]>();
        int[] o = base(viewer); int zx = 0, zy = 0;
        for (Native950BossSeamAcceptance.Frame f : fs) {
            if (f.kind == ServerPacket.UPDATE_ZONE_PARTIAL_FOLLOWS) { zy = f.body[0]; zx = -f.body[1]; }
            if (f.kind != ServerPacket.MAP_ANIM) continue;
            byte[] b = f.body;
            int id = ((b[1] & 255) << 8) | (b[2] & 255);
            out.add(new int[]{o[0] + (zx << 3) + (((b[0] & 255) >> 4) & 7), o[1] + (zy << 3) + (b[0] & 7), id, b[7] & 255});
        }
        return out;
    }

    /** MAP_PROJANIM (20 bytes) after its zone selection: {startX, startY, endX, endY, graphic, startCycle, endCycle}. */
    static List<int[]> projectiles(List<Native950BossSeamAcceptance.Frame> fs, Player viewer) {
        List<int[]> out = new ArrayList<int[]>();
        int[] o = base(viewer); int zx = 0, zy = 0;
        for (Native950BossSeamAcceptance.Frame f : fs) {
            if (f.kind == ServerPacket.UPDATE_ZONE_PARTIAL_FOLLOWS) { zy = f.body[0]; zx = -f.body[1]; }
            if (f.kind != ServerPacket.MAP_PROJANIM) continue;
            byte[] b = f.body;
            int sx = o[0] + (zx << 3) + (((b[0] & 255) >>> 3) & 7), sy = o[1] + (zy << 3) + (b[0] & 7);
            out.add(new int[]{sx, sy, sx + b[1], sy + b[2], ((b[6] & 255) << 8) | (b[7] & 255), ((b[10] & 255) << 8) | (b[11] & 255), ((b[12] & 255) << 8) | (b[13] & 255)});
        }
        return out;
    }

    static int[] find(List<int[]> rows, int id) { for (int[] r : rows) if (r[r.length == 4 ? 2 : 4] == id) return r; return null; }

    // ------------------------------------------------------------------ cache facts (independent re-derivation)

    /** Framebase (skeleton) of a sequence's animaya keyframe set: index 56 archive = SeqType opcode 25, header [ver][u16 framebase]. */
    static int skeleton(int seq) {
        byte[] raw = Cache.STORE.getIndexes()[20].getFile(seq >>> 7, seq & 127);
        com.rs.cache.loaders.AnimationDefinitions d = com.rs.cache.loaders.AnimationDefinitions.decodeStrict947(seq, raw, null);
        if (d.modernInt25 < 0) return -1;
        byte[] kf = Cache.STORE.getIndexes()[56].getFile(d.modernInt25, 0);
        return kf == null || kf.length < 3 ? -1 : ((kf[1] & 255) << 8) | (kf[2] & 255);
    }

    static int cycles(int seq) {
        byte[] raw = Cache.STORE.getIndexes()[20].getFile(seq >>> 7, seq & 127);
        return com.rs.cache.loaders.AnimationDefinitions.decodeStrict947(seq, raw, null).modernInt26b;
    }

    /** Tile footprint of a flat telegraph model: {width, length, hole} from its OB3 vertex bounds (512 units per tile). */
    static int[] footprint(int spot) {
        int model = GraphicDefinitions.getGraphicDefinitions(spot).modelId;
        byte[] raw = Cache.STORE.getIndexes()[47].getFile(model, 0);
        ByteBuffer b = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN);
        b.position(9); b.get(); b.get(); b.getShort(); int vertices = b.getInt();
        int maxX = 0, maxZ = 0, holeX = Integer.MAX_VALUE, holeZ = Integer.MAX_VALUE;
        for (int n = 0; n < vertices; n++) {
            int x = b.getShort(), y = b.getShort(), z = b.getShort();
            maxX = Math.max(maxX, Math.abs(x)); maxZ = Math.max(maxZ, Math.abs(z));
            if (Math.abs(z) < 64) holeX = Math.min(holeX, Math.abs(x));
            if (Math.abs(x) < 64) holeZ = Math.min(holeZ, Math.abs(z));
        }
        int w = (int) Math.floor(2 * maxX / 512.0 + 1e-6), l = (int) Math.floor(2 * maxZ / 512.0 + 1e-6);
        // A square ring has its inner edge on both axes at the same distance; a filled square has a vertex at the centre.
        int hx = (int) Math.floor(2 * holeX / 512.0 + 1e-6), hz = (int) Math.floor(2 * holeZ / 512.0 + 1e-6);
        return new int[]{w, l, w == l && hx == hz ? hx : 0};
    }

    /** The tiles one decoded MAP_ANIM piece covers (odd widths centred on its tile; angle 2 = a quarter turn). */
    static Set<String> covered(int[] piece) {
        int[] fp = footprint(piece[2]);
        int w = fp[0], l = fp[1], h = fp[2];
        if (piece[3] % 4 == 2) { int t = w; w = l; l = t; }
        Set<String> out = new TreeSet<String>();
        for (int dx = -(w - 1) / 2; dx <= (w - 1) / 2; dx++) for (int dy = -(l - 1) / 2; dy <= (l - 1) / 2; dy++)
            if (h <= 0 || Math.abs(dx) > (h - 1) / 2 || Math.abs(dy) > (h - 1) / 2) out.add((piece[0] + dx) + "," + (piece[1] + dy));
        return out;
    }

    static Set<String> keys(List<WorldTile> tiles) { Set<String> out = new TreeSet<String>(); for (WorldTile t : tiles) out.add(t.getX() + "," + t.getY()); return out; }

    // ------------------------------------------------------------------ scenario

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        w.addAuthoredNpc(bank, null, 0);
        A = new Native950BossSeamAcceptance.Client(w, "mhekv-a", 1, new int[]{17, 19, 31, 53}, Native950BFleshHatcherMhekarnahzAcceptance.OUTSIDE, content, store, bank);
        B = new Native950BossSeamAcceptance.Client(w, "mhekv-b", 2, new int[]{59, 61, 67, 71}, Native950BFleshHatcherMhekarnahzAcceptance.OUTSIDE, content, store, bank);
        try {
            Native950BossModule raw = Native950BossRegistry.module(KEY);
            check(raw instanceof Native950BFleshHatcherMhekarnahz, "module 144 flesh-hatcher-mhekarnahz is registered " + Native950BossRegistry.failures());
            Native950BFleshHatcherMhekarnahz m = (Native950BFleshHatcherMhekarnahz) raw;
            m.verifyCacheBindings();
            check(true, "presentation.tsv rows verify against the 950 cache (sha256 of every SEQ/SPOT/PROJ definition)");
            cacheFacts();
            for (Native950BossSeamAcceptance.Client c : Arrays.asList(A, B)) {
                c.player.getCombatDefinitions().setAutoRetaliate(false);
                for (int skill = 0; skill < 29; skill++) Native950KingBlackDragonAcceptance.level(c.player, skill, 99);
            }
            WorldObject entrance = Native950BossSeamAcceptance.objectAt(134744, Native950BFleshHatcherMhekarnahzAcceptance.ENTRANCE);
            A.object(entrance, 2, 134744); B.object(entrance, 2, 134744);
            Native950BossSeamAcceptance.tick(4);
            WorldObject ledge = Native950BossSeamAcceptance.objectAt(134746, LEDGE);
            Native950BFleshHatcherMhekarnahzEncounter e = jump(m, A, ledge);
            Native950BFleshHatcherMhekarnahzEncounter eb = jump(m, B, ledge);
            eb.fight.setNextAttack(100000);
            check(e.battle != eb.battle && e.battle.arena().contains(B.player) && eb.battle.arena().contains(A.player),
                "two solo-together battles share the arena (the old tile-graphic lookup is ambiguous there)");
            B.move(eb.battle.tile(new WorldTile(2600, 6184, 0)));
            e.fight.setNextAttack(100000);
            Native950BossSeamAcceptance.tick(2);

            // Scenarios are isolated: a failing one is reported by name (the negative control on master lists every one).
            scenario("auto-attack", e, () -> auto(e));
            scenario("square telegraph", e, () -> square(e));
            scenario("telegraph series", e, () -> series(e));
            scenario("minions", e, () -> minions(w, e));
            scenario("no refusals", e, () -> check(e.battle.refusalReasons().isEmpty(), "no presentation/wire refusals in the fight with two battles sharing the arena " + e.battle.refusalReasons()));
            scenario("death", e, () -> death(w, e));
            check(Native950BossHooks.failures().isEmpty(), "no isolated boss hook failures " + Native950BossHooks.failures());
            if (!FAILED.isEmpty()) throw new AssertionError("failed scenarios: " + FAILED);
            A.healthy("end"); B.healthy("end");
        } finally {
            w.releaseForTest(A.session); A.released = true;
            w.releaseForTest(B.session); B.released = true;
        }
    }

    static final List<String> FAILED = new ArrayList<String>();

    static void scenario(String name, Native950BFleshHatcherMhekarnahzEncounter e, Runnable body) {
        try { body.run(); }
        catch (AssertionError failed) {
            FAILED.add(name + ": " + failed.getMessage());
            System.out.println("FAIL scenario " + name + ": " + failed.getMessage());
            if (e.fight != null) e.fight.setNextAttack(100000);
            Native950BossSeamAcceptance.tick(6);
        }
    }

    static Native950BFleshHatcherMhekarnahzEncounter jump(Native950BFleshHatcherMhekarnahz m, Native950BossSeamAcceptance.Client c, WorldObject ledge) {
        c.move(new WorldTile(2592, 6163, 0));
        c.object(ledge, 1, 134746);
        Native950BossSeamAcceptance.tick(3);
        Native950BFleshHatcherMhekarnahzEncounter e = m.fight(c.player);
        check(e != null && e.boss != null && e.boss.getId() == 30823, c.player.getUsername() + " jumped down to their own boss");
        check(Native950BossHud.shownStruct(c.player) == 956, "each Mhekarnahz owner receives their own retail health HUD");
        return e;
    }

    static void cacheFacts() {
        byte[] r4834 = Cache.STORE.getIndexes()[2].getFile(32, 4834), r4835 = Cache.STORE.getIndexes()[2].getFile(32, 4835);
        RenderAnimDefinitions boss = RenderAnimDefinitions.decodeStrict947(4834, r4834, null), corpse = RenderAnimDefinitions.decodeStrict947(4835, r4835, null);
        check(boss.walkAnimation == 35086 && boss.runAnimation == 35085 && corpse.standAnimation == 37207, "renders 4834 (walk 35086, run 35085) and 4835 (stand 37207)");
        int sk = skeleton(35086);
        check(sk == SKELETON && skeleton(35085) == SKELETON && skeleton(37207) == SKELETON, "the boss and corpse renders are on skeleton (framebase) 5202");
        for (int seq : new int[]{SEQ_CAST, SEQ_MARK, SEQ_THROW, SEQ_SLAM, SEQ_SUMMON, SEQ_DEATH})
            check(skeleton(seq) == SKELETON, "sequence " + seq + " is on the boss skeleton 5202");
        check(cycles(SEQ_CAST) == 60 && cycles(SEQ_MARK) == 60 && cycles(SEQ_THROW) == 90 && cycles(SEQ_SLAM) == 150 && cycles(SEQ_SUMMON) == 90 && cycles(SEQ_DEATH) == 180,
            "sequence lengths 2/2/3/5/3/6 ticks (cast, mark, throw, slam, summon, death)");
        check(GraphicDefinitions.getGraphicDefinitions(PROJ_ORB).emoteId == 37001 && GraphicDefinitions.getGraphicDefinitions(PROJ_MARKER).emoteId == 37001
            && GraphicDefinitions.getGraphicDefinitions(8849).emoteId == 37001, "orb 8909 and marker 8910 use 37001, the sequence of the param-2940 projectiles (8849)");
        check(GraphicDefinitions.getGraphicDefinitions(SPOT_ORB_HIT).emoteId == 35451 && GraphicDefinitions.getGraphicDefinitions(7854).emoteId == 35451,
            "impact 8912 uses 35451, the sequence of the param-2933 impact graphics (7854)");
        check(Arrays.equals(footprint(SPOT_INNER), new int[]{11, 11, 5}), "inner telegraph 8918: an 11x11 ring round a 5x5 hole " + Arrays.toString(footprint(SPOT_INNER)));
        check(Arrays.equals(footprint(SPOT_MIDDLE), new int[]{17, 17, 11}), "middle telegraph 8919: a 17x17 ring round an 11x11 hole " + Arrays.toString(footprint(SPOT_MIDDLE)));
        check(Arrays.equals(footprint(SPOT_EDGE_WE), new int[]{3, 17, 0}) && Arrays.equals(footprint(SPOT_EDGE_NS), new int[]{3, 17, 0}), "outer telegraph pieces 8916/8917: 3x17 strips");
        check(Arrays.equals(footprint(SPOT_TILE), new int[]{1, 1, 0}), "square telegraph piece 8914: one tile");
        for (int spot : new int[]{SPOT_TILE, SPOT_EDGE_WE, SPOT_EDGE_NS, SPOT_INNER, SPOT_MIDDLE})
            check(cycles(GraphicDefinitions.getGraphicDefinitions(spot).emoteId) == 150, "telegraph " + spot + " fills in 150 cycles = the 5-tick telegraph");
    }

    static void auto(Native950BFleshHatcherMhekarnahzEncounter e) {
        A.move(e.battle.tile(new WorldTile(2586, 6170, 0)));
        e.rotation.autos = 0; e.rotation.special = 0; e.series.clear();
        e.fight.setNextAttack(1);
        List<Tick> ts = record(6);
        e.fight.setNextAttack(100000);
        int t0 = firstAnim(ts, SEQ_CAST);
        check(t0 >= 0, "auto-attack: the boss plays its cast 37211 (NPC_INFO animation block)");
        int[] orb = find(projectiles(ts.get(t0).a, A.player), PROJ_ORB);
        WorldTile centre = new WorldTile(e.boss.getX() + 2, e.boss.getY() + 2, 0);
        check(orb != null && orb[0] == centre.getX() && orb[1] == centre.getY() && orb[2] == A.player.getX() && orb[3] == A.player.getY(),
            "the orb 8909 is launched the same tick from the boss centre to the player " + Arrays.toString(orb));
        check(orb[5] == 29 && orb[6] <= 60 && orb[6] > 30, "the orb leaves on the cast's release frame (cycle 29) and arrives by cycle 60 = the damage tick " + orb[5] + "->" + orb[6]);
        check(t0 + 2 < ts.size() && ts.get(t0 + 2).lost > 0 && ts.get(t0 + 1).lost == 0, "the auto lands 2 ticks after the cast");
        check(has(ts.get(t0 + 2).a, ServerPacket.PLAYER_INFO, playerSpot(SPOT_ORB_HIT)) && !has(ts.get(t0 + 1).a, ServerPacket.PLAYER_INFO, playerSpot(SPOT_ORB_HIT)),
            "the impact 8912 shows on the player on the damage tick (PLAYER_INFO spotanim)");
        noLeak(ts, "auto");
    }

    static void square(Native950BFleshHatcherMhekarnahzEncounter e) {
        A.move(e.battle.tile(new WorldTile(2586, 6170, 0)));
        e.rotation.autos = 4; e.rotation.special = 0; e.series.clear();
        e.fight.setNextAttack(1);
        List<Tick> ts = record(8);
        e.fight.setNextAttack(100000);
        int t0 = firstAnim(ts, SEQ_MARK);
        check(t0 >= 0, "square telegraph: the boss plays its marker throw 37213");
        int[] marker = find(projectiles(ts.get(t0).a, A.player), PROJ_MARKER);
        check(marker != null && marker[2] == A.player.getX() && marker[3] == A.player.getY() && marker[6] <= 60,
            "the thin marker 8910 flies to the player's tile the same tick " + Arrays.toString(marker));
        List<int[]> fills = new ArrayList<int[]>();
        for (int[] r : mapAnims(ts.get(t0).a, A.player)) if (r[2] == SPOT_TILE) fills.add(r);
        Set<String> drawn = new TreeSet<String>(); for (int[] r : fills) drawn.addAll(covered(r));
        List<WorldTile> area = new ArrayList<WorldTile>();
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) area.add(new WorldTile(A.player.getX() + dx, A.player.getY() + dy, 0));
        check(fills.size() == 9 && drawn.equals(keys(area)), "nine 1x1 fills 8914 draw exactly the 3x3 under the player on that tick " + drawn);
        check(hasAnim(ts.get(t0 + 3).a, SEQ_THROW), "3 ticks in, the boss throws (37208)");
        int[] ball = find(projectiles(ts.get(t0 + 3).a, A.player), PROJ_ORB);
        check(ball != null && ball[2] == A.player.getX() && ball[3] == A.player.getY() && ball[5] == 27 && ball[6] <= 60 && ball[6] > 30,
            "the fireball 8909 leaves on the throw's release frame and arrives 2 ticks later " + Arrays.toString(ball));
        int[] blast = find(mapAnims(ts.get(t0 + 5).a, A.player), SPOT_BLAST);
        check(blast != null && blast[0] == A.player.getX() && blast[1] == A.player.getY(), "the blast 8911 bursts at the centre on the damage tick");
        check(ts.get(t0 + 5).lost > 0 && ts.get(t0 + 4).lost == 0, "the square lands on that same tick (t0+5)");
        noLeak(ts, "square");
        Native950BossSeamAcceptance.tick(4);
    }

    static void series(Native950BFleshHatcherMhekarnahzEncounter e) {
        A.move(e.battle.tile(new WorldTile(2586, 6177, 0))); // the middle ring
        e.rotation.autos = 4; e.rotation.special = 1; e.series.clear();
        e.fight.setNextAttack(1);
        List<Tick> ts = record(2);
        int t0 = -1; for (int i = 0; i < ts.size(); i++) if (!mapAnims(ts.get(i).a, A.player).isEmpty()) { t0 = i; break; }
        check(t0 >= 0 && e.lastAction.endsWith("telegraph"), "telegraph series: the first zone is drawn on the tick it is chosen " + e.lastAction);
        List<String> order = new ArrayList<String>(); order.add(e.lastAction); order.addAll(e.series);
        ts.addAll(record(16));
        e.fight.setNextAttack(100000);
        WorldTile c = new WorldTile(e.boss.getX() + 2, e.boss.getY() + 2, 0);
        for (int k = 0; k < 3; k++) {
            String zone = order.get(k);
            int at = t0 + 5 * k;
            List<int[]> pieces = mapAnims(ts.get(at).a, A.player);
            Set<String> drawn = new TreeSet<String>(); for (int[] p : pieces) drawn.addAll(covered(p));
            if (zone.startsWith("Inner")) check(pieces.size() == 1 && pieces.get(0)[2] == SPOT_INNER && pieces.get(0)[0] == c.getX() && pieces.get(0)[1] == c.getY() && pieces.get(0)[3] == 0,
                "inner: ring 8918 at the boss centre");
            else if (zone.startsWith("Middle")) check(pieces.size() == 1 && pieces.get(0)[2] == SPOT_MIDDLE && pieces.get(0)[0] == c.getX() && pieces.get(0)[1] == c.getY(),
                "middle: ring 8919 at the boss centre");
            else {
                Set<String> want = new TreeSet<String>(Arrays.asList((c.getX() - 10) + "," + c.getY() + "," + SPOT_EDGE_WE + ",0", (c.getX() + 10) + "," + c.getY() + "," + SPOT_EDGE_WE + ",0",
                    c.getX() + "," + (c.getY() - 10) + "," + SPOT_EDGE_NS + ",2", c.getX() + "," + (c.getY() + 10) + "," + SPOT_EDGE_NS + ",2"));
                Set<String> got = new TreeSet<String>(); for (int[] p : pieces) got.add(p[0] + "," + p[1] + "," + p[2] + "," + p[3]);
                check(got.equals(want), "outer: strips 8916 west/east (angle 0) and 8917 south/north (MAP_ANIM angle 2 = a quarter turn) " + got);
            }
            check(drawn.equals(keys(e.zoneTiles(zone))), zone + ": the drawn telegraph (cache model bounds) is exactly the damaged area (" + drawn.size() + " tiles)");
            check(hasAnim(ts.get(at + 2).a, SEQ_SLAM) && !hasAnim(ts.get(at).a, SEQ_SLAM), zone + ": the slam 37210 starts 2 ticks in, so its impact frame (cycle 83) falls on the damage tick");
            boolean standing = e.zoneTiles(zone).contains(new WorldTile(A.player));
            check(standing == (ts.get(at + 5).lost > 0) && ts.get(at + 4).lost == 0, zone + ": damage on the 5th tick only where drawn (standing in it: " + standing + ")");
        }
        noLeak(ts, "series");
    }

    static void minions(Native950World w, Native950BFleshHatcherMhekarnahzEncounter e) {
        A.move(e.battle.tile(new WorldTile(2586, 6170, 0)));
        e.rotation.autos = 4; e.rotation.special = 2; e.series.clear();
        e.fight.setNextAttack(1);
        List<Tick> ts = record(3);
        check(firstAnim(ts, SEQ_SUMMON) >= 0 && e.minionPhase && e.minions.size() == 3, "minions: the boss plays its summon 37206 as the three sacs appear");
        NPC sac = e.minions.get(0);
        Set<String> sacTiles = new TreeSet<String>(); for (NPC n : e.minions) sacTiles.add(n.getX() + "," + n.getY());
        List<Tick> wait = record(20);
        int hatch = -1; Set<String> bursts = new TreeSet<String>();
        for (int i = 0; i < wait.size() && hatch < 0; i++)
            for (int[] r : mapAnims(wait.get(i).a, A.player)) if (r[2] == SPOT_HATCH) { hatch = i; bursts.add(r[0] + "," + r[1]); }
        check(hatch >= 0 && sac.getId() == 32509 && bursts.equals(sacTiles),
            "each sac bursts (8908 on its tile) on the tick it turns into a Warped Seeker " + bursts + " vs " + sacTiles);
        check(!has(wait.get(hatch).a, ServerPacket.NPC_INFO, npcSpot(SPOT_HATCH)), "the burst is a tile effect, not an NPC spotanim (three in one tick)");
        List<Tick> casts = record(8);
        int cast = firstAnim(casts, SEQ_CAST);
        check(cast >= 0, "the Warped Seeker casts with the boss's cast 37211 (same model and render)");
        int[] orb = find(projectiles(casts.get(cast).a, A.player), PROJ_ORB);
        boolean fromSeeker = false;
        for (NPC n : e.minions) if (orb != null && orb[0] == n.getX() && orb[1] == n.getY()) fromSeeker = true;
        check(fromSeeker && orb[2] == A.player.getX() && orb[3] == A.player.getY(), "its orb 8909 flies from the seeker to the player " + Arrays.toString(orb));
        for (NPC n : new ArrayList<NPC>(e.minions)) {
            e.battle.fight(n).npc().setHitpoints(1);
            A.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(n.getX() - 1, n.getY(), n.getPlane())));
            w.nativeCombat().abilityHit(A.player, n, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1);
            Native950BossSeamAcceptance.tick(1);
        }
        Native950BossSeamAcceptance.tick(8);
        check(!e.minionPhase && e.minions.isEmpty(), "the minion phase ends");
        e.fight.setNextAttack(100000);
        noLeak(ts, "minions"); noLeak(wait, "sac timer"); noLeak(casts, "seeker");
    }

    static void death(Native950World w, Native950BFleshHatcherMhekarnahzEncounter e) {
        A.move(e.battle.tile(new WorldTile(2592, 6173, 0)));
        e.fight.setNextAttack(100000);
        e.boss.setHitpoints(50);
        int fa = A.frames.size();
        w.nativeCombat().abilityHit(A.player, e.boss, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1);
        Native950BossSeamAcceptance.tick(1);
        List<Native950BossSeamAcceptance.Frame> now = new ArrayList<Native950BossSeamAcceptance.Frame>(A.frames.subList(fa, A.frames.size()));
        check(e.complete && hasAnim(now, SEQ_DEATH), "the kill plays the death sequence 37209 on the killing tick");
        Native950BossSeamAcceptance.tick(4);
        check(!A.player.matches(e.battle.tile(Native950BFleshHatcherMhekarnahzAcceptance.PLATFORM)), "the player stays for the 6-tick death sequence");
        Native950BossSeamAcceptance.tick(2);
        check(A.player.matches(e.battle.tile(Native950BFleshHatcherMhekarnahzAcceptance.PLATFORM)), "then moves to the corpse platform (deathTicks 6)");
    }

    /** Members-only delivery: the other player (own frozen copy in the same arena) never receives this fight's projectiles or telegraphs. */
    static void noLeak(List<Tick> ts, String what) {
        int leaked = 0;
        for (Tick t : ts) for (Native950BossSeamAcceptance.Frame f : t.b) if (f.kind == ServerPacket.MAP_ANIM || f.kind == ServerPacket.MAP_PROJANIM) leaked++;
        check(leaked == 0, what + ": the second player's client receives none of it (members-only delivery)");
    }
}
