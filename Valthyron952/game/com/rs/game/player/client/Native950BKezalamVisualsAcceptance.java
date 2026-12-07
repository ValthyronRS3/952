package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.GraphicDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BOSSES10-VIS kezalam acceptance: a real session (encrypted inputs, real ticks, pinned randomness) fights Kezalam, and every
 * frame the client receives is decrypted and decoded here - independently of the mask/packet builders - to prove that the
 * wired presentation reaches the wire on the right tick:
 * <ul>
 *   <li>NPC_INFO animation blocks (bit 3: four smart2or4null ids + delay) for every attack on the tick it starts, the siphon
 *       channel and its replay, both sweeps, the death, and the scarab/obelisk sequences;</li>
 *   <li>MAP_ANIM spot animations (after UPDATE_ZONE_PARTIAL_FOLLOWS) for every Sanctum Blast square: the right size on the
 *       right tile, sent once on the telegraph tick, whose cache sequence lasts exactly until the landing tick;</li>
 *   <li>RUNCLIENTSCRIPT 10624/4252 and the varp 11774 write for the Divine Protection, Recently Resurrected and Resurrection
 *       Sickness buff-bar entries, and their removal when the countdowns end.</li>
 * </ul>
 * The ids are pinned here (not read from visuals.tsv) and the fight is reached through the registry and reflection, so the
 * same program runs against master's classes as the negative control.
 */
public final class Native950BKezalamVisualsAcceptance {
    static final String KEY = "kezalam";
    static final WorldTile EXIT = new WorldTile(1009, 9631, 0), ENTRANCE = new WorldTile(1007, 9632, 0), ARRIVAL = new WorldTile(5450, 1504, 1),
            LEDGE = new WorldTile(5454, 1504, 1), LANDING = new WorldTile(5459, 1504, 1), CENTRE = new WorldTile(5471, 1504, 1),
            OBELISK_N = new WorldTile(5471, 1518, 1);
    // ---------------------------------------------------------------- pinned ids (visuals.tsv / presentation.tsv)
    static final int MAGIC = 36028, MELEE = 36031, SCATTERED = 36033, TARGETED = 36032, GRAAAH = 36039, LINE = 36029, PRISON = 36038,
            SCARABS = 36036, SIPHON = 36037, SWEEP_1 = 36034, SWEEP_2 = 36035, DEATH = 36030,
            SCARAB_EXPLODE = 36040, SCARAB_BLOCK = 30697, SCARAB_DEATH = 30699, OBELISK_DEATH = 35994;
    static final int T3_2 = 8239, T5_4 = 8281, T7_4 = 8283, T10_4 = 8286, T7_3 = 8263;
    static final int DIVINE = 50063, RESURRECTED = 50064, SICKNESS = 50065, DIVINE_VARP = 11774, TOGGLE = 10624, DURATION = 4252;
    static final int[] KEZALAM_SPOTS = {8211, 8212, 8213, 8214, 8215, 8239, 8259, 8261, 8263, 8266, 8279, 8281, 8283, 8286};

    static int checks;
    static final List<String> FAILED = new ArrayList<String>();
    static Native950World world;
    static Native950BossSeamAcceptance.Client a;

    static void check(boolean v, String why) { checks++; if (!v) throw new AssertionError(why); }
    interface Body { void run() throws Exception; }
    static void scenario(String name, Body body) {
        try { body.run(); System.out.println("ok scenario: " + name); }
        catch (Throwable t) { FAILED.add(name); System.out.println("FAILED scenario: " + name + " -> " + t); t.printStackTrace(System.out); }
    }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true"); System.setProperty(Native950World.SPAWNS_PROPERTY, "true"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(0.9));
            world = Native950World.getInstance(); world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-kezalam-visuals-"));
            world.execute(() -> { run(store); return null; }).get(1500, TimeUnit.SECONDS);
            if (FAILED.isEmpty()) { System.out.println("PASS Native950BKezalamVisualsAcceptance: " + checks + " checks"); System.exit(0); }
            System.out.println("FAIL Native950BKezalamVisualsAcceptance: " + FAILED.size() + " scenario(s) failed: " + FAILED);
            System.exit(1);
        } catch (Throwable t) { t.printStackTrace(); System.out.println("FAIL Native950BKezalamVisualsAcceptance: " + t); System.exit(1); }
    }

    // ---------------------------------------------------------------- ticks and frames
    /** The frames the client decrypted during one real tick. */
    static List<Native950BossSeamAcceptance.Frame> step() {
        int mark = a.frames.size();
        Native950BossSeamAcceptance.tick(1);
        return new ArrayList<Native950BossSeamAcceptance.Frame>(a.frames.subList(mark, a.frames.size()));
    }
    static List<List<Native950BossSeamAcceptance.Frame>> steps(int n) { List<List<Native950BossSeamAcceptance.Frame>> out = new ArrayList<>(); for (int i = 0; i < n; i++) out.add(step()); return out; }
    static void tick(int n) { steps(n); }

    // ---------------------------------------------------------------- reflection helpers (the fight is not compiled in)
    static Object get(Object o, String name) throws Exception { Field f = field(o.getClass(), name); f.setAccessible(true); return f.get(o); }
    static void put(Object o, String name, Object v) throws Exception { Field f = field(o.getClass(), name); f.setAccessible(true); f.set(o, v); }
    static Field field(Class<?> c, String name) throws NoSuchFieldException { for (Class<?> k = c; k != null; k = k.getSuperclass()) try { return k.getDeclaredField(name); } catch (NoSuchFieldException next) { } throw new NoSuchFieldException(name); }
    static Object call(Object o, String name, Object... args) throws Exception {
        for (Class<?> k = o.getClass(); k != null; k = k.getSuperclass()) for (Method m : k.getDeclaredMethods())
            if (m.getName().equals(name) && m.getParameterCount() == args.length) { m.setAccessible(true); try { return m.invoke(o, args); } catch (InvocationTargetException e) { throw (Exception) (e.getCause() instanceof Exception ? e.getCause() : new RuntimeException(e.getCause())); } }
        throw new NoSuchMethodException(name);
    }
    static Object callStatic(String simple, String name, Object... args) throws Exception {
        Class<?> c = Class.forName("com.rs.game.player.client." + simple);
        for (Method m : c.getDeclaredMethods()) if (m.getName().equals(name) && m.getParameterCount() == args.length) { m.setAccessible(true); return m.invoke(null, args); }
        throw new NoSuchMethodException(simple + "." + name);
    }
    static int integer(Object o, String name) throws Exception { return ((Number) get(o, name)).intValue(); }
    static Native950BossModule module() { Native950BossModule m = Native950BossRegistry.module(KEY); check(m != null, "kezalam module registered " + Native950BossRegistry.failures()); return m; }
    static Native950BossInstances.Session session() { Native950BossInstances.Session s = Native950BossInstances.of(a.player); check(s != null && KEY.equals(s.key()), "player is in a kezalam instance " + a.messages()); return s; }
    static NPC npc(int id) { for (NPC n : session().battle().npcs()) if (n.getId() == id && !n.hasFinished() && !n.isDead()) return n; return null; }
    static List<NPC> npcs(int id) { List<NPC> out = new ArrayList<NPC>(); for (NPC n : session().battle().npcs()) if (n.getId() == id && !n.hasFinished() && !n.isDead()) out.add(n); return out; }
    static Object encounter() { NPC k = npc(31100); check(k != null, "Kezalam alive"); return session().battle().fight(k).encounter(); }
    static Native950BossFight fight() { return session().battle().fight(npc(31100)); }
    static long now() { return Native950BossClock.now(); }
    static WorldTile tile(WorldTile source) { return session().instance().tileOf(source); }
    static void place(WorldTile source) { a.move(tile(source)); }
    static void full() { a.player.setHitpoints(a.player.getMaxHitpoints()); }
    static void settle(Object e) throws Exception { put(e, "next", Long.MAX_VALUE); ((List<?>) get(e, "blasts")).clear(); ((List<?>) get(e, "bombs")).clear(); put(e, "generation", integer(e, "generation") + 1); full(); }
    static void hitNpc(NPC n, int engineDamage) { world.nativeCombat().abilityHit(a.player, n, engineDamage, false, Hit.HitLook.MAGIC_DAMAGE, 2); }
    static WorldObject object(int id, WorldTile at) { WorldObject o = Native950BossSeamAcceptance.objectAt(id, at); check(o != null, "object " + id + " placed at " + at); return o; }
    static void reply(int row) { io.netty.buffer.ByteBuf buf = io.netty.buffer.Unpooled.buffer(6); buf.writeInt((1188 << 16) | (8 + row * 5)); buf.writeByte(255); buf.writeByte(127); a.send(101, buf); }
    static void prepare(Player p) {
        for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(p, skill, 99);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(4151));
        p.getAppearence().generateAppearenceData(); p.getCombatDefinitions().setAutoRetaliate(false); p.setHitpoints(p.getMaxHitpoints());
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
    static boolean anim(List<Native950BossSeamAcceptance.Frame> fs, int sequence) { return any(fs, ServerPacket.NPC_INFO, animationBlock(sequence)); }
    static boolean any(List<Native950BossSeamAcceptance.Frame> fs, ServerPacket kind, byte[] needle) {
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == kind && contains(f.body, needle)) return true;
        return false;
    }
    static boolean contains(byte[] hay, byte[] needle) {
        outer:
        for (int i = 0; i + needle.length <= hay.length; i++) { for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer; return true; }
        return false;
    }
    /** MAP_ANIM (11 bytes: offset nibbles, u16 spot, ...) placed by the UPDATE_ZONE_PARTIAL_FOLLOWS before it: {spot, x, y}. */
    static List<int[]> spots(List<Native950BossSeamAcceptance.Frame> fs) {
        List<int[]> out = new ArrayList<int[]>();
        int[] origin = Native950QuestPresentation.origin(a.player);
        int zx = 0, zy = 0;
        for (Native950BossSeamAcceptance.Frame f : fs) {
            if (f.kind == ServerPacket.UPDATE_ZONE_PARTIAL_FOLLOWS) { zy = f.body[0]; zx = -f.body[1]; }
            if (f.kind != ServerPacket.MAP_ANIM) continue;
            check(f.body.length == 11, "MAP_ANIM is eleven bytes");
            int off = f.body[0] & 255, spot = ((f.body[1] & 255) << 8) | (f.body[2] & 255);
            out.add(new int[]{spot, origin[0] + zx * 8 + (off >> 4), origin[1] + zy * 8 + (off & 15)});
        }
        return out;
    }
    static List<int[]> spots(List<Native950BossSeamAcceptance.Frame> fs, int spot) { List<int[]> out = new ArrayList<int[]>(); for (int[] s : spots(fs)) if (s[0] == spot) out.add(s); return out; }
    static int kezalamSpots(List<Native950BossSeamAcceptance.Frame> fs) { int n = 0; for (int[] s : spots(fs)) for (int k : KEZALAM_SPOTS) if (s[0] == k) n++; return n; }
    /** RUNCLIENTSCRIPT: arg types, 0, the args last-first as ints, then the script id. Returns {script, arg0, arg1} for two-int calls. */
    static List<int[]> scripts(List<Native950BossSeamAcceptance.Frame> fs, int script) {
        List<int[]> out = new ArrayList<int[]>();
        for (Native950BossSeamAcceptance.Frame f : fs) {
            if (f.kind != ServerPacket.RUNCLIENTSCRIPT || f.body.length != 3 + 12 || f.body[0] != 'i' || f.body[1] != 'i' || f.body[2] != 0) continue;
            int last = i32(f.body, 3), first = i32(f.body, 7), id = i32(f.body, 11);
            if (id == script) out.add(new int[]{id, first, last});
        }
        return out;
    }
    static boolean script(List<Native950BossSeamAcceptance.Frame> fs, int script, int arg0, int arg1) { for (int[] s : scripts(fs, script)) if (s[1] == arg0 && s[2] == arg1) return true; return false; }
    static int i32(byte[] b, int o) { return ((b[o] & 255) << 24) | ((b[o + 1] & 255) << 16) | ((b[o + 2] & 255) << 8) | (b[o + 3] & 255); }
    /** VARP_SMALL (value, id>>8, id+128) or VARP_LARGE (id+128, id>>8, value intv1): the last value written to {@code varp}, or null. */
    static Integer varp(List<Native950BossSeamAcceptance.Frame> fs, int varp) {
        Integer value = null;
        for (Native950BossSeamAcceptance.Frame f : fs) {
            if (f.kind == ServerPacket.VARP_SMALL && f.body.length == 3 && (((f.body[1] & 255) << 8) | ((f.body[2] - 128) & 255)) == varp) value = (int) f.body[0];
            if (f.kind == ServerPacket.VARP_LARGE && f.body.length == 6 && (((f.body[1] & 255) << 8) | ((f.body[0] - 128) & 255)) == varp)
                value = ((f.body[4] & 255) << 24) | ((f.body[5] & 255) << 16) | ((f.body[2] & 255) << 8) | (f.body[3] & 255);
        }
        return value;
    }
    static List<Native950BossSeamAcceptance.Frame> all(List<List<Native950BossSeamAcceptance.Frame>> ticks) { List<Native950BossSeamAcceptance.Frame> out = new ArrayList<>(); for (List<Native950BossSeamAcceptance.Frame> t : ticks) out.addAll(t); return out; }
    /** The cache length, in ticks, of the sequence a spot animation plays (the telegraph must fade exactly on the damage tick). */
    static int spotTicks(int spot) {
        int seq = GraphicDefinitions.getGraphicDefinitions(spot).emoteId;
        byte[] raw = Cache.STORE.getIndexes()[20].getFile(seq >>> 7, seq & 127);
        AnimationDefinitions s = AnimationDefinitions.decodeStrict947(seq, raw, null);
        int cycles = s.modernInt25 >= 0 ? s.modernInt26b : s.getEmoteClientCycles();
        check(cycles % 30 == 0, "spot " + spot + " sequence " + seq + " is a whole number of ticks (" + cycles + ")");
        return cycles / 30;
    }
    static String kinds(List<Native950BossSeamAcceptance.Frame> fs) { Map<String, Integer> k = new TreeMap<String, Integer>(); for (Native950BossSeamAcceptance.Frame f : fs) k.merge(f.kind.name(), 1, Integer::sum); return k.toString(); }
    static String describe(List<int[]> ps) { StringBuilder s = new StringBuilder("["); for (int[] p : ps) s.append(Arrays.toString(p)); return s.append(']').toString(); }

    // ---------------------------------------------------------------- the scenarios
    static void run(Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0)); world.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(world, "kezvisa", 1, new int[]{13, 17, 19, 23}, EXIT, content, store, bank);
        try {
            prepare(a.player);
            Native950BuffBar.attach(a.player); Native950BuffBar.bootstrap(a.player); tick(1);
            check(Native950BuffBar.mounted(a.player), "the native buff and debuff bars are mounted");
            scenario("the ledge jump puts Divine Protection with three stacks on the buff bar", () -> {
                module().verifyCacheBindings();
                a.move(EXIT); tick(3);
                a.object(object(130744, ENTRANCE), 1, 130744); tick(4);
                reply(0); tick(4);
                check(a.player.matches(tile(ARRIVAL)), "arrival on the platform " + a.player);
                a.object(object(130673, tile(LEDGE)), 1, 130673);
                List<List<Native950BossSeamAcceptance.Frame>> ticks = steps(8);
                List<Native950BossSeamAcceptance.Frame> fs = all(ticks);
                check(a.player.matches(tile(LANDING)), "landed in the arena " + a.player);
                check(script(fs, TOGGLE, DIVINE, 1), "RUNCLIENTSCRIPT 10624(50063, 1): Divine Protection joins the buff bar");
                check(Integer.valueOf(3).equals(varp(fs, DIVINE_VARP)), "varp 11774 = 3: the stack count script 11077 draws (" + varp(fs, DIVINE_VARP) + ") refusals "
                        + Native950BossPresentation.refusalReasons(session().battle()) + " kinds " + kinds(fs));
            });
            scenario("the fight opens with the scattered blast: yell sequence, then fifteen 7x7 telegraphs two ticks later", () -> {
                Object e = encounter();
                NPC k = npc(31100);
                place(new WorldTile(5464, 1504, 1)); full(); tick(1);
                a.npc(k, 2);
                List<Native950BossSeamAcceptance.Frame> yell = null;
                for (int i = 0; i < 20 && yell == null; i++) { List<Native950BossSeamAcceptance.Frame> fs = step(); if ("Dhaaarken".equals(get(e, "lastYell"))) yell = fs; }
                check(yell != null, "Dhaaarken opens the fight");
                check(Native950BossHud.struct(session().battle()) == 49996, "Kezalam's opening starts the retail health HUD");
                world.nativeCombat().stop(a.player); put(e, "next", Long.MAX_VALUE);
                check(anim(yell, SCATTERED), "the yell tick carries sequence 36033 in NPC_INFO");
                check(kezalamSpots(yell) == 0, "no telegraph on the yell tick");
                List<Native950BossSeamAcceptance.Frame> plus1 = step(), plus2 = step();
                check(Native950BossHud.shownStruct(a.player) == 49996 && Integer.valueOf(0).equals(Native950BossHud.sentVarp(a.player, 10950)), "Kezalam HUD mode uses Sanctum's 0=Normal mapping");
                check(kezalamSpots(plus1) == 0, "no telegraph one tick after the yell");
                List<int[]> squares = spots(plus2, T7_4);
                Set<String> want = new TreeSet<String>(), got = new TreeSet<String>();
                for (int x : new int[]{5463, 5471, 5479}) for (int y : new int[]{1488, 1496, 1504, 1512, 1520}) { WorldTile w = tile(new WorldTile(x, y, 1)); want.add(w.getX() + "," + w.getY()); }
                for (int[] s : squares) got.add(s[1] + "," + s[2]);
                check(squares.size() == 15 && got.equals(want), "two ticks after the yell: fifteen 7x7 telegraphs 8283 on the square centres (edge rows drawn from the floor edge) " + describe(squares));
                check(spotTicks(T7_4) == 4, "8283's own sequence lasts the four telegraph ticks");
                List<List<Native950BossSeamAcceptance.Frame>> after = steps(4);
                check(kezalamSpots(all(after)) == 0, "sent once: no re-send before the landing");
            });
            scenario("targeted blasts: Graaah (11x11 on the boss at once), Kyaaa (nine 7x7) and Hrrrr (5x5 on the player)", () -> {
                Object e = encounter(); settle(e);
                place(new WorldTile(5467, 1504, 1)); tick(2);
                call(e, "targeted");
                List<Native950BossSeamAcceptance.Frame> t0 = step();
                check("Graaah".equals(get(e, "lastYell")) && anim(t0, GRAAAH), "Graaah plays 36039 on its tick");
                List<int[]> g = spots(t0, T10_4);
                WorldTile c = tile(CENTRE);
                check(g.size() == 1 && g.get(0)[1] == c.getX() && g.get(0)[2] == c.getY(), "the 11x11 telegraph 8286 on Kezalam's centre on the same tick (no message delay) " + describe(g));
                check(spotTicks(T10_4) == 4, "8286 lasts the four telegraph ticks");
                tick(6); settle(e);
                place(new WorldTile(5464, 1504, 1)); tick(2);
                call(e, "targeted");
                List<Native950BossSeamAcceptance.Frame> k0 = step();   // called between ticks: the telegraph is due on the second tick
                check("Kyaaa".equals(get(e, "lastYell")) && anim(k0, TARGETED) && kezalamSpots(k0) == 0, "Kyaaa plays 36032, no telegraph yet");
                List<Native950BossSeamAcceptance.Frame> k2 = step();
                check(spots(k2, T7_4).size() == 9, "two ticks later nine 7x7 telegraphs around her " + describe(spots(k2)));
                tick(6); settle(e);
                place(LANDING); tick(2);
                call(e, "targeted");
                List<Native950BossSeamAcceptance.Frame> h0 = step();
                check("Hrrrr".equals(get(e, "lastYell")) && anim(h0, TARGETED), "Hrrrr plays 36032");
                List<int[]> h = spots(step(), T5_4);
                WorldTile me = tile(LANDING);
                check(h.size() == 1 && h.get(0)[1] == me.getX() && h.get(0)[2] == me.getY(), "a 5x5 telegraph 8281 on the far player " + describe(h));
                check(spotTicks(T5_4) == 4, "8281 lasts four ticks");
                tick(6);
            });
            scenario("line blast: 36029, 3x3 telegraphs from the edges one step per tick, and a 7-tick attack delay", () -> {
                Object e = encounter(); settle(e);
                place(new WorldTile(5463, 1510, 1)); tick(2);
                // Through the rotation (phase 2, third column), so every step is sent from inside its own tick.
                put(e, "phase", 2); put(e, "specialIndex", 2); put(e, "autos", 4); put(e, "next", 0L);
                List<List<Native950BossSeamAcceptance.Frame>> ticks = new ArrayList<>();
                ticks.add(step());
                check("LINE".equals(get(e, "lastSpecial")) && "Paiiin".equals(get(e, "lastYell")), "phase 2 column 3 is the line");
                long delay = (Long) get(e, "next") - now();
                int steps = ((List<?>) get(e, "blasts")).size();
                ticks.addAll(steps(steps));
                check(anim(ticks.get(0), LINE), "Paiiin plays 36029");
                int total = 0;
                for (int k = 0; k < steps; k++) {
                    int n = spots(ticks.get(k), T3_2).size(); total += n;
                    check(n == 2 || n == 1 && k == steps - 1, "step " + k + ": " + n + " 3x3 telegraph(s) 8239 on its own tick");
                }
                check(spotTicks(T3_2) == 2, "8239 lasts the two telegraph ticks");
                check(total == 2 * steps - 1 || total == 2 * steps, "every square telegraphed once (" + total + ")");
                check(delay == 7, "the line's attack delay covers its 7-tick sequence (5 Aug 2024 fix): next action in " + delay);
                settle(e); put(e, "phase", 1); put(e, "specialIndex", 0); tick(9);
            });
            scenario("auto attacks: 36028 at range, 36031 in melee, each on its start tick", () -> {
                Object e = encounter(); settle(e);
                place(new WorldTile(5464, 1504, 1)); tick(2);
                put(e, "autos", 0); put(e, "next", 0L);
                List<Native950BossSeamAcceptance.Frame> t = step();
                check(integer(e, "autos") == 1 && anim(t, MAGIC), "magic auto plays 36028 on the attack tick");
                settle(e);
                place(new WorldTile(5468, 1504, 1)); tick(2);
                put(e, "autos", 0); put(e, "next", 0L);
                t = step();
                check(integer(e, "autos") == 1 && anim(t, MELEE), "melee auto plays 36031 on the attack tick");
                settle(e);
            });
            scenario("Moonstone Prison plays 36038 as the bar starts", () -> {
                Object e = encounter(); settle(e);
                place(new WorldTile(5463, 1510, 1)); tick(2);
                call(e, "prison");
                check(anim(step(), PRISON), "the prison sequence 36038");
                tick(16);
                for (NPC n : new ArrayList<NPC>(session().battle().npcs())) if (n.getId() >= 31090 && n.getId() <= 31095) session().battle().remove(n);
                tick(1);
            });
            scenario("Unstable Scarabs: 36036 summon, 30697 block, 30699 death and the 36040 wind-up two ticks before the explosion", () -> {
                Object e = encounter(); settle(e);
                place(new WorldTile(5471, 1512, 1)); tick(2);
                call(e, "scarabs");
                check(anim(step(), SCARABS), "the summon sequence 36036");
                List<NPC> scarabs = npcs(31097);
                check(scarabs.size() == 2, "two volatile scarab akhs");
                NPC s0 = scarabs.get(0), s1 = scarabs.get(1);
                check(Native950BossCombat.applyStatus(a.player, s0, Native950BossFight.StatusKind.STUN, 3), "stun");
                tick(1);
                hitNpc(s0, 50);
                boolean blocked = false;
                for (int i = 0; i < 2; i++) if (anim(step(), SCARAB_BLOCK)) blocked = true;
                check(blocked && !s0.isDead(), "a damaging hit on the stunned scarab plays its block 30697");
                hitNpc(s0, 300);
                boolean died = false;
                for (int i = 0; i < 3; i++) if (anim(step(), SCARAB_DEATH)) died = true;
                check(died && (s0.isDead() || s0.hasFinished()), "the killed scarab plays 30699");
                Object sc = ((Map<?, ?>) get(e, "scarabs")).get(s1);
                long boom = (Long) call(sc, "explodesAt");
                a.move(new WorldTile(s1.getX() + (s1.getX() > tile(CENTRE).getX() ? -3 : 3), s1.getY(), s1.getPlane()));   // stand where the second scarab is in view
                long wound = -1;
                while (now() < boom - 1) { List<Native950BossSeamAcceptance.Frame> fs = step(); if (anim(fs, SCARAB_EXPLODE) && wound < 0) wound = now(); }
                check(wound == boom - 2, "the wind-up 36040 reaches the client two ticks before the explosion (at " + wound + ", boom " + boom + ")");
                full(); int before = a.player.getHitpoints();
                tick(1);
                check(a.player.getHitpoints() < before && npcs(31097).isEmpty(), "the explosion lands on schedule and the scarab is gone");
                full();
            });
            scenario("siphon: 36037 on the phase tick and again when it runs out; the destroyed obelisk plays 35994", () -> {
                Object e = encounter(); settle(e);
                NPC k = npc(31100);
                place(new WorldTile(5471, 1512, 1)); tick(2);
                k.setHitpoints(40010); hitNpc(k, 500);
                List<Native950BossSeamAcceptance.Frame> t0 = step();
                check((Boolean) get(e, "siphoning") && anim(t0, SIPHON), "the siphon starts with 36037");
                List<List<Native950BossSeamAcceptance.Frame>> mid = steps(10);
                check(!anim(all(mid), SIPHON), "no replay inside its 11 ticks");
                check(anim(step(), SIPHON), "replayed on the 11th tick while still siphoning");
                NPC on = npc(31101);
                on.setHitpoints(1); hitNpc(on, 1000);
                boolean crumbled = false;
                for (int i = 0; i < 3; i++) if (anim(step(), OBELISK_DEATH)) crumbled = true;
                check(crumbled && integer(e, "phase") == 2, "the north obelisk dies with 35994 and phase 2 begins");
            });
            scenario("siphon timeout: 36034 at the timeout, 36035 three ticks later with the first blast", () -> {
                Object e = encounter(); settle(e);
                NPC k = npc(31100);
                place(new WorldTile(5471, 1500, 1)); tick(2);
                k.setHitpoints(20005); hitNpc(k, 500); tick(1);
                check((Boolean) get(e, "siphoning"), "the phase 3 siphon");
                List<Native950BossSeamAcceptance.Frame> t = null;
                for (int i = 0; i < 45 && !(Boolean) get(e, "sweeping"); i++) t = step();
                check((Boolean) get(e, "sweeping") && anim(t, SWEEP_1), "the timeout tick plays the first sweep 36034");
                full();
                List<List<Native950BossSeamAcceptance.Frame>> next = steps(3);
                check(!anim(all(next.subList(0, 2)), SWEEP_2) && anim(next.get(2), SWEEP_2) && integer(e, "sweepsLeft") == 1, "the second sweep 36035 starts with the first blast, three ticks on");
                full(); tick(4); full();
            });
            scenario("revive: Recently Resurrected and Resurrection Sickness on the bars with their timers, removed when they end", () -> {
                Object e = encounter(); settle(e);
                Native950BossFight f = fight();
                place(LANDING); tick(1);
                callStatic("Native950BKezalamSanctum", "grant", a.player, 3); tick(1);
                a.player.setHitpoints(100); call(e, "hit", f, a.player, "Soul Bomb");
                long revived = now();                                           // the lethal hit and the revive land at this clock
                List<Native950BossSeamAcceptance.Frame> r = step();
                check(!a.player.isDead() && ((Number) callStatic("Native950BKezalamSanctum", "stacks", a.player)).intValue() == 2, "revived with two stacks left");
                check(script(r, DURATION, RESURRECTED, 5) && script(r, TOGGLE, RESURRECTED, 1), "4252(50064, 5) + 10624(50064, 1): Recently Resurrected, 5 ticks");
                check(script(r, DURATION, SICKNESS, 20) && script(r, TOGGLE, SICKNESS, 1), "4252(50065, 20) + 10624(50065, 1): Resurrection Sickness on the debuff bar, 20 ticks");
                check(Integer.valueOf(2).equals(varp(r, DIVINE_VARP)), "varp 11774 = 2 stacks");
                long off = -1, sick = -1;
                for (int i = 0; i < 22; i++) {
                    List<Native950BossSeamAcceptance.Frame> t = step();
                    if (script(t, TOGGLE, RESURRECTED, 0)) off = now() - revived;
                    if (script(t, TOGGLE, SICKNESS, 0)) sick = now() - revived;
                }
                check(off == 5, "Recently Resurrected leaves the bar on the tick its 5 ticks of immunity end (+" + off + ")");
                check(sick == 20, "Resurrection Sickness leaves the debuff bar when its 20 ticks end (+" + sick + ")");
            });
            scenario("hard mode telegraphs use the 3-tick spots (7x7 8263)", () -> {
                Object e = encounter(); settle(e);
                place(new WorldTile(5464, 1504, 1)); tick(2);
                put(e, "hard", true);
                try {
                    call(e, "scattered"); step();
                    List<int[]> hm = spots(step(), T7_3);
                    check(hm.size() == 15 && spotTicks(T7_3) == 3, "hard mode: fifteen 8263 whose sequence lasts the 3 telegraph ticks " + describe(hm));
                } finally { put(e, "hard", false); }
                tick(4); settle(e);
            });
            scenario("death: 36030 on the kill tick; no presentation refusals in the whole fight", () -> {
                Object e = encounter(); settle(e);
                Native950BossBattle battle = session().battle();
                NPC k = npc(31100);
                place(new WorldTile(5464, 1504, 1)); tick(2);
                put(e, "phase", 3); put(e, "siphoning", false); put(e, "sweeping", false);
                k.setHitpoints(1); hitNpc(k, 100000);
                boolean died = false;
                for (int i = 0; i < 4 && !died; i++) if (anim(step(), DEATH)) died = true;
                check(died, "the kill plays 36030");
                Map<String, Integer> refused = new TreeMap<String, Integer>();
                for (Map.Entry<String, Integer> r : Native950BossPresentation.refusalReasons(battle).entrySet()) if (r.getKey().startsWith("presentation:")) refused.put(r.getKey(), r.getValue());
                check(refused.isEmpty(), "no refused presentation " + refused);
                tick(10);
            });
            scenario("hygiene", () -> {
                check(Native950BossHooks.failures().isEmpty(), "no hook failures " + Native950BossHooks.failures());
                a.healthy("Kezalam visuals");
            });
        } finally {
            world.releaseForTest(a.session); a.released = true;
        }
    }
}
