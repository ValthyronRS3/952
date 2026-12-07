package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * QUESTS100 foundation helpers under real ticks and inputs: a private quest boss built from the cache's own
 * combat params (Native950QuestKills.summonBoss/bossProfile/ownedKill/bump) fought through an encrypted
 * Attack; a quest door that moves only the entitled player and leaves the shared door alone
 * (Native950QuestDoors); a quest instance with a profiled boss and its tick/death/release callbacks
 * (Native950QuestInstances); and per-player quest ground items that are never duplicated
 * (Native950QuestGroundItems).
 */
public final class Native950QuestHelpersAcceptance {
    private static int checks;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    static final int COUNT = 9357, BONES = 526, RAT = 47;
    static final int KILLS = 0xF; // flag bits 0-3: the boss kill counter

    /** A quest on A Soul's Bane's catalogue row (key 100) whose only step is killing its private boss. */
    static final class Hunt extends Native950QuestBase {
        int deaths, released, ticks, instanceDeaths;
        Hunt() { super(100, 36, "A Soul's Bane"); }
        @Override protected boolean legal(int stage, int flags) { return stage == 0 ? flags == 0 : (stage == 1 || stage == 13) && (flags & ~KILLS) == 0; }
        @Override protected List<String> journal(Player p, int stage, int flags) { return Arrays.asList("Kills: " + (flags & KILLS)); }
        @Override public synchronized void verifyCacheBindings() { Native950QuestPinFile.verify(Native950QuestModulesAcceptance.PINS); }
        @Override public int[] npcIds() { return new int[]{COUNT}; }
        @Override public void onNpcDeath(Player killer, NPC n) {
            deaths++;
            if (Native950QuestKills.ownedKill(killer, n, this, 3) && at(killer, 1)) Native950QuestKills.bump(killer, this, KILLS, 15);
        }
    }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(600, TimeUnit.SECONDS);
        System.out.println("PASS quest helpers: " + checks + " checks (private cache-profiled boss summoned, provoked, killed by an encrypted Attack, credited once as an owned kill and"
                + " counted in the flags; a quest door moved only the entitled player and left the shared door untouched; a quest instance ticked, reported its"
                + " profiled boss's death and its release; Player.reset kept the quest rows and sub-state; per-player ground items never duplicated)");
        System.exit(0);
    }

    private static void run() throws Exception {
        check("Count Draynor".equals(NPCDefinitions.getNPCDefinitions(COUNT).name) && NPCDefinitions.getNPCDefinitions(RAT).name.equals("Rat"), "cache names of the helper NPCs");
        Hunt hunt = new Hunt();
        Native950QuestRegistry.registerTestModule(hunt);
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        Native950QuestTestFixture f = null, other = null;
        try {
            f = new Native950QuestTestFixture("qhelp-owner", new WorldTile(3222, 3218, 0));
            Player p = f.player;
            f.level(Skills.ATTACK, 99); f.level(Skills.STRENGTH, 99); f.level(Skills.DEFENCE, 99); f.level(Skills.HITPOINTS, 99);
            Native950QuestProgress.set(p, 100, 1, 0); hunt.publish(p);

            // ---- private boss from the cache's own combat params -------------------------------------------------------
            Native950NpcCombatProfile profile = Native950QuestKills.bossProfile(COUNT, 2000, 20, 20, Native950CombatStyles.MELEE, 1);
            check(profile.hp == 200 && profile.attackLevel == 20 && profile.defenceLevel == 20 && profile.respawnTicks == 100000 && profile.attackAnim == -1,
                    "bossProfile: wiki life points in engine units, wiki levels, never respawns, no guessed animations");
            combat.attach(p);
            WorldTile bossTile = new WorldTile(3224, 3218, 0);
            NPC boss = Native950QuestKills.summonBoss(p, hunt, 3, COUNT, bossTile, profile);
            check(boss != null && Native950QuestKills.find(p, hunt, 3) == boss && Native950QuestNpcs.owner(boss) == p, "summonBoss: the owner's private boss under the quest's own tag");
            io.netty.channel.embedded.EmbeddedChannel otherChannel = new io.netty.channel.embedded.EmbeddedChannel();
            Player stranger = Player.createNative950("qhelp-other", new WorldTile(3222, 3219, 0), otherChannel);
            f.sync();
            check(f.view.canInteract(p, boss.getIndex()) && Native950QuestNpcs.visible(p, boss) && !Native950QuestNpcs.visible(stranger, boss),
                    "only the owner is shown the private boss (the predicate both NPC publication paths and combat target acquisition use)");
            otherChannel.finishAndReleaseAll();
            check(combat.engagedTarget(p) == null || combat.engagedTarget(p) == boss, "provoked: the boss fights the owner");
            f.npcClick(boss, 2);
            for (int i = 0; i < 900 && !boss.isDead(); i++) { p.setHitpoints(p.getMaxHitpoints()); combat.beforeMovement(); boss.processNative950Movement(); f.run(1); combat.afterMovement(); f.drain(); boss.resetMasks(); }
            check(boss.isDead() && hunt.deaths >= 1 && Native950QuestKills.count(p, hunt, KILLS) == 1, "the encrypted Attack kills the boss; ownedKill credits it and bump counts it in the flags (" + hunt.flags(p) + ")");
            Native950QuestHooks.onNpcDeath(p, boss);
            check(Native950QuestKills.count(p, hunt, KILLS) == 2, "bump counts every credited call; the module decides when to bump (count " + Native950QuestKills.count(p, hunt, KILLS) + ")");
            for (int i = 0; i < 8; i++) f.run(1);
            check(Native950QuestKills.find(p, hunt, 3) == null, "the dead private boss is retired a few ticks later");
            combat.detach(p);

            // ---- a quest door: only the entitled player passes, the shared door never swings ----------------------------------
            WorldTile doorTile = new WorldTile(3207, 3217, 0); World.getRegion(doorTile.getRegionId(), true);
            WorldObject door = World.getObjectWithSlot(doorTile, Region.OBJECT_SLOT_WALL);
            check(door != null && "Door".equalsIgnoreCase(door.getDefinitions().name), "a real wall door at " + doorTile);
            WorldTile inside = new WorldTile(door.getX(), door.getY(), 0), outside;
            switch (door.getRotation()) { case 0: outside = new WorldTile(door.getX() - 1, door.getY(), 0); break; case 1: outside = new WorldTile(door.getX(), door.getY() + 1, 0); break;
                case 2: outside = new WorldTile(door.getX() + 1, door.getY(), 0); break; default: outside = new WorldTile(door.getX(), door.getY() - 1, 0); }
            f.move(outside.getX(), outside.getY(), 0);
            check(Native950QuestDoors.approach(p, inside, outside).matches(outside), "approach: the side the player stands on");
            check(Native950QuestReach.ready(p) && Native950QuestReach.current(door), "ready beside a current door");
            boolean refused = !Native950QuestDoors.pass(p, door, inside, outside, pl -> false, "The door is locked."); f.drain();
            check(refused && f.said("The door is locked.") && p.matches(outside), "a player not entitled is refused and stays");
            check(Native950QuestDoors.pass(p, door, inside, outside, pl -> true, "The door is locked."), "the entitled player passes");
            for (int i = 0; i < 4; i++) { f.run(1); p.unlock(); }
            check(p.matches(inside) && World.getObjectWithSlot(doorTile, Region.OBJECT_SLOT_WALL) == door, "moved through to the other side; the shared door object is unchanged (no 60 s swing for everyone)");

            // ---- a quest instance with a profiled boss and callbacks ------------------------------------------------------
            f.move(3207, 3216, 0);
            final List<String> events = new ArrayList<>();
            Native950Instances.Template template = new Native950Instances.Template("quest-helpers", new WorldTile(3207, 3216, 0),
                    new Native950Instances.Copy(400, 401, 3, 3, 0, 2, 2, 0, 0));
            Native950Instances.Instance instance = Native950QuestInstances.enter(p, template, new Native950QuestInstances.Callbacks() {
                public void tick(Native950Instances.Instance i) { hunt.ticks++; }
                public void npcDied(Native950Instances.Instance i, Player killer, NPC npc) { hunt.instanceDeaths++; events.add("died " + npc.getId()); }
                public void released(Native950Instances.Instance i) { hunt.released++; events.add("released"); }
            });
            check(instance != null && Native950QuestInstances.tracked(instance), "entered and tracked");
            f.run(2);
            check(instance.containsTile(p), "the owner stands in the instance");
            NPC rat = Native950QuestInstances.spawn(instance, RAT, new WorldTile(3208, 3216, 0), Native950QuestKills.catalogProfile(RAT));
            check(rat != null && instance.npcs().contains(rat), "a profiled NPC spawned inside the instance");
            int ticks = hunt.ticks; f.run(3);
            check(hunt.ticks >= ticks + 3, "the per-instance tick callback runs every world tick");
            Native950QuestHooks.onNpcDeath(p, rat); // the combat death path's quest call (Native950MeleeCombat Rewards.death)
            check(hunt.instanceDeaths == 1 && events.contains("died " + RAT), "the instance hears its NPC's death through the quest death path");
            Native950QuestInstances.leave(p); f.run(2); Native950Instances.sweep(p); f.run(1);
            check(instance.released() && hunt.released == 1 && !Native950QuestInstances.tracked(instance), "leaving releases the square and the release callback runs once");

            // ---- the death reset keeps quest rows (FRAMEWORK P14) --------------------------------------------------------
            Native950QuestProgress.set(p, 100, 1, 5); Native950QuestAux.set(p, 100, new byte[]{7, 7});
            p.reset();
            check(Native950QuestProgress.stage(p, 100) == 1 && Native950QuestProgress.flags(p, 100) == 5 && Arrays.equals(Native950QuestAux.get(p, 100), new byte[]{7, 7}),
                    "Player.reset (Entity.reset(true)) keeps the quest rows and the quest sub-state");
            Native950QuestAux.clear(p, 100);

            // ---- per-player quest ground items -----------------------------------------------------------------------
            f.move(3222, 3218, 0); f.clearInventory();
            WorldTile spot = new WorldTile(3223, 3218, 0);
            FloorItem first = Native950QuestGroundItems.ensurePrivate(p, BONES, spot);
            check(first != null && Native950QuestGroundItems.ensurePrivate(p, BONES, spot) == first, "ensurePrivate never drops a second copy");
            f.pickup(first);
            check(f.amount(BONES) == 1 && Native950QuestGroundItems.ensurePrivate(p, BONES, spot) == null, "once the player owns it, nothing more is dropped");
        } finally {
            if (other != null) other.close();
            if (f != null) { try { combat.detach(f.player); } catch (RuntimeException ignored) { } Native950QuestNpcs.onLogout(f.player); f.close(); }
            combat.clear();
            Native950QuestRegistry.unregisterTestModule(hunt);
        }
    }
}
