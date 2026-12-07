package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.GraphicDefinitions;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.client.ui.Native950Bindings;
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
import java.util.concurrent.TimeUnit;

/**
 * Nakatra, Devourer Eternal - VISUALS acceptance (bosses10 visuals pass, v-nakatra). Real encrypted client input (gap
 * crossing, attack, soul storm Release, soul fragment Recover), real ticks, and the decrypted server frames decoded here:
 * the NPC_INFO animation block (four smart2or4null slots + delay) and spotanim entries, the PLAYER_INFO spotanim entry and
 * UPDATE_ZONE_PARTIAL_FOLLOWS + MAP_ANIM tile graphics - every expected byte string is encoded in this file from the
 * client parser order, never by calling the mask builders. Each wired visual is asserted on the tick its attack starts
 * (animation, telegraph) and on the damage tick (impact).
 *
 * <p>Part A re-derives the cache evidence at run time (pose identity with Nakatra's stand, render compatibility, telegraph
 * model sizes and sequence lengths, the sound links). The expected ids and telegraph positions are literals and
 * arena arithmetic in this file, not the module's constants, so on a branch without the visuals the run fails by name
 * at the first wire check (negative control).
 */
public final class Native950BNakatraVisualsAcceptance {
    static int checks;
    static void check(boolean v, String why) { if (!v) throw new AssertionError(why); System.out.println("ok " + (++checks) + " " + why); }

    // ---- expected ids (evidence and grades: temp/bosses10/status/v-nakatra-report.md)
    static final int STAND = 35988, MAGIC_AUTO = 35989, RANGED_AUTO = 36004, SOULFIRE_CAST = 35991, HIEROGLYPH_CAST = 35992, CHARGE = 35999,
        CHARGE_LOOP = 36000, CHARGE_RELEASE = 36001, CALL = 35990, SHOCKWAVE_CAST = 36002, DEVOUR_CAST = 36003, STUNNED = 36054, STUN_RECOVER = 36055;
    static final int[] NAKATRA_SEQS = {MAGIC_AUTO, CALL, SOULFIRE_CAST, HIEROGLYPH_CAST, CHARGE, CHARGE_RELEASE, SHOCKWAVE_CAST, DEVOUR_CAST, RANGED_AUTO, STUNNED, STUN_RECOVER};
    static final int NEFTHYS_ATTACK = 36042, NEFTHYS_HOWL = 36045, GORILLA_ATTACK = 27686, GORILLA_DEATH = 27687, FELINE_ATTACK = 27636, FELINE_DEATH = 27637,
        VOLATILE_EXPLODE = 36040, AVATAR_DEVOUR = 35995, AVATAR_RETURN = 35996;
    static final int SHOCKWAVE_BURST = 8210, IMPACT = 8220, STRIP_3 = 8322, STRIP_9 = 8324, SQUARE_3_T3 = 8334, SQUARE_9_T3 = 8336, SQUARE_9_T4 = 8341;
    static final int[] RINGS = {8340, 8341, 8342, 8343, 8344};
    static final int X0 = 5650, Y0 = 1356, CX = 5663, CY = 1369, HP = 50000;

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
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-nakatra-visuals-"));
            world.execute(() -> { run(world, store); return null; }).get(1200, TimeUnit.SECONDS);
            System.out.println("PASS Native950BNakatraVisualsAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    // =================================================================== wire decoding (independent of the encoders)
    /** 950 NPC mask bit 3: four smart2or4null slots (new Animation(id) fills all four) then a zero delay byte. */
    static byte[] npcAnimation(int seq) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int slot = 0; slot < 4; slot++) {
            if (seq < 0x7FFF) { out.write(seq >>> 8); out.write(seq & 255); }
            else { int v = seq | 0x80000000; out.write(v >>> 24); out.write((v >>> 16) & 255); out.write((v >>> 8) & 255); out.write(v & 255); }
        }
        out.write(0);
        return out.toByteArray();
    }
    /** 950 NPC spotanim addition: ushort128 id (high, low+128), the i32 height/delay permutation (all zero), 128 - rotation. */
    static byte[] npcSpot(int spot) { return new byte[]{(byte) (spot >>> 8), (byte) (spot + 128), 0, 0, 0, 0, (byte) 128}; }
    /** 950 player spotanim addition: shortLE low+128 id, i32le height/delay (zero), rotation 0. */
    static byte[] playerSpot(int spot) { return new byte[]{(byte) (spot + 128), (byte) (spot >>> 8), 0, 0, 0, 0, 0}; }

    static boolean contains(byte[] hay, byte[] needle) {
        outer: for (int i = 0; hay != null && i + needle.length <= hay.length; i++) { for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer; return true; }
        return false;
    }
    static boolean carries(List<Native950BossSeamAcceptance.Frame> fs, ServerPacket kind, byte[] needle) {
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == kind && contains(f.body, needle)) return true;
        return false;
    }
    static boolean anim(Tick t, int seq) { return carries(t.frames, ServerPacket.NPC_INFO, npcAnimation(seq)); }
    static boolean npcGfx(Tick t, int spot) { return carries(t.frames, ServerPacket.NPC_INFO, npcSpot(spot)); }
    static boolean playerGfx(Tick t, int spot) { return carries(t.frames, ServerPacket.PLAYER_INFO, playerSpot(spot)); }

    /** UPDATE_ZONE_PARTIAL_FOLLOWS [zoneY, -zoneX, plane+128] then MAP_ANIM [x<<4|y, id hi, id lo, ...]: absolute "x,y:id". */
    static List<String> mapAnims(Tick t) {
        List<String> out = new ArrayList<String>();
        int zx = 0, zy = 0;
        for (Native950BossSeamAcceptance.Frame f : t.frames) {
            if (f.kind == ServerPacket.UPDATE_ZONE_PARTIAL_FOLLOWS) { zy = f.body[0]; zx = -f.body[1]; }
            else if (f.kind == ServerPacket.MAP_ANIM) {
                int x = t.origin[0] + zx * 8 + ((f.body[0] >> 4) & 7), y = t.origin[1] + zy * 8 + (f.body[0] & 7);
                out.add(x + "," + y + ":" + (((f.body[1] & 255) << 8) | (f.body[2] & 255)));
            }
        }
        return out;
    }

    // =================================================================== ticks
    static final class Tick {
        final List<Native950BossSeamAcceptance.Frame> frames; final int lost; final int[] origin;
        Tick(List<Native950BossSeamAcceptance.Frame> frames, int lost, int[] origin) { this.frames = frames; this.lost = lost; this.origin = origin; }
    }
    static Native950BossSeamAcceptance.Client A;
    /** One real tick with the player's life points refilled first; the frames that tick sent and the damage it took. */
    static Tick step() {
        int from = A.frames.size();
        A.player.setHitpoints(HP);
        Native950BossSeamAcceptance.tick(1);
        return new Tick(new ArrayList<Native950BossSeamAcceptance.Frame>(A.frames.subList(from, A.frames.size())), HP - A.player.getHitpoints(),
            Native950QuestPresentation.origin(A.player));
    }
    static List<Tick> steps(int n) { List<Tick> out = new ArrayList<Tick>(); for (int i = 0; i < n; i++) out.add(step()); return out; }
    static void safe(int n) { steps(n); }

    static Native950BossInstances.Session S;
    static Native950BNakatraFight F;
    static WorldTile real(int x, int y) { return S.instance().tileOf(new WorldTile(x, y, 1)); }
    static String key(int x, int y, int spot) { WorldTile t = real(x, y); return t.getX() + "," + t.getY() + ":" + spot; }
    static Set<String> set(List<String> l) { return new HashSet<String>(l); }

    /** The rotation performs {@code step} on the next tick (inside the world tick), then stays idle. */
    static Tick perform(Native950BNakatraFight.Step step) {
        int before = F.history.size();
        F.steps = new Native950BNakatraFight.Step[]{step}; F.stepAt = 0; F.waiting = false; F.stunnedUntil = 0;
        F.nextAction = Native950BossClock.now() + 1;
        Tick t = step();
        F.steps = new Native950BNakatraFight.Step[]{Native950BNakatraFight.Step.AUTO};
        F.nextAction = Long.MAX_VALUE;
        check(F.history.size() == before + 1 && F.history.get(F.history.size() - 1) == step, "the rotation performed " + step + " inside a real tick");
        return t;
    }
    static void place(int x, int y) { A.move(real(x, y)); safe(1); }
    /** No effect this battle queued was refused by the presentation allow-list (the enumerated "hits" display refusals aside). */
    static void noPresentationRefusals(String where) {
        List<String> bad = new ArrayList<String>();
        for (String r : S.battle().refusalReasons().keySet()) if (!"hits".equals(r)) bad.add(r);
        check(bad.isEmpty(), where + ": no presentation refusal - every queued sequence and spotanim is an allow-listed, pinned row " + S.battle().refusalReasons());
    }

    // =================================================================== cache evidence (Part A)
    static AnimationDefinitions seq(int id) {
        byte[] raw = Cache.STORE.getIndexes()[20].getFile(id >>> 7, id & 127);
        check(raw != null, "sequence " + id + " is present");
        return AnimationDefinitions.decodeStrict947(id, raw, null);
    }
    static byte[] frame(int packed) { return Cache.STORE.getIndexes()[48].getFile(packed >>> 16, packed & 0xffff); }
    static int cycles(AnimationDefinitions d) { if (d.modernInt25 >= 0) return d.modernInt26b - d.modernInt26a; int c = 0; for (int x : d.anIntArray2153) c += x; return c; }
    static Set<Integer> sounds(AnimationDefinitions d) { Set<Integer> s = new HashSet<Integer>(); if (d.handledSounds != null) for (int[] x : d.handledSounds) if (x != null && x.length > 0) s.add(x[0] >>> 8); return s; }
    /** Width (x) and depth (z) in tiles of an OB3 model (index 47): version, header, vertex count, xyz shorts. */
    static int[] tiles(int model) {
        ByteBuffer b = ByteBuffer.wrap(Cache.STORE.getIndexes()[47].getFile(model, 0)).order(ByteOrder.LITTLE_ENDIAN);
        b.position(13); int vertices = b.getInt();
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (int n = 0; n < vertices; n++) { int x = b.getShort(); b.getShort(); int z = b.getShort(); minX = Math.min(minX, x); maxX = Math.max(maxX, x); minZ = Math.min(minZ, z); maxZ = Math.max(maxZ, z); }
        return new int[]{(maxX - minX) / 512, (maxZ - minZ) / 512};   // whole tiles (the models overhang by a border)
    }

    static void cacheEvidence() {
        AnimationDefinitions stand = seq(STAND);
        byte[] idle = frame(stand.anIntArray2139[0]);
        check(stand.anIntArray2139 != null && Cache.STORE.getIndexes()[48].getFile(stand.anIntArray2139[0] >>> 16, stand.anIntArray2139[0] & 0xffff) != null,
            "Nakatra's stand 35988 is a legacy frame sequence (render 4754)");
        for (int id : NAKATRA_SEQS) {
            AnimationDefinitions d = seq(id);
            int[] f = d.anIntArray2139;
            check(f != null && (Arrays.equals(frame(f[0]), idle) || Arrays.equals(frame(f[f.length - 1]), idle)),
                "pose identity: sequence " + id + " starts or ends on Nakatra's idle frame (35988 frame 0)");
            check(Native950NpcCombatAnimations.compatibleWithRender(4754, id), "sequence " + id + " is render-compatible with Nakatra (4754)");
        }
        AnimationDefinitions charge = seq(CHARGE), loop = seq(CHARGE_LOOP), release = seq(CHARGE_RELEASE);
        check(charge.anInt2136 == 12 && Arrays.equals(frame(loop.anIntArray2139[0]), frame(charge.anIntArray2139[12])) && Arrays.equals(frame(release.anIntArray2139[0]), frame(charge.anIntArray2139[12])),
            "charge channel: 35999 loops from frame 12, 36000 is that loop, 36001 leaves it (2 ticks: " + cycles(release) + " cycles)");
        check(cycles(release) == 60 && cycles(seq(MAGIC_AUTO)) == 150 && cycles(seq(SOULFIRE_CAST)) == 120 && seq(STUNNED).anInt2136 == 20, "lengths: release 2 ticks, magic auto 5, soulfire cast 4; the disoriented loop holds from frame 20");
        check(sounds(seq(SOULFIRE_CAST)).contains(57322) && sounds(seq(36049)).contains(57322), "35991 shares sound 57322 with 36049, the player's Soulfire special");
        int[][] renders = {{4758, NEFTHYS_ATTACK}, {4758, NEFTHYS_HOWL}, {3626, GORILLA_ATTACK}, {3626, GORILLA_DEATH}, {3625, FELINE_ATTACK}, {3625, FELINE_DEATH}, {4042, VOLATILE_EXPLODE}, {3628, AVATAR_DEVOUR}, {3628, AVATAR_RETURN}};
        for (int[] r : renders) check(Native950NpcCombatAnimations.compatibleWithRender(r[0], r[1]), "minion sequence " + r[1] + " is render-compatible with render " + r[0]);
        // telegraph spotanims: floor model size in tiles and telegraph length in ticks
        int[][] spots = {{STRIP_3, 3, 27, 3}, {STRIP_9, 9, 27, 3}, {SQUARE_3_T3, 3, 3, 3}, {SQUARE_9_T3, 9, 9, 3}, {SQUARE_9_T4, 9, 9, 4},
            {8340, 3, 3, 4}, {8342, 15, 15, 4}, {8343, 21, 21, 4}, {8344, 27, 27, 4}};
        for (int[] s : spots) {
            GraphicDefinitions g = GraphicDefinitions.getGraphicDefinitions(s[0]);
            int[] size = tiles(g.modelId);
            check(size[0] == s[1] && size[1] == s[2] && cycles(seq(g.emoteId)) == s[3] * 30,
                "telegraph " + s[0] + ": model " + g.modelId + " is " + size[0] + " x " + size[1] + " tiles, sequence " + g.emoteId + " lasts " + s[3] + " ticks");
        }
        check(sounds(seq(GraphicDefinitions.getGraphicDefinitions(SHOCKWAVE_BURST).emoteId)).contains(57397) && sounds(seq(GraphicDefinitions.getGraphicDefinitions(IMPACT).emoteId)).contains(57392),
            "8210 and 8220 play sounds 57397 / 57392 from Nakatra's sound block 57383-57400");
    }

    // =================================================================== the fight on the wire (Part B)
    static void run(Native950World world, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        world.addAuthoredNpc(bank, null, 0);
        Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(world, "nakvis-a", 1, new int[]{19, 29, 37, 43}, new WorldTile(1010, 9630, 0), content, store, bank);
        A = a;
        try {
            Native950BossModule module = Native950BossRegistry.module("nakatra");
            check(module != null, "module 148 loaded " + Native950BossRegistry.failures());
            module.verifyCacheBindings();
            check(true, "pins and presentation rows verified against the 950 cache");
            cacheEvidence();
            for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(a.player, skill, 99);
            a.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1381));
            a.player.getAppearence().generateAppearenceData();
            a.player.getCombatDefinitions().setAutoRetaliate(false);

            check(Native950BNakatra.start(a.player, false), "a normal-mode Nakatra instance");
            safe(3);
            S = Native950BossInstances.of(a.player);
            F = ((Native950BNakatra) module).fights.get(S.battle());
            place(5663, 1350);
            a.object(Native950BossSeamAcceptance.objectAt(130678, real(5663, 1351)), 1, 130678);   // encrypted "Cross"
            safe(3);
            check(F.phase == 1, "crossing the gap starts the attempt");
            check(Native950BossHud.shownStruct(a.player) == 49997 && Integer.valueOf(0).equals(Native950BossHud.sentVarp(a.player, 10950)), "Nakatra retail health HUD shows Normal using Sanctum's mode mapping");
            place(5651, 1357);   // west edge, row 1: an east-west soulfire and every lane variant reaches here (she is aggressive)

            // ---------------------------------------------------------------- the natural opening: auto, auto, soulfire
            List<Tick> ticks = new ArrayList<Tick>();
            int autos = 0; Tick soulfire = null; int soulfireAt = -1;
            for (int i = 0; i < 30 && soulfire == null; i++) {
                int before = F.history.size();
                Tick t = step(); ticks.add(t);
                if (F.history.size() == before) continue;
                Native950BNakatraFight.Step s = F.history.get(F.history.size() - 1);
                if (s == Native950BNakatraFight.Step.AUTO) {
                    autos++;
                    check(anim(t, MAGIC_AUTO), "auto " + autos + " (magic): Nakatra's NPC_INFO carries sequence 35989 on the launch tick");
                    Tick land = step(); ticks.add(land);
                    check(playerGfx(land, IMPACT) && land.lost > 0, "auto " + autos + ": the impact flash 8220 on the player's PLAYER_INFO on the landing tick, with the hit (" + land.lost * 10 + " LP)");
                } else if (s == Native950BNakatraFight.Step.SOULFIRE) { soulfire = t; soulfireAt = ticks.size() - 1; }
            }
            F.nextAction = Long.MAX_VALUE;
            check(autos == 2 && soulfire != null, "the opening is two magic autos then Soulfire Waves (" + F.history + ")");
            check(anim(soulfire, SOULFIRE_CAST), "Soulfire Waves: sequence 35991 on the cast tick");
            Set<String> drawn = set(mapAnims(soulfire));
            Set<String> sides = new HashSet<String>(), centre = new HashSet<String>();
            for (int along : new int[]{4, 13, 22}) { sides.add(key(X0 + along, Y0 + 4, SQUARE_9_T3)); sides.add(key(X0 + along, Y0 + 22, SQUARE_9_T3)); centre.add(key(X0 + along, Y0 + 13, SQUARE_9_T3)); }
            for (int along = 1; along < 27; along += 3) { centre.add(key(X0 + along, Y0 + 1, SQUARE_3_T3)); centre.add(key(X0 + along, Y0 + 25, SQUARE_3_T3)); }
            check(drawn.equals(sides) || drawn.equals(centre), "Soulfire Waves: the MAP_ANIM telegraph on the cast tick is exactly the variant's east-west lanes (9x9 / 3x3 squares, 3 ticks): " + drawn);
            List<Tick> after = steps(4);
            check(after.get(0).lost == 0 && after.get(1).lost == 0 && after.get(2).lost >= 480 && after.get(3).lost == 0, "Soulfire Waves: the lane burns 3 ticks after its telegraph ("
                + after.get(0).lost + "/" + after.get(1).lost + "/" + after.get(2).lost + ")");

            // ---------------------------------------------------------------- Sanctum Hieroglyphs: 9x9 squares, 4 ticks, then the second grid
            place(5654, 1360);   // centre of square 0
            Tick hiero = perform(Native950BNakatraFight.Step.HIEROGLYPHS2);
            check(anim(hiero, HIEROGLYPH_CAST), "Sanctum Hieroglyphs: sequence 35992 on the cast tick");
            List<Tick> h = steps(8);
            Set<String> first = set(mapAnims(hiero)), second = set(mapAnims(h.get(3)));
            Set<String> squares = new HashSet<String>();
            for (int sq = 0; sq < 9; sq++) squares.add(key(X0 + (sq % 3) * 9 + 4, Y0 + (sq / 3) * 9 + 4, SQUARE_9_T4));
            check(first.size() == 6 && squares.containsAll(first) && second.size() == 6 && squares.containsAll(second),
                "each grid telegraphs its six exploding 9x9 squares (spotanim 8341) - the first on the cast tick, the second 4 ticks later: " + first + " / " + second);
            boolean markedFirst = first.contains(key(5654, 1360, SQUARE_9_T4)), markedSecond = second.contains(key(5654, 1360, SQUARE_9_T4));
            check((h.get(3).lost >= 480) == markedFirst && (h.get(7).lost >= 480) == markedSecond,
                "a grid bursts 4 ticks after its telegraph exactly where it was drawn (square 0 marked " + markedFirst + "/" + markedSecond + ", damage " + h.get(3).lost + "/" + h.get(7).lost + ")");

            // ---------------------------------------------------------------- Obliterate: charge, release, impact on tick 7
            safe(3);
            F.fight.setTarget(a.player);
            Tick obl = perform(Native950BNakatraFight.Step.OBLITERATE);
            check(anim(obl, CHARGE), "Obliterate: the charge 35999 on \"Prepare for death...\"");
            List<Tick> o = steps(7);
            for (int i = 0; i < 4; i++) check(!anim(o.get(i), CHARGE_RELEASE) && o.get(i).lost == 0, "Obliterate: still charging, no damage on tick " + (i + 1));
            check(anim(o.get(4), CHARGE_RELEASE), "Obliterate: the 2-tick release 36001 on tick 5");
            check(o.get(5).lost == 0 && o.get(6).lost >= 1000, "Obliterate: the hit lands on tick 7 (" + o.get(6).lost * 10 + " LP)");
            check(playerGfx(o.get(6), IMPACT) && !playerGfx(o.get(5), IMPACT), "Obliterate: the impact flash 8220 on the player's PLAYER_INFO on tick 7, with the hit");

            // ---------------------------------------------------------------- Soulfire Crosswave: 33 3x3 squares, 3 ticks
            safe(3);
            place(CX + 3, CY);
            // through the live-check command the user runs: ;;nxt boss nakatra-step crosswave
            int crossBefore = F.history.size();
            String reply = Native950BossDevCommand.run(a.player, new String[]{"nakatra-step", "crosswave"});
            check(reply.contains("performs crosswave"), "the live-check command queues the step: " + reply);
            Tick cross = step();
            F.steps = new Native950BNakatraFight.Step[]{Native950BNakatraFight.Step.AUTO}; F.nextAction = Long.MAX_VALUE;
            check(F.history.size() == crossBefore + 1 && F.history.get(crossBefore) == Native950BNakatraFight.Step.CROSSWAVE, "the rotation performed CROSSWAVE at her next action");
            Set<String> crossExpected = new HashSet<String>();
            for (int k = -4; k <= 4; k++) { crossExpected.add(key(CX, CY + 3 * k, SQUARE_3_T3)); crossExpected.add(key(CX + 3 * k, CY, SQUARE_3_T3)); crossExpected.add(key(CX + 3 * k, CY + 3 * k, SQUARE_3_T3)); crossExpected.add(key(CX + 3 * k, CY - 3 * k, SQUARE_3_T3)); }
            check(anim(cross, SOULFIRE_CAST) && set(mapAnims(cross)).equals(crossExpected) && crossExpected.size() == 33, "Soulfire Crosswave: cast 35991 and 33 3x3 squares (8334) along both axes and diagonals");
            List<Tick> c = steps(3);
            check(c.get(0).lost == 0 && c.get(1).lost == 0 && c.get(2).lost >= 480, "Soulfire Crosswave: the marked arm burns 3 ticks later");

            // ---------------------------------------------------------------- Sanctum Shockwave: burst, five squares 2 ticks apart, 4 ticks each
            safe(3);
            place(CX + 6, CY);   // ring 2
            Tick shock = perform(Native950BNakatraFight.Step.SHOCKWAVE);
            check(anim(shock, SHOCKWAVE_CAST) && npcGfx(shock, SHOCKWAVE_BURST), "Sanctum Shockwave: sequence 36002 and the burst 8210 on Nakatra's NPC_INFO");
            List<Tick> sw = new ArrayList<Tick>(); sw.add(shock); sw.addAll(steps(26));
            for (int burst = 0; burst < 2; burst++) for (int ring = 0; ring < 5; ring++) {
                int at = burst * 14 + ring * 2;
                check(mapAnims(sw.get(at)).contains(key(CX, CY, RINGS[ring])), "Sanctum Shockwave burst " + (burst + 1) + ": square " + (ring * 6 + 3) + " (" + RINGS[ring] + ") telegraphed on tick " + at);
            }
            check(sw.get(8).lost >= 480 && sw.get(22).lost >= 480, "Sanctum Shockwave: ring 2 (where the player stands) bursts 4 ticks after each telegraph (" + sw.get(8).lost + ", " + sw.get(22).lost + ")");
            boolean ranged = false;
            for (Tick t : sw) if (anim(t, RANGED_AUTO) || anim(t, MAGIC_AUTO)) ranged = true;
            check(ranged, "the autos inside the shockwave animate too");
            safe(6); F.nextAction = Long.MAX_VALUE; F.waiting = true;
            noPresentationRefusals("after the phase 1-2 specials");
            boolean ranged2 = false;
            for (Tick t : sw) if (anim(t, RANGED_AUTO)) ranged2 = true;
            check(ranged2, "the style switched after the specials: ranged autos play 36004");

            // ---------------------------------------------------------------- Summon Scarabs: the volatile scarab akh explodes
            place(CX, CY + 5);
            Tick scar = perform(Native950BNakatraFight.Step.SOULFIRE_SCARABS);
            check(anim(scar, SOULFIRE_CAST), "Soulfire + Summon Scarabs: cast 35991");
            boolean exploded = false;
            for (int i = 0; i < 60 && !exploded; i++) { Tick t = step(); if (anim(t, VOLATILE_EXPLODE)) { exploded = true; check(t.lost >= 500, "the explosion animation 36040 lands with the explosion (" + t.lost * 10 + " LP)"); } }
            check(exploded, "the volatile scarab akh plays 36040 when it explodes");
            safe(6);

            // ---------------------------------------------------------------- Nefthys: call, howl, melee
            place(CX, CY - 4);
            Tick nef = perform(Native950BNakatraFight.Step.NEFTHYS);
            check(anim(nef, CALL), "Summon Nefthys: Nakatra's call 35990");
            boolean howl = false;
            for (int i = 0; i < 32 && !howl; i++) if (anim(step(), NEFTHYS_HOWL)) howl = true;
            check(howl, "a Nefthys finishing its howl plays 36045");
            List<NPC> nefs = new ArrayList<NPC>();
            for (NPC n : S.battle().npcs()) if (n.getId() == 31104 && !n.isDead() && !n.hasFinished()) nefs.add(n);
            check(nefs.size() == 2, "two Nefthys");
            A.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(nefs.get(0).getX(), nefs.get(0).getY() - 1, nefs.get(0).getPlane())));
            boolean swipe = false;
            for (int i = 0; i < 12 && !swipe; i++) { Tick t = step(); if (anim(t, NEFTHYS_ATTACK) && t.lost > 0) swipe = true; }
            check(swipe, "Nefthys swipes (36042) on the tick its melee hit lands");
            for (NPC n : nefs) { n.setHitpoints(1); world.nativeCombat().abilityHit(a.player, n, 100000, false, Hit.HitLook.MAGIC_DAMAGE, 2); }
            safe(6);
            noPresentationRefusals("after the scarabs and Nefthys");

            // ---------------------------------------------------------------- phase 4: Devour, the Shadowsands, Barrage, disoriented
            place(CX, CY - 5);
            F.phase = 3; F.nefthysSummoned = true; F.nextPhase();
            Tick devour = null;
            for (int i = 0; i < 5 && devour == null; i++) { int before = F.history.size(); Tick t = step(); if (F.history.size() > before && F.history.get(F.history.size() - 1) == Native950BNakatraFight.Step.DEVOUR) devour = t; }
            check(devour != null && anim(devour, DEVOUR_CAST), "Shadowsands Devour: sequence 36003 on the drag tick");
            safe(2);
            Native950BNakatraFight.PlayerState ps = F.states.get(a.player);
            check(ps.inSands, "dragged into the Shadowsands");
            boolean gorilla = false;
            for (int i = 0; i < 10 && !gorilla; i++) { Tick t = step(); if (anim(t, GORILLA_ATTACK) && t.lost > 0) gorilla = true; }
            check(gorilla, "a Shadowsands gorilla akh attacks with 27686 as its hit lands");
            A.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(ps.storm.getX(), ps.storm.getY() - 1, ps.storm.getPlane()))); safe(1);
            a.npc(ps.storm, 1);   // encrypted Release
            boolean feline = false;
            for (int i = 0; i < 12 && !feline; i++) { Tick t = step(); if (anim(t, FELINE_ATTACK) && t.lost > 0) feline = true; }
            check(ps.felines.size() == 2 && feline, "Release: two feline akhs; a feline attacks with 27636 as its hit lands");
            boolean felineDeath = false;
            for (NPC cat : new ArrayList<NPC>(ps.felines)) {
                cat.setHitpoints(1); world.nativeCombat().abilityHit(a.player, cat, 100000, false, Hit.HitLook.MAGIC_DAMAGE, 2);
                for (int i = 0; i < 4; i++) if (anim(step(), FELINE_DEATH)) felineDeath = true;
            }
            check(felineDeath, "a dying feline akh plays 27637 (profile death animation)");
            safe(2);
            check(ps.fragments.size() == 3, "three soul fragments");
            List<NPC> frags = new ArrayList<NPC>(ps.fragments);
            for (int i = 0; i < 2; i++) { A.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(frags.get(i).getX(), frags.get(i).getY() - 1, frags.get(i).getPlane()))); safe(1); a.npc(frags.get(i), 1); safe(3); }
            A.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(frags.get(2).getX(), frags.get(2).getY() - 1, frags.get(2).getPlane()))); safe(1);
            a.npc(frags.get(2), 1);   // encrypted Recover: the third fragment returns the player
            List<Tick> back = new ArrayList<Tick>();
            int returned = -1;
            for (int i = 0; i < 6 && returned < 0; i++) { back.add(step()); if (!ps.inSands) returned = back.size() - 1; }
            check(returned >= 0, "recovering the third fragment ends the Shadowsands (" + back.size() + " ticks)");
            int chargeAt = -1;
            for (int i = 0; i < back.size(); i++) if (anim(back.get(i), CHARGE)) chargeAt = i;
            List<Tick> bar = steps(9);
            check(F.inMainArena(a.player), "the player is back in the arena");
            check(chargeAt < 0 && anim(bar.get(0), CHARGE), "Barrage: the charge 35999 on the first tick the returned player sees Nakatra (return + 1)");
            int barrageTick = -1, releaseTick = -1;
            for (int i = 0; i < bar.size(); i++) { if (anim(bar.get(i), CHARGE_RELEASE)) releaseTick = i; if (bar.get(i).lost >= 1000) barrageTick = i; }
            check(barrageTick >= 0 && releaseTick == barrageTick - 2 && playerGfx(bar.get(barrageTick), IMPACT), "Barrage: release 36001 two ticks before the six hits, impact 8220 with them (release " + releaseTick + ", hits " + barrageTick + ", " + bar.get(Math.max(0, barrageTick)).lost * 10 + " LP)");
            check(anim(bar.get(barrageTick), STUNNED), "disoriented: 36054 on the Barrage tick");
            int recoverAt = -1;
            List<Tick> stun = steps(20);
            for (int i = 0; i < stun.size(); i++) if (anim(stun.get(i), STUN_RECOVER)) recoverAt = i;
            int barrageToEnd = bar.size() - barrageTick;   // ticks already elapsed after the barrage inside bar
            check(recoverAt >= 0 && barrageToEnd + recoverAt == 18, "the recovery 36055 plays on the 18th tick after the Barrage, the last tick of the 19-tick disorientation (" + (barrageToEnd + recoverAt) + ")");
            F.nextAction = Long.MAX_VALUE; F.waiting = true;
            safe(30);
            noPresentationRefusals("after the Shadowsands, Barrage and the disorientation");

            // ---------------------------------------------------------------- the Avatar of Amascut devours a player left in the Shadowsands
            F.waiting = false;
            place(CX, CY - 5);
            perform(Native950BNakatraFight.Step.DEVOUR);
            safe(2);
            check(F.states.get(a.player) != null && F.states.get(a.player).inSands, "dragged again");
            int lunge = -1, kill = -1;
            for (int i = 0; i < 55 && kill < 0; i++) {
                Tick t = step();
                if (anim(t, AVATAR_DEVOUR)) lunge = i;
                if (a.player.isDead() || t.lost >= HP / 2) kill = i;
            }
            check(lunge >= 0 && kill == lunge + 3, "the Avatar of Amascut starts devouring (35995) 3 ticks before its instant kill lands, so the grab meets the kill (lunge " + lunge + ", kill " + kill + ")");
            Native950BossSeamAcceptance.tick(14);   // the instant kill and Icthlarin's rescue (no refills)

            noPresentationRefusals("at the end");
            // control: the allow-list is what admitted the ids above - 35997 (Nakatra's block, but not linked to her idle pose) is refused
            Native950BossPresentation.animate(F.boss, 35997, S.battle());
            check(S.battle().refusalReasons().containsKey("presentation:unlisted:SEQ:35997") && F.boss.getNextAnimation() == null,
                "control: an unlisted sequence (35997) is refused by the presentation allow-list and never queued " + S.battle().refusalReasons());
            check(Native950BossHooks.failures().isEmpty(), "no hook failures " + Native950BossHooks.failures());
            a.healthy("Nakatra visuals");
        } finally { world.releaseForTest(a.session); a.released = true; }
    }
}
