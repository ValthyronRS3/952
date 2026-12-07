package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.Region;import com.rs.game.World;import com.rs.game.WorldObject;import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
/** SKILLS11 smithing: find Blast Furnace objects (9085-9143 family) in the loaded 950 map. */
public class BlastFurnaceScan {
 public static void main(String[] a)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));
  Set<Integer> want=new HashSet<>();for(int id=9080;id<=9145;id++)want.add(id);
  Native950World.getInstance().execute(()->{
   for(int rx=20;rx<=40;rx++)for(int ry=70;ry<=80;ry++){int region=(rx<<8)|ry;Region r=World.getRegion(region,true);List<WorldObject> objects=r.getAllObjects();if(objects==null)continue;
    for(WorldObject o:objects)if(want.contains(o.getId())||o.getDefinitions()!=null&&("Anvil".equals(o.getDefinitions().name)||"Furnace".equals(o.getDefinitions().name)||"Bank chest".equals(o.getDefinitions().name)))
     System.out.println(o.getId()+" '"+o.getDefinitions().name+"' "+Arrays.toString(o.getDefinitions().options)+" at "+o.getX()+","+o.getY()+","+o.getPlane()+" type="+o.getType()+" rot="+o.getRotation()+" size="+o.getDefinitions().sizeX+"x"+o.getDefinitions().sizeY);}
   return null;}).get(600,TimeUnit.SECONDS);System.exit(0);}
}
