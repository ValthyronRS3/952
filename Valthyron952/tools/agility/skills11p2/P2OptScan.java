import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.*;
import java.util.*;

/** SKILLS11P2 agility: object definitions whose agility-looking verb sits at option 2..5 (non-first option). */
public class P2OptScan {
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));
  String re="(?i)(squeeze.*|climb.*|jump.*|cross|balance.*|grapple|swing.*|vault|slide.*|walk-across|run-across|leap.*|scale|shimmy.*)";
  for(int id=0;id<142000;id++){ObjectDefinitions d;try{d=ObjectDefinitions.getObjectDefinitions(id);}catch(Throwable t){continue;}
   if(d==null||d.options==null)continue;
   for(int i=1;i<d.options.length;i++)if(d.options[i]!=null&&d.options[i].matches(re)&&d.options[0]!=null&&!d.options[0].matches(re)){System.out.println(id+"\t"+d.name+"\t"+Arrays.toString(d.options));break;}}
  System.exit(0);
 }
}
