import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
public class Native950FletchingKnifeProbe{
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));
  for(int id:new int[]{32635,32636,32208}){
   ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   System.out.println(id+" "+d.name+" inv="+java.util.Arrays.toString(d.inventoryOptions)+" worn="+java.util.Arrays.toString(d.getEquipmentOptions()));
   for(int p=3380;p<3391;p++)System.out.println(p+"="+d.getCSOpcode(p,-1));
  }
 }
}