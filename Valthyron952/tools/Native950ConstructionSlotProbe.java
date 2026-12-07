package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import com.rs.game.item.Item;import java.nio.file.*;import java.util.*;
/** Lists Construction rows whose materials plus tools cannot fit in a 28-slot backpack. Read-only. */
public final class Native950ConstructionSlotProbe {
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));
  int over=0,total=0;
  for(Native950ConstructionTables.Row r:Native950ConstructionTables.rows()){
   total++;int slots=0;
   for(Item i:r.recipe.consumed()){ItemDefinitions d=ItemDefinitions.getItemDefinitions(i.getId());
    boolean nail=Native950ConstructionTables.isNail(i.getId());
    int amount=nail?i.getAmount()*11:i.getAmount();
    slots+=d.isStackable()?1:amount;}
   slots+=r.recipe.tools().length;
   if(slots>27){over++;System.out.println("OVER\t"+r.itemId+"\t"+r.name+"\tlevel="+r.level+"\tslots="+slots+"\t"+describe(r));}
  }
  System.out.println("rows="+total+" over-capacity="+over);
 }
 static String describe(Native950ConstructionTables.Row r){StringBuilder b=new StringBuilder();
  for(Item i:r.recipe.consumed()){ItemDefinitions d=ItemDefinitions.getItemDefinitions(i.getId());
   b.append(i.getAmount()).append("x ").append(d.name).append(d.isStackable()?" (stack)":"").append("; ");}
  return b.toString();}
}
