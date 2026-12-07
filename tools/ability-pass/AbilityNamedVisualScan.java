import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import java.nio.file.*;
import java.util.*;
public class AbilityNamedVisualScan {
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id=0;id<60000;id++){
   GeneralRequirementMap m=GeneralRequirementMap.getMap(id);if(m.getValues()==null)continue;
   boolean match=false;for(Object v:m.getValues().values())if(v instanceof String){String n=((String)v).toLowerCase(Locale.ROOT);if(n.equals("berserk")||n.contains("death's swiftness")||n.equals("frost surge")||n.equals("surge")||n.equals("escape")||n.equals("dive")||n.equals("bladed dive")){match=true;break;}}
   if(match)System.out.println(id+"\t"+new TreeMap<>(m.getValues()));
  }
  System.exit(0);
 }
}
