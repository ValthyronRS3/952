import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;
/** SKILLS11P2 divination: prints object definitions (name, options, multiloc varbit/children) for the ids given. */
public class ObjectDefsProbe { public static void main(String[] a) throws Exception { Cache.initFlatReadOnly(Paths.get(a[0]));
 for (String s : a[1].split(",")) { int id=Integer.parseInt(s); ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
  StringBuilder b=new StringBuilder(); if(d.transforms!=null) for(int t:d.transforms){ if(t<0){b.append("-1 ");continue;} ObjectDefinitions c=ObjectDefinitions.getObjectDefinitions(t); b.append(t+":"+c.name+Arrays.toString(c.options)+" "); }
  System.out.println(id+" "+d.name+" "+Arrays.toString(d.options)+" vb="+d.configFileId+" cfg="+d.configId+" ["+b+"]"); } System.exit(0);} }
