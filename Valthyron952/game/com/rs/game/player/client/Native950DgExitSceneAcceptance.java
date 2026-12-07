package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950DynamicScene;
import com.rs.network.protocol.modern950.Native950PlayerInfo;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * DGMAP (28 September live bug): "when i leave the dungeoneering floor it puts me back outside but
 * the world is no longer loaded and when i teleport around the world the map does not load
 * although the new area npcs load".
 *
 * <p>Root cause: the floor's exit ladder expires the floor instance, and
 * {@code Native950Instances.release -> evacuate} moves every member still standing in the square
 * out with a plain {@code setLocation}. The movement phase never saw that move, so the exit tick's
 * PLAYER_INFO carried no movement for the local player while its REBUILD_NORMAL rebuilt the scene
 * around Daemonheim. Every PLAYER_INFO movement form is a delta the client adds to the position it
 * holds (950 {@code 0x14012664c..0x1401266e0}), so the client kept its player on the floor tile and
 * applied the next teleport (the exit's step to {@code outside()}) and every later one from there:
 * the player stood roughly (-3372,-3608) away from the scene for the rest of the session - flat
 * void, black minimap, NPCs (placed relative to the local player) still visible.
 *
 * <p>This program walks the user's exact route through a real session with real encrypted input
 * and real ticks - ring party, low complexity, floor 1, the real entrance, Floor Settings, a few
 * steps, the exit ladder, then teleports - and dead-reckons the client's local player from the
 * login scene's 30-bit tile hash through every PLAYER_INFO it receives, exactly as the client adds
 * them. After every step the reckoned tile must be the server's tile; on the exit tick the frame
 * after the REBUILD_NORMAL must move the local player with the absolute form and the teleport speed
 * index, by exactly the displacement from the tile the client held. It also validates every entry
 * of the floor's REBUILD_REGION palette against the 950 cache, and runs the same checks over an
 * instance left the ordinary way (by teleport) as the reference.
 */
public final class Native950DgExitSceneAcceptance {
    static int checks;
    static void check(boolean v, String label) { if (!v) throw new AssertionError(label); System.out.println("ok " + (++checks) + " " + label); }
    static void safe(Player p, int n) { Native950DgBossAcceptance.safe(p, n); }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty("native950.dungeoneering.seed", args.length > 1 ? args[1] : "20260928");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(0));
            Native950World w = Native950World.getInstance();
            w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-dg-exit-scene-acceptance-"));
            w.execute(() -> { run(w, store); return null; }).get(900, TimeUnit.SECONDS);
            System.out.println("PASS Native950DgExitSceneAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static Native950BossSeamAcceptance.Client a;

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        w.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(w, "dg-exit", 1, new int[]{61, 67, 71, 73}, Native950Dungeoneering.outside(), content, store, bank);
        try {
            Player p = a.player;
            for (int sk = 0; sk < 25; sk++) Native950KingBlackDragonAcceptance.level(p, sk, 99);
            p.getCombatDefinitions().setAutoRetaliate(false);
            seed();
            safe(p, 2);
            reckon("after login");

            reference(p);
            userRoute(p);
            exitBesideTheLadder(p);

            check(Native950DgFloor.LIVE.isEmpty() && Native950Instances.of(p) == null, "no floor or instance outlives the route");
            a.healthy("DG exit scene route");
        } finally {
            if (!a.released) { w.releaseForTest(a.session); a.released = true; }
        }
    }

    // ------------------------------------------------------------------ scenarios

    /** Reference: an ordinary instance left by teleport (Native950Instances.leave, the sweep releases it outside). */
    static void reference(Player p) {
        Native950Instances.Instance office = Native950Instances.enter(p, Native950DeathsOffice.template());
        safe(p, 2);
        Scan in = reckon("entering a reference instance");
        check(in.region != null, "the reference instance is published by REBUILD_REGION");
        Native950Instances.leave(p);
        safe(p, 3);
        Scan out = reckon("leaving the reference instance by teleport");
        check(office.released() && Native950Instances.of(p) == null && out.normal != null, "the reference instance is released after its owner teleported out");
        check(out.moveAfterRebuild != null && out.moveAfterRebuild[0] == ABSOLUTE_LONG && out.moveAfterRebuild[1] == Native950PlayerInfo.MOVEMENT_TELEPORT,
                "reference exit: the REBUILD_NORMAL tick teleports the local player " + describe(out.moveAfterRebuild));
    }

    /** The user's route: ring party, low complexity, floor 1, small, the real entrance; a few steps; the exit ladder from across the room; teleports. */
    static void userRoute(Player p) {
        Native950DgFloorAcceptance.startThroughEntrance(a, 1, 0);
        Native950DgFloor f = Native950DgFloorAcceptance.floor(p);
        check(f != null && f.floor == 1 && !f.high && f.size == 0 && f.contains(p), "the party enters a small low-complexity floor 1 through the real entrance (" + (f == null ? null : f.layout.rooms().size() + " rooms") + ")");
        Scan in = reckon("arriving on the floor");
        check(in.region != null, "the floor is published by REBUILD_REGION");
        palette(in.region, p);

        WorldTile from = new WorldTile(p);
        WorldTile to = null;
        for (int d = 3; d >= 1 && to == null; d--) for (int[] o : new int[][]{{d, -d}, {-d, d}, {d, d}, {-d, -d}})
            if (to == null && f.contains(new WorldTile(from.getX() + o[0], from.getY() + o[1], 0)) && World.isFloorFree(0, from.getX() + o[0], from.getY() + o[1]))
                to = new WorldTile(from.getX() + o[0], from.getY() + o[1], 0);
        check(to != null, "a free tile a few steps away in the starting room");
        a.walk(to.getX(), to.getY());
        safe(p, 5);
        reckon("walking on the floor");

        WorldObject exit = Native950DgPass2Acceptance.exitObject(f);
        check(exit != null && exit.getId() == Native950Dungeoneering.EXIT, "the frozen starting room has its exit ladder " + exit);
        WorldTile approach = f.approach(p, exit);
        check(!p.withinDistance(approach, 1), "the player starts the climb from across the room, as the user did (" + p + " -> " + approach + ")");
        climb(p, f, exit, "the exit ladder from across the room");

        a.move(new WorldTile(1084, 1768, 1));
        safe(p, 2);
        Scan um = reckon("teleporting to Um after the floor");
        check(um.normal != null && um.normal[2] == Native950MapAreas.areaTypeFor(1084, 1768, Native950MapAreas.defaultAreaType()),
                "the Um scene declares Um's own map area " + (um.normal == null ? null : um.normal[2]));
        a.move(new WorldTile(3233, 3221, 0));
        safe(p, 2);
        reckon("teleporting to Lumbridge after the floor");
    }

    /** The same exit taken standing on the ladder's approach tile, so the climb can run before the movement phase. */
    static void exitBesideTheLadder(Player p) {
        Native950DgFloorAcceptance.startThroughEntrance(a, 1, 0);
        Native950DgFloor f = Native950DgFloorAcceptance.floor(p);
        check(f != null && f.contains(p), "a second floor starts");
        reckon("arriving on the second floor");
        WorldObject exit = Native950DgPass2Acceptance.exitObject(f);
        a.move(f.approach(p, exit));
        safe(p, 1);
        reckon("standing at the ladder");
        climb(p, f, exit, "the exit ladder from its approach tile");
    }

    /** Climbs the exit one tick at a time; the client's position is checked after every tick. */
    static void climb(Player p, Native950DgFloor f, WorldObject exit, String what) {
        a.object(exit, 1, exit.getId());
        Scan exitTick = null;
        for (int t = 0; t < 30 && !(Native950Dungeoneering.run(p) == null && Native950Dungeoneering.outside().matches(p)); t++) {
            safe(p, 1);
            Scan s = reckon(what + ", tick " + t);
            if (s.normal != null && exitTick == null) exitTick = s;
        }
        check(Native950Dungeoneering.run(p) == null && f.ended && Native950Dungeoneering.outside().matches(p), "climbing " + what + " leaves the dungeon: " + p);
        check(exitTick != null, "leaving the floor sends a REBUILD_NORMAL");
        check(exitTick.normal[0] == exitTick.tileX >> 3 && exitTick.normal[1] == exitTick.tileY >> 3
                        && exitTick.normal[2] == Native950MapAreas.areaTypeFor(exitTick.tileX, exitTick.tileY, Native950MapAreas.defaultAreaType()),
                "the exit REBUILD_NORMAL is centred on the player's own chunk and declares its map area (" + exitTick.normal[0] + "," + exitTick.normal[1] + " area " + exitTick.normal[2] + ")");
        // The packet property the live client broke on: the local player must move in the same tick
        // as the scene that was rebuilt around its new tile.
        int[] m = exitTick.moveAfterRebuild;
        check(m != null && (m[0] == ABSOLUTE_LONG || m[0] == ABSOLUTE_SHORT) && m[1] == Native950PlayerInfo.MOVEMENT_TELEPORT,
                what + ": the PLAYER_INFO after the exit REBUILD_NORMAL teleports the local player (absolute form, speed index 4), got " + describe(m));
        check(m[2] == exitTick.tileX - exitTick.heldX && m[3] == exitTick.tileY - exitTick.heldY && m[4] == ((exitTick.tilePlane - exitTick.heldPlane) & 3),
                what + ": the teleport delta " + m[2] + "," + m[3] + " is exactly the displacement from the tile the client held "
                        + exitTick.heldX + "," + exitTick.heldY + " to the server's " + exitTick.tileX + "," + exitTick.tileY);
    }

    /** Every palette entry of the floor must name a loadable source: a real cache square with terrain and locations, a legal plane and rotation. */
    static void palette(byte[] body, Player p) {
        Native950DynamicScene.Decoded d = Native950DynamicScene.decode(body);
        check(d.mapSize == Native950DynamicScene.MAP_SIZE_MARKER && d.kind == Native950DynamicScene.KIND_CONSTRUCT
                        && d.centreChunkX == p.getChunkX() && d.centreChunkY == p.getChunkY(),
                "the floor REBUILD_REGION header: size marker 5, kind 0x81, centred on the player's chunk");
        check((d.baseChunkX & 7) == 0 && (d.baseChunkY & 7) == 0 && d.width % 8 == 0 && d.height % 8 == 0 && d.width <= 32 && d.height <= 32,
                "the palette is square-aligned and at most four squares a side (" + d.baseChunkX + "," + d.baseChunkY + " " + d.width + "x" + d.height + ")");
        com.rs.cache.filestore.store.Index maps = Cache.STORE.getIndexes()[5];
        int mapped = 0, bad = 0;
        for (int z = 0; z < 4; z++) for (int x = 0; x < d.width; x++) for (int y = 0; y < d.height; y++) {
            int e = d.entry(z, x, y);
            if (e == Native950DynamicScene.SKIP) continue;
            mapped++;
            int cx = Native950DynamicScene.entryChunkX(e), cy = Native950DynamicScene.entryChunkY(e);
            int archive = Utils.getMapArchiveId(cx >> 3, cy >> 3);
            if (!maps.fileExists(archive, 3) || !maps.fileExists(archive, 0) || Native950MapAreas.resolvedAreaType(cx << 3, cy << 3) < 0
                    || (e & ~0x3fffffe) != 0) bad++;
        }
        check(mapped > 0 && bad == 0, "all " + mapped + " palette entries name a cache square with terrain, locations and a map area, with no stray bits");
        check(d.entry(p.getPlane(), p.getChunkX() - d.baseChunkX, p.getChunkY() - d.baseChunkY) != Native950DynamicScene.SKIP,
                "the player's own chunk is mapped");
    }

    // ------------------------------------------------------------------ the client's view

    static final int IDLE = 0, MASK_ONLY = 1, WALK = 2, RUN = 3, ABSOLUTE_SHORT = 4, ABSOLUTE_LONG = 5;
    /** Where the client believes its local player stands: seeded from the login scene, then every movement added as the client adds it. */
    static int heldX, heldY, heldPlane, cursor;

    static final class Scan {
        int[] normal;        // chunkX, chunkY, areaType of the last REBUILD_NORMAL in the scan
        byte[] region;       // the last REBUILD_REGION body
        int[] moveAfterRebuild; // the local movement in the first PLAYER_INFO after a rebuild, same tick
        int heldX, heldY, heldPlane; // what the client held before that movement
        int tileX, tileY, tilePlane; // the server tile at the end of the scan
    }

    static void seed() {
        a.drain();
        for (int i = 0; i < a.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = a.frames.get(i);
            if (f.kind != ServerPacket.REBUILD_NORMAL || f.body.length < 5000) continue;
            int hash = bits(f.body, new int[]{0}, 30);
            heldX = (hash >> 14) & 0x3fff; heldY = hash & 0x3fff; heldPlane = (hash >>> 28) & 3;
            cursor = i + 1;
            check(heldX == a.player.getX() && heldY == a.player.getY() && heldPlane == a.player.getPlane(), "the login scene's tile hash is the player's tile");
            return;
        }
        throw new AssertionError("no login scene");
    }

    /** Applies every frame since the last call and checks the client's local player is on the server's tile. */
    static Scan reckon(String when) {
        a.drain();
        int players = 0;
        for (Player other : World.getPlayers()) if (other != null) players++;
        check(players == 1, "one character in the world, so the first local PLAYER_INFO entry is the viewer's own");
        Scan s = new Scan();
        boolean rebuilt = false;
        for (; cursor < a.frames.size(); cursor++) {
            Native950BossSeamAcceptance.Frame f = a.frames.get(cursor);
            if (f.kind == ServerPacket.REBUILD_NORMAL) {
                byte[] b = f.body;
                s.normal = new int[]{((b[6] & 255) << 8) | (b[7] & 255), ((b[0] & 255) << 8) | ((b[1] - 128) & 255), ((b[8] & 255) << 8) | (b[9] & 255)};
                rebuilt = true;
            } else if (f.kind == ServerPacket.REBUILD_REGION) {
                s.region = f.body;
                rebuilt = true;
            } else if (f.kind == ServerPacket.SERVER_TICK_END) {
                rebuilt = false;
            } else if (f.kind == ServerPacket.PLAYER_INFO) {
                int[] m = localMovement(f.body);
                if (rebuilt && s.moveAfterRebuild == null) { s.moveAfterRebuild = m; s.heldX = heldX; s.heldY = heldY; s.heldPlane = heldPlane; }
                rebuilt = false;
                apply(m);
            }
        }
        Player p = a.player;
        s.tileX = p.getX(); s.tileY = p.getY(); s.tilePlane = p.getPlane();
        check(heldX == p.getX() && heldY == p.getY() && heldPlane == p.getPlane(),
                when + ": the client's local player is on the server's tile " + p.getX() + "," + p.getY() + "," + p.getPlane()
                        + " (client holds " + heldX + "," + heldY + "," + heldPlane + ")");
        return s;
    }

    static void apply(int[] m) {
        int dx = 0, dy = 0, dz = 0;
        if (m[0] == WALK || m[0] == RUN) {
            int radius = m[0] == WALK ? 1 : 2;
            boolean found = false;
            for (int x = -radius; x <= radius && !found; x++) for (int y = -radius; y <= radius && !found; y++) {
                int dir = m[0] == WALK ? Native950PlayerInfo.walkDirection(x, y) : Native950PlayerInfo.runDirection(x, y);
                if (dir == m[1]) { dx = x; dy = y; found = true; }
            }
            if (!found) throw new AssertionError("unknown direction " + describe(m));
        } else if (m[0] == ABSOLUTE_SHORT || m[0] == ABSOLUTE_LONG) {
            dx = m[2]; dy = m[3]; dz = m[4];
        }
        heldX = (heldX + dx) & 0x3fff; heldY = (heldY + dy) & 0x3fff; heldPlane = (heldPlane + dz) & 3;
    }

    /** The first local entry of the first pass, read the way the client reads it: active, mask, 2-bit form, the form's fields. */
    static int[] localMovement(byte[] body) {
        int[] at = {0};
        if (bits(body, at, 1) == 0) return new int[]{IDLE};
        bits(body, at, 1);
        int form = bits(body, at, 2);
        if (form == 0) return new int[]{MASK_ONLY};
        if (form == 1) return new int[]{WALK, bits(body, at, 3)};
        if (form == 2) return new int[]{RUN, bits(body, at, 4)};
        if (bits(body, at, 1) == 0) {
            int v = bits(body, at, 15);
            return new int[]{ABSOLUTE_SHORT, (v >> 12) & 7, signed((v >> 5) & 31, 5), signed(v & 31, 5), (v >> 10) & 3};
        }
        int speed = bits(body, at, 3), v = bits(body, at, 30);
        return new int[]{ABSOLUTE_LONG, speed, signed((v >> 14) & 0x3fff, 14), signed(v & 0x3fff, 14), (v >>> 28) & 3};
    }

    static String describe(int[] m) {
        if (m == null) return "no PLAYER_INFO";
        String[] names = {"idle", "mask-only", "walk", "run", "absolute-short", "absolute-long"};
        return names[m[0]] + java.util.Arrays.toString(java.util.Arrays.copyOfRange(m, 1, m.length));
    }

    static int signed(int value, int width) { return value >= 1 << (width - 1) ? value - (1 << width) : value; }

    static int bits(byte[] data, int[] at, int count) {
        int value = 0;
        for (int i = 0; i < count; i++, at[0]++) value = (value << 1) | ((data[at[0] >> 3] >> (7 - (at[0] & 7))) & 1);
        return value;
    }
}
