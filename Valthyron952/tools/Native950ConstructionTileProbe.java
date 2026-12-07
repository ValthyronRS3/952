package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import java.nio.file.*;
/** Walkability of the tiles around the Rimmington Construction site. Read-only. */
public final class Native950ConstructionTileProbe {
 public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
  Region r=World.getRegion(new WorldTile(2941,3229,0).getRegionId(),true);
  for(int i=0;i<200&&r.getLoadMapStage()!=2;i++)Thread.sleep(50);
  for(int y=3232;y>=3216;y--){StringBuilder b=new StringBuilder();b.append(y).append(' ');
   for(int x=2934;x<=2956;x++)b.append(World.canMoveNPC(new WorldTile(x,y,0),1)?'.':'#');
   System.out.println(b+"   (x 2934..2956)");}
  for(int[] t:new int[][]{{2941,3228},{2941,3227},{2942,3228},{2940,3229},{2943,3220},{2942,3221},{2942,3226}})
   System.out.println("tile "+t[0]+","+t[1]+" walkable="+World.canMoveNPC(new WorldTile(t[0],t[1],0),1));
  System.exit(0);}
}
