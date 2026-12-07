package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import java.nio.file.Paths;
public class MotwlProbe4 {
  public static void main(String[]a)throws Exception{
    Cache.initFlatReadOnly(Paths.get(a[0]));
    // dump unique interactive + yeti area
    int[] ids={41664,41673,41674,41676,41677,41679,41680,41683,41685};
    for(int x=1980;x<=2050;x++)for(int y=5690;y<=5740;y++)for(int p=0;p<2;p++){
      Region r=World.getRegion(new WorldTile(x,y,p).getRegionId(),true);
      for(int s=0;s<4;s++){WorldObject o=r.getObjectWithSlot(p,x&63,y&63,s); if(o==null)continue;
        for(int id:ids) if(o.getId()==id) System.out.println("FOUND "+id+" @"+x+","+y+","+p+" type="+o.getType()+" rot="+o.getRotation());
      }
    }
    // floor free grid for room near 1986-1998,5703-5716
    System.out.println("--- floor free room1 sample ---");
    for(int y=5716;y>=5700;y--){ StringBuilder sb=new StringBuilder(); sb.append(y).append(" ");
      for(int x=1985;x<=1999;x++){ boolean free=World.isFloorFree(0,x,y,1); sb.append(free?'.':'#'); }
      System.out.println(sb);
    }
    System.out.println("--- overworld path south of portal ---");
    for(int y=5805;y>=5785;y--){ StringBuilder sb=new StringBuilder(); sb.append(y).append(" ");
      for(int x=2068;x<=2096;x++){ boolean free=World.isFloorFree(0,x,y,1); sb.append(free?'.':'#'); }
      System.out.println(sb);
    }
    // check if stones/pipe/block are in any region at all with wider scan
    System.out.println("--- wider scan planes 0-3 for missing ---");
    for(int x=1970;x<=2060;x++)for(int y=5680;y<=5750;y++)for(int p=0;p<4;p++){
      Region r=World.getRegion(new WorldTile(x,y,p).getRegionId(),true);
      for(int s=0;s<4;s++){WorldObject o=r.getObjectWithSlot(p,x&63,y&63,s); if(o==null)continue;
        int id=o.getId();
        if(id==41664||id==41673||id==41674||id==41676||id==41677||id==41679||id==41683||id==41685)
          System.out.println("WIDE "+id+" @"+x+","+y+","+p);
      }
    }
  }
}
