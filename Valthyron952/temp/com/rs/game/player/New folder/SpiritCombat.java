package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;
public class SpiritCombat {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(4670);
    System.out.println("ach4670 name="+d.name+" desc="+d.description);
    if (d.completion!=null) for (Native950AchievementDefinitions.Condition c: d.completion) {
      System.out.println("  kind="+c.kind);
      for (java.lang.reflect.Field f: c.getClass().getDeclaredFields()) { f.setAccessible(true); Object v=f.get(c); System.out.println("    "+f.getName()+"="+(v instanceof int[]?java.util.Arrays.toString((int[])v):v)); }
    }
    var r = Native950NpcCombatCatalog.inspectRunningCache(655);
    for (java.lang.reflect.Field f: r.getClass().getDeclaredFields()) { f.setAccessible(true); System.out.println("  r."+f.getName()+"="+f.get(r)); }
    NPCDefinitions n=NPCDefinitions.getNPCDefinitions(655);
    if (n.clientScriptData!=null) for (Integer k: new Integer[]{641,14,29,2865,26,2848}) System.out.println("param "+k+"="+n.clientScriptData.get(k));
    System.out.println("HUB arrival="+Native950FairyRings.HUB.arrival+" pin="+Native950FairyRings.HUB.pin);
  }
}
