package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950HunterCreatures.Row;
import com.rs.game.player.client.Native950HunterCreatures.Trap;
import com.rs.game.player.client.Native950HunterCreatures.TrapDef;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS15 hunter acceptance: real encrypted client input through a real session and real world ticks against the read-only
 * 950 (2721) cache. Sections: wrong-value fixes (penguin gate predicate, trap player sequences), the Penguin Hunter area
 * (population, Iceberg boat, ice floes, Jim and the Kgp hand-in), Puro-Puro (crop circle, magical wheat, Elnock's talk /
 * Quick-start / Exchange interface 540, imp defenders, the maze implings), the yellow salamander and the trap trigger locs
 * (LOC_ADD_CHANGE frames on the expected ticks). Fails on master: none of the Skills15 classes, rows or pins exist there.
 */
public final class Native950HunterSkills15Acceptance {
    private static int checks;
    static void require(boolean ok, String what) { checks++; if (!ok) throw new AssertionError(what); }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(900, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failed");
        System.out.println("PASS Hunter SKILLS15: " + checks + " checks (penguin gate, trap sequences, Penguin Hunter area, Puro-Puro, yellow salamander, trap trigger locs)");
        System.exit(0);
    }

    private static void run() throws Exception {
        require(Native950HunterAssets.verifyAll(), "every Hunter pin (incl. the SKILLS15 block) re-hashes against the mounted cache");
        Native950QuestTestFixture f = new Native950QuestTestFixture("hunter15", new WorldTile(2427, 4444, 0));
        try {
            wrongValues(f);
            music();
            triggers(f);
            yellow(f);
            plover(f);
            penguins(f);
            puro(f);
        } finally { f.close(); }
    }

    // ------------------------------------------------------------------ helpers

    static WorldObject object(int id, int x, int y, int plane) {
        Region r = World.getRegion(new WorldTile(x, y, plane).getRegionId(), true);
        for (int i = 0; i < 200 && r.getLoadMapStage() != 2; i++) try { Thread.sleep(50); } catch (InterruptedException e) { break; }
        for (WorldObject o : r.getAllObjects()) if (o.getId() == id && o.getX() == x && o.getY() == y && o.getPlane() == plane) return o;
        throw new AssertionError("map object " + id + " @" + x + "," + y + "," + plane + " not in the 950 map");
    }
    static void clear(Native950QuestTestFixture f) {
        f.input.walking(); f.player.getActionManager().forceStop(); f.player.unlock();
        if (f.player.getDialogueManager().getDialogue() != null) f.player.getDialogueManager().finishDialogue();
        f.clearInventory(); f.run(1); f.frames.clear();
    }
    /** Every LOC_ADD_CHANGE object id in the frames since the last clear. */
    static List<Integer> locAdds(Native950QuestTestFixture f) {
        List<Integer> ids = new ArrayList<>();
        for (Native950QuestTestFixture.Frame fr : f.frames) if (fr.kind == ServerPacket.LOC_ADD_CHANGE) {
            byte[] b = fr.body; ids.add(((b[2] & 255) << 24) | ((b[1] & 255) << 16) | ((b[4] & 255) << 8) | (b[3] & 255));
        }
        return ids;
    }
    /** A walkable Yanille tile (the trap acceptance's fixture area) with an empty floor slot and a free east neighbour. */
    static WorldTile freeTile(int skip) {
        World.getRegion(new WorldTile(2600, 3090, 0).getRegionId(), true);
        for (int dy = 0; dy <= 24; dy++) for (int dx = 0; dx <= 24; dx++) {
            WorldTile t = new WorldTile(2588 + dx, 3080 + dy, 0);
            if (World.getObjectWithSlot(t, Region.OBJECT_SLOT_FLOOR) != null || !World.isFloorFree(0, t.getX(), t.getY(), 1) || !World.isFloorFree(0, t.getX() + 1, t.getY(), 1) || Native950HunterTraps.at(t) != null) continue;
            if (skip-- > 0) continue;
            return t;
        }
        throw new AssertionError("no free fixture tile");
    }
    /** The live client's object view (as the world runs it per player): refresh -> LOC_ADD_CHANGE/LOC_DEL frames. */
    static Native950ObjectsView objects(Native950QuestTestFixture f) {
        Native950ObjectsView v = new Native950ObjectsView(Thread.currentThread(), packet -> f.channel.write(packet));
        v.refresh(f.player); f.drain(); f.frames.clear(); return v;
    }
    static void flush(Native950QuestTestFixture f, Native950ObjectsView v) { v.refresh(f.player); f.drain(); }
    static NPC npcNear(int id, WorldTile t, int distance) {
        for (NPC n : Native950World.getInstance().nativeNpcs()) if (n.getId() == id && !n.hasFinished() && n.getPlane() == t.getPlane() && n.withinDistance(t, distance)) return n;
        return null;
    }
    static int count(int id) { int c = 0; for (NPC n : Native950World.getInstance().nativeNpcs()) if (n.getId() == id && !n.hasFinished()) c++; return c; }

    // ------------------------------------------------------------------ 1. wrong values

    static void wrongValues(Native950QuestTestFixture f) {
        require(!Native950QuestRegistry.implemented(151), "Hunt for Red Raktuber is not a native quest");
        require(Native950HunterPenguins.unlocked(f.player), "WRONG fixed: a non-native quest gate stays open (one predicate)");
        require(!Native950HunterPenguins.unlocked(f.player, true), "once the quest is native, completion is enforced");
        int nets = 0, deadfalls = 0;
        for (TrapDef d : Native950HunterCreatures.traps()) {
            if (d.trap == Trap.NET) { nets++; require(d.layAnim == 5215 && d.takeAnim == 5212, "net trap player sequences 5215/5212, not the young-tree loc sequences 5267/5271 (anchor " + d.anchor + ")"); }
            if (d.trap == Trap.DEADFALL) { deadfalls++; require(d.layAnim == 5208 && d.takeAnim == 5208, "deadfall set/take 5208 (910 BOULDER_TRAP), not the kebbit sequence 5275 (anchor " + d.anchor + ")"); }
            require(Native950HunterCreatures.supported(d), "trap definition still supported " + d.trap + " " + d.anchor);
        }
        require(nets == 7 && deadfalls == 4, "seven net-trap and four deadfall anchors (boulders x2, penguin ice boulder, rockodile)");
        for (int seq : new int[]{5212, 5215}) require(Native950HunterAssets.verified("sequence", seq), "player sequence pinned " + seq);
        // A real Set-trap click on a young tree (anchor spawned beside the player, as Native950HunterTrapsAcceptance does).
        clear(f); f.player.getSkills().setLevelWithoutRefresh(Skills.HUNTER, 99);
        WorldTile stand = freeTile(0); f.move(stand.getX(), stand.getY(), 0);
        WorldObject tree = new WorldObject(19652, 10, 0, stand.transform(1, 0, 0));
        World.spawnObject(tree);
        f.give(954, 1); f.give(303, 1); f.frames.clear();
        f.objectClick(tree, 1, 19652); f.run(8);
        Native950HunterTraps.Laid laid = Native950HunterTraps.at(new WorldTile(tree));
        require(laid != null && laid.def.layAnim == 5215 && laid.def.takeAnim == 5212, "net trap built on the young tree with player sequences 5215/5212 (laid=" + laid + " at " + f.player + " msgs " + f.messages() + ")");
        Native950HunterTraps.forget(); World.removeObject(new WorldObject(laid.currentId, 10, 0, tree)); World.removeObject(tree);
    }

    static void music() {
        Native950RegionMusicCatalog c = new Native950RegionMusicCatalog();
        for (int rx = 39; rx <= 41; rx++) for (int ry = 66; ry <= 68; ry++) {
            Native950RegionMusicCatalog.Track t = c.lookup((rx << 8) | ry);
            require(t != null && "Impetuous".equals(t.name), "Puro-Puro square " + ((rx << 8) | ry) + " plays Impetuous");
        }
        Native950RegionMusicCatalog.Track ice = c.lookup(new WorldTile(2710, 4010, 1).getRegionId());
        require(ice != null && "Ice Day for Penguins".equals(ice.name), "the Penguin Hunter area plays Ice Day for Penguins");
        Native950RegionMusicCatalog.Track zanaris = c.lookup(new WorldTile(2427, 4446, 0).getRegionId());
        require(zanaris != null && "Faerie".equals(zanaris.name), "Zanaris keeps Faerie");
    }

    // ------------------------------------------------------------------ 2. trap trigger locs

    static void triggers(Native950QuestTestFixture f) {
        int[][] expect = {{19178, 19177}, {19180, 19179}, {19182, 19181}, {19184, 19183}, {19186, 19185}, {19174, 19176},
            {19654, 19655}, {19667, 19666}, {19675, 19674}, {114087, 114086}, {43479, 43478}, {19656, 19657}, {19669, 19668},
            {19677, 19676}, {28562, 28561}, {114089, 114088}, {43481, 43480}, {19226, 19225}, {104015, 104014}, {43470, 43474},
            {28557, 19188}, {19189, 19188}, {91230, 19188}, {97413, 19188}};
        for (int[] e : expect) require(Native950HunterSkills15Traps.trigger(e[0]) == e[1], "trigger loc before " + e[0] + " is " + e[1]);
        require(Native950HunterSkills15Traps.trigger(19215) == -1 && Native950HunterSkills15Traps.trigger(19335) == -1, "no invented deadfall/rabbit trigger");
        // Natural world tick: a crimson swift walks into a laid bird snare -> trigger loc now, result morph two ticks later.
        clear(f); f.player.getSkills().setLevelWithoutRefresh(Skills.HUNTER, 99);
        WorldTile tile = freeTile(3); f.move(tile.getX(), tile.getY(), 0);
        f.give(10006, 1); f.run(2);
        f.itemOption(f.slot(10006), 1); f.run(6);
        Native950HunterTraps.Laid laid = Native950HunterTraps.at(tile);
        require(laid != null && laid.armed(), "bird snare laid by the real backpack Lay option (" + f.player + " msgs " + f.messages() + " inv " + f.amount(10006) + ")");
        boolean seen = false;
        for (int attempt = 0; attempt < 40 && !seen; attempt++) {
            if (Native950HunterTraps.at(tile) == null) { f.give(10006, 1); f.move(tile.getX(), tile.getY(), 0); f.run(2); f.itemOption(f.slot(10006), 1); f.run(6); }
            laid = Native950HunterTraps.at(tile);
            NPC swift = NPC.createNative950Diagnostic(5073, tile.transform(1, 0, 0));
            Native950World.getInstance().addAuthoredNpc(swift, null, 0);
            f.run(1); Native950ObjectsView view = objects(f);
            Native950HunterTraps.tick(Native950World.getInstance().nativeNpcs());
            flush(f, view);
            if (laid.armed()) { Native950HunterSkills15.remove(swift); continue; }
            int result = laid.currentId, trig = Native950HunterSkills15Traps.trigger(result);
            require(trig > 0 && World.containsObjectWithId(tile, trig) && !World.containsObjectWithId(tile, result), "trigger loc " + trig + " shown first for result " + result);
            require(locAdds(f).contains(trig), "LOC_ADD_CHANGE carries the trigger loc " + trig + " to the client");
            f.frames.clear();
            Native950HunterTraps.tick(new ArrayList<>()); flush(f, view); require(World.containsObjectWithId(tile, trig) && !locAdds(f).contains(result), "trigger still up after one tick");
            Native950HunterTraps.tick(new ArrayList<>()); flush(f, view);
            require(World.containsObjectWithId(tile, result) && locAdds(f).contains(result), "result morph " + result + " two ticks later");
            seen = true;
            Native950HunterTraps.forget(); World.removeObject(new WorldObject(result, 10, 0, tile));
        }
        require(seen, "a natural bird-snare spring was observed");
    }

    // ------------------------------------------------------------------ 3. yellow salamander

    static void yellow(Native950QuestTestFixture f) {
        Row y = Native950HunterCreatures.forNpc(26576);
        require(y != null && y.trap == Trap.NET && y.level == 86 && y.xp == 450 && y.rewards.isEmpty() && y.bait == 0, "yellow salamander row: net trap, 86 Hunter, 450 XP, released, unbaited");
        require(Native950HunterCreatures.supported(y), "yellow salamander identity pinned");
        List<Item> loot = Native950HunterSkills15Traps.extraLoot(y, b -> 0);
        require(loot.size() == 3 && loot.get(0).getId() == 47935 && loot.get(1).getId() == 47939 && loot.get(2).getId() == 47941, "all three loot rolls (compacted hides, reinforced pelt, rib bone)");
        require(Native950HunterSkills15Traps.extraLoot(y, b -> b - 1).isEmpty(), "loot rolls miss");
        int region = new WorldTile(5500, 2162, 0).getRegionId(), before = count(26576);
        int east = new WorldTile(5509, 2163, 0).getRegionId();
        Native950HunterSkills15.populateRegion(region); Native950HunterSkills15.populateRegion(east);
        require(count(26576) - before == 11, "eleven yellow salamanders placed on Anachronia (" + (count(26576) - before) + ")");
        Native950HunterSkills15.populateRegion(region); Native950HunterSkills15.populateRegion(east);
        require(count(26576) - before == 11, "populating twice places nothing twice");
    }

    // ------------------------------------------------------------------ 3b. plover birds (rockodile)

    static void plover(Native950QuestTestFixture f) {
        clear(f);
        Row row = Native950HunterCreatures.forNpc(24493);
        require(row != null && row.trap == Trap.DEADFALL && row.level == 73 && row.xp == 578.5 && row.rewards.size() == 1 && row.rewards.get(0).id == 40302, "plover bird: 73 Hunter, 578.5 XP, plover bird item");
        int before = count(24493);
        Native950HunterSkills15.populateRegion(new WorldTile(3281, 2675, 0).getRegionId());
        require(count(24493) - before == 16, "the 16 wiki plover pins are populated (" + (count(24493) - before) + ")");
        for (NPC n : new ArrayList<>(Native950World.getInstance().nativeNpcs())) if (n.getId() == 24493 && !n.hasFinished()) Native950HunterSkills15.remove(n); // the wanderers (radius 3) would spring the test trap themselves: only the test's own bird may
        WorldObject rock = object(109405, 3279, 2678, 0);
        f.player.getSkills().setLevelWithoutRefresh(Skills.HUNTER, 72);
        f.give(946, 1); f.give(1511, 2);
        f.approach(rock); f.run(2); f.objectClick(rock, 1, 109405); f.run(6);
        require(Native950HunterTraps.at(new WorldTile(rock)) == null && f.said("You need a Hunter level of 73 to set up this trap."), "Hunter 73 gate on the rockodile (" + f.messages() + ")");
        f.player.getSkills().setLevelWithoutRefresh(Skills.HUNTER, 99);
        f.objectClick(rock, 1, 109405); f.run(6);
        WorldTile at = new WorldTile(rock);
        Native950HunterTraps.Laid laid = Native950HunterTraps.at(at);
        require(laid != null && laid.armed() && laid.currentId == 109407 && f.amount(1511) == 1, "rockodile trap set with a log (109407)");
        WorldTile beside = at.transform(-1, 0, 0);
        for (int[] d : new int[][]{{-1, 0}, {0, -1}, {-1, -1}, {1, -1}, {-1, 1}}) if (World.isFloorFree(0, at.getX() + d[0], at.getY() + d[1], 1)) { beside = at.transform(d[0], d[1], 0); break; }
        boolean caught = false;
        for (int attempt = 0; attempt < 30 && !caught; attempt++) {
            laid = Native950HunterTraps.at(at);
            if (laid == null) { f.give(1511, 1); f.objectClick(World.getObjectWithId(at, 109405), 1, 109405); f.run(6); laid = Native950HunterTraps.at(at); }
            require(laid != null && laid.armed(), "rockodile re-armed");
            NPC bird = NPC.createNative950Diagnostic(24493, beside); // a creature springs a trap from its tile or a neighbour
            Native950World.getInstance().addAuthoredNpc(bird, null, 0);
            f.run(1); Native950ObjectsView view = objects(f);
            Native950HunterTraps.tick(Native950World.getInstance().nativeNpcs()); flush(f, view);
            // A natural spring rolls the catch chance live: a catch (or a fail onto a menu-bearing morph) leaves the trap un-armed; a failed roll
            // on the rockodile puts the boulder back instead (109408 "Rockodile" publishes no menu, the deadfall rule) and the stale Laid is gone.
            require(!laid.armed() || Native950HunterTraps.at(at) == null && World.containsObjectWithId(at, 109405) && f.said("This trap has been triggered by something."),
                    "an adjacent plover springs the rockodile (caught -> trigger loc, or a failed roll restores the boulder)");
            if (laid.caught == null) { Native950HunterSkills15.remove(bird); Native950HunterTraps.tick(new ArrayList<>()); Native950HunterTraps.tick(new ArrayList<>());
                WorldObject collapsed = World.getObjectWithId(at, 109408); if (collapsed != null) { Native950HunterTraps.forget(); World.spawnObject(new WorldObject(109405, rock.getType(), rock.getRotation(), rock)); } continue; }
            caught = true;
            require(locAdds(f).contains(109409) && World.containsObjectWithId(at, 109409), "rockodile trigger loc 109409 first");
            f.frames.clear(); Native950HunterTraps.tick(new ArrayList<>()); Native950HunterTraps.tick(new ArrayList<>()); flush(f, view);
            require(World.containsObjectWithId(at, 109411) && locAdds(f).contains(109411), "then the Check form 109411");
            double xp = f.xp(Skills.HUNTER);
            WorldObject check = World.getObjectWithId(at, 109411);
            f.objectClick(check, 1, 109411); f.run(5);
            require(f.amount(40302) == 1 && Math.abs(f.xp(Skills.HUNTER) - xp - 578.5) < 0.01, "Check gives the plover bird and 578.5 XP");
        }
        require(caught, "a plover was caught within 30 natural springs");
        Native950HunterTraps.forget(); World.spawnObject(new WorldObject(109405, rock.getType(), rock.getRotation(), rock));
    }

    // ------------------------------------------------------------------ 4. Penguin Hunter area

    static void penguins(Native950QuestTestFixture f) {
        clear(f);
        int penguinRegion = new WorldTile(2710, 4010, 1).getRegionId(), jimRegion = new WorldTile(2670, 4004, 1).getRegionId();
        int before = count(8690) + count(8691) + count(8692);
        Native950HunterSkills15.populateRegion(penguinRegion); Native950HunterSkills15.populateRegion(jimRegion);
        require(count(8690) + count(8691) + count(8692) - before == 38, "the 38 wiki penguin pins are populated on plane 1");
        NPC jim = npcNear(8676, new WorldTile(2670, 4004, 1), 2);
        require(jim != null, "Jim stands at his wiki pin");
        // Boat: Rellekka -> Iceberg.
        WorldObject boat = object(21176, 2708, 3732, 0);
        f.approach(boat); f.objectClick(boat, 1, 21176); f.run(4);
        require(f.player.matches(Native950HunterSkills15Penguins.ICEBERG_LANDING), "Travel-Iceberg lands on the Iceberg (" + f.player + ")");
        // Ice floes: west shore -> penguin area, one stone a tick.
        f.move(2672, 4004, 1);
        WorldObject stone = object(43376, 2673, 4004, 1);
        f.objectClick(stone, 1, 43376); f.run(20);
        require(f.player.getX() == 2692 && f.player.getY() == 4010 && f.player.getPlane() == 1, "hopped every floe to the penguin area (" + f.player + ")");
        // Jim: first-time briefing then the Kgp hand-in (2 Hunter XP each).
        f.move(2670, 4003, 1); f.frames.clear();
        f.npcClick(jim, 1); f.run(3);
        for (int i = 0; i < 17 && f.dialogue() != 1188; i++) { f.cont(); f.run(1); }
        require(f.dialogue() == 1188, "briefing ends on 'What do you want to do?'");
        f.choose(2); f.run(1); f.cont(); f.run(1); f.cont(); f.run(1);
        require(Native950HunterSkills15.flag(f.player, Native950HunterSkills15.FLAG_JIM_BRIEFED), "Jim's briefing is remembered");
        f.give(14833, 3); f.give(14832, 1);
        double xp = f.xp(Skills.HUNTER);
        f.npcClick(jim, 1); f.run(3); f.cont(); f.run(1);
        require(f.dialogue() == 1188, "Kgp question offers Yes/No");
        f.choose(1); f.run(1); f.cont(); f.run(1); f.cont(); f.run(1);
        require(f.amount(14833) == 0 && f.amount(14832) == 1, "every Kgp agent handed over, the ordinary penguin kept");
        require(Math.abs(f.xp(Skills.HUNTER) - xp - 6) < 0.001, "2 Hunter XP per Kgp agent");
        f.cont(); f.run(1);
        // Tickle.
        f.frames.clear(); f.npcClick(jim, 3); f.run(2);
        require(f.said("You tickle the polar bear."), "Tickle message");
        // Penguin net trap natural catch on the real Old fishing rod: trigger 43478 then Check 43479 (or fail 43480 -> 43481).
        clear(f); f.player.getSkills().setLevelWithoutRefresh(Skills.HUNTER, 99);
        WorldObject rod = object(43483, 2706, 3999, 1);
        f.give(954, 1); f.give(303, 1);
        f.approach(rod); f.objectClick(rod, 1, 43483); f.run(6);
        WorldTile rodTile = new WorldTile(rod);
        Native950HunterTraps.Laid laid = Native950HunterTraps.at(rodTile);
        require(laid != null && laid.armed() && laid.currentId == 43485, "penguin net trap set on the old fishing rod (quest gate open)");
        NPC penguin = NPC.createNative950Diagnostic(8690, rodTile.transform(1, 0, 0));
        Native950World.getInstance().addAuthoredNpc(penguin, null, 0);
        f.run(1); Native950ObjectsView view = objects(f);
        Native950HunterTraps.tick(Native950World.getInstance().nativeNpcs()); flush(f, view);
        require(!laid.armed(), "an adjacent penguin springs the net trap");
        int trig = laid.currentId == 43479 ? 43478 : 43480;
        require(locAdds(f).contains(trig), "penguin net trigger loc " + trig + " sent");
        f.frames.clear(); Native950HunterTraps.tick(new ArrayList<>()); Native950HunterTraps.tick(new ArrayList<>()); flush(f, view);
        require(locAdds(f).contains(laid.currentId) && World.containsObjectWithId(rodTile, laid.currentId), "penguin net result morph " + laid.currentId);
        Native950HunterTraps.forget(); World.spawnObject(new WorldObject(43483, rod.getType(), rod.getRotation(), rod));
        penguinTracking(f);
    }

    static void penguinTracking(Native950QuestTestFixture f) {
        clear(f);
        Native950HunterTracking.Area area = Native950HunterSkills15PenguinTracking.AREA;
        require(area != null && area.level == 45 && area.xp == 250 && area.edges.size() == 36, "penguin tracking area: 45 Hunter, 250 XP, 36 real track segments");
        for (Native950HunterTracking.Spot s : area.spots.values()) require(Native950HunterSkills15PenguinTracking.spot(object(s.objectId, s.x, s.y, 1)) == s, "tracking spot placed on plane 1: " + s.objectId + "@" + s.x + "," + s.y);
        int burrows = 0;
        for (Native950HunterTracking.Spot s : area.spots.values()) if (s.role == Native950HunterTracking.Role.BURROW) {
            burrows++;
            Native950HunterTracking.Trail t = Native950HunterTracking.plan(area, s, b -> 0);
            require(t != null && t.hide().role == Native950HunterTracking.Role.HIDE && t.edges.size() >= 2, "every burrow has a trail to a snowdrift " + s.x + "," + s.y);
        }
        require(burrows == 3, "three penguin burrows");
        f.player.getSkills().setLevelWithoutRefresh(Skills.HUNTER, 45);
        f.give(10150, 1); f.give(14832, 0 + 1); f.player.getInventory().deleteItem(14832, 1);
        Native950HunterSkills15PenguinTracking.rolls = b -> 0;
        Native950HunterTracking.Spot burrow = null;
        for (Native950HunterTracking.Spot s : area.spots.values()) if (s.role == Native950HunterTracking.Role.BURROW) { burrow = s; break; }
        WorldObject bo = object(burrow.objectId, burrow.x, burrow.y, 1);
        f.approach(bo); f.frames.clear();
        f.objectClick(bo, 1, bo.getId()); f.run(4);
        Native950HunterTracking.Trail t = Native950HunterSkills15PenguinTracking.trail(f.player);
        require(t != null && f.said("You search the burrow and find some tracks leading away from it."), "Inspect the burrow starts a private trail (" + f.messages() + ")");
        require(f.player.getVarsManager().getBitValue(t.edges.get(0).varbit) == 1, "the first segment's varbit draws the track (value 1)");
        for (int i = 1; i < t.path.size(); i++) {
            Native950HunterTracking.Spot s = t.path.get(i);
            WorldObject o = object(s.objectId, s.x, s.y, 1);
            f.approach(o); f.objectClick(o, 1, o.getId()); f.run(4);
        }
        require(t.complete() && f.said("Something is moving around in the snowdrift... it must be the penguin!"), "the trail ends in a snowdrift with the penguin");
        double xp = f.xp(Skills.HUNTER);
        Native950HunterTracking.Spot hide = t.hide();
        WorldObject ho = object(hide.objectId, hide.x, hide.y, 1);
        f.objectClick(ho, 1, ho.getId()); f.run(4);
        require(f.amount(14832) == 1 && Math.abs(f.xp(Skills.HUNTER) - xp - 250) < 0.01, "Inspecting the snowdrift again nooses a penguin: 250 XP + penguin");
        require(Native950HunterSkills15PenguinTracking.trail(f.player) == null && f.player.getVarsManager().getBitValue(t.edges.get(0).varbit) == 0, "the trail ends and its tracks are hidden again");
        Native950HunterSkills15PenguinTracking.rolls = b -> java.util.concurrent.ThreadLocalRandom.current().nextInt(b);
    }

    // ------------------------------------------------------------------ 5. Puro-Puro

    static void puro(Native950QuestTestFixture f) {
        clear(f);
        WorldObject circle = object(24991, 2427, 4446, 0);
        f.player.getSkills().setLevelWithoutRefresh(Skills.HUNTER, 16);
        f.approach(circle); f.frames.clear(); f.objectClick(circle, 1, 24991); f.run(5);
        require(!Native950HunterSkills15PuroPuro.inPuroPuro(f.player), "Hunter 16 cannot enter");
        f.player.getSkills().setLevelWithoutRefresh(Skills.HUNTER, 99);
        f.give(10025, 1); f.frames.clear(); f.objectClick(circle, 1, 24991); f.run(5);
        require(f.said("Something prevents you from entering. You think the portal is offended by your imp boxes. They're not popular on imp and impling planes."), "magic box refusal (exact wiki text)");
        require(!Native950HunterSkills15PuroPuro.inPuroPuro(f.player), "magic box keeps the player out");
        f.clearInventory(); f.frames.clear(); f.objectClick(circle, 1, 24991); f.run(5);
        require(f.player.matches(Native950HunterSkills15PuroPuro.ARRIVAL), "crop circle lands in the centre of Puro-Puro (" + f.player + ")");
        // Population: 32 imp defenders, the maze impling pool.
        int region = Native950HunterSkills15PuroPuro.ARRIVAL.getRegionId();
        for (int rx = 39; rx <= 41; rx++) for (int ry = 66; ry <= 68; ry++) Native950HunterSkills15.populateRegion((rx << 8) | ry);
        require(Native950HunterSkills15PuroPuro.defenders().size() == 32, "the 32 wiki imp defender pins");
        require(Native950HunterSkills15PuroPuro.maze().size() == Native950HunterSkills15PuroPuro.POOL, "the maze impling pool");
        for (NPC n : Native950HunterSkills15PuroPuro.maze()) {
            require(!Native950HunterSkills15PuroPuro.inCentre(n.getX(), n.getY()) && Native950HunterSkills15PuroPuro.inPuroPuro(n), "maze impling outside the centre " + n);
            require(Native950HunterRareImplings.forNpc(n.getId()).puro.contains(n.getId()), "maze implings are Puro-Puro identities " + n.getId());
        }
        // Magical wheat: efficient push (rolls pinned), 6 ticks, 4 Strength XP, exact message, lands beyond the wheat.
        Native950HunterSkills15PuroPuro.rolls = b -> 0;
        WorldObject wheat = object(25029, 2583, 4315, 0);
        f.move(2584, 4315, 0); f.frames.clear();
        f.level(Skills.STRENGTH, 99); // "0% at level 1, 39% at level 99": the efficient roll needs Strength
        double str = f.xp(Skills.STRENGTH);
        f.objectClick(wheat, 5, 25029); f.run(2);
        require(f.said("You use your strength to push through the wheat in the most efficient fashion."), "efficient push message (exact wiki text) msgs=" + f.messages());
        f.run(7);
        require(f.player.getX() == 2582 && f.player.getY() == 4315, "pushed through to the far side (" + f.player + ")");
        require(Math.abs(f.xp(Skills.STRENGTH) - str - 4) < 0.001, "efficient push gives 4 Strength XP");
        require(Native950HunterSkills15PuroPuro.pushResult(1, b -> 255) == 2 && Native950HunterSkills15PuroPuro.pushResult(99, b -> 99) == 0
            && Native950HunterSkills15PuroPuro.pushResult(99, b -> 100) == 1 && Native950HunterSkills15PuroPuro.pushResult(1, b -> 9) == 1, "push cascade thresholds (0/100 then 10/256)");
        // Elnock: first-time talk, Quick-start equipment once, Exchange interface 540.
        NPC elnock = npcNear(6070, Native950HunterSkills15PuroPuro.ARRIVAL, 12);
        if (elnock == null) { elnock = NPC.createNative950Diagnostic(6070, new WorldTile(2594, 4318, 0)); Native950World.getInstance().addAuthoredNpc(elnock, null, 0); }
        clear(f); f.approachNpc(elnock); f.frames.clear();
        f.npcClick(elnock, 1); f.run(3);
        for (int i = 0; i < 8 && f.dialogue() != 1188; i++) { f.cont(); f.run(1); }
        require(f.dialogue() == 1188 && Native950HunterSkills15.flag(f.player, Native950HunterSkills15.FLAG_ELNOCK_MET), "first-time lines then 'What do you want to ask?'");
        f.choose(1); f.run(1);
        for (int i = 0; i < 8 && f.dialogue() != 1188; i++) { f.cont(); f.run(1); }
        require(f.dialogue() == 1188, "'Where is this place?' returns to the question menu");
        f.player.getDialogueManager().finishDialogue(); f.run(1);
        f.npcClick(elnock, 5); f.run(3); f.cont(); f.run(1);
        require(f.amount(10010) == 1 && f.amount(11260) == 7, "Quick-start: a butterfly net and seven impling jars");
        f.cont(); f.run(1); f.cont(); f.run(1);
        f.npcClick(elnock, 5); f.run(3);
        require(f.amount(10010) == 1 && f.amount(11260) == 7, "spare equipment is given once");
        f.player.getDialogueManager().finishDialogue(); f.run(1);
        f.give(11238, 3); f.give(11240, 2); f.give(11242, 1);
        f.frames.clear(); f.npcClick(elnock, 4); f.run(2);
        require(Native950InventionScreens.isOpen(f.player, 540) && f.count(ServerPacket.IF_OPENSUB) > 0, "Exchange opens the cache interface 540 'Elnock's Exchange'");
        f.button(540, 37, 1, -1, -1); f.run(1);
        f.button(540, 53, 1, -1, -1); f.run(1);
        require(f.amount(11262) == 1 && f.amount(11238) == 0 && f.amount(11240) == 0 && f.amount(11242) == 0, "3 baby + 2 young + 1 gourmet -> imp repellent");
        f.give(11238, 1);
        f.button(540, 40, 1, -1, -1); f.run(1); f.button(540, 53, 1, -1, -1); f.run(1);
        require(f.amount(11238) == 0 && f.amount(11260) == 10, "any jarred impling -> 3 impling jars");
        f.button(540, 49, 1, -1, -1); f.run(1);
        require(!Native950InventionScreens.isOpen(f.player, 540), "Close shuts the exchange");
        // Trade: Elnock's Backup Supply (10 impling jars at 1 coin) on the ordinary native store screen.
        if (com.rs.utils.data.parsers.misc.ShopsDataParser.viewerFor(2370) == null) com.rs.utils.data.parsers.misc.ShopsDataParser.init(); // the server loads data/items/shops.json at boot
        f.npcClick(elnock, 3); f.run(2);
        com.rs.game.player.content.shops.ShopViewer shop = com.rs.utils.data.parsers.misc.ShopsDataParser.viewerFor(2370);
        require(shop != null && Native950ShopUi.viewing(f.player) == shop, "Trade opens Elnock's Backup Supply");
        require(shop.getMainStock().length == 1 && shop.getMainStock()[0].getId() == 11260 && shop.getMainStock()[0].getAmount() == 10 && shop.getMainStock()[0].getPrice() == 1, "stock: 10 impling jars at 1 coin (wiki StoreLine stock=10 sell=1)");
        f.player.getInterfaceManager().closeScreenInterface(); f.input.walking(); f.run(1);
        // Imp defender: evasion fails -> lowest jar freed, empty jar two steps away, baby impling respawned nearby.
        clear(f); f.move(2570, 4296, 0);
        f.give(11240, 1); f.give(11238, 1);
        NPC defender = Native950HunterSkills15PuroPuro.defenders().get(0);
        int mazeBefore = Native950HunterSkills15PuroPuro.maze().size();
        require(Native950HunterSkills15PuroPuro.defend(f.player, defender, Native950HunterSkills15PuroPuro.lowestJar(f.player), b -> b - 1), "a failed evasion frees an impling");
        require(f.amount(11238) == 0 && f.amount(11240) == 1, "the LOWEST-level jar (baby) is the one freed");
        boolean jarOnFloor = false;
        for (FloorItem fi : World.getRegion(f.player.getRegionId()).getGroundItemsSafe()) if (fi.getId() == 11260 && Math.max(Math.abs(fi.getTile().getX() - f.player.getX()), Math.abs(fi.getTile().getY() - f.player.getY())) == 2) jarOnFloor = true;
        require(jarOnFloor, "the empty jar lands two steps away");
        require(Native950HunterSkills15PuroPuro.maze().size() == mazeBefore + 1, "a freed baby impling respawns nearby");
        f.give(11262, 1);
        require(!Native950HunterSkills15PuroPuro.defend(f.player, defender, 11240, b -> 0), "imp repellent's 50% pre-roll saves the jar");
        require(f.amount(11240) == 1, "the jar is kept");
        f.give(11248, 1);
        int maze = Native950HunterSkills15PuroPuro.maze().size();
        require(Native950HunterSkills15PuroPuro.defend(f.player, defender, 11248, b -> b - 1) && Native950HunterSkills15PuroPuro.maze().size() == maze, "an eclectic impling is freed but does not respawn");
        // A caught maze impling is replaced somewhere random later (respawn hook).
        NPC caught = Native950HunterSkills15PuroPuro.maze().get(0);
        require(Native950HunterSkills15PuroPuro.captured(caught) && caught.hasFinished(), "a caught maze impling leaves the maze");
        // Exit portal back to Zanaris.
        clear(f);
        WorldObject portal = object(25014, 2591, 4319, 0);
        f.move(2591, 4318, 0); f.objectClick(portal, 1, 25014); f.run(5);
        require(f.player.matches(Native950HunterSkills15PuroPuro.ZANARIS), "the centre portal returns to the Zanaris crop circle (" + f.player + ")");
        Native950HunterSkills15PuroPuro.rolls = b -> java.util.concurrent.ThreadLocalRandom.current().nextInt(b);
    }
}
