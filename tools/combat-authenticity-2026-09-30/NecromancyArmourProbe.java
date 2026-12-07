package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.*;
/** Read-only exact armour set graph and lifecycle witnesses; never mutates the selected cache. */
public final class NecromancyArmourProbe {
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  Set<Integer> ids=new TreeSet<Integer>();
  for(int sid=48414;sid<=48420;sid++){
   GeneralRequirementMap d=GeneralRequirementMap.getMap(sid);System.out.println("STRUCT "+sid+" "+new TreeMap<Long,Object>(d.getValues()));
   for(Map.Entry<Long,Object> e:d.getValues().entrySet())if(e.getValue() instanceof Integer&&(Integer)e.getValue()>50000)ids.add((Integer)e.getValue());
  }
  ids.addAll(Arrays.asList(59932,59933,59934,59935,56414,56415,55386,55489,55491));
  for(int id:ids){ItemDefinitions d=Native950CacheItems.definition(id);System.out.println("ITEM "+id+" "+d.getName()+" slot="+d.equipSlot+" noted="+d.isNoted()+" opts="+Arrays.toString(d.inventoryOptions)+" "+new TreeMap<Integer,Object>(d.clientScriptData));}
  for(int sid:new int[]{Native950CacheItems.definition(59934).getCSOpcode(8928,0),Native950CacheItems.definition(59932).getCSOpcode(8928,0),Native950CacheItems.definition(56414).getCSOpcode(8928,0)})if(sid>0)System.out.println("EFFECT "+sid+" "+GeneralRequirementMap.getMap(sid).getValues());
  System.exit(0);
 }
}
