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
 * BOSSAUTH elite (4 Oct 2026): Temple of Aminishi authenticity checks against the current RS3 wiki - Seiryu the Azure
 * Serpent first (Temple of Aminishi/Strategies rev 37172844, Transcript:Seiryu the Azure Serpent rev 36577426).
 * Real encrypted sessions and the real run; isolated scenarios (a failing scenario is reported by name, the next still runs).
 * Compiles against master's API only (negative control: run it on out/base).
 */
public final class Native950BTempleOfAminishiAuthenticityAcceptance {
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
    /** Ticks without the fixture's per-tick heal, so damage stays visible. */
    static void raw(int n) { Native950BossSeamAcceptance.tick(n); }
    static String chat(String name, String colour, String text) { return "<col=" + colour + ">" + name + ":</col> <col=99ff99>" + text + "</col>"; }
    static String seiryu(String text) { return chat("Seiryu the Azure Serpent", "33ccff", text); }
    /** Overhead text: the string inside an NPC_INFO frame after the given frame index. */
    static boolean overhead(Native950BossSeamAcceptance.Client c, int from, String text) {
        for (int i = from; i < c.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = c.frames.get(i);
            if (f.kind == ServerPacket.NPC_INFO && new String(f.body, StandardCharsets.ISO_8859_1).contains(text)) return true;
        }
        return false;
    }
    static Native950AminishiSeiryu fresh() { return Native950AchievementSeiryuAcceptance.fresh(false, false); }
    static void place(Native950AminishiSeiryu s, int x, int y) { a.move(s.run.tile(new WorldTile(x, y, 1))); Native950AchievementSeiryuAcceptance.tick(2); Native950AchievementSeiryuAcceptance.halt(s); }
    static long knockedAt(Native950AminishiSeiryu s) { return s.wake - 140; }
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

    static void run() throws Exception {
        Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.1));
        world.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);
        Native950AchievementSeiryuAcceptance.world = world;
        Native950AchievementSeiryuAcceptance.tick(1000);
        Native950AchievementSeiryuAcceptance.content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        Native950AchievementSeiryuAcceptance.banker = NPC.createNative950Diagnostic(3418, new WorldTile(3215, 3255, 0));
        Native950AchievementSeiryuAcceptance.saves = new Native950SaveStore(Files.createTempDirectory("950-aminishi-auth-"));
        Native950AchievementSeiryuAcceptance.module = (Native950BTempleOfAminishi) Native950BossRegistry.module(Native950BTempleOfAminishi.KEY);
        a = Native950AchievementSeiryuAcceptance.login("aminiauth", 1);
        Native950AchievementSeiryuAcceptance.a = a;
        Native950AchievementSeiryuAcceptance.b = Native950AchievementSeiryuAcceptance.login("aminiauthb", 2);

        scenario("seiryu.first-encounter lines (overhead + chatbox, 4-line set)", () -> {
            a.clearSaid(); int from = a.frames.size();
            Native950AminishiSeiryu s = fresh();
            check(a.said(seiryu("YOU ARRIVE EXACTLY AS FORSEEN.")), "Transcript first line reaches the chatbox in the transcript colours");
            raw(32);
            check(a.said(seiryu("YOU WILL SUCCUMB TOO.")), "the whole 4-line first-encounter set is spoken");
            check(overhead(a, from, "INCAPABLE OF AFFECTING ANYTHING."), "lines also appear overhead");
        });

        scenario("seiryu.deep breath spares only 3 rows north of the platform's southern edge", () -> {
            Native950AminishiSeiryu s = fresh();
            place(s, 4740, 8998);
            a.player.setHitpoints(50000); int hp = a.player.getHitpoints();
            s.breath(); Native950AchievementSeiryuAcceptance.halt(s); raw(8);
            check(a.player.getHitpoints() == hp, "row 8998 (edge 8995 + 3) is safe");
            place(s, 4743, 9000);
            a.player.setHitpoints(50000); hp = a.player.getHitpoints();
            s.breath(); Native950AchievementSeiryuAcceptance.halt(s); raw(8);
            check(a.player.getHitpoints() < hp, "row 9000 (5 north of the edge) is breathed on");
        });

        scenario("seiryu.knock-down lines + shadow hands keep moving after the collapse", () -> {
            Native950AminishiSeiryu s = fresh(); a.clearSaid();
            WorldTile from = s.run.tile(new WorldTile(4736, 8995, 1)), to = s.run.tile(new WorldTile(4736, 9020, 1));
            s.hands.add(new Native950AminishiSeiryu.Hand(from, to, 26, s.f.now()));
            Native950AchievementSeiryuAcceptance.collapse(s);
            check(!s.hands.isEmpty(), "a moving hand is not erased by the knock-down (it dissipates on its own)");
            check(a.said(seiryu("Is...this...Aminishi?")), "losing-control line in the chatbox");
            raw(12);
            check(a.said(seiryu("Am I...still...here?")), "second line of the losing-control pair");
        });

        scenario("seiryu.damage taken while climbing lands in one tick", () -> {
            Native950AminishiSeiryu s = fresh(); Native950AchievementSeiryuAcceptance.collapse(s); s.hands.clear(); s.pools.clear();
            place(s, 4734, 8995);
            WorldObject shackle = Native950BossSeamAcceptance.objectAt(111439, s.run.tile(new WorldTile(4733, 8990, 1)));
            check(shackle != null, "real cache shackle");
            a.object(shackle, 1, 111439);
            for (int i = 0; i < 4 && !s.jumping.containsKey(a.player); i++) raw(1);
            check(s.jumping.containsKey(a.player), "encrypted Jump starts the climb");
            a.player.setHitpoints(50000); int hp = a.player.getHitpoints();
            s.pools.add(new Native950AminishiSeiryu.Pool(new WorldTile(a.player), s.f.now(), s.f.now() + 3, false));
            raw(3);
            check(a.player.getHitpoints() == hp, "hits taken during the climb are held");
            int before = -1;
            for (int i = 0; i < 10 && s.jumping.containsKey(a.player); i++) { before = a.player.getHitpoints(); raw(1); }
            check(!s.jumping.containsKey(a.player), "the climb ends");
            check(before == hp && a.player.getHitpoints() < hp, "every held hit lands together on the landing tick");
        });

        scenario("seiryu.black hand portal pool damages players standing near it", () -> {
            Native950AminishiSeiryu s = fresh(); Native950AchievementSeiryuAcceptance.collapse(s); s.hands.clear(); s.pools.clear();
            place(s, 4743, 9013);
            while (s.f.now() < knockedAt(s) + 50) raw(1);
            a.player.setHitpoints(50000); int hp = a.player.getHitpoints();
            raw(2);
            check(a.player.getHitpoints() < hp, "the shadow pool around the black hand hurts a player beside the portal");
        });

        scenario("seiryu.regaining-control lines", () -> {
            Native950AminishiSeiryu s = fresh(); Native950AchievementSeiryuAcceptance.collapse(s); a.clearSaid();
            while (s.down) Native950AchievementSeiryuAcceptance.tick(1);
            check(a.said(seiryu("THE BLACK CRYSTALS GIVE ME A REASON TO BE!")), "wake line in the chatbox");
            raw(12);
            check(a.said(seiryu("LEAVE THIS TEMPLE. THE OUTCOME WILL NOT CHANGE.")), "second wake line");
        });

        scenario("music.Seiryu fight: The Shackled Serpent, Chaos of Corruption while down, Seiryu's Deliverance after the first knock-down", () -> {
            int from = a.frames.size();
            Native950AminishiSeiryu s = fresh(); raw(2);
            plays(a, from, "The Shackled Serpent", "the fight opens with the boss track");
            from = a.frames.size();
            Native950AchievementSeiryuAcceptance.collapse(s); raw(2);
            plays(a, from, "Chaos of Corruption", "knocked from his manacles");
            from = a.frames.size();
            while (s.down) Native950AchievementSeiryuAcceptance.tick(1);
            raw(2);
            plays(a, from, "Seiryu's Deliverance", "second phase after the first knock-down");
        });

        scenario("music.temple sections (track map pins): Call to Seiryu, The Acolyte's Accord, The Azure Caverns, Blackstone Shadows", () -> {
            Native950AminishiSeiryu s = fresh();
            String[] tracks = {"Call to Seiryu", "The Acolyte's Accord", "The Azure Caverns", "Blackstone Shadows"};
            WorldTile[] at = {new WorldTile(4520, 9180, 0), new WorldTile(4744, 9198, 1), new WorldTile(4577, 9095, 1), new WorldTile(4642, 9213, 1)};
            for (int i = 0; i < tracks.length; i++) {
                int from = a.frames.size();
                a.move(s.run.tile(at[i])); Native950AchievementSeiryuAcceptance.tick(3);
                plays(a, from, tracks[i], "section " + (i + 1));
            }
        });

        scenario("seiryu.freeing monologue, Talk-to replies and the sneeze", () -> {
            Native950AminishiSeiryu s = fresh(); a.clearSaid();
            Native950AchievementSeiryuAcceptance.finish(s);
            check(a.said(seiryu("The pools of anguish overflow...")), "freeing monologue starts with the transcript line");
            check(!a.said("You...freed me."), "no invented freeing line");
            a.move(Native950BossAminishiAcceptance.adjacent(s.f.npc())); Native950AchievementSeiryuAcceptance.tick(3);
            a.npc(s.f.npc(), 1); Native950AchievementSeiryuAcceptance.tick(3);
            check(a.said("Seiryu is already communicating telepathically to you, it would be best not to interrupt him."), "Talk-to while he speaks");
            Native950AchievementSeiryuAcceptance.tick(70);
            check(a.said(seiryu("Be wary. Do not wander to your death.")), "the monologue ends with the transcript's last line");
            a.npc(s.f.npc(), 1); Native950AchievementSeiryuAcceptance.tick(3);
            check(a.said("Seiryu acknowledges you gratefully as he slowly recovers."), "Talk-to after he has communicated");
            a.give(314, 1); Native950AchievementSeiryuAcceptance.tick(2); a.itemOnNpc(314, s.f.npc()); Native950AchievementSeiryuAcceptance.tick(4);
            check(a.said(seiryu("ACHOOOO!")), "the feather sneeze is a chatbox line too");
        });

        scenario("seiryu.destroyed black crystals drop nothing", () -> {
            Native950AminishiSeiryu s = fresh();
            List<WorldTile> tiles = new ArrayList<>();
            for (NPC n : s.crystals) tiles.add(new WorldTile(n));
            Native950AchievementSeiryuAcceptance.finish(s);
            int bones = 0;
            for (WorldTile t : tiles) {
                List<com.rs.game.item.floor.FloorItem> items = World.getRegion(t.getRegionId()).getGroundItemsSafe();
                if (items != null) for (com.rs.game.item.floor.FloorItem i : items) if (i.getId() == 526 && i.getTile().matches(t)) bones++;
            }
            check(bones == 0, "Black crystal (UH 6 Jul 2026): no bones");
        });

        scenario("entry.select-option prompt; a freed-Seiryu run is not resumed", () -> {
            Native950AminishiSeiryu s = fresh();
            Native950AchievementSeiryuAcceptance.finish(s);
            Native950BossInstances.leave(a.player); Native950AchievementSeiryuAcceptance.tick(2);
            a.move(Native950BTempleOfAminishi.EXIT); Native950AchievementSeiryuAcceptance.tick(3);
            WorldObject door = Native950BossSeamAcceptance.objectAt(103952, Native950BTempleOfAminishi.ENTRANCE);
            int from = a.frames.size(); a.clearSaid();
            a.object(door, 1, 103952); Native950AchievementSeiryuAcceptance.tick(6);
            boolean title = false;
            for (int i = from; i < a.frames.size(); i++) if (new String(a.frames.get(i).body, StandardCharsets.ISO_8859_1).contains("WOULD YOU LIKE TO ENTER THE TEMPLE OF AMINISHI?")) title = true;
            check(title, "the elite-dungeon entry question (the Zamorakian Undercity transcript's format)");
            Native950BossAminishiAcceptance.reply(a, 8); Native950AchievementSeiryuAcceptance.tick(5);
            check(Native950AchievementSeiryuAcceptance.module.of(a.player) == null && a.said("You have no Aminishi run to resume."), "the completed run is discarded, not resumed");
        });

        // The Sanctum Guardian and Masuta fights through the Aminishi mastery acceptance's real-entry helper.
        Native950AchievementAminishiMasteryAcceptance.world = world;
        Native950AchievementAminishiMasteryAcceptance.module = Native950AchievementSeiryuAcceptance.module;
        Native950AchievementAminishiMasteryAcceptance.content = Native950AchievementSeiryuAcceptance.content;
        Native950AchievementAminishiMasteryAcceptance.store = Native950AchievementSeiryuAcceptance.saves;
        Native950AchievementAminishiMasteryAcceptance.banker = Native950AchievementSeiryuAcceptance.banker;
        Native950AchievementAminishiMasteryAcceptance.cs = new Native950BossSeamAcceptance.Client[]{a, Native950AchievementSeiryuAcceptance.b};

        scenario("guardian.transcript lines (start, below 75%, below 25%)", () -> {
            a.clearSaid();
            Native950AminishiRun r = Native950AchievementAminishiMasteryAcceptance.start(0, false, false);
            check(a.said(chat("The Sanctum Guardian", "ff3300", "Reeeeeeeeeeeeek! Outsiders!")), "first start line in the transcript colours");
            raw(22);
            check(a.said(chat("The Sanctum Guardian", "ff3300", "I kill it! Master Masuta not have to deal with it.")), "the five start lines complete");
            Native950BossFight g = r.guardian.f;
            g.npc().setHitpoints(g.npc().getMaxHitpoints() * 74 / 100); raw(1);
            check(a.said(chat("The Sanctum Guardian", "ff3300", "Council will NOT be disturbed!")), "below 75% lines");
            g.npc().setHitpoints(g.npc().getMaxHitpoints() * 24 / 100); raw(1);
            check(a.said(chat("The Sanctum Guardian", "ff3300", "Even if I can't...")), "below 25% lines");
        });

        scenario("music.boss tracks: The Sacred Steward (Sanctum Guardian), Masuta the Ascended", () -> {
            int from = a.frames.size();
            Native950AminishiRun r = Native950AchievementAminishiMasteryAcceptance.start(0, false, false); raw(2);
            plays(a, from, "The Sacred Steward", "the Sanctum Guardian fight");
            from = a.frames.size();
            Native950AchievementAminishiMasteryAcceptance.kill(r, 0); raw(2);
            check(r.guardian.done && music(a, from) == Integer.MIN_VALUE, "the Guardian's defeat keeps the track (only the Ambassador's clears it)");
            from = a.frames.size();
            Native950AchievementAminishiMasteryAcceptance.start(1, false, false); raw(2);
            plays(a, from, "Masuta the Ascended", "the Masuta fight");
        });

        scenario("guardian.black stone flames: countdown bar over the target, no invented line or message", () -> {
            Native950AminishiRun r = Native950AchievementAminishiMasteryAcceptance.start(0, false, false); a.clearSaid(); int from = a.frames.size();
            r.guardian.flames(a.player);
            boolean bar = false; for (com.rs.game.hitbar.HitBar h : a.player.getNextHitBars()) if (h.getType() == 6) bar = true;
            check(bar, "a headbar (type 6, the blue bar) appears over the target");
            raw(2);
            check(!overhead(a, from, "Burn! Burn!") && !a.said("Black stone flames are gathering beneath you!"), "no invented line or message");
        });

        scenario("preview.;;nxt boss elitefx flames shows the INFERRED headbar 6 above the caller", () -> {
            Native950AchievementAminishiMasteryAcceptance.start(0, false, false);
            String reply = Native950BossDevCommand.run(a.player, new String[]{"elitefx", "flames"});
            check(reply.startsWith("Headbar 6"), "preview reply: " + reply);
            boolean bar = false; for (com.rs.game.hitbar.HitBar h : a.player.getNextHitBars()) if (h.getType() == 6) bar = true;
            check(bar, "headbar 6 queued above the caller");
        });

        scenario("masuta.transcript lines and ability reactions", () -> {
            a.clearSaid(); int from = a.frames.size();
            Native950AminishiRun r = Native950AchievementAminishiMasteryAcceptance.start(1, false, false);
            Native950AminishiMasuta m = r.masuta;
            check(a.said(chat("Masuta the Ascended", "20d9f9", "You interfere with a matter larger than us all.")), "phase 1 line (was the invented 'The waves shall crash upon you!')");
            check(!overhead(a, from, "The waves shall crash upon you!"), "no invented opening line");
            Native950AbilityBook.Ability asphyxiate = Native950AbilityBook.byName("Asphyxiate");
            check(asphyxiate != null, "ability book knows Asphyxiate");
            raw(25); from = a.frames.size(); // the opening lines are done (a later overhead line replaces an earlier one)
            world.nativeCombat().abilityHit(a.player, m.f.npc(), 100, false, Hit.HitLook.MAGIC_DAMAGE, 2, asphyxiate); raw(1);
            check(overhead(a, from, "I train while my lungs are filled with water."), "Asphyxiate reaction overhead");
            m.levitate(); raw(1);
            check(a.said(chat("Masuta the Ascended", "20d9f9", "Seiryu gifts us power.")), "phase 2 line (was the invented 'You cannot stop the tide!')");
        });

        check(Native950BossHooks.failures().isEmpty(), "boss hooks clean " + Native950BossHooks.failures());
    }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            world = Native950World.getInstance(); world.manualTicksForTest(true);
            world.execute(() -> { run(); return null; }).get(1500, TimeUnit.SECONDS);
            System.out.println("scenarios passed " + passed.size() + ", failed " + failed.size() + " " + failed);
            if (!failed.isEmpty()) { System.out.println("FAIL Native950BTempleOfAminishiAuthenticityAcceptance: " + failed); System.exit(1); }
            System.out.println("PASS Native950BTempleOfAminishiAuthenticityAcceptance: " + checks + " checks, " + passed.size() + " scenarios");
            System.exit(0);
        } catch (Throwable t) { System.out.println("FAIL after " + checks); t.printStackTrace(); System.exit(1); }
    }
}
