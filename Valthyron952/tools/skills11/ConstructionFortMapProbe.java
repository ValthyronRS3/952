package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ObjectDefinitions;import com.rs.game.*;import java.nio.file.*;import java.util.*;
/** SKILLS11 construction: dumps every placed object in the Fort Forinthry regions with multiloc data. Read-only. */
public final class ConstructionFortMapProbe {
 public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
  int x0=Integer.parseInt(a[1]),y0=Integer.parseInt(a[2]),x1=Integer.parseInt(a[3]),y1=Integer.parseInt(a[4]);
  Set<Integer> regs=new TreeSet<>();for(int x=x0;x<=x1;x+=8)for(int y=y0;y<=y1;y+=8)regs.add(((x>>6)<<8)|(y>>6));
  for(int id:regs){Region r=World.getRegion(id,true);for(int i=0;i<200&&r.getLoadMapStage()!=2;i++)Thread.sleep(50);
   for(WorldObject o:r.getAllObjects()){if(o.getX()<x0||o.getX()>x1||o.getY()<y0||o.getY()>y1)continue;ObjectDefinitions d=o.getDefinitions();
    boolean multi=d.transforms!=null;String n=d.name;if(!multi&&(n==null||n.equals("null")))continue;
    StringBuilder sb=new StringBuilder();sb.append(o.getId()).append('\t').append(n).append('\t').append(o.getX()).append(',').append(o.getY()).append(',').append(o.getPlane()).append("\tt=").append(o.getType()).append(" r=").append(o.getRotation());
    if(multi){sb.append("\tvarbit=").append(d.configFileId).append(" varp=").append(d.configId).append(" ->");for(int t:d.transforms){sb.append(' ').append(t);if(t>0){ObjectDefinitions td=ObjectDefinitions.getObjectDefinitions(t);sb.append('(').append(td.name).append(')');}}}
    else sb.append("\topts=").append(Arrays.toString(d.options));
    System.out.println(sb);}}
  System.exit(0);}
}
