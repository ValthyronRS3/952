package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH vorago (4 Oct 2026): Dagannoth Kings authenticity checks against the current wiki (Dagannoth Kings 37156408,
 * /Strategies 37112626, Supreme 37174152, Prime 37156405, Rex 37156403, Spinolyp 37143989) and the 950 cache (Beasts ability
 * guide structs 30624-30627; boss bar structs 4917-4919). Real sessions, encrypted inputs, real ticks, decoded frames.
 * Soft mode: every check runs and failures are listed (the master run names each missing behaviour).
 */
public final class Native950BDagannothKingsAuthenticityAcceptance {
    static int checks;
    static final List<String> FAILED = new ArrayList<>();
    static void check(boolean ok, String why) { checks++; System.out.println((ok ? "ok " : "FAIL ") + checks + " " + why); if (!ok) FAILED.add(checks + " " + why); }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true"); System.setProperty(Native950World.SPAWNS_PROPERTY, "true"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0])); com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.3));
            Native950World w = Native950World.getInstance(); w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-dk-auth-"));
            w.execute(() -> { run(w, store); return null; }).get(1500, TimeUnit.SECONDS);
        } catch (Throwable t) { t.printStackTrace(); FAILED.add("aborted: " + t); }
        System.out.println(FAILED.isEmpty() ? "PASS Native950BDagannothKingsAuthenticityAcceptance: " + checks + " checks"
                : "FAIL Native950BDagannothKingsAuthenticityAcceptance: " + FAILED.size() + " of " + checks + " checks failed: " + FAILED);
        System.exit(FAILED.isEmpty() ? 0 : 1);
    }
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void safe(Player p, int n) { for (int i = 0; i < n; i++) { p.setHitpoints(50000); tick(1); } }
    static List<NPC> npcs(Native950World w, Native950BossInstances.Session session, int... ids) {
        List<NPC> out = new ArrayList<>();
        for (NPC n : w.nativeNpcs()) { boolean want = false; for (int id : ids) if (n.getId() == id) want = true; if (!want || n.hasFinished()) continue;
            Native950BossBattle b = Native950BossBattle.of(n); if (b != null && (session == null ? b.session() == null : b.session() == session)) out.add(n); }
        return out;
    }
    static NPC king(List<NPC> all, int id) { for (NPC n : all) if (n.getId() == id) return n; return null; }
    static void holdAll(Native950BossBattle b) { for (NPC n : b.npcs()) { Native950BossFight f = b.fight(n); if (f != null) f.setNextAttack(100000); } }

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload(); w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0)); w.addAuthoredNpc(bank, null, 0);
        Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(w, "dkauth", 1, new int[]{51, 11, 23, 19}, Native950BDagannothKings.EXIT, content, store, bank);
        Native950BRakshaVisualsAcceptance.A = a;
        try {
            Native950BDagannothKings m = (Native950BDagannothKings) Native950BossRegistry.module(Native950BDagannothKings.KEY);
            check(m != null, "Dagannoth Kings module registered"); m.verifyCacheBindings();
            for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(a.player, skill, 99);
            a.player.getCombatDefinitions().setAutoRetaliate(false);
            safe(a.player, 2);
            WorldObject ladder = Native950BossSeamAcceptance.objectAt(10230, new WorldTile(1911, 4367, 0));
            a.object(ladder, 2, 10230); safe(a.player, 5);
            List<NPC> kings = npcs(w, null, 2881, 2882, 2883);
            check(kings.size() == 3 && Native950BDagannothKings.LAIR.contains(a.player), "encrypted Public encounter: the three Kings");
            Native950BossBattle battle = Native950BossBattle.of(kings.get(0));

            // ---- spinolyps: ten in the water at the wiki pins
            List<NPC> spin = npcs(w, null, 2892, 2894, 2896);
            int[][] pins = {{2894, 2898, 4455}, {2894, 2900, 4435}, {2892, 2903, 4464}, {2894, 2906, 4432}, {2894, 2910, 4432}, {2894, 2916, 4466}, {2892, 2919, 4466}, {2892, 2922, 4466}, {2896, 2929, 4462}, {2892, 2932, 4459}};
            int placed = 0; for (int[] p : pins) for (NPC n : spin) if (n.getId() == p[0] && n.getX() == p[1] && n.getY() == p[2]) placed++;
            check(spin.size() == 10 && placed == 10, "ten spinolyps sit in the water at the wiki's pins (Spinolyp LocLine) - found " + spin.size() + ", at pins " + placed);

            // ---- a spinolyp attacks: guide sequence 2868, magic drains prayer / ranged poisons
            holdAll(battle);
            for (NPC n : spin) { Native950BossFight f = battle.fight(n); if (f != null) f.setNextAttack(100000); }
            NPC near = null; for (NPC n : spin) if (n.getX() == 2900 && n.getY() == 4435) near = n;
            check(near != null, "the spinolyp beside the islet's south-west tile");
            if (near != null) {
                a.move(new WorldTile(2900, 4436, 0)); safe(a.player, 2);
                w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.LETHAL);
                a.player.getPrayer().setPrayerpoints(990);
                int prayer = a.player.getPrayer().getPrayerpoints();
                Native950BossFight f = battle.fight(near); f.setTarget(a.player); f.setNextAttack(0);
                boolean anim = false, damaged = false;
                for (int i = 0; i < 6; i++) { a.player.setHitpoints(50000); List<Native950BossSeamAcceptance.Frame> t = Native950BRakshaVisualsAcceptance.step(); anim |= Native950BRakshaVisualsAcceptance.npcAnim(t, 2868); damaged |= a.player.getHitpoints() < 50000; }
                boolean effect = a.player.getPrayer().getPrayerpoints() < prayer || a.player.getPoison().isPoisoned();
                check(anim && damaged && effect, "a spinolyp attacks with its guide sequence 2868 and its hit drains prayer or poisons (anim " + anim + ", hit " + damaged + ", effect " + effect + ")");
                w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
                f.setNextAttack(100000); a.player.getPoison().reset(); safe(a.player, 2);
                // ---- dive into "suspicious water" and re-emerge
                near.setHitpoints(60); w.nativeCombat().abilityHit(a.player, near, 20, false, Hit.HitLook.RANGE_DAMAGE, 1); // engine HP: 600 -> 400 LP of 1,000
                int dived = -1; for (int i = 0; i < 3 && dived < 0; i++) { safe(a.player, 1); if (near.getId() == 2893) dived = i; }
                check(dived >= 0 && battle.fight(near) != null && battle.fight(near).untargetable(), "dealt enough damage, the spinolyp turns into suspicious water 2893 (untargetable)");
                int back = -1; for (int i = 0; i < 20 && back < 0; i++) { safe(a.player, 1); if (near.getId() == 2894) back = i; }
                check(back >= 0 && !battle.fight(near).untargetable(), "it re-emerges as a spinolyp a short time later (" + back + " ticks)");
            }

            // ---- the Kings' attack effects and projectiles (ability guide)
            NPC supreme = king(kings, 2881), prime = king(kings, 2882);
            a.move(new WorldTile(2905, 4442, 0)); safe(a.player, 2); holdAll(battle);
            Native950BossFight sf = battle.fight(supreme); sf.setTarget(a.player); sf.setNextAttack(0);
            List<List<Native950BossSeamAcceptance.Frame>> st = Native950BRakshaVisualsAcceptance.steps(3);
            int sTick = -1; for (int i = 0; i < st.size(); i++) if (Native950BRakshaVisualsAcceptance.npcAnim(st.get(i), 29372)) sTick = i;
            List<int[]> sp = sTick < 0 ? new ArrayList<>() : Native950BRakshaVisualsAcceptance.proj(st.get(sTick), 6359);
            check(sTick >= 0 && Native950BRakshaVisualsAcceptance.npcSpot(st.get(sTick), 6358), "Supreme attacks with 29372 and his guide effect spot 6358 (struct 30626)");
            check(!sp.isEmpty() && sp.get(0)[1] == 30, "Supreme's spine projectile 6359 lands on the hit's tick (end cycle " + (sp.isEmpty() ? -1 : sp.get(0)[1]) + ")");
            sf.setNextAttack(100000); safe(a.player, 2);
            Native950BossFight pf = battle.fight(prime); pf.setTarget(a.player); pf.setNextAttack(0);
            List<List<Native950BossSeamAcceptance.Frame>> pt = Native950BRakshaVisualsAcceptance.steps(4);
            int pTick = -1; for (int i = 0; i < pt.size(); i++) if (Native950BRakshaVisualsAcceptance.npcAnim(pt.get(i), 29379)) pTick = i;
            List<int[]> pp = pTick < 0 ? new ArrayList<>() : Native950BRakshaVisualsAcceptance.proj(pt.get(pTick), 6356);
            check(pTick >= 0 && Native950BRakshaVisualsAcceptance.npcSpot(pt.get(pTick), 6355), "Prime attacks with 29379 and his guide effect spot 6355 (struct 30625)");
            check(!pp.isEmpty() && pp.get(0)[1] == 30, "Prime's projectile 6356 lands on the hit's tick (end cycle " + (pp.isEmpty() ? -1 : pp.get(0)[1]) + ")");
            boolean impact = false; for (int i = Math.max(0, pTick); i < pt.size(); i++) impact |= Native950BRakshaVisualsAcceptance.playerSpot(pt.get(i), 6357) || Native950BRakshaVisualsAcceptance.mapAnims(pt.get(i), 6357) > 0;
            check(impact, "Prime's impact 6357 plays when the hit lands");
            pf.setNextAttack(100000); safe(a.player, 2);

            // ---- the boss bar of the King each player fights (structs 4917 Supreme, 4918 Prime, 4919 Rex)
            a.npc(supreme, 2); safe(a.player, 2); w.nativeCombat().abilityHit(a.player, supreme, 10, false, Hit.HitLook.MELEE_DAMAGE, 0); safe(a.player, 2);
            check(Native950BossHud.shownStruct(a.player) == 4917, "attacking Supreme shows his retail boss bar 4917 (was " + Native950BossHud.shownStruct(a.player) + ")");
            w.nativeCombat().stop(a.player); safe(a.player, 1);
            a.npc(prime, 2); safe(a.player, 2); w.nativeCombat().abilityHit(a.player, prime, 10, false, Hit.HitLook.RANGE_DAMAGE, 1); safe(a.player, 2);
            check(Native950BossHud.shownStruct(a.player) == 4918, "switching to Prime shows his bar 4918 (was " + Native950BossHud.shownStruct(a.player) + ")");
            w.nativeCombat().stop(a.player); safe(a.player, 2);

            // ---- instances: "spinolyps appear as normal but tend to completely despawn after 5-10 minutes"
            WorldObject exit = Native950BossSeamAcceptance.objectAt(10229, new WorldTile(2899, 4446, 0));
            a.move(Native950BDagannothKings.ARRIVAL); safe(a.player, 2); a.object(exit, 1, 10229); safe(a.player, 4);
            a.object(ladder, 3, 10230); Native950BossInstanceWindowAcceptance.startOpen(a); safe(a.player, 5);
            Native950BossInstances.Session room = Native950BossInstances.of(a.player);
            check(room != null, "encrypted Private encounter");
            if (room != null) {
                a.player.setNextWorldTile(room.instance().tileOf(Native950BDagannothKings.ARRIVAL)); safe(a.player, 2);
                int start = npcs(w, room, 2892, 2894, 2896).size();
                for (int i = 0; i < 499; i++) { a.player.setHitpoints(50000); tick(1); }
                int at499 = npcs(w, room, 2892, 2894, 2896, 2891, 2893, 2895).size();
                for (int i = 0; i < 503; i++) { a.player.setHitpoints(50000); tick(1); }
                int at1002 = npcs(w, room, 2892, 2894, 2896, 2891, 2893, 2895).size();
                check(start == 10 && at499 == 10 && at1002 == 0, "instance spinolyps: 10 at entry, all still there at 5 minutes, all gone by 10 minutes (" + start + "/" + at499 + "/" + at1002 + ")");
            }
            a.healthy("after the Dagannoth Kings authenticity checks");
        } finally { w.releaseForTest(a.session); a.released = true; }
    }
}
