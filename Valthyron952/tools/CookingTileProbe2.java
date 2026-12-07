import com.rs.cache.Cache;
import com.rs.game.*;
import java.nio.file.Paths;
public class CookingTileProbe2 {
 public static void main(String[] args)throws Exception {
  System.setProperty("native950.spawns","false");Cache.initFlatReadOnly(Paths.get(args[0]));
  int cx=3269,cy=3185;
  World.getRegion(((cx>>6)<<8)|(cy>>6),true);
  for(int y=cy+3;y>=cy-3;y--){StringBuilder sb=new StringBuilder(y+" ");
   for(int x=cx-3;x<=cx+3;x++)sb.append(World.canMoveNPC(0,x,y,1)?'.':'#');
   System.out.println(sb);}
  System.out.println("   x="+(cx-3)+".."+(cx+3));
  System.exit(0);
 }
}
