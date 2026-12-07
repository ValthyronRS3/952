package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ClientScriptMap;
import java.nio.file.Paths;
import java.util.Arrays;
public final class HellhoundEvidence {
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{49411,49413}){ItemDefinitions d=Native950CacheItems.definition(id);System.out.println("ITEM "+id+" "+d.name+" options="+Arrays.toString(d.inventoryOptions)+" params="+d.clientScriptData);}
  for(int id:new int[]{26875,26876}){NPCDefinitions d=NPCDefinitions.decodeStrict947(id,Cache.STORE.getIndexes()[18].getFile(id>>7,id&127),null);System.out.println("NPC "+id+" "+d.name+" options="+Arrays.toString(d.menuOptions)+" models="+Arrays.toString(d.models)+" params="+d.clientScriptData);}
  System.out.println("INDEX "+ClientScriptMap.getMap(1182).getValues());
  System.exit(0);
 }
}
