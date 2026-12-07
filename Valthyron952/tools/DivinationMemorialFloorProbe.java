import com.rs.cache.Cache;
import com.rs.game.*;
import java.nio.file.Paths;
/** SKILLS11P2 divination: floor map around the Memorial fountain, Orla and the echo plinth pins. */
public class DivinationMemorialFloorProbe {
 public static void main(String[] args)throws Exception {
  System.setProperty("valthyron952.npcSpawns","false");System.setProperty("valthyron952.npcSpawns","false");Cache.initFlatReadOnly(Paths.get(args[0]));
  World.getRegion((35<<8)|55,true);
  for(int y=3568;y>=3538;y--){StringBuilder b=new StringBuilder(y+" ");for(int x=2255;x<=2295;x++)b.append(World.isFloorFree(0,x,y)?'.':'#');System.out.println(b);}
  System.out.println("x from 2255");
  System.exit(0);
 }
}
