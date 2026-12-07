package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.tasks.WorldTasksManager;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Fourth-pass Thieving regression: every wiki table row is admitted by the running 950 cache, the
 * published success-chance model behaves as documented, stalls respawn on the wiki timer and show
 * their cache "empty" variant, and the multi-step chests award the documented experience split.
 * Uses the real cache, the original ActionManager and the authoritative inventory/XP owners; it
 * opens no listener and writes no account file.
 */
public final class Native950ThievingFourthPassAcceptance {

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: Native950ThievingFourthPassAcceptance <cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World owner = Native950World.getInstance();
        owner.execute(() -> { try (Fixture f = new Fixture()) { f.check(); } return null; }).get(180, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failed");
        System.out.println("PASS: fourth-pass Thieving tables, chance curve, stall respawn/empty variant and multi-step chests");
    }

    static final class Fixture implements AutoCloseable {
        final EmbeddedChannel channel = new EmbeddedChannel();
        final Player player = Player.createNative950("thief4", new WorldTile(3217, 3258, 0), channel);
        final Native950Containers items;
        final List<WorldObject> spawned = new ArrayList<>();
        NPC npc;

        Fixture() {
            player.setActive(true);
            Native950World.installVarpSink(player);
            World.addNative950Player(player, 1);
            World.updateEntityRegion(player);
            player.loadMapRegions();
            player.setClientHasLoadedMapRegion();
            items = new Native950Containers(player, new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops());
            Native950Skilling.attach(player, items);
            level(Skills.THIEVING, 120);
            level(Skills.AGILITY, 99);
            player.setHitpoints(player.getMaxHitpoints());
        }

        void level(int skill, int value) {
            player.getSkills().setLevelWithoutRefresh(skill, value);
            player.getSkills().setXpWithoutRefresh(skill, value >= 99 ? 13034431 : 0);
        }

        void clear() {
            player.getActionManager().forceStop();
            player.unlock();
            player.resetMasks();
            for (int i = 0; i < 28; i++) player.getInventory().items.set(i, null);
        }

        void ticks(int n) {
            for (int i = 0; i < n; i++) {
                player.processEntity();
                player.processEntityUpdate();
                WorldTasksManager.processTasks();
                player.resetMasks();
                channel.flush();
                channel.runPendingTasks();
                while (channel.readOutbound() != null) { }
                channel.checkException();
            }
        }

        WorldObject spawn(int id, int type, int x, int y) {
            WorldObject o = new WorldObject(id, type, 0, x, y, 0);
            World.spawnObject(o);
            spawned.add(o);
            return o;
        }

        void check() {
            require(Native950Thieving.verifyCacheBindings(), "Fourth-pass Thieving asset preflight failed");
            tables();
            chance();
            pickpocket();
            stalls();
            chests();
            doors();
            safes();
            blackjack();
            wikiPass();
        }

        /** Place one item straight into a worn slot, for items outside the fixture's item catalogue. */
        void wear(int slot, int itemId) {
            player.getEquipment().getItems().set(slot, new Item(itemId, 1));
        }

        /** Relocate onto a real map tile and reload the surrounding regions. */
        void move(WorldTile tile) {
            player.getActionManager().forceStop();
            player.resetWalkSteps();
            player.setNextWorldTile(tile);
            ticks(2);
            player.loadMapRegions();
            player.setClientHasLoadedMapRegion();
            player.resetMasks();
        }

        /** The live map object with this id at this exact tile, or null. */
        WorldObject mapObject(int id, int x, int y, int plane) {
            WorldObject probe = new WorldObject(id, 0, 0, x, y, plane);
            com.rs.game.Region region = World.getRegion(probe.getRegionId(), true);
            for (int type = 0; type <= 22; type++) {
                WorldObject actual = region.getObjectWithType(plane, probe.getXInRegion(), probe.getYInRegion(), type);
                if (actual != null && actual.getId() == id) return actual;
            }
            return null;
        }

        WorldObject mapDoor(Native950ThievingDoors.Door d) {
            return mapObject(d.objectId, d.x, d.y, d.plane);
        }

        /** Stand on the first tile around a door from which the engine's reach check passes. */
        boolean standBeside(WorldObject door) {
            int[][] offsets = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
            for (int[] o : offsets) {
                move(new WorldTile(door.getX() + o[0], door.getY() + o[1], door.getPlane()));
                if (Native950Mining.inReach(player, door)) return true;
            }
            return false;
        }

        /** Every table row must still resolve against the running cache. */
        void tables() {
            int targets = 0, ids = 0;
            for (Native950ThievingTables.Target t : Native950ThievingTables.targets()) {
                require(t.level >= 1 && t.level <= 120, "Bad Thieving level for " + t.key);
                require(t.baseXp >= 0, "Negative base XP for " + t.key);
                require(t.loot() != null, "Unknown loot table for " + t.key);
                boolean any = false;
                for (int id : t.npcIds) {
                    NPC n = NPC.createNative950Diagnostic(id, new WorldTile(3200, 3200, 0));
                    boolean bound = false;
                    for (int op = 1; op <= 5; op++) if (Native950Thieving.target(n, op) == t) bound = true;
                    require(bound, "Target " + t.key + " id " + id + " is not admitted by the 950 cache");
                    any = true; ids++;
                }
                require(any, "Target " + t.key + " has no ids");
                targets++;
            }
            require(targets >= 60 && ids >= 250, "Too few bound pickpocket rows: " + targets + "/" + ids);

            int stalls = 0;
            for (Native950ThievingTables.Stall s : Native950ThievingTables.stalls()) {
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(s.fullObjectId);
                require(d != null && d.loaded && d.options != null, "Stall " + s.key + " object missing");
                WorldObject o = new WorldObject(s.fullObjectId, 10, 0, 3218, 3258, 0);
                boolean bound = false;
                for (int op = 1; op <= 5; op++) if (Native950Thieving.stall(o, op) == s) bound = true;
                require(bound, "Stall " + s.key + " object " + s.fullObjectId + " is not admitted");
                require(s.respawnTicks() >= 1, "Bad respawn for " + s.key);
                if (s.emptyObjectId > 0)
                    require(Native950ThievingAssets.object(s.emptyObjectId), "Unpinned empty variant for " + s.key);
                stalls++;
            }
            require(stalls >= 45, "Too few bound stall rows: " + stalls);

            int chests = 0;
            for (Native950ThievingTables.Chest c : Native950ThievingTables.chests()) {
                for (int parent : c.parentObjectIds) {
                    WorldObject o = new WorldObject(parent, 10, 0, 3218, 3258, 0);
                    require(Native950ThievingChests.isChest(o), "Chest " + c.key + " parent " + parent + " refused");
                }
                // Wiki: five steps of x/10 plus a final remainder must add back up to x.
                double sum = 5 * c.stepXp() + c.finalStepXp();
                require(Math.abs(sum - c.totalXp) < 1.0e-9, "Chest " + c.key + " XP split does not sum to " + c.totalXp);
                require(c.failXp() > 0 && c.failXp() < c.stepXp(), "Chest " + c.key + " failure XP out of range");
                chests++;
            }
            require(chests == 26, "Expected 26 chest rows, found " + chests);
            System.out.println("PASS: " + targets + " pickpocket rows over " + ids + " NPC ids, " + stalls
                    + " stall rows, " + chests + " chest rows admitted by the 950 cache");
        }

        /** Wiki "Thieving" #Success chance. */
        void chance() {
            require(Native950ThievingChance.percent(1, 1, 0, 0, 10, 0) == 75.0, "Unlock level is not 75%");
            require(Native950ThievingChance.percent(10, 10, 0, 0, 10, 0) == 75.0, "Farmer unlock is not 75%");
            require(Native950ThievingChance.percent(35, 10, 0, 0, 10, 0) == 100.0, "Farmer does not reach 100% at 35");
            require(Native950ThievingChance.percent(1, 1, 0, 15, 10, 0) == 90.0, "Fresh-target boost is not +15%");
            require(Native950ThievingChance.percent(1, 1, 9, 15, 10, 0) == 90.0, "Boost expired before the tenth attempt");
            require(Native950ThievingChance.percent(1, 1, 10, 15, 10, 0) == 89.75, "Attempt 11 did not decay by 0.25%");
            require(Native950ThievingChance.percent(1, 1, 11, 15, 10, 0) == 89.5, "Attempt 12 did not decay by 0.50%");
            require(Native950ThievingChance.percent(120, 1, 0, 25, 10, 0) == 100.0, "Chance is not capped at 100%");
            // Wiki multiple-loot table: Man x2 at 11/1, x3 at 21/11, x4 at 31/21; Trader publishes no x4.
            require(Native950ThievingChance.multiLootTier(10, 99, 1, 4) == 1, "Man x2 fired below level 11");
            require(Native950ThievingChance.multiLootTier(11, 1, 1, 4) == 2, "Man x2 missing at 11/1");
            require(Native950ThievingChance.multiLootTier(21, 11, 1, 4) == 3, "Man x3 missing at 21/11");
            require(Native950ThievingChance.multiLootTier(31, 21, 1, 4) == 4, "Man x4 missing at 31/21");
            require(Native950ThievingChance.multiLootTier(31, 20, 1, 4) == 3, "Man x4 fired without Agility 21");
            // Trader (level 90) publishes x2 and x3 but no x4; x3 needs Agility 100, above the level cap,
            // so a maximum-Agility player reaches x2 in practice and never x4 even past the cap.
            require(Native950ThievingChance.multiLootTier(120, 99, 90, 3) == 2, "Trader x2 missing at 100/90");
            require(Native950ThievingChance.multiLootTier(120, 120, 90, 3) == 3, "Trader must stop at x3");
            require(Native950ThievingChance.multiLootTier(120, 99, 91, 1) == 1, "Clan workers must have no multiple loot");
            // Wiki respawn seconds at the engine's 0.6 s tick.
            require(Native950ThievingChance.respawnTicks(7.0) == 12, "Tea stall respawn is not 12 ticks");
            require(Native950ThievingChance.respawnTicks(1.2) == 2, "Veg stall respawn is not 2 ticks");
            require(Native950ThievingChance.respawnTicks(80.4) == 134, "Gem stall respawn is not 134 ticks");
            System.out.println("PASS: wiki success curve, fresh-target decay, multiple-loot tiers and respawn conversion");
        }

        void pickpocket() {
            clear();
            // Gullible tourist 24432 carries its Pickpocket option in menu slot 1: the third-pass code
            // hard-coded slot 3 and could never start these 46 targets.
            npc = NPC.createNative950Diagnostic(24432, new WorldTile(player.getX() + 1, player.getY(), player.getPlane()));
            World.addNative950Npc(npc);
            World.updateEntityRegion(npc);
            require(Native950Thieving.isPickpocket(npc, 1), "Slot-1 Pickpocket not recognised");
            require(!Native950Thieving.isPickpocket(npc, 3), "Slot-3 accepted on a slot-1 target");
            double xp = player.getSkills().getXp(Skills.THIEVING);
            require(player.getActionManager().setAction(new JourneyAction(
                    new Native950Thieving.Journey(npc, 1, Native950ThievingTables.target(24432), b -> 0, b -> b - 1))),
                    "Slot-1 pickpocket refused");
            ticks(3);
            require(player.getInventory().items.getNumberOf(995) == 30, "Gullible tourist did not pay 30 coins");
            require(player.getSkills().getXp(Skills.THIEVING) > xp, "Slot-1 pickpocket awarded no XP");
            player.getActionManager().forceStop();
            World.removeNative950Npc(npc);
            npc = null;
            clear();
            // Wiki "Thieving" #Useful equipment: gloves of silence +5% while pickpocketing only.
            require(Native950Thieving.equipmentBonus(player, true) == 0.0, "Unequipped player already has a bonus");
            level(Skills.HUNTER, 99);
            require(Native950Skilling.giveItem(player, Native950Thieving.GLOVES_OF_SILENCE, 1), "Gloves of silence unavailable");
            int slot = player.getInventory().getItems().getThisItemSlot(Native950Thieving.GLOVES_OF_SILENCE);
            require(items.equip(slot, Native950Thieving.GLOVES_OF_SILENCE).moved == 1, "Gloves of silence would not equip");
            require(Native950Thieving.equipmentBonus(player, true) == 5.0, "Gloves of silence give no pickpocketing bonus");
            require(Native950Thieving.equipmentBonus(player, false) == 0.0, "Gloves of silence must not apply off pickpocketing");
            require(Native950ThievingChance.percent(1, 1, 0, 15, 10, Native950Thieving.equipmentBonus(player, true)) == 95.0,
                    "Equipment bonus does not stack additively on the base curve");
            require(Native950ThievingBoosts.dodgeStun(player, b -> 0, false) == null, "Gloves alone granted a stun dodge");
            // Wiki: "Gloves of silence or exoskeleton bracers (+5%)" - the alternative, not a second 5%.
            // The Prifddinas exoskeleton is not in this fixture's legacy item catalogue, so the pieces
            // are placed straight into the worn container; only the worn-item predicates are under test.
            wear(com.rs.game.player.Equipment.SLOT_HANDS, Native950Thieving.EXOSKELETON_BRACERS);
            require(Native950Thieving.equipmentBonus(player, true) == 5.0, "Exoskeleton bracers give no pickpocketing bonus");
            require(Native950Thieving.equipmentBonus(player, false) == 0.0, "Exoskeleton bracers must not apply off pickpocketing");
            require(Native950ThievingBoosts.dodgeStun(player, b -> 0, false) == null, "A partial exoskeleton set granted the stun dodge");
            wear(com.rs.game.player.Equipment.SLOT_HAT, Native950Thieving.EXOSKELETON_HEADBAND);
            wear(com.rs.game.player.Equipment.SLOT_CHEST, Native950Thieving.EXOSKELETON_TORSO);
            wear(com.rs.game.player.Equipment.SLOT_LEGS, Native950Thieving.EXOSKELETON_LEGS);
            // Wiki "Thieving" #Useful items: the complete set gives a 10% chance to avoid the stun.
            require("exoskeleton".equals(Native950ThievingBoosts.dodgeStun(player, b -> 9, false)), "The complete exoskeleton set gives no stun dodge");
            require(Native950ThievingBoosts.dodgeStun(player, b -> 10, false) == null, "The exoskeleton dodge is wider than 10%");
            for (int s : new int[]{com.rs.game.player.Equipment.SLOT_HAT, com.rs.game.player.Equipment.SLOT_CHEST,
                    com.rs.game.player.Equipment.SLOT_LEGS, com.rs.game.player.Equipment.SLOT_HANDS})
                player.getEquipment().getItems().set(s, null);
            require(Native950ThievingBoosts.dodgeStun(player, b -> 0, false) == null, "The exoskeleton bonus survived unequipping");
            clear();
            System.out.println("PASS: slot-1 Pickpocket targets start, reward and award XP; worn success bonuses apply");
        }

        void stalls() {
            clear();
            // Tea stall: wiki level 5, 16 XP, 7 s respawn, and a cache "empty" variant (634).
            Native950ThievingTables.Stall tea = Native950ThievingTables.stallByKey("TEA_STALL");
            require(tea != null && tea.level == 5 && tea.baseXp == 16.0 && tea.respawnTicks() == 12, "Tea stall row wrong");
            WorldObject stall = spawn(635, 10, 3218, 3258);
            double xp = player.getSkills().getXp(Skills.THIEVING);
            require(Native950Thieving.startStall(player, stall, 2), "Tea stall refused");
            ticks(4);
            require(player.getInventory().containsItem(712, 1), "Tea stall gave no cup of tea");
            require(player.getSkills().getXp(Skills.THIEVING) - xp >= 16.0, "Tea stall awarded less than 16 base XP");
            WorldObject depleted = World.getRegion(stall.getRegionId()).getObjectWithType(
                    stall.getPlane(), stall.getXInRegion(), stall.getYInRegion(), stall.getType());
            require(depleted != null && depleted.getId() == 634, "Depleted tea stall did not show its empty variant");
            require(!Native950Thieving.startStall(player, stall, 2), "Depleted stall still stealable");
            // 12 ticks, not the third-pass 18: still depleted after 6, back before 15.
            ticks(6);
            require(!Native950Woodcutting.current(stall), "Stall respawned before the wiki timer");
            ticks(8);
            require(Native950Woodcutting.current(stall), "Stall did not respawn on the wiki 7 s (12 tick) timer");
            // A stall with no cache empty variant keeps the third-pass removal behaviour.
            clear();
            WorldObject gem = spawn(6162, 10, 3220, 3258);
            require(Native950Thieving.stall(gem, 2) != null, "Keldagrim gem stall refused");
            level(Skills.THIEVING, 74);
            require(!Native950Thieving.startStall(player, gem, 2), "Gem stall accepted below level 75");
            level(Skills.THIEVING, 120);
            // Weighted draws must follow the wiki table: uncut sapphire is 105/128 of the gem stall.
            Native950ThievingTables.LootTable gems = Native950ThievingTables.loot("gem");
            require(gems != null && gems.weight() == 128, "Gem stall weights do not total 128");
            int sapphires = 0;
            for (int i = 0; i < 128; i++) {
                final int pick = i;
                Item[] rolled = gems.roll(bound -> bound == 128 ? pick : 0);
                if (rolled.length == 1 && rolled[0].getId() == 1623) sapphires++;
            }
            require(sapphires == 105, "Gem stall sapphire weight is " + sapphires + "/128, expected 105");
            clear();
            System.out.println("PASS: stall level gate, wiki XP, empty-variant depletion, 12-tick respawn and weighted loot");
        }

        void chests() {
            clear();
            Native950ThievingTables.Chest simple = Native950ThievingTables.chestByKey("SIMPLE_CHEST");
            require(simple != null && simple.level == 13 && simple.totalXp == 80.0, "Simple Chest row wrong");
            require(simple.stepXp() == 8.0 && simple.finalStepXp() == 40.0 && simple.failXp() == 2.0,
                    "Simple Chest XP split is not 5x8 + 40 with 2.0 on a failure");
            for (WorldObject o : spawned) World.removeObject(o);
            spawned.clear();
            WorldObject chest = spawn(135682, 10, 3218, 3258);
            require(Native950ThievingChests.isChest(chest), "Simple Chest parent refused");
            require(Native950ThievingChests.step(player, chest) == Native950ThievingChests.AVAILABLE_STEP,
                    "Fresh chest is not at the available step");
            level(Skills.THIEVING, 12);
            require(!Native950ThievingChests.start(player, chest), "Chest accepted below its level");
            // A failed roll keeps the progress and still awards a quarter step. At level 120 a level-13
            // chest is a 100% chance, so the failure path runs at the chest's own unlock level (75%).
            level(Skills.THIEVING, 13);
            double xp = player.getSkills().getXp(Skills.THIEVING);
            require(player.getActionManager().setAction(new Native950ThievingChests.ChestAction(chest, simple, b -> b - 1)),
                    "Chest failure run refused");
            ticks(3);
            double failDelta = player.getSkills().getXp(Skills.THIEVING) - xp;
            require(failDelta > 0, "Failed chest roll awarded no experience");
            require(Native950ThievingChests.step(player, chest) == Native950ThievingChests.AVAILABLE_STEP,
                    "Failed chest roll lost progress");
            player.getActionManager().forceStop();
            level(Skills.THIEVING, 120);

            xp = player.getSkills().getXp(Skills.THIEVING);
            require(player.getActionManager().setAction(new Native950ThievingChests.ChestAction(chest, simple, b -> 0)),
                    "Chest success run refused");
            for (int step = 1; step <= 5; step++) {
                ticks(3);
                require(Native950ThievingChests.step(player, chest) == step, "Chest did not reach step " + step);
            }
            ticks(3);
            require(Native950ThievingChests.step(player, chest) == Native950ThievingChests.LOOTED_STEP,
                    "Chest did not reach the looted step after six rolls");
            // The account XP rate is applied inside Skills, so compare the ratio the wiki fixes:
            // one full chest (x) against one failed roll (x/40).
            double totalDelta = player.getSkills().getXp(Skills.THIEVING) - xp;
            double expected = simple.totalXp / simple.failXp();
            require(Math.abs(totalDelta / failDelta - expected) < 0.05,
                    "Chest XP split is " + (totalDelta / failDelta) + " failures per chest, expected " + expected);
            require(player.getInventory().items.getNumberOf(995) >= 200, "Simple Chest paid no coins");
            require(!Native950ThievingChests.start(player, chest), "Looted chest accepted another run");
            ticks(31);
            require(Native950ThievingChests.step(player, chest) == Native950ThievingChests.AVAILABLE_STEP,
                    "Chest did not respawn after 30 ticks");
            clear();
            System.out.println("PASS: chest level gate, six-step lock-picking, wiki XP split, loot and respawn");
        }

        /** Wiki "Thieving" #Pickable doors plus each door's own article. */
        void doors() {
            clear();
            int rows = 0;
            for (Native950ThievingDoors.Door d : Native950ThievingDoors.doors()) {
                require(d.level >= 1 && d.level <= 120, "Bad Thieving level for door " + d.key);
                require(d.xp > 0, "Door " + d.key + " awards no experience");
                require(Native950ThievingAssets.object(d.objectId), "Unpinned door object " + d.objectId);
                require(mapDoor(d) != null, "Door " + d.key + " is not on the 950 map at " + d.x + "," + d.y + "," + d.plane);
                rows++;
            }
            require(rows == 18, "Expected 18 bound door placements, found " + rows);

            // Port Sarim jail cell door: wiki level 1, 4 XP, 0.5 XP on a failure, Pick-lock in slot 5.
            Native950ThievingDoors.Door cell = null, axe = null, yanille = null;
            for (Native950ThievingDoors.Door d : Native950ThievingDoors.doors()) {
                if (cell == null && "CELL_DOOR_PORT_SARIM".equals(d.key)) cell = d;
                if (axe == null && "MAGIC_AXE_HUT_DOOR".equals(d.key)) axe = d;
                if (yanille == null && "YANILLE_AGILITY_DUNGEON_DOOR".equals(d.key)) yanille = d;
            }
            require(yanille != null, "Yanille Agility Dungeon door row missing");
            require(cell != null && cell.level == 1 && cell.xp == 4.0 && cell.failXp == 0.5 && !cell.lockpickRequired,
                    "Port Sarim cell door row does not match the wiki");
            require(axe != null && axe.level == 32 && axe.xp == 22.5 && axe.lockpickRequired,
                    "Magic axe hut door row does not match the wiki");

            WorldObject door = mapDoor(cell);
            require(standBeside(door), "No reachable tile beside the Port Sarim cell door");
            require(Native950ThievingDoors.door(door) == cell, "Cell door placement not recognised");
            require(Native950ThievingDoors.accepts(door, 5), "Cell door Pick-lock (slot 5) refused");
            require(!Native950ThievingDoors.accepts(door, 1), "Cell door Open (slot 1) accepted as a lock pick");
            // A door one tile away from a bound placement must not inherit its row.
            require(Native950ThievingDoors.door(new WorldObject(cell.objectId, 0, 0, cell.x + 1, cell.y, cell.plane)) == null,
                    "An unbound placement inherited a door row");

            require(Native950Woodcutting.current(door), "Cell door is not the live map object before the run");
            // Each door article publishes a skilling-success low/high pair, not the pickpocket curve.
            // The cell door's first attempt is 0/100 at requirement 1, so at level 1 it is a 0% chance
            // and a maximum roll must fail; the stacking bonus and higher levels are what open it.
            require(cell.chance(1, 0, false, 0.0) == 0, "Cell door first attempt is not the published 0/100 pair");
            require(cell.chance(1, 1, false, 0.0) > cell.chance(1, 0, false, 0.0),
                    "Cell door failure stacking does not raise the next attempt's chance");
            require(cell.chance(1, 3, true, 0.0) == 10000,
                    "Wiki: with a lockpick the cell door's fourth attempt is guaranteed from level 1");
            require(yanille.chance(99, 0, true, 0.0) == Native950ThievingChance.statRandomBasisPoints(99, 4, 40),
                    "Yanille door does not use its published 4/40 skilling-success pair");
            level(Skills.THIEVING, cell.level);
            double xp = player.getSkills().getXp(Skills.THIEVING);
            require(player.getActionManager().setAction(
                    new Native950ThievingDoors.DoorAction(door, cell, b -> b - 1)), "Cell door failure run refused");
            ticks(3);
            double failDelta = player.getSkills().getXp(Skills.THIEVING) - xp;
            require(failDelta > 0, "A failed cell-door attempt awarded no experience");
            require(Native950Woodcutting.current(door), "A failed attempt opened the door anyway");
            player.getActionManager().forceStop();

            // The published pair only leaves room to succeed above level 1, so the success run uses a
            // level at which the interpolated 0/100 chance is non-zero.
            level(Skills.THIEVING, 99);
            xp = player.getSkills().getXp(Skills.THIEVING);
            require(player.getActionManager().setAction(
                    new Native950ThievingDoors.DoorAction(door, cell, b -> 0)), "Cell door success run refused");
            ticks(3);
            double openDelta = player.getSkills().getXp(Skills.THIEVING) - xp;
            require(!Native950Woodcutting.current(door), "A successful pick left the door closed");
            // The account XP rate lives inside Skills, so compare the ratio the wiki fixes: 4 vs 0.5.
            require(Math.abs(openDelta / failDelta - cell.xp / cell.failXp) < 0.05,
                    "Cell door pays " + (openDelta / failDelta) + " failures per open, expected " + (cell.xp / cell.failXp));

            // Magic axe hut door: level gate, then the lockpick the wiki marks as required.
            clear();
            WorldObject hut = mapDoor(axe);
            require(standBeside(hut), "No reachable tile beside the magic axe hut door");
            level(Skills.THIEVING, 31);
            require(!Native950ThievingDoors.start(player, hut, 2), "Axe hut door accepted below level 32");
            level(Skills.THIEVING, 120);
            require(!Native950ThievingDoors.hasLockpick(player), "Empty backpack reported a lockpick");
            require(!Native950ThievingDoors.start(player, hut, 2), "Axe hut door accepted without a lockpick");
            require(Native950Skilling.giveItem(player, Native950ThievingChance.LOCKPICK, 1), "Lockpick unavailable");
            require(Native950ThievingDoors.hasLockpick(player), "Lockpick not recognised");
            require(Native950ThievingDoors.start(player, hut, 2), "Axe hut door refused a lockpick holder");
            player.getActionManager().forceStop();
            clear();
            System.out.println("PASS: " + rows + " pickable door placements, level and lockpick gates, "
                    + "failure experience and the wiki open/failure XP ratio");
        }

        /** Wiki "Wall safe" (Rogues' Den) and "Skilling success chance". */
        void safes() {
            clear();
            int rows = 0;
            Native950ThievingSafes.Safe wall = null;
            for (Native950ThievingSafes.Safe s : Native950ThievingSafes.safes()) {
                require(Native950ThievingAssets.object(s.objectId), "Unpinned safe object " + s.objectId);
                require(s.loot() != null, "Safe " + s.key + " has no loot table");
                require(mapObject(s.objectId, s.x, s.y, s.plane) != null,
                        "Safe " + s.key + " is not on the 950 map at " + s.x + "," + s.y + "," + s.plane);
                if (wall == null) wall = s;
                rows++;
            }
            require(rows == 4, "Expected the four Rogues' Den wall safes, found " + rows);
            require(wall.level == 25 && wall.xp == 70.0, "Wall safe row is not the wiki level 25 / 70 XP");
            // Wiki "Skilling success chance": interpolate(level) = low + floor((high-low)*(level-1)/98).
            require(wall.chance(25, false) == Native950ThievingChance.statRandomBasisPoints(25, 8, 160),
                    "Wall safe does not use its published low/high pair");
            require(wall.chance(25, true) > wall.chance(25, false), "A stethoscope did not raise the chance");
            require(wall.chance(99, false) < wall.chance(120, false), "The 120 band does not keep improving");
            require(wall.loot().weight() == 1243, "Wall safe loot weights do not total the drop log's 1243");

            WorldObject safe = mapObject(wall.objectId, wall.x, wall.y, wall.plane);
            require(standBeside(safe), "No reachable tile beside the Rogues' Den wall safe");
            require(Native950ThievingSafes.safe(safe) == wall, "Wall safe placement not recognised");
            require(Native950ThievingSafes.accepts(safe, 1), "Wall safe Crack option refused");
            require(Native950ThievingSafes.safe(new WorldObject(wall.objectId, 10, 0, 11235, 4962, 0)) == null,
                    "An instance-template copy of the Rogues' Den was accepted");
            level(Skills.THIEVING, 24);
            require(!Native950ThievingSafes.start(player, safe, 1), "Wall safe accepted below level 25");
            level(Skills.THIEVING, 25);

            // A failed roll that springs the floor spikes costs life points and stops the action.
            player.setHitpoints(player.getMaxHitpoints());
            int before = player.getHitpoints();
            require(player.getActionManager().setAction(new Native950ThievingSafes.SafeAction(
                    safe, wall, b -> b == 10000 ? 9999 : 0)), "Wall safe spike run refused");
            ticks(wall.attemptTicks + 1);
            require(player.getHitpoints() < before, "The floor spikes dealt no damage");
            // r6 skillingfix: "20-60 life points" is 2-6 engine hit points (1 engine HP = 10 LP), not 20-60.
            require(before - player.getHitpoints() >= wall.spikeMin / 10 && before - player.getHitpoints() <= (wall.spikeMax + 9) / 10,
                    "The floor spikes dealt " + (before - player.getHitpoints()) + " engine HP, outside the wiki 20-60 life points");
            require(player.getActionManager().getAction() == null, "The spikes did not stop the action");

            // A failed roll that does not spring them keeps going and pays nothing.
            clear();
            player.setHitpoints(player.getMaxHitpoints());
            double xp = player.getSkills().getXp(Skills.THIEVING);
            require(player.getActionManager().setAction(new Native950ThievingSafes.SafeAction(
                    safe, wall, b -> b == 10000 ? 9999 : b - 1)), "Wall safe retry run refused");
            ticks(wall.attemptTicks + wall.retryTicks + 2);
            require(player.getSkills().getXp(Skills.THIEVING) == xp, "A failed crack awarded experience");
            require(player.getActionManager().getAction() != null, "A non-spike failure stopped the action");
            player.getActionManager().forceStop();

            clear();
            xp = player.getSkills().getXp(Skills.THIEVING);
            require(player.getActionManager().setAction(new Native950ThievingSafes.SafeAction(
                    safe, wall, b -> 0)), "Wall safe success run refused");
            ticks(wall.attemptTicks + 1);
            require(player.getSkills().getXp(Skills.THIEVING) > xp, "A cracked safe awarded no experience");
            require(player.getInventory().items.getNumberOf(995) == 20, "A cracked safe paid no coins");
            // The safe has no cache empty variant and the wiki calls its respawn "mere seconds", so it
            // keeps cracking: a second reward lands one action period later.
            ticks(wall.attemptTicks + 1);
            require(player.getInventory().items.getNumberOf(995) == 40, "The wall safe did not repeat");
            player.getActionManager().forceStop();
            clear();
            System.out.println("PASS: " + rows + " Rogues' Den wall safes, stat_random chance, stethoscope, "
                    + "floor-spike failure, retry cadence and the drop-log loot table");
        }

        /** Wiki "Blackjacks" plus each target's Knock-out {@code {{Thieving info}}} block. */
        void blackjack() {
            clear();
            move(new WorldTile(3217, 3258, 0));
            int rows = 0;
            for (Native950ThievingBlackjack.Knockout k : Native950ThievingBlackjack.knockouts()) {
                require(k.level >= 1 && k.level <= 120, "Bad knock-out level for " + k.key);
                require(k.looting >= 1 && k.looting <= 3, "Bad looting count for " + k.key);
                require(k.failDamage > 0, "Knock-out " + k.key + " costs nothing on a failure");
                for (int id : k.npcIds) {
                    require(Native950ThievingAssets.npc(id), "Unpinned knock-out NPC " + id);
                    NPC n = NPC.createNative950Diagnostic(id, new WorldTile(3200, 3200, 0));
                    boolean bound = false;
                    for (int op = 1; op <= 5; op++) if (Native950ThievingBlackjack.accepts(n, op)) bound = true;
                    require(bound, "Knock-out " + k.key + " id " + id + " has no Knock-Out option in the 950 cache");
                }
                rows++;
            }
            require(rows == 4, "Expected four blackjack rows, found " + rows);
            Native950ThievingBlackjack.Knockout thug = Native950ThievingBlackjack.byKey("MENAPHITE_THUG");
            require(thug != null && thug.level == 65 && thug.knockoutXp == 10.0 && thug.looting == 2
                    && thug.failDamage == 100, "Menaphite Thug knock-out row does not match the wiki");
            require(thug.chance(65) == Native950ThievingChance.statRandomBasisPoints(65, 80, 240),
                    "The knock-out roll does not use the published low/high pair");

            npc = NPC.createNative950Diagnostic(1905, new WorldTile(player.getX() + 1, player.getY(), player.getPlane()));
            World.addNative950Npc(npc);
            World.updateEntityRegion(npc);
            require(Native950ThievingBlackjack.accepts(npc, 5), "Menaphite Thug Knock-Out (slot 5) refused");
            require(!Native950ThievingBlackjack.accepts(npc, 3), "The Pickpocket slot was accepted as a knock-out");
            level(Skills.THIEVING, 64);
            require(!Native950ThievingBlackjack.start(player, npc, 5), "Knock-out accepted below level 65");
            level(Skills.THIEVING, 120);
            require(!Native950ThievingBlackjack.wieldingBlackjack(player), "An empty weapon slot counted as a blackjack");
            require(!Native950ThievingBlackjack.start(player, npc, 5), "Knock-out accepted without a blackjack");
            wear(com.rs.game.player.Equipment.SLOT_WEAPON, 6416); // Maple blackjack
            require(Native950ThievingBlackjack.wieldingBlackjack(player), "A wielded maple blackjack was not recognised");

            // A failed knock-out costs 100 life points and grants nothing. At level 120 the published
            // 80/240 curve is already capped at 100%, so the failure runs at the target's own level.
            level(Skills.THIEVING, thug.level);
            player.setHitpoints(player.getMaxHitpoints());
            int before = player.getHitpoints();
            double xp = player.getSkills().getXp(Skills.THIEVING);
            require(player.getActionManager().setAction(new Native950ThievingBlackjack.KnockoutAction(
                    npc, thug, b -> b - 1)), "Knock-out failure run refused");
            ticks(3);
            // r6 skillingfix: the row holds the wiki's 100 life points, which is 10 engine hit points (the fixture
            // has 1,000 LP = 100 engine). Round 5 applied it as 100 engine = 1,000 LP and asserted that.
            require(before - player.getHitpoints() == Math.min(thug.failDamage / 10, before - 1),
                    "A failed knock-out did not cost the wiki 100 life points");
            require(player.getSkills().getXp(Skills.THIEVING) == xp, "A failed knock-out awarded experience");
            require(Native950ThievingBlackjack.remaining(player, npc) == 0, "A failed knock-out still granted loots");
            player.getActionManager().forceStop();

            xp = player.getSkills().getXp(Skills.THIEVING);
            require(player.getActionManager().setAction(new Native950ThievingBlackjack.KnockoutAction(
                    npc, thug, b -> 0)), "Knock-out success run refused");
            ticks(3);
            require(player.getSkills().getXp(Skills.THIEVING) > xp, "A successful knock-out awarded no experience");
            require(Native950ThievingBlackjack.remaining(player, npc) == 2, "A knock-out did not grant two loots");
            player.getActionManager().forceStop();

            // Each of the two pickpockets that follow spends one knock-out loot.
            Native950ThievingTables.Target row = Native950ThievingTables.target(1905);
            for (int i = 1; i <= 2; i++) {
                clear();
                wear(com.rs.game.player.Equipment.SLOT_WEAPON, 6416);
                xp = player.getSkills().getXp(Skills.THIEVING);
                require(player.getActionManager().setAction(new JourneyAction(new Native950Thieving.Journey(
                        npc, 3, row, b -> b - 1, b -> b - 1))), "Automatic pickpocket " + i + " refused");
                ticks(3);
                require(player.getSkills().getXp(Skills.THIEVING) > xp, "Automatic pickpocket " + i + " awarded no XP");
                require(player.getInventory().items.getNumberOf(995) == 60, "Automatic pickpocket " + i + " paid no coins");
                require(Native950ThievingBlackjack.remaining(player, npc) == 2 - i,
                        "Automatic pickpocket " + i + " did not spend a knock-out loot");
                player.getActionManager().forceStop();
            }
            player.getActionManager().forceStop();
            World.removeNative950Npc(npc);
            level(Skills.THIEVING, 120);

            // The Villager is the discriminating case: its ordinary row pays 0 XP and the wiki gives
            // the post-knock-out pickpocket 8.0 XP, so the credit path is visible in the experience.
            clear();
            Native950ThievingBlackjack.Knockout villager = Native950ThievingBlackjack.byKey("VILLAGER_POLLNIVNEACH");
            Native950ThievingTables.Target villagerRow = Native950ThievingTables.target(1894);
            require(villager != null && villager.looting == 1 && villager.knockoutXp == 0.0 && villager.pickpocketXp == 8.0,
                    "Villager knock-out row does not match the wiki");
            require(villagerRow != null && villagerRow.baseXp == 0.0, "The ordinary Villager row should pay no XP");
            npc = NPC.createNative950Diagnostic(1894, new WorldTile(player.getX() + 1, player.getY(), player.getPlane()));
            World.addNative950Npc(npc);
            World.updateEntityRegion(npc);
            wear(com.rs.game.player.Equipment.SLOT_WEAPON, 6416);
            require(player.getActionManager().setAction(new Native950ThievingBlackjack.KnockoutAction(
                    npc, villager, b -> 0)), "Villager knock-out refused");
            ticks(3);
            require(Native950ThievingBlackjack.remaining(player, npc) == 1, "The villager knock-out granted no loot");
            player.getActionManager().forceStop();
            clear();
            wear(com.rs.game.player.Equipment.SLOT_WEAPON, 6416);
            xp = player.getSkills().getXp(Skills.THIEVING);
            require(player.getActionManager().setAction(new JourneyAction(new Native950Thieving.Journey(
                    npc, 3, villagerRow, b -> b - 1, b -> b - 1))), "Villager automatic pickpocket refused");
            ticks(3);
            require(player.getSkills().getXp(Skills.THIEVING) > xp, "The post-knock-out villager paid no 8.0 XP");
            require(Native950ThievingBlackjack.remaining(player, npc) == 0, "The villager loot was not spent");
            player.getActionManager().forceStop();
            clear();
            xp = player.getSkills().getXp(Skills.THIEVING);
            require(player.getActionManager().setAction(new JourneyAction(new Native950Thieving.Journey(
                    npc, 3, villagerRow, b -> b - 1, b -> b - 1))), "Ordinary villager pickpocket refused");
            ticks(3);
            require(player.getSkills().getXp(Skills.THIEVING) == xp,
                    "A spent knock-out still paid the blackjack experience");
            player.getActionManager().forceStop();
            player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON, null);
            World.removeNative950Npc(npc);
            npc = null;
            clear();
            System.out.println("PASS: " + rows + " blackjack knock-out rows, level/blackjack gates, "
                    + "100 life-point failure and the automatic post-knock-out pickpockets");
        }

        /** Successive values, then 0: a scripted random source for one action's rolls. */
        static java.util.function.IntUnaryOperator seq(int... values) {
            int[] at = {0};
            return bound -> at[0] < values.length ? Math.min(bound - 1, values[at[0]++]) : 0;
        }

        static boolean has(Item[] items, int id) {
            for (Item i : items) if (i != null && i.getId() == id) return true;
            return false;
        }

        static boolean hasName(Item[] items, String name) {
            for (Item i : items) if (i != null && name.equals(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(i.getId()).getName())) return true;
            return false;
        }

        static int slotOf(int itemId) { return com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(itemId).equipSlot; }

        NPC target(int id) {
            NPC n = NPC.createNative950Diagnostic(id, new WorldTile(player.getX() + 1, player.getY(), player.getPlane()));
            World.addNative950Npc(n);
            World.updateEntityRegion(n);
            return n;
        }

        int pickpocketOption(NPC n) {
            for (int o = 1; o <= 5; o++) if (Native950Thieving.isPickpocket(n, o)) return o;
            return -1;
        }

        void unwearAll() {
            for (int s = 0; s < player.getEquipment().getItems().getSize(); s++) player.getEquipment().getItems().set(s, null);
        }

        /** RS3-wiki pass (26 Sep 2026): rendered drop tables, loot modes and the worn Thieving boosts. */
        void wikiPass() {
            clear();
            require(Native950ThievingBoosts.drifted().isEmpty(), "Thieving boost ids drifted: " + Native950ThievingBoosts.drifted());
            // Every loot row any bound target, stall or chest can reach is admitted by the running cache.
            java.util.Set<Native950ThievingTables.LootTable> reach = new java.util.LinkedHashSet<>();
            for (Native950ThievingTables.Target t : Native950ThievingTables.targets()) reach.add(t.loot());
            for (Native950ThievingTables.Stall t : Native950ThievingTables.stalls()) reach.add(t.loot());
            for (Native950ThievingTables.Chest t : Native950ThievingTables.chests()) reach.add(t.loot());
            int rows = 0;
            for (Native950ThievingTables.LootTable t : reach) {
                require(t != null, "A bound row has no loot table");
                for (Native950ThievingTables.LootRow r : t.rows()) { require(r.usable(), t.key + " item " + r.itemId + " not admitted"); rows++; }
            }
            for (String key : new String[]{"GHOTISTIX", "WAIKO_ISLANDER", "CYCLOPS_CYCLOSIS", "TZHAAR_HUR_TRADER", "IORWERTH_WORKER", "MEILYR_WORKER"})
                require(!"nothing".equals(Native950ThievingTables.targetByKey(key).lootTable), key + " still has no loot table");
            for (Native950ThievingTables.Chest c : Native950ThievingTables.chests())
                require(!"nothing".equals(c.lootTable), c.key + " still has no loot table");
            for (String key : new String[]{"ZANARIS_SPIRIT_STALL", "ZANARIS_SEED_STALL", "DARKMEYER_MEAT_STALL", "DARKMEYER_MAGIC_STALL", "DARKMEYER_POTION_STALL"})
                require(!"nothing".equals(Native950ThievingTables.stallByKey(key).lootTable), key + " still has no loot table");
            // Magic Stall drop log: air 32, earth 41, fire 27 of 100 - no water rune.
            Native950ThievingTables.LootTable magic = Native950ThievingTables.loot("magic");
            require(magic.weight() == 100, "Magic stall weights do not total its 100 logged steals");
            for (Native950ThievingTables.LootRow r : magic.rows()) require(r.itemId != 555, "Magic stall still gives water runes");
            // Chests: coins are one of the draws (Simple Chest ~54/376), not a guaranteed extra.
            Native950ThievingTables.LootTable simple = Native950ThievingTables.loot("chest_simple");
            // The page labels its log "376 searched"; its six logged counts add to 378, and the counts are the weights.
            require(simple.weight() == 378, "Simple Chest weights are not its six logged counts");
            Item[] first = simple.roll(b -> 0);
            require(first.length == 1 && first[0].getId() == 995 && first[0].getAmount() == 200, "Simple Chest first draw is not 200 coins alone");
            Item[] last = simple.roll(b -> b - 1);
            require(last.length == 1 && last[0].getId() != 995, "Simple Chest paid coins on a non-coin draw");
            // Independent (pre-roll) rows: the Druid's Crux Eqal hood 1/3,333 fires on a 0 roll and never on the top roll.
            Native950ThievingTables.LootTable druid = Native950ThievingTables.loot("druid_kharid");
            require(hasName(druid.roll(b -> 0), "Crux Eqal hood"), "Druid pre-roll did not fire on a 0 roll");
            Item[] top = druid.roll(b -> b - 1);
            require(!hasName(top, "Crux Eqal hood") && has(top, 995), "Druid pre-roll fired on the top roll, or coins are not guaranteed");
            // Bundled rows: a Dorgesh-Kaan secure chest's easy clue comes with its 100 coins.
            Native950ThievingTables.LootTable dorgesh = Native950ThievingTables.loot("chest_dorgesh_secure");
            int before = 0;
            boolean found = false;
            for (Native950ThievingTables.LootRow r : dorgesh.rows()) {
                if (r.itemId == 42006) { found = true; break; }
                if (r.weight > 0 && r.usable()) before += r.weight;
            }
            require(found, "Dorgesh-Kaan secure chest has no easy clue row");
            Item[] clue = dorgesh.roll(seq(before));
            require(clue.length == 2 && has(clue, 42006) && has(clue, 995), "The easy clue did not come with its 100 coins");

            // Master pieces substitute for matching slots of one base outfit (current Master camouflage outfit).
            for (int base = 0; base < 3; base++) for (int master = 0; master < 5; master++) {
                unwearAll();
                for (int part = 0; part < 5; part++) { int id = Native950ThievingBoosts.CAMOUFLAGE[part == master ? 3 : base][part]; wear(slotOf(id), id); }
                require(Native950ThievingBoosts.doublePickpocketPercent(player) == 5, "Master piece failed to complete base camouflage " + base + ":" + master);
            }
            unwearAll();
            for (int part = 0; part < 5; part++) { int id = Native950ThievingBoosts.CAMOUFLAGE[part == 0 ? 0 : part == 1 ? 1 : 3][part]; wear(slotOf(id), id); }
            require(Native950ThievingBoosts.doublePickpocketPercent(player) == 0, "Two mismatched base camouflage sets combined");
            // Real pickpockets: black ibis XP, Thieving cape noting, camouflage double loot.
            unwearAll();
            for (int part = 0; part < 5; part++) wear(slotOf(Native950ThievingBoosts.CAMOUFLAGE[3][part]), Native950ThievingBoosts.CAMOUFLAGE[3][part]);
            require(Native950ThievingBoosts.experiencePercent(player) == 0, "Camouflage must not inherit ibis pieces that were never worn");
            unwearAll();
            for (int[] part : Native950ThievingBoosts.BLACK_IBIS) wear(slotOf(part[0]), part[0]);
            require(Native950ThievingBoosts.experiencePercent(player) == 5, "Full black ibis outfit is not +5% XP");
            wear(com.rs.game.player.Equipment.SLOT_CAPE, 9777);
            require(Native950SkillcapePerks.thieving(player), "Worn Thieving cape not recognised");
            npc = target(34);
            int option = pickpocketOption(npc);
            require(option > 0, "Watchman pickpocket option missing");
            double xp = player.getSkills().getXp(Skills.THIEVING);
            require(player.getActionManager().setAction(new JourneyAction(new Native950Thieving.Journey(
                    npc, option, Native950ThievingTables.target(34), b -> 0, b -> b - 1))), "Watchman pickpocket refused");
            ticks(3);
            player.getActionManager().forceStop();
            double gained = player.getSkills().getXp(Skills.THIEVING) - xp;
            require(Math.abs(gained - 96.2 * 1.05) < 1.0e-6, "Watchman pickpocket with black ibis paid " + gained + " XP, not 101.01");
            require(player.getInventory().containsItem(2310, 1) && !player.getInventory().containsItem(2309, 1),
                    "Thieving cape did not note the watchman's bread");
            require(player.getInventory().items.getNumberOf(995) == 60, "Watchman did not pay 60 coins");
            clear();
            unwearAll();
            for (int part = 0; part < 5; part++) wear(slotOf(Native950ThievingBoosts.CAMOUFLAGE[3][part]), Native950ThievingBoosts.CAMOUFLAGE[3][part]);
            require(Native950ThievingBoosts.doublePickpocketPercent(player) == 7, "Master camouflage double pickpocket is not 7%");
            xp = player.getSkills().getXp(Skills.THIEVING);
            require(player.getActionManager().setAction(new JourneyAction(new Native950Thieving.Journey(
                    npc, option, Native950ThievingTables.target(34), b -> 0, b -> b - 1))), "Camouflage pickpocket refused");
            ticks(3);
            player.getActionManager().forceStop();
            require(player.getInventory().items.getNumberOf(995) == 120 && player.getInventory().items.getNumberOf(2309) == 2,
                    "Master camouflage did not double the pickpocket loot");
            require(Math.abs(player.getSkills().getXp(Skills.THIEVING) - xp - 96.2 * 1.05) < 1.0e-6, "Double pickpocket must inherit ibis XP once, not double it");

            // Stun dodges in the wiki's order.
            clear();
            require("camouflage".equals(Native950ThievingBoosts.dodgeStun(player, b -> 6, false)), "Master camouflage dodge (<7 of 93) missing");
            require(Native950ThievingBoosts.dodgeStun(player, b -> 7, false) == null, "Master camouflage dodge wider than 7 of 93");
            unwearAll();
            for (int part = 0; part < 5; part++) wear(slotOf(Native950ThievingBoosts.CAMOUFLAGE[2][part]), Native950ThievingBoosts.CAMOUFLAGE[2][part]);
            require(Native950ThievingBoosts.doublePickpocketPercent(player) == 5, "Desert camouflage double pickpocket is not 5%");
            require("camouflage".equals(Native950ThievingBoosts.dodgeStun(player, b -> 4, false)), "Desert camouflage dodge (<5 of 95) missing");
            require(Native950ThievingBoosts.dodgeStun(player, b -> 5, false) == null, "Desert camouflage dodge wider than 5 of 95");
            unwearAll();
            wear(com.rs.game.player.Equipment.SLOT_HAT, Native950ThievingBoosts.CAMOUFLAGE[2][0]);
            require(Native950ThievingBoosts.doublePickpocketPercent(player) == 0, "A single camouflage piece counted as the set");
            wear(com.rs.game.player.Equipment.SLOT_AMULET, Native950ThievingBoosts.FEATHERFINGERED_NEW);
            require(Native950ThievingBoosts.dodgeStun(player, b -> 9, true) == null, "Featherfingered necklace worked on a Zanaris fairy");
            require(Native950ThievingBoosts.dodgeStun(player, b -> 10, false) == null, "Featherfingered necklace dodge wider than 10%");
            for (int charge = 10; charge >= 1; charge--) {
                require("necklace".equals(Native950ThievingBoosts.dodgeStun(player, b -> 9, false)), "Featherfingered necklace dodge missing at charge " + charge);
                Item neck = player.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_AMULET);
                if (charge > 1) require(neck != null && neck.getId() == Native950ThievingBoosts.FEATHERFINGERED && neck.getCharges() == charge - 1,
                        "Featherfingered necklace did not keep " + (charge - 1) + " charges");
                else require(neck == null, "Featherfingered necklace survived its tenth charge");
            }
            require(Native950Skilling.giveItem(player, Native950ThievingBoosts.SHOCK_ABSORBER, 2), "Shock absorbers unavailable");
            require("shock absorber".equals(Native950ThievingBoosts.dodgeStun(player, b -> 9, false)), "Shock absorber dodge missing");
            require(player.getInventory().items.getNumberOf(Native950ThievingBoosts.SHOCK_ABSORBER) == 1, "The shock absorber was not used up");
            // A dodged stun keeps auto-pickpocketing (featherfingered necklace page) and the next attempt can succeed.
            clear();
            unwearAll();
            World.removeNative950Npc(npc);
            npc = target(24432);
            // Gullible tourist at level 1: 75% + 15% fresh-target boost = 90%, so a 9,999 roll fails.
            level(Skills.THIEVING, 1);
            require(Native950Skilling.giveItem(player, Native950ThievingBoosts.SHOCK_ABSORBER, 1), "Shock absorber unavailable");
            require(player.getActionManager().setAction(new JourneyAction(new Native950Thieving.Journey(
                    npc, 1, Native950ThievingTables.target(24432), seq(9999, 0), b -> b - 1))), "Dodge pickpocket refused");
            ticks(6);
            player.getActionManager().forceStop();
            require(!player.isLocked(), "A dodged stun still stunned the player");
            require(!player.getInventory().containsItem(Native950ThievingBoosts.SHOCK_ABSORBER, 1), "The dodge did not use the shock absorber");
            require(player.getInventory().items.getNumberOf(995) == 30, "Pickpocketing did not continue after the dodged stun");
            level(Skills.THIEVING, 120);
            World.removeNative950Npc(npc);
            npc = null;
            clear();
            unwearAll();
            System.out.println("PASS: RS3-wiki pass - " + reach.size() + " reachable loot tables / " + rows
                    + " rows admitted; drop-log weights, independent and bundled rows; black ibis XP, Thieving cape noting,"
                    + " camouflage double loot and the stun-dodge chain");
        }

        public void close() {
            player.getActionManager().forceStop();
            for (WorldObject o : spawned) World.removeObject(o);
            if (npc != null && !npc.hasFinished()) {
                Native950World.getInstance().nativeNpcs().remove(npc);
                World.removeNative950Npc(npc);
            }
            World.removeNative950Player(player);
            Native950Skilling.detach(player);
            channel.finishAndReleaseAll();
        }
    }

    static final class JourneyAction extends Action {
        final Native950Thieving.Journey journey;
        JourneyAction(Native950Thieving.Journey journey) { this.journey = journey; }
        public boolean start(Player p) { return journey.start(p); }
        public boolean process(Player p) { return journey.process(p); }
        public int processWithDelay(Player p) { return journey.finish(p); }
        public void stop(Player p) { journey.stop(p); }
    }

    static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
