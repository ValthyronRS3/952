package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import java.nio.file.*;import java.util.*;
/** Prints the backpack options of the furniture-plan and protean-plank items. Read-only. */
public final class Native950ConstructionOptionProbe {
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));
  int[] ids={63103,63104,63174,30037,56718,10976,10977,9625,32633,26573,32271};
  for(int id:ids){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   System.out.println(id+"\t"+(d==null?"?":d.name)+"\tinv="+Arrays.toString(d.inventoryOptions)
     +"\tground="+Arrays.toString(d.groundOptions)+"\tordinary="+Native950InventoryMenu.usesOrdinaryOperations(id));}
  int plans=0;for(int id=0;id<80000;id++){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   if(d==null||!d.loaded||d.name==null||!d.name.startsWith("Furniture plans")||d.isNoted())continue;plans++;
   if(plans<=3)System.out.println("PLAN "+id+" "+d.name+" inv="+Arrays.toString(d.inventoryOptions));}
  System.out.println("unnoted Furniture plans items = "+plans);
 }
}
