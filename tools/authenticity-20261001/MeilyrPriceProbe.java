import com.rs.cache.Cache;
import com.rs.game.player.client.Native950ShopPrices;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
public class MeilyrPriceProbe {
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{32665,229,15362,227,15363,48960,48961,233,221,15364,235,225,239})
   System.out.println(id+"\t"+ItemDefinitions.getItemDefinitions(id).getName()+"\t"+Native950ShopPrices.buy(id)+"\t"+Native950ShopPrices.sell(id));
  System.exit(0);
 }
}
