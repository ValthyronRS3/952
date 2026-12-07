package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import com.google.gson.GsonBuilder;
public final class CalorieBombProbe {
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));Path out=Paths.get(a[1]);Files.createDirectories(out);
  Map<String,Object> data=new LinkedHashMap<>();List<Map<String,Object>> items=new ArrayList<>();
  Set<Integer> wanted=new HashSet<>(Arrays.asList(37401,37402,37403,37404,37405,37406,42341));
  for(int id:new int[]{37401,37402,37403,37404,37405,37406,42341,373,7946,385,15266,15272,42251}){
   ItemDefinitions d=Native950CacheItems.definition(id);Map<String,Object> r=new LinkedHashMap<>();r.put("id",id);r.put("name",d.name);r.put("params",d.clientScriptData);r.put("inventoryOptions",d.inventoryOptions);r.put("stackable",d.stackable);items.add(r);
  }data.put("items",items);List<Map<String,Object>> enums=new ArrayList<>();
  for(int id=0;id<20000;id++){RS3ClientScriptMap m=RS3ClientScriptMap.getMap(id);if(m.getValues()==null)continue;boolean hit=false;for(Object v:m.getValues().values())if(wanted.contains(v)||v instanceof String&&((String)v).toLowerCase(Locale.ROOT).contains("calorie"))hit=true;
   if(hit){Map<String,Object> r=new LinkedHashMap<>();r.put("id",id);r.put("keyType",m.keyType);r.put("valueType",m.valueType);r.put("values",m.getValues());enums.add(r);}
  }data.put("enums",enums);
  Files.write(out.resolve("cache.json"),new GsonBuilder().setPrettyPrinting().create().toJson(data).getBytes(StandardCharsets.UTF_8));System.out.println("Found "+enums.size()+" matching enums; "+items.size()+" items");System.exit(0);
 }
}
