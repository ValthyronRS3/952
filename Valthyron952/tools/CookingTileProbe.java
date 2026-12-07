import com.rs.cache.Cache;
import com.rs.game.*;
import java.nio.file.Paths;
public class CookingTileProbe {
 public static void main(String[] args)throws Exception {
  System.setProperty("native950.spawns","false");Cache.initFlatReadOnly(Paths.get(args[0]));
  int[][] tiles={{3226,3294},{3227,3294},{3225,3294},{3226,3295},{3226,3293},
                 {3269,3185},{3270,3185},{3268,3185},{3269,3186},{3269,3184},
                 {3212,3215},{3208,3215},{3211,3215},{3213,3215}};
  for(int[] t:tiles){
   World.getRegion(((t[0]>>6)<<8)|(t[1]>>6),true);
   WorldObject at=World.getObjectWithType(new WorldTile(t[0],t[1],0),10);
   System.out.println(t[0]+","+t[1]+" walk="+World.canMoveNPC(0,t[0],t[1],1)+" obj="+(at==null?"-":at.getId()+" "+at.getDefinitions().name));
  }
  System.exit(0);
 }
}
