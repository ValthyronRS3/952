package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import java.nio.file.*;import java.util.*;
/**
 * Construction level-cap evidence. Read-only.
 * Prints enum 10865 (skill -> level cap) for every skill id, and the level param (2645) of the
 * highest-level Construction products, so the report can state exactly what the 950 cache claims.
 * Usage: Native950ConstructionCapProbe <cachePath>
 */
public final class Native950ConstructionCapProbe {
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));
  ClientScriptMap m=ClientScriptMap.getMap(10865);
  System.out.println("ENUM 10865 size="+(m==null?-1:m.getValues().size()));
  if(m!=null){TreeMap<Long,Object> t=new TreeMap<>(m.getValues());
   for(Map.Entry<Long,Object> e:t.entrySet())System.out.println("  skill "+e.getKey()+" cap="+e.getValue());}
  System.out.println("STAT 22 cap from Skills.getLevelCap = "+com.rs.game.player.Skills.getLevelCap(22));
  int[] high={62583,62581,62003,63190,62407,62565};
  for(int id:high){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   System.out.println("ITEM "+id+" "+(d==null?"?":d.name)+" cat="+d.getCSOpcode(2640,0)+" level="+d.getCSOpcode(2645,0)+" xp10="+d.getCSOpcode(2697,0));}
  int max=0,maxId=0;
  for(int id=0;id<80000;id++){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   if(d==null||!d.loaded||d.getCSOpcode(2640,0)!=22)continue;int lvl=d.getCSOpcode(2645,0);if(lvl>max){max=lvl;maxId=id;}}
  System.out.println("HIGHEST category-22 product: "+maxId+" "+ItemDefinitions.getItemDefinitions(maxId).name+" level "+max);
 }
}
