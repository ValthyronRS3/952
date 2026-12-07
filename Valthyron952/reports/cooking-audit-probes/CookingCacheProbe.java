import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.*;
import java.util.*;
public class CookingCacheProbe {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    int max=63740;
    System.out.println("== ITEMS with production category 16 (2640) or output category 16 (2696) ==");
    for(int id=0;id<=max;id++){
      ItemDefinitions d;
      try{ d=ItemDefinitions.getItemDefinitions(id);}catch(Throwable t){continue;}
      if(d==null||!d.loaded||d.clientScriptData==null)continue;
      int cat=d.getCSOpcode(2640,0),ocat=d.getCSOpcode(2696,0);
      if(cat!=16&&ocat!=16)continue;
      StringBuilder sb=new StringBuilder();
      for(int p=2640;p<2700;p++){int v=d.getCSOpcode(p,0);if(v!=0)sb.append(p).append('=').append(v).append(' ');}
      int out=d.getCSOpcode(2989,0);if(out!=0)sb.append("2989=").append(out).append(' ');
      System.out.println(id+"\t"+d.name+"\t"+Arrays.toString(d.inventoryOptions)+"\tstack="+d.isStackable()+"\t"+sb);
      for(int i=0;i<10;i++){int s=d.getCSOpcode(2675+i,0);if(s>0){RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(s);StringBuilder alt=new StringBuilder();for(int n=0;n<10;n++){int in=m.getIntValue(2655+n),am=m.getIntValue(2665+n);if(in>0&&in<65535)alt.append(in).append('x').append(am).append(' ');}System.out.println("   struct "+s+": "+alt);}}
    }
    System.out.println("== OBJECTS ==");
    String[] names={"range","cooking range","fire","stove","dairy churn","spit roast","iron spit","cooking pot","bonfire","portable range","cooking station","clay oven","oven","churn","campfire","sulphur vent","fire pit"};
    Set<String> want=new HashSet<>(Arrays.asList(names));
    for(int id=0;id<140261;id++){
      ObjectDefinitions d;try{d=ObjectDefinitions.getObjectDefinitions(id);}catch(Throwable t){continue;}
      if(d==null||!d.loaded||d.name==null)continue;
      String n=d.name.toLowerCase(Locale.ROOT);
      boolean hasCook=false;if(d.options!=null)for(String o:d.options)if(o!=null&&o.toLowerCase(Locale.ROOT).startsWith("cook"))hasCook=true;
      if(!want.contains(n)&&!hasCook&&id!=11363)continue;
      System.out.println(id+"	"+d.name+"	"+Arrays.toString(d.options)+"	size="+d.sizeX+"x"+d.sizeY+"	transforms="+(d.transforms!=null));
    }
  }
}
