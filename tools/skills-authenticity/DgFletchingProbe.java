package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import com.rs.cache.loaders.rs3.RS3ClientScriptMap;import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.util.*;import com.google.gson.GsonBuilder;
public final class DgFletchingProbe {
 public static void main(String[] args)throws Exception{Cache.initFlatReadOnly(Paths.get(args[0]));List<Map<String,Object>> rows=new ArrayList<>();Set<Integer> ids=new LinkedHashSet<>();for(int cat=6881;cat<=6893;cat++){RS3ClientScriptMap m=RS3ClientScriptMap.getMap(cat);for(int n=0;n<m.getSize();n++)ids.add(m.getIntValue(n));}for(int id=17682;id<=17700;id+=2)ids.add(id);ids.add(17754);ids.add(17752);ids.add(17796);
  for(int id:ids){ItemDefinitions d=Native950CacheItems.definition(id);Map<String,Object> row=new LinkedHashMap<>();row.put("id",id);row.put("name",d.name);row.put("options",d.inventoryOptions);row.put("stack",d.stackable);row.put("params",d.clientScriptData);rows.add(row);}
  Files.write(Paths.get(args[1]),new GsonBuilder().setPrettyPrinting().create().toJson(rows).getBytes(StandardCharsets.UTF_8));System.out.println("Wrote "+rows.size()+" cache records");System.exit(0);
 }
}
