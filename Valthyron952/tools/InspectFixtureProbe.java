import com.rs.cache.Cache;
import com.rs.game.player.client.ui.Native950CacheReader;
import java.nio.file.Paths;
public class InspectFixtureProbe {
 public static void main(String[] args) throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950CacheReader c=new Native950CacheReader.Flat();
  for(int id:new int[]{1560,1558,1831,1557,1559,1892})
   System.out.println("cache.interfaceCounts.put("+id+", "+c.fileCount(3,id)+");");
  int s=c.enumInt(7716,1024);
  System.out.println("cache.slot(1024, "+s+", "+(c.structInt(s,3505)&65535)+", "+(c.structInt(s,3503)&65535)+");");
  for(int i=1;i<args.length;i++){
   int id=Integer.parseInt(args[i]);int[] v=c.varbit(id);
   System.out.println("cache.varbits.put("+id+", new int[]{"+v[0]+", "+v[1]+", "+v[2]+"});");
  }
 }
}
