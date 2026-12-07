package com.rs.game.player.client;
import com.rs.cache.Cache;
import java.nio.file.*;
/** SKILLS11P2 agility: quest catalogue key + native flag for names matching args[1] (regex). */
public class P2Quests {
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));
  for(Native950QuestCatalog.Quest q:Native950QuestCatalog.all())if(q.name.matches(a[1]))System.out.println(q.number(1345,-1)+"\t"+q.name+"\tnative="+Native950QuestRegistry.implemented(q.number(1345,-1)));
  System.exit(0);
 }
}
