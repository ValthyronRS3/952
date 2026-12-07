import com.rs.cache.Cache;
import com.rs.game.player.client.Native950Production;
import com.rs.game.item.Item;
import java.nio.file.Paths;
public class CookingRecipeProbe {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    int n=0;
    for(Native950Production.Recipe r:Native950Production.recipes()){
      if(!r.label.startsWith("Prepare: "))continue;
      StringBuilder in=new StringBuilder();for(Item i:r.consumed())in.append(i.getAmount()).append('x').append(i.getId()).append(' ');
      StringBuilder out=new StringBuilder();for(Item i:r.produced())out.append(i.getAmount()).append('x').append(i.getId()).append(' ');
      StringBuilder t=new StringBuilder();for(int x:r.tools())t.append(x).append(' ');
      System.out.println((Native950Production.verified(r)?"OK  ":"UNPINNED ")+r.label+" lvl="+r.level+" xp="+r.xp+" in=["+in.toString().trim()+"] out=["+out.toString().trim()+"] tools=["+t.toString().trim()+"]");
      n++;
    }
    System.out.println("prepare rows="+n);
  }
}
