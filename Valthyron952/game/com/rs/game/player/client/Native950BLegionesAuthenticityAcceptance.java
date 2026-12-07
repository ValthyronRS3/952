package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH solak: Legiones against the current RS3 wiki (Legiones/Strategies 37191966, Legio Sextus 37156438). Real
 * encrypted entry through each laboratory door, real ticks; each check is a named scenario (negative control: every
 * scenario fails on master by name).
 */
public final class Native950BLegionesAuthenticityAcceptance {
    static int checks;
    static final List<String> FAILED = new ArrayList<String>();
    static Native950BossSeamAcceptance.Client A;
    static Native950World W;

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.3));
            Native950World w = Native950World.getInstance();
            w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-legiones-auth-"));
            w.execute(() -> { run(w, store); return null; }).get(900, TimeUnit.SECONDS);
            if (!FAILED.isEmpty()) { System.out.println("FAIL Native950BLegionesAuthenticityAcceptance: " + FAILED.size() + " scenario(s) failed: " + FAILED); System.exit(1); }
            System.out.println("PASS Native950BLegionesAuthenticityAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); System.out.println("ok " + (++checks) + " " + why); }
    /** Real ticks; the player is healed before each one (stacked lightning would otherwise kill them and reset the Legio). */
    static void tick(int n) { for (int i = 0; i < n; i++) { if (A != null) A.player.setHitpoints(A.player.getMaxHitpoints()); Native950BossSeamAcceptance.tick(1); } }
    static void scenario(String name, Runnable body) {
        System.out.println("-- scenario: " + name);
        try { body.run(); } catch (Throwable t) { FAILED.add(name); System.out.println("FAILED scenario '" + name + "': " + t); }
        finally { if (A != null) A.player.setHitpoints(A.player.getMaxHitpoints()); }
    }

    /** Enter laboratory {@code lab} through its real door (encrypted click / item on door); returns the fresh Legio. */
    static Native950BLegionesEncounter enter(int lab) {
        A.move(Native950BLegiones.outside(lab)); tick(3);
        WorldObject door = Native950BLegionesAcceptance.door(lab);
        check(door != null, "door " + lab);
        A.itemOnObject(28445, door); tick(5);
        Native950BossInstances.Session s = Native950BossInstances.of(A.player);
        check(s != null && "legiones".equals(s.key()), "entered laboratory " + lab);
        NPC boss = Native950BLegionesAcceptance.find(s, lab);
        check(boss != null, "Legio " + (17149 + lab) + " spawned");
        return (Native950BLegionesEncounter) s.battle().fight(boss).encounter();
    }
    static void leave() { Native950BossInstances.leave(A.player); tick(4); }
    static Native950BossFight fight(Native950BLegionesEncounter e) { Native950BossInstances.Session s = Native950BossInstances.of(A.player); return s.battle().fight(Native950BLegionesAcceptance.find(s, e.lab)); }
    static void hold(Native950BossFight f) { f.setNextAttack(100000); }

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        W = w;
        Native950BossHooks.preload();
        Native950BLegiones module = (Native950BLegiones) Native950BossRegistry.module("legiones");
        check(module != null, "Legiones registered " + Native950BossRegistry.failures());
        module.verifyCacheBindings();
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        w.addAuthoredNpc(bank, null, 0);
        A = new Native950BossSeamAcceptance.Client(w, "legio-auth", 1, new int[]{51, 57, 61, 63}, Native950BLegiones.outside(0), content, store, bank);
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        A.give(28445, 12); tick(2);
        Native950BKalphiteQueenAcceptance.prepare(A.player);
        Native950KingBlackDragonAcceptance.level(A.player, Skills.SLAYER, 99);
        try {
            scenario("L7-threshold: the 75% ability fires only once Primus is BELOW 75% (22,499)", () -> {
                Native950BLegionesEncounter e = enter(0); Native950BossFight f = fight(e); NPC boss = f.npc();
                A.move(new WorldTile(boss.getX() - 2, boss.getY(), boss.getPlane())); tick(3); hold(f);
                boss.setHitpoints(2250); tick(2);   // exactly 22,500 LP = 75%
                check(e.phase == 0, "at exactly 75% (22,500 LP) no ability yet (phase " + e.phase + ")");
                boss.setHitpoints(2249); tick(2);   // 22,490 LP
                check(e.phase == 1, "below 75% the first ability fires (phase " + e.phase + ")");
                leave();
            });
            scenario("L9-quartus: the pull lightning is on top of Quartus's regular attacks", () -> {
                Native950BLegionesEncounter e = enter(3); Native950BossFight f = fight(e); NPC boss = f.npc();
                A.move(new WorldTile(boss.getX() - 4, boss.getY(), boss.getPlane())); tick(3);
                f.setNextAttack(4); long due = f.nextAttackTick();
                boss.setHitpoints(2249); tick(1);
                check(e.phase == 1, "Quartus pulled at 75%");
                check(f.nextAttackTick() == due, "the regular attack keeps its tick (" + due + "), it is not pushed to " + f.nextAttackTick());
                hold(f); tick(4); leave();
            });
            scenario("L10-sextus: Sextus's bolts persist until three are on the field", () -> {
                Native950BLegionesEncounter e = enter(5); Native950BossFight f = fight(e); NPC boss = f.npc();
                A.move(new WorldTile(boss.getX() - 3, boss.getY(), boss.getPlane())); A.npc(boss, 2); tick(3); hold(f);
                WorldTile spot = new WorldTile(A.player);
                int before = e.bolts.size(); e.lightning(f, spot);
                tick(15);   // warning + five 3-tick cycles: an ordinary bolt is gone after one cycle
                check(e.bolts.size() == before + 1, "every Sextus bolt still loops after 15 ticks (" + e.bolts.size() + " of " + (before + 1) + ")");
                A.move(spot); int lost = 0;
                for (int i = 0; i < 4; i++) { A.player.setHitpoints(A.player.getMaxHitpoints()); Native950BossSeamAcceptance.tick(1); lost += A.player.getMaxHitpoints() - A.player.getHitpoints(); }
                check(lost > 0, "the persisting bolts still damage the player standing in them (" + lost + " engine HP over 4 ticks)");
                e.lightning(f, spot); e.lightning(f, spot); e.lightning(f, spot);
                check(e.bolts.size() == 3, "a fourth bolt replaces the eldest (" + e.bolts.size() + ")");
                hold(f); leave();
            });
            scenario("L6-second-strike: the second lightning lands on the spot the player clicked", () -> {
                Native950BLegionesEncounter e = enter(0); Native950BossFight f = fight(e); NPC boss = f.npc();
                A.move(new WorldTile(boss.getX() - 3, boss.getY(), boss.getPlane())); A.npc(boss, 2); tick(4); hold(f);
                e.cycle = 0; f.setNextAttack(0); tick(1); hold(f);
                Native950BLegionesEncounter.Bolt first = e.bolts.isEmpty() ? null : e.bolts.get(e.bolts.size() - 1);
                check(first != null && first.tile.matches(new WorldTile(A.player)), "the first strike is on the player's tile");
                WorldTile clickedTile = new WorldTile(A.player.getX(), A.player.getY() + 8, A.player.getPlane());
                W.nativeCombat().stop(A.player);
                A.walk(clickedTile.getX(), clickedTile.getY()); tick(1);   // the encrypted walk click
                f.setNextAttack(0); tick(1); hold(f);
                Native950BLegionesEncounter.Bolt second = e.bolts.get(e.bolts.size() - 1);
                check(!A.player.matches(clickedTile), "the player is still on the way (" + new WorldTile(A.player) + ")");
                check(second != first && second.tile.getX() == clickedTile.getX() && second.tile.getY() == clickedTile.getY(), "the second strike lands on the clicked destination " + clickedTile + ", not the player's tile: " + second.tile+ " (state " + e.strikeFrom + "/" + e.clicked + ")");
                hold(f); tick(4); leave();
            });
        } finally { w.releaseForTest(A.session); A.released = true; }
        check(Native950BossHooks.failures().isEmpty(), "no boss hook failures " + Native950BossHooks.failures());
    }

    private Native950BLegionesAuthenticityAcceptance() { }
}
