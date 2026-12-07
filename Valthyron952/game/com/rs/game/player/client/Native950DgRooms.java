package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Daemonheim room templates in the 950 cache and the geometry shared by the floor runtime.
 *
 * <p>Every room is a 2x2-chunk (16x16 tile) square of the template map. Normal rooms sit at chunk
 * {@code (x, 240 + 48*theme ...)}, starting rooms at {@code (x, 624 + 16*theme ...)} (the low-complexity
 * starting room, without the furnace/obelisk/rift facilities, is six chunks west of the high one).
 * Door directions are W=0, N=1, E=2, S=3 at local (0,7), (7,15), (15,7), (7,0). A room placed with
 * rotation r has its template door d facing {@code (d + r) & 3}. The listed door sets come from the
 * original 910 tables and are re-checked against the themed door object in the cache ({@link #verify}).
 */
final class Native950DgRooms {
    private Native950DgRooms() { }
    static final int THEMES = 5;
    /** Map theme per floor theme index (Frozen, Abandoned 1, Furnished, Abandoned 2, Occult, Warped). */
    private static final int[] MAP_THEME = {0, 1, 2, 1, 3, 4};
    static final int[] DOOR = {50342, 50343, 50344, 53948, 55762};
    static final int[] GUARDIAN_DOOR = {50346, 50347, 50348, 53949, 55763};
    static final int[] BOSS_DOOR = {50350, 50351, 50352, 53950, 55764};
    /** Themed key door (Enter) base id; the per-key lock overlay (Unlock/Info) is {@link #KEY_LOCK} + key. */
    static final int[] KEY_DOOR = {50353, 50417, 50481, 53884, 55675};
    static final int KEY_LOCK = 50208, KEY_ITEM = 18202, SMUGGLER = 11226, EXIT = 51156;
    /** The starting room's "Dungeon exit" per map theme (cache start-room templates; pass 2 - pass 1 knew only frozen's). */
    static final int[] EXITS = {51156, 50604, 51704, 54675, 56149};
    static boolean isExit(int id) { for (int x : EXITS) if (x == id) return true; return false; }
    static final String[] COLOURS = {"Orange", "Silver", "Yellow", "Green", "Blue", "Purple", "Crimson", "Gold"};
    static final String[] SHAPES = {"triangle", "diamond", "rectangle", "pentagon", "corner", "crescent", "wedge", "shield"};

    static final class Template {
        final boolean start;
        final int chunkX, chunkY, keyX, keyY, doorMask;
        Template(boolean start, int chunkX, int chunkY, int keyX, int keyY, int doorMask) {
            this.start = start; this.chunkX = chunkX; this.chunkY = chunkY; this.keyX = keyX; this.keyY = keyY; this.doorMask = doorMask;
        }
        int sourceChunkX(boolean high) { return start && !high ? chunkX - 6 : chunkX; }
        int sourceChunkY(int theme) { return chunkY + (start ? 16 : 48) * theme; }
    }
    /** A template placed on the grid with a rotation. */
    static final class Placement {
        final Template template; final Native950DgBossData.Room boss; final int rotation, sourceChunkX, sourceChunkY;
        /** Challenge room type (Native950DgPuzzles) and door order, or -1. */
        final int puzzle, order;
        Placement(Template t, Native950DgBossData.Room boss, int rotation, int sx, int sy) {
            this(t, boss, rotation, sx, sy, -1, -1);
        }
        Placement(Template t, Native950DgBossData.Room boss, int rotation, int sx, int sy, int puzzle, int order) {
            template = t; this.boss = boss; this.rotation = rotation; sourceChunkX = sx; sourceChunkY = sy; this.puzzle = puzzle; this.order = order;
        }
    }
    /** A challenge room: its south entry faces the parent; the door order supplies the exits. */
    static Placement puzzle(int type, int entryDir, int doorMask, int theme) {
        int rotation = (entryDir - Native950DgLayout.S) & 3;
        int order = Native950DgPuzzles.order(doorMask, rotation);
        return new Placement(null, null, rotation, Native950DgPuzzles.type(type).chunkX, Native950DgPuzzles.chunkY(order, theme), type, order);
    }

    private static List<Template> normal, start;
    private static final boolean[] VERIFIED = new boolean[THEMES];

    static int mapTheme(int floor) { return MAP_THEME[Native950DungeoneeringData.floor(floor).themeIndex]; }

    static synchronized List<Template> normal() { load(); return normal; }
    static synchronized List<Template> start() { load(); return start; }

    private static void load() {
        if (normal != null) return;
        List<Template> n = new ArrayList<Template>(), s = new ArrayList<Template>();
        try (InputStream in = Native950DgRooms.class.getResourceAsStream("/native950/dungeoneering/rooms.tsv")) {
            if (in == null) throw new IllegalStateException("Missing /native950/dungeoneering/rooms.tsv");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line; boolean header = false;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                if (!header) { header = true; continue; }
                String[] c = line.split("\t");
                int mask = 0;
                for (char d : c[5].toCharArray()) mask |= 1 << "WNES".indexOf(d);
                Template t = new Template("start".equals(c[0]), Integer.parseInt(c[1]), Integer.parseInt(c[2]),
                        Integer.parseInt(c[3]), Integer.parseInt(c[4]), mask);
                (t.start ? s : n).add(t);
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        if (n.size() != 117 || s.size() != 4) throw new IllegalStateException("Daemonheim room table changed: " + n.size() + "/" + s.size());
        normal = Collections.unmodifiableList(n); start = Collections.unmodifiableList(s);
    }

    /** Door mask after rotation. */
    static int rotate(int mask, int rotation) {
        int out = 0;
        for (int d = 0; d < 4; d++) if ((mask & 1 << d) != 0) out |= 1 << ((d + rotation) & 3);
        return out;
    }
    /** Template-local tile to room-local tile for an object of the given size (legacy DungeonManager.translate). */
    static int[] local(int x, int y, int rotation, int sizeX, int sizeY, int objectRotation) {
        if ((objectRotation & 1) == 1) { int t = sizeX; sizeX = sizeY; sizeY = t; }
        switch (rotation & 3) {
            case 1: return new int[]{y, 15 - x - (sizeX - 1)};
            case 2: return new int[]{15 - x - (sizeX - 1), 15 - y - (sizeY - 1)};
            case 3: return new int[]{15 - y - (sizeY - 1), x};
            default: return new int[]{x, y};
        }
    }
    static int[] local(int x, int y, int rotation) { return local(x, y, rotation, 1, 1, 0); }
    /** Room-local door tile (the 1x2 door's anchor) for an actual direction. */
    static int[] doorTile(int dir) { return local(0, 7, dir, 1, 2, 0); }
    /** Room-local tile one step inside the door (where a lock or obstacle overlay stands). */
    static int[] frontTile(int dir) { return local(1, 7, dir, 1, 2, 0); }

    /** Destination chunk offset (0/1, 0/1) of source chunk offset (ox, oy) in a rotated 2x2 room. */
    static int[] chunkOffset(int ox, int oy, int rotation) {
        switch (rotation & 3) {
            case 1: return new int[]{oy, 1 - ox};
            case 2: return new int[]{1 - ox, 1 - oy};
            case 3: return new int[]{1 - oy, ox};
            default: return new int[]{ox, oy};
        }
    }

    /** Picks a template/rotation whose rotated doors equal the layout room's doors. */
    static Placement choose(List<Template> pool, int doorMask, int theme, boolean high, Random random) {
        List<int[]> matches = new ArrayList<int[]>();
        for (int i = 0; i < pool.size(); i++) for (int r = 0; r < 4; r++)
            if (rotate(pool.get(i).doorMask, r) == doorMask) matches.add(new int[]{i, r});
        if (matches.isEmpty()) throw new IllegalStateException("No Daemonheim room template has doors " + doorMask);
        int[] pick = matches.get(random.nextInt(matches.size()));
        Template t = pool.get(pick[0]);
        return new Placement(t, null, pick[1], t.sourceChunkX(high), t.sourceChunkY(theme));
    }
    /** Boss rooms have a single south door, rotated to face the room it is entered from. */
    static Placement boss(Native950DgBossData.Room room, int entryDir) {
        int rotation = (entryDir - Native950DgLayout.S) & 3;
        return new Placement(null, room, rotation, room.cx, room.cy);
    }

    static String keyName(int key) { return COLOURS[key / 8] + " " + SHAPES[key % 8] + " key"; }

    /** Every template of this theme must carry the themed door object exactly at its listed door directions. */
    static synchronized void verify(int theme) {
        if (theme < 0 || theme >= THEMES) throw new IllegalArgumentException("Unknown map theme " + theme);
        if (VERIFIED[theme]) return;
        load();
        for (boolean high : new boolean[]{true, false}) for (Template t : high ? concat() : start) {
            int cx = t.sourceChunkX(high), cy = t.sourceChunkY(theme), mask = 0;
            for (int d = 0; d < 4; d++) {
                int[] at = doorTile(d);
                int x = cx * 8 + at[0], y = cy * 8 + at[1];
                World.getRegion((x >> 6) << 8 | (y >> 6), true);
                WorldObject[] objects = World.getRegion((x >> 6) << 8 | (y >> 6)).getAllObjects(0, x & 63, y & 63);
                if (objects != null) for (WorldObject o : objects) if (o != null && o.getId() == DOOR[theme]) mask |= 1 << d;
            }
            if (mask != t.doorMask)
                throw new IllegalStateException("Daemonheim room " + cx + "," + cy + " doors " + mask + " != " + t.doorMask);
        }
        // challenge rooms: the south entry is the themed door, every other door of the order is the puzzle's own exit door
        Native950DgPuzzles.verify(theme);
        VERIFIED[theme] = true;
    }
    private static List<Template> concat() { List<Template> all = new ArrayList<Template>(normal); all.addAll(start); return all; }
}
