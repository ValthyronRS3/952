package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import com.rs.game.route.strategy.ObjectStrategy;

import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;

import static com.rs.game.player.client.Native950QDragonSlayer.*;

/**
 * Dragon Slayer verification round 2: the room graph of Melzar's Maze as the module and the generic navigation owner route
 * it. Walk components per plane (one-step route-finder floods, the verifier's DsVrRoomProbe method), then every passage in
 * the maze box as an edge: the module's own rows (coloured doors need their key, one-way exit doors, the maze door, the
 * basement climbs), every object the module claims and refuses (broken ladders, the locked door, the trapdoor) as no edge,
 * and everything else as Native950ObjectNavigation would move the player (a generic door joins its sides; a generic ladder
 * lands on the same tile one plane up or down, a Climb-up underground only when the plane above holds its partner).
 * Then reachability with and without keys, per wrong/right door. Args: cache
 */
public final class DsMazeGraphProbe {
    static final int X0 = 2886, Y0 = 9568, X1 = 2944, Y1 = 9662;
    static final int[][][] comp = new int[3][][];
    static final List<int[]> edges = new ArrayList<>(); // {fromComp, toComp, key (0 = none)}
    static final List<String> notes = new ArrayList<>();
    static int failures;

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int rx = X0 >> 6; rx <= X1 >> 6; rx++) for (int ry = Y0 >> 6; ry <= Y1 >> 6; ry++) World.getRegion((rx << 8) | ry, true);
        Native950QDragonSlayer q = new Native950QDragonSlayer();
        for (int id : new int[]{1746, 1747, 1752, 25045, 117943, 1530}) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println("def " + id + " " + d.name + " " + Arrays.toString(d.options) + " models " + Arrays.deepToString(d.models) + " size " + d.sizeX + "x" + d.sizeY);
        }
        int next = 0;
        for (int p = 0; p <= 2; p++) next = components(p, next);
        int brokenSeen = 0;
        for (int p = 0; p <= 2; p++) for (int rx = X0 >> 6; rx <= X1 >> 6; rx++) for (int ry = Y0 >> 6; ry <= Y1 >> 6; ry++) {
            Region r = World.getRegion((rx << 8) | ry);
            for (WorldObject o : r.getAllObjects()) {
                if (o == null || o.getPlane() != p || o.getX() < X0 || o.getX() > X1 || o.getY() < Y0 || o.getY() > Y1) continue;
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                String op = d.options == null || d.options[0] == null ? "" : d.options[0];
                String at = o.getId() + " " + d.name + " '" + op + "' at " + o.getX() + "," + o.getY() + "," + p;
                if (o.getId() == BROKEN_LADDER) { brokenSeen++; check(q.ours(o) && brokenLadder(o), "Ladder 1752 claimed as broken: " + at); }
                if (q.ours(o)) { owned(o, at); continue; }
                boolean climb = op.startsWith("Climb"), door = "Open".equals(op) && "Door".equals(d.name);
                if (!climb && !door) continue;
                List<int[]> from = useFrom(o, d);
                if (door) {
                    for (int[] a : from) for (int[] b : from) if (id(p, a) != id(p, b)) edge(id(p, a), id(p, b), 0);
                    notes.add("generic door " + at + " joins " + names(p, from));
                    continue;
                }
                boolean up = op.toLowerCase().contains("up");
                int dest = up ? p + 1 : p - 1;
                if (dest < 0 || dest > 2 || up && !Native950ObjectNavigation.hasPartner(o, dest, true)) { notes.add("generic climb " + at + " refused by the generic owner"); continue; }
                StringBuilder sb = new StringBuilder("generic climb " + at + ":");
                for (int[] u : from) { edge(id(p, u), comp[dest][u[0] - X0][u[1] - Y0], 0); sb.append(' ').append(name(p, u[0], u[1])).append("->").append(name(dest, u[0], u[1])); }
                notes.add(sb.toString());
            }
        }
        check(brokenSeen == 9, "nine Ladder 1752 in the maze box, got " + brokenSeen);
        for (String n : notes) System.out.println(n);

        final int HALL = at(2905, 9585, 0), NW = at(2896, 9589, 0), GHOSTS = at(2899, 9591, 1), SKELETONS = at(2895, 9586, 2), G0 = at(2905, 9577, 0),
                ZOMBIES = at(2933, 9641, 0), CHEST = at(2935, 9656, 0), CORRIDOR = at(2924, 9584, 0), SW_YELLOW = at(2895, 9584, 2), ORANGE_ROOM = at(2903, 9589, 1);
        System.out.println("rooms: hall " + cname(HALL) + ", north-west red room " + cname(NW) + ", ghosts " + cname(GHOSTS) + ", orange room " + cname(ORANGE_ROOM) + ", skeletons " + cname(SKELETONS)
                + ", south-west yellow room " + cname(SW_YELLOW) + ", ground-floor landing " + cname(G0) + ", zombies " + cname(ZOMBIES) + ", chest " + cname(CHEST) + ", tower corridor " + cname(CORRIDOR));
        // keyless reach
        expectReach("hall, no keys", HALL, 0, new int[]{GHOSTS, NW, SKELETONS, ZOMBIES, CHEST}, false);
        expectReach("ghost room, no keys (the verifier's routes 2 and 3)", GHOSTS, 0, new int[]{SKELETONS, ORANGE_ROOM, SW_YELLOW, ZOMBIES, CHEST}, false);
        expectReach("skeleton room, no keys", SKELETONS, 0, new int[]{SW_YELLOW, G0, ZOMBIES, CHEST}, false);
        expectReach("tower corridor, no keys", CORRIDOR, 0, new int[]{HALL, GHOSTS, SKELETONS, ZOMBIES, CHEST}, false);
        // one door each: only the Quick guide's door leads on (the room beyond each coloured door, no further keys)
        for (int[] r : COLOURED_DOORS) {
            if (r[5] == KEY_RED || r[5] == KEY_ORANGE || r[5] == KEY_YELLOW) {
                WorldTile[] s = sides(r);
                int beyond = r[5] == KEY_RED ? comp[0][s[1].getX() - X0][s[1].getY() - Y0] : comp[r[3]][s[0].getX() - X0][s[0].getY() - Y0];
                int target = r[5] == KEY_RED ? GHOSTS : r[5] == KEY_ORANGE ? SKELETONS : ZOMBIES;
                boolean right = r[5] == KEY_RED ? r[2] == 9589 : r[5] == KEY_ORANGE ? r[2] == 9589 : r[1] == 2895;
                BitSet reach = reach(beyond, 0);
                String what = colour(r[5]) + " door " + r[1] + "," + r[2] + "," + r[3] + " -> room " + cname(beyond) + (right ? " (the Quick guide's)" : " (wrong)");
                if (reach.get(target) != right) failures++;
                System.out.println((reach.get(target) == right ? "ok   " : "FAIL ") + what + ": " + (reach.get(target) ? "leads on to " : "does not lead to ") + cname(target) + "; reaches " + names(reach));
            }
        }
        // the whole maze with every key (keys reused in this abstraction): the tower corridor reaches the chest
        expectReach("tower corridor, every key", CORRIDOR, -1, new int[]{CHEST}, true);
        print(0, 2886, 9570, 2915, 9600); print(1, 2886, 9570, 2915, 9600); print(2, 2886, 9570, 2915, 9600);
        System.out.println(failures == 0 ? "PASS maze graph: one door per floor leads on, every wrong door and every broken ladder sends the player back, no keyless route past a coloured door"
                : "FAIL maze graph: " + failures + " failure(s)");
        System.exit(failures == 0 ? 0 : 1);
    }

    static String colour(int key) { return key == KEY_RED ? "red" : key == KEY_ORANGE ? "orange" : key == KEY_YELLOW ? "yellow" : key == KEY_BLUE ? "blue" : key == KEY_MAGENTA ? "magenta" : key == KEY_GREEN ? "green" : "maze"; }
    static void check(boolean ok, String what) { if (!ok) { failures++; System.out.println("FAIL " + what); } }
    static void expectReach(String what, int from, int keys, int[] targets, boolean reachable) {
        BitSet r = reach(from, keys);
        for (int t : targets) check(r.get(t) == reachable, what + ": " + cname(t) + (reachable ? " reachable" : " unreachable") + "; reaches " + names(r));
        System.out.println("reach from " + what + " (" + cname(from) + "): " + names(r));
    }
    /** keys: 0 = none, -1 = every key. */
    static BitSet reach(int from, int keys) {
        BitSet seen = new BitSet(); ArrayDeque<Integer> todo = new ArrayDeque<>(); seen.set(from); todo.add(from);
        while (!todo.isEmpty()) {
            int c = todo.poll();
            for (int[] e : edges) if (e[0] == c && !seen.get(e[1]) && (e[2] == 0 || keys == -1)) { seen.set(e[1]); todo.add(e[1]); }
        }
        return seen;
    }
    static void edge(int a, int b, int key) { if (a > 0 && b > 0 && a != b) edges.add(new int[]{a, b, key}); }
    static int id(int p, int[] t) { return comp[p][t[0] - X0][t[1] - Y0]; }
    static int at(int x, int y, int p) { return comp[p][x - X0][y - Y0]; }

    /** The module's own rows become edges; everything else it claims (broken ladders, the locked door, the trapdoor, the stairs out) is no edge here. */
    static void owned(WorldObject o, String at) {
        int[] r;
        if ((r = row(COLOURED_DOORS, o)) != null) { WorldTile[] s = sides(r); int a = t(s[0]), b = t(s[1]); edge(a, b, r[5]); edge(b, a, r[5]); notes.add("module " + colour(r[5]) + " door " + at + ": " + cname(a) + "<->" + cname(b) + " with the key"); return; }
        if ((r = row(EXIT_DOORS, o)) != null) { WorldTile[] s = sides(r); edge(t(s[0]), t(s[1]), 0); notes.add("module exit door " + at + ": " + cname(t(s[0])) + "->" + cname(t(s[1]))); return; }
        if ((r = row(CLIMBS, o)) != null) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId()); int dest = at(r[4], r[5], r[6]);
            StringBuilder sb = new StringBuilder("module climb " + at + ":");
            for (int[] u : useFrom(o, d)) { edge(id(o.getPlane(), u), dest, 0); sb.append(' ').append(name(o.getPlane(), u[0], u[1])).append("->").append(cname(dest)); }
            notes.add(sb.toString()); return;
        }
        if (mazeDoor(o)) { int out = t(MAZE_DOOR_OUT), in = t(MAZE_DOOR_IN); edge(out, in, MAZE_KEY); edge(in, out, 0); notes.add("module maze door " + at + ": " + cname(out) + "->" + cname(in) + " with the maze key, back free"); return; }
        notes.add("module refuses " + at + (brokenLadder(o) ? " (broken ladder)" : o.getId() == 1530 ? " (locked door)" : outsideTrapdoor(o) ? " (trapdoor)" : stairs(o) ? " (stairs to the surface)" : ""));
    }
    static int t(WorldTile w) { return comp[w.getPlane()][w.getX() - X0][w.getY() - Y0]; }

    static List<int[]> useFrom(WorldObject o, ObjectDefinitions d) {
        List<int[]> out = new ArrayList<>(); int p = o.getPlane();
        for (int dx = -2; dx <= d.sizeX + 1; dx++) for (int dy = -2; dy <= d.sizeY + 1; dy++) {
            int x = o.getX() + dx, y = o.getY() + dy;
            if (x < X0 || x > X1 || y < Y0 || y > Y1 || !World.isFloorFree(p, x, y, 1)) continue;
            int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, x, y, p, 1, new ObjectStrategy(o), false);
            if (steps == 0 && !RouteFinder.lastIsAlternative()) out.add(new int[]{x, y});
        }
        return out;
    }
    static String names(int p, List<int[]> tiles) { StringBuilder sb = new StringBuilder(); for (int[] u : tiles) sb.append(name(p, u[0], u[1])); return sb.toString(); }
    static String names(BitSet r) { StringBuilder sb = new StringBuilder(); for (int c = r.nextSetBit(0); c >= 0; c = r.nextSetBit(c + 1)) sb.append(sb.length() == 0 ? "" : " ").append(cname(c)); return sb.toString(); }
    static final List<String> labels = new ArrayList<>();
    static String cname(int c) { return c <= 0 ? "#" : labels.get(c - 1); }
    static String name(int p, int x, int y) { return x < X0 || x > X1 || y < Y0 || y > Y1 ? "out" : cname(comp[p][x - X0][y - Y0]); }

    static int components(int p, int next) {
        comp[p] = new int[X1 - X0 + 1][Y1 - Y0 + 1];
        int local = 0;
        for (int x = X0; x <= X1; x++) for (int y = Y0; y <= Y1; y++) {
            if (comp[p][x - X0][y - Y0] != 0 || !World.isFloorFree(p, x, y, 1)) continue;
            int id = ++next; labels.add(p + "" + (char) ('A' + local % 26) + (local / 26 == 0 ? "" : String.valueOf(local / 26))); local++;
            comp[p][x - X0][y - Y0] = id;
            ArrayDeque<int[]> todo = new ArrayDeque<>(); todo.add(new int[]{x, y});
            while (!todo.isEmpty()) {
                int[] t = todo.poll();
                for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
                    int nx = t[0] + dx, ny = t[1] + dy;
                    if ((dx == 0 && dy == 0) || nx < X0 || nx > X1 || ny < Y0 || ny > Y1 || comp[p][nx - X0][ny - Y0] != 0 || !World.isFloorFree(p, nx, ny, 1)) continue;
                    int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, t[0], t[1], p, 1, new FixedTileStrategy(nx, ny), false);
                    if (steps == 1 && !RouteFinder.lastIsAlternative()) { comp[p][nx - X0][ny - Y0] = id; todo.add(new int[]{nx, ny}); }
                }
            }
        }
        return next;
    }
    static void print(int p, int x0, int y0, int x1, int y1) {
        System.out.println("plane " + p + " components (letter after the plane digit) " + x0 + "-" + x1 + " x " + y0 + "-" + y1);
        for (int y = y1; y >= y0; y--) {
            StringBuilder row = new StringBuilder(y + "  ");
            for (int x = x0; x <= x1; x++) { String n = name(p, x, y); row.append(n.length() > 1 ? n.charAt(1) : '#'); }
            System.out.println(row);
        }
    }
}
