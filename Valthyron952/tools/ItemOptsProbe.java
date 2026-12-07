import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;
public class ItemOptsProbe { public static void main(String[] a) throws Exception { Cache.initFlatReadOnly(Paths.get(a[0]));
 for (String s : a[1].split(",")) { int id=Integer.parseInt(s); ItemDefinitions d=ItemDefinitions.getItemDefinitions(id); System.out.println(id+" "+d.getName()+" "+Arrays.toString(d.inventoryOptions)+" stack="+d.isStackable()+" p59="+d.getCSOpcode(59)+" p1047="+d.getCSOpcode(1047)); } System.exit(0);} }
