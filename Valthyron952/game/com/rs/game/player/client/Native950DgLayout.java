package com.rs.game.player.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Pure Daemonheim floor generator (no engine or cache dependency): the room graph of one floor.
 *
 * <p>Rules (RuneScape Wiki, <i>Dungeoneering#Dungeon size</i>, <i>Dungeoneering/Rooms</i>,
 * <i>Dungeoneering/Doors</i>, <i>Dungeoneering keys</i>, <i>Complexity</i>):
 * <ul>
 * <li>Grid 4x4 / 4x8 / 8x8 for Small / Medium / Large, holding 10-16 / 23-32 / 50-64 rooms.</li>
 * <li>Every room is reachable from the starting room through a tree of doors; the boss room is a dead end.</li>
 * <li>A key door has exactly one key and every key one door (63 key types; the gold shield key was removed).
 *     A key is never placed behind its own door, so every floor is solvable.</li>
 * <li>Guardian doors lock until the room's monsters are dead; every non-start edge that is not a key,
 *     skill or puzzle door is a guardian door so rooms cannot be walked through without a clear; skill
 *     doors and puzzle rooms only appear on high complexity; the starting room never has a guardian door.</li>
 * </ul>
 * The tree/critical-path/lock construction follows the original 910 {@code DungeonStructure} algorithm
 * (random spanning tree, critical path from several leaves, re-rooting on a non-corridor critical room,
 * crit locks on every critical leaf, extra and bonus locks) with the room counts replaced by the wiki's.
 */
public final class Native950DgLayout {
    /** Door directions, in the template orientation used by the room catalogue: W=0, N=1, E=2, S=3. */
    public static final int W = 0, N = 1, E = 2, S = 3;
    static final int[] DX = {-1, 0, 1, 0}, DY = {0, 1, 0, -1};
    public static final int SMALL = 0, MEDIUM = 1, LARGE = 2;
    static final int[][] GRID = {{4, 4}, {4, 8}, {8, 8}};
    /** Dungeoneering#Dungeon size: min/max rooms. */
    public static final int[] MIN_ROOMS = {10, 23, 50}, MAX_ROOMS = {16, 32, 64};
    /** Critical path length bounds of the original generator. */
    static final int[] MIN_CRIT = {5, 10, 19}, MAX_CRIT = {7, 13, 23};
    public static final int DOOR_NONE = -1, DOOR_NORMAL = 0, DOOR_GUARDIAN = 1, DOOR_SKILL = 2, DOOR_PUZZLE = 3, DOOR_KEY = 4;
    /** 64 key shapes/colours exist in the cache; index 63 (gold shield) was removed from the game. */
    public static final int KEY_TYPES = 63;

    public static final class Room {
        public final int x, y;
        Room parent;
        final List<Room> children = new ArrayList<Room>();
        boolean crit, boss, start, puzzle;
        /** Key found in this room (0..62) or -1. */
        int key = -1;
        /** Key that opens the door INTO this room, or -1. */
        int lock = -1;
        /** Obstacle on the door leaving this room in each direction (to a child), DOOR_NONE for no door. */
        final int[] door = {DOOR_NONE, DOOR_NONE, DOOR_NONE, DOOR_NONE};
        /** Skill door index and level per direction (DOOR_SKILL only). */
        final int[] skillDoor = {-1, -1, -1, -1}, skillLevel = {0, 0, 0, 0};
        Room(Room parent, int x, int y) { this.parent = parent; this.x = x; this.y = y; if (parent != null) parent.children.add(this); }
        public Room parent() { return parent; }
        public List<Room> children() { return Collections.unmodifiableList(children); }
        public boolean crit() { return crit; }
        public boolean boss() { return boss; }
        public boolean start() { return start; }
        public boolean puzzle() { return puzzle; }
        public int key() { return key; }
        public int lock() { return lock; }
        public int door(int dir) { return door[dir]; }
        public int skillDoor(int dir) { return skillDoor[dir]; }
        public int skillLevel(int dir) { return skillLevel[dir]; }
        /** Direction of a neighbour, or -1 when not adjacent. */
        int dirTo(Room other) { for (int d = 0; d < 4; d++) if (x + DX[d] == other.x && y + DY[d] == other.y) return d; return -1; }
        /** Doors of this room: to the parent and to every child. */
        public boolean hasDoor(int dir) {
            if (parent != null && dirTo(parent) == dir) return true;
            for (Room c : children) if (dirTo(c) == dir) return true;
            return false;
        }
        /** Door set as a bitmask (bit d for direction d). */
        public int doorMask() { int m = 0; for (int d = 0; d < 4; d++) if (hasDoor(d)) m |= 1 << d; return m; }
        /** Direction of the door leading back towards the start room; -1 for the start room. */
        public int entryDir() { return parent == null ? -1 : dirTo(parent); }
        List<Room> pathToStart() { List<Room> path = new ArrayList<Room>(); for (Room r = this; r != null; r = r.parent) path.add(r); return path; }
        List<Room> descendants() { List<Room> out = new ArrayList<Room>(); Deque<Room> q = new ArrayDeque<Room>(children); while (!q.isEmpty()) { Room r = q.poll(); out.add(r); q.addAll(r.children); } return out; }
        @Override public String toString() { return "(" + x + "," + y + ")"; }
    }

    /** Skill door source: one of the 16 legacy skill-door types with its skill; the runtime owns ids. */
    public interface SkillDoors { int count(); boolean available(int index); int level(int index, boolean crit, Random random); }

    public final int size, complexityHigh, width, height;
    private final Room[][] grid;
    private final List<Room> rooms = new ArrayList<Room>();
    private Room start, boss;
    private final Random random;
    private final List<Integer> keys = new ArrayList<Integer>();

    private Native950DgLayout(int size, boolean high, Random random) {
        if (size < SMALL || size > LARGE) throw new IllegalArgumentException("Unknown dungeon size " + size);
        this.size = size; this.complexityHigh = high ? 1 : 0; this.random = random;
        width = GRID[size][0]; height = GRID[size][1];
        grid = new Room[width][height];
        for (int i = 0; i < KEY_TYPES; i++) keys.add(i);
        Collections.shuffle(keys, random);
    }

    /**
     * Generates a floor. {@code puzzles} enables challenge rooms (high complexity with a runtime that can build them);
     * {@code skills} supplies skill doors on high complexity, or null for none.
     */
    public static Native950DgLayout generate(int size, boolean high, long seed, boolean puzzles, SkillDoors skills) {
        Random random = new Random(seed);
        for (int attempt = 0; attempt < 200; attempt++) {
            Native950DgLayout layout = new Native950DgLayout(size, high, random);
            if (layout.build(high && puzzles, high ? skills : null)) return layout;
        }
        throw new IllegalStateException("Could not generate a Daemonheim floor");
    }

    public Room start() { return start; }
    public Room boss() { return boss; }
    public List<Room> rooms() { return Collections.unmodifiableList(rooms); }
    public Room room(int x, int y) { return x < 0 || y < 0 || x >= width || y >= height ? null : grid[x][y]; }
    public int critCount() { int n = 0; for (Room r : rooms) if (r.crit) n++; return n; }
    public int bonusCount() { return rooms.size() - critCount(); }
    public Room neighbour(Room r, int dir) { return r.hasDoor(dir) ? room(r.x + DX[dir], r.y + DY[dir]) : null; }
    /** Room holding a key, or null. */
    public Room keyRoom(int key) { for (Room r : rooms) if (r.key == key) return r; return null; }

    private boolean build(boolean puzzles, SkillDoors skills) {
        // 1. random spanning tree over the full grid
        Room root = add(null, random.nextInt(width), random.nextInt(height));
        List<int[]> frontier = new ArrayList<int[]>();
        queue(frontier, root);
        while (!frontier.isEmpty()) {
            int[] next = frontier.remove(random.nextInt(frontier.size()));
            if (next[0] < 0 || next[1] < 0 || next[0] >= width || next[1] >= height || grid[next[0]][next[1]] != null) continue;
            List<Room> neighbours = new ArrayList<Room>();
            for (int d = 0; d < 4; d++) { Room n = room(next[0] + DX[d], next[1] + DY[d]); if (n != null) neighbours.add(n); }
            Room parent = neighbours.get(random.nextInt(neighbours.size()));
            queue(frontier, add(parent, next[0], next[1]));
        }
        // 2. prune dead ends until the wiki room count
        int target = MIN_ROOMS[size] + random.nextInt(MAX_ROOMS[size] - MIN_ROOMS[size] + 1);
        while (rooms.size() > target) {
            Room leaf = randomLeaf(null);
            if (leaf == null) return false;
            remove(leaf);
        }
        // 3. critical path: the boss leaf plus three or four random rooms, all back to the root
        Set<Room> crit = null;
        for (int tries = 0; tries < 60; tries++) {
            Room candidate = randomLeaf(null);
            Set<Room> set = new LinkedHashSet<Room>(candidate.pathToStart());
            int extra = 3 + (random.nextBoolean() ? 1 : 0);
            for (int i = 0; i < extra; i++) set.addAll(rooms.get(random.nextInt(rooms.size())).pathToStart());
            if (set.size() >= MIN_CRIT[size] && set.size() <= MAX_CRIT[size] || tries == 59) { crit = set; boss = candidate; break; }
        }
        for (Room r : crit) r.crit = true;
        boss.boss = true;
        // 4. re-root on a critical room that is not a straight corridor (the start room)
        Room ideal = null;
        List<Room> shuffled = shuffled();
        for (Room r : shuffled) {
            if (r.boss || !r.crit) continue;
            boolean we = r.hasDoor(W) && r.hasDoor(E) && !r.hasDoor(N) && !r.hasDoor(S);
            boolean ns = r.hasDoor(N) && r.hasDoor(S) && !r.hasDoor(W) && !r.hasDoor(E);
            if (!we && !ns) { ideal = r; break; }
        }
        if (ideal == null) return false;
        reroot(ideal);
        start = ideal; start.start = true;
        if (!boss.children.isEmpty()) return false;
        // 5. locks: every critical leaf holds a key for a later critical door, then extras, then bonus locks
        for (Room r : new ArrayList<Room>(rooms)) {
            if (r.boss || !r.crit) continue;
            boolean critChild = false;
            for (Room c : r.children) if (c.crit) critChild = true;
            if (!critChild) assignKey(r, true);
        }
        int extra = size * 2 + 1, done = 0;
        for (Room r : shuffled()) {
            if (done >= extra) break;
            if (!r.boss && r.crit && r.key == -1) { assignKey(r, true); done++; }
        }
        int bonusLimit = bonusCount() / 4 + random.nextInt((size + 1) * 2);
        done = 0;
        for (Room r : shuffled()) {
            if (done >= bonusLimit) break;
            if (!r.boss && r.key == -1) { assignKey(r, false); done++; }
        }
        // 6. puzzle rooms (challenge rooms): rooms with children and no locked child
        if (puzzles) {
            List<Room> eligible = new ArrayList<Room>();
            for (Room r : rooms) {
                if (r.start || r.boss || r.children.isEmpty() || r.parent == null) continue;
                boolean locked = false;
                for (Room c : r.children) if (c.lock != -1) locked = true;
                if (!locked) eligible.add(r);
            }
            double chance = eligible.isEmpty() ? 0 : 0.1 * rooms.size() / eligible.size();
            for (Room r : eligible) if (random.nextDouble() < chance) r.puzzle = true;
        }
        // 7. door obstacles on every parent->child edge.
        // Wiki (Dungeoneering/Doors, Guardian door): guardian doors drive Daemonheim combat and lock until
        // the room's monsters are dead. The start room never has one (plain doors out). Every other
        // non-key/skill/puzzle edge is a guardian door so a room cannot be entered and exited without a
        // clear. Skill doors stay high-complexity only (skills != null).
        for (Room r : rooms) for (Room c : r.children) {
            int dir = r.dirTo(c);
            if (c.lock != -1) r.door[dir] = DOOR_KEY;
            else if (r.puzzle) r.door[dir] = DOOR_PUZZLE;
            else if (skills != null && random.nextInt(3) == 0 && pickSkill(r, dir, c, skills)) r.door[dir] = DOOR_SKILL;
            else if (!r.start) r.door[dir] = DOOR_GUARDIAN;
            else r.door[dir] = DOOR_NORMAL;
        }
        return validate() == null;
    }

    private boolean pickSkill(Room r, int dir, Room child, SkillDoors skills) {
        int index = random.nextInt(skills.count());
        if (!skills.available(index)) return false;
        r.skillDoor[dir] = index;
        r.skillLevel[dir] = Math.max(1, skills.level(index, child.crit, random));
        return true;
    }

    private Room add(Room parent, int x, int y) { Room r = new Room(parent, x, y); grid[x][y] = r; rooms.add(r); return r; }
    private void queue(List<int[]> frontier, Room r) { for (int d = 0; d < 4; d++) frontier.add(new int[]{r.x + DX[d], r.y + DY[d]}); }
    private void remove(Room r) { r.parent.children.remove(r); rooms.remove(r); grid[r.x][r.y] = null; }
    private List<Room> shuffled() { List<Room> copy = new ArrayList<Room>(rooms); Collections.shuffle(copy, random); return copy; }
    private Room randomLeaf(Room exclude) {
        for (Room r : shuffled()) if (r.children.isEmpty() && r.parent != null && r != exclude) return r;
        return null;
    }
    private void reroot(Room newRoot) {
        List<Room> path = newRoot.pathToStart();
        for (int i = path.size() - 1; i > 0; i--) {
            Room upper = path.get(i), lower = path.get(i - 1);
            upper.children.remove(lower);
            lower.children.add(upper);
            upper.parent = lower;
        }
        newRoot.parent = null;
    }
    /** Rooms that may be locked by the key found in {@code keyRoom}: not needed to reach it, directly or through keys. */
    private List<Room> unrelated(Room keyRoom) {
        List<Room> reachable = new ArrayList<Room>(rooms);
        Deque<Room> chain = new ArrayDeque<Room>();
        chain.add(keyRoom);
        Set<Room> seen = new LinkedHashSet<Room>();
        while (!chain.isEmpty()) {
            Room r = chain.poll();
            if (!seen.add(r)) continue;
            reachable.remove(r);
            if (r.lock != -1) { Room holder = keyRoom(r.lock); if (holder != null) chain.add(holder); }
            if (r.parent != null) chain.add(r.parent);
        }
        return reachable;
    }
    private void assignKey(Room keyRoom, boolean critLock) {
        if (keys.isEmpty()) return;
        List<Room> candidates = new ArrayList<Room>();
        for (Room r : rooms) if (r.crit == critLock && r.lock == -1 && !r.start) candidates.add(r);
        candidates.retainAll(unrelated(keyRoom));
        candidates.removeAll(keyRoom.descendants()); // keyshare: keys never sit directly on the path they open
        if (candidates.isEmpty()) return;
        Room lockRoom = candidates.get(random.nextInt(candidates.size()));
        int key = keys.remove(0);
        keyRoom.key = key; lockRoom.lock = key;
    }

    /** Structural check: every room reachable, locks solvable in order, counts within the wiki's bounds. */
    public String validate() {
        if (rooms.size() < MIN_ROOMS[size] || rooms.size() > MAX_ROOMS[size]) return "room count " + rooms.size();
        if (start == null || boss == null || start == boss || !boss.children.isEmpty() || boss.parent == null) return "start/boss";
        Set<Integer> seenKeys = new LinkedHashSet<Integer>(), seenLocks = new LinkedHashSet<Integer>();
        for (Room r : rooms) {
            if (grid[r.x][r.y] != r) return "grid";
            if (r != start && (r.parent == null || r.dirTo(r.parent) < 0)) return "orphan " + r;
            if (r.key >= KEY_TYPES || r.lock >= KEY_TYPES) return "removed key type";
            if (r.key != -1 && !seenKeys.add(r.key)) return "duplicate key";
            if (r.lock != -1 && !seenLocks.add(r.lock)) return "duplicate lock";
            if (r.start && r.lock != -1) return "locked start";
        }
        if (!seenKeys.equals(seenLocks)) return "key/lock mismatch";
        // simulate: open everything reachable, collecting keys, until nothing changes
        Set<Room> open = new LinkedHashSet<Room>(); Set<Integer> bag = new LinkedHashSet<Integer>();
        open.add(start); if (start.key != -1) bag.add(start.key);
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Room r : new ArrayList<Room>(open)) for (Room c : r.children) {
                if (open.contains(c) || c.lock != -1 && !bag.contains(c.lock)) continue;
                open.add(c); if (c.key != -1) bag.add(c.key); changed = true;
            }
        }
        if (open.size() != rooms.size()) return "unsolvable: " + open.size() + "/" + rooms.size();
        return null;
    }

    /** ASCII map for probes and failure messages (north at the top). */
    public String render() {
        StringBuilder b = new StringBuilder();
        for (int y = height - 1; y >= 0; y--) {
            for (int x = 0; x < width; x++) {
                Room r = grid[x][y];
                if (r == null) { b.append("  .  "); continue; }
                char c = r.start ? 'S' : r.boss ? 'B' : r.puzzle ? 'P' : r.crit ? '#' : 'o';
                b.append(r.hasDoor(W) ? '-' : ' ').append(c).append(r.key >= 0 ? 'k' : ' ').append(r.lock >= 0 ? 'L' : ' ').append(r.hasDoor(E) ? '-' : ' ');
            }
            b.append('\n');
        }
        return b.toString();
    }
}
