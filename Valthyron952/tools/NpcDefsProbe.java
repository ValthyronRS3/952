import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;
/** SKILLS11P2 divination: prints NPC names and menu options for the ids given. */
public class NpcDefsProbe { public static void main(String[] a) throws Exception { Cache.initFlatReadOnly(Paths.get(a[0]));
 for (String s : a[1].split(",")) { int id=Integer.parseInt(s); NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id); System.out.println(id+" "+d.getName()+" "+Arrays.toString(d.menuOptions)); } System.exit(0);} }
