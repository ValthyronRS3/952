package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * The challenge-room registry (RuneScape Wiki, <i>Dungeoneering/Puzzles</i>): every puzzle type with its cache template
 * column (chunk x; chunk y = 528 + 2 * doorOrder + 16 * theme), the themes it appears on, its key spots per door order
 * (the original engine's tables) and its implementation. A challenge room's exits are the puzzle's own door objects,
 * read from the template itself and checked for every theme and door order ({@link #verify}).
 */
final class Native950DgPuzzles {
    private Native950DgPuzzles() { }

    interface Factory { Native950DgPuzzle create(Native950DgFloor f, Native950DgFloor.RoomState rs, int type, int order); }
    /** Checks a theme's template (door order 0, chunk (cx, cy)) still holds the puzzle's objects; throws on drift. */
    interface Check { void verify(int cx, int cy, int theme); }

    static final class Type {
        final int id; final String name; final int chunkX; final int themes; final int[][] keySpots; final Factory factory;
        final int[] objectIds, npcIds;
        final int[] exitDoor = {-1, -1, -1, -1, -1};
        Check check;
        Type(int id, String name, int chunkX, int themes, int[][] keySpots, Factory factory, int[] objectIds, int[] npcIds) {
            this.id = id; this.name = name; this.chunkX = chunkX; this.themes = themes; this.keySpots = keySpots;
            this.factory = factory; this.objectIds = objectIds; this.npcIds = npcIds;
        }
        boolean on(int theme) { return (themes & 1 << theme) != 0; }
    }

    /** Puzzle items (herbs, vials, rings, fish...): Daemonheim-only, claimed by the boss module's item hook. */
    static final java.util.Set<Integer> ITEMS = new java.util.LinkedHashSet<Integer>();
    static final int ALL = 31, NOT_FROZEN = 30;
    static final int LEVERS = 0, FLIP_TILES = 1, POLTERGEIST = 2, UNHAPPY_GHOST = 3, FREMENNIK_CAMP = 4, CRYSTAL = 5, FLOWER_ROOTS = 6, RETURN_THE_FLOW = 7, SLIDING_TILES = 8, COLOURED_RECESS = 9, SLIDING_STATUES = 10, THREE_STATUES = 11, MONOLITH = 12, FISHING_FERRET = 13, FOLLOW_THE_LEADER = 14, GHOSTS = 15, TOXIN_MAZE = 16;
    private static final List<Type> TYPES = new ArrayList<Type>();
    static {
        add("Levers", 38, ALL, list(spot(1, 5), spot(10, 14), spot(1, 5), spot(10, 14), spot(1, 5), spot(10, 14), spot(1, 5)),
                Native950DgPuzzleLevers::new, Native950DgPuzzleLevers.objectIds(), new int[0]);
        add("Flip tiles", 24, ALL, list(spot(1, 3), spot(1, 12), spot(1, 3), spot(14, 11), spot(14, 11), spot(1, 9), spot(1, 3)),
                Native950DgPuzzleFlipTiles::new, Native950DgPuzzleFlipTiles.objectIds(), new int[0]);
        add("Poltergeist", 52, ALL, list(spot(1, 10), spot(2, 10), spot(3, 5), spot(2, 4), spot(13, 4), spot(2, 12), spot(3, 4)),
                Native950DgPuzzlePoltergeist::new, Native950DgPuzzlePoltergeist.objectIds(), new int[]{Native950DgPuzzlePoltergeist.POLTERGEIST})
                .check = (cx, cy, t) -> {
                    expect(cx, cy, 2, 14, 10, Native950DgPuzzlePoltergeist.PATCH[t], "herb patch");
                    for (int[] c : new int[][]{{6, 9}, {9, 9}, {6, 6}, {9, 6}}) expect(cx, cy, c[0], c[1], 10, Native950DgPuzzlePoltergeist.CENSER[t], "censer");
                    expect(cx, cy, 7, 7, 10, Native950DgPuzzlePoltergeist.SARCOPHAGUS[t], "sarcophagus");
                };
        add("Unhappy ghost", 60, ALL, list(spot(2, 3), spot(3, 5), spot(3, 5), spot(2, 2), spot(3, 3), spot(2, 2), spot(4, 3)),
                Native950DgPuzzleUnhappyGhost::new, Native950DgPuzzleUnhappyGhost.objectIds(), new int[]{Native950DgPuzzleUnhappyGhost.GHOST})
                .check = (cx, cy, t) -> {
                    expect(cx, cy, 12, 14, 10, Native950DgPuzzleUnhappyGhost.PILLAR[t], "damaged pillar");
                    expect(cx, cy, 1, 12, 10, Native950DgPuzzleUnhappyGhost.POT[t], "broken pot");
                    expect(cx, cy, 7, 7, 10, Native950DgPuzzleUnhappyGhost.COFFIN[t], "coffin");
                    expect(cx, cy, 5, 1, 10, Native950DgPuzzleUnhappyGhost.BOX[t], "jewellery box");
                };
        add("Fremennik camp", 26, ALL, list(spot(6, 14), spot(10, 2), spot(14, 6), spot(5, 12), spot(13, 10), spot(3, 5), spot(13, 10)),
                Native950DgPuzzleFremennikCamp::new, Native950DgPuzzleFremennikCamp.objectIds(), new int[]{Native950DgPuzzleFremennikCamp.SCOUT})
                .check = (cx, cy, t) -> {
                    expect(cx, cy, 14, 8, 10, Native950DgPuzzleFremennikCamp.RAW_FISH[t], "crate of raw fish");
                    expect(cx, cy, 5, 10, 10, Native950DgPuzzleFremennikCamp.BARS[t], "crate of bars");
                    expect(cx, cy, 10, 5, 10, Native950DgPuzzleFremennikCamp.LOGS[t], "crate of logs");
                };
        add("Crystal puzzle", 12, ALL, all(spot(13, 5)), Native950DgPuzzleCrystal::new, Native950DgPuzzleCrystal.objectIds(), new int[0])
                .check = (cx, cy, t) -> {
                    expect(cx, cy, 7, 8, 10, Native950DgPuzzleCrystal.LARGE_OFF[t], "large crystal");
                    for (int c = 0; c < 4; c++) expect(cx, cy, Native950DgPuzzleCrystal.PLATE_X[c] + Native950DgPuzzleCrystal.DX[c],
                            Native950DgPuzzleCrystal.PLATE_Y[c] + Native950DgPuzzleCrystal.DY[c], 22, Native950DgPuzzleCrystal.TILE_OFF[t], "crystal");
                };
        add("Flower roots", 50, ALL, list(spot(9, 10), spot(6, 7), spot(13, 12), spot(12, 12), spot(3, 6), spot(2, 11), spot(3, 11)),
                Native950DgPuzzleFlowerRoots::new, Native950DgPuzzleFlowerRoots.objectIds(), new int[0])
                .check = (cx, cy, t) -> expect(cx, cy, 3, 2, 10, Native950DgPuzzleFlowerRoots.PLANTS[0][0][0], "big plant");
        add("Return the flow", 66, ALL, list(spot(3, 3), spot(2, 12), spot(2, 2), spot(4, 2), spot(3, 3), spot(2, 2), spot(2, 2)),
                Native950DgPuzzleReturnTheFlow::new, Native950DgPuzzleReturnTheFlow.objectIds(), new int[0])
                .check = (cx, cy, t) -> {
                    for (int[] pl : Native950DgPuzzleReturnTheFlow.PILLARS) expect(cx, cy, pl[0], pl[1], 10, Native950DgPuzzleReturnTheFlow.PILLAR[t], "pillar");
                    expect(cx, cy, 7, 7, 10, Native950DgPuzzleReturnTheFlow.PEDESTAL[t], "fountain");
                };
        add("Sliding block", 76, ALL, list(spot(1, 2), spot(13, 7), spot(1, 2), spot(13, 7), spot(1, 2), spot(13, 7), spot(1, 2)),
                Native950DgPuzzleSlidingTiles::new, new int[0], Native950DgPuzzleSlidingTiles.npcIds());
        add("Coloured recess", 68, ALL, list(spot(2, 3), spot(2, 3), spot(2, 3), spot(2, 3), spot(2, 3), spot(2, 5), spot(2, 3)),
                Native950DgPuzzleColouredRecess::new, Native950DgPuzzleColouredRecess.SHELVES, Native950DgPuzzleColouredRecess.npcIds())
                .check = (cx, cy, t) -> expect(cx, cy, 15, 13, 0, Native950DgPuzzleColouredRecess.SHELVES[t], "shelves");
        add("Sliding statues", 42, ALL, all(spot(1, 3)), Native950DgPuzzleSlidingStatues::new, new int[0], Native950DgPuzzleSlidingStatues.npcIds());
        add("Three statue weapon", 16, ALL, list(spot(8, 7), spot(4, 11), spot(12, 3), spot(7, 3), spot(2, 3), spot(2, 10), spot(5, 14)),
                Native950DgPuzzleThreeStatues::new, Native950DgPuzzleThreeStatues.WALL, Native950DgPuzzleThreeStatues.npcIds())
                .check = (cx, cy, t) -> {
                    expect(cx, cy, 7, 15, 0, Native950DgPuzzleThreeStatues.WALL[t], "crumbling wall");
                    for (int[] s : new int[][]{{4, 4}, {7, 10}, {10, 4}}) expect(cx, cy, s[0], s[1], 10, Native950DgPuzzleThreeStatues.PLINTH[t], "statue");
                };
        add("Monolith", 8, ALL, list(spot(4, 4), spot(4, 4), spot(4, 4), spot(4, 4), spot(4, 4), spot(4, 4), spot(4, 5)),
                Native950DgPuzzleMonolith::new, new int[0], Native950DgPuzzleMonolith.npcIds());
        add("Fishing ferret", 32, ALL, all(spot(2, 1)), Native950DgPuzzleFishingFerret::new, Native950DgPuzzleFishingFerret.objectIds(),
                new int[]{Native950DgPuzzleFishingFerret.FERRET,Native950DgPuzzleFishingFerret.BAIT})
                .check = (cx, cy, t) -> {
                    expect(cx, cy, 10, 3, 10, Native950DgPuzzleFishingFerret.SPOT[t], "fishing spot");
                    expect(cx, cy, 5, 1, 10, Native950DgPuzzleFishingFerret.FIRE, "fire");
                    expect(cx, cy, 5, 10, 22, Native950DgPuzzleFishingFerret.TILE[t], "island tile");
                };
        add("Follow the leader", 18, ALL, all(spot(7, 6)), Native950DgPuzzleFollowTheLeader::new, new int[0],
                new int[]{Native950DgPuzzleFollowTheLeader.STATUE, Native950DgPuzzleFollowTheLeader.BROKEN})
                .check = (cx, cy, t) -> { for (int[] s : Native950DgPuzzleFollowTheLeader.PADS) expect(cx, cy, s[0], s[1], 22, Native950DgPuzzleFollowTheLeader.PAD[t], "pressure pad"); };
        add("Ghosts", 14, ALL, list(spot(1, 2), spot(3, 10), spot(1, 3), spot(1, 3), spot(1, 3), spot(1, 3), spot(3, 3)),
                Native950DgPuzzleGhosts::new, new int[0], new int[0]);
        add("Toxin maze", 20, ALL, all(spot(7, 8)), Native950DgPuzzleToxinMaze::new, Native950DgPuzzleToxinMaze.objectIds(), new int[0])
                .check = (cx, cy, t) -> {
                    expect(cx, cy, 8, 8, 10, Native950DgPuzzleToxinMaze.CHEST[t], "locked chest");
                    expect(cx, cy, 6, 1, 10, Native950DgPuzzleToxinMaze.SWITCH[t], "switch");
                    expect(cx, cy, 8, 1, 0, Native950DgPuzzleToxinMaze.ENTRANCE, "entrance barrier");
                };
    }
    private static Type add(String name, int chunkX, int themes, int[][] keys, Factory factory, int[] objects, int[] npcs) {
        Type t = new Type(TYPES.size(), name, chunkX, themes, keys, factory, objects, npcs);
        TYPES.add(t);
        return t;
    }
    /** The template object of this slot type anchored at (tx, ty) must have this id. */
    static void expect(int cx, int cy, int tx, int ty, int slotType, int id, String what) {
        int x = cx * 8 + tx, y = cy * 8 + ty;
        World.getRegion((x >> 6) << 8 | (y >> 6), true);
        WorldObject o = World.getRegion((x >> 6) << 8 | (y >> 6)).getObjectWithType(0, x & 63, y & 63, slotType);
        if (o == null || o.getId() != id) throw new IllegalStateException("Challenge room " + cx + "," + cy + " " + what + " at " + tx + "," + ty + " is " + o + ", not " + id);
    }
    static int[] spot(int x, int y) { return new int[]{x, y}; }
    static int[][] list(int[]... spots) { if (spots.length != 7) throw new IllegalArgumentException("seven door orders"); return spots; }
    static int[][] all(int[] spot) { return new int[][]{spot, spot, spot, spot, spot, spot, spot}; }

    static int count() { return TYPES.size(); }
    static Type type(int id) { return TYPES.get(id); }
    static List<Type> types() { return Collections.unmodifiableList(TYPES); }
    /** For acceptance programs and reports. */
    static String name(int id) { return TYPES.get(id).name; }

    /** A random puzzle type that appears on this map theme. */
    /** Acceptance seam: every challenge room of the next floors is this type (null: random). */
    static Integer forced;
    static int pick(int theme, Random random) {
        if (forced != null && TYPES.get(forced).on(theme)) return forced;
        List<Type> on = new ArrayList<Type>();
        for (Type t : TYPES) if (t.on(theme)) on.add(t);
        return on.get(random.nextInt(on.size())).id;
    }
    static Native950DgPuzzle create(Native950DgFloor f, Native950DgFloor.RoomState rs, int type, int order) {
        return TYPES.get(type).factory.create(f, rs, type, order);
    }

    /** Original PUZZLE_DOOR_ORDER as door masks (W=1, N=2, E=4, S=8): SW, SE, SN, SNW, SEW, SEN, SENW. */
    static final int[] ORDER = {8 | 1, 8 | 4, 8 | 2, 8 | 2 | 1, 8 | 4 | 1, 8 | 4 | 2, 15};
    /** Door order whose rotation (entry facing the parent) gives exactly these doors. */
    static int order(int doorMask, int rotation) {
        for (int i = 0; i < ORDER.length; i++) if (Native950DgRooms.rotate(ORDER[i], rotation) == doorMask) return i;
        throw new IllegalStateException("No challenge room template has doors " + doorMask);
    }
    static int chunkY(int order, int theme) { return 528 + 2 * order + 16 * theme; }

    /** Every object id a puzzle may claim, and every puzzle exit door (boss-hook id index). */
    static void addIds(Set<Integer> ids) {
        exitDoors();
        for (Type t : TYPES) {
            for (int id : t.objectIds) if (id > 0) ids.add(id);
            for (int id : t.exitDoor) if (id > 0) ids.add(id);
        }
    }
    static int[] npcIds() {
        Set<Integer> ids = new java.util.LinkedHashSet<Integer>();
        for (Type t : TYPES) for (int id : t.npcIds) if (id > 0) ids.add(id);
        int[] out = new int[ids.size()]; int n = 0; for (int id : ids) out[n++] = id; return out;
    }
    static int[] itemIds() { int[] out = new int[ITEMS.size()]; int n = 0; for (int id : ITEMS) out[n++] = id; return out; }
    static boolean isPuzzleObject(int id) {
        for (Type t : TYPES) for (int x : t.objectIds) if (x == id) return true;
        return false;
    }

    private static boolean scanned;
    /** Each type's exit door per theme: the type-10 object on the west door tile of its south-west template. */
    static synchronized void exitDoors() {
        if (scanned) return;
        for (Type t : TYPES) for (int theme = 0; theme < Native950DgRooms.THEMES; theme++) {
            if (!t.on(theme)) continue;
            WorldObject door = doorObject(t.chunkX, chunkY(0, theme), Native950DgLayout.W);
            if (door == null) throw new IllegalStateException("Challenge room " + t.name + " has no exit door on theme " + theme);
            t.exitDoor[theme] = door.getId();
        }
        scanned = true;
    }
    static WorldObject doorObject(int cx, int cy, int dir) {
        int[] at = Native950DgRooms.doorTile(dir);
        int x = cx * 8 + at[0], y = cy * 8 + at[1];
        World.getRegion((x >> 6) << 8 | (y >> 6), true);
        WorldObject[] objects = World.getRegion((x >> 6) << 8 | (y >> 6)).getAllObjects(0, x & 63, y & 63);
        if (objects != null) for (WorldObject o : objects) if (o != null && o.getType() == 10 && o.getDefinitions() != null && o.getDefinitions().name != null
                && o.getDefinitions().name.toLowerCase().contains("door")) return o;
        return null;
    }
    /** Every door order of every type and theme: the south entry is the themed door, the other doors the puzzle's own. */
    static void verify(int theme) {
        exitDoors();
        for (Type t : TYPES) {
            if (!t.on(theme)) continue;
            if (t.check != null) t.check.verify(t.chunkX, chunkY(0, theme), theme);
            for (int order = 0; order < ORDER.length; order++) {
                int cx = t.chunkX, cy = chunkY(order, theme);
                for (int d = 0; d < 4; d++) {
                    if ((ORDER[order] & 1 << d) == 0) continue;
                    int want = d == Native950DgLayout.S ? Native950DgRooms.DOOR[theme] : t.exitDoor[theme];
                    WorldObject o = doorObject(cx, cy, d);
                    // a few templates swap the door art (Three statue weapon SEN: a plain exit; Monolith SEN: a puzzle-door entry);
                    // the layout, not the object, locks and opens a door
                    boolean plain = o != null && o.getDefinitions() != null && "Door".equals(o.getDefinitions().name);
                    if (o == null || o.getId() != want && !plain)
                        throw new IllegalStateException("Challenge room " + t.name + " " + cx + "," + cy + " lacks door " + want + " at " + d + " (" + o + ")");
                }
            }
        }
    }

    // ------------------------------------------------------------------ floor routing
    static Native950DgPuzzle npcOwner(NPC n) { return Native950DgPuzzle.ofNpc(n); }
    static boolean exitDoor(int id) { exitDoors(); for (Type t : TYPES) for (int x : t.exitDoor) if (x == id) return true; return false; }
    /** Player-facing name of a room's puzzle, for messages. */
    static String describe(Native950DgPuzzle p) { return p == null ? "" : TYPES.get(p.type).name; }
    static boolean member(Native950DgFloor f, Player p) { return f != null && f.member(p); }
}
