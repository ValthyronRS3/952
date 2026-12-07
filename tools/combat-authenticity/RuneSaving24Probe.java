package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import java.nio.file.*;import java.util.*;
/** Read-only exact Wiki staff/robe family census and reproducible raw item pins. */
public final class RuneSaving24Probe {
 public static void main(String[] args)throws Exception{Cache.initFlatReadOnly(Paths.get(args[0]));TreeSet<Integer> ids=new TreeSet<>();
  for(int id:new int[]{15486,15502,22207,22209,22211,22213,34153,34154,34155,34156,36627,36628,36629,36630})ids.add(id);
  for(int first:new int[]{12866,12873,12880,12964,12971,12978})for(int i=0;i<7;i++)ids.add(first+i);
  TreeMap<String,String> pins=new TreeMap<>();for(int id:ids){ItemDefinitions d=Native950CacheItems.definition(id);String key=Native950QuestPinFile.itemKey(id);pins.put(key,Native950QuestPinFile.sha(Native950QuestPinFile.raw(key)));
   System.out.println("ITEM "+id+" "+d.name+" slot="+d.equipSlot+" noted="+d.isNoted()+" cert="+d.certTemplateId+" lend="+d.lendTemplateId+" bind="+d.bindTemplateId+" options="+Arrays.toString(d.inventoryOptions)+" params="+(d.clientScriptData==null?null:new TreeMap<Integer,Object>(d.clientScriptData)));
  }
  StringBuilder out=new StringBuilder("# Current Staff of light/darkness and exact charged Fist of Guthix robe families.\ncount="+pins.size()+"\n");for(Map.Entry<String,String> e:pins.entrySet())out.append(e.getKey()).append('=').append(e.getValue()).append('\n');Files.writeString(Paths.get(args[1]),out);System.out.println("PASS "+pins.size()+" exact item pins");System.exit(0);
 }
}
