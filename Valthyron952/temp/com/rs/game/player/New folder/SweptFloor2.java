package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;
public class SweptFloor2 {
  static void box(String name, int x1, int y1, int x2, int y2) {
    System.out.println("=== " + name + " ===");
    for (int y = y2; y >= y1; y--) {
      StringBuilder row = new StringBuilder();
      for (int x = x1; x <= x2; x++) {
        World.getRegion(new WorldTile(x, y, 0).getRegionId(), true);
        boolean free = World.isFloorFree(0, x, y, 1);
        row.append(free ? '.' : '#');
      }
      System.out.println(y + " " + row);
    }
  }
  static void objs(int x1, int y1, int x2, int y2) {
    for (int x = x1; x <= x2; x++) for (int y = y1; y <= y2; y++) {
      WorldTile t = new WorldTile(x, y, 0);
      World.getRegion(t.getRegionId(), true);
      for (int s = 0; s < 4; s++) {
        WorldObject o = World.getRegion(t.getRegionId()).getObjectWithSlot(0, x & 63, y & 63, s);
        if (o == null) continue;
        ObjectDefinitions d = o.getDefinitions();
        if (d.name == null || "null".equals(d.name)) continue;
        System.out.println(o.getId() + " \"" + d.name + "\" @" + x + "," + y + " opts=" + Arrays.toString(d.options));
      }
    }
  }
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    box("maggie", 3078, 3294, 3090, 3304);
    System.out.println("--- maggie named ---");
    objs(3078, 3294, 3090, 3304);
    box("hetty", 2964, 3198, 2974, 3208);
    box("aggiehouse", 3082, 3254, 3092, 3264);
    box("sand", 2594, 3158, 2606, 3174);
  }
}
