package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;

/**
 * The sixteen scrapbook sites for Benedict's World Tour. Index order matches visibility varbits 31144-31159
 * (pipe ... money pouch). Base multilocs transform to the Take form when their 2-bit varbit is 1.
 */
final class Native950QBenedictsWorldTourSites {
    static final int COUNT = 16, F2P = 9;
    static final int ALL = (1 << COUNT) - 1;

    static final int[] BASE = {
            102119, 102121, 102123, 102125, 102127, 102129, 102131, 102133,
            102135, 102137, 102139, 102141, 102143, 102145, 102147, 102149
    };
    static final int[] TAKE = {
            102120, 102122, 102124, 102126, 102128, 102130, 102132, 102134,
            102136, 102138, 102140, 102142, 102144, 102146, 102148, 102150
    };
    /** Visibility varbits on varp 9627 (two bits each). */
    static final int[] SHOW_VARBIT = {
            31144, 31145, 31146, 31147, 31148, 31149, 31150, 31151,
            31152, 31153, 31154, 31155, 31156, 31157, 31158, 31159
    };
    static final String[] NAMES = {
            "Pipe", "Monocle", "Toffee apple", "Package", "Fox pelt", "Crystal", "Surgical mask", "Toy ship",
            "Scarf", "Sweets", "Foot", "Cinnamon", "Flask of tea", "Frogburger", "Raw fish-like thing", "Money pouch"
    };
    static final String[] PLACES = {
            "Lumbridge Castle top floor", "Falador White Knights' Castle roof", "Al Kharid Palace roof",
            "Het's Oasis statue", "Varrock Palace NW tower", "Low-level Runespan", "Ashdale near Magda",
            "Mudskipper Point", "Beacon south of Paterdomus", "Castle Wars spectating wall",
            "Anachronia base camp", "Polypore Dungeon", "Grand Tree 2nd floor", "Mazcab by the world window",
            "White Wolf Mountain glider", "Sorcerer's Tower roof"
    };
    /** Live map tiles where present; cinnamon/frogburger are authored (absent from the 950 map). */
    static final WorldTile[] TILE = {
            t(3206, 3229, 2), t(2963, 3341, 3), t(3285, 3171, 2), t(3367, 3232, 0),
            t(3202, 3497, 3), t(3991, 6100, 1), t(2476, 2689, 2), t(2985, 3110, 0),
            t(3395, 3461, 0), t(2433, 3116, 0), t(5434, 2337, 0), t(3423, 5536, 0),
            t(2465, 3481, 2), t(4315, 783, 0), t(2851, 3498, 1), t(2701, 3408, 3)
    };
    /** Sites the 950 map does not carry - placed by {@link #ensure(int)}. */
    private static final boolean[] AUTHORED = {
            false, false, false, false, false, false, false, false,
            false, false, false, true, false, true, false, false
    };

    private Native950QBenedictsWorldTourSites() { }

    private static WorldTile t(int x, int y, int p) { return new WorldTile(x, y, p); }

    static boolean membersOnly(int site) { return site >= F2P; }
    static boolean collected(int flags, int site) { return (flags & (1 << site)) != 0; }
    static int count(int flags) { return Integer.bitCount(flags & ALL); }

    static int indexOfBase(int id) {
        for (int i = 0; i < COUNT; i++) if (BASE[i] == id) return i;
        return -1;
    }
    static int indexOfTake(int id) {
        for (int i = 0; i < COUNT; i++) if (TAKE[i] == id) return i;
        return -1;
    }
    static int indexOf(WorldObject o) {
        if (o == null) return -1;
        int i = indexOfBase(o.getId());
        if (i >= 0) return i;
        return indexOfTake(o.getId());
    }

    static boolean atSite(WorldObject o, int site) {
        if (o == null || site < 0 || site >= COUNT) return false;
        WorldTile t = TILE[site];
        return o.getPlane() == t.getPlane() && o.getX() == t.getX() && o.getY() == t.getY()
                && (o.getId() == BASE[site] || o.getId() == TAKE[site]);
    }

    /** Places authored multilocs when their region loads. */
    static int ensure(int region) {
        int n = 0;
        for (int i = 0; i < COUNT; i++) {
            if (!AUTHORED[i]) continue;
            WorldTile t = TILE[i];
            if (t.getRegionId() != region) continue;
            World.getRegion(region, true);
            if (World.getObjectWithId(t, BASE[i]) != null || World.getObjectWithId(t, TAKE[i]) != null) continue;
            World.spawnObject(new WorldObject(BASE[i], 10, 0, t.getX(), t.getY(), t.getPlane()));
            n++;
        }
        return n;
    }
}
