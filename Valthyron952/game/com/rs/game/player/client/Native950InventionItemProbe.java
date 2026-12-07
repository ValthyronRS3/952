package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import java.nio.file.Paths;import java.util.*;
public final class Native950InventionItemProbe {
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));Set<Integer> ids=new LinkedHashSet<>(Arrays.asList(36719,36720,36721,36722,36723,36724,36725,4151,6739,15259,14484,11802,11724,11726,36389,36390,36935,36936,50177,50179,50181));
  for(int i=1;i<args.length;i++)ids.add(Integer.parseInt(args[i]));
  for(Integer id:new ArrayList<>(ids)){ItemDefinitions d=Native950CacheItems.definition(id);if(d!=null&&d.getCSOpcode(5551,0)>0)ids.add(d.getCSOpcode(5551,0));}
  for(int id:ids){ItemDefinitions d=Native950CacheItems.definition(id);if(d==null){System.out.println("MISSING "+id);continue;}
   System.out.println(id+" "+d.name+" category="+d.itemCategory+" equip="+d.getEquipSlot()+" stack="+d.stackable+" options="+Arrays.toString(d.inventoryOptions));
   System.out.println("PARAMS "+new TreeMap<Integer,Object>(d.clientScriptData==null?Collections.<Integer,Object>emptyMap():d.clientScriptData));
  }
 }
}