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
import com.rs.utils.Utils;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Nakatra, Devourer Eternal acceptance: real encrypted client sessions and real ticks against the 950 cache; boss RNG
 * pinned (scripted 0.9), player auto-attack rolls harmless. Scenarios follow the wiki headings (dossier section 4).
 * Access is the integrated Sanctum of Rebirth run (int-sanctum): the kezalam hub's entrance starts a run at Kezalam, the
 * treasure where Kezalam stood continues to Nakatra's platform, her kill resets the run and unlocks hard mode, and a saved
 * hard run is continued from the entrance.
 */
public final class Native950BNakatraAcceptance {
    static int checks;
    static void check(boolean v, String why) { if (!v) throw new AssertionError(why); System.out.println("ok " + (++checks) + " " + why); }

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
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-nakatra-acceptance-"));
            world.execute(() -> { run(world, store); return null; }).get(1200, TimeUnit.SECONDS);
            System.out.println("PASS Native950BNakatraAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static final int HP = 50000;
    static void safe(Player p, int n) { for (int i = 0; i < n; i++) { p.setHitpoints(HP); tick(1); } }
    static void reply(Native950BossSeamAcceptance.Client a, int component) {
        io.netty.buffer.ByteBuf b = io.netty.buffer.Unpooled.buffer(6);
        b.writeInt((1188 << 16) | component); b.writeByte(255); b.writeByte(127); a.send(101, b);
    }
    static WorldTile src(Native950BossInstances.Session s, WorldTile real) { return Native950BossAreas.sourceOf(s.instance(), real); }
    static boolean at(WorldTile p, WorldTile t) { return t != null && p.getX() == t.getX() && p.getY() == t.getY() && p.getPlane() == t.getPlane(); }
    static NPC find(Native950BossBattle b, int id) { for (NPC n : b.npcs()) if (n.getId() == id && !n.isDead() && !n.hasFinished()) return n; return null; }
    static List<NPC> all(Native950BossBattle b, int id) { List<NPC> out = new ArrayList<NPC>(); for (NPC n : b.npcs()) if (n.getId() == id && !n.isDead() && !n.hasFinished()) out.add(n); return out; }
    static void kill(Native950World world, Native950BossSeamAcceptance.Client a, NPC n) {
        a.npc(n, 2); safe(a.player, 2);
        n.setHitpoints(1);
        world.nativeCombat().abilityHit(a.player, n, 100000, false, Hit.HitLook.MAGIC_DAMAGE, 2);
        safe(a.player, 2);
    }
    static void hitBoss(Native950World world, Native950BossSeamAcceptance.Client a, NPC boss, int engine) {
        if (world.nativeCombat().engagedTarget(a.player) != boss) { a.npc(boss, 2); safe(a.player, 2); }
        world.nativeCombat().abilityHit(a.player, boss, engine, false, Hit.HitLook.MAGIC_DAMAGE, 2);
    }
    static final WorldTile ENTRANCE = new WorldTile(1007, 9632, 0), HUB_EXIT = new WorldTile(1009, 9631, 0), CHEST_OUT = new WorldTile(1009, 9637, 0);
    static int runWord(Player p) { return Native950BossState.getInt(p, "kezalam", 0, 0); }
    /** Opens the Sanctum entrance dialogue (kezalam hub) and picks {@code row}. */
    static void enter(Native950BossSeamAcceptance.Client a, int row) {
        a.move(HUB_EXIT); safe(a.player, 3);
        a.object(Native950BossSeamAcceptance.objectAt(130744, ENTRANCE), 1, 130744); safe(a.player, 4);
        reply(a, 8 + row * 5); safe(a.player, 5);
    }
    /** A run started at the entrance: Kezalam's platform, jump down, Kezalam defeated (her fight is the kezalam acceptance's). */
    static Native950BossInstances.Session kezalamKill(Native950World world, Native950BossSeamAcceptance.Client a, int startRow) {
        enter(a, startRow);
        Native950BossInstances.Session s = Native950BossInstances.of(a.player);
        check(s != null && "kezalam".equals(s.key()), "the Sanctum entrance starts the run on the platform above Kezalam's arena " + a.messages());
        a.object(Native950BossSeamAcceptance.objectAt(130673, s.instance().tileOf(Native950BKezalam.LEDGE_TILE)), 1, 130673); safe(a.player, 5);
        Native950BKezalamEncounter e = ((Native950BKezalam) Native950BossRegistry.module("kezalam")).encounter(a.player);
        NPC k = find(s.battle(), Native950BKezalam.KEZALAM);
        a.npc(k, 2);
        for (int i = 0; i < 20 && !e.started; i++) safe(a.player, 1);
        e.next = Long.MAX_VALUE; e.blasts.clear(); e.bombs.clear(); e.generation++; e.phase = 3; e.siphoning = false; e.sweeping = false;
        world.nativeCombat().stop(a.player); safe(a.player, 1);
        k.setHitpoints(1); world.nativeCombat().abilityHit(a.player, k, 100000, false, Hit.HitLook.MAGIC_DAMAGE, 2); safe(a.player, 12);
        check(e.defeated, "Kezalam defeated (hard=" + e.hard + ")");
        return s;
    }
    static void walkNextTo(Native950BossSeamAcceptance.Client a, NPC n) {
        WorldTile t = Native950BossSeamAcceptance.nearestFree(new WorldTile(n.getX(), n.getY() - 1, n.getPlane()));
        a.move(t); safe(a.player, 1);
    }

    static void run(Native950World world, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        world.addAuthoredNpc(bank, null, 0);
        Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(world, "nakatra-a", 1, new int[]{17, 23, 29, 31}, Native950BNakatra.OUTSIDE, content, store, bank);
        try {
            // ---------------------------------------------------------------- identity and data
            Native950BNakatra m = (Native950BNakatra) Native950BossRegistry.module("nakatra");
            check(m != null, "module 148 loaded " + Native950BossRegistry.failures());
            m.verifyCacheBindings();
            check(true, "pins, profiles, presentation, loot and access tiles verified against the 950 cache");
            check(Native950BossKey.of("nakatra").beastsStruct == 50090 && Native950BossKey.of("nakatra").hardModeForm(31103) == 31111, "identity: Beasts struct 50090, hard-mode form 31111");
            for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(a.player, skill, 99);
            a.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1381));
            a.player.getAppearence().generateAppearenceData();
            a.player.getCombatDefinitions().setAutoRetaliate(false);

            // ---------------------------------------------------------------- access: the Sanctum of Rebirth run (kezalam hub)
            WorldObject entrance = Native950BossSeamAcceptance.objectAt(130744, ENTRANCE);
            check(entrance != null, "The Sanctum of Rebirth entrance exists at 1007,9632");
            check(!m.acceptsObject(a.player, entrance, 1), "Nakatra's module does not claim the Sanctum entrance (the hub owns it)");
            a.clearSaid();
            boolean direct = Native950BNakatra.continueRun(a.player); safe(a.player, 1);
            check(!direct && Native950BossInstances.of(a.player) == null && a.said("You have not reached Nakatra's arena in your current run."),
                "Nakatra cannot be entered without a run saved at her platform");
            Native950BossInstances.Session ks = kezalamKill(world, a, 0);   // rows: Start a normal mode run, ...
            check(!ks.settings().hardMode && runWord(a.player) == 0x21, "saved run after Kezalam: normal mode, Nakatra next (" + Integer.toHexString(runWord(a.player)) + ")");
            check(Native950BossKillCount.kills(a.player, "nakatra") == 0 && !Native950BKezalamSanctum.hardModeUnlocked(a.player), "hard mode still locked after Kezalam");
            a.move(ks.instance().tileOf(new WorldTile(5468, 1504, 1))); safe(a.player, 2);
            a.object(Native950BossSeamAcceptance.objectAt(130664, ks.instance().tileOf(Native950BKezalam.CENTRE)), 1, 130664); safe(a.player, 4);
            reply(a, 8 + 2 * 5); safe(a.player, 5);   // Take, Bank, Continue to Nakatra's arena
            Native950BossInstances.Session s = Native950BossInstances.of(a.player);
            check(s != null && "nakatra".equals(s.key()) && !s.settings().hardMode, "Continue to Nakatra's arena at the treasure where Kezalam stood creates a normal Nakatra instance " + a.messages());
            check(!Native950BossRewardContainers.contents(a.player, "kezalam").isEmpty(), "Kezalam's loot stays in the Sanctum of Rebirth Treasure");
            Native950BossRewardContainers.discard(a.player, "kezalam");
            check(at(a.player, s.instance().tileOf(Native950BNakatra.ARRIVAL)), "arrival on the platform before Nakatra's arena");
            Native950BossBattle battle = s.battle();
            Native950BNakatraFight f = m.fights.get(battle);
            check(f != null && f.boss != null && f.boss.getId() == 31103 && f.boss.getSize() == 3, "Nakatra 31103 (size 3) is in the arena");
            check(at(f.boss, s.instance().tileOf(new WorldTile(5662, 1368, 1))), "she stands in the centre of the arena");
            check(f.phase == 0 && f.fight.untargetable(), "dormant until someone crosses the gap");

            // ---------------------------------------------------------------- crossing the gap starts the attempt
            a.move(s.instance().tileOf(new WorldTile(5663, 1350, 1))); safe(a.player, 1);
            WorldObject gap = Native950BossSeamAcceptance.objectAt(130678, s.instance().tileOf(Native950BNakatra.GAP_TILE));
            check(gap != null, "the Gap (Cross) is copied into the instance");
            a.object(gap, 1, 130678); safe(a.player, 3);
            check(at(a.player, s.instance().tileOf(Native950BNakatra.ARENA_LANDING)), "Cross lands the player in the arena");
            check(f.phase == 1 && f.fight.maxLifePoints() == 800000 && f.fight.lifePoints() == 800000, "phase 1 with 800,000 life points (solo) phase=" + f.phase + " lp=" + f.fight.lifePoints() + "/" + f.fight.maxLifePoints() + " failures=" + Native950BossHooks.failures());
            check(f.states.get(a.player).divine == 3, "three Divine Protection stacks for the attempt (normal mode)");
            check(f.stacks == 0, "no Devourer's Corruption in normal mode");

            // ---------------------------------------------------------------- the phase 1 opening follows the rotation table
            a.npc(f.boss, 2); safe(a.player, 2);
            safe(a.player, 20);
            check(f.history.size() >= 3 && f.history.get(0) == Native950BNakatraFight.Step.AUTO && f.history.get(1) == Native950BNakatraFight.Step.AUTO
                && f.history.get(2) == Native950BNakatraFight.Step.SOULFIRE, "phase 1 opens with two auto-attacks then Soulfire Waves: " + f.history);
            f.nextAction = Long.MAX_VALUE; safe(a.player, 8);

            // ---------------------------------------------------------------- Soulfire Waves: 3 ticks after the telegraph, lanes only
            a.move(s.instance().tileOf(new WorldTile(5663, 1360, 1))); safe(a.player, 1);
            int hp = HP;
            f.castSoulfire("Soulfire waves (sides)", true, 0);
            int landed = -1, lost = 0;
            for (int t = 1; t <= 5; t++) { a.player.setHitpoints(hp); tick(1); if (landed < 0 && a.player.getHitpoints() < hp) { landed = t; lost = hp - a.player.getHitpoints(); } }
            check(landed == 3 && lost <= 600, "a side wave hits a player standing in its lane 3 ticks later (tick " + landed + ", " + lost * 10 + " LP) src=" + f.source(a.player) + " arena=" + f.arenaPlayers() + " live=" + f.live() + " timers=" + battle.timers().size());
            a.move(s.instance().tileOf(new WorldTile(5670, 1369, 1))); safe(a.player, 1);
            f.castSoulfire("Soulfire waves (sides)", true, 0);
            safe(a.player, 2); a.player.setHitpoints(hp); tick(1);
            check(a.player.getHitpoints() == hp, "the middle lane is safe from the side waves");

            // ---------------------------------------------------------------- Sanctum Hieroglyphs: dodge reward and defensive reset
            a.clearSaid();
            a.move(s.instance().tileOf(new WorldTile(5663, 1374, 1))); safe(a.player, 1);
            f.strike(Native950BNakatraGeometry.squareTiles(0), f.scaled(Native950BNakatraFight.A.attack("Sanctum hieroglyphs"), true, false), true);
            safe(a.player, 1);
            check(a.said("Avoiding the attack gives you a rush of energy, resetting your movement ability cooldowns."), "dodging a hieroglyph grid resets movement cooldowns (message)");
            a.move(s.instance().tileOf(new WorldTile(5652, 1358, 1))); safe(a.player, 1);
            a.player.setHitpoints(hp);
            f.strike(Native950BNakatraGeometry.squareTiles(0), f.scaled(Native950BNakatraFight.A.attack("Sanctum hieroglyphs"), true, false), true);
            check(a.player.getHitpoints() < hp || !a.player.getNextHits().isEmpty(), "standing in a marked square takes hard typeless damage");
            check(Native950BossPlayer.abilityRefusal(a.player, Native950BossPlayer.AbilityClass.DEFENSIVE) != null, "a hieroglyph hit places defensive abilities on cooldown");
            safe(a.player, 2);

            // ---------------------------------------------------------------- Obliterate: 7 ticks after "Prepare for death..."
            a.move(s.instance().tileOf(new WorldTile(5663, 1360, 1))); safe(a.player, 1);
            f.fight.setTarget(a.player);
            f.obliterate();
            for (int i = 1; i <= 6; i++) { a.player.setHitpoints(hp); tick(1); check(a.player.getHitpoints() == hp, "no Obliterate damage at tick " + i); }
            a.player.setHitpoints(hp); tick(1);
            int t7 = hp - a.player.getHitpoints(); a.player.setHitpoints(hp); tick(1); int t8 = hp - a.player.getHitpoints();
            check(t7 >= 1000, "Obliterate lands on the 7th tick (" + t7 * 10 + " LP; tick 8: " + t8 * 10 + ", target " + f.fight.target() + ", timers " + battle.timers() + ")");
            safe(a.player, 2);

            // ---------------------------------------------------------------- phase 2 at 640,000 life points, immune window
            f.boss.setHitpoints(64050);
            hitBoss(world, a, f.boss, 100);
            safe(a.player, 1);
            check(f.phase == 2 && f.boss.getHitpoints() == 64000, "damage past 640,000 is nullified and phase 2 begins (hp=" + f.boss.getHitpoints() + ")");
            hitBoss(world, a, f.boss, 100);
            safe(a.player, 1);
            check(f.boss.getHitpoints() == 64000, "immune for a few ticks after the threshold");
            f.nextAction = Long.MAX_VALUE; safe(a.player, 4);

            // ---------------------------------------------------------------- Summon Scarabs
            a.clearSaid();
            long summoned = Native950BossClock.now();
            f.summonScarabs();
            safe(a.player, 1);
            NPC healer = find(battle, 31096), volatileAkh = find(battle, 31097);
            check(healer != null && volatileAkh != null, "a corrupted scarab healer and a volatile scarab akh appear for the player");
            check(healer.getMaxHitpoints() == 1000 && volatileAkh.getMaxHitpoints() == 200, "scarab life points 10,000 and 2,000");
            int before = healer.getHitpoints();
            a.npc(healer, 2); safe(a.player, 2);
            world.nativeCombat().abilityHit(a.player, healer, 50, false, Hit.HitLook.MAGIC_DAMAGE, 2);
            safe(a.player, 1);
            check(healer.getHitpoints() == before, "the healer is immune until stunned");
            Native950BossCombat.applyStatus(a.player, volatileAkh, Native950BossFight.StatusKind.STUN, 3);
            safe(a.player, 1);
            check(a.said("Stunning the Volatile scarab akh has made it susceptible to damage."), "stunning makes the volatile scarab akh susceptible");
            int bossBefore = f.boss.getHitpoints();
            safe(a.player, 12);
            WorldTile hs = src(s, healer);
            check(hs != null && hs.getY() < 1381, "the healer shuffles towards Nakatra (" + hs + ")");
            // volatile: explodes 2 + 50 ticks after appearing
            long exploded = -1;
            for (int t = 0; t < 45; t++) { a.player.setHitpoints(hp); tick(1); if (a.player.getHitpoints() < hp - 300 && exploded < 0) exploded = Native950BossClock.now() - summoned; }
            check(exploded == 52 || exploded == 53, "the volatile scarab akh explodes 2 + 50 ticks after appearing (tick " + exploded + ")");
            check(find(battle, 31097) == null, "the volatile scarab akh is gone after exploding");
            check(find(battle, 31096) == null && f.boss.getHitpoints() > bossBefore, "the healer is sacrificed after walking 15 and charging 40 ticks, healing Nakatra (" + bossBefore + " -> " + f.boss.getHitpoints() + ")");

            // ---------------------------------------------------------------- phase 3 at 320,000: Nefthys, Nakatra immune
            f.boss.setHitpoints(32050);
            hitBoss(world, a, f.boss, 100);
            safe(a.player, 1);
            check(f.phase == 3 && f.boss.getHitpoints() == 32000, "phase 3 begins at 320,000 life points (phase=" + f.phase + " hp=" + f.boss.getHitpoints() + " engaged=" + world.nativeCombat().engagedTarget(a.player) + " immune=" + (f.immuneUntil - Native950BossClock.now()) + ")");
            safe(a.player, 4);
            List<NPC> nefs = all(battle, 31104);
            check(nefs.size() == 2 && nefs.get(0).getMaxHitpoints() == 6000, "two Nefthys (60,000 life points) per player");
            hitBoss(world, a, f.boss, 100);
            safe(a.player, 1);
            check(f.boss.getHitpoints() == 32000, "Nakatra is immune while the Nefthys live");
            a.move(s.instance().tileOf(new WorldTile(5663, 1366, 1))); safe(a.player, 1);
            int stacks = f.stacks;
            safe(a.player, 26);
            check(f.stacks - stacks == 50, "two uninterrupted howls add 25 Devourer's Corruption each (" + stacks + " -> " + f.stacks + ")");
            int st = 0;
            for (NPC n : nefs) { walkNextTo(a, n); st = f.stacks; kill(world, a, n); }
            check(f.phase == 4, "phase 4 once every Nefthys is defeated");
            check(all(battle, 31107).size() == 2 && f.avatar != null, "two Shadowsands gorilla akhs and the Avatar of Amascut wait in the Shadowsands");

            // ---------------------------------------------------------------- Shadowsands Devour
            // BOSSAUTH sanctum: the fight's damage ledger, kill clock and attempt survive the drag (the encounter goes on).
            Integer ledgerBefore = f.boss.getReceivedDamage().get(a.player);
            long clockBefore = battle.elapsedTicks(), attemptBefore = battle.attemptGeneration();
            check(ledgerBefore != null && ledgerBefore > 0 && clockBefore > 0, "before the drag: Nakatra's ledger holds the player's damage and the kill clock runs (" + ledgerBefore + ", " + clockBefore + " ticks)");
            safe(a.player, 2);
            Native950BNakatraFight.PlayerState ps = f.states.get(a.player);
            check(ps.inSands && Native950BNakatra.SANDS.contains(src(s, a.player)), "a soul devourer drags the player into the Shadowsands");
            safe(a.player, 3);
            check(ledgerBefore.equals(f.boss.getReceivedDamage().get(a.player)) && battle.participants().containsKey(a.player), "the drag keeps the player's damage in Nakatra's ledger (" + f.boss.getReceivedDamage() + ")");
            check(battle.attemptGeneration() == attemptBefore && battle.elapsedTicks() >= clockBefore + 5, "the drag keeps the attempt and its kill clock running (" + clockBefore + " -> " + battle.elapsedTicks() + ")");
            check(a.player.getPlane() == f.boss.getPlane(), "the Shadowsands share Nakatra's instance plane (" + a.player.getPlane() + "/" + f.boss.getPlane() + ")");
            check(f.stacks - st == 2, "entering the Shadowsands adds 2 stacks (" + st + " -> " + f.stacks + ", history " + f.history + ")");
            check(ps.puzzle != null && ps.puzzle.floor.length == 3 && ps.puzzle.shown.length == 2, "two glyphs are shown, three wait on the arena floor");
            check(ps.storm != null && m.visible(a.player, ps.storm), "a soul storm appears for the player");
            walkNextTo(a, ps.storm);
            a.clearSaid();
            a.npc(ps.storm, 1); safe(a.player, 3);
            check(a.said("As you attempt to release the soul fragments, defending devourers appear!") && ps.felines.size() == 2, "Release spawns two Shadowsands feline akhs");
            for (NPC cat : new ArrayList<NPC>(ps.felines)) { walkNextTo(a, cat); kill(world, a, cat); }
            check(a.said("Defeating the devourers releases their hold on your soul.") && ps.fragments.size() == 3, "killing both akhs releases three soul fragments");
            for (NPC frag : new ArrayList<NPC>(ps.fragments)) { walkNextTo(a, frag); a.npc(frag, 1); safe(a.player, 3); }
            check(a.said("You recover fragments of your soul and escape the Shadowsands.") && f.inMainArena(a.player), "recovering the third fragment returns the player to Nakatra");
            check(a.said("Nakatra is preparing to unleash a fatal attack!"), "the Barrage warning is shown");

            // ---------------------------------------------------------------- Barrage: the missing glyph protects
            a.move(s.instance().tileOf(ps.puzzle.safeTile())); a.player.setHitpoints(hp);
            for (int i = 0; i < 8; i++) { a.player.setHitpoints(hp); tick(1); }
            check(a.said("The missing Shadowsands hieroglyph protects you from Nakatra's barrage!") && a.player.getHitpoints() == hp, "standing on the missing hieroglyph blocks all six hits");
            check(f.stunnedUntil - f.lastBarrage == 19 && f.stunnedUntil > Native950BossClock.now(), "Nakatra is disoriented for 19 ticks after the Barrage");
            int steps = f.history.size();
            while (Native950BossClock.now() < f.stunnedUntil) { check(f.history.size() == steps, "no attack while disoriented"); safe(a.player, 1); }
            safe(a.player, 2);
            check(f.history.contains(Native950BNakatraFight.Step.SHOCKWAVE), "Sanctum Shockwave follows the stun");
            safe(a.player, 30);
            check(f.stacks >= st + 2 + 18, "the shockwave adds 2 stacks nine times (" + f.stacks + ")");
            f.nextAction = Long.MAX_VALUE; f.waiting = true;

            // ---------------------------------------------------------------- Divine Protection
            ps = f.states.get(a.player);
            int divine = ps.divine;
            a.player.setHitpoints(10);
            f.fight.hit(a.player, Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("test lethal").hardness(Native950BossAttack.Hardness.HARD).range(20000, 20000).build());
            check(!a.player.isDead() && a.player.getHitpoints() == a.player.getMaxHitpoints() && ps.divine == divine - 1, "a lethal hit consumes a Divine Protection stack and revives on the spot");
            int full = a.player.getHitpoints();
            f.fight.hit(a.player, f.scaled(Native950BNakatraFight.A.attack("Sanctum shockwave"), true, false));
            check(a.player.getHitpoints() == full, "Recently Resurrected: no damage for 5 ticks");
            check(Math.abs(f.damageFactor(a.player) - 0.25) < 1e-9, "Resurrection Sickness: 75% less damage dealt");
            safe(a.player, 21);

            // ---------------------------------------------------------------- the kill
            a.clearSaid();
            int kc = Native950BossKillCount.kills(a.player, "nakatra");
            a.npc(f.boss, 2); safe(a.player, 2);
            f.boss.setHitpoints(1);
            hitBoss(world, a, f.boss, 100000);
            safe(a.player, 6);
            check(f.complete && f.boss.isDead() || f.complete, "Nakatra is defeated");
            check(Native950BossKillCount.kills(a.player, "nakatra") == kc + 1, "one kill count in the Beasts record");
            check(a.said("You have killed 1 Nakatra, Devourer Eternal in normal mode."), "kill message (transcript)");
            check(a.said("You have unlocked access to the hard mode encounter."), "the first kill unlocks hard mode");
            check(a.said("Congratulations. You have completed the Boss Dungeon: The Sanctum of Rebirth."), "completion message");
            check(runWord(a.player) == 0, "\"Once Nakatra has been defeated, the progress resets\" (run word " + runWord(a.player) + ")");
            check(Native950BKezalamSanctum.hardModeUnlocked(a.player), "the Sanctum hub now offers hard mode");
            List<Item> loot = Native950BossRewardContainers.contents(a.player, "nakatra");
            boolean relic = false; for (Item i : loot) if (i.getId() == 57118 || i.getId() == 57116 || i.getId() == 57113) relic = true;
            check(relic && loot.size() >= 2, "the treasure holds a relic and common drops: " + loot);
            check(f.chest != null && f.chest.live() && f.portal != null && f.portal.live() && f.mekhat != null, "the chest, the portal and Mekhat appear on the north platform");

            // ---------------------------------------------------------------- claim and leave
            a.move(s.instance().tileOf(new WorldTile(5663, 1386, 1))); safe(a.player, 2);
            check(src(s, a.player).getY() >= 1383, "the north platform is open after the kill");
            a.clearInventory();
            WorldObject chest = f.chest.object();
            a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(chest.getX(), chest.getY() - 1, chest.getPlane()))); safe(a.player, 1);
            a.object(chest, 1, 130664); safe(a.player, 3);
            reply(a, 8); safe(a.player, 2);
            check(Native950BossRewardContainers.contents(a.player, "nakatra").isEmpty(), "Search -> Take the loot empties the chest into the backpack");
            WorldObject portal = f.portal.object();
            a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(portal.getX(), portal.getY() - 1, portal.getPlane()))); safe(a.player, 1);
            a.object(portal, 2, 130677); safe(a.player, 6);
            check(at(a.player, Native950BNakatra.OUTSIDE), "the portal returns the player outside the Sanctum");

            // ---------------------------------------------------------------- hard mode: a new run, saved progress continued later
            Native950BossInstances.Session hk = kezalamKill(world, a, 1);   // rows: Start normal, Start hard (the run was reset)
            check(hk.settings().hardMode && runWord(a.player) == 0x22, "a hard-mode run after the normal clear; saved at Nakatra (" + Integer.toHexString(runWord(a.player)) + ")");
            Native950BossInstances.leave(a.player); safe(a.player, 3);   // leaves without inspecting Kezalam's treasure
            a.clearSaid(); enter(a, 0);
            check(Native950BossInstances.of(a.player) == null && a.said("You must search the Sanctum of Rebirth Treasure before entering the Sanctum again."), "uninspected loot: the outside chest first");
            a.move(new WorldTile(1009, 9636, 0)); safe(a.player, 3);
            a.object(Native950BossSeamAcceptance.objectAt(130663, CHEST_OUT), 1, 130663); safe(a.player, 4);
            reply(a, 8 + 5); safe(a.player, 3);   // Bank the loot
            check(Native950BossRewardContainers.contents(a.player, "kezalam").isEmpty(), "the outside chest paid out Kezalam's loot");
            enter(a, 0);   // Continue to Nakatra's arena
            Native950BossInstances.Session hs2 = Native950BossInstances.of(a.player);
            check(hs2 != null && "nakatra".equals(hs2.key()) && hs2.settings().hardMode && at(a.player, hs2.instance().tileOf(Native950BNakatra.ARRIVAL)),
                "returning continues the hard run from the platform before Nakatra's arena " + a.messages());
            Native950BNakatraFight hf = m.fights.get(hs2.battle());
            check(hf.hard && hf.boss.getId() == 31111, "hard mode spawns 31111");
            a.move(hs2.instance().tileOf(new WorldTile(5663, 1350, 1))); safe(a.player, 1);
            a.object(Native950BossSeamAcceptance.objectAt(130678, hs2.instance().tileOf(Native950BNakatra.GAP_TILE)), 1, 130678); safe(a.player, 3);
            check(hf.phase == 1 && hf.fight.maxLifePoints() == 1200000 && hf.stacks == 200, "hard mode: 1,200,000 life points and 200 starting stacks");
            check(hf.states.get(a.player).divine == 0, "no Divine Protection in hard mode");
            check(hf.autoTicks() == 4, "hard-mode auto-attacks every 4 ticks");
            Native950BossInstances.leave(a.player); safe(a.player, 4);
            check(java.util.Collections.singleton("hits").containsAll(battle.refusalReasons().keySet()) && hs2.battle().refusalReasons().isEmpty(), "only enumerated hit-display refusals (typeless hitmarks and the test kills above 32,767 LP): " + battle.refusalReasons() + hs2.battle().refusalReasons());

            group(world, a, content, store, bank, m);

            check(Native950BossHooks.failures().isEmpty(), "no hook failures " + Native950BossHooks.failures());
            a.healthy("Nakatra acceptance");
        } finally { world.releaseForTest(a.session); a.released = true; }
    }

    /** Two players: group scaling, per-player soul storms, shared kill credit; then a solo Shadowsands timeout. */
    static void group(Native950World world, Native950BossSeamAcceptance.Client a, Native950Content content, Native950SaveStore store, NPC bank, Native950BNakatra m) throws Exception {
        Native950BossSeamAcceptance.Client b = new Native950BossSeamAcceptance.Client(world, "nakatra-b", 2, new int[]{41, 43, 47, 53}, Native950BNakatra.OUTSIDE, content, store, bank);
        try {
            for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(b.player, skill, 99);
            b.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1381));
            b.player.getAppearence().generateAppearenceData();
            b.player.getCombatDefinitions().setAutoRetaliate(false);
            // Fight mechanics only: the run flow into Nakatra (incl. a group continuing together) is covered above and by the
            // kezalam acceptance, so the duo opens Nakatra's instance through the continuation's own entry point.
            check(Native950BNakatra.start(a.player, false), "a new normal-mode instance");
            safe2(a, b, 3);
            Native950BossInstances.Session s = Native950BossInstances.of(a.player);
            check(Native950BossInstances.join(b.player, "nakatra", a.player.getUsername()), "a second player joins the instance");
            safe2(a, b, 3);
            check(Native950BossInstances.of(b.player) == s && s.members().size() == 2, "both players are in the instance");
            Native950BNakatraFight f = m.fights.get(s.battle());
            WorldObject gap = Native950BossSeamAcceptance.objectAt(130678, s.instance().tileOf(Native950BNakatra.GAP_TILE));
            a.move(s.instance().tileOf(new WorldTile(5663, 1350, 1))); b.move(s.instance().tileOf(new WorldTile(5662, 1350, 1))); safe2(a, b, 1);
            a.object(gap, 1, 130678); b.object(gap, 1, 130678); safe2(a, b, 4);
            check(f.phase == 1 && f.fight.maxLifePoints() == 1600000 && f.states.size() == 2, "a duo attempt: 1,600,000 life points (" + f.fight.maxLifePoints() + ")");
            f.nextAction = Long.MAX_VALUE;
            hitBoss(world, a, f.boss, 1000); hitBoss(world, b, f.boss, 1000); safe2(a, b, 1);
            // straight to phase 4 (every earlier phase is covered by the solo run)
            f.phase = 3; f.nefthysSummoned = true; f.nextPhase(); safe2(a, b, 4);
            Native950BNakatraFight.PlayerState sa = f.states.get(a.player), sb = f.states.get(b.player);
            check(sa.inSands && sb.inSands && sa.storm != null && sb.storm != null && sa.storm != sb.storm, "each player is dragged and gets their own soul storm");
            check(m.visible(a.player, sa.storm) && !m.visible(b.player, sa.storm) && !m.handlesNpc(b.player, sa.storm, 1), "a soul storm is visible and usable only by its owner");
            check(f.stacks == 4, "two players entering the Shadowsands add 2 stacks each (" + f.stacks + ")");
            for (Native950BossSeamAcceptance.Client c : new Native950BossSeamAcceptance.Client[]{a, b}) {
                Native950BNakatraFight.PlayerState ps = f.states.get(c.player);
                f.release(c.player, ps.storm); safe2(a, b, 2);
                for (NPC cat : new ArrayList<NPC>(ps.felines)) { walkNextTo(c, cat); kill(world, c, cat); }
                for (NPC frag : new ArrayList<NPC>(ps.fragments)) f.recover(c.player, frag);
                safe2(a, b, 1);
                c.move(s.instance().tileOf(ps.puzzle.safeTile())); safe2(a, b, 1);
            }
            check(f.inMainArena(a.player) && f.inMainArena(b.player), "both escape back to the arena");
            safe2(a, b, 10);
            check(f.stunnedUntil > 0 && f.barragesPending == 0, "the barrage resolved for both players");
            f.nextAction = Long.MAX_VALUE; f.waiting = true;
            int kcA = Native950BossKillCount.kills(a.player, "nakatra"), kcB = Native950BossKillCount.kills(b.player, "nakatra");
            hitBoss(world, b, f.boss, 1000); safe2(a, b, 1);
            b.clearSaid();
            f.boss.setHitpoints(1);
            hitBoss(world, a, f.boss, 100000); safe2(a, b, 6);
            check(f.complete, "the duo defeats Nakatra");
            check(Native950BossKillCount.kills(a.player, "nakatra") == kcA + 1 && Native950BossKillCount.kills(b.player, "nakatra") == kcB + 1, "both damaging players get one kill count");
            check(!Native950BossRewardContainers.contents(a.player, "nakatra").isEmpty() && !Native950BossRewardContainers.contents(b.player, "nakatra").isEmpty(), "each player has their own treasure");
            check(b.said("You have killed 1 Nakatra, Devourer Eternal in normal mode."), "the second player gets the kill message");
            Native950BossInstances.leave(a.player); Native950BossInstances.leave(b.player); safe2(a, b, 4);
            Native950BossRewardContainers.discard(a.player, "nakatra"); Native950BossRewardContainers.discard(b.player, "nakatra");

            // the Avatar of Amascut: 50 ticks, full instant kill, Icthlarin's rescue
            b.clearInventory(); b.give(995, 1234); b.clearSaid();
            check(Native950BNakatra.start(b.player, false), "a solo normal-mode instance for the timeout");
            safe2(a, b, 3);
            Native950BossInstances.Session s3 = Native950BossInstances.of(b.player);
            Native950BNakatraFight f3 = m.fights.get(s3.battle());
            b.move(s3.instance().tileOf(new WorldTile(5663, 1350, 1))); safe2(a, b, 1);
            b.object(Native950BossSeamAcceptance.objectAt(130678, s3.instance().tileOf(Native950BNakatra.GAP_TILE)), 1, 130678); safe2(a, b, 4);
            f3.nextAction = Long.MAX_VALUE;
            f3.phase = 3; f3.nefthysSummoned = true; f3.nextPhase();
            long dragged = -1;
            for (int t = 0; t < 6 && dragged < 0; t++) { safe2(a, b, 1); if (f3.states.get(b.player) != null && f3.states.get(b.player).inSands) dragged = Native950BossClock.now(); }
            check(dragged > 0, "dragged into the Shadowsands");
            int divine = f3.states.get(b.player).divine;
            long died = -1;
            for (int t = 0; t < 60 && died < 0; t++) { b.player.setHitpoints(HP); tick(1); if (b.player.isDead() || b.said("Oh dear, you are dead!")) died = Native950BossClock.now(); }
            check(died - dragged >= 49 && died - dragged <= 51, "the avatar devours a player still in the Shadowsands after 50 ticks (" + (died - dragged) + ")");
            check(divine == 3, "the instant kill does not use Divine Protection");
            tick(14);
            check(Native950BossInstances.of(b.player) == null && at(b.player, Native950BNakatra.OUTSIDE), "Icthlarin brings the player back outside (" + b.player + ")");
            check(b.amount(995) == 1234, "normal-mode Sanctum deaths are safe: items kept");
            b.healthy("group");
        } finally { world.releaseForTest(b.session); b.released = true; }
    }

    static void safe2(Native950BossSeamAcceptance.Client a, Native950BossSeamAcceptance.Client b, int n) {
        for (int i = 0; i < n; i++) { a.player.setHitpoints(HP); b.player.setHitpoints(HP); tick(1); }
    }
}
