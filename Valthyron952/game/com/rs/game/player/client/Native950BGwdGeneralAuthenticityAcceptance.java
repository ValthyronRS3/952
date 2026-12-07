package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH gwd1: wire-level proof of the authenticity fixes for General Graardor, Commander Zilyana, K'ril Tsutsaroth and
 * the boss instance timer (interface 861). Real sessions (ISAAC-encrypted object, button and attack input through the
 * native router), real world ticks and the read-only 950 cache; every assertion reads the decrypted server frames
 * (NPC_INFO / PLAYER_INFO byte records, MAP_ANIM + zone base, MAP_PROJANIM, VORBIS_SPEECH_SOUND, MESSAGE_GAME, VARP,
 * IF_OPENSUB / IF_CLOSESUB / IF_SETHIDE, MUSIC) or the server state the client cannot see (status deadlines, damage).
 * Boss decisions are pinned with constant {@link Native950BossRandom#scripted} sources. Compiles on master (the new gwd1
 * classes are reached by reflection only), so a master run fails every changed mechanic BY NAME (negative control).
 */
public final class Native950BGwdGeneralAuthenticityAcceptance {
    private static final Charset CP1252 = Charset.forName("windows-1252");
    private static final Map<String, String> RESULTS = new LinkedHashMap<String, String>();
    private static Native950BossRandom next = Native950BossRandom.scripted(0.5);
    private static Native950World world;
    private static Native950BossSeamAcceptance.Client a, b, c;
    private static int checks;

    public static void main(String[] args) throws Exception {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true"); System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false"); Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> next);
            world = Native950World.getInstance(); world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-gwd1-auth-"));
            world.execute(() -> { run(store); return null; }).get(1800, TimeUnit.SECONDS);
        } catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
        int failed = 0;
        for (Map.Entry<String, String> e : RESULTS.entrySet()) { System.out.println(e.getValue() + "  " + e.getKey()); if (!e.getValue().startsWith("PASS")) failed++; }
        if (failed == 0) { System.out.println("PASS Native950BGwdGeneralAuthenticityAcceptance " + RESULTS.size() + " scenarios, " + checks + " checks"); System.exit(0); }
        System.out.println("FAIL Native950BGwdGeneralAuthenticityAcceptance " + failed + " of " + RESULTS.size() + " scenarios failed");
        System.exit(1);
    }

    private static void run(Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0)); world.addAuthoredNpc(bank, null, 0);
        Native950Gwd1Room bandos = Native950Gwd1Room.ALL[0];
        a = new Native950BossSeamAcceptance.Client(world, "gwdauth1", 1, new int[]{71, 27, 17, 13}, bandos.lobby, content, store, bank);
        b = new Native950BossSeamAcceptance.Client(world, "gwdauth2", 2, new int[]{73, 29, 19, 15}, bandos.lobby, content, store, bank);
        c = new Native950BossSeamAcceptance.Client(world, "gwdauth3", 3, new int[]{75, 31, 21, 17}, bandos.lobby, content, store, bank);
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        for (Player p : Arrays.asList(a.player, b.player, c.player)) {
            for (int skill : new int[]{Skills.STRENGTH, Skills.AGILITY, Skills.RANGE, Skills.HITPOINTS, Skills.PRAYER, Skills.MAGIC})
                Native950KingBlackDragonAcceptance.level(p, skill, 99);
            p.getCombatDefinitions().setAutoRetaliate(false);
        }
        try {
            Native950BossSeamAcceptance.tick(3);
            scenario("T1 instance timer 861 opens in the Boss Kill Timer slot with varp 9925 = expiry minute (59 minutes shown)", Native950BGwdGeneralAuthenticityAcceptance::timerOpens);
            scenario("T2 instance timer 861 closes when the member leaves the instance", Native950BGwdGeneralAuthenticityAcceptance::timerCloses);
            scenario("T3 861 'Collection log' opens the instance boss's collection log (Beasts browser + 656, varp 9213 = Graardor's log 2724)", Native950BGwdGeneralAuthenticityAcceptance::timerCollectionLog);
            scenario("G1 Graardor uses the ranged shockwave (projectile 1200) on a target outside melee reach", Native950BGwdGeneralAuthenticityAcceptance::graardorRanged);
            scenario("G2 Graardor battle cry carries its voice-over (sound 3219 'Death to our enemies!')", Native950BGwdGeneralAuthenticityAcceptance::graardorVoice);
            scenario("G3 Fastest spawn speed respawns Graardor 45 ticks after his death", Native950BGwdGeneralAuthenticityAcceptance::spawnSpeed);
            scenario("G4 hard-mode smash: rocks fall (3863) around the main target's CURRENT tile and land 2 ticks later", Native950BGwdGeneralAuthenticityAcceptance::rocksFollow);
            scenario("G5 hard-mode smash fists hit only the 3x3 in front of Graardor", Native950BGwdGeneralAuthenticityAcceptance::smashFront);
            scenario("G6 hard-mode Graardor mad! leaves a lasting attack boost", Native950BGwdGeneralAuthenticityAcceptance::madBoost);
            scenario("G7 Bandos Battalion (archive 8623) plays in Bandos's Stronghold", Native950BGwdGeneralAuthenticityAcceptance::bandosMusic);
            scenario("G8 hard-mode protect/smash: a bleed given while Graardor's stance is up is cleared (encrypted Dismember)", Native950BGwdGeneralAuthenticityAcceptance::stanceClearsBleeds);
            scenario("Z1 Zilyana switches to the player who has done the most damage to her", Native950BGwdGeneralAuthenticityAcceptance::zilyanaTopDamager);
            scenario("Z2 Zilyana's lightning wall (1194) appears only on players her magic hits", Native950BGwdGeneralAuthenticityAcceptance::zilyanaWallOnHit);
            scenario("Z3 hard-mode Zilyana drops from the ceiling (19876) when she spawns", Native950BGwdGeneralAuthenticityAcceptance::zilyanaCeilingDrop);
            scenario("Z4 hard-mode Lightning is sent at the players (5019 on their tiles) and bounces", Native950BGwdGeneralAuthenticityAcceptance::zilyanaStorm);
            scenario("Z5 blood spells enrage Zilyana (wiki message; Exsanguinate-free Desert Treasure spells)", Native950BGwdGeneralAuthenticityAcceptance::zilyanaBlood);
            scenario("K1 K'ril prayer destruction on a praying target: YARR + voice 3274 + notice, split to adjacent players, half prayer", Native950BGwdGeneralAuthenticityAcceptance::krilPrayerDestruction);
            scenario("K2 hard-mode stomp binds a player under K'ril for 3.6 seconds (6 ticks)", Native950BGwdGeneralAuthenticityAcceptance::krilStomp);
            scenario("K3 hard-mode charge: red notice, invulnerable, hits players in front and not beside", Native950BGwdGeneralAuthenticityAcceptance::krilCharge);
            scenario("K4 hard-mode enraged mode swings on a 2-tick cadence for 8 ticks, with its red notice", Native950BGwdGeneralAuthenticityAcceptance::krilEnrage);
            scenario("K5 hard-mode spikes: red notice", Native950BGwdGeneralAuthenticityAcceptance::krilSpikesNotice);
            scenario("R1 Graardor's lore book is per-player scenery (75466 / varbit 15169): Take once, never shown to an owner, no ground book", Native950BGwdGeneralAuthenticityAcceptance::loreBook);
            scenario("P1 ;;nxt boss gwdfx plays the generals' effects on the live boss (live-check tooling)", Native950BGwdGeneralAuthenticityAcceptance::previewCommand);
            scenario("H1 no boss hook failures", () -> check(Native950BossHooks.failures().isEmpty(), "hook failures " + Native950BossHooks.failures()));
        } finally {
            for (Native950BossSeamAcceptance.Client x : Arrays.asList(a, b, c)) if (x != null && !x.released) { world.releaseForTest(x.session); x.released = true; }
        }
    }

    // ================================================================== framework: the instance timer
    private static void timerOpens() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[0];
        int mark = a.frames.size();
        Native950BossInstances.Session s = open(a, r, false, 0, 0.5);
        tick(2);
        List<Native950BossSeamAcceptance.Frame> f = since(a, mark);
        check(opened(f, 1477, 655, 861), "IF_OPENSUB 861 into 1477:655 (enum 7716 key 1021 struct 28660 host)");
        check(Boolean.FALSE.equals(hidden(f, 1477, 653)), "IF_SETHIDE unhides the slot wrapper 1477:653");
        Integer minute = varp(f, 9925);
        check(minute != null, "VARP 9925 sent");
        long now = Utils.currentTimeMillis();
        int shown = minute - (int) (now / 60000L) - 1;
        check(shown == 59 || shown == 58, "CS2 15915 shows 59 minutes (and X seconds) on a fresh one-hour instance: " + shown);
        long expiry = now + (s.expiresTick() - Native950BossClock.now()) * 600L;
        check(minute == (int) (expiry / 60000L), "varp 9925 = expiry in Unix minutes " + minute + " vs " + expiry / 60000L);
    }
    private static void timerCloses() {
        int opening = a.frames.size();
        open(a, Native950Gwd1Room.ALL[0], false, 0, 0.5); tick(2);
        check(Native950BossInstances.of(a.player) != null && opened(since(a, opening), 1477, 655, 861), "in an instance with the timer shown");
        int mark = a.frames.size();
        Native950BossInstances.leave(a.player); tick(3);
        List<Native950BossSeamAcceptance.Frame> f = since(a, mark);
        check(closedSub(f, 1477, 655), "IF_CLOSESUB 1477:655");
        check(Boolean.TRUE.equals(hidden(f, 1477, 653)), "the wrapper 1477:653 is hidden again");
    }
    /** 861:6 op 1 (tooltip "Open the boss collection log for the boss you are currently fighting."), an encrypted click. */
    private static void timerCollectionLog() {
        int opening = a.frames.size();
        open(a, Native950Gwd1Room.ALL[0], false, 0, 0.5); tick(2);
        check(opened(since(a, opening), 1477, 655, 861), "in Graardor's instance with the timer shown");
        int mark = a.frames.size();
        a.button(861, 6, 1, -1, -1); tick(2);
        List<Native950BossSeamAcceptance.Frame> f = since(a, mark);
        check(opened(f, 1477, 716, 1448), "the Adventures > Beasts browser (1448 at 1477:716) opens");
        check(opened(f, 1477, 731, 656), "IF_OPENSUB 656 (the boss collection log) at 1477:731");
        check(Integer.valueOf(2631).equals(varp(f, 9212)), "varp 9212 = 2631 (the boss collection category)");
        int expected = Native950BossRecords.ordinal(2724);
        check(expected >= 0 && Integer.valueOf(expected).equals(varp(f, 9213)), "varp 9213 = ordinal " + expected + " of General Graardor's log 2724: " + varp(f, 9213));
        a.button(656, 27, 1, -1, -1); a.button(1477, 9, 1, -1, -1); tick(1);          // close the log, then the browser
    }

    // ================================================================== General Graardor
    private static void graardorRanged() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[0];
        Native950BossInstances.Session s = open(a, r, false, 0, 0.95);
        NPC boss = general(s, r); Native950BossFight f = fight(boss); quietGuards(s, r);
        f.setNextAttack(10000);
        WorldTile far = free(boss, 3, 4); check(far != null, "a chamber tile 3-4 tiles from Graardor");
        a.move(far); tick(1); f.setTarget(a.player);
        int mark = a.frames.size();
        f.setNextAttack(0); tick(2);
        List<Native950BossSeamAcceptance.Frame> out = since(a, mark);
        check(npcAnims(out, 17391) >= 1, "ranged animation 17391 while the target is out of melee reach");
        check(projectiles(out).contains(1200), "MAP_PROJANIM graphic 1200 (the shockwave) toward the player: " + projectiles(out));
    }
    private static void graardorVoice() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[0];
        Native950BossInstances.Session s = open(a, r, false, 0, 0.0);
        NPC boss = general(s, r); Native950BossFight f = fight(boss); quietGuards(s, r);
        f.setNextAttack(10000); a.move(contact(boss)); tick(1); f.setTarget(a.player);
        int mark = a.frames.size();
        f.setNextAttack(0); tick(2);
        List<Native950BossSeamAcceptance.Frame> out = since(a, mark);
        check(npcSays(out, "Death to our enemies!"), "NPC_INFO says 'Death to our enemies!'");
        check(voices(out).contains(3219), "VORBIS_SPEECH_SOUND 3219 (wiki Bucket sound_id of 'General Graardor - Death to our enemies.ogg'): " + voices(out));
    }
    private static void spawnSpeed() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[0];
        Native950BossInstances.Session s = open(a, r, false, 2, 0.5);
        check(s.settings().spawnSpeed == 2, "Fastest chosen on the 1591 window (two encrypted presses of 29)");
        NPC boss = general(s, r); Native950BossFight f = fight(boss); quietGuards(s, r); f.setNextAttack(10000);
        a.move(contact(boss)); tick(1);
        boss.setHitpoints(1); world.nativeCombat().abilityHit(a.player, boss, 50, false);
        check(boss.isDead(), "Graardor killed");
        int ticks = 0;
        while (ticks < 200 && (boss.isDead() || f.state() == Native950BossFight.State.HIDDEN || f.state() == Native950BossFight.State.DYING)) { tick(1); ticks++; }
        check(ticks >= 44 && ticks <= 46, "respawn 45 ticks (27 seconds, wiki Instance 'Fastest') after the death, measured " + ticks);
    }
    private static void rocksFollow() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[0];
        Native950BossInstances.Session s = open(a, r, true, 0, 0.5);
        NPC boss = general(s, r); Native950BossFight f = fight(boss); quietGuards(s, r); f.setNextAttack(10000);
        a.move(contact(boss)); tick(1); f.setTarget(a.player); a.player.setHitpoints(a.player.getMaxHitpoints());
        hard(f).begin(f, 3);
        WorldTile away = free(boss, 4, 6); check(away != null, "a chamber tile 4-6 from Graardor");
        a.move(away); tick(1);
        int mark = a.frames.size();
        for (int i = 0; i < 6; i++) tick(1);                                   // through the first wave (age 5)
        List<int[]> rocks = mapAnims(a, since(a, mark), 3863);
        check(!rocks.isEmpty(), "falling-rock graphic 3863 (shadow + fall) on the first wave");
        for (int[] rock : rocks) check(Math.abs(rock[0] - a.player.getX()) <= 4 && Math.abs(rock[1] - a.player.getY()) <= 5,
                "rock at " + rock[0] + "," + rock[1] + " lies in the 9x11 around the target's current tile " + a.player.getX() + "," + a.player.getY());
        int before = a.player.getHitpoints(); mark = a.frames.size();
        tick(2);
        check(!mapAnims(a, since(a, mark), 3862).isEmpty(), "impact 3862 where the rock lands, 2 ticks after its shadow");
        check(a.player.getHitpoints() < before, "the rock that fell on the target's tile hit (hard typeless 600-1000)");
    }
    private static void smashFront() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[0];
        Native950BossInstances.Session s = open(a, r, true, 0, 0.5);
        NPC boss = general(s, r); Native950BossFight f = fight(boss); quietGuards(s, r); f.setNextAttack(10000);
        place(a, boss, f, -1, 1);
        join(b, r, s);
        WorldTile side = boss.transform(-2, 3, 0);
        check(Native950BossAreas.floorFree(side, 1), "a free tile two off the west front band");
        b.move(side); tick(1);
        check(a.player.matches(boss.transform(-1, 1, 0)) && b.player.matches(boss.transform(-2, 3, 0)), "positions held: a in front (west), b beside the front band");
        a.player.setHitpoints(a.player.getMaxHitpoints()); b.player.setHitpoints(b.player.getMaxHitpoints());
        int ha = a.player.getHitpoints(), hb = b.player.getHitpoints();
        f.setTarget(a.player); hard(f).begin(f, 3); tick(3);                  // a is the main target: Graardor faces west
        check(a.player.getHitpoints() < ha, "the player in the 3x3 in front is hit by the fists (never misses)");
        check(b.player.getHitpoints() == hb, "a player 2 tiles away but outside the 3x3 in front is not hit");
        Native950BossInstances.leave(b.player); tick(1);
    }
    /** Puts x at (dx, dy) from the boss's south-west tile while the boss stands still (no target, no walk steps). */
    private static void place(Native950BossSeamAcceptance.Client x, NPC boss, Native950BossFight f, int dx, int dy) {
        for (int i = 0; i < 6; i++) {
            boss.resetWalkSteps(); f.setTarget(null); tick(2);
            WorldTile want = boss.transform(dx, dy, 0); x.move(want); tick(1);
            if (x.player.matches(boss.transform(dx, dy, 0))) return;
        }
        throw new AssertionError(x.name + " could not be placed at " + dx + "," + dy + " from the boss");
    }
    /** GGS: "any bleeds given when Graardor is in his defensive stance will be cleared instantly" (Protect), and the bleeds
     *  are cleared while his fists are down (Smash) - a bleed given AFTER the shout must not keep hitting. */
    private static void stanceClearsBleeds() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[0];
        Native950BossInstances.Session s = open(a, r, true, 0, 0.5);
        NPC boss = general(s, r); Native950BossFight f = fight(boss); quietGuards(s, r); f.setNextAttack(10000);
        Player p = a.player;
        Native950KingBlackDragonAcceptance.level(p, Skills.ATTACK, 99);
        p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON, new com.rs.game.item.Item(1277)); p.getAppearence().generateAppearenceData();
        WorldTile spot = null;                                                    // a side tile while Graardor stands still
        for (int i = 0; i < 6; i++) {
            boss.resetWalkSteps(); f.setTarget(null); tick(2);
            spot = contact(boss); a.move(spot); tick(1);
            if (a.player.matches(spot) && dist(boss, a.player) == 1) break;
        }
        check(spot != null && a.player.matches(spot) && dist(boss, a.player) == 1, "beside Graardor, not under him");
        a.npc(boss, 2);
        for (int i = 0; i < 8 && world.nativeCombat().engagedTarget(p) != boss; i++) tick(1);
        check(world.nativeCombat().engagedTarget(p) == boss, "an encrypted Attack engages Graardor");
        f.setTarget(p);
        for (int type : new int[]{2, 3}) {
            String name = type == 2 ? "protect" : "smash";
            hard(f).begin(f, type); tick(type == 2 ? 1 : 3);                         // after the shout: stance age 1 / fists down
            Native950DefensiveAcceptance.ready(p);
            world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.LETHAL);
            Native950DefensiveAcceptance.cast(a, "dismember");
            world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
            int given = Native950OffensiveAbilities.bleeds(p);
            for (int i = 0; i < 2 && given == 0; i++) { tick(1); given = Native950OffensiveAbilities.bleeds(p); }
            check(given > 0, name + ": encrypted Dismember gives Graardor a bleed after the shout (" + given + " bleed(s), Dismember cooldown "
                    + Native950Abilities.remaining(p, Native950AbilityBook.byName("dismember")) + ")");
            tick(3);
            check(Native950OffensiveAbilities.bleeds(p) == 0, name + ": that bleed is cleared before its next hit (" + Native950OffensiveAbilities.bleeds(p) + " left)");
            p.setHitpoints(p.getMaxHitpoints());
        }
    }
    private static void madBoost() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[0];
        Native950BossInstances.Session s = open(a, r, true, 0, 0.5);
        NPC boss = general(s, r); Native950BossFight f = fight(boss); quietGuards(s, r); f.setNextAttack(10000);
        a.move(contact(boss)); tick(1); f.setTarget(a.player); a.player.setHitpoints(a.player.getMaxHitpoints());
        hard(f).begin(f, 1);
        int mark = a.frames.size();
        tick(12);
        check(npcAnims(since(a, mark), 17389) >= 5, "five punches (17389) of Graardor mad!");
        check(Integer.valueOf(1).equals(call(f.encounter(), "madBoosts")), "the attack boost stays after the special (GGS 'that remains for the rest of the fight')");
    }
    private static void bandosMusic() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[0];
        leaveAll();
        a.move(new WorldTile(2870, 5320, 0)); tick(3);
        int mark = a.frames.size();
        a.move(r.lobby); tick(3);
        check(musics(since(a, mark)).contains(8623), "MUSIC archive 8623 (Bandos Battalion, track 492) in the stronghold lobby: " + musics(since(a, mark)));
        mark = a.frames.size();
        a.move(new WorldTile(2870, 5320, 0)); tick(3);
        check(musics(since(a, mark)).contains(8567), "MUSIC archive 8567 (Armageddon) back in the main hall: " + musics(since(a, mark)));
        a.move(r.lobby); tick(2);
    }

    private static void loreBook() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[0];
        Native950BossInstances.Session s = open(a, r, false, 0, 0.0);                   // every roll 0: the 1/64 unique branch
        join(b, r, s);
        NPC boss = general(s, r); Native950BossFight f = fight(boss); quietGuards(s, r); f.setNextAttack(10000);
        b.clearInventory(); b.give(25042, 1);                                             // b already owns the book
        a.clearInventory();
        a.move(contact(boss)); b.move(free(boss, 2, 4)); tick(1);
        WorldTile centre = new WorldTile(boss.getCoordFaceX(boss.getSize()), boss.getCoordFaceY(boss.getSize()), boss.getPlane());
        int ma = a.frames.size(), mb = b.frames.size();
        boss.setHitpoints(1); world.nativeCombat().abilityHit(a.player, boss, 50, false); tick(2);
        WorldObject wrapper = Native950BossSeamAcceptance.objectAt(75466, centre);
        check(wrapper != null, "wrapper loc 75466 at Graardor's death tile");
        check(Integer.valueOf(0).equals(varbit(since(a, ma), 15169)), "varbit 15169 = 0 for the player without the book (75471 'Take' shown)");
        check(Integer.valueOf(1).equals(varbit(since(b, mb), 15169)), "varbit 15169 = 1 for the owner (hidden)");
        int before = a.amount(25042);
        a.object(wrapper, 1, 75466); for (int i = 0; i < 12 && a.amount(25042) == before; i++) tick(1);
        check(a.amount(25042) == before + 1, "Take gives The Glory of General Graardor (25042)");
        check(Integer.valueOf(1).equals(varbit(since(a, ma), 15169)), "after Take the book is hidden for that player");
        int count = a.amount(25042);
        a.object(wrapper, 1, 75466); tick(4);
        check(a.amount(25042) == count, "the book is taken once per drop");
        Native950BossInstances.leave(b.player); tick(1);
    }

    // ================================================================== Commander Zilyana
    private static void zilyanaTopDamager() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[1];
        Native950BossInstances.Session s = open(a, r, false, 0, 0.5);
        join(b, r, s);
        NPC boss = general(s, r); Native950BossFight f = fight(boss); quietGuards(s, r); f.setNextAttack(10000);
        a.move(contact(boss)); WorldTile two = free(boss, 2, 3); check(two != null, "a tile 2-3 from Zilyana"); b.move(two); tick(2);
        f.setTarget(null); tick(1);
        check(f.target() == a.player, "she targets the player closest to her at first");
        world.nativeCombat().abilityHit(b.player, boss, 200, false); tick(1);
        check(f.target() == b.player, "she switches to the player who has done the most damage to her");
        Native950BossInstances.leave(b.player); tick(1);
    }
    private static void zilyanaWallOnHit() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[1];
        Native950BossInstances.Session s = open(a, r, false, 0, 0.999);
        join(b, r, s);
        NPC boss = general(s, r); Native950BossFight f = fight(boss); quietGuards(s, r); f.setNextAttack(10000);
        Native950KingBlackDragonAcceptance.level(a.player, Skills.DEFENCE, 1); Native950KingBlackDragonAcceptance.level(b.player, Skills.DEFENCE, 99);
        a.move(contact(boss)); b.move(free(boss, 3, 5)); tick(1); f.setTarget(a.player);
        a.player.setHitpoints(a.player.getMaxHitpoints()); b.player.setHitpoints(b.player.getMaxHitpoints());
        int ha = a.player.getHitpoints(), hb = b.player.getHitpoints(), mark = a.frames.size();
        f.setNextAttack(0); tick(2);
        List<Native950BossSeamAcceptance.Frame> out = since(a, mark);
        check(npcAnims(out, 6967) >= 1, "magic animation 6967");
        check(a.player.getHitpoints() < ha && b.player.getHitpoints() == hb, "the room-wide magic hit the low-defence player and missed the other");
        check(playerSpots(out, 1194) == 1, "exactly one player shows the lightning wall 1194 (the one hit): " + playerSpots(out, 1194));
        Native950KingBlackDragonAcceptance.level(b.player, Skills.DEFENCE, 1);
        Native950BossInstances.leave(b.player); tick(1);
    }
    private static void zilyanaCeilingDrop() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[1];
        int mark = a.frames.size();
        Native950BossInstances.Session s = open(a, r, true, 0, 0.5);
        tick(1);
        check(npcAnims(since(a, mark), 19876) >= 1, "NPC_INFO animation 19876 on her hard-mode spawn");
        check(general(s, r).getId() == 17084, "hard-mode identity 17084");
    }
    /** The live-check command of the report: effects on the live general through the presentation facade. */
    private static void previewCommand() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[1];
        Native950BossInstances.Session s = open(a, r, false, 0, 0.5);
        NPC boss = general(s, r); Native950BossFight f = fight(boss); quietGuards(s, r); f.setNextAttack(10000);
        tick(1);
        int mark = a.frames.size();
        String reply = Native950BossDevCommand.run(a.player, new String[]{"gwdfx", "drop"}); tick(1);
        check(npcAnims(since(a, mark), 19876) >= 1, "';;nxt boss gwdfx drop' plays 19876 on Zilyana: " + reply);
        mark = a.frames.size();
        reply = Native950BossDevCommand.run(a.player, new String[]{"gwdfx", "cry", "0"}); tick(1);
        List<Native950BossSeamAcceptance.Frame> out = since(a, mark);
        check(npcSays(out, "Death to the enemies of the light!") && voices(out).contains(3247), "';;nxt boss gwdfx cry 0' says her first quote with voice 3247: " + reply);
        mark = a.frames.size();
        reply = Native950BossDevCommand.run(a.player, new String[]{"gwdfx", "storm"}); tick(1);
        check(!mapAnims(a, since(a, mark), 5019).isEmpty(), "';;nxt boss gwdfx storm' shows 5019 on the player's tile: " + reply);
    }
    private static void zilyanaStorm() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[1];
        Native950BossInstances.Session s = open(a, r, true, 0, 0.999);
        NPC boss = general(s, r); Native950BossFight f = fight(boss); quietGuards(s, r); f.setNextAttack(10000);
        a.move(contact(boss)); tick(1); f.setTarget(a.player);
        boss.setHitpoints(1); world.nativeCombat().abilityHit(a.player, boss, 50, false);
        tick(18);
        check(boss.getId() == 17084 && f.lifePoints() == 50000, "second pool after the 17-tick transition");
        a.player.setHitpoints(a.player.getMaxHitpoints()); f.setTarget(a.player);
        int mark = a.frames.size(); WorldTile stood = null;
        f.setNextAttack(0);
        for (int i = 0; i < 8 && mapAnims(a, since(a, mark), 5019).isEmpty(); i++) { stood = new WorldTile(a.player); tick(1); }
        List<int[]> bolts = mapAnims(a, since(a, mark), 5019);
        check(!bolts.isEmpty(), "Lightning (5019) after her second auto-attack in phase 2");
        check(bolts.get(0)[0] == stood.getX() && bolts.get(0)[1] == stood.getY(), "the bolt is sent at the player's tile " + stood + " (" + bolts.get(0)[0] + "," + bolts.get(0)[1] + ")");
        WorldTile safe = free(boss, 4, 6); a.move(safe); tick(1);
        int mark2 = a.frames.size(); tick(3);
        List<int[]> moved = mapAnims(a, since(a, mark2), 5019);
        check(!moved.isEmpty() && (moved.get(0)[0] != bolts.get(0)[0] || moved.get(0)[1] != bolts.get(0)[1]), "the bolt bounces to another tile after it strikes");
    }
    private static void zilyanaBlood() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[1];
        Native950BossInstances.Session s = open(a, r, false, 0, 0.5);
        NPC boss = general(s, r); Native950BossFight f = fight(boss); quietGuards(s, r); f.setNextAttack(10000);
        a.move(free(boss, 3, 5)); tick(1); a.clearSaid();
        Native950Magic.Spell blood = Native950Magic.spell(14804), exsanguinate = null;
        check(blood != null && blood.name.equals("Blood Rush"), "Blood Rush (14804) spell row");
        for (int i = 0; i < 3; i++) { world.nativeCombat().abilityHit(a.player, boss, 20, false, Hit.HitLook.MAGIC_DAMAGE, 2, null, false, blood); tick(1); }
        check(a.said("Commander Zilyana becomes more enraged by your spells and tries to channel them to increase her own power!"), "the wiki's enrage message after consistent blood spells: " + a.messages());
        check(Integer.valueOf(1).equals(call(f.encounter(), "bloodStacks")), "one stack of power");
    }

    // ================================================================== K'ril Tsutsaroth
    private static void krilPrayerDestruction() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[3];
        Native950BossInstances.Session s = open(a, r, false, 0, 0.999);
        join(b, r, s); join(c, r, s);
        NPC boss = general(s, r); Native950BossFight f = fight(boss); quietGuards(s, r); f.setNextAttack(10000);
        WorldTile at = contact(boss); a.move(at);
        WorldTile beside = null, two = null;
        for (int dx = -1; dx <= 1 && beside == null; dx++) for (int dy = -1; dy <= 1 && beside == null; dy++) { WorldTile t = at.transform(dx, dy, 0); if ((dx != 0 || dy != 0) && dist(boss, t) >= 1 && Native950BossAreas.floorFree(t, 1) && s.battle().arena().contains(t)) beside = t; }
        for (int dx = -3; dx <= 3 && two == null; dx++) for (int dy = -3; dy <= 3 && two == null; dy++) { WorldTile t = at.transform(dx, dy, 0); if (Math.max(Math.abs(dx), Math.abs(dy)) >= 2 && dist(boss, t) >= 2 && Native950BossAreas.floorFree(t, 1) && s.battle().arena().contains(t)) two = t; }
        check(beside != null && two != null, "tiles next to and two away from the target");
        b.move(beside); c.move(two); tick(1);
        for (Player p : Arrays.asList(a.player, b.player, c.player)) { p.setHitpoints(p.getMaxHitpoints()); p.getPrayer().setPrayerpoints(990); }
        a.player.setPrayerDelay(0); a.player.getPrayer().switchPrayer(0, false);   // any prayer active (wiki K'ril Will Be Done: 'as long as you are using any prayer')
        tick(1);
        check(a.player.getPrayer().hasPrayersOn(), "the target has a prayer active");
        f.setTarget(a.player); f.setNextAttack(0);
        int mark = a.frames.size(); a.clearSaid(); b.clearSaid(); c.clearSaid();
        boolean yarr = false; long yarrAfter = -1;
        for (int i = 0; i < 60 && !yarr; i++) {
            for (Player p : Arrays.asList(a.player, b.player, c.player)) { p.setHitpoints(p.getMaxHitpoints()); p.getPrayer().setPrayerpoints(990); }
            tick(1); f.setTarget(a.player); yarr = npcSays(since(a, mark), "YARRRRRRR!"); if (yarr) yarrAfter = f.now() - (Long) call(f.encounter(), "firstAttack");
        }
        check(yarr, "YARRRRRRR! on a praying target after 20 seconds of fighting");
        check(yarrAfter >= 34, "never before 20 seconds (34 ticks) after his first attack (GWD 'but at least 20 seconds into one'): " + yarrAfter + " ticks");
        List<Native950BossSeamAcceptance.Frame> out = since(a, mark);
        check(voices(out).contains(3274), "voice 3274 ('K'ril Tsutsaroth - YARRRRRRR!.ogg'): " + voices(out));
        check(npcAnims(out, 14968) >= 1, "prayer-destruction animation 14968");
        String notice = "K'ril Tsutsaroth slams through your protection prayer, leaving you feeling drained.";
        check(a.said(notice) && b.said(notice) && !c.said(notice), "the notice reaches the target and the adjacent player only: a=" + a.said(notice) + " b=" + b.said(notice) + " c=" + c.said(notice)
                + " at " + a.player.getX() + "," + a.player.getY() + " / " + b.player.getX() + "," + b.player.getY() + " / " + c.player.getX() + "," + c.player.getY() + " b msgs " + b.messages());
        check(a.player.getPrayer().getPrayerpoints() <= 500 && b.player.getPrayer().getPrayerpoints() <= 500 && c.player.getPrayer().getPrayerpoints() > 900,
                "half the current prayer of the target and the adjacent player; none of the player two tiles away: "
                        + a.player.getPrayer().getPrayerpoints() + "/" + b.player.getPrayer().getPrayerpoints() + "/" + c.player.getPrayer().getPrayerpoints());
        a.player.getPrayer().closeAllPrayers();
        Native950BossInstances.leave(b.player); Native950BossInstances.leave(c.player); tick(1);
    }
    private static void krilStomp() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[3];
        Native950BossInstances.Session s = open(a, r, true, 0, 0.5);
        NPC boss = general(s, r); Native950BossFight f = fight(boss); quietGuards(s, r); f.setNextAttack(10000);
        a.move(boss.transform(2, 2, 0)); a.player.setHitpoints(a.player.getMaxHitpoints());
        int hp = a.player.getHitpoints(), t = 0;
        while (t < 6 && a.player.getHitpoints() > hp - 25) { tick(1); t++; }
        check(a.player.getHitpoints() <= hp - 25, "the stomp hits the player under K'ril for 250 (within " + t + " ticks)");
        check(dist(boss, a.player) == 0, "K'ril stays over the player instead of stepping off first");
        f.setInvulnerable(true);                                            // fixture: no second stomp while the bind is measured
        int bound = 0; while (bound < 12 && Native950BossStatus.walkRefusal(a.player) != null) { tick(1); bound++; }
        f.setInvulnerable(false);
        check(bound >= 5 && bound <= 6, "bound for 6 ticks (wiki Bind: 'binding them for 3.6 seconds'), measured " + bound);
    }
    private static void krilCharge() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[3];
        Native950BossInstances.Session s = open(a, r, true, 0, 0.5);
        join(b, r, s);
        NPC boss = general(s, r); Native950BossFight f = fight(boss); quietGuards(s, r); f.setNextAttack(10000);
        WorldTile front = null, side = null; int dx = 0, dy = 0;
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            WorldTile t = d[0] > 0 ? boss.transform(boss.getSize() + 1, 2, 0) : d[0] < 0 ? boss.transform(-2, 2, 0) : d[1] > 0 ? boss.transform(2, boss.getSize() + 1, 0) : boss.transform(2, -2, 0);
            if (s.battle().arena().contains(t) && Native950BossAreas.floorFree(t, 1)) { front = t; dx = d[0]; dy = d[1]; break; }
        }
        check(front != null, "a tile two in front of K'ril");
        side = dx != 0 ? boss.transform(dx > 0 ? boss.getSize() : -1, dy == 0 ? -1 : 0, 0) : boss.transform(-1, dy > 0 ? boss.getSize() : -1, 0);
        if (!Native950BossAreas.floorFree(side, 1) || !s.battle().arena().contains(side)) side = dx != 0 ? boss.transform(dx > 0 ? boss.getSize() : -1, boss.getSize(), 0) : boss.transform(boss.getSize(), dy > 0 ? boss.getSize() : -1, 0);
        a.move(front); b.move(side); tick(1);
        f.setTarget(a.player); a.player.setHitpoints(a.player.getMaxHitpoints()); b.player.setHitpoints(b.player.getMaxHitpoints());
        int ha = a.player.getHitpoints(), hb = b.player.getHitpoints(); a.clearSaid();
        hard(f).begin(f, 1);
        check(f.invulnerable(), "invulnerable while he charges");
        tick(1);
        check(a.said("K'ril prepares to charge."), "red notice 'K'ril prepares to charge.': " + a.messages());
        for (int i = 0; i < 30 && f.invulnerable(); i++) tick(1);
        check(!f.invulnerable(), "vulnerable again at the wall");
        check(a.player.getHitpoints() < ha, "the player in front of the charge was hit");
        check(b.player.getHitpoints() == hb, "the player beside his path was not hit");
        Native950BossInstances.leave(b.player); tick(1);
    }
    private static void krilEnrage() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[3];
        Native950BossInstances.Session s = open(a, r, true, 0, 0.5);
        NPC boss = general(s, r); Native950BossFight f = fight(boss); quietGuards(s, r); f.setNextAttack(10000);
        a.move(contact(boss)); tick(1); f.setTarget(a.player); a.player.setHitpoints(a.player.getMaxHitpoints()); a.clearSaid();
        hard(f).begin(f, 3); tick(1);
        check(a.said("K'ril becomes enraged, swiping at you with wild but inaccurate strikes. You should try to avoid them."), "red enrage notice: " + a.messages());
        int hits = 0, last = a.player.getHitpoints();
        for (int i = 0; i < 9; i++) { tick(1); f.setTarget(a.player); if (a.player.getHitpoints() < last) hits++; last = a.player.getHitpoints(); a.player.setHitpoints(Math.max(last, 500)); last = a.player.getHitpoints(); }
        check(hits >= 3 && hits <= 4, "cleaves on a 2-tick cadence over the ~8 ticks (not every tick): " + hits);
    }
    private static void krilSpikesNotice() {
        Native950Gwd1Room r = Native950Gwd1Room.ALL[3];
        Native950BossInstances.Session s = open(a, r, true, 0, 0.5);
        NPC boss = general(s, r); Native950BossFight f = fight(boss); quietGuards(s, r); f.setNextAttack(10000);
        a.move(contact(boss)); tick(1); f.setTarget(a.player); a.clearSaid();
        hard(f).begin(f, 2); tick(1);
        check(a.said("K'ril smashes his blade into the ground, which bursts into spikes from the impact."), "red spikes notice: " + a.messages());
        check(Native950BossSeamAcceptance.objectAt(83098, a.player) != null, "earth spike 83098 under the target");
    }

    // ================================================================== harness
    private static void scenario(String name, Runnable body) {
        String only = System.getenv("GWD1_ONLY");
        if (only != null && !only.isEmpty() && !Arrays.asList(only.split(",")).contains(name.substring(0, name.indexOf(' ')))) return;
        try { body.run(); RESULTS.put(name, "PASS"); }
        catch (Throwable t) { RESULTS.put(name, "FAIL (" + t + ")"); System.out.println("FAIL " + name); t.printStackTrace(System.out); }
        finally { try { leaveAll(); } catch (Throwable ignored) { } }
    }
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); System.out.println("ok " + checks + " " + why); }
    private static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    private static List<Native950BossSeamAcceptance.Frame> since(Native950BossSeamAcceptance.Client x, int mark) { return new ArrayList<Native950BossSeamAcceptance.Frame>(x.frames.subList(Math.min(mark, x.frames.size()), x.frames.size())); }
    private static void leaveAll() {
        for (Native950BossSeamAcceptance.Client x : Arrays.asList(a, b, c)) if (x != null && Native950BossInstances.of(x.player) != null) Native950BossInstances.leave(x.player);
        tick(2);
    }
    /** A private encounter through the real door + 1591 window: KC set, hard toggle and spawn-speed presses encrypted. */
    private static Native950BossInstances.Session open(Native950BossSeamAcceptance.Client x, Native950Gwd1Room r, boolean hard, int speedPresses, double sample) {
        leaveAll();
        next = Native950BossRandom.scripted(sample);
        x.move(r.lobby); tick(2);
        Native950BSysGwd1Dungeon.setCount(x.player, r.faction, 120);
        WorldObject door = Native950BossSeamAcceptance.objectAt(r.door, r.doorTile);
        check(door != null, "chamber door " + r.name);
        x.object(door, 3, r.door);
        for (int i = 0; i < 20 && !Native950BossInstanceWindow.isOpen(x.player); i++) tick(1);
        if (!Native950BossInstanceWindow.isOpen(x.player)) { tick(10); x.object(door, 3, r.door); }    // e.g. still in combat after the previous scenario
        Native950BossInstanceWindowAcceptance.awaitWindow(x);
        if (hard) Native950BossInstanceWindowAcceptance.press(x, 4);
        for (int i = 0; i < speedPresses; i++) Native950BossInstanceWindowAcceptance.press(x, 29);
        Native950BossInstanceWindowAcceptance.startOpen(x); tick(3);
        Native950BossInstances.Session s = Native950BossInstances.of(x.player);
        check(s != null && s.settings().hardMode == hard, "private " + (hard ? "hard" : "normal") + " encounter of " + r.name);
        x.player.setHitpoints(x.player.getMaxHitpoints());
        return s;
    }
    private static void join(Native950BossSeamAcceptance.Client x, Native950Gwd1Room r, Native950BossInstances.Session s) {
        x.move(r.lobby); tick(1);
        Native950BSysGwd1Dungeon.setCount(x.player, r.faction, 120);
        check(Native950BossInstances.join(x.player, r.key, a.player.getUsername()), x.name + " joins " + r.name); tick(2);
        x.player.setHitpoints(x.player.getMaxHitpoints());
    }
    private static NPC general(Native950BossInstances.Session s, Native950Gwd1Room r) {
        for (NPC n : Native950BGwd1Acceptance.family(world, r.key, s)) if (n.getId() == r.id || n.getId() == r.hard || r.faction == 1 && n.getId() == 17085) return n;
        throw new AssertionError("no general in " + r.name);
    }
    private static Native950BossFight fight(NPC n) { Native950BossFight f = world.nativeCombat().fight(n); check(f != null, "native fight of " + n.getId()); return f; }
    /** The bodyguards are killed (no credit) so their swings cannot interfere with a scenario. */
    private static void quietGuards(Native950BossInstances.Session s, Native950Gwd1Room r) {
        for (NPC n : Native950BGwd1Acceptance.family(world, r.key, s)) if (n.getId() != r.id && n.getId() != r.hard && n.getId() != 17085 && !n.isDead()) s.battle().kill(n, false);
        tick(1);
    }
    private static Native950Gwd1HardMechanics hard(Native950BossFight f) {
        try { java.lang.reflect.Field field = Native950Gwd1Encounter.class.getDeclaredField("hard"); field.setAccessible(true); return (Native950Gwd1HardMechanics) field.get(f.encounter()); }
        catch (Exception e) { throw new AssertionError(e); }
    }
    private static Object call(Object target, String method) {
        for (Class<?> k = target.getClass(); k != null; k = k.getSuperclass())
            try { java.lang.reflect.Method m = k.getDeclaredMethod(method); m.setAccessible(true); return m.invoke(target); }
            catch (NoSuchMethodException next) { }
            catch (Exception e) { throw new AssertionError(e); }
        throw new AssertionError("no method " + method + " on " + target.getClass().getSimpleName() + " (the gwd1 encounter is missing)");
    }
    private static WorldTile contact(NPC n) {
        for (int x = -1; x <= n.getSize(); x++) for (int y = -1; y <= n.getSize(); y++) {
            if (x >= 0 && x < n.getSize() && y >= 0 && y < n.getSize()) continue;
            if (x != -1 && x != n.getSize() && y != -1 && y != n.getSize()) continue;
            if ((x == -1 || x == n.getSize()) && (y == -1 || y == n.getSize())) continue;   // sides only
            WorldTile t = n.transform(x, y, 0); if (Native950BossAreas.floorFree(t, 1)) return t;
        }
        throw new AssertionError("no contact tile");
    }
    /** A free arena tile whose Chebyshev distance to the footprint is in [lo, hi]. */
    private static WorldTile free(NPC n, int lo, int hi) {
        Native950BossBattle battle = Native950BossBattle.of(n);
        for (int d = lo; d <= hi; d++) for (int x = -d; x < n.getSize() + d; x++) for (int y = -d; y < n.getSize() + d; y++) {
            WorldTile t = n.transform(x, y, 0);
            int dx = t.getX() < n.getX() ? n.getX() - t.getX() : Math.max(0, t.getX() - (n.getX() + n.getSize() - 1));
            int dy = t.getY() < n.getY() ? n.getY() - t.getY() : Math.max(0, t.getY() - (n.getY() + n.getSize() - 1));
            if (Math.max(dx, dy) == d && battle.arena().contains(t) && Native950BossAreas.floorFree(t, 1)) return t;
        }
        return null;
    }
    /** Chebyshev distance from a tile to an NPC footprint (0 inside). */
    private static int dist(NPC n, WorldTile t) {
        int dx = t.getX() < n.getX() ? n.getX() - t.getX() : Math.max(0, t.getX() - (n.getX() + n.getSize() - 1));
        int dy = t.getY() < n.getY() ? n.getY() - t.getY() : Math.max(0, t.getY() - (n.getY() + n.getSize() - 1));
        return Math.max(dx, dy);
    }

    // ================================================================== wire decoders (independent of the encoders)
    static int u16(byte[] b, int at) { return ((b[at] & 255) << 8) | (b[at + 1] & 255); }
    static byte[] npcAnim(int sequence) {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        for (int slot = 0; slot < 4; slot++) { if (sequence < 0x7FFF) { out.write(sequence >>> 8); out.write(sequence); } else { int v = sequence | 0x80000000; out.write(v >>> 24); out.write(v >>> 16); out.write(v >>> 8); out.write(v); } }
        out.write(0); return out.toByteArray();
    }
    static byte[] playerSpot(int id) { int offsets = 0x3FF | (0x3FF << 11); return new byte[]{(byte) (id + 128), (byte) (id >>> 8), 0, 0, 0, 0, 0, (byte) offsets, (byte) (offsets >>> 8), (byte) (offsets >>> 16)}; }
    static int npcAnims(List<Native950BossSeamAcceptance.Frame> frames, int seq) { return count(frames, ServerPacket.NPC_INFO, npcAnim(seq), -1, -1); }
    static int playerSpots(List<Native950BossSeamAcceptance.Frame> frames, int id) { return count(frames, ServerPacket.PLAYER_INFO, playerSpot(id), 125, 128); }
    static boolean npcSays(List<Native950BossSeamAcceptance.Frame> frames, String text) { return count(frames, ServerPacket.NPC_INFO, text.getBytes(CP1252), -1, -1) > 0; }
    static int count(List<Native950BossSeamAcceptance.Frame> frames, ServerPacket kind, byte[] needle, int lo, int hi) {
        int n = 0;
        for (Native950BossSeamAcceptance.Frame f : frames) {
            if (f.kind != kind) continue; byte[] b = f.body;
            outer: for (int i = lo >= 0 ? 1 : 0; i + needle.length <= b.length; i++) {
                for (int j = 0; j < needle.length; j++) if (b[i + j] != needle[j]) continue outer;
                if (lo >= 0) { int prev = b[i - 1] & 255; if (prev < lo || prev > hi) continue; }
                n++;
            }
        }
        return n;
    }
    static List<Integer> projectiles(List<Native950BossSeamAcceptance.Frame> frames) { List<Integer> out = new ArrayList<Integer>(); for (Native950BossSeamAcceptance.Frame f : frames) if (f.kind == ServerPacket.MAP_PROJANIM) out.add(u16(f.body, 6)); return out; }
    static List<Integer> voices(List<Native950BossSeamAcceptance.Frame> frames) { List<Integer> out = new ArrayList<Integer>(); for (Native950BossSeamAcceptance.Frame f : frames) if (f.kind == ServerPacket.VORBIS_SPEECH_SOUND) out.add(i32(f.body, 0)); return out; }
    static List<Integer> musics(List<Native950BossSeamAcceptance.Frame> frames) { List<Integer> out = new ArrayList<Integer>(); for (Native950BossSeamAcceptance.Frame f : frames) if (f.kind == ServerPacket.MUSIC) out.add(i32(f.body, 0)); return out; }
    static int i32(byte[] b, int at) { return ((b[at] & 255) << 24) | ((b[at + 1] & 255) << 16) | ((b[at + 2] & 255) << 8) | (b[at + 3] & 255); }
    /** VARP_LARGE body: id ushortle128 (b0 = id + 128, b1 = id >>> 8), value intv1 (b2 = v >>> 8, b3 = v, b4 = v >>> 24, b5 = v >>> 16). */
    static Integer varp(List<Native950BossSeamAcceptance.Frame> frames, int id) {
        Integer value = null;
        for (Native950BossSeamAcceptance.Frame f : frames) if (f.kind == ServerPacket.VARP_LARGE && f.body.length >= 6) {
            int got = ((f.body[0] - 128) & 255) | ((f.body[1] & 255) << 8);
            if (got == id) value = ((f.body[2] & 255) << 8) | (f.body[3] & 255) | ((f.body[4] & 255) << 24) | ((f.body[5] & 255) << 16);
        }
        return value;
    }
    /** VARBIT_LARGE body: value big-endian (b0..3), id little-endian (b4, b5); the last value sent for {@code id}. */
    static Integer varbit(List<Native950BossSeamAcceptance.Frame> frames, int id) {
        Integer value = null;
        for (Native950BossSeamAcceptance.Frame f : frames) if (f.kind == ServerPacket.VARBIT_LARGE && f.body.length >= 6 && ((f.body[4] & 255) | ((f.body[5] & 255) << 8)) == id) value = i32(f.body, 0);
        return value;
    }
    static boolean opened(List<Native950BossSeamAcceptance.Frame> frames, int root, int component, int iface) {
        int hash = (root << 16) | component;
        for (Native950BossSeamAcceptance.Frame f : frames) if (f.kind == ServerPacket.IF_OPENSUB && i32(f.body, 0) == hash && (((f.body[16] - 128) & 255) | ((f.body[17] & 255) << 8)) == iface) return true;
        return false;
    }
    static boolean closedSub(List<Native950BossSeamAcceptance.Frame> frames, int root, int component) {
        int hash = (root << 16) | component;
        for (Native950BossSeamAcceptance.Frame f : frames) if (f.kind == ServerPacket.IF_CLOSESUB) {
            int h = ((f.body[1] & 255) << 24) | ((f.body[0] & 255) << 16) | ((f.body[3] & 255) << 8) | (f.body[2] & 255);
            if (h == hash) return true;
        }
        return false;
    }
    static Boolean hidden(List<Native950BossSeamAcceptance.Frame> frames, int root, int component) {
        int hash = (root << 16) | component; Boolean last = null;
        for (Native950BossSeamAcceptance.Frame f : frames) if (f.kind == ServerPacket.IF_SETHIDE) {
            int h = ((f.body[2] & 255) << 24) | ((f.body[3] & 255) << 16) | ((f.body[0] & 255) << 8) | (f.body[1] & 255);
            if (h == hash) last = f.body[4] != 0;
        }
        return last;
    }
    /** MAP_ANIM records of {@code graphic} as absolute tiles: zone base from UPDATE_ZONE_PARTIAL_FOLLOWS (b0 = zone dy, b1 = -zone dx) + local x/y nibbles. */
    static List<int[]> mapAnims(Native950BossSeamAcceptance.Client x, List<Native950BossSeamAcceptance.Frame> frames, int graphic) {
        int[] origin = Native950QuestPresentation.origin(x.player); List<int[]> out = new ArrayList<int[]>(); int zx = 0, zy = 0;
        for (Native950BossSeamAcceptance.Frame f : frames) {
            if (f.kind == ServerPacket.UPDATE_ZONE_PARTIAL_FOLLOWS) { zy = f.body[0]; zx = -f.body[1]; }
            else if (f.kind == ServerPacket.MAP_ANIM && u16(f.body, 1) == graphic)
                out.add(new int[]{origin[0] + (zx << 3) + ((f.body[0] >> 4) & 7), origin[1] + (zy << 3) + (f.body[0] & 7)});
        }
        return out;
    }
}
