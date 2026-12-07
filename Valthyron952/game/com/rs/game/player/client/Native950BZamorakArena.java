package com.rs.game.player.client;

import com.rs.game.WorldTile;

/**
 * BOSSES10 zamorak: source-map geometry of the Wilderness Crater arena and the two Infernus pockets (dossier section 2).
 *
 * <p>Evidence: the instance structs 46270/46271 give a 128 x 128 tile copy (regions 5914/5915/6170/6171 from 1472,1664);
 * the cache walk maps put the crater floor at x 1502-1571, y 1694-1760 with the Infernus rift loc 124301 (13 x 13) in the
 * north wall and the blocked Sword of Edicts plinth (loc 123924, 5 x 5) in the centre; the two identical Infernus pockets
 * lie directly south (x 1507-1580, y 1620-1652 = the wiki Infernus map pin 1545,1635; and y 1556-1588). The instance copies
 * source chunks 184..199 x 194..223 (1472..1599 x 1552..1791) in one piece. Pad tiles come from the wiki arena map image
 * ("Zamorak Arena Map.png") scaled onto the walk map: APPROXIMATED to about one tile. Every other spawn tile below
 * (boss home, sword, witch, demons, symbols, phase-7 layout) is APPROXIMATED - the wiki publishes no spawn coordinates
 * (LIMITATIONS.md).
 */
final class Native950BZamorakArena {
    private Native950BZamorakArena() { }

    static final int SOURCE_CHUNK_X = 184, SOURCE_CHUNK_Y = 194, WIDTH_CHUNKS = 16, HEIGHT_CHUNKS = 30;
    static final int ORIGIN_X = SOURCE_CHUNK_X << 3, ORIGIN_Y = SOURCE_CHUNK_Y << 3;

    // ---- the crater (Gielinor side)
    static final WorldTile ARRIVAL = new WorldTile(1536, 1748, 0);
    static final WorldTile BOSS_HOME = new WorldTile(1533, 1738, 0);
    static final WorldTile SWORD = new WorldTile(1534, 1727, 0);
    static final WorldTile TREASURE = new WorldTile(1534, 1734, 0);
    static final WorldTile RIFT = new WorldTile(1530, 1751, 0);
    /** Pads 1..6 = B, E (medial), H, A, V, E (terminal): "the runes spell out the word BEHAVE" (Strategies). */
    static final WorldTile[] PADS = {
        new WorldTile(1559, 1729, 0), new WorldTile(1556, 1715, 0), new WorldTile(1544, 1706, 0),
        new WorldTile(1529, 1706, 0), new WorldTile(1517, 1715, 0), new WorldTile(1514, 1729, 0) };
    static final String[] LETTERS = {"B", "E", "H", "A", "V", "E"};
    /** Chaos Demons that escape "appear to the north, east or south of the arena" (Chaos Demon). */
    static final WorldTile[] DEMON_EXITS = { new WorldTile(1536, 1755, 0), new WorldTile(1566, 1727, 0), new WorldTile(1536, 1697, 0) };
    /** Coven: "spawn to the far west and east (by the second and fifth runes) respectively" (Strategies). */
    static final WorldTile LIFEWEAVER = new WorldTile(1507, 1715, 0), PROTECTOR = new WorldTile(1564, 1715, 0);

    // ---- Infernus (phases 1-6: channelers, Infernal Tomb)
    static final WorldTile INFERNUS_ARRIVAL = new WorldTile(1572, 1637, 0);
    /** "must instead use the portal in the east to leave" (Choking). */
    static final WorldTile INFERNUS_PORTAL = new WorldTile(1576, 1638, 0);
    static final WorldTile WITCH = new WorldTile(1545, 1637, 0);
    static final WorldTile DEMON_SPAWN = new WorldTile(1512, 1637, 0);
    static final WorldTile[] SYMBOLS = {
        new WorldTile(1521, 1643, 0), new WorldTile(1532, 1626, 0), new WorldTile(1543, 1647, 0),
        new WorldTile(1550, 1628, 0), new WorldTile(1561, 1645, 0), new WorldTile(1569, 1634, 0) };

    // ---- Infernus (phase 7, "Zamorak's last stand")
    static final WorldTile LAST_ARRIVAL = new WorldTile(1544, 1568, 0);
    static final WorldTile LAST_BOSS = new WorldTile(1556, 1572, 0);
    static final WorldTile LAST_DEMON = new WorldTile(1540, 1570, 0);
    static final WorldTile LAST_PORTAL = new WorldTile(1575, 1574, 0);
    /** South-west corners of the six size-5 phase-7 runes (B, E, H, A, V, E). */
    static final WorldTile[] LAST_RUNES = {
        new WorldTile(1538, 1575, 0), new WorldTile(1530, 1566, 0), new WorldTile(1520, 1572, 0),
        new WorldTile(1527, 1559, 0), new WorldTile(1534, 1560, 0), new WorldTile(1512, 1569, 0) };

    static final Native950BossAreas.Area CRATER = Native950BossAreas.rect(1498, 1690, 1575, 1765, 0);
    static final Native950BossAreas.Area INFERNUS = Native950BossAreas.rect(1505, 1618, 1582, 1654, 0);
    static final Native950BossAreas.Area LAST_STAND = Native950BossAreas.rect(1505, 1554, 1582, 1590, 0);
    static final Native950BossAreas.Area ALL = Native950BossAreas.union(CRATER, INFERNUS, LAST_STAND);

    /**
     * Rune symbol spotanims per pad (struct 46257 p4836 = seq 34936: spots 7733..7743 odd, looping twins 7734..7744 even).
     * The cache does not name which model is which letter: pad i uses model 126198+i (LIMIT: letter mapping unverified).
     */
    static final int[] SYMBOL_SPOT = {7735, 7737, 7739, 7741, 7733, 7743};
    static final int[] SYMBOL_LOOP = {7736, 7738, 7740, 7742, 7734, 7744};

    /** The E runes (pads 2 and 6) are interchangeable in phase 7 (Strategies). */
    static boolean sameLetter(int a, int b) { return LETTERS[a].equals(LETTERS[b]); }

    static int chebyshev(WorldTile a, WorldTile b) {
        if (a == null || b == null || a.getPlane() != b.getPlane()) return Integer.MAX_VALUE;
        return Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getY() - b.getY()));
    }

    /** Chebyshev distance from a tile to a size x size footprint whose south-west corner is {@code sw} (0 inside). */
    static int toFootprint(WorldTile t, WorldTile sw, int size) {
        if (t == null || sw == null || t.getPlane() != sw.getPlane()) return Integer.MAX_VALUE;
        int dx = t.getX() < sw.getX() ? sw.getX() - t.getX() : Math.max(0, t.getX() - (sw.getX() + size - 1));
        int dy = t.getY() < sw.getY() ? sw.getY() - t.getY() : Math.max(0, t.getY() - (sw.getY() + size - 1));
        return Math.max(dx, dy);
    }
}
