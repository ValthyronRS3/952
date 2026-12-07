package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.NPCDefinitions;import java.nio.file.*;import java.util.*;
/** Menu options of the Construction NPCs this skill routes. Read-only. */
public final class Native950ConstructionNpcProbe {
 public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
  for(int id:new int[]{4250,20309,18560,22674,42,5152,5828}){NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);
   List<String> ops=new ArrayList<>();for(int o=0;o<5;o++)ops.add(d.getOption(o));
   System.out.println("NPC "+id+"\t"+d.getName()+"\t"+ops);}
 }
}
