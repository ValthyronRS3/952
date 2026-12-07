package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;
/** Pass-2 dev probe: ASCII floor map of the Flash Powder Factory (plane 1) and the Rogues' Den around Brian O'Richard. */
public final class FlashFactoryMapProbe {
 public static void main(String[] a)throws Exception{
  System.setProperty("valthyron952.npcSpawns","false");System.setProperty("valthyron952.npcSpawns","false");Cache.initFlatReadOnly(Paths.get(a[0]));
  int plane=Integer.parseInt(a[1]),x0=Integer.parseInt(a[2]),x1=Integer.parseInt(a[3]),y0=Integer.parseInt(a[4]),y1=Integer.parseInt(a[5]);
  for(int rx=x0>>6;rx<=x1>>6;rx++)for(int ry=y0>>6;ry<=y1>>6;ry++)World.getRegion((rx<<8)|ry,true);
  Map<String,String> marks=new HashMap<>();
  for(int rx=x0>>6;rx<=x1>>6;rx++)for(int ry=y0>>6;ry<=y1>>6;ry++)for(WorldObject o:World.getRegion((rx<<8)|ry,true).getObjects().values()){
   if(o.getPlane()!=plane)continue;String n=o.getDefinitions().name;if(n==null||n.equals("null"))continue;
   String opt=o.getDefinitions().options==null?null:o.getDefinitions().options[0];if(opt==null)continue;
   marks.put(o.getX()+","+o.getY(),n.substring(0,1));
   if(a.length>6)System.out.println("O "+o.getId()+" "+n+" "+o.getX()+","+o.getY()+" t="+o.getType()+" r="+o.getRotation()+" "+opt);}
  for(int y=y1;y>=y0;y--){StringBuilder b=new StringBuilder(String.format("%4d ",y));for(int x=x0;x<=x1;x++){String m=marks.get(x+","+y);b.append(m!=null?m:World.isFloorFree(plane,x,y)?".":"#");}System.out.println(b);}
  System.exit(0);
 }
}
