package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ObjectDefinitions;import com.rs.game.*;import java.nio.file.Paths;import java.util.Arrays;
public class PoimProbe6 {
  static void dump(int id){ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);System.out.println(id+" name="+d.name+" opts="+Arrays.toString(d.options)+" vb="+d.configFileId+" tr="+(d.transforms==null?"null":Arrays.toString(d.transforms)));}
  static void area(int x1,int y1,int x2,int y2,int p){
    for(int x=x1;x<=x2;x++)for(int y=y1;y<=y2;y++){
      Region r=World.getRegion(new WorldTile(x,y,p).getRegionId(),true);
      for(int s=0;s<4;s++){WorldObject o=r.getObjectWithSlot(p,x&63,y&63,s); if(o==null)continue;
        ObjectDefinitions d=o.getDefinitions(); if(d==null||d.name==null||d.name.equals("null")) continue;
        String n=d.name.toLowerCase();
        if(n.contains("tent")||n.contains("remain")||n.contains("wreck")||n.contains("dying")||n.contains("rose")
          ||(d.options!=null&&java.util.Arrays.asList(d.options).contains("Take"))
          ||(d.options!=null&&java.util.Arrays.asList(d.options).contains("Water")))
          System.out.println(o.getId()+" @"+x+","+y+","+p+" "+d.name+" "+Arrays.toString(d.options)+" vb="+d.configFileId);
      }
    }
  }
  public static void main(String[]a)throws Exception{
    Cache.initFlatReadOnly(Paths.get(a[0]));
    for(int id=31008;id<=31040;id++) dump(id);
    System.out.println("--- oracle camp ---");
    area(3008,3490,3025,3510,0);
    System.out.println("--- black knights south ---");
    area(3010,3505,3040,3530,0);
    System.out.println("--- power station ---");
    area(2990,3445,3010,3460,0);
    System.out.println("--- monastery west garden ---");
    area(3040,3498,3055,3512,0);
  }
}
