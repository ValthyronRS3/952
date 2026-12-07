package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
public class SweptFloor {
  static void tile(String n, int x, int y, int p) {
    WorldTile t = new WorldTile(x, y, p);
    World.getRegion(t.getRegionId(), true);
    boolean free = World.isFloorFree(p, x, y, 1);
    System.out.println(n + " " + x + "," + y + "," + p + " free=" + free);
  }
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    ItemDefinitions b = ItemDefinitions.getItemDefinitions(1923);
    System.out.println("1923 \"" + b.getName() + "\" " + java.util.Arrays.toString(b.inventoryOptions));
    tile("cauldron", 3084, 3299, 0);
    tile("cauldron2", 3085, 3299, 0);
    tile("fill", 3084, 3298, 0);
    tile("bettydoor", 3016, 3257, 0);
    tile("bettyarrive", 3221, 4522, 0);
    tile("chest", 3222, 4523, 0);
    tile("lottie", 3221, 4524, 0);
    tile("hettydoor", 2968, 3202, 0);
    tile("hettyarrive", 3166, 4515, 0);
    tile("gus", 3167, 4516, 0);
    tile("crate0", 3168, 4518, 0);
    tile("crate1", 3170, 4518, 0);
    tile("crate2", 3172, 4518, 0);
    tile("kardia", 2444, 9608, 0);
    tile("aggieback", 3088, 3258, 0);
    int ox = 2592, oy = 3164;
    for (int dy = 0; dy <= 10; dy++) for (int dx = 0; dx <= 8; dx += 2)
      tile("sand", ox + dx, oy + dy, 0);
  }
}
