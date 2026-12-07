package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * BOSSES10 mhekarnahz acceptance: real encrypted client input through real sessions and real ticks (the
 * {@code Native950BossSeamAcceptance.Client} harness the Telos/Araxxor acceptances use), boss randomness pinned. It drives the
 * Wilderness entrance (requirement, public and private routes), the one-way ledge, solo-together copies for two players,
 * the wiki rotation (autos, square, telegraph series, minions), dodges, the minion phase (immunity, sac -> Warped Seeker with
 * proportional life points), the kill (KC, completion time, 50 % XP boost, corpse platform, loot container), the corpse
 * actions, the reward portal, re-entry with unclaimed loot, player death and leaving mid-fight. On master (no module) the
 * first check fails.
 */
public final class Native950BFleshHatcherMhekarnahzAcceptance {
    static int checks;
    static final String KEY = "flesh-hatcher-mhekarnahz";
    static final WorldTile OUTSIDE = new WorldTile(3355, 3756, 0), ENTRANCE = new WorldTile(3354, 3757, 0);
    static final WorldTile ARRIVAL = new WorldTile(2592, 6153, 0), LEDGE = new WorldTile(2592, 6164, 0), LANDING = new WorldTile(2592, 6166, 0);
    static final WorldTile HOME = new WorldTile(2590, 6175, 0), PLATFORM = new WorldTile(2594, 6107, 0), PORTAL = new WorldTile(2587, 6106, 0);
    static final WorldTile EXIT = new WorldTile(2591, 6150, 0), LEDGE_TOP = new WorldTile(2592, 6162, 0);

    static void check(boolean value, String label) { if (!value) throw new AssertionError(label); System.out.println("ok " + (++checks) + " " + label); }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.5));
            Native950World w = Native950World.getInstance();
            w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-mhekarnahz-acceptance-"));
            w.execute(() -> { run(w, store); return null; }).get(900, TimeUnit.SECONDS);
            System.out.println("PASS Native950BFleshHatcherMhekarnahzAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable failure) {
            failure.printStackTrace();
            System.exit(1);
        }
    }

    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void safe(Native950BossSeamAcceptance.Client a, int n) { for (int i = 0; i < n; i++) { a.player.setHitpoints(a.player.getMaxHitpoints()); tick(1); } }
    static void reply(Native950BossSeamAcceptance.Client a, int component) { Native950BAraxxorAcceptance.reply(a, component); }

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        w.addAuthoredNpc(bank, null, 0);
        Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(w, "mhek-a", 1, new int[]{11, 23, 37, 41}, OUTSIDE, content, store, bank);
        Native950BossSeamAcceptance.Client b = new Native950BossSeamAcceptance.Client(w, "mhek-b", 2, new int[]{13, 29, 43, 47}, OUTSIDE, content, store, bank);
        try {
            Native950BossModule raw = Native950BossRegistry.module(KEY);
            check(raw instanceof Native950BFleshHatcherMhekarnahz, "module 144 flesh-hatcher-mhekarnahz is registered " + Native950BossRegistry.failures());
            Native950BFleshHatcherMhekarnahz m = (Native950BFleshHatcherMhekarnahz) raw;
            m.verifyCacheBindings();
            check(Native950BossRegistry.moduleId(KEY) == 144, "tag-40 module id 144");
            Native950BossRegistry.verifyModules();
            check(true, "every boss module (incl. pins, profiles, attacks, drops, presentation, entrance) verifies against the 950 cache");
            for (Native950BossSeamAcceptance.Client c : Arrays.asList(a, b)) {
                c.player.getCombatDefinitions().setAutoRetaliate(false);
                for (int skill = 0; skill < 29; skill++) if (skill != Skills.DUNGEONEERING) Native950KingBlackDragonAcceptance.level(c.player, skill, 99);
            }
            access(w, m, a, b);
            WorldObject ledge = Native950BossSeamAcceptance.objectAt(134746, LEDGE);
            check(ledge != null, "static ledge 134746 at 2592,6164");
            Native950BFleshHatcherMhekarnahzEncounter e = jump(m, a, ledge);
            soloTogether(w, m, a, b, ledge, e);
            rotation(w, m, a, e);
            telegraphs(w, m, a, e);
            minions(w, m, a, b, e);
            check(e.battle.refusalReasons().isEmpty(), "no wire/presentation refusals in the fight (shouts, typeless and magic splats all admitted) " + e.battle.refusalReasons());
            kill(w, m, a, e);
            rewards(w, m, a, ledge);
            death(w, m, a, ledge);
            leaving(w, m, a, b, ledge);
            privateInstance(w, m, a);
            check(Native950BossHooks.failures().isEmpty(), "no isolated boss hook failures " + Native950BossHooks.failures());
            a.healthy("end");
            b.healthy("end");
        } finally {
            w.releaseForTest(a.session); a.released = true;
            w.releaseForTest(b.session); b.released = true;
        }
    }

    static void access(Native950World w, Native950BFleshHatcherMhekarnahz m, Native950BossSeamAcceptance.Client a, Native950BossSeamAcceptance.Client b) {
        WorldObject entrance = Native950BossSeamAcceptance.objectAt(134744, ENTRANCE);
        check(entrance != null, "real Wilderness mysterious entrance 134744 at 3354,3757");
        Native950KingBlackDragonAcceptance.level(a.player, Skills.DUNGEONEERING, 39);
        a.clearSaid();
        a.object(entrance, 1, 134744); safe(a, 4);
        check(a.said("You must have level 40 Dungeoneering.") && a.player.getY() < 4000, "Enter refuses below 40 Dungeoneering (Beasts tooltip) " + a.messages());
        a.object(entrance, 3, 134744); safe(a, 4);
        check(Native950Instances.of(a.player) == null, "Private encounter refuses below 40 Dungeoneering");
        Native950KingBlackDragonAcceptance.level(a.player, Skills.DUNGEONEERING, 40);
        Native950KingBlackDragonAcceptance.level(b.player, Skills.DUNGEONEERING, 99);
        a.object(entrance, 2, 134744); safe(a, 4);
        check(a.player.matches(ARRIVAL), "Public encounter lands on the raised arrival platform " + a.player);
        check(Native950Instances.of(a.player) == null, "the public dungeon is the shared map, not an instance");
        check(Native950BossSeamAcceptance.objectAt(134748, PORTAL) != null, "the reward-platform Leave portal 134748 is placed in the public dungeon");
        b.object(entrance, 1, 134744); safe(b, 4);
        check(b.player.matches(ARRIVAL), "Enter (option 1) also enters the public dungeon");
        WorldObject exit = Native950BossSeamAcceptance.objectAt(134745, EXIT);
        check(exit != null, "dungeon exit 134745 at 2591,6150");
        b.object(exit, 1, 134745); safe(b, 4);
        check(b.player.matches(OUTSIDE), "Exit returns to the Wilderness beside the entrance " + b.player);
        b.object(entrance, 2, 134744); safe(b, 4);
        check(b.player.matches(ARRIVAL), "b re-enters the public dungeon");
        check(m.fight(a.player) == null, "the arrival platform is safe: no fight before the ledge");
    }

    static Native950BFleshHatcherMhekarnahzEncounter jump(Native950BFleshHatcherMhekarnahz m, Native950BossSeamAcceptance.Client a, WorldObject ledge) {
        a.move(new WorldTile(2592, 6163, 0));
        a.object(ledge, 1, 134746); safe(a, 3);
        Native950BFleshHatcherMhekarnahzEncounter e = m.fight(a.player);
        check(e != null && e.boss != null && e.boss.getId() == 30823, a.player.getUsername() + " jumped down and faces their own Flesh-hatcher Mhekarnahz");
        check(a.player.matches(e.battle.tile(LANDING)), "the jump lands below the ledge " + a.player);
        check(e.boss.matches(e.battle.tile(HOME)) && e.boss.getSize() == 5, "boss 5x5 at the arena centre " + e.boss);
        check(e.fight.maxLifePoints() == 125000, "125,000 life points (infobox) " + e.fight.maxLifePoints());
        check(e.battle.elapsedTicks() >= 0 && e.battle.startTick() >= 0, "the boss timer starts on the jump");
        return e;
    }

    static void soloTogether(Native950World w, Native950BFleshHatcherMhekarnahz m, Native950BossSeamAcceptance.Client a, Native950BossSeamAcceptance.Client b,
                             WorldObject ledge, Native950BFleshHatcherMhekarnahzEncounter ea) {
        Native950BFleshHatcherMhekarnahzEncounter eb = jump(m, b, ledge);
        check(ea != eb && ea.boss != eb.boss && ea.battle != eb.battle, "solo-together: each player has an individual boss and battle");
        check(Native950QuestNpcs.visible(a.player, ea.boss) && !Native950QuestNpcs.visible(b.player, ea.boss), "a's boss is visible to a only");
        check(Native950QuestNpcs.visible(b.player, eb.boss) && !Native950QuestNpcs.visible(a.player, eb.boss), "b's boss is visible to b only");
        int before = eb.fight.lifePoints();
        w.nativeCombat().abilityHit(a.player, eb.boss, 500, false, Hit.HitLook.RANGE_DAMAGE, 1);
        safe(a, 1);
        check(eb.fight.lifePoints() == before, "damage from another player never reaches your boss " + before + " -> " + eb.fight.lifePoints());
        b.object(Native950BossSeamAcceptance.objectAt(134746, LEDGE), 1, 134746);
        b.move(new WorldTile(OUTSIDE));
        safe(b, 5);
        check(eb.battle.closed() && m.fight(b.player) == null, "leaving the arena by teleport ends that player's fight and removes their boss");
        check(!ea.battle.closed(), "the other player's fight continues");
        b.move(new WorldTile(ARRIVAL));
    }

    static void rotation(Native950World w, Native950BFleshHatcherMhekarnahz m, Native950BossSeamAcceptance.Client a, Native950BFleshHatcherMhekarnahzEncounter e) {
        Native950BossAttacks attacks = Native950BossAttacks.load(KEY);
        check(attacks.attack("Magic auto-attack").maxLifePoints() == 1750 && attacks.cooldownTicks("Magic auto-attack") == 5, "magic auto max 1,750 every 5 ticks");
        check(attacks.attack("Square telegraph").maxLifePoints() == 4000 && attacks.attack("Inner telegraph").maxLifePoints() == 4000, "specials up to 4,000");
        // Stand at melee-free range; count the auto hits of the first cycle on the wire (player LP) and the tick deltas.
        e.fight.setNextAttack(10000);
        safe(a, 3);
        e.rotation.autos = 0; e.rotation.special = 0; e.series.clear(); e.lastAction = "-";
        e.fight.setNextAttack(1);
        int autos = 0; long first = -1, last = -1;
        for (int i = 0; i < 40 && !"square".equals(e.lastAction); i++) {
            int hp = a.player.getHitpoints();
            tick(1);
            if (a.player.getHitpoints() < hp) { autos++; if (first < 0) first = Native950BossClock.now(); last = Native950BossClock.now(); }
            a.player.setHitpoints(a.player.getMaxHitpoints());
        }
        check("square".equals(e.lastAction), "the ability bar completes into the square telegraph " + e.lastAction);
        check(autos == 4, "exactly four magic auto-attacks land before the first special " + autos);
        check(last - first == 15, "autos land every 5 ticks (4 hits over 15 ticks) " + (last - first));
    }

    static void telegraphs(Native950World w, Native950BFleshHatcherMhekarnahz m, Native950BossSeamAcceptance.Client a, Native950BFleshHatcherMhekarnahzEncounter e) {
        // The square launched on a's tile: staying put for its 5-tick fill takes the ranged hit, binds and stuns.
        int hp = a.player.getHitpoints(); long launched = Native950BossClock.now();
        for (int i = 0; i < 5; i++) { a.player.setHitpoints(a.player.getMaxHitpoints()); hp = a.player.getHitpoints(); tick(1); if (a.player.getHitpoints() < hp) break; }
        long landed = Native950BossClock.now();
        check(a.player.getHitpoints() < hp && landed - launched <= 5, "square telegraph lands on the marked 3x3 after its fill " + (landed - launched));
        check(Native950BossStatus.walkRefusal(a.player) != null, "the square binds and stuns the player standing in it");
        safe(a, 4);
        check(Native950BossStatus.walkRefusal(a.player) == null, "the bind/stun is short (3 ticks)");
        // Dodge the square: step two tiles away inside the fill window.
        e.fight.setNextAttack(10000);
        safe(a, 4);
        a.move(e.battle.tile(new WorldTile(2584, 6170, 0)));
        e.square();
        e.fight.setNextAttack(10000);
        safe(a, 1);
        a.walk(a.player.getX() + 3, a.player.getY());
        int lp = 0; for (int i = 0; i < 6; i++) { hp = a.player.getHitpoints(); tick(1); lp += Math.max(0, hp - a.player.getHitpoints()); }
        check(lp == 0 && a.player.getX() >= 2586, "moving out of the square avoids it entirely " + lp + " " + a.player);
        // "NPCs that block game squares": an encrypted walk into the footprint stops at its edge.
        a.move(e.battle.tile(new WorldTile(2592, 6172, 0)));
        a.walk(e.battle.tile(new WorldTile(2592, 6177, 0)).getX(), e.battle.tile(new WorldTile(2592, 6177, 0)).getY());
        safe(a, 6);
        check(Native950BFleshHatcherMhekarnahzEncounter.footprintDistance(a.player, e.boss) >= 1, "the boss footprint blocks movement " + a.player);
        // Zones (the cache telegraph shapes): inner (1..3 tiles from the boss), middle (4..6), outer (the 3x17 side strips 7..9 out).
        String[] zones = {"Inner telegraph", "Middle telegraph", "Outer telegraph"};
        int[][] standIn = {{2592, 6173}, {2586, 6177}, {2582, 6177}}, standOut = {{2582, 6177}, {2592, 6173}, {2586, 6177}};
        for (int z = 0; z < 3; z++) {
            int in = damageAt(a, e, zones[z], standIn[z]);
            check(in > 0, zones[z] + " hits a player standing in its zone " + in + " at " + a.player + " refusals=" + e.battle.refusalReasons() + " zoneTiles=" + e.zoneTiles(zones[z]).size() + " contains=" + e.zoneTiles(zones[z]).contains(new WorldTile(a.player)));
            check(damageAt(a, e, zones[z], standOut[z]) == 0, zones[z] + " misses a player outside its zone");
        }
        Set<String> seen = new HashSet<String>();
        List<String> order = Native950BFleshHatcherMhekarnahzEncounter.seriesOrder(Native950BossRandom.seeded(7));
        seen.addAll(order);
        check(order.size() == 3 && seen.size() == 3, "a telegraph series uses the three zones once each " + order);
        // The live series: shout, three zones back to back, then autos again.
        a.move(e.battle.tile(new WorldTile(2586, 6184, 0)));
        e.rotation.autos = 4; e.rotation.special = 1; e.fight.setNextAttack(0);
        tick(1);
        check(e.series.size() == 2 && e.lastAction.endsWith("telegraph"), "the second special is the telegraph series: one zone fired, two queued " + e.series);
        safe(a, 16);
        check(e.series.isEmpty() && e.rotation.special == 2, "the series completes and the next special is the minion phase");
    }

    static int damageAt(Native950BossSeamAcceptance.Client a, Native950BFleshHatcherMhekarnahzEncounter e, String zone, int[] tile) {
        e.fight.setNextAttack(10000);
        a.move(e.battle.tile(new WorldTile(tile[0], tile[1], 0)));
        a.player.setHitpoints(a.player.getMaxHitpoints());
        e.zone(zone);
        e.fight.setNextAttack(10000);
        int lost = 0;
        for (int i = 0; i < 6; i++) { int hp = a.player.getHitpoints(); tick(1); lost += Math.max(0, hp - a.player.getHitpoints()); a.player.setHitpoints(a.player.getMaxHitpoints()); }
        return lost;
    }

    static void minions(Native950World w, Native950BFleshHatcherMhekarnahz m, Native950BossSeamAcceptance.Client a, Native950BossSeamAcceptance.Client b, Native950BFleshHatcherMhekarnahzEncounter e) {
        e.rotation.autos = 4; e.rotation.special = 2; e.fight.setNextAttack(0);
        safe(a, 2);
        check(e.minionPhase && e.minions.size() == 3, "minion phase: three warped flesh sacs for this player " + e.minions.size());
        for (NPC sac : e.minions) check(sac.getId() == 32510 && Native950QuestNpcs.visible(a.player, sac), "sac 32510 visible to its owner");
        check(!Native950QuestNpcs.visible(b.player, e.minions.get(0)), "sacs are invisible to other players");
        int before = e.fight.lifePoints();
        a.move(e.battle.tile(new WorldTile(2592, 6173, 0)));
        w.nativeCombat().abilityHit(a.player, e.boss, 500, false, Hit.HitLook.RANGE_DAMAGE, 1);
        safe(a, 1);
        check(e.fight.lifePoints() == before, "the boss is immune to all damage while its minions live");
        NPC first = e.minions.get(0), second = e.minions.get(1), third = e.minions.get(2);
        check(e.battle.fight(first).maxLifePoints() == 2000, "a warped flesh sac has 2,000 life points");
        for (NPC sac : Arrays.asList(first, second)) { a.move(nextTo(sac)); w.nativeCombat().abilityHit(a.player, sac, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1); safe(a, 2); }
        check(first.isDead() || first.hasFinished(), "a sac dies before its bar fills " + e.minions.size());
        a.move(nextTo(third));
        w.nativeCombat().abilityHit(a.player, third, 100, false, Hit.HitLook.RANGE_DAMAGE, 1);
        safe(a, 1);
        int sacLp = e.battle.fight(third).lifePoints();
        check(sacLp > 0 && sacLp < 2000, "the last sac is damaged " + sacLp);
        a.player.setHitpoints(a.player.getMaxHitpoints());
        for (int i = 0; i < 20 && third.getId() != 32509; i++) safe(a, 1);
        Native950BossFight seeker = e.battle.fight(third);
        check(third.getId() == 32509, "after about 10 seconds the sac turns into a Warped Seeker");
        check(seeker.maxLifePoints() == 6500 && Math.abs(seeker.lifePoints() - sacLp * 6500 / 2000) <= 10,
            "the seeker's life points are proportional to the sac's: " + sacLp + "/2000 -> " + seeker.lifePoints() + "/6500");
        int lost = 0;
        for (int i = 0; i < 12; i++) { int hp = a.player.getHitpoints(); tick(1); lost += Math.max(0, hp - a.player.getHitpoints()); a.player.setHitpoints(a.player.getMaxHitpoints()); }
        Native950BFleshHatcherMhekarnahzMinion script = (Native950BFleshHatcherMhekarnahzMinion) seeker.encounter();
        check(script.seeker && script.casts >= 2, "the Warped Seeker attacks with magic every 5 ticks (casts=" + script.casts + ", landed LP=" + lost + ")");
        e.battle.fight(third).npc().setHitpoints(1);
        w.nativeCombat().abilityHit(a.player, third, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1);
        safe(a, 3);
        check(!e.minionPhase && e.minions.isEmpty(), "killing every minion ends the phase");
        int now = e.fight.lifePoints();
        a.move(e.battle.tile(new WorldTile(2592, 6173, 0)));
        w.nativeCombat().abilityHit(a.player, e.boss, 500, false, Hit.HitLook.RANGE_DAMAGE, 1);
        safe(a, 1);
        check(e.fight.lifePoints() < now, "the boss can be damaged again " + now + " -> " + e.fight.lifePoints());
    }

    static WorldTile nextTo(NPC n) { return Native950BossSeamAcceptance.nearestFree(new WorldTile(n.getX() - 1, n.getY(), n.getPlane())); }

    static void kill(Native950World w, Native950BFleshHatcherMhekarnahz m, Native950BossSeamAcceptance.Client a, Native950BFleshHatcherMhekarnahzEncounter e) {
        int kc = Native950BossKillCount.kills(a.player, KEY);
        double rangedBefore = a.player.getSkills().getXp(Skills.RANGE), defenceBefore = a.player.getSkills().getXp(Skills.DEFENCE);
        e.fight.setNextAttack(10000);

        e.boss.setHitpoints(50);
        a.clearSaid();
        w.nativeCombat().abilityHit(a.player, e.boss, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1);
        safe(a, 1);
        check(e.complete, "the kill completes the encounter");
        check(Native950BossKillCount.kills(a.player, KEY) == kc + 1, "kill count +1 (Beasts struct 52661) " + kc + " -> " + Native950BossKillCount.kills(a.player, KEY));
        check(a.said("Completion Time:"), "Completion Time message " + a.messages());
        check(a.said("You have killed " + (kc + 1) + " Flesh-hatcher Mhekarnahz."), "BOSSAUTH: kill count line of the transcript ('You have killed [number] Flesh-hatcher Mhekarnahz.') " + a.messages());
        double gained = a.player.getSkills().getXp(Skills.RANGE) - rangedBefore + a.player.getSkills().getXp(Skills.DEFENCE) - defenceBefore;
        double base = e.styleDamage[1] / 10 * 0.5;
        check(e.styleDamage[1] > 0 && Math.abs(gained - base * 1.5) < 0.6, "ranged kill experience is the base pool plus the wiki's 50 % boost: " + gained + " = 1.5 x " + base);
        safe(a, 7); // the 6-tick death sequence (VISUALS pass: deathTicks 6) plays before the move
        check(a.player.matches(e.battle.tile(PLATFORM)), "the player is transported to the corpse platform " + a.player);
        check(e.corpse != null && e.corpse.getId() == 32508 && Native950QuestNpcs.visible(a.player, e.corpse), "their own corpse (32508, Loot) is on the platform");
        List<Item> loot = Native950BossRewardContainers.contents(a.player, KEY);
        check(!loot.isEmpty(), "the kill's loot waits in the corpse " + loot);
        Set<Integer> table = new HashSet<Integer>(Arrays.asList(60101, 60088, 41580, 1305, 25740, 63317, 47248, 47242, 47300, 12176, 5297, 5298, 5299, 5301, 43, 9193, 9194,
            1777, 1391, 1442, 139, 373, 44803, 44809, 44811, 54920, 54921, 54018, 41582, 63514, 12158, 12159, 12160, 12163, 60108));
        int charms = 0;
        for (Item item : loot) { check(table.contains(item.getId()), "loot item " + item.getId() + " x" + item.getAmount() + " is on the wiki table"); if (item.getId() >= 12158 && item.getId() <= 12163) charms++; }
        check(charms == 1, "exactly one guaranteed charm drop");
    }

    static void rewards(Native950World w, Native950BFleshHatcherMhekarnahz m, Native950BossSeamAcceptance.Client a, WorldObject ledge) {
        Native950BFleshHatcherMhekarnahzEncounter e = m.fight(a.player);
        check(e != null && e.corpse != null, "the completed fight holds the corpse");
        a.clearInventory();
        List<Item> loot = Native950BossRewardContainers.contents(a.player, KEY);
        a.npc(e.corpse, 1); safe(a, 3);
        check(a.player.getDialogueManager().hasDialogue(), "Loot opens the corpse reward choices (Take All / Bank All / Abandon All)");
        reply(a, 8); safe(a, 2);
        check(Native950BossRewardContainers.contents(a.player, KEY).isEmpty(), "Take All empties the corpse");
        for (Item item : loot) check(a.amount(item.getId()) >= Math.min(1, item.getAmount()) || item.getId() == 60108, "backpack received " + item.getId());
        a.clearSaid();
        a.npc(e.corpse, 1); safe(a, 2);
        check(a.said("The corpse is empty."), "looting again: The corpse is empty.");
        WorldObject portal = Native950BossSeamAcceptance.objectAt(134748, PORTAL);
        a.move(new WorldTile(2590, 6107, 0));
        a.object(portal, 1, 134748); safe(a, 3);
        check(a.player.matches(LEDGE_TOP) && m.fight(a.player) == null, "the Leave portal returns to the ledge platform and ends the fight " + a.player);
        check(e.battle.closed() && !e.battle.npcs().contains(e.corpse), "the corpse leaves with the fight");
        // Unclaimed loot: a second kill, leave through the portal confirmation, then the ledge opens the reward choice.
        a.clearInventory();
        Native950BFleshHatcherMhekarnahzEncounter e2 = jump(m, a, ledge);
        e2.fight.setNextAttack(10000);
        e2.boss.setHitpoints(50);
        w.nativeCombat().abilityHit(a.player, e2.boss, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1);
        safe(a, 8);
        check(!Native950BossRewardContainers.contents(a.player, KEY).isEmpty(), "second kill fills the corpse");
        a.move(new WorldTile(2590, 6107, 0));
        a.object(portal, 1, 134748); safe(a, 2);
        check(a.player.getDialogueManager().hasDialogue(), "leaving with an unlooted corpse asks for confirmation");
        reply(a, 8); safe(a, 3);
        check(a.player.matches(LEDGE_TOP), "confirmed: back on the ledge platform");
        a.move(new WorldTile(2592, 6163, 0));
        a.object(ledge, 1, 134746); safe(a, 3);
        check(m.fight(a.player) == null && a.player.getDialogueManager().hasDialogue(), "the ledge opens the reward choice while loot is unclaimed");
        reply(a, 18); safe(a, 2);
        check(Native950BossRewardContainers.contents(a.player, KEY).isEmpty(), "Abandon All clears the corpse");
    }

    static void death(Native950World w, Native950BFleshHatcherMhekarnahz m, Native950BossSeamAcceptance.Client a, WorldObject ledge) {
        Native950BFleshHatcherMhekarnahzEncounter e = jump(m, a, ledge);
        NPC boss = e.boss;
        e.fight.setNextAttack(0);
        a.player.setHitpoints(1);
        for (int i = 0; i < 12 && !e.battle.closed(); i++) tick(1);
        check(e.battle.closed() && m.fight(a.player) == null, "dying ends the fight and removes that player's boss");
        check(boss.hasFinished() || !Native950BossBattle.live().contains(e.battle), "the dead player's boss is gone");
        for (int i = 0; i < 30 && (a.player.isDead() || a.player.getHitpoints() <= 1); i++) tick(1);
        Native950KingBlackDragonAcceptance.heal(a.player);
        safe(a, 3);
    }

    static void leaving(Native950World w, Native950BFleshHatcherMhekarnahz m, Native950BossSeamAcceptance.Client a, Native950BossSeamAcceptance.Client b, WorldObject ledge) {
        a.move(new WorldTile(ARRIVAL));
        Native950BFleshHatcherMhekarnahzEncounter e = jump(m, a, ledge);
        m.onLogout(a.player);
        tick(2);
        check(e.battle.closed() && m.fight(a.player) == null, "logging out ends the fight (hook is idempotent)");
        m.onLogout(a.player);
        a.move(new WorldTile(ARRIVAL));
        WorldObject exit = Native950BossSeamAcceptance.objectAt(134745, EXIT);
        a.object(exit, 1, 134745); safe(a, 4);
        check(a.player.matches(OUTSIDE), "Exit leaves the dungeon");
    }

    static void privateInstance(Native950World w, Native950BFleshHatcherMhekarnahz m, Native950BossSeamAcceptance.Client a) {
        WorldObject entrance = Native950BossSeamAcceptance.objectAt(134744, ENTRANCE);
        a.object(entrance, 3, 134744); Native950BossInstanceWindowAcceptance.startOpen(a); safe(a, 4);
        Native950BossInstances.Session s = Native950BFleshHatcherMhekarnahz.session(a.player);
        check(s != null && Native950Instances.of(a.player) == s.instance(), "Private encounter creates a boss instance");
        check(a.player.matches(s.instance().tileOf(ARRIVAL)), "the instance arrival is the mapped arrival platform " + a.player);
        check(s.battle() != null && Native950BossSeamAcceptance.objectAt(134748, s.instance().tileOf(PORTAL)) != null, "the instance holds its own Leave portal");
        WorldObject ledge = Native950BossSeamAcceptance.objectAt(134746, s.instance().tileOf(LEDGE));
        check(ledge != null, "the instance copies the ledge");
        a.move(s.instance().tileOf(new WorldTile(2592, 6163, 0)));
        a.object(ledge, 1, 134746); safe(a, 3);
        Native950BFleshHatcherMhekarnahzEncounter e = m.fight(a.player);
        check(e != null && e.battle.instance() == s.instance() && e.boss.matches(s.instance().tileOf(HOME)), "the private fight runs inside the instance");
        WorldObject exit = Native950BossSeamAcceptance.objectAt(134745, s.instance().tileOf(EXIT));
        a.move(s.instance().tileOf(new WorldTile(2592, 6152, 0)));
        safe(a, 2);
        check(e.battle.closed(), "leaving the arena ends the instance fight");
        a.object(exit, 1, 134745); safe(a, 6);
        check(Native950Instances.of(a.player) == null && a.player.matches(OUTSIDE), "the instance Exit returns to the Wilderness " + a.player);
    }
}
