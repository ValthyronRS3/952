package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * BOSSES10 VISUALS (v-rasial): Rasial, the First Necromancer as the client sees him. A real session enters through the
 * encrypted Chamber doorway choice, real ticks drive the fight, and every assertion reads the decrypted server frames:
 * NPC_INFO spotanim/animation blocks and PLAYER_INFO spotanim blocks are matched against byte records ENCODED HERE from
 * the 950 field walks (not by calling the mask builders), MAP_PROJANIM bodies are decoded field by field. Each visual is
 * asserted on its tick: the caster spot on the attack tick, the impact spot on the damage tick (and not before), the
 * volley projectile's decoded flight ending on the damage tick. Ids are literals (independent of the implementation's
 * constants) so this program compiles on the pre-visuals branch, where every visual scenario fails (negative control).
 * Scenarios are isolated: a failing scenario is recorded and the next one still runs; the verdict lists them all.
 */
public final class Native950BRasialVisualsAcceptance {
    private static int checks;
    private static final List<String> FAILED = new ArrayList<String>();
    /** Rasial's legacy-frame necromancy set (35632-35644) and the player's autos: never on the wire (render gate). */
    private static final int[] GATED = {35449, 35454, 35632, 35633, 35634, 35635, 35636, 35637, 35638, 35639, 35640, 35641, 35642, 35643, 35644};

    public static void main(String[] args) {
        try {
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "true");
            System.clearProperty(Native950SpawnScope.PROPERTY);
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            NPCSpawnsDataParser.init();
            Native950World w = Native950World.getInstance();
            w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-rasial-vis-"));
            w.execute(() -> { run(w, store); return null; }).get(900, TimeUnit.SECONDS);
        } catch (Throwable t) {
            FAILED.add("setup: " + t);
            t.printStackTrace();
        }
        if (FAILED.isEmpty()) { System.out.println("PASS Native950BRasialVisualsAcceptance: " + checks + " checks"); System.exit(0); }
        System.out.println("FAIL Native950BRasialVisualsAcceptance: " + FAILED.size() + " failed scenario(s) after " + checks + " checks");
        for (String f : FAILED) System.out.println("  FAILED " + f);
        System.exit(1);
    }

    interface Body { void run() throws Exception; }

    private static void scenario(String name, Body body) {
        int before = checks;
        try { body.run(); System.out.println("scenario ok: " + name + " (" + (checks - before) + " checks)"); }
        catch (Throwable t) { FAILED.add(name + ": " + t); System.out.println("scenario FAILED: " + name + ": " + t); }
    }

    private static void run(Native950World w, Native950SaveStore store) throws Exception {
        // .1 everywhere: the "near" pool picks Spectral Scythe (weights 1 scythe : 3 dive), damage rolls stay low but > 0
        Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.1));
        Native950BRasial m = (Native950BRasial) Native950BossRegistry.module("rasial");
        check(m != null, "Rasial module registered");
        m.verifyCacheBindings();

        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC banker = NPC.createNative950Diagnostic(394, new WorldTile(3217, 3257, 0));
        w.addAuthoredNpc(banker, null, 0);
        WorldTile start = Native950BossSeamAcceptance.nearestFree(new WorldTile(864, 1743, 1));
        Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(w, "rasialvis", 1, new int[]{43, 9, 17, 31}, start, content, store, banker);
        prepare(a.player);
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        try {
            scenario("cache: render gate and skeletons of every wired and every gated sequence", Native950BRasialVisualsAcceptance::cacheFacts);

            // ---- the encrypted doorway choice into the solo instance
            WorldObject door = Native950BossSeamAcceptance.objectAt(127142, new WorldTile(861, 1745, 1));
            check(door != null, "Chamber doorway 127142");
            a.object(door, 1, 127142);
            healed(a, 4);
            check(a.player.getNative950Dialogues().isOpen(1188), "Enter asks which encounter");
            reply(a, 13);
            healed(a, 2); Native950BossInstanceWindowAcceptance.start(a); // BOSSAUTH citadel: Rasial starts from the 1591 window (struct 47800)
            healed(a, 4);
            Native950BossInstances.Session s = Native950BossInstances.of(a.player);
            check(s != null && "rasial".equals(s.key()), "Rasial's solo instance");
            Native950BRasialEncounter e = m.encounter(a.player);
            NPC rasial = e.f.npc();
            check(Native950BossHud.shownStruct(a.player) == 47805, "Rasial's retail boss health HUD is visible after entry");
            quiet(e);
            WorldTile stand = Native950BossSeamAcceptance.nearestFree(s.instance().tileOf(new WorldTile(864, 1754, 1)));
            a.move(stand);
            healed(a, 2);
            int runStart = a.frames.size();

            // ---- phase 1: every auto, Death Spark, Finger of Death, Spectral Scythe, conjure
            scenario("Necromancy auto: 8030 on Rasial on the attack tick, 7854 on the player on the damage tick", () -> {
                place(a, stand); prime(e); e.rotation = 1;
                attack(a, e, "Necromancy", 8030, 7854, 1);
            });
            scenario("Touch of Death: 8033 caster, 7860 impact", () -> {
                place(a, stand); prime(e); e.rotation = 2;
                attack(a, e, "Touch of Death", 8033, 7860, 1);
            });
            scenario("Soul Sap: 8035 caster, 8046 impact", () -> {
                place(a, stand); prime(e); e.rotation = 0;
                attack(a, e, "Soul Sap", 8035, 8046, 1);
            });
            scenario("Death Spark discharge (seventh auto): 8031 caster, 7856 impact", () -> {
                place(a, stand); prime(e); e.rotation = 1; e.sparkStacks = 6;
                int before = e.empowered;
                attack(a, e, "Death Spark", 8031, 7856, 1);
                check(e.empowered == before + 1, "the auto was the empowered one");
            });
            scenario("Finger of Death: 8034 caster, 7862 impact two ticks later", () -> {
                place(a, stand); prime(e); e.necrosis = 2; e.autosSinceTouch = 2;
                int before = e.fingers;
                attack(a, e, "Finger of Death", 8034, 7862, 2);
                check(e.fingers == before + 1, "Suffer at my hand! Finger of Death");
            });
            scenario("Spectral Scythe (player within two tiles): 7893 on Rasial", () -> {
                prime(e);
                a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(rasial.getX(), rasial.getY() - 2, rasial.getPlane())));
                quiet(e);
                int before = e.scythes;
                heal(a);
                e.f.setNextAttack(0);
                List<Native950BossSeamAcceptance.Frame> cast = tickFrames(a);
                check(e.scythes == before + 1, "I shall reap your soul! " + e.describe());
                check(npcSpots(cast, 7893) >= 1, "7893 in NPC_INFO on the scythe tick");
                a.move(stand);
                quiet(e);
            });
            scenario("conjure: 8042 on Rasial; each skeleton warrior rises with 35216 + 7815 (two in one tick)", () -> {
                place(a, stand); prime(e); e.conjureAt = e.clock;
                int mark = a.frames.size();
                e.f.setNextAttack(0);
                tick(1);
                check(e.conjures >= 1, "Rise, my minions! " + e.describe());
                check(npcSpots(since(a, mark), 8042) >= 1, "8042 conjure cast on Rasial");
                tick(1);
                List<Native950BossSeamAcceptance.Frame> spawn = since(a, mark);
                check(npcAnims(spawn, 35216) >= 2, "35216 on both new skeleton warriors (" + npcAnims(spawn, 35216) + ")");
                check(npcSpots(spawn, 7815) >= 2, "7815 on both skeleton warriors (" + npcSpots(spawn, 7815) + ")");
                quiet(e);
            });
            scenario("skeleton warrior swing: 35204 on the tick it attacks", () -> {
                NPC skel = firstAlive(e, 30166);
                check(skel != null, "a skeleton warrior");
                swing(a, e, skel, 35204, 20);
            });
            scenario("skeleton warrior death: 35206 + 7811", () -> {
                NPC skel = firstAlive(e, 30166);
                check(skel != null, "a skeleton warrior");
                int mark = a.frames.size();
                skel.setHitpoints(1);
                w.nativeCombat().abilityHit(a.player, skel, 100, false, Hit.HitLook.MAGIC_DAMAGE, Native950CombatStyles.NECROMANCY);
                healed(a, 2);
                List<Native950BossSeamAcceptance.Frame> f = since(a, mark);
                check(skel.isDead() || skel.hasFinished(), "the skeleton warrior died");
                check(npcAnims(f, 35206) >= 1 && npcSpots(f, 7811) >= 1, "35206 and 7811 when it dies (" + npcAnims(f, 35206) + "/" + npcSpots(f, 7811) + ")");
            });

            // ---- phase 2: Volley of Souls
            e.clearAdds(false);
            healed(a, 1);
            rasial.setHitpoints(70001);
            w.nativeCombat().abilityHit(a.player, rasial, 10, false, Hit.HitLook.MAGIC_DAMAGE, Native950CombatStyles.NECROMANCY);
            healed(a, 2);
            check(e.phase == 2, "700,000: phase 2 " + e.describe());
            quiet(e);
            scenario("Volley of Souls: projectile 8062 whose decoded flight ends on the damage tick; five hits and 8061 then", () -> {
                place(a, stand); prime(e); e.souls = 5;
                heal(a);
                int hp = a.player.getHitpoints(), before = e.volleys;
                e.f.setNextAttack(0);
                List<Native950BossSeamAcceptance.Frame> cast = tickFrames(a);
                check(e.volleys == before + 1, "This is true power! " + e.describe());
                e.f.setNextAttack(1000);
                byte[] proj = null;
                for (Native950BossSeamAcceptance.Frame fr : cast) if (fr.kind == ServerPacket.MAP_PROJANIM && u16(fr.body, 6) == 8062) proj = fr.body;
                check(proj != null, "MAP_PROJANIM with graphic 8062 on the cast tick");
                int startCycle = u16(proj, 10), endCycle = u16(proj, 12);
                int flightTicks = (endCycle + 29) / 30;
                check(startCycle == 20 && flightTicks == 2, "decoded launch " + startCycle + " / end " + endCycle + " cycles = the 2-tick telegraph");
                check((byte) proj[8] == 40 && (byte) proj[9] == 31, "decoded heights 40 -> 31");
                List<Native950BossSeamAcceptance.Frame> t1 = tickFrames(a);
                check(a.player.getHitpoints() == hp && playerSpots(t1, 8061) == 0, "nothing lands one tick in");
                List<Native950BossSeamAcceptance.Frame> t2 = tickFrames(a);
                check(a.player.getHitpoints() < hp, "the souls land on the projectile's end tick " + hp + " -> " + a.player.getHitpoints());
                check(playerSpots(t2, 8061) >= 1, "8061 on the player with the landing");
                heal(a);
            });

            // ---- phase 3: ghost wall (at once on entering the phase), putrid zombie
            scenario("ghost wall: every ghost appears with 24724, and fades with 24727 + 5187 (several in one tick)", () -> {
                int mark = a.frames.size();
                int walls = e.ghostWalls;
                rasial.setHitpoints(40001);
                w.nativeCombat().abilityHit(a.player, rasial, 10, false, Hit.HitLook.MAGIC_DAMAGE, Native950CombatStyles.NECROMANCY);
                for (int i = 0; i < 4 && e.ghostWalls == walls; i++) healed(a, 1);
                check(e.phase == 3 && e.ghostWalls == walls + 1, "400,000: phase 3 and at once Join us....in death! " + e.describe());
                int ghosts = Native950BRasialEncounter.alive(e.ghosts);
                e.f.setNextAttack(1000);
                e.ghostAt = e.clock + 10000;
                healed(a, 1);
                check(ghosts >= 5 && npcAnims(since(a, mark), 24724) >= ghosts, "24724 on each of the " + ghosts + " ghosts (" + npcAnims(since(a, mark), 24724) + ")");
                int fadeMark = a.frames.size(), most = 0;
                for (int i = 0; i < Native950BRasialEncounter.GHOST_LIFETIME + 4; i++) {
                    List<Native950BossSeamAcceptance.Frame> t = tickFrames(a);
                    most = Math.max(most, npcSpots(t, 5187));
                    heal(a);
                    e.f.setNextAttack(1000);
                }
                List<Native950BossSeamAcceptance.Frame> fade = since(a, fadeMark);
                check(Native950BRasialEncounter.alive(e.ghosts) == 0, "the wall faded " + e.describe());
                check(npcAnims(fade, 24727) >= ghosts && npcSpots(fade, 5187) >= ghosts, "24727 + 5187 on every ghost (" + npcAnims(fade, 24727) + "/" + npcSpots(fade, 5187) + " of " + ghosts + ")");
                check(most >= 2, "equal spots on several ghosts in one tick all reach the wire (" + most + ")");
            });
            scenario("phase-3 conjure: the putrid zombie rises with 35256 + 7819, swings 35249, dies 35251", () -> {
                quiet(e); prime(e); e.conjureAt = e.clock;
                int mark = a.frames.size();
                e.f.setNextAttack(0);
                healed(a, 2);
                List<Native950BossSeamAcceptance.Frame> f = since(a, mark);
                check(npcAnims(f, 35256) >= 1 && npcSpots(f, 7819) >= 1, "35256 + 7819 on the zombie (" + npcAnims(f, 35256) + "/" + npcSpots(f, 7819) + ")");
                quiet(e);
                NPC zombie = firstAlive(e, 30167);
                check(zombie != null, "a putrid zombie");
                for (NPC n : new ArrayList<NPC>(e.minions)) if (n.getId() == 30166 && !n.isDead() && !n.hasFinished()) e.battle.remove(n);
                swing(a, e, zombie, 35249, 25);
                int dm = a.frames.size();
                zombie.setHitpoints(1);
                w.nativeCombat().abilityHit(a.player, zombie, 100, false, Hit.HitLook.MAGIC_DAMAGE, Native950CombatStyles.NECROMANCY);
                healed(a, 2);
                check(npcAnims(since(a, dm), 35251) >= 1, "35251 when the zombie dies");
            });

            // ---- phase 4: Finger of Death look on every Death Spark auto; the adds die with their death sequences
            scenario("phase 4: the conjures die with 35206/7811; autos show 8034 then 7862 on the damage tick", () -> {
                quiet(e); prime(e); e.conjureAt = e.clock;
                e.f.setNextAttack(0);
                healed(a, 2);
                int alive = Native950BRasialEncounter.alive(e.minions);
                check(alive >= 2, "fresh conjures before the last phase (" + alive + ")");
                a.move(Native950BossSeamAcceptance.nearestFree(s.instance().tileOf(new WorldTile(864, 1765, 1))));
                int mark = a.frames.size();
                rasial.setHitpoints(20001);
                w.nativeCombat().abilityHit(a.player, rasial, 10, false, Hit.HitLook.MAGIC_DAMAGE, Native950CombatStyles.NECROMANCY);
                e.f.setNextAttack(1000);
                healed(a, 2);
                check(e.phase == 4, "200,000: phase 4 " + e.describe());
                List<Native950BossSeamAcceptance.Frame> f = since(a, mark);
                check(npcAnims(f, 35206) >= 1 && npcSpots(f, 7811) >= 1, "skeleton warriors die with 35206 + 7811 (" + npcAnims(f, 35206) + "/" + npcSpots(f, 7811) + ")");
                attack(a, e, "phase-4 Death Spark auto", 8034, 7862, 1);
            });

            // ---- the live-check preview command replays a set through the facade (no damage)
            scenario(";;nxt boss rasialfx touch: 8033 on Rasial, 7860 on the player a tick later, no damage", () -> {
                quiet(e);
                healed(a, 5);   // the last phase-4 cast's explosions land first
                heal(a);
                int hp = a.player.getHitpoints();
                String reply = Native950BossHooks.devCommand(a.player, new String[]{"rasialfx", "touch"});
                check(reply != null && reply.contains("8033") && reply.contains("7860"), "the preview answers " + reply);
                List<Native950BossSeamAcceptance.Frame> t0 = tickFrames(a);
                List<Native950BossSeamAcceptance.Frame> t1 = tickFrames(a);
                check(npcSpots(t0, 8033) >= 1, "preview caster 8033 on the next tick's NPC_INFO (" + npcSpots(t0, 8033) + "/" + npcSpots(t1, 8033) + ")");
                check(playerSpots(t1, 7860) >= 1, "preview impact 7860 one tick later (" + playerSpots(t0, 7860) + "/" + playerSpots(t1, 7860) + ")");
                check(a.player.getHitpoints() == hp, "the preview deals no damage");
            });

            scenario("Rasial's gated legacy sequences never reach the wire; no refusals; hooks healthy", () -> {
                List<Native950BossSeamAcceptance.Frame> all = since(a, runStart);
                for (int seq : GATED) check(npcAnims(all, seq) == 0, "no animation block for gated sequence " + seq);
                check(e.battle.refusalReasons().isEmpty(), "no presentation refusals " + e.battle.refusalReasons());
                check(Native950BossHooks.failures().isEmpty(), "no isolated hooks " + Native950BossHooks.failures());
                a.healthy("after the visuals");
            });
        } finally {
            w.releaseForTest(a.session);
            a.released = true;
        }
    }

    // ------------------------------------------------------------------ cache facts (independent reads)

    private static void cacheFacts() {
        for (int seq : GATED) check(!Native950NpcCombatAnimations.compatibleWithRender(2687, seq), "render 2687 refuses legacy " + seq);
        int[][] wired = {{4703, 35216}, {4703, 35204}, {4703, 35206}, {4707, 35256}, {4707, 35249}, {4707, 35251}, {3284, 24724}, {3284, 24727}};
        for (int[] r : wired) check(Native950NpcCombatAnimations.compatibleWithRender(r[0], r[1]), "render " + r[0] + " accepts " + r[1]);
        // same skeleton as the BAS stand: animaya clip header bytes 1-2 (index 56), legacy first frame bytes 1-2 (index 48)
        int[][] same = {{35213, 35216}, {35213, 35204}, {35213, 35206}, {35252, 35256}, {35252, 35249}, {35252, 35251}, {24718, 24724}, {24718, 24727}};
        for (int[] r : same) check(skeleton(r[0]) >= 0 && skeleton(r[0]) == skeleton(r[1]), r[1] + " is on the skeleton of stand " + r[0] + " (" + skeleton(r[1]) + ")");
        check(skeleton(37632) == 0 && skeleton(35632) == 0 && legacy(35632) && !legacy(37632), "Rasial's stand 37632 is animaya on the player skeleton; 35632 is a legacy frame set");
        // the player conjure spirits share the adds' BAS
        int[][] bas = {{30166, 30265}, {30167, 30266}, {30168, 30267}};
        for (int[] r : bas) check(com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(r[0]).renderEmote == com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(r[1]).renderEmote, r[0] + " shares BAS with conjure spirit " + r[1]);
    }

    private static com.rs.cache.loaders.AnimationDefinitions seq(int id) {
        byte[] raw = Cache.STORE.getIndexes()[20].getFile(id >>> 7, id & 127);
        return com.rs.cache.loaders.AnimationDefinitions.decodeStrict947(id, raw, null);
    }
    private static boolean legacy(int id) { com.rs.cache.loaders.AnimationDefinitions d = seq(id); return d.anIntArray2153 != null && d.anIntArray2153.length > 0; }
    private static int skeleton(int id) {
        com.rs.cache.loaders.AnimationDefinitions d = seq(id);
        byte[] r = legacy(id) ? Cache.STORE.getIndexes()[48].getFile(d.anIntArray2139[0] >>> 16, d.anIntArray2139[0] & 0xffff)
            : d.modernInt25 >= 0 ? Cache.STORE.getIndexes()[56].getFile(d.modernInt25, 0) : null;
        return r == null || r.length < 3 ? -1 : ((r[1] & 255) << 8) | (r[2] & 255);
    }

    // ------------------------------------------------------------------ driving

    /** Rasial holds his fire, no timeline event is due, phase-1 state is neutral. */
    private static void quiet(Native950BRasialEncounter e) {
        e.f.setNextAttack(1000);
        e.conjureAt = e.clock + 10000; e.shadowAt = e.clock + 10000; e.ghostAt = e.clock + 10000;
        e.conjureNext = false; e.ghostForced = false;
    }

    private static void prime(Native950BRasialEncounter e) {
        quiet(e);
        e.sparkStacks = 0; e.necrosis = 0; e.autosSinceTouch = 0; e.souls = 0;
    }

    /** One attack: caster spot on Rasial on the attack tick; impact spot and damage exactly {@code landing} ticks later. */
    private static void attack(Native950BossSeamAcceptance.Client a, Native950BRasialEncounter e, String name, int caster, int impact, int landing) {
        heal(a);
        int hp = a.player.getHitpoints();
        e.f.setNextAttack(0);
        List<Native950BossSeamAcceptance.Frame> cast = tickFrames(a);
        e.f.setNextAttack(1000);
        check(npcSpots(cast, caster) >= 1, name + ": " + caster + " on Rasial in NPC_INFO on the attack tick");
        check(playerSpots(cast, impact) == 0 && a.player.getHitpoints() == hp, name + ": no impact on the attack tick");
        for (int t = 1; t < landing; t++) {
            List<Native950BossSeamAcceptance.Frame> mid = tickFrames(a);
            check(playerSpots(mid, impact) == 0 && a.player.getHitpoints() == hp, name + ": no impact " + t + " tick(s) in");
        }
        List<Native950BossSeamAcceptance.Frame> land = tickFrames(a);
        check(a.player.getHitpoints() < hp, name + ": damage lands " + landing + " tick(s) after the cast (" + hp + " -> " + a.player.getHitpoints() + ")");
        check(playerSpots(land, impact) >= 1, name + ": " + impact + " on the player in PLAYER_INFO on the damage tick");
        heal(a);
    }

    /** Waits for an add's swing (its next-attack tick advances) and requires the attack sequence on that very tick. */
    private static void swing(Native950BossSeamAcceptance.Client a, Native950BRasialEncounter e, NPC add, int sequence, int cap) {
        Native950BossFight fight = e.battle.fight(add);
        check(fight != null, "the add is a battle fighter");
        for (int i = 0; i < cap; i++) {
            long before = fight.nextAttackTick();
            List<Native950BossSeamAcceptance.Frame> t = tickFrames(a);
            heal(a);
            e.f.setNextAttack(1000);
            if (fight.nextAttackTick() != before) {
                check(npcAnims(t, sequence) >= 1, "the add swings with " + sequence + " on its attack tick");
                return;
            }
        }
        throw new AssertionError("the add never swung within " + cap + " ticks");
    }

    private static NPC firstAlive(Native950BRasialEncounter e, int id) {
        for (NPC n : e.battle.npcs()) if (n.getId() == id && !n.isDead() && !n.hasFinished()) return n;
        return null;
    }

    // ------------------------------------------------------------------ wire (independent encodings)

    /** NPC_INFO spotanim record after its slot byte: ushort128 id, i32 [16,24,0,8] = 0, 128-rotation, medium [8,16,0] of offsets 0. */
    static byte[] npcSpot(int id) {
        int offsets = 1023 | (1023 << 11);
        return new byte[]{(byte) (id >>> 8), (byte) (id + 128), 0, 0, 0, 0, (byte) 128, (byte) (offsets >>> 8), (byte) (offsets >>> 16), (byte) offsets};
    }
    /** PLAYER_INFO spotanim record after its (128 - slot) byte: LE ushort low+128, i32le 0, rotation 0, mediumLE offsets 0. */
    static byte[] playerSpot(int id) {
        int offsets = 0x3FF | (0x3FF << 11);
        return new byte[]{(byte) (id + 128), (byte) (id >>> 8), 0, 0, 0, 0, 0, (byte) offsets, (byte) (offsets >>> 8), (byte) (offsets >>> 16)};
    }
    /** NPC_INFO animation block: four smart2or4null ids then a delay byte. */
    static byte[] anim(int sequence) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int slot = 0; slot < 4; slot++) {
            if (sequence < 0x7FFF) { out.write(sequence >>> 8); out.write(sequence); }
            else { int v = sequence | 0x80000000; out.write(v >>> 24); out.write(v >>> 16); out.write(v >>> 8); out.write(v); }
        }
        out.write(0);
        return out.toByteArray();
    }

    static int npcSpots(List<Native950BossSeamAcceptance.Frame> frames, int id) { return count(frames, ServerPacket.NPC_INFO, npcSpot(id), 0, 3); }
    static int playerSpots(List<Native950BossSeamAcceptance.Frame> frames, int id) { return count(frames, ServerPacket.PLAYER_INFO, playerSpot(id), 125, 128); }
    static int npcAnims(List<Native950BossSeamAcceptance.Frame> frames, int seq) { return count(frames, ServerPacket.NPC_INFO, anim(seq), -1, -1); }

    /** Occurrences of {@code needle} in frames of {@code kind}; when {@code lo >= 0} the byte before it must lie in [lo, hi]. */
    static int count(List<Native950BossSeamAcceptance.Frame> frames, ServerPacket kind, byte[] needle, int lo, int hi) {
        int n = 0;
        for (Native950BossSeamAcceptance.Frame f : frames) {
            if (f.kind != kind) continue;
            byte[] b = f.body;
            outer:
            for (int i = lo >= 0 ? 1 : 0; i + needle.length <= b.length; i++) {
                for (int j = 0; j < needle.length; j++) if (b[i + j] != needle[j]) continue outer;
                if (lo >= 0) { int prev = b[i - 1] & 255; if (prev < lo || prev > hi) continue; }
                n++;
            }
        }
        return n;
    }

    static int u16(byte[] b, int at) { return ((b[at] & 255) << 8) | (b[at + 1] & 255); }

    private static List<Native950BossSeamAcceptance.Frame> since(Native950BossSeamAcceptance.Client a, int mark) {
        return new ArrayList<Native950BossSeamAcceptance.Frame>(a.frames.subList(mark, a.frames.size()));
    }
    private static List<Native950BossSeamAcceptance.Frame> tickFrames(Native950BossSeamAcceptance.Client a) {
        int mark = a.frames.size();
        tick(1);
        return since(a, mark);
    }

    // ------------------------------------------------------------------ plumbing

    private static void prepare(Player p) {
        for (int skill : new int[]{Skills.ATTACK, Skills.STRENGTH, Skills.HITPOINTS, Skills.RANGE, Skills.MAGIC, Skills.PRAYER, Skills.NECROMANCY})
            Native950KingBlackDragonAcceptance.level(p, skill, 99);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1277));
        p.getAppearence().generateAppearenceData();
        p.getCombatDefinitions().setAutoRetaliate(false);
    }

    private static void reply(Native950BossSeamAcceptance.Client a, int component) {
        io.netty.buffer.ByteBuf b = io.netty.buffer.Unpooled.buffer(6);
        b.writeInt((1188 << 16) | component);
        b.writeByte(255);
        b.writeByte(127);
        a.send(101, b);
    }

    /** Scenario isolation: each attack scenario starts from its own position (a failed scenario leaves no trace). */
    private static void place(Native950BossSeamAcceptance.Client a, WorldTile tile) { if (!a.player.matches(tile)) a.move(tile); }
    private static void heal(Native950BossSeamAcceptance.Client a) { a.player.setHitpoints(a.player.getMaxHitpoints()); }
    private static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    private static void healed(Native950BossSeamAcceptance.Client a, int n) { for (int i = 0; i < n; i++) { heal(a); tick(1); } }
    private static void check(boolean yes, String text) { if (!yes) throw new AssertionError(text); System.out.println("ok " + (++checks) + " " + text); }
}
