package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import com.rs.game.*;
import java.lang.reflect.*;
import java.nio.file.Paths;
import java.util.*;
public class WmiyProbe9 {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    Native950QuestCatalog.Quest q = Native950QuestCatalog.get(3);
    Field varbits=q.getClass().getDeclaredField("varbits"); varbits.setAccessible(true);
    Field varps=q.getClass().getDeclaredField("varps"); varps.setAccessible(true);
    Field skills=q.getClass().getDeclaredField("skills"); skills.setAccessible(true);
    Field params=q.getClass().getDeclaredField("params"); params.setAccessible(true);
    System.out.println("varbits="+varbits.get(q));
    System.out.println("varps="+varps.get(q));
    System.out.println("skills="+skills.get(q));
    @SuppressWarnings("unchecked") Map<Integer,Object> p=(Map<Integer,Object>)params.get(q);
    for (Map.Entry<Integer,Object> e: new TreeMap<>(p).entrySet()) System.out.println("p"+e.getKey()+"="+e.getValue());
    // Find cave rocks - search mapid for Doric's cave wiki coords
    // Wiki Doric's cave - often 2951,9810 or similar. Search wider for 78053
    System.out.println("--- global 78053/78079/78088 (all regions) ---");
    for (int rid=0;rid<65536;rid++) {
      // skip empty - try load only if region file exists is hard; load selectively around known areas
    }
    // Try y = 3444 + 6400 = 9844, and 3444 - something
    int[] ys={3444,9844,9044,10444,12444,4444,2444,7444,8444};
    for (int ybase: ys) {
      for (int x=2940;x<=2975;x++) for (int y=ybase-30;y<=ybase+30;y++) {
        if (y<0||y>16383) continue;
        Region r=World.getRegion(new WorldTile(x,y,0).getRegionId(), true);
        for (int slot=0;slot<4;slot++) {
          WorldObject o=r.getObjectWithSlot(0,x&63,y&63,slot);
          if (o==null) continue;
          int id=o.getId();
          if (id==78053||id==78079||id==78080||id==78088||id==78735)
            System.out.println(id+" "+o.getDefinitions().name+" @"+x+","+y+" cfgFile="+o.getDefinitions().configFileId+" transforms="+Arrays.toString(o.getDefinitions().transforms));
        }
      }
    }
    // Also check plane 1-3 under hut for rocks? and object pins for 78053
  }
}
