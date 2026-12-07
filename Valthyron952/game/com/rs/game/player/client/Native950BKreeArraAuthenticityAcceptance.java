package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH zaros: Kree'arra presentation against the legacy role evidence the GWD1 dossier cites (Kreearra.java: magic tornado
 * 1198 + impact 1196 on its target, ranged tornado 1197 without one; KreeArra.sendDeath: 17398 + spot 3350), through the real
 * public chamber, real ticks and decoded PLAYER_INFO / NPC_INFO / MAP_PROJANIM frames. Master symbols only (negative control).
 */
public final class Native950BKreeArraAuthenticityAcceptance {
    static Native950World w; static final List<String> failed = new ArrayList<String>();

    public static void main(String[] args) throws Exception {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true"); System.setProperty(Native950World.SPAWNS_PROPERTY, "true"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            w = Native950World.getInstance(); w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-kree-auth-"));
            w.execute(() -> { run(store); return null; }).get(900, TimeUnit.SECONDS);
        } catch (Throwable t) { t.printStackTrace(); failed.add("bootstrap: " + t); }
        if (failed.isEmpty()) { System.out.println("PASS Native950BKreeArraAuthenticityAcceptance: " + Native950BNexAuthenticityAcceptance.checks + " checks"); System.exit(0); }
        System.out.println("FAIL Native950BKreeArraAuthenticityAcceptance: " + failed.size() + " scenario(s) failed: " + failed);
        System.exit(1);
    }

    static void run(Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        Native950Gwd1Room r = Native950Gwd1Room.ALL[2];
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0)); w.addAuthoredNpc(bank, null, 0);
        Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(w, "kreeauth", 91, new int[]{67, 23, 11, 5}, r.lobby, content, store, bank);
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Player p = a.player;
        for (int skill : new int[]{Skills.STRENGTH, Skills.AGILITY, Skills.RANGE, Skills.HITPOINTS, Skills.PRAYER}) Native950KingBlackDragonAcceptance.level(p, skill, 99);
        Native950KingBlackDragonAcceptance.level(p, Skills.DEFENCE, 1); p.getCombatDefinitions().setAutoRetaliate(false);
        tick(3); a.move(r.lobby); tick(2);
        WorldObject door = Native950BossSeamAcceptance.objectAt(r.door, r.doorTile);
        Native950BSysGwd1Dungeon.setCount(p, r.faction, 80); a.object(door, 2, r.door); tick(15);
        check(r.area.contains(p), "public entry into Kree'arra's chamber");
        NPC kree = null; for (NPC n : w.nativeNpcs()) if (n != null && n.getId() == r.id && r.area.contains(n)) kree = n;
        check(kree != null && w.nativeCombat().fight(kree) != null, "Kree'arra stands in the chamber with his encounter");
        final NPC boss = kree; final Native950BossFight f = w.nativeCombat().fight(boss);
        scenario("the ranged tornado (1197) lands without the magic impact 1196", () -> volley(a, boss, f, .1, 1197, false));
        scenario("the magic tornado (1198) lands with impact 1196 (positive control)", () -> volley(a, boss, f, .9, 1198, true));
        scenario("Kree'arra's death plays spot 3350", () -> {
            p.setNextWorldTile(new WorldTile(boss.getX() - 3, boss.getY() + 1, boss.getPlane())); tick(2);
            a.npc(boss, 2); tick(2); w.nativeCombat().stop(p); f.setNextAttack(100000);
            boss.setHitpoints(1); int from = drain(a);
            w.nativeCombat().abilityHit(p, boss, 1000, false, com.rs.game.Hit.HitLook.RANGE_DAMAGE, 1);
            for (int t = 0; t < 4; t++) { p.setHitpoints(p.getMaxHitpoints()); tick(1); }
            List<Native950BossSeamAcceptance.Frame> fs = Native950BNexAuthenticityAcceptance.frames(a, from);
            check(boss.isDead() || boss.hasFinished() || Native950BNexAuthenticityAcceptance.npcAnim(fs, 17398), "Kree'arra died (17398)");
            check(Native950BNexAuthenticityAcceptance.npcSpot(fs, 3350), "NPC_INFO carries spot 3350 at the death");
        });
        check(Native950BossHooks.failures().isEmpty(), "no isolated boss hook failures " + Native950BossHooks.failures());
        w.releaseForTest(a.session); a.released = true;
    }

    /** One volley at a distant player with the style roll pinned; the impact is looked for until the tornado has landed. */
    static void volley(Native950BossSeamAcceptance.Client a, NPC boss, Native950BossFight f, double unit, int projectile, boolean impact) throws Exception {
        Player p = a.player;
        p.setNextWorldTile(new WorldTile(boss.getX() - 5, boss.getY() + 1, boss.getPlane())); tick(2);
        java.lang.reflect.Field rf = Native950BossBattle.class.getDeclaredField("random"); rf.setAccessible(true); rf.set(f.battle(), Native950BossRandom.scripted(unit));
        for (NPC n : w.nativeNpcs()) if (n != null && n != boss && Native950BossBattle.of(n) == f.battle() && w.nativeCombat().fight(n) != null) w.nativeCombat().fight(n).setNextAttack(100000);
        f.setTarget(p); f.setNextAttack(0); int from = drain(a);
        List<Native950BossSeamAcceptance.Frame> fs = new ArrayList<Native950BossSeamAcceptance.Frame>();
        for (int t = 0; t < 7; t++) { p.setHitpoints(p.getMaxHitpoints()); tick(1); if (t == 0) f.setNextAttack(100000); }
        fs = Native950BNexAuthenticityAcceptance.frames(a, from);
        check(Native950BNexAuthenticityAcceptance.proj(fs, projectile) >= 1, "MAP_PROJANIM " + projectile + " (the volley)");
        check(Native950BNexAuthenticityAcceptance.playerSpot(fs, 1196) == impact, "impact 1196 on the target: " + (impact ? "present" : "absent"));
    }

    interface Body { void run() throws Exception; }
    static void scenario(String name, Body body) {
        try { body.run(); System.out.println("SCENARIO PASS " + name); }
        catch (Throwable t) { failed.add(name); System.out.println("SCENARIO FAIL " + name + ": " + t); t.printStackTrace(System.out); }
    }
    static int drain(Native950BossSeamAcceptance.Client c) { c.drain(); return c.frames.size(); }
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void check(boolean pass, String text) { Native950BNexAuthenticityAcceptance.check(pass, text); }
}
