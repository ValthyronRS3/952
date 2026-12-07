package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import java.io.ByteArrayOutputStream;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Kerapac, the bound - visuals (BOSSES10 visuals pass, module 146). One real encrypted session enters the colosseum through
 * the gateway (object click + dialogue reply), runs to the drain and fights on real world ticks; every expectation is read
 * back out of the frames that session received, with decoders written here (never the server's encoders): the NPC_INFO
 * addition records (bit reader), the NPC animation block (four smart2or4null ids + delay), the NPC spot-animation record and
 * the zone-addressed MAP_ANIM tile graphic. Each wired visual is asserted on the tick its attack starts (sequence) and on its
 * damage tick (impact / wall), in normal and hard mode.
 *
 * <p>The ids are literals on purpose (they are the cache facts under test, not the implementation's constants), so this
 * program also compiles against master, where it fails on the first visual (negative control).
 */
public final class Native950BKerapacVisualsAcceptance {
    static int checks;
    /** -Dkerapac.visuals.soft=true (negative control): report every failed check and keep going, exit 1 at the end. */
    static final boolean SOFT = Boolean.getBoolean("kerapac.visuals.soft");
    static final List<String> FAILED = new ArrayList<String>();
    static void check(boolean ok, String why) {
        checks++;
        if (!ok) { if (!SOFT) throw new AssertionError(why); FAILED.add(checks + " " + why); System.out.println("FAIL " + checks + " " + why); return; }
        System.out.println("ok " + checks + " " + why);
    }

    // Cache facts (see presentation.tsv / status/v-kerapac-report.md): Beasts ability-guide sequences and the inferred roles.
    static final int KERAPAC = 28069, ECHO = 28070, HM_ECHO = 28076;
    static final int SEQ_ENTRANCE = 34186, SEQ_AUTO = 34192, SEQ_SHATTER = 34198, SEQ_SLAM = 34193, SEQ_ROOT = 34190,
            SEQ_LIGHTNING = 34197, SEQ_TRANSITION = 34199, SEQ_ENRAGE = 34200, SEQ_OVERCHARGE = 34201, SEQ_DEATH = 34189;
    static final int SPOT_SLAM = 7487, SPOT_BOLT = 7500, SPOT_OVERCHARGE = 7497;
    static final int ENTRANCE_TICKS = 12, NPC_BITS = 7;

    static final boolean DEBUG = Boolean.getBoolean("kerapac.visuals.debug");
    static Native950BossSeamAcceptance.Client a;
    static int tickNo;
    /** Frames the session received on each world tick (tick number -> frames). */
    static final Map<Integer, List<Native950BossSeamAcceptance.Frame>> BY_TICK = new HashMap<Integer, List<Native950BossSeamAcceptance.Frame>>();

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.3));
            Native950World world = Native950World.getInstance();
            world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-kerapac-visuals-"));
            world.execute(() -> { run(world, store); return null; }).get(900, TimeUnit.SECONDS);
            if (!FAILED.isEmpty()) { System.out.println("FAILED " + FAILED.size() + " of " + checks + " checks: " + FAILED); System.exit(1); }
            System.out.println("PASS Native950BKerapacVisualsAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    // ------------------------------------------------------------------ ticks and frames

    /** One world tick; returns the frames this session received during it. */
    static List<Native950BossSeamAcceptance.Frame> tick() {
        int from = a.frames.size();
        Native950BossSeamAcceptance.tick(1);
        tickNo++;
        List<Native950BossSeamAcceptance.Frame> got = new ArrayList<Native950BossSeamAcceptance.Frame>(a.frames.subList(from, a.frames.size()));
        BY_TICK.put(tickNo, got);
        if (DEBUG) {
            StringBuilder d = new StringBuilder("tick " + tickNo + " clock=" + Native950BossClock.now() + ":");
            for (int[] add : additions(got)) d.append(" add[").append(add[1]).append("]");
            for (int s : new int[]{SEQ_ENTRANCE, SEQ_AUTO, SEQ_SHATTER, SEQ_SLAM, SEQ_ROOT, SEQ_LIGHTNING, SEQ_TRANSITION, SEQ_ENRAGE, SEQ_OVERCHARGE, SEQ_DEATH})
                if (seq(got, s)) d.append(" seq").append(s);
            for (int s : new int[]{SPOT_SLAM, SPOT_BOLT}) if (!mapAnims(got, s).isEmpty()) d.append(" map").append(s).append("x").append(mapAnims(got, s).size());
            System.out.println(d);
        }
        return got;
    }
    static void heal() { a.player.setHitpoints(a.player.getMaxHitpoints()); a.player.getPrayer().closeAllPrayers(); }
    static List<Native950BossSeamAcceptance.Frame> healTick() { heal(); return tick(); }
    static void ticks(int n) { for (int i = 0; i < n; i++) healTick(); }
    /** Places the player on a tile through the recorded ticks (the kit's move() ticks outside this programme's log). */
    static void walkTo(WorldTile t) {
        a.player.resetWalkSteps();
        a.player.setNextWorldTile(new WorldTile(t));
        for (int i = 0; i < 3 && !a.player.matches(t); i++) healTick();
        check(a.player.matches(t), "moved to " + t);
    }
    static Map<String, Integer> presentationRefusals(Native950BossBattle b) {
        Map<String, Integer> out = new TreeMap<String, Integer>();
        for (Map.Entry<String, Integer> r : Native950BossPresentation.refusalReasons(b).entrySet()) if (r.getKey().startsWith("presentation:")) out.put(r.getKey(), r.getValue());
        return out;
    }
    static void hold(Native950BKerapacEncounter e) { e.fight.setNextAttack(10000); e.busyUntil = Long.MAX_VALUE; }

    /** Called after the transition's first NPC_INFO; use literal cache durations, not the scheduler's helper. */
    static void completeTransition(Native950BKerapacEncounter e, int next, boolean hard) {
        int duration = next <= 3 ? 12 : hard ? 16 : 8;
        for (int elapsed = 1; elapsed < duration; elapsed++) {
            check(e.transition && e.phase == next - 1 && e.fight.invulnerable(),
                    "phase " + next + " retains its transition at tick " + elapsed + "/" + duration);
            check(!seq(healTick(), SEQ_AUTO), "no auto interrupts phase " + next + " transition at tick " + (elapsed + 1));
        }
        check(e.phase == next && !e.transition, "phase " + next + " completes after its " + duration + "-tick clip");
        if (hard && next == 4)
            check(!seq(healTick(), SEQ_AUTO), "hard phase 4 holds its first cast during the east-edge teleport publication");
        check(seq(healTick(), SEQ_AUTO), "phase " + next + " attacks immediately after its completed transition");
    }

    /** The 950 NPC animation block: four smart2or4null sequence slots then a plain delay byte (Native950NpcMasks bit 3). */
    static byte[] animationBlock(int sequence) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int slot = 0; slot < 4; slot++) {
            if (sequence < 0x7FFF) { out.write(sequence >>> 8); out.write(sequence); }
            else { int v = sequence | 0x80000000; out.write(v >>> 24); out.write(v >>> 16); out.write(v >>> 8); out.write(v); }
        }
        out.write(0);
        return out.toByteArray();
    }
    /** An NPC spot-animation add record from its id on: ushort128 id, height 0 / delay 0 (permuted int), rotation 0 (128 - 0). */
    static byte[] spotRecord(int spot) { return new byte[]{(byte) (spot >>> 8), (byte) (spot + 128), 0, 0, 0, 0, (byte) 128}; }
    static int occurrences(byte[] hay, byte[] needle) {
        int n = 0;
        outer:
        for (int i = 0; i + needle.length <= hay.length; i++) {
            for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer;
            n++;
        }
        return n;
    }
    static int npcInfoCount(List<Native950BossSeamAcceptance.Frame> frames, byte[] needle) {
        int n = 0;
        for (Native950BossSeamAcceptance.Frame f : frames) if (f.kind == ServerPacket.NPC_INFO) n += occurrences(f.body, needle);
        return n;
    }
    static boolean seq(List<Native950BossSeamAcceptance.Frame> frames, int sequence) { return npcInfoCount(frames, animationBlock(sequence)) > 0; }

    /** NPC_INFO additions {index, type, dx, dy}: retained entries are walked with the 950 selectors, then index16 records. */
    static List<int[]> additions(List<Native950BossSeamAcceptance.Frame> frames) {
        List<int[]> out = new ArrayList<int[]>();
        for (Native950BossSeamAcceptance.Frame f : frames) {
            if (f.kind != ServerPacket.NPC_INFO) continue;
            Bits r = new Bits(f.body);
            int retained = r.read(8);
            for (int i = 0; i < retained; i++) {
                if (r.read(1) == 0) continue;
                int selector = r.read(2);
                if (selector == 1) { r.read(3); r.read(1); }
                else if (selector == 2) { if (r.read(1) == 0) { r.read(3); r.read(1); } else { r.read(3); r.read(3); r.read(1); } }
            }
            while (r.remaining() >= 16) {
                int index = r.read(16);
                if (index == 65535) break;
                int dy = signed(r.read(NPC_BITS), NPC_BITS);
                r.read(1); r.read(3);
                int type = r.read(16);
                r.read(2); r.read(1);
                int dx = signed(r.read(NPC_BITS), NPC_BITS);
                out.add(new int[]{index, type, dx, dy});
            }
        }
        return out;
    }
    static int signed(int v, int bits) { return v >= 1 << (bits - 1) ? v - (1 << bits) : v; }
    static boolean added(List<Native950BossSeamAcceptance.Frame> frames, int type) { for (int[] add : additions(frames)) if (add[1] == type) return true; return false; }
    static final class Bits {
        final byte[] data; int pos;
        Bits(byte[] data) { this.data = data; }
        int remaining() { return data.length * 8 - pos; }
        int read(int n) { int v = 0; for (int i = 0; i < n; i++, pos++) v = (v << 1) | ((data[pos >>> 3] >>> (7 - (pos & 7))) & 1); return v; }
    }

    /** World tiles of every MAP_ANIM {@code spot} in the frames (zone from the preceding UPDATE_ZONE_PARTIAL_FOLLOWS). */
    static List<WorldTile> mapAnims(List<Native950BossSeamAcceptance.Frame> frames, int spot) {
        List<WorldTile> out = new ArrayList<WorldTile>();
        WorldTile loaded = a.player.getLastLoadedMapRegionTile();
        int half = Native950Packets.SCENE_SIZE >> 4, ox = (loaded.getChunkX() - half) << 3, oy = (loaded.getChunkY() - half) << 3;
        int zx = 0, zy = 0, plane = 0;
        for (Native950BossSeamAcceptance.Frame f : frames) {
            if (f.kind == ServerPacket.UPDATE_ZONE_PARTIAL_FOLLOWS) { zy = f.body[0]; zx = -f.body[1]; plane = (f.body[2] & 255) - 128; }
            else if (f.kind == ServerPacket.MAP_ANIM && (((f.body[1] & 255) << 8) | (f.body[2] & 255)) == spot) {
                int off = f.body[0] & 255;
                out.add(new WorldTile(ox + zx * 8 + (off >>> 4), oy + zy * 8 + (off & 7), plane));
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ the programme

    static void run(Native950World world, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        Native950BKerapac m = (Native950BKerapac) Native950BossRegistry.module("kerapac");
        check(m != null, "Kerapac module registered " + Native950BossRegistry.failures());
        m.verifyCacheBindings();
        check(true, "pins, presentation rows and the visual evidence chain verified against the running cache");
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        world.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(world, "kerapacvisa", 1, new int[]{11, 23, 37, 53}, Native950BKerapac.OUTSIDE, content, store, bank);
        for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(a.player, skill, 99);
        a.player.getCombatDefinitions().setAutoRetaliate(false);
        a.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON, new com.rs.game.item.Item(861));
        a.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_ARROWS, new com.rs.game.item.Item(882, 10000));
        a.player.getAppearence().generateAppearenceData();
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        try {
            normalMode(world, m);
            hardMode(world, m);
            check(Native950BossHooks.failures().isEmpty(), "no isolated boss hook failures " + Native950BossHooks.failures());
            a.healthy("Kerapac visuals");
        } finally {
            world.releaseForTest(a.session); a.released = true;
        }
    }

    static Native950BKerapacEncounter enter(Native950BKerapac m, boolean hard) {
        WorldObject gate = Native950BossSeamAcceptance.objectAt(Native950BKerapac.GATEWAY, Native950BKerapac.GATEWAY_TILE);
        check(gate != null, "Colosseum gateway 120046");
        a.object(gate, 1, Native950BKerapac.GATEWAY);
        ticks(3);
        Native950BossInstanceWindowAcceptance.awaitWindow(a); if (hard) Native950BossInstanceWindowAcceptance.press(a, 4); Native950BossInstanceWindowAcceptance.startOpen(a);
        ticks(3);
        Native950BKerapacEncounter e = m.encounter(a.player);
        check(e != null && e.phase == 0 && e.hard == hard, "encrypted Enter + mode reply builds a " + (hard ? "hard" : "normal") + " colosseum");
        return e;
    }

    /** Runs to the drain; returns the tick Kerapac (28069) was added in this session's NPC_INFO. */
    static int landing(Native950BKerapacEncounter e) {
        walkTo(e.real(356, 159));
        walkTo(e.real(350, 156));
        for (int i = 0; i < 8 && e.npc == null; i++) healTick();
        check(e.npc != null && e.npc.getId() == KERAPAC, "Kerapac leaps down when the player reaches the drain");
        int spawned = -1;
        for (int t = tickNo; t >= Math.max(1, tickNo - 8) && spawned < 0; t--) if (added(BY_TICK.get(t), KERAPAC)) spawned = t;
        if (spawned < 0) { healTick(); if (added(BY_TICK.get(tickNo), KERAPAC)) spawned = tickNo; }
        check(spawned > 0, "decoded NPC_INFO adds Kerapac 28069");
        check(Native950BossHud.shownStruct(a.player) == 45409 && Integer.valueOf(e.hard ? 2 : 1).equals(Native950BossHud.sentVarp(a.player, 10950)), "Kerapac retail HUD uses the combat struct and selected mode");
        check(seq(BY_TICK.get(spawned), SEQ_ENTRANCE), "entrance: sequence " + SEQ_ENTRANCE + " rides on the very NPC_INFO that adds Kerapac (tick " + spawned + ")");
        return spawned;
    }

    static void normalMode(Native950World world, Native950BKerapac m) {
        Native950BKerapacEncounter e = enter(m, false);
        int spawned = landing(e);

        // Auto-attack: the first cast follows the entrance animation; the cast is on the launch tick, the hit two ticks later.
        int cast = -1;
        for (int i = 0; i < ENTRANCE_TICKS + 4 && cast < 0; i++) { List<Native950BossSeamAcceptance.Frame> f = healTick(); if (seq(f, SEQ_AUTO)) cast = tickNo; }
        check(cast - spawned == ENTRANCE_TICKS, "first auto-attack cast (" + SEQ_AUTO + ") " + ENTRANCE_TICKS + " ticks after the landing (" + (cast - spawned) + ")");
        int hp = a.player.getHitpoints();
        tick();
        check(a.player.getHitpoints() == hp, "the auto-attack is still in flight one tick after the cast");
        tick();
        check(a.player.getHitpoints() < hp, "the auto-attack lands on the second tick after the cast (" + (hp - a.player.getHitpoints()) + " HP)");
        hold(e);
        ticks(6);

        // Shatter: the staff raise is on the shout tick.
        int[] sw = e.sw();
        walkTo(e.real(sw[0] + 4, sw[1] + 1));
        heal();
        e.shatter();
        hold(e);
        List<Native950BossSeamAcceptance.Frame> f = tick();
        check(seq(f, SEQ_SHATTER), "Shatter: sequence " + SEQ_SHATTER + " (Beasts guide struct 45412) on the shout tick");
        ticks(Native950BKerapacMechanics.A.telegraphTicks("Shatter") + 12);

        // Jumping Slam: leap on the launch tick, the 7x7 impact graphic on the landing (damage) tick, rooted strikes after.
        hold(e);
        walkTo(e.real(343, 153));
        heal();
        e.startSlams();
        f = tick();
        check(seq(f, SEQ_SLAM), "Jumping Slam: sequence " + SEQ_SLAM + " (Beasts guide struct 45413) on the launch tick");
        check(mapAnims(f, SPOT_SLAM).isEmpty(), "no impact before the dive lands");
        int telegraph = Native950BKerapacMechanics.A.telegraphTicks("Jumping Slam");
        for (int i = 1; i < telegraph - 1; i++) { f = healTick(); check(mapAnims(f, SPOT_SLAM).isEmpty(), "still airborne " + i); }
        heal();
        f = tick();
        List<WorldTile> impact = mapAnims(f, SPOT_SLAM);
        check(impact.size() == 1 && e.rooted && Native950BossStatus.walkRefusal(a.player) != null,
                "the slam lands: impact graphic " + SPOT_SLAM + " on the damage tick, the player stunned the same tick " + impact);
        heal();
        int before0 = a.player.getHitpoints();
        f = tick(); // the dive's teleport is applied in this tick's movement
        WorldTile centre = new WorldTile(e.npc.getX() + 1, e.npc.getY() + 1, e.npc.getPlane());
        check(!impact.isEmpty() && impact.get(0).matches(centre), "the impact is centred on his 3x3 landing body " + impact + " vs " + centre);
        boolean strike = seq(f, SEQ_ROOT);
        if (strike) check(a.player.getHitpoints() < before0, "rooted strike " + SEQ_ROOT + " plays on the tick its 1,500 hit lands");
        for (int i = 0; i < 6 && !strike; i++) {
            heal();
            int before = a.player.getHitpoints();
            f = tick();
            if (seq(f, SEQ_ROOT)) { strike = true; check(a.player.getHitpoints() < before, "rooted strike " + SEQ_ROOT + " plays on the tick its 1,500 hit lands"); }
        }
        check(strike, "rooted strikes animate");
        int[][] away = {{357, 165}, {343, 153}, {357, 153}, {343, 165}};
        for (int i = 0; i < 60 && e.slam != 0; i++) {
            if (e.rooted) { int[] t = away[i % away.length]; a.player.setNextWorldTile(e.real(t[0], t[1])); } // leave the root radius
            healTick();
        }
        check(e.slam == 0, "the slam sequence completes");
        hold(e);
        ticks(4);

        // Lightning Strike: channel on the shout tick; after the channel the bolts strike along the wall front, every tick.
        heal();
        e.lightning();
        hold(e);
        f = tick();
        check(seq(f, SEQ_LIGHTNING), "Lightning Strike: sequence " + SEQ_LIGHTNING + " (Beasts guide struct 45414) on the shout tick");
        int channel = Native950BKerapacMechanics.A.telegraphTicks("Lightning Strike");
        for (int i = 1; i < channel - 1; i++) { f = healTick(); check(mapAnims(f, SPOT_BOLT).isEmpty(), "channelling, no wall yet " + i); }
        f = healTick();
        check(e.walls.size() == 1, "phase 1: one wall");
        List<WorldTile> bolts = mapAnims(f, SPOT_BOLT);
        int side = e.walls.get(0).side;
        check(!bolts.isEmpty() && onFront(e, bolts, side, 0), "the wall appears as bolt graphic " + SPOT_BOLT + " along its front the tick it spawns " + bolts);
        f = healTick();
        bolts = mapAnims(f, SPOT_BOLT);
        check(!bolts.isEmpty() && onFront(e, bolts, side, 1), "and advances one tile the next tick " + bolts);
        // stand on the front two steps ahead: the bolts are drawn on the tick that tile is hit
        int[] ahead = side == 0 ? new int[]{350, 177 - 3} : side == 1 ? new int[]{366 - 3, 159} : side == 2 ? new int[]{350, 142 + 3} : new int[]{334 + 3, 159};
        a.player.setNextWorldTile(e.real(ahead[0], ahead[1]));
        heal();
        tick();
        int hit = -1, drawn = -1;
        for (int i = 0; i < 4 && hit < 0; i++) {
            heal();
            int before = a.player.getHitpoints();
            f = tick();
            for (WorldTile t : mapAnims(f, SPOT_BOLT)) if ((side == 0 || side == 2 ? t.getY() : t.getX()) == (side == 0 || side == 2 ? a.player.getY() : a.player.getX())) drawn = tickNo;
            if (a.player.getHitpoints() < before) hit = tickNo;
        }
        check(hit > 0 && drawn == hit, "the wall's bolts reach the player's row on the tick the lightning hits (drawn " + drawn + ", hit " + hit + ")");
        e.walls.clear();
        ticks(2);

        // The live-check helper: ;;nxt boss kerapacfx <attack> starts that attack in the caller's own fight.
        hold(e);
        String reply = Native950BossHooks.devCommand(a.player, new String[]{"kerapacfx", "shatter"});
        hold(e);
        f = tick();
        check(seq(f, SEQ_SHATTER) && reply != null && reply.contains("Shatter"), ";;nxt boss kerapacfx shatter starts a Shatter for a live check (" + reply + ")");
        ticks(Native950BKerapacMechanics.A.telegraphTicks("Shatter") + 12);

        // Phase transitions: the Needle (phases 2 and 3), then the Staff of Armadyl (normal phase 4).
        for (int next = 2; next <= 4; next++) {
            hold(e);
            e.npc.setHitpoints(next == 4 ? 5001 : 5100);
            world.nativeCombat().abilityHit(a.player, e.npc, 500, false, Hit.HitLook.MAGIC_DAMAGE, 2);
            check(e.transition, "phase " + (next - 1) + " ends at 50,000");
            f = tick();
            int expected = next <= 3 ? SEQ_TRANSITION : SEQ_ENRAGE;
            check(seq(f, expected), "phase " + next + " transition sequence " + expected + " on the tick the phase ends");
            completeTransition(e, next, false);
            check(e.phase == next, "phase " + next);
            if (next == 2) {
                hold(e);
                e.shatter();
                hold(e);
                f = tick();
                check(added(f, ECHO) && npcInfoCount(f, animationBlock(SEQ_SHATTER)) >= 2,
                        "phase 2 Shatter: the Echo of Kerapac (28070) is added and both play " + SEQ_SHATTER + " on the same tick");
                ticks(Native950BKerapacMechanics.A.telegraphTicks("Shatter") + 12);
                // the live rotation: his own step places the echo inside the combat pass; it shows on its first visible frame
                e.stepIndex = 3;
                e.busyUntil = 0;
                e.fight.setNextAttack(1);
                int shout = -1, echoSeen = -1;
                for (int i = 0; i < 6 && echoSeen < 0; i++) {
                    f = healTick();
                    if (shout < 0 && seq(f, SEQ_SHATTER)) shout = tickNo;
                    if (added(f, ECHO)) { echoSeen = tickNo; check(npcInfoCount(f, animationBlock(SEQ_SHATTER)) >= 2, "the rotation's echo plays " + SEQ_SHATTER + " (with Kerapac) on the frame that adds it"); }
                }
                check(shout > 0 && echoSeen == shout, "rotation Shatter: Kerapac and his echo start together on the shout tick " + shout + " / " + echoSeen);
                hold(e);
                ticks(Native950BKerapacMechanics.A.telegraphTicks("Shatter") + 12);
            }
        }

        // Death: the dying sequence on the killing tick.
        hold(e);
        e.npc.setHitpoints(100);
        world.nativeCombat().abilityHit(a.player, e.npc, 5000, false, Hit.HitLook.MAGIC_DAMAGE, 2);
        check(e.complete, "normal phase 4 ends at 0");
        f = tick();
        check(seq(f, SEQ_DEATH), "death sequence " + SEQ_DEATH + " on the killing tick");
        check(presentationRefusals(e.battle).isEmpty(), "no presentation refusals in the normal fight " + presentationRefusals(e.battle));
        ticks(3);
        Native950BossInstances.leave(a.player);
        ticks(4);
        check(Native950BossInstances.of(a.player) == null, "left the colosseum");
    }

    static void hardMode(Native950World world, Native950BKerapac m) {
        Native950BKerapacEncounter e = enter(m, true);
        landing(e);
        for (int next = 2; next <= 4; next++) {
            hold(e);
            e.npc.setHitpoints(5001);
            world.nativeCombat().abilityHit(a.player, e.npc, 500, false, Hit.HitLook.MAGIC_DAMAGE, 2);
            List<Native950BossSeamAcceptance.Frame> f = tick();
            if (next <= 3) check(seq(f, SEQ_TRANSITION), "hard phase " + next + " transition sequence " + SEQ_TRANSITION);
            else check(seq(f, SEQ_OVERCHARGE) && npcInfoCount(f, spotRecord(SPOT_OVERCHARGE)) == 1,
                    "hard phase 4 Overcharge: sequence " + SEQ_OVERCHARGE + " and its spot animation " + SPOT_OVERCHARGE + " (Beasts guide struct 45415) on the same tick");
            completeTransition(e, next, true);
            check(e.phase == next, "hard phase " + next);
        }
        check(e.threads != null, "hard phase 4 fractures time");
        hold(e);
        walkTo(e.real(348, 159)); // within view (15 tiles) of the north, west and south echoes
        int casts = 0;
        for (int i = 0; i < 8 && casts == 0; i++) { List<Native950BossSeamAcceptance.Frame> f = healTick(); casts = npcInfoCount(f, animationBlock(SEQ_AUTO)); }
        check(casts == 3, "the three hard phase-4 echoes (28076) cast with Kerapac's auto-attack sequence " + SEQ_AUTO + " (" + casts + ")");
        NPC echo = e.threads.echoes[0].fight.npc();
        check(echo.getId() == HM_ECHO, "echo 28076");
        echo.setHitpoints(10);
        world.nativeCombat().abilityHit(a.player, echo, 1000, false, Hit.HitLook.MAGIC_DAMAGE, 2);
        List<Native950BossSeamAcceptance.Frame> f = tick();
        check(seq(f, SEQ_DEATH), "a restrained echo plays the death sequence " + SEQ_DEATH);
        check(presentationRefusals(e.battle).isEmpty(), "no presentation refusals in the hard fight " + presentationRefusals(e.battle));
        Native950BossInstances.leave(a.player);
        ticks(4);
    }

    /** Every bolt is on the wall's front line for {@code advanced} and inside the arena box, one every few tiles. */
    static boolean onFront(Native950BKerapacEncounter e, List<WorldTile> bolts, int side, int advanced) {
        int front = side == 0 ? 177 - advanced : side == 1 ? 366 - advanced : side == 2 ? 142 + advanced : 334 + advanced;
        Set<Integer> lanes = new HashSet<Integer>();
        for (WorldTile t : bolts) {
            int[] s = e.src(t);
            if (s == null) return false;
            int along = side == 0 || side == 2 ? s[1] : s[0], lane = side == 0 || side == 2 ? s[0] : s[1];
            if (along != front) return false;
            lanes.add(lane);
        }
        return lanes.size() == bolts.size() && lanes.size() >= 3;
    }
}
