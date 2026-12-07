package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import java.nio.file.*;import java.util.*;
/** Checks which Construction scenery is naturally present in the 950 map data around Rimmington, the Varrock lumber yard and Prifddinas. Read-only. */
public final class Native950ConstructionMapProbe {
 public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
  int[][] sites={{2941,3229,0,139147},{2942,3219,0,139148},{2939,3220,0,139146},{2953,3225,0,0},{3302,3492,0,0},{2172,3339,1,0},{3281,3550,0,125052}};
  Set<Integer> loaded=new HashSet<>();
  for(int[] s:sites){int region=((s[0]>>6)<<8)|(s[1]>>6);if(loaded.add(region)){Region r=World.getRegion(region,true);for(int i=0;i<200&&r.getLoadMapStage()!=2;i++)Thread.sleep(50);System.out.println("region "+region+" stage="+r.getLoadMapStage());}}
  for(int[] s:sites){WorldTile t=new WorldTile(s[0],s[1],s[2]);Region r=World.getRegion(t.getRegionId(),true);List<WorldObject> found=new ArrayList<>();for(int dx=-6;dx<=6;dx++)for(int dy=-6;dy<=6;dy++){WorldObject o=World.getObject(new WorldTile(s[0]+dx,s[1]+dy,s[2]));if(o!=null&&(s[3]==0||o.getId()==s[3]||(o.getDefinitions().name!=null&&(o.getDefinitions().name.toLowerCase().contains("sawmill")||o.getDefinitions().name.toLowerCase().contains("workbench")||o.getDefinitions().name.toLowerCase().contains("furniture")||o.getDefinitions().name.toLowerCase().contains("portal")))))found.add(o);}
   System.out.println("site "+s[0]+","+s[1]+","+s[2]+" want="+s[3]+":");for(WorldObject o:found)System.out.println("  "+o.getId()+" "+o.getDefinitions().name+" @"+o.getX()+","+o.getY()+","+o.getPlane()+" type="+o.getType()+" rot="+o.getRotation()+" opts="+Arrays.toString(o.getDefinitions().options));}
  System.exit(0);}
}
