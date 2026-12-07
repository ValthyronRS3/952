package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.*;
public class PoimProbe2 {
  static void scan(int x1,int y1,int x2,int y2,int p,String sub){
    for(int x=x1;x<=x2;x++) for(int y=y1;y<=y2;y++){
      Region r=World.getRegion(new WorldTile(x,y,p).getRegionId(), true);
      for(int slot=0;slot<4;slot++){
        WorldObject o=r.getObjectWithSlot(p,x&63,y&63,slot);
        if(o==null||o.getDefinitions()==null||o.getDefinitions().name==null) continue;
        String n=o.getDefinitions().name.toLowerCase();
        if(n.contains(sub)) System.out.println(o.getId()+" \""+o.getDefinitions().name+"\" @"+x+","+y+","+p+" opts="+Arrays.toString(o.getDefinitions().options));
      }
    }
  }
  static void byId(int[] ids,int x1,int y1,int x2,int y2,int p){
    Set<Integer> w=new HashSet<>(); for(int i:ids) w.add(i);
    for(int x=x1;x<=x2;x++) for(int y=y1;y<=y2;y++){
      Region r=World.getRegion(new WorldTile(x,y,p).getRegionId(), true);
      for(int slot=0;slot<4;slot++){
        WorldObject o=r.getObjectWithSlot(p,x&63,y&63,slot);
        if(o!=null&&w.contains(o.getId())) System.out.println("ID "+o.getId()+" @"+x+","+y+","+p+" name="+o.getDefinitions().name+" opts="+Arrays.toString(o.getDefinitions().options));
      }
    }
  }
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    System.out.println("=== ROSES/MONASTERY ===");
    byId(new int[]{30804,30805,30806,30807,9185,9186,9187,9188},2995,3495,3060,3510,0);
    System.out.println("=== BUSH/CRATE ROAD ===");
    scan(2970,3420,3020,3460,0,"bush");
    scan(2970,3420,3020,3460,0,"search");
    System.out.println("=== TENT/ORACLE ===");
    byId(new int[]{31010,31011,31012,31032,31038},3005,3490,3030,3515,0);
    scan(3005,3490,3030,3515,0,"tent");
    System.out.println("=== MINE CHEST ===");
    byId(new int[]{30962,30963},3020,9840,3045,9860,0);
    System.out.println("=== LADDERS ===");
    byId(new int[]{30942,31002},2990,3440,3025,3460,0);
    byId(new int[]{30942,31002},2990,9840,3025,9860,0);
  }
}
