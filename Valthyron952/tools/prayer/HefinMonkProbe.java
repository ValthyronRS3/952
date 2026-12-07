import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;

/** SKILLS11P2 prayer: Hefin monk definitions (menu options, transforms). */
public class HefinMonkProbe {
 public static void main(String[] a) throws Exception {
  System.setProperty("native950.spawns","false"); Cache.initFlatReadOnly(Paths.get(a[0]));
  for (int id : new int[]{20270, 20271, 21545, 21546}) {
   NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
   System.out.println(id + " " + d.name + " opts " + Arrays.toString(d.menuOptions) + " tr " + Arrays.toString(d.transformTo));
  }
 }
}
