package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import java.nio.file.Paths;
public class MotwlProbe5 {
  public static void main(String[]a)throws Exception{
    Cache.initFlatReadOnly(Paths.get(a[0]));
    // force load regions and dump masks
    int[][] pts={{2070,5803},{2094,5795},{2080,5790},{2075,5795},{1988,5705},{2040,5705},{2035,5710}};
    for(int[]p:pts){
      WorldTile t=new WorldTile(p[0],p[1],0);
      Region r=World.getRegion(t.getRegionId(),true);
      int mask=-1; try{ mask=r.getMask(0,p[0]&63,p[1]&63);}catch(Exception e){mask=-2;}
      System.out.println(p[0]+","+p[1]+" free="+World.isFloorFree(0,p[0],p[1],1)+" mask="+Integer.toHexString(mask)+" region="+t.getRegionId());
    }
    // list all free tiles near portal
    int free=0;
    for(int x=2065;x<=2100;x++)for(int y=5780;y<=5810;y++){
      World.getRegion(new WorldTile(x,y,0).getRegionId(),true);
      if(World.isFloorFree(0,x,y,1)){free++; if(free<=30) System.out.println("FREE "+x+","+y);}
    }
    System.out.println("totalFree="+free);
    // check room6 east of 2032 for free pattern and objects
    System.out.println("--- room near 2033-2047,5696-5716 ---");
    for(int y=5716;y>=5696;y--){StringBuilder sb=new StringBuilder();sb.append(y).append(" ");
      for(int x=2033;x<=2047;x++){sb.append(World.isFloorFree(0,x,y,1)?'.':'#');}
      System.out.println(sb);
    }
    // plane 1 near crevices
    System.out.println("--- plane1 1995-2035,5720-5730 ---");
    for(int y=5730;y>=5720;y--){StringBuilder sb=new StringBuilder();sb.append(y).append(" ");
      for(int x=1995;x<=2035;x++){World.getRegion(new WorldTile(x,y,1).getRegionId(),true);sb.append(World.isFloorFree(1,x,y,1)?'.':'#');}
      System.out.println(sb);
    }
  }
}
