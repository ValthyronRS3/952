import com.rs.cache.Cache;
import com.rs.game.World;
import java.nio.file.Paths;

/** SKILLS15 fishing: ASCII collision map of an area ('.' = floor free, '#' = blocked), north at the top, plus listed marks x,y,ch. */
public class DsfClipProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int x0 = Integer.parseInt(a[1]), y0 = Integer.parseInt(a[2]), x1 = Integer.parseInt(a[3]), y1 = Integer.parseInt(a[4]), plane = Integer.parseInt(a[5]);
        java.util.Map<Long, Character> marks = new java.util.HashMap<Long, Character>();
        for (int i = 6; i < a.length; i++) { String[] m = a[i].split(","); marks.put(((long) Integer.parseInt(m[0]) << 20) | Integer.parseInt(m[1]), m[2].charAt(0)); }
        for (int rx = x0 >> 6; rx <= x1 >> 6; rx++) for (int ry = y0 >> 6; ry <= y1 >> 6; ry++) World.getRegion((rx << 8) | ry, true);
        StringBuilder head = new StringBuilder("      ");
        for (int x = x0; x <= x1; x++) head.append(x % 10 == 0 ? '|' : ' ');
        System.out.println(head);
        for (int y = y1; y >= y0; y--) {
            StringBuilder row = new StringBuilder(String.format("%5d ", y));
            for (int x = x0; x <= x1; x++) {
                Character m = marks.get(((long) x << 20) | y);
                row.append(m != null ? m : World.isFloorFree(plane, x, y, 1) ? '.' : '#');
            }
            System.out.println(row);
        }
    }
}
