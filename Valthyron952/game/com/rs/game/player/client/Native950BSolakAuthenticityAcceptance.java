package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH solak: Solak, Guardian of the Grove against the current RS3 wiki (Strategies 37025055, Transcript 36800224,
 * Blight (status) 36991151, music pages 37042818-37042820) and the 950 cache (HUD 1185 / script 4296, music enums,
 * skeleton 4921). One duo fight (encrypted inputs, real ticks, boss random pinned); every check is a named scenario that
 * decodes the client's frames. Run against master, each scenario fails by name (negative control).
 */
public final class Native950BSolakAuthenticityAcceptance {
    static int checks;
    static final List<String> FAILED = new ArrayList<String>();
    static Native950SolakRun run;
    static Native950BossSeamAcceptance.Client A, Q;
    static Native950World W;

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            System.setProperty(Native950Cities.OVERLAY_PROPERTY, "true");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950World w = Native950World.getInstance();
            w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-solak-auth-"));
            w.execute(() -> { run(w, store); return null; }).get(900, TimeUnit.SECONDS);
            if (!FAILED.isEmpty()) { System.out.println("FAIL Native950BSolakAuthenticityAcceptance: " + FAILED.size() + " scenario(s) failed: " + FAILED); System.exit(1); }
            System.out.println("PASS Native950BSolakAuthenticityAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); System.out.println("ok " + (++checks) + " " + why); }
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void scenario(String name, Runnable body) {
        System.out.println("-- scenario: " + name);
        try { body.run(); }
        catch (Throwable t) { FAILED.add(name); System.out.println("FAILED scenario '" + name + "': " + t); }
        finally { try { heal(); freeze(); } catch (Throwable ignored) { } }
    }
    static void heal() { for (Native950BossSeamAcceptance.Client c : new Native950BossSeamAcceptance.Client[]{A, Q}) if (c != null) { c.player.setHitpoints(c.player.getMaxHitpoints()); if (run != null) run.setBlight(c.player, 0); } }
    /** Holds Solak in place (busy) and every add (no swings, no timed specials) so a scenario controls exactly what fires. */
    static void freeze() {
        if (run == null || run.solak == null || run.solak.npc == null) return;
        Native950BossFight f = run.solak.fight(); if (f != null) f.setNextAttack(100000);
        run.solak.rootAt = Long.MAX_VALUE; run.solak.burstAt = Long.MAX_VALUE; run.solak.busy = Long.MAX_VALUE; run.manifestAt = Long.MAX_VALUE;
        for (Native950SolakActors.Add a : run.adds) if (a.npc != null && !a.npc.isDead() && Native950BossBattle.of(a.npc) == run.battle && a.fight() != null) a.fight().setNextAttack(100000);
    }
    static List<Native950BossSeamAcceptance.Frame> since(Native950BossSeamAcceptance.Client c, int mark) { return new ArrayList<Native950BossSeamAcceptance.Frame>(c.frames.subList(mark, c.frames.size())); }
    /** The NPC overhead line (force talk) of any NPC in this client's NPC_INFO frames. */
    static boolean overhead(List<Native950BossSeamAcceptance.Frame> fs, String text) {
        byte[] needle = text.getBytes(StandardCharsets.ISO_8859_1);
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.NPC_INFO && Native950BFleshHatcherMhekarnahzVisualsAcceptance.contains(f.body, needle)) return true;
        return false;
    }
    static List<Integer> music(List<Native950BossSeamAcceptance.Frame> fs) {
        List<Integer> out = new ArrayList<Integer>();
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.MUSIC && f.body.length >= 4)
            out.add(((f.body[0] & 255) << 24) | ((f.body[1] & 255) << 16) | ((f.body[2] & 255) << 8) | (f.body[3] & 255));
        return out;
    }
    static Integer varbit(List<Native950BossSeamAcceptance.Frame> fs, int id) { return Native950BHeartVisualsAcceptance.varbit(fs, id); }
    static String erethdorLine(String text) { return "<col=00dfff>Erethdor: </col><col=99ff99>" + text + "</col>"; }
    static String merethielLine(String text) { return "<col=9b30ff>Merethiel: </col><col=99ff99>" + text + "</col>"; }
    static boolean exactly(Native950BossSeamAcceptance.Client c, String line) { for (String m : c.messages()) if (m.equals(line)) return true; return false; }
    /** Diagnostics: which Solak-skeleton sequences the frames carry, and how many NPC_INFO frames there were. */
    static String anims(List<Native950BossSeamAcceptance.Frame> fs) {
        StringBuilder b = new StringBuilder(); int info = 0;
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.NPC_INFO) info++;
        for (int seq : new int[]{31763, 31764, 31797, 31848, 31766, 31770, 37462}) if (Native950BFleshHatcherMhekarnahzVisualsAcceptance.hasAnim(fs, seq)) b.append(seq).append(' ');
        return "npcInfo=" + info + " anims=[" + b.toString().trim() + "]";
    }
    /** Test precondition (server side): put a client on a tile with no engagement left over. */
    static void place(Native950BossSeamAcceptance.Client c, WorldTile t) { W.nativeCombat().stop(c.player); c.player.resetWalkSteps(); c.player.setNextWorldTile(t); tick(2); W.nativeCombat().stop(c.player); }
    static int chebyshev(WorldTile a, WorldTile b) { return Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getY() - b.getY())); }

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        W = w;
        Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.2));
        Native950BSolak m = (Native950BSolak) Native950BossRegistry.module("solak");
        check(m != null, "Solak module registered " + Native950BossRegistry.failures());
        m.verifyCacheBindings();
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(394, new WorldTile(3217, 3257, 0));
        w.addAuthoredNpc(bank, null, 0);
        A = new Native950BossSeamAcceptance.Client(w, "solakauth", 1, new int[]{23, 7, 8, 9}, Native950BSolak.OUT, content, store, bank);
        Q = new Native950BossSeamAcceptance.Client(w, "solakauthq", 2, new int[]{25, 8, 9, 10}, Native950BSolak.OUT, content, store, bank);
        Player p = A.player;
        Native950NexAcceptance.equip(p); Native950NexAcceptance.equip(Q.player);
        Native950Cities.populateRegion(new WorldTile(1373, 5645, 0).getRegionId());
        tick(3);
        NPC mer = null;
        for (NPC n : w.nativeNpcs()) if (n != null && n.getId() == 25508 && n.matches(new WorldTile(1373, 5645, 0))) mer = n;
        check(mer != null, "real Merethiel at the Lost Grove");
        A.npc(mer, 3); tick(4); Native950NexAcceptance.reply(A, 8); Native950BossInstanceWindowAcceptance.startOpen(A); tick(4);
        run = m.of(p);
        check(run != null && run.before != null, "normal private encounter with the prefight Solak");
        check(Native950BossInstances.join(Q.player, "solak", p.getUsername()), "guest joins before the fight starts");
        tick(3);
        A.move(run.tile(4127, 3222, 0)); Q.move(run.tile(4129, 3222, 0)); tick(2);
        final int markA = A.frames.size();
        A.npc(run.before, 3); tick(1);
        freeze();
        tick(9); freeze();
        final List<Native950BossSeamAcceptance.Frame> start = since(A, markA);
        check(run.started && run.group == 2 && run.solak != null, "Quick start begins a duo fight");

        scenario("S-start: transcript intro lines overhead and in the chat box", () -> {
            check(exactly(A, erethdorLine("Merethiel! The betrayer! You'd lead these mortals against me?")), "Erethdor's opening line in the chat box (Transcript 'Start of fight') " + A.messages());
            check(exactly(A, merethielLine("You call me the betrayer after what you did to our family! You BROKE us Erethdor.")), "Merethiel's reply in the chat box");
            check(exactly(A, merethielLine("You will die this day; your reckoning has come.")), "Merethiel's third line in the chat box");
            check(overhead(start, "Merethiel! The betrayer! You'd lead these mortals against me?"), "Erethdor's line is said above Solak (NPC_INFO force talk)");
            check(overhead(start, "You will die this day; your reckoning has come."), "Merethiel's line is said above Merethiel");
        });
        scenario("A1-music: Guardian of the Grove mvt.1 plays and all three movements unlock at the start", () -> {
            check(music(start).contains(35706), "MUSIC packet archive 35706 (track 1438 Guardian of the Grove mvt.1) " + music(start));
            for (int t : new int[]{1438, 1439, 1440}) check(Native950MusicPlayer.isUnlocked(A.player, t) && Native950MusicPlayer.isUnlocked(Q.player, t), "track " + t + " unlocked for both entrants");
        });
        scenario("U2-hud: Solak's second bar (interface 1185) shows the core in phase 1", () -> {
            check(Native950BossHud.shownOverlay(A.player) == 1185, "HUD overlay 1185 mounted (struct 40118 p8865) " + Native950BossHud.shownOverlay(A.player));
            check(Integer.valueOf(2).equals(varbit(A.frames, 31281)), "team size varbit 31281 = 2 " + varbit(A.frames, 31281));
            check(Integer.valueOf(0).equals(varbit(A.frames, 40595)), "mode varbit 40595 = 0 (core) " + varbit(A.frames, 40595));
            check(Integer.valueOf(250000).equals(varbit(A.frames, 40594)), "value varbit 40594 = the duo core 250,000 LP (enum 6389[2]) " + varbit(A.frames, 40594));
        });

        // ------------------------------------------------------------------ auto-attacks
        scenario("S5a-melee: Solak's melee reaches 20 tiles and plays 31763", () -> {
            Native950SolakEncounter s = run.solak; NPC solak = s.npc;
            A.move(new WorldTile(solak.getX() - 8, solak.getY() + 1, solak.getPlane())); Q.move(new WorldTile(solak.getX() + 1, solak.getY() + 12, solak.getPlane())); tick(2);
            s.fight().setTarget(A.player); s.autos = 5; s.special = 0; heal();
            int hp = A.player.getHitpoints(), mark = A.frames.size();
            s.busy = 0; s.fight().setNextAttack(0); tick(1); freeze();
            check(A.player.getHitpoints() < hp, "the main target 7-8 tiles away is hit by the melee auto on the same tick (wiki: 'a range of twenty tiles') hp " + hp + " -> " + A.player.getHitpoints());
            check(Native950BFleshHatcherMhekarnahzVisualsAcceptance.hasAnim(since(A, mark), 31763), "Solak plays 31763 with the auto (skeleton 4921, INFERRED role)");
        });
        scenario("S5b-shatter: the shatter radius is measured from the main target", () -> {
            Native950SolakEncounter s = run.solak; NPC solak = s.npc;
            final WorldTile tank = new WorldTile(solak.getX() - 9, solak.getY() + 1, solak.getPlane());
            place(A, tank); place(Q, new WorldTile(solak.getX() + 3 + 9, solak.getY() + 1, solak.getPlane())); freeze();
            check(s.fight().distance(Q.player) <= 12 && chebyshev(Q.player, A.player) > 12, "guest within 12 of Solak but beyond 12 of the main target");
            heal(); int hq = Q.player.getHitpoints();
            run.battle.after(1, "test: auto", bb -> s.auto(s.fight(), A.player)); tick(2); freeze();   // the auto itself, inside the combat pass
            check(Q.player.getHitpoints() == hq, "no shatter on a player more than twelve spaces from the main target (Strategies 'Auto-attacks')");
            place(A, tank); place(Q, new WorldTile(tank.getX() - 6, tank.getY(), tank.getPlane())); freeze();
            check(chebyshev(Q.player, A.player) <= 12 && s.fight().distance(Q.player) > 12, "guest within 12 of the target but beyond 12 of Solak: Solak " + new WorldTile(solak) + " A " + new WorldTile(A.player) + " Q " + new WorldTile(Q.player));
            heal(); hq = Q.player.getHitpoints();
            run.battle.after(1, "test: auto", bb -> s.auto(s.fight(), A.player)); tick(2); freeze();
            check(Q.player.getHitpoints() < hq, "the shatter hits a player near the main target even far from Solak");
        });

        // ------------------------------------------------------------------ phase 1 rotation
        scenario("S7-repeat: repeated phase-1 rotations use the root rush again and one blight bomb", () -> {
            Native950SolakEncounter s = run.solak;
            A.move(run.tile(4127, 3216, 0)); Q.move(run.tile(4131, 3226, 0)); tick(3); freeze();
            s.fight().setTarget(A.player);
            int before = Q.messages().size();
            s.special = 10; s.autos = 0; s.busy = 0; s.fight().setNextAttack(0); tick(1); freeze();   // case 4 of a repeated rotation
            boolean bomb = false; for (String msg : Q.messages().subList(before, Q.messages().size())) if (msg.contains("A deadly blight begins to fester within you")) bomb = true;
            check(!bomb, "repeated rotation: the second blight bomb is skipped ('only used once instead of twice')");
            int mark = A.messages().size();
            s.special = 8; s.autos = 0; s.busy = 0; s.fight().setNextAttack(0); tick(1); freeze();    // case 2 of a repeated rotation
            check(A.messages().subList(mark, A.messages().size()).contains(erethdorLine("The roots below bend to my will.")), "repeated rotation: the root rush is used again");
            s.special = 0; s.autos = 5; s.busy = 0; s.fight().setNextAttack(0); tick(1);              // a plain auto: the reference cadence
            long plain = s.fight().nextAttackTick() - Native950BossClock.now(); freeze(); heal();
            before = Q.messages().size();
            s.special = 3; s.autos = 0; s.busy = 0; s.fight().setNextAttack(0); tick(1);              // case 3: the first bomb of a rotation
            long delay = s.fight().nextAttackTick() - Native950BossClock.now(); freeze();
            check(Q.messages().subList(before, Q.messages().size()).contains("A deadly blight begins to fester within you"), "bomb message exactly as the wiki gives it");
            check(delay == plain + 1, "after applying bombs the melee registers one tick slower than a plain auto: " + delay + " vs " + plain);
            for (int i = 0; i < 30; i++) { heal(); tick(1); } freeze();   // the root rush lands 8-24 ticks after its cast
        });
        scenario("S9-seed: Earthen Seed line and Bladed Dive reset for the player who catches the seed", () -> {
            Native950SolakEncounter s = run.solak;
            WorldTile at = s.seedTile();
            A.move(at); Q.move(new WorldTile(at.getX() + 1, at.getY(), at.getPlane())); tick(12); freeze();
            check(A.player.matches(at), "player stands on the seed's impact zone " + at);
            Native950OffensiveAbilities.setCooldown(A.player, Native950MeleeAbilityExpansion.BLADED, 50);
            check(Native950OffensiveAbilities.remaining(A.player, Native950MeleeAbilityExpansion.BLADED) > 0, "Bladed Dive is on cooldown");
            int mark = A.messages().size();
            s.seed(); for (int i = 0; i < 11; i++) { heal(); tick(1); } freeze();
            check(A.messages().subList(mark, A.messages().size()).contains(erethdorLine("I will replenish the earth with your bones.")), "Transcript line, nothing appended");
            check(Native950OffensiveAbilities.remaining(A.player, Native950MeleeAbilityExpansion.BLADED) == 0, "catching the seed resets Bladed Dive (Strategies 'Earthen Seed')");
            for (int i = 0; i < 6; i++) { heal(); tick(1); } freeze();
        });

        // ------------------------------------------------------------------ phase 2
        scenario("S14-phase2: unattackable for ~4 s, transcript lines, five stacks notice", () -> {
            for (Native950SolakActors.Add a : new ArrayList<Native950SolakActors.Add>(run.adds)) run.battle.remove(a.npc);
            run.adds.clear();
            int mark = A.messages().size();
            run.phaseTwo(); freeze();
            check(run.solak.fight().untargetable(), "Solak is unattackable as phase 2 begins");
            tick(6); freeze();
            check(run.solak.fight().untargetable(), "still unattackable after 6 ticks");
            tick(1); freeze();
            check(!run.solak.fight().untargetable(), "attackable again after 7 ticks (~4 s)");
            tick(8); freeze();
            List<String> said = A.messages().subList(mark, A.messages().size());
            check(said.contains(erethdorLine("WATCH AS THE GROVE BLEEDS.")) && said.contains(erethdorLine("Free me...I can't hold on any longer...")), "Erethdor's phase-2 lines");
            check(said.contains(merethielLine("He's ripping the anima from the ground around us!")), "Merethiel's phase-2 line");
            check(said.contains("<col=ff0000>Blight starts to rip through your veins. You now have 5 stacks of blight.</col>"), "Blight (status) overhead message in red");
            check(Integer.valueOf(1).equals(varbit(A.frames, 40595)) && Integer.valueOf(run.corruption * 200).equals(varbit(A.frames, 40594)), "second bar shows the corruption (mode 1, 200,000 = 100%)");
        });
        scenario("S15-phase2-order: 5/6 autos after the eruptions, then the root arrow alone", () -> {
            Native950SolakEncounter s = run.solak;
            run.eruptions = 4; s.special = 0; s.autos = 0; s.fight().setTarget(A.player);
            int mark = A.messages().size(); s.busy = 0; s.fight().setNextAttack(0); tick(1); freeze();
            check(!A.messages().subList(mark, A.messages().size()).contains(erethdorLine("RIP THE EARTH OPEN, SPILL THE BLOOD OF LIFE.")) && s.autos == 5, "after the last eruption Solak auto-attacks five more times before the anima bombs");
            int before = Q.messages().size(); mark = A.messages().size();
            s.special = 5; s.autos = 0; s.busy = 0; s.fight().setNextAttack(0); tick(1); freeze();
            check(A.messages().subList(mark, A.messages().size()).contains(erethdorLine("FRAIL CREATURES, IT'S TIME TO DIE.")), "root arrow with its transcript line");
            boolean bomb = false; for (String msg : Q.messages().subList(before, Q.messages().size())) if (msg.contains("A deadly blight begins to fester")) bomb = true;
            check(!bomb, "the root arrow is not combined with a blight bomb (Strategies 'Phase 2': root arrow, 4, bomb, 3, root arrow)");
            for (int i = 0; i < 12; i++) { heal(); tick(1); } freeze();
        });
        scenario("S16-dome: a Nature's Blessing dome holds three charges in total", () -> {
            Native950SolakEncounter s = run.solak;
            run.placeDome(); tick(1); freeze();
            WorldObject dome = run.blessingObject == null ? null : run.blessingObject.object();
            check(dome != null && dome.getId() == 111317, "the yellow dome is placed");
            A.move(new WorldTile(dome.getX(), dome.getY() - 1, dome.getPlane())); tick(3);
            A.object(dome, 1, 111317); tick(3);
            check(run.charges.getOrDefault(A.player, 0) == 1, "one click grants the blessing once, not three personal charges: " + run.charges.get(A.player));
            for (int i = 0; i < 60; i++) { heal(); tick(1); } freeze();
        });
        scenario("S19-leak: Blight Leak plays 31797 with its transcript line", () -> {
            if (run.storm != null) { run.battle.remove(run.storm); run.storm = null; }
            NPC sn = run.solak.npc; A.move(new WorldTile(sn.getX() - 2, sn.getY() + 1, sn.getPlane())); tick(8); W.nativeCombat().stop(A.player); freeze();
            int mark = A.frames.size(), msg = A.messages().size();
            run.battle.after(1, "test: Blight Leak", bb -> run.solak.tornado()); tick(2); freeze();   // inside the combat pass, as special() does
            check(Native950BFleshHatcherMhekarnahzVisualsAcceptance.hasAnim(since(A, mark), 31797), "Solak spins (31797, 15 ticks = five 1.8 s shockwaves) " + anims(since(A, mark)) + " dist=" + chebyshev(A.player, run.solak.npc) + " next=" + run.solak.npc.getNextAnimation());
            check(A.messages().subList(msg, A.messages().size()).contains(erethdorLine("ARGHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHHH")), "Transcript 'Tornado special attack' line");
            for (int i = 0; i < 16; i++) { heal(); tick(1); } freeze();
        });

        // ------------------------------------------------------------------ phases 3 and 4
        scenario("A1/U2-phase3: Guardian of the Grove mvt.2 and Erethdor's life points on the second bar", () -> {
            int mark = A.frames.size();
            run.corruption = 0; run.battle.after(1, "test: phase 3", bb -> run.phaseThree()); tick(4); freeze();
            List<Native950BossSeamAcceptance.Frame> fs = since(A, mark);
            check(music(fs).contains(35779), "MUSIC packet archive 35779 (track 1439 mvt.2, 'plays during phase 3') " + music(fs));
            check(Integer.valueOf(2).equals(varbit(A.frames, 40595)) && Integer.valueOf(200000).equals(varbit(A.frames, 40594)), "second bar mode 2 = Erethdor 200,000 LP (enum 6390[2])");
            check(run.erethdor != null && run.erethdor.npc != null && run.erethdor.npc.getMaxHitpoints() == 20000, "duo Erethdor 200,000 LP");
        });
        scenario("S23/E1-phase4: transition animation + effect, conscience 100,000, first Burst of Nature ~28 s after the phase begins", () -> {
            int mark = A.frames.size();
            final long[] seen = new long[2];
            run.battle.after(1, "test: phase 4", bb -> { run.phaseFour(); seen[0] = Native950BossClock.now(); seen[1] = run.solak.burstAt; });   // inside the pass, as the sigils / Erethdor do
            tick(3);
            long begun = seen[0], burst = seen[1];
            List<Native950BossSeamAcceptance.Frame> fs = since(A, mark);
            check(burst - begun == 47, "first Burst of Nature 47 ticks (~28 s) after the phase begins, measured " + (burst - begun));
            check(Native950BFleshHatcherMhekarnahzVisualsAcceptance.hasAnim(fs, 31848), "Solak plays 31848 (22 ticks = the ~13 s undamageable window) " + anims(fs) + " dist=" + chebyshev(A.player, run.solak.npc));
            check(Native950BFleshHatcherMhekarnahzVisualsAcceptance.has(fs, ServerPacket.NPC_INFO, Native950BFleshHatcherMhekarnahzVisualsAcceptance.npcSpot(6918)), "spot 6918 on Solak with it");
            check(run.conscience != null && run.conscience.getMaxHitpoints() == 10000, "the conscience has 100,000 LP");
            check(music(fs).contains(35828), "MUSIC packet archive 35828 (track 1440 mvt.3, 'plays during phase 4') " + music(fs));
            tick(2); freeze();
            check(Integer.valueOf(3).equals(varbit(A.frames, 40595)) && Integer.valueOf(run.conscience.getHitpoints() * 10).equals(varbit(A.frames, 40594)), "second bar mode 3 = the conscience's live LP (max 100,000): mode " + varbit(A.frames, 40595) + " value " + varbit(A.frames, 40594) + " conscience " + (run.conscience == null ? -1 : run.conscience.getHitpoints()));
            List<String> said = A.messages();
            check(said.contains(merethielLine("No...Solak is close to dying, if Solak dies all is lost.")), "Merethiel's phase-4 line");
        });
        scenario("E1-erethdor: Erethdor's typed weapon animations", () -> {
            Native950BossProfiles.Row row = Native950BossProfiles.row("solak", 25525);
            check(row.attackAnim == 37462 && row.blockAnim == 18295, "profiles.tsv Erethdor attack 37462 / block 18295 = struct 14940 p2914 / p2917 (CACHE-PROVEN)");
        });

        scenario("S22-stun-notice: the team is told who stunned Solak (Yakamaru-style line)", () -> {
            Native950SolakEncounter s = run.solak;
            place(Q, run.tile(4130, 3216, 0)); place(A, run.tile(4124, 3216, 0)); freeze();
            check(run.ground().contains(Q.player), "the stunning player is on the arena floor");
            int mark = A.messages().size();
            run.battle.after(1, "test: burst", bb -> s.burst()); tick(2);
            run.battle.after(1, "test: stun", bb -> s.statusResisted(s.fight(), Q.player, Native950BossFight.StatusKind.STUN)); tick(2); freeze();
            check(A.messages().subList(mark, A.messages().size()).contains("<col=ebe0bc>" + Q.player.getDisplayName() + " has stunned Solak!</col>"), "'[name] has stunned Solak!' " + A.messages().subList(mark, A.messages().size()) + " ground=" + run.ground().contains(Q.player) + " bursting=" + s.bursting + " Q=" + new WorldTile(Q.player) + " dead=" + Q.player.isDead() + " inside=" + run.inside(Q.player));
            for (int i = 0; i < 12; i++) { heal(); tick(1); } freeze();
        });
        scenario("R2-talk: Talk to the freed Solak opens the transcript's menu; Claim loot with nothing: 'Solak: I have nothing for you...'", () -> {
            run.battle.after(1, "test: victory", bb -> run.won()); tick(6);
            check(run.success && run.defeated != null && run.defeated.getId() == 25511, "the freed Solak stands in the arena");
            A.move(new WorldTile(run.defeated.getX() - 1, run.defeated.getY(), run.defeated.getPlane())); tick(1);
            int mark = A.messages().size();
            A.npc(run.defeated, 1); tick(3);
            check(A.player.getDialogueManager().hasDialogue(), "Talk to opens 'WHAT WOULD YOU LIKE TO SAY?'");
            Native950NexAcceptance.reply(A, 8); tick(2);   // "Claim loot."
            check(A.messages().subList(mark, A.messages().size()).contains("Solak: I have nothing for you..."), "nothing to claim: Solak's line " + A.messages().subList(mark, A.messages().size()));
        });

        check(Native950BossHooks.failures().isEmpty(), "no boss hook failures " + Native950BossHooks.failures());
        check(run.battle.refusalReasons().isEmpty(), "no presentation refusals " + run.battle.refusalReasons());
        w.releaseForTest(Q.session); Q.released = true;
        w.releaseForTest(A.session); A.released = true;
    }

    private Native950BSolakAuthenticityAcceptance() { }
}
