package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;
import java.util.*;
/** Read-only evidence dump for modern weapon poison; never changes game or cache state. */
public final class Native950WeaponPoisonProbe {
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(Native950HerbloreDoses.Chain chain:Native950HerbloreDoses.chains()) {
   if(!chain.family.startsWith("Weapon poison"))continue;
   for(int id:chain.ids) {
    ItemDefinitions d=Native950CacheItems.definition(id);
    System.out.println("POTION "+id+" "+d.name+" options="+Arrays.toString(d.inventoryOptions)+" pin="+Native950HerbloreAssets.pinned("item",id)+" params="+d.clientScriptData);
   }
  }
  for(int id:new int[]{41,81,86,12353,7873,50,1158,1160,6260,6222,6203,6247,13447,8133,3340}) {
   byte[] raw=Cache.STORE.getIndexes()[18].getFile(id>>>7,id&127);if(raw==null)continue;
   NPCDefinitions d=NPCDefinitions.decodeStrict947(id,raw,null);
   System.out.println("NPC "+id+" "+d.name+" params="+(d.clientScriptData==null?"{}":new TreeMap<>(d.clientScriptData)));
  }
 }
}
