package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ObjectDefinitions;import com.rs.game.Region;import com.rs.game.World;import com.rs.game.WorldObject;import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
public class BfPartsScan {
 public static void main(String[] a)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));
  for(int id=9098;id<=9125;id++){ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);System.out.println(id+" "+d.name+" "+Arrays.toString(d.options)+" transforms="+Arrays.toString(d.transforms)+" varbit="+d.configFileId+" varp="+d.configId);}
  Native950World.getInstance().execute(()->{
   Set<Integer> regions=new TreeSet<>();for(int x=1930;x<=1960;x++)for(int y=4950;y<=4975;y++)regions.add(((x>>6)<<8)|(y>>6));
   for(int region:regions){Region r=World.getRegion(region,true);List<WorldObject> objects=r.getAllObjects();if(objects==null)continue;
    for(WorldObject o:objects){if(o.getX()<1930||o.getX()>1960||o.getY()<4950||o.getY()>4975)continue;if(o.getId()>=9098&&o.getId()<=9125)System.out.println("map "+o.getId()+" at "+o.getX()+","+o.getY()+","+o.getPlane()+" type="+o.getType());}}
   return null;}).get(600,TimeUnit.SECONDS);System.exit(0);}
}
