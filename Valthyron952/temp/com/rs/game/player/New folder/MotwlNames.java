package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import java.nio.file.Paths;
import java.util.Arrays;
public class MotwlNames {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    for (int id : new int[]{7969, 16175, 8515, 8516, 8536, 8537, 8538}) {
      NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
      System.out.println("npc " + id + " \"" + d.getName() + "\" " + Arrays.toString(d.menuOptions));
    }
    for (int id : new int[]{14597, 14598, 13446, 995}) {
      ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
      System.out.println("item " + id + " \"" + d.getName() + "\" " + Arrays.toString(d.inventoryOptions)
          + " p58=" + d.getCSOpcode(58, -1) + " p124=" + d.getCSOpcode(124, -1));
    }
  }
}
