package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import java.nio.file.Paths;import java.util.*;
public final class NexusFortifiedProbe{
 public static void main(String[]args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{56143,59358,59360}){ItemDefinitions d=Native950CacheItems.definition(id);System.out.println("ITEM "+id+" "+d.name+" slot="+d.equipSlot+" options="+Arrays.toString(d.inventoryOptions)+" params="+new TreeMap<Integer,Object>(d.clientScriptData));int effect=d.getCSOpcode(8928,0);if(effect>0)System.out.println("EFFECT "+effect+" "+GeneralRequirementMap.getMap(effect).getValues());}
  System.exit(0);
 }
}
