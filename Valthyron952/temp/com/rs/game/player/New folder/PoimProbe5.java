package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ObjectDefinitions;import com.rs.game.*;import java.nio.file.Paths;import java.util.Arrays;
public class PoimProbe5 {
  static void look(int[] ids,int x1,int y1,int x2,int y2,int p){
    java.util.Set<Integer> w=new java.util.HashSet<>(); for(int i:ids)w.add(i);
    for(int x=x1;x<=x2;x++)for(int y=y1;y<=y2;y++){
      Region r=World.getRegion(new WorldTile(x,y,p).getRegionId(),true);
      for(int s=0;s<4;s++){WorldObject o=r.getObjectWithSlot(p,x&63,y&63,s);
        if(o!=null&&w.contains(o.getId())) System.out.println(o.getId()+" @"+x+","+y+","+p+" "+o.getDefinitions().name+" "+Arrays.toString(o.getDefinitions().options));}
    }
  }
  static void anyNamed(int x1,int y1,int x2,int y2,int p,String... names){
    for(int x=x1;x<=x2;x++)for(int y=y1;y<=y2;y++){
      Region r=World.getRegion(new WorldTile(x,y,p).getRegionId(),true);
      for(int s=0;s<4;s++){WorldObject o=r.getObjectWithSlot(p,x&63,y&63,s); if(o==null)continue;
        String n=o.getDefinitions().name; if(n==null)continue;
        for(String want:names) if(n.equalsIgnoreCase(want)||n.toLowerCase().contains(want.toLowerCase()))
          System.out.println(o.getId()+" @"+x+","+y+","+p+" "+n+" "+Arrays.toString(o.getDefinitions().options));}
    }
  }
  public static void main(String[]a)throws Exception{
    Cache.initFlatReadOnly(Paths.get(a[0]));
    int[] bush=new int[]{31014,31016,31017,31018,31019,31020,31021,31022,31023,31024,31025,30804,30805,30806,30807,31010,31011,31012,30963};
    System.out.println("=== exact id scan wide ===");
    look(bush,2970,3410,3040,3530,0);
    look(bush,3020,9835,3045,9860,0);
    System.out.println("=== named near road ===");
    anyNamed(2975,3415,3015,3465,0,"Bush","Wrecked","Tent","Dying","Roses");
    System.out.println("=== named mountain ===");
    anyNamed(3000,3485,3040,3535,0,"Bush","Wrecked","Tent","Dying","Roses","Oracle");
    System.out.println("=== named monastery ===");
    anyNamed(3040,3495,3060,3515,0,"Bush","Dying","Roses");
  }
}
