package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.NPCDefinitions;import java.nio.file.*;import java.util.*;
/** SKILLS11P2 construction: prints fort NPC definitions (name, options, multi-npc varbit/children). Read-only. */
public final class FortNpcProbe {
 public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
  for(int i=1;i<a.length;i++){int id=Integer.parseInt(a[i]);NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);
   System.out.println(id+" "+d.getName()+" ops="+Arrays.toString(d.menuOptions)+" varbit="+d.varbitId+" var="+d.varId+" tr="+Arrays.toString(d.transformTo));}
  System.exit(0);}
}
