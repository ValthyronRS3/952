package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.lang.reflect.Method;
import java.util.*;
public final class Native950ProductionNativeGapProbe {
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  Set<Integer> dumps=new LinkedHashSet<>(Arrays.asList(46,25480,6041,48966,59214,59219,59224,59229,59236));
  for(int cat:new int[]{6961,6986,15761}){
   RS3ClientScriptMap map=RS3ClientScriptMap.getMap(cat);System.out.println("ENUM "+cat+" "+map.getValues());
   for(Object v:map.getValues().values())if(v instanceof Integer)dumps.add((Integer)v);
  }
  for(int id:dumps){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println("ITEM "+id+" "+d.name+" params="+d.clientScriptData);}
  Method match=Native950ProductionMenu.class.getDeclaredMethod("match",Native950ProductionMenu.Choice.class,int.class);match.setAccessible(true);
  int missing=0,total=0;
  for(Native950CookingTable.Row row:Native950CookingTable.rows()){
   Native950Production.Recipe r=new Native950Production.Recipe("Cook",Skills.COOKING,row.level,1,897,row.ticks,new Item[]{new Item(row.raw,1)},row.outputs(false));
   Native950ProductionMenu.Choice c=new Native950ProductionMenu.Choice(r,n->{});boolean found=false;StringJoiner cats=new StringJoiner(",");
   for(Native950ProductionUiCatalog.Category cat:Native950ProductionUiCatalog.forProduct(row.product)){cats.add(""+cat.id);for(int id:cat.displayIds)if((Integer)match.invoke(null,c,id)>=0)found=true;}
   total++;if(!found){missing++;System.out.println("COOKING MISSING raw="+row.raw+" product="+row.product+" cats="+cats);}
  }
  System.out.println("Cooking total="+total+" missing="+missing);
 }
}
