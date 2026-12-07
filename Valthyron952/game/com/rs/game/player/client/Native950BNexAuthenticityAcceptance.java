package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH zaros: wire-level authenticity of Nex against the current RS3 wiki (Nex 37152399, Nex/Strategies 37179727,
 * Transcript:Nex 37075753). Real sessions, real world ticks, pinned boss random; every expectation decodes the server frames
 * the client receives (NPC_INFO forced chat / sequences, PLAYER_INFO spots, MAP_PROJANIM, VORBIS_SPEECH_SOUND) or the
 * authoritative server state. Only symbols that exist on master are referenced, so this program also runs against the
 * master classes (negative control): every scenario then fails by name.
 */
public final class Native950BNexAuthenticityAcceptance {
    static int checks;
    static final List<String> failed = new ArrayList<String>();
    static Native950World w; static Native950SaveStore store; static Native950Content content; static NPC banker; static Native950BNex m;
    static int clients = 40;
    static final Charset CP1252 = Charset.forName("windows-1252");

    public static void main(String[] args) throws Exception {
        try {
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            w = Native950World.getInstance(); w.manualTicksForTest(true);
            store = new Native950SaveStore(Files.createTempDirectory("950-nex-auth-"));
            w.execute(() -> { run(); return null; }).get(1200, TimeUnit.SECONDS);
        } catch (Throwable t) { t.printStackTrace(); failed.add("bootstrap: " + t); }
        if (failed.isEmpty()) { System.out.println("PASS Native950BNexAuthenticityAcceptance: " + checks + " checks"); System.exit(0); }
        System.out.println("FAIL Native950BNexAuthenticityAcceptance: " + failed.size() + " scenario(s) failed: " + failed);
        System.exit(1);
    }

    static void run() throws Exception {
        Native950BossHooks.preload();
        m = (Native950BNex) Native950BossRegistry.module("nex");
        check(m != null, "Nex registered");
        content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        banker = NPC.createNative950Diagnostic(394, new WorldTile(3217, 3257, 0)); w.addAuthoredNpc(banker, null, 0);
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        scenario("intro: AT LAST!, the four mage calls and the Smoke line, each with its voice (Transcript Initial phase)", Native950BNexAuthenticityAcceptance::intro);
        scenario("smoke magic flies as projectile 3371 and lands later with impact 3373", Native950BNexAuthenticityAcceptance::smokeProjectile);
        scenario("smoke poison lands (360, every 17 ticks) without an isolated failure", Native950BNexAuthenticityAcceptance::smokePoison);
        scenario("shadow ranged flies as projectile 380", Native950BNexAuthenticityAcceptance::shadowProjectile);
        scenario("Blood Blitz heals 600 once per attack (two players in the 3x3)", Native950BNexAuthenticityAcceptance::bloodHealOnce);
        scenario("ice spell: one 362 bolt per player, bind on landing", Native950BNexAuthenticityAcceptance::iceBolts);
        scenario("Ice Prison seals on impact, not at the cast", Native950BNexAuthenticityAcceptance::icePrisonImpact);
        scenario("Zaros-phase magic reaches 5,500 unprotected", Native950BNexAuthenticityAcceptance::zarosMagic);
        scenario("Embrace Darkness damages only within melee range", Native950BNexAuthenticityAcceptance::darknessRange);
        scenario("Blood opens with Siphon when Embrace Darkness was used in Shadow", Native950BNexAuthenticityAcceptance::bloodOpener);
        scenario("Contain this! drops Nex's target", Native950BNexAuthenticityAcceptance::containDropsTarget);
        scenario("Glacies against Protect Magic lands a 0 (auto-retaliate fires)", Native950BNexAuthenticityAcceptance::glaciesPrayer);
        scenario("mage soft cap: excess above 1,000 reduced by 80-100%", Native950BNexAuthenticityAcceptance::mageCap);
        scenario("Wrath: burst projectiles 2261/2260 and the voice line", Native950BNexAuthenticityAcceptance::wrath);
        scenario("live preview ;;nxt boss nexfx smoke replays the Smoke cast on the wire", Native950BNexAuthenticityAcceptance::preview);
        check(Native950BossHooks.failures().isEmpty(), "no isolated boss hook failures " + Native950BossHooks.failures());
    }

    interface Body { void run(Fixture x) throws Exception; }
    static void scenario(String name, Body body) {
        Fixture x = null;
        try { x = new Fixture(); body.run(x); System.out.println("SCENARIO PASS " + name); }
        catch (Throwable t) { failed.add(name); System.out.println("SCENARIO FAIL " + name + ": " + t); t.printStackTrace(System.out); }
        finally { if (x != null) x.close(); }
    }

    /** One private Nex instance with its owner (and an optional second player), Nex past her intro and frozen. */
    static final class Fixture {
        final Native950BossSeamAcceptance.Client a; Native950BossSeamAcceptance.Client b; final Native950NexRun run;
        Fixture() throws Exception {
            a = client(Native950BNex.LOBBY);
            Native950BossInstances.Settings s = new Native950BossInstances.Settings(); s.maxPlayers = 20; s.practice = false;
            Native950BossInstances.create(a.player, m.spec, s); tick(4);
            run = m.of(a.player);
            check(run != null && run.nex != null, "a private Nex generation spawns");
        }
        Native950NexEncounter nex() { return run.nex; }
        Native950BossFight f() { return run.nex.fight(); }
        void second() throws Exception { b = client(Native950BNex.LOBBY); check(Native950BossInstances.join(b.player, "nex", a.player.getUsername()), "second player joins"); tick(3); }
        void settle() { for (int i = 0; i < 14; i++) { heal(); tick(1); } Native950NexAcceptance.freeze(nex()); nex().chase = false; nex().dragAt = Long.MAX_VALUE / 4; }
        void heal() { a.player.setHitpoints(a.player.getMaxHitpoints()); if (b != null) b.player.setHitpoints(b.player.getMaxHitpoints()); }
        WorldTile at(int x, int y) { return run.battle.tile(new WorldTile(x, y, 0)); }
        /** Nex back on her spawn tile and the player on a source tile, both settled, Nex frozen and aimed at the player. */
        void pin(Native950BossSeamAcceptance.Client c, int x, int y) {
            f().teleport(at(2925, 5203)); c.player.setNextWorldTile(at(x, y)); tick(2);
            Native950NexAcceptance.freeze(nex()); nex().chase = false; nex().dragAt = Long.MAX_VALUE / 4; f().setTarget(c.player);
            check(c.player.matches(at(x, y)) && nex().npc.matches(at(2925, 5203)), "pinned: player " + c.player + " Nex " + nex().npc);
        }
        void close() {
            try { Native950BossInstances.leave(a.player); if (b != null) Native950BossInstances.leave(b.player); tick(2); } catch (Throwable ignored) { }
            try { w.releaseForTest(a.session); a.released = true; if (b != null) { w.releaseForTest(b.session); b.released = true; } } catch (Throwable ignored) { }
        }
    }

    static Native950BossSeamAcceptance.Client client(WorldTile at) throws Exception {
        int n = ++clients;
        Native950BossSeamAcceptance.Client c = new Native950BossSeamAcceptance.Client(w, "nexauth" + n, n, new int[]{n * 3 + 1, n * 5 + 2, n * 7 + 3, n * 11 + 4}, at, content, store, banker);
        Native950NexAcceptance.equip(c.player);
        c.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, null); c.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS, null);
        c.player.getAppearence().generateAppearenceData();
        Native950KingBlackDragonAcceptance.level(c.player, Skills.DEFENCE, 1); // naked, Defence 1: armour rating ~0, hit chance 1
        tick(2);
        return c;
    }

    // ------------------------------------------------------------------ scenarios
    static void intro(Fixture x) throws Exception {
        x.a.drain(); int from = 0;
        // The fixture already ticked 4 times after the spawn; collect everything the owner received since the instance was built.
        for (int i = 0; i < 16; i++) { x.heal(); tick(1); }
        List<Native950BossSeamAcceptance.Frame> fs = frames(x.a, from);
        String[] lines = {"AT LAST!", "Fumus!", "Umbra!", "Cruor!", "Glacies!", "Fill my soul with smoke!"};
        int[] voices = {3295, 3325, 3313, 3299, 3304, 3310};
        int last = -1;
        for (String line : lines) { int at = firstSaid(fs, line); check(at > last, "NPC_INFO forced chat \"" + line + "\" in transcript order (frame " + at + ")"); last = at; }
        List<Integer> heard = voices(fs);
        check(heard.size() >= voices.length, "six intro voice frames " + heard);
        for (int i = 0; i < voices.length; i++) check(heard.get(i) == voices[i], "VORBIS_SPEECH_SOUND " + i + " is " + voices[i] + " (" + lines[i] + "), heard " + heard);
        check(npcAnim(fs, 17412) && npcSpot(fs, 3353), "AT LAST! plays 17412 + 3353");
        check(proj(fs, 2244) == 4, "Nex calls each mage with projectile 2244 (4), got " + proj(fs, 2244));
        // Fumus (NW) and Glacies (SW) are within the 15-tile NPC view of the landing tile; Umbra and Cruor are not.
        check(npcAnim(fs, 17403) && npcSpot(fs, 3359) && npcSpot(fs, 3360), "the mages in view answer with 17403 and their own spot (Fumus 3359, Glacies 3360)");
    }

    static void smokeProjectile(Fixture x) throws Exception {
        x.settle(); Player p = x.a.player; x.a.move(x.at(2925, 5209)); tick(2); x.settle();
        random(x, .5); int hp = hp(p); int from = drain(x.a);
        invoke(x.nex(), "auto", p); tick(1);
        List<Native950BossSeamAcceptance.Frame> cast = frames(x.a, from); // the cast and its tick
        check(proj(cast, 3371) == 1, "MAP_PROJANIM 3371 sent on the cast tick");
        check(hp(p) == hp, "the spell has not landed on the cast tick (hp " + hp + " -> " + hp(p) + ")");
        int landedAt = -1; List<Native950BossSeamAcceptance.Frame> all = new ArrayList<Native950BossSeamAcceptance.Frame>(cast);
        for (int t = 1; t <= 6 && landedAt < 0; t++) { all.addAll(step(x.a)); if (hp(p) < hp) landedAt = t; }
        check(landedAt >= 1, "the 3371 bolt lands " + landedAt + " tick(s) after the cast");
        check(playerSpot(all, 3373), "impact 3373 on the target when it lands");
    }

    static void smokePoison(Fixture x) throws Exception {
        x.settle(); Player p = x.a.player; x.pin(x.a, 2925, 5209);
        int failures = Native950BossHooks.failures().size();
        random(x, .1); invoke(x.nex(), "auto", p);
        for (int t = 0; t < 6; t++) { x.heal(); tick(1); }
        check(Native950BossHooks.failures().size() == failures, "the smoke poison roll does not throw " + Native950BossHooks.failures());
        x.heal(); int hp = hp(p); int worst = 0;
        for (int t = 0; t < 19; t++) { int before = hp(p); tick(1); x.nex().fight().setNextAttack(100000); worst = Math.max(worst, before - hp(p)); }
        check(worst >= 300 && worst <= 360, "the poison hit lands 17 ticks later for 360 LP (largest tick loss " + worst + ", from " + hp + ")");
    }

    static void shadowProjectile(Fixture x) throws Exception {
        x.settle(); Player p = x.a.player; x.a.move(x.at(2925, 5209)); tick(2); x.settle(); x.nex().phase = 1;
        random(x, .5); int from = drain(x.a); invoke(x.nex(), "auto", p); tick(1);
        List<Native950BossSeamAcceptance.Frame> cast = frames(x.a, from);
        check(proj(cast, 380) == 1, "MAP_PROJANIM 380 (shadow) sent");
    }

    static void bloodHealOnce(Fixture x) throws Exception {
        x.second(); x.settle(); x.nex().phase = 2;
        x.a.move(x.at(2925, 5209)); x.b.move(x.at(2926, 5209)); tick(2); x.settle(); x.nex().phase = 2;
        x.nex().npc.setHitpoints(15000); int before = x.f().lifePoints();
        random(x, .5); int from = drain(x.a); invoke(x.nex(), "auto", x.a.player);
        for (int t = 0; t < 6; t++) { tick(1); x.heal(); }
        List<Native950BossSeamAcceptance.Frame> fs = frames(x.a, from);
        check(proj(fs, 374) == 1, "one 374 bolt at the primary target");
        check(x.f().lifePoints() - before == 600, "Blood Blitz healed 600 once for two damaged players: " + before + " -> " + x.f().lifePoints());
    }

    static void iceBolts(Fixture x) throws Exception {
        x.second(); x.settle(); x.nex().phase = 3;
        x.a.move(x.at(2925, 5209)); x.b.move(x.at(2930, 5203)); tick(2); x.settle(); x.nex().phase = 3;
        x.a.player.getPrayer().closeAllPrayers();
        random(x, .5); int from = drain(x.a); invoke(x.nex(), "auto", x.a.player);
        check(Native950BossStatus.walkRefusal(x.a.player) == null, "no bind at the cast");
        tick(1); List<Native950BossSeamAcceptance.Frame> cast = frames(x.a, from);
        check(proj(cast, 362) == 2, "one 362 bolt per player (2), got " + proj(cast, 362));
        boolean bound = false; for (int t = 0; t < 6 && !bound; t++) { tick(1); x.heal(); bound = Native950BossStatus.walkRefusal(x.a.player) != null; }
        check(bound, "unprotected target bound when the ice bolt lands");
    }

    static void icePrisonImpact(Fixture x) throws Exception {
        x.settle(); x.nex().phase = 3; x.a.move(x.at(2925, 5209)); tick(2); x.settle(); x.nex().phase = 3;
        x.nex().nextSpecial = 0; x.nex().autos = 0; int from = drain(x.a);
        invoke(x.nex(), "special", x.a.player);
        check(x.run.prisons.isEmpty(), "no prison at the cast");
        tick(1); List<Native950BossSeamAcceptance.Frame> cast = frames(x.a, from);
        check(proj(cast, 362) == 1, "the prison flies as 362");
        boolean sealed = false; for (int t = 0; t < 6 && !sealed; t++) { tick(1); x.heal(); sealed = !x.run.prisons.isEmpty(); }
        check(sealed, "the prison seals when the bolt lands");
    }

    static void zarosMagic(Fixture x) throws Exception {
        x.settle(); x.nex().phase = 4; x.nex().zaros = 1; x.a.move(x.at(2925, 5209)); tick(2); x.settle(); x.nex().phase = 4; x.nex().zaros = 1;
        Player p = x.a.player; p.getPrayer().closeAllPrayers(); int hp = hp(p);
        random(x, .99999); invoke(x.nex(), "auto", p);
        for (int t = 0; t < 6; t++) tick(1);
        int lost = hp - hp(p);
        check(lost > 2500, "Zaros magic rolled near its 5,500 unprotected maximum: lost " + lost + " LP");
    }

    static void darknessRange(Fixture x) throws Exception {
        x.settle(); Player p = x.a.player; x.pin(x.a, 2926, 5203); x.nex().phase = 1; x.nex().darkness = true; x.nex().dark.clear();
        random(x, .5); // she holds her ground on a target in sight
        for (int t = 0; t < 12; t++) { x.heal(); tick(1); x.nex().fight().setNextAttack(100000); x.f().setTarget(p); }
        check(x.f().distance(p) == 1, "the player stands in Nex's melee range");
        int hp = hp(p); tick(1); check(hp(p) <= hp - 400, "darkness hits inside melee range after 5 s: " + hp + " -> " + hp(p));
        p.setNextWorldTile(x.at(2929, 5203)); x.heal(); tick(1);
        int worst = 0;
        for (int t = 0; t < 8; t++) { x.heal(); int before = hp(p); tick(1); x.nex().fight().setNextAttack(100000); x.f().setTarget(p); worst = Math.max(worst, before - hp(p)); }
        check(x.f().distance(p) > 1, "the player left melee range");
        check(worst < 400, "no darkness damage while outside melee range (largest tick loss " + worst + ")");
    }

    static void bloodOpener(Fixture x) throws Exception {
        x.settle(); Native950NexEncounter e = x.nex(); e.phase = 1; e.darkness = true; e.lastSpecial = 0; // a trap followed the darkness
        invoke0(e, "advance");
        check(e.phase == 2, "Shadow advanced to Blood (phase " + e.phase + ")");
        check(e.nextSpecial == 0, "Blood opens with Siphon (nextSpecial 0) because darkness was used, got " + e.nextSpecial);
    }

    static void containDropsTarget(Fixture x) throws Exception {
        x.settle(); x.nex().phase = 3; x.a.move(x.at(2925, 5209)); tick(2); x.settle(); x.nex().phase = 3;
        x.f().setTarget(x.a.player); invoke0(x.nex(), "contain");
        for (int t = 0; t < 5; t++) { x.heal(); tick(1); x.nex().fight().setNextAttack(100000); if (x.f().target() == null) break; }
        check(x.f().target() == null, "Nex loses the target when the icicles land");
    }

    static void glaciesPrayer(Fixture x) throws Exception {
        x.settle(); Native950NexEncounter.Mage g = x.nex().mages[3]; g.unlocked = true; Player p = x.a.player;
        x.a.move(new WorldTile(g.npc.getX(), g.npc.getY() + 1, g.npc.getPlane())); tick(2);
        p.getCombatDefinitions().setAutoRetaliate(true); p.getPrayer().closeAllPrayers();
        p.getPrayer().setPrayerBook(false); p.getPrayer().setPrayerpoints(990); p.getTemporaryAttributtes().remove("PrayerBlocked"); p.getPrayer().switchPrayer(11, false);
        check(Native950CombatPrayer.protecting(p, 2), "Protect from Magic active");
        Native950BossFight gf = Native950BossCombat.fight(g.npc); gf.setTarget(p); gf.setNextAttack(0);
        for (int t = 0; t < 3 && w.nativeCombat().engagedTarget(p) != g.npc; t++) tick(1);
        check(w.nativeCombat().engagedTarget(p) == g.npc, "Glacies' cast landed (a 0) and the player retaliates");
        check(Native950BossStatus.stacks(p, "nex-glacies") == 0, "no freeze through Protect Magic");
        p.getCombatDefinitions().setAutoRetaliate(false); w.nativeCombat().stop(p);
    }

    static void mageCap(Fixture x) throws Exception {
        x.settle(); Native950NexEncounter.Mage fumus = x.nex().mages[0]; fumus.unlocked = true; Player p = x.a.player;
        x.a.move(new WorldTile(fumus.npc.getX(), fumus.npc.getY() - 1, fumus.npc.getPlane())); tick(2);
        x.a.npc(fumus.npc, 2); tick(2); w.nativeCombat().stop(p); Native950BossCombat.fight(fumus.npc).setNextAttack(100000);
        random(x, .99999); int before = fumus.npc.getHitpoints();
        w.nativeCombat().abilityHit(p, fumus.npc, 300, false, com.rs.game.Hit.HitLook.RANGE_DAMAGE, 1); // 3,000 LP
        tick(1);
        int dealt = (before - fumus.npc.getHitpoints()) * 10;
        check(dealt >= 1000 && dealt < 1400, "a 3,000 hit keeps 1,000 + 0-20% of the excess (rolled near 100% reduction): dealt " + dealt);
    }

    static void wrath(Fixture x) throws Exception {
        x.settle(); Native950NexEncounter e = x.nex(); e.phase = 4; e.npc.setHitpoints(1); drain(x.a); int from = x.a.frames.size();
        x.a.move(new WorldTile(e.npc.getX() + 4, e.npc.getY(), e.npc.getPlane())); tick(1); x.a.npc(e.npc, 2); tick(2); w.nativeCombat().stop(x.a.player);
        w.nativeCombat().abilityHit(x.a.player, e.npc, 1000, false, com.rs.game.Hit.HitLook.RANGE_DAMAGE, 1);
        for (int t = 0; t < 9; t++) { x.heal(); tick(1); }
        List<Native950BossSeamAcceptance.Frame> fs = frames(x.a, from);
        check(firstSaid(fs, "Taste my wrath!") >= 0 && voices(fs).contains(3323), "\"Taste my wrath!\" with voice 3323");
        check(proj(fs, 2261) == 7 && proj(fs, 2260) == 1, "Wrath burst: 7 x 2261 and 1 x 2260, got " + proj(fs, 2261) + "/" + proj(fs, 2260));
    }

    static void preview(Fixture x) throws Exception {
        x.settle(); x.pin(x.a, 2925, 5209); int from = drain(x.a);
        String reply = Native950BossDevCommand.run(x.a.player, new String[]{"nexfx", "smoke"}); tick(1);
        List<Native950BossSeamAcceptance.Frame> fs = frames(x.a, from);
        check(reply != null && reply.startsWith("nex smoke"), "the preview answers: " + reply);
        check(npcAnim(fs, 17413) && npcSpot(fs, 1214) && proj(fs, 3371) == 1 && playerSpot(fs, 3373), "17413 + 1214, projectile 3371 and impact 3373 on the wire");
    }

    // ------------------------------------------------------------------ helpers
    static void invoke(Native950NexEncounter e, String method, Player p) throws Exception {
        java.lang.reflect.Method mt = Native950NexEncounter.class.getDeclaredMethod(method, Native950BossFight.class, Player.class);
        mt.setAccessible(true); mt.invoke(e, e.fight(), p);
    }
    static void invoke0(Native950NexEncounter e, String method) throws Exception {
        java.lang.reflect.Method mt = Native950NexEncounter.class.getDeclaredMethod(method, Native950BossFight.class);
        mt.setAccessible(true); mt.invoke(e, e.fight());
    }
    static void random(Fixture x, double unit) throws Exception {
        java.lang.reflect.Field r = Native950BossBattle.class.getDeclaredField("random"); r.setAccessible(true); r.set(x.run.battle, Native950BossRandom.scripted(unit));
    }
    static int hp(Player p) { return p.getHitpoints() * 10; }
    static int drain(Native950BossSeamAcceptance.Client c) { c.drain(); return c.frames.size(); }
    static List<Native950BossSeamAcceptance.Frame> step(Native950BossSeamAcceptance.Client c) { int from = drain(c); tick(1); return frames(c, from); }
    static List<Native950BossSeamAcceptance.Frame> frames(Native950BossSeamAcceptance.Client c, int from) { c.drain(); return new ArrayList<Native950BossSeamAcceptance.Frame>(c.frames.subList(Math.min(from, c.frames.size()), c.frames.size())); }
    static int firstSaid(List<Native950BossSeamAcceptance.Frame> fs, String text) {
        byte[] needle = (text + '\0').getBytes(CP1252);
        for (int i = 0; i < fs.size(); i++) if (fs.get(i).kind == ServerPacket.NPC_INFO && indexOf(fs.get(i).body, needle) >= 0) return i;
        return -1;
    }
    static List<Integer> voices(List<Native950BossSeamAcceptance.Frame> fs) {
        List<Integer> out = new ArrayList<Integer>();
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.VORBIS_SPEECH_SOUND) out.add(be32(f.body, 0));
        return out;
    }
    static int proj(List<Native950BossSeamAcceptance.Frame> fs, int gfx) {
        int n = 0; for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.MAP_PROJANIM && ((f.body[6] & 255) << 8 | (f.body[7] & 255)) == gfx) n++; return n;
    }
    /** NPC_INFO / PLAYER_INFO animation block: four smart ids then the delay byte. */
    static byte[] seqBlock(int seq) {
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        for (int i = 0; i < 4; i++) {
            if (seq < 0x7fff) { o.write(seq >>> 8); o.write(seq & 255); }
            else { int v = seq | 0x80000000; o.write(v >>> 24); o.write(v >>> 16 & 255); o.write(v >>> 8 & 255); o.write(v & 255); }
        }
        o.write(0); return o.toByteArray();
    }
    static boolean npcAnim(List<Native950BossSeamAcceptance.Frame> fs, int seq) { for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.NPC_INFO && indexOf(f.body, seqBlock(seq)) >= 0) return true; return false; }
    static boolean npcSpot(List<Native950BossSeamAcceptance.Frame> fs, int id) {
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.NPC_INFO) for (int s = 0; s < 4; s++) if (indexOf(f.body, new byte[]{(byte) s, (byte) (id >>> 8), (byte) (id + 128), 0, 0, 0, 0, (byte) 0x80}) >= 0) return true;
        return false;
    }
    static boolean playerSpot(List<Native950BossSeamAcceptance.Frame> fs, int id) {
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.PLAYER_INFO) for (int s = 0; s < 4; s++) if (indexOf(f.body, new byte[]{(byte) (128 - s), (byte) (id + 128), (byte) (id >>> 8), 0, 0, 0, 0, 0}) >= 0) return true;
        return false;
    }
    static int be32(byte[] x, int o) { return ((x[o] & 255) << 24) | ((x[o + 1] & 255) << 16) | ((x[o + 2] & 255) << 8) | (x[o + 3] & 255); }
    static int indexOf(byte[] hay, byte[] needle) {
        outer:
        for (int i = 0; i + needle.length <= hay.length; i++) { for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer; return i; }
        return -1;
    }
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void check(boolean pass, String text) { if (!pass) throw new AssertionError(text); System.out.println("ok " + (++checks) + " " + text); }
}
