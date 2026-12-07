package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.Native950InstanceRegion;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950DynamicScene;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * End-to-end acceptance for instanced map squares on the native 950 world.
 *
 * <p>Drives a real session: the player enters a constructed instance, the emitted encrypted frame
 * is decoded and its chunk palette checked entry by entry, the copied floor is compared tile by
 * tile with the source square's collision, a copied object is opened through an encrypted object
 * click and an NPC inside is clicked through an encrypted NPC click, then leaving restores the
 * real region and a second entry reuses the freed square without leaking a region, an NPC or a
 * loaded region entry. The last section reads the session's own checkpoint back off disk and
 * proves it never records an instance tile, so an unclean shutdown cannot strand the owner.
 *
 * <p>Boots the read-only cache on an embedded channel; never authenticates, opens a listener or
 * writes an account file. The session's save store is a fresh temporary directory.
 */
public final class Native950InstanceAcceptance {
    private static int checks, frames, actions, ticks;
    /** Region-table size after one full enter/leave cycle; the second cycle must not exceed it. */
    private static int regionsAfterFirstCycle;

    /**
     * The source rectangle: 3x3 chunks of Lumbridge castle's ground floor, chunks
     * (400,401)..(402,403), i.e. tiles 3200..3223 x 3208..3231. Chosen because it holds the
     * map-placed castle door this cache is already known to carry
     * ({@code Native950ObjectNavigationAcceptance}) and open floor around it, and because its
     * middle chunk has all eight neighbours inside the copy, so its collision can be compared
     * with the source without edge effects.
     */
    private static final int SOURCE_CHUNK_X = 400, SOURCE_CHUNK_Y = 401, COPY_CHUNKS = 3;
    private static final int DESTINATION_CHUNK_X = 2, DESTINATION_CHUNK_Y = 2;
    /** Verified clear in this cache by the navigation acceptance; the instance entry point. */
    private static final int ENTRY_X = 3207, ENTRY_Y = 3216;
    /** The Lumbridge castle door: a wall placement inside the copied rectangle. */
    private static final int DOOR_X = 3207, DOOR_Y = 3217;
    /** The Lumbridge banker, verified as NPC 494 "Banker" in dumps/npcs.txt; see the fixture. */
    private static final int BANKER_ID = 494, BANKER_X = 3217, BANKER_Y = 3257;

    private Native950InstanceAcceptance() { }

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950InstanceAcceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        // A disposable profile directory: the session needs a real save store for the checkpoint
        // assertions below. No account file under players/ or data/playersaves/ is read or written.
        final Path profiles = Files.createTempDirectory("950-instance-profiles-");
        final Native950SaveStore store = new Native950SaveStore(profiles);
        Native950World world = Native950World.getInstance();
        world.execute(() -> {
            require(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(), "Fresh isolated JVM required");
            Native950Bindings table = Native950Bindings.tryLoad();
            require(table != null, "Actual 950 UI bindings failed to load");
            Native950Instances.Template template = template();
            try (Fixture f = new Fixture(table, store)) {
                int regionsBefore = World.getRegions().size();
                int authoredBefore = world.authoredNpcCount();
                Native950Instances.Instance instance = entry(f, template);
                palette(f, instance);
                collision(instance);
                objectInside(f, instance);
                npcInside(f, world, instance);
                int instanceRegionId = instance.regionId();
                exit(f, instance, regionsBefore, authoredBefore);
                reentry(f, world, template, instanceRegionId, authoredBefore);
                rotated(f);
                logout(f, world, template, regionsBefore, authoredBefore);
                timedLifetime(f, world, authoredBefore);
                bossTimedLifetime(f);
                persistence(f, store, template);
            } finally {
                Native950Instances.releaseAll();
            }
            return null;
        }).get(240, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler recorded a failure");
        System.out.println("PASS: " + checks + " instancing checks, " + frames
                + " parsed encrypted 950 frames, " + actions + " encrypted actions over " + ticks
                + " engine ticks; REBUILD_REGION published, palette decoded, copied collision equal to"
                + " the source, a copied door opened and an instanced NPC clicked, exit restored the"
                + " real region and a second entry reused the freed square with no leak, and a real"
                + " checkpoint taken while the owner stood inside recorded the tile OUTSIDE, and timed boss sessions"
                + " survived leave/logout/world-clear, rebuilt on rejoin, then expired cleanly.");
        System.out.println("Disposable instancing profile directory: " + profiles);
        System.out.println("LIMIT: under rotation, a loc whose definition is bigger than one tile moves"
                + " its anchor by the 910 DynamicRegion.translate rule, which this project cannot check"
                + " against the 950 client; those tiles are excluded from the rotation comparison and"
                + " content shipped by this stream uses rotation 0. REBUILD_REGION carries no area field,"
                + " so an instance cannot change the client's declared cache area. No live signed-in"
                + " rendering check exists in this project.");
    }

    // ---------------------------------------------------------------- template

    private static Native950Instances.Template template() {
        WorldTile entry = new WorldTile(ENTRY_X, ENTRY_Y, 0);
        World.getRegion(entry.getRegionId(), true);
        require(World.isFloorFree(0, ENTRY_X, ENTRY_Y), "Source entry tile is blocked in this cache");
        WorldObject door = World.getObjectWithSlot(new WorldTile(DOOR_X, DOOR_Y, 0), Region.OBJECT_SLOT_WALL);
        require(door != null, "No wall object at the pinned Lumbridge door tile");
        require("Door".equalsIgnoreCase(door.getDefinitions().name),
                "Object at the door tile is named " + door.getDefinitions().name + ", not Door");
        check("source rectangle verified against the live cache: entry clear, wall object is a Door (id "
                + door.getId() + ")");
        return new Native950Instances.Template("acceptance-room", entry,
                new Native950Instances.Copy(SOURCE_CHUNK_X, SOURCE_CHUNK_Y, COPY_CHUNKS, COPY_CHUNKS, 0,
                        DESTINATION_CHUNK_X, DESTINATION_CHUNK_Y, 0, 0));
    }

    private static WorldTile localEntry() {
        return new WorldTile((DESTINATION_CHUNK_X + (ENTRY_X >> 3) - SOURCE_CHUNK_X) * 8 + (ENTRY_X & 7),
                (DESTINATION_CHUNK_Y + (ENTRY_Y >> 3) - SOURCE_CHUNK_Y) * 8 + (ENTRY_Y & 7), 0);
    }

    // ---------------------------------------------------------------- entry

    private static Native950Instances.Instance entry(Fixture f, Native950Instances.Template template) {
        WorldTile before = new WorldTile(f.player);
        Native950Instances.Instance instance = Native950Instances.enter(f.player, template);
        int regionId = instance.regionId();
        int archive = com.rs.utils.Utils.getMapArchiveId(regionId >> 8, regionId & 255);
        require(!Cache.STORE.getIndexes()[5].fileExists(archive, 3)
                && !Cache.STORE.getIndexes()[5].fileExists(archive, 0),
                "Instance square " + regionId + " overlaps a real map group");
        check("allocated map square " + (regionId >> 8) + "," + (regionId & 255)
                + " which the cache defines no map group for");
        require(World.getRegions().get(Integer.valueOf(regionId)) instanceof Native950InstanceRegion,
                "The instance square is not a Native950InstanceRegion");
        require(Native950Instances.byRegion(regionId) == instance, "Region lookup lost the instance");
        require(Native950Instances.of(f.player) == instance, "Owner lookup lost the instance");
        require(instance.returnTile().getX() == before.getX() && instance.returnTile().getY() == before.getY(),
                "The instance did not record where its owner came from");
        check("one owner, one square, return tile recorded");

        try {
            Native950Instances.enter(f.player, template);
            require(false, "A second instance was granted to the same owner");
        } catch (IllegalStateException expected) {
            check("a second instance for the same owner is refused: " + expected.getMessage());
        }

        f.tick(instance);
        require(f.player.getRegionId() == regionId, "The owner did not arrive inside the instance, they are at "
                + f.player.getX() + "," + f.player.getY());
        require(Native950Instances.inside(f.player), "inside() disagrees with the owner's position");
        check("the owner walked into the instance at " + f.player.getX() + "," + f.player.getY()
                + "," + f.player.getPlane());
        return instance;
    }

    // ---------------------------------------------------------------- the wire

    private static void palette(Fixture f, Native950Instances.Instance instance) {
        int index = f.findKind(0, ServerPacket.REBUILD_REGION);
        require(index >= 0, "No REBUILD_REGION reached the wire when the owner entered");
        require(f.findKind(0, ServerPacket.REBUILD_NORMAL) < 0,
                "A static REBUILD_NORMAL was published for a player inside an instance");
        check("the entry tick published REBUILD_REGION (opcode 5) and no static rebuild");

        Native950DynamicScene.Decoded scene = Native950DynamicScene.decode(f.output.get(index).body);
        require(scene.mapSize == Native950DynamicScene.MAP_SIZE_MARKER,
                "Map size byte " + scene.mapSize + " would abort the client parser");
        require(scene.kind == Native950DynamicScene.KIND_CONSTRUCT,
                "Scene kind " + scene.kind + " is outside the accepted 0x81..0x84");
        require(scene.centreChunkX == f.player.getChunkX() && scene.centreChunkY == f.player.getChunkY(),
                "The scene centre is not the owner's own chunk; every zone packet would shift");
        Native950InstanceRegion region = instance.region();
        require(scene.baseChunkX == region.getBaseChunkX() && scene.baseChunkY == region.getBaseChunkY(),
                "The palette origin is not the instance square's own chunk origin");
        require((scene.baseChunkX & 7) == 0 && (scene.baseChunkY & 7) == 0,
                "The palette origin is not map-square aligned; the client would shift the whole palette");
        require(scene.width == Native950InstanceRegion.CHUNKS && scene.height == Native950InstanceRegion.CHUNKS,
                "The palette is not one map square");
        check("header: centre chunk " + scene.centreChunkX + "," + scene.centreChunkY + ", origin chunk "
                + scene.baseChunkX + "," + scene.baseChunkY + ", " + scene.width + "x" + scene.height);

        int mapped = 0;
        for (int plane = 0; plane < 4; plane++) {
            for (int x = 0; x < scene.width; x++) {
                for (int y = 0; y < scene.height; y++) {
                    int entry = scene.entry(plane, x, y);
                    boolean inside = plane == 0
                            && x >= DESTINATION_CHUNK_X && x < DESTINATION_CHUNK_X + COPY_CHUNKS
                            && y >= DESTINATION_CHUNK_Y && y < DESTINATION_CHUNK_Y + COPY_CHUNKS;
                    if (!inside) {
                        require(entry == Native950DynamicScene.SKIP,
                                "Slot " + plane + "/" + x + "/" + y + " outside the copy carries a source chunk");
                        continue;
                    }
                    int expected = Native950DynamicScene.paletteEntry(
                            SOURCE_CHUNK_X + (x - DESTINATION_CHUNK_X),
                            SOURCE_CHUNK_Y + (y - DESTINATION_CHUNK_Y), 0, 0);
                    require(entry == expected, "Slot " + x + "/" + y + " points at chunk "
                            + Native950DynamicScene.entryChunkX(entry) + ","
                            + Native950DynamicScene.entryChunkY(entry) + " instead of "
                            + Native950DynamicScene.entryChunkX(expected) + ","
                            + Native950DynamicScene.entryChunkY(expected));
                    mapped++;
                }
            }
        }
        require(mapped == COPY_CHUNKS * COPY_CHUNKS, "Expected " + (COPY_CHUNKS * COPY_CHUNKS)
                + " mapped chunks on the wire, decoded " + mapped);
        check("the decoded palette carries exactly the " + mapped
                + " source chunks the server copied, every other slot skipped");

        // The server's own region was built from the same palette: the two views cannot diverge.
        for (int plane = 0; plane < 4; plane++)
            for (int x = 0; x < Native950InstanceRegion.CHUNKS; x++)
                for (int y = 0; y < Native950InstanceRegion.CHUNKS; y++)
                    require(region.paletteEntry(plane, x, y) == scene.entry(plane, x, y),
                            "The server region and the published palette disagree at " + plane + "/" + x + "/" + y);
        check("the server's region and the client's palette are the same table");
    }

    // ---------------------------------------------------------------- collision

    private static void collision(Native950Instances.Instance instance) {
        // The middle chunk of the copy has all eight neighbours inside it, so nothing can clip
        // into it from a chunk that was not copied: its collision must match the source exactly.
        int sourceChunkX = SOURCE_CHUNK_X + 1, sourceChunkY = SOURCE_CHUNK_Y + 1;
        Region source = World.getRegion(((sourceChunkX >> 3) << 8) | (sourceChunkY >> 3), true);
        Region built = World.getRegion(instance.regionId(), true);
        int compared = 0, blocked = 0;
        for (int x = 0; x < 8; x++) {
            for (int y = 0; y < 8; y++) {
                int sourceX = (sourceChunkX << 3) + x, sourceY = (sourceChunkY << 3) + y;
                WorldTile inside = instance.tileOf(new WorldTile(sourceX, sourceY, 0));
                require(inside != null, "Source tile " + sourceX + "," + sourceY + " has no instance tile");
                int sourceMask = source.getMask(0, sourceX & 63, sourceY & 63);
                int instanceMask = built.getMask(0, inside.getX() & 63, inside.getY() & 63);
                require(sourceMask == instanceMask, "Collision differs at source " + sourceX + "," + sourceY
                        + " (mask " + sourceMask + ") against instance " + inside.getX() + "," + inside.getY()
                        + " (mask " + instanceMask + ")");
                require(World.isFloorFree(0, sourceX, sourceY)
                                == World.isFloorFree(0, inside.getX(), inside.getY()),
                        "Walkability differs at source " + sourceX + "," + sourceY);
                if (!World.isFloorFree(0, sourceX, sourceY)) blocked++;
                compared++;
            }
        }
        require(compared == 64, "The interior chunk was not fully compared");
        require(blocked > 0, "The interior chunk has no blocked tile, so the comparison proves nothing"
                + " about blocking; pick a source chunk that contains a wall");
        check("all 64 tiles of the interior chunk carry the source square's exact collision mask ("
                + blocked + " of them blocked)");

        // Tiles no palette entry covers stay blocked, like a void square, so the owner cannot walk
        // off the edge of their own instance.
        Native950InstanceRegion region = instance.region();
        int emptyX = (region.getBaseChunkX() << 3);
        int emptyY = (region.getBaseChunkY() << 3);
        require(region.paletteEntry(0, 0, 0) == Native950DynamicScene.SKIP, "Chunk 0/0 was expected unmapped");
        require(!World.isFloorFree(0, emptyX + 3, emptyY + 3),
                "An unmapped chunk of the instance square is walkable");
        check("unmapped chunks of the instance square stay fully blocked");
    }

    // ---------------------------------------------------------------- an object inside

    private static void objectInside(Fixture f, Native950Instances.Instance instance) {
        WorldTile doorTile = instance.tileOf(new WorldTile(DOOR_X, DOOR_Y, 0));
        require(doorTile != null, "The copied rectangle does not contain the door tile");
        WorldObject source = World.getObjectWithSlot(new WorldTile(DOOR_X, DOOR_Y, 0), Region.OBJECT_SLOT_WALL);
        WorldObject copied = World.getObjectWithSlot(doorTile, Region.OBJECT_SLOT_WALL);
        require(copied != null, "The door was not copied into the instance at "
                + doorTile.getX() + "," + doorTile.getY());
        require(copied.getId() == source.getId() && copied.getType() == source.getType()
                        && copied.getRotation() == source.getRotation(),
                "The copied door is not the same placement as the source one");
        require(!World.isSpawnedObject(copied), "The copied door was admitted as a spawned object,"
                + " which the door handler refuses on purpose");
        check("the map-placed door was copied into the instance as an original object at "
                + doorTile.getX() + "," + doorTile.getY());

        // Stand next to the copied door and open it through a real encrypted object click.
        WorldTile stand = instance.tileOf(new WorldTile(ENTRY_X, ENTRY_Y, 0));
        f.player.setLocation(stand);
        World.updateEntityRegion(f.player);
        f.tick(instance);
        int option = optionIndex(copied, "Open");
        require(option > 0, "The copied door carries no Open option");
        int before = f.output.size();
        f.object(copied, option);
        for (int i = 0; i < 12 && World.getObjectWithSlot(doorTile, Region.OBJECT_SLOT_WALL) == copied; i++)
            f.tick(instance);
        WorldObject after = World.getObjectWithSlot(doorTile, Region.OBJECT_SLOT_WALL);
        require(after == null || after.getId() != copied.getId() || after.getX() != copied.getX()
                        || after.getY() != copied.getY(),
                "The encrypted Open click did not swing the copied door");
        require(f.findKind(before, ServerPacket.LOC_ADD_CHANGE) >= 0 || f.findKind(before, ServerPacket.LOC_DEL) >= 0,
                "The swing inside the instance published no object frame");
        check("an encrypted Open click swung the copied door inside the instance and reached the wire");

        WorldObject sourceNow = World.getObjectWithSlot(new WorldTile(DOOR_X, DOOR_Y, 0), Region.OBJECT_SLOT_WALL);
        require(sourceNow != null && sourceNow.getId() == source.getId(),
                "Opening the instance's copy mutated the real Lumbridge door");
        check("the real world's door is untouched: the instance owns its own copy");
        f.assertHealthy();
    }

    // ---------------------------------------------------------------- an NPC inside

    private static void npcInside(Fixture f, Native950World world, Native950Instances.Instance instance) {
        int npcId = spawnableNamed("Hans");
        require(npcId >= 0, "No spawnable NPC named Hans in this cache");
        int authoredBefore = world.authoredNpcCount();
        NPC npc = instance.spawn(npcId, new WorldTile(ENTRY_X + 1, ENTRY_Y, 0));
        require(npc != null, "The NPC source tile is outside the instance");
        require(npc.getRegionId() == instance.regionId(),
                "The instanced NPC landed in region " + npc.getRegionId() + ", not the instance");
        require(world.isAuthoredNpc(npc), "The instanced NPC bypassed the authored-population roster");
        require(world.authoredNpcCount() == authoredBefore + 1, "The authored roster did not grow by one");
        require(instance.npcs().size() == 1, "The instance did not record its own NPC");
        check("NPC " + npcId + " (" + NPCDefinitions.getNPCDefinitions(npcId).getName() + ") placed inside the instance at "
                + npc.getX() + "," + npc.getY() + " through the authored-population channel");

        f.tick(instance);
        List<Integer> indexes = World.getRegion(instance.regionId()).getNPCsIndexes();
        require(indexes != null && indexes.contains(Integer.valueOf(npc.getIndex())),
                "The instanced NPC is not registered in the instance region's NPC index list");
        require(World.getNPCs().contains(npc), "The instanced NPC is not in the world");
        check("the instanced NPC is registered in its instance region and in the world");

        // The copied collision has to support reaching it, or an instanced NPC is decoration.
        int route = com.rs.game.route.RouteFinder.findRoute(
                com.rs.game.route.RouteFinder.WALK_ROUTEFINDER, f.player.getX(), f.player.getY(),
                f.player.getPlane(), 1, new com.rs.game.route.strategy.EntityStrategy(npc), true);
        require(route > 0 && !com.rs.game.route.RouteFinder.lastIsAlternative(),
                "No exact route to the instanced NPC across the copied collision");
        check("the owner has an exact walking route to the instanced NPC across the copied collision");

        long failuresBefore = f.session.snapshot().interactions.handlerFailures;
        f.npc(npc, 1);
        f.tick(instance);
        require(f.session.snapshot().interactions.handlerFailures == failuresBefore,
                "The encrypted NPC click inside the instance failed in the router");
        check("an encrypted NPC option-1 click inside the instance was routed without a handler failure");
        f.assertHealthy();
    }

    // ---------------------------------------------------------------- rotation

    /**
     * The same copy at map rotations 1, 2 and 3.
     *
     * <p>This is the check the audit calls the one that silently breaks. The destination mask is
     * NOT the source mask for a rotated chunk - the wall bits name a compass direction - so the
     * assertion is that every tile keeps its walkability and that every blocked <b>step</b> is
     * blocked in the rotated direction. Only the interior 6x6 of the interior chunk is used for
     * the step test, so every neighbour tile a step consults is inside the same rotated chunk:
     * the chunk grid itself is not rotated, so neighbouring chunks present different edges.
     */
    private static void rotated(Fixture f) {
        require(Native950Instances.of(f.player) == null, "The rotation checks must start outside an instance");
        for (int rotation = 1; rotation <= 3; rotation++) {
            Native950Instances.Template template = new Native950Instances.Template("rotated-" + rotation,
                    new WorldTile(ENTRY_X, ENTRY_Y, 0),
                    new Native950Instances.Copy(SOURCE_CHUNK_X, SOURCE_CHUNK_Y, COPY_CHUNKS, COPY_CHUNKS, 0,
                            DESTINATION_CHUNK_X, DESTINATION_CHUNK_Y, 0, rotation));
            int before = f.output.size();
            Native950Instances.Instance instance = Native950Instances.enter(f.player, template);
            f.tick(instance);
            int index = f.findKind(before, ServerPacket.REBUILD_REGION);
            require(index >= 0, "Rotation " + rotation + " published no dynamic scene");
            Native950DynamicScene.Decoded scene = Native950DynamicScene.decode(f.output.get(index).body);
            require(Native950DynamicScene.entryRotation(scene.entry(0, DESTINATION_CHUNK_X, DESTINATION_CHUNK_Y)) == rotation,
                    "The published palette does not carry rotation " + rotation);

            // A loc bigger than one tile moves its anchor under rotation by its own size (the
            // 910 rule DynamicRegion.translate implements), so "the same tile" is not the same
            // question for it. Those tiles are excluded here and called out in the report rather
            // than asserted against an oracle this project cannot check.
            int tiles = 0, steps = 0, blockedSteps = 0;
            for (int chunkX = SOURCE_CHUNK_X; chunkX < SOURCE_CHUNK_X + COPY_CHUNKS; chunkX++) {
                for (int chunkY = SOURCE_CHUNK_Y; chunkY < SOURCE_CHUNK_Y + COPY_CHUNKS; chunkY++) {
                    boolean[][] simple = simpleTiles(chunkX, chunkY);
                    for (int x = 0; x < 8; x++) {
                        for (int y = 0; y < 8; y++) {
                            int sourceX = (chunkX << 3) + x, sourceY = (chunkY << 3) + y;
                            WorldTile inside = instance.tileOf(new WorldTile(sourceX, sourceY, 0));
                            if (!simple[x][y]) continue;
                            require(World.isFloorFree(0, sourceX, sourceY)
                                            == World.isFloorFree(0, inside.getX(), inside.getY()),
                                    "Rotation " + rotation + ": walkability differs at " + sourceX + "," + sourceY);
                            tiles++;
                            // Only the inner 6x6: a step from a chunk's own border consults a tile
                            // in the NEXT chunk, and the chunk grid itself is not rotated, so
                            // neighbouring chunks present different edges to each other.
                            if (x == 0 || x == 7 || y == 0 || y == 7) continue;
                            for (int[] direction : new int[][]{{1, 0}, {0, 1}, {-1, 0}, {0, -1}}) {
                                int[] turned = turn(direction[0], direction[1], rotation);
                                boolean source = World.checkWalkStep(0, sourceX, sourceY, direction[0], direction[1], 1);
                                boolean copied = World.checkWalkStep(0, inside.getX(), inside.getY(), turned[0], turned[1], 1);
                                require(source == copied, "Rotation " + rotation + ": step " + direction[0] + ","
                                        + direction[1] + " from " + sourceX + "," + sourceY + " is " + source
                                        + " but the rotated step " + turned[0] + "," + turned[1] + " from "
                                        + inside.getX() + "," + inside.getY() + " is " + copied);
                                steps++;
                                if (!source) blockedSteps++;
                            }
                        }
                    }
                }
            }
            require(blockedSteps >= 4, "Rotation " + rotation + " compared only " + blockedSteps
                    + " blocked steps, too few to prove the wall bits turned");
            require(tiles >= 64, "Rotation " + rotation + " compared only " + tiles + " single-loc tiles, too few to prove anything");
            check("rotation " + rotation + ": all " + tiles
                    + " copied tiles around single-tile locs keep their walkability, and all "
                    + steps + " steps around single-tile locs (" + blockedSteps
                    + " of them blocked) are blocked in the rotated direction");
            require(Native950Instances.leave(f.player), "Could not leave the rotated instance");
            f.tick(instance);
            require(instance.released(), "The rotated instance was not released");
        }
        f.assertHealthy();
    }

    /**
     * The tiles of one source chunk whose collision comes only from single-tile locs.
     *
     * <p>A tile is excluded when any loc whose definition is bigger than 1x1 is anchored within
     * two tiles of it, because a wall's mask also lands on its neighbour.
     */
    private static boolean[][] simpleTiles(int chunkX, int chunkY) {
        boolean[][] simple = new boolean[8][8];
        for (int x = 0; x < 8; x++) java.util.Arrays.fill(simple[x], true);
        Region region = World.getRegion(((chunkX >> 3) << 8) | (chunkY >> 3), true);
        List<WorldObject> objects = region.getAllObjects();
        if (objects == null) return simple;
        for (WorldObject object : objects) {
            if (object == null || object.getPlane() != 0) continue;
            int localX = object.getXInRegion(), localY = object.getYInRegion();
            if ((localX >> 3) != (chunkX & 7) || (localY >> 3) != (chunkY & 7)) continue;
            com.rs.cache.loaders.ObjectDefinitions definitions =
                    com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(object.getId());
            if (definitions == null || (definitions.getSizeX() == 1 && definitions.getSizeY() == 1)) continue;
            for (int dx = -2; dx <= 2; dx++)
                for (int dy = -2; dy <= 2; dy++) {
                    int x = (localX & 7) + dx, y = (localY & 7) + dy;
                    if (x >= 0 && x < 8 && y >= 0 && y < 8) simple[x][y] = false;
                }
        }
        return simple;
    }

    /**
     * The linear part of {@code DynamicRegion.translate}: rotation 1 sends (x,y) to (y,7-x), so a
     * direction (dx,dy) becomes (dy,-dx); rotation 2 negates both; rotation 3 gives (-dy,dx).
     */
    private static int[] turn(int dx, int dy, int rotation) {
        if (rotation == 1) return new int[]{dy, -dx};
        if (rotation == 2) return new int[]{-dx, -dy};
        if (rotation == 3) return new int[]{-dy, dx};
        return new int[]{dx, dy};
    }

    // ---------------------------------------------------------------- exit

    private static void exit(Fixture f, Native950Instances.Instance instance,
                             int regionsBefore, int authoredBefore) {
        int regionId = instance.regionId();
        NPC inside = instance.npcs().isEmpty() ? null : instance.npcs().get(0);
        int before = f.output.size();
        require(Native950Instances.leave(f.player), "leave() did not start the owner walking out");
        require(!instance.released(), "The square was freed while its owner was still standing in it");
        f.tick(instance);
        require(instance.released(), "The instance was not released once its owner arrived outside");
        require(Native950Instances.of(f.player) == null, "The owner still owns a released instance");
        require(Native950Instances.byRegion(regionId) == null, "The released region is still registered");
        require(!(World.getRegions().get(Integer.valueOf(regionId)) instanceof Native950InstanceRegion),
                "The released square is still an instance region");
        require(World.getRegion(regionId).getAllObjects() == null
                        || World.getRegion(regionId).getAllObjects().isEmpty(),
                "The released square still holds the instance's copied objects");
        // Entering made the engine's ordinary region window load the VOID squares around the
        // instance as plain Regions, and World.getRegion re-creates a placeholder for ANY id it is
        // asked about, which the world never evicts. Those placeholders are shared world state,
        // not the instance's: what must not survive is the instance region and its contents, and
        // the second cycle below proves the total stops growing and the square is reused.
        regionsAfterFirstCycle = World.getRegions().size();
        require(inside == null || !World.getNPCs().contains(inside), "The instanced NPC outlived its instance");
        require(Native950World.getInstance().authoredNpcCount() == authoredBefore,
                "The authored roster did not return to its baseline");
        check("leaving released the square, its NPC and its roster entry");

        require(f.player.getRegionId() == instance.returnTile().getRegionId(),
                "The owner was not returned to the region they entered from");
        require(f.findKind(before, ServerPacket.REBUILD_NORMAL) >= 0,
                "Leaving did not publish a static scene for the real region");
        require(f.findKind(before, ServerPacket.REBUILD_REGION) < 0,
                "A dynamic scene was published after the instance was released");
        check("leaving republished the real region with REBUILD_NORMAL at "
                + f.player.getX() + "," + f.player.getY());
        f.assertHealthy();
    }

    // ---------------------------------------------------------------- a second entry

    private static void reentry(Fixture f, Native950World world, Native950Instances.Template template,
                                int firstRegionId, int authoredBefore) {
        int regionsAfterFirst = regionsAfterFirstCycle;
        Native950Instances.Instance second = Native950Instances.enter(f.player, template);
        f.tick(second);
        require(second.regionId() == firstRegionId, "The freed square " + firstRegionId
                + " was not reused; the allocator handed out " + second.regionId() + " instead");
        require(Native950Instances.liveCount() == 1, "More than one instance is live after a second entry");
        int index = f.findKind(0, ServerPacket.REBUILD_REGION);
        require(index >= 0, "The second entry published no dynamic scene");
        Native950DynamicScene.Decoded scene = Native950DynamicScene.decode(f.output.get(index).body);
        require(scene.baseChunkX == second.region().getBaseChunkX(),
                "The second entry's palette origin does not match its own square");
        check("a second entry built a fresh square " + (second.regionId() >> 8) + ","
                + (second.regionId() & 255) + " and published its own palette");

        int npcId = spawnableNamed("Hans");
        second.spawn(npcId, new WorldTile(ENTRY_X + 1, ENTRY_Y, 0));
        require(world.authoredNpcCount() == authoredBefore + 1, "The second instance's NPC was not admitted");
        Native950Instances.leave(f.player);
        f.tick(second);
        // Not "equal": the allocator drops the placeholder it reuses, so a second cycle can end
        // with FEWER entries than the first. What must never happen is growth.
        require(World.getRegions().size() <= regionsAfterFirst,
                "The second entry leaked a loaded region: " + World.getRegions().size()
                        + " against " + regionsAfterFirst + " after the first");
        require(world.authoredNpcCount() == authoredBefore,
                "The second instance's NPC leaked into the authored roster");
        require(Native950Instances.liveCount() == 0, "An instance survived its owner leaving");
        check("the second entry and exit reused the freed square and left the region table and the"
                + " authored roster at their baseline"
                + " (" + World.getRegions().size() + " regions, " + world.authoredNpcCount() + " authored NPCs)");
        f.assertHealthy();
    }

    // ---------------------------------------------------------------- logout

    private static void logout(Fixture f, Native950World world, Native950Instances.Template template,
                               int regionsBefore, int authoredBefore) {
        Native950Instances.Instance instance = Native950Instances.enter(f.player, template);
        f.tick(instance);
        require(f.player.getRegionId() == instance.regionId(), "The owner is not inside before the logout test");
        WorldTile back = instance.returnTile();
        int regionId = instance.regionId();
        Native950Instances.onLogout(f.player);
        require(f.player.getX() == back.getX() && f.player.getY() == back.getY()
                        && f.player.getPlane() == back.getPlane(),
                "A logout inside an instance left the saved position in the instance square");
        require(!(World.getRegions().get(Integer.valueOf(regionId)) instanceof Native950InstanceRegion),
                "A logout inside an instance leaked its square");
        require(Native950Instances.liveCount() == 0, "A logout left the instance registered");
        require(world.authoredNpcCount() == authoredBefore, "A logout leaked authored NPCs");
        check("a logout inside an instance moved the saved position back outside and released the square");

        // The per-tick sweep is the safety net for everything that moves a player without telling
        // the instance: death, a lodestone, a developer teleport.
        Native950Instances.Instance swept = Native950Instances.enter(f.player, template);
        f.tick(swept);
        require(Native950Instances.inside(f.player), "The sweep test did not start inside");
        f.player.setLocation(back);
        World.updateEntityRegion(f.player);
        f.player.loadMapRegions();
        f.tick(null);
        require(swept.released(), "The per-tick sweep did not release an instance its owner had left");
        require(!(World.getRegions().get(Integer.valueOf(swept.regionId())) instanceof Native950InstanceRegion),
                "The swept square is still an instance region");
        require(f.findKind(f.output.size() - 1, ServerPacket.REBUILD_REGION) < 0,
                "A dynamic scene followed the sweep");
        check("a teleport out of an instance is caught by the per-tick sweep, with no content hook");
        f.assertHealthy();
    }

    /** RS3 timed lifetime: an empty scene remains allocated and rejoinable until its content expires it. */
    private static void timedLifetime(Fixture f, Native950World world, int authoredBefore) {
        Native950Instances.Template timed = Native950Instances.Template.timed("timed-acceptance",
                localEntry(),
                new Native950Instances.Copy(SOURCE_CHUNK_X, SOURCE_CHUNK_Y, COPY_CHUNKS, COPY_CHUNKS, 0,
                        DESTINATION_CHUNK_X, DESTINATION_CHUNK_Y, 0, 0));
        Native950Instances.Instance instance = Native950Instances.enter(f.player, timed);
        f.tick(instance);
        int regionId = instance.regionId();
        require(instance.template().timedLifetime && instance.template().sharedLifetime,
                "The timed template did not retain its own lifetime type and shared membership");
        require(Native950Instances.inside(f.player), "The owner did not enter the timed instance");
        check("a timed template entered the same constructed-scene lifecycle as existing instances");

        int npcId = spawnableNamed("Hans");
        NPC inside = instance.spawn(npcId, new WorldTile(ENTRY_X + 1, ENTRY_Y, 0));
        require(inside != null && world.authoredNpcCount() == authoredBefore + 1,
                "The timed scene did not register its authored NPC");
        require(Native950Instances.leave(f.player), "The timed instance did not start its leave route");
        f.tick(instance);
        require(!Native950Instances.inside(f.player) && Native950Instances.of(f.player) == null,
                "Leaving did not drop timed-instance membership");
        require(!instance.released() && Native950Instances.byRegion(regionId) == instance,
                "An empty timed scene was released before its expiry");
        require(world.authoredNpcCount() == authoredBefore + 1,
                "Leaving removed content from a still-live timed scene");
        check("leaving dropped membership but retained the empty scene, NPC and region for rejoin");

        require(Native950Instances.join(f.player, instance), "The former owner could not rejoin an empty timed scene");
        f.tick(instance);
        require(Native950Instances.inside(f.player) && Native950Instances.of(f.player) == instance,
                "Rejoin did not return the player to the retained instance square");
        check("the owner rejoined the same allocated square");

        Native950Instances.onLogout(f.player);
        require(!Native950Instances.inside(f.player) && Native950Instances.of(f.player) == null,
                "Timed logout did not evacuate and drop membership");
        require(!instance.released() && Native950Instances.byRegion(regionId) == instance,
                "Timed logout released a rejoinable empty scene");
        check("logout evacuated the owner without releasing the timed scene");

        Native950Instances.join(f.player, instance);
        f.tick(instance);
        require(Native950Instances.inside(f.player), "The owner could not rejoin after logout");
        Native950Instances.expire(instance);
        require(instance.released() && Native950Instances.of(f.player) == null,
                "Explicit timed expiry did not release the instance and its membership");
        require(Native950Instances.byRegion(regionId) == null,
                "Explicit timed expiry left its region registered");
        require(world.authoredNpcCount() == authoredBefore,
                "Explicit timed expiry leaked an authored NPC");
        check("explicit expiry evacuated the owner and removed the NPC, region and membership");
        f.assertHealthy();
    }

    /** Exercises the boss-session manager on the same native instance square used by the wire acceptance. */
    private static void bossTimedLifetime(Fixture f) {
        final String key = "test:timed-instance";
        final int[] builds = {0};
        final long originalBossTick = World.currentTime;
        final WorldTile entranceTile = new WorldTile(3051, 3521, 0);
        final Native950BossEntrances.Entrance[] entrances = {
                new Native950BossEntrances.Entrance(77834, entranceTile,
                        new String[]{"Activate", "Public encounter", "Private encounter", "Join private encounter", "Rejoin last private encounter"},
                        new Native950BossEntrances.Kind[]{null, null, Native950BossEntrances.Kind.START_PRIVATE, null,
                                Native950BossEntrances.Kind.REJOIN_PRIVATE})
        };
        final Native950Instances.Template template = Native950Instances.Template.timed("boss-timed-acceptance",
                localEntry(),
                new Native950Instances.Copy(SOURCE_CHUNK_X, SOURCE_CHUNK_Y, COPY_CHUNKS, COPY_CHUNKS, 0,
                        DESTINATION_CHUNK_X, DESTINATION_CHUNK_Y, 0, 0));
        final Native950BossInstanceSpec spec = Native950BossInstanceSpec.builder(key).template(template)
                .arrival(new WorldTile(ENTRY_X, ENTRY_Y, 0)).exit(new WorldTile(3051, 3520, 0))
                .maxPlayers(1).timerMaxPlayers(1).onBuilt(s -> builds[0]++).build();
        Native950BossModule module = new Native950BossModule() {
            public String key() { return key; }
            public int[] objectIds() { return new int[]{77834}; }
            public boolean acceptsObject(Player p, WorldObject o, int option) {
                return Native950BossEntrances.accepts(this, entrances, p, o, option);
            }
            public void useObject(Player p, WorldObject o, int option) {
                Native950BossEntrances.use(this, entrances, p, o, option, spec, null, null);
            }
        };
        Native950BossRegistry.registerTestModule(module);
        Native950BossInstances.Session session = null;
        try {
            Native950BossEntrances.verify(entrances);
            WorldObject artefact = objectAt(77834, entranceTile);
            require(artefact != null && Native950BossEntrances.accepts(module, entrances, f.player, artefact, 3),
                    "The pinned KBD artefact did not claim its Private encounter option");
            check("the pinned Edgeville KBD artefact options and Private encounter route verify against the live 950 map");

            WorldTile approach = new WorldTile(3051, 3520, 0);
            World.getRegion(approach.getRegionId(), true);
            require(World.isFloorFree(0, approach.getX(), approach.getY()), "The KBD artefact approach tile is blocked");
            f.player.setLocation(approach); World.updateEntityRegion(f.player); f.player.loadMapRegions();
            f.tick(null);
            f.object(artefact, 3);
            for (int i = 0; i < 8 && Native950BossInstances.owned(f.player.getUsername(), key) == null; i++) f.tick(null);
            session = Native950BossInstances.owned(f.player.getUsername(), key);
            require(session != null && Native950BossInstances.of(f.player) == session,
                    "The encrypted Private encounter click did not create and index a boss instance");
            require(Native950Instances.of(f.player) == session.instance() && builds[0] == 1,
                    "The boss session did not create a timed native square and build its contents");
            require(session.expiresTick() - session.createdTick() == 6000L,
                    "The default boss instance lifetime was not 60 minutes on the boss clock");
            f.tick(session.instance());
            require(Native950Instances.inside(f.player), "The boss-instance owner did not arrive");
            check("Native950BossInstances.create built a 60-minute timed native square and registered its owner");

            require(Native950BossInstances.leave(f.player), "The boss-instance exit did not start");
            f.tick(session.instance());
            require(Native950BossInstances.of(f.player) == null && !session.instance().released(),
                    "Leaving did not drop session membership while retaining the instance");
            require(Native950BossInstances.owned(f.player.getUsername(), key) == session,
                    "The owner lost their rejoinable boss session");
            check("boss leave dropped membership while preserving the owner-keyed session");

            require(Native950BossInstances.rejoin(f.player, key), "The owner could not rejoin their boss session");
            f.tick(session.instance());
            require(Native950BossInstances.of(f.player) == session && builds[0] == 1,
                    "A normal rejoin rebuilt already-present contents");
            check("Rejoin reused the same instance and did not duplicate its contents");

            Native950Instances.onLogout(f.player);
            require(Native950BossInstances.of(f.player) == null && !session.instance().released(),
                    "A boss-session logout did not drop membership while retaining the square");
            Native950BossInstances.worldCleared();
            require(session.contentsLost(), "The world-teardown hook did not mark session contents lost");
            require(Native950BossInstances.rejoin(f.player, key), "The owner could not rejoin after world teardown");
            f.tick(session.instance());
            require(builds[0] == 2 && !session.contentsLost(),
                    "Contents were not rebuilt exactly once before re-entry after world teardown");
            check("world teardown retained the square and rebuilt contents once before rejoin");

            World.currentTime = session.expiresTick() - 1L;
            Native950BossInstances.tick();
            require(!session.expired() && !session.instance().released(),
                    "The session expired before its 60-minute deadline");
            World.currentTime = session.expiresTick();
            Native950BossInstances.tick();
            require(session.expired() && !session.instance().released(),
                    "Expiry released an occupied session before the grace period");
            boolean refusedExpiredBattle = false;
            try { session.open(null, null); }
            catch (IllegalStateException expected) { refusedExpiredBattle = expected.getMessage().contains("expired"); }
            require(refusedExpiredBattle, "An expired session opened another battle");
            World.currentTime = session.expiresTick() + 499L;
            Native950BossInstances.tick();
            require(!session.instance().released() && Native950BossInstances.of(f.player) == session,
                    "The expiry grace evacuated a member before five minutes");
            World.currentTime = session.expiresTick() + 500L;
            Native950BossInstances.tick();
            require(session.instance().released() && Native950BossInstances.owned(f.player.getUsername(), key) == null,
                    "The expired boss session did not release its square after the five-minute grace");
            require(f.player.getX() == 3051 && f.player.getY() == 3520 && Native950BossInstances.of(f.player) == null,
                    "Expiry did not evacuate the member to the pinned exit and drop membership");
            check("the 60-minute deadline blocked new battles; the five-minute grace then evacuated and released the session");
            f.assertHealthy();
            World.currentTime = originalBossTick;
        } finally {
            World.currentTime = originalBossTick;
            if (session != null && !session.instance().released()) {
                session.expire();
                Native950Instances.releaseAll();
                Native950BossInstances.tick();
            }
            Native950BossRegistry.unregisterTestModule(module);
        }
    }

    // ------------------------------------------------- what a checkpoint records (round 2)

    /**
     * An unclean shutdown must not be able to strand the owner.
     *
     * <p>{@code Native950Session.tickFrame} checkpoints every tick, and a kill or a crash never
     * runs {@code close()}, so the last checkpoint is whatever the tick before wrote. An instance
     * square has no group in cache index 5 - that is the only kind of square the allocator takes -
     * and {@code Native950World.attachOnWorld} refuses a saved position whose square has no group,
     * so a profile that recorded an instance tile could not log in again at all.
     *
     * <p>This drives a real session with a real {@link Native950SaveStore}, enters the instance,
     * lets the ordinary per-tick checkpoint run while the owner stands inside, then reads the file
     * back off disk. Before the round-2 fix in {@code Native950Instances.savedPositionOf} the file
     * held the instance tile and this section failed on its first assertion.
     */
    private static void persistence(Fixture f, Native950SaveStore store,
                                    Native950Instances.Template template) throws Exception {
        WorldTile outside = Native950Instances.savedPositionOf(f.player);
        require(outside.getX() == f.player.getX() && outside.getY() == f.player.getY()
                        && outside.getPlane() == f.player.getPlane(),
                "savedPositionOf moved a player who owns no instance");
        Native950Instances.Instance instance = Native950Instances.enter(f.player, template);
        f.tick(instance);
        require(f.player.getRegionId() == instance.regionId(),
                "The owner is not inside before the checkpoint test");
        long before = f.session.snapshot().checkpoints;
        // Entering no longer dirties POSITION at all, so force a write while the owner is inside:
        // this is the checkpoint an unclean shutdown would leave behind. One hitpoint dirties
        // VITALS, and the store re-encodes the whole profile - position included.
        f.player.setHitpoints(Math.max(1, f.player.getHitpoints() - 1));
        f.tick(instance);
        require(f.player.getRegionId() == instance.regionId(),
                "The owner left the instance during the checkpoint test");
        require(f.session.snapshot().checkpoints > before,
                "No checkpoint was written while the owner stood inside the instance");
        WorldTile back = instance.returnTile();
        Native950Save saved = store.load(f.player.getUsername());
        require(saved != null, "The instanced session wrote no profile to read back");
        int savedRegion = new WorldTile(saved.x(), saved.y(), saved.plane()).getRegionId();
        require(savedRegion != instance.regionId(),
                "A checkpoint taken inside the instance saved the instance square itself ("
                        + saved.x() + "," + saved.y() + "," + saved.plane() + ")");
        require(saved.x() == back.getX() && saved.y() == back.getY() && saved.plane() == back.getPlane(),
                "The checkpoint did not record the tile the owner is put back on: "
                        + saved.x() + "," + saved.y() + "," + saved.plane());
        check("a checkpoint taken while the owner stood inside the instance wrote " + saved.x() + ","
                + saved.y() + "," + saved.plane() + " - outside it - so a kill or a crash between"
                + " ticks cannot strand this character");

        // Why that matters, measured against the cache rather than asserted: these are the exact
        // two files Native950World.attachOnWorld tests before it admits a returning profile.
        require(!mapSquareExists(instance.regionId()),
                "An instance square has a map group; the allocator's own rule was violated");
        require(mapSquareExists(savedRegion),
                "The checkpointed square has no map group, so the login path would refuse it");
        check("the instance square " + (instance.regionId() >> 8) + "," + (instance.regionId() & 255)
                + " has no index-5 map group - a profile saved there is refused at admission - while"
                + " the checkpointed square " + (savedRegion >> 8) + "," + (savedRegion & 255) + " has one");

        // A world shutdown with the owner still standing inside.
        int regionId = instance.regionId();
        require(Native950Instances.releaseAll() == 1, "releaseAll did not release the live instance");
        require(f.player.getX() == back.getX() && f.player.getY() == back.getY()
                        && f.player.getPlane() == back.getPlane(),
                "releaseAll left the owner standing on the square it had just freed");
        require(!(World.getRegions().get(Integer.valueOf(regionId)) instanceof Native950InstanceRegion),
                "releaseAll left the instance region registered");
        require(Native950Instances.liveCount() == 0, "releaseAll left an instance registered");
        check("releaseAll walked an owner who was still inside back to " + back.getX() + ","
                + back.getY() + " before freeing square " + (regionId >> 8) + "," + (regionId & 255));

        f.player.loadMapRegions();
        f.tick(null);
        require(f.findKind(f.output.size() - 1, ServerPacket.REBUILD_REGION) < 0,
                "A dynamic scene followed the release");
        Native950Save after = store.load(f.player.getUsername());
        require(after != null && after.x() == f.player.getX() && after.y() == f.player.getY()
                        && after.plane() == f.player.getPlane(),
                "Outside an instance the checkpoint no longer records the player's own position");
        check("outside an instance the checkpoint records the player's own tile exactly as before"
                + " (" + after.x() + "," + after.y() + "," + after.plane() + ")");
        f.assertHealthy();
    }

    /** The login path's own test: a returning profile needs both index-5 files for its square. */
    private static boolean mapSquareExists(int regionId) {
        com.rs.cache.filestore.store.Index index = Cache.STORE.getIndexes()[5];
        int archive = com.rs.utils.Utils.getMapArchiveId(regionId >> 8, regionId & 255);
        return index.fileExists(archive, 3) && index.fileExists(archive, 0);
    }

    // ---------------------------------------------------------------- helpers

    private static int spawnableNamed(String name) {
        for (int id = 0; id < 40000; id++) {
            NPCDefinitions definitions;
            try { definitions = NPCDefinitions.getNPCDefinitions(id); } catch (Throwable ignored) { continue; }
            if (definitions == null || definitions.getName() == null) continue;
            if (!name.equalsIgnoreCase(definitions.getName())) continue;
            try {
                NPC.createNative950Diagnostic(id, new WorldTile(ENTRY_X, ENTRY_Y, 0));
                return id;
            } catch (RuntimeException notSpawnable) { /* try the next form */ }
        }
        return -1;
    }

    private static int optionIndex(WorldObject object, String option) {
        String[] options = object.getDefinitions().options;
        if (options == null) return -1;
        for (int i = 0; i < options.length; i++) if (option.equalsIgnoreCase(options[i])) return i + 1;
        return -1;
    }

    private static WorldObject objectAt(int id, WorldTile tile) {
        World.getRegion(tile.getRegionId(), true);
        for (int type = 0; type <= 22; type++) {
            WorldObject object = World.getObjectWithType(tile, type);
            if (object != null && object.getId() == id) return object;
        }
        return null;
    }

    private static void check(String what) { checks++; System.out.println("PASS: " + what); }

    static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    // ---------------------------------------------------------------- fixture

    static final class Frame {
        final ServerPacket kind; final byte[] body;
        Frame(ServerPacket kind, byte[] body) { this.kind = kind; this.body = body; }
    }

    static final class Fixture implements AutoCloseable {
        final int[] incoming = {9, 5, 0, 31}, outgoing = {59, 55, 50, 81};
        final Native950Isaac inputCipher = new Native950Isaac(incoming), outputCipher = new Native950Isaac(outgoing);
        final Native950GameTransport transport = new Native950GameTransport(
                new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Native950EntityFrames entities = new Native950EntityFrames();
        final List<Frame> output = new ArrayList<Frame>();
        final Player player;
        final Native950Session session;
        final NPC banker;

        /** No save store: the session's checkpoints are no-ops, as they were before round 2. */
        Fixture(Native950Bindings table) { this(table, null); }

        Fixture(Native950Bindings table, Native950SaveStore store) {
            player = Player.createNative950("instprobe", new WorldTile(3222, 3218, 0), channel);
            player.setActive(true); player.setRunning(true);
            Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions();
            Native950World.SceneConfig scene = new Native950World.SceneConfig(player.getX(), player.getY(),
                    player.getPlane(), 1, 7, Native950MapAreas.defaultAreaType(), 0, 0);
            // The session only builds its Native950NpcView when it is given a banker, and that
            // view is what publishes NPC_INFO and gates every NPC click. The banker itself stands
            // in the real world, far from any instance; it exists here so the NPC path is live.
            banker = NPC.createNative950Diagnostic(BANKER_ID, new WorldTile(BANKER_X, BANKER_Y, 0));
            Native950World.getInstance().addAuthoredNpc(banker, null, 0);
            // A disposable store, so the per-tick checkpoint really writes and the persistence
            // section can read the profile back off disk.
            session = new Native950Session(player, channel, transport, scene, content(table), store, null, banker);
            player.getAppearence().generateAppearenceData();
            require(player.getAppearence().getAppeareanceData() != null, "Appearance generation failed");
            Native950World.SceneConfig entry = new Native950World.SceneConfig(player.getX(), player.getY(),
                    player.getPlane(), 1, 7,
                    Native950MapAreas.areaTypeFor(player.getX(), player.getY(), scene.areaType), scene.hash1, scene.hash2);
            for (com.rs.network.protocol.modern950.Native950Packets.Packet packet
                    : entities.admit(player, entry, Collections.singletonList(player))) channel.write(packet);
            player.consumeNative950MapRefresh();
            session.ready(entities);
            drain();
            output.clear();
        }

        /** One engine tick, with the instance's NPCs as this viewer's roster. */
        void tick(Native950Instances.Instance instance) {
            ticks++;
            WorldTasksManager.processTasks();
            session.tickInput(); session.tickMove();
            List<NPC> roster = instance == null || instance.released()
                    ? Collections.<NPC>emptyList() : instance.npcs();
            entities.beginFrames(Collections.singletonList(player));
            session.tickFrame(entities, roster, Collections.singletonList(player));
            session.tickEnd();
            drain();
        }

        void object(WorldObject o, int option) {
            int[] opcodes = {34, 48, 24, 41, 73};
            ByteBuf bytes = Unpooled.buffer(10);
            bytes.writeByte((opcodes[option - 1] + inputCipher.getAsInt()) & 255);
            bytes.writeByte(o.getY() + 128); bytes.writeByte(o.getY() >>> 8);
            bytes.writeInt(o.getId());
            bytes.writeByte(o.getX() >>> 8); bytes.writeByte(o.getX() + 128);
            bytes.writeByte(0);
            send(bytes);
        }

        void npc(NPC npc, int option) {
            ByteBuf bytes = Unpooled.buffer(4);
            bytes.writeByte(((option == 1 ? 60 : 27) + inputCipher.getAsInt()) & 255);
            bytes.writeByte(0);
            bytes.writeByte(npc.getIndex() >>> 8); bytes.writeByte(npc.getIndex() + 128);
            send(bytes);
        }

        /** One dialogue option: opcode 101 with the component hash, as the client sends it. */
        void response(int interfaceId, int component) {
            ByteBuf bytes = Unpooled.buffer(7);
            bytes.writeByte((101 + inputCipher.getAsInt()) & 255);
            bytes.writeInt((interfaceId << 16) | component);
            bytes.writeByte(255); bytes.writeByte(127);
            send(bytes);
        }

        void send(ByteBuf bytes) {
            channel.writeInbound(bytes); channel.runPendingTasks();
            long before = session.snapshot().actionsDrained;
            session.tickInput();
            require(session.snapshot().actionsDrained == before + 1,
                    "Exactly one encrypted 950 action must reach session input");
            actions++;
            drain();
        }

        int findKind(int start, ServerPacket kind) {
            for (int i = Math.max(0, start); i < output.size(); i++) if (output.get(i).kind == kind) return i;
            return -1;
        }

        void assertHealthy() {
            channel.checkException();
            Native950Session.Snapshot state = session.snapshot();
            require(channel.isActive() && transport.terminalFailure() == null,
                    "Native950 transport disconnected: " + transport.terminalFailure());
            require(transport.pendingActions() == 0 && transport.unhandledFrameCount() == 0,
                    "Native950 input did not decode or drain");
            require(state.tickFailures == 0 && state.facadeStrictHits == 0,
                    "Session failed while running an instance: " + state);
        }

        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                require(message instanceof ByteBuf, "Native950 transport did not emit framed bytes");
                ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - outputCipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - outputCipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    require(kind != null, "Unknown 950 opcode or cipher mismatch " + opcode);
                    int length = kind.size();
                    if (length == -1) length = bytes.readUnsignedByte();
                    else if (length == -2) length = bytes.readUnsignedShort();
                    require(length >= 0 && length <= bytes.readableBytes(), "Invalid 950 frame length for " + kind);
                    byte[] body = new byte[length]; bytes.readBytes(body);
                    output.add(new Frame(kind, body)); frames++;
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
        }

        public void close() {
            entities.release(player); session.close(); channel.finishAndReleaseAll();
            Native950World.getInstance().removeAuthoredNpc(banker); World.removeNative950Npc(banker);
        }
    }

    static Native950Content content(Native950Bindings table) {
        Native950ItemCatalog items = new Native950ItemCatalog(
                Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
        int item = table.componentHash("bank", "items"), inventory = table.componentHash("bank", "inventory");
        int close = table.componentHash("bank", "close"), deposit = table.componentHash("bank", "deposit_all");
        return new Native950Content(items, new Native950Content.BankUi(item >>> 16, item & 65535,
                inventory & 65535, close & 65535, deposit & 65535, new int[11], new int[11],
                Collections.emptyList(), Collections.emptyList()),
                new Native950Content.BankerNpc(BANKER_ID, "Banker", BANKER_X, BANKER_Y, 0, 1, 1, 3));
    }
}
