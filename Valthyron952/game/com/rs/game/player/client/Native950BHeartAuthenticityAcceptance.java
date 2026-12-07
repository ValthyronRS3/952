package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH heart: the wiki behaviours this pass changed in the Vindicta &amp; Gorvek, Helwyr and Twin Furies fights, each proven
 * through one real encrypted session, real world ticks and the decoded wire (NPC_INFO sequences / overhead text, MAP_ANIM,
 * MAP_PROJANIM, LOC_ANIM, MUSIC, MUSIC_JINGLE, MESSAGE_GAME) or the server's own combat state. The rotation is steered
 * only through each encounter's rotation fields; new encounter state is read by reflection so this source also compiles
 * against master, where every mechanic scenario fails by name (negative control).
 *
 * <p>Wiki revids: V&amp;G 37185268, V&amp;G/Strategies 37134111, V&amp;G/Strategies/Hard mode 36647562, Helwyr/Strategies
 * 37178595, Bleeding 37004884, Twin Furies/Strategies 37195787, Avaryss 37185261, "Protection prayers and deflection curses
 * disabled" 36991144, Instance 37158127, Heart of Gielinor 37187608, File:Vindicta.ogg 35551087.
 */
public final class Native950BHeartAuthenticityAcceptance {
    static int checks;
    static final List<String> failed = new ArrayList<String>();
    static Native950BossSeamAcceptance.Client a;
    static Native950World w;
    static final String VG = "vindicta-gorvek", HW = "helwyr", TF = "twin-furies";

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
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-heart-auth-"));
            w.execute(() -> { run(store); return null; }).get(1800, TimeUnit.SECONDS);
            if (!failed.isEmpty()) { System.out.println("FAIL Native950BHeartAuthenticityAcceptance: " + failed.size() + " scenario(s) failed: " + failed); System.exit(1); }
            System.out.println("PASS Native950BHeartAuthenticityAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static void run(Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        w.addAuthoredNpc(bank, null, 0);
        // starts on the Heart's landing (no regional track) so each boss track is first heard on the way into its instance
        a = new Native950BossSeamAcceptance.Client(w, "heartauth", 1, new int[]{27, 35, 29, 51}, new WorldTile(3197, 6936, 1), content, store, bank);
        for (int skill : new int[]{Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.MAGIC, Skills.RANGE, Skills.PRAYER, Skills.HITPOINTS, Skills.SUMMONING})
            Native950KingBlackDragonAcceptance.level(a.player, skill, 99);
        a.player.getCombatDefinitions().setAutoRetaliate(false);
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950BuffBar.attach(a.player); Native950BuffBar.bootstrap(a.player); tick(1);
        Native950BHeartVisualsAcceptance.a = a; Native950BHeartVisualsAcceptance.w = w; // the shared wire decoders and drivers
        try {
            shared();
            vindicta();
            helwyr();
            furies();
            scenario("no boss hook failures", () -> check(Native950BossHooks.failures().isEmpty(), "boss hook failures " + Native950BossHooks.failures()));
            a.healthy("heart authenticity");
        } finally {
            w.releaseForTest(a.session); a.released = true;
        }
    }

    // ================================================================== shared: instance rules, music, respawn
    static void shared() {
        scenario("Instance: 'Boss Timer player max' = 1 for the Heart generals (Instance 37158127)", () -> {
            for (String key : new String[]{VG, HW, TF}) {
                Native950BHeartGeneral m = (Native950BHeartGeneral) Native950BossRegistry.module(key);
                check(m != null && m.spec.timerMaxPlayers() == 1, key + " instance spec timerMaxPlayers " + (m == null ? "no module" : m.spec.timerMaxPlayers()));
                check(Native950BossKey.of(key).timerMaxPlayers == 1, key + " identity timerMaxPlayers " + Native950BossKey.of(key).timerMaxPlayers);
            }
            // Gregorovic (guest, owner telos) is not changed here: his spec follows his own identity file
            Native950BHeartGeneral g = (Native950BHeartGeneral) Native950BossRegistry.module("gregorovic");
            check(g != null && g.spec.timerMaxPlayers() == Native950BossKey.of("gregorovic").timerMaxPlayers,
                "gregorovic spec timerMaxPlayers follows his identity.properties: " + (g == null ? "no module" : g.spec.timerMaxPlayers()));
        });
        String[][] music = {{VG, "0", "Dragon Rider", "1314", "21485"}, {HW, "1", "Helwyr's Hymn", "1312", "21050"}, {TF, "2", "Song of the Furies", "1313", "21211"}};
        for (String[] m : music) scenario(m[0] + ": entering the boss instance plays and unlocks " + m[2] + ", the antechamber does not (HoG 37187608; track page 'by entering the boss battle')", () -> {
            Native950HeartRoom room = Native950HeartRoom.ALL[Integer.parseInt(m[1])];
            if (Native950BossInstances.of(a.player) != null) Native950BossInstances.leave(a.player);
            tick(2);
            int lobbyFrom = a.frames.size();
            a.move(room.lobby); V.steps(3); a.drain();
            check(!music(since(lobbyFrom)).contains(Integer.parseInt(m[4])), "the antechamber (the arena's map square, outside the instance) does not play " + m[2]);
            check(!Native950MusicPlayer.isUnlocked(a.player, Integer.parseInt(m[3])), m[2] + " is not unlocked in the antechamber");
            int from = a.frames.size(); a.clearSaid();
            open(Integer.parseInt(m[1]), false, 0);
            V.steps(2); a.drain();
            List<Integer> played = music(since(from));
            check(played.contains(Integer.parseInt(m[4])), "MUSIC carries archive " + m[4] + " (" + m[2] + "): " + played);
            check(Native950MusicPlayer.isUnlocked(a.player, Integer.parseInt(m[3])), m[2] + " (track " + m[3] + ") is unlocked");
            check(a.said("You have unlocked the music track: " + m[2] + "."), "the unlock message for " + m[2]);
        });
        scenario("Vindicta & Gorvek respawn at the instance's Fastest spawn speed: 27 s = 45 ticks after the death (Instance 37158127)", () -> {
            Native950BossInstances.Session s = open(0, false, 2);
            NPC n = V.boss(s); Native950BossFight f = w.nativeCombat().fight(n);
            V.engage(n); f.setNextAttack(10000);
            for (int i = 0; i < 4 && f.lifePoints() > 100000; i++) w.nativeCombat().abilityHit(a.player, n, 15000, false);
            V.steps(6); f.setNextAttack(10000);
            check(n.getId() == 22460, "mounted for the kill: " + n.getId());
            long death = killAndMark(n);
            check(respawnDelay(n, death, 140) == 45, "respawned 45 ticks after the death (Fastest)");
        });
        scenario("Helwyr respawns at the instance's Fast spawn speed: 50 s = 83 ticks after the death", () -> {
            Native950BossInstances.Session s = open(1, false, 1);
            NPC n = V.boss(s); Native950BossFight f = w.nativeCombat().fight(n);
            V.engage(n); f.setNextAttack(10000);
            long death = killAndMark(n);
            check(respawnDelay(n, death, 140) == 83, "respawned 83 ticks after the death (Fast)");
        });
        scenario("Twin Furies respawn at the instance's Fastest spawn speed: 45 ticks after the encounter ends", () -> {
            Native950BossInstances.Session s = open(2, false, 2);
            NPC n = V.boss(s); Native950BossFight f = w.nativeCombat().fight(n);
            Object fam = get(f.encounter(), "family");
            V.engage(n); f.setNextAttack(10000);
            set(fam, "nextSpecial", Long.MAX_VALUE / 4);
            for (int i = 0; i < 20 && num(fam, "pool") > 0; i++) w.nativeCombat().abilityHit(a.player, n, 40000, false);
            long hit = Native950BossClock.now();
            V.step();
            check((Boolean) get(fam, "done") && n.isDead(), "the shared pool emptied: both Furies died");
            long delay = respawnDelay(n, hit, 140);
            check(delay >= 45 && delay <= 47, "respawned 45 ticks after the encounter ended (the pool emptied on the hit tick): " + delay);
        });
    }

    // ================================================================== Vindicta & Gorvek
    static void vindicta() {
        final Native950BossInstances.Session[] s = new Native950BossInstances.Session[1];
        final NPC[] n = new NPC[1];
        final Native950BossFight[] f = new Native950BossFight[1];
        final Object[] e = new Object[1];
        scenario("Vindicta: Hurricane keeps her 5-tick attack speed (infobox speed 5; the 910 6-tick pause has no source)", () -> {
            s[0] = open(0, false, 0); n[0] = V.boss(s[0]); f[0] = w.nativeCombat().fight(n[0]); e[0] = f[0].encounter();
            V.engage(n[0]);
            V.adjacent(n[0]); V.awaitTarget(f[0]); set(e[0], "step", 0); set(e[0], "held", 0L); f[0].setNextAttack(0);
            List<Native950BossSeamAcceptance.Frame> fr = V.step();
            check(V.npcAnim(fr, 28256), "Hurricane 28256 on its tick");
            check(f[0].nextAttackTick() - f[0].now() == 5, "the next attack 5 ticks later: " + (f[0].nextAttackTick() - f[0].now()));
            f[0].setNextAttack(10000);
        });
        scenario("Fire wall: overlapping walls burn a player once per tick, 900-1,000 magic (S Fire wall 'up to 1000 every tick')", () -> {
            Native950BossFight fight = f[0]; fight.setNextAttack(10000);
            ((List<?>) get(e[0], "walls")).clear();
            WorldTile spot = freeArenaTile(s[0], 3099, 6870);
            a.move(spot); V.heal(a.player);
            call(e[0], "fire", fight, new WorldTile(a.player), null);
            call(e[0], "fire", fight, new WorldTile(a.player), null);
            check(((List<?>) get(e[0], "walls")).size() == 2, "two walls through the player's tile");
            int hp = V.heal(a.player);
            V.step();
            int lost = lp(hp - a.player.getHitpoints());
            // one magic hit of 900-1,000 LP less the Defence-99 reduction (9.9 %): 810-901; two hits would be 1,620+
            check(lost >= 800 && lost <= 910, "exactly one fire hit this tick (" + lost + " LP)");
            ((List<?>) get(e[0], "walls")).clear();
        });
        scenario("Fire wall: no damage 'shortly before or after it's spawned or despawned' (V&G 11 Apr 2016): it burns ticks 1-48 of 50", () -> {
            Native950BossFight fight = f[0]; fight.setNextAttack(10000);
            ((List<?>) get(e[0], "walls")).clear();
            call(e[0], "fire", fight, new WorldTile(a.player), null);
            long start = fight.now();
            Map<Long, Integer> lost = new LinkedHashMap<Long, Integer>();
            for (int i = 0; i < 50; i++) { fight.setNextAttack(10000); int hp = V.heal(a.player); V.step(); lost.put(fight.now() - start, hp - a.player.getHitpoints()); }
            check(lost.get(1L) > 0 && lost.get(48L) > 0, "it burns on ticks 1 and 48: " + lost.get(1L) + "/" + lost.get(48L));
            check(lost.get(49L) == 0, "no damage on tick 49, just before it despawns: " + lost.get(49L));
            ((List<?>) get(e[0], "walls")).clear();
        });
        scenario("Phase 2 fly-away: attackable again on touch-down; the corner wall is aimed where the player stands when it is breathed", () -> {
            Native950BossFight fight = f[0];
            V.adjacent(n[0]); fight.setNextAttack(10000);
            for (int i = 0; i < 4 && fight.lifePoints() > 100000; i++) w.nativeCombat().abilityHit(a.player, n[0], 15000, false);
            V.steps(6);
            check(n[0].getId() == 22460 && ((Number) get(e[0], "phase")).intValue() == 2, "mounted phase 2: " + n[0].getId());
            V.adjacent(n[0]); V.awaitTarget(fight); set(e[0], "step", 3); set(e[0], "held", 0L); fight.setNextAttack(0);
            ((List<?>) get(e[0], "walls")).clear();
            List<Native950BossSeamAcceptance.Frame> t0 = V.step();
            long start = fight.now();
            check(V.npcAnim(t0, 28275), "take-off 28275");
            WorldTile before = new WorldTile(a.player);
            WorldTile moved = freeArenaTile(s[0], 3097, 6880);
            if (moved.matches(before)) moved = freeArenaTile(s[0], 3100, 6884);
            a.move(moved);
            while (fight.now() - start < 4) V.step();
            check(!fight.untargetable(), "attackable on touch-down (tick 4)");
            while (fight.now() - start < 5) V.step();
            List<?> walls = (List<?>) get(e[0], "walls");
            check(walls.size() == 1, "the corner wall is breathed on tick 5: " + walls.size());
            @SuppressWarnings("unchecked") Set<Long> tiles = (Set<Long>) get(walls.get(0), "tiles");
            check(tiles.contains(Native950BVindictaGorvek.hash(new WorldTile(a.player))), "the wall runs through the player's tile when it is breathed " + new WorldTile(a.player));
            walls.clear();
        });
        scenario("Kill jingle: 'Vindicta and Gorvek are slain.' (wiki File:Vindicta.ogg = jingle 21488) on the encounter's death", () -> {
            Native950BossFight fight = f[0]; fight.setNextAttack(10000);
            int from = a.frames.size();
            n[0].setHitpoints(1);
            w.nativeCombat().abilityHit(a.player, n[0], 100, false);
            V.step();
            check(n[0].isDead(), "Vindicta & Gorvek died");
            check(jingles(since(from)).contains(21488), "MUSIC_JINGLE 21488: " + jingles(since(from)));
            V.refusals(s[0]);
        });
        scenario("Hard mode phase 3: after 10 attacks Gorvek breathes at the player's position BEFORE landing in the centre; his hitbox stays and he keeps attacking (HM 36647562)", () -> {
            Native950BossInstances.Session hs = open(0, true, 0);
            NPC h = V.boss(hs); Native950BossFight hf = w.nativeCombat().fight(h); Object he = hf.encounter();
            V.engage(h); hf.setNextAttack(10000);
            for (int i = 0; i < 6; i++) w.nativeCombat().abilityHit(a.player, h, 20000, false);
            V.steps(6); hf.setNextAttack(10000);
            check(h.getId() == 22462, "hard mounted phase: " + h.getId());
            for (int i = 0; i < 8 && ((Number) get(he, "phase")).intValue() != 3; i++) w.nativeCombat().abilityHit(a.player, h, 20000, false);
            V.steps(4); hf.setNextAttack(10000);
            check(h.getId() == 22463, "Gorvek enraged: " + h.getId());
            ((List<?>) get(he, "walls")).clear();
            V.adjacent(h); V.awaitTarget(hf); set(he, "step", 9); set(he, "held", 0L); hf.setNextAttack(0);
            WorldTile old = new WorldTile(h);
            List<Native950BossSeamAcceptance.Frame> t0 = V.step();
            long start = hf.now();
            check(V.npcAnim(t0, 28275), "the 10th attack: Gorvek flies up (28275)");
            check(!hf.untargetable(), "his hitbox stays attackable during the flight");
            check(num(he, "held") <= hf.now(), "no hold: he keeps attacking while he flies");
            while (hf.now() - start < 2) V.step();
            List<?> walls = (List<?>) get(he, "walls");
            check(walls.size() == 1, "the fire wall is launched on tick 2, before he lands: " + walls.size());
            check(new WorldTile(h).matches(old), "still at his old tile when he breathes");
            @SuppressWarnings("unchecked") Set<Long> tiles = (Set<Long>) get(walls.get(0), "tiles");
            check(tiles.contains(Native950BVindictaGorvek.hash(new WorldTile(a.player))), "the wall is aimed at the player's position");
            check(hf.nextAttackTick() > start + 2, "an attack was made during the flight (next at " + (hf.nextAttackTick() - start) + ")");
            boolean landed = false;
            WorldTile centre = hs.instance().tileOf(Native950HeartRoom.tile(3097, 6878));
            for (int i = 0; i < 4 && !landed; i++) { List<Native950BossSeamAcceptance.Frame> fr = V.step(); landed = V.npcAnim(fr, 28276) && new WorldTile(h).matches(centre); }
            check(landed, "he lands in the centre of the room (" + new WorldTile(h) + " vs " + centre + ")");
            walls.clear();
        });
        scenario("Hard mode: Vindicta killed just before her fly away -> Gorvek still flies to a corner and breathes a fire wall (S Hard mode)", () -> {
            Native950BossInstances.Session hs = open(0, true, 0);
            NPC h = V.boss(hs); Native950BossFight hf = w.nativeCombat().fight(h); Object he = hf.encounter();
            V.engage(h); hf.setNextAttack(10000);
            for (int i = 0; i < 6; i++) w.nativeCombat().abilityHit(a.player, h, 20000, false);
            V.steps(6); hf.setNextAttack(10000);
            check(h.getId() == 22462, "hard mounted phase: " + h.getId());
            set(he, "step", 3); // the next phase 2 slot is the fly away
            ((List<?>) get(he, "walls")).clear();
            for (int i = 0; i < 8 && ((Number) get(he, "phase")).intValue() != 3; i++) w.nativeCombat().abilityHit(a.player, h, 20000, false);
            long fall = hf.now();
            boolean takeoff = false, breath = false;
            for (int i = 0; i < 12; i++) {
                List<Native950BossSeamAcceptance.Frame> fr = V.step();
                if (V.npcAnim(fr, 28275) && h.getId() == 22463) takeoff = true;
                if (takeoff && V.npcAnim(fr, 28277)) breath = true;
            }
            check(takeoff, "Gorvek takes off after the fall");
            check(breath && !((List<?>) get(he, "walls")).isEmpty(), "and breathes a fire wall from the corner");
            ((List<?>) get(he, "walls")).clear();
        });
    }

    // ================================================================== Helwyr
    static void helwyr() {
        scenario("Helwyr gas: 'in a gas cloud for more than 4.2 seconds ... bound for 2.4 seconds' - one bind, then free to walk out (not re-bound every tick)", () -> {
            Native950BossInstances.Session s = open(1, false, 0);
            NPC n = V.boss(s); Native950BossFight f = w.nativeCombat().fight(n); Object e = f.encounter();
            V.engage(n); f.setNextAttack(10000);
            call(e, "clear", f); call(e, "nature", f);
            List<?> gases = (List<?>) get(e, "gases");
            check(!gases.isEmpty(), "aid of nature grew mushrooms");
            WorldTile gas = (WorldTile) get(gases.get(0), "tile");
            V.steps(2); a.move(gas);
            boolean bound = false, freedAfterBind = false; int firstBind = -1;
            for (int t = 0; t < 14 && !freedAfterBind; t++) {
                f.setNextAttack(10000); V.heal(a.player); V.step();
                boolean now = Native950BossStatus.walkRefusal(a.player) != null;
                if (now && !bound) firstBind = t;
                if (bound && !now && a.player.withinDistance(gas, 2)) freedAfterBind = true;
                bound |= now;
            }
            check(bound && firstBind >= 6, "bound after more than 4.2 s in the gas (tick " + firstBind + ")");
            check(freedAfterBind, "the 2.4 s bind ends while still in the gas (no re-bind every tick)");
            check(!a.player.getRun(), "walking speed in the gas");
            call(e, "clear", f);
        });
        scenario("Helwyr bleed: first stack 'Helwyr's attacks cause you to lose blood.', further stacks the filterable 'continued attacks' line (Helwyr 24 Feb 2020)", () -> {
            Native950BossInstances.Session s = Native950BossInstances.of(a.player);
            NPC n = V.boss(s); Native950BossFight f = w.nativeCombat().fight(n); Object e = f.encounter();
            Native950BossStatus.freedom(a.player); V.step();
            int from = a.frames.size(); a.clearSaid();
            call(e, "bleed", f, a.player); call(e, "bleed", f, a.player); a.drain();
            check(a.count("Helwyr's attacks cause you to lose blood.") == 1, "the first stack's line once");
            check(a.count("Helwyr's continued attacks cause you to lose even more blood!") == 1, "the second stack's line");
            boolean filtered = false;
            for (Native950BossSeamAcceptance.Frame fr : since(from)) if (fr.kind == ServerPacket.MESSAGE_GAME && (fr.body[0] & 255) == 109 && contains(fr.body, "continued attacks")) filtered = true;
            check(filtered, "the 'continued' line is a filterable game message (type 109)");
            Native950BossStatus.freedom(a.player); V.step();
        });
        scenario("Helwyr overhead text: rake 'YOU. WILL. BLEED!' (S Rake & rend); the howl has no line", () -> {
            Native950BossInstances.Session s = Native950BossInstances.of(a.player);
            NPC n = V.boss(s); Native950BossFight f = w.nativeCombat().fight(n); Object e = f.encounter();
            V.adjacent(n); V.awaitTarget(f); set(e, "step", 4); set(e, "held", 0L); f.setNextAttack(0);
            List<Native950BossSeamAcceptance.Frame> fr = V.step();
            check(V.npcAnim(fr, 28214) && npcText(fr, "YOU. WILL. BLEED!"), "the rake 28214 with 'YOU. WILL. BLEED!'");
            V.steps(8);
            V.adjacent(n); V.awaitTarget(f); set(e, "step", 12); set(e, "held", 0L); f.setNextAttack(0);
            fr = V.step();
            check(V.npcAnim(fr, 28213) && !npcText(fr, "Aroo!"), "the howl 28213 without an invented line");
            call(e, "clear", f); f.setNextAttack(10000);
        });
        scenario("Cywir alphas persist ~3 s after Helwyr dies, then die (S Cywir alphas)", () -> {
            Native950BossInstances.Session s = Native950BossInstances.of(a.player);
            NPC n = V.boss(s); Native950BossFight f = w.nativeCombat().fight(n); Object e = f.encounter();
            f.setNextAttack(10000); call(e, "howl", f);
            @SuppressWarnings("unchecked") List<NPC> pack = new ArrayList<NPC>((List<NPC>) get(e, "alphas"));
            check(pack.size() == 2, "two alphas: " + pack.size());
            n.setHitpoints(1); w.nativeCombat().abilityHit(a.player, n, 100, false);
            check(n.isDead(), "Helwyr died");
            for (NPC alpha : pack) check(!alpha.isDead() && !alpha.hasFinished(), "alpha alive right after Helwyr's death");
            V.steps(4);
            for (NPC alpha : pack) check(!alpha.isDead() && !alpha.hasFinished(), "alpha still alive 4 ticks later");
            V.steps(2);
            for (NPC alpha : pack) check(alpha.isDead() || alpha.hasFinished(), "alpha dead 6 ticks later");
        });
        scenario("Hard-mode rake: 6,000-7,000 damage, protection prayers disabled before impact for 4.8 s (S Hard mode; PPD 36991144)", () -> {
            Native950BossInstances.Session s = open(1, true, 0);
            NPC n = V.boss(s); Native950BossFight f = w.nativeCombat().fight(n); Object e = f.encounter();
            V.engage(n); f.setNextAttack(10000);
            call(e, "clear", f); // no mushroom gas from his opening aid of nature
            Player p = a.player;
            Native950KingBlackDragonAcceptance.level(p, Skills.DEFENCE, 1);
            try {
                V.adjacent(n); V.awaitTarget(f);
                p.getPrayer().closeAllPrayers(); p.getPrayer().setPrayerBook(false); p.getPrayer().setPrayerpoints(990); p.setPrayerDelay(-1);
                p.getPrayer().switchPrayer(13, false);
                p.getPrayer().switchPrayer(0, false);
                check(Native950CombatPrayer.protecting(p, 0), "Protect from Melee on before the rake");
                check(p.getPrayer().usingPrayer(0, 0), "a non-protection prayer (Thick Skin) on before the rake");
                pin(s.battle(), 0.0, 0.999);
                set(e, "step", 4); set(e, "held", 0L); f.setNextAttack(0);
                V.step();
                long cast = f.now(); int lost = 0;
                while (f.now() - cast < 3) { int hp = V.heal(p); V.step(); lost = Math.max(lost, lp(hp - p.getHitpoints())); }
                check(lost >= 6000 && lost <= 7000, "the rake hit for 6,000-7,000 (max roll, prayer disabled, Defence 1): " + lost);
                check(!Native950CombatPrayer.protecting(p, 0), "protection prayers were disabled before impact");
                check(p.getPrayer().usingPrayer(0, 0), "only protection prayers/deflect curses are disabled (PPD 36991144): Thick Skin stays on");
                V.steps(5);
                p.getPrayer().switchPrayer(13, false);
                check(!Native950CombatPrayer.protecting(p, 0), "still disabled 5 ticks after impact (4.8 s = 8 ticks)");
                V.steps(4);
                p.getPrayer().switchPrayer(13, false);
                check(Native950CombatPrayer.protecting(p, 0), "available again after 8 ticks");
            } finally {
                p.getPrayer().closeAllPrayers();
                Native950KingBlackDragonAcceptance.level(p, Skills.DEFENCE, 99);
                pin(s.battle(), 0.3);
                Native950BossStatus.freedom(p);
            }
        });
        scenario("Hard-mode mushroom barrage: no auto-attacks while it runs, 'although he will still try to chase the player' (S Hard mode)", () -> {
            Native950BossInstances.Session s = Native950BossInstances.of(a.player);
            NPC n = V.boss(s); Native950BossFight f = w.nativeCombat().fight(n); Object e = f.encounter();
            call(e, "clear", f);
            V.adjacent(n); V.awaitTarget(f); set(e, "held", 0L); set(e, "barrageAt", f.now()); f.setNextAttack(0);
            V.step();
            check(num(e, "barrageUntil") > f.now(), "the barrage runs");
            WorldTile from = new WorldTile(n);
            WorldTile away = freeArenaTile(s, n.getX() > s.instance().tileOf(Native950HeartRoom.tile(3292, 6884)).getX() ? 3283 : 3301, 6876);
            a.move(away); f.setTarget(a.player); // setup: the teleport drops the boss's target; keep the player his target
            check(f.distance(a.player) > 2, "the player is out of his reach: " + f.distance(a.player));
            boolean moved = false;
            for (int i = 0; i < 6 && !moved; i++) { V.heal(a.player); if (f.target() == null) f.setTarget(a.player); V.step(); moved = !new WorldTile(n).matches(from); }
            check(moved, "Helwyr chases the player during the barrage");
            call(e, "clear", f); f.setNextAttack(10000);
        });
        scenario("Hard-mode barrage is timed from the alphas step: with the autos skipped (target out of reach) the aid of nature comes BEFORE it (S Hard mode)", () -> {
            Native950BossInstances.Session s = Native950BossInstances.of(a.player);
            NPC n = V.boss(s); Native950BossFight f = w.nativeCombat().fight(n); Object e = f.encounter();
            call(e, "clear", f);
            WorldTile spot = null;
            for (int d = 4; d <= 6 && spot == null; d++) { WorldTile t = n.transform(-d, 2, 0); if (s.battle().arena().contains(t) && Native950BossAreas.floorFree(t, 1)) spot = t; }
            if (spot == null) for (int d = 4; d <= 6 && spot == null; d++) { WorldTile t = n.transform(4 + d, 2, 0); if (s.battle().arena().contains(t) && Native950BossAreas.floorFree(t, 1)) spot = t; }
            check(spot != null, "a tile out of Helwyr's reach");
            n.setFreezeImmune(false); n.addFreezeDelay(60_000); // setup: he cannot close the distance, so every auto is skipped
            try {
                a.move(spot); f.setTarget(a.player);
                check(f.distance(a.player) > 2, "out of his 2-tile reach: " + f.distance(a.player));
                set(e, "step", 12); set(e, "held", 0L); f.setNextAttack(0);
                int nature = -1, swell = -1;
                for (int t = 0; t < 20 && (nature < 0 || swell < 0); t++) {
                    V.heal(a.player); if (f.target() == null) f.setTarget(a.player);
                    List<Native950BossSeamAcceptance.Frame> fr = V.step();
                    if (nature < 0 && V.npcAnim(fr, 28207)) nature = t;
                    if (swell < 0 && V.locAnims(fr, 28492) > 0) swell = t;
                }
                check(nature >= 0 && swell >= 0 && nature < swell, "aid of nature (tick " + nature + ") before the barrage's first swell (tick " + swell + ")");
            } finally {
                n.setFreezeImmune(true); call(e, "clear", f); f.setNextAttack(10000);
            }
        });
    }

    // ================================================================== Twin Furies
    static void furies() {
        final Native950BossInstances.Session[] s = new Native950BossInstances.Session[1];
        final Object[] fam = new Object[1];
        final NPC[] av = new NPC[1];
        scenario("Twin Furies: typeless damage depletes only the struck sister's own pool, not the shared pool (Avaryss trivia 37185261)", () -> {
            s[0] = open(2, false, 0); av[0] = V.boss(s[0]);
            Native950BossFight f = w.nativeCombat().fight(av[0]);
            fam[0] = get(f.encounter(), "family");
            V.engage(av[0]); set(fam[0], "nextSpecial", Long.MAX_VALUE / 4); f.setNextAttack(10000); fight(fam[0], 1).setNextAttack(10000);
            long pool = num(fam[0], "pool"); int hp = av[0].getHitpoints();
            int dealt = Native950BossCombat.reflected(f, a.player, 1000);
            check(dealt > 0 && av[0].getHitpoints() == hp - dealt, "reflected (typeless) damage hit Avaryss: " + dealt);
            check(num(fam[0], "pool") == pool, "the shared pool is untouched by typeless damage: " + pool + " -> " + num(fam[0], "pool"));
            int typed = w.nativeCombat().abilityHit(a.player, av[0], 100, false);
            check(num(fam[0], "pool") == pool - typed * 10L, "a typed hit reaches the shared pool");
        });
        scenario("Rain Death: Nymora stays attackable in her section until she flies up ('After a few seconds she will fly up and become unattackable')", () -> {
            Native950BossFight av0 = w.nativeCombat().fight(av[0]), ny = fight(fam[0], 1);
            V.heal(a.player);
            set(fam[0], "phase", 1); set(fam[0], "nextSpecial", av0.now());
            Boolean[] untargetable = new Boolean[24]; int started = -1;
            for (int t = 0; t < 24; t++) { V.heal(a.player); List<Native950BossSeamAcceptance.Frame> fr = V.step(); if (started < 0 && V.npcAnim(fr, 28509)) started = t; if (started >= 0 && t - started < 24) untargetable[t - started] = ny.untargetable(); }
            check(started >= 0, "Rain Death began (28509)");
            check(Boolean.FALSE.equals(untargetable[0]) && Boolean.FALSE.equals(untargetable[1]), "attackable on ticks 0-1");
            check(Boolean.TRUE.equals(untargetable[2]) && Boolean.TRUE.equals(untargetable[20]), "unattackable from the take-off (tick 2) to tick 20");
            set(fam[0], "nextSpecial", Long.MAX_VALUE / 4);
            V.steps(4);
            check(!ny.untargetable(), "attackable again after she drops down");
        });
        scenario("Burn Phase: the ring hits every few ticks (not every tick); an orange bar depletes over both Furies; the explosion follows a few seconds after the ring disappears", () -> {
            Native950BossFight av0 = w.nativeCombat().fight(av[0]);
            WorldTile ring = freeArenaTile(s[0], 3095, 7071), inner = freeArenaTile(s[0], 3101, 7069);
            a.move(ring); V.heal(a.player);
            set(fam[0], "phase", 2); set(fam[0], "nextSpecial", av0.now());
            long start = -1; int ringHits = 0, earlyBlast = 0; long explosionTick = -1; boolean lines = false; int barEarly = -1, barLate = -1;
            for (int t = 0; t < 45 && explosionTick < 0; t++) {
                int hp = V.heal(a.player);
                List<Native950BossSeamAcceptance.Frame> fr = V.step();
                int lost = lp(hp - a.player.getHitpoints());
                if (start < 0 && V.npcAnim(fr, 28510)) { start = av0.now(); lines = npcText(fr, "Burn, burn, BURN") && npcText(fr, "Come to me, my sister!"); }
                if (start < 0) continue;
                long at = av0.now() - start;
                if (at == 5) barEarly = headbarFill(fr, 5);
                if (at == 25) barLate = headbarFill(fr, 5);
                if (at >= 1 && at <= 29 && lost >= 2000) ringHits++;
                if (at == 29) a.move(inner);
                if (at >= 30 && at <= 33 && lost >= 4000) earlyBlast++;
                if (at >= 30 && lost >= 4000) explosionTick = at;
            }
            check(start >= 0, "Burn Phase began (Avaryss' leap 28510)");
            check(lines, "both Burn Phase lines are on the wire with the leap");
            check(barEarly > barLate && barLate > 0, "the orange headbar 5 depletes over the sisters while they channel: " + barEarly + " -> " + barLate);
            check(ringHits == 10, "ring damage every 3 ticks (ticks 2, 5, ... 29): " + ringHits + " hits");
            check(earlyBlast == 0 && explosionTick == 34, "the explosion lands on tick 34, five ticks after the ring disappeared: " + explosionTick);
            set(fam[0], "nextSpecial", Long.MAX_VALUE / 4);
        });
        scenario("Hard-mode Surge: a hit disables protection prayers for 4.8 s (PPD table: Avaryss' Surge 4.8 seconds)", () -> {
            s[0] = open(2, true, 0); av[0] = V.boss(s[0]);
            Native950BossFight f = w.nativeCombat().fight(av[0]);
            fam[0] = get(f.encounter(), "family");
            V.engage(av[0]); f.setNextAttack(10000); fight(fam[0], 1).setNextAttack(10000);
            set(fam[0], "phase", 0); set(fam[0], "nextSpecial", f.now());
            Player p = a.player;
            p.getPrayer().closeAllPrayers(); p.getPrayer().setPrayerBook(false); p.getPrayer().setPrayerpoints(990); p.setPrayerDelay(-1);
            p.getPrayer().switchPrayer(0, false);
            check(p.getPrayer().usingPrayer(0, 0), "a non-protection prayer (Thick Skin) on before the surge");
            long disabled = 0;
            for (int t = 0; t < 12 && disabled == 0; t++) {
                V.heal(p); V.step();
                long left = p.getPrayerDelay() - Utils.currentTimeMillis();
                if (left > 0) disabled = left;
            }
            check(disabled >= 4200 && disabled <= 4800, "protection prayers disabled for 4.8 s after the surge hit: " + disabled + " ms");
            check(p.getPrayer().usingPrayer(0, 0), "only protection prayers/deflect curses are disabled (PPD 36991144): Thick Skin stays on");
            p.getPrayer().closeAllPrayers();
            set(fam[0], "nextSpecial", Long.MAX_VALUE / 4); V.steps(16); p.setPrayerDelay(-1);
        });
        scenario("Hard-mode Surge: damaging Avaryss during it reflects part of the damage back (S Hard mode)", () -> {
            Native950BossFight f = w.nativeCombat().fight(av[0]);
            quietFamily(fam[0]); f.setNextAttack(10000); fight(fam[0], 1).setNextAttack(10000);
            V.adjacent(av[0]); V.awaitTarget(f);
            set(fam[0], "surgeUntil", f.now() + 12);
            w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.LETHAL); // the player's real swings land for their maximum
            int dealtLp = 0, lost = 0;
            try {
                a.npc(av[0], 2); // the encrypted Attack option: the swing lands inside a world tick
                for (int i = 0; i < 8 && dealtLp == 0; i++) {
                    f.setNextAttack(10000); fight(fam[0], 1).setNextAttack(10000);
                    int hp = V.heal(a.player), boss = av[0].getHitpoints();
                    V.step();
                    dealtLp = lp(boss - av[0].getHitpoints()); lost = lp(hp - a.player.getHitpoints());
                }
            } finally { w.nativeCombat().stop(a.player); w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS); }
            check(dealtLp > 0, "the player's swing hit Avaryss");
            check(Math.abs(lost - dealtLp / 2) <= 10, "half of the " + dealtLp + " LP came back: " + lost);
            set(fam[0], "surgeUntil", 0L);
            int hp = V.heal(a.player); w.nativeCombat().abilityHit(a.player, av[0], 100, false); V.step();
            check(a.player.getHitpoints() == hp, "nothing reflected outside the Surge");
            V.refusals(s[0]);
        });
        scenario("Hard-mode Lava Bomb: after landing near the player it 'randomly bounces all over the arena' (S Hard mode)", () -> {
            Native950BossFight f = w.nativeCombat().fight(av[0]);
            f.setNextAttack(10000); fight(fam[0], 1).setNextAttack(10000); set(fam[0], "nextSpecial", Long.MAX_VALUE / 4);
            WorldTile still = freeArenaTile(s[0], 3103, 7071); a.move(still);
            quietFamily(fam[0]); // cancels the bombs earlier specials launched
            int from = a.frames.size();
            call(fam[0], "lava", f, 6, false, 1);
            for (int i = 0; i < 40; i++) { f.setNextAttack(10000); fight(fam[0], 1).setNextAttack(10000); V.heal(a.player); V.step(); }
            List<WorldTile> impacts = V.mapAnims(since(from), 6056);
            check(impacts.size() == 6, "six landings: " + impacts.size());
            check(impacts.get(0).matches(still), "the first lands on the player");
            int elsewhere = 0; for (int i = 1; i < impacts.size(); i++) if (!impacts.get(i).matches(still)) elsewhere++;
            check(elsewhere > 0, "the bounces land elsewhere in the arena: " + impacts);
        });
        scenario("Hard-mode Blue Lava Bomb: a player in its zone reflects it onto both Furies and it is gone (no more bounces)", () -> {
            Native950BossFight f = w.nativeCombat().fight(av[0]);
            f.setNextAttack(10000); fight(fam[0], 1).setNextAttack(10000); set(fam[0], "nextSpecial", Long.MAX_VALUE / 4);
            quietFamily(fam[0]);
            long pool = num(fam[0], "pool");
            call(fam[0], "lava", f, 3, true, 1);
            WorldTile marker = null;
            for (int i = 0; i < 3 && marker == null; i++) { V.heal(a.player); List<Native950BossSeamAcceptance.Frame> fr = V.step(); List<WorldTile> m = V.mapAnims(fr, 2789); if (!m.isEmpty()) marker = m.get(0); }
            check(marker != null, "the blue bomb's landing is marked (2789)");
            a.move(marker);
            boolean reflected = false; int landedAt = -1;
            for (int i = 0; i < 4 && !reflected; i++) { V.heal(a.player); V.step(); if (num(fam[0], "pool") <= pool - 12000) { reflected = true; landedAt = a.frames.size(); } }
            check(reflected, "it reflected onto both Furies (6,000-6,500 magic each): pool " + pool + " -> " + num(fam[0], "pool"));
            for (int i = 0; i < 10; i++) { V.heal(a.player); V.step(); }
            check(V.proj(new ArrayList<Native950BossSeamAcceptance.Frame>(a.frames.subList(landedAt, a.frames.size())), 6147).isEmpty(), "no further blue bomb bounces after the reflect");
        });
        scenario("Hard-mode Blue Lava Bomb: unreflected, it bounces three times harmlessly, then homes in once (hard typeless 6,000-6,500)", () -> {
            Native950BossFight f = w.nativeCombat().fight(av[0]);
            f.setNextAttack(10000); fight(fam[0], 1).setNextAttack(10000); set(fam[0], "nextSpecial", Long.MAX_VALUE / 4);
            WorldTile west = freeArenaTile(s[0], 3095, 7064), east = freeArenaTile(s[0], 3111, 7079);
            a.move(west);
            quietFamily(fam[0]);
            call(fam[0], "lava", f, 3, true, 1);
            List<Integer> hits = new ArrayList<Integer>(); int homingTick = -1;
            for (int t = 0; t < 26; t++) {
                f.setNextAttack(10000); fight(fam[0], 1).setNextAttack(10000);
                int hp = V.heal(a.player);
                List<Native950BossSeamAcceptance.Frame> fr = V.step();
                int lost = lp(hp - a.player.getHitpoints());
                if (lost > 0) hits.add(lost);
                if (lost >= 5900 && homingTick < 0) homingTick = t;
                for (WorldTile m : V.mapAnims(fr, 2789)) if (a.player.withinDistance(m, 3)) a.move(a.player.withinDistance(west, 3) ? east : west);
            }
            check(hits.size() == 1 && hits.get(0) >= 5990 && hits.get(0) <= 6500, "exactly one hit, the homing bomb: " + hits);
            check(homingTick >= 15, "it homes in only after its third bounce (tick " + homingTick + ")");
        });
        scenario("Burn Phase lines: Avaryss 'Burn, burn, BURN', Nymora 'Come to me, my sister!' (S Burn Phase; the wire check rides the rotation-driven Burn Phase above)", () -> {
            Native950BossFight f = w.nativeCombat().fight(av[0]);
            quietFamily(fam[0]);
            call(fam[0], "burn", f); // the speaker of each line is server state; this direct call is cancelled right after
            NPC ny = (NPC) ((Object[]) get(fam[0], "npcs"))[1];
            String avaryss = av[0].getNextForceTalk() == null ? null : av[0].getNextForceTalk().getText(), nymora = ny.getNextForceTalk() == null ? null : ny.getNextForceTalk().getText();
            quietFamily(fam[0]); set(fam[0], "burning", false); set(fam[0], "heldA", 0L); set(fam[0], "heldN", 0L);
            check("Burn, burn, BURN".equals(avaryss), "Avaryss: " + avaryss);
            check("Come to me, my sister!".equals(nymora), "Nymora: " + nymora);
            V.steps(4);
            V.refusals(s[0]);
        });
    }

    // ================================================================== helpers
    /** Shorthand for the visuals acceptance's drivers and decoders (they act on {@link #a}). */
    static final class V extends Object {
        static NPC boss(Native950BossInstances.Session s) { return Native950BHeartVisualsAcceptance.boss(s); }
        static void engage(NPC n) { Native950BHeartVisualsAcceptance.engage(n); }
        static void adjacent(NPC n) { Native950BHeartVisualsAcceptance.adjacent(n); }
        static void awaitTarget(Native950BossFight f) { Native950BHeartVisualsAcceptance.awaitTarget(f); }
        static void walkTo(WorldTile t) { Native950BHeartVisualsAcceptance.walkTo(t); }
        static int heal(Player p) { return Native950BHeartVisualsAcceptance.heal(p); }
        static List<Native950BossSeamAcceptance.Frame> step() { return Native950BHeartVisualsAcceptance.step(); }
        static void steps(int n) { Native950BHeartVisualsAcceptance.steps(n); }
        static boolean npcAnim(List<Native950BossSeamAcceptance.Frame> fs, int seq) { return Native950BHeartVisualsAcceptance.npcAnim(fs, seq); }
        static List<WorldTile> mapAnims(List<Native950BossSeamAcceptance.Frame> fs, int gfx) { return Native950BHeartVisualsAcceptance.mapAnims(fs, gfx); }
        static List<int[]> proj(List<Native950BossSeamAcceptance.Frame> fs, int gfx) { return Native950BHeartVisualsAcceptance.proj(fs, gfx); }
        static int locAnims(List<Native950BossSeamAcceptance.Frame> fs, int seq) { return Native950BHeartVisualsAcceptance.locAnims(fs, seq); }
        static void refusals(Native950BossInstances.Session s) { Native950BHeartVisualsAcceptance.refusals(s); }
    }
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static List<Native950BossSeamAcceptance.Frame> since(int from) { a.drain(); return new ArrayList<Native950BossSeamAcceptance.Frame>(a.frames.subList(from, a.frames.size())); }

    /** A fresh instance of a general (the module's own create), entered at the arena entry tile. */
    static Native950BossInstances.Session open(int faction, boolean hard, int spawnSpeed) {
        if (Native950BossInstances.of(a.player) != null) Native950BossInstances.leave(a.player);
        tick(2);
        V.heal(a.player);
        Native950BossStatus.freedom(a.player);
        Native950HeartRoom room = Native950HeartRoom.ALL[faction];
        a.move(room.lobby); tick(2);
        Native950BSysHeartOfGielinor.setCount(a.player, faction, 80);
        Native950BHeartGeneral module = (Native950BHeartGeneral) Native950BossRegistry.module(room.key);
        Native950BossInstances.Settings settings = new Native950BossInstances.Settings();
        settings.hardMode = hard; settings.spawnSpeed = spawnSpeed;
        Native950BossInstances.Session s = module.create(a.player, settings);
        check(s != null, "create " + room.key + (hard ? " hard" : " normal") + " speed " + spawnSpeed);
        tick(2);
        a.move(s.instance().tileOf(room.entry)); tick(2);
        return s;
    }
    /** A walkable tile of the battle's arena near a source tile. */
    static WorldTile freeArenaTile(Native950BossInstances.Session s, int sourceX, int sourceY) {
        WorldTile around = s.instance().tileOf(new WorldTile(sourceX, sourceY, 1));
        for (int r = 0; r <= 5; r++) for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
            if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
            WorldTile t = around.transform(dx, dy, 0);
            if (s.battle().arena().contains(t) && Native950BossAreas.floorFree(t, 1)) return t;
        }
        throw new AssertionError("no free arena tile near " + sourceX + "," + sourceY);
    }
    /** Kills a boss NPC with real ability damage and answers the boss-clock tick of the death. */
    static long killAndMark(NPC n) {
        n.setHitpoints(1);
        w.nativeCombat().abilityHit(a.player, n, 100, false);
        check(n.isDead(), n.getId() + " died");
        return Native950BossClock.now();
    }
    /** Ticks until the NPC is alive again; answers the boss-clock delay since {@code from}. */
    static long respawnDelay(NPC n, long from, int cap) {
        for (int i = 0; i < cap; i++) { V.heal(a.player); tick(1); if (!n.isDead() && !n.hasFinished()) return Native950BossClock.now() - from; }
        throw new AssertionError(n.getId() + " did not respawn within " + cap + " ticks");
    }
    static Native950BossFight fight(Object family, int i) { return w.nativeCombat().fight((NPC) ((Object[]) get(family, "npcs"))[i]); }
    /** Player hitpoints are engine units; the wiki's life points are ten times that. */
    static int lp(int engine) { return engine * 10; }
    /** Setup: no new special, and every timer an earlier special left (bounces, waves) is cancelled by its generation token. */
    static void quietFamily(Object family) { set(family, "generation", (int) num(family, "generation") + 1); set(family, "nextSpecial", Long.MAX_VALUE / 4); }
    static List<Integer> music(List<Native950BossSeamAcceptance.Frame> fs) {
        List<Integer> out = new ArrayList<Integer>();
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.MUSIC) out.add(Native950BHeartVisualsAcceptance.be32(f.body, 0));
        return out;
    }
    /** MUSIC_JINGLE: archive bytes (b8, b0, b24, b16) then volume. */
    static List<Integer> jingles(List<Native950BossSeamAcceptance.Frame> fs) {
        List<Integer> out = new ArrayList<Integer>();
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.MUSIC_JINGLE)
            out.add(((f.body[2] & 255) << 24) | ((f.body[3] & 255) << 16) | ((f.body[0] & 255) << 8) | (f.body[1] & 255));
        return out;
    }
    static boolean contains(byte[] hay, String text) { return Native950BHeartVisualsAcceptance.contains(hay, text.getBytes(java.nio.charset.StandardCharsets.ISO_8859_1)); }
    /** An NPC_INFO overhead-text block carries the exact line (CP1252 bytes + terminator). */
    static boolean npcText(List<Native950BossSeamAcceptance.Frame> fs, String text) {
        byte[] t = text.getBytes(java.nio.charset.StandardCharsets.ISO_8859_1), needle = Arrays.copyOf(t, t.length + 1);
        for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.NPC_INFO && Native950BHeartVisualsAcceptance.contains(f.body, needle)) return true;
        return false;
    }
    /** NPC_INFO hit block carrying one headbar of {@code type}: {count 1, type, cycle 0, delay 0, fill+128, no size}; the fill, or -1. */
    static int headbarFill(List<Native950BossSeamAcceptance.Frame> fs, int type) {
        for (int fill = 255; fill >= 0; fill--)
            for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.NPC_INFO && Native950BHeartVisualsAcceptance.contains(f.body, new byte[]{1, (byte) type, 0, 0, (byte) (fill + 128), 0})) return fill;
        return -1;
    }
    /** Replaces a battle's random with a scripted cycle (the kit's pinning, applied mid-fight). */
    static void pin(Native950BossBattle b, double... units) throws Exception {
        Field r = Native950BossBattle.class.getDeclaredField("random"); r.setAccessible(true); r.set(b, Native950BossRandom.scripted(units));
    }

    // ---- reflection: the encounters' rotation/state fields (new ones are absent on master: the scenario fails by name)
    static Field field(Class<?> c, String name) {
        for (Class<?> k = c; k != null; k = k.getSuperclass())
            try { Field f = k.getDeclaredField(name); f.setAccessible(true); return f; } catch (NoSuchFieldException next) { }
        throw new AssertionError("no field " + name + " on " + c.getName());
    }
    static Object get(Object o, String name) {
        try { return field(o.getClass(), name).get(o); } catch (IllegalAccessException e) { throw new AssertionError(e); }
    }
    static long num(Object o, String name) { return ((Number) get(o, name)).longValue(); }
    static void set(Object o, String name, Object value) {
        try {
            Field f = field(o.getClass(), name); Class<?> t = f.getType();
            if (t == long.class) f.setLong(o, ((Number) value).longValue());
            else if (t == int.class) f.setInt(o, ((Number) value).intValue());
            else if (t == boolean.class) f.setBoolean(o, (Boolean) value);
            else f.set(o, value);
        } catch (IllegalAccessException e) { throw new AssertionError(e); }
    }
    static Object call(Object o, String name, Object... args) {
        for (Class<?> k = o.getClass(); k != null; k = k.getSuperclass())
            for (Method m : k.getDeclaredMethods()) {
                if (!m.getName().equals(name) || m.getParameterCount() != args.length) continue;
                Class<?>[] types = m.getParameterTypes(); boolean fits = true;
                for (int i = 0; i < args.length && fits; i++) {
                    if (args[i] == null) { fits = !types[i].isPrimitive(); continue; }
                    Class<?> t = types[i];
                    if (t.isPrimitive()) t = t == int.class ? Integer.class : t == long.class ? Long.class : t == boolean.class ? Boolean.class : t == double.class ? Double.class : t;
                    fits = t.isInstance(args[i]);
                }
                if (!fits) continue;
                try { m.setAccessible(true); return m.invoke(o, args); }
                catch (java.lang.reflect.InvocationTargetException e) { throw new AssertionError(name + " threw " + e.getCause(), e.getCause()); }
                catch (IllegalAccessException e) { throw new AssertionError(e); }
            }
        throw new AssertionError("no method " + name + "/" + args.length + " on " + o.getClass().getName());
    }
}
