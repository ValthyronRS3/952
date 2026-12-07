package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH sanctum: Nakatra, Devourer Eternal authenticity acceptance (real encrypted session, real ticks, boss RNG pinned).
 * Lines and voice-over: Transcript:Nakatra, Devourer Eternal rev 37033700 and the File pages' {{Voice license|id=}}
 * (58712-58737); buffs: Divine Protection 50063 / Recently Resurrected 50064 / Resurrection Sickness 50065 (wiki ids, the
 * Sanctum of Rebirth page rev 37184986). Only state master also has is read, so on master every scenario fails by name.
 */
public final class Native950BNakatraAuthenticityAcceptance {
    static int checks;
    static final Map<String, String> FAILED = new LinkedHashMap<String, String>();
    static void check(boolean v, String why) { if (!v) throw new AssertionError(why); System.out.println("ok " + (++checks) + " " + why); }
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    interface Body { void run() throws Exception; }
    static void scenario(String name, Body body) {
        System.out.println("== scenario: " + name);
        try { body.run(); System.out.println("ok scenario: " + name); }
        catch (Throwable t) { t.printStackTrace(System.out); FAILED.put(name, String.valueOf(t)); System.out.println("FAIL scenario: " + name + " -> " + t); }
        finally { try { leave(); } catch (Throwable ignored) { } }
    }
    static final int HP = 50000;
    static void safe(int n) { for (int i = 0; i < n; i++) { a.player.setHitpoints(HP); tick(1); } }
    static String row(String name, String colour, String text) { return "<col=" + colour + ">" + name + "</col><col=99FF99>: " + text + "</col>"; }
    /** Speech-channel sound ids (VORBIS_SPEECH_SOUND: BE int id first) written since frame {@code from}. */
    static List<Integer> voices(int from) {
        List<Integer> out = new ArrayList<Integer>();
        for (int f = from; f < a.frames.size(); f++) {
            Native950BossSeamAcceptance.Frame frame = a.frames.get(f);
            if (frame.kind == ServerPacket.VORBIS_SPEECH_SOUND && frame.body.length >= 4)
                out.add(((frame.body[0] & 255) << 24) | ((frame.body[1] & 255) << 16) | ((frame.body[2] & 255) << 8) | (frame.body[3] & 255));
        }
        return out;
    }

    /** MUSIC frames (950 native 107: the index-40 archive as a plain big-endian int first) written since frame {@code from}. */
    static List<Integer> music(int from) {
        List<Integer> out = new ArrayList<Integer>();
        for (int f = from; f < a.frames.size(); f++) {
            Native950BossSeamAcceptance.Frame frame = a.frames.get(f);
            if (frame.kind == ServerPacket.MUSIC && frame.body.length >= 4)
                out.add(((frame.body[0] & 255) << 24) | ((frame.body[1] & 255) << 16) | ((frame.body[2] & 255) << 8) | (frame.body[3] & 255));
        }
        return out;
    }

    /** A headbar in an NPC_INFO hit block since frame {@code from}: {bars=1, id, cycle 0, delay 0, fill+128, no size}; fill -1 = any. */
    static boolean headbar(int from, int bar, int fill) {
        for (int f = from; f < a.frames.size(); f++) {
            Native950BossSeamAcceptance.Frame frame = a.frames.get(f);
            if (frame.kind != ServerPacket.NPC_INFO) continue;
            byte[] b = frame.body;
            for (int i = 0; i + 5 < b.length; i++)
                if (b[i] == 1 && b[i + 1] == (byte) bar && b[i + 2] == 0 && b[i + 3] == 0 && b[i + 5] == 0 && (fill < 0 || b[i + 4] == (byte) (fill + 128))) return true;
        }
        return false;
    }

    static Native950World world;
    static Native950BossSeamAcceptance.Client a;
    static Native950BNakatra module;

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.3));
            world = Native950World.getInstance();
            world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-nakatra-auth-"));
            world.execute(() -> { run(store); return null; }).get(900, TimeUnit.SECONDS);
            if (!FAILED.isEmpty()) { System.out.println("FAIL Native950BNakatraAuthenticityAcceptance: " + FAILED.size() + " scenario(s) " + FAILED.keySet()); System.exit(1); }
            System.out.println("PASS Native950BNakatraAuthenticityAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static void run(Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        world.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(world, "nakauth", 1, new int[]{61, 67, 71, 73}, Native950BNakatra.OUTSIDE, content, store, bank);
        module = (Native950BNakatra) Native950BossRegistry.module("nakatra");
        check(module != null, "module 148 loaded");
        module.verifyCacheBindings();
        for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(a.player, skill, 99);
        a.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1381));
        a.player.getAppearence().generateAppearenceData();
        a.player.getCombatDefinitions().setAutoRetaliate(false);

        scenario("26 voice lines, each a pinned wiki File id", () -> {
            List<Map<String, String>> rows = Native950BossDataTable.load("nakatra", "voice.tsv");
            check(rows.size() == 26, "voice.tsv lists the transcript's 26 audio buttons (" + rows.size() + ")");
            for (Map<String, String> r : rows) {
                int id = Native950BossDataTable.integer(r, "soundId");
                check(id >= 58712 && id <= 58737 && Native950BossPresentation.allows("nakatra", "SOUND", id), "\"" + r.get("line") + "\" -> voice " + id + " (a pinned SOUND row)");
            }
        });

        scenario("the opening line: overhead, chat row and voice-over; Divine Protection on the buff bar", () -> {
            Native950BNakatraFight f = attempt();
            check(a.said(row("Nakatra, Devourer Eternal", "458391", "I'm afraid this is where your story ends.")), "the chat row as the transcript gives it (name #458391, line #99FF99)");
            check(voices(0).contains(58735), "the voice-over 58735 \"I'm afraid this is where your story ends.\" plays (" + voices(0) + ")");
            check(Native950BuffBar.shown(a.player, 50063) >= 0, "Divine Protection (struct 50063) is on the buff bar for the attempt");
        });

        scenario("the adrenaline bar fills a third per auto; the scarabs charge on blue bars", () -> {
            Native950BNakatraFight f = attempt();
            int mark = a.frames.size();
            safe(6);
            check(headbar(mark, 7, 85), "one auto-attack fills a third of her adrenaline bar (headbar 7 at 85/255)");
            a.move(Native950BossInstances.of(a.player).instance().tileOf(new WorldTile(5655, 1376, 1))); safe(1);   // the scarabs appear at the north edge, inside this client's NPC view
            f.forced = Native950BNakatraFight.Step.SOULFIRE_SCARABS; f.nextAction = Native950BossClock.now();
            int scarabs = a.frames.size();
            safe(6);
            check(headbar(scarabs, 7, 0), "the special drains the bar");
            check(headbar(scarabs, 49, -1), "the volatile scarab akh charges on a blue bar (headbar 49) from 2 ticks after appearing");
        });

        scenario("Nakatra's area plays The Devourer Eternal", () -> {
            int mark = a.frames.size();
            Native950BNakatraFight f = attempt();
            check(music(mark).contains(82961), "the platform and arena (source regions 22548/22549) play The Devourer Eternal (archive 82961): " + music(mark));
        });

        scenario("Obliterate: both lines with their voice-over 4 ticks apart", () -> {
            Native950BNakatraFight f = attempt();
            int mark = a.frames.size();
            a.clearSaid();
            f.forced = Native950BNakatraFight.Step.OBLITERATE; f.nextAction = Native950BossClock.now();
            long start = -1;
            for (int n = 0; n < 4 && start < 0; n++) { safe(1); if (voices(mark).contains(58714)) start = Native950BossClock.now(); }
            check(start > 0 && a.said(row("Nakatra, Devourer Eternal", "458391", "Prepare for death...")), "\"Prepare for death...\" with voice 58714 and its chat row");
            int second = a.frames.size();
            safe(4);
            check(voices(second).contains(58715) && a.said(row("Nakatra, Devourer Eternal", "458391", "Be obliterated!")), "\"Be obliterated!\" with voice 58715 four ticks later");
        });

        scenario("a revive puts Recently Resurrected and Resurrection Sickness on the bars", () -> {
            Native950BNakatraFight f = attempt();
            f.nextAction = Long.MAX_VALUE; f.waiting = true;
            a.player.setHitpoints(10);
            f.fight.hit(a.player, Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("test lethal").hardness(Native950BossAttack.Hardness.HARD).range(20000, 20000).build());
            check(!a.player.isDead(), "Divine Protection revives the player");
            check(Native950BuffBar.shown(a.player, 50064) >= 0 && Native950BuffBar.shown(a.player, 50065) >= 0, "Recently Resurrected (50064) and Resurrection Sickness (50065) are shown");
            check(!a.said("Divine Protection resurrects you"), "no invented revive chat line");
            safe(6);
            check(Native950BuffBar.shown(a.player, 50064) < 0 && Native950BuffBar.shown(a.player, 50065) >= 0, "Recently Resurrected leaves after its 5 ticks, the sickness stays");
            safe(16);
            check(Native950BuffBar.shown(a.player, 50065) < 0, "Resurrection Sickness leaves after its 20 ticks");
        });

        scenario("the kill: the transcript's completion lines and no second, generic kill-count line", () -> {
            Native950BNakatraFight f = attempt();
            int kc = Native950BossKillCount.kills(a.player, "nakatra");
            f.nextAction = Long.MAX_VALUE; f.waiting = true; f.phase = 4;
            a.npc(f.boss, 2); safe(2);
            a.clearSaid();
            f.boss.setHitpoints(1);
            world.nativeCombat().abilityHit(a.player, f.boss, 100000, false, com.rs.game.Hit.HitLook.MAGIC_DAMAGE, 2);
            safe(6);
            check(f.complete && Native950BossKillCount.kills(a.player, "nakatra") == kc + 1, "Nakatra is defeated and the kill is counted");
            check(a.said("Congratulations. You have completed the Boss Dungeon: The Sanctum of Rebirth.") && a.said("You have killed " + (kc + 1) + " Nakatra, Devourer Eternal in normal mode."), "the transcript's completion and kill lines");
            check(!a.said("kill count is:"), "no generic kill-count line on top of the transcript's (" + a.messages() + ")");
            check(a.said(row("Nakatra, Devourer Eternal", "458391", "For... the order.")) || a.said(row("Nakatra, Devourer Eternal", "458391", "This isn't over.")), "her last line, as a chat row");
        });

        scenario("phase 2 and the Avatar of Amascut's chat row", () -> {
            Native950BNakatraFight f = attempt();
            int mark = a.frames.size();
            a.clearSaid();
            f.nextPhase(); safe(1);
            check(voices(mark).contains(58722) && a.said(row("Nakatra, Devourer Eternal", "458391", "The Sanctum is mine to control.")), "phase 2: \"The Sanctum is mine to control.\" with voice 58722");
            f.phase = 3; f.nefthysSummoned = true; f.nextPhase(); safe(4);
            Native950BNakatraFight.PlayerState ps = f.states.get(a.player);
            check(ps.inSands, "phase 4 drags the player into the Shadowsands");
            check(a.said(row("Avatar of Amascut", "DE3163", "YOUR SOUL IS MINE!")), "the Avatar's chat row (name #DE3163) reaches the dragged player");
        });
    }

    /** A fresh normal-mode attempt: Nakatra's platform, the gap crossed, the fight started. */
    static Native950BNakatraFight attempt() {
        check(Native950BNakatra.start(a.player, false), "a normal-mode instance on the platform before Nakatra's arena");
        safe(3);
        Native950BossInstances.Session s = Native950BossInstances.of(a.player);
        WorldObject gap = Native950BossSeamAcceptance.objectAt(130678, s.instance().tileOf(Native950BNakatra.GAP_TILE));
        a.move(s.instance().tileOf(new WorldTile(5663, 1350, 1))); safe(1);
        a.clearSaid();
        a.object(gap, 1, 130678); safe(4);
        Native950BNakatraFight f = module.fights.get(s.battle());
        check(f != null && f.phase == 1, "crossing the gap starts the fight");
        return f;
    }
    static void leave() {
        if (a == null || Native950BossInstances.of(a.player) == null) return;
        Native950BossInstances.leave(a.player);
        safe(3);
    }
}
