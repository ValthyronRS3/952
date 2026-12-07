package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.*;

/** Find world placements for MOTWL object/NPC id bands. */
public final class MotwlProbe2 {
  static void findObjects(int lo, int hi, int rx1, int ry1, int rx2, int ry2) {
    System.out.println("=== objects " + lo + ".." + hi + " regions " + rx1 + "," + ry1 + ".." + rx2 + "," + ry2 + " ===");
    for (int rx = rx1; rx <= rx2; rx += 8)
      for (int ry = ry1; ry <= ry2; ry += 8) {
        Region r = World.getRegion(new WorldTile(rx, ry, 0).getRegionId(), true);
        for (int plane = 0; plane < 4; plane++)
          for (int lx = 0; lx < 64; lx++)
            for (int ly = 0; ly < 64; ly++)
              for (int slot = 0; slot < 4; slot++) {
                WorldObject o = r.getObjectWithSlot(plane, lx, ly, slot);
                if (o == null || o.getId() < lo || o.getId() > hi) continue;
                int x = (r.getRegionId() >> 8) * 64 + lx, y = (r.getRegionId() & 0xff) * 64 + ly;
                System.out.println("obj " + o.getId() + " \"" + o.getDefinitions().name + "\" @" + x + "," + y + ","
                    + plane + " type=" + o.getType());
              }
      }
  }

  static void findNpcs(int[] ids, int rx1, int ry1, int rx2, int ry2) {
    Set<Integer> want = new HashSet<>();
    for (int i : ids) want.add(i);
    System.out.println("=== npc placements ===");
    for (int rx = rx1; rx <= rx2; rx += 8)
      for (int ry = ry1; ry <= ry2; ry += 8) {
        Region r = World.getRegion(new WorldTile(rx, ry, 0).getRegionId(), true);
        if (r.getNPCsIndexes() == null) continue;
        for (int idx : r.getNPCsIndexes()) {
          // Region doesn't expose NPC list easily in probe - skip if unavailable
        }
      }
    // brute: not available without spawning - dump defs only
    for (int id : ids) {
      NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
      System.out.println("npc def " + id + " \"" + d.name + "\" menu=" + Arrays.toString(d.menuOptions));
    }
  }

  static void dumpObjectBand(int lo, int hi) {
    System.out.println("=== object def band " + lo + ".." + hi + " (named) ===");
    for (int id = lo; id <= hi; id++) {
      ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
      if (d.name == null || d.name.isEmpty() || "null".equals(d.name)) continue;
      System.out.println(id + " \"" + d.name + "\" opts=" + Arrays.toString(d.options));
    }
  }

  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    dumpObjectBand(41500, 41850);
    findObjects(41500, 41850, 2040, 5720, 2160, 5880);
    findObjects(41500, 41850, 3180, 3220, 3220, 3260);
    findNpcs(new int[] {939, 986, 30093, 28904, 28906, 28908, 28910, 28912, 7379, 7380, 7969}, 2040, 5720, 2160,
        5880);
  }
}
