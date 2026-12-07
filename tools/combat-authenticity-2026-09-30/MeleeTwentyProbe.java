package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import java.nio.file.Paths;import java.util.*;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
public final class MeleeTwentyProbe {
 public static void main(String[]args)throws Exception{Cache.initFlatReadOnly(Paths.get(args[0]));int limit=(Cache.STORE.getIndexes()[19].getLastArchiveId()+1)*256;
  for(int key:new int[]{14930,14931,14933,32676}){int sequence=RS3ClientScriptMap.getMap(6729).getIntValue(key);AnimationDefinitions a=AnimationDefinitions.getAnimationDefinitions(sequence);System.out.println("PULVERISE\t"+key+"\tsequence="+sequence+"\tparams="+a.clientScriptData+"\tsounds="+Arrays.deepToString(a.handledSounds));}
  for(int id=0;id<limit;id++){ItemDefinitions d=Native950CacheItems.definition(id);if(d==null||d.isNoted())continue;String name=d.name==null?"":d.name.toLowerCase(Locale.ROOT);
   if(name.contains("ek-zekkil")||name.contains("zaros godsword")||"Warstrike".equals(d.getStringOpcode(4333)))System.out.println("ITEM\t"+id+"\t"+d.name+"\tslot="+d.equipSlot+"\toptions="+Arrays.toString(d.inventoryOptions)+"\tparams="+(d.clientScriptData==null?null:new TreeMap<Integer,Object>(d.clientScriptData)));}
  System.exit(0);
 }
}
