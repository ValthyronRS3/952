package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import java.nio.file.Paths;
import java.util.*;
public final class Native950FletchingCategoryProbe {
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{10738,10739,10740,10741,15910}){RS3ClientScriptMap m=RS3ClientScriptMap.getMap(id);System.out.println("ENUM "+id+" "+m.getValues());}
  Set<Integer> wanted=new HashSet<>(Arrays.asList(36388));
  for(int id:Collections.<Integer>emptySet()){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println("ITEM "+id+" "+d.name+" "+d.clientScriptData);}
  for(int id=0;id<20000;id++) {RS3ClientScriptMap m=RS3ClientScriptMap.getMap(id);Map values=m.getValues();if(values==null)continue;boolean match=false;for(Object v:values.values())if(wanted.contains(v))match=true;if(match)System.out.println("MATCH "+id+" "+values);}
 }
}
