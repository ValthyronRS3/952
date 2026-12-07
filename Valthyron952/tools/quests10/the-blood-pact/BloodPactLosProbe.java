import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.utils.Utils;
import java.nio.file.Paths;

/** Read-only: projectile line of sight across the Caitlin gallery chasm (Entity.clipedProjectile's walk). */
public final class BloodPactLosProbe {
    static boolean los(int plane, int x, int y, int dx, int dy) {
        int lx = x, ly = y;
        while (true) {
            if (x < dx) x++; else if (x > dx) x--;
            if (y < dy) y++; else if (y > dy) y--;
            int dir = Utils.getMoveDirection(x - lx, y - ly);
            if (dir == -1) return false;
            if (!World.checkProjectileStep(plane, lx, ly, dir, 1)) return false;
            lx = x; ly = y;
            if (lx == dx && ly == dy) return true;
        }
    }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        World.getRegion(15446, true);
        int cx = Integer.parseInt(args[1]), cy = Integer.parseInt(args[2]), plane = Integer.parseInt(args[3]);
        System.out.println("LOS from target " + cx + "," + cy + "," + plane + " to tiles (x 3856-3881, y 5526-5545): Y = both ways, a/b = one way");
        for (int y = 5545; y >= 5526; y--) {
            StringBuilder row = new StringBuilder(y + "  ");
            for (int x = 3856; x <= 3881; x++) {
                if (!World.isFloorFree(plane, x, y, 1)) { row.append('#'); continue; }
                boolean a = los(plane, cx, cy, x, y), b = los(plane, x, y, cx, cy);
                row.append(x == cx && y == cy ? '@' : a && b ? 'Y' : a ? 'a' : b ? 'b' : '.');
            }
            System.out.println(row);
        }
        System.exit(0);
    }
}
