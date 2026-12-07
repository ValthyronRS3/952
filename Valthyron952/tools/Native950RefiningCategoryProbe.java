package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import java.nio.file.Paths;
import java.util.Map;
public final class Native950RefiningCategoryProbe {
 public static void main(String[] args)throws Exception {Cache.initFlatReadOnly(Paths.get(args[0]));for(int i=0;i<19000;i++){Map values=RS3ClientScriptMap.getMap(i).getValues();if(values!=null&&values.values().contains(36375))System.out.println(i+" "+values);}}
}
