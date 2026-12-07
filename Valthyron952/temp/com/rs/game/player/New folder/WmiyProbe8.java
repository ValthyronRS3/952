package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;
public class WmiyProbe8 {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    Native950QuestCatalog.Quest q = Native950QuestCatalog.get(3);
    System.out.println("key="+q.key+" id="+q.id+" name="+q.name+" points="+q.points+" members="+q.members+" diff="+q.difficulty);
    System.out.println("varps="+q.varps);
    System.out.println("varbits="+q.varbits);
    System.out.println("skills="+q.skills);
    System.out.println("prereqs="+q.prerequisites);
    for (int p: new int[]{7814,7816,7818,7819,7820,7821,7822,7823,5968,887,3822}) {
      String t=q.text(p); if(!t.isEmpty()) System.out.println("param "+p+"="+t);
      else { Object v=q.params.get(p); if(v!=null) System.out.println("param "+p+" (nonstring)="+v); }
    }
    // dump interesting params
    for (Map.Entry<Integer,Object> e: new TreeMap<>(q.params).entrySet()) {
      Object v=e.getValue();
      if (v instanceof String) System.out.println("p"+e.getKey()+"="+v);
      else System.out.println("p"+e.getKey()+"="+v);
    }
    // Find cave - stairs climb destination: scan y+/-6400 and also look for 78088
    System.out.println("--- searching 78053/78079/78088 ---");
    for (int ry=0;ry<256;ry++) for (int rx=40;rx<=50;rx++) {
      int rid=(rx<<8)|ry;
      Region r=World.getRegion(rid,true);
      for (int lx=0;lx<64;lx++) for (int ly=0;ly<64;ly++) for (int slot=0;slot<4;slot++) {
        WorldObject o=r.getObjectWithSlot(0,lx,ly,slot);
        if (o==null) continue;
        int id=o.getId();
        if (id==78053||id==78079||id==78080||id==78088) {
          int wx=rx*64+lx, wy=ry*64+ly;
          System.out.println("FOUND "+id+" "+o.getDefinitions().name+" @"+wx+","+wy+" transforms="+Arrays.toString(o.getDefinitions().transforms)+" cfgFile="+o.getDefinitions().configFileId);
        }
      }
    }
  }
}
