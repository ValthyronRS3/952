package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.lang.reflect.Method;
import java.util.*;
public final class Native950ProductionCoverageAudit {
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));Method match=Native950ProductionMenu.class.getDeclaredMethod("match",Native950ProductionMenu.Choice.class,int.class);match.setAccessible(true);
  List<Native950Production.Recipe> all=new ArrayList<>(Native950Production.recipes());all.addAll(Native950Crafting.recipes());
  Map<Integer,int[]> counts=new TreeMap<>();
  for(Native950Production.Recipe recipe:all){if(recipe.skill!=Skills.FLETCHING&&recipe.skill!=Skills.CRAFTING&&recipe.skill!=Skills.HERBLORE&&recipe.skill!=Skills.COOKING)continue;if(recipe.produced().length==0)continue;
   Native950ProductionMenu.Choice choice=new Native950ProductionMenu.Choice(recipe,n->{});int output=recipe.produced()[0].getId();boolean covered=false;StringJoiner categories=new StringJoiner(",");
   for(Native950ProductionUiCatalog.Category category:Native950ProductionUiCatalog.forProduct(output)){categories.add(""+category.id);for(int display:category.displayIds)if((Integer)match.invoke(null,choice,display)>=0)covered=true;}
   int[] count=counts.computeIfAbsent(recipe.skill,k->new int[2]);count[0]++;if(!covered){count[1]++;System.out.println("MISSING skill="+recipe.skill+" output="+output+" "+recipe.label+" inputs="+Arrays.toString(recipe.consumed())+" cats="+categories);}
  }
  for(Map.Entry<Integer,int[]> row:counts.entrySet())System.out.println("TOTAL "+row.getKey()+" recipes="+row.getValue()[0]+" missing="+row.getValue()[1]);
 }
}
