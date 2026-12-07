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
 * BOSSAUTH telos: the Fight Cave / TzTok-Jad against the current RS3 wiki (TzTok-Jad; TzHaar Fight Cave;
 * Transcript:TzHaar-Mej-Jal, fetched 4 Oct 2026). One real session, the real cave entrance/exit objects and the real wave run;
 * scenarios are isolated and reported by name. Only master APIs are used, so this program against master's classes is the
 * negative control.
 */
public final class Native950BTztokJadAuthenticityAcceptance {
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
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.2));
            Native950World w = Native950World.getInstance(); w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-jad-authenticity-"));
            w.execute(() -> { run(w, store); return null; }).get(1800, TimeUnit.SECONDS);
            System.out.println("scenarios passed " + PASSED.size() + ", failed " + FAILED.size() + (FAILED.isEmpty() ? "" : ": " + FAILED));
            if (!FAILED.isEmpty()) { System.out.println("FAIL Native950BTztokJadAuthenticityAcceptance"); System.exit(1); }
            System.out.println("PASS Native950BTztokJadAuthenticityAcceptance: " + checks + " checks, " + PASSED.size() + " scenarios");
            System.exit(0);
        } catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
    }

    static Native950World w; static Native950BossSeamAcceptance.Client a; static Player p; static Native950BTztokJad module;
    static final String WAVE_ONE = "You're on your own now, JalYt. Prepare to fight for your life!", JAD = "Look out, here comes TzTok-Jad!",
        WON = "You even defeated TzTok-Jad, I am most impressed! Please accept this gift as a reward.", TOKKUL = "Well done in the cave, here take Tokkul as reward.";
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void safe(int n) { for (int i = 0; i < n; i++) { p.setHitpoints(p.getMaxHitpoints()); tick(1); } }

    static void run(Native950World world, Native950SaveStore store) throws Exception {
        w = world;
        Native950BossHooks.preload(); w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC banker = NPC.createNative950Diagnostic(394, new WorldTile(3217, 3257, 0)); w.addAuthoredNpc(banker, null, 0);
        a = new Native950BossSeamAcceptance.Client(w, "jad-auth", 1, new int[]{13, 19, 5, 41}, Native950BTztokJad.OUTSIDE, content, store, banker);
        p = a.player;
        try {
            module = (Native950BTztokJad) Native950BossRegistry.module("tztok-jad");
            check(module != null, "the Fight Cave module is registered");
            for (int skill : new int[]{Skills.ATTACK, Skills.STRENGTH, Skills.HITPOINTS, Skills.DEFENCE, Skills.PRAYER}) Native950KingBlackDragonAcceptance.level(p, skill, 99);
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1277)); p.getAppearence().generateAppearenceData(); p.getCombatDefinitions().setAutoRetaliate(false);
            safe(3);
            scenario("TzHaar-Mej-Jal opens wave 1 with his chathead line (Transcript:TzHaar-Mej-Jal)", Native950BTztokJadAuthenticityAcceptance::waveOne);
            scenario("wave 63: 'Look out, here comes TzTok-Jad!' is Mej-Jal's chathead line, not a chat message", Native950BTztokJadAuthenticityAcceptance::waveSixtyThree);
            scenario("defeating TzTok-Jad: Mej-Jal's reward line once the player is outside", Native950BTztokJadAuthenticityAcceptance::won);
            scenario("leaving through the exit with Tokkul: 'Well done in the cave, here take Tokkul as reward.'", Native950BTztokJadAuthenticityAcceptance::leftWithTokkul);
            check(Native950BossHooks.failures().isEmpty(), "no boss hook failures " + Native950BossHooks.failures());
            a.healthy("Fight Cave authenticity");
        } finally { w.releaseForTest(a.session); a.released = true; }
    }

    static int indexOf(byte[] hay, byte[] needle) { outer: for (int i = 0; i + needle.length <= hay.length; i++) { for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer; return i; } return -1; }
    /** Frames since {@code from} that carry {@code text}: [as a game message, as anything else (the dialogue's interface text)]. */
    static boolean[] carried(int from, String text) {
        byte[] needle = text.getBytes(Charset.forName("windows-1252")); boolean message = false, dialogue = false;
        for (Native950BossSeamAcceptance.Frame f : a.frames.subList(from, a.frames.size())) if (indexOf(f.body, needle) >= 0) { if (f.kind == ServerPacket.MESSAGE_GAME) message = true; else dialogue = true; }
        return new boolean[]{message, dialogue};
    }
    static Native950BossWaves.Run enter() {
        Native950BossWaves.Run old = Native950BossWaves.of(p); if (old != null) { Native950BossWaves.stop(p, false); safe(3); }
        if (Native950BossWaves.resumeWave(p, "tztok-jad") != 0) Native950BossWaves.saveResume(p, "tztok-jad", 0);
        if (!p.matches(Native950BTztokJad.OUTSIDE)) { a.move(Native950BTztokJad.OUTSIDE); safe(2); }
        WorldObject entry = Native950BossSeamAcceptance.objectAt(9356, new WorldTile(4605, 5128, 0));
        check(entry != null, "the real cave entrance");
        a.object(entry, 1, 9356); safe(5);
        Native950BossWaves.Run run = Native950BossWaves.of(p);
        check(run != null && run.wave() == 1, "the encrypted entrance starts wave 1");
        return run;
    }

    static void waveOne() {
        int from = a.frames.size();
        enter();
        boolean[] c = carried(from, WAVE_ONE);
        check(c[1] && p.getDialogueManager().hasDialogue(), "\"" + WAVE_ONE + "\" opens as Mej-Jal's dialogue");
        check(!c[0], "it is not a plain chat message");
        p.getDialogueManager().finishDialogue();
    }

    static void waveSixtyThree() {
        Native950BossWaves.Run run = Native950BossWaves.of(p); if (run == null) run = enter();
        int from = a.frames.size();
        run.start(63); safe(3);
        boolean[] c = carried(from, JAD);
        check(c[1], "\"" + JAD + "\" opens as Mej-Jal's dialogue");
        check(!c[0], "it is not a plain chat message");
        p.getDialogueManager().finishDialogue();
    }

    static void won() {
        Native950BossWaves.Run run = Native950BossWaves.of(p);
        if (run == null || run.wave() != 63) { run = run == null ? enter() : run; run.start(63); safe(3); }
        NPC jad = null; for (NPC n : run.battle().npcs()) if (n.getId() == 2745) jad = n;
        check(jad != null, "TzTok-Jad is in the cave");
        a.move(new WorldTile(jad.getX() - 1, jad.getY(), jad.getPlane())); jad.setHitpoints(1); safe(2);
        w.nativeCombat().rollsForTest(new Native950MeleeCombat.Rolls() { public boolean accurate(long x, long y) { return true; } public int damage(int max) { return 10000; } public double round() { return 0; } });
        a.npc(jad, 2);
        for (int n = 0; n < 20 && !jad.isDead(); n++) safe(1);
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        check(jad.isDead(), "TzTok-Jad dies");
        int from = a.frames.size();
        for (int n = 0; n < 20 && Native950BossWaves.of(p) != null; n++) safe(1);
        safe(4);
        check(Native950BossWaves.of(p) == null && p.getInventory().items.getNumberOf(6570) >= 1, "the run completes with the fire cape");
        boolean[] c = carried(from, WON);
        check(c[1], "\"" + WON + "\" opens as Mej-Jal's dialogue outside the cave");
        check(!c[0], "it is not a plain chat message");
        p.getDialogueManager().finishDialogue();
    }

    static void leftWithTokkul() {
        Native950BossWaves.Run run = enter(); safe(2);
        p.getDialogueManager().finishDialogue();
        int tokkul = p.getInventory().items.getNumberOf(6529);
        WorldTile exitTile = run.session().instance().tileOf(new WorldTile(4460, 5182, 0));
        WorldObject exit = Native950BossSeamAcceptance.objectAt(9357, exitTile);
        check(exit != null, "the cave exit");
        int from = a.frames.size();
        a.object(exit, 1, 9357);
        for (int n = 0; n < 12 && Native950BossWaves.of(p) != null; n++) safe(1);
        safe(4);
        check(Native950BossWaves.of(p) == null, "the exit ends the run");
        check(p.getInventory().items.getNumberOf(6529) - tokkul == 128, "wave 1 pays 128 Tokkul (" + (p.getInventory().items.getNumberOf(6529) - tokkul) + ")");
        boolean[] c = carried(from, TOKKUL);
        check(c[1], "\"" + TOKKUL + "\" opens as Mej-Jal's dialogue");
        p.getDialogueManager().finishDialogue();
    }
}
