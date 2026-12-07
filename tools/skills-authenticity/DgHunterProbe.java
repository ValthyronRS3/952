package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.util.*;import com.google.gson.GsonBuilder;
public final class DgHunterProbe{
 static Properties pins=new Properties();
 static void pin(int index,int id,int bits){int archive=id>>>bits,file=id&((1<<bits)-1);byte[] raw=Cache.STORE.getIndexes()[index].getFile(archive,file);if(raw==null)throw new IllegalStateException(index+":"+id);pins.setProperty(index+"."+archive+"."+file,Native950QuestPinFile.sha(raw));}
 public static void main(String[] args)throws Exception{Cache.initFlatReadOnly(Paths.get(args[0]));List<Map<String,Object>> rows=new ArrayList<>();
  for(int id=11076;id<=11105;id++){NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);Map<String,Object> r=new LinkedHashMap<>();r.put("kind","npc");r.put("id",id);r.put("name",d.name);r.put("options",d.menuOptions);r.put("size",d.size);r.put("bas",d.renderEmote);r.put("models",d.models);rows.add(r);pin(18,id,7);}
  for(int tier=0;tier<10;tier++)for(int id:new int[]{17756+2*tier,17424+2*tier}){ItemDefinitions d=Native950CacheItems.definition(id);Map<String,Object> r=new LinkedHashMap<>();r.put("kind","item");r.put("id",id);r.put("name",d.name);r.put("options",d.inventoryOptions);r.put("ground",d.groundOptions);r.put("stack",d.stackable);rows.add(r);pin(19,id,8);}
  pin(19,17754,8);pin(19,17674,8);for(int id:new int[]{827,13260,13264})pin(20,id,7);for(int id=2551;id<=2570;id++)pin(21,id,8);
  Path dir=Paths.get(args[1]);Files.createDirectories(dir);Files.write(dir.resolve("cache.json"),new GsonBuilder().setPrettyPrinting().create().toJson(rows).getBytes(StandardCharsets.UTF_8));pins.setProperty("count",Integer.toString(pins.size()));try(java.io.OutputStream out=Files.newOutputStream(dir.resolve("dg-hunter-950.properties"))){pins.store(out,"Dungeoneering Hunter native assets; legacy sequence/effect candidates, not rendered parity proof");}
  for(Map<String,Object> r:rows)System.out.println(r);System.exit(0);
 }
}
