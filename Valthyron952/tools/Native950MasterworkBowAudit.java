package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.*;
/** Read-only remaining-chain inventory. A cache menu entry alone is not an implemented recipe. */
public final class Native950MasterworkBowAudit {
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  List<Integer> ids=new ArrayList<>();for(int id=58112;id<=58150;id++)if(id!=58116&&id!=58141&&id!=58147)ids.add(id);ids.add(58223);ids.add(60292);
  System.out.println("id\tname\tcategory\tlevel\tperStepXPx10\tticks\tsmithProgress\tstoredProgressTarget\tnextHint\tnativeMenus\tbackend");
  for(int id:ids){
   ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);String backend="missing";
   for(Native950Production.Recipe r:Native950Crafting.recipes())if(r.produced().length>0&&r.produced()[0].getId()==id)backend=Native950CraftingBowProjects.handles(r)?"Crafting persisted project":"Crafting ordinary recipe";
   for(Native950Production.Recipe r:Native950FletchingRecipes.rows())if(r.produced().length>0&&r.produced()[0].getId()==id)backend="Fletching recipe";
   if(Native950Smithing.row(id)!=null)backend="Smithing project";
   List<Integer> categories=new ArrayList<>();for(Native950ProductionUiCatalog.Category category:Native950ProductionUiCatalog.forProduct(id))categories.add(category.id);
   System.out.println(id+"\t"+d.name+"\t"+d.getCSOpcode(2640,0)+"\t"+d.getCSOpcode(2645,0)+"\t"+d.getCSOpcode(2697,0)+"\t"+d.getCSOpcode(5446,0)+"\t"+d.getCSOpcode(7801,0)+"\t"+d.getCSOpcode(9122,0)+"\t"+d.getCSOpcode(9123,0)+"\t"+categories+"\t"+backend);
  }
 }
}
