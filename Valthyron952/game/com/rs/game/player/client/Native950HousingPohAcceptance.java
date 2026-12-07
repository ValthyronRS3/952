package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.item.Item;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * POH pass 2 (28 Sep 2026): the reworked house entry/exit, build mode and room functions driven by real encrypted client
 * input (ISAAC-framed loc ops, IF buttons and dialogue responses) through the live {@link Native950Interactions} router
 * and real ticks, against the paired 950 cache. Disposable fixture player, no profile I/O.
 */
public final class Native950HousingPohAcceptance {
    private static int checks;
    static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); checks++; }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("950 flat cache path required");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Homesteads.useStoreForTests(new Native950HomesteadsStore(null));
        Native950World.getInstance().execute(() -> {
            Native950HousingCatalog.verifyCacheBindings(); Native950HousingUi.verifyCacheBindings();
            try (Native950ProductionThirdPassAcceptance.Fixture f = new Native950ProductionThirdPassAcceptance.Fixture()) {
                portals(f); buildMode(f); cosmetics(f); functions(f);
            } finally { Native950Instances.releaseAll(); }
            return null;
        }).get(240, TimeUnit.SECONDS);
        System.out.println("PASS: " + checks + " POH pass-2 checks; portals/exit/default exit, remove mode, stairs, doorways, floor styles and furniture functions via encrypted input.");
        System.exit(0);
    }

    // ---------------------------------------------------------------- helpers
    static Native950HousingState state(Native950ProductionThirdPassAcceptance.Fixture f) { return Native950HousingState.get(f.player); }
    static void settle(Native950ProductionThirdPassAcceptance.Fixture f) {
        if (f.player.getNextWorldTile() != null) { f.player.setLocation(f.player.getNextWorldTile()); f.player.setNextWorldTile(null); World.updateEntityRegion(f.player); f.player.loadMapRegions(); f.player.setClientHasLoadedMapRegion(); }
        f.player.resetWalkSteps(); f.player.resetMasks(); f.drain();
    }
    static void teleport(Native950ProductionThirdPassAcceptance.Fixture f, int x, int y, int z) {
        Native950Instances.releaseAll(); f.player.setNextWorldTile(null); f.player.setLocation(new WorldTile(x, y, z)); World.updateEntityRegion(f.player); f.player.loadMapRegions(); f.player.resetMasks(); f.drain();
    }
    /** Encrypted IF_BUTTON through the live router (same wire format as the housing UI acceptance). */
    static void button(Native950ProductionThirdPassAcceptance.Fixture f, int face, int component, int slot, int item, int option) {
        int[] ops = { 18, 122, 89, 100, 81 }; int hash = face << 16 | component; ByteBuf b = Unpooled.buffer(10);
        b.writeByte((ops[option - 1] + f.clientCipher.getAsInt()) & 255); b.writeMedium(item); b.writeByte(hash >>> 16); b.writeByte(hash >>> 24); b.writeByte(hash); b.writeByte(hash >>> 8); b.writeShort(slot);
        f.send(b); settle(f);
    }
    /** Chat menus page three rows at a time plus "More choices": choose absolute entry {@code index}. */
    static void pick(Native950ProductionThirdPassAcceptance.Fixture f, int index) {
        for (int page = 0; page < index / 3; page++) f.choose(3);
        f.choose(index % 3); settle(f);
    }
    static WorldObject world(int id, int x, int y, int z) {
        World.getRegion(new WorldTile(x, y, z).getRegionId(), true);
        WorldObject o = World.getObjectWithSlot(new WorldTile(x, y, z), Region.OBJECT_SLOTS[10]);
        check(o != null && o.getId() == id, "cache map has loc " + id + " at " + x + "," + y + "," + z);
        return o;
    }
    static WorldObject placed(Native950ProductionThirdPassAcceptance.Fixture f, int placementId) {
        Native950HousingState.Furniture p = state(f).furniture(placementId); Native950HousingCatalog.Furniture d = Native950HousingCatalog.furniture(p.itemId);
        WorldObject o = World.getObjectWithSlot(new WorldTile(Native950HousingScene.baseX(f.player) + p.x, Native950HousingScene.baseY(f.player) + p.y, p.z), Region.OBJECT_SLOTS[d.shape]);
        check(o != null && Native950HousingScene.placement(f.player, o) != null && Native950HousingScene.placement(f.player, o).id == placementId, "live scene object for placement " + placementId);
        return o;
    }
    static WorldObject local(Native950ProductionThirdPassAcceptance.Fixture f, int x, int y, int z, int type) {
        return World.getObjectWithSlot(new WorldTile(Native950HousingScene.baseX(f.player) + x, Native950HousingScene.baseY(f.player) + y, z), Region.OBJECT_SLOTS[type]);
    }
    static int placementOf(Native950HousingState s, int itemId) { for (Native950HousingState.Furniture p : s.furniture()) if (p.itemId == itemId) return p.id; return -1; }
    static boolean at(Native950ProductionThirdPassAcceptance.Fixture f, WorldTile t) { return f.player.getX() == t.getX() && f.player.getY() == t.getY() && f.player.getPlane() == t.getPlane(); }
    static void coins(Native950ProductionThirdPassAcceptance.Fixture f, int amount) { f.player.setMoneyPouchValue(0); if (amount > 0) f.give(995, amount); }
    static Native950HousingState house() {
        Native950HousingState s = Native950HousingState.EMPTY.withOwned(true).withTutorial(Native950HousingTutorial.COMPLETE);
        s = s.putRoom(new Native950HousingState.Room(s.nextId(), 1, 20, 20, 0, 0, 0, false, new int[4]));
        s = s.putFurniture(new Native950HousingState.Furniture(s.nextId(), 61881, 23, 14, 0, 2));
        return s;
    }
    static void enterOwn(Native950ProductionThirdPassAcceptance.Fixture f, boolean build) {
        teleport(f, 2939, 3223, 0); check(Native950Housing.enter(f.player, build), "owner enters own house"); settle(f);
    }

    // ---------------------------------------------------------------- 1. portals / exit portal / default exit
    static void portals(Native950ProductionThirdPassAcceptance.Fixture f) {
        f.clear(); house().commit(f.player); f.level(Skills.CONSTRUCTION, 1);
        WorldObject pollnivneach = world(139152, 3338, 3001, 0);
        teleport(f, 3340, 3003, 0); f.object(pollnivneach, 1); f.run(4); settle(f);
        check(!Native950HousingScene.inside(f.player), "Pollnivneach portal refuses Construction 1 (wiki level 20)");
        f.level(Skills.CONSTRUCTION, 20); f.object(pollnivneach, 1); f.run(4); settle(f);
        check(Native950HousingScene.inside(f.player), "Encrypted Enter house at Pollnivneach enters the same house (houses are not tied to a portal)");
        check(Native950HousingScene.localX(f.player) == 23 && Native950HousingScene.localY(f.player) == 16 && f.player.getPlane() == 0, "arrival is in front of the placed house portal (rotation 2 faces north)");
        int portalId = placementOf(state(f), 61881);
        f.object(placed(f, portalId), 1); f.run(3); settle(f);
        check(!Native950HousingScene.inside(f.player) && at(f, Native950HousingPortals.outside(Native950HousingPortals.byIndex(0))), "Exit portal op1 Exit leaves to the default exit location (Rimmington) outside its steps");
        f.level(Skills.CONSTRUCTION, 1); enterOwn(f, false);
        f.object(placed(f, portalId), 2); f.run(2); settle(f);
        pick(f, 2); f.run(2); settle(f);
        check(Native950HousingScene.inside(f.player), "Exit to another portal refuses Pollnivneach at Construction 1");
        f.object(placed(f, portalId), 2); f.run(2); settle(f); pick(f, 1); f.run(2); settle(f);
        check(!Native950HousingScene.inside(f.player) && at(f, Native950HousingPortals.outside(Native950HousingPortals.byIndex(1))), "Exit to another portal chooses Taverley");
        check(state(f).counter("portal_last") == 2, "the chosen portal is remembered as the last destination");
        enterOwn(f, false); f.object(placed(f, portalId), 3); f.run(3); settle(f);
        check(at(f, Native950HousingPortals.outside(Native950HousingPortals.byIndex(1))), "Exit to last destination returns to Taverley");
        // Estate agent: default exit location, fee and requirement.
        teleport(f, 2939, 3223, 0); f.level(Skills.CONSTRUCTION, 30); coins(f, 10000);
        NPC agent = NPC.createNative950Diagnostic(4247, new WorldTile(2940, 3223, 0)); World.addNative950Npc(agent); World.updateEntityRegion(agent);
        try {
            check(Native950HousingTutorial.handlesNpc(agent, 1), "estate agent Talk-to is routed");
            Native950HousingTutorial.interact(f.player, agent, 1); settle(f); pick(f, 0);
            pick(f, 3);
            check(state(f).counter("portal_default") == 4 && f.amount(995) == 0, "estate agent moves the default exit to Rellekka for exactly 10,000 coins");
        } finally { World.removeNPC(agent); }
        enterOwn(f, false); f.object(placed(f, portalId), 1); f.run(3); settle(f);
        check(at(f, Native950HousingPortals.outside(Native950HousingPortals.byIndex(3))), "Exit now leaves to the new default (Rellekka)");
        // World portal "Visit a friend's house" opens the native name prompt.
        WorldObject rimmington = world(139151, 2937, 3221, 0); teleport(f, 2939, 3223, 0); f.object(rimmington, 2); f.run(2); settle(f);
        check(f.player.getInterfaceManager().getInterfaceParentId(1469) == (1418 << 16 | 2), "Visit a friend's house opens the native name prompt");
        Native950HousingCommunityUi.close(f.player); f.drain();
    }

    // ---------------------------------------------------------------- 2. build mode
    static void buildMode(Native950ProductionThirdPassAcceptance.Fixture f) {
        f.clear(); house().commit(f.player); f.level(Skills.CONSTRUCTION, 99); coins(f, 0);
        enterOwn(f, false);
        check(Integer.valueOf(0).equals(f.varps.get(Native950HousingScene.BUILD_VARP)), "varp12914 is 0 outside build mode");
        button(f, 1665, 30, -1, -1, 1);
        check(Native950Housing.building(f.player) && Integer.valueOf(1).equals(f.varps.get(Native950HousingScene.BUILD_VARP)), "encrypted Build Mode sets varp12914=1 (white doorway/staircase hotspots)");
        int portalId = placementOf(state(f), 61881);
        button(f, 1665, 26, -1, -1, 1); check(Native950Housing.removing(f.player), "Remove Furniture toggles removal mode");
        f.object(placed(f, portalId), 5); f.run(8); settle(f);
        check(state(f).furniture(portalId) != null, "the house portal is never removable");
        button(f, 1665, 26, -1, -1, 1); check(!Native950Housing.removing(f.player), "Remove Furniture toggles removal mode off");
        // Move the portal into the room: the room cannot then be removed.
        Native950HousingState s = state(f); int room = s.rooms().get(0).id;
        check(Native950Housing.moveFurniture(f.player, portalId, 22, 22, 0, 0), "house portal can be moved into the room"); settle(f);
        check(!Native950Housing.removeRoom(f.player, room) && state(f).room(room) != null, "a room holding the house portal cannot be removed");
        check(Native950Housing.moveFurniture(f.player, portalId, 23, 14, 0, 2), "house portal moves back outside"); settle(f);
        // Doorway right-click in build mode: the east doorway becomes a solid wall.
        Native950HousingCatalog.Room def = Native950HousingCatalog.room(1); WorldObject east = null; int eastEdge = 1;
        for (int n = 0; n < def.doorways.length; n += 6) if (def.doorways[n + 5] - 1 == eastEdge) { int[] xy = Native950HousingScene.rotate(def.doorways[n], def.doorways[n + 1], 1, 1, def.size, 0); east = local(f, 20 + xy[0], 20 + xy[1], 0, 0); break; }
        check(east != null && east.getId() == Native950HousingScene.DOORWAY, "open doorway renders as the build-mode doorway multi-loc");
        f.object(east, 5); f.run(6); settle(f);
        pick(f, 4);
        check(state(f).room(room).door(eastEdge) == 2, "Edit doorway > Make it a solid wall");
        WorldObject wall = World.getObjectWithSlot(east, Region.OBJECT_SLOTS[0]);
        check(wall != null && wall.getId() == Native950HousingScene.SOLID, "solid wall multi-loc replaces the doorway");
        // Stairs: a Square with stairs at z0 creates the room above (double cost) with a staircase top and floor opening.
        coins(f, 2000);
        check(Native950Housing.addRoom(f.player, 1, 32, 20, 0, 0, true), "Square room with stairs"); settle(f);
        Native950HousingState after = state(f); Native950HousingState.Room lower = null, upper = null;
        for (Native950HousingState.Room r : after.rooms()) { if (r.x == 32 && r.z == 0) lower = r; if (r.x == 32 && r.z == 1) upper = r; }
        check(lower != null && lower.stairs && upper != null && f.amount(995) == 0, "stairs create the matching upper room and double the price");
        int[] c = Native950HousingScene.rotate(def.stairs[0], def.stairs[1], 2, 2, def.size, 0);
        WorldObject bottom = local(f, 32 + c[0], 20 + c[1], 0, 10), top = local(f, 32 + c[0], 20 + c[1], 1, 10);
        check(bottom != null && bottom.getId() == Native950HousingScene.STAIRS_BOTTOM && top != null && top.getId() == Native950HousingScene.STAIRS_TOP, "bottom staircase below, staircase top on the floor above");
        Object hole = RS3ClientScriptMap.getMap(def.floorModels[1]).getValues().get(0L), solid = RS3ClientScriptMap.getMap(def.floorModels[0]).getValues().get(0L);
        WorldObject upperFloor = local(f, 32, 20, 1, 22), lowerFloor = local(f, 32, 20, 0, 22);
        check(upperFloor != null && hole.equals(upperFloor.getId()) && lowerFloor != null && solid.equals(lowerFloor.getId()), "floor opening is in the upper room, the stair room keeps a solid floor");
        button(f, 1665, 30, -1, -1, 1); check(!Native950Housing.building(f.player) && Integer.valueOf(0).equals(f.varps.get(Native950HousingScene.BUILD_VARP)), "build mode off resets varp12914");
        f.player.setLocation(new WorldTile(Native950HousingScene.baseX(f.player) + 33, Native950HousingScene.baseY(f.player) + 22, 0)); World.updateEntityRegion(f.player); f.player.resetMasks();
        f.object(bottom, 1); f.run(8); settle(f);
        check(f.player.getPlane() == 1 && Native950HousingScene.inside(f.player), "encrypted Climb up reaches the upper room");
        f.object(top, 2); f.run(8); settle(f);
        check(f.player.getPlane() == 0, "encrypted Climb down on the staircase top returns to the ground floor");
        // Staircase edit: remove the room above, then build it again for the room price.
        button(f, 1665, 30, -1, -1, 1); coins(f, 1000);
        f.object(bottom, 5); f.run(6); settle(f); pick(f, 0); Native950HousingConfirmUiAcceptance.response(f,21,-1);
        check(Native950Housing.roomAbove(state(f), state(f).room(lower.id)) == null, "Edit staircase > Remove the room above");
        f.object(bottom, 5); f.run(6); settle(f); pick(f, 0);
        check(Native950Housing.roomAbove(state(f), state(f).room(lower.id)) != null && f.amount(995) == 0, "Edit staircase > Build the room above for the room price");
    }

    // ---------------------------------------------------------------- 3. floor styles / floor plans
    static void cosmetics(Native950ProductionThirdPassAcceptance.Fixture f) {
        f.clear(); house().commit(f.player); f.level(Skills.CONSTRUCTION, 35); coins(f, 10000);
        enterOwn(f, true);
        f.player.setLocation(new WorldTile(Native950HousingScene.baseX(f.player) + 24, Native950HousingScene.baseY(f.player) + 24, 0)); World.updateEntityRegion(f.player); f.player.resetMasks();
        button(f, 1665, 39, -1, -1, 1); pick(f, 1); pick(f, 1);
        Native950HousingState.Room room = state(f).rooms().get(0);
        check(room.floorStyle == 6 && f.amount(995) == 0, "Edit Current Room > Edit this room's floor > Teak plank costs 10,000 coins");
        Object teak = RS3ClientScriptMap.getMap(Native950HousingCatalog.room(1).floorModels[0]).getValues().get(6L);
        WorldObject floor = local(f, 20, 20, 0, 22);
        check(floor != null && teak.equals(floor.getId()), "the room floor mesh switches to the teak enum entry (loc " + teak + ")");
        coins(f, 15000); check(!Native950HousingCosmetics.setFloor(f.player, room.id, 7) && state(f).room(room.id).floorStyle == 6 && f.amount(995) == 15000, "Mahogany plank floor needs Construction 70");
        check(!Native950HousingCosmetics.setFloor(f.player, room.id, 2), "Terracotta paving needs its learned floor plans");
        Native950Housing.leave(f.player); settle(f); f.level(Skills.CONSTRUCTION, 70);
        f.give(Native950HousingCosmetics.TERRACOTTA_PLANS, 1);
        int learn = -1; String[] ops = ItemDefinitions.getItemDefinitions(Native950HousingCosmetics.TERRACOTTA_PLANS).inventoryOptions;
        for (int i = 0; ops != null && i < ops.length; i++) if (ops[i] != null && Native950HousingCosmetics.handlesPlan(Native950HousingCosmetics.TERRACOTTA_PLANS, ops[i])) learn = i + 1;
        check(learn > 0, "floor plans carry a cache Learn option");
        f.button(Native950HousingCosmetics.TERRACOTTA_PLANS, learn); settle(f);
        check(Native950HousingCosmetics.learnedPlan(f.player, Native950HousingCosmetics.TERRACOTTA_PLANS) && f.amount(Native950HousingCosmetics.TERRACOTTA_PLANS) == 0, "encrypted Learn consumes the floor plans and unlocks terracotta paving");
        enterOwn(f, true); check(Native950HousingCosmetics.setFloor(f.player, room.id, 2) && f.amount(995) == 0, "terracotta paving floor after learning the plans");
    }

    // ---------------------------------------------------------------- 4. furniture functions
    static Native950HousingState furnished() {
        Native950HousingState s = house();
        int[][] rows = { { 61981, 20, 21, 0 }, { 62041, 20, 22, 0 }, { 62111, 20, 25, 0 }, { 62113, 20, 26, 0 }, { 62077, 22, 22, 0 }, { 62181, 23, 22, 0 }, { 62191, 25, 22, 0 },
            { 62199, 22, 25, 0 }, { 61997, 26, 27, 1 }, { 61999, 22, 24, 0 }, { 61971, 26, 25, 0 }, { 61979, 24, 26, 0 }, { 62197, 26, 23, 0 }, { 62299, 30, 30, 0 }, { 62677, 33, 30, 0 }, { 62683, 36, 30, 0 }, { 62685, 39, 30, 0 }, { 62413, 30, 36, 0 }, { 62405, 36, 36, 0 } };
        for (int[] r : rows) s = s.putFurniture(new Native950HousingState.Furniture(s.nextId(), r[0], r[1], r[2], 0, r[3]));
        return s;
    }
    static WorldObject use(Native950ProductionThirdPassAcceptance.Fixture f, int item, int option) {
        WorldObject o = placed(f, placementOf(state(f), item)); f.object(o, option); f.run(20); settle(f); return o;
    }
    static void trip(Native950ProductionThirdPassAcceptance.Fixture f) { f.run(8); settle(f); f.run(2); settle(f); }
    static boolean near(Native950ProductionThirdPassAcceptance.Fixture f, WorldTile t) { return t != null && f.player.getPlane() == t.getPlane() && Math.abs(f.player.getX() - t.getX()) <= 2 && Math.abs(f.player.getY() - t.getY()) <= 2 && !Native950HousingScene.inside(f.player); }

    static void functions(Native950ProductionThirdPassAcceptance.Fixture f) {
        f.clear(); furnished().commit(f.player); f.level(Skills.CONSTRUCTION, 99); f.level(Skills.MAGIC, 25); coins(f, 0);
        // Attunable teak portal: 100 casts of Varrock Teleport, x5 XP, loc variant, unlimited teleports.
        f.give(556, 300); f.give(554, 100); f.give(563, 100);
        enterOwn(f, false); double magicXp = f.player.getSkills().getXp(Skills.MAGIC);
        use(f, Native950HousingTeleports.TEAK, 3); pick(f, 0);
        int portal = placementOf(state(f), Native950HousingTeleports.TEAK);
        check(state(f).counter("attune_" + portal) == 1 && f.amount(556) == 0 && f.amount(554) == 0 && f.amount(563) == 0, "Attune consumes exactly 100 casts of Varrock Teleport runes (300 air, 100 fire, 100 law)");
        check(Math.abs(f.player.getSkills().getXp(Skills.MAGIC) - magicXp - 175.0) < 0.01, "Attuning awards five times Varrock Teleport's 35 XP");
        check(placed(f, portal).getId() == 138285, "the attuned portal becomes the cache Varrock portal variant");
        use(f, Native950HousingTeleports.TEAK, 1); trip(f);
        check(near(f, Native950HousingTravel.destination(2).tile()), "attuned portal op1 teleports to Varrock");
        enterOwn(f, false); use(f, Native950HousingTeleports.TEAK, 2); trip(f);
        check(near(f, Native950HousingTravel.destination(3).tile()), "attuned portal op2 teleports to the Grand Exchange alternative");
        // Amulet of glory, Seren stone, obelisk (Wilderness confirmation), ritual marker, spirit tree, fairy ring.
        enterOwn(f, false); use(f, 62111, 1);
        // DIALOGUE-UI: the mounted glory's Rub is the retail teleport window (720), not a chat list.
        check(Native950OptionSelector.isOpen(f.player), "mounted glory Rub opens the teleport window at " + Native950HousingScene.localX(f.player) + "," + Native950HousingScene.localY(f.player));
        f.response(720, Native950OptionSelector.BUTTONS[0]); settle(f); trip(f);
        check(near(f, new WorldTile(3087, 3496, 0)), "mounted amulet of glory Rub > Edgeville");
        enterOwn(f, false); use(f, 62683, 1); pick(f, 7); trip(f);
        check(near(f, new WorldTile(2157, 3340, 1)), "Seren teleport stone > Ithell (Prifddinas, plane 1)");
        enterOwn(f, false); use(f, 62685, 2); pick(f, 0); pick(f, 0); trip(f);
        check(near(f, new WorldTile(3156, 3620, 0)), "house obelisk Choose destination > level 13 Wilderness obelisk after the Wilderness warning");
        enterOwn(f, false); use(f, 62677, 1); trip(f);
        check(near(f, Native950HousingTeleports.DAEMONHEIM.tile), "ritual marker teleports to Daemonheim");
        enterOwn(f, false); f.player.setLocation(new WorldTile(Native950HousingScene.baseX(f.player) + 29, Native950HousingScene.baseY(f.player) + 37, 0)); World.updateEntityRegion(f.player); f.player.resetMasks();
        // DIALOGUE-UI: the house spirit tree's Teleport is the Spirit Trees map (1145); row 0 is Tree Gnome Village.
        use(f, 62413, 2); check(Native950SpiritTreeMapUi.isOpen(f.player), "house spirit tree Teleport opens the Spirit Trees map");
        button(f, 1145, Native950SpiritTreeRooterUi.COMPONENTS[0], -1, -1, 1); trip(f);
        WorldTile firstTree = new WorldTile(Native950SpiritTreeRooterUi.TILES[0]);
        check(near(f, firstTree), "house spirit tree Teleport uses the spirit tree network: at " + f.player.getX() + "," + f.player.getY() + "," + f.player.getPlane() + " inside=" + Native950HousingScene.inside(f.player) + " expected " + firstTree);
        enterOwn(f, false); f.player.setLocation(new WorldTile(Native950HousingScene.baseX(f.player) + 37, Native950HousingScene.baseY(f.player) + 35, 0)); World.updateEntityRegion(f.player); f.player.resetMasks();
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON,new Item(772,1));
        use(f,62405,1);check(Native950FairyRingUi.view(f.player)!=null&&!f.player.getDialogueManager().hasDialogue(),"House Configure opens native784 without letter dialogue");
        button(f,784,57,-1,-1,1);
        use(f, 62405, 2); trip(f);
        check(near(f, Native950FairyRings.INVALID_LANDING) || near(f, Native950FairyRings.HUB.arrival), "house fairy ring Zanaris goes to Zanaris");
        // Fixture ticks do not advance the wall-clock one-tick fairy travel lock.
        f.player.unlock();
        // A world spirit tree lists "Your house" last when the player's house has a spirit tree.
        Native950SpiritTrees.Tree ge = Native950SpiritTrees.TREES[3]; teleport(f, ge.x, ge.y, ge.plane);
        WorldObject geTree = World.getRegion(new WorldTile(ge.x, ge.y, ge.plane).getRegionId()).getObjectWithType(ge.plane, ge.x & 63, ge.y & 63, ge.type);
        check(ge.placed(geTree), "Grand Exchange spirit tree is live");
        boolean stood = false;
        for (int dx = -1; dx <= 2 && !stood; dx++) for (int dy = -1; dy <= 2 && !stood; dy++) { WorldTile t = new WorldTile(ge.x + dx, ge.y + dy, 0);
            if (World.isFloorFree(0, t.getX(), t.getY(), 1)) { f.player.setLocation(t); World.updateEntityRegion(f.player); f.player.resetMasks(); stood = Native950SpiritTrees.ready(f.player, geTree); } }
        check(stood, "a free tile beside the Grand Exchange spirit tree");
        f.object(geTree, 2); f.run(2); settle(f);
        // DIALOGUE-UI: the Spirit Trees map (1145); its last row is "Other realms: Your house".
        check(Native950SpiritTreeMapUi.isOpen(f.player), "world spirit tree Teleport opens the Spirit Trees map");
        button(f, 1145, Native950SpiritTreeRooterUi.COMPONENTS[11], -1, -1, 1); f.run(4); settle(f);
        check(Native950HousingScene.inside(f.player), "world spirit tree > Your house enters the player's house");
        // Fairy ring code AKP from a world ring leads home (ring AIQ at Mudskipper Point).
        teleport(f, 2996, 3113, 0); WorldObject aiq = World.getObjectWithSlot(new WorldTile(2996, 3114, 0), Region.OBJECT_SLOTS[22]);
        check(aiq != null && Native950FairyRings.accepts(f.player, aiq, 1), "world fairy ring AIQ is live");
        f.object(aiq,1);f.run(2);settle(f);check(Native950FairyRingUi.view(f.player)!=null,"World784 opens for own-house code");button(f,784,17,-1,-1,1);button(f,784,17,-1,-1,1);button(f,784,23,-1,-1,1);settle(f);
        check(Native950HousingScene.inside(f.player), "fairy ring code AKP enters the dialler's house");
        // Lectern: tiered recipes from the cache records, Study through the encrypted loc op.
        check(Native950HousingServices.lecternRefusal(f.player, 62181, 8007) == null && Native950HousingServices.lecternRefusal(f.player, 62181, 8008) != null
            && Native950HousingServices.lecternRefusal(f.player, 62191, 8013) == null && Native950HousingServices.lecternRefusal(f.player, 62191, 8014) != null,
            "oak lectern: Varrock yes, Lumbridge no; mahogany eagle: house tablet yes, bones to bananas (demon line) no");
        use(f, 62181, 1); check(f.menu().isOpen(), "encrypted Study opens the lectern's tablet menu");
        f.menu().close();
        Native950Production.Recipe varrock = null; for (Native950Production.Recipe r : Native950HousingServices.lecternRecipes(f.player, 62181)) if (r.produced()[0].getId() == 8007) varrock = r;
        check(varrock != null, "oak lectern offers the Varrock tablet");
        f.give(1761, 1); f.give(563, 1); f.give(556, 3); f.give(554, 1); double before = f.player.getSkills().getXp(Skills.MAGIC);
        f.player.getActionManager().setAction(new Native950ProductionAction(varrock, 1)); f.run(8);
        check(f.amount(8007) == 1 && f.amount(1761) == 0 && Math.abs(f.player.getSkills().getXp(Skills.MAGIC) - before - 35.0) < 0.01, "lectern makes one Varrock tablet for 35 Magic XP from clay + runes");
        // Shelves and tool storage.
        use(f, 61981, 1); check(f.menu().isOpen(), "shelves Search opens a menu at " + Native950HousingScene.localX(f.player) + "," + Native950HousingScene.localY(f.player) + " inside=" + Native950HousingScene.inside(f.player) + " action=" + f.player.getActionManager().getAction());
        pick(f, 0); check(f.amount(7688) == 1, "wooden shelves Search > Take kettle");
        use(f, 62041, 1); pick(f, 0); check(f.amount(8794) == 1, "tool storage 1 Search > Take saw");
        check(Native950HousingServices.clockText(0).contains("00:00"), "clocks read the game time");
        // Tea: shelves + larder + sink + range, item-on-object and item-on-item through the encrypted router.
        f.clear(); f.level(Skills.COOKING, 20); f.level(Skills.CONSTRUCTION, 60); int hash = (1473 << 16) | 5;
        use(f, 61997, 1); pick(f, 0); use(f, 61997, 1); pick(f, 1); use(f, 61997, 1); pick(f, 2); use(f, 61979, 1); pick(f, 0);
        check(f.amount(7688) == 1 && f.amount(7726) == 1 && f.amount(7735) == 1 && f.amount(7738) == 1, "teak shelves 3 give kettle, gold teapot and gold-trimmed cup; the larder gives tea leaves");
        f.useObject(7688, f.slot(7688), hash, placed(f, placementOf(state(f), 61999))); f.run(20); settle(f);
        check(f.amount(7690) == 1, "kettle on the sink fills it");
        f.useObject(7690, f.slot(7690), hash, placed(f, placementOf(state(f), 61971))); f.run(20); settle(f);
        check(f.amount(7691) == 1, "full kettle on the range boils it");
        f.run(2); f.use(7738, 7726); f.run(2); settle(f); check(f.amount(7724) == 1, "tea leaves on the teapot");
        double cooking = f.player.getSkills().getXp(Skills.COOKING);
        f.use(7691, 7724); f.run(2); settle(f);
        check(f.amount(7716) == 1 && f.amount(7688) == 1 && Math.abs(f.player.getSkills().getXp(Skills.COOKING) - cooking - 52.0) < 0.01, "hot kettle on the teapot makes a pot of tea (4) for 52 Cooking XP and returns the kettle");
        f.use(7716, 7735); f.run(2); settle(f); check(f.amount(7736) == 1 && f.amount(7718) == 1, "pouring leaves a pot of tea (3) and a gold cup of tea");
        int drink = -1; String[] cupOps = ItemDefinitions.getItemDefinitions(7736).inventoryOptions;
        for (int i = 0; cupOps != null && i < cupOps.length; i++) if ("Drink".equalsIgnoreCase(cupOps[i])) drink = i + 1;
        check(drink > 0, "cup of tea has a cache Drink option"); f.button(7736, drink); f.run(2); settle(f);
        check(f.player.getSkills().getLevel(Skills.CONSTRUCTION) == 63 && f.amount(7735) == 1, "gold-trimmed cup of tea boosts Construction by 3 and returns the cup");
        // Crystal of power: a battlestaff changes element for 100 runes of the new element.
        f.clear(); f.give(1397, 1); f.give(555, 100); f.run(2);
        f.useObject(1397, f.slot(1397), hash, placed(f, placementOf(state(f), 62197))); f.run(20); settle(f); pick(f, 0);
        check(f.amount(1395) == 1 && f.amount(1397) == 0 && f.amount(555) == 0, "crystal of power turns an air battlestaff into a water battlestaff for 100 water runes");
        // Teleport to house tablet: Inside / Outside ops through the encrypted backpack click.
        String[] tabOps = ItemDefinitions.getItemDefinitions(Native950HousingTeleport.TABLET).inventoryOptions; int inside = -1, outside = -1;
        for (int i = 0; tabOps != null && i < tabOps.length; i++) { if ("Inside".equalsIgnoreCase(tabOps[i])) inside = i + 1; if ("Outside".equalsIgnoreCase(tabOps[i])) outside = i + 1; }
        check(inside > 0 && outside > 0, "Teleport to house tablet carries cache Inside and Outside options");
        teleport(f, 3212, 3424, 0); f.clear(); f.give(Native950HousingTeleport.TABLET, 2); f.level(Skills.MAGIC, 1);
        f.button(Native950HousingTeleport.TABLET, inside); f.run(6); settle(f);
        check(Native950HousingScene.inside(f.player) && f.amount(Native950HousingTeleport.TABLET) == 1, "tablet Inside teleports into the house at Magic 1 and consumes one tablet");
        f.button(Native950HousingTeleport.TABLET, outside); f.run(6); settle(f);
        check(!Native950HousingScene.inside(f.player) && f.amount(Native950HousingTeleport.TABLET) == 0 && near(f, Native950HousingPortals.defaultOutside(f.player)), "tablet Outside lands outside the default exit portal");
    }
}
