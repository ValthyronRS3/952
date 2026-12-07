package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import static com.rs.game.player.client.Native950QBrokenHome.*;
import static com.rs.game.player.client.Native950QBrokenHomeRooms.*;

/**
 * Private Broken Home instance: each door/stairs rebuilds an 8x8 shell from that room's real Gulvas
 * AABB and lands on a scenery-dense walkable tile (not empty void between islands).
 */
final class Native950QBrokenHomeInstance implements Native950QuestInstances.Callbacks {
    private static final Map<Player, Native950QBrokenHomeInstance> LIVE = new IdentityHashMap<Player, Native950QBrokenHomeInstance>();
    private static final String ATTR_LOOT = "bh-room-loot";

    final Native950QBrokenHome q;
    final Player p;
    Native950Instances.Instance instance;
    int roomId = FOYER;
    int checkpointRoom = FOYER;
    final List<WorldObject> spawned = new ArrayList<WorldObject>();
    final List<NPC> spawnedNpcs = new ArrayList<NPC>();
    /** Packed local x/y -> edge for doors spawned this room. */
    final Map<Long, Edge> doorAt = new HashMap<Long, Edge>();
    /** World tile of the middle pressure plate (stand-to-unlock), when in ANCIENT_R. */
    WorldTile middlePlate;

    private Native950QBrokenHomeInstance(Native950QBrokenHome q, Player p) {
        this.q = q; this.p = p;
    }

    static Native950QBrokenHomeInstance of(Player p) {
        Native950QBrokenHomeInstance s = LIVE.get(p);
        if (s == null || s.instance == null || s.instance.released()) return null;
        return Native950Instances.of(p) == s.instance ? s : null;
    }

    boolean inside() { return of(p) != null; }
    static boolean inMansion(Player p) { return of(p) != null; }
    int currentRoom() { return roomId; }

    static void enter(Native950QBrokenHome q, Player p) {
        if (q.stage(p) < STARTED) return;
        if (Native950Familiars.current(p) != null) {
            p.sendMessage("You can't bring a follower into the mansion.");
            return;
        }
        if (q.at(p, STARTED)) {
            if (p.getInventory().getFreeSlots() != p.getInventory().getItems().getSize()) {
                p.sendMessage("Your backpack must be empty. Use the deposit box.");
                return;
            }
            if (p.getEquipment().getItems().getUsedSlots() != 0) {
                p.sendMessage("Remove all worn equipment first.");
                return;
            }
        }
        Native950Instances.sweep(p);
        if (Native950Instances.of(p) != null) {
            p.sendMessage("You can't do that right now.");
            return;
        }
        forget(p);
        if (q.at(p, STARTED)) q.advance(p, STARTED, RAVEN);
        Native950QBrokenHomeInstance s = new Native950QBrokenHomeInstance(q, p);
        int start = resumeRoom(q, p);
        s.roomId = start;
        s.checkpointRoom = start;
        try {
            Native950Instances.Template template = templateFor(get(start));
            s.instance = Native950QuestInstances.enter(p, template, s);
        } catch (RuntimeException failed) {
            System.err.println("[Valthyron952] Broken Home enter failed: " + failed);
            p.sendMessage("The mansion door jams. Try again in a moment.");
            return;
        }
        if (s.instance == null) {
            p.sendMessage("The mansion refuses to open.");
            return;
        }
        try { s.instance.setReturnTile(p, MARIA_TILE); } catch (RuntimeException ignored) { }
        LIVE.put(p, s);
        p.heal(p.getMaxHitpoints());
        p.getTemporaryAttributtes().put(ATTR_SMOKE, 0);
        if (p.getTemporaryAttributtes().get(ATTR_START_MS) == null)
            p.getTemporaryAttributtes().put(ATTR_START_MS, System.currentTimeMillis());
        s.decorate(get(start));
        p.sendMessage("You enter Gulvas Mansion. Peek smoke-laced doors. Safe rooms save your progress.");
        q.checkpoint(p);
        q.refreshGuide(p);
    }

    private static int resumeRoom(Native950QBrokenHome q, Player p) {
        int s = q.stage(p);
        if (s >= CURSE) return SENEC_R;
        if (s >= BASEMENT) return ANCIENT_R;
        if (s >= NOOSE) return CUPBOARD_R;
        Object cp = p.getTemporaryAttributtes().get(ATTR_ROOM_CP);
        if (cp instanceof Integer) {
            int id = (Integer) cp;
            if (id >= 0 && id < ROOMS.length && ROOMS[id] != null) return id;
        }
        return FOYER;
    }

    static void leaveToMaria(Player p) {
        Native950QBrokenHomeInstance s = LIVE.get(p);
        if (s != null) {
            s.clearSpawned();
            if (s.instance != null && !s.instance.released())
                Native950Instances.expire(s.instance);
        }
        LIVE.remove(p);
        Native950QuestInstances.leave(p);
        p.setNextWorldTile(MARIA_TILE);
    }

    static void forget(Player p) {
        Native950QBrokenHomeInstance s = LIVE.remove(p);
        if (s != null) s.clearSpawned();
    }

    @Override public void released(Native950Instances.Instance i) {
        if (LIVE.get(p) == this) {
            clearSpawned();
            LIVE.remove(p);
        }
    }

    void goTo(int nextId) {
        if (nextId < 0) {
            leaveToMaria(p);
            if (q.at(p, BANISHED) || q.stage(p) >= BANISHED)
                p.sendMessage("You leave the mansion.");
            return;
        }
        if (roomId == ANCIENT_R && nextId == GEAR_R && !ancientOpen()) {
            p.sendMessage("The ancient door is sealed. Move the three southern statues, then stand on the middle pressure plate.");
            return;
        }
        Room room = get(nextId);
        clearSpawned();
        doorAt.clear();
        middlePlate = null;
        roomId = nextId;
        try {
            Native950Instances.rebuild(instance, templateFor(room), null);
        } catch (RuntimeException failed) {
            System.err.println("[Valthyron952] Broken Home room rebuild failed (" + room.name + "): " + failed);
            p.sendMessage("The doorway collapses into darkness. Try another door.");
            return;
        }
        decorate(room);
        if (room.safe) {
            checkpointRoom = nextId;
            q.saveSafeRoom(p, nextId);
        }
        if (nextId == NOOSE_PATH || nextId == CUPBOARD_R)
            p.getTemporaryAttributtes().put(ATTR_CHASE, 1);
        if (nextId == BASE_CORR || nextId == ANCIENT_R || nextId == GEAR_R)
            p.getTemporaryAttributtes().remove(ATTR_CHASE);
        onEnter(room);
        if (nextId == GEAR_R && q.at(p, BASEMENT))
            q.advance(p, BASEMENT, ANCIENT);
        q.refreshGuide(p);
    }

    private void decorate(Room room) {
        WorldTile centre = instance.entryTile();
        int cx = localX(centre), cy = localY(centre);
        int plane = centre.getPlane();
        // Asylum room already has real stairs/door/plates in the cache copy — no offset markers
        // (they were spawning into the void beside the corridor).
        boolean cacheLayout = room.id == ANCIENT_R || room.id == GEAR_R || room.id == BASE_CORR;
        if (!cacheLayout) {
            for (Edge edge : room.edges) {
                int[] off = slotOffset(edge.slot);
                int lx = clampLocal(cx + off[0]);
                int ly = clampLocal(cy + off[1]);
                int id = slotObject(edge.slot);
                WorldTile tile = instance.localTile(lx, ly, plane);
                WorldObject door = new WorldObject(id, 10, rotationFor(edge.slot), tile.getX(), tile.getY(), tile.getPlane());
                World.spawnObject(door);
                spawned.add(door);
                doorAt.put(pack(lx, ly), edge);
            }
            for (Fix fix : room.fixes) {
                int lx = clampLocal(cx + fix.dx), ly = clampLocal(cy + fix.dy);
                WorldTile tile = instance.localTile(lx, ly, plane);
                if (fix.objectId > 0) {
                    WorldObject o = new WorldObject(fix.objectId, 10, 0, tile.getX(), tile.getY(), tile.getPlane());
                    World.spawnObject(o);
                    spawned.add(o);
                }
                if (fix.npcId > 0) {
                    NPC n = instance.spawnLocal(fix.npcId, lx, ly, plane);
                    if (n != null) spawnedNpcs.add(n);
                }
            }
        }
        if (room.id == ANCIENT_R)
            bindAncientPuzzle();
        p.setNextWorldTile(instance.entryTile());
        p.sendMessage(room.name + ".");
        if (room.id == ANCIENT_R && !ancientOpen() && middlePlate != null)
            p.sendMessage("Middle pressure plate: " + middlePlate.getX() + "," + middlePlate.getY() + ","
                    + middlePlate.getPlane() + ". Stand on it to open the door and descend.");
    }

    /**
     * The five cache plates sit in a column at source x=2954, y=6198..6206 plane 1.
     * The middle one is 2954,6202. Cache statues have no Move option and block the door,
     * so standing on that plate both unlocks and descends.
     */
    private void bindAncientPuzzle() {
        middlePlate = instance.tileOf(new WorldTile(2954, 6202, 1));
        if (middlePlate == null)
            middlePlate = instance.entryTile();
        p.getTemporaryAttributtes().put(ATTR_ANCIENT_STATUES, 3);
    }

    boolean ancientOpen() {
        return p.getTemporaryAttributtes().get(ATTR_ANCIENT_OPEN) != null;
    }

    void moveAncientStatue(WorldObject o) {
        if (roomId != ANCIENT_R) return;
        if (ancientOpen()) {
            p.sendMessage("The plates are already glowing. Descend the stairs to the east.");
            return;
        }
        p.sendMessage("Stand on the middle pressure plate in front of the ancient door.");
    }

    void onStandPlate() {
        if (roomId != ANCIENT_R || ancientOpen()) return;
        if (!onAncientPlate()) return;
        p.getTemporaryAttributtes().put(ATTR_ANCIENT_OPEN, 1);
        p.sendMessage("The plates glow purple. The ancient door opens.");
        // Statues block the walk to the eastern stairs, so descend from the plate itself.
        goTo(GEAR_R);
    }

    /**
     * Whole pressure-plate circuit in front of the ancient door, not only the west column.
     * Source 2954,6202 is the column middle (this copy: local 26,26 → world 90,90,1 in region 257).
     * The tile you are on, 92,92,1 / local 28,28, is source 2956,6204 — also a plate (93645).
     */
    private boolean onAncientPlate() {
        for (int sx = 2954; sx <= 2957; sx++) {
            for (int sy = 6198; sy <= 6206; sy++) {
                WorldTile mapped = instance.tileOf(new WorldTile(sx, sy, 1));
                if (mapped != null && p.getX() == mapped.getX() && p.getY() == mapped.getY()
                        && p.getPlane() == mapped.getPlane())
                    return true;
            }
        }
        return false;
    }

    private void onEnter(Room room) {
        if (room.enterItems.length == 0 || room.enterFlag == 0) return;
        Object bag = p.getTemporaryAttributtes().get(ATTR_LOOT);
        int got = bag instanceof Integer ? (Integer) bag : 0;
        if ((got & room.enterFlag) != 0) return;
        p.getTemporaryAttributtes().put(ATTR_LOOT, got | room.enterFlag);
        for (int item : room.enterItems) {
            if (item == EYE) q.give(p, EYE, "You find an eye gem.");
            else if (item == KEY_RAVEN) q.give(p, KEY_RAVEN, "You pick up the raven key.");
            else if (item == CLOCK_HANDS) q.give(p, CLOCK_HANDS, "You pick up the clock hands.");
            else if (item == KEY_SCYTHE) q.give(p, KEY_SCYTHE, "You take the scythe key from the floor.");
            else if (item == KEY_SNAKE) q.give(p, KEY_SNAKE, "You take the snake key from the hooks.");
            else if (item == KEY_TUSKS) q.give(p, KEY_TUSKS, "You find the tusks key.");
            else if (item == KEY_CHAINS) q.give(p, KEY_CHAINS, "You find the chains key.");
            else if (item == NABOR) q.give(p, NABOR, "Nabor's notes on insanity.");
            else if (item == KEY_DAGGER) q.give(p, KEY_DAGGER, "You find the dagger key.");
            else q.give(p, item, "You pick something up.");
        }
    }

    void useDoor(WorldObject o, int option) {
        Edge edge = edgeAt(o);
        if (edge == null) edge = edgeForObject(o);
        if (edge == null) {
            p.sendMessage("That door doesn't lead anywhere.");
            return;
        }
        if (option == 2) {
            p.getTemporaryAttributtes().put(ATTR_SMOKE, 0);
            p.sendMessage("You peek. Ormod's presence fades from the threshold. It should be safe to enter.");
            return;
        }
        if (edge.smoke) {
            Object smoke = p.getTemporaryAttributtes().get(ATTR_SMOKE);
            if (smoke instanceof Integer && (Integer) smoke > 0) {
                int dmg = Math.max(10, p.getMaxHitpoints() / 10);
                p.applyHit(new com.rs.game.Hit(p, dmg, com.rs.game.Hit.HitLook.REGULAR_DAMAGE));
                p.sendMessage("Ormod lashes out through the smoke!");
                p.getTemporaryAttributtes().put(ATTR_SMOKE, 0);
            } else if (Math.random() < 0.35) {
                p.getTemporaryAttributtes().put(ATTR_SMOKE, 1);
            }
        }
        if (edge.key != 0 && !Native950QuestExchange.owns(p, edge.key)) {
            p.sendMessage("The door is locked. You need the right key.");
            return;
        }
        if (edge.key != 0)
            p.sendMessage("The key turns. The door opens.");
        goTo(edge.to);
    }

    Edge edgeAt(WorldObject o) {
        if (o == null || instance == null) return null;
        int baseX = (instance.regionId() >> 8) * 64, baseY = (instance.regionId() & 255) * 64;
        int lx = o.getX() - baseX, ly = o.getY() - baseY;
        return doorAt.get(pack(lx, ly));
    }

    /** Match rematerialized cache stairs/doors/rope to the current room's edges by object id. */
    Edge edgeForObject(WorldObject o) {
        if (o == null) return null;
        Room room = get(roomId);
        int id = o.getId();
        for (Edge edge : room.edges) {
            int want = slotObject(edge.slot);
            if (id == want) return edge;
            if (isStairs(id) && edge.slot.startsWith("STAIRS")) return edge;
            if ((id == ROPE || id == GEAR) && (edge.slot.equals("ROPE") || edge.slot.startsWith("STAIRS_UP")))
                return edge;
            if (id == CUPBOARD && edge.slot.equals("CUPBOARD")) return edge;
            if (id == PEEPHOLE && edge.slot.equals("PEEPHOLE")) return edge;
            if (id == ANCIENT_DOOR && edge.slot.startsWith("STAIRS_DOWN")) return edge;
        }
        return null;
    }

    private static boolean isStairs(int id) {
        return id == STAIRS_D || id == STAIRS_A || id == STAIRS_A0 || id == STAIRS_A2
                || id == STAIRS_D1 || id == STAIRS_D2 || id == STAIRS_USE || id == STAIRS_D3 || id == LADDER;
    }

    boolean isSpawnedDoor(WorldObject o) { return edgeAt(o) != null || edgeForObject(o) != null; }

    WorldTile guideTile() {
        if (instance == null) return MARIA_TILE;
        return instance.entryTile();
    }

    void restoreCheckpoint() {
        int room = checkpointRoom;
        Object cp = p.getTemporaryAttributtes().get(ATTR_ROOM_CP);
        if (cp instanceof Integer) room = (Integer) cp;
        if (instance == null || instance.released()) {
            LIVE.remove(p);
            p.getTemporaryAttributtes().put(ATTR_ROOM_CP, room);
            enter(q, p);
            return;
        }
        goTo(room);
    }

    private void clearSpawned() {
        for (WorldObject o : spawned) {
            try {
                if (World.getObjectWithId(o, o.getId()) != null) World.removeObject(o);
            } catch (RuntimeException ignored) { }
        }
        spawned.clear();
        for (NPC n : spawnedNpcs) {
            try { if (instance != null) instance.remove(n); } catch (RuntimeException ignored) { }
        }
        spawnedNpcs.clear();
    }

    /**
     * Copy the room's Gulvas AABB into a centred 8x8 shell. Landing prefers a scenery-dense floor
     * tile so the player is not left in the empty void between mansion islands.
     */
    private static Native950Instances.Template templateFor(Room room) {
        int sx = room.x0 >> 3, sy = room.y0 >> 3;
        int ex = room.x1 >> 3, ey = room.y1 >> 3;
        int w = Math.min(8, Math.max(2, ex - sx + 1));
        int h = Math.min(8, Math.max(2, ey - sy + 1));
        int dx = (8 - w) / 2, dy = (8 - h) / 2;
        int[] land = room.landX >= 0
                ? new int[]{room.landX, room.landY}
                : bestLanding(room, sx, sy, w, h);
        int chunkOffX = (land[0] >> 3) - sx, chunkOffY = (land[1] >> 3) - sy;
        int lx = (dx + chunkOffX) * 8 + (land[0] & 7);
        int ly = (dy + chunkOffY) * 8 + (land[1] & 7);
        lx = Math.max(0, Math.min(63, lx));
        ly = Math.max(0, Math.min(63, ly));
        return Native950Instances.Template.timed("broken-home", new WorldTile(lx, ly, room.plane),
                new Native950Instances.Copy(sx, sy, w, h, room.plane, dx, dy, room.plane, 0));
    }

    /** Prefer walkable tiles with nearby scenery (real room floors); never the empty AABB corner. */
    private static int[] bestLanding(Room room, int sx, int sy, int w, int h) {
        int x0 = Math.max(room.x0, sx << 3), y0 = Math.max(room.y0, sy << 3);
        int x1 = Math.min(room.x1, ((sx + w) << 3) - 1), y1 = Math.min(room.y1, ((sy + h) << 3) - 1);
        int bestX = x0, bestY = y0, bestScore = -1;
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                try {
                    World.getRegion(((x >> 6) << 8) | (y >> 6), true);
                    int mask = World.getMask(room.plane, x, y);
                    if ((mask & 0x200000) != 0 || (mask & 0x40000) != 0 || (mask & 0x100) != 0) continue;
                    int score = sceneryNear(x, y, room.plane);
                    if (score > bestScore) {
                        bestScore = score;
                        bestX = x;
                        bestY = y;
                    }
                } catch (RuntimeException ignored) { }
            }
        }
        return new int[]{bestX, bestY};
    }

    private static int sceneryNear(int x, int y, int plane) {
        int n = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                try {
                    WorldObject[] os = World.getRegion((((x + dx) >> 6) << 8) | ((y + dy) >> 6), true)
                            .getAllObjects(plane, (x + dx) & 63, (y + dy) & 63);
                    if (os == null) continue;
                    for (WorldObject o : os) if (o != null) n++;
                } catch (RuntimeException ignored) { }
            }
        }
        return n;
    }

    private int localX(WorldTile t) { return t.getX() - (instance.regionId() >> 8) * 64; }
    private int localY(WorldTile t) { return t.getY() - (instance.regionId() & 255) * 64; }
    private static int clampLocal(int v) { return Math.max(2, Math.min(61, v)); }
    private static long pack(int x, int y) { return (((long) x) << 32) | (y & 0xffffffffL); }

    private static int rotationFor(String slot) {
        if (slot.startsWith("N")) return 1;
        if (slot.startsWith("E")) return 2;
        if (slot.startsWith("S")) return 3;
        if (slot.startsWith("W")) return 0;
        return 0;
    }
}
