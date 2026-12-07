package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH elite (4 Oct 2026): Dragonkin Laboratory authenticity checks against the current RS3 wiki - the Black Stone
 * Dragon first (Dragonkin Laboratory/Strategies rev 37150811, Transcript:Black stone dragon rev 35271332), then Astellarn
 * (Transcript rev 36581821) and Verak Lith (infobox rev 37160711, Transcript rev 36581824). Real sessions, real runs,
 * isolated scenarios; compiles against master's API (negative control on out/base).
 */
public final class Native950BDragonkinLaboratoryAuthenticityAcceptance {
    static int checks;
    static final List<String> passed = new ArrayList<>(), failed = new ArrayList<>();
    static Native950World world;
    static Native950BossSeamAcceptance.Client[] cs;

    interface Body { void run() throws Exception; }
    static void scenario(String name, Body body) {
        try { body.run(); passed.add(name); System.out.println("SCENARIO PASS " + name); }
        catch (Throwable t) { failed.add(name); System.out.println("SCENARIO FAIL " + name + ": " + t); t.printStackTrace(System.out); }
    }
    static void check(boolean yes, String why) { if (!yes) throw new AssertionError(why); System.out.println("ok " + (++checks) + " " + why); }
    static void raw(int n) { Native950BossSeamAcceptance.tick(n); }
    static String chat(String name, String colour, String text) { return "<col=" + colour + ">" + name + ":</col> <col=99ff99>" + text + "</col>"; }
    static String bsd(String text) { return chat("Black stone dragon", "20d9f9", text); }
    static boolean overhead(Native950BossSeamAcceptance.Client c, int from, String text) {
        for (int i = from; i < c.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = c.frames.get(i);
            if (f.kind == ServerPacket.NPC_INFO && new String(f.body, StandardCharsets.ISO_8859_1).contains(text)) return true;
        }
        return false;
    }
    static Native950LaboratoryBoss fresh(int index, boolean group) { return Native950AchievementLaboratoryAcceptance.fresh(index, false, group); }
    static Native950LaboratoryDragon dragon() { return (Native950LaboratoryDragon) fresh(2, false); }
    static int lp(Player p) { return p.getHitpoints(); }
    /** The archive of the last MUSIC frame (950: plain big-endian u32 + volume) after the given frame index; MIN_VALUE: none. */
    static int music(Native950BossSeamAcceptance.Client c, int from) {
        int archive = Integer.MIN_VALUE;
        for (int i = from; i < c.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = c.frames.get(i);
            if (f.kind == ServerPacket.MUSIC) archive = ((f.body[0] & 255) << 24) | ((f.body[1] & 255) << 16) | ((f.body[2] & 255) << 8) | (f.body[3] & 255);
        }
        return archive;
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

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        world = w;
        Native950AchievementLaboratoryAcceptance.world = w;
        Native950BDragonkinLaboratory module = (Native950BDragonkinLaboratory) Native950BossRegistry.module("dragonkin-laboratory");
        Native950AchievementLaboratoryAcceptance.module = module;
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC banker = NPC.createNative950Diagnostic(394, new WorldTile(3217, 3257, 0)); w.addAuthoredNpc(banker, null, 0);
        cs = new Native950BossSeamAcceptance.Client[3];
        for (int i = 0; i < 3; i++) {
            cs[i] = new Native950BossSeamAcceptance.Client(w, "labauth" + i, i + 1, new int[]{27 + i, 3, 8, 5}, module.EXIT, content, store, banker);
            Native950BossAminishiAcceptance.prepare(cs[i].player);
            for (int s = 0; s < 25; s++) Native950KingBlackDragonAcceptance.level(cs[i].player, s, 99);
            cs[i].player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1277));
            cs[i].player.getEquipment().getItems().set(Equipment.SLOT_SHIELD, new Item(1173));
            cs[i].player.getCombatDefinitions().setAutoRetaliate(false);
        }
        Native950AchievementLaboratoryAcceptance.cs = cs;
        w.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);
        Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.1));
        raw(2);
        Native950BossSeamAcceptance.Client a = cs[0];

        scenario("bsd.opening lines (overhead + chatbox), addressed by name", () -> {
            a.clearSaid(); int from = a.frames.size();
            Native950LaboratoryDragon d = dragon();
            check(a.said(bsd("Hsssssss...")), "first initiation line in the chatbox");
            raw(6);
            check(a.said(bsd(a.player.getDisplayName() + "...")), "second line names the first target");
            raw(16);
            check(a.said(bsd("You're here now because I will it.")), "the five-line initiation set completes");
            check(overhead(a, from, "Influenced you."), "lines are also overhead");
        });

        scenario("bsd.dragonbreath and gemstone shards play their guide sequences without invented messages", () -> {
            Native950LaboratoryDragon d = dragon(); a.clearSaid(); int from = a.frames.size();
            d.breath(); Native950AchievementLaboratoryAcceptance.halt(d); raw(2);
            check(Native950BHeartVisualsAcceptance.npcAnim(new ArrayList<>(a.frames.subList(from, a.frames.size())), 32100), "Black Stone Dragonbreath plays sequence 32100 (guide 28046)");
            check(!a.said("Black dragonfire gathers around your position."), "no invented dragonbreath message");
            from = a.frames.size();
            d.shards(); Native950AchievementLaboratoryAcceptance.halt(d); raw(2);
            check(Native950BHeartVisualsAcceptance.npcAnim(new ArrayList<>(a.frames.subList(from, a.frames.size())), 32161), "Gemstone Shards plays sequence 32161 (guide 28047)");
            check(!a.said("Gemstone shards are aimed at your position!"), "no invented gemstone-shards message");
        });

        scenario("bsd.shadowfire spiral lasts 20 seconds and needs no invented line", () -> {
            Native950LaboratoryDragon d = dragon(); d.phase = 3; int from = a.frames.size();
            d.spiral();
            check(d.spiralUntil - d.f.now() == 33, "spiral = 20 s = 33 ticks (was 20 ticks)");
            raw(2);
            check(!overhead(a, from, "The shadows converge!"), "no invented spiral line");
            check(Native950BHeartVisualsAcceptance.npcAnim(new ArrayList<>(a.frames.subList(from, a.frames.size())), 32161), "Shadowfire Spiral plays sequence 32161 (guide 28105)");
        });

        scenario("bsd.damage passes the 260k cap during a spiral, outrage waits for its end", () -> {
            Native950LaboratoryDragon d = dragon(); d.phase = 3; d.outraged = false;
            d.f.npc().setHitpoints(d.f.npc().getMaxHitpoints() * 42 / 100);
            d.spiral(); Native950AchievementLaboratoryAcceptance.halt(d);
            world.nativeCombat().abilityHit(a.player, d.f.npc(), 100000, false);
            raw(1);
            check(d.f.lifePoints() < d.f.maxLifePoints() * 40 / 100, "damage below 260,000 counts while the spiral runs");
            check(!d.outraged, "no outrage before the spiral ends");
        });

        scenario("bsd.solo phase-3 cycle adds 3 autos + Shadow Anima Bomb before repeating", () -> {
            Native950LaboratoryDragon d = dragon(); d.phase = 3; d.outraged = true; d.busyUntil = 0; d.spiralUntil = 0;
            d.rotation = 16; long now = d.f.now();
            d.step();
            check(d.spiralUntil <= now && d.busyUntil == now + 6, "solo step 16 is the extra Shadow Anima Bomb (not a spiral)");
        });

        scenario("bsd.shadow anima bomb aims at a random part of the room", () -> {
            // .9999 rolls: the random tile is the arena's north-east corner; the target stands far away in the south-west.
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.9999));
            try {
                Native950LaboratoryDragon d = (Native950LaboratoryDragon) fresh(2, true);
                Native950BossSeamAcceptance.Client b = cs[1];
                a.move(d.run.tile(new WorldTile(4890, 9010, 0))); b.move(d.clearNear(d.run.tile(new WorldTile(4945, 9064, 0)), 1)); raw(2);
                Native950AchievementLaboratoryAcceptance.halt(d); a.clearSaid(); d.f.setTarget(a.player);
                for (Native950BossSeamAcceptance.Client c : cs) c.player.setHitpoints(50000);
                int hpA = lp(a.player), hpB = lp(b.player);
                d.bomb(); Native950AchievementLaboratoryAcceptance.halt(d); raw(7);
                check(lp(a.player) == hpA, "the bomb does not home on its target's tile");
                check(lp(b.player) < hpB, "it explodes on the randomly chosen part of the room");
                check(a.said(bsd("The shadow overwhelms!")) || a.said(bsd("GET. OUT. OF. ME.")), "bomb line from the transcript in the chatbox");
            } finally { Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.1)); }
        });

        scenario("bsd.black hands: lines come with slams, orthogonal neighbours get melee", () -> {
            Native950LaboratoryDragon d = dragon(); a.clearSaid();
            d.hands(); raw(1);
            check(a.said(bsd("Arrrgh! It comes!")), "hands phase line");
            List<NPC> hs = new ArrayList<>(d.hands);
            for (NPC n : hs) d.run.battle.fight(n).setNextAttack(100000);
            NPC h = hs.get(0); Native950BossFight hf = d.run.battle.fight(h);
            a.move(new WorldTile(h.getX() + 3, h.getY() + 3, h.getPlane())); raw(2);
            for (NPC n : hs) d.run.battle.fight(n).setNextAttack(100000);
            raw(7); // any earlier slam's cooldown lapses
            while ((d.f.now() + 1) % 12 == 0) raw(1);
            d.lines.clear(); hf.setTarget(a.player); hf.setNextAttack(1); raw(1);
            check(!d.lines.isEmpty() && d.lines.get(0).from.matches(new WorldTile(h)), "a slam emits the small-hand line from the slamming hand");
            a.move(new WorldTile(h.getX() + 1, h.getY(), h.getPlane())); raw(2);
            hf.setTarget(a.player); hf.setNextAttack(1); raw(1);
            check(hf.nextAttackTick() - hf.now() == 4, "an orthogonal neighbour is meleed at speed 4");
        });

        scenario("bsd.outrage: one rampage line per landing for six landings", () -> {
            Native950LaboratoryDragon d = dragon(); a.clearSaid();
            d.f.npc().setHitpoints(d.f.npc().getMaxHitpoints() * 39 / 100); d.phase = 3; d.outraged = false; d.spiralUntil = 0; d.busyUntil = 0;
            d.f.setNextAttack(1); raw(2);
            check(d.outraged, "outrage starts below 260,000");
            for (int i = 0; i < 200 && d.flights < 6; i++) { a.player.setHitpoints(50000); a.move(new WorldTile(d.f.npc().getX() + 2, d.f.npc().getY() - 3, 0)); raw(1); }
            check(d.flights >= 6, "six landings");
            check(a.said(bsd("The fathers took a part of the shadow and birthed me.")) && a.said(bsd("...I could be FREE of it myself!")), "rampage lines 1 and 6");
        });

        scenario("verak.attack speed 6 and transcript lines", () -> {
            a.clearSaid();
            Native950LaboratoryVerak v = (Native950LaboratoryVerak) fresh(1, false);
            check(a.said(chat("Verak Lith", "ff0000", "OUR MAKERS HAVE LONG SINCE LEFT, MORSEL.")), "Verak initiation line (overhead + chatbox, red name)");
            v.autos = 0; v.busyUntil = 0; v.spires.clear(); long now = v.f.now();
            v.step();
            check(v.f.nextAttackTick() - now == 6, "auto-attack every 6 ticks (infobox speed 6)");
            v.vortex(a.player); raw(1);
            check(a.said(chat("Verak Lith", "ff0000", "Let the flames melt the flesh from your bone.")), "vortex line as the transcript gives it");
        });

        scenario("astellarn.pulsar damage follows the dungeon head count (trio 2,200)", () -> {
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.9999));
            try {
                Native950LaboratoryAstellarn s = (Native950LaboratoryAstellarn) fresh(0, true);
                cs[2].move(s.run.tile(new WorldTile(4985, 9170, 0))); raw(2); Native950AchievementLaboratoryAcceptance.halt(s);
                s.pulsar(); NPC pulsar = s.pulsars.keySet().iterator().next();
                while (s.f.now() % 4 != 3) raw(1);
                a.player.setHitpoints(50000); int hp = lp(a.player);
                raw(1);
                int taken = hp - lp(a.player);
                check(taken == 2200 || taken == 220, "a trio's pulse is the wiki's 2,200 even with one member outside the arena (took " + taken + ")");
                world.nativeCombat().abilityHit(a.player, pulsar, 100000, false);
            } finally { Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.1)); }
        });

        scenario("astellarn.transcript lines", () -> {
            a.clearSaid();
            Native950LaboratoryAstellarn s = (Native950LaboratoryAstellarn) fresh(0, false);
            check(a.said(chat("Astellarn, the First Celestial", "20d9f9", "Ssssssss...")), "Astellarn initiation line");
            s.f.npc().setHitpoints(s.f.npc().getMaxHitpoints() * 79 / 100); raw(1);
            check(a.said(chat("Astellarn, the First Celestial", "20d9f9", "The cosmic pathways open to me.")), "phase shift line at 200,000");
            s.f.npc().setHitpoints(s.f.npc().getMaxHitpoints() * 70 / 100); raw(1);
            check(a.said(chat("Astellarn, the First Celestial", "20d9f9", "I exist because of you.")), "180,000 line");
        });

        scenario("bsd.ability reaction (Rapid Fire) and astellarn's (Dragon Breath)", () -> {
            Native950LaboratoryDragon d = dragon(); a.clearSaid();
            Native950AbilityBook.Ability rapid = Native950AbilityBook.byName("Rapid Fire"), breath = Native950AbilityBook.byName("Dragon Breath");
            check(rapid != null && breath != null, "ability book knows Rapid Fire and Dragon Breath");
            world.nativeCombat().abilityHit(a.player, d.f.npc(), 100, false, Hit.HitLook.RANGE_DAMAGE, 1, rapid); raw(1);
            check(a.said(bsd("Your barrages will not stop me.")), "Rapid Fire reaction");
            Native950LaboratoryAstellarn s = (Native950LaboratoryAstellarn) fresh(0, false); a.clearSaid();
            world.nativeCombat().abilityHit(a.player, s.f.npc(), 100, false, Hit.HitLook.MAGIC_DAMAGE, 2, breath); raw(1);
            check(a.said(chat("Astellarn, the First Celestial", "20d9f9", "Your dragon breath is nothing!")), "Dragon Breath reaction");
        });

        scenario("verak.auto-attacks reach the strategy's 4,000 (not the 1,368 cache placeholder)", () -> {
            Native950LaboratoryVerak v = (Native950LaboratoryVerak) fresh(1, false);
            a.move(v.run.tile(new WorldTile(5123, 9028, 0))); raw(2); Native950AchievementLaboratoryAcceptance.halt(v);
            v.autos = 0; v.busyUntil = 0; v.spires.clear(); v.f.setTarget(a.player);
            a.player.setHitpoints(50000); int hp = lp(a.player);
            v.step(); raw(2);
            int taken = hp - lp(a.player);
            check(taken > 25 && taken <= 40, "scripted .1 roll of the 4,000 bite: up to 400 LP less the player's defensive reduction (took " + taken + "; the 1,368 placeholder would give <= 13)");
        });

        scenario("bsd.auto-attacks: ranged/magic around 3,000, melee about 4,000", () -> {
            Native950LaboratoryDragon d = dragon();
            a.move(new WorldTile(d.f.npc().getX() - 3, d.f.npc().getY() + 1, d.f.npc().getPlane())); raw(2); Native950AchievementLaboratoryAcceptance.halt(d); d.f.setTarget(a.player);
            a.player.setHitpoints(50000); int hp = lp(a.player);
            d.auto(); raw(2);
            int taken = hp - lp(a.player);
            check(taken > 20 && taken <= 30, "scripted .1 roll of the 3,000 spikes: up to 300 LP less the player's defensive reduction (took " + taken + "; placeholder <= 13)");
            a.move(new WorldTile(d.f.npc().getX() - 1, d.f.npc().getY() + 1, d.f.npc().getPlane())); raw(2); Native950AchievementLaboratoryAcceptance.halt(d); d.f.setTarget(a.player);
            a.player.setHitpoints(50000); hp = lp(a.player);
            d.auto(); raw(2);
            taken = hp - lp(a.player);
            check(taken > 25 && taken <= 40, "scripted .1 roll of the 4,000 bite (took " + taken + "; placeholder <= 13)");
        });

        scenario("music.boss tracks: Astral Conflict, Regal Tremors, The Shackled Aberration, A Malice Unleashed after the black hands", () -> {
            int from = a.frames.size();
            fresh(0, false); raw(2);
            plays(a, from, "Astral Conflict", "the Astellarn fight");
            from = a.frames.size();
            fresh(1, false); raw(2);
            plays(a, from, "Regal Tremors", "the Verak Lith fight");
            from = a.frames.size();
            Native950LaboratoryDragon d = dragon(); raw(2);
            plays(a, from, "The Shackled Aberration", "the first phase of the black stone dragon");
            from = a.frames.size();
            List<NPC> hs = Native950AchievementLaboratoryAcceptance.hands(d); raw(2);
            check(music(a, from) == Integer.MIN_VALUE, "the hands keep The Shackled Aberration playing");
            for (NPC n : hs) Native950AchievementLaboratoryAcceptance.hand(d, n, 0);
            raw(3);
            check(d.phase >= 3, "all black hands destroyed");
            plays(a, from, "A Malice Unleashed", "after destroying all the black hands");
            from = a.frames.size();
            Native950AchievementLaboratoryAcceptance.kill(d); raw(2);
            check(d.done && music(a, from) == Integer.MIN_VALUE, "the dragon's defeat keeps A Malice Unleashed (only the Ambassador's clears the track)");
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
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-laboratory-auth-"));
            w.execute(() -> { run(w, store); return null; }).get(1500, TimeUnit.SECONDS);
            System.out.println("scenarios passed " + passed.size() + ", failed " + failed.size() + " " + failed);
            if (!failed.isEmpty()) { System.out.println("FAIL Native950BDragonkinLaboratoryAuthenticityAcceptance: " + failed); System.exit(1); }
            System.out.println("PASS Native950BDragonkinLaboratoryAuthenticityAcceptance: " + checks + " checks, " + passed.size() + " scenarios");
            System.exit(0);
        } catch (Throwable t) { System.out.println("FAIL after " + checks); t.printStackTrace(); System.exit(1); }
    }
}
