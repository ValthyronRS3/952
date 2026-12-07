package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH elite (4 Oct 2026): The Shadow Reef authenticity checks against the current RS3 wiki - the Ambassador first
 * (The Shadow Reef/Strategies rev 37195067, Transcript:The Ambassador rev 36177739), then Taraket (Transcript rev 36048699),
 * the Crassian Leviathan (Strategies) and Seiryu after the fight (Transcript:Seiryu the Azure Serpent rev 36577426).
 * Real encrypted entry and runs, isolated scenarios; compiles against master's API (negative control on out/base).
 */
public final class Native950BTheShadowReefAuthenticityAcceptance {
    static int checks;
    static final List<String> passed = new ArrayList<>(), failed = new ArrayList<>();
    static Native950World world;
    static Native950BossSeamAcceptance.Client a;

    interface Body { void run() throws Exception; }
    static void scenario(String name, Body body) {
        try { body.run(); passed.add(name); System.out.println("SCENARIO PASS " + name); }
        catch (Throwable t) { failed.add(name); System.out.println("SCENARIO FAIL " + name + ": " + t); t.printStackTrace(System.out); }
    }
    static void check(boolean yes, String why) { if (!yes) throw new AssertionError(why); System.out.println("ok " + (++checks) + " " + why); }
    static void raw(int n) { Native950BossSeamAcceptance.tick(n); }
    static void tick(int n) { Native950AchievementReefMasteryAcceptance.tick(n); }
    static String chat(String name, String colour, String text) { return "<col=" + colour + ">" + name + ":</col> <col=99ff99>" + text + "</col>"; }
    static String amb(String text) { return chat("The Ambassador", "4286f4", text); }
    static String tar(String text) { return chat("Taraket the Necromancer", "4286f4", text); }
    static boolean overhead(Native950BossSeamAcceptance.Client c, int from, String text) {
        for (int i = from; i < c.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = c.frames.get(i);
            if (f.kind == ServerPacket.NPC_INFO && new String(f.body, StandardCharsets.ISO_8859_1).contains(text)) return true;
        }
        return false;
    }
    static Native950ShadowReefBoss start(int index) { a.clearSaid(); return Native950AchievementReefMasteryAcceptance.start(index, false, false); }
    /** The archive of the last MUSIC frame (950: plain big-endian u32 + volume) after the given frame index; MIN_VALUE: none. */
    static int music(Native950BossSeamAcceptance.Client c, int from) {
        int archive = Integer.MIN_VALUE;
        for (int i = from; i < c.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = c.frames.get(i);
            if (f.kind == ServerPacket.MUSIC) archive = ((f.body[0] & 255) << 24) | ((f.body[1] & 255) << 16) | ((f.body[2] & 255) << 8) | (f.body[3] & 255);
        }
        return archive;
    }
    static boolean jingle(Native950BossSeamAcceptance.Client c, int from) {
        for (int i = from; i < c.frames.size(); i++) if (c.frames.get(i).kind == ServerPacket.MUSIC_JINGLE) return true;
        return false;
    }
    /** A music track's streamed archive, by its cache name (music enum 1345 -> track row). */
    static int archive(String track) {
        int id = Native950QuestPresentation.trackId(track);
        if (id < 0 || Native950MusicUi.row(id) == null) throw new AssertionError("cache track " + track);
        return Native950MusicUi.row(id).archive;
    }
    static void plays(Native950BossSeamAcceptance.Client c, int from, String track, String why) {
        int got = music(c, from);
        check(got == archive(track), why + ": " + track + " (archive " + archive(track) + ", got " + (got == Integer.MIN_VALUE ? "none" : String.valueOf(got)) + ")");
    }

    static void run(Native950World w, Native950SaveStore saves) throws Exception {
        world = w;
        Native950AchievementReefMasteryAcceptance.world = w;
        Native950AchievementReefMasteryAcceptance.store = saves;
        Native950AchievementReefMasteryAcceptance.module = (Native950BTheShadowReef) Native950BossRegistry.module("the-shadow-reef");
        Native950AchievementReefMasteryAcceptance.content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC banker = NPC.createNative950Diagnostic(394, new WorldTile(3217, 3257, 0)); w.addAuthoredNpc(banker, null, 0);
        Native950AchievementReefMasteryAcceptance.banker = banker;
        Native950BossSeamAcceptance.Client[] cs = new Native950BossSeamAcceptance.Client[3];
        Native950AchievementReefMasteryAcceptance.cs = cs;
        for (int i = 0; i < cs.length; i++) cs[i] = Native950AchievementReefMasteryAcceptance.login("reefauth" + i, i + 1);
        a = cs[0];
        Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.5));
        w.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);
        tick(2);

        scenario("ambassador.opening monologue (overhead + chatbox)", () -> {
            int from = a.frames.size();
            Native950ShadowReefAmbassador e = (Native950ShadowReefAmbassador) start(2);
            check(a.said(amb("So you come to witness this great moment.")), "first monologue line in the chatbox");
            raw(26);
            check(a.said(amb("Castil kreath fia Roake Kal. Skek Lac Ortius!")), "the six-line monologue completes");
            check(overhead(a, from, "I can understand such dreams."), "lines are also overhead");
        });

        scenario("ambassador.fragment quote is one of the four", () -> {
            Native950ShadowReefAmbassador e = (Native950ShadowReefAmbassador) start(2); int from = a.frames.size();
            e.beginBeams(); raw(1);
            check(a.said(amb("Have a taste...of his power.")), "scripted .5 picks the third of the four quotes");
            check(!overhead(a, from, "BEHOLD HIS GLORY!"), "not always 'BEHOLD HIS GLORY!'");
        });

        scenario("ambassador.phase 2 line at 550,000", () -> {
            Native950ShadowReefAmbassador e = (Native950ShadowReefAmbassador) start(2);
            e.f.npc().setHitpoints(e.f.npc().getMaxHitpoints() * 54 / 100); raw(1);
            check(e.phase == 2 && a.said(amb("You should surrender...now.")), "phase 2 at 550,000 with its line");
        });

        scenario("ambassador.phase 2 runs one final phase-1 rotation (barring the fragments)", () -> {
            Native950ShadowReefAmbassador e = (Native950ShadowReefAmbassador) start(2);
            e.phase = 2; Native950AchievementReefMasteryAcceptance.halt(e); a.clearSaid();
            e.beams = false; e.special = 3; e.specialAutos = 5; e.step();
            e.specialAutos = 5; e.step(); raw(1);
            check(!a.said("A shadow flame is gathering beneath you!"), "after the rotation's beam slot no further phase-1 mechanics");
        });

        scenario("ambassador.phase 3 lines, no invented line", () -> {
            Native950ShadowReefAmbassador e = (Native950ShadowReefAmbassador) start(2); int from = a.frames.size();
            e.finalPhase(); raw(1);
            check(a.said(amb("You! Pathetic worm, you could have been magnificent.")), "first phase-3 line");
            check(!overhead(a, from, "Fall now and be forgotten!"), "no invented phase-3 line");
            raw(16);
            check(a.said(amb("So be it. If you will not rise, then you shall FALL.")), "last phase-3 line");
        });

        scenario("ambassador.onslaught names its target as the transcript writes it", () -> {
            Native950ShadowReefAmbassador e = (Native950ShadowReefAmbassador) start(2);
            e.onslaught(); raw(1);
            check(a.said(amb(a.player.getDisplayName() + ". Fall now, and be forgotten.")), "targeted line in the chatbox");
        });

        scenario("ambassador.ability reaction (Rapid Fire)", () -> {
            Native950ShadowReefAmbassador e = (Native950ShadowReefAmbassador) start(2);
            Native950AbilityBook.Ability rapid = Native950AbilityBook.byName("Rapid Fire");
            check(rapid != null, "ability book knows Rapid Fire");
            world.nativeCombat().abilityHit(a.player, e.f.npc(), 100, false, Hit.HitLook.RANGE_DAMAGE, 1, rapid); raw(1);
            check(a.said(amb("Rapid Fire? A predictable rotation.")), "the transcript's Rapid Fire reaction");
        });

        scenario("ambassador.death monologue", () -> {
            Native950ShadowReefAmbassador e = (Native950ShadowReefAmbassador) start(2);
            Native950AchievementReefMasteryAcceptance.kill(e); raw(1);
            check(a.said(amb("*Cough* You think this is a victory? *cough*")), "death monologue first line");
            raw(16);
            check(a.said(amb("And you will not be able to save them...")), "death monologue last line");
        });

        scenario("seiryu.after the Ambassador: transcript replies and crystal activation", () -> {
            Native950ShadowReefAmbassador e = (Native950ShadowReefAmbassador) start(2);
            Native950AchievementReefMasteryAcceptance.kill(e); tick(3);
            NPC seiryu = e.run.seiryu; check(seiryu != null, "Seiryu stays after the fight");
            a.clearSaid(); a.move(Native950BossAminishiAcceptance.adjacent(seiryu)); tick(2);
            a.npc(seiryu, 1); tick(3);
            check(a.said("Seiryu nods at you graciously and with great relief."), "talk opener from the transcript");
            check(a.said(chat("Seiryu the Azure Serpent", "33ccff", "Kranon was a powerful foe. I believe he is defeated...")), "scripted .5 picks the fifth of the eight variants");
            a.give(43397, 1); tick(2); a.clearSaid();
            a.npc(seiryu, 1); tick(3);
            check(a.said("Seiryu activates your inert black stone crystal!") && a.amount(47546) == 1, "crystal activation with the transcript message");
            check(a.said(chat("Seiryu the Azure Serpent", "33ccff", a.player.getDisplayName() + "! That black crystal that you are carrying...")), "crystal lines");
        });

        scenario("taraket.transcript lines", () -> {
            Native950ShadowReefTaraket t = (Native950ShadowReefTaraket) start(1);
            check(a.said(tar("Halt mortal, you shall go no further!")), "scripted .5 picks the second opening pair");
            t.rift(); raw(1);
            check(a.said(tar("SKEK TAKKEN MOTT!")), "rift summoning line");
        });

        scenario("leviathan.the Ambassador's monologue on summoning the Leviathan", () -> {
            Native950ShadowReefLeviathan l = (Native950ShadowReefLeviathan) start(0);
            check(a.said(amb("I have seen the dead walk, but never so brazenly.")), "one of the four Leviathan monologues (chatbox)");
        });

        scenario("leviathan.poison pools stun and bind", () -> {
            Native950ShadowReefLeviathan l = (Native950ShadowReefLeviathan) start(0);
            l.pools = true; l.poolTick = l.f.now();
            a.move(l.run.tile(new WorldTile(5471, 9106, 2))); raw(2);
            check(a.player.isFrozen(), "the pools stun and bind (Strategies: 'stun and bind the player for 6.6 seconds')");
        });

        scenario("ambassador.black stone flames: filling bar over the target, no invented message", () -> {
            Native950ShadowReefAmbassador e = (Native950ShadowReefAmbassador) start(2); a.clearSaid();
            e.flame();
            boolean bar = false; for (com.rs.game.hitbar.HitBar h : a.player.getNextHitBars()) if (h.getType() == 6) bar = true;
            check(bar, "a headbar (type 6, the blue bar) appears over the target");
            raw(1);
            check(!a.said("A shadow flame is gathering beneath you!"), "no invented message");
        });

        scenario("taraket.ability reaction (Tsunami)", () -> {
            Native950ShadowReefTaraket t = (Native950ShadowReefTaraket) start(1); a.clearSaid();
            Native950AbilityBook.Ability tsunami = Native950AbilityBook.byName("Tsunami");
            check(tsunami != null, "ability book knows Tsunami");
            world.nativeCombat().abilityHit(a.player, t.f.npc(), 100, false, Hit.HitLook.MAGIC_DAMAGE, 2, tsunami); raw(1);
            check(a.said(tar("You summon a pathetic drudging wave? Under the ocean? Hahahaha!")), "Tsunami reaction");
        });

        scenario("taraket.standard attacks reach the strategy's 3,000", () -> {
            Native950ShadowReefTaraket t = (Native950ShadowReefTaraket) start(1);
            t.ranged = false; t.flying = false; t.f.setTarget(a.player);
            a.player.setHitpoints(50000); int hp = a.player.getHitpoints();
            t.step(); raw(2);
            int taken = hp - a.player.getHitpoints();
            check(taken > 100 && taken <= 150, "scripted .5 roll of the 3,000 magic attack: up to 1,500 LP less the player's defensive reduction (took " + taken + "; the 1,368 placeholder would give <= 68)");
        });

        scenario("ambassador.unstable black holes carry a filling bar", () -> {
            Native950ShadowReefAmbassador e = (Native950ShadowReefAmbassador) start(2);
            e.blackHoles(); raw(3); e.world();
            check(!e.holes.isEmpty(), "a hole per player");
            NPC hole = e.holes.keySet().iterator().next();
            boolean bar = false; for (com.rs.game.hitbar.HitBar h : hole.getNextHitBars()) if (h.getType() == 5 && h.getPercentage() > 0) bar = true;
            check(bar, "a headbar (type 5) fills over the hole");
        });

        scenario("preview.;;nxt boss elitefx hole shows the INFERRED headbar 5 above the caller", () -> {
            start(2);
            String reply = Native950BossDevCommand.run(a.player, new String[]{"elitefx", "hole"});
            check(reply.startsWith("Headbar 5"), "preview reply: " + reply);
            boolean bar = false; for (com.rs.game.hitbar.HitBar h : a.player.getNextHitBars()) if (h.getType() == 5) bar = true;
            check(bar, "headbar 5 queued above the caller");
        });

        scenario("music.boss tracks: Beast of the Undercurrents, Hydrothanatic, Blackstone Summons; the Ambassador's death clears the music", () -> {
            int from = a.frames.size();
            start(0); raw(2);
            plays(a, from, "Beast of the Undercurrents", "the Crassian Leviathan fight");
            from = a.frames.size();
            Native950ShadowReefBoss t = start(1); raw(2);
            plays(a, from, "Hydrothanatic", "the Taraket fight");
            from = a.frames.size();
            Native950AchievementReefMasteryAcceptance.kill(t); raw(2);
            check(t.done && music(a, from) == Integer.MIN_VALUE, "Taraket's defeat keeps the track (only the Ambassador's clears it)");
            from = a.frames.size();
            Native950ShadowReefAmbassador e = (Native950ShadowReefAmbassador) start(2); raw(2);
            plays(a, from, "Blackstone Summons", "the Ambassador fight");
            from = a.frames.size();
            Native950AchievementReefMasteryAcceptance.kill(e); raw(2);
            check(music(a, from) == -1, "the playing track is cleared for his dying monologue");
            check(!jingle(a, from), "no defeat jingle (the only ED1-3 boss without one)");
        });

        check(Native950BossHooks.failures().isEmpty(), "boss hooks clean " + Native950BossHooks.failures());
        for (Native950BossSeamAcceptance.Client c : cs) { Native950BossInstances.leave(c.player); w.releaseForTest(c.session); c.released = true; }
        Native950BossRandom.overrideForTests(null);
    }

    public static void main(String[] args) {
        try {
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            Native950World w = Native950World.getInstance(); w.manualTicksForTest(true);
            Native950SaveStore saves = new Native950SaveStore(Files.createTempDirectory("950-reef-auth-"));
            w.execute(() -> { run(w, saves); return null; }).get(1500, TimeUnit.SECONDS);
            System.out.println("scenarios passed " + passed.size() + ", failed " + failed.size() + " " + failed);
            if (!failed.isEmpty()) { System.out.println("FAIL Native950BTheShadowReefAuthenticityAcceptance: " + failed); System.exit(1); }
            System.out.println("PASS Native950BTheShadowReefAuthenticityAcceptance: " + checks + " checks, " + passed.size() + " scenarios");
            System.exit(0);
        } catch (Throwable t) { System.out.println("FAIL after " + checks); t.printStackTrace(); System.exit(1); }
    }
}
