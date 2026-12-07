package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BOSSES10 kezalam acceptance: real encrypted client input through real sessions and real ticks, pinned randomness.
 * The Kezalam fight is reached through the registry and its state through reflection; the Sanctum run scenarios (int-sanctum)
 * drive the integrated run with the nakatra module present: Kezalam kill -> saved progress -> Nakatra's platform -> Nakatra
 * kill -> run reset + hard-mode unlock, the one Sanctum of Rebirth Treasure, and a group continuing together.
 */
public final class Native950BKezalamAcceptance {
    static final String KEY = "kezalam";
    static final WorldTile EXIT = new WorldTile(1009, 9631, 0), ENTRANCE = new WorldTile(1007, 9632, 0), CHEST_OUT = new WorldTile(1009, 9637, 0),
            PIER_GONDOLA = new WorldTile(1007, 9603, 0), PIER = new WorldTile(1011, 9606, 0), UM_GONDOLA = new WorldTile(1078, 1821, 1), UM_DOCK = new WorldTile(1078, 1822, 1),
            ARRIVAL = new WorldTile(5450, 1504, 1), LEDGE = new WorldTile(5454, 1504, 1), LANDING = new WorldTile(5459, 1504, 1), ARCHWAY = new WorldTile(5448, 1501, 1),
            HOME = new WorldTile(5469, 1502, 1), CENTRE = new WorldTile(5471, 1504, 1), OBELISK_N = new WorldTile(5471, 1518, 1), OBELISK_S = new WorldTile(5471, 1490, 1);
    static int checks;
    static final List<String> FAILED = new ArrayList<String>();
    static Native950World world;
    static Native950BossSeamAcceptance.Client a, b;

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
            final double unit = Double.parseDouble(System.getProperty("kezalam.unit", "0.9"));   // S: rerun with -Dkezalam.unit=0.1
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(unit));
            world = Native950World.getInstance(); world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-kezalam-acceptance-"));
            world.execute(() -> { run(store); return null; }).get(1500, TimeUnit.SECONDS);
            if (FAILED.isEmpty()) { System.out.println("PASS Native950BKezalamAcceptance: " + checks + " checks"); System.exit(0); }
            System.out.println("FAIL Native950BKezalamAcceptance: " + FAILED.size() + " scenario(s) failed: " + FAILED);
            System.exit(1);
        } catch (Throwable t) { t.printStackTrace(); System.out.println("FAIL Native950BKezalamAcceptance: " + t); System.exit(1); }
    }

    // ------------------------------------------------------------------ harness helpers
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void reply(Native950BossSeamAcceptance.Client c, int row) {
        io.netty.buffer.ByteBuf buf = io.netty.buffer.Unpooled.buffer(6); buf.writeInt((1188 << 16) | (8 + row * 5)); buf.writeByte(255); buf.writeByte(127); c.send(101, buf);
    }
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
    static Native950BossInstances.Session session(Player p) { Native950BossInstances.Session s = Native950BossInstances.of(p); check(s != null && KEY.equals(s.key()), "player is in a kezalam instance " + p + " msgs=" + (a != null && p == a.player ? a.messages() : b != null ? b.messages() : null)); return s; }
    static Native950BossInstances.Session nakatraSession(Player p) { Native950BossInstances.Session s = Native950BossInstances.of(p); check(s != null && "nakatra".equals(s.key()), "player is in a Nakatra instance " + p + " msgs=" + (a != null && p == a.player ? a.messages() : b != null ? b.messages() : null)); return s; }
    static int runWord(Player p) { return Native950BossState.getInt(p, KEY, 0, 0); }
    static boolean hardUnlocked(Player p) throws Exception { return (Boolean) callStatic("Native950BKezalamSanctum", "hardModeUnlocked", p); }
    /** Crosses Nakatra's gap and defeats her straight away (her own mechanics are the nakatra acceptance's). */
    static Native950BNakatraFight killNakatra(Native950BossSeamAcceptance.Client c) {
        Native950BossInstances.Session s = nakatraSession(c.player);
        Native950BNakatraFight f = Native950BNakatra.self().fights.get(s.battle());
        c.move(s.instance().tileOf(new WorldTile(5663, 1350, 1))); tick(1);
        c.object(object(130678, s.instance().tileOf(Native950BNakatra.GAP_TILE)), 1, 130678); tick(3);
        check(f.phase == 1, "crossing the gap starts Nakatra's attempt " + f);
        f.phase = 4; f.nextAction = Long.MAX_VALUE; f.waiting = true;
        c.npc(f.boss, 2); tick(2); full(c.player);
        f.boss.setHitpoints(1); hitNpc(c.player, f.boss, 100000); tick(6); full(c.player);
        check(f.complete, "Nakatra defeated " + f);
        return f;
    }
    static NPC npc(Native950BossBattle battle, int id) { for (NPC n : battle.npcs()) if (n.getId() == id && !n.hasFinished() && !n.isDead()) return n; return null; }
    static List<NPC> npcs(Native950BossBattle battle, int lo, int hi) { List<NPC> out = new ArrayList<NPC>(); for (NPC n : battle.npcs()) if (n.getId() >= lo && n.getId() <= hi && !n.hasFinished() && !n.isDead()) out.add(n); return out; }
    static Object encounter(Player p) { Native950BossInstances.Session s = session(p); NPC k = npc(s.battle(), 31100); check(k != null, "Kezalam alive in the instance"); return s.battle().fight(k).encounter(); }
    static Native950BossFight fight(Player p) { Native950BossInstances.Session s = session(p); return s.battle().fight(npc(s.battle(), 31100)); }
    static WorldTile tile(Player p, WorldTile source) { return session(p).instance().tileOf(source); }
    static void place(Native950BossSeamAcceptance.Client c, WorldTile source) { c.move(tile(c.player, source)); }
    static void full(Player p) { p.setHitpoints(p.getMaxHitpoints()); }
    /** Freezes Kezalam's own rotation so a mechanic can be driven alone, and drops pending blasts and bombs. */
    static void freeze(Object e) throws Exception { put(e, "next", Long.MAX_VALUE); }
    static void settle(Object e) throws Exception { freeze(e); ((List<?>) get(e, "blasts")).clear(); ((List<?>) get(e, "bombs")).clear(); put(e, "generation", integer(e, "generation") + 1); full(a.player); }
    static int hp(Player p) { return p.getHitpoints(); }
    static String st(Object e) {
        try {
            StringBuilder b = new StringBuilder(" [now=" + Native950BossClock.now() + " started=" + get(e, "started") + " special=" + get(e, "lastSpecial") + " yell=" + get(e, "lastYell")
                    + " next=" + get(e, "next") + " autos=" + get(e, "autos") + " phase=" + get(e, "phase") + " siph=" + get(e, "siphoning") + " sweep=" + get(e, "sweeping") + " blasts=");
            for (Object bl : (List<?>) get(e, "blasts")) b.append(get(bl, "telegraph")).append("/").append(get(bl, "land")).append(",");
            b.append(" bombs=").append(((List<?>) get(e, "bombs")).size());
            Player p = a.player; b.append(" p=").append(p.getX()).append(",").append(p.getY()).append(" hp=").append(p.getHitpoints()).append("/").append(p.getMaxHitpoints()).append(" dead=").append(p.isDead());
            Native950BossInstances.Session s = Native950BossInstances.of(p); if (s != null) b.append(" src=").append(Native950BossAreas.sourceOf(s.instance(), p));
            b.append(" msgs=").append(a.messages());
            return b.append("]").toString();
        } catch (Exception x) { return " [state " + x + "]"; }
    }
    static void hitNpc(Player p, NPC n, int engineDamage) { world.nativeCombat().abilityHit(p, n, engineDamage, false, Hit.HitLook.MAGIC_DAMAGE, 2); }
    static WorldObject object(int id, WorldTile world) { WorldObject o = Native950BossSeamAcceptance.objectAt(id, world); check(o != null, "object " + id + " placed at " + world); return o; }
    static void prepare(Player p) {
        for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(p, skill, 99);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(4151));   // abyssal whip
        p.getAppearence().generateAppearenceData(); p.getCombatDefinitions().setAutoRetaliate(false); full(p);
    }
    static void enterNormal(Native950BossSeamAcceptance.Client c, int row) {
        c.move(EXIT); c.clearSaid();
        tick(3);   // a click in the tick right after arriving from the instance is dropped by the approach logic
        c.object(object(130744, ENTRANCE), 1, 130744); tick(4);
        reply(c, row); tick(4);
    }

    // ------------------------------------------------------------------ the scenarios
    static void run(Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0)); world.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(world, "kezalama", 1, new int[]{11, 23, 29, 31}, EXIT, content, store, bank);
        try {
            prepare(a.player);
            scenario("identity, data and cache pins", () -> {
                Native950BossModule m = module();
                m.verifyCacheBindings();
                Native950BossKey k = Native950BossKey.of(KEY);
                check(k != null && k.killIds.length == 1 && k.killIds[0] == 31100 && k.beastsStruct == 50089 && k.log == 13651, "identity 31100 / Beasts 50089 / log 13651");
                check(Native950BossProfiles.profile(KEY, 31100).hp == 60000, "Kezalam 600,000 LP (engine 60,000)");
                check(Native950BossProfiles.profile(KEY, 31102).hp == 6000 && Native950BossProfiles.profile(KEY, 31097).hp == 200 && Native950BossProfiles.profile(KEY, 31090).hp == 700, "obelisk 60,000 / scarab 2,000 / shard 7,000 LP");
                Native950BossAttacks at = Native950BossAttacks.load(KEY);
                check(at.attack("Melee auto").maxLifePoints() == 2500 && at.attack("Magic auto").maxLifePoints() == 3000 && at.attack("Sanctum Blast (scattered)").maxLifePoints() == 9079
                        && at.attack("Soul Bomb").maxLifePoints() == 8000 && at.attack("Scarab explosion").maxLifePoints() == 6300, "wiki maxima 2500/3000/9079/8000/6300");
                check(at.constant("autoTicks") == 5 && at.constant("autoTicksHard") == 4 && at.constant("obeliskTimerTicks") == 40 && at.constant("scarabChargeTicks") == 50, "wiki timings");
            });
            scenario("Um gondola and sanctum pier gondola", () -> {
                module();
                a.move(new WorldTile(1011, 9605, 0));
                a.object(object(130747, PIER_GONDOLA), 1, 130747); tick(8);
                check(a.player.matches(UM_DOCK), "Board at the sanctum pier -> City of Um docks " + a.player);
                check(Native950BossLairState.value(a.player, 55818) >= 45, "the Um gondola multiloc shows Gondola 130746 for this player");
                WorldObject um = object(130745, UM_GONDOLA);
                a.object(um, 1, 130746); tick(8);
                check(a.player.matches(PIER), "Board at Um -> sanctum pier " + a.player);
            });
            scenario("entrance dialogue starts a normal run on the platform", () -> {
                module();
                enterNormal(a, 0);
                Native950BossInstances.Session s = session(a.player);
                check(!s.settings().hardMode, "normal mode run");
                check(a.player.matches(s.instance().tileOf(ARRIVAL)), "arrival on the platform above Kezalam's arena " + a.player);
                NPC k = npc(s.battle(), 31100);
                check(k != null && k.matches(s.instance().tileOf(HOME)) && s.battle().fight(k).lifePoints() == 600000, "Kezalam 600,000 LP at the arena centre");
                NPC on = npc(s.battle(), 31101), os = npc(s.battle(), 31102);
                check(on != null && os != null && on.matches(tile(a.player, OBELISK_N)) && os.matches(tile(a.player, OBELISK_S)), "north and south Moonstone Obelisks");
                check(s.battle().fight(on).lifePoints() == 60000 && s.battle().fight(on).invulnerable(), "obelisk 60,000 LP, immune outside the siphon");
                check(Native950BossState.getInt(a.player, KEY, 0, 0) == 0x11, "saved run word: normal mode, Kezalam next");
            });
            scenario("obelisk immune before the fight (Invoke Death pre-stacking)", () -> {
                Native950BossInstances.Session s = session(a.player);
                NPC on = npc(s.battle(), 31101); int before = on.getHitpoints();
                hitNpc(a.player, on, 500); tick(1);
                check(on.getHitpoints() == before, "obelisk takes no damage outside the mechanic");
            });
            scenario("ledge jump grants three Divine Protection stacks", () -> {
                WorldObject ledge = object(130673, tile(a.player, LEDGE));
                a.object(ledge, 1, 130673);
                for (int i = 0; i < 8 && !a.player.matches(tile(a.player, LANDING)); i++) tick(1);
                check(a.player.matches(tile(a.player, LANDING)), "Jump down lands in the arena " + a.player);
                tick(2);
                check(((Number) callStatic("Native950BKezalamSanctum", "stacks", a.player)).intValue() == 3, "3 Divine Protection stacks");
            });
            scenario("fight opens with the scattered Sanctum Blast; the gap tile is safe", () -> {
                Object e = encounter(a.player);
                NPC k = npc(session(a.player).battle(), 31100);
                a.clearSaid(); full(a.player);
                a.npc(k, 2);
                for (int i = 0; i < 20 && !"Dhaaarken".equals(get(e, "lastYell")); i++) tick(1);
                check((Boolean) get(e, "started") && "SCATTERED".equals(get(e, "lastSpecial")) && "Dhaaarken".equals(get(e, "lastYell")), "first action is Sanctum Blast (scattered) 'Dhaaarken'" + st(e));
                check(a.said("<col=458391>Kezalam, the Wanderer</col><col=99FF99>: Dhaaarken</col>"), "chatbox row as the transcript gives it (name #458391, line #99FF99)");
                world.nativeCombat().stop(a.player); freeze(e);
                place(a, LANDING); full(a.player);
                int hpBefore = hp(a.player);
                tick(6);
                check(hp(a.player) == hpBefore, "the landing tile x=5459 lies in the scattered gap and takes nothing");
            });
            scenario("scattered blast: 2 ticks to telegraph, 4 ticks to 9,079 damage", () -> {
                Object e = encounter(a.player); settle(e);
                place(a, new WorldTile(5463, 1504, 1)); full(a.player);
                call(e, "scattered");
                tick(5);
                check(hp(a.player) == a.player.getMaxHitpoints(), "no damage 5 ticks after the message");
                tick(1);
                int lost = a.player.getMaxHitpoints() - hp(a.player);
                check(lost >= 907 && lost <= 908, "9,079 soft typeless 6 ticks after the message (lost " + lost + ")");
            });
            scenario("targeted blasts pick Graaah / Kyaaa / Hrrrr by distance", () -> {
                Object e = encounter(a.player); settle(e);
                place(a, new WorldTile(5467, 1504, 1)); full(a.player);
                call(e, "targeted");
                check("Graaah".equals(get(e, "lastYell")), "within 2 tiles -> Graaah");
                tick(3); check(hp(a.player) == a.player.getMaxHitpoints(), "Graaah: no damage at +3");
                tick(1); check(hp(a.player) < a.player.getMaxHitpoints(), "Graaah: 10x10 on the boss lands at +4 (no message delay)");
                place(a, new WorldTile(5464, 1504, 1)); full(a.player);
                call(e, "targeted");
                check("Kyaaa".equals(get(e, "lastYell")), "3-6 tiles -> Kyaaa");
                tick(5); check(hp(a.player) == a.player.getMaxHitpoints(), "Kyaaa: no damage at +5");
                tick(1); check(hp(a.player) < a.player.getMaxHitpoints(), "Kyaaa lands at +6" + st(e));
                place(a, LANDING); full(a.player);
                call(e, "targeted");
                check("Hrrrr".equals(get(e, "lastYell")), "more than 6 tiles -> Hrrrr");
                tick(6); check(hp(a.player) < a.player.getMaxHitpoints(), "Hrrrr 5x5 on the player lands at +6");
            });
            scenario("two targeted blasts 6 ticks apart; rotation carries the special index", () -> {
                Object e = encounter(a.player); settle(e);
                place(a, LANDING); full(a.player);
                put(e, "specialIndex", 2); put(e, "autos", 4); put(e, "next", 0L);
                tick(1);
                check("TARGETED".equals(get(e, "lastSpecial")) && integer(e, "specialIndex") == 3 && integer(e, "autos") == 0, "phase 1 column 3 = 2x targeted");
                freeze(e); a.clearSaid();
                tick(6);
                check(a.count("<col=458391>Kezalam, the Wanderer</col><col=99FF99>: Hrrrr</col>") == 1, "second targeted blast triggers 6 ticks after the first");
                tick(8);
            });
            scenario("line blast: pairs from the edges, 2 ticks to damage, 1 tick per step", () -> {
                Object e = encounter(a.player); settle(e);
                place(a, new WorldTile(5463, 1510, 1)); full(a.player);
                call(e, "line", a.player);
                check("Paiiin".equals(get(e, "lastYell")), "Paiiin");
                // The axis follows the pinned random (column at .9: square index 7 -> step 3; row at .1: index 1 -> step 1).
                long now = fight(a.player).now(), land = -1; int steps = ((List<?>) get(e, "blasts")).size();
                for (Object bl : (List<?>) get(e, "blasts")) if ((Boolean) call(bl, "covers", 5463, 1510)) land = (Long) get(bl, "land");
                check(steps == 6 || steps == 5, "column (6 steps) or row (5 steps): " + steps);
                long expected = now + (steps == 6 ? 3 : 1) + 2;
                check(land == expected, "the player's square lands after its step count plus 2 telegraph ticks (" + (land - now) + ")");
                tick((int) (land - now) - 1); check(hp(a.player) == a.player.getMaxHitpoints(), "not yet hit one tick before");
                tick(1); check(hp(a.player) < a.player.getMaxHitpoints(), "hit exactly at the landing tick");
                tick(8);
            });
            scenario("auto attacks: 5-tick cadence, melee up close and magic at range", () -> {
                Object e = encounter(a.player);
                place(a, new WorldTile(5466, 1504, 1)); full(a.player);
                put(e, "autos", 0); put(e, "next", 0L);
                tick(1);
                Native950BossFight f = fight(a.player);
                check(integer(e, "autos") == 1 && (Long) get(e, "next") - f.now() == 5, "one auto, next action 5 ticks after it" + st(e));
                freeze(e);
            });
            scenario("Moonstone Prison + Soul Bomb: bound and stunned 6 ticks, 8 shards, 8,000 after 11 ticks", () -> {
                Object e = encounter(a.player); settle(e);
                Native950BossBattle battle = session(a.player).battle();
                place(a, new WorldTile(5463, 1510, 1)); full(a.player);
                call(e, "prison");
                tick(3);
                check(npcs(battle, 31090, 31095).size() == 8, "eight moonstone shards surround the player");
                check(Native950BossStatus.walkRefusal(a.player) != null, "bound and stunned");
                NPC shard = npcs(battle, 31090, 31095).get(0);
                check(battle.fight(shard).maxLifePoints() == 7000, "shard 7,000 LP");
                int before = hp(a.player);
                tick(10); check(hp(a.player) == before, "no bomb 10 ticks after the shards");
                tick(1);
                int lost = before - hp(a.player);
                check(lost == 800, "Soul Bomb 8,000 soft typeless 11 ticks after the shards (lost " + lost + ")" + st(e));
                tick(1);
                check(npcs(battle, 31090, 31095).isEmpty(), "normal mode: the bomb destroys the shards");
            });
            scenario("breaking a side shard and stepping out dodges the Soul Bomb", () -> {
                Object e = encounter(a.player); settle(e);
                Native950BossBattle battle = session(a.player).battle();
                place(a, new WorldTile(5463, 1510, 1)); full(a.player);
                call(e, "prison"); tick(3);
                tick(6);
                NPC east = null; for (NPC n : npcs(battle, 31090, 31095)) if (n.matches(tile(a.player, new WorldTile(5464, 1510, 1)))) east = n;
                check(east != null, "east shard present");
                east.setHitpoints(1); hitNpc(a.player, east, 1000); tick(1);
                check(east.isDead() || east.hasFinished(), "the east shard breaks");
                WorldTile out = tile(a.player, new WorldTile(5466, 1510, 1));
                a.walk(out.getX(), out.getY()); tick(3);
                int before = hp(a.player); full(a.player);
                tick(3);
                check(hp(a.player) == a.player.getMaxHitpoints(), "outside the blast radius the bomb misses");
            });
            scenario("prison knocks a player in melee range back one tile", () -> {
                Object e = encounter(a.player); settle(e);
                Native950BossBattle battle = session(a.player).battle();
                place(a, new WorldTile(5468, 1504, 1)); full(a.player);
                call(e, "prison"); tick(5);
                check(a.player.matches(tile(a.player, new WorldTile(5467, 1504, 1))), "knocked back one tile west " + a.player + st(e));
                boolean around = false; for (NPC n : npcs(battle, 31090, 31095)) if (n.matches(tile(a.player, new WorldTile(5466, 1504, 1)))) around = true;
                check(around, "the prison forms around the knocked-back tile");
                tick(12); for (NPC n : npcs(battle, 31090, 31095)) battle.remove(n); tick(1);
            });
            scenario("a stun delays Kezalam's next action", () -> {
                Object e = encounter(a.player); settle(e);
                NPC k = npc(session(a.player).battle(), 31100);
                place(a, LANDING); full(a.player);
                long now = fight(a.player).now();
                put(e, "next", now + 1);
                check(Native950BossCombat.applyStatus(a.player, k, Native950BossFight.StatusKind.STUN, 5), "Kezalam can be stunned (immune_to_stun = No)");
                check((Long) get(e, "next") >= now + 5, "next action waits for the stun" + st(e));
                k.setStunDelay(0); settle(e);
            });
            scenario("Unstable Scarabs: two per player, stun makes them susceptible, unstunned one explodes for 6,300", () -> {
                Object e = encounter(a.player); settle(e);
                Native950BossBattle battle = session(a.player).battle();
                place(a, LANDING); full(a.player); a.clearSaid();
                call(e, "scarabs"); tick(1);
                List<NPC> scarabs = npcs(battle, 31097, 31097);
                check(scarabs.size() == 2, "two volatile scarab akhs for one player");
                NPC s0 = scarabs.get(0);
                check(battle.fight(s0).maxLifePoints() == 2000, "2,000 LP");
                hitNpc(a.player, s0, 100); tick(1);
                check(s0.getHitpoints() == 200, "immune before a stun");
                check(Native950BossCombat.applyStatus(a.player, s0, Native950BossFight.StatusKind.STUN, 3), "native player stun applies");
                tick(1);
                check(a.said("Stunning the Volatile scarab akh has made it susceptible to damage."), "wiki message" + st(e));
                hitNpc(a.player, s0, 200); tick(1);
                check(s0.isDead() || s0.hasFinished(), "stunned scarab can be killed");
                full(a.player);
                tick(46);
                int before = hp(a.player);
                tick(3);
                int lost = before - hp(a.player);
                check(lost == 630, "the unstunned scarab explodes 52 ticks after spawning for 6,300 (lost " + lost + ")");
                check(npcs(battle, 31097, 31097).isEmpty(), "exploded scarab gone");
            });
            scenario("obelisk siphon at 400,000: immune, heals 6,000 per 5 ticks, destroying an obelisk begins phase 2", () -> {
                Object e = encounter(a.player); settle(e);
                Native950BossBattle battle = session(a.player).battle();
                NPC k = npc(battle, 31100); Native950BossFight f = battle.fight(k);
                place(a, LANDING); full(a.player); a.clearSaid();
                k.setHitpoints(40010);
                hitNpc(a.player, k, 500); tick(1);
                check(f.lifePoints() == 400000, "damage past the threshold is clamped at exactly 400,000 (" + f.lifePoints() + ")");
                check((Boolean) get(e, "siphoning"), "siphon started");
                check(a.said("Kezalam is pulling power from the obelisks. Destroy them!"), "wiki siphon message");
                hitNpc(a.player, k, 500); tick(1);
                check(f.lifePoints() == 400000, "Kezalam immune while siphoning");
                tick(4);
                check(f.lifePoints() == 406000, "healed 6,000 after 5 ticks (" + f.lifePoints() + ")");
                NPC on = npc(battle, 31101);
                check(!battle.fight(on).invulnerable(), "obelisks damageable during the siphon");
                on.setHitpoints(1); hitNpc(a.player, on, 1000); tick(2);
                check(integer(e, "phase") == 2 && !(Boolean) get(e, "siphoning"), "destroying the north obelisk begins phase 2");
                NPC os = npc(battle, 31102);
                check(os != null && battle.fight(os).invulnerable(), "the other obelisk is immune again");
            });
            scenario("phase 2 rotation continues from the next column", () -> {
                Object e = encounter(a.player);
                check(integer(e, "specialIndex") == 3, "special index carried over");
                put(e, "autos", 4); put(e, "next", 0L); place(a, LANDING); full(a.player);
                tick(1);
                check("TARGETED".equals(get(e, "lastSpecial")), "phase 2 column 4 = 2x targeted");
                freeze(e); tick(12);
            });
            scenario("siphon timeout at 200,000: two untelegraphed sweeps, safe behind the obelisk", () -> {
                Object e = encounter(a.player); settle(e);
                Native950BossBattle battle = session(a.player).battle();
                NPC k = npc(battle, 31100); Native950BossFight f = battle.fight(k);
                place(a, new WorldTile(5471, 1488, 1)); full(a.player);
                k.setHitpoints(20005); hitNpc(a.player, k, 500); tick(1);
                check(f.lifePoints() == 200000 && (Boolean) get(e, "siphoning"), "phase 3 threshold 200,000 starts the siphon");
                tick(39);
                check((Boolean) get(e, "siphoning"), "still siphoning 39 ticks after it began" + st(e));
                tick(1);
                check(!(Boolean) get(e, "siphoning") && (Boolean) get(e, "sweeping"), "no obelisk destroyed in 40 ticks -> sweep" + st(e));
                check(battle.fight(npc(battle, 31102)).invulnerable(), "obelisk invulnerable after the timeout");
                full(a.player); tick(3);
                check(hp(a.player) == a.player.getMaxHitpoints() && integer(e, "sweepsLeft") == 1, "first sweep: south of the south obelisk is safe" + st(e));
                a.player.setNextWorldTile(tile(a.player, LANDING)); tick(1); full(a.player);
                for (int i = 0; i < 4 && (Boolean) get(e, "sweeping"); i++) tick(1);
                int lost = a.player.getMaxHitpoints() - hp(a.player);
                check(lost >= 907 && lost <= 908, "second sweep hits the open arena (lost " + lost + ")");
                check(!(Boolean) get(e, "sweeping") && f.lifePoints() > 200000, "sweeps over; Kezalam healed above the threshold");
                freeze(e);
            });
            scenario("Divine Protection: revive on the spot, 5-tick immunity, sickness, fourth death -> Icthlarin", () -> {
                Object e = encounter(a.player); settle(e);
                Native950BossFight f = fight(a.player);
                place(a, LANDING); a.clearSaid();
                callStatic("Native950BKezalamSanctum", "grant", a.player, 3);   // a fresh attempt's three stacks
                a.player.setHitpoints(100); call(e, "hit", f, a.player, "Soul Bomb"); tick(1);
                check(!a.player.isDead() && hp(a.player) == a.player.getMaxHitpoints(), "revived on the spot at full health");
                check(((Number) callStatic("Native950BKezalamSanctum", "stacks", a.player)).intValue() == 2, "one stack consumed: " + callStatic("Native950BKezalamSanctum", "stacks", a.player) + st(e));
                call(e, "hit", f, a.player, "Soul Bomb"); tick(1);
                check(hp(a.player) == a.player.getMaxHitpoints(), "Recently Resurrected: immune to damage");
                Native950BossFight.Incoming in = new Native950BossFight.Incoming(a.player, null, 1000, Hit.HitLook.MAGIC_DAMAGE, 2, Native950BossFight.Kind.ABILITY, "test", false, -1);
                put(e, "siphonClamp", false); ((Native950BossEncounter) e).incoming(f, in);
                check(Math.abs(in.lifePoints() - 250) < 0.001, "Resurrection Sickness: 75 % less damage (" + in.lifePoints() + ")");
                tick(20);
                for (int death = 0; death < 2; death++) { a.player.setHitpoints(100); call(e, "hit", f, a.player, "Soul Bomb"); tick(6); }
                check(((Number) callStatic("Native950BKezalamSanctum", "stacks", a.player)).intValue() == 0, "three revives used");
                a.player.setHitpoints(100); call(e, "hit", f, a.player, "Soul Bomb"); tick(3);
                check(a.said("Icthlarin brings you to safety."), "wiki rescue message");
                check(a.player.matches(EXIT) && !a.player.isDead() && hp(a.player) == a.player.getMaxHitpoints(), "outside the dungeon at full health " + a.player);
            });
            scenario("rejoin the run from the entrance; jumping down restores three stacks", () -> {
                enterNormal(a, 0);   // "Rejoin your current run." is the first row when a run is live
                Native950BossInstances.Session s = session(a.player);
                a.object(object(130673, s.instance().tileOf(LEDGE)), 1, 130673); tick(5);
                check(((Number) callStatic("Native950BKezalamSanctum", "stacks", a.player)).intValue() == 3, "3 stacks for the new attempt");
            });
            scenario("kill: KC, chest where Kezalam stood, loot in the treasure, run advances to Nakatra, no hard-mode unlock yet", () -> {
                Object e = encounter(a.player); settle(e);
                Native950BossBattle battle = session(a.player).battle();
                NPC k = npc(battle, 31100);
                place(a, LANDING); full(a.player); a.clearSaid();
                put(e, "phase", 3); put(e, "siphoning", false); put(e, "sweeping", false);
                int kc = Native950BossKillCount.kills(a.player, KEY);
                k.setHitpoints(1); hitNpc(a.player, k, 100000); tick(12);
                check(k.isDead() || k.hasFinished(), "Kezalam defeated");
                check(Native950BossKillCount.kills(a.player, KEY) == kc + 1, "one kill count");
                check(a.said("Your Kezalam, the Wanderer kill count is: " + (kc + 1) + "."), "KC message");
                check(Native950BossSeamAcceptance.objectAt(130664, tile(a.player, CENTRE)) != null, "Sanctum of Rebirth Treasure where Kezalam stood");
                List<Item> loot = Native950BossRewardContainers.contents(a.player, KEY);
                boolean relic = false; for (Item i : loot) if (i.getId() == 57113 || i.getId() == 57115 || i.getId() == 57117) relic = true;
                check(relic, "guaranteed relic roll in the treasure " + loot);
                check(Native950BossState.getInt(a.player, KEY, 0, 0) == 0x21, "saved run: Nakatra next");
                check(!a.said("You have unlocked access to the hard mode encounter.") && !hardUnlocked(a.player), "a Kezalam kill is not a clear of the dungeon: hard mode stays locked");
                place(a, new WorldTile(5468, 1504, 1));
                a.object(object(130664, tile(a.player, CENTRE)), 1, 130664); tick(4);
                reply(a, 1); tick(3);
                check(Native950BossRewardContainers.contents(a.player, KEY).isEmpty(), "Bank the loot empties the treasure" + st(e) + Native950BossRewardContainers.contents(a.player, KEY));
            });
            scenario("Escape archway leaves the Sanctum", () -> {
                Native950BossInstances.Session s = session(a.player);
                a.move(s.instance().tileOf(ARRIVAL));
                a.object(object(130670, s.instance().tileOf(ARCHWAY)), 2, 130670); tick(4);
                check(a.player.matches(EXIT) && Native950BossInstances.of(a.player) == null, "outside the entrance");
            });
            scenario("hard mode is refused until the dungeon has been cleared in normal mode", () -> {
                enterNormal(a, 2);   // rows: Continue to Nakatra's arena (saved), Start normal, Start hard, ...
                check(Native950BossInstances.of(a.player) == null, "no instance for a locked hard-mode run");
                check(a.said("You must complete the Sanctum of Rebirth in normal mode before you can enter hard mode."), "hard-mode refusal message");
                check(runWord(a.player) == 0x21, "the saved run is untouched");
            });
            scenario("saved progress: the entrance continues from the platform before Nakatra's arena", () -> {
                enterNormal(a, 0);   // "Continue to Nakatra's arena." is the first row while the saved stage is Nakatra
                Native950BossInstances.Session s = nakatraSession(a.player);
                check(!s.settings().hardMode, "the run's normal mode carries over");
                check(a.player.matches(s.instance().tileOf(Native950BNakatra.ARRIVAL)), "arrival on the platform before Nakatra's arena " + a.player);
            });
            scenario("Nakatra's kill completes the run: progress resets, hard mode unlocks, her loot waits in the outside treasure", () -> {
                a.clearSaid();
                killNakatra(a);
                check(a.said("You have unlocked access to the hard mode encounter."), "first dungeon clear unlocks hard mode (transcript)");
                check(a.said("Congratulations. You have completed the Boss Dungeon: The Sanctum of Rebirth."), "dungeon completion message");
                check(hardUnlocked(a.player), "hard mode unlocked for the Sanctum hub");
                check(runWord(a.player) == 0, "\"Once Nakatra has been defeated, the progress resets\": run word " + runWord(a.player));
                check(!Native950BossRewardContainers.contents(a.player, "nakatra").isEmpty(), "Nakatra's loot in the treasure");
                Native950BossInstances.leave(a.player); tick(3);   // leaves without inspecting the chest by the gate
                a.clearSaid(); a.move(EXIT); tick(3);
                a.object(object(130744, ENTRANCE), 1, 130744); tick(4);
                check(a.said("You must search the Sanctum of Rebirth Treasure before entering the Sanctum again.") && Native950BossInstances.of(a.player) == null, "uninspected Nakatra loot: the outside chest first");
                a.move(new WorldTile(1009, 9636, 0)); tick(3); a.clearSaid();
                a.object(object(130663, CHEST_OUT), 1, 130663); tick(4);
                boolean listed = false; for (String m : a.messages()) if (m.startsWith("Sanctum of Rebirth Treasure: ")) listed = true;
                check(listed, "the outside chest lists Nakatra's loot " + a.messages());
                reply(a, 1); tick(3);
                check(Native950BossRewardContainers.contents(a.player, "nakatra").isEmpty(), "the outside chest banks Nakatra's loot too");
            });
            scenario("hard mode: 900,000 LP, 90,000 obelisks, 4-tick autos, no Divine Protection", () -> {
                enterNormal(a, 1);   // rows: Start normal, Start hard, ... (the run was reset by Nakatra's kill: no Rejoin/Continue)
                Native950BossInstances.Session s = session(a.player);
                check(s.settings().hardMode, "hard mode run");
                NPC k = npc(s.battle(), 31100);
                check(s.battle().fight(k).lifePoints() == 900000, "900,000 LP");
                check(s.battle().fight(npc(s.battle(), 31101)).lifePoints() == 90000, "90,000 LP obelisks");
                a.object(object(130673, s.instance().tileOf(LEDGE)), 1, 130673); tick(5);
                check(!(Boolean) callStatic("Native950BKezalamSanctum", "active", a.player), "no Divine Protection in hard mode");
                Object e = encounter(a.player);
                place(a, new WorldTile(5466, 1504, 1)); full(a.player);
                put(e, "started", true); put(e, "autos", 0); put(e, "next", 0L); tick(1);
                check((Long) get(e, "next") - fight(a.player).now() == 4, "4-tick auto cadence" + st(e));
                settle(e);
                place(a, new WorldTile(5463, 1510, 1)); full(a.player);
                call(e, "prison"); tick(15);
                List<NPC> hs = npcs(s.battle(), 31090, 31095);
                check(hs.size() == 8 && s.battle().fight(hs.get(0)).maxLifePoints() == 10500, "hard mode shards (10,500 LP) remain after the bomb: " + hs.size() + " " + (hs.isEmpty() ? "" : String.valueOf(s.battle().fight(hs.get(0)).maxLifePoints())) + st(e));
                place(a, LANDING); full(a.player);
                call(e, "targeted"); tick(3);
                check(hp(a.player) == a.player.getMaxHitpoints(), "hard mode Hrrrr: nothing at +3 (2 + 3)"); tick(2);
                check(hp(a.player) < a.player.getMaxHitpoints(), "hard mode telegraph 3 ticks");
            });
            scenario("outside treasure must be searched before re-entering", () -> {
                Object e = encounter(a.player); settle(e);
                Native950BossBattle battle = session(a.player).battle();
                NPC k = npc(battle, 31100); place(a, LANDING); full(a.player);
                put(e, "phase", 3); k.setHitpoints(1); hitNpc(a.player, k, 100000); tick(12);
                check(Native950BossKillCount.hardModeKills(a.player, KEY) == 1, "hard mode kill counted separately");
                check(!Native950BossRewardContainers.contents(a.player, KEY).isEmpty(), "unclaimed loot");
                Native950BossInstances.leave(a.player); tick(3);
                a.clearSaid(); a.move(EXIT); tick(3);
                a.object(object(130744, ENTRANCE), 1, 130744); tick(4);
                check(a.said("You must search the Sanctum of Rebirth Treasure before entering the Sanctum again."), "entry refused until the outside chest is searched");
                a.move(new WorldTile(1009, 9636, 0)); tick(3);
                a.object(object(130663, CHEST_OUT), 1, 130663); tick(4);
                reply(a, 1); tick(3);
                check(Native950BossRewardContainers.contents(a.player, KEY).isEmpty(), "outside chest banks the loot");
            });
            scenario("group of two: shared-health scaling and kill count for both damagers", () -> {
                enterNormal(a, 1);   // rows: Continue to Nakatra's arena (the hard run is saved), Start normal, ...
                Native950BossInstances.Session s = session(a.player);
                b = new Native950BossSeamAcceptance.Client(world, "kezalamb", 2, new int[]{7, 13, 17, 19}, EXIT, content, store, bank);
                prepare(b.player);
                b.object(object(130744, ENTRANCE), 1, 130744); tick(4);
                reply(b, 2); tick(3);   // Start normal, Start hard, Join another player's run, Stay outside -> row 2 = join
                b.text(a.player.getUsername()); tick(5);
                check(Native950BossInstances.of(b.player) == s, "second player joined the run by name");
                for (Native950BossSeamAcceptance.Client c : new Native950BossSeamAcceptance.Client[]{a, b}) { c.object(object(130673, s.instance().tileOf(LEDGE)), 1, 130673); tick(5); }
                Object e = encounter(a.player);
                NPC k = npc(s.battle(), 31100); place(a, LANDING); place(b, new WorldTile(5459, 1506, 1)); tick(2);
                a.npc(k, 2);
                for (int i = 0; i < 10 && !(Boolean) get(e, "started"); i++) tick(1);
                check((Boolean) get(e, "started") && s.battle().fight(k).maxLifePoints() == 1200000, "two players -> 1,200,000 LP: " + s.battle().fight(k).maxLifePoints() + " team=" + get(e, "teamSize") + " roster=" + s.battle().roster().members() + st(e));
                freeze(e); world.nativeCombat().stop(a.player);
                hitNpc(b.player, k, 100); put(e, "phase", 3); k.setHitpoints(1); hitNpc(a.player, k, 100000); tick(12);
                check(Native950BossKillCount.kills(b.player, KEY) == 1, "the second damager also gets kill count");
                check(!Native950BossRewardContainers.contents(b.player, KEY).isEmpty(), "personal loot for the second damager");
                check(runWord(a.player) == 0x21 && runWord(b.player) == 0x21, "both players' runs advance to Nakatra (normal)");
            });
            scenario("the group continues together: both choose Continue at the treasure and share one Nakatra instance", () -> {
                for (Native950BossSeamAcceptance.Client c : new Native950BossSeamAcceptance.Client[]{a, b}) {
                    place(c, new WorldTile(5468, 1504 + (c == a ? 0 : 1), 1)); tick(2);
                    c.object(object(130664, tile(c.player, CENTRE)), 1, 130664); tick(4);
                    reply(c, 2); tick(4);   // Take, Bank, Continue to Nakatra's arena, Leave, Close
                }
                Native950BossInstances.Session sa = nakatraSession(a.player), sb = nakatraSession(b.player);
                check(sa == sb && sa.members().size() == 2 && !sa.settings().hardMode, "one normal-mode Nakatra instance for the group: " + (sa == sb) + " members=" + sa.members() + " owners=" + sa.owner() + "/" + sb.owner() + " b=" + b.messages());
                check(a.player.matches(sa.instance().tileOf(Native950BNakatra.ARRIVAL)) && b.player.matches(sa.instance().tileOf(Native950BNakatra.ARRIVAL)), "both on the platform before Nakatra's arena");
                check(!Native950BossRewardContainers.contents(a.player, KEY).isEmpty(), "Kezalam's loot stays in the treasure (not inspected with a choice)");
                Native950BossInstances.leave(a.player); Native950BossInstances.leave(b.player); tick(3);
            });
            scenario("hygiene", () -> {
                check(Native950BossHooks.failures().isEmpty(), "no hook failures " + Native950BossHooks.failures());
                a.healthy("Kezalam");
                if (b != null) b.healthy("Kezalam group");
            });
        } finally {
            world.releaseForTest(a.session); a.released = true;
            if (b != null) { world.releaseForTest(b.session); b.released = true; }
        }
    }
}
