import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
public class PouchCacheProbe {
 public static void main(String[] a)throws Exception {
  Cache.initFlatReadOnly(Paths.get(a[0]));
  for(int id:new int[]{5509,5510,5511,5512,5513,5514,5515,24204,24205,58451,32342,32347,32352,32357,39436,39437,63938}){
   ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   System.out.println(id+" "+d.getName()+" "+d.clientScriptData);
  }
 }
}
