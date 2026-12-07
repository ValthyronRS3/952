package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ObjectDefinitions;import com.rs.game.*;import java.nio.file.Paths;import java.util.Arrays;
public class PoimProbe7 {
  static void look(int[] ids,int x1,int y1,int x2,int y2,int p){
    java.util.Set<Integer> w=new java.util.HashSet<>(); for(int i:ids)w.add(i);
    for(int x=x1;x<=x2;x++)for(int y=y1;y<=y2;y++){
      Region r=World.getRegion(new WorldTile(x,y,p).getRegionId(),true);
      for(int s=0;s<4;s++){WorldObject o=r.getObjectWithSlot(p,x&63,y&63,s);
        if(o!=null&&w.contains(o.getId())){
          ObjectDefinitions d=o.getDefinitions();
          System.out.println(o.getId()+" @"+x+","+y+","+p+" name="+d.name+" vb="+d.configFileId+" opts="+Arrays.toString(d.options)+" type="+o.getType()+" rot="+o.getRotation());
        }}
    }
  }
  static String shortTr(int[] t){StringBuilder sb=new StringBuilder("["); for(int i=0;i<t.length;i++){if(t[i]!=-1) sb.append(i).append("=").append(t[i]).append(" ");} return sb.append("]").toString();}
  static void dump(int id){ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);System.out.println(id+" name="+d.name+" opts="+Arrays.toString(d.options)+" vb="+d.configFileId+" tr="+(d.transforms==null?"null":shortTr(d.transforms)));}
  public static void main(String[]a)throws Exception{
    Cache.initFlatReadOnly(Paths.get(a[0]));
    for(int id:new int[]{30799,30800,30801,30802,30803,30804,30805,30806,30807,30808,30809,30810,30811,31015,31029,31031,31032}) dump(id);
    System.out.println("=== place multilocs ===");
    int[] ids=new int[]{31031,31032,31033,31034,31035,31036,31037,31038,31039,31040,31028,31012,30804,30805,114684};
    look(ids,2970,3410,3065,3535,0);
    look(ids,2980,9830,3050,9870,0);
  }
}
