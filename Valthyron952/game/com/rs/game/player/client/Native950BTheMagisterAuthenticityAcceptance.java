package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH araxxor: The Magister against the current RS3 wiki (The Magister 37156439, The Magister/Strategies 37171351,
 * Transcript:The Magister 36812471, The Magister's Lesson 36628000) and the 950 cache boss guide (Beasts 37612 p4831 -> enum
 * 12861). Encrypted gate/obelisk input, real ticks, decoded frames; each fight's boss random is pinned so the 3-autos-then-special
 * rotation picks the special under test (choice = floor(u x 17): power 0-3, mixture 4-7, shadow step 8-11, akhs 12, siphon 13-16).
 * Compiles against master (cc911e5) classes; -Dbossauth.soft=true lists every check master fails (negative control).
 */
public final class Native950BTheMagisterAuthenticityAcceptance {
    static int checks;
    static Native950BossSeamAcceptance.Client A;
    static final boolean SOFT = Boolean.getBoolean("bossauth.soft");
    static final List<String> FAILED = new ArrayList<>();
    static void check(boolean v, String why) { ++checks; if (!v) { if (!SOFT) throw new AssertionError(why); FAILED.add(checks + " " + why); System.out.println("FAILED " + checks + " " + why); return; } System.out.println("ok " + checks + " " + why); }
    static final Native950MeleeCombat.Rolls HARMLESS = new Native950MeleeCombat.Rolls() { public boolean accurate(long a, long d) { return true; } public int damage(int max) { return 0; } };
    static final Native950MeleeCombat.Rolls LETHAL = new Native950MeleeCombat.Rolls() { public boolean accurate(long a, long d) { return true; } public int damage(int max) { return 100000; } public double round() { return 0; } };

    public static void main(String[] args) {
        try {
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "true"); System.clearProperty(Native950SpawnScope.PROPERTY);
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init(); NPCSpawnsDataParser.init();
            Native950World w = Native950World.getInstance(); w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-magister-authenticity-"));
            w.execute(() -> { run(w, store); return null; }).get(900, TimeUnit.SECONDS);
            if (!FAILED.isEmpty()) { System.out.println("SOFT RUN: " + FAILED.size() + " of " + checks + " checks failed:"); for (String f : FAILED) System.out.println("  " + f); System.exit(1); }
            System.out.println("PASS Native950BTheMagisterAuthenticityAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static List<Native950BossSeamAcceptance.Frame> step() { int from = A.frames.size(); Native950BossSeamAcceptance.tick(1); return new ArrayList<>(A.frames.subList(from, A.frames.size())); }
    static List<Native950BossSeamAcceptance.Frame> watch(int n) { List<Native950BossSeamAcceptance.Frame> out = new ArrayList<>(); for (int i = 0; i < n; i++) { A.player.setHitpoints(A.player.getMaxHitpoints()); out.addAll(step()); } return out; }
    /** VORBIS_SPEECH_SOUND 44: BE int sound id, loops, BE u16 delay, volume. */
    static boolean voice(List<Native950BossSeamAcceptance.Frame> fs, int id) { for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.VORBIS_SPEECH_SOUND && f.body.length >= 4 && ((f.body[0] & 255) << 24 | (f.body[1] & 255) << 16 | (f.body[2] & 255) << 8 | (f.body[3] & 255)) == id) return true; return false; }
    static boolean music(List<Native950BossSeamAcceptance.Frame> fs, int archive) { for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.MUSIC && f.body.length >= 4 && ((f.body[0] & 255) << 24 | (f.body[1] & 255) << 16 | (f.body[2] & 255) << 8 | (f.body[3] & 255)) == archive) return true; return false; }
    static int be32(byte[] x, int o) { return (x[o] & 255) << 24 | (x[o + 1] & 255) << 16 | (x[o + 2] & 255) << 8 | (x[o + 3] & 255); }
    /** RUNCLIENTSCRIPT 10624(struct, on) - the buff bar entry (types "ii", args reversed as BE ints, script id last). */
    static boolean buff(List<Native950BossSeamAcceptance.Frame> fs, int struct, int on) { for (Native950BossSeamAcceptance.Frame f : fs) { byte[] x = f.body; if (f.kind == ServerPacket.RUNCLIENTSCRIPT && x.length == 15 && x[0] == 'i' && x[1] == 'i' && x[2] == 0 && be32(x, 11) == 10624 && be32(x, 7) == struct && be32(x, 3) == on) return true; } return false; }
    /** The last VARBIT_LARGE value for a varbit (BE int value, LE u16 id). */
    static Integer varbit(List<Native950BossSeamAcceptance.Frame> fs, int id) { Integer v = null; for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.VARBIT_LARGE && f.body.length >= 6 && ((f.body[4] & 255) | ((f.body[5] & 255) << 8)) == id) v = be32(f.body, 0); return v; }
    static NPC find(Native950BossBattle b, int id) { for (NPC n : b.npcs()) if (n.getId() == id && !n.isDead()) return n; return null; }
    static WorldTile free(WorldTile t, int dx, int dy) { return Native950BossSeamAcceptance.nearestFree(new WorldTile(t.getX() + dx, t.getY() + dy, t.getPlane())); }

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.6));
        Native950BTheMagister module = (Native950BTheMagister) Native950BossRegistry.module("the-magister");
        check(module != null, "Magister module registered");
        module.verifyCacheBindings(); check(true, "profiles and presentation rows verified against the cache (voice SOUND rows, SEQ 30915, SPOT 6710)");
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC banker = NPC.createNative950Diagnostic(394, new WorldTile(3217, 3257, 0)); w.addAuthoredNpc(banker, null, 0);
        A = new Native950BossSeamAcceptance.Client(w, "magauth", 1, new int[]{43, 7, 11, 13}, Native950BTheMagister.OUTSIDE, content, store, banker);
        try {
            for (int skill : new int[]{Skills.ATTACK, Skills.STRENGTH, Skills.HITPOINTS, Skills.RANGE, Skills.MAGIC, Skills.PRAYER}) Native950KingBlackDragonAcceptance.level(A.player, skill, 99);
            Native950KingBlackDragonAcceptance.level(A.player, Skills.DEFENCE, 1); Native950KingBlackDragonAcceptance.level(A.player, Skills.SLAYER, 115);
            A.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1277)); A.player.getAppearence().generateAppearenceData(); A.player.getCombatDefinitions().setAutoRetaliate(false);
            w.nativeCombat().rollsForTest(HARMLESS); A.player.getInventory().addItem(40310, 10); watch(3);
            // the gate: the chamber plays The Magister's Lesson
            WorldObject gate = Native950BossSeamAcceptance.objectAt(109322, Native950BTheMagister.GATE); check(gate != null, "First Gate placed");
            A.move(new WorldTile(2464, 6725, 1)); watch(2); int from = A.frames.size(); A.object(gate, 1, 109322); watch(6);
            Native950BossInstances.Session s = Native950BossInstances.of(A.player); check(s != null, "encrypted Enter on the First Gate builds the solo chamber");
            check(music(A.frames.subList(from, A.frames.size()), 33658), "music: The Magister's Lesson (track 1396, MUSIC archive 33658) in his chamber ('unlocked during the boss fight with the Magister')");
            WorldTile ob = s.instance().tileOf(Native950BTheMagister.OBELISK);
            // fight A (u=0.6): spawn voice, the non-adjacent Shadow step with its effect, the phase lines' voices
            NPC mag = touch(s, ob, .6); Native950BossBattle b = s.battle();
            List<Native950BossSeamAcceptance.Frame> spawn = new ArrayList<>(A.frames.subList(Math.max(0, A.frames.size() - 200), A.frames.size()));
            check(voice(spawn, 43234), "spawn line voiced: VORBIS_SPEECH 43234 = File:The Magister - You think you can challenge me? I hold the Crossing.ogg");
            A.move(free(mag, 0, -3)); List<Native950BossSeamAcceptance.Frame> fa = watch(22);
            check(Native950BAraxxorVisualsAcceptance.npcAnim(fa, 30790) && Native950BAraxxorVisualsAcceptance.npcSpot(fa, 6710), "Shadow step at range: sequence 30790 with its effect spot 6710 (boss guide struct 40356: 30790 + effect seq 30805 = spot 6710)");
            check(voice(fa, 43211), "'You dare fight me?' voiced (43211)");
            List<Native950BossSeamAcceptance.Frame> ph = new ArrayList<>();
            mag.setHitpoints(14900); ph.addAll(watch(2)); check(voice(ph, 43232), "phase 2 line voiced (43232)");
            ph.addAll(watch(10));
            check(buff(ph, 23175, 1), "the soul obelisk's drain shows the Soul drained debuff (buff struct 23175 = wiki Soul drained Infobox Buff id 23175, 8109 = 1 debuff, stacks) - drained " + Native950BTheMagisterEffects.drained(A.player));
            ph.clear(); mag.setHitpoints(9900); ph.addAll(watch(2)); check(voice(ph, 43231), "phase 3 line voiced (43231)");
            ph.addAll(watch(12)); int corruption = A.player.getSophanemCorruption();
            check(corruption > 0 && buff(ph, 23174, 1) && Integer.valueOf(corruption).equals(varbit(ph, 36217)), "the corrupted obelisk's pulse shows the Corrupted debuff (struct 23174 = wiki Corrupted (status) id 23174) with its stack number = corruption % (varbit 36217, script 11077 case 23174): corruption " + corruption + ", varbit " + varbit(ph, 36217));
            ph.clear(); mag.setHitpoints(4900); ph.addAll(watch(2)); check(voice(ph, 43210), "phase 4 line voiced (43210)");
            kill(w, mag); s = Native950BossInstances.of(A.player);
            // fight B (u=0.9): Soul siphon - the guide's Life drain sequence, its voice, and an ultimate interrupts it
            mag = touch(s, ob, .9); A.move(free(mag, 0, -3)); List<Native950BossSeamAcceptance.Frame> fb = new ArrayList<>(); boolean siphon = false;
            for (int i = 0; i < 24 && !siphon; i++) { List<Native950BossSeamAcceptance.Frame> t = watch(1); fb.addAll(t); siphon = voice(t, 43230); }
            check(siphon, "'Your sacrifice allows me to live!' voiced (43230)");
            check(Native950BAraxxorVisualsAcceptance.npcAnim(fb, 30915) && !Native950BAraxxorVisualsAcceptance.npcAnim(fb, 18394), "Soul siphon plays the boss guide's Life drain sequence 30915 (struct 40359), not the player Asphyxiate 18394");
            A.clearSaid(); Native950BTheMagisterEncounter enc = module.fights.get(s); Native950BossFight mf = s.battle().fight(mag);
            enc.incoming(mf, new Native950BossFight.Incoming(A.player, null, 1000, Hit.HitLook.MELEE_DAMAGE, 0, Native950BossFight.Kind.ABILITY, "Overpower", false, -1)); watch(1);
            check(A.said("You interrupt the Magister's life draining attack."), "a melee ULTIMATE (Overpower) interrupts the drain: boss guide struct 40359 'using a melee threshold or ultimate ability against him' " + A.messages());
            kill(w, mag);
            // fight C (u=0.3): Unstable mixture
            mag = touch(s, ob, .3); A.move(free(mag, 0, -3)); List<Native950BossSeamAcceptance.Frame> fc = watch(22);
            check(voice(fc, 43223), "'Dodge this!' voiced (43223)");
            kill(w, mag); watch(10);
            // fight D (u=0.73): the akhs
            mag = touch(s, ob, .73); A.move(free(mag, 0, -3)); List<Native950BossSeamAcceptance.Frame> fd = watch(22);
            check(voice(fd, 43218), "'Those who fall shall rise again!' voiced (43218)");
            kill(w, mag);
            // fight E (u=0.05): Restore me! below 150,000
            mag = touch(s, ob, .05); A.move(free(mag, 0, -3)); mag.setHitpoints(14000); List<Native950BossSeamAcceptance.Frame> fe = watch(30);
            check(voice(fe, 43225), "'Restore me!' voiced (43225)");
            kill(w, mag);
            // fight F (u=0.6, adjacent): Stand still!
            mag = touch(s, ob, .6); mag.setFreezeDelay(60); mag.resetWalkSteps(); w.nativeCombat().cancelAttack(A.player); watch(1); WorldTile adj = null; for (int[] d : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) { WorldTile t = new WorldTile(mag.getX() + d[0], mag.getY() + d[1], mag.getPlane()); if (adj == null && Native950BossAreas.floorFree(t, 1)) adj = t; }
            A.move(adj); String saw = ""; boolean still = false; for (int i = 0; i < 24 && !still; i++) { List<Native950BossSeamAcceptance.Frame> t = watch(1); still = voice(t, 43212); saw += " | " + i + ":" + A.player.getX() + "," + A.player.getY() + "/" + mag.getX() + "," + mag.getY(); }
            check(still, "'Stand still!' voiced (43212) when adjacent" + saw); mag.unFreeze();
            kill(w, mag);
            // fight G (u=0.0, every chance hits): the tertiaries the wiki lists
            mag = touch(s, ob, 0.0); WorldTile at = new WorldTile(mag); kill(w, mag);
            List<Integer> ground = new ArrayList<>(); for (FloorItem item : World.getRegion(at.getRegionId()).getGroundItemsSafe()) ground.add(item.getId());
            check(ground.contains(40663) && ground.contains(40664), "The Magister's Journals drop in order (1/10): #1 in the u=0.05 fight, then #2 once #1 is owned " + ground);
            check(ground.contains(28547), "Crystal triskelion fragment 1 drops (1/2,000, in order) " + ground);
            check(ground.contains(18778), "Starved ancient effigy drops (level-899 rate 1/223) " + ground);
            check(Native950BossHooks.failures().isEmpty(), "no isolated callbacks " + Native950BossHooks.failures());
            A.healthy("Magister authenticity");
        } finally { w.releaseForTest(A.session); A.released = true; }
    }

    /** Touches the obelisk (one key) under the pinned random; returns the new Magister after he becomes attackable. */
    static NPC touch(Native950BossInstances.Session s, WorldTile ob, double u) {
        Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(u));
        A.move(new WorldTile(ob.getX() - 1, ob.getY(), ob.getPlane())); watch(2);
        A.object(Native950BossSeamAcceptance.objectAt(109157, ob), 1, 109157); watch(4);
        NPC mag = find(s.battle(), 24765); check(mag != null, "obelisk touch summons the Magister (random " + u + ")");
        A.npc(mag, 2); watch(1); return mag;
    }
    /** Player hits through the native combat API, one per tick (each phase's transition cap holds a hit at the next threshold). */
    static void kill(Native950World w, NPC mag) {
        for (int i = 0; i < 12 && !mag.isDead(); i++) { w.nativeCombat().abilityHit(A.player, mag, 200000, false, Hit.HitLook.MELEE_DAMAGE, 0); watch(1); }
        watch(8); check(mag.isDead(), "the Magister dies (hp " + mag.getHitpoints() + ")");
    }
}
