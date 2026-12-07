package com.rs.game.player.client;
import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.util.*;
public class QuestStatusDump {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    List<Native950QuestCatalog.Quest> all = new ArrayList<>(Native950QuestCatalog.all());
    all.sort(Comparator.comparingInt(q -> q.key));
    for (Native950QuestCatalog.Quest q : all) {
      System.out.println(q.key+"\t"+q.id+"\t"+(q.members?"M":"F")+"\t"+q.points+"\t"+q.difficulty+"\t"+(q.miniquest()?"mini":"quest")+"\t"+q.name.replace('\t',' '));
    }
  }
}