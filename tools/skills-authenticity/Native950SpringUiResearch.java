package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import java.nio.file.Paths;
public final class Native950SpringUiResearch {
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  ClientScriptMap map=ClientScriptMap.getMap(9992);
  for(int i=0;i<60;i++){int id=map.getIntValue(i);System.out.println(i+"\t"+id+"\t"+Native950CacheItems.definition(id).name);}
 }
}
