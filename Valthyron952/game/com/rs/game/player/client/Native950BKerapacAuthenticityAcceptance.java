package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH fronts: Kerapac's audio and chat as the wiki gives them, on the wire.
 * <ul>
 *   <li>Music: "List of boss music" - Kerapac, the bound: "The Cursed Warrior" (950 enum 1345 track 1545 -> 1351 archive 78574),
 *       streamed in the colosseum (map square 1282).</li>
 *   <li>Voice-overs: every spoken line plays its in-game take (Transcript:Nodon Front 36867275; ids from the wiki File pages'
 *       {@code {{Voice license|Kerapac|id=N}}}) as VORBIS_SPEECH_SOUND on the tick he says it.</li>
 *   <li>Chat lines: "seen as both chat and overhead message", speaker #DEC510 and line #99FF99; the phase messages #FFD700 and
 *       "Kerapac becomes enraged!" #00FF00; the phase-3 line keeps the transcript's {{Sic|IT'S}}.</li>
 *   <li>Warp Time's own buff-bar entry (struct 45399, ten-second countdown) while a snapshot is armed.</li>
 * </ul>
 * Run with {@code -Dfronts.soft=true} to list every failing check (negative control) instead of stopping at the first.
 */
public final class Native950BKerapacAuthenticityAcceptance {
    static int checks, failed;
    static final boolean SOFT = Boolean.getBoolean("fronts.soft");
    static final List<String> FAILURES = new ArrayList<String>();
    static void check(boolean ok, String why) {
        checks++;
        if (ok) { System.out.println("ok " + checks + " " + why); return; }
        failed++; FAILURES.add(why); System.out.println("FAILED " + checks + " " + why);
        if (!SOFT) throw new AssertionError(why);
    }
    static final String KEY = "kerapac";
    static final String K = "<col=dec510>Kerapac:</col> <col=99ff99>";

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.3));
            Native950World world = Native950World.getInstance();
            world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-kerapac-auth-"));
            world.execute(() -> { run(world, store); return null; }).get(900, TimeUnit.SECONDS);
            if (failed > 0) { System.out.println("FAIL Native950BKerapacAuthenticityAcceptance: " + failed + " of " + checks + " checks failed: " + FAILURES); System.exit(1); }
            System.out.println("PASS Native950BKerapacAuthenticityAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void safe(Native950BossSeamAcceptance.Client a, int n) { for (int i = 0; i < n; i++) { a.player.setHitpoints(a.player.getMaxHitpoints()); a.player.getPrayer().closeAllPrayers(); tick(1); } }
    static int mark(Native950BossSeamAcceptance.Client a) { a.drain(); return a.frames.size(); }
    /** The first four body bytes (a big-endian id) of every {@code kind} frame received since {@code from}. */
    static List<Integer> ids(Native950BossSeamAcceptance.Client a, ServerPacket kind, int from) {
        a.drain();
        List<Integer> out = new ArrayList<Integer>();
        for (int i = from; i < a.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = a.frames.get(i);
            if (f.kind != kind || f.body.length < 4) continue;
            out.add(((f.body[0] & 255) << 24) | ((f.body[1] & 255) << 16) | ((f.body[2] & 255) << 8) | (f.body[3] & 255));
        }
        return out;
    }
    static List<Integer> voices(Native950BossSeamAcceptance.Client a, int from) { return ids(a, ServerPacket.VORBIS_SPEECH_SOUND, from); }
    /** Stops Kerapac starting anything new so one mechanic can be driven directly. */
    static void hold(Native950BKerapacEncounter e) { e.fight.setNextAttack(10000); e.busyUntil = Long.MAX_VALUE; }

    static void run(Native950World world, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        Native950BKerapac m = (Native950BKerapac) Native950BossRegistry.module(KEY);
        check(m != null, "Kerapac module registered " + Native950BossRegistry.failures());
        m.verifyCacheBindings();
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        world.addAuthoredNpc(bank, null, 0);
        Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(world, "kerauth-a", 1, new int[]{7, 19, 33, 43}, Native950BKerapac.OUTSIDE, content, store, bank);
        try {
            for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(a.player, skill, 99);
            a.player.getCombatDefinitions().setAutoRetaliate(false);
            a.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(861));
            a.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS, new Item(882, 10000));
            a.player.getAppearence().generateAppearenceData();
            world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);

            // ---- entry: gateway Enter -> 1591 -> Start (encrypted)
            WorldObject gate = Native950BossSeamAcceptance.objectAt(Native950BKerapac.GATEWAY, Native950BKerapac.GATEWAY_TILE);
            check(gate != null, "Colosseum gateway 120046");
            int arrival = mark(a);
            a.object(gate, 1, Native950BKerapac.GATEWAY);
            safe(a, 3);
            Native950BossInstanceWindowAcceptance.awaitWindow(a);
            Native950BossInstanceWindowAcceptance.startOpen(a);
            safe(a, 4);
            Native950BossInstances.Session s = Native950BossInstances.of(a.player);
            check(s != null && KEY.equals(s.key()), "encrypted Enter + Start creates the colosseum instance");
            Native950BKerapacEncounter e = m.encounter(a.player);
            check(e != null && e.phase == 0, "Kerapac waits over the drain");

            // ---- music: The Cursed Warrior (archive 78574)
            List<Integer> music = ids(a, ServerPacket.MUSIC, arrival);
            check(music.contains(78574), "the colosseum streams The Cursed Warrior (MUSIC archive 78574); received " + music);

            // ---- the start line (drain)
            a.move(e.real(356, 159));
            safe(a, 2);
            a.clearSaid();
            int at = mark(a);
            a.move(e.real(350, 156));
            safe(a, 1);
            check(e.tank == a.player, "the first player at the drain becomes the tank");
            check(voices(a, at).contains(50460), "the start line plays its in-game take 50460 " + voices(a, at));
            check(a.said(K + "No... Always you... Can't you just let it be, World Guardian?</col>"), "start line in chat with the transcript colours " + a.messages());
            safe(a, 3);
            check(e.npc != null && e.fight != null, "Kerapac leaps down");
            hold(e);

            // ---- Shatter / Jumping Slam / Lightning Strike voices
            at = mark(a); a.clearSaid();
            e.shatter(); hold(e); safe(a, 1);
            check(voices(a, at).contains(50455), "Shatter plays 50455 " + voices(a, at));
            check(a.said(K + "I'll tear right through you.</col>"), "Shatter chat line");
            safe(a, 14); e.clearHazards(true); hold(e);
            at = mark(a); a.clearSaid();
            e.startSlams(); safe(a, 1);
            List<Integer> slam = voices(a, at);
            boolean breakLine = a.said(K + "You will break beneath me.</col>"), placeLine = a.said(K + "I will put you in your place.</col>");
            check(breakLine && slam.contains(50486) && !slam.contains(50438) || placeLine && slam.contains(50438) && !slam.contains(50486),
                    "the slam line and its own take agree (break " + breakLine + ", place " + placeLine + ", voices " + slam + ")");
            e.endSlams(); e.rooted = false; e.slam = 0; hold(e); safe(a, 6); e.clearHazards(true); hold(e);
            at = mark(a); a.clearSaid();
            e.lightning(); safe(a, 1);
            check(voices(a, at).contains(50476), "Lightning Strike plays 50476 " + voices(a, at));
            check(a.said(K + "Witness the power of the Staff.</col>"), "Lightning Strike chat line (Transcript:Nodon Front)");
            safe(a, 6); e.clearHazards(true); hold(e);

            // ---- phase 2: line + take, then the split line and the gold messages
            at = mark(a); a.clearSaid();
            e.startTransition(); safe(a, 1);
            check(voices(a, at).contains(50461), "phase 2 line plays 50461 " + voices(a, at));
            for (int i = 0; i < 40 && e.transition; i++) safe(a, 1);
            check(e.phase == 2, "phase 2 began");
            check(voices(a, at).contains(50468), "The time threads have split! plays its in-game take 50468 " + voices(a, at));
            check(a.said("<col=ffd700>Kerapac overcharging the needle grants you some of its power.</col>")
                    && a.said("<col=ffd700>Use Warp Time to create a snapshot in time, then rewind yourself back to your prior state..</col>"),
                    "the phase 2 messages in gold (#FFD700) " + a.messages());
            hold(e);

            // ---- Warp Time: its buff entry while armed, gone on restore
            Native950BuffBar.bootstrap(a.player);
            String refusal = e.warpTime(a.player);
            check(refusal == null, "Warp Time arms in phase 2 (" + refusal + ")");
            check(Native950BuffBar.shown(a.player, 45399) > 0, "the Warp Time buff (struct 45399) shows its countdown (" + Native950BuffBar.shown(a.player, 45399) + ")");
            safe(a, 18);
            check(Native950BuffBar.shown(a.player, 45399) <= 0, "the buff is cleared when the snapshot restores (" + Native950BuffBar.shown(a.player, 45399) + ")");
            hold(e);

            // ---- phase 3 (IT'S) and normal phase 4
            at = mark(a); a.clearSaid();
            e.startTransition(); safe(a, 1);
            check(voices(a, at).contains(50440), "phase 3 line plays 50440 " + voices(a, at));
            check(a.said(K + "I... can... contain... ALL. IT'S. POWER.</col>"), "phase 3 line as the transcript prints it (sic IT'S) " + a.messages());
            for (int i = 0; i < 40 && e.transition; i++) safe(a, 1);
            hold(e);
            at = mark(a); a.clearSaid();
            e.startTransition();
            for (int i = 0; i < 40 && e.transition; i++) safe(a, 1);
            check(e.phase == 4, "normal phase 4 began");
            check(voices(a, at).contains(50449), "phase 4 line plays 50449 " + voices(a, at));
            check(a.said("<col=00ff00>Kerapac becomes enraged!</col>"), "Kerapac becomes enraged! in green (#00FF00) " + a.messages());
            hold(e);

            // ---- a player killed: one of the four lines with its own take ("Inevitable." with the pinned RNG)
            at = mark(a); a.clearSaid();
            e.playerDied(e.fight, a.player);
            safe(a, 1);
            check(a.said(K + "Inevitable.</col>") && voices(a, at).contains(50456), "killing a player: Inevitable. plays 50456 " + voices(a, at) + " " + a.messages());
            e.tank = a.player;

            // ---- the end line
            at = mark(a); a.clearSaid();
            e.fight.npc().setHitpoints(1);
            world.nativeCombat().abilityHit(a.player, e.npc, 100000, false, com.rs.game.Hit.HitLook.RANGE_DAMAGE, 1);
            safe(a, 3);
            check(e.complete, "Kerapac is defeated");
            check(voices(a, at).contains(50463), "the end line plays its in-game take 50463 " + voices(a, at));
            check(a.said(K + "NO! Let me die! JUST LET ME DIE!</col>"), "the end line in chat");

            check(Native950BossHooks.failures().isEmpty(), "no isolated boss hook failures " + Native950BossHooks.failures());
            a.healthy("Kerapac authenticity");
        } finally {
            world.releaseForTest(a.session); a.released = true;
        }
    }
}
