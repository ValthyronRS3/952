package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;
/** Pass-2 dev probe: find the Flash Powder Factory template (mixer/reagent/catalyst/charge machines) in the 950 map. */
public final class FlashFactoryScanProbe {
 public static void main(String[] args)throws Exception {
  System.setProperty("valthyron952.npcSpawns","false");System.setProperty("valthyron952.npcSpawns","false");Cache.initFlatReadOnly(Paths.get(args[0]));
  int x0=Integer.parseInt(args[1]),x1=Integer.parseInt(args[2]),y0=Integer.parseInt(args[3]),y1=Integer.parseInt(args[4]);
  Set<Integer> want=new HashSet<>();for(int i=64637;i<=64694;i++)want.add(i);want.add(122445);
  Map<Integer,Integer> regions=new TreeMap<>();
  for(int rx=x0;rx<=x1;rx++)for(int ry=y0;ry<=y1;ry++){
   int region=(rx<<8)|ry;Region reg;
   try{reg=World.getRegion(region,true);}catch(Throwable t){continue;}
   Collection<WorldObject> objs;try{objs=reg.getObjects().values();}catch(Throwable t){continue;}
   if(objs==null)continue;
   for(WorldObject o:objs){if(!want.contains(o.getId()))continue;regions.merge(region,1,Integer::sum);
    if(args.length>5)System.out.println("OBJ "+o.getId()+" "+o.getX()+","+o.getY()+","+o.getPlane()+" type="+o.getType()+" rot="+o.getRotation()+" "+o.getDefinitions().name+" "+Arrays.toString(o.getDefinitions().options));}
  }
  System.out.println("regions="+regions);
  System.exit(0);
 }
}
