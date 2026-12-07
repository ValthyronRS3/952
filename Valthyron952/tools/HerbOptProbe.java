import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.util.*;
public class HerbOptProbe {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    for (int id : new int[]{9774,9775,10649,34266,34267,31044,19890,25190,34923}) {
      ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
      System.out.println("ITEM " + id + " " + d.name + " inv=" + Arrays.toString(d.inventoryOptions) + " worn=" + Arrays.toString(d.getEquipmentOptions()) );
    }
    for (int id : new int[]{89770,89771,89772}) {
      ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
      System.out.println("OBJ " + id + " " + d.name + " " + Arrays.toString(d.options));
    }
  }
}
