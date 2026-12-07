package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * BOSSES10 rasial: encrypted Kharen ferry and Chamber doorway choice, the solo instance, every phase and mechanic of
 * Rasial, the First Necromancer, the kill and its rewards, exit/rejoin/reset. On master the module is absent (and this
 * program does not compile), so every scenario fails. Integrated with Hermod (int-um): the Hermod module owns Kharen and
 * the shared Chamber doorway, so the ferry is Hermod's, Enter asks "Hermod, the Spirit of War / Rasial, the First
 * Necromancer" and Rejoin last instance returns to Rasial because Rasial was entered last.
 */
public final class Native950BRasialAcceptance {
    private static int checks;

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
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-rasial-"));
            w.execute(() -> { run(w, store); return null; }).get(900, TimeUnit.SECONDS);
            System.out.println("PASS Native950BRasialAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) {
            System.out.println("FAIL after " + checks);
            t.printStackTrace();
            System.exit(1);
        }
    }

    private static void run(Native950World w, Native950SaveStore store) throws Exception {
        // Rasial's own draws: .9 picks Dive from the "near" pool (Spectral Scythe 1 : Dive 3) and rolls high damage
        Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.9));
        Native950BRasial m = (Native950BRasial) Native950BossRegistry.module("rasial");
        check(m != null, "Rasial module registered " + Native950BossRegistry.failures());
        m.verifyCacheBindings();
        Native950BossDropTables.verify("rasial");
        Native950BossPets.verify();
        check(Native950BossAttacks.load("rasial").names().size() == 13, "13 cited attacks");
        check(Native950BossProfiles.profile("rasial", 30165).hp == 80000, "800,000 LP Rasial");

        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC banker = NPC.createNative950Diagnostic(394, new WorldTile(3217, 3257, 0));
        w.addAuthoredNpc(banker, null, 0);
        WorldTile start = Native950BossSeamAcceptance.nearestFree(new WorldTile(1081, 1808, 1));
        Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(w, "rasialtest", 1, new int[]{41, 7, 13, 29}, start, content, store, banker);
        prepare(a.player);
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        try {
            healed(a, 3);
            // ---- Kharen ferries the player up to the citadel
            NPC kharen = null;
            for (NPC n : World.getNPCs()) if (n != null && n.getId() == 30170 && n.getX() == 1080 && n.getY() == 1810 && n.getPlane() == 1) kharen = n;
            check(kharen != null, "Kharen placed in Um at 1080,1810,1");
            check(Native950BRasial.hermod() != null, "the Hermod module is registered and owns the shared doorway and Kharen");
            check(!m.handlesNpc(a.player, kharen, 3) && Native950BRasial.hermod().handlesNpc(a.player, kharen, 3), "Kharen's Travel is Hermod's ferry, not claimed twice");
            a.npc(kharen, 3);
            healed(a, 8);
            check(same(a.player, Native950BRasial.LANDING), "Kharen Travel lands at the citadel gondola " + a.player);
            healed(a, 2);
            NPC citadelKharen = null;
            for (NPC n : World.getNPCs()) if (n != null && n.getId() == 30170 && !n.hasFinished() && n.getPlane() == 1 && Utils.getDistance(n, a.player) <= 6) citadelKharen = n;
            check(citadelKharen != null, "Kharen waits at the citadel gondola for the return trip");

            // ---- the shared Chamber doorway: a choice, then Rasial's solo instance
            a.move(Native950BRasial.OUTSIDE);
            WorldObject door = Native950BossSeamAcceptance.objectAt(127142, Native950BRasial.DOOR);
            check(door != null, "cache Chamber doorway 127142 at 861,1745,1");
            check(!m.acceptsObject(a.player, door, 1) && !m.acceptsObject(a.player, door, 2) && !m.acceptsObject(a.player, door, 3)
                && Native950BRasial.hermod().acceptsObject(a.player, door, 1), "the outside doorway is claimed once (Hermod's), Rasial only answers forwards");
            a.object(door, 1, 127142);
            healed(a, 4);
            chooseRasial(a);
            Native950BossInstances.Session s = Native950BossInstances.of(a.player);
            check(s != null && "rasial".equals(s.key()), "choosing Rasial starts the solo instance");
            check(same(a.player, s.instance().tileOf(Native950BRasial.ARRIVAL)), "arrival just inside the doorway");
            Native950BRasialEncounter e = m.encounter(a.player);
            check(e != null && e.f != null && e.f.npc().getId() == 30165 && e.f.maxLifePoints() == 800000, "Rasial 30165 at 800,000 LP");
            check(same(e.f.npc(), s.instance().tileOf(Native950BRasial.HOME)), "Rasial in the centre of the chamber");
            check(Native950BossSeamAcceptance.objectAt(127143, s.instance().tileOf(Native950BRasial.DOOR)) != null, "exit doorway 127143 placed inside");
            NPC rasial = e.f.npc();

            // ---- necromancy only; reflected/indirect still hurts
            a.npc(rasial, 2);
            healed(a, 2);
            e.f.setNextAttack(1000);
            int lp = e.f.lifePoints();
            w.nativeCombat().abilityHit(a.player, rasial, 1000, false, Hit.HitLook.MELEE_DAMAGE, Native950CombatStyles.MELEE);
            healed(a, 2);
            check(e.f.lifePoints() == lp, "melee ability deals nothing (necromancy only) " + e.f.lifePoints());
            w.nativeCombat().abilityHit(a.player, rasial, 1000, false, Hit.HitLook.MAGIC_DAMAGE, Native950CombatStyles.NECROMANCY);
            healed(a, 2);
            check(e.f.lifePoints() == lp - 10000, "necromancy ability deals 10,000 " + e.f.lifePoints());
            w.nativeCombat().cancelAttack(a.player);

            // ---- phase 1 rotation: autos, Touch of Death -> Finger of Death, Death Spark, first conjure at 26 s
            e.f.setNextAttack(0);
            long clock0 = e.clock;
            healed(a, 24);
            check(e.clock - clock0 >= 23, "timeline clock advances while unstunned");
            check(e.fingers >= 1, "Touch of Death necrosis is spent by Finger of Death (Suffer at my hand!) " + e.describe());
            check(e.empowered >= 1, "seventh auto is Death Spark empowered " + e.describe());
            check(a.player.getTemporaryAttributtes().get("PrayerBlocked") instanceof Long, "Death Spark blocks overhead prayers");
            check(e.souls >= 1, "Soul Sap grants Residual Souls " + e.describe());
            long stunned = e.clock;
            Native950BossCombat.applyStatus(a.player, rasial, Native950BossFight.StatusKind.STUN, 5);
            healed(a, 4);
            check(e.clock == stunned, "timeline pauses while Rasial is stunned");
            healed(a, 3);
            e.clock = e.conjureAt;
            e.f.setNextAttack(0);
            healed(a, 2);
            check(e.conjures >= 1 && Native950BRasialEncounter.alive(e.minions) == 2, "Rise, my minions! two skeleton warriors " + e.describe());
            for (NPC n : e.minions) check(n.getId() == 30166 && n.getMaxHitpoints() == 780, "skeleton warrior 7,800 LP");

            // ---- dive when the player walks within two tiles; conjures follow
            int minions = e.minions.size();
            a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(rasial.getX() + 1, rasial.getY(), rasial.getPlane())));
            e.f.setNextAttack(0);
            healed(a, 2);
            check(e.dives == 1 && Utils.getDistance(rasial, a.player) >= 5, "Dive to a random area (Nowhere near) " + e.describe());
            e.f.setNextAttack(0);
            healed(a, 2);
            check(e.minions.size() == minions + 2, "Dive always followed by conjures " + e.describe());

            // ---- phase 2: obelisks, souls, Volley of Souls
            rasial.setHitpoints(70001);
            w.nativeCombat().abilityHit(a.player, rasial, 10, false, Hit.HitLook.MAGIC_DAMAGE, Native950CombatStyles.NECROMANCY);
            healed(a, 2);
            check(e.phase == 2 && Native950BRasialEncounter.alive(e.obelisks) == 2, "700,000: phase 2 and two soul obelisks " + e.describe());
            for (NPC o : e.obelisks) check(o.getMaxHitpoints() == 1200, "soul obelisk 12,000 LP");
            e.souls = 0;
            healed(a, Native950BRasialEncounter.OBELISK_CHARGE + 1);
            check(e.souls >= 2 || e.volleys > 0, "each full obelisk bar grants a Residual Soul " + e.describe());
            int volleys = e.volleys;
            e.souls = Native950BRasialEncounter.VOLLEY_SOULS;
            e.conjureAt = e.clock + 1000; e.shadowAt = e.clock + 1000;
            e.f.setNextAttack(0);
            healed(a, 1);
            check(e.volleys == volleys + 1 && e.souls == 0, "five souls: This is true power! Volley of Souls " + e.describe());
            a.player.setHitpoints(5000);
            e.f.setNextAttack(100);
            tick(Native950BRasialEncounter.A.telegraphTicks("Volley of Souls") + 1);
            check(5000 - a.player.getHitpoints() >= 5 * 207 - 5, "five souls land together (5 x 2,070 at the pinned roll) " + a.player.getHitpoints());
            healed(a, 1);
            NPC ob = e.obelisks.get(0);
            ob.setHitpoints(1);
            w.nativeCombat().abilityHit(a.player, ob, 10, false, Hit.HitLook.MAGIC_DAMAGE, Native950CombatStyles.NECROMANCY);
            healed(a, 3);
            check(Native950BRasialEncounter.alive(e.obelisks) == 1, "a destroyed obelisk is removed " + e.describe());
            healed(a, Native950BRasialEncounter.OBELISK_RETURN + 2);
            check(Native950BRasialEncounter.alive(e.obelisks) == 2, "the obelisk returns shortly after " + e.describe());

            // ---- Shadow Step: standing still is punished (stun, bind, overheads), moving three tiles avoids it
            WorldTile spot = Native950BossSeamAcceptance.nearestFree(s.instance().tileOf(new WorldTile(864, 1752, 1)));
            a.move(spot);
            e.clock = e.shadowAt;
            e.f.setNextAttack(0);
            healed(a, 1);
            check(e.shadowSteps == 1 && e.stepping, "Shadow Step pauses Rasial");
            healed(a, Native950BRasialEncounter.A.telegraphTicks("Shadow Step") + 1);
            check(e.shadowHits == 1 && Native950BossStatus.walkRefusal(a.player) != null, "standing still: stunned and bound " + e.describe());
            check(Utils.getDistance(rasial, spot) <= 1, "Rasial steps onto the player's previous position");
            healed(a, 6);
            spot = Native950BossSeamAcceptance.nearestFree(s.instance().tileOf(new WorldTile(858, 1750, 1)));
            a.move(spot);
            e.clock = e.shadowAt;
            e.f.setNextAttack(0);
            healed(a, 1);
            a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(spot.getX() + 5, spot.getY() + 4, spot.getPlane())));
            healed(a, Native950BRasialEncounter.A.telegraphTicks("Shadow Step") + 1);
            check(e.shadowSteps == 2 && e.shadowHits == 1, "moving three tiles away avoids the Shadow Step " + e.describe());

            // ---- phase 3: ghost wall at once; conjures add a putrid zombie
            a.move(Native950BossSeamAcceptance.nearestFree(s.instance().tileOf(new WorldTile(864, 1751, 1))));
            rasial.setHitpoints(40001);
            w.nativeCombat().abilityHit(a.player, rasial, 10, false, Hit.HitLook.MAGIC_DAMAGE, Native950CombatStyles.NECROMANCY);
            healed(a, 2);
            check(e.phase == 3 && e.ghostWalls == 1 && Native950BRasialEncounter.alive(e.ghosts) >= 5, "400,000: Join us....in death! ghost wall " + e.describe());
            healed(a, 5);
            check(e.ghostContact.containsKey(a.player), "standing still, the advancing ghosts hurt");
            healed(a, Native950BRasialEncounter.GHOST_LIFETIME + 2);
            check(Native950BRasialEncounter.alive(e.ghosts) == 0, "the ghosts fade after their advance");
            int zombies = count(e, 30167);
            e.conjure();
            healed(a, 2);
            check(count(e, 30167) == zombies + 1, "phase 3 conjures add a putrid zombie");
            int north = Native950BossSeamAcceptance.nearestFree(s.instance().tileOf(new WorldTile(864, 1773, 1))).getY();
            a.move(Native950BossSeamAcceptance.nearestFree(s.instance().tileOf(new WorldTile(864, 1773, 1))));
            e.clearAdds(false);
            e.f.teleport(s.instance().tileOf(Native950BRasial.HOME));
            e.ghostAt = e.conjureAt = e.shadowAt = e.clock + 1000;
            e.f.setNextAttack(100);
            healed(a, 2);
            int walls = e.ghostWalls;
            e.ghostContact.remove(a.player);
            e.ghostWall(a.player);
            healed(a, Native950BRasialEncounter.GHOST_LIFETIME + 2);
            check(e.ghostWalls == walls + 1 && !e.ghostContact.containsKey(a.player), "at the north edge the ghost wall never touches the player " + a.player + " rasial " + rasial + " " + e.describe());

            // ---- phase 4: minions die, Rasial takes the stage, stun immune, explosions on the player's tile
            a.move(Native950BossSeamAcceptance.nearestFree(s.instance().tileOf(new WorldTile(864, 1765, 1))));
            rasial.setHitpoints(20001);
            w.nativeCombat().abilityHit(a.player, rasial, 10, false, Hit.HitLook.MAGIC_DAMAGE, Native950CombatStyles.NECROMANCY);
            healed(a, 2);
            check(e.phase == 4 && Native950BRasialEncounter.alive(e.minions) == 0, "200,000: Ha! No more games! and the conjures die " + e.describe());
            check(same(rasial, s.instance().tileOf(Native950BRasial.PERCH)) && e.f.defences().stunImmune(), "Rasial on the stage, stun immune");
            check(Native950BRasialEncounter.alive(e.obelisks) == 2, "obelisks persist in the final phase");
            int souls = e.souls;
            healed(a, Native950BRasialEncounter.OBELISK_CHARGE + 1);
            check(e.souls == souls, "obelisks no longer grant souls in the final phase");
            e.f.setNextAttack(0);
            healed(a, 1);
            check(e.explosionCasts >= 1 && e.empowered > 0, "phase 4 autos carry Death Spark and necrotic explosions " + e.describe());
            a.player.setHitpoints(50000);
            tick(Native950BRasialEncounter.A.telegraphTicks("Necrotic explosion") + 1);
            check(a.player.getHitpoints() < 50000, "standing on the shadow is punished");
            healed(a, 1);

            // ---- the kill
            int kc = Native950BossKillCount.kills(a.player, "rasial");
            int ground = World.getRegion(rasial.getRegionId()).getGroundItemsSafe().size();
            rasial.setHitpoints(1);
            w.nativeCombat().abilityHit(a.player, rasial, 10, false, Hit.HitLook.MAGIC_DAMAGE, Native950CombatStyles.NECROMANCY);
            for (int i = 0; i < 12 && !e.dead; i++) healed(a, 1);
            healed(a, 8);
            check(e.dead && rasial.isDead() || rasial.hasFinished(), "Rasial defeated");
            check(Native950BossKillCount.kills(a.player, "rasial") == kc + 1, "kill count +1 (beasts struct 48464)");
            check(World.getRegion(rasial.getRegionId()).getGroundItemsSafe().size() > ground, "a common drop appears");
            check(Native950BRasialEncounter.alive(e.obelisks) == 0, "the obelisks go with him");

            // ---- exit, rejoin, a fresh encounter through Enter
            WorldObject exit = Native950BossSeamAcceptance.objectAt(127143, s.instance().tileOf(Native950BRasial.DOOR));
            check(exit != null, "exit doorway still inside");
            a.move(Native950BossSeamAcceptance.nearestFree(s.instance().tileOf(Native950BRasial.ARRIVAL)));
            a.object(exit, 1, 127143);
            healed(a, 4);
            check(Native950BossInstances.of(a.player) == null && same(a.player, Native950BRasial.OUTSIDE), "Exit returns to the antechamber");
            a.object(door, 3, 127142);
            healed(a, 4);
            check(Native950BossInstances.of(a.player) == s, "Rejoin last instance");
            a.move(Native950BossSeamAcceptance.nearestFree(s.instance().tileOf(Native950BRasial.ARRIVAL)));
            healed(a, 1);
            WorldObject inside = Native950BossSeamAcceptance.objectAt(127143, s.instance().tileOf(Native950BRasial.DOOR));
            if (inside == null) inside = Native950BossSeamAcceptance.objectAt(127142, s.instance().tileOf(Native950BRasial.DOOR));
            check(inside != null, "the doorway inside a finished instance is " + (inside == null ? "missing" : inside.getId()));
            check(m.acceptsObject(a.player, inside, 1), "the module claims the inside doorway");
            a.object(inside, 1, inside.getId());
            healed(a, 4);
            check(Native950BossInstances.of(a.player) == null, "the inside doorway always leads out " + a.player + " door " + inside + " mask " + World.getMask(1, a.player.getX(), a.player.getY() - 1) + "/" + World.getMask(1, a.player.getX(), a.player.getY() - 2) + " " + a.messages());
            a.object(door, 1, 127142);
            healed(a, 3);
            chooseRasial(a);
            Native950BossInstances.Session fresh = Native950BossInstances.of(a.player);
            Native950BRasialEncounter e2 = m.encounter(a.player);
            check(fresh != null && e2 != null && e2 != e && e2.phase == 1 && e2.f.lifePoints() == 800000, "Enter starts a fresh Rasial");

            // ---- leaving mid-fight resets him
            e2.f.npc().setHitpoints(50000);
            a.move(Native950BossSeamAcceptance.nearestFree(fresh.instance().tileOf(Native950BRasial.ARRIVAL)));
            healed(a, 1);
            WorldObject exit2 = Native950BossSeamAcceptance.objectAt(127143, fresh.instance().tileOf(Native950BRasial.DOOR));
            a.object(exit2, 1, 127143);
            healed(a, 6);
            check(e2.f.lifePoints() == 800000 && e2.phase == 1, "an empty chamber resets Rasial " + e2.describe());

            check(e.battle.refusalReasons().isEmpty() && e2.battle.refusalReasons().isEmpty(), "no presentation/display refusals " + e.battle.refusalReasons());
            check(Native950BossHooks.failures().isEmpty(), "no isolated hooks " + Native950BossHooks.failures());
            a.healthy("after Rasial");
        } finally {
            w.releaseForTest(a.session);
            a.released = true;
        }
    }

    private static int count(Native950BRasialEncounter e, int id) {
        int n = 0;
        for (NPC x : e.battle.npcs()) if (x.getId() == id && !x.isDead() && !x.hasFinished()) n++;
        return n;
    }

    private static void prepare(Player p) {
        for (int skill : new int[]{Skills.ATTACK, Skills.STRENGTH, Skills.HITPOINTS, Skills.RANGE, Skills.MAGIC, Skills.PRAYER, Skills.NECROMANCY})
            Native950KingBlackDragonAcceptance.level(p, skill, 99);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1277));
        p.getAppearence().generateAppearenceData();
        p.getCombatDefinitions().setAutoRetaliate(false);
    }

    /** With Hermod sharing the doorway, Enter asks "Hermod, the Spirit of War / Rasial, the First Necromancer" (options 1/2). */
    private static void chooseRasial(Native950BossSeamAcceptance.Client a) {
        check(a.player.getNative950Dialogues().isOpen(1188) && Native950BossInstances.of(a.player) == null, "Enter asks which encounter (Hermod or Rasial)");
        reply(a, 13);
        healed(a, 2);
        // BOSSAUTH citadel: Rasial then opens the instance window 1591 (struct 47800); Start creates the solo instance
        Native950BossInstanceWindowAcceptance.start(a);
        healed(a, 4);
    }

    private static void reply(Native950BossSeamAcceptance.Client a, int component) {
        io.netty.buffer.ByteBuf b = io.netty.buffer.Unpooled.buffer(6);
        b.writeInt((1188 << 16) | component);
        b.writeByte(255);
        b.writeByte(127);
        a.send(101, b);
    }

    private static boolean same(WorldTile a, WorldTile b) { return a != null && b != null && a.getX() == b.getX() && a.getY() == b.getY() && a.getPlane() == b.getPlane(); }
    private static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    private static void healed(Native950BossSeamAcceptance.Client a, int n) { for (int i = 0; i < n; i++) { a.player.setHitpoints(a.player.getMaxHitpoints()); tick(1); } }
    private static void check(boolean yes, String text) { if (!yes) throw new AssertionError(text); System.out.println("ok " + (++checks) + " " + text); }
}
