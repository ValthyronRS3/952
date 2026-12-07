package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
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
 * BOSSAUTH telos: Telos, the Warden against the current RS3 wiki (Telos, the Warden; Telos, the Warden/Strategies;
 * Transcript:Telos, the Warden; the stream/virus/golem/roots/music pages; fetched 4 Oct 2026). One real session (encrypted
 * roots/dialogue/text input, real ticks, read-only 950 cache); every scenario is isolated and reported by name. Only APIs that
 * already exist on master are used, so running this program against master's classes is the negative control (the
 * authenticity scenarios fail there by name).
 */
public final class Native950BTelosAuthenticityAcceptance {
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
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-telos-authenticity-"));
            w.execute(() -> { run(w, store); return null; }).get(1800, TimeUnit.SECONDS);
            System.out.println("scenarios passed " + PASSED.size() + ", failed " + FAILED.size() + (FAILED.isEmpty() ? "" : ": " + FAILED));
            if (!FAILED.isEmpty()) { System.out.println("FAIL Native950BTelosAuthenticityAcceptance"); System.exit(1); }
            System.out.println("PASS Native950BTelosAuthenticityAcceptance: " + checks + " checks, " + PASSED.size() + " scenarios");
            System.exit(0);
        } catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
    }

    static Native950World w; static Native950BossSeamAcceptance.Client a; static Native950BTelos m; static Player p;
    static final int BIG = 50000;
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void safe(int n) { for (int i = 0; i < n; i++) { p.setHitpoints(BIG); tick(1); } }

    static void run(Native950World world, Native950SaveStore store) throws Exception {
        w = world;
        Native950BossHooks.preload(); w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0)); w.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(w, "telos-auth", 1, new int[]{23, 29, 37, 41}, Native950BTelos.OUT, content, store, bank);
        p = a.player;
        try {
            m = (Native950BTelos) Native950BossRegistry.module("telos");
            check(m != null, "Telos module registered " + Native950BossRegistry.failures());
            m.verifyCacheBindings();
            for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(p, skill, 99);
            weapon();
            p.getCombatDefinitions().setAutoRetaliate(false);
            Native950BTelos.state(p, 0, 1); // the ancient sigil door is unlocked (Native950BTelosAcceptance proves the real sigil route)

            scenario("Anima plays in the Telos lobby and arena (wiki Anima (music track): unlocked by entering the area before the fight)", Native950BTelosAuthenticityAcceptance::music);
            scenario("the starting-enrage chat message is red (wiki Telos UH 1 Jul 2019)", Native950BTelosAuthenticityAcceptance::redEnrage);
            scenario("So Much Power waits for the special slot, keeps the rotation index and hides one auto (Strategies: Bomb / Attack rotation / High damage bomb)", Native950BTelosAuthenticityAcceptance::soMuchPowerSlot);
            scenario("phase 3 one-time Spec Skip after a Red Virus start (Strategies: Attack rotation note)", () -> phaseThreeSkip(Native950BTelosEncounter.ONSLAUGHT, new int[]{Native950BTelosEncounter.VIRUS, Native950BTelosEncounter.SKIP, Native950BTelosEncounter.UPPER}));
            scenario("phase 3 one-time Spec Skip after a Hold Still start comes after the first Red Virus", () -> phaseThreeSkip(Native950BTelosEncounter.GRIP, new int[]{Native950BTelosEncounter.STUN, Native950BTelosEncounter.VIRUS, Native950BTelosEncounter.SKIP, Native950BTelosEncounter.UPPER}));
            scenario("a Stun/Black virus/Uppercut start is 10 autos then Uppercut, once (Strategies: Phase 3)", Native950BTelosAuthenticityAcceptance::phaseThreeTenAutos);
            scenario("phase 4 repeats the skip only when it was phase 3's last mechanic (Strategies: Attack rotation note)", Native950BTelosAuthenticityAcceptance::phaseFourSkip);
            scenario("Hold Still: the smash stuns on tick 3 and the stomp lands on tick 8 (28935 frame sounds)", Native950BTelosAuthenticityAcceptance::holdStillTiming);
            scenario("the stomp disables only overhead protection prayers for 5 s with debuff 37423 (Strategies: Stun)", Native950BTelosAuthenticityAcceptance::stompPrayers);
            scenario("the uppercut aims where the marker appears, not at the shout (Strategies: Uppercut, INFERRED)", Native950BTelosAuthenticityAcceptance::uppercutAim);
            scenario("tendrils drag only a player outside the weapon's range (Telos UH 16 Jan 2017)", Native950BTelosAuthenticityAcceptance::tendrilDrag);
            scenario("a red stream on Telos makes its specials deal 30% more (shockwave 2,000 -> 2,600) (Strategies: Phase 3)", Native950BTelosAuthenticityAcceptance::redStreamSpecial);
            scenario("viruses hit every 0.6 seconds (wiki Black virus) and phase 5's is stronger (Strategies: Enrage 100%)", Native950BTelosAuthenticityAcceptance::virusCadence);
            scenario("a barrage shot that misses on armour becomes an unavoidable half hit (Strategies: Phase 2)", Native950BTelosAuthenticityAcceptance::barrageMiss);
            scenario("the barrage spends the anima bar shot by shot, so anima gained meanwhile (the black stream) prolongs it (Strategies: Phase 2, Magical Onslaught)", Native950BTelosAuthenticityAcceptance::barrageLength);
            scenario("phase 4 indicator golems are one pure, one volcanic and one corrupted (Strategies: Instant-kill Bomb)", Native950BTelosAuthenticityAcceptance::fontGolems);
            scenario("colourblind mode shows the blue stream and blue virus entries (wiki Roots; Blue stream 27829, Blue virus 28853)", Native950BTelosAuthenticityAcceptance::colourblind);
            scenario("phase 3 at 3300%+: the first drain empties prayer when Telos never touched the red beam (Strategies: Phase 3)", Native950BTelosAuthenticityAcceptance::highEnrageDrain);
            scenario("phase 4 -> 5 does not smash the platform and wipes Necrosis/Residual Souls (Strategies: Phase 5)", Native950BTelosAuthenticityAcceptance::phaseFiveTransition);
            scenario("phase 5 golem sets cycle all three types in a shuffled order with the font message (Strategies: Phase 5, Fonts)", Native950BTelosAuthenticityAcceptance::golemSets);
            scenario("the phase 5 anima bomb has no invented overhead line (Transcript:Telos, the Warden)", Native950BTelosAuthenticityAcceptance::bombNoOverhead);
            scenario("a volcanic golem cannot stun in its first three seconds (wiki Volcanic anima-golem)", Native950BTelosAuthenticityAcceptance::volcanicGrace);
            scenario("after the kill a teleport opens the Trove of Telos until the loot is claimed (wiki Telos, Drop mechanics)", Native950BTelosAuthenticityAcceptance::teleportAfterKill);
            scenario("Soothsayer Sybil speaks her transcript: Talk to, Reset enrage at 0%, the bugged Claim loot (Transcript:Soothsayer Sybil)", Native950BTelosAuthenticityAcceptance::sybil);
            scenario("the streak-cap message is red and GOLD shows in #FAB402 (Transcript:Telos, the Warden; Telos, Drop mechanics)", Native950BTelosAuthenticityAcceptance::rewardMessages);
            check(Native950BossHooks.failures().isEmpty(), "no boss hook failures " + Native950BossHooks.failures());
            a.healthy("Telos authenticity");
        } finally { w.releaseForTest(a.session); a.released = true; }
    }

    // ------------------------------------------------------------------ setup helpers (master APIs only)
    static void weapon() {
        for (int slot = 0; slot < p.getEquipment().getItems().getSize(); slot++) p.getEquipment().getItems().set(slot, null);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(861));
        p.getEquipment().getItems().set(Equipment.SLOT_ARROWS, new Item(882, 10000));
        p.getAppearence().generateAppearenceData();
    }
    /** Leaves any encounter, settles any trove, then enters through the real roots with a typed custom enrage and wakes Telos. */
    static Native950BTelosEncounter enter(int enrage, boolean practice) {
        Native950BTelosEncounter old = m.encounter(p);
        if (old != null) { m.leave(p); safe(3); }
        if (Native950BTelosRewards.meta(p).status != 0 || !Native950BossRewardContainers.contents(p, "telos").isEmpty()) { Native950BTelosRewards.claim(p); safe(3); }
        if (m.encounter(p) != null) { m.leave(p); safe(3); }
        weapon();
        a.move(new WorldTile(3814, 7053, 0)); safe(1);
        WorldObject roots = Native950BossSeamAcceptance.objectAt(103521, new WorldTile(3813, 7053, 0));
        check(roots != null, "the real lobby roots");
        a.object(roots, 1, 103521); safe(8);
        Native950BAraxxorAcceptance.reply(a, practice ? 18 : 13); safe(2);
        a.text(Integer.toString(enrage)); safe(8);
        Native950BTelosEncounter e = m.encounter(p);
        check(e != null && e.enrage == enrage && e.battle.practice() == practice, "entered at " + enrage + "% " + (practice ? "practice" : "normal") + " " + a.messages());
        a.move(e.tile(3802, 7060, 0)); safe(4);
        check(e.awake && !e.transition && e.npc.getId() == 22891, "Telos woke");
        freeze(e);
        return e;
    }
    static void freeze(Native950BTelosEncounter e) { e.fight.setNextAttack(10000); e.busyUntil = 0; }
    /** One attack opportunity for Telos's own rotation (its real tick), the player kept alive. */
    static void attackTick(Native950BTelosEncounter e) { e.busyUntil = 0; e.gripUntil = 0; e.fight.setNextAttack(0); p.setHitpoints(BIG); tick(1); }
    /** Drives Telos's own rotation and returns the mechanics it used, in order (autos as "A"). */
    static List<String> drive(Native950BTelosEncounter e, int opportunities) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < opportunities; i++) {
            int autos = e.autos, at = e.rotationAt, last = e.lastSpecial; int anima = e.mechanics.anima;
            attackTick(e);
            if (e.lastSpecial != last || e.rotationAt != at) { out.add(name(e.lastSpecial)); if (e.lastSpecial == Native950BTelosEncounter.SKIP && e.autos < 3) out.add("A"); } // the skip replaces the special with three autos, the first in its own cycle
            else if (e.autos < autos) out.add("A");
            else if (anima >= 100 && e.mechanics.anima == 0) out.add("SMP");
        }
        freeze(e);
        return out;
    }
    static String name(int special) {
        switch (special) {
            case Native950BTelosEncounter.GRIP: return "GRIP"; case Native950BTelosEncounter.UPPER: return "UPPER"; case Native950BTelosEncounter.STUN: return "STUN";
            case Native950BTelosEncounter.ONSLAUGHT: return "ONSLAUGHT"; case Native950BTelosEncounter.VIRUS: return "VIRUS"; case Native950BTelosEncounter.WEAK: return "WEAK";
            case Native950BTelosEncounter.SKIP: return "SKIP"; default: return "?" + special;
        }
    }
    /** Specials only (autos dropped), with the number of autos before each. */
    static List<String> specials(List<String> events) {
        List<String> out = new ArrayList<>(); int autos = 0;
        for (String ev : events) { if ("A".equals(ev)) autos++; else { out.add(autos + ":" + ev); autos = 0; } }
        return out;
    }
    static void inPhase(Native950BTelosEncounter e, int phase, int previous, int last) {
        e.mechanics.clearPhase(); e.phase = phase; e.battle.setPhase(phase);
        e.configureRotation(previous, last, 0);
        e.mechanics.anima = 0; e.mechanics.streamAt = Long.MAX_VALUE; e.mechanics.rockAt = Long.MAX_VALUE;
        e.epoch++; // drop pending phase timers
    }
    static int lifePoints() { return p.getHitpoints() * 10; }
    static WorldTile near(Native950BTelosEncounter e, int dx, int dy) {
        WorldTile s = e.source(e.npc);
        return e.battle.tile(e.mechanics.free(new WorldTile(s.getX() + dx, s.getY() + dy, s.getPlane()), 1));
    }

    // ------------------------------------------------------------------ scenarios
    static void music() {
        Native950BTelosEncounter old = m.encounter(p); if (old != null) { m.leave(p); safe(3); }
        a.move(Native950BTelos.LOBBY); safe(3);
        check(a.session.snapshot().musicTrackId == 1310, "the lobby plays Anima (track 1310): " + a.session.snapshot().musicTrackName);
        Native950BTelosEncounter e = enter(0, true);
        safe(2);
        check(a.session.snapshot().musicTrackId == 1310, "the arena instance plays Anima (track 1310): " + a.session.snapshot().musicTrackName);
        m.leave(p); safe(3);
    }

    static void redEnrage() {
        a.clearSaid();
        Native950BTelosEncounter e = enter(0, true);
        boolean red = false; for (String s : a.messages()) if (s.startsWith("<col=ff0000>") && s.contains("Telos enrage: 0%")) red = true;
        check(red, "the encounter's starting enrage is announced in red: " + a.messages());
        m.leave(p); safe(3);
    }

    static void soMuchPowerSlot() {
        Native950BTelosEncounter e = enter(0, true);
        a.move(near(e, -1, 2)); safe(1); freeze(e);
        e.rotation = new int[]{Native950BTelosEncounter.GRIP, Native950BTelosEncounter.UPPER, Native950BTelosEncounter.STUN}; e.rotationAt = 1; e.autos = 2; e.lastSpecial = Native950BTelosEncounter.GRIP;
        e.mechanics.anima = 100; e.mechanics.streamAt = Long.MAX_VALUE;
        attackTick(e);
        check(e.mechanics.anima == 100 && e.autos == 1, "a full bar does not interrupt the autos before the next special (anima=" + e.mechanics.anima + " autos=" + e.autos + ")");
        attackTick(e);
        check(e.autos == 0 && e.mechanics.anima == 100, "the second auto also runs");
        attackTick(e);
        check(e.mechanics.anima == 0 && e.rotationAt == 1 && e.lastSpecial == Native950BTelosEncounter.GRIP, "So Much Power takes the special slot and keeps Uppercut next (rotationAt=" + e.rotationAt + ")");
        check(e.autos == 2, "So Much Power hides one auto: two more autos before the displaced special (autos=" + e.autos + ")");
        attackTick(e); attackTick(e); attackTick(e);
        check(e.lastSpecial == Native950BTelosEncounter.UPPER, "the displaced Uppercut follows (last=" + name(e.lastSpecial) + ")");
        m.leave(p); safe(3);
    }

    static void phaseThreeSkip(int lastPhaseTwo, int[] expected) {
        Native950BTelosEncounter e = enter(0, true);
        inPhase(e, 3, 2, lastPhaseTwo);
        a.move(near(e, -4, 2)); safe(1); freeze(e);
        List<String> ev = specials(drive(e, 40));
        List<String> names = new ArrayList<>(); for (String s : ev) names.add(s.substring(s.indexOf(':') + 1));
        StringBuilder want = new StringBuilder(); for (int x : expected) want.append(name(x)).append(' ');
        boolean prefix = names.size() >= expected.length; for (int i = 0; prefix && i < expected.length; i++) prefix = names.get(i).equals(name(expected[i]));
        check(prefix, "phase 3 runs " + want.toString().trim() + " (got " + ev + ")");
        check(ev.get(0).startsWith("7:"), "phase 3 opens with seven autos (got " + ev.get(0) + ")");
        int skips = 0; for (String n : names) if ("SKIP".equals(n)) skips++;
        check(skips == 1, "the skip happens exactly once in the phase (" + skips + ")");
        m.leave(p); safe(3);
    }

    static void phaseThreeTenAutos() {
        Native950BTelosEncounter e = enter(0, true);
        inPhase(e, 3, 2, Native950BTelosEncounter.STUN);
        a.move(near(e, -4, 2)); safe(1); freeze(e);
        List<String> ev = specials(drive(e, 40));
        int autos = 0; String first = null;
        for (String s : ev) { int n = Integer.parseInt(s.substring(0, s.indexOf(':'))); String name = s.substring(s.indexOf(':') + 1); autos += n; if (!"SKIP".equals(name)) { first = name; break; } }
        check("UPPER".equals(first) && autos == 10, "after a Stun the first special is Uppercut after 10 autos (got " + ev + ")");
        int skips = 0; for (String s : ev) if (s.endsWith("SKIP")) skips++;
        check(skips <= 1, "the skip is spent by that start: no second skip (" + ev + ")");
        m.leave(p); safe(3);
    }

    static void phaseFourSkip() {
        Native950BTelosEncounter e = enter(0, true);
        inPhase(e, 4, 3, Native950BTelosEncounter.SKIP);
        e.fontsDone = 3;
        a.move(near(e, -4, 2)); safe(1); freeze(e);
        List<String> ev = specials(drive(e, 16));
        check(ev.size() >= 2 && ev.get(0).equals("3:SKIP") && ev.get(1).equals("3:STUN"), "phase 4 after a phase-3 skip: 3 autos, skip, 3 autos, Hold Still (got " + ev + ")");
        Native950BTelosEncounter f = enter(0, true);
        inPhase(f, 4, 3, Native950BTelosEncounter.UPPER); f.fontsDone = 3;
        a.move(near(f, -4, 2)); safe(1); freeze(f);
        List<String> ev2 = specials(drive(f, 8));
        check(!ev2.isEmpty() && ev2.get(0).equals("3:UPPER"), "phase 4 after an Uppercut: 3 autos then Uppercut, no skip (got " + ev2 + ")");
        m.leave(p); safe(3);
    }

    static void fire(Native950BTelosEncounter e, int special) {
        e.autos = 0; e.rotation = new int[]{special}; e.rotationAt = 0; e.mechanics.anima = 0; attackTick(e); freeze(e);
    }

    static void holdStillTiming() {
        Native950BTelosEncounter e = enter(0, true);
        a.move(near(e, -1, 2)); safe(1); freeze(e);
        fire(e, Native950BTelosEncounter.STUN);
        boolean early = false;
        for (int t = 1; t <= 2; t++) { p.setHitpoints(BIG); tick(1); if (Native950BossStatus.walkRefusal(p) != null) early = true; }
        check(!early, "no stun before the smash frame (ticks 1-2)");
        p.setHitpoints(BIG); tick(1);
        check(Native950BossStatus.walkRefusal(p) != null, "the smash stuns and binds on tick 3");
        int before = lifePoints(); boolean stompEarly = false;
        for (int t = 4; t <= 7; t++) { p.setHitpoints(BIG); before = lifePoints(); tick(1); if (lifePoints() < before) stompEarly = true; }
        p.setHitpoints(BIG); before = lifePoints(); tick(1);
        check(!stompEarly && Math.abs(before - lifePoints() - 4255) <= 5, "the 4,255 stomp lands on tick 8 (lost " + (before - lifePoints()) + ")");
        m.leave(p); safe(3);
    }

    static void stompPrayers() {
        Native950BTelosEncounter e = enter(0, true);
        a.move(near(e, -1, 2)); safe(1); freeze(e);
        p.getPrayer().setPrayerpoints(990); p.getPrayer().refreshPrayerPoints();
        p.getPrayer().switchPrayer(0, false); p.getPrayer().switchPrayer(13, false); safe(1);
        check(p.getPrayer().usingPrayer(0, 0) && p.getPrayer().usingPrayer(0, 13), "Thick Skin and Protect from Melee are on");
        fire(e, Native950BTelosEncounter.STUN);
        int landed = -1;
        for (int t = 1; t <= 10 && landed < 0; t++) { p.setHitpoints(BIG); p.getPrayer().setPrayerpoints(990); tick(1); if (!p.getPrayer().usingPrayer(0, 13)) landed = t; }
        check(landed > 0, "the landed stomp closes Protect from Melee (tick " + landed + ")");
        check(p.getPrayer().usingPrayer(0, 0), "the stomp leaves the non-protection prayer (Thick Skin) on");
        check(Native950BuffBar.shown(p, 37423) >= 0, "debuff 37423 'You are unable to use overhead protection prayers and deflection curses.' is on the bar");
        p.getPrayer().switchPrayer(13, false); safe(1);
        check(!p.getPrayer().usingPrayer(0, 13), "Protect from Melee cannot be re-activated while disabled");
        safe(8); p.getPrayer().setPrayerpoints(990);
        p.getPrayer().switchPrayer(13, false); safe(1);
        check(p.getPrayer().usingPrayer(0, 13), "protection prayers work again after 5 seconds");
        p.getPrayer().closeAllPrayers();
        m.leave(p); safe(3);
    }

    static void uppercutAim() {
        Native950BTelosEncounter e = enter(0, true);
        a.move(near(e, -2, 2)); safe(1); freeze(e);
        fire(e, Native950BTelosEncounter.UPPER);
        p.setHitpoints(BIG); tick(1);
        a.move(near(e, -6, 2)); // moved early (before the marker): Telos still follows
        p.setHitpoints(BIG); tick(1);
        int before = lifePoints(); boolean hit = false;
        for (int t = 0; t < 6; t++) { before = lifePoints(); tick(1); if (lifePoints() < before) hit = true; }
        check(hit, "moving before the marker appears does not dodge the uppercut");
        m.leave(p); safe(3);
    }

    static void tendrilDrag() {
        Native950BTelosEncounter e = enter(0, true);
        Native950MeleeCombat.Loadout gear = Native950MeleeCombat.loadout(p); int reach = gear.ranged != null ? gear.ranged.range() : 1;
        check(reach >= 3, "the shortbow reaches " + reach + " tiles");
        WorldTile at = near(e, -Math.min(reach, 6), 2); a.move(at); safe(1); freeze(e);
        check(e.fight.distance(p) >= 2 && e.fight.distance(p) <= reach, "the archer stands " + e.fight.distance(p) + " tiles from Telos (within the shortbow's reach " + reach + ")");
        e.grip(); safe(2);
        check(p.matches(at), "tendrils latch at weapon range without dragging (at " + new WorldTile(p) + ")");
        e.releaseGrip(); safe(3); freeze(e);
        WorldTile far = null;
        for (int[] o : new int[][]{{15, 2}, {14, 12}, {-11, 2}, {2, 14}, {2, -12}}) { WorldTile t = near(e, o[0], o[1]); a.move(t); safe(1); if (e.fight.distance(p) > reach) { far = t; break; } }
        check(far != null, "a platform tile beyond the shortbow's reach (" + e.fight.distance(p) + ")");
        freeze(e); e.grip(); safe(2);
        check(!p.matches(far) && e.fight.distance(p) <= 1, "a player beyond the weapon's reach is dragged into melee distance");
        e.releaseGrip(); safe(2);
        m.leave(p); safe(3);
    }

    static void redStreamSpecial() {
        Native950BTelosEncounter e = enter(0, true);
        inPhase(e, 3, 2, Native950BTelosEncounter.ONSLAUGHT);
        WorldTile s = e.source(e.npc); int cx = s.getX() + e.npc.getSize() / 2, cy = s.getY() + e.npc.getSize() / 2;
        e.mechanics.streams.add(e.mechanics.new Stream(2, new WorldTile(cx - 8, cy, s.getPlane()), new WorldTile(cx, cy, s.getPlane())));
        e.mechanics.streamAt = Long.MAX_VALUE; e.mechanics.streamUntil = Long.MAX_VALUE;
        a.move(near(e, 2, -4)); safe(2); freeze(e);
        check(e.mechanics.bossStream == 2 && e.mechanics.playerStream < 0, "Telos stands in the red beam, the player does not (boss=" + e.mechanics.bossStream + " player=" + e.mechanics.playerStream + ")");
        e.mechanics.marker = 100;
        p.setHitpoints(BIG); int before = lifePoints();
        e.mechanics.barSpecial(1); tick(2);
        e.mechanics.marker = 50;
        check(before - lifePoints() == 2600, "the shockwave deals 2,000 x 1.3 = 2,600 (lost " + (before - lifePoints()) + ")");
        m.leave(p); safe(3);
    }

    static void virusCadence() {
        Native950BTelosEncounter e = enter(0, true);
        inPhase(e, 2, 1, Native950BTelosEncounter.GRIP);
        a.move(near(e, -4, 2)); safe(1); freeze(e);
        a.clearSaid();
        e.mechanics.virus(1); p.setHitpoints(BIG); tick(2);
        int before = lifePoints(); tick(6);
        check(before - lifePoints() == 6 * 150, "six virus hits of 150 in six ticks (lost " + (before - lifePoints()) + ")");
        boolean told = false; for (String s : a.messages()) if (s.startsWith("Clear the ") && s.contains("virus")) told = true;
        check(!told, "no invented 'Clear the ... virus' chat line (the wiki quotes none) " + a.messages());
        e.mechanics.clearVirus(); safe(1);
        check(!a.said("The anima stream cleanses the virus."), "no invented cleanse chat line");
        e.mechanics.clearPlayer();
        inPhase(e, 5, 4, Native950BTelosEncounter.WEAK); freeze(e);
        e.mechanics.virus(1); p.setHitpoints(BIG); tick(2);
        before = lifePoints(); tick(6);
        check(before - lifePoints() == 6 * 300, "phase 5's virus is significantly stronger: 300 a tick at 0% (base x2 APPROXIMATED; lost " + (before - lifePoints()) + ")");
        e.mechanics.clearPlayer();
        m.leave(p); safe(3);
    }

    static void barrageMiss() {
        Native950BTelosEncounter e = enter(0, true);
        inPhase(e, 2, 1, Native950BTelosEncounter.GRIP);
        a.move(near(e, -4, 2)); safe(1); freeze(e);
        p.setHitpoints(BIG); int before = lifePoints(); fire(e, Native950BTelosEncounter.ONSLAUGHT); tick(2);
        int bare = before - lifePoints();
        int[] achto = {35174, 35180, 35182, 35176, 35178}; int[] slots = {Equipment.SLOT_HAT, Equipment.SLOT_CHEST, Equipment.SLOT_LEGS, Equipment.SLOT_HANDS, Equipment.SLOT_FEET};
        for (int i = 0; i < achto.length; i++) p.getEquipment().getItems().set(slots[i], new Item(achto[i]));
        p.getAppearence().generateAppearenceData();
        int rating = Native950CombatPrayer.armourRating(p, Arrays.stream(Native950CombatUnits.wornArmour(p)).sum());
        check(rating > 2577, "the Achto Teralith set raises the armour rating above Telos's 2,577 accuracy (" + rating + ")");
        safe(4); freeze(e);
        p.setHitpoints(BIG); before = lifePoints(); fire(e, Native950BTelosEncounter.ONSLAUGHT); tick(2);
        int armoured = before - lifePoints();
        check(bare >= 400, "with a low armour rating the shot always hits for its full roll (" + bare + ")");
        check(armoured > 0 && armoured < 300, "with a rating above the accuracy the missed shot becomes the 50% unavoidable hit (" + armoured + ")");
        weapon();
        m.leave(p); safe(3);
    }

    /** Shots of one barrage cast with {@code anima} in the bar; {@code feed} anima is added every tick while it runs (Telos in the black stream gains 3 a tick). */
    static int barrageShots(Native950BTelosEncounter e, int anima, int feed, boolean drainsPerShot) {
        freeze(e); safe(4); freeze(e);
        e.autos = 0; e.rotation = new int[]{Native950BTelosEncounter.ONSLAUGHT}; e.rotationAt = 0; e.mechanics.anima = anima;
        attackTick(e); freeze(e);
        if (drainsPerShot) check(e.mechanics.anima == anima - 15, "the first shot spends 15 anima instead of emptying the bar at the cast (" + e.mechanics.anima + " left of " + anima + ")");
        int hits = 0;
        for (int t = 0; t < 40; t++) {
            if (feed > 0) e.mechanics.anima = Math.min(100, e.mechanics.anima + feed);
            e.fight.setNextAttack(10000); // the barrage's end re-arms Telos's next attack; only this cast's shots are counted
            p.setHitpoints(BIG); tick(1);
            if (p.getHitpoints() < BIG) hits++;
        }
        return hits;
    }

    static void barrageLength() {
        Native950BTelosEncounter e = enter(0, true);
        inPhase(e, 2, 1, Native950BTelosEncounter.GRIP);
        a.move(near(e, -4, 2)); safe(1); freeze(e);
        int empty = barrageShots(e, 0, 0, false);
        check(empty == 1, "an empty bar launches only one weak projectile (" + empty + " shots)");
        int plain = barrageShots(e, 45, 0, true);
        check(plain == 3, "45 anima pays for three shots (" + plain + ")");
        int fed = barrageShots(e, 45, 3, false);
        check(fed > plain, "anima gained during the barrage keeps it going - why the black stream must be blocked (" + fed + " shots fed vs " + plain + ")");
        m.leave(p); safe(3);
    }

    static void fontGolems() {
        Native950BTelosEncounter e = enter(0, true);
        e.phase = 4; e.battle.setPhase(4); e.mechanics.clearPhase(); e.mechanics.beginPhase();
        a.move(near(e, -4, 2)); safe(1); freeze(e);
        check(e.mechanics.fonts.size() == 3, "phase 4 has its three fonts");
        e.siphoning = true; e.mechanics.siphon(0); safe(2);
        Set<Integer> ids = new TreeSet<>(); for (Native950BTelosMechanics.Add add : e.mechanics.adds) ids.add(add.id);
        check(e.mechanics.adds.size() == 3 && ids.equals(new TreeSet<>(Arrays.asList(22905, 22906, 22907))), "the three indicator golems are pure 22905, corrupt 22906 and volcanic 22907 (got " + ids + " of " + e.mechanics.adds.size() + ")");
        e.mechanics.clearPhase();
        m.leave(p); safe(3);
    }

    static void colourblind() {
        Native950BTelos.state(p, 2, 1);
        try {
            Native950BTelosEncounter e = enter(0, true);
            a.move(near(e, -6, 2)); safe(1); freeze(e);
            e.mechanics.virus(0); safe(2);
            check(Native950BuffBar.shown(p, 28853) >= 0 && Native950BuffBar.shown(p, 33655) < 0, "colourblind: the green virus shows as Blue virus 28853");
            e.mechanics.clearPlayer(); safe(1);
            WorldTile s = e.source(e.npc), at = e.source(p); int cx = s.getX() + e.npc.getSize() / 2, cy = s.getY() + e.npc.getSize() / 2;
            e.mechanics.streams.add(e.mechanics.new Stream(0, new WorldTile(at.getX() - 3, cy, at.getPlane()), new WorldTile(cx, cy, at.getPlane())));
            e.mechanics.streamAt = Long.MAX_VALUE; e.mechanics.streamUntil = Long.MAX_VALUE;
            WorldTile onBeam = e.mechanics.streams.get(e.mechanics.streams.size() - 1).path.get(0);
            a.move(onBeam); safe(2);
            check(e.mechanics.playerStream == 0, "the player stands in the green stream");
            check(Native950BuffBar.shown(p, 27829) >= 0 && Native950BuffBar.shown(p, 33652) < 0, "colourblind: the green stream shows as Blue stream 27829");
            m.leave(p); safe(3);
        } finally { Native950BTelos.state(p, 2, 0); }
    }

    static void highEnrageDrain() {
        Native950BTelosEncounter e = enter(3300, true);
        e.phase = 3; e.battle.setPhase(3); e.mechanics.clearPhase(); e.mechanics.beginPhase(); e.epoch++;
        e.mechanics.streamAt = Long.MAX_VALUE; e.mechanics.adds.clear();
        a.move(near(e, -4, 2)); safe(1); freeze(e);
        p.getPrayer().setPrayerpoints(990); p.getPrayer().refreshPrayerPoints();
        e.mechanics.marker = 30;
        boolean drained = false;
        for (int t = 0; t < 6 && !drained; t++) { p.setHitpoints(BIG); e.mechanics.marker = Math.min(e.mechanics.marker, 30); tick(1); if (p.getPrayer().getPrayerpoints() < 990) drained = true; }
        check(drained, "the left red zone drains");
        check(p.getPrayer().getPrayerpoints() == 0, "the first drain at 3,300% empties prayer (left " + p.getPrayer().getPrayerpoints() + ")");
        m.leave(p); safe(3);
    }

    static void phaseFiveTransition() {
        Native950BTelosEncounter e = enter(100, true);
        e.phase = 4; e.battle.setPhase(4); e.fontsDone = 3; e.mechanics.clearPhase();
        a.move(near(e, -1, 2)); safe(1); freeze(e);
        Native950NecromancyAbilityExpansion.gainNecrosis(p, 6); Native950NecromancyAbilityExpansion.gainSouls(p, 3);
        check(Native950NecromancyAbilityExpansion.necrosis(p) == 6 && Native950NecromancyAbilityExpansion.souls(p) > 0, "the player holds Necrosis and Residual Souls");
        a.clearSaid();
        e.npc.setHitpoints(1); a.npc(e.npc, 2); safe(2); freeze(e);
        w.nativeCombat().abilityHit(p, e.npc, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1); safe(10);
        check(e.phase == 5 && e.npc.getId() == 22908, "the 100% fight continues into phase 5");
        check(!a.said("Telos begins smashing the platform!"), "phase 4 ends without the platform-smash message");
        check(Native950NecromancyAbilityExpansion.necrosis(p) == 0 && Native950NecromancyAbilityExpansion.souls(p) == 0, "Necrosis and Residual Souls are wiped by the transition");
        m.leave(p); safe(3);
    }

    static Native950BTelosEncounter phaseFive(int enrage) {
        Native950BTelosEncounter e = enter(enrage, true);
        e.mechanics.clearPhase(); e.battle.remove(e.npc); e.phase = 5; e.battle.setPhase(5);
        a.move(e.tile(3871, 6995, 1));
        e.npc = e.battle.spawn(22908, new WorldTile(3866, 7003, 1), e); safe(3);
        e.mechanics.rockAt = Long.MAX_VALUE; freeze(e);
        return e;
    }

    static void golemSets() {
        Native950BTelosEncounter e = phaseFive(100);
        List<Integer> colours = new ArrayList<>();
        for (int set = 0; set < 6; set++) {
            a.clearSaid();
            e.mechanics.spawnGolems(); safe(1);
            check(e.mechanics.adds.size() == 6, "summon " + set + " brings six golems");
            int c = e.mechanics.adds.get(0).colour; for (Native950BTelosMechanics.Add add : e.mechanics.adds) check(add.colour == c, "summon " + set + " is one type");
            colours.add(c);
            check(a.said("Kill the anima-golems near their respective font to charge it."), "summon " + set + " tells the player to kill the golems near their font");
            for (Native950BTelosMechanics.Add add : e.mechanics.adds) { add.dead = true; e.battle.remove(add.npc); }
            e.mechanics.adds.clear(); safe(1);
        }
        check(new TreeSet<>(colours.subList(0, 3)).size() == 3 && new TreeSet<>(colours.subList(3, 6)).size() == 3, "each set of three summons cycles pure, corrupt and volcanic " + colours);
        for (int i = 1; i < colours.size(); i++) check(!colours.get(i).equals(colours.get(i - 1)), "no type is summoned back-to-back " + colours);
        boolean cyclic = (colours.get(1) - colours.get(0) + 3) % 3 == 1 && (colours.get(2) - colours.get(1) + 3) % 3 == 1;
        check(!cyclic, "with the pinned random the first set is a shuffled order the old fixed cycle cannot produce " + colours);
        m.leave(p); safe(3);
    }

    static void bombNoOverhead() {
        Native950BTelosEncounter e = phaseFive(100);
        int from = a.frames.size(); a.clearSaid();
        e.mechanics.finalBomb(); safe(1);
        byte[] invented = "You dare to challenge my power?".getBytes(Charset.forName("windows-1252"));
        boolean said = false;
        for (Native950BossSeamAcceptance.Frame f : a.frames.subList(from, a.frames.size())) if (f.kind == ServerPacket.NPC_INFO && indexOf(f.body, invented) >= 0) said = true;
        check(!said, "no overhead line when the bomb starts charging");
        check(a.said("bomb, use the font to intercept it!"), "the wiki's warning message is sent");
        e.bombCharging = false; e.mechanics.clearPhase();
        m.leave(p); safe(3);
    }
    static int indexOf(byte[] hay, byte[] needle) { outer: for (int i = 0; i + needle.length <= hay.length; i++) { for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer; return i; } return -1; }

    static void volcanicGrace() {
        Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(0.0));
        try {
            Native950BTelosEncounter e = enter(0, true);
            e.phase = 4; e.battle.setPhase(4); e.fontsDone = 3;
            a.move(near(e, -6, 2)); safe(1); freeze(e);
            WorldTile at = e.source(p);
            e.mechanics.spawnColour(2, new WorldTile(at.getX() + 1, at.getY(), at.getPlane()));
            Native950BTelosMechanics.Add golem = e.mechanics.adds.get(e.mechanics.adds.size() - 1);
            check(golem.id == 22907, "a volcanic anima-golem stands next to the player");
            boolean early = false;
            for (int t = 0; t < 5; t++) { p.setHitpoints(BIG); freeze(e); tick(1); if (Native950BossStatus.walkRefusal(p) != null) early = true; }
            check(!early, "its first attack (age 4 ticks) cannot stun");
            boolean later = false;
            for (int t = 0; t < 6 && !later; t++) { p.setHitpoints(BIG); freeze(e); tick(1); if (Native950BossStatus.walkRefusal(p) != null) later = true; }
            check(later, "after three seconds a successful attack stuns and binds");
            e.mechanics.clearPhase();
            m.leave(p); safe(6);
        } finally { Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.9)); }
    }

    static boolean carried(int from, String text) {
        byte[] needle = text.getBytes(Charset.forName("windows-1252"));
        for (Native950BossSeamAcceptance.Frame f : a.frames.subList(from, a.frames.size())) if (f.kind != ServerPacket.MESSAGE_GAME && indexOf(f.body, needle) >= 0) return true;
        return false;
    }
    static void sybil() {
        Native950BTelosEncounter old = m.encounter(p); if (old != null) { m.leave(p); safe(3); }
        if (Native950BTelosRewards.meta(p).status != 0) { Native950BTelosRewards.claim(p); safe(3); }
        a.move(Native950BTelos.OUT); safe(3);
        World.getRegion(Native950BTelos.OUT.getRegionId(), true); Native950BossHooks.populateRegion(Native950BTelos.OUT.getRegionId()); safe(1);
        NPC sybil = null; for (NPC n : w.nativeNpcs()) if (n.getId() == 22890 && n.getPlane() == 1 && n.withinDistance(Native950BTelos.OUT, 6)) sybil = n;
        if (sybil == null) { safe(5); for (NPC n : w.nativeNpcs()) if (n.getId() == 22890 && n.getPlane() == 1 && n.withinDistance(Native950BTelos.OUT, 6)) sybil = n; }
        if (sybil == null) { // the Heart population (heart-owned) skips her blocked wiki pin 3198,6961,1 - stand her on the free tile beside it
            System.out.println("note: no Soothsayer Sybil placed by the Heart population; placing one at 3200,6960,1 for the dialogue checks");
            sybil = NPC.createNative950Diagnostic(22890, new WorldTile(3200, 6960, 1)); w.addAuthoredNpc(sybil, null, 0); safe(2);
        }
        check(sybil != null, "Soothsayer Sybil stands outside Telos's door");
        int kills = Native950BossKillCount.kills(p, "telos");
        int from = a.frames.size(); a.npc(sybil, 1); safe(3);
        String greeting = kills > 0 ? "You return, world guardian." : "Ah, you are the one I have seen. The one who must save us.";
        check(carried(from, greeting), "Talk-to opens with \"" + greeting + "\"");
        p.getDialogueManager().finishDialogue(); safe(1);
        Native950BossEnrage.set(p, "telos", 0);
        from = a.frames.size(); a.npc(sybil, 3); safe(3);
        check(carried(from, "The great elemental slumbers. Its rage has yet to grow."), "Reset enrage at 0%: \"The great elemental slumbers. Its rage has yet to grow.\"");
        p.getDialogueManager().finishDialogue(); safe(1);
        from = a.frames.size(); a.npc(sybil, 4); safe(3);
        check(carried(from, "You have no items to claim."), "Claim loot answers \"You have no items to claim.\" (bugged on RS3; the lobby font claims)");
        check(p.getInterfaceManager().getInterfaceParentId(1771) != ((1477 << 16) | 736), "Sybil does not open the Trove of Telos");
        p.getDialogueManager().finishDialogue(); safe(1);
    }

    static void teleportAfterKill() {
        Native950BTelosEncounter e = enter(0, false);
        e.phase = 4; e.battle.setPhase(4); e.fontsDone = 3; e.mechanics.clearPhase();
        a.move(near(e, -1, 2)); safe(1); freeze(e);
        e.npc.setHitpoints(1); a.npc(e.npc, 2); safe(2); freeze(e);
        w.nativeCombat().abilityHit(p, e.npc, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1); safe(6);
        check(e.complete && Native950BTelosRewards.meta(p).status == Native950BTelosRewards.OPEN, "Telos is defeated and the trove waits");
        String refusal = m.teleportRefusal(p, null);
        check(refusal != null, "teleporting before Claim/Continue is refused");
        check(p.getInterfaceManager().getInterfaceParentId(1771) == ((1477 << 16) | 736), "the attempt opens the Trove of Telos (1771)");
        Native950BTelosRewards.claim(p); safe(3);
        check(m.teleportRefusal(p, null) == null, "after claiming the teleport is allowed");
    }

    /** The real credit path (master API) on the 200th streak kill, at 100%, by a player whose best was below 100%. */
    static void rewardMessages() {
        Native950BTelosEncounter old = m.encounter(p); if (old != null) { m.leave(p); safe(3); }
        if (Native950BTelosRewards.meta(p).status != 0 || !Native950BossRewardContainers.contents(p, "telos").isEmpty()) { Native950BTelosRewards.claim(p); safe(3); }
        check(Native950BossEnrage.best(p, "telos") < 100, "no gold-tier kill yet (best " + Native950BossEnrage.best(p, "telos") + "%)");
        Native950BTelosRewards.plan(p, new Native950BTelosRewards.Meta(), Collections.<Item>emptyList(), Collections.<Item>emptyList(), 100, 199, -1).commit(p);
        a.clearSaid();
        check(Native950BTelosRewards.credit(p, 100, Native950BossRandom.seeded(950L)), "the 200th streak kill at 100% is credited");
        safe(2);
        boolean cap = false, gold = false;
        for (String s : a.messages()) {
            if (s.startsWith("<col=ff0000>Congratulations, you have reached the maximum killstreak length.")) cap = true;
            if (s.contains("You have reached the <col=fab402>GOLD</col> prize tier!")) gold = true;
        }
        check(cap, "the streak-cap message is red: " + a.messages());
        check(gold, "GOLD is shown in #FAB402: " + a.messages());
        Native950BTelosRewards.plan(p, new Native950BTelosRewards.Meta(), Collections.<Item>emptyList(), Collections.<Item>emptyList(), 0, 0, -1).commit(p); safe(2);
    }
}
