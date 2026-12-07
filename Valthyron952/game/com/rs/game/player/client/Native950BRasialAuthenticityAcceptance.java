package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950NpcMasks;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;

import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH citadel: Rasial, the First Necromancer - the authenticity fixes, proven on the wire through a real encrypted
 * session (evidence per item in temp/bossauth/status/citadel-report.md):
 * <ul>
 *   <li>Death Spark and Shadow Step disable overheads for 2.4 s ("Death Spark (Rasial)" rev 36995411, "Protection prayers and
 *       deflection curses disabled" rev 36991144), with that debuff (struct 37423) and its countdown on the debuff bar;</li>
 *   <li>the phase-4 eruptions are Necromancy damage that Protect from Necromancy halves ("Connection lost..." rev 36774850);</li>
 *   <li>the encounter starts from the instance window 1591 (struct 47800: spawn speed and practice rows) and Rasial respawns
 *       after the chosen spawn speed (wiki "Instance");</li>
 *   <li>his lines appear in the chatbox in the transcript colours and are voiced (Transcript rev 37138006; voice ids from the
 *       wiki File pages); "The First Necromancer" plays in the fight; style-immune hits show the "Immune" hitsplat.</li>
 * </ul>
 * O' rule: only framework classes, ids, data and members the master Rasial classes already have; on master every scenario
 * fails by name.
 */
public final class Native950BRasialAuthenticityAcceptance {
    static final String KEY = "rasial";
    static final int RASIAL = 30165, DOORWAY = 127142, STRUCT = 47800, DEBUFF = 37423, MUSIC_ARCHIVE = 81964;
    static final WorldTile DOOR = new WorldTile(861, 1745, 1), OUTSIDE = new WorldTile(864, 1743, 1), BEFORE = new WorldTile(864, 1744, 1);
    static int checks;
    static final List<String> failed = new ArrayList<String>();
    static Native950BossSeamAcceptance.Client client;

    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); System.out.println("ok " + checks + " " + why); }
    interface Body { void run() throws Exception; }
    static void scenario(String name, Body body) {
        try { body.run(); System.out.println("PASS scenario: " + name); }
        catch (Throwable t) {
            failed.add(name); System.out.println("FAIL scenario: " + name + " -> " + t); t.printStackTrace(System.out);
            if (client != null) System.out.println("  diag: " + describe(client.player) + " said=" + client.messages());
        }
    }

    public static void main(String[] args) {
        try {
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "true");
            System.clearProperty(Native950SpawnScope.PROPERTY);
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser.init();
            Native950World w = Native950World.getInstance();
            w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-rasial-auth-"));
            w.execute(() -> { run(w, store); return null; }).get(900, TimeUnit.SECONDS);
            if (!failed.isEmpty()) { System.out.println("FAIL Native950BRasialAuthenticityAcceptance: failed scenarios " + failed); System.exit(1); }
            System.out.println("PASS Native950BRasialAuthenticityAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    // ------------------------------------------------------------------ helpers (framework only)
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void healed(Native950BossSeamAcceptance.Client a, int n) { for (int i = 0; i < n; i++) { a.player.setHitpoints(a.player.getMaxHitpoints()); tick(1); } }
    static Native950BossModule module() { return Native950BossRegistry.module(KEY); }
    static String describe(Player p) { Native950BossModule m = module(); return m == null ? "no module" : m.describe(p); }
    static Native950BRasialEncounter encounter(Player p) { Native950BossModule m = module(); return m instanceof Native950BRasial ? ((Native950BRasial) m).encounter(p) : null; }
    static NPC rasial(Player p) {
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        if (s == null || s.battle() == null) return null;
        for (NPC n : s.battle().npcs()) if (n.getId() == RASIAL && !n.hasFinished() && !n.isDead()) return n;
        return null;
    }
    static void reply(Native950BossSeamAcceptance.Client a, int component) {
        io.netty.buffer.ByteBuf b = io.netty.buffer.Unpooled.buffer(6);
        b.writeInt((1188 << 16) | component); b.writeByte(255); b.writeByte(127);
        a.send(101, b);
    }
    /** RUNCLIENTSCRIPT frames of {@code script} since frame {@code from}: their int arguments in call order. */
    static List<int[]> scripts(Native950BossSeamAcceptance.Client a, int script, int from) {
        List<int[]> out = new ArrayList<int[]>();
        for (int i = from; i < a.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = a.frames.get(i);
            if (f.kind != ServerPacket.RUNCLIENTSCRIPT) continue;
            ByteBuffer b = ByteBuffer.wrap(f.body);
            StringBuilder types = new StringBuilder(); byte t;
            while ((t = b.get()) != 0) types.append((char) t);
            int[] args = new int[types.length()]; boolean ints = true;
            for (int k = types.length() - 1; k >= 0; k--) {
                char c = types.charAt(k);
                if (c == 's') { ints = false; while (b.get() != 0) { } }
                else if (c == 'l') { ints = false; b.getLong(); }
                else args[k] = b.getInt();
            }
            if (b.remaining() >= 4 && b.getInt() == script && ints) out.add(args);
        }
        return out;
    }
    static boolean hasScript(Native950BossSeamAcceptance.Client a, int script, int from, int... args) {
        for (int[] call : scripts(a, script, from)) if (java.util.Arrays.equals(call, args)) return true;
        return false;
    }
    /** VORBIS_SPEECH_SOUND (voice) ids since {@code from}. */
    static List<Integer> voices(Native950BossSeamAcceptance.Client a, int from) {
        List<Integer> out = new ArrayList<Integer>();
        for (int i = from; i < a.frames.size(); i++) if (a.frames.get(i).kind == ServerPacket.VORBIS_SPEECH_SOUND) out.add(ByteBuffer.wrap(a.frames.get(i).body).getInt());
        return out;
    }
    /** MUSIC archives since {@code from}. */
    static List<Integer> music(Native950BossSeamAcceptance.Client a, int from) {
        List<Integer> out = new ArrayList<Integer>();
        for (int i = from; i < a.frames.size(); i++) if (a.frames.get(i).kind == ServerPacket.MUSIC) out.add(ByteBuffer.wrap(a.frames.get(i).body).getInt());
        return out;
    }
    /** The hitmark types the next NPC_INFO writes for {@code npc} to {@code viewer} (the encoder's own snapshot). */
    static List<Integer> hitmarks(NPC npc, Player viewer) throws Exception {
        List<Integer> out = new ArrayList<Integer>();
        java.lang.reflect.Field type = Native950NpcMasks.Hit.class.getDeclaredField("type"); type.setAccessible(true);
        for (Native950NpcMasks.Hit h : Native950Hits.from(npc).npcHits(viewer.getIndex())) out.add(type.getInt(h));
        return out;
    }
    static long blockedFor(Player p) { Object v = p.getTemporaryAttributtes().get("PrayerBlocked"); return v instanceof Long ? (Long) v - Utils.currentTimeMillis() : -1; }
    static String line(String text) { return "<col=2ee295>Rasial</col>: <col=99ff99>" + text + "</col>"; }
    /** Quiet Rasial for a controlled step: no timeline special can preempt the next action. */
    static void quiet(Native950BRasialEncounter e) {
        e.conjureAt = e.shadowAt = e.ghostAt = e.clock + 100000; e.ghostForced = e.conjureNext = false;
        e.necrosis = 0; e.souls = 0;
    }

    static void prepare(Player p) {
        for (int skill : new int[]{Skills.ATTACK, Skills.STRENGTH, Skills.HITPOINTS, Skills.RANGE, Skills.MAGIC, Skills.PRAYER, Skills.NECROMANCY, Skills.DEFENCE})
            Native950KingBlackDragonAcceptance.level(p, skill, 99);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1277));
        p.getAppearence().generateAppearenceData();
        p.getCombatDefinitions().setAutoRetaliate(false);
    }

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.9));
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC banker = NPC.createNative950Diagnostic(394, new WorldTile(3217, 3257, 0));
        w.addAuthoredNpc(banker, null, 0);
        Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(w, "rasialauth", 1, new int[]{43, 7, 13, 29}, OUTSIDE, content, store, banker);
        client = a;
        prepare(a.player);
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        try {
            scenario("data: overhead block 2.4 s for Death Spark and Shadow Step; phase-4 eruptions are Necromancy (protect halves); Instance spawn speeds", () -> {
                Native950BossAttacks t = Native950BossAttacks.load(KEY);
                check(t.constant("sparkPrayerTicks") == 4, "Death Spark disables overheads 2.4 s = 4 ticks (Death Spark (Rasial) rev 36995411): " + t.constant("sparkPrayerTicks"));
                check(t.constant("shadowStepPrayerTicks") == 4, "Shadow Step disables overheads 2.4 s = 4 ticks (debuff page rev 36991144): " + t.constant("shadowStepPrayerTicks"));
                Native950BossAttack x = t.attack("Necrotic explosion");
                check(x.type() == Native950BossAttack.Type.NECROMANCY && Math.abs(x.prayer() - 0.5) < 1e-9 && x.maxLifePoints() == 4500,
                    "eruptions: up to 4,500 Necromancy damage, protect halves it: " + x.type() + " " + x.prayer());
                check(t.constant("respawnStandard") == 120 && t.constant("respawnFast") == 83 && t.constant("respawnFastest") == 45, "spawn speeds 72 / 50 / 27 s");
            });

            scenario("entry: Enter -> Rasial opens the instance window 1591 on struct 47800 with its spawn-speed and practice rows; Start builds the solo instance", () -> {
                a.move(BEFORE);
                WorldObject door = Native950BossSeamAcceptance.objectAt(DOORWAY, DOOR);
                check(door != null, "Chamber doorway 127142 at 861,1745,1");
                a.object(door, 1, DOORWAY); healed(a, 3);
                check(a.player.getNative950Dialogues().isOpen(1188), "Enter asks Hermod or Rasial");
                int from = a.frames.size();
                reply(a, 13); healed(a, 3);
                check(Native950BossInstanceWindow.isOpen(a.player) && Native950BossInstances.of(a.player) == null, "choosing Rasial opens the instance window, no instance yet");
                check(Native950BossInstanceWindowAcceptance.varp(a, 5144, from) == STRUCT, "varp 5144 = instance struct 47800 (Rasial)");
                Native950BossInstanceWindowAcceptance.press(a, 29);
                check((Native950BossInstanceWindowAcceptance.settings(a) >>> 17 & 3) == 1, "the spawn speed row is adjustable (struct 3042 = 1): Fast");
                Native950BossInstanceWindowAcceptance.press(a, 109);
                check((Native950BossInstanceWindowAcceptance.settings(a) >>> 20 & 1) == 1, "the practice box can be ticked (struct shows its row)");
                Native950BossInstanceWindowAcceptance.press(a, 109);
                check((Native950BossInstanceWindowAcceptance.settings(a) >>> 20 & 1) == 0, "and unticked again");
                int music = a.frames.size();
                a.button(1591, 56, 1, -1, -1); healed(a, 4);
                Native950BossInstances.Session s = Native950BossInstances.of(a.player);
                check(s != null && KEY.equals(s.key()) && s.settings().spawnSpeed == 1 && !s.settings().practice, "Start: Rasial's solo instance at the Fast spawn speed");
                check(rasial(a.player) != null, "Rasial 30165 waits in the chamber");
                healed(a, 2);
                check(music(a, music).contains(MUSIC_ARCHIVE), "\"The First Necromancer\" (track 1571, archive 81964) plays in his instance: " + music(a, music));
            });

            scenario("immune: melee, ranged and magic hits show the \"Immune\" hitsplat (hitmark 324); necromancy damages him", () -> {
                NPC r = rasial(a.player);
                check(r != null, "Rasial present");
                Native950BRasialEncounter e = encounter(a.player);
                e.f.setNextAttack(1000);
                int[][] styles = {{Native950CombatStyles.MELEE, 0}, {Native950CombatStyles.RANGED, 1}, {Native950CombatStyles.MAGIC, 2}};
                Hit.HitLook[] looks = {Hit.HitLook.MELEE_DAMAGE, Hit.HitLook.RANGE_DAMAGE, Hit.HitLook.MAGIC_DAMAGE};
                for (int i = 0; i < 3; i++) {
                    int lp = e.f.lifePoints();
                    w.nativeCombat().abilityHit(a.player, r, 1000, false, looks[i], styles[i][0]);
                    List<Integer> marks = hitmarks(r, a.player);
                    check(e.f.lifePoints() == lp && marks.contains(324), "style " + styles[i][1] + ": no damage and the Immune hitmark 324: " + marks);
                    healed(a, 1);
                }
                w.nativeCombat().abilityHit(a.player, r, 1000, false, Hit.HitLook.MAGIC_DAMAGE, Native950CombatStyles.NECROMANCY);
                List<Integer> marks = hitmarks(r, a.player);
                check(!marks.contains(324) && !marks.isEmpty(), "necromancy lands as damage, not Immune: " + marks);
                healed(a, 2);
                w.nativeCombat().cancelAttack(a.player);
            });

            scenario("Death Spark: the empowered auto blocks overheads 2.4 s (4 ticks) and shows the 37423 debuff with its countdown", () -> {
                Native950BRasialEncounter e = encounter(a.player);
                quiet(e);
                a.player.getTemporaryAttributtes().remove("PrayerBlocked");
                e.sparkStacks = 6;
                int from = a.frames.size();
                e.f.setNextAttack(0);
                long blocked = -1;
                for (int i = 0; i < 4 && blocked < 0; i++) { healed(a, 1); blocked = blockedFor(a.player); }
                check(blocked > 3 * 600L && blocked <= 4 * 600L, "overheads blocked for 2.4 s (4 ticks) after the Death Spark auto: " + blocked + " ms left");
                check(hasScript(a, 10624, from, DEBUFF, 1) && hasScript(a, 4252, from, DEBUFF, 4),
                    "debuff bar: 10624(37423, 1) and its 4-tick countdown 4252(37423, 4)");
                int cleared = a.frames.size();
                healed(a, 5);
                check(hasScript(a, 10624, cleared, DEBUFF, 0), "the debuff is removed when the block ends");
            });

            scenario("phase 2 line: chatbox \"Rasial: You've come a long way...\" in #2EE295/#99FF99 with voice 56034; conjure line with 56043", () -> {
                Native950BRasialEncounter e = encounter(a.player);
                NPC r = rasial(a.player);
                a.clearSaid();
                int from = a.frames.size();
                r.setHitpoints(70001);
                w.nativeCombat().abilityHit(a.player, r, 10, false, Hit.HitLook.MAGIC_DAMAGE, Native950CombatStyles.NECROMANCY);
                healed(a, 2);
                check(e.phase == 2, "phase 2 at 700,000");
                check(a.said(line("You've come a long way, but clearly not far enough.")), "the phase-2 line in the chatbox, transcript colours: " + a.messages());
                check(voices(a, from).contains(56034), "voiced: VORBIS_SPEECH_SOUND 56034 " + voices(a, from));
                from = a.frames.size();
                e.conjure();
                healed(a, 1);
                check(a.said(line("Rise, my minions!")) && voices(a, from).contains(56043), "\"Rise, my minions!\" in the chatbox and voiced 56043 " + voices(a, from));
                w.nativeCombat().cancelAttack(a.player);
            });

            scenario("Shadow Step: standing still is punished with a 2.4 s (4-tick) overhead block and its debuff", () -> {
                Native950BRasialEncounter e = encounter(a.player);
                e.clearAdds(false);
                quiet(e);
                a.player.getTemporaryAttributtes().remove("PrayerBlocked");
                Native950BossInstances.Session s = Native950BossInstances.of(a.player);
                a.move(Native950BossSeamAcceptance.nearestFree(s.instance().tileOf(new WorldTile(864, 1752, 1))));
                e.shadowAt = e.clock;
                int from = a.frames.size();
                e.f.setNextAttack(0);
                long blocked = -1;
                for (int i = 0; i < 8 && blocked < 0; i++) { healed(a, 1); blocked = blockedFor(a.player); }
                check(e.shadowHits >= 1, "the Shadow Step landed on the player who stood still " + e.describe());
                check(blocked > 3 * 600L && blocked <= 4 * 600L, "overheads blocked for 2.4 s (4 ticks): " + blocked + " ms left");
                check(hasScript(a, 4252, from, DEBUFF, 4), "debuff countdown 4 ticks");
                healed(a, 8);
            });

            scenario("phase 4 eruptions: Necromancy damage halved by Protect from Necromancy", () -> {
                Native950BRasialEncounter e = encounter(a.player);
                NPC r = rasial(a.player);
                e.clearAdds(false);
                r.setHitpoints(20001);
                w.nativeCombat().abilityHit(a.player, r, 10, false, Hit.HitLook.MAGIC_DAMAGE, Native950CombatStyles.NECROMANCY);
                healed(a, 2);
                check(e.phase == 4, "phase 4");
                w.nativeCombat().cancelAttack(a.player);
                e.f.setNextAttack(100000);
                healed(a, 4);
                Native950BossAttack x = Native950BossAttacks.load(KEY).attack("Necrotic explosion");
                a.player.getPrayer().closeAllPrayers();
                int hp = a.player.getMaxHitpoints(); a.player.setHitpoints(hp);
                e.f.tileHit(Collections.singletonList(new WorldTile(a.player)), x, x.telegraphTicks());
                tick(x.telegraphTicks() + 1);
                int open = hp - a.player.getHitpoints();
                a.player.setHitpoints(hp);
                a.player.getTemporaryAttributtes().remove("PrayerBlocked");
                a.player.getPrayer().setPrayerpoints(990);
                a.player.getPrayer().switchPrayer(Prayer.PROTECT_FROM_NECROMANCY, false);
                check(a.player.getPrayer().usingPrayer(0, Prayer.PROTECT_FROM_NECROMANCY), "Protect from Necromancy on");
                e.f.tileHit(Collections.singletonList(new WorldTile(a.player)), x, x.telegraphTicks());
                tick(x.telegraphTicks() + 1);
                int prayed = hp - a.player.getHitpoints();
                a.player.getPrayer().closeAllPrayers();
                check(open > 100 && Math.abs(open - 2 * prayed) <= 20, "an eruption deals " + open + " unprotected and " + prayed + " under Protect from Necromancy (halved)");
                healed(a, 2);
            });

            scenario("respawn: after the kill a fresh Rasial appears once the Fast spawn speed (50 s = 83 ticks) has passed", () -> {
                NPC r = rasial(a.player);
                check(r != null, "Rasial present");
                Native950BossInstances.Session s = Native950BossInstances.of(a.player);
                r.setHitpoints(1);
                w.nativeCombat().abilityHit(a.player, r, 10, false, Hit.HitLook.MAGIC_DAMAGE, Native950CombatStyles.NECROMANCY);
                int died = -1;
                for (int i = 0; i < 12 && died < 0; i++) { healed(a, 1); if (r.isDead() || r.hasFinished()) died = i; }
                check(died >= 0, "Rasial defeated");
                w.nativeCombat().cancelAttack(a.player);
                int waited = 0;
                while (waited < 140 && rasial(a.player) == null) { healed(a, 1); waited++; }
                NPC next = rasial(a.player);
                check(next != null && next != r && Native950BossInstances.of(a.player) == s, "a new Rasial spawns in the same instance (after " + waited + " ticks)");
                check(waited >= 78 && waited <= 86, "after the Fast spawn speed: " + waited + " ticks from the kill (83 expected)");
                Native950BRasialEncounter e2 = encounter(a.player);
                check(e2 != null && e2.phase == 1 && e2.f.lifePoints() == 800000, "full 800,000 LP, phase 1 " + describe(a.player));
            });

            check(Native950BossHooks.failures().isEmpty(), "no isolated boss hook failures " + Native950BossHooks.failures());
            a.healthy("after Rasial's authenticity checks");
        } finally {
            w.releaseForTest(a.session);
            a.released = true;
        }
    }
}
