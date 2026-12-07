package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;

import static com.rs.game.player.client.Native950QSweptAway.*;

/**
 * Aggie's sand symbol: 16 line objects. Sweeping four of them must leave four edge-disjoint triangles and nothing
 * else. The figure (points A north, then B/C, D/E/F, G/H, I south) has these edges, index = object:
 * <pre>
 *  0 A-B  1 A-C  2 B-C  3 B-D  4 C-F  5 B-E  6 C-E  7 D-E
 *  8 E-F  9 D-G 10 F-H 11 E-G 12 E-H 13 G-H 14 G-I 15 H-I
 * </pre>
 * Wiki / Zybez solution (north-western line, the two middle lines, the south-eastern line): indices
 * <b>3, 5, 10, 12</b> (B-D, B-E, F-H, E-H). That leaves triangles ABC, C-E-F, D-E-G and G-H-I (two in the upper
 * half, two in the lower half). The mirror is <b>4, 6, 9, 11</b> (C-F, C-E, D-G, E-G). Other four-line removals
 * are refused, matching the guide's two solutions.
 */
final class Native950QSweptAwayAggie {
    static final int[] LINE_IDS = {
            39364, 39365, 39368, 39369, 39371, 39373, 39374, 39376,
            39377, 39379, 39380, 39382, 39383, 39385, 39387, 39388};
    /** Tiles chosen on free ground around 2600,3163. Index matches {@link #LINE_IDS}. */
    static final WorldTile[] LINE_TILES = {
            new WorldTile(2599, 3165, 0), new WorldTile(2601, 3165, 0), new WorldTile(2600, 3164, 0), new WorldTile(2597, 3163, 0),
            new WorldTile(2603, 3163, 0), new WorldTile(2599, 3163, 0), new WorldTile(2601, 3163, 0), new WorldTile(2598, 3162, 0),
            new WorldTile(2602, 3162, 0), new WorldTile(2597, 3161, 0), new WorldTile(2603, 3161, 0), new WorldTile(2598, 3161, 0),
            new WorldTile(2601, 3161, 0), new WorldTile(2600, 3160, 0), new WorldTile(2599, 3159, 0), new WorldTile(2601, 3159, 0)};
    /** North-western, two middle, south-eastern. */
    static final int WIKI_SOLUTION = (1 << 3) | (1 << 5) | (1 << 10) | (1 << 12);
    /** North-eastern, two middle, south-western. */
    static final int MIRROR_SOLUTION = (1 << 4) | (1 << 6) | (1 << 9) | (1 << 11);

    private Native950QSweptAwayAggie() { }

    static int lineIndex(WorldObject o) {
        if (o == null) return -1;
        for (int i = 0; i < LINE_IDS.length; i++)
            if (o.getId() == LINE_IDS[i] && o.matches(LINE_TILES[i])) return i;
        return -1;
    }

    static int placeLines(int region) {
        int n = 0;
        for (int i = 0; i < LINE_IDS.length; i++) n += Native950QSweptAway.place(region, LINE_IDS[i], LINE_TILES[i]);
        return n;
    }

    static int mask(Player p) {
        Object v = p.getTemporaryAttributtes().get(SAND);
        return v instanceof Integer ? (Integer) v : 0;
    }

    static void sweepNearest(Native950QSweptAway q, Player p) {
        if (!inClearing(p)) { p.sendMessage("You give the ground a quick sweep."); return; }
        int best = -1, bestD = Integer.MAX_VALUE, swept = mask(p);
        for (int i = 0; i < LINE_TILES.length; i++) {
            if ((swept & (1 << i)) != 0) continue;
            int d = Math.abs(p.getX() - LINE_TILES[i].getX()) + Math.abs(p.getY() - LINE_TILES[i].getY());
            if (d <= 2 && d < bestD) { bestD = d; best = i; }
        }
        if (best < 0) { p.sendMessage("There is no unswept sand line within reach. Stand next to one and Sweep, or click the line."); return; }
        sweep(q, p, best);
    }

    static void sweep(Native950QSweptAway q, Player p, int index) {
        if (index < 0 || index >= LINE_IDS.length) return;
        if (!q.valid(p) || q.stage(p) < STARTED || (q.questFlags(p) & AGGIE) != 0) {
            p.sendMessage((q.valid(p) && (q.questFlags(p) & AGGIE) != 0) ? "The pattern has already infused the broom." : "The sand is just a pattern. You have no reason to sweep it.");
            return;
        }
        if (!broomReady(p)) { p.sendMessage("You need Maggie's broom in your backpack or your hand to sweep the sand."); return; }
        int swept = mask(p);
        int bit = 1 << index;
        if ((swept & bit) != 0) { p.sendMessage("That line of sand is already swept away."); return; }
        if (Integer.bitCount(swept) >= 4) {
            q.talk.sandFull(p);
            return;
        }
        swept |= bit;
        p.getTemporaryAttributtes().put(SAND, swept);
        int count = Integer.bitCount(swept);
        p.sendMessage("You sweep away a line of sand.");
        if (count < 4) { p.sendMessage("Sand lines swept: " + count + " of 4."); return; }
        if (swept == WIKI_SOLUTION || swept == MIRROR_SOLUTION) {
            q.markEnchant(p, AGGIE);
            q.talk.sandSolved(p);
        } else q.talk.sandWrong(p);
    }

    static void reset(Player p) {
        p.getTemporaryAttributtes().put(SAND, 0);
        p.sendMessage("Aggie lays the sixteen sand lines out again.");
    }
}
