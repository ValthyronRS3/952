package com.rs.game.player.client;
import com.rs.cache.Cache;
import java.nio.file.Paths;
public final class Native950InventionManufactureProbe {
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(Native950Invention.Recipe r:Native950Invention.recipes()) {
   System.out.print(r.product+" "+Native950Production.name(r.product)+" cats:");
   for(Native950ProductionUiCatalog.Category c:Native950ProductionUiCatalog.forProduct(r.product))System.out.print(" "+c.id+"/"+c.rootId+"/"+c.namesId);
   System.out.println();
  }
 }
}
