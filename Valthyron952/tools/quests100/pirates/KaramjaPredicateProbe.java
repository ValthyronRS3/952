package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;

import java.nio.file.Paths;

/**
 * Survey probe (Pirate's Treasure fix round 1): every 4-way walk step on planes 0-3 inside the survey boxes around
 * Karamja, its underground and TzHaar must keep {@link Native950QPiratesTreasure#karamja} unchanged. Prints each crossing
 * (up to a limit) and the totals. Args: cache [all] (all: planes 0-3, else plane 0 only; empty upper planes over the sea
 * read as free floor, so they cross trivially).
 */
public final class KaramjaPredicateProbe {
    static final int[][] BOXES = {{2624, 2816, 3071, 3391}, {2560, 9344, 2943, 9727}, {4480, 4992, 4863, 5247}};
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        long t0 = System.currentTimeMillis();
        int[][] d = {{1, 0}, {0, 1}};
        long steps = 0, crossings = 0, inside = 0;
        for (int[] b : BOXES) {
            long before = crossings;
            for (int rx = b[0] >> 6; rx <= b[2] >> 6; rx++) for (int ry = b[1] >> 6; ry <= b[3] >> 6; ry++) World.getRegion((rx << 8) | ry, true);
            for (int plane = 0; plane < (args.length > 1 ? 4 : 1); plane++) for (int x = b[0]; x <= b[2]; x++) for (int y = b[1]; y <= b[3]; y++) {
                boolean k = Native950QPiratesTreasure.karamja(x, y, plane);
                if (k && plane == 0 && World.isFloorFree(0, x, y, 1)) inside++;
                for (int[] e : d) {
                    int nx = x + e[0], ny = y + e[1];
                    if (nx > b[2] || ny > b[3]) continue;
                    boolean a = World.checkWalkStep(plane, x, y, e[0], e[1], 1), r = World.checkWalkStep(plane, nx, ny, -e[0], -e[1], 1);
                    if (!a && !r) continue;
                    steps++;
                    if (k == Native950QPiratesTreasure.karamja(nx, ny, plane)) continue;
                    if (++crossings <= 60) System.out.println("crossing plane " + plane + ": " + x + "," + y + (k ? " (K)" : "") + " <-> " + nx + "," + ny);
                }
            }
            System.out.println("box " + java.util.Arrays.toString(b) + ": " + (crossings - before) + " crossing step(s)");
        }
        // The underground and TzHaar hold void (unmapped, free) blocks next to the real caves: there, only what a player can
        // reach counts. Flood each arrival tile's component and require every tile of it to be Karamja.
        int[][] arrivals = {{2856, 9570, 0}, {2834, 9657, 0}, {2805, 9589, 3}, {2710, 9563, 0}, {4667, 5059, 0}};
        for (int[] a : arrivals) {
            java.util.Set<Long> seen = new java.util.HashSet<>(); java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
            q.add(a); seen.add(((long) a[0] << 20) | a[1]); int bad = 0;
            while (!q.isEmpty() && seen.size() < 200000) {
                int[] t = q.poll();
                if (!Native950QPiratesTreasure.karamja(t[0], t[1], t[2]) && ++bad <= 5) System.out.println("  arrival " + a[0] + "," + a[1] + " reaches non-Karamja " + t[0] + "," + t[1]);
                for (int[] e : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int nx = t[0] + e[0], ny = t[1] + e[1];
                    if (!World.checkWalkStep(a[2], t[0], t[1], e[0], e[1], 1) || !seen.add(((long) nx << 20) | ny)) continue;
                    q.add(new int[]{nx, ny, a[2]});
                }
            }
            System.out.println("arrival " + a[0] + "," + a[1] + "," + a[2] + ": component " + seen.size() + " tiles, " + bad + " outside karamja()");
        }
        System.out.println("walk steps " + steps + ", crossings " + crossings + ", walkable plane-0 Karamja tiles " + inside + ", " + (System.currentTimeMillis() - t0) + " ms");
        System.exit(0);
    }
}
