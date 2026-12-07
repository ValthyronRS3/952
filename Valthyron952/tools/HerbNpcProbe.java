import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;
public class HerbNpcProbe {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    for (int id : new int[]{6524,19919,21506,3037,3404,31293,31294,31383,26135}) {
      NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
      System.out.println("NPC " + id + " " + d.name + " " + Arrays.toString(d.menuOptions));
    }
    for (int id : new int[]{25485,25509,49115,48626,11429,11431,20003,20006,20007,20023,32753,14901}) {
      ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
      System.out.println("ITEM " + id + " " + d.name + " " + Arrays.toString(d.inventoryOptions) + " cert=" + d.certId);
    }
  }
}
