package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import com.rs.cache.loaders.rs3.RS3ClientScriptMap;import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.util.*;import com.google.gson.GsonBuilder;
public final class DgCraftingProbe {
 public static void main(String[] args)throws Exception{Cache.initFlatReadOnly(Paths.get(args[0]));List<Map<String,Object>> rows=new ArrayList<>();Set<Integer> ids=new LinkedHashSet<>();List<Integer> categories=new ArrayList<>();for(int cat=6898;cat<=6918;cat++)categories.add(cat);categories.add(3910);categories.add(3911);for(int cat=5181;cat<=5188;cat++)categories.add(cat);
  for(int cat:categories){RS3ClientScriptMap m=RS3ClientScriptMap.getMap(cat);for(int n=0;n<m.getSize();n++)ids.add(m.getIntValue(n));}
  Set<Integer> original=new LinkedHashSet<>(ids);for(int id:original){ItemDefinitions d=Native950CacheItems.definition(id);for(int k=2650;k<=2664;k++){int material=d.getCSOpcode(k,-1);if(material>0&&material<65535)ids.add(material);}}
  for(int id:ids){ItemDefinitions d=Native950CacheItems.definition(id);Map<String,Object> row=new LinkedHashMap<>();row.put("id",id);row.put("name",d.name);row.put("options",d.inventoryOptions);row.put("stack",d.stackable);row.put("params",d.clientScriptData);rows.add(row);}
  Files.write(Paths.get(args[1]),new GsonBuilder().setPrettyPrinting().create().toJson(rows).getBytes(StandardCharsets.UTF_8));System.out.println("Wrote "+rows.size()+" cache records");System.exit(0);
 }
}
