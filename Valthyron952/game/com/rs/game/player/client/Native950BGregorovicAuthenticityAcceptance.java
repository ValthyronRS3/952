package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import java.nio.charset.Charset;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH telos: Gregorovic against the current RS3 wiki (Gregorovic; Gregorovic/Strategies; the spirit pages; Poison;
 * fetched 4 Oct 2026). One real session in real Heart instances (real ticks, read-only 950 cache); scenarios are isolated and
 * reported by name. Only APIs that exist on master are used, so this program against master's classes is the negative control.
 */
public final class Native950BGregorovicAuthenticityAcceptance {
    static int checks; static final List<String> FAILED = new ArrayList<>(), PASSED = new ArrayList<>();
    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); System.out.println("ok " + checks + " " + why); }
    interface Body { void run() throws Exception; }
    static void scenario(String name, Body body) {
        System.out.println("--- scenario: " + name);
        try { body.run(); PASSED.add(name); System.out.println("PASS scenario: " + name); }
        catch (Throwable t) { FAILED.add(name); System.out.println("FAIL scenario: " + name + " -> " + t); t.printStackTrace(System.out); }
    }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true"); System.setProperty(Native950World.SPAWNS_PROPERTY, "true"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.9));
            Native950World w = Native950World.getInstance(); w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-greg-authenticity-"));
            w.execute(() -> { run(w, store); return null; }).get(1800, TimeUnit.SECONDS);
            System.out.println("scenarios passed " + PASSED.size() + ", failed " + FAILED.size() + (FAILED.isEmpty() ? "" : ": " + FAILED));
            if (!FAILED.isEmpty()) { System.out.println("FAIL Native950BGregorovicAuthenticityAcceptance"); System.exit(1); }
            System.out.println("PASS Native950BGregorovicAuthenticityAcceptance: " + checks + " checks, " + PASSED.size() + " scenarios");
            System.exit(0);
        } catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
    }

    static Native950World w; static Native950BossSeamAcceptance.Client a; static Player p;
    static final Native950HeartRoom ROOM = Native950HeartRoom.ALL[3];
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void safe(int n) { for (int i = 0; i < n; i++) { p.setHitpoints(p.getMaxHitpoints()); tick(1); } }

    static void run(Native950World world, Native950SaveStore store) throws Exception {
        w = world;
        Native950BossHooks.preload(); w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0)); w.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(w, "greg-auth", 1, new int[]{29, 31, 43, 47}, ROOM.lobby, content, store, bank);
        p = a.player;
        try {
            for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(p, skill, 99);
            p.getCombatDefinitions().setAutoRetaliate(false);
            scenario("Gregorovic's spawn attack range is 8, then 2 after two autos (Strategies: Overview)", Native950BGregorovicAuthenticityAcceptance::spawnRange);
            scenario("the glaive throw hits the shadow tile and its east, south-east and south tiles (Strategies: Glaive throw)", Native950BGregorovicAuthenticityAcceptance::glaiveArea);
            scenario("an absorbed spirit says its line before it goes (Strategies: Summon spirit; Spirit of mania)", Native950BGregorovicAuthenticityAcceptance::spiritQuote);
            scenario("'I'm so lonely.' while the arena is empty and someone waits in the lobby (Gregorovic, Trivia)", Native950BGregorovicAuthenticityAcceptance::lonely);
            scenario("a spirit of mania speeds up the attack cycle (Spirit of mania)", Native950BGregorovicAuthenticityAcceptance::maniaRate);
            scenario("his poison lasts 18 s, strikes every 10 s and on re-application, with 'You have been poisoned!' (Poison; Gregorovic UH 24 Feb 2020)", Native950BGregorovicAuthenticityAcceptance::poison);
            scenario("Venomblood still negates his poison (wiki Venomblood; regression guard - master's framework poison honoured it, the rewritten 18 s poison must too)", Native950BGregorovicAuthenticityAcceptance::venomblood);
            check(Native950BossHooks.failures().isEmpty(), "no boss hook failures " + Native950BossHooks.failures());
            a.healthy("Gregorovic authenticity");
        } finally { w.releaseForTest(a.session); a.released = true; }
    }

    // ------------------------------------------------------------------ helpers (master APIs only)
    static Native950BossInstances.Session open(boolean hard) {
        if (Native950BossInstances.of(p) != null) Native950BossInstances.leave(p); safe(2);
        Native950BossStatus.freedom(p);
        a.move(ROOM.lobby); safe(2);
        Native950BSysHeartOfGielinor.setCount(p, ROOM.faction, 80);
        Native950BHeartGeneral module = (Native950BHeartGeneral) Native950BossRegistry.module(ROOM.key);
        Native950BossInstances.Settings settings = new Native950BossInstances.Settings(); settings.hardMode = hard;
        Native950BossInstances.Session s = module.create(p, settings);
        check(s != null, "a " + (hard ? "hard" : "normal") + " Gregorovic instance");
        safe(2);
        return s;
    }
    static NPC boss(Native950BossInstances.Session s) {
        for (NPC n : w.nativeNpcs()) { Native950BossBattle b = Native950BossBattle.of(n); if (b != null && b.session() == s && (n.getId() == 22442 || n.getId() == 28184)) return n; }
        throw new AssertionError("no Gregorovic in the instance");
    }
    static Native950BGregorovic.Encounter enc(NPC n) { return (Native950BGregorovic.Encounter) w.nativeCombat().fight(n).encounter(); }
    static WorldTile at(Native950BossInstances.Session s, int x, int y) { return s.instance().tileOf(new WorldTile(x, y, 1)); }
    static boolean said(int fromFrame, String text) {
        byte[] needle = text.getBytes(Charset.forName("windows-1252"));
        for (Native950BossSeamAcceptance.Frame f : a.frames.subList(fromFrame, a.frames.size())) if (f.kind == ServerPacket.NPC_INFO && indexOf(f.body, needle) >= 0) return true;
        return false;
    }
    static int indexOf(byte[] hay, byte[] needle) { outer: for (int i = 0; i + needle.length <= hay.length; i++) { for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer; return i; } return -1; }

    // ------------------------------------------------------------------ scenarios
    static void spawnRange() {
        Native950BossInstances.Session s = open(false);
        NPC n = boss(s); Native950BossFight f = w.nativeCombat().fight(n); Native950BGregorovic.Encounter e = enc(n);
        WorldTile home = new WorldTile(n);
        a.move(at(s, 3299, 7082)); safe(1);
        int d = f.distance(p);
        check(d > 2 && d <= 8, "the player stands " + d + " tiles from the freshly spawned Gregorovic");
        f.setTarget(p); f.setNextAttack(0);
        int steps = e.step; boolean moved = false;
        for (int t = 0; t < 8 && e.step < steps + 2; t++) { p.setHitpoints(p.getMaxHitpoints()); tick(1); if (!n.matches(home)) moved = true; }
        check(e.step >= steps + 2, "Gregorovic attacks twice from his spawn range (" + (e.step - steps) + " attacks)");
        check(!moved, "he does not walk in for those first two autos");
        for (int t = 0; t < 12 && f.distance(p) > 2; t++) { p.setHitpoints(p.getMaxHitpoints()); tick(1); }
        check(f.distance(p) <= 2, "after two autos he closes to range 2 (" + f.distance(p) + ")");
        Native950BossInstances.leave(p); safe(2);
    }

    static void glaiveArea() {
        Native950BossInstances.Session s = open(false);
        NPC n = boss(s); Native950BossFight f = w.nativeCombat().fight(n); Native950BGregorovic.Encounter e = enc(n);
        WorldTile start = at(s, 3292, 7068);
        for (int c = 0; c < 2; c++) {
            boolean southEast = c == 0;
            a.move(start); safe(1); f.setNextAttack(10000);
            e.glaive(f); // scripted .9: every shadow lands on the player's tile +4,+4
            WorldTile shadow = start.transform(4, 4, 0);
            WorldTile stand = shadow.transform(1, southEast ? -1 : 1, 0);
            a.move(stand); f.setNextAttack(10000);
            int before = p.getHitpoints(); boolean hit = false;
            for (int t = 0; t < 6; t++) { int hp = p.getHitpoints(); tick(1); if (p.getHitpoints() < hp) hit = true; }
            if (southEast) check(hit, "standing south-east of the shadow is inside the 2x2 danger zone");
            else check(!hit, "standing north-east of the shadow is outside it (the zone is east, south-east, south)");
            p.setHitpoints(p.getMaxHitpoints());
        }
        Native950BossInstances.leave(p); safe(2);
    }

    static void spiritQuote() {
        Native950BossInstances.Session s = open(false);
        NPC n = boss(s); Native950BossFight f = w.nativeCombat().fight(n); Native950BGregorovic.Encounter e = enc(n);
        a.move(at(s, 3290, 7082)); safe(1); f.setNextAttack(10000);
        e.spirit(f); safe(1);
        NPC spirit = null; for (NPC add : e.adds) if (add.getId() >= 22450 && add.getId() <= 22452) spirit = add;
        check(spirit != null, "a spirit rises from the nearest mask");
        int kind = spirit.getId() - 22450; String[] quotes = {"Hehehahahe.", "Accept the unreal.", "Hatred is power."};
        WorldTile beside = null;
        for (int x = -1; x <= n.getSize() && beside == null; x++) for (int y = -1; y <= n.getSize() && beside == null; y++) {
            if (x >= 0 && x < n.getSize() && y >= 0 && y < n.getSize()) continue;
            WorldTile t = n.transform(x, y, 0); if (Native950BossAreas.floorFree(t, 1)) beside = t;
        }
        s.battle().fight(spirit).teleport(beside);
        int from = a.frames.size(); int buffs = e.buffs[kind];
        for (int t = 0; t < 4; t++) { f.setNextAttack(10000); safe(1); }
        check(e.buffs[kind] == buffs + 1, "the spirit is absorbed (buff " + kind + " = " + e.buffs[kind] + ")");
        check(said(from, quotes[kind]), "the absorbed spirit says \"" + quotes[kind] + "\"");
        Native950BossInstances.leave(p); safe(2);
    }

    static void lonely() {
        Native950BossInstances.Session s = open(false);
        a.move(s.instance().tileOf(ROOM.lobby)); safe(1);
        int from = a.frames.size(); safe(12);
        check(said(from, "I'm so lonely."), "with nobody in the arena Gregorovic says \"I'm so lonely.\"");
        a.move(s.instance().tileOf(ROOM.entry)); safe(2);
        from = a.frames.size(); safe(12);
        check(!said(from, "I'm so lonely."), "once someone entered the arena he stops");
        Native950BossInstances.leave(p); safe(2);
    }

    static void maniaRate() {
        Native950BossInstances.Session s = open(false);
        NPC n = boss(s); Native950BossFight f = w.nativeCombat().fight(n); Native950BGregorovic.Encounter e = enc(n);
        WorldTile beside = null;
        for (int x = -1; x <= n.getSize() && beside == null; x++) for (int y = -1; y <= n.getSize() && beside == null; y++) {
            if (x >= 0 && x < n.getSize() && y >= 0 && y < n.getSize()) continue;
            WorldTile t = n.transform(x, y, 0); if (Native950BossAreas.floorFree(t, 1)) beside = t;
        }
        a.move(beside); safe(1);
        e.buffs[0] = 1; e.step = 0; f.setTarget(p); f.setNextAttack(0);
        List<Long> attacks = new ArrayList<>(); int last = e.step;
        for (int t = 0; t < 14 && attacks.size() < 3; t++) { p.setHitpoints(p.getMaxHitpoints()); tick(1); if (e.step != last) { attacks.add(Native950BossClock.now()); last = e.step; } }
        check(attacks.size() >= 3, "Gregorovic keeps attacking (" + attacks + ")");
        check(attacks.get(1) - attacks.get(0) == 3 && attacks.get(2) - attacks.get(1) == 3, "one absorbed spirit of mania makes his attack cycle 3 ticks instead of 4 " + attacks);
        e.buffs[0] = 0;
        Native950BossInstances.leave(p); safe(2);
    }

    static void poison() {
        Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(0.0));
        try {
            Native950BossInstances.Session s = open(false);
            NPC n = boss(s); Native950BossFight f = w.nativeCombat().fight(n); Native950BGregorovic.Encounter e = enc(n);
            a.move(at(s, 3292, 7068)); safe(1); f.setNextAttack(10000);
            p.setPoisonImmune(0); a.clearSaid();
            int[] lost = new int[40];
            p.setHitpoints(p.getMaxHitpoints());
            int before = p.getHitpoints(); e.poison(f, p); int now0 = before - p.getHitpoints();
            for (int t = 1; t < 40; t++) { int hp = p.getHitpoints(); f.setNextAttack(10000); tick(1); lost[t] = hp - p.getHitpoints(); }
            List<Integer> strikes = new ArrayList<>(); if (now0 > 0 || lost[1] > 0) strikes.add(0); for (int t = 2; t < 40; t++) if (lost[t] > 0) strikes.add(t);
            check(a.said("You have been poisoned!"), "the poisoning sends 'You have been poisoned!'");
            check(!strikes.isEmpty() && strikes.get(0) <= 1, "the poison strikes as it is applied " + strikes);
            check(strikes.size() == 2 && strikes.get(1) >= 16 && strikes.get(1) <= 18, "a second strike 10 seconds later and none after 18 seconds " + strikes);
            Native950BossInstances.leave(p); safe(2);
        } finally { Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.9)); }
    }

    static void venomblood() {
        Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(0.0));
        int slot = -1; com.rs.game.item.Item old = null;
        try {
            Native950BossInstances.Session s = open(false);
            NPC n = boss(s); Native950BossFight f = w.nativeCombat().fight(n); Native950BGregorovic.Encounter e = enc(n);
            a.move(at(s, 3292, 7068)); safe(1); f.setNextAttack(10000);
            com.rs.game.item.Item body = Native950InventionPerksAcceptance.augmented(Native950InventionPerksAcceptance.armourBase(), 0, Native950InventionPerksAcceptance.perk(Native950InventionPerks.VENOMBLOOD, 1));
            slot = Native950EquipmentTypes.resolve(body.getId()).slot; old = p.getEquipment().getItems().get(slot);
            p.getEquipment().getItems().set(slot, body); p.getAppearence().generateAppearenceData();
            Native950ChargePack.close(p); Native950FeatureState.put(p, 8, new Native950ChargePack.Balance(true, Native950ChargePack.START).encode()); // a powered charge pack, as Native950InventionPerksAcceptance.power
            check(Native950InventionCombatPerks.venomblood(p), "the player wears a powered Venomblood perk");
            p.setPoisonImmune(0); a.clearSaid(); p.setHitpoints(p.getMaxHitpoints());
            int before = p.getHitpoints(); e.poison(f, p);
            for (int t = 0; t < 20; t++) { f.setNextAttack(10000); tick(1); }
            check(p.getHitpoints() == before, "Venomblood negates his poison (lost " + (before - p.getHitpoints()) + ")");
            check(!a.said("You have been poisoned!"), "no poisoning message with Venomblood");
            Native950BossInstances.leave(p); safe(2);
        } finally {
            if (slot >= 0) { p.getEquipment().getItems().set(slot, old); p.getAppearence().generateAppearenceData(); }
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.9));
        }
    }
}
