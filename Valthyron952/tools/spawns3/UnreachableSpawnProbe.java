import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.route.Flags;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Diagnoses the adjacent-only world item spawn rows that have no walkable neighbour: is the tile
 * blocked by a decoded floor-decoration object (type 22, clipType 1 - Region.clip), or by the map
 * square's own blocked-tile setting (mapSettings bit 0x1 -> RegionMap.addFloor, the same 0x40000
 * bit), or is it simply the middle of water/scenery where no coordinate could be taken?
 *
 * args: cache, then any number of "x,y,plane" tiles.
 */
public final class UnreachableSpawnProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            String[] c = args[i].split(",");
            int x = Integer.parseInt(c[0]), y = Integer.parseInt(c[1]), p = Integer.parseInt(c[2]);
            int region = ((x >> 6) << 8) + (y >> 6);
            Region decoded = World.getRegion(region, true);
            int mask = World.getMask(p, x, y);
            List<String> objects = new ArrayList<String>();
            boolean deco = false;
            for (WorldObject o : decoded.getObjects().values()) {
                if (o.getX() != x || o.getY() != y || o.getPlane() != p) continue;
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                objects.add(o.getId() + "/" + (d == null ? "?" : d.getName()) + " type=" + o.getType()
                        + " rot=" + o.getRotation() + " clipType=" + (d == null ? -1 : d.getClipType())
                        + " size=" + (d == null ? -1 : d.getSizeX()) + "x" + (d == null ? -1 : d.getSizeY()));
                if (o.getType() == 22 && d != null && d.getClipType() == 1) deco = true;
            }
            StringBuilder ring = new StringBuilder();
            for (int dy = 1; dy >= -1; dy--) {
                for (int dx = -1; dx <= 1; dx++) {
                    int m = World.getMask(p, x + dx, y + dy);
                    ring.append(m == -1 ? "   -1" : String.format("%5x", m)).append(' ');
                }
                ring.append("| ");
            }
            int freeR3 = 0, freeR6 = 0;
            for (int dx = -6; dx <= 6; dx++)
                for (int dy = -6; dy <= 6; dy++) {
                    if (dx == 0 && dy == 0) continue;
                    if (World.getMask(p, x + dx, y + dy) == -1) continue;
                    if (!World.isFloorFree(p, x + dx, y + dy)) continue;
                    freeR6++;
                    if (Math.abs(dx) <= 3 && Math.abs(dy) <= 3) freeR3++;
                }
            System.out.println(x + "," + y + "," + p + " region=" + region + " mask=0x" + Integer.toHexString(mask)
                    + " onlyFloorBit=" + (mask == Flags.FLOORDECO_BLOCKSWALK)
                    + " type22ClipObject=" + deco + " objectsOnTile=" + objects.size()
                    + " freeTilesR3=" + freeR3 + " freeTilesR6=" + freeR6);
            System.out.println("    ring(N->S): " + ring);
            for (String s : objects) System.out.println("    object " + s);
        }
        System.exit(0);
    }
}
