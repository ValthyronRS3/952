package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import java.nio.file.Paths;import java.util.*;
public final class InfiniteRuneEquipmentProbe {
 public static void main(String[]args)throws Exception{Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{18346,18347,1381,1383,41885}){ItemDefinitions d=Native950CacheItems.definition(id);System.out.println("ITEM "+id+" "+d.name+" slot="+d.equipSlot+" noted="+d.isNoted()+" params="+(d.clientScriptData==null?null:new TreeMap<Integer,Object>(d.clientScriptData)));}System.exit(0);
 }
}
