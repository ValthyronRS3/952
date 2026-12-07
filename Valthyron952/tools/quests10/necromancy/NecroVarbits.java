import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;
/** QUESTS10 necromancy: varbit base varp and bit range. */
public class NecroVarbits { public static void main(String[] a) throws Exception { Cache.initFlatReadOnly(Paths.get(a[0]));
 for (String s : a[1].split(",")) { int id = Integer.parseInt(s); VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(id);
  System.out.println("varbit " + id + " base=" + d.baseVar + " bits " + d.startBit + "-" + d.endBit); } System.exit(0); } }
