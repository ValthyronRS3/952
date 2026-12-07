import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.client.Native950World;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Read-only: does the City of Um troll cave (wiki: Trollgrav entrance 1132,1707,1; cave opening SE of the bank) exist in the 950 static map? */
public final class NecromancyCaveProbe {
 public static void main(String[] a)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(a[0]));
  Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);
 }
 static void run(){
  int[][] anchors={{1132,1707,1},{1160,1790,1},{1100,1720,1},{1160,1720,1},{1132,1760,1},{1190,1740,1},{1165,1800,1},{1200,1800,1},{1100,1660,1},{1160,1660,1},{1220,1720,1}};
  Set<Integer> seen=new HashSet<>();
  for(int[] t:anchors){
   int regionId=new WorldTile(t[0],t[1],t[2]).getRegionId();if(!seen.add(regionId))continue;
   Collection<WorldObject> objects=World.getRegion(regionId,true).getObjects().values();
   System.out.println("REGION "+regionId+" ("+(regionId>>8)+","+(regionId&255)+") objects="+objects.size());
   List<String> rows=new ArrayList<>();
   for(WorldObject o:objects){
    int id=o.getId();String name=o.getDefinitions().name;
    if((id>=126997&&id<=126999)||(name!=null&&(name.toLowerCase().contains("cave")||name.toLowerCase().contains("trollgrav")||name.toLowerCase().contains("wall")&&id>126000&&id<128000)))
     rows.add("  OBJ "+id+" '"+name+"' ops="+Arrays.toString(o.getDefinitions().options)+" type="+o.getType()+" rot="+o.getRotation()+" at "+o.getX()+","+o.getY()+","+o.getPlane());
   }
   Collections.sort(rows);for(String r:rows)System.out.println(r);
  }
 }
}
