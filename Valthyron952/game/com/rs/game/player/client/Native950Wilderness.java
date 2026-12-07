package com.rs.game.player.client;

import com.rs.game.WorldTile;

/**
 * Round 6 stream vitals (roadmap #30, bounds only): where the Wilderness is, for native code.
 *
 * <p><b>Why not {@code controllers.Wilderness.isAtWild}.</b> The legacy boxes add a strip east of
 * Varrock (x 3264-3279, y 3279-3672) whose southern 244 rows (y 3279-3522) lie SOUTH of the Wilderness wall, through Varrock's
 * east side - the cache probe finds 311 named Varrock objects in it (trees, chairs, doors, display
 * cases) - so a character dying outside Varrock's east gate lost their gravestone and item protection,
 * could not disassemble, and creatures there never became tolerant. It also adds three underground
 * boxes whose contents on the 950 map are not the Wilderness (probe: a crate-and-barricade room, a
 * "Non-combat zone" area with 120 markers, and a door-and-barricade tunnel). The legacy method stays
 * as it was for the 910 controllers; native callers use this class.
 *
 * <p><b>The bounds.</b> RS3 wiki "Wilderness": "Most of the Wilderness is separated from safer areas by
 * a wall on its southern edge"; "The Wilderness contains different levels, starting at level 1 at the
 * Wilderness wall"; "North of the wall, there is a two-tile wide safe area in which the player cannot be
 * attacked by other players" and "The first two game squares of the Wilderness are 'safe' zones". The
 * wall on this cache is the 3x2 loc family 65076-65087 "Wilderness wall" (option Cross): 57 placements
 * anchored on y 3521 from x 2947 to 3282 (tools/vitals/VitalsCacheProbe), i.e. the wall occupies rows
 * 3521-3522. So the surface Wilderness is every tile NORTH of the wall, y &gt;= {@link #SOUTH_Y} = 3523,
 * of which 3523-3524 are the safe strip ({@link #inSafeStrip}); the west-east extent and the northern
 * edge are the legacy surface box (x 2940-3395, y &lt;= 4000), which the wiki does not contradict.
 *
 * <p><b>Not modelled, stated in the report.</b> Wilderness dungeons (Forinthry Dungeon, Deep Wilderness
 * Dungeon, the northern Edgeville Dungeon): their 950 coordinates are not established, and the legacy
 * underground boxes are demonstrably something else. Fort Forinthry ("the dangers of the Wilderness
 * don't apply inside the fort"): on this cache the fort site holds only its blueprints (125059 at
 * 3287,3555) and no walls to bound it, so it is still inside these bounds.
 */
public final class Native950Wilderness {
    /** The first row north of the Wilderness wall (wall locs anchored on y 3521, two tiles deep). */
    public static final int SOUTH_Y = 3523;
    /** The legacy surface box's other three edges, kept. */
    public static final int WEST_X = 2940, EAST_X = 3395, NORTH_Y = 4000;
    /** The wall's anchor row on this cache, asserted by {@link Native950Vitals#verifyCacheBindings}. */
    public static final int WALL_Y = 3521;

    private Native950Wilderness() { }

    /** True inside the surface Wilderness (plane-independent, like the legacy box). */
    public static boolean contains(WorldTile tile) {
        if (tile == null) return false;
        int x = tile.getX(), y = tile.getY();
        return x >= WEST_X && x <= EAST_X && y >= SOUTH_Y && y <= NORTH_Y;
    }

    /** The wiki's two-tile safe strip just north of the wall (still the Wilderness). */
    public static boolean inSafeStrip(WorldTile tile) {
        return contains(tile) && tile.getY() < SOUTH_Y + 2;
    }
}
