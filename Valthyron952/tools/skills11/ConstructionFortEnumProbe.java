package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import java.nio.file.*;import java.util.*;
/** SKILLS11 construction: finds enums whose values/keys mention the given ints. Read-only. */
public final class ConstructionFortEnumProbe {
 public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
  Set<Long> want=new HashSet<>();for(int i=1;i<a.length;i++)want.add(Long.parseLong(a[i]));
  for(int id=0;id<40000;id++){ClientScriptMap m;try{m=ClientScriptMap.getMap(id);}catch(Throwable t){continue;}if(m==null||m.getValues()==null)continue;
   for(Map.Entry<Long,Object> e:m.getValues().entrySet()){Object v=e.getValue();boolean hit=want.contains(e.getKey())||(v instanceof Number&&want.contains(((Number)v).longValue()));
    if(hit){System.out.println("enum "+id+" size="+m.getSize()+" kt="+m.keyType+" vt="+m.valueType+" : "+new TreeMap<>(m.getValues()));break;}}}
  System.exit(0);}
}
