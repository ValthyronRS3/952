package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAV av-gwd2: the four Heart of Gielinor generals' presentation on the encrypted wire. One real session enters each
 * general's instance through the module (the Heart entrances themselves are covered by {@code Native950BHeartAcceptance}),
 * engages with the encrypted NPC Attack option and real world ticks run; the rotation is steered only through the
 * encounters' own rotation state (never by calling an attack method), and every frame the server writes is decrypted and
 * searched with encoders transcribed here (NPC_INFO sequence/spot blocks, PLAYER_INFO spot blocks, MAP_ANIM with its zone
 * header, MAP_PROJANIM graphic + end cycle, LOC_ANIM):
 * <ul>
 *   <li>Helwyr: claw 28205; the aid of nature 28207 + launch 6121, three orbs 6122 ending on the 2-tick landing, 6123 + gas
 *       6124 on exactly the orb tiles two ticks later; rake 28214 + 6126; pounce 28218 and thrash 28215 on the tick he
 *       reappears (two ticks later), the first thrash hit on that tick; howl 28213 + 6127, alpha spawn 23582 and bite 23578;
 *       hard mode: the barrage swells the dormant mushrooms (LOC_ANIM 28492) and bursts them (6125) on the damage tick;
 *       death 28204.</li>
 *   <li>Vindicta &amp; Gorvek: melee 28253, Hurricane 28256 + 6111, fire wall 28259 + 6114 + wall tiles 6112, the phase 1
 *       ranged throw 28258 + spine 6116 landing on the damage tick with 6113 on the player; the phase change 28260 (guide
 *       'Phase 2 - Gorvek') then the mount 28263 four ticks later; the fly-away 28275 + 6118, touch-down 28276 + 6119 on the
 *       reappearing tick, breath 28277 + 6115 (guide 'Dragonfire wall') with the wall; hard mode: the fall 28524 and Gorvek's
 *       28525.</li>
 *   <li>Twin Furies: autos 28239 / 28250 + blade 6136 on the damage tick; each sister blocks with her OWN sequence (28247 /
 *       28241, not Nymora's idle 28237 or Avaryss' spawn 28248); Surge leap 28502 then 28504 + 6146 when she reappears;
 *       Rain Death leap 28509, take-off 28517, ceiling 28518 once, stalactites 6145 on the fifteen other sections each
 *       wave, landing 28519; Burn Phase leaps, channels 28508 + 6141 / 28507 + 6142, twelve ring tiles 6144, explosion
 *       28513 / 28514 + 6143; hard-mode lava bomb 6151 with the marker 2789 and impact 6056 on the landing tile.</li>
 *   <li>Gregorovic: melee 28226 (guide 'Attack'); ranged 28228 with two glaives 6132 landing on the two hit ticks; trick
 *       knife 28229 + 6135; spirit rise 2263 + spirit 24724; glaive throw 28494 + 6139 tiles; shadow clones 28234 + 6131
 *       on the shadows' tiles + shadow spawn 28232, shadow attack 28493 + 6133; swap 6137 on both, again on arrival; hard
 *       mode Join Me 28500 + 6140 and the player's own glaive 6133 (never Gregorovic's 28228 on the player).</li>
 *   <li>No presentation refusal in any battle; the {@code ;;nxt boss helwyrfx} preview plays a role and refuses an
 *       unlisted id.</li>
 * </ul>
 * Negative control: on master (no visuals.tsv roles) every scenario except the refusal check fails by name.
 */
public final class Native950BHeartVisualsAcceptance {
    static int checks;
    /** Every roll lands for 1 life point: status effects that ride on a landed hit apply without hurting anyone. */
    static final Native950MeleeCombat.Rolls GRAZE = new Native950MeleeCombat.Rolls() {
        public boolean accurate(long attack, long defence) { return true; }
        public int damage(int maximum) { return Math.min(1, maximum); }
    };
    static final List<String> failed = new ArrayList<String>();
    static Native950BossSeamAcceptance.Client a;
    static Native950World w;

    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    interface Body { void run() throws Exception; }
    static void scenario(String name, Body body) {
        try { body.run(); System.out.println("ok   " + name); }
        catch (Throwable t) { failed.add(name); System.out.println("FAIL " + name + ": " + t); t.printStackTrace(System.out); }
    }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(0.3));
            w = Native950World.getInstance();
            w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-heart-visuals-"));
            w.execute(() -> { run(store); return null; }).get(1500, TimeUnit.SECONDS);
            if (!failed.isEmpty()) { System.out.println("FAIL Native950BHeartVisualsAcceptance: " + failed.size() + " scenario(s) failed: " + failed); System.exit(1); }
            System.out.println("PASS Native950BHeartVisualsAcceptance: " + checks + " checks; Helwyr, Vindicta & Gorvek, Twin Furies and Gregorovic"
                + " sequences, spots, tile spots, projectiles and loc animations decoded on their ticks; no presentation refusals.");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static void run(Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        w.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(w, "heartvis", 1, new int[]{19, 31, 23, 47}, Native950HeartRoom.ALL[1].lobby, content, store, bank);
        for (int skill : new int[]{Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.MAGIC, Skills.RANGE, Skills.PRAYER, Skills.HITPOINTS, Skills.SUMMONING})
            Native950KingBlackDragonAcceptance.level(a.player, skill, 99);
        a.player.getCombatDefinitions().setAutoRetaliate(false);
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950BuffBar.attach(a.player); Native950BuffBar.bootstrap(a.player); tick(1); // a live login attaches the buff bar with the ability book
        try {
            helwyr();
            vindicta();
            furies();
            gregorovic();
            scenario("helwyrfx preview: a role plays on Helwyr; an unlisted id is refused", () -> {
                Native950BossInstances.Session s = open(1, false);
                NPC n = boss(s);
                engage(n);
                Native950BossFight f = w.nativeCombat().fight(n); f.setNextAttack(10000);
                String reply = Native950BossDevCommand.run(a.player, new String[]{"helwyrfx", "h.howlGfx"});
                check(reply != null && reply.startsWith("Played SPOT 6127"), "helwyrfx h.howlGfx: " + reply);
                List<Native950BossSeamAcceptance.Frame> fr = step();
                check(npcSpot(fr, 6127), "NPC_INFO carries 6127 on Helwyr after the preview");
                reply = Native950BossDevCommand.run(a.player, new String[]{"helwyrfx", "spot", "6112"});
                check(reply != null && reply.contains("not in helwyr's presentation.tsv"), "Vindicta's fire 6112 is refused for Helwyr: " + reply);
                reply = Native950BossDevCommand.run(a.player, new String[]{"helwyrfx", "list"});
                check(reply != null && reply.contains("h.thrash=28215"), "helwyrfx list names the roles: " + reply);
            });
            a.healthy("heart visuals");
            scenario("no boss hook failures", () -> check(Native950BossHooks.failures().isEmpty(), "boss hook failures " + Native950BossHooks.failures()));
        } finally {
            w.releaseForTest(a.session); a.released = true;
        }
    }

    // ================================================================== Helwyr
    static void helwyr() {
        final Native950BossInstances.Session[] s = new Native950BossInstances.Session[1];
        final NPC[] n = new NPC[1];
        final Native950BHelwyr.Encounter[] e = new Native950BHelwyr.Encounter[1];
        scenario("Helwyr: instance, engaged by the encrypted Attack option; the boss bar (struct 45404) opens in the arena", () -> {
            int from = a.frames.size();
            s[0] = open(1, false); n[0] = boss(s[0]);
            step(); barOpened(since(from), "Helwyr", 45404, 200000, 1);
            e[0] = (Native950BHelwyr.Encounter) w.nativeCombat().fight(n[0]).encounter();
            check(n[0].getId() == 22438, "normal-mode Helwyr " + n[0].getId());
            engage(n[0]);
        });
        scenario("Helwyr claw: 28205 on the auto's tick", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            adjacent(n[0]); arm(f, e[0], 1);
            List<Native950BossSeamAcceptance.Frame> fr = step();
            check(e[0].step == 2, "the claw slot ran: step " + e[0].step);
            check(npcAnim(fr, 28205), "NPC_INFO carries the claw 28205 on its tick");
        });
        scenario("Helwyr aid of nature: 28207 + 6121, orbs 6122 land in 2 ticks, 6123 + gas 6124 on the orb tiles", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            e[0].clear(f); adjacent(n[0]); arm(f, e[0], 0);
            List<Native950BossSeamAcceptance.Frame> cast = step();
            check(e[0].step == 1 && e[0].gases.size() == 3, "nature ran with three mushrooms: " + e[0].gases.size());
            check(npcAnim(cast, 28207), "NPC_INFO carries the nature cast 28207");
            check(npcSpot(cast, 6121), "NPC_INFO carries the launch 6121");
            List<int[]> orbs = proj(cast, 6122);
            check(orbs.size() == 3, "three nature orbs 6122 launched: " + orbs.size());
            for (int[] o : orbs) check(o[1] == 60, "each orb ends on cycle 60 (the 2-tick landing): " + o[1]);
            List<WorldTile> targets = projTargets(cast, 6122);
            check(mapAnims(cast, 6124).isEmpty(), "no gas before the orbs land");
            step();
            List<Native950BossSeamAcceptance.Frame> land = step();
            List<WorldTile> gas = mapAnims(land, 6124), hit = mapAnims(land, 6123);
            check(gas.size() == 3 && hit.size() == 3, "6123 + 6124 on the landing tick: " + hit.size() + "/" + gas.size());
            for (WorldTile t : gas) check(contains(targets, t), "gas " + t + " is an orb's target " + targets);
            e[0].clear(f);
        });
        scenario("Helwyr rake: 28214 + 6126 (boss guide 'Rake')", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            adjacent(n[0]); arm(f, e[0], 4);
            List<Native950BossSeamAcceptance.Frame> fr = step();
            check(npcAnim(fr, 28214) && npcSpot(fr, 6126), "rake 28214 + 6126 on its tick");
            quiet(f, e[0]); steps(8);
        });
        scenario("Helwyr thrash: pounce 28218, then 28215 when he reappears two ticks later with the first hit", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            Native950BossStatus.freedom(a.player); step();        // an earlier rake's bleed would already hold the icon
            check(e[0].bleeds.isEmpty(), "Freedom cleared any earlier bleed");
            adjacent(n[0]); arm(f, e[0], 8);
            WorldTile before = new WorldTile(n[0]);
            int mark = a.frames.size();
            List<Native950BossSeamAcceptance.Frame> t0 = step();
            check(npcAnim(t0, 28218), "pounce 28218 on the thrash tick");
            check(!npcAnim(t0, 28215), "the thrash itself waits for the leap");
            List<Native950BossSeamAcceptance.Frame> t1 = step();
            int hp = heal(a.player);
            List<Native950BossSeamAcceptance.Frame> t2 = step();
            boolean moved = !new WorldTile(n[0]).matches(before);
            check(npcAnim(t2, 28215), "thrash 28215 on the reappearing tick (leapt: " + moved + ")");
            check(!npcAnim(t1, 28215), "nothing is queued on the teleport tick");
            // the thrash rolls accuracy; land the next swipes (tiny damage) so their bleed applies
            w.nativeCombat().rollsForTest(GRAZE);
            for (int i = 0; i < 8 && e[0].bleeds.isEmpty(); i++) { heal(a.player); step(); }
            w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
            check(!e[0].bleeds.isEmpty(), "a landed thrash swipe bleeds the player");
            check(script(since(mark), 10624, 33291, 1), "the Bleeding debuff 33291 goes on the buff bar (RUNCLIENTSCRIPT 10624(33291, 1))");
            Native950BossStatus.freedom(a.player);
            quiet(f, e[0]); steps(12); heal(a.player);
        });
        scenario("Helwyr howl: 28213 + 6127; alpha spawn 23582 and bite 23578", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            adjacent(n[0]); arm(f, e[0], 12);
            List<Native950BossSeamAcceptance.Frame> fr = step();
            check(npcAnim(fr, 28213) && npcSpot(fr, 6127), "howl 28213 + 6127");
            check(npcAnim(fr, 23582), "the alphas arrive with 23582");
            boolean bite = false;
            for (int i = 0; i < 12 && !bite; i++) { heal(a.player); bite = npcAnim(step(), 23578); }
            check(bite, "an alpha bites with 23578");
            e[0].clear(f); quiet(f, e[0]);
        });
        scenario("Helwyr death: 28204", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            quiet(f, e[0]);
            n[0].setHitpoints(1);
            w.nativeCombat().abilityHit(a.player, n[0], 100, false);
            List<Native950BossSeamAcceptance.Frame> fr = step();
            check(n[0].isDead(), "Helwyr died");
            check(npcAnim(fr, 28204), "death 28204 on the death tick");
            check(closed(fr, BAR_SLOT) && Integer.valueOf(-1).equals(varp(fr, 10946)), "the boss bar closes on the death tick (IF_CLOSESUB 1477:571, varp 10946 = -1)");
            refusals(s[0]);
        });
        scenario("Helwyr respawn: 28200 + 6120 + 6085 on the tick he reappears at home", () -> {
            boolean back = false, spawn = false;
            for (int i = 0; i < 160 && !spawn; i++) {
                heal(a.player);
                List<Native950BossSeamAcceptance.Frame> fr = step();
                if (!n[0].isDead() && !back) back = true;
                if (back && npcAnim(fr, 28200) && npcSpot(fr, 6120) && npcSpot(fr, 6085)) spawn = true;
            }
            check(back, "Helwyr respawned");
            check(spawn, "the spawn 28200 + 6120 + 6085 went out when he reappeared");
            List<Native950BossSeamAcceptance.Frame> next = new ArrayList<Native950BossSeamAcceptance.Frame>(a.frames.subList(Math.max(0, a.frames.size() - 200), a.frames.size()));
            next.addAll(step()); next.addAll(step());
            check(opened(next, BAR_SLOT, 1181) && Integer.valueOf(45404).equals(varp(next, 10946)), "the boss bar reopens with him");
            w.nativeCombat().fight(n[0]).setNextAttack(10000);
        });
        scenario("Helwyr hard mode barrage: dormant mushrooms swell (LOC_ANIM 28492), burst 6125 on the damage tick", () -> {
            int from = a.frames.size();
            Native950BossInstances.Session hs = open(1, true);
            NPC h = boss(hs);
            check(h.getId() == 28182, "hard-mode Helwyr");
            step(); barOpened(since(from), "Hard-mode Helwyr", 45407, 300000, 2);
            Native950BossFight f = w.nativeCombat().fight(h);
            Native950BHelwyr.Encounter he = (Native950BHelwyr.Encounter) f.encounter();
            // BOSSAUTH heart: the barrage is timed from the alphas step (Helwyr/Strategies Hard mode), not rotation slot 15
            engage(h); adjacent(h); he.clear(f); awaitTarget(f); he.held = 0; he.barrageAt = f.now();
            List<Native950BossSeamAcceptance.Frame> t0 = step();
            check(he.barrageUntil > f.now() && he.held <= f.now(), "the barrage stops his autos (he keeps chasing)");
            List<Native950BossSeamAcceptance.Frame> warn = step();
            int swell = locAnims(warn, 28492);
            check(swell == 20, "the first wave swells the twenty dormant mushrooms outside the safe row: " + swell);
            step(); step();
            List<Native950BossSeamAcceptance.Frame> burst = step();
            check(mapAnims(burst, 6125).size() == 20, "6125 bursts on the damage tick: " + mapAnims(burst, 6125).size());
            he.clear(f); quiet(f, he); steps(12);
            adjacent(h); arm(f, he, 4);
            boolean off = false;
            for (int i = 0; i < 5 && !off; i++) { heal(a.player); off = script(step(), 10624, 37423, 1); }
            check(off, "the hard-mode rake shows 'protection prayers disabled' 37423 on the debuff bar");
            quiet(f, he);
            refusals(hs);
        });
    }

    // ================================================================== Vindicta & Gorvek
    static void vindicta() {
        final Native950BossInstances.Session[] s = new Native950BossInstances.Session[1];
        final NPC[] n = new NPC[1];
        final Native950BVindictaGorvek.Encounter[] e = new Native950BVindictaGorvek.Encounter[1];
        scenario("Vindicta: instance, engaged by the encrypted Attack option", () -> {
            int from = a.frames.size();
            s[0] = open(0, false); n[0] = boss(s[0]);
            e[0] = (Native950BVindictaGorvek.Encounter) w.nativeCombat().fight(n[0]).encounter();
            step(); barOpened(since(from), "Vindicta", 45405, 200000, 1);
            check(Integer.valueOf(0).equals(varp(since(from), 10949)), "Phase: 1 (varp 10949 = 0)");
            engage(n[0]);
        });
        scenario("Vindicta melee 28253 and Hurricane 28256 + 6111", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            adjacent(n[0]); armV(f, e[0], 1);
            check(npcAnim(step(), 28253), "melee 28253");
            adjacent(n[0]); armV(f, e[0], 0);
            List<Native950BossSeamAcceptance.Frame> fr = step();
            check(npcAnim(fr, 28256) && npcSpot(fr, 6111), "Hurricane 28256 + 6111");
        });
        scenario("Vindicta fire wall: 28259 + Gorvek's sweep 6114 + wall tiles 6112", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            adjacent(n[0]); armV(f, e[0], 4);
            List<Native950BossSeamAcceptance.Frame> fr = step();
            check(npcAnim(fr, 28259) && npcSpot(fr, 6114), "28259 + 6114");
            check(mapAnims(fr, 6112).size() >= 5, "the fire wall tiles 6112: " + mapAnims(fr, 6112).size());
            e[0].walls.clear();
        });
        scenario("Vindicta out-of-reach ranged: 28258, spine 6116 ending on the damage tick, 6113 on the player", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            WorldTile far = Native950BossSeamAcceptance.nearestFree(n[0].transform(-5, 1, 0));
            a.move(far); heal(a.player); armV(f, e[0], 1);
            List<Native950BossSeamAcceptance.Frame> t0 = step();
            check(npcAnim(t0, 28258), "the phase 1 ranged throw 28258");
            List<int[]> spines = proj(t0, 6116);
            check(spines.size() == 1 && spines.get(0)[1] % 30 == 0, "one spine 6116 ending on a tick boundary: " + (spines.isEmpty() ? "none" : spines.get(0)[1]));
            int landing = spines.get(0)[1] / 30, damageTick = -1, impactTick = -1;
            for (int t = 1; t <= landing + 1; t++) {
                int hp = heal(a.player);
                List<Native950BossSeamAcceptance.Frame> fr = step();
                if (a.player.getHitpoints() < hp && damageTick < 0) damageTick = t;
                if (playerSpot(fr, 6113) && impactTick < 0) impactTick = t;
            }
            check(damageTick == landing, "the spine hits on its landing tick " + landing + " (damage tick " + damageTick + ")");
            check(impactTick == landing, "6113 on the player on the landing tick (" + impactTick + ")");
        });
        scenario("Vindicta phase change: 28260 (guide 'Phase 2 - Gorvek'), mounted form + 28263 four ticks later", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            adjacent(n[0]); quietV(f, e[0]);
            for (int i = 0; i < 4 && f.percent() > 50; i++) w.nativeCombat().abilityHit(a.player, n[0], 15000, false);
            check(f.percent() <= 50, "Vindicta at half health");
            f.setNextAttack(0);
            List<Native950BossSeamAcceptance.Frame> t0 = step();
            check(e[0].phase == 2, "phase 2 begins");
            check(npcAnim(t0, 28260), "the call 28260 on the threshold tick");
            check(Integer.valueOf(1).equals(varp(t0, 10949)), "the boss bar reads Phase: 2 (varp 10949 = 1)");
            steps(3);
            List<Native950BossSeamAcceptance.Frame> t4 = step();
            check(n[0].getId() == 22460, "mounted form 22460");
            check(npcAnim(t4, 28263), "the mount 28263 with the transform");
        });
        scenario("Gorvek spines: 28258 + 6116, 6117 on the player when it lands", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            WorldTile far = Native950BossSeamAcceptance.nearestFree(n[0].transform(-4, 2, 0));
            a.move(far); armV(f, e[0], 1);
            List<Native950BossSeamAcceptance.Frame> t0 = step();
            check(npcAnim(t0, 28258) && proj(t0, 6116).size() == 1, "28258 + spine 6116");
            int landing = proj(t0, 6116).get(0)[1] / 30; boolean splash = false;
            for (int t = 1; t <= landing; t++) { heal(a.player); List<Native950BossSeamAcceptance.Frame> fr = step(); if (t == landing) splash = playerSpot(fr, 6117); }
            check(splash, "6117 on the player on the landing tick " + landing);
        });
        scenario("Gorvek fly-away: 28275 + 6118, touch-down 28276 + 6119 when they reappear, breath 28277 + 6115 with the wall", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            adjacent(n[0]); armV(f, e[0], 3);
            List<Native950BossSeamAcceptance.Frame> t0 = step();
            check(npcAnim(t0, 28275) && npcSpot(t0, 6118), "take-off 28275 + 6118");
            steps(3);
            List<Native950BossSeamAcceptance.Frame> t4 = step();
            check(npcAnim(t4, 28276) && npcSpot(t4, 6119), "touch-down 28276 + 6119 on the reappearing tick");
            List<Native950BossSeamAcceptance.Frame> t5 = step();
            check(npcAnim(t5, 28277) && npcSpot(t5, 6115), "breath 28277 + 6115 (boss guide 'Dragonfire wall')");
            check(mapAnims(t5, 6112).size() >= 5, "the corner fire wall 6112");
            e[0].walls.clear(); steps(6);
        });
        scenario("Vindicta & Gorvek death: 28272", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            quietV(f, e[0]); e[0].walls.clear();
            n[0].setHitpoints(1);
            w.nativeCombat().abilityHit(a.player, n[0], 100, false);
            List<Native950BossSeamAcceptance.Frame> fr = step();
            check(n[0].isDead() && npcAnim(fr, 28272), "death 28272");
            refusals(s[0]);
        });
        scenario("Vindicta hard mode: the fall 28524 at the phase 2 lethal hit, Gorvek's melee 28525", () -> {
            Native950BossInstances.Session hs = open(0, true);
            NPC h = boss(hs);
            Native950BossFight f = w.nativeCombat().fight(h);
            Native950BVindictaGorvek.Encounter he = (Native950BVindictaGorvek.Encounter) f.encounter();
            engage(h); adjacent(h); quietV(f, he);
            for (int i = 0; i < 6; i++) w.nativeCombat().abilityHit(a.player, h, 20000, false);
            steps(6); quietV(f, he);
            check(h.getId() == 22462, "hard mounted phase: " + h.getId());
            List<Native950BossSeamAcceptance.Frame> fall = null;
            for (int i = 0; i < 8 && he.phase != 3; i++) { w.nativeCombat().abilityHit(a.player, h, 20000, false); fall = step(); }
            check(he.phase == 3 && fall != null && npcAnim(fall, 28524), "the fall 28524 on the lethal tick");
            steps(4);
            check(h.getId() == 22463, "Gorvek enraged");
            adjacent(h); he.held = 0; f.setNextAttack(0); he.step = 1;
            boolean bite = false;
            for (int i = 0; i < 4 && !bite; i++) { heal(a.player); bite = npcAnim(step(), 28525); }
            check(bite, "Gorvek's melee 28525");
            he.walls.clear();
            refusals(hs);
        });
    }

    // ================================================================== Twin Furies
    static void furies() {
        final Native950BossInstances.Session[] s = new Native950BossInstances.Session[1];
        final NPC[] n = new NPC[1];
        final Native950BTwinFuries.Family[] fam = new Native950BTwinFuries.Family[1];
        scenario("Twin Furies: instance, engaged by the encrypted Attack option", () -> {
            int from = a.frames.size();
            s[0] = open(2, false); n[0] = boss(s[0]);
            fam[0] = ((Native950BTwinFuries.Sister) w.nativeCombat().fight(n[0]).encounter()).family;
            step(); barOpened(since(from), "Twin Furies", 45403, 200000, 1);
            check(Integer.valueOf(200000).equals(varbit(since(from), 53292)), "the bar shows the full 200,000 shared pool, not a sister's 250,000");
            engage(n[0]);
            fam[0].nextSpecial = Long.MAX_VALUE / 4;
        });
        scenario("Twin Furies autos: Avaryss 28239, Nymora 28250 + blade 6136 landing on its hit", () -> {
            Native950BossFight av = fam[0].f(0), ny = fam[0].f(1);
            adjacent(fam[0].npcs[0]); awaitTarget(av); awaitTarget(ny);
            av.setNextAttack(0); ny.setNextAttack(10000); fam[0].heldA = fam[0].heldN = 0;
            check(npcAnim(step(), 28239), "Avaryss melee 28239");
            av.setNextAttack(10000); ny.setNextAttack(0);
            List<Native950BossSeamAcceptance.Frame> t0 = step();
            for (int i = 0; i < 8 && !npcAnim(t0, 28250); i++) { ny.setNextAttack(0); heal(a.player); t0 = step(); }
            check(npcAnim(t0, 28250), "Nymora ranged 28250 " + seqs(t0) + " distance " + ny.distance(a.player));
            List<int[]> blades = proj(t0, 6136);
            check(blades.size() == 1 && blades.get(0)[1] % 30 == 0, "one blade 6136 ending on a tick boundary");
            ny.setNextAttack(10000);
        });
        scenario("Twin Furies block: each sister's own defence (28247 / 28241), never Nymora's idle 28237", () -> {
            Native950BossFight av = fam[0].f(0), ny = fam[0].f(1);
            av.setNextAttack(10000); ny.setNextAttack(10000);
            // the player's own swings (encrypted Attack) raise the defence sequence; ability damage on a boss never does
            boolean avBlock = false, idle = false;
            adjacent(fam[0].npcs[0]); tick(1); a.npc(fam[0].npcs[0], 2);
            for (int i = 0; i < 10; i++) {
                heal(a.player); av.setNextAttack(10000); ny.setNextAttack(10000);
                List<Native950BossSeamAcceptance.Frame> fr = step();
                avBlock |= npcAnim(fr, 28247); idle |= npcAnim(fr, 28237) || npcAnim(fr, 28248);
            }
            w.nativeCombat().stop(a.player);
            List<Native950BossSeamAcceptance.Frame> after = step();
            check(avBlock, "Avaryss blocks with 28247; last " + seqs(after) + " pool " + fam[0].pool);
            check(fam[0].pool < 200000 && Integer.valueOf(fam[0].pool).equals(varbit(since(0), 53292)), "the boss bar follows the shared pool: " + fam[0].pool + " / " + varbit(since(0), 53292));
            check(!idle, "no 28237/28248 on a hit");
            boolean nyBlock = false;
            adjacent(fam[0].npcs[1]); tick(1); a.npc(fam[0].npcs[1], 2);
            for (int i = 0; i < 10 && !nyBlock; i++) { heal(a.player); av.setNextAttack(10000); ny.setNextAttack(10000); nyBlock = npcAnim(step(), 28241); }
            w.nativeCombat().stop(a.player);
            check(nyBlock, "Nymora blocks with 28241");
        });
        scenario("Avaryss' Surge: leap 28502, then 28504 + 6146 (boss guide) when she reappears", () -> {
            Native950BossFight av = fam[0].f(0);
            fam[0].phase = 0; fam[0].nextSpecial = av.now();
            step();
            List<Native950BossSeamAcceptance.Frame> leap = null, charge = null;
            for (int i = 0; i < 4 && charge == null; i++) {
                heal(a.player);
                List<Native950BossSeamAcceptance.Frame> fr = step();
                if (leap == null && npcAnim(fr, 28502)) leap = fr;
                else if (leap != null && npcAnim(fr, 28504)) charge = fr;
            }
            check(leap != null, "the first leg's leap 28502");
            check(charge != null && npcSpot(charge, 6146), "the charge 28504 + 6146");
            boolean slammed = false;
            for (int i = 0; i < 3 && !slammed; i++) { heal(a.player); slammed = any(step(), ServerPacket.PLAYER_INFO, seqBlock(19502)); }
            check(slammed, "the player caught in the lane is slammed with 19502");
            for (int i = 0; i < 20; i++) { heal(a.player); step(); }
        });
        scenario("Rain Death: leap 28509, take-off 28517, ceiling 28518 once, stalactites 6145 on the other sections, landing 28519", () -> {
            Native950BossFight av = fam[0].f(0);
            heal(a.player);
            fam[0].phase = 1; fam[0].nextSpecial = av.now();
            int ceiling = 0, waves = 0, maxStalactites = 0; boolean leap = false, takeoff = false, land = false;
            for (int i = 0; i < 24; i++) {
                heal(a.player);
                List<Native950BossSeamAcceptance.Frame> fr = step();
                leap |= npcAnim(fr, 28509); takeoff |= npcAnim(fr, 28517); land |= npcAnim(fr, 28519);
                if (npcAnim(fr, 28518)) ceiling++;
                int st = mapAnims(fr, 6145).size();
                if (st > 0) { waves++; maxStalactites = Math.max(maxStalactites, st); }
            }
            check(leap && takeoff, "leap 28509 and take-off 28517");
            check(ceiling == 1, "the ceiling sequence 28518 is sent once: " + ceiling);
            check(waves == 6 && maxStalactites >= 15, "six waves of stalactites over the fifteen other sections: " + waves + " waves, max " + maxStalactites);
            check(land, "landing 28519");
        });
        scenario("Burn Phase: leaps, channels 28508 + 6141 / 28507 + 6142, twelve ring tiles 6144, explosion 28513/28514 + 6143", () -> {
            Native950BossFight av = fam[0].f(0);
            fam[0].phase = 2; fam[0].nextSpecial = av.now();
            boolean leapA = false, burnA = false, burnN = false, explode = false; int ring = 0;
            for (int i = 0; i < 40; i++) { // BOSSAUTH heart: the explosion follows the ring's disappearance (+34)
                heal(a.player);
                List<Native950BossSeamAcceptance.Frame> fr = step();
                leapA |= npcAnim(fr, 28510);
                if (npcAnim(fr, 28508) && npcSpot(fr, 6141)) burnA = true;
                if (npcAnim(fr, 28507) && npcSpot(fr, 6142)) burnN = true;
                ring = Math.max(ring, mapAnims(fr, 6144).size());
                if (npcAnim(fr, 28513) && npcAnim(fr, 28514) && mapAnims(fr, 6143).size() == 1) explode = true;
            }
            check(leapA, "Avaryss leaps 28510");
            check(burnA && burnN, "both channels with their glows");
            check(ring == 12, "twelve ring tiles 6144: " + ring);
            check(explode, "the explosion 28513 + 28514 + 6143 on the centre");
            refusals(s[0]);
        });
        scenario("Twin Furies death: Avaryss 28249 and Nymora 28243 when the shared pool empties", () -> {
            Native950BossFight av = fam[0].f(0);
            fam[0].nextSpecial = Long.MAX_VALUE / 4; av.setNextAttack(10000); fam[0].f(1).setNextAttack(10000);
            fam[0].pool = 10;
            w.nativeCombat().abilityHit(a.player, fam[0].npcs[0], 100, false);
            boolean a1 = false, n1 = false;
            for (int i = 0; i < 2; i++) { List<Native950BossSeamAcceptance.Frame> fr = step(); a1 |= npcAnim(fr, 28249); n1 |= npcAnim(fr, 28243); }
            check(a1 && n1, "death 28249 + 28243");
        });
        scenario("Twin Furies hard mode lava bomb: 6151 from the sister, marker 2789 and impact 6056 on the landing tile", () -> {
            Native950BossInstances.Session hs = open(2, true);
            NPC h = boss(hs);
            Native950BTwinFuries.Family hf = ((Native950BTwinFuries.Sister) w.nativeCombat().fight(h).encounter()).family;
            engage(h);
            hf.f(0).setNextAttack(10000); hf.f(1).setNextAttack(10000); hf.nextSpecial = Long.MAX_VALUE / 4;
            hf.lava(hf.f(0), 2, false, 1);
            List<Native950BossSeamAcceptance.Frame> launch = null;
            for (int i = 0; i < 3 && launch == null; i++) { List<Native950BossSeamAcceptance.Frame> fr = step(); if (!proj(fr, 6151).isEmpty()) launch = fr; }
            check(launch != null, "the red bomb 6151 launches");
            List<WorldTile> mark = mapAnims(launch, 2789);
            check(mark.size() == 1, "the marker 2789 on the landing tile");
            check(proj(launch, 6151).get(0)[1] == 90, "the bomb lands on the third tick (cycle 90)");
            step(); step();
            List<Native950BossSeamAcceptance.Frame> land = step();
            List<WorldTile> impact = mapAnims(land, 6056);
            check(impact.size() == 1 && impact.get(0).matches(mark.get(0)), "6056 on the marked tile at landing");
            List<Native950BossSeamAcceptance.Frame> bounce = null;
            for (int i = 0; i < 4 && bounce == null; i++) { List<Native950BossSeamAcceptance.Frame> fr = step(); if (!proj(fr, 6151).isEmpty()) bounce = fr; }
            check(bounce != null, "the bomb bounces on");
            refusals(hs);
        });
    }

    // ================================================================== Gregorovic
    static void gregorovic() {
        final Native950BossInstances.Session[] s = new Native950BossInstances.Session[1];
        final NPC[] n = new NPC[1];
        final Native950BGregorovic.Encounter[] e = new Native950BGregorovic.Encounter[1];
        scenario("Gregorovic: instance, engaged by the encrypted Attack option", () -> {
            int from = a.frames.size();
            s[0] = open(3, false); n[0] = boss(s[0]);
            e[0] = (Native950BGregorovic.Encounter) w.nativeCombat().fight(n[0]).encounter();
            step(); barOpened(since(from), "Gregorovic", 33225, 200000, 1);
            engage(n[0]);
        });
        scenario("Gregorovic melee 28226 (boss guide 'Attack')", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            // a teleport drops the player out of the fight (and an untargeted boss wanders), so re-acquire first, then WALK
            // (encrypted walk packet) onto a side-contact tile
            awaitTarget(f); settle(n[0]); walkTo(side(n[0])); check(f.distance(a.player) == 1 && f.target() == a.player, "in melee reach: " + f.distance(a.player));
            e[0].step = 0; e[0].nextSwap = Long.MAX_VALUE / 4; f.setNextAttack(0);
            List<Native950BossSeamAcceptance.Frame> fr = step();
            check(npcAnim(fr, 28226), "melee 28226 " + seqs(fr) + " distance " + f.distance(a.player) + " step " + e[0].step);
            check(!npcAnim(fr, 28228), "not the glaive throw 28228");
        });
        scenario("Gregorovic ranged 28228: two glaives 6132 ending on the two hit ticks", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            awaitTarget(f); settle(n[0]);
            WorldTile centre = s[0].instance().tileOf(Native950HeartRoom.tile(3299, 7075));
            walkTo(Native950BossSeamAcceptance.nearestFree(n[0].transform(4 * Integer.signum(centre.getX() - n[0].getX()), 4 * Integer.signum(centre.getY() - n[0].getY()), 0))); check(f.distance(a.player) > 1 && f.target() == a.player, "out of melee reach: " + f.distance(a.player));
            e[0].openingAutos = 0; // BOSSAUTH telos: a throw from 3+ tiles is one of the two opening autos (attack range 8, then 2 - wiki Gregorovic/Strategies, Overview)
            e[0].step = 0; f.setNextAttack(0);
            List<Native950BossSeamAcceptance.Frame> t0 = step();
            check(npcAnim(t0, 28228), "ranged 28228 " + seqs(t0) + " distance " + f.distance(a.player) + " step " + e[0].step);
            List<int[]> g = proj(t0, 6132);
            check(g.size() == 2, "two glaives: " + g.size());
            check(g.get(0)[1] == 60 && g.get(1)[1] == 90, "they land on cycles 60 and 90: " + g.get(0)[1] + "/" + g.get(1)[1]);
        });
        scenario("Gregorovic trick knife: 28229 + knife 6135", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            adjacent(n[0]); armG(f, e[0], 3);
            List<Native950BossSeamAcceptance.Frame> t0 = step();
            check(npcAnim(t0, 28229), "trick knife 28229");
            boolean knife = false;
            for (int i = 0; i < 3 && !knife; i++) { heal(a.player); knife = !proj(step(), 6135).isEmpty(); }
            check(knife, "the knife 6135 flies");
            steps(4);
        });
        scenario("Gregorovic spirit: 2263 rises from the mask, the spirit appears with 24724", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            adjacent(n[0]); armG(f, e[0], 7);
            List<Native950BossSeamAcceptance.Frame> t0 = step();
            check(proj(t0, 2263).size() == 1, "the rise projectile 2263");
            check(npcAnim(t0, 24724), "the spirit 24724");
            e[0].clearAdds();
        });
        scenario("Gregorovic glaive throw: 28494 + falling glaives 6139", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            a.move(Native950BossSeamAcceptance.nearestFree(s[0].instance().tileOf(Native950HeartRoom.tile(3299, 7075)))); armG(f, e[0], 11);
            List<Native950BossSeamAcceptance.Frame> t0 = step();
            check(npcAnim(t0, 28494), "glaive throw 28494");
            check(mapAnims(t0, 6139).size() >= 3, "falling glaives 6139: " + mapAnims(t0, 6139).size());
            steps(5);
        });
        scenario("Gregorovic shadow clones: 28234 + 6131 on each shadow's tile, shadow 28232; swap 6137 on both and on arrival", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            adjacent(n[0]); quietG(f, e[0]);
            w.nativeCombat().abilityHit(a.player, n[0], 7000, false);
            w.nativeCombat().abilityHit(a.player, n[0], 7000, false);
            e[0].nextSwap = Long.MAX_VALUE / 4;
            List<Native950BossSeamAcceptance.Frame> t0 = step();
            check(e[0].liveShadows() == 2, "two shadows at 70%: " + e[0].liveShadows());
            check(npcAnim(t0, 28234), "shadow clones 28234 (boss guide)");
            check(mapAnims(t0, 6131).size() == 2, "6131 on both shadow tiles: " + mapAnims(t0, 6131).size());
            check(npcAnim(t0, 28232), "the shadows arrive with 28232");
            e[0].nextSwap = f.now();
            List<Native950BossSeamAcceptance.Frame> sw = step();
            check(npcSpots(sw, 6137) >= 2, "6137 on Gregorovic and the shadow");
            step();
            check(npcSpots(step(), 6137) >= 2, "6137 again where both reappear");
        });
        scenario("Gregorovic shadow attack: 28493 + 6133", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            quietG(f, e[0]);
            NPC shadow = null; for (NPC x : e[0].adds) if (x.getId() == 22444 && !x.isDead()) shadow = x;
            check(shadow != null, "a live shadow");
            a.move(Native950BossSeamAcceptance.nearestFree(shadow.transform(-2, 0, 0)));
            Native950BossFight sf = s[0].battle().fight(shadow);
            boolean seen = false;
            for (int i = 0; i < 8 && !seen; i++) { heal(a.player); sf.setNextAttack(0); List<Native950BossSeamAcceptance.Frame> fr = step(); seen = npcAnim(fr, 28493) && !proj(fr, 6133).isEmpty(); }
            check(seen, "the shadow throws with 28493 + 6133");
            e[0].clearAdds();
        });
        scenario("Gregorovic death: 28225", () -> {
            Native950BossFight f = w.nativeCombat().fight(n[0]);
            quietG(f, e[0]); e[0].clearAdds();
            n[0].setHitpoints(1);
            w.nativeCombat().abilityHit(a.player, n[0], 100, false);
            List<Native950BossSeamAcceptance.Frame> fr = step();
            check(n[0].isDead() && npcAnim(fr, 28225), "death 28225");
            refusals(s[0]);
        });
        scenario("Gregorovic hard mode Join Me: 28500 + 6140, wights attack with their sequences, the player's glaive is 6133", () -> {
            Native950BossInstances.Session hs = open(3, true);
            NPC h = boss(hs);
            Native950BossFight f = w.nativeCombat().fight(h);
            Native950BGregorovic.Encounter he = (Native950BGregorovic.Encounter) f.encounter();
            engage(h); adjacent(h); quietG(f, he);
            he.firstShadows = he.secondShadows = true;
            List<Native950BossSeamAcceptance.Frame> join = null;
            for (int i = 0; i < 20 && !he.joining; i++) { w.nativeCombat().abilityHit(a.player, h, 40000, false); join = step(); he.firstShadows = he.secondShadows = true; }
            check(he.joining, "Join Me started");
            check(join != null && npcAnim(join, 28500) && npcSpot(join, 6140), "Join Me 28500 + 6140 on the lethal tick");
            NPC wight = null; for (NPC x : he.adds) if (x.getId() >= 22447 && x.getId() <= 22449 && !x.isDead()) { wight = x; break; }
            check(wight != null, "a wight hunter");
            adjacent(wight); tick(2);
            a.npc(wight, 1);
            boolean playerGlaive = false, wrong = false;
            for (int i = 0; i < 8; i++) {
                heal(a.player);
                List<Native950BossSeamAcceptance.Frame> fr = step();
                if (!proj(fr, 6133).isEmpty()) playerGlaive = true;
                if (any(fr, ServerPacket.PLAYER_INFO, seqBlock(28228))) wrong = true;
            }
            check(playerGlaive, "the transformed player's attack throws 6133");
            check(!wrong, "Gregorovic's 28228 is never played on the player");
            refusals(hs);
        });
    }

    // ================================================================== driving (rotation state only)
    static Native950BossInstances.Session open(int faction, boolean hard) {
        if (Native950BossInstances.of(a.player) != null) Native950BossInstances.leave(a.player);
        tick(2);
        heal(a.player);
        Native950BossStatus.freedom(a.player);
        Native950HeartRoom room = Native950HeartRoom.ALL[faction];
        a.move(room.lobby); tick(2);
        Native950BSysHeartOfGielinor.setCount(a.player, faction, 80);
        Native950BHeartGeneral module = (Native950BHeartGeneral) Native950BossRegistry.module(room.key);
        module.verifyCacheBindings();
        Native950BossInstances.Settings settings = new Native950BossInstances.Settings();
        settings.hardMode = hard;
        Native950BossInstances.Session s = module.create(a.player, settings);
        check(s != null, "create " + room.key + (hard ? " hard" : " normal"));
        tick(2);
        a.move(s.instance().tileOf(room.entry)); tick(2);
        return s;
    }
    static NPC boss(Native950BossInstances.Session s) { return Native950BGwd1Acceptance.family(w, s.key(), s).get(0); }
    /** The encrypted NPC Attack option engages the boss. */
    static void engage(NPC n) {
        adjacent(n); tick(2); a.npc(n, 2); tick(1);
        check(w.nativeCombat().engagedTarget(a.player) == n, "encrypted Attack engages " + n.getId());
        w.nativeCombat().stop(a.player);
    }
    /** Lets a boss finish a walk it queued while it had no target (it keeps walking home even after re-targeting). */
    static void settle(NPC n) { for (int i = 0; i < 16 && n.hasWalkSteps(); i++) { heal(a.player); step(); } check(!n.hasWalkSteps(), n.getId() + " stopped walking"); }
    /** The first free side-contact tile of an NPC. */
    static WorldTile side(NPC n) {
        for (int x = -1; x <= n.getSize(); x++) for (int y = -1; y <= n.getSize(); y++) {
            if (x >= 0 && x < n.getSize() && y >= 0 && y < n.getSize()) continue;
            if ((x < 0 || x >= n.getSize()) && (y < 0 || y >= n.getSize())) continue;
            WorldTile t = n.transform(x, y, 0);
            if (Native950BossAreas.floorFree(t, 1)) return t;
        }
        throw new AssertionError("no side tile around " + n.getId());
    }
    /** Walks there with the encrypted walk packet (a teleport would take the player out of the fight). */
    static void walkTo(WorldTile t) {
        a.walk(t.getX(), t.getY());
        for (int i = 0; i < 8 && !a.player.matches(t); i++) { heal(a.player); step(); }
        check(a.player.matches(t), "walked to " + t + " (at " + new WorldTile(a.player) + ")");
    }
    /** A free tile touching the NPC's side (never a corner diagonal, which melee cannot reach). */
    static void adjacent(NPC n) {
        for (int x = -1; x <= n.getSize(); x++) for (int y = -1; y <= n.getSize(); y++) {
            if (x >= 0 && x < n.getSize() && y >= 0 && y < n.getSize()) continue;
            if ((x < 0 || x >= n.getSize()) && (y < 0 || y >= n.getSize())) continue;
            WorldTile t = n.transform(x, y, 0);
            if (Native950BossAreas.floorFree(t, 1)) { if (!a.player.matches(t)) a.move(t); heal(a.player); return; }
        }
        throw new AssertionError("no contact tile around " + n.getId());
    }
    /** The boss re-acquires its target a tick or two after the player's own swing is stopped; wait for it (quietly). */
    static void awaitTarget(Native950BossFight f) {
        f.setNextAttack(10000);
        for (int i = 0; i < 8 && f.target() == null; i++) { heal(a.player); step(); }
        check(f.target() != null, "the boss has a target");
    }
    static void arm(Native950BossFight f, Native950BHelwyr.Encounter e, int slot) { awaitTarget(f); e.step = slot; e.held = 0; f.setNextAttack(0); }
    static void quiet(Native950BossFight f, Native950BHelwyr.Encounter e) { f.setNextAttack(10000); }
    static void armV(Native950BossFight f, Native950BVindictaGorvek.Encounter e, int slot) { awaitTarget(f); e.step = slot; e.held = 0; f.setNextAttack(0); }
    static void quietV(Native950BossFight f, Native950BVindictaGorvek.Encounter e) { f.setNextAttack(10000); }
    static void armG(Native950BossFight f, Native950BGregorovic.Encounter e, int slot) { awaitTarget(f); e.step = slot; f.setNextAttack(0); e.nextSwap = Long.MAX_VALUE / 4; }
    static void quietG(Native950BossFight f, Native950BGregorovic.Encounter e) { f.setNextAttack(10000); }
    static int heal(Player p) { p.setHitpoints(p.getMaxHitpoints()); return p.getHitpoints(); }
    static void refusals(Native950BossInstances.Session s) {
        check(s.battle() != null && Native950BossPresentation.refusals(s.battle()) == 0, s.key() + " presentation refusals " + (s.battle() == null ? "no battle" : Native950BossPresentation.refusalReasons(s.battle())));
    }

    // ================================================================== wire decoding (independent encoders)
    static List<Native950BossSeamAcceptance.Frame> step() {
        int from = a.frames.size();
        Native950BossSeamAcceptance.tick(1);
        return new ArrayList<Native950BossSeamAcceptance.Frame>(a.frames.subList(from, a.frames.size()));
    }
    static void steps(int n) { for (int i = 0; i < n; i++) { heal(a.player); step(); } }
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }

    /** NPC_INFO / PLAYER_INFO animation block: four smart2or4null ids then the delay byte 0. */
    static byte[] seqBlock(int seq) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (int i = 0; i < 4; i++) {
            if (seq < 0x7fff) { o.write(seq >>> 8); o.write(seq & 255); }
            else { int v = seq | 0x80000000; o.write(v >>> 24); o.write(v >>> 16 & 255); o.write(v >>> 8 & 255); o.write(v & 255); }
        }
        o.write(0);
        return o.toByteArray();
    }
    /** NPC spot record: slot, u16 id with +128 on the low byte, height 0, delay 0, rotation 0 (0x80 tail). */
    static byte[] npcSpotRecord(int slot, int id) { return new byte[]{(byte) slot, (byte) (id >>> 8), (byte) (id + 128), 0, 0, 0, 0, (byte) 0x80}; }
    static byte[] playerSpotRecord(int slot, int id) { return new byte[]{(byte) (128 - slot), (byte) (id + 128), (byte) (id >>> 8), 0, 0, 0, 0, 0}; }
    static boolean contains(byte[] hay, byte[] needle) {
        outer:
        for (int i = 0; i + needle.length <= hay.length; i++) { for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer; return true; }
        return false;
    }
    static boolean any(List<Native950BossSeamAcceptance.Frame> fs, ServerPacket kind, byte[] needle) { for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == kind && contains(f.body, needle)) return true; return false; }
    static boolean npcAnim(List<Native950BossSeamAcceptance.Frame> fs, int seq) { return any(fs, ServerPacket.NPC_INFO, seqBlock(seq)); }
    /** For failure messages: the Heart sequences (23570-23590, 28195-28530, 24715-24730) found in NPC_INFO. */
    static String seqs(List<Native950BossSeamAcceptance.Frame> fs) {
        StringBuilder b = new StringBuilder("[");
        for (int[] r : new int[][]{{23570, 23590}, {24715, 24730}, {28195, 28530}}) for (int q = r[0]; q <= r[1]; q++) if (npcAnim(fs, q)) b.append(q).append(' ');
        return b.append(']').toString();
    }
    static boolean npcSpot(List<Native950BossSeamAcceptance.Frame> fs, int id) { return npcSpots(fs, id) > 0; }
    static int npcSpots(List<Native950BossSeamAcceptance.Frame> fs, int id) {
        int n = 0;
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.NPC_INFO) for (int s = 0; s < 4; s++) n += occurrences(f.body, npcSpotRecord(s, id));
        return n;
    }
    static int occurrences(byte[] hay, byte[] needle) {
        int n = 0;
        outer:
        for (int i = 0; i + needle.length <= hay.length; i++) { for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer; n++; }
        return n;
    }
    static boolean playerSpot(List<Native950BossSeamAcceptance.Frame> fs, int id) { for (int s = 0; s < 4; s++) if (any(fs, ServerPacket.PLAYER_INFO, playerSpotRecord(s, id))) return true; return false; }
    /** MAP_PROJANIM of {@code gfx}: {start cycle, end cycle}. */
    static List<int[]> proj(List<Native950BossSeamAcceptance.Frame> fs, int gfx) {
        List<int[]> out = new ArrayList<int[]>();
        for (Native950BossSeamAcceptance.Frame f : fs)
            if (f.kind == ServerPacket.MAP_PROJANIM && ((f.body[6] & 255) << 8 | (f.body[7] & 255)) == gfx)
                out.add(new int[]{(f.body[10] & 255) << 8 | (f.body[11] & 255), (f.body[12] & 255) << 8 | (f.body[13] & 255)});
        return out;
    }
    /** The world tiles MAP_PROJANIM of {@code gfx} aim at (zone header + start offset + signed deltas). */
    static List<WorldTile> projTargets(List<Native950BossSeamAcceptance.Frame> fs, int gfx) {
        List<WorldTile> out = new ArrayList<WorldTile>(); int zoneX = 0, zoneY = 0, plane = -1;
        for (Native950BossSeamAcceptance.Frame f : fs) {
            if (f.kind == ServerPacket.UPDATE_ZONE_PARTIAL_FOLLOWS) { zoneY = f.body[0]; zoneX = -f.body[1]; plane = (f.body[2] & 255) - 128; }
            else if (f.kind == ServerPacket.MAP_PROJANIM && plane >= 0 && ((f.body[6] & 255) << 8 | (f.body[7] & 255)) == gfx) {
                int offX = (f.body[0] >> 3) & 7, offY = f.body[0] & 7;
                int[] o = origin();
                out.add(new WorldTile(o[0] + zoneX * 8 + offX + f.body[1], o[1] + zoneY * 8 + offY + f.body[2], plane));
            }
        }
        return out;
    }
    /** The world tiles of MAP_ANIM {@code gfx}, decoded from the zone header that precedes each. */
    static List<WorldTile> mapAnims(List<Native950BossSeamAcceptance.Frame> fs, int gfx) {
        List<WorldTile> out = new ArrayList<WorldTile>(); int zoneX = 0, zoneY = 0, plane = -1;
        for (Native950BossSeamAcceptance.Frame f : fs) {
            if (f.kind == ServerPacket.UPDATE_ZONE_PARTIAL_FOLLOWS) { zoneY = f.body[0]; zoneX = -f.body[1]; plane = (f.body[2] & 255) - 128; }
            else if (f.kind == ServerPacket.MAP_ANIM && f.body.length >= 3 && plane >= 0 && ((f.body[1] & 255) << 8 | (f.body[2] & 255)) == gfx) {
                int offX = (f.body[0] >> 4) & 7, offY = f.body[0] & 7;
                int[] o = origin();
                out.add(new WorldTile(o[0] + zoneX * 8 + offX, o[1] + zoneY * 8 + offY, plane));
            }
        }
        return out;
    }
    static int[] origin() {
        WorldTile loaded = a.player.getLastLoadedMapRegionTile();
        int half = Native950Packets.SCENE_SIZE >> 4;
        return new int[]{(loaded.getChunkX() - half) << 3, (loaded.getChunkY() - half) << 3};
    }
    static int locAnims(List<Native950BossSeamAcceptance.Frame> fs, int seq) {
        int n = 0;
        for (Native950BossSeamAcceptance.Frame f : fs)
            if (f.kind == ServerPacket.LOC_ANIM && ((f.body[3] & 255) << 24 | (f.body[4] & 255) << 16 | (f.body[1] & 255) << 8 | (f.body[2] & 255)) == seq) n++;
        return n;
    }
    static boolean contains(List<WorldTile> tiles, WorldTile t) { for (WorldTile x : tiles) if (x.matches(t)) return true; return false; }

    // ---- boss bar / buff bar (layouts as Native950AvFoundationAcceptance decodes them)
    static List<Native950BossSeamAcceptance.Frame> since(int from) { a.drain(); return new ArrayList<Native950BossSeamAcceptance.Frame>(a.frames.subList(from, a.frames.size())); }
    static int be32(byte[] x, int o) { return ((x[o] & 255) << 24) | ((x[o + 1] & 255) << 16) | ((x[o + 2] & 255) << 8) | (x[o + 3] & 255); }
    /** IF_OPENSUB: parent hash BE32, child id at 16/17. */
    static boolean opened(List<Native950BossSeamAcceptance.Frame> fs, int parent, int child) {
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.IF_OPENSUB && be32(f.body, 0) == parent && (((f.body[16] - 128) & 255) | ((f.body[17] & 255) << 8)) == child) return true;
        return false;
    }
    static boolean closed(List<Native950BossSeamAcceptance.Frame> fs, int parent) {
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.IF_CLOSESUB) { byte[] x = f.body; if ((((x[1] & 255) << 24) | ((x[0] & 255) << 16) | ((x[3] & 255) << 8) | (x[2] & 255)) == parent) return true; }
        return false;
    }
    static Integer varp(List<Native950BossSeamAcceptance.Frame> fs, int id) {
        Integer v = null;
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.VARP_LARGE) { byte[] x = f.body; if ((((x[0] - 128) & 255) | ((x[1] & 255) << 8)) == id) v = ((x[4] & 255) << 24) | ((x[5] & 255) << 16) | ((x[2] & 255) << 8) | (x[3] & 255); }
        return v;
    }
    static Integer varbit(List<Native950BossSeamAcceptance.Frame> fs, int id) {
        Integer v = null;
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.VARBIT_LARGE) { byte[] x = f.body; if (((x[4] & 255) | ((x[5] & 255) << 8)) == id) v = be32(x, 0); }
        return v;
    }
    /** RUNCLIENTSCRIPT {@code script} with exactly these int arguments. */
    static boolean script(List<Native950BossSeamAcceptance.Frame> fs, int script, int... args) {
        for (Native950BossSeamAcceptance.Frame f : fs) {
            if (f.kind != ServerPacket.RUNCLIENTSCRIPT) continue;
            byte[] x = f.body; int n = 0; while (x[n] != 0) n++;
            if (n != args.length || be32(x, x.length - 4) != script) continue;
            boolean same = true;
            for (int i = 0; i < n; i++) if (be32(x, n + 1 + 4 * (n - 1 - i)) != args[i]) same = false;
            if (same) return true;
        }
        return false;
    }
    static final int BAR_SLOT = (1477 << 16) | 571;
    /** The retail boss bar (1181 in 1477:571) opened with this struct, base life points and mode (1 Normal / 2 Hard). */
    static void barOpened(List<Native950BossSeamAcceptance.Frame> fs, String who, int struct, int max, int mode) {
        check(opened(fs, BAR_SLOT, 1181), who + ": IF_OPENSUB mounts the boss bar 1181 in 1477:571");
        check(Integer.valueOf(struct).equals(varp(fs, 10946)), who + ": varp 10946 = boss bar struct " + struct + " (was " + varp(fs, 10946) + ")");
        check(Integer.valueOf(max).equals(varbit(fs, 53294)), who + ": varbit 53294 = " + max + " life points (was " + varbit(fs, 53294) + ")");
        check(varbit(fs, 53292) != null && varbit(fs, 53292) <= max, who + ": varbit 53292 carries the current life points");
        check(Integer.valueOf(mode).equals(varp(fs, 10950)), who + ": varp 10950 = mode " + mode + " (was " + varp(fs, 10950) + ")");
    }
}
