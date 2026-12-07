package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.*;
public class PoimProbe3 {
  static void objs(int[] ids,int x1,int y1,int x2,int y2,int p){
    Set<Integer> w=new HashSet<>(); for(int i:ids) w.add(i);
    for(int x=x1;x<=x2;x++) for(int y=y1;y<=y2;y++){
      Region r=World.getRegion(new WorldTile(x,y,p).getRegionId(), true);
      for(int slot=0;slot<4;slot++){
        WorldObject o=r.getObjectWithSlot(p,x&63,y&63,slot);
        if(o!=null&&w.contains(o.getId())) System.out.println(o.getId()+" @"+x+","+y+","+p+" "+o.getDefinitions().name);
      }
    }
  }
  static void bushDefs(){
    for(int id=31018;id<=31022;id++){
      ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
      System.out.println(id+" "+d.name+" vb="+d.configFileId+" vp="+d.configId+" tr="+Arrays.toString(d.transforms));
    }
    for(int id=30804;id<=30807;id++){
      ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
      System.out.println(id+" "+d.name+" vb="+d.configFileId+" vp="+d.configId);
    }
    ObjectDefinitions t=ObjectDefinitions.getObjectDefinitions(31012);
    System.out.println("31012 vb="+t.configFileId+" tr0="+t.transforms[0]+" tr9="+t.transforms[9]);
  }
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    bushDefs();
    System.out.println("--- monastery garden ---");
    objs(new int[]{30804,30805,30806,30807,9185,9186,9187,9188},3040,3495,3065,3515,0);
    System.out.println("--- ice mountain npc scan ---");
    for(int x=2995;x<=3035;x+=1) for(int y=3485;y<=3520;y+=1){
      // skip - no npc reader in this probe
    }
    System.out.println("--- tent spot ---");
    objs(new int[]{31010,31011,31012},2995,3450,3005,3460,0);
    objs(new int[]{30962,30963},3025,9845,3040,9855,0);
  }
}