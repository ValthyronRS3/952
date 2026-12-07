import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;

/** SKILLS11P2 prayer: the Fort Forinthry chapel altar/burner multilocs and their scene placement. */
public class FortChapelProbe {
 public static void main(String[] a) throws Exception {
  System.setProperty("native950.spawns","false"); Cache.initFlatReadOnly(Paths.get(a[0]));
  int[] ids = {112123, 124874, 124893, 124844, 114831, 112124, 112125, 112126, 112127, 112128, 125889, 128562, 131053,
      112129, 112130, 112131, 112132, 112133, 112134, 112135, 131054};
  for (int id : ids) {
   ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
   System.out.println("DEF " + id + " " + d.name + " size " + d.sizeX + "x" + d.sizeY + " opts " + Arrays.toString(d.options)
     + " transforms " + Arrays.toString(d.transforms) + " varbit " + d.configFileId + " varp " + d.configId);
  }
  Set<Integer> regions = new LinkedHashSet<>();
  for (int x = 3300; x <= 3360; x += 32) for (int y = 3540; y <= 3590; y += 32) regions.add(((x >> 6) << 8) | (y >> 6));
  for (int region : regions) {
   try {
    for (WorldObject o : World.getRegion(region, true).getObjects().values()) {
     if (o.getX() < 3318 || o.getX() > 3338 || o.getY() < 3554 || o.getY() > 3568) continue;
     ObjectDefinitions d = o.getDefinitions();
     if (d.transforms != null || (d.name != null && (d.name.contains("Altar") || d.name.contains("Burner"))))
      System.out.println("OBJ " + o.getId() + " " + d.name + " @" + o.getX() + "," + o.getY() + "," + o.getPlane() + " type " + o.getType() + " rot " + o.getRotation() + " size " + d.sizeX + "x" + d.sizeY + " tr " + Arrays.toString(d.transforms) + " vb " + d.configFileId + " opts " + Arrays.toString(d.options));
    }
   } catch (Throwable t) { System.out.println("region " + region + " failed " + t); }
  }
 }
}
