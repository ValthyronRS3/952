import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import java.nio.file.*;import java.util.*;
public final class MwProbe{public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
 List<Integer> ids=new ArrayList<>();for(int i=1;i<a.length;i++){if(a[i].contains("-")){String[] p=a[i].split("-");for(int x=Integer.parseInt(p[0]);x<=Integer.parseInt(p[1]);x++)ids.add(x);}else ids.add(Integer.parseInt(a[i]));}
 for(int id:ids){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);if(d==null||!d.loaded)continue;if(d.certTemplateId>=0)continue;
  TreeMap<Integer,Object> m=d.clientScriptData==null?new TreeMap<>():new TreeMap<>(d.clientScriptData);
  StringBuilder s=new StringBuilder();for(Map.Entry<Integer,Object> e:m.entrySet())if(e.getKey()>=2600&&e.getKey()<2720||e.getKey()>=7760&&e.getKey()<7820)s.append(e.getKey()).append('=').append(e.getValue()).append(' ');
  System.out.println(id+" "+d.name+" | "+s+" | ops="+Arrays.toString(d.inventoryOptions));}
}}
