package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import java.nio.file.Paths;import java.util.*;
/** Read-only cache census; never edits live equipment, profiles or saves. */
public final class BoltSupportProbe {
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  int limit=(Cache.STORE.getIndexes()[19].getLastArchiveId()+1)*256;
  for(int id=0;id<limit;id++){
   ItemDefinitions d=Native950CacheItems.definition(id);if(d==null)continue;
   String name=d.name==null?"":d.name.toLowerCase(Locale.ROOT);
   if(id==63876||name.contains("blightbound crossbow")||name.contains("ranged")&&(name.contains("cape")||name.contains("hood")))
    System.out.println(id+"\t"+d.name+"\tnoted="+d.isNoted()+"\tslot="+d.equipSlot+"\toptions="+Arrays.toString(d.inventoryOptions)+"\tparams="+(d.clientScriptData==null?null:new TreeMap<Integer,Object>(d.clientScriptData)));
  }
  System.exit(0);
 }
}
