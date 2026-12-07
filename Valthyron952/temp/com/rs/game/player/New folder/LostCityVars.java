package com.rs.game.player.client;
import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.util.Arrays;
public class LostCityVars {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    Native950QuestCatalog.Quest q = Native950QuestCatalog.get(68);
    for (int[] row : q.varps) System.out.println("varp "+Arrays.toString(row));
    for (int[] row : q.skills) System.out.println("skill "+Arrays.toString(row));
    System.out.println("points="+q.points+" defId="+q.id);
  }
}
