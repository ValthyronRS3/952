package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ObjectDefinitions;import com.rs.game.*;import java.nio.file.*;import java.util.*;
/** SKILLS11 construction: resolves the wiki's Construction Contracts hotspot tiles to the 950 map's "... space" multilocs. Read-only. */
public final class ConstructionContractSpotProbe {
 public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
  List<String> lines=Files.readAllLines(Paths.get(a[1]));
  Set<Integer> used=new HashSet<>();
  for(String l:lines){String[] f=l.split("\t");String who=f[0];int plane=Integer.parseInt(f[1]);String title=f[2];int x=Integer.parseInt(f[3]),y=Integer.parseInt(f[4]);
   WorldObject best=null;int bd=99;
   for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++){int tx=x+dx,ty=y+dy;Region r=World.getRegion(new WorldTile(tx,ty,plane).getRegionId(),true);for(int i=0;i<200&&r.getLoadMapStage()!=2;i++)Thread.sleep(50);
    for(WorldObject o:r.getAllObjects()){if(o.getX()!=tx||o.getY()!=ty||o.getPlane()!=plane)continue;ObjectDefinitions d=o.getDefinitions();if(d.transforms==null)continue;
     boolean space=false;for(int t:d.transforms)if(t>0){String n=ObjectDefinitions.getObjectDefinitions(t).name;if(n!=null&&n.endsWith(" space"))space=true;}
     int dist=Math.abs(dx)+Math.abs(dy);if(space&&dist<bd){bd=dist;best=o;}}}
   if(best==null){System.out.println("MISS\t"+l);continue;}
   ObjectDefinitions d=best.getDefinitions();StringBuilder sb=new StringBuilder();for(int t:d.transforms){sb.append(t);if(t>0)sb.append('(').append(ObjectDefinitions.getObjectDefinitions(t).name).append(')');sb.append(' ');}
   System.out.println((used.add(best.getId())?"OK":"DUP")+"\t"+who+"\t"+plane+"\t"+title+"\t"+best.getId()+"\t"+best.getX()+","+best.getY()+"\tvarbit="+d.configFileId+"\t"+sb+"\topts="+Arrays.toString(ObjectDefinitions.getObjectDefinitions(d.transforms[1]).options));}
  System.exit(0);}
}
