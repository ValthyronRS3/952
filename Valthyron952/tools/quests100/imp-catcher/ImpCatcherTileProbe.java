import com.rs.cache.Cache;
import com.rs.game.World;
import java.nio.file.Paths;

/** Imp Catcher: floor-free checks for the planned imp tiles and a clip map around the air ruins (read-only). */
public final class ImpCatcherTileProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[][] tiles = {{3184, 3166, 0}, {3309, 3257, 0}, {3303, 3478, 0}, {3127, 3410, 0}, {3123, 3398, 0}, {3109, 3148, 1}, {3110, 3155, 1}};
        for (int[] t : tiles) { World.getRegion(((t[0] >> 6) << 8) | (t[1] >> 6), true); }
        for (int[] t : tiles) {
            StringBuilder s = new StringBuilder("TILE " + t[0] + "," + t[1] + "," + t[2] + " free=" + World.isFloorFree(t[2], t[0], t[1], 1) + " around:");
            for (int dy = 1; dy >= -1; dy--) { s.append(" "); for (int dx = -1; dx <= 1; dx++) s.append(World.isFloorFree(t[2], t[0] + dx, t[1] + dy, 1) ? '.' : '#'); }
            System.out.println(s);
        }
        // clip map around the air ruins (3126,3404 3x3) and the other imp spots
        int[][] maps = {{3127, 3405, 12}, {3309, 3255, 8}, {3303, 3477, 6}, {3184, 3165, 6}};
        for (int[] m : maps) {
            System.out.println("MAP centre " + m[0] + "," + m[1] + " radius " + m[2] + " (north up)");
            for (int y = m[1] + m[2]; y >= m[1] - m[2]; y--) {
                StringBuilder row = new StringBuilder(String.format("%5d ", y));
                for (int x = m[0] - m[2]; x <= m[0] + m[2]; x++) row.append(x == m[0] && y == m[1] ? (World.isFloorFree(0, x, y, 1) ? 'o' : 'X') : World.isFloorFree(0, x, y, 1) ? '.' : '#');
                System.out.println(row);
            }
            System.out.println("      x from " + (m[0] - m[2]));
        }
    }
}
