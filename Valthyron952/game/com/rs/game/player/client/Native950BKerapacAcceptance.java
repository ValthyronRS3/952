package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Kerapac, the bound (BOSSES10 module 146): encrypted gateway entry (normal and hard mode), join by name, the drain start and
 * tank, the live rotation, Shatter (stun/bind, rift behind the player, dodge under the centre), Jumping Slam (7x7, stun/bind,
 * root strikes, 50 % damage taken, three jumps), Lightning Strike walls, phase transitions with invulnerability and heals,
 * time-thread echoes, Warp Time, normal phase 4 Fury, the kill with three piles and shared KC, the re-armed colosseum,
 * hard-mode tears (Close, 15,000 LP, energy) and hard phase 4 (echoes, per-viewer clones, Enter time thread, sync, Fury).
 */
public final class Native950BKerapacAcceptance {
    static int checks;
    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); System.out.println("ok " + checks + " " + why); }
    static final String KEY = "kerapac";
    /** Wiki Defence: typed damage is reduced 0.1% per Defence level (99 -> 9.9%), applied by the framework's damage chain. */
    static final double DEF99 = 1 - 0.099;

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.3));
            Native950World world = Native950World.getInstance();
            world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-kerapac-acceptance-"));
            world.execute(() -> { run(world, store); return null; }).get(900, TimeUnit.SECONDS);
            System.out.println("PASS Native950BKerapacAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void heal(Player... ps) { for (Player p : ps) { p.setHitpoints(p.getMaxHitpoints()); p.getPrayer().closeAllPrayers(); } }
    static void safe(int n, Player... ps) { for (int i = 0; i < n; i++) { heal(ps); tick(1); } }
    static boolean until(java.util.function.BooleanSupplier done, int cap, Player... ps) { for (int i = 0; i < cap && !done.getAsBoolean(); i++) { heal(ps); tick(1); } return done.getAsBoolean(); }
    /** Stops Kerapac starting anything new so one mechanic can be driven directly. */
    static void hold(Native950BKerapacEncounter e) { e.fight.setNextAttack(10000); e.busyUntil = Long.MAX_VALUE; }
    static void reply(Native950BossSeamAcceptance.Client a, int component) {
        io.netty.buffer.ByteBuf b = io.netty.buffer.Unpooled.buffer(6); b.writeInt((1188 << 16) | component); b.writeByte(255); b.writeByte(127); a.send(101, b);
    }
    static Native950BKerapacEncounter encounter(Native950BKerapac m, Player p) { return m.encounter(p); }
    static WorldTile tile(Native950BKerapacEncounter e, int x, int y) { return e.real(x, y); }
    static int lost(Player p, int before) { return (before - p.getHitpoints()) * 10; }
    static int floorItems(Player owner, int id, WorldTile around) {
        int n = 0;
        for (FloorItem f : World.getRegion(around.getRegionId(), true).getGroundItemsSafe())
            if (f.getId() == id && owner.getUsername().equals(f.getOwner()) && f.getTile().withinDistance(around, 12)) n++;
        return n;
    }

    static void run(Native950World world, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        Native950BKerapac m = (Native950BKerapac) Native950BossRegistry.module(KEY);
        check(m != null, "Kerapac module registered " + Native950BossRegistry.failures());
        m.verifyCacheBindings();
        check(true, "cache pins, profiles, presentation, entrance and landing verified");
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        world.addAuthoredNpc(bank, null, 0);
        Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(world, "kerapaca", 1, new int[]{13, 27, 31, 47}, Native950BKerapac.OUTSIDE, content, store, bank);
        Native950BossSeamAcceptance.Client b = new Native950BossSeamAcceptance.Client(world, "kerapacb", 2, new int[]{19, 29, 37, 41}, Native950BKerapac.OUTSIDE, content, store, bank);
        for (Player p : Arrays.asList(a.player, b.player)) {
            for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(p, skill, 99);
            p.getCombatDefinitions().setAutoRetaliate(false);
            p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON, new com.rs.game.item.Item(861)); // magic shortbow (defensive abilities need a weapon)
            p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_ARROWS, new com.rs.game.item.Item(882, 10000));
            p.getAppearence().generateAppearenceData();
        }
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        try {
            normalMode(world, m, a, b);
            hardMode(world, m, a, b);
            check(Native950BossHooks.failures().isEmpty(), "no isolated boss hook failures " + Native950BossHooks.failures());
            a.healthy("Kerapac");
            b.healthy("Kerapac");
        } finally {
            world.releaseForTest(a.session); a.released = true;
            world.releaseForTest(b.session); b.released = true;
        }
    }

    static Native950BKerapacEncounter enter(Native950BKerapac m, Native950BossSeamAcceptance.Client a, Native950BossSeamAcceptance.Client b, boolean hard) {
        WorldObject gate = Native950BossSeamAcceptance.objectAt(Native950BKerapac.GATEWAY, Native950BKerapac.GATEWAY_TILE);
        check(gate != null && "Enter".equals(gate.getDefinitions().options[0]) && "Join instance".equals(gate.getDefinitions().options[1]), "Colosseum gateway 120046 at 1664,1307 with its cache options");
        a.object(gate, 1, Native950BKerapac.GATEWAY);
        safe(3, a.player, b.player);
        Native950BossInstanceWindowAcceptance.awaitWindow(a);
        check(Native950BossInstanceWindow.isOpen(a.player), "Enter opens the 1591 instance window");
        if (hard) Native950BossInstanceWindowAcceptance.press(a, 4);
        Native950BossInstanceWindowAcceptance.startOpen(a);
        safe(3, a.player, b.player);
        Native950BossInstances.Session s = Native950BossInstances.of(a.player);
        check(s != null && KEY.equals(s.key()) && s.settings().hardMode == hard, "encrypted Enter creates a " + (hard ? "hard" : "normal") + " colosseum instance");
        check(a.player.matches(s.instance().tileOf(Native950BKerapac.ARRIVAL)), "arrival beside the Exit gate");
        Native950BKerapacEncounter e = encounter(m, a.player);
        check(e != null && e.phase == 0 && e.flyer != null && e.flyer.getId() == 28068 && e.npc == null, "Kerapac waits over the drain (28068)");
        b.object(gate, 2, Native950BKerapac.GATEWAY);
        safe(2, a.player, b.player);
        b.text("kerapaca");
        safe(4, a.player, b.player);
        check(Native950BossInstances.of(b.player) == s, "encrypted Join instance by name admits the second player");
        return e;
    }

    static void begin(Native950BKerapacEncounter e, Native950BossSeamAcceptance.Client a, Native950BossSeamAcceptance.Client b, int lp) {
        a.move(tile(e, 356, 159));
        b.move(tile(e, 344, 165));
        safe(2, a.player, b.player);
        check(e.phase == 0 && e.npc == null, "nothing happens away from the drain");
        a.clearSaid();
        a.move(tile(e, 350, 156));
        safe(1, a.player, b.player);
        check(e.tank == a.player && a.said("No... Always you... Can't you just let it be, World Guardian?"), "the first player at the drain becomes the tank and Kerapac speaks");
        safe(3, a.player, b.player);
        check(e.npc != null && e.npc.getId() == 28069 && e.phase == 1 && e.fight.lifePoints() == lp, "Kerapac 28069 leaps down with " + lp + " LP (" + (e.fight == null ? -1 : e.fight.lifePoints()) + ")");
        check(e.npc.getSize() == 3 && e.sw()[0] == 349 && e.sw()[1] == 158, "3x3 body on the landing zone");
    }

    static void normalMode(Native950World world, Native950BKerapac m, Native950BossSeamAcceptance.Client a, Native950BossSeamAcceptance.Client b) {
        Native950BKerapacEncounter e = enter(m, a, b, false);
        begin(e, a, b, 200000);
        // live rotation: three autos then Shatter
        until(() -> "Shatter".equals(e.lastSpecial), 30, a.player, b.player);
        check("Shatter".equals(e.lastSpecial) && e.stepIndex == 4, "the live rotation reaches Shatter after three auto-attacks (step " + e.stepIndex + ")");
        safe(16, a.player, b.player);
        hold(e);

        // Shatter: a east of him, b directly under the centre
        int[] sw = e.sw();
        a.move(tile(e, sw[0] + 4, sw[1] + 1));
        b.move(tile(e, sw[0] + 1, sw[1] + 1));
        heal(a.player, b.player);
        a.clearSaid();
        e.shatter();
        hold(e);
        a.drain();
        // BOSSAUTH fronts: the chat line carries the transcript colours (speaker #DEC510, line #99FF99)
        check(a.said("<col=dec510>Kerapac:</col> <col=99ff99>I'll tear right through you.</col>"), "Shatter shout");
        tick(A_t("Shatter"));
        check(Native950BossStatus.walkRefusal(a.player) != null, "Shatter stuns/binds the player (1.8 s)");
        check(Native950BossStatus.walkRefusal(b.player) == null, "standing under Kerapac's centre dodges the stun");
        check(e.tears.size() == 1 && e.tears.get(0).npc.getId() == 28072 && !e.tears.get(0).fighter, "one rift behind the player only; none for the dodger (normal mode tear is not a combat NPC)");
        int[] tear = e.src(e.tears.get(0).npc);
        check(tear[0] > sw[0] + 4, "the rift is behind the player");
        tick(3);
        check(Native950BossStatus.walkRefusal(a.player) == null, "the stun lasts 3 ticks");
        int before = a.player.getHitpoints();
        tick(A.constant("riftPulseTicks") * A.constant("riftPulses"));
        check(lost(a.player, before) >= 2 * 400, "rift energy pulses hit the player standing on the rift's path (" + lost(a.player, before) + " LP)");
        check(e.tears.isEmpty(), "the normal-mode rift closes after its five pulses");
        check(e.current.shatterAt != null && e.current.shatterTear != null, "the Shatter pattern is recorded for the echoes");

        // Jumping Slam
        heal(a.player, b.player);
        a.move(tile(e, 343, 153));
        b.move(tile(e, 357, 165));
        a.clearSaid();
        e.startSlams();
        a.drain();
        check(a.said("<col=dec510>Kerapac:</col> <col=99ff99>You will break beneath me.</col>") || a.said("<col=dec510>Kerapac:</col> <col=99ff99>I will put you in your place.</col>"), "Jumping Slam shout");
        tick(A_t("Jumping Slam"));
        check(Native950BossStatus.walkRefusal(a.player) != null && a.said("You've been stunned!"), "the slam stuns and binds the tank walk=" + Native950BossStatus.walkRefusal(a.player) + " said=" + a.messages() + " rooted=" + e.rooted + " slam=" + e.slam + " a=" + e.src(a.player)[0] + "," + e.src(a.player)[1] + " hp=" + a.player.getHitpoints());
        check(Native950BossStatus.walkRefusal(b.player) == null, "players more than 2 spaces away are untouched");
        check(e.rooted && e.slam == 1, "the first slam roots him");
        tick(1);
        int[] landed = e.sw();
        check(landed[0] == 342 && landed[1] == 152, "he dives onto the tank (" + landed[0] + "," + landed[1] + ")");
        heal(a.player);
        before = a.player.getHitpoints();
        tick(1);
        check(Math.abs(lost(a.player, before) - 1500 * DEF99) <= 10, "rooted strike 1,500 melee less the 9.9% Defence-99 reduction (" + lost(a.player, before) + ")");
        before = a.player.getHitpoints();
        tick(2);
        check(Math.abs(lost(a.player, before) - 1650 * DEF99) <= 10, "rooted strikes intensify (" + lost(a.player, before) + ")");
        int lp = e.fight.lifePoints();
        world.nativeCombat().abilityHit(a.player, e.npc, 1000, false, Hit.HitLook.MAGIC_DAMAGE, 2);
        check(lp - e.fight.lifePoints() == 5000, "while rooted he takes 50% less damage (" + (lp - e.fight.lifePoints()) + ")");
        safe(4, a.player, b.player);
        check(e.rooted && e.slam == 1, "stalling in melee keeps him rooted");
        a.move(tile(e, 357, 153));
        check(until(() -> e.slam == 2, 6, a.player, b.player) && !e.rooted, "leaving the root radius makes him jump again");
        check(until(() -> e.rooted, A_t("Jumping Slam") + 2, a.player, b.player) && e.slam == 2 && e.current.slams.get(1)[0] == 356 && e.current.slams.get(1)[1] == 152, "the second slam lands on the tank and roots again " + e.describe() + " slams=" + (e.current.slams.size() > 1 ? Arrays.toString(e.current.slams.get(1)) : "-") + " tank=" + (e.tank == null ? null : e.tank.getUsername()) + " a=" + Arrays.toString(e.src(a.player)));
        a.move(tile(e, 343, 165));
        check(until(() -> e.slam == 0, A_t("Jumping Slam") + 8, a.player, b.player), "the third slam lands " + e.describe() + " failures=" + Native950BossHooks.failures() + " timers=" + e.battle.timers().size() + " sw=" + Arrays.toString(e.sw()) + " a=" + Arrays.toString(e.src(a.player)) + " b=" + Arrays.toString(e.src(b.player)) + " hits=" + e.rootHits + " next=" + e.nextRootHit + " now=" + e.now() + " until=" + e.rootUntil);
        check(!e.rooted && e.current.slams.size() == 3, "the third slam does not root and the rotation resumes (" + e.current.slams.size() + ")");
        hold(e);

        // Lightning Strike
        heal(a.player, b.player);
        e.lightning();
        hold(e);
        tick(A_t("Lightning Strike"));
        check(e.walls.size() == 1, "phase 1 Lightning Strike: one wall");
        int side = e.walls.get(0).side;
        int adv = 1;
        int[] in = side == 0 ? new int[]{350, 177 - adv} : side == 1 ? new int[]{366 - adv, 159} : side == 2 ? new int[]{350, 142 + adv} : new int[]{334 + adv, 159};
        a.move(tile(e, in[0], in[1]));
        int[] away = side == 0 ? new int[]{350, 145} : side == 1 ? new int[]{337, 159} : side == 2 ? new int[]{350, 174} : new int[]{363, 159};
        b.move(tile(e, away[0], away[1]));
        // position both before the wall's next step
        e.walls.clear();
        e.walls.add(new Native950BKerapacEncounter.Wall(side, e.now()));
        heal(a.player, b.player);
        int ab = a.player.getHitpoints(), bb = b.player.getHitpoints();
        tick(1);
        check(lost(a.player, ab) >= 2000 && lost(a.player, ab) <= 4000, "the lightning wall hits 2,000-4,000 soft typeless (" + lost(a.player, ab) + ")");
        check(lost(b.player, bb) == 0, "outside the wall no damage");
        e.walls.clear();

        // Anticipation and Devotion against Jumping Slam (Strategies "Jumping Slam"; Transcript:Nodon Front)
        hold(e);
        a.move(tile(e, 345, 150));
        b.move(tile(e, 357, 170));
        Native950DefensiveAcceptance.ready(a.player);
        a.clearSaid();
        Native950DefensiveAcceptance.cast(a, "anticipation");
        tick(3);
        Native950AbilityUnlocks.grant(a.player, "devotion");
        Native950Abilities.setAdrenaline(a.player, 1000);
        Native950DefensiveAcceptance.cast(a, "devotion");
        check(Native950Abilities.stunImmune(a.player) && Native950DefensiveAbilities.effectRemaining(a.player, 14) > 0, "Anticipation and Devotion cast through the action bar stunImmune=" + Native950Abilities.stunImmune(a.player) + " dev=" + Native950DefensiveAbilities.effectRemaining(a.player, 14) + " said=" + a.messages());
        a.clearSaid();
        e.startSlams();
        tick(A_t("Jumping Slam"));
        check(a.said("<col=dec510>Kerapac:</col> <col=99ff99>Your godly devotion won't save you here, " + a.player.getDisplayName() + ".</col>") && Native950DefensiveAbilities.effectRemaining(a.player, 14) == 0, "Kerapac strips Devotion with his line");
        check(a.said("The force of the impact knocks off your anti-stun effects.") && Native950BossStatus.eatRefusal(a.player) == null && !Native950Abilities.stunImmune(a.player), "anti-stun blocks the slam stun and is knocked off");
        a.move(tile(e, 357, 153));
        check(until(() -> e.slam == 2 && e.rooted, 20, a.player, b.player), "second slam of the sequence");
        a.move(tile(e, 343, 165));
        check(until(() -> e.slam == 0, 20, a.player, b.player), "the slam sequence completes");
        hold(e);

        // phase 1 -> 2
        e.busyUntil = 0;
        e.fight.setNextAttack(10000);
        e.npc.setHitpoints(5100);
        world.nativeCombat().abilityHit(a.player, e.npc, 500, false, Hit.HitLook.MAGIC_DAMAGE, 2);
        check(e.transition && e.fight.lifePoints() == 50000, "he stops at exactly 50,000 (" + e.fight.lifePoints() + ")");
        tick(1);
        check(e.fight.invulnerable(), "and becomes invulnerable for the transition");
        check(world.nativeCombat().abilityHit(b.player, e.npc, 500, false, Hit.HitLook.MAGIC_DAMAGE, 2) == 0, "players deal 0 damage during the transition");
        a.clearSaid();
        safe(e.transitionTicks() + 1, a.player, b.player);
        check(e.phase == 2 && e.fight.lifePoints() == 200000 && !e.fight.invulnerable(), "phase 2 at 200,000 LP");
        check(a.said("Use Warp Time to create a snapshot in time") && a.said("The time threads have split!"), "phase 2 messages");
        check(e.patterns.size() == 1, "phase 1's pattern is kept for its echo");
        // echo replays the Shatter
        hold(e);
        e.shatter();
        hold(e);
        check(e.echoes.size() == 1 && e.echoes.get(0).getId() == 28070, "phase 2 Shatter brings one Echo of Kerapac");
        safe(A_t("Shatter") + 1, a.player, b.player);
        check(e.echoes.isEmpty(), "the Shatter echo disappears after assisting");
        safe(12, a.player, b.player);

        // Warp Time
        heal(a.player);
        WorldTile at = new WorldTile(a.player);
        int hp = a.player.getHitpoints();
        check(e.warpTime(a.player) == null, "Warp Time snapshot from phase 2");
        a.player.setHitpoints(100);
        a.move(tile(e, 345, 150));
        tick(A.constant("warpTicks"));
        check(a.player.getHitpoints() == hp, "after 10 seconds life points are restored");
        tick(1);
        check(a.player.matches(at), "and the player is back on the snapshot tile");
        check(e.warpTime(a.player) != null, "Warp Time has a 30 second cooldown");

        // phase 2 -> 3 -> 4
        e.npc.setHitpoints(5001);
        world.nativeCombat().abilityHit(a.player, e.npc, 500, false, Hit.HitLook.MAGIC_DAMAGE, 2);
        safe(e.transitionTicks() + 1, a.player, b.player);
        check(e.phase == 3 && e.patterns.size() == 2, "phase 3");
        hold(e);
        e.shatter();
        hold(e);
        check(e.echoes.size() == 2, "phase 3 Shatter brings two echoes");
        safe(A_t("Shatter") + 12, a.player, b.player);
        e.npc.setHitpoints(5001);
        a.clearSaid();
        world.nativeCombat().abilityHit(a.player, e.npc, 500, false, Hit.HitLook.MAGIC_DAMAGE, 2);
        safe(e.transitionTicks(), a.player, b.player);
        check(e.phase == 4 && e.fight.lifePoints() == 75000 && e.fury == 25 && a.said("Kerapac becomes enraged!"), "normal phase 4: heals to 75,000 with 25 Fury " + e.describe());
        safe(2, a.player, b.player);
        check(e.fury == 35, "each auto-attack adds 10 Fury (" + e.fury + ")");
        Native950BossAttack auto = e.autoAttack();
        check(auto.maxLifePoints() == Native950BKerapacMechanics.furyDamage(1368, 35) && Math.abs(auto.prayer() - 0.5 * (1 - 35 * 0.0025)) < 1e-9, "Fury raises damage 1% and lowers prayer 0.25% per stack");

        // kill: both players damage him; the top damager gets the duo's leftover pile
        hold(e);
        int kcA = Native950BossKillCount.kills(a.player, KEY), kcB = Native950BossKillCount.kills(b.player, KEY);
        e.npc.setHitpoints(3000);
        world.nativeCombat().abilityHit(b.player, e.npc, 500, false, Hit.HitLook.MAGIC_DAMAGE, 2);
        WorldTile corpse = new WorldTile(e.npc);
        world.nativeCombat().abilityHit(a.player, e.npc, 5000, false, Hit.HitLook.MAGIC_DAMAGE, 2);
        check(e.npc.isDead() && e.complete, "phase 4 ends at 0: Kerapac is defeated");
        for(Player p:new Player[]{a.player,b.player}){
            check(Native950Achievements.complete(p,2998)==!e.achievementLightning.contains(p),"Lightning challenge follows each player's actual hit history");
            check(Native950Achievements.complete(p,3001)==!e.achievementWarp.contains(p),"Warp Time challenge follows successful ability use");
            check(!Native950Achievements.complete(p,2999)&&!Native950Achievements.complete(p,3000)&&!Native950Achievements.complete(p,3049),"Normal Kerapac cannot grant hard-mode challenges");
        }
        safe(3, a.player, b.player);
        check(Native950BossKillCount.kills(a.player, KEY) == kcA + 1 && Native950BossKillCount.kills(b.player, KEY) == kcB + 1, "one kill count for each damaging player");
        check(floorItems(a.player, 51805, corpse) == 2 && floorItems(b.player, 51805, corpse) == 1, "three piles: two for the top damager, one for the other duo player");
        Native950BossInstances.Session s = Native950BossInstances.of(a.player);
        safe(A.constant("rearmTicks") + 2, a.player, b.player);
        Native950BKerapacEncounter again = encounter(m, a.player);
        check(again != null && again != e && again.phase == 0 && again.flyer != null, "the colosseum re-arms for another attempt");
        check(m.graveTile(a.player) != null && m.graveTile(a.player).matches(Native950BKerapac.OUTSIDE), "grave outside the colosseum");

        // Kerry: Kerapac's mask piece "Inspect" unlocks the pet (per-pile roll pinned in JUnit)
        a.give(Native950BKerapacRewards.MASK, 1);
        safe(1, a.player, b.player);
        a.itemOption(a.slot(Native950BKerapacRewards.MASK), 1);
        safe(2, a.player, b.player);
        check(Native950BossPets.owned(a.player, Native950BKerapacRewards.KERRY_STRUCT) && a.amount(Native950BKerapacRewards.MASK) == 0, "Inspecting Kerapac's mask piece unlocks Kerry");
        check(Native950BossRecords.collected(a.player, 51861) == 1, "Kerry enters the Kerapac collection log");

        // Exit gate
        WorldObject exit = Native950BossSeamAcceptance.objectAt(Native950BKerapac.EXIT_GATE, s.instance().tileOf(Native950BKerapac.EXIT_GATE_TILE));
        check(exit != null, "the copied Exit gate");
        for (Native950BossSeamAcceptance.Client c : Arrays.asList(a, b)) {
            c.move(s.instance().tileOf(Native950BKerapac.ARRIVAL));
            safe(1, a.player, b.player);
            c.object(exit, 1, Native950BKerapac.EXIT_GATE);
            safe(6, a.player, b.player);
            check(c.player.matches(Native950BKerapac.OUTSIDE) && Native950BossInstances.of(c.player) == null, c.name + " leaves through the Exit gate at=" + new WorldTile(c.player) + " session=" + Native950BossInstances.of(c.player) + " said=" + c.messages());
        }
    }

    static void hardMode(Native950World world, Native950BKerapac m, Native950BossSeamAcceptance.Client a, Native950BossSeamAcceptance.Client b) {
        Native950BKerapacEncounter e = enter(m, a, b, true);
        check(e.hard, "hard-mode battle");
        begin(e, a, b, 450000);
        hold(e);
        int[] sw = e.sw();
        a.move(tile(e, sw[0] + 4, sw[1] + 1));
        b.move(tile(e, sw[0] + 1, sw[1] + 1));
        e.shatter();
        hold(e);
        safe(A_t("Shatter") + A.constant("riftPulseTicks") * A.constant("riftPulses") + 1, a.player, b.player);
        check(e.tears.size() == 1 && e.tears.get(0).fighter && e.battle.fight(e.tears.get(0).npc).lifePoints() == 15000, "hard-mode tears persist as 15,000 LP NPCs");
        NPC tear = e.tears.get(0).npc;
        heal(a.player, b.player);
        int ab = a.player.getHitpoints(), bb = b.player.getHitpoints();
        tick(A.constant("tearCadenceTicks"));
        check(lost(a.player, ab) > 0 && lost(b.player, bb) > 0 && lost(a.player, ab) <= 500, "while a tear is open every player takes up to 500 soft typeless (" + lost(a.player, ab) + ")");
        a.move(tile(e, e.src(tear)[0] - 1, e.src(tear)[1]));
        safe(1, a.player, b.player);
        a.npc(tear, 2);
        safe(2, a.player, b.player);
        check(world.nativeCombat().engagedTarget(a.player) == tear, "encrypted Close engages the tear");
        world.nativeCombat().stop(a.player);
        world.nativeCombat().abilityHit(a.player, tear, 2000, false, Hit.HitLook.MAGIC_DAMAGE, 2);
        safe(2, a.player, b.player);
        check(e.tears.isEmpty(), "a closed tear is gone");

        // phase 1 slams (recorded), then the hard-mode personal echo for the non-target player in phase 2
        hold(e);
        a.move(tile(e, 343, 153));
        b.move(tile(e, 357, 170));
        e.startSlams();
        check(until(() -> e.rooted, 8, a.player, b.player), "hard phase 1 slam roots");
        a.move(tile(e, 357, 153));
        check(until(() -> e.slam == 2 && e.rooted, 20, a.player, b.player), "hard phase 1 second slam");
        a.move(tile(e, 343, 165));
        check(until(() -> e.slam == 0, 20, a.player, b.player), "hard phase 1 slams complete");
        hold(e);
        e.npc.setHitpoints(5001);
        world.nativeCombat().abilityHit(a.player, e.npc, 500, false, Hit.HitLook.MAGIC_DAMAGE, 2);
        safe(e.transitionTicks() + 1, a.player, b.player);
        check(e.phase == 2 && e.patterns.size() == 1 && e.patterns.get(0).slams.size() == 3, "hard phase 2 with phase 1's slams recorded");
        hold(e);
        a.move(tile(e, 343, 153));
        b.move(tile(e, 357, 170));
        safe(1, a.player, b.player);
        int before = e.echoes.size();
        e.startSlams();
        check(e.echoes.size() >= before + 2, "an echo replays the slams and a personal echo hunts the non-target player (" + e.echoes.size() + ")");
        tick(A_t("Jumping Slam") + 1);
        check(Native950BossStatus.walkRefusal(b.player) != null, "the personal echo's slam stuns the non-target player");
        a.move(tile(e, 357, 153));
        until(() -> e.slam == 2 && e.rooted, 20, a.player, b.player);
        a.move(tile(e, 343, 165));
        check(until(() -> e.slam == 0, 20, a.player, b.player), "hard phase 2 slams complete");
        safe(12, a.player, b.player);

        for (int phase = 2; phase <= 3; phase++) {
            hold(e);
            e.npc.setHitpoints(5001);
            world.nativeCombat().abilityHit(a.player, e.npc, 500, false, Hit.HitLook.MAGIC_DAMAGE, 2);
            safe(e.transitionTicks() + 1, a.player, b.player);
            if (phase < 3) check(e.phase == phase + 1 && e.fight.lifePoints() == 450000, "hard phase " + (phase + 1) + " at 450,000");
        }
        check(e.phase == 4 && e.fight.lifePoints() == 200000 && e.threads != null, "hard phase 4 heals to 200,000 and fractures time");
        check(e.sw()[0] == Native950BKerapacEncounter.EAST_EDGE[0], "Kerapac flies to the eastern edge");
        Native950BKerapacTimeThreads t = e.threads;
        check(t.clones.size() == 6, "three player clones for each of the two players");
        check(world.nativeCombat().abilityHit(a.player, e.npc, 500, false, Hit.HitLook.MAGIC_DAMAGE, 2) == 0, "Kerapac is invulnerable until the echoes are restrained");
        Native950BKerapacTimeThreads.Clone aNorth = null, bSouth = null;
        for (Native950BKerapacTimeThreads.Clone c : t.clones) { if (c.owner == a.player && c.index == 0) aNorth = c; if (c.owner == b.player && c.index == 2) bSouth = c; }
        check(m.visible(a.player, aNorth.npc) && !m.visible(b.player, aNorth.npc), "a player's clones are visible only to that player");
        NPC echo0 = t.echoes[0].fight.npc();
        int elp = t.echoes[0].fight.lifePoints();
        world.nativeCombat().abilityHit(a.player, echo0, 1000, false, Hit.HitLook.MAGIC_DAMAGE, 2);
        check(elp - t.echoes[0].fight.lifePoints() == 1000, "echoes take massively reduced damage until the player jumps into a clone");
        a.move(new WorldTile(aNorth.npc.getX() + 1, aNorth.npc.getY(), 0));
        a.player.setHitpoints(700);
        a.npc(aNorth.npc, 1);
        tick(2);
        check(t.synced(a.player) && aNorth.npc.getHitpoints() == 700, "Enter time thread swaps life points with the clone (clone " + aNorth.npc.getHitpoints() + ")");
        check(a.player.withinDistance(aNorth.npc, 1), "the player snaps to the clone");
        elp = t.echoes[0].fight.lifePoints();
        world.nativeCombat().abilityHit(a.player, echo0, 1000, false, Hit.HitLook.MAGIC_DAMAGE, 2);
        check(elp - t.echoes[0].fight.lifePoints() == 10000, "in sync the echo takes full damage");
        int fury = e.fury;
        t.echoes[2].fight.damageNpc(bSouth.npc, 100000, Hit.HitLook.CRITICAL_DAMAGE);
        safe(1, a.player, b.player);
        check(e.fury == fury + 25 && t.echoes[0].fury == 25, "a dead clone gives Kerapac and the echoes 25 Fury");
        for (int i = 0; i < 3; i++) {
            NPC echo = t.echoes[i].fight.npc();
            echo.setHitpoints(10);
            world.nativeCombat().abilityHit(a.player, echo, 1000, false, Hit.HitLook.MAGIC_DAMAGE, 2);
            safe(1, a.player, b.player);
            check(t.echoes[i].restrained && t.restrained == i + 1, "echo " + i + " restrained");
        }
        check(e.fury == fury + 25 + 150 + 25 && !e.fight.invulnerable(), "restraining the echoes adds 50 each and 25 at the end; Kerapac is attackable (" + e.fury + ")");
        check(e.warpTime(a.player)==null&&e.achievementWarp.contains(a.player),"Successful hard-mode Warp Time disqualifies only its user");
        int hkc = Native950BossKillCount.hardModeKills(a.player, KEY);
        hold(e);
        e.npc.setHitpoints(100);
        check(world.nativeCombat().abilityHit(b.player,e.npc,10,false,Hit.HitLook.MAGIC_DAMAGE,2)>0,"Second player earns hard-mode reward eligibility through actual damage");
        world.nativeCombat().abilityHit(a.player, e.npc, 5000, false, Hit.HitLook.MAGIC_DAMAGE, 2);
        safe(3, a.player, b.player);
        check(e.complete && Native950BossKillCount.hardModeKills(a.player, KEY) == hkc + 1, "hard-mode kill count");
        check(Native950Achievements.complete(a.player,3000)==!e.achievementThread.contains(a.player),"Hard Kerapac remembers entered time threads through clone cleanup");
        check(Native950Achievements.complete(a.player,2999)==!e.achievementLightning.contains(a.player),"Hard Kerapac's lightning challenge uses this encounter's history");
        for(Player p:Arrays.asList(a.player,b.player)){
            Native950Achievements.refresh(p);
            check(Native950Achievements.complete(p,3049)==!e.achievementWarp.contains(p),"Hard no-Warp achievement uses this attempt's successful activations");
            check(Native950Achievements.complete(p,3000)==!e.achievementThread.contains(p),"Hard time-thread challenge is personal to each participant");
            Native950FeatureState.capture(p).commit(p);Native950Achievements.refresh(p);
            check(Native950Achievements.complete(p,3049)==!e.achievementWarp.contains(p),"Hard no-Warp achievement survives save codec");
        }
        check(t.clones.isEmpty(), "echoes and clones are cleared after the kill");
    }

    static int A_t(String attack) { return A.telegraphTicks(attack); }
    static final Native950BossAttacks A = Native950BKerapacMechanics.A;
}
