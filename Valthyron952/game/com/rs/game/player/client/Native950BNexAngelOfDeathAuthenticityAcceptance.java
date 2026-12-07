package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH zaros: wire-level authenticity of Nex, Angel of Death against Transcript:Nex, Angel of Death (37116205),
 * Nex, Angel of Death/Strategies (37188148) and the wiki music/buff pages. Real sessions and world ticks, pinned boss random,
 * decoded frames (NPC_INFO forced chat and sequences, PLAYER_INFO spots, MAP_PROJANIM, VORBIS_SPEECH_SOUND, MUSIC,
 * VARBIT_LARGE, MESSAGE_GAME). Only master symbols are referenced (negative control: every scenario fails by name there).
 */
public final class Native950BNexAngelOfDeathAuthenticityAcceptance {
    static int checks;
    static final List<String> failed = new ArrayList<String>();
    static Native950World w; static Native950SaveStore store; static Native950Content content; static NPC banker; static Native950BNexAngelOfDeath m;
    static int clients = 70;

    public static void main(String[] args) throws Exception {
        try {
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            w = Native950World.getInstance(); w.manualTicksForTest(true);
            store = new Native950SaveStore(Files.createTempDirectory("950-aod-auth-"));
            w.execute(() -> { run(); return null; }).get(1200, TimeUnit.SECONDS);
        } catch (Throwable t) { t.printStackTrace(); failed.add("bootstrap: " + t); }
        if (failed.isEmpty()) { System.out.println("PASS Native950BNexAngelOfDeathAuthenticityAcceptance: " + Native950BNexAuthenticityAcceptance.checks + " checks"); System.exit(0); }
        System.out.println("FAIL Native950BNexAngelOfDeathAuthenticityAcceptance: " + failed.size() + " scenario(s) failed: " + failed);
        System.exit(1);
    }

    static void run() throws Exception {
        Native950BossHooks.preload();
        m = (Native950BNexAngelOfDeath) Native950BossRegistry.module("nex-angel-of-death");
        Native950BNexAuthenticityAcceptance.check(m != null, "AoD registered");
        content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        banker = NPC.createNative950Diagnostic(394, new WorldTile(3217, 3257, 0)); w.addAuthoredNpc(banker, null, 0);
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950BNexAuthenticityAcceptance.w = w; Native950BNexAuthenticityAcceptance.store = store; Native950BNexAuthenticityAcceptance.content = content; Native950BNexAuthenticityAcceptance.banker = banker; Native950BNexAuthenticityAcceptance.clients = 70;
        scenario("music: Angel of Death (Prelude) before the fight, Angel of Death once it starts, both unlocked on entry", Native950BNexAngelOfDeathAuthenticityAcceptance::music);
        scenario("arrival line carries its voice 21925", Native950BNexAngelOfDeathAuthenticityAcceptance::arrival);
        scenario("Elemental Lockdown lines are the transcript's, with voices", Native950BNexAngelOfDeathAuthenticityAcceptance::lockdown);
        scenario("shadow orbs line is the transcript's, with voice 21944", Native950BNexAngelOfDeathAuthenticityAcceptance::orbs);
        scenario("a reaver reaching Nex: \"Taste the true power of a blood sacrifice\" with voice 21926", Native950BNexAngelOfDeathAuthenticityAcceptance::reaverSacrifice);
        scenario("phase 2 speech: three ordered lines, the red summon message, then the amalgamation line", Native950BNexAngelOfDeathAuthenticityAcceptance::phaseTwo);
        scenario("phase 3 speech: three ordered lines with voices (21920, 21921, 21924)", Native950BNexAngelOfDeathAuthenticityAcceptance::phaseThree);
        scenario("Smoke Blades line and message", Native950BNexAngelOfDeathAuthenticityAcceptance::smokeBlades);
        scenario("Unstable Smoke line and message", Native950BNexAngelOfDeathAuthenticityAcceptance::unstableSmoke);
        scenario("Icicle Slam lines, messages and the 15 s mobility lock", Native950BNexAngelOfDeathAuthenticityAcceptance::icicleSlam);
        scenario("Mark of the Elements message is the transcript's", Native950BNexAngelOfDeathAuthenticityAcceptance::mark);
        scenario("melee: prayer drain, Enrage buff stack varbit 34871 and the 30 s clear message", Native950BNexAngelOfDeathAuthenticityAcceptance::enrage);
        scenario("magic auto flies as projectile 3371", Native950BNexAngelOfDeathAuthenticityAcceptance::magicProjectile);
        scenario("Praesul open with Combust 35842 and its impact 8170 (cache struct 14938)", Native950BNexAngelOfDeathAuthenticityAcceptance::praesulCombust);
        scenario("attacking Nex behind her crystals: the shield message", Native950BNexAngelOfDeathAuthenticityAcceptance::shield);
        scenario("a Praesul's death prints \"<name>: Master, I have failed you...\"", Native950BNexAngelOfDeathAuthenticityAcceptance::praesulDeath);
        Native950BNexAuthenticityAcceptance.check(Native950BossHooks.failures().isEmpty(), "no isolated boss hook failures " + Native950BossHooks.failures());
    }

    interface Body { void run(Fixture x) throws Exception; }
    static void scenario(String name, Body body) {
        Fixture x = null;
        try { x = new Fixture(); body.run(x); System.out.println("SCENARIO PASS " + name); }
        catch (Throwable t) { failed.add(name); System.out.println("SCENARIO FAIL " + name + ": " + t); t.printStackTrace(System.out); }
        finally { if (x != null) x.close(); }
    }

    static final class Fixture {
        final Native950BossSeamAcceptance.Client a; final Native950AodRun run; final int built;
        Fixture() throws Exception {
            a = Native950BNexAuthenticityAcceptance.client(m.EXIT);
            a.give(20120, 1); built = drain(a);
            Native950BossInstances.Settings s = new Native950BossInstances.Settings(); s.maxPlayers = 50; s.practice = false;
            Native950BossInstances.create(a.player, m.spec, s); tick(4);
            run = m.of(a.player);
            Native950BNexAuthenticityAcceptance.check(run != null && run.energy != null, "a fresh AoD attempt with its flowing energy");
        }
        void start() { run.start(a.player); for (int i = 0; i < 8; i++) { heal(); tick(1); } Native950BNexAuthenticityAcceptance.check(run.nex != null, "Nex arrived"); Native950AodAcceptance.freeze(run); }
        Native950AodEncounter nex() { return run.nex; }
        Native950BossFight f() { return run.nex.fight(); }
        void heal() { a.player.setHitpoints(a.player.getMaxHitpoints()); }
        void place(int x, int y) { a.player.setNextWorldTile(run.tile(x, y)); tick(2); }
        void engage(NPC n) { a.npc(n, 2); tick(2); w.nativeCombat().stop(a.player); }
        void close() {
            try { Native950BossInstances.leave(a.player); tick(2); } catch (Throwable ignored) { }
            try { w.releaseForTest(a.session); a.released = true; } catch (Throwable ignored) { }
        }
    }

    // ------------------------------------------------------------------ scenarios
    static void music(Fixture x) throws Exception {
        List<Native950BossSeamAcceptance.Frame> before = frames(x.a, x.built);
        check(music(before).contains(29154), "MUSIC plays the Prelude archive 29154 in the arena before the fight " + music(before));
        check(said(x,"Angel of Death (Prelude)") && said(x,"You have unlocked the music track: Angel of Death."), "both arena tracks unlock on entry");
        int from = drain(x.a); x.start();
        check(music(frames(x.a, from)).contains(29106), "MUSIC switches to Angel of Death (29106) once the fight starts");
    }

    static void arrival(Fixture x) throws Exception {
        int from = drain(x.a); x.start(); List<Native950BossSeamAcceptance.Frame> fs = frames(x.a, from);
        check(said(fs, "Witness the true power of the elements. The pure power I have wrought into my will.") >= 0, "arrival line");
        check(voices(fs).contains(21925), "arrival voice 21925 " + voices(fs));
    }

    static void lockdown(Fixture x) throws Exception {
        x.start(); int from = drain(x.a);
        x.nex().lockdown(x.f());
        for (int t = 0; t < 14; t++) { x.heal(); tick(1); Native950AodAcceptance.freeze(x.run); }
        List<Native950BossSeamAcceptance.Frame> fs = frames(x.a, from);
        check(said(fs, "The elements, they call to me") >= 0 && voices(fs).contains(21946), "\"The elements, they call to me\" with voice 21946");
        boolean raw = said(fs, "WITNESS THEIR RAW POWER") >= 0 && voices(fs).contains(21949), stones = said(fs, "The stones, they empower me") >= 0 && voices(fs).contains(21948);
        check(raw || stones, "the siphon line is \"WITNESS THEIR RAW POWER\" (21949) or \"The stones, they empower me\" (21948)");
    }

    static void orbs(Fixture x) throws Exception {
        x.start(); int from = drain(x.a); x.nex().orbs(x.f()); tick(1);
        List<Native950BossSeamAcceptance.Frame> fs = frames(x.a, from);
        check(said(fs, "Let the shadow engulf you. Give in to it") >= 0 && voices(fs).contains(21944), "shadow orbs line with voice 21944");
    }

    static void reaverSacrifice(Fixture x) throws Exception {
        x.start(); Native950AodActors.Reaver r = new Native950AodActors.Reaver(x.run); x.run.reavers.add(r);
        x.run.battle.spawn(24009, new WorldTile(2858, 1834, 2), r); tick(1); int from = drain(x.a);
        r.npc.setHitpoints(100); // 1,000 LP left: the shared sacrifice (half of it) cannot kill the lone tester
        r.consume(); tick(1); List<Native950BossSeamAcceptance.Frame> fs = frames(x.a, from);
        check(said(fs, "Taste the true power of a blood sacrifice") >= 0 && voices(fs).contains(21926), "the sacrifice line with voice 21926 " + voices(fs));
    }

    static void phaseTwo(Fixture x) throws Exception {
        x.start(); x.place(2848, 1820); x.engage(x.nex().npc);
        x.nex().npc.setHitpoints(210001); x.a.clearSaid(); int from = drain(x.a);
        w.nativeCombat().abilityHit(x.a.player, x.nex().npc, 100, false, com.rs.game.Hit.HitLook.RANGE_DAMAGE, 1); tick(1); // clamps at 2,100,000
        w.nativeCombat().abilityHit(x.a.player, x.nex().npc, 100, false, com.rs.game.Hit.HitLook.RANGE_DAMAGE, 1); // the next hit opens phase 2
        for (int t = 0; t < 50; t++) { x.heal(); tick(1); Native950AodAcceptance.freeze(x.run); }
        List<Native950BossSeamAcceptance.Frame> fs = frames(x.a, from);
        check(x.nex().phase == 1, "phase 2 began");
        String[] lines = {"You've done well to come this far, but it ends here", "Come forth, my Praesul. Aid me!", "Show these intruders the true meaning of pain!", "Not just I have mastered the elements. Feel the wrath of those who have bent it to their bidding"};
        int last = -1; for (String l : lines) { int at = said(fs, l); check(at > last, "\"" + l + "\" in order (frame " + at + ")"); last = at; }
        check(sequence(voices(fs), 21915, 21917, 21919, 21951), "voices 21915, 21917, 21919, 21951 in order " + voices(fs));
        check(said(x,"Nex begins to summon forth her mages."), "the summon message");
    }

    static void phaseThree(Fixture x) throws Exception {
        x.start(); x.place(2848, 1820); x.engage(x.nex().npc); x.nex().phase = 1;
        x.nex().npc.setHitpoints(180001); int from = drain(x.a);
        w.nativeCombat().abilityHit(x.a.player, x.nex().npc, 100, false, com.rs.game.Hit.HitLook.RANGE_DAMAGE, 1); tick(1);
        w.nativeCombat().abilityHit(x.a.player, x.nex().npc, 100, false, com.rs.game.Hit.HitLook.RANGE_DAMAGE, 1);
        for (int t = 0; t < 45; t++) { x.heal(); tick(1); Native950AodAcceptance.freeze(x.run); }
        List<Native950BossSeamAcceptance.Frame> fs = frames(x.a, from);
        check(x.nex().phase == 2, "phase 3 began");
        String[] lines = {"Understand this, mortals. You know nothing of the power you meddle with", "Feel the uncontrollable nature of it overcome you", "These are the very elements of my creation... This is everything... EVERYTHING!"};
        int last = -1; for (String l : lines) { int at = said(fs, l); check(at > last, "\"" + l + "\" in order (frame " + at + ")"); last = at; }
        check(sequence(voices(fs), 21920, 21921, 21924), "voices 21920, 21921 (duration-proven), 21924 " + voices(fs));
    }

    static void smokeBlades(Fixture x) throws Exception {
        x.start(); x.nex().phase = 2; x.place(2848, 1820); x.a.clearSaid();
        int from = drain(x.a); x.nex().smokeWalls(x.f()); tick(1);
        List<Native950BossSeamAcceptance.Frame> fs = frames(x.a, from);
        check(said(fs, "Feel the smoke flow all around you. LET IT CONSUME YOU") >= 0 && voices(fs).contains(21940), "smoke blades line with voice 21940");
        check(said(x, "Nex begins draw smoke in from the edges of the arena."), "solo smoke-blade message");
    }
    static void unstableSmoke(Fixture x) throws Exception {
        x.start(); x.nex().phase = 2; x.place(2848, 1820); x.a.clearSaid();
        int from = drain(x.a); x.nex().smokePool(x.f()); tick(1); List<Native950BossSeamAcceptance.Frame> fs = frames(x.a, from);
        check(said(fs, "Even I cannot control the element of smoke, let us see if you can") >= 0 && voices(fs).contains(21928), "unstable smoke line with voice 21928");
        check(said(x, "Nex casts a thick black smoke towards the centre of the arena."), "unstable smoke message");
    }
    static void icicleSlam(Fixture x) throws Exception {
        x.start(); x.nex().phase = 2; x.place(2848, 1820); Player p = x.a.player; x.a.clearSaid();
        int from = drain(x.a); x.nex().ice(x.f());
        for (int t = 0; t < 6; t++) { x.heal(); tick(1); Native950AodAcceptance.freeze(x.run); }
        List<Native950BossSeamAcceptance.Frame> fs = frames(x.a, from);
        check(said(fs, "You... Stay...") >= 0 && voices(fs).contains(21932), "\"You... Stay...\" with voice 21932");
        check(said(fs, "DOWN") >= 0 && voices(fs).contains(21937), "\"DOWN\" with voice 21937");
        check(said(x, "Ice begins to form at your feet, locking you in place.") && said(x, "An icicle falls from the ceiling, pinning you in place."), "icicle slam messages");
        check(Native950BossPlayer.abilityRefusal(p, Native950BossPlayer.AbilityClass.MOBILITY) != null, "Surge/Escape/Dive locked after the slam");
    }

    static void mark(Fixture x) throws Exception {
        x.start(); x.nex().phase = 3; x.a.clearSaid(); x.run.mark(); tick(1);
        check(said(x,"Nex has marked you to take the full force of the elements.") && !said(x,"Reach the shield"), "the mark message is the transcript's");
    }

    static void enrage(Fixture x) throws Exception {
        x.start(); Native950BossFight f = x.f(); NPC n = x.nex().npc; Player p = x.a.player;
        p.setNextWorldTile(new WorldTile(n.getX() + 3, n.getY() + 1, n.getPlane())); tick(2);
        check(f.inMelee(p), "the player is in Nex's melee reach");
        p.getPrayer().setPrayerpoints(990); x.a.clearSaid(); random(x, .5); int from = drain(x.a);
        x.nex().auto(f, p); tick(1);
        List<Native950BossSeamAcceptance.Frame> fs = frames(x.a, from);
        check(Native950BossStatus.stacks(p, "aod-enrage") == 1, "one enrage stack");
        check(p.getPrayer().getPrayerpoints() == 970, "the melee hit drained 20 prayer points: " + p.getPrayer().getPrayerpoints());
        check(varbit(fs, 34871) != null && varbit(fs, 34871) == 1, "VARBIT_LARGE 34871 = 1 (the buff bar's stack number)");
        x.a.clearSaid(); from = drain(x.a);
        for (int t = 0; t < 52; t++) { x.heal(); tick(1); Native950AodAcceptance.freeze(x.run); }
        fs = frames(x.a, from);
        check(said(x,"Nex has begun directing her full attention to someone else.."), "the enrage clears after 30 s with its message");
        check(varbit(fs, 34871) != null && varbit(fs, 34871) == 0, "the stack number returns to 0");
    }

    static void magicProjectile(Fixture x) throws Exception {
        x.start(); x.place(2848, 1810); random(x, .5); int from = drain(x.a);
        x.nex().auto(x.f(), x.a.player); tick(1);
        check(Native950BNexAuthenticityAcceptance.proj(frames(x.a, from), 3371) >= 1, "MAP_PROJANIM 3371 for the magic auto");
    }

    static void praesulCombust(Fixture x) throws Exception {
        x.start(); x.place(2840, 1816); random(x, .5); int from = drain(x.a);
        x.run.praesul(2, false);
        for (int t = 0; t < 4; t++) { x.heal(); tick(1); }
        List<Native950BossSeamAcceptance.Frame> fs = frames(x.a, from);
        check(Native950BNexAuthenticityAcceptance.npcAnim(fs, 35842), "Combust plays 35842 (enum 6707 key 14938)");
        check(Native950BNexAuthenticityAcceptance.playerSpot(fs, 8170), "Combust impact 8170 (struct 14729 param 2933) on the target");
    }

    static void shield(Fixture x) throws Exception {
        x.start(); x.place(2848, 1820); x.engage(x.nex().npc); x.nex().phase = 3; x.run.crystalIndex = 0; x.a.clearSaid();
        w.nativeCombat().abilityHit(x.a.player, x.nex().npc, 100, false, com.rs.game.Hit.HitLook.RANGE_DAMAGE, 1); tick(1);
        check(said(x,"Nex is currently being shielded by the crystals contained within the pillars."), "the shield message");
    }

    static void praesulDeath(Fixture x) throws Exception {
        x.start(); x.place(2858, 1816); x.run.praesul(3, false); tick(2);
        Native950AodActors.Praesul umbra = x.run.mages.get(x.run.mages.size() - 1);
        x.a.drain(); x.a.clearSaid(); umbra.npc.setHitpoints(1); x.engage(umbra.npc);
        if (!umbra.dead) w.nativeCombat().abilityHit(x.a.player, umbra.npc, 1000, false, com.rs.game.Hit.HitLook.RANGE_DAMAGE, 1);
        for (int t = 0; t < 4; t++) { x.heal(); tick(1); }
        check(umbra.dead, "Umbra died");
        check(said(x,"Umbra") && said(x,": Master, I have failed you...") && !said(x,"has fallen"), "chat line \"Umbra: Master, I have failed you...\" " + x.a.messages());
    }

    // ------------------------------------------------------------------ helpers
    static void random(Fixture x, double unit) throws Exception {
        java.lang.reflect.Field r = Native950BossBattle.class.getDeclaredField("random"); r.setAccessible(true); r.set(x.run.battle, Native950BossRandom.scripted(unit));
    }
    static int drain(Native950BossSeamAcceptance.Client c) { c.drain(); return c.frames.size(); }
    static List<Native950BossSeamAcceptance.Frame> frames(Native950BossSeamAcceptance.Client c, int from) { return Native950BNexAuthenticityAcceptance.frames(c, from); }
    static int said(List<Native950BossSeamAcceptance.Frame> fs, String text) { return Native950BNexAuthenticityAcceptance.firstSaid(fs, text); }
    static List<Integer> voices(List<Native950BossSeamAcceptance.Frame> fs) { return Native950BNexAuthenticityAcceptance.voices(fs); }
    static boolean sequence(List<Integer> heard, int... ids) { int at = 0; for (int id : heard) if (at < ids.length && id == ids[at]) at++; return at == ids.length; }
    static List<Integer> music(List<Native950BossSeamAcceptance.Frame> fs) {
        List<Integer> out = new ArrayList<Integer>(); for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.MUSIC) out.add(Native950BNexAuthenticityAcceptance.be32(f.body, 0)); return out;
    }
    static Integer varbit(List<Native950BossSeamAcceptance.Frame> fs, int id) {
        Integer v = null;
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.VARBIT_LARGE) { byte[] x = f.body; if (((x[4] & 255) | ((x[5] & 255) << 8)) == id) v = Native950BNexAuthenticityAcceptance.be32(x, 0); }
        return v;
    }
    static boolean said(Fixture x, String text) { x.a.drain(); return x.a.said(text); }
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void check(boolean pass, String text) { Native950BNexAuthenticityAcceptance.check(pass, text); }
}
