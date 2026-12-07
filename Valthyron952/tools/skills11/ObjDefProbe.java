import com.rs.cache.Cache;import com.rs.cache.loaders.ObjectDefinitions;import java.nio.file.*;import java.util.*;
public class ObjDefProbe{public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
 for(int i=1;i<a.length;i++){ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(Integer.parseInt(a[i]));
  System.out.println(a[i]+" "+d.name+" opts="+Arrays.toString(d.options)+" varbit="+d.configFileId+" varp="+d.configId+" transforms="+Arrays.toString(d.transforms));}}}
