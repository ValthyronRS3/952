package com.rs.game.player.client;
import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.util.Arrays;
public final class PuzzleBoxProgressProbe {
 public static void main(String[] a)throws Exception {
  Cache.initFlatReadOnly(Paths.get(a[0]));
  for(Native950QuestCatalog.Quest q:Native950QuestCatalog.all())if(q.name.contains("Civil War")||q.name.equals("Daughter of Chaos")||q.name.equals("Succession")){
   System.out.println("QUEST "+q.key+" def="+q.id+" name="+q.name);
   for(int[] r:q.varps)System.out.println(" VARP "+Arrays.toString(r));
   for(int[] r:q.varbits)System.out.println(" VARBIT "+Arrays.toString(r));
  }
 }
}
