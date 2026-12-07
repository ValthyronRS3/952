package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ObjectDefinitions;import com.rs.game.Region;import com.rs.game.World;import com.rs.game.WorldObject;import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
/** SKILLS11P2 smithing: Artisans' Workshop objects (pipes 113228-113257, anvils, forges, furnaces) in the 950 map. */
public class WorkshopScan {
 public static void main(String[] a)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));
  for(int id:new int[]{113228,113233,113238,113243,113248,113253}){ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);System.out.println(id+" transforms="+Arrays.toString(d.transforms)+" varbit="+d.configFileId+" varp="+d.configId+" name="+d.name);}
  for(int id=113229;id<=113232;id++){ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);System.out.println(id+" "+d.name+" "+Arrays.toString(d.options));}
  Native950World.getInstance().execute(()->{
   for(int x=3030;x<=3070;x+=8)for(int y=3325;y<=3355;y+=8){}
   Set<Integer> regions=new TreeSet<>();for(int x=3030;x<=3070;x++)for(int y=3325;y<=3355;y++)regions.add(((x>>6)<<8)|(y>>6));
   for(int region:regions){Region r=World.getRegion(region,true);List<WorldObject> objects=r.getAllObjects();if(objects==null)continue;
    for(WorldObject o:objects){if(o.getX()<3030||o.getX()>3070||o.getY()<3325||o.getY()>3355)continue;ObjectDefinitions d=o.getDefinitions();String n=d==null?null:d.name;
     if(o.getId()>=113228&&o.getId()<=113262||n!=null&&(n.contains("Anvil")||n.contains("Forge")||n.contains("Furnace")||n.contains("Bank")||n.contains("Trough")||n.contains("pipe")||n.contains("Pipe")))
      System.out.println(o.getId()+" '"+n+"' "+Arrays.toString(d.options)+" at "+o.getX()+","+o.getY()+","+o.getPlane()+" type="+o.getType()+" rot="+o.getRotation());}}
   return null;}).get(600,TimeUnit.SECONDS);System.exit(0);}
}
