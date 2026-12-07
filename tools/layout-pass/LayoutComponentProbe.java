import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import java.nio.file.Paths;
import java.lang.reflect.Field;
import java.util.Arrays;
public final class LayoutComponentProbe {
 public static void main(String[] args) throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int c:new int[]{0,36,41,42,43,45,48,49}) {
   IComponentDefinitions d=IComponentDefinitions.getInterface(1475)[c];
   System.out.println("COMPONENT 1475:"+c+" type="+d.type+" incomplete="+d.decodeIncomplete+" mask="+d.activeProperties.settings);
   for(Field f:d.getClass().getFields()) if(f.getName().endsWith("Hook")||f.getName().equals("additionalHooks")||f.getName().equals("ops")) {
    Object v=f.get(d);if(v instanceof Object[])System.out.println(f.getName()+" "+Arrays.deepToString((Object[])v));
   }
  }
 }
}
