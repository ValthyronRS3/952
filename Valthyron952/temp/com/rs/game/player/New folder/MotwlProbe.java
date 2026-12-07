package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.*;

/** Myths of the White Lands (quest key 148) cache audit probe. */
public final class MotwlProbe {
  static Object invOpts(ItemDefinitions d) {
    for (String n : new String[] {"inventoryOptions", "options", "groundOptions"}) {
      try {
        Field f = ItemDefinitions.class.getDeclaredField(n);
        f.setAccessible(true);
        return f.get(d);
      } catch (Exception e) {
      }
    }
    return null;
  }

  static void dumpQuest(int key) throws Exception {
    Native950QuestCatalog.Quest q = Native950QuestCatalog.get(key);
    System.out.println("=== QUEST key=" + key + " def=" + q.id + " name=\"" + q.name + "\" points=" + q.points
        + " members=" + q.members + " difficulty=" + q.difficulty + " pointReq=" + q.pointRequirement);
    System.out.println("varps=" + q.varps.size() + " varbits=" + q.varbits.size());
    for (int[] row : q.varps)
      System.out.println("  varp id=" + row[0] + " started=" + row[1] + " completed=" + row[2]);
    for (int[] row : q.varbits)
      System.out.println("  varbit id=" + row[0] + " started=" + row[1] + " completed=" + row[2]);
    System.out.println("prerequisites=" + q.prerequisites);
    System.out.println("skills=" + q.skills);
    for (int p : new int[] {7814, 7815, 7816, 7817, 7818, 7819, 7820, 7821, 7822, 7823, 7889, 1345})
      if (!q.text(p).isEmpty()) System.out.println("  param " + p + " (text)=" + q.text(p).replace('\n', ' '));
    System.out.println("params (all):");
    for (Map.Entry<Integer, Object> e : new TreeMap<>(q.params).entrySet())
      System.out.println("  param " + e.getKey() + "=" + e.getValue());
  }

  static void scanNpcs(String[] needles) {
    System.out.println("--- npc name scan ---");
    for (int id = 0; id < 40000; id++) {
      try {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (d == null || d.name == null || d.name.isEmpty()) continue;
        String n = d.name.toLowerCase();
        for (String needle : needles) {
          if (n.contains(needle.toLowerCase())) {
            System.out.println("npc " + id + " \"" + d.name + "\" combat=" + d.combatLevel + " menu="
                + Arrays.toString(d.menuOptions));
            break;
          }
        }
      } catch (Throwable t) {
      }
    }
  }

  static void dumpNpcIds(int[] ids) {
    System.out.println("--- npc ids ---");
    for (int id : ids) {
      try {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        System.out.println("npc " + id + " \"" + d.name + "\" combat=" + d.combatLevel + " menu="
            + Arrays.toString(d.menuOptions));
      } catch (Throwable t) {
        System.out.println("npc " + id + " MISSING");
      }
    }
  }

  static void dumpItems(int[] ids) {
    System.out.println("--- item ids ---");
    for (int id : ids) {
      try {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        System.out.println("item " + id + " \"" + d.getName() + "\" opts=" + invOpts(d) + " stack=" + d.isStackable()
            + " noted=" + d.getCertId());
      } catch (Throwable t) {
        System.out.println("item " + id + " MISSING");
      }
    }
  }

  static void scanItems(String[] needles) {
    System.out.println("--- item name scan ---");
    for (int id = 0; id < 65000; id++) {
      try {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (d == null || d.getName() == null || d.getName().isEmpty()) continue;
        String n = d.getName().toLowerCase();
        for (String needle : needles) {
          if (n.contains(needle.toLowerCase())) {
            System.out.println("item " + id + " \"" + d.getName() + "\" opts=" + invOpts(d));
            break;
          }
        }
      } catch (Throwable t) {
      }
    }
  }

  static void dumpObjectIds(int[] ids) {
    System.out.println("--- object defs ---");
    for (int id : ids) {
      ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
      System.out.println("obj " + id + " \"" + d.name + "\" size=" + d.sizeX + "x" + d.sizeY + " opts="
          + Arrays.toString(d.options) + " varbit=" + d.configFileId + " varp=" + d.configId + " transforms="
          + Arrays.toString(d.transforms));
    }
  }

  static void scanObjectDefs(int lo, int hi, String[] needles) {
    System.out.println("--- object def scan " + lo + ".." + hi + " ---");
    for (int id = lo; id <= hi; id++) {
      try {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (d == null || d.name == null || d.name.isEmpty()) continue;
        String n = d.name.toLowerCase();
        for (String needle : needles) {
          if (n.contains(needle.toLowerCase())) {
            System.out.println("obj " + id + " \"" + d.name + "\" opts=" + Arrays.toString(d.options) + " vb="
                + d.configFileId + " vp=" + d.configId);
            break;
          }
        }
      } catch (Throwable t) {
      }
    }
  }

  static void regionDump(int x1, int y1, int x2, int y2, int pMin, int pMax) {
    System.out.println("--- region objects " + x1 + "," + y1 + ".." + x2 + "," + y2 + " planes " + pMin + "-" + pMax
        + " ---");
    Map<Integer, Integer> counts = new TreeMap<>();
    for (int x = x1; x <= x2; x++)
      for (int y = y1; y <= y2; y++)
        for (int plane = pMin; plane <= pMax; plane++) {
          Region r = World.getRegion(new WorldTile(x, y, plane).getRegionId(), true);
          for (int slot = 0; slot < 4; slot++) {
            WorldObject o = r.getObjectWithSlot(plane, x & 63, y & 63, slot);
            if (o == null || o.getDefinitions() == null) continue;
            String nm = o.getDefinitions().name;
            if (nm == null) nm = "?";
            counts.merge(o.getId(), 1, Integer::sum);
            System.out.println("placed obj " + o.getId() + " \"" + nm + "\" @" + x + "," + y + "," + plane + " type="
                + o.getType() + " opts=" + Arrays.toString(o.getDefinitions().options));
          }
        }
    System.out.println("unique ids in box: " + counts.size());
    for (Map.Entry<Integer, Integer> e : counts.entrySet()) {
      ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(e.getKey());
      System.out.println("  summary id=" + e.getKey() + " count=" + e.getValue() + " name=\"" + d.name + "\"");
    }
  }

  static void findPlacedIds(int[] ids, int rx1, int ry1, int rx2, int ry2) {
    Set<Integer> want = new HashSet<>();
    for (int i : ids) want.add(i);
    System.out.println("--- find placements ---");
    for (int rx = rx1; rx <= rx2; rx += 8)
      for (int ry = ry1; ry <= ry2; ry += 8) {
        Region r = World.getRegion(new WorldTile(rx, ry, 0).getRegionId(), false);
        if (r == null) continue;
        for (int plane = 0; plane < 4; plane++)
          for (int lx = 0; lx < 64; lx++)
            for (int ly = 0; ly < 64; ly++)
              for (int slot = 0; slot < 4; slot++) {
                WorldObject o = r.getObjectWithSlot(plane, lx, ly, slot);
                if (o == null || !want.contains(o.getId())) continue;
                int x = (r.getRegionId() >> 8) * 64 + lx, y = (r.getRegionId() & 0xff) * 64 + ly;
                System.out.println("placed " + o.getId() + " \"" + o.getDefinitions().name + "\" @" + x + "," + y + ","
                    + plane + " type=" + o.getType());
              }
      }
  }

  static void lumbridgeJack() {
    System.out.println("--- lumbridge Explorer Jack area ---");
    regionDump(3200, 3235, 3210, 3245, 0, 0);
  }

  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    dumpQuest(148);
    dumpNpcIds(new int[] {7969, 7379, 7380});
    scanNpcs(new String[] {"explorer jack", "yeti", "boulder", "snow imp", "white land", "myth"});
    dumpItems(new int[] {14, 14595, 14596, 14597, 14598, 14599, 14600, 14601, 14602, 14603, 14604, 14605});
    scanItems(new String[] {"rich", "yeti dung", "sled", "white land", "treasure", "riches", "snow imp"});
    dumpObjectIds(new int[] {41665});
    scanObjectDefs(41600, 41850,
        new String[] {"white", "myth", "slide", "sled", "pipe", "block", "wall", "cave", "ice", "exit", "entrance",
            "boulder", "push", "yeti"});
    findPlacedIds(new int[] {41665}, 2060, 5760, 2120, 5820);
    findPlacedIds(new int[] {41665}, 3180, 3220, 3220, 3260);
    regionDump(2088, 5788, 2100, 5802, 0, 3);
    lumbridgeJack();
  }
}
