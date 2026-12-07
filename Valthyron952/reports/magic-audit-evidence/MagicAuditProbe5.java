import com.rs.cache.Cache;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;
/** Audit-only probe 5: obelisk spawn tiles (objects 2151 water, 2152 air, 2153 fire, 29415 earth) in the loaded map. */
public class MagicAuditProbe5 {
 public static void main(String[] args)throws Exception {
  System.setProperty("native950.spawns","false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Set<Integer> ids=new HashSet<>(Arrays.asList(2151,2152,2153,29415,74862));
  int[][] areas={{2500,3300,3200,3620},{2500,9400,3200,9990}};
  Set<Integer> visited=new HashSet<>();
  for(int[] area:areas)for(int x=area[0];x<=area[2];x+=64)for(int y=area[1];y<=area[3];y+=64)visited.add(((x>>6)<<8)|(y>>6));
  List<WorldObject> objects=new ArrayList<>();
  for(int region:visited){try{objects.addAll(World.getRegion(region,true).getObjects().values());}catch(Throwable t){System.out.println("region "+region+" failed: "+t);}}
  objects.sort(Comparator.comparingInt(WorldObject::getId).thenComparingInt(WorldObject::getX).thenComparingInt(WorldObject::getY));
  for(WorldObject o:objects)if(ids.contains(o.getId()))System.out.println("object "+o.getId()+" at "+o.getX()+","+o.getY()+","+o.getPlane()+" type="+o.getType()+" rot="+o.getRotation());
  System.out.println("regions scanned="+visited.size()+" objects="+objects.size());
 }
}
