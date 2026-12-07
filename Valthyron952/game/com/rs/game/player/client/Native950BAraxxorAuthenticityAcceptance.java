package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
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
 * BOSSAUTH araxxor: Araxxor/Araxxi authenticity against the current RS3 wiki (Araxxor 37182351, Araxxi 37195256,
 * Araxxi/Strategies 37145092, Transcript:Araxxor 36269341, Transcript:Araxxi 36238855, minion/item/scenery pages in
 * status/araxxor-audit.md). Real encrypted session input, real world ticks, decoded frames; boss RNG pinned per instance.
 * Every check here names behaviour the master build (cc911e5) does not have; it compiles against master's classes so it
 * doubles as the negative control (run against out/base + master resources it fails at its first behavioural check).
 */
public final class Native950BAraxxorAuthenticityAcceptance {
    static int checks;
    static Native950BossSeamAcceptance.Client A;
    /** -Dbossauth.soft=true (negative control): record a failed check and continue, then list every failure and exit 1. */
    static final boolean SOFT = Boolean.getBoolean("bossauth.soft");
    static final List<String> FAILED = new ArrayList<>();
    static void check(boolean v, String why) { ++checks; if (!v) { if (!SOFT) throw new AssertionError(why); FAILED.add(checks + " " + why); System.out.println("FAILED " + checks + " " + why); return; } System.out.println("ok " + checks + " " + why); }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.9));
            Native950World world = Native950World.getInstance();
            world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-araxx-authenticity-"));
            world.execute(() -> { run(world, store); return null; }).get(1200, TimeUnit.SECONDS);
            if (!FAILED.isEmpty()) { System.out.println("SOFT RUN: " + FAILED.size() + " of " + checks + " checks failed:"); for (String f : FAILED) System.out.println("  " + f); System.exit(1); }
            System.out.println("PASS Native950BAraxxorAuthenticityAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    // ------------------------------------------------------------------ helpers (server-side fixtures; inputs stay encrypted)
    static List<Native950BossSeamAcceptance.Frame> step() { int from = A.frames.size(); Native950BossSeamAcceptance.tick(1); return new ArrayList<>(A.frames.subList(from, A.frames.size())); }
    static void safe(Player p, int n) { for (int i = 0; i < n; i++) { p.setHitpoints(50000); step(); } }
    /** Engine HP lost on each of the next n ticks (life points restored to 50,000 before each). */
    static int[] lost(Player p, int n) { int[] out = new int[n]; for (int i = 0; i < n; i++) { p.setHitpoints(50000); step(); out[i] = 50000 - p.getHitpoints(); } return out; }
    static void hold(Native950BAraxxorEncounter e) { e.fight.setNextAttack(10000); }
    static void inTick(Native950BAraxxorEncounter e, Runnable r) { e.battle.after(0, "authenticity acceptance", b -> r.run()); }
    static void reply(Native950BossSeamAcceptance.Client a, int component) { io.netty.buffer.ByteBuf b = io.netty.buffer.Unpooled.buffer(6); b.writeInt((1188 << 16) | component); b.writeByte(255); b.writeByte(127); a.send(101, b); }
    static void rotation(int wanted) { long now = Utils.currentTimeMillis(); Utils.advanceClockForTests((Math.floorDiv(now, 86400000L) + 1) * 86400000L + 43200000L - now); while (Native950BossRotations.current("araxxor") != wanted) Utils.advanceClockForTests(86400000L); }
    static boolean npcAnim(List<Native950BossSeamAcceptance.Frame> fs, int seq) { return Native950BAraxxorVisualsAcceptance.npcAnim(fs, seq); }
    static boolean music(List<Native950BossSeamAcceptance.Frame> fs, int archive) { for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.MUSIC && f.body.length >= 4 && ((f.body[0] & 255) << 24 | (f.body[1] & 255) << 16 | (f.body[2] & 255) << 8 | (f.body[3] & 255)) == archive) return true; return false; }
    /** Chebyshev distance from a tile to the boss's footprint (0 = under it). */
    static int foot(NPC boss, WorldTile t) { int size = Math.max(1, boss.getSize()); int dx = t.getX() < boss.getX() ? boss.getX() - t.getX() : Math.max(0, t.getX() - (boss.getX() + size - 1)); int dy = t.getY() < boss.getY() ? boss.getY() - t.getY() : Math.max(0, t.getY() - (boss.getY() + size - 1)); return Math.max(dx, dy); }
    static WorldTile free(WorldTile t) { return Native950BossAreas.floorFree(t, 1) ? t : null; }
    /** A free arena tile at source offset (dx, dy) from the boss's source tile, or the first free one scanning outwards from it. */
    static WorldTile near(Native950BAraxxorEncounter e, int dx, int dy) {
        WorldTile s = Native950BossAreas.sourceOf(e.battle.instance(), e.npc);
        for (int r = 0; r <= 3; r++) for (int ox = -r; ox <= r; ox++) for (int oy = -r; oy <= r; oy++) {
            if (Math.max(Math.abs(ox), Math.abs(oy)) != r) continue;
            WorldTile t = e.tile(s.getX() + dx + ox, s.getY() + dy + oy);
            if (t != null && e.battle.arena().contains(t) && Native950BossAreas.floorFree(t, 1)) return t;
        }
        throw new AssertionError("no free tile near offset " + dx + "," + dy);
    }
    static Native950BAraxxorEncounter enterPrivate(Native950BAraxxor m, double sample) {
        Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(sample));
        WorldObject door = Native950BossSeamAcceptance.objectAt(91500, new WorldTile(4487, 6265, 1));
        A.move(Native950BAraxxor.OUTSIDE); safe(A.player, 2);
        A.object(door, 3, 91502); Native950BossInstanceWindowAcceptance.startOpen(A); safe(A.player, 20);
        Native950BAraxxorEncounter e = m.encounter(A.player);
        check(e != null && e.npc != null && e.battle.instance() != null, "private Araxxor encounter with scripted boss random " + sample);
        return e;
    }
    static void close(Native950BAraxxor m, Native950BAraxxorEncounter e) { for (NPC n : new ArrayList<NPC>(e.minions)) e.battle.remove(n); e.minions.clear(); e.battle.close(); m.leave(A.player); safe(A.player, 3); A.clearSaid(); }

    static void run(Native950World world, Native950SaveStore store) throws Exception {
        rotation(1); // Acid + Darkness open (wiki Module:Rotations, 4-day UTC cycle)
        Native950BossHooks.preload(); world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0)); world.addAuthoredNpc(bank, null, 0);
        A = new Native950BossSeamAcceptance.Client(world, "araxauth", 1, new int[]{19, 29, 37, 41}, Native950BAraxxor.OUTSIDE, content, store, bank);
        try {
            Native950BAraxxor m = (Native950BAraxxor) Native950BossRegistry.module("araxxor");
            check(m != null, "Araxxor module registered " + Native950BossRegistry.failures());
            for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(A.player, skill, 99);
            A.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(861)); A.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS, new Item(882, 10000));
            A.player.getAppearence().generateAppearenceData(); A.player.getCombatDefinitions().setAutoRetaliate(false);
            safe(A.player, 2);
            outside(m);
            darknessFight(world, m);
            araxxiFight(world, m);
            acidFight(world, m);
            check(Native950BossHooks.failures().isEmpty(), "no isolated boss hooks " + Native950BossHooks.failures());
            A.healthy("Araxxor authenticity");
        } finally { world.releaseForTest(A.session); A.released = true; }
    }

    // ------------------------------------------------------------------ outside the arena: music, corpse, entrance texts
    static void outside(Native950BAraxxor m) {
        check(music(A.frames, 5921), "music: the Araxyte Hive plays Webbed Feat (track 1224, MUSIC archive 5921) - 'simply entering the lair suffices' (Webbed Feat 36627519)");
        A.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(3698, 3422, 0))); safe(A.player, 2); A.clearSaid();
        WorldObject corpse = Native950BossSeamAcceptance.objectAt(91672, new WorldTile(3696, 3423, 0)); check(corpse != null, "Cocooned corpse 91672 placed");
        A.object(corpse, 1, 91672); safe(A.player, 4);
        check(A.said("If you were to guess, this looks like the victim number 0 to whatever lurks in the cave below."), "Cocooned corpse Check: the day's victim count text (Cocooned corpse 36408672) " + A.messages());
        check(A.said("\"I died in a dark acid pool.\""), "Cocooned corpse Check: last words name the open paths 2+3 for rotation 1 (Cocooned corpse) " + A.messages());
        check(!A.said("current open paths"), "no invented path text");
        A.move(Native950BAraxxor.OUTSIDE); safe(A.player, 2); A.clearSaid();
        WorldObject door = Native950BossSeamAcceptance.objectAt(91500, new WorldTile(4487, 6265, 1));
        A.player.setIronMan(true);
        A.object(door, 2, 91502); safe(A.player, 3);
        check(m.encounter(A.player) == null && A.said("Ironman accounts must enter a private encounter."), "Ironmen may only enter a private encounter (Webbed entrance UH 12 Jul 2021) " + A.messages());
        A.player.setIronMan(false); A.player.getDialogueManager().finishDialogue(); A.clearSaid();
        A.give(33870, 1);
        A.object(door, 2, 91502); safe(A.player, 3); reply(A, 13); safe(A.player, 3);
        Native950BAraxxorEncounter pub = m.encounter(A.player);
        check(pub != null && pub.battle.instance() == null, "encrypted Public encounter -> 'Enter current encounter.' admits the player to the public arena");
        check(A.said("You enter the den. Alone."), "public solo entry: 'You enter the den. Alone.' (Transcript:Araxxor) " + A.messages());
        check(A.said("Araxxor can smell the pheromone in your inventory..."), "pheromone carried into the lair: 'Araxxor can smell the pheromone in your inventory...' (Araxyte pheromone) " + A.messages());
        A.player.getInventory().deleteItem(33870, 1); close(m, pub);
    }

    // ------------------------------------------------------------------ instance 1: cleave/egg rules, darkness path, phase 3
    static void darknessFight(Native950World world, Native950BAraxxor m) {
        Native950BAraxxorEncounter e = enterPrivate(m, .9); Native950BossFight f = e.fight; NPC boss = e.npc;
        hold(e); A.move(near(e, -4, 2)); safe(A.player, 2); hold(e);
        // cleave: enrage only when minions are cleaved, minion range from the footprint
        int g = e.gain; inTick(e, () -> e.cleave(A.player)); safe(A.player, 7); hold(e);
        check(e.gain == g, "cleave hitting no minion adds no enrage (Strategies: '5% rage plus 5% rage for each minion cleaved' applies when minions are cleaved) gain " + g + " -> " + e.gain);
        WorldTile east = near(e, 5, 2); check(foot(boss, east) == 1 && Math.max(Math.abs(east.getX() - boss.getX()), Math.abs(east.getY() - boss.getY())) >= 5, "minion tile next to the footprint's east edge (five tiles from the south-west corner)");
        e.spawnMinion(19458, Native950BossAreas.sourceOf(e.battle.instance(), east)); safe(A.player, 2); NPC minion = e.minions.get(e.minions.size() - 1);
        int hp = minion.getHitpoints(); g = e.gain; hold(e); inTick(e, () -> e.cleave(A.player)); safe(A.player, 7); hold(e);
        check(minion.getHitpoints() < hp || minion.isDead(), "cleave reaches a minion beside the footprint: 'The range of cleave is four squares against spider minions' (measured from his body)");
        check(e.gain == g + 10, "one minion cleaved: 5% + 5% enrage, gain " + g + " -> " + e.gain);
        for (NPC n : new ArrayList<NPC>(e.minions)) e.battle.remove(n); e.minions.clear(); safe(A.player, 2);
        // egg bomb: eggs land near Araxxor; no egg destroyed -> no enrage
        A.move(near(e, 2, -9)); safe(A.player, 2); hold(e); g = e.gain;
        inTick(e, () -> e.eggBomb(A.player)); safe(A.player, 2);
        List<WorldTile> eggs = new ArrayList<>();
        for (int dx = -14; dx <= 18; dx++) for (int dy = -14; dy <= 18; dy++) { WorldTile t = new WorldTile(boss.getX() + dx, boss.getY() + dy, boss.getPlane()); if (Native950BossSeamAcceptance.objectAt(91641, t) != null) eggs.add(t); }
        boolean nearBoss = eggs.size() == 3; for (WorldTile t : eggs) nearBoss &= foot(boss, t) >= 1 && foot(boss, t) <= 3;
        check(nearBoss, "egg bomb: 'Spiders drop three eggs on the ground near Araxxor' - three egg locs 91641 within 1..3 squares of his body, the target 9 squares south " + eggs);
        safe(A.player, 5);
        check(e.gain == g, "egg bomb exploding with no egg in reach adds no enrage ('1% rage plus 1% rage for each egg destroyed') gain " + g + " -> " + e.gain);
        safe(A.player, 10); for (NPC n : new ArrayList<NPC>(e.minions)) e.battle.remove(n); e.minions.clear(); safe(A.player, 2);
        // darkness path: burn the web (no invented text)
        A.clearSaid(); WorldObject web = e.webs[2].object(); A.move(e.tile(4510, 6253)); A.object(web, 1, 91669); safe(A.player, 5);
        check(e.path == 3, "encrypted Burn chooses the darkness path");
        check(!A.said("You set the web alight."), "burning a web prints no invented text (Transcript:Araxxor has only 'The web burns down, allowing access!')");
        A.move(e.tile(4513, 6249)); safe(A.player, 101); A.walk(A.player.getX() + 1, A.player.getY()); safe(A.player, 3);
        check(e.phase == 2 && e.path == 3, "walking past the burnt web starts the darkness-path phase 2");
        // the ceiling still uses egg bombs
        e.nextCharge = f.now() + 10000; e.autos = e.nextSpecial; f.setNextAttack(0);
        List<Native950BossSeamAcceptance.Frame> ceiling = new ArrayList<>(); for (int i = 0; i < 3; i++) { A.player.setHitpoints(50000); ceiling.addAll(step()); }
        check(e.lastSpecial == 3 && npcAnim(ceiling, 24085), "darkness-path ceiling: 'He also uses the egg bomb attack' (Strategies) - special 3 with the burn-spawn sequence 24085, lastSpecial=" + e.lastSpecial);
        hold(e); safe(A.player, 16); for (NPC n : new ArrayList<NPC>(e.minions)) e.battle.remove(n); e.minions.clear();
        // charges: wrong dodge and no dodge print the transcript lines
        A.clearSaid(); e.nextCharge = f.now(); safe(A.player, 2); check(e.chargeEnds > f.now(), "a charge is coming");
        int wrong = (e.chargeDirection + 1) % 4; reply(A, 8 + wrong * 5); safe(A.player, 27);
        check(e.wallDamage == 50 && A.said("Dodging the attack causes Araxxor to smash into the wall, damaging it considerably!"), "wrong-direction dodge: 50% wall and the transcript line " + A.messages());
        A.clearSaid(); e.nextCharge = f.now(); safe(A.player, 29);
        check(e.wallDamage == 50 && A.said("Araxxor doesn't damage the wall after hitting you so much."), "no dodge: no wall damage and the transcript line " + A.messages());
        e.nextCharge = f.now(); safe(A.player, 2); reply(A, 8 + e.chargeDirection * 5); safe(A.player, 30);
        check(e.phase == 3, "a correct dodge breaks the wall and starts phase 3");
        safe(A.player, 8); hold(e);
        // phase 3: minions spawn as fast as in phase 2 (one per tick here; UH 1 Oct 2018 made the two phases equal)
        A.move(near(e, -4, 2)); safe(A.player, 1); hold(e); inTick(e, e::summon); safe(A.player, 6);
        check(e.minions.size() == 5, "phase-3 minion wave: all five spawned in six ticks, the phase-2 cadence (master spawns one per two ticks in phase 3): " + e.minions.size());
        for (NPC n : new ArrayList<NPC>(e.minions)) e.battle.remove(n); e.minions.clear(); safe(A.player, 2);
        // highly acidic spider: absorbed only under Araxxor
        e.acidLeft = 50; hold(e); inTick(e, e::acidCarrier); safe(A.player, 3); check(e.carriers.size() == 1, "a highly acidic spider appears (acid path open)");
        Native950BAraxxorEncounter.AcidCarrier carrier = e.carriers.get(0); WorldTile west = near(e, -3, 2);
        check(foot(boss, west) >= 1 && foot(boss, west) <= 3, "west tile 3 squares outside the footprint");
        carrier.npc.setNextWorldTile(west); safe(A.player, 3);
        check(foot(boss, carrier.npc) == foot(boss, west) && e.carriers.size() == 1, "a highly acidic spider beside (not under) Araxxor is not absorbed ('leading them under Araxxor') at " + new WorldTile(carrier.npc) + " boss " + new WorldTile(boss) + " foot " + foot(boss, carrier.npc));
        A.clearSaid(); A.npc(carrier.npc, 1); safe(A.player, 2); check(carrier.target == A.player, "encrypted Lure (op1 of 19471) makes the spider follow this player");
        A.move(new WorldTile(boss.getX() + 2, boss.getY() + 2, boss.getPlane())); int moved = 0; while (!e.carriers.isEmpty() && moved++ < 15) safe(A.player, 1);
        check(e.carriers.isEmpty() && A.said("Araxxor absorbs the highly acidic spider!"), "the lured spider follows the player under Araxxor and is absorbed (Transcript:Araxxor) in " + moved + " ticks " + A.messages() + " spider " + new WorldTile(carrier.npc) + " boss " + new WorldTile(boss));
        // Cowardice: an attack that cannot be made for too long drains run energy (boss guide struct 33557)
        hold(e); e.autos = 0; e.nextSpecial = 100; boss.setFreezeDelay(600); A.move(near(e, -14, 2)); safe(A.player, 2);
        check(f.distance(A.player) > 10, "target out of Araxxor's attack range");
        A.player.setRunEnergy(100); f.setNextAttack(0); int hits = 0, hitTick = -1, drop = 0;
        for (int i = 0; i < 12; i++) { A.player.setHitpoints(50000); int run = A.player.getRunEnergy(); step(); if (50000 - A.player.getHitpoints() > 0) { hits++; hitTick = i; drop = run - A.player.getRunEnergy(); } }
        boss.unFreeze(); hold(e);
        check(hits == 1 && hitTick >= 9 && drop >= 9 && drop <= 10, "Cowardice: after ten ticks unable to attack, the spiders above hurt the target once and drain 10% run energy (less one tick of regeneration; APPROXIMATED amounts) hits=" + hits + " at tick " + hitTick + " run drop " + drop);
        // the roof heal running out
        A.move(near(e, -4, 2)); safe(A.player, 2); hold(e); A.clearSaid(); e.healingPool = 500; boss.setHitpoints(5000); safe(A.player, 9);
        check(e.healingPool == 0 && A.said("The spiders above run out of energy to heal Araxxor."), "heal pool exhausted: the transcript line " + A.messages());
        check(!A.said("can no longer heal"), "no invented heal text");
        close(m, e);
    }

    // ------------------------------------------------------------------ instance 2 (random 0.3): Araxxi
    static void araxxiFight(Native950World world, Native950BAraxxor m) {
        Native950BAraxxorEncounter e = enterPrivate(m, .3); Native950BossFight f = e.fight;
        hold(e); A.move(near(e, -4, 2)); safe(A.player, 2); hold(e); A.clearSaid();
        inTick(e, e::finalPhase); safe(A.player, 3);
        A.move(new WorldTile(e.npc.getX() + 2, e.npc.getY() + 2, e.npc.getPlane())); safe(A.player, 8 + Native950BAraxxorEncounter.DEVOUR_TICKS);
        check(e.phase == 4 && e.npc.getId() == 19464, "Araxxi has arrived");
        check(A.said("You've been prevented from moving."), "a player under Araxxi when she lands is stunned and bound with the transcript line (Transcript:Araxxi) " + A.messages());
        safe(A.player, 8); A.move(near(e, -5, 2)); safe(A.player, 2); hold(e); A.clearSaid();
        // path specials first: acid absorption (most often 50 units), then the other open path special (darkness), never repeated
        e.acidLeft = 100; e.lastSpecial = -1; e.half = false; e.autos = e.nextSpecial; f.setNextAttack(0); safe(A.player, 2);
        check(e.lastSpecial == 8 && A.said("Araxxi absorbs some of the left over acid."), "Araxxi's highest-priority special: acid absorption");
        check(e.acidLeft == 50, "absorbed batch of 50 at sample 0.3 ('most commonly does so in batches of 50 units'; uniform 25/50/75 would give 25): left " + e.acidLeft);
        hold(e); safe(A.player, 2); A.clearSaid(); e.autos = e.nextSpecial; f.setNextAttack(0); safe(A.player, 2);
        check(e.lastSpecial == 6 && A.said("Araxxi plunges the area into temporary darkness!"), "after the acid special Araxxi uses the other path special (darkness) before standard ones, not a random standard special: lastSpecial=" + e.lastSpecial);
        hold(e); e.darkUntil = 0; safe(A.player, 3);
        // 25,000 LP: the putrid acid wave
        A.clearSaid(); e.npc.setHitpoints(2000); f.setNextAttack(0); safe(A.player, 2); hold(e);
        check(e.quarter && A.said("Araxxi unleashes a putrid acid wave!"), "25k text 'Araxxi unleashes a putrid acid wave!' (Transcript:Araxxi) " + A.messages());
        check(!A.said("putric"), "no 'putric' misspelling");
        e.sludge.clear();
        // +20% enrage after the corpse is looted, not at death
        int before = Native950BossEnrage.get(A.player, m.key());
        A.move(near(e, -1, 2)); safe(A.player, 1); A.npc(e.npc, 2); safe(A.player, 2); e.npc.setHitpoints(1); world.nativeCombat().abilityHit(A.player, e.npc, 200000, false, Hit.HitLook.RANGE_DAMAGE, 1); safe(A.player, 9);
        check(e.complete, "Araxxi killed");
        check(Native950BossEnrage.get(A.player, m.key()) == before, "no enrage change at Araxxi's death: 'With each kill the enrage goes up by 20% (after Araxxi's corpse is looted)' " + before + " -> " + Native950BossEnrage.get(A.player, m.key()));
        A.move(e.tile(4591, 6261)); safe(A.player, 1); A.object(e.corpse.object(), 1, 91673); safe(A.player, 3);
        check(Native950BossEnrage.get(A.player, m.key()) == Math.min(300, before + 20), "the first Search raises the next enrage by 20%");
        A.player.getDialogueManager().finishDialogue(); Native950BossRewardContainers.discard(A.player, m.key()); close(m, e);
    }

    // ------------------------------------------------------------------ instance 3: acid path, acidic spider, Gavin in phase 2, noxious fumes
    static void acidFight(Native950World world, Native950BAraxxor m) {
        Native950BAraxxorEncounter e = enterPrivate(m, .9); Native950BossFight f = e.fight;
        hold(e); A.move(e.tile(4511, 6264)); A.object(e.webs[1].object(), 1, 91668); safe(A.player, 4);
        check(e.path == 2, "encrypted Burn chooses the acid path");
        safe(A.player, 101); A.move(e.tile(4518, 6265)); safe(A.player, 2); hold(e);
        check(e.phase == 2 && e.path == 2, "the acid-path phase 2 starts");
        // acidic spider: walk or run speed, and a blast in range when its bar fills
        inTick(e, () -> e.bomb(A.player)); safe(A.player, 7); hold(e);
        check(e.bombs.size() == 1, "an acidic spider emerges from the puddle");
        Native950BAraxxorEncounter.Bomb bomb = e.bombs.get(0);
        check(bomb.speed == 2, "acidic spider speed is walk (1) or run (2): 'it can move at walk or run speed' - sample 0.9 runs: " + bomb.speed);
        int gap = Math.max(Math.abs(bomb.npc.getX() - A.player.getX()), Math.abs(bomb.npc.getY() - A.player.getY()));
        A.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(A.player.getX() + 12, A.player.getY(), A.player.getPlane()))); safe(A.player, 1);
        int far = Math.max(Math.abs(bomb.npc.getX() - A.player.getX()), Math.abs(bomb.npc.getY() - A.player.getY())); safe(A.player, 2);
        int closer = Math.max(Math.abs(bomb.npc.getX() - A.player.getX()), Math.abs(bomb.npc.getY() - A.player.getY()));
        check(closer < far, "the acidic spider moves towards its target ('Araxxor will spawn an acidic spider that will move towards you'): " + far + " -> " + closer + " tiles (start " + gap + ")");
        A.move(Native950BossSeamAcceptance.nearestFree(e.tile(4560, 6276))); safe(A.player, 1);
        while (f.now() < bomb.expires - 1) safe(A.player, 1);
        check(e.bombs.contains(bomb), "the spider has not reached its target before its bar fills");
        WorldTile beside = Native950BossSeamAcceptance.nearestFree(new WorldTile(A.player.getX() + 1, A.player.getY(), A.player.getPlane()));
        bomb.npc.setLocation(beside); int[] blast = lost(A.player, 1);
        check(blast[0] == 3200, "bar filled with the target in range: 32,000 hard typeless ('once the bar has filled yellow the spider will detonate, dealing 32,000 hard typeless damage to the player if they are in range') lost=" + blast[0]);
        safe(A.player, 3);
        // Gavin: mirrorback reflection reducing Araxxor to 0 in phase 2 counts
        A.move(e.tile(4518, 6265)); safe(A.player, 2); hold(e);
        WorldTile mt = e.freeNear(Native950BossAreas.sourceOf(e.battle.instance(), A.player), 2, 1); e.spawnMinion(19468, mt); safe(A.player, 2);
        NPC mirror = e.minions.get(e.minions.size() - 1); e.npc.setHitpoints(100); hold(e);
        world.nativeCombat().abilityHit(A.player, mirror, 5000, false, Hit.HitLook.RANGE_DAMAGE, 1); safe(A.player, 2);
        check(e.gavin, "Gavin unlock condition met by a lethal mirrorback reflection in phase 2 ('In either phase 2 or phase 3', Araxyte pet)");
        for (NPC n : new ArrayList<NPC>(e.minions)) e.battle.remove(n); e.minions.clear(); safe(A.player, 2);
        // the ramp: absorb, degrade, then noxious fumes until the jump
        e.holdUntil = f.now() + 1000; WorldTile pool = new WorldTile(4528, 6263, 1); f.teleport(e.battle.tile(pool)); safe(A.player, 72);
        WorldTile ramp = null; for (int x = 4543; x < 4553 && ramp == null; x++) for (int y = 6260; y <= 6268; y++) if (Native950BossAreas.floorFree(e.tile(x, y), 5)) { ramp = e.tile(x, y); break; }
        f.teleport(ramp); A.clearSaid(); int guard = 0; while (!e.rampBroken && guard++ < 80) safe(A.player, 1);
        check(e.rampBroken, "the ramp degrades");
        int[] fumes = lost(A.player, 10); List<Integer> hit = new ArrayList<>(); for (int x : fumes) if (x > 0) hit.add(x);
        check(hit.size() >= 3 && hit.get(0) == 25 && hit.get(1) == 50 && hit.get(2) == 75, "noxious fumes: hard typeless hits growing by 250 each ('The damage increases by 250 each time it hits you'): " + hit);
        check(A.count("The acid in the area becomes noxious and you start to gag - move on quickly!") == 1, "noxious fumes transcript line, once " + A.messages());
        A.move(e.tile(4554, 6264)); A.object(e.ramp.object(), 1, 91670); safe(A.player, 5);
        check(e.phase == 3, "Jump-down reaches phase 3");
        hold(e); int[] after = lost(A.player, 6); int fumeHits = 0; for (int x : after) if (x > 0 && x % 25 == 0) fumeHits++;
        check(fumeHits == 0, "no noxious fumes after the jump down: " + java.util.Arrays.toString(after));
        close(m, e);
    }
}
