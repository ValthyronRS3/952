import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;
public final class Native950FletchingMasterworkProbe {
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id=58112;id<=58156;id++) {
   ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   System.out.println("ITEM "+id+" "+d.name+" options="+Arrays.toString(d.inventoryOptions));
   for(int key:new int[]{2640,2641,2642,2645,2646,2647,2650,2651,2652,2653,2696,2697,2698,2699,2989,5446,7807,7808,7809,9122,9123,9124}) {
    int value=d.getCSOpcode(key,Integer.MIN_VALUE);if(value!=Integer.MIN_VALUE)System.out.print(key+"="+value+" ");
   }
   System.out.println();
   for(int key=2655;key<2685;key++){int value=d.getCSOpcode(key,Integer.MIN_VALUE);if(value!=Integer.MIN_VALUE)System.out.print(key+"="+value+" ");}
   System.out.println();
  }
 }
}
