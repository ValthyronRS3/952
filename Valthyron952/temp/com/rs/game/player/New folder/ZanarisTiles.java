package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
public class ZanarisTiles {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    System.out.println("HUB="+Native950FairyRings.HUB.arrival+" pin="+Native950FairyRings.HUB.pin);
    int[][] spots={{2452,4473},{2451,4473},{2452,4472},{2450,4470},{2412,4434},{2412,4436},{2385,4455},{2461,4452},{3202,3169},{3203,3169},{3201,3170},{2861,9734},{2862,9735},{2859,9733},{2860,9733},{2860,9735},{2858,9734},{2862,9734},{2861,9735}};
    for (int[] s: spots) {
      WorldTile t=new WorldTile(s[0],s[1],0);
      World.getRegion(t.getRegionId(), true);
      System.out.println(s[0]+","+s[1]+" floorFree="+World.isFloorFree(0,s[0],s[1],1)+" tileFree="+World.isTileFree(0,s[0],s[1],1));
    }
    World.getRegion(new WorldTile(2860,9734,0).getRegionId(), true);
    System.out.println("clip around tree:");
    for (int y=9737;y>=9731;y--) {
      StringBuilder sb=new StringBuilder();
      for (int x=2857;x<=2864;x++) sb.append(World.isFloorFree(0,x,y,1)?".":"#");
      System.out.println(y+" "+sb);
    }
  }
}
