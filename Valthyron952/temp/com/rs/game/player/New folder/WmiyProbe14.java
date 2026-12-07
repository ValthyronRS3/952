package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;
public class WmiyProbe14 {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    // List copper/tin rock rows and their object pin keys if any
    for (Native950MiningData.Rock r: Native950MiningData.rocks()) {
      String n=r.name==null?"":r.name.toLowerCase();
      if (n.contains("copper")||n.contains("tin"))
        System.out.println("row name="+r.name+" out="+r.outputItem+" lvl="+r.level);
    }
    // Search dwarven mine more carefully - any Mine rocks
    System.out.println("--- dwarven any mine rocks ---");
    int c=0;
    for (int x=2980;x<=3080;x++) for (int y=9700;y<=9850;y++) {
      Region r=World.getRegion(new WorldTile(x,y,0).getRegionId(),true);
      for (int slot=0;slot<4;slot++) {
        WorldObject o=r.getObjectWithSlot(0,x&63,y&63,slot);
        if (o==null) continue;
        Native950MiningData.Rock row=Native950Mining.rock(o);
        if (row!=null && (row.outputItem==436||row.outputItem==438)) {
          if (c++<8) System.out.println(o.getId()+" "+o.getDefinitions().name+" @"+x+","+y+" out="+row.outputItem);
        }
      }
    }
    System.out.println("count="+c);
    // Also surface dwarven mine entrance area near ice mountain
    System.out.println("--- surface near 3018,3450 ---");
    c=0;
    for (int x=3000;x<=3040;x++) for (int y=3430;y<=3480;y++) {
      Region r=World.getRegion(new WorldTile(x,y,0).getRegionId(),true);
      for (int slot=0;slot<4;slot++) {
        WorldObject o=r.getObjectWithSlot(0,x&63,y&63,slot);
        if (o==null) continue;
        Native950MiningData.Rock row=Native950Mining.rock(o);
        if (row!=null) {
          if (c++<10) System.out.println(o.getId()+" "+o.getDefinitions().name+" @"+x+","+y+" out="+row.outputItem);
        }
      }
    }
    System.out.println("surface count="+c);
  }
}
