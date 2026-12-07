package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH solak: Flesh-hatcher Mhekarnahz against the current RS3 wiki (main 37193857, Strategies 37088392, Transcript
 * 36894228, music track 37193344) and the 950 cache (NPC 30823 headbar params 9115/9116, music enums). One solo-together
 * fight through the real Wilderness entrance and ledge; every check is a named scenario decoded from the client's frames
 * (negative control: each scenario fails on master by name).
 */
public final class Native950BFleshHatcherMhekarnahzAuthenticityAcceptance {
    static int checks;
    static final List<String> FAILED = new ArrayList<String>();
    static Native950BossSeamAcceptance.Client A;

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.5));
            Native950World w = Native950World.getInstance();
            w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-mhek-auth-"));
            w.execute(() -> { run(w, store); return null; }).get(900, TimeUnit.SECONDS);
            if (!FAILED.isEmpty()) { System.out.println("FAIL Native950BFleshHatcherMhekarnahzAuthenticityAcceptance: " + FAILED.size() + " scenario(s) failed: " + FAILED); System.exit(1); }
            System.out.println("PASS Native950BFleshHatcherMhekarnahzAuthenticityAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); System.out.println("ok " + (++checks) + " " + why); }
    static void tick(int n) { for (int i = 0; i < n; i++) { if (A != null) A.player.setHitpoints(A.player.getMaxHitpoints()); Native950BossSeamAcceptance.tick(1); } }
    static void scenario(String name, Runnable body) {
        System.out.println("-- scenario: " + name);
        try { body.run(); } catch (Throwable t) { FAILED.add(name); System.out.println("FAILED scenario '" + name + "': " + t); }
    }
    static List<Native950BossSeamAcceptance.Frame> since(int mark) { return new ArrayList<Native950BossSeamAcceptance.Frame>(A.frames.subList(mark, A.frames.size())); }
    /** The fills of headbar {@code type} in NPC_INFO frames: the 950 hitbar block is [type smart][cycle 0][delay 0][fill+128]. */
    static TreeSet<Integer> bars(List<Native950BossSeamAcceptance.Frame> fs, int type) {
        TreeSet<Integer> fills = new TreeSet<Integer>();
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.NPC_INFO)
            for (int fill = 0; fill <= 255; fill++)
                if (Native950BFleshHatcherMhekarnahzVisualsAcceptance.contains(f.body, new byte[]{(byte) type, 0, 0, (byte) (fill + 128)})) fills.add(fill);
        return fills;
    }
    /** MUSIC packets: [archive BE32][128 - volume]. */
    static List<Integer> music(List<Native950BossSeamAcceptance.Frame> fs) {
        List<Integer> out = new ArrayList<Integer>();
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.MUSIC && f.body.length >= 4)
            out.add(((f.body[0] & 255) << 24) | ((f.body[1] & 255) << 16) | ((f.body[2] & 255) << 8) | (f.body[3] & 255));
        return out;
    }

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        w.addAuthoredNpc(bank, null, 0);
        A = new Native950BossSeamAcceptance.Client(w, "mhek-auth", 1, new int[]{17, 19, 31, 53}, Native950BFleshHatcherMhekarnahzAcceptance.OUTSIDE, content, store, bank);
        try {
            Native950BFleshHatcherMhekarnahz m = (Native950BFleshHatcherMhekarnahz) Native950BossRegistry.module(Native950BFleshHatcherMhekarnahz.KEY);
            check(m != null, "Flesh-hatcher Mhekarnahz registered " + Native950BossRegistry.failures());
            m.verifyCacheBindings();
            A.player.getCombatDefinitions().setAutoRetaliate(false);
            for (int skill = 0; skill < 29; skill++) Native950KingBlackDragonAcceptance.level(A.player, skill, 99);
            WorldObject entrance = Native950BossSeamAcceptance.objectAt(134744, Native950BFleshHatcherMhekarnahzAcceptance.ENTRANCE);
            A.object(entrance, 2, 134744); tick(4);
            WorldObject ledge = Native950BossSeamAcceptance.objectAt(134746, Native950BFleshHatcherMhekarnahzAcceptance.LEDGE);
            int mark = A.frames.size();
            final Native950BFleshHatcherMhekarnahzEncounter e = Native950BFleshHatcherMhekarnahzVisualsAcceptance.jump(m, A, ledge);
            e.fight.setNextAttack(100000);
            tick(3);
            final List<Native950BossSeamAcceptance.Frame> jumped = since(mark);

            scenario("M9-music: the Flesh-hatcher Mhekarnahz track plays and unlocks during the fight", () -> {
                check(music(jumped).contains(84946), "MUSIC packet archive 84946 (track 1610) after the jump " + music(jumped));
                check(Native950MusicPlayer.isUnlocked(A.player, 1610), "track 1610 unlocked");
            });
            scenario("M6-ability-bar: the bar above the boss fills with the four autos, then empties for the special", () -> {
                e.rotation.autos = 0; e.rotation.special = 0; e.series.clear();
                int at = A.frames.size();
                e.fight.setNextAttack(0); tick(1);
                TreeSet<Integer> one = bars(since(at), 43);
                check(one.contains(63), "headbar 43 at 1/4 after the first auto " + one);
                tick(5); tick(5); tick(5);
                TreeSet<Integer> four = bars(since(at), 43);
                check(four.contains(127) && four.contains(191) && four.contains(255), "the bar reaches 2/4, 3/4 and full on the next autos " + four);
                int special = A.frames.size();
                tick(5);
                check("square".equals(e.lastAction), "the full bar completes into the square telegraph (" + e.lastAction + ")");
                TreeSet<Integer> after = bars(since(special), 43);
                check(after.contains(0), "the bar empties as the special executes " + after);
                e.fight.setNextAttack(100000); tick(8);
            });
            scenario("M3-shout: the special's shout is also printed in the chat box", () -> {
                String line = "<col=ffff00>Flesh-hatcher Mhekarnahz</col>: <col=99ff99>SKREEEEHHHHhhhkkhh!</col>";
                boolean found = false; for (String msg : A.messages()) if (msg.equals(line)) found = true;
                check(found, "Transcript 'Before launching a square telegraphing attack' chat line " + A.messages());
            });
            scenario("M7-sac-timer: each warped flesh sac shows its blue timer bar", () -> {
                int at = A.frames.size();
                e.minions(); tick(6);
                try {
                    TreeSet<Integer> fills = bars(since(at), 46);
                    check(fills.size() >= 3 && fills.first() < fills.last(), "headbar 46 rises over the sac timer " + fills);
                } finally {
                    for (NPC sac : new ArrayList<NPC>(e.minions)) { sac.setHitpoints(1); w.nativeCombat().abilityHit(A.player, sac, 100, false, Hit.HitLook.RANGE_DAMAGE, 1); }
                    tick(4); e.fight.setNextAttack(100000);
                }
            });
            scenario("M4/M5-kill: transcript completion and kill-count lines", () -> {
                e.fight.setNextAttack(100000);
                e.boss.setHitpoints(50); A.clearSaid();
                w.nativeCombat().abilityHit(A.player, e.boss, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1);
                tick(1);
                check(e.complete, "the kill completes the encounter");
                boolean record = false; for (String msg : A.messages()) if (msg.startsWith("<col=f8d918>Completion Time: ") && msg.endsWith(" - New Personal Record!</col>")) record = true;
                check(record, "first kill: 'Completion Time: [time] - New Personal Record!' in #F8D918 " + A.messages());
                check(A.messages().contains("You have killed 1 Flesh-hatcher Mhekarnahz."), "'You have killed [number] Flesh-hatcher Mhekarnahz.' " + A.messages());
                tick(8);
            });
            check(Native950BossHooks.failures().isEmpty(), "no boss hook failures " + Native950BossHooks.failures());
        } finally { w.releaseForTest(A.session); A.released = true; }
    }

    private Native950BFleshHatcherMhekarnahzAuthenticityAcceptance() { }
}
