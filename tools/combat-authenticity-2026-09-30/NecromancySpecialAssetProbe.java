package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.TreeMap;
/** Read-only named struct census; missing names or references are evidence gaps, not guessed assets. */
public final class NecromancySpecialAssetProbe {
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{55424,55426,55466,55524,55528,55530,55532,55536,55540,55544}){
   ItemDefinitions d=Native950CacheItems.definition(id);System.out.println("ITEM "+id+" "+d.getName()+" slot="+d.equipSlot+" "+d.clientScriptData);
  }
  int limit=(Cache.STORE.getIndexes()[22].getLastArchiveId()+1)*32;
  for(int id=0;id<limit;id++){
   byte[] raw=Cache.STORE.getIndexes()[22].getFile(id>>>5,id&31);if(raw==null)continue;
   GeneralRequirementMap d=GeneralRequirementMap.getMap(id);String name=d.getStringValue(2794),lower=name==null?"":name.toLowerCase(java.util.Locale.ROOT);
   if(lower.contains("death grasp")||lower.contains("death essence")||lower.contains("soul crush")||lower.equals("death guard")||lower.equals("omni guard")||lower.contains("devourer's guard"))
    System.out.println("STRUCT "+id+" "+new TreeMap<Long,Object>(d.getValues()));
  }
  System.exit(0);
 }
}
