package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * One generated Daemonheim floor: the room graph from {@link Native950DgLayout} built into a multi-square
 * instance out of the cache's room templates ({@link Native950DgRooms}), with its doors, keys, guardian
 * rooms, skill doors, room monsters and the boss door that leads into the floor boss chamber
 * ({@link Native950BDungeoneeringFloorBosses}).
 *
 * <p>Wiki rules implemented here (RuneScape Wiki, <i>Dungeoneering</i> "Doors" and "Death",
 * <i>Dungeoneering/Doors</i>, <i>Dungeoneering keys</i>, <i>Dungeoneering/Rooms</i>, <i>Guardian door</i>):
 * <ul>
 * <li>"When a door has not yet been opened by anyone in the party, the first attempt to open it will reveal
 *     the room on the other side, and the player will not enter. It is the second attempt in which the player
 *     enters."</li>
 * <li>Guardian doors stay locked until every monster in the room is dead.</li>
 * <li>Keys go straight into the party's key bag ("Your party found a key: ..."); one door per key.</li>
 * <li>Skill doors: the required level in the door's skill (boosts count); success gives (level x 5) + 10
 *     experience in that skill and 10% of it as Dungeoneering experience.</li>
 * <li>Death respawns the player in the starting room and counts towards the -6% death penalty.</li>
 * </ul>
 * World thread only.
 */
final class Native950DgFloor {
    static final Map<Native950Instances.Instance, Native950DgFloor> LIVE = new IdentityHashMap<Native950Instances.Instance, Native950DgFloor>();
    private static final Map<NPC, Native950DgFloor> MONSTER_FLOOR = new IdentityHashMap<NPC, Native950DgFloor>();

    // ------------------------------------------------------------------ skill doors (original 910 SkillDoors table)
    static final int[] SKILL = {Skills.RUNECRAFTING, Skills.STRENGTH, Skills.MINING, Skills.FIREMAKING, Skills.MAGIC,
            Skills.PRAYER, Skills.WOODCUTTING, Skills.SMITHING, Skills.CRAFTING, Skills.AGILITY, Skills.THIEVING,
            Skills.SUMMONING, Skills.DIVINATION, Skills.HERBLORE, Skills.FARMING, Skills.CONSTRUCTION};
    static final String[] SKILL_NAME = {"Runed door", "Barred door", "Pile of rocks", "Flammable debris", "Magical barrier",
            "Dark spirit", "Wooden barricade", "Broken key door", "Broken pulley door", "Locked door", "Padlocked door",
            "Ramokee exile", "Divine door", "Liquid lock door", "Vine-covered door", "Collapsing doorframe"};
    static final int[][] SKILL_CLOSED = {
            {50278, 50279, 50280, 53953, 55741}, {50272, 50273, 50274, 53951, 55739}, {50305, 50306, 50307, 53962, 55750},
            {50314, 50315, 50316, 53965, 55753}, {50329, 50330, 50331, 53970, 55758}, {50332, 50333, 50334, 53971, 55759},
            {50317, 50318, 50319, 53966, 55754}, {50308, 50309, 50310, 53963, 55751}, {50299, 50300, 50301, 53960, 55748},
            {-1, 50288, 50289, 53956, 55744}, {-1, 50294, 50295, 53958, 55746}, {-1, 50327, 50328, 53969, 55757},
            {17152, 17153, 17155, 17158, 17159}, {-1, 50336, 50337, 53972, 55760}, {-1, 50324, 50325, 53968, 55756},
            {-1, 50282, 50283, 53954, 55742}};
    /** Open replacement at the door tile, or null when the obstacle stands in front of an ordinary door and vanishes. */
    static final int[][] SKILL_OPEN = {
            null, {50275, 50276, 50277, 53952, 55740}, null, null, null, null,
            {50320, 50321, 50322, 53967, 55755}, {50311, 50312, 50313, 53964, 55752}, {50302, 50303, 50304, 53961, 55749},
            {50290, 50291, 50292, 53957, 55745}, {50296, 50297, 50298, 53959, 55747}, null,
            {17160, 17161, 17162, 17163, 55762}, {50338, 50339, 50340, 53973, 55761}, null,
            {50284, 50285, 50286, 53955, 55743}};
    /** Dungeoneering/Doors, "Message received upon failure". */
    static final String[] SKILL_FAIL = {
            "You imbue the door with the wrong type of rune energy, and it reacts explosively.",
            "You pull a muscle while attempting to move the plank.",
            "You fail to mine the obstruction, and are harmed by falling debris.",
            "The pile of debris fails to ignite. The same cannot be said for your clothes.",
            "You fail to dispel the barrier and take a surge of magical energy to the face.",
            "The gods snub your prayer, and the dark spirit attacks you.",
            "You swing the axe against the grain and are showered with sharp splinters of wood.",
            "You hit your hand with the hammer. Needless to say, the key is still broken.",
            "The rope snaps again as you attempt to fix it, and you crush your hands in the mechanism.",
            "You miss the chain, and set off the trap.",
            "You set off a booby trap inside the lock, and fail to pick it.",
            "You fail to dismiss the rogue familiar, and it punches you in anger.",
            "The energy in the wisp is too strong for you.",
            "You incorrectly mix the ingredients, making it explode.",
            "You hurt your hands on the vicious thorns covering the vines.",
            "You dislodge some debris while attempting to fix the door, and it falls on you."};

    static final class RoomState {
        final Native950DgLayout.Room room;
        boolean revealed;
        final List<NPC> alive = new ArrayList<NPC>();
        final boolean[] cleared = new boolean[4];
        FloorItem key;
        Native950DaemonheimResources.Resources resources;
        Native950DgPuzzle puzzle;
        RoomState(Native950DgLayout.Room room) { this.room = room; }
    }

    final Native950DgLayout layout;
    final int floor, theme, complexity, size, difficulty;
    final boolean high;
    final Native950DgBossData.Room bossRoom;
    final Native950DgRooms.Placement[][] placement;
    final Random random;
    /** The floor's seed; start-room tables and allocations draw from their own generators so the floor's stream is unchanged. */
    long seed;
    Native950Instances.Instance instance;
    WorldTile base;
    final List<Player> members = new ArrayList<Player>();
    final Set<Integer> keybag = new LinkedHashSet<Integer>();
    final Map<Native950DgLayout.Room, RoomState> rooms = new IdentityHashMap<Native950DgLayout.Room, RoomState>();
    final Map<NPC, Integer> corpses = new IdentityHashMap<NPC, Integer>();
    final List<NPC> extras = new ArrayList<NPC>();
    int mobsSpawned, mobsKilled, bonusOpened;
    boolean ended;
    /** Gatestones placed on this floor (Native950DgSpells). */
    final Native950DgSpells.State spells = new Native950DgSpells.State();

    private Native950DgFloor(Native950DgLayout layout, int floor, int theme, int complexity, int size, int difficulty,
                             Native950DgBossData.Room bossRoom, Random random) {
        this.layout = layout; this.floor = floor; this.theme = theme; this.complexity = complexity; this.size = size;
        this.difficulty = difficulty; this.high = complexity == Native950DungeoneeringRewards.COMPLEXITY_HIGH;
        this.bossRoom = bossRoom; this.random = random;
        placement = new Native950DgRooms.Placement[layout.width][layout.height];
        for (Native950DgLayout.Room r : layout.rooms()) rooms.put(r, new RoomState(r));
    }

    // ------------------------------------------------------------------ construction

    /** Skill doors on the critical path stay openable by the party: its best level minus 0..9 (original generator). */
    static Native950DgLayout.SkillDoors skillDoors(final int theme, final List<Player> party) {
        return new Native950DgLayout.SkillDoors() {
            public int count() { return SKILL.length; }
            public boolean available(int index) { return SKILL_CLOSED[index][theme] != -1; }
            public int level(int index, boolean crit, Random random) {
                int best = 1;
                for (Player p : party) best = Math.max(best, p.getSkills().getLevelForXp(SKILL[index]));
                int cap = SKILL[index] == Skills.SUMMONING || SKILL[index] == Skills.PRAYER ? 100 : 106;
                return crit ? Math.max(1, best - random.nextInt(10)) : 1 + random.nextInt(cap);
            }
        };
    }

    /** Pure layout-to-template planning; no world state. */
    static Native950DgFloor plan(int floor, int complexity, int size, int difficulty, long seed, List<Player> party,
                                  Native950DgBossData.Room bossRoom) {
        int theme = Native950DgRooms.mapTheme(floor);
        boolean high = complexity == Native950DungeoneeringRewards.COMPLEXITY_HIGH;
        Random random = new Random(seed ^ 0x5DEECE66DL);
        Native950DgLayout layout = Native950DgLayout.generate(size, high, seed, high, high ? skillDoors(theme, party) : null);
        Native950DgFloor f = new Native950DgFloor(layout, floor, theme, complexity, size, difficulty, bossRoom, random);
        f.seed = seed;
        for (Native950DgLayout.Room r : layout.rooms()) {
            Native950DgRooms.Placement p;
            if (r.boss()) p = Native950DgRooms.boss(bossRoom, r.entryDir());
            else if (r.puzzle()) {
                p = Native950DgRooms.puzzle(Native950DgPuzzles.pick(theme, random), r.entryDir(), r.doorMask(), theme);
                f.rooms.get(r).puzzle = Native950DgPuzzles.create(f, f.rooms.get(r), p.puzzle, p.order);
            } else p = Native950DgRooms.choose(r.start() ? Native950DgRooms.start() : Native950DgRooms.normal(), r.doorMask(), theme, high, random);
            f.placement[r.x][r.y] = p;
        }
        return f;
    }

    /** Cache copies for one room (2x2 chunks on planes 0 and 1). */
    Native950Instances.Copy[] roomCopies(Native950DgLayout.Room r) {
        Native950DgRooms.Placement p = placement[r.x][r.y];
        List<Native950Instances.Copy> copies = new ArrayList<Native950Instances.Copy>();
        for (int plane = 0; plane < 2; plane++) for (int ox = 0; ox < 2; ox++) for (int oy = 0; oy < 2; oy++) {
            int[] d = Native950DgRooms.chunkOffset(ox, oy, p.rotation);
            copies.add(Native950Instances.Copy.extended(p.sourceChunkX + ox, p.sourceChunkY + oy, 1, 1, plane,
                    r.x * 2 + d[0], r.y * 2 + d[1], plane, p.rotation));
        }
        return copies.toArray(new Native950Instances.Copy[0]);
    }

    /**
     * Start-room-only scene inside the full floor address space. Unrevealed rooms stay SKIP so the
     * minimap shows fog until {@link #reveal} materializes them (wiki gradual unlock).
     */
    Native950Instances.Template template(String name) {
        Native950DgLayout.Room s = layout.start();
        int[] e = Native950DgRooms.local(7, 7, placement[s.x][s.y].rotation);
        int widthChunks = (layout.width * 2 + 7) / 8 * 8, heightChunks = (layout.height * 2 + 7) / 8 * 8;
        return Native950Instances.Template.timedBounded(name, new WorldTile(s.x * 16 + e[0], s.y * 16 + e[1], 0),
                widthChunks, heightChunks, roomCopies(s));
    }

    /** Builds the instance for the leader, admits the other members and dresses the start-room doors. */
    void install(Player leader, List<Player> party) {
        Native950DgRooms.verify(theme);
        verifySkillDoors();
        instance = Native950Instances.enter(leader, template("dungeoneering-floor"));
        base = instance.localTile(0, 0, 0);
        LIVE.put(instance, this);
        members.add(leader);
        for (Player p : party) if (p != leader && Native950Instances.join(p, instance)) members.add(p);
        RoomState start = rooms.get(layout.start());
        start.revealed = true;
        dressDoors(layout.start());
        spawnKey(start);
        int[] smuggler = Native950DgRooms.local(8, 8, placement[layout.start().x][layout.start().y].rotation);
        spawnExtra(Native950DgRooms.SMUGGLER, tile(layout.start(), smuggler[0], smuggler[1]));
        startTable = Native950DgStart.tables(this, members);
    }
    /** The starting room's table piles (Native950DgStart). */
    List<FloorItem> startTable = new ArrayList<FloorItem>();

    private void verifySkillDoors() {
        for (int i = 0; i < SKILL.length; i++) {
            int closed = SKILL_CLOSED[i][theme];
            if (closed < 0) continue;
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(closed);
            if (d == null || !SKILL_NAME[i].equals(d.name)) throw new IllegalStateException("Skill door identity changed: " + closed);
            if (SKILL_OPEN[i] != null) {
                ObjectDefinitions o = ObjectDefinitions.getObjectDefinitions(SKILL_OPEN[i][theme]);
                if (o == null || !"Door".equals(o.name)) throw new IllegalStateException("Open skill door identity changed: " + SKILL_OPEN[i][theme]);
            }
        }
        for (int[] ids : new int[][]{{Native950DgRooms.DOOR[theme], 0}, {Native950DgRooms.GUARDIAN_DOOR[theme], 1}, {Native950DgRooms.KEY_LOCK, 2}}) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(ids[0]);
            String expected = ids[1] == 0 ? "Door" : ids[1] == 1 ? "Guardian door" : "Orange triangle door";
            if (d == null || !expected.equals(d.name)) throw new IllegalStateException("Daemonheim door identity changed: " + ids[0]);
        }
        com.rs.cache.loaders.ItemDefinitions key = Native950CacheItems.definition(Native950DgRooms.KEY_ITEM);
        if (key == null || !"Orange triangle key".equals(key.name)) throw new IllegalStateException("Daemonheim key identity changed");
    }

    private void dressDoors(Native950DgLayout.Room r) {
        for (int dir = 0; dir < 4; dir++) {
            int type = r.door(dir);
            if (type == Native950DgLayout.DOOR_NONE || type == Native950DgLayout.DOOR_NORMAL) continue;
            int[] door = Native950DgRooms.doorTile(dir), front = Native950DgRooms.frontTile(dir);
            if (type == Native950DgLayout.DOOR_GUARDIAN) spawnObject(Native950DgRooms.GUARDIAN_DOOR[theme], dir, tile(r, door[0], door[1]));
            else if (type == Native950DgLayout.DOOR_KEY) {
                int key = layout.neighbour(r, dir).lock();
                spawnObject(Native950DgRooms.KEY_DOOR[theme] + key, dir, tile(r, door[0], door[1]));
                spawnObject(Native950DgRooms.KEY_LOCK + key, dir, tile(r, front[0], front[1]));
            } else if (type == Native950DgLayout.DOOR_SKILL) {
                int index = r.skillDoor(dir);
                if (SKILL_OPEN[index] == null) spawnObject(SKILL_CLOSED[index][theme], dir, tile(r, front[0], front[1]));
                else spawnObject(SKILL_CLOSED[index][theme], dir, tile(r, door[0], door[1]));
            }
        }
    }
    private void spawnObject(int id, int rotation, WorldTile tile) { World.spawnObject(new WorldObject(id, 10, rotation, tile)); }
    private void removeObjectAt(WorldTile tile) {
        WorldObject o = World.getObjectWithType(tile, 10);
        if (o != null) World.removeObject(o);
    }

    WorldTile tile(Native950DgLayout.Room r, int localX, int localY) {
        return new WorldTile(base.getX() + r.x * 16 + localX, base.getY() + r.y * 16 + localY, 0);
    }
    Native950DgLayout.Room roomAt(WorldTile t) {
        if (t == null || base == null || t.getPlane() != 0) return null;
        int lx = t.getX() - base.getX(), ly = t.getY() - base.getY();
        if (lx < 0 || ly < 0) return null;
        return layout.room(lx / 16, ly / 16);
    }
    boolean contains(WorldTile t) { return !ended && instance != null && !instance.released() && instance.containsTile(t); }

    // ------------------------------------------------------------------ registry

    static Native950DgFloor at(WorldTile t) {
        if (t == null) return null;
        Native950Instances.Instance i = Native950Instances.byRegion(t.getRegionId());
        Native950DgFloor f = i == null ? null : LIVE.get(i);
        return f == null || f.ended ? null : f;
    }
    static Native950DgFloor of(Player p) {
        if (p == null || !p.isNative950()) return null;
        Native950Dungeoneering.Run run = Native950Dungeoneering.run(p);
        return run == null || run.generated == null || run.generated.ended ? null : run.generated;
    }
    static boolean inAnyFloor(WorldTile t) { return at(t) != null; }
    /** Entities compare equal by tile (WorldTile.equals): membership is by identity. */
    static boolean has(List<?> list, Object o) { for (Object x : list) if (x == o) return true; return false; }
    boolean member(Player p) { return has(members, p); }

    // ------------------------------------------------------------------ doors

    static boolean handlesObject(WorldObject o, int option) {
        if (o == null) return false;
        Native950DgFloor f = at(o);
        if (f != null && f.puzzleAt(o, option) != null) return true;
        if (option != 1) return false;
        return f != null && f.doorDir(o) >= 0 || f != null && Native950DgRooms.isExit(o.getId())
                || f != null && Native950DgSpells.isPortal(o.getId()) && f.roomAt(o) == f.layout.start();
    }

    /** Every door, lock, obstacle and exit id a generated floor can hold (boss-hook id index). */
    static int[] objectIds() {
        Set<Integer> ids = new LinkedHashSet<Integer>();
        for (int t = 0; t < Native950DgRooms.THEMES; t++) {
            ids.add(Native950DgRooms.DOOR[t]); ids.add(Native950DgRooms.GUARDIAN_DOOR[t]);
            for (int k = 0; k < 64; k++) ids.add(Native950DgRooms.KEY_DOOR[t] + k);
            for (int i = 0; i < SKILL.length; i++) {
                if (SKILL_CLOSED[i][t] > 0) ids.add(SKILL_CLOSED[i][t]);
                if (SKILL_OPEN[i] != null && SKILL_OPEN[i][t] > 0) ids.add(SKILL_OPEN[i][t]);
            }
        }
        for (int k = 0; k < 64; k++) ids.add(Native950DgRooms.KEY_LOCK + k);
        for (int id : Native950DgRooms.EXITS) ids.add(id);
        for (int id : Native950DgSpells.PORTAL) ids.add(id);
        Native950DgPuzzles.addIds(ids);
        Native950DgConstruction.addIds(ids);
        Native950DgFarming.addIds(ids);
        Native950DgTextiles.addIds(ids);
        int[] out = new int[ids.size()]; int n = 0;
        for (int id : ids) out[n++] = id;
        return out;
    }
    /** Boss-hook claim: a floor member using a floor door or the start-room exit. */
    static boolean accepts(Player p, WorldObject o, int option) {
        Native950DgFloor f = of(p);
        return f != null && f.contains(o) && (Native950DgConstruction.claims(p,o,option)||Native950DgFarming.accepts(p,o,option)||Native950DgTextiles.accepts(p,o,option)||handlesObject(o, option));
    }
    /**
     * The tile to stand on: just inside the door on the player's side, or one step further in when a lock or
     * obstacle stands on that tile. Null (ordinary object reach) for the exit.
     */
    WorldTile approach(Player p, WorldObject o) {
        RoomState pr = puzzleAt(o, 0);
        if (pr != null) return pr.puzzle.approach(p, o); // null: the ordinary object reach
        if (Native950DgRooms.isExit(o.getId())) {
            // The starting room's exit stands against its template west wall at (0,2)-(0,3); it is used from (1,2).
            Native950DgLayout.Room s = layout.start();
            int[] front = Native950DgRooms.local(1, 2, placement[s.x][s.y].rotation);
            return tile(s, front[0], front[1]);
        }
        if (Native950DgSpells.isPortal(o.getId())) {
            // The group gatestone portal (3x1) stands against the template south wall at (3,0)-(5,0); entered from (4,1).
            Native950DgLayout.Room s = layout.start();
            int[] front = Native950DgRooms.local(4, 1, placement[s.x][s.y].rotation);
            return tile(s, front[0], front[1]);
        }
        int dir = doorDir(o);
        Native950DgLayout.Room r = roomAt(o), here = roomAt(p);
        if (dir < 0 || r == null) return null;
        Native950DgLayout.Room side = r; int d = dir;
        Native950DgLayout.Room other = layout.neighbour(r, dir);
        if (here != null && here != r && here == other) { side = other; d = (dir + 2) & 3; }
        int[] front = Native950DgRooms.frontTile(d);
        WorldTile t = tile(side, front[0], front[1]);
        if (World.isFloorFree(0, t.getX(), t.getY())) return t;
        int[] step = Native950DgRooms.local(2, 7, d, 1, 2, 0);
        return tile(side, step[0], step[1]);
    }

    /** The revealed challenge room owning this switch or tile, or null. */
    RoomState puzzleAt(WorldObject o) { return puzzleAt(o, 1); }
    /** The revealed challenge room whose puzzle claims this object for this option (0: any claim), or null. */
    RoomState puzzleAt(WorldObject o, int option) {
        if (o == null) return null;
        Native950DgLayout.Room r = roomAt(o);
        RoomState rs = r == null ? null : rooms.get(r);
        if (rs == null || rs.puzzle == null || !rs.revealed) return null;
        if (option == 0) { for (int op = 1; op <= 5; op++) if (rs.puzzle.claimsObject(o, op)) return rs; return null; }
        return rs.puzzle.claimsObject(o, option) ? rs : null;
    }
    /** Pass-1 lookup kept for the acceptance programs: by id only. */
    RoomState puzzleRoomOf(WorldObject o) {
        if (o == null || !Native950DgPuzzles.isPuzzleObject(o.getId())) return null;
        Native950DgLayout.Room r = roomAt(o);
        RoomState rs = r == null ? null : rooms.get(r);
        return rs != null && rs.puzzle != null && rs.revealed ? rs : null;
    }

    /** Direction of the room edge this object stands on (door tile or the tile in front of it), or -1. */
    int doorDir(WorldObject o) {
        Native950DgLayout.Room r = roomAt(o);
        if (r == null) return -1;
        int rx = o.getX() - base.getX() - r.x * 16, ry = o.getY() - base.getY() - r.y * 16;
        boolean midY = ry == 7 || ry == 8, midX = rx == 7 || rx == 8;
        int dir = midY && rx <= 1 ? Native950DgLayout.W : midY && rx >= 14 ? Native950DgLayout.E
                : midX && ry <= 1 ? Native950DgLayout.S : midX && ry >= 14 ? Native950DgLayout.N : -1;
        return dir >= 0 && r.hasDoor(dir) ? dir : -1;
    }

    void handleObject(Player p, WorldObject o, int option) {
        if (ended || !has(members, p)) return;
        if(Native950DgConstruction.claims(p,o,option)){Native950DgConstruction.object(p,o,option);return;}
        if(Native950DgFarming.accepts(p,o,option)){Native950DgFarming.handle(p,o,option);return;}
        if(Native950DgTextiles.accepts(p,o,option)){Native950DgTextiles.handle(p,o,option);return;}
        if (Native950DgRooms.isExit(o.getId()) && roomAt(o) == layout.start()) {
            Native950Dungeoneering.exit(p, false);
            return;
        }
        if (Native950DgSpells.isPortal(o.getId()) && roomAt(o) == layout.start()) {
            Native950DgSpells.portal(p, this);
            return;
        }
        RoomState puzzleRoom = puzzleAt(o, option);
        if (puzzleRoom != null) { puzzleRoom.puzzle.object(p, o, option); return; }
        int dir = doorDir(o);
        Native950DgLayout.Room r = roomAt(o), here = roomAt(p);
        if (dir < 0 || r == null || here == null) return;
        Native950DgLayout.Room from, to; int d;
        Native950DgLayout.Room other = layout.neighbour(r, dir);
        if (here == r) { from = r; to = other; d = dir; }
        else if (here == other) { from = other; to = r; d = (dir + 2) & 3; }
        else return;
        if (to == null) return;
        RoomState fs = rooms.get(from);
        if (to.parent() == from && !fs.cleared[d]) {
            int type = from.door(d);
            // Wiki Guardian door: exits of a room with living guardians stay locked. Key/skill doors are
            // their own gates (and must not show the guardian line). Plain doors with monsters also block
            // so a room cannot be walked through without clearing it.
            if (type == Native950DgLayout.DOOR_GUARDIAN || type == Native950DgLayout.DOOR_NORMAL) {
                if (!from.start() && !fs.alive.isEmpty()) {
                    p.sendMessage("The door will not unlock until all the guardians in the room have been slain.");
                    return;
                }
                if (type == Native950DgLayout.DOOR_GUARDIAN) openGuardians(fs);
                else fs.cleared[d] = true;
            } else if (type == Native950DgLayout.DOOR_KEY) {
                if (!unlock(p, from, d, to.lock())) return;
            } else if (type == Native950DgLayout.DOOR_SKILL) {
                if (!skillDoor(p, from, d)) return;
            } else if (type == Native950DgLayout.DOOR_PUZZLE) {
                if (fs.puzzle == null || !fs.puzzle.solved) { p.sendMessage("The door is locked. You can't see any obvious keyhole or mechanism."); return; }
                fs.cleared[d] = true;
            } else fs.cleared[d] = true;
        }
        RoomState ts = rooms.get(to);
        if (to.boss()) {
            if (!ts.revealed) { reveal(ts); p.sendMessage("You sense a powerful presence beyond this door: " + bossRoom.name + "."); return; }
            enterBoss(p);
            return;
        }
        if (!ts.revealed) { reveal(ts); return; }
        move(p, from, to, d);
    }

    private boolean unlock(Player p, Native950DgLayout.Room from, int d, int key) {
        RoomState fs = rooms.get(from);
        if (!keybag.contains(key)) { p.sendMessage("This door is locked. Your party needs the " + Native950DgRooms.keyName(key).toLowerCase() + "."); return false; }
        keybag.remove(key);
        int[] front = Native950DgRooms.frontTile(d);
        removeObjectAt(tile(from, front[0], front[1]));
        fs.cleared[d] = true;
        p.sendMessage("You unlock the door with the " + Native950DgRooms.keyName(key).toLowerCase() + ".");
        return true;
    }

    private boolean skillDoor(Player p, Native950DgLayout.Room from, int d) {
        RoomState fs = rooms.get(from);
        int index = from.skillDoor(d), level = from.skillLevel(d), skill = SKILL[index];
        if (p.getSkills().getLevel(skill) < level) {
            p.sendMessage(SKILL_FAIL[index]);
            p.sendMessage("You need a " + Skills.SKILL_NAME[skill] + " level of " + level + " to open this door.");
            return false;
        }
        int[] door = Native950DgRooms.doorTile(d), front = Native950DgRooms.frontTile(d);
        if (SKILL_OPEN[index] == null) removeObjectAt(tile(from, front[0], front[1]));
        else spawnObject(SKILL_OPEN[index][theme], d, tile(from, door[0], door[1]));
        fs.cleared[d] = true;
        double xp = level * 5 + 10;
        p.getSkills().addXp(skill, xp);
        p.getSkills().addXp(Skills.DUNGEONEERING, xp * 0.1);
        p.sendMessage("You open the " + SKILL_NAME[index].toLowerCase() + ".");
        return true;
    }

    private void openGuardians(RoomState rs) {
        for (int d = 0; d < 4; d++) {
            if (rs.room.door(d) != Native950DgLayout.DOOR_GUARDIAN || rs.cleared[d]) continue;
            int[] door = Native950DgRooms.doorTile(d);
            spawnObject(Native950DgRooms.DOOR[theme], d, tile(rs.room, door[0], door[1]));
            rs.cleared[d] = true;
        }
    }

    private void move(Player p, Native950DgLayout.Room from, Native950DgLayout.Room to, int d) {
        int back = (d + 2) & 3;
        int[] front = Native950DgRooms.frontTile(back);
        int px = p.getX() - base.getX() - from.x * 16, py = p.getY() - base.getY() - from.y * 16;
        int tx = front[0], ty = front[1];
        if (d == Native950DgLayout.E || d == Native950DgLayout.W) { if (py == 7 || py == 8) ty = py; }
        else if (px == 7 || px == 8) tx = px;
        WorldTile target = tile(to, tx, ty);
        if (!World.isFloorFree(0, target.getX(), target.getY())) {
            WorldTile alt = tile(to, d == Native950DgLayout.E || d == Native950DgLayout.W ? tx : 15 - tx, d == Native950DgLayout.E || d == Native950DgLayout.W ? 15 - ty : ty);
            target = World.isFloorFree(0, alt.getX(), alt.getY()) ? alt : tile(to, 7, 7);
        }
        if (p.getNative950Combat() != null) p.getNative950Combat().stop(p);
        p.resetWalkSteps(); p.setRouteEvent(null);
        p.setNextWorldTile(target);
    }

    // ------------------------------------------------------------------ rooms

    void reveal(RoomState rs) {
        if (rs.revealed) return;
        rs.revealed = true;
        Native950DgLayout.Room r = rs.room;
        if (!r.crit()) bonusOpened++;
        if (!r.start() && !r.boss()) {
            // Publish this room's chunks into the live instance (was SKIP fog). Boss rooms use the
            // separate boss chamber; start was mapped at install.
            Native950Instances.materialize(instance, roomCopies(r));
            dressDoors(r);
        }
        if (r.boss() || r.start()) return;
        // Guardian doors lock exits of THIS room until its monsters are dead (wiki Guardian door:
        // "defeat all monsters in the room"). Never auto-unlock on reveal - a failed spawn used to call
        // openGuardians here and left every guardian door already unlocked.
        boolean guardian = false;
        for (int d = 0; d < 4; d++) if (r.door(d) == Native950DgLayout.DOOR_GUARDIAN) guardian = true;
        // Dungeoneering/Monsters: "About 4/5 of the rooms one opens in Daemonheim contain one or more monsters.
        // A party with one person will encounter a maximum of three monsters in a room", one more per member.
        // Rooms with guardian doors always get guardians (otherwise the door can never unlock legitimately).
        // Non-start rooms with any children also always get guardians so a through-room cannot be walked
        // without combat (plain NORMAL exits used to allow enter-and-exit).
        boolean through = !r.children().isEmpty();
        int max = 2 + Math.max(1, difficulty);
        int count = rs.puzzle != null && !rs.puzzle.monsters() ? 0
                : guardian || through ? 1 + random.nextInt(max)
                : random.nextInt(5) != 0 ? 1 + random.nextInt(max) : 0;
        spawnRoomMonsters(rs, count, guardian || through);
        if (rs.puzzle != null) rs.puzzle.open();
        spawnKey(rs);
        if (high && rs.puzzle == null) spawnResources(rs); // challenge rooms keep their floor clear (flip-tile grid, lever routes)
    }

    /**
     * Fills a revealed room with floor monsters. Guardian rooms must end with at least one living guardian;
     * plain rooms may stay empty (~1/5). Retries picks and tiles so a transient free-tile miss cannot leave
     * a guardian door permanently locked - and never unlocks guardians here (that only happens on death).
     */
    private void spawnRoomMonsters(RoomState rs, int count, boolean guardian) {
        if (count <= 0 && !guardian) return;
        if (guardian && count < 1) count = 1;
        int combat = averageCombat();
        int want = Math.max(count, guardian ? 1 : 0);
        for (int attempt = 0; attempt < 48 && rs.alive.size() < want; attempt++) {
            Native950DgMonsters.Version v = Native950DgMonsters.pick(theme,
                    Native950DgMonsters.targetLevel(combat, floor, high, want, random), random);
            if (v == null) continue;
            WorldTile t = freeTile(rs.room, attempt < 24 ? v.size : 1);
            if (t == null && v.size > 1) t = freeTile(rs.room, 1);
            if (t == null) t = fallbackTile(rs.room);
            if (t == null) continue;
            spawnMonster(rs, v, t);
        }
        // Last resort for guardian rooms: force a centre spawn so the door cannot soft-lock the floor.
        if (guardian && rs.alive.isEmpty()) {
            Native950DgMonsters.Version v = Native950DgMonsters.pick(theme, Math.max(1, combat), random);
            WorldTile t = fallbackTile(rs.room);
            if (v != null && t != null) spawnMonster(rs, v, t);
            if (rs.alive.isEmpty())
                throw new IllegalStateException("Guardian room " + rs.room + " revealed with no monsters (theme " + theme + ")");
        }
    }

    /**
     * High complexity: "Objects related to skills and resources can be randomly found in any room" (Dungeoneering/Rooms):
     * a wall-climbing tree and an ore deposit each in about a third of rooms (the original generator's rates), and a
     * fishing spot where the room template has a pond. Tiers go up to the party's best tier so someone can use them.
     */
    private void spawnResources(RoomState rs) {
        int wood = 0, ore = 0, fish = 0;
        for (Player p : members) {
            wood = Math.max(wood, Math.min(9, Math.min(p.getSkills().getLevelForXp(Skills.WOODCUTTING), p.getSkills().getLevelForXp(Skills.FIREMAKING)) / 10));
            ore = Math.max(ore, Math.min(9, Math.min(p.getSkills().getLevelForXp(Skills.MINING), p.getSkills().getLevelForXp(Skills.SMITHING)) / 10));
            fish = Math.max(fish, Math.min(9, Math.min(p.getSkills().getLevelForXp(Skills.FISHING), p.getSkills().getLevelForXp(Skills.COOKING)) / 10));
        }
        Native950DaemonheimResources.Resources r = new Native950DaemonheimResources.Resources(this, random.nextInt(wood + 1), random.nextInt(ore + 1), random.nextInt(fish + 1));
        if (random.nextInt(3) == 0) { WorldTile t = freeTile(rs.room, 1); if (t != null) r.tree = Native950DaemonheimResources.floorNode(this, r, 49705 + 2 * r.woodTier, t); }
        if (random.nextInt(3) == 0) { WorldTile t = freeTile(rs.room, 1); if (t != null) r.rock = Native950DaemonheimResources.floorNode(this, r, 49766 + 2 * r.oreTier, t); }
        for (int x = 0; x < 16 && r.fish == null; x++) for (int y = 0; y < 16 && r.fish == null; y++) {
            WorldTile t = tile(rs.room, x, y);
            WorldObject o = World.getObjectWithType(t, 10);
            if (o != null && o.getId() == 49922) Native950DaemonheimResources.floorFish(this, r, t);
        }
        rs.resources = r;
        // Original generator has one mastyx per ordinary room; exact retail density is unverified.
        WorldTile hunterTile=freeTile(rs.room,3);if(hunterTile!=null)Native950DgHunter.spawn(this,random.nextInt(10),hunterTile);
        Native950DgTextiles.reveal(this,rs);
    }

    private int averageCombat() {
        int sum = 0, n = 0;
        for (Player p : members) { sum += p.getSkills().getCombatLevelWithSummoning(); n++; }
        return n == 0 ? 3 : sum / n;
    }

    private WorldTile freeTile(Native950DgLayout.Room r, int size) {
        size = Math.max(1, size);
        for (int tries = 0; tries < 80; tries++) {
            int span = 12 - size + 1;
            if (span < 1) return null;
            int x = 2 + random.nextInt(span), y = 2 + random.nextInt(span);
            if (x <= 9 && x + size >= 6 && (y <= 3 || y + size >= 12)) continue; // keep N/S doorways clear
            if (y <= 9 && y + size >= 6 && (x <= 3 || x + size >= 12)) continue; // keep W/E doorways clear
            WorldTile t = tile(r, x, y);
            // Prefer an open footprint (its surrounding ring free too) so melee can reach it; relax late.
            if (tries < 40 ? World.isFloorFree(0, t.getX() - 1, t.getY() - 1, size + 2) : World.isFloorFree(0, t.getX(), t.getY(), size)) return t;
        }
        return null;
    }

    /** Last-resort standing tile near the room centre when freeTile cannot place a guardian. */
    private WorldTile fallbackTile(Native950DgLayout.Room r) {
        for (int[] at : new int[][]{{7, 7}, {8, 8}, {6, 6}, {7, 8}, {8, 7}, {6, 7}, {7, 6}, {5, 5}, {9, 9}}) {
            WorldTile t = tile(r, at[0], at[1]);
            if (World.isFloorFree(0, t.getX(), t.getY(), 1)) return t;
        }
        return null;
    }

    private void spawnMonster(RoomState rs, Native950DgMonsters.Version v, WorldTile t) { spawnMonster(rs, v, t, false); }
    /** A room monster; a passive one (monolith shades) never picks a player on its own but fights back when attacked. */
    NPC spawnMonster(RoomState rs, Native950DgMonsters.Version v, WorldTile t, boolean passive) {
        Native950NpcCombatProfile profile = Native950DgMonsters.profile(v.npcId);
        if (profile == null) return null;
        return spawnMonster(rs, v, t, passive ? Native950DgMonsters.passive(profile) : profile);
    }
    /** A room monster fighting with a puzzle's own profile (the ghosts room's melee ghosts). */
    NPC spawnMonster(RoomState rs, Native950DgMonsters.Version v, WorldTile t, Native950NpcCombatProfile profile) {
        if (profile == null) return null;
        Player any = members.isEmpty() ? null : members.get(0);
        if (any == null || any.getNative950Combat() == null) return null;
        NPC npc = NPC.createNative950(v.npcId, t, profile.size);
        World.addNative950Npc(npc); World.updateEntityRegion(npc);
        Native950World.getInstance().nativeNpcs().add(npc);
        any.getNative950Combat().register(npc, profile);
        rs.alive.add(npc);
        MONSTER_FLOOR.put(npc, this);
        mobsSpawned++;
        return npc;
    }
    /** A puzzle monster dies without a kill (the monolith is charged or bursts): death animation, then it is removed. */
    void dismissMonster(RoomState rs, NPC npc, int deathAnimation) {
        if (npc == null || corpses.containsKey(npc)) return;
        rs.alive.removeIf(x -> x == npc);
        npc.resetWalkSteps();
        if (deathAnimation > 0) npc.setNextAnimation(new com.rs.game.Animation(deathAnimation));
        corpses.put(npc, 2);
    }
    int partySize() { return Math.max(1, members.size()); }
    int partyCombat() { return averageCombat(); }

    private void spawnExtra(int npcId, WorldTile t) {
        com.rs.cache.loaders.NPCDefinitions d = com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(npcId);
        if (d == null || !"Smuggler".equals(d.name)) return;
        NPC npc = NPC.createNative950(npcId, t, Math.max(1, d.size));
        World.addNative950Npc(npc); World.updateEntityRegion(npc);
        Native950World.getInstance().nativeNpcs().add(npc);
        extras.add(npc);
    }

    private void spawnKey(RoomState rs) {
        Native950DgLayout.Room r = rs.room;
        if (r.key() < 0 || rs.key != null || keybag.contains(r.key())) return;
        Native950DgRooms.Placement p = placement[r.x][r.y];
        int kx = p.template == null ? 7 : p.template.keyX, ky = p.template == null ? 7 : p.template.keyY;
        if (p.puzzle >= 0) {
            int[][] spots = Native950DgPuzzles.type(p.puzzle).keySpots;
            kx = spots == null ? 7 : spots[p.order][0]; ky = spots == null ? 7 : spots[p.order][1];
        }
        int[] at = Native950DgRooms.local(kx, ky, p.rotation);
        WorldTile t = tile(r, at[0], at[1]);
        FloorItem item = World.addGroundItem(new Item(Native950DgRooms.KEY_ITEM + 2 * r.key()), t, null, false, -1, 2, -1, true);
        if (item != null) { item.markNative950(); rs.key = item; }
    }

    /** Native950DgJournals.take hook: a floor key goes to the party key bag instead of a backpack. */
    static Native950Containers.Result takeKey(Player p, Native950Containers c, FloorItem item) {
        if (item == null || item.getId() < Native950DgRooms.KEY_ITEM || item.getId() > Native950DgRooms.KEY_ITEM + 2 * 63) return null;
        Native950DgFloor f = at(item.getTile());
        if (f == null) return null;
        RoomState owner = null;
        for (RoomState rs : f.rooms.values()) if (rs.key == item) owner = rs;
        if (owner == null) return null;
        if (!has(f.members, p)) return Native950Containers.Result.STALE;
        // Dungeoneering keys: a key goes straight into the party's key bag (the ring of kinship's key list); it never
        // needs, or passes through, a backpack slot.
        Native950Containers.Result r = Native950Containers.Result.consumed(1);
        int key = owner.room.key();
        owner.key = null;
        f.keybag.add(key);
        for (Player m : f.members) m.sendMessage("Your party found a key: " + Native950DgRooms.keyName(key) + ".");
        return r;
    }

    // ------------------------------------------------------------------ challenge-room NPCs and item uses (boss-module hooks)
    private static Native950DgPuzzle livePuzzle(Player p, NPC n) {
        Native950DgPuzzle z = Native950DgPuzzle.ofNpc(n);
        return z != null && !z.f.ended && z.f == of(p) && z.f.contains(p) && z.rs.revealed ? z : null;
    }
    static boolean acceptsPuzzleNpc(Player p, NPC n, int option) { Native950DgPuzzle z = livePuzzle(p, n); return z != null && z.claimsNpc(n, option); }
    static void usePuzzleNpc(Player p, NPC n, int option) { Native950DgPuzzle z = livePuzzle(p, n); if (z != null && z.claimsNpc(n, option)) z.npc(p, n, option); }
    static boolean acceptsPuzzleItemOnNpc(Player p, NPC n, int itemId) { Native950DgPuzzle z = livePuzzle(p, n); return z != null && z.claimsItemOnNpc(n, itemId); }
    static void usePuzzleItemOnNpc(Player p, NPC n, int slot, int itemId) { Native950DgPuzzle z = livePuzzle(p, n); if (z != null && z.claimsItemOnNpc(n, itemId)) z.itemOnNpc(p, n, slot, itemId); }
    private static RoomState puzzleRoomFor(Player p, WorldObject o) {
        Native950DgFloor f = of(p);
        if (f == null || o == null || !f.contains(p) || !f.contains(o)) return null;
        Native950DgLayout.Room r = f.roomAt(o);
        RoomState rs = r == null ? null : f.rooms.get(r);
        return rs != null && rs.puzzle != null && rs.revealed ? rs : null;
    }
    static boolean acceptsPuzzleItemOnObject(Player p, WorldObject o, int itemId) { RoomState rs = puzzleRoomFor(p, o); return rs != null && rs.puzzle.claimsItemOnObject(o, itemId); }
    static void usePuzzleItemOnObject(Player p, WorldObject o, int slot, int itemId) { RoomState rs = puzzleRoomFor(p, o); if (rs != null && rs.puzzle.claimsItemOnObject(o, itemId)) rs.puzzle.itemOnObject(p, o, slot, itemId); }
    /** An inventory option of a puzzle item, handled by the challenge room the player stands in. */
    private static RoomState puzzleRoomOf(Player p) {
        Native950DgFloor f = of(p);
        if (f == null || !f.contains(p)) return null;
        Native950DgLayout.Room r = f.roomAt(p);
        RoomState rs = r == null ? null : f.rooms.get(r);
        return rs != null && rs.puzzle != null && rs.revealed ? rs : null;
    }
    /** A puzzle item thrown at an object without walking to it (BIG8P2 hook in the item-on-object click). */
    static boolean throwsAtPuzzle(Player p, WorldObject o, int itemId) { RoomState rs = puzzleRoomFor(p, o); return rs != null && rs.puzzle.throwsAt(p, o, itemId); }
    static Runnable capturePuzzleThrow(Player p,WorldObject o,int slot,int itemId){RoomState rs=puzzleRoomFor(p,o);
        return rs!=null&&rs.puzzle instanceof Native950DgPuzzleFishingFerret?((Native950DgPuzzleFishingFerret)rs.puzzle).captureThrow(p,o,slot,itemId):null;}
    static void throwAtPuzzle(Player p, WorldObject o, int slot, int itemId) { RoomState rs = puzzleRoomFor(p, o); if (rs != null && rs.puzzle.throwsAt(p, o, itemId)) rs.puzzle.throwAt(p, o, slot, itemId); }
    static boolean acceptsPuzzleItem(Player p, int itemId, String option) { RoomState rs = puzzleRoomOf(p); return rs != null && rs.puzzle.claimsItem(p, itemId, option); }
    static void usePuzzleItem(Player p, int slot, int itemId, String option) { RoomState rs = puzzleRoomOf(p); if (rs != null && rs.puzzle.claimsItem(p, itemId, option)) rs.puzzle.item(p, slot, itemId, option); }

    // ------------------------------------------------------------------ combat

    static String attackRefusal(Player p, NPC npc) {
        Native950DgFloor f = MONSTER_FLOOR.get(npc);
        if (f == null) return null;
        return has(f.members, p) ? null : "That monster belongs to another party's dungeon.";
    }
    static boolean ownsMonster(NPC npc) { return MONSTER_FLOOR.containsKey(npc); }

    static void onNpcDeath(Player p, NPC npc) {
        Native950DgFloor f = MONSTER_FLOOR.get(npc);
        if (f == null || f.corpses.containsKey(npc)) return;
        RoomState rs = null;
        for (RoomState s : f.rooms.values()) if (s.alive.removeIf(x -> x == npc)) rs = s;
        if (rs == null) return;
        f.mobsKilled++;
        Native950DgLoot.replaceSurfaceDrops(npc, p, f.high, f.random);
        Native950NpcCombatProfile profile = npc.getNative950CombatProfile();
        f.corpses.put(npc, profile == null ? 4 : Math.max(profile.deathTicks, profile.deathAnimationTicks) + 1);
        if (rs.alive.isEmpty()) {
            boolean had = false;
            for (int d = 0; d < 4; d++) if (rs.room.door(d) == Native950DgLayout.DOOR_GUARDIAN && !rs.cleared[d]) had = true;
            f.openGuardians(rs);
            if (had) for (Player m : f.members) if (f.roomAt(m) == rs.room) m.sendMessage("The guardian door unlocks.");
        }
    }

    private void removeNpc(NPC npc) {
        MONSTER_FLOOR.remove(npc);
        Native950World.getInstance().nativeNpcs().remove(npc);
        if (!npc.hasFinished()) World.removeNative950Npc(npc);
    }

    /** Once per world tick, driven by the first member's tick: retire corpses before the shared respawn. */
    void tick(Player p) {
        if (members.isEmpty() || members.get(0) != p) return;
        Native950DgConstruction.tick(this);
        Native950DgFarming.tick(this);
        for (RoomState rs : rooms.values()) if (rs.puzzle != null && rs.revealed) rs.puzzle.tick();
        Iterator<Map.Entry<NPC, Integer>> dead = corpses.entrySet().iterator();
        while (dead.hasNext()) {
            Map.Entry<NPC, Integer> e = dead.next();
            if (e.getValue() <= 1) { removeNpc(e.getKey()); dead.remove(); }
            else e.setValue(e.getValue() - 1);
        }
    }

    /** Dungeoneering/Rooms: the Smuggler "provides information on that floor's boss once the boss room has been found". */
    String smugglerAdvice() {
        RoomState boss = rooms.get(layout.boss());
        if (boss == null || !boss.revealed) return "Smuggler: Find the boss's chamber first, and I'll tell you what waits inside. Rooms: "
                + revealedRooms().size() + "/" + layout.rooms().size() + " opened, keys held: " + keybag.size() + ".";
        return "Smuggler: The floor's guardian is " + bossRoom.name + ". Rooms: " + revealedRooms().size() + "/" + layout.rooms().size()
                + " opened, keys held: " + keybag.size() + ".";
    }

    // ------------------------------------------------------------------ boss, death, leaving

    /** Tile in front of the door that leads into the boss room (inside its parent room). */
    WorldTile bossReturnTile() {
        Native950DgLayout.Room boss = layout.boss(), parent = boss.parent();
        int d = parent.dirTo(boss);
        int[] front = Native950DgRooms.frontTile(d);
        return tile(parent, front[0], front[1]);
    }

    void enterBoss(Player p) {
        Native950Dungeoneering.Run run = Native950Dungeoneering.run(p);
        if (run == null || run.generated != this) return;
        // A player belongs to one instance: leave the floor square (it is timed and survives) for the boss square.
        Native950Instances.onLogout(p);
        Native950BDungeoneeringFloorBosses.enter(p, run);
        if (!Native950BDungeoneeringFloorBosses.owns(p)) rejoin(p, bossReturnTile());
    }

    /** From the boss chamber's own door back to the floor, in front of the boss door. */
    void returnFromBoss(Player p) {
        Native950BossInstances.leave(p);
        Native950Instances.onLogout(p);
        rejoin(p, bossReturnTile());
    }

    /** A teleport to a tile of this floor from anywhere in the run, the boss chamber included. */
    void teleportWithin(Player p, WorldTile at) {
        if (ended || instance.released() || !contains(at)) return;
        if (Native950BDungeoneeringFloorBosses.owns(p)) {
            Native950BossInstances.leave(p);
            Native950Instances.onLogout(p);
            rejoin(p, at);
            return;
        }
        p.resetWalkSteps(); p.setRouteEvent(null);
        p.setNextWorldTile(new WorldTile(at));
    }

    void rejoin(Player p, WorldTile at) {
        if (ended || instance.released()) return;
        if (Native950Instances.of(p) == null && !Native950Instances.join(p, instance)) return;
        if (!has(members, p)) members.add(p);
        p.setNextWorldTile(at);
    }

    WorldTile startTile() {
        Native950DgLayout.Room s = layout.start();
        int[] e = Native950DgRooms.local(7, 7, placement[s.x][s.y].rotation);
        return tile(s, e[0], e[1]);
    }

    /** Dungeoneering#Death: "Upon death, players respawn in the starting room". */
    static WorldTile respawnTile(Player p) {
        Native950DgFloor f = of(p);
        return f != null && f.contains(p) ? f.startTile() : null;
    }

    /** The player leaves this floor; the floor ends when its last member has left. */
    void leave(Player p) {
        Native950DgHunter.leave(p);
        Native950DgConstruction.leave(p);
        Native950DgFarming.cancel(p);
        members.removeIf(x -> x == p);
        if (members.isEmpty()) end();
    }

    void end() {
        if (ended) return;
        ended = true;
        Native950DgHunter.end(this);
        Native950DgConstruction.end(this);
        Native950DgFarming.end(this);
        Native950DgTextiles.end(this);
        for (RoomState rs : rooms.values()) {
            for (NPC npc : new ArrayList<NPC>(rs.alive)) removeNpc(npc);
            rs.alive.clear();
            if (rs.key != null) { World.getRegion(rs.key.getTile().getRegionId()).getGroundItemsSafe().removeIf(i -> i == rs.key); rs.key = null; }
        }
        for (NPC npc : new ArrayList<NPC>(corpses.keySet())) removeNpc(npc);
        corpses.clear();
        for (RoomState rs : rooms.values()) if (rs.puzzle != null) rs.puzzle.end();
        for (NPC npc : extras) { Native950World.getInstance().nativeNpcs().remove(npc); if (!npc.hasFinished()) World.removeNative950Npc(npc); }
        extras.clear();
        Native950DaemonheimResources.retireFloor(this);
        Native950DgSpells.end(this);
        LIVE.remove(instance);
        if (instance != null && !instance.released()) Native950Instances.expire(instance);
    }

    static void releaseAll() { for (Native950DgFloor f : new ArrayList<Native950DgFloor>(LIVE.values())) f.end(); }

    /** Snapshot for acceptance programs. */
    List<Native950DgLayout.Room> revealedRooms() {
        List<Native950DgLayout.Room> out = new ArrayList<Native950DgLayout.Room>();
        for (RoomState rs : rooms.values()) if (rs.revealed) out.add(rs.room);
        return Collections.unmodifiableList(out);
    }
}
