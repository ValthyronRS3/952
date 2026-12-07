package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import java.nio.file.Paths;
/** One-shot floor dump for Myths of the White Lands ice caves. */
public class MotwlFloor {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    map("cave0", 0, 1980, 2050, 5694, 5738);
    map("cave1", 1, 1980, 2050, 5694, 5738);
    map("snow0", 0, 2064, 2102, 5778, 5812);
    System.out.println("--- named objects cave ---");
    for (int p = 0; p < 2; p++) for (int x = 1980; x <= 2050; x++) for (int y = 5694; y <= 5738; y++) {
      Region r = World.getRegion(new WorldTile(x, y, p).getRegionId(), true);
      for (int s = 0; s < 4; s++) {
        WorldObject o = r.getObjectWithSlot(p, x & 63, y & 63, s);
        if (o == null) continue;
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
        if (d == null || d.name == null || d.name.equals("null")) continue;
        System.out.println(o.getId() + " \"" + d.name + "\" @" + x + "," + y + "," + p + " t=" + o.getType() + " opts=" + java.util.Arrays.toString(d.options));
      }
    }
    tile("isidor", 3104, 3158, 1);
    tile("isidor2", 3093, 3156, 1);
    tile("jack", 3204, 3241, 0);
    tile("land", 2074, 5795, 0);
    tile("exit", 2092, 5794, 0);
    tile("enter", 1986, 5705, 0);
  }
  static void tile(String n, int x, int y, int p) {
    World.getRegion(new WorldTile(x, y, p).getRegionId(), true);
    System.out.println(n + " " + x + "," + y + "," + p + " free=" + World.isFloorFree(p, x, y, 1));
  }
  static void map(String name, int p, int x0, int x1, int y0, int y1) {
    System.out.println("=== " + name + " ===");
    StringBuilder head = new StringBuilder("     ");
    for (int x = x0; x <= x1; x++) head.append(x % 10);
    System.out.println(head);
    for (int y = y1; y >= y0; y--) {
      StringBuilder sb = new StringBuilder();
      sb.append(y).append(" ");
      for (int x = x0; x <= x1; x++) {
        World.getRegion(new WorldTile(x, y, p).getRegionId(), true);
        sb.append(World.isFloorFree(p, x, y, 1) ? '.' : '#');
      }
      System.out.println(sb);
    }
  }
}
