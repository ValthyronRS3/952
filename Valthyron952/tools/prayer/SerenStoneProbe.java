import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;

/** SKILLS11 prayer: find the Corrupted Seren Stone family in the Hefin cathedral and print its options. */
public class SerenStoneProbe {
 public static void main(String[] a) throws Exception {
  System.setProperty("native950.spawns","false"); Cache.initFlatReadOnly(Paths.get(a[0]));
  for (int id : new int[]{94048, 140074, 140075, 94103, 94104}) {
   ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
   System.out.println("DEF " + id + " " + d.name + " size " + d.sizeX + "x" + d.sizeY + " opts " + Arrays.toString(d.options)
     + " transforms " + Arrays.toString(d.transforms) + " varbit " + d.configFileId + " varp " + d.configId);
  }
  Set<Integer> regions = new LinkedHashSet<>();
  for (int x = 2100; x <= 2300; x += 32) for (int y = 3300; y <= 3500; y += 32) regions.add(((x >> 6) << 8) | (y >> 6));
  for (int region : regions) {
   try {
    for (WorldObject o : World.getRegion(region, true).getObjects().values()) {
     ObjectDefinitions d = o.getDefinitions();
     if (d.name != null && d.name.toLowerCase().contains("seren stone") || o.getId() == 94048)
      System.out.println("OBJ " + o.getId() + " " + d.name + " @" + o.getX() + "," + o.getY() + "," + o.getPlane() + " type " + o.getType() + " rot " + o.getRotation() + " opts " + Arrays.toString(d.options));
    }
   } catch (Throwable t) { System.out.println("region " + region + " failed " + t); }
  }
 }
}
