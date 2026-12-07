package com.rs.game.player.client;

import com.rs.game.WorldTile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Nakatra's arena geometry in SOURCE coordinates (plane 1 of region 22549, cache map; dossier section 2). Pure and
 * deterministic so the patterns are JUnit-tested.
 *
 * <p>The arena is the 27x27 interior x 5650..5676, y 1356..1382 ("a large square 3x3 grid comprised of inner square 9x9
 * grids", Sanctum of Rebirth/Strategies rev 37180951). Square index = row * 3 + column, row 0 = south, column 0 = west.
 */
final class Native950BNakatraGeometry {
    static final int X0 = 5650, Y0 = 1356, SIZE = 27, PLANE = 1, CX = 5663, CY = 1369;

    private Native950BNakatraGeometry() { }

    static boolean inArena(WorldTile t) {
        return t != null && t.getPlane() == PLANE && t.getX() >= X0 && t.getX() < X0 + SIZE && t.getY() >= Y0 && t.getY() < Y0 + SIZE;
    }

    /** The 9x9 square (0..8) holding a source tile, or -1 outside the arena. */
    static int square(WorldTile t) {
        if (!inArena(t)) return -1;
        return ((t.getY() - Y0) / 9) * 3 + (t.getX() - X0) / 9;
    }

    static List<WorldTile> squareTiles(int square) {
        if (square < 0 || square > 8) throw new IllegalArgumentException("square 0..8: " + square);
        int col = square % 3, row = square / 3;
        List<WorldTile> out = new ArrayList<WorldTile>(81);
        for (int x = 0; x < 9; x++) for (int y = 0; y < 9; y++) out.add(new WorldTile(X0 + col * 9 + x, Y0 + row * 9 + y, PLANE));
        return out;
    }

    /** Sanctum Hieroglyphs: every square except the safe ones explodes. */
    static List<WorldTile> hieroglyphTiles(Set<Integer> safeSquares) {
        List<WorldTile> out = new ArrayList<WorldTile>();
        for (int s = 0; s < 9; s++) if (!safeSquares.contains(s)) out.addAll(squareTiles(s));
        return out;
    }

    /** A random safe set of {@code count} distinct squares from a 0..8 permutation prefix (APX-nakatra-hieroglyph-pattern). */
    static Set<Integer> safeSquares(Native950BossRandom random, int count) {
        if (count < 1 || count > 8) throw new IllegalArgumentException("safe squares 1..8");
        List<Integer> all = new ArrayList<Integer>();
        for (int i = 0; i < 9; i++) all.add(i);
        Set<Integer> out = new LinkedHashSet<Integer>();
        while (out.size() < count) out.add(all.remove(random.between(0, all.size() - 1)));
        return out;
    }

    /**
     * Soulfire Waves. The wave starts on the side of the arena opposite the player and travels its length, so the lanes
     * run along the travel axis: bands of rows for an east/west wave, bands of columns for a north/south wave.
     * Sides variant: "2 large waves on the sides of the arena" (lane offsets 0..8 and 18..26); centre variant: "1 large
     * wave in the centre and 2 smaller waves on the side" (9..17, 0..2 and 24..26; small width APX - 3, the width of the
     * Sanctum's 3 x 27 soulfire telegraph strip, model 133997 / spotanim 8322, so the drawn telegraph is the damage lane).
     *
     * @param travelAlongX true when the wave travels east/west (the player stands east or west of the centre)
     */
    static List<WorldTile> soulfireTiles(boolean centreVariant, boolean travelAlongX) {
        List<WorldTile> out = new ArrayList<WorldTile>();
        for (int[] lane : soulfireLanes(centreVariant)) for (int offset = lane[0]; offset <= lane[1]; offset++) for (int along = 0; along < SIZE; along++)
            out.add(travelAlongX ? new WorldTile(X0 + along, Y0 + offset, PLANE) : new WorldTile(X0 + offset, Y0 + along, PLANE));
        return out;
    }

    /** The lanes (offset ranges across the travel axis) of a Soulfire Waves variant. */
    static int[][] soulfireLanes(boolean centreVariant) {
        return centreVariant ? new int[][]{{9, 17}, {0, 2}, {24, 26}} : new int[][]{{0, 8}, {18, 26}};
    }

    /** True when the player stands more east/west of the centre than north/south (wave travels along x). */
    static boolean travelAlongX(WorldTile player) {
        if (player == null) return true;
        return Math.abs(player.getX() - CX) >= Math.abs(player.getY() - CY);
    }

    /**
     * Soulfire Crosswave, "octal-based soulfire attacks": the four axes through the centre (N-S and E-W 3-wide bands plus
     * both diagonals) - eight directions from Nakatra (widths APX). The damage is exactly the telegraph: the 3x3 squares
     * of {@link #crosswaveCentres()} (the Sanctum's 3x3 telegraph, spotanim 8334), which tile the two axes and step down
     * both diagonals.
     */
    static List<WorldTile> crosswaveTiles() {
        Set<WorldTile> out = new LinkedHashSet<WorldTile>();
        for (WorldTile c : crosswaveCentres())
            for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) out.add(new WorldTile(c.getX() + dx, c.getY() + dy, PLANE));
        return new ArrayList<WorldTile>(out);
    }

    /** Centres of the crosswave's 3x3 squares: every third tile from the centre along N-S, E-W and both diagonals. */
    static List<WorldTile> crosswaveCentres() {
        Set<WorldTile> out = new LinkedHashSet<WorldTile>();
        for (int k = -4; k <= 4; k++) {
            out.add(new WorldTile(CX, CY + 3 * k, PLANE));
            out.add(new WorldTile(CX + 3 * k, CY, PLANE));
            out.add(new WorldTile(CX + 3 * k, CY + 3 * k, PLANE));
            out.add(new WorldTile(CX + 3 * k, CY - 3 * k, PLANE));
        }
        return new ArrayList<WorldTile>(out);
    }

    /**
     * Sanctum Shockwave ring {@code ring} (0..4): "5 squares, starting from the middle, with the first square covering 2x2
     * game square area in the middle and every other square covering the edges 3 game squares wide". The arena has an
     * odd width, so the middle square is the 3x3 centre (Chebyshev 0..1); rings 1..4 cover 2..4, 5..7, 8..10, 11..13.
     */
    static List<WorldTile> shockwaveRing(int ring) {
        if (ring < 0 || ring > 4) throw new IllegalArgumentException("ring 0..4: " + ring);
        int low = ring == 0 ? 0 : 3 * ring - 1, high = ring == 0 ? 1 : 3 * ring + 1;
        List<WorldTile> out = new ArrayList<WorldTile>();
        for (int x = X0; x < X0 + SIZE; x++) for (int y = Y0; y < Y0 + SIZE; y++) {
            int d = Math.max(Math.abs(x - CX), Math.abs(y - CY));
            if (d >= low && d <= high) out.add(new WorldTile(x, y, PLANE));
        }
        return out;
    }

    /** Barrage floor hieroglyph locs 130697..130701 (varbits 55758..55762) in cache order. */
    static final int[][] FLOOR_GLYPHS = {{5663, 1362}, {5657, 1368}, {5669, 1368}, {5658, 1363}, {5668, 1363}};
    static final int[] FLOOR_GLYPH_LOCS = {130697, 130698, 130699, 130700, 130701};
    static final int[] FLOOR_GLYPH_VARBITS = {55758, 55759, 55760, 55761, 55762};
    /** Shadowsands display glyph locs 130702..130705 (varbits 55763..55766). */
    static final int[] DISPLAY_GLYPH_LOCS = {130702, 130703, 130704, 130705};
    static final int[] DISPLAY_GLYPH_VARBITS = {55763, 55764, 55765, 55766};
    /** Loc transform tables (cache, BossIdFacts obj=): floor glyphs 130697..130701 and display glyphs 130702..130705, value 0..13. */
    static final int[] FLOOR_CHILDREN = {-1, 130707, 130709, 130711, 130713, 130715, 130717, 130719, 130721, 130723, 130725, -1, -1, 130727};
    static final int[] DISPLAY_CHILDREN = {-1, 130706, 130708, 130710, 130712, 130714, 130716, 130718, 130720, 130722, 130724, -1, -1, 130726};
    /** Varbit values with a hieroglyph variant (the loc transform tables: 1..10 and 13). */
    static final int[] GLYPH_VALUES = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 13};

    /** One player's Barrage puzzle: glyph value per floor slot, and the slot whose glyph is missing from the Shadowsands. */
    static final class Puzzle {
        final int[] floor;
        final int safeSlot;
        final int[] shown;
        Puzzle(int[] floor, int safeSlot, int[] shown) { this.floor = floor; this.safeSlot = safeSlot; this.shown = shown; }
        WorldTile safeTile() { return new WorldTile(FLOOR_GLYPHS[safeSlot][0], FLOOR_GLYPHS[safeSlot][1], PLANE); }
    }

    /**
     * "two random hieroglyphs will appear in front of the avatar of Amascut ... identify the hieroglyph that didn't appear
     * in the Shadowsands. This glyph is random and not shared between players". {@code slots} floor glyphs (3, or 5 on
     * the fourth hard-mode drag) take distinct values; every value but one is shown in the Shadowsands (shuffled).
     */
    static Puzzle puzzle(Native950BossRandom random, int slots) {
        if (slots < 2 || slots > FLOOR_GLYPHS.length) throw new IllegalArgumentException("slots 2..5");
        List<Integer> values = new ArrayList<Integer>();
        for (int v : GLYPH_VALUES) values.add(v);
        int[] floor = new int[slots];
        for (int i = 0; i < slots; i++) floor[i] = values.remove(random.between(0, values.size() - 1));
        int safe = random.between(0, slots - 1);
        List<Integer> shown = new ArrayList<Integer>();
        for (int i = 0; i < slots; i++) if (i != safe) shown.add(floor[i]);
        List<Integer> order = new ArrayList<Integer>();
        while (!shown.isEmpty()) order.add(shown.remove(random.between(0, shown.size() - 1)));
        int[] display = new int[order.size()];
        for (int i = 0; i < display.length; i++) display[i] = order.get(i);
        return new Puzzle(floor, safe, display);
    }

    static List<WorldTile> unmodifiable(List<WorldTile> tiles) { return Collections.unmodifiableList(tiles); }
}
