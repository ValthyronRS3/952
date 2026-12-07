package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import java.nio.file.*;import java.util.*;
/** Lists every Construction production item with its tick param (5446), plan flag (4135), interface group (2195) and every other non-production param. Read-only. */
public final class Native950ConstructionTickProbe {
 public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));int max=a.length>1?Integer.parseInt(a[1]):70000;Set<Integer> known=new HashSet<>(Arrays.asList(23,31,1397,2640,2645,2650,2651,2652,2653,2696,2697,5417,5446,4135,2195));for(int i=0;i<10;i++){known.add(2655+i);known.add(2665+i);known.add(2675+i);}
  System.out.println("id\tname\tlevel\tticks5446\tplans4135\tgroup2195\tp23\tp31\tp1397\tother");
  for(int id=0;id<max;id++){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);if(d==null||!d.loaded||d.isNoted()||d.isLended()||d.getCSOpcode(2640,0)!=22)continue;StringBuilder o=new StringBuilder();if(d.clientScriptData!=null)for(Map.Entry<Integer,Object> e:new TreeMap<>(d.clientScriptData).entrySet())if(!known.contains(e.getKey()))o.append(e.getKey()).append('=').append(e.getValue()).append(' ');
   System.out.println(id+"\t"+d.name+"\t"+d.getCSOpcode(2645,0)+"\t"+d.getCSOpcode(5446,-1)+"\t"+d.getCSOpcode(4135,-1)+"\t"+d.getCSOpcode(2195,-1)+"\t"+d.getCSOpcode(23,-1)+"\t"+d.getCSOpcode(31,-1)+"\t"+d.getCSOpcode(1397,-1)+"\t"+o);}
 }
}
