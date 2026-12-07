package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH vorago (4 Oct 2026): Raksha authenticity checks against the current wiki (Raksha, the Shadow Colossus 37195415,
 * /Strategies 37179725, Transcript 35819855, Orthen Oubliette 37130935, Apex Predator 36833532). Real sessions, encrypted
 * gate/window inputs, real ticks. Soft mode (every check runs; failures listed) so the master run names each difference.
 */
public final class Native950BRakshaAuthenticityAcceptance {
    static int checks;
    static final List<String> FAILED = new ArrayList<>();
    static void check(boolean ok, String why) { checks++; System.out.println((ok ? "ok " : "FAIL ") + checks + " " + why); if (!ok) FAILED.add(checks + " " + why); }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true"); System.setProperty(Native950World.SPAWNS_PROPERTY, "true"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0])); com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.3));
            Native950World w = Native950World.getInstance(); w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-raksha-auth-"));
            w.execute(() -> { run(w, store); return null; }).get(900, TimeUnit.SECONDS);
        } catch (Throwable t) { t.printStackTrace(); FAILED.add("aborted: " + t); }
        System.out.println(FAILED.isEmpty() ? "PASS Native950BRakshaAuthenticityAcceptance: " + checks + " checks"
                : "FAIL Native950BRakshaAuthenticityAcceptance: " + FAILED.size() + " of " + checks + " checks failed: " + FAILED);
        System.exit(FAILED.isEmpty() ? 0 : 1);
    }
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void safe(Player p, int n) { for (int i = 0; i < n; i++) { p.setHitpoints(50000); tick(1); } }
    static void hit(Native950World w, Native950BossSeamAcceptance.Client a, Native950BRakshaFight e, int lp) { w.nativeCombat().abilityHit(a.player, e.npc, lp, false, Hit.HitLook.RANGE_DAMAGE, 1); }

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload(); w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0)); w.addAuthoredNpc(bank, null, 0);
        Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(w, "rauth", 1, new int[]{23, 29, 31, 41}, Native950BRaksha.OUTSIDE, content, store, bank);
        try {
            Native950BRaksha m = (Native950BRaksha) Native950BossRegistry.module("raksha");
            check(m != null, "Raksha module registered");
            Native950BRakshaAcceptance.prepare(a.player);
            WorldObject gate = Native950BossSeamAcceptance.objectAt(Native950BRaksha.GATE, Native950BRaksha.GATE_TILE);
            a.object(gate, 1, Native950BRaksha.GATE); safe(a.player, 4); Native950BossInstanceWindowAcceptance.startSolo(a); safe(a.player, 6);
            Native950BRakshaFight e = m.fight(a.player);
            check(e != null && e.phase == 0, "solo encounter with Raksha shackled");
            // ---- music: the Oubliette plays "Apex Predator" after the quest (treated as complete, DECISIONS #2)
            check(Arrays.asList(Region.getMusicNames(23084)).contains("Apex Predator") && Native950MusicPlayer.isUnlocked(a.player, 1536),
                    "the Orthen Oubliette plays Apex Predator (track 1536: \"continues to play in Orthen Oubliette afterwards\")");
            // ---- wake, phases 1-3, phase 4 lure
            a.clearSaid();
            a.move(Native950BRakshaAcceptance.free(e, new WorldTile(5776, 2847, 1))); safe(a.player, 3); e.busyUntil = Long.MAX_VALUE; safe(a.player, 1);
            check(e.phase == 1 && a.said("The Keeper: The flow has been interrupted! He is roused!"), "Raksha breaks free; the Keeper: \"The flow has been interrupted! He is roused!\"");
            for (int floor : new int[]{60001, 40001}) { e.npc.setHitpoints(floor); Native950BRakshaAcceptance.adjacent(a, e); hit(w, a, e, 1000); safe(a.player, 14); e.fight.setNextAttack(10000); e.busyUntil = Long.MAX_VALUE; }
            e.npc.setHitpoints(20001); Native950BRakshaAcceptance.adjacent(a, e); hit(w, a, e, 1000); safe(a.player, 2);
            a.move(Native950BRakshaAcceptance.free(e, new WorldTile(5752, 2847, 1))); safe(a.player, 4);
            check(e.phase == 4 && a.said("The Keeper: It's too dangerous. I'll open the gates. Lure him through!"), "phase 4 lure: the Keeper's transcript line");
            check(!a.said("Raksha charges towards the western chamber"), "no chat line \"Raksha charges towards the western chamber...\" - that is the transcript's {{Qact}} narration, not a message");
            e.fight.setNextAttack(10000); e.busyUntil = Long.MAX_VALUE;
            // ---- the kill
            e.npc.setHitpoints(1); Native950BRakshaAcceptance.adjacent(a, e); hit(w, a, e, 1000); safe(a.player, 3);
            check(e.complete && a.said("The Keeper: Well done. I will return Raksha to his confinement."), "kill: the Keeper's \"Well done. I will return Raksha to his confinement.\"");
            check(!a.said("Raksha collapses on the ground."), "no chat line \"Raksha collapses on the ground.\" ({{Qact}} narration)");
            safe(a.player, 4);
        } finally { w.releaseForTest(a.session); a.released = true; }
    }
}
