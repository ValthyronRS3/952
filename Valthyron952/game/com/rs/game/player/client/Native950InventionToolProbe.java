package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.security.MessageDigest;import java.util.*;
/** Read-only paired-cache asset evidence; writes only the requested source resource and report. */
public final class Native950InventionToolProbe {
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));Map<String,String> pins=new TreeMap<>();List<String> report=new ArrayList<>();
  for(int[] row:new int[][]{{15259,32590},{32646,32616},{29522,32596},{44834,32620}}){
   int aug=Native950InventionItems.augmentedId(row[0]);ItemDefinitions d=Native950CacheItems.definition(aug);AnimationDefinitions seq=AnimationDefinitions.getAnimationDefinitions(row[1]);
   report.add("MINING "+row[0]+" -> "+aug+" "+d.name+" sequence="+row[1]+" length="+seq.getEmoteTime()+" left="+seq.leftHandItem+" right="+seq.rightHandItem);
   if(seq.getEmoteTime()!=1200||seq.leftHandItem!=aug&&seq.rightHandItem!=aug)throw new AssertionError("Mining evidence mismatch");
   pin(pins,"item",row[0]);pin(pins,"item",aug);pin(pins,"sequence",row[1]);
  }
  for(Native950WoodcuttingTables.Hatchet base:Native950WoodcuttingTables.hatchets()){
   int aug=Native950InventionItems.augmentedId(base.itemId);if(aug<0)continue;ItemDefinitions d=Native950CacheItems.definition(aug);
   if(d.getCSOpcode(5524,0)!=3||d.getCSOpcode(485,0)!=base.power||d.getCSOpcode(771,0)!=base.level)throw new AssertionError("Hatchet evidence mismatch");
   int seqId=d.getCSOpcode(8827,-1);AnimationDefinitions seq=AnimationDefinitions.getAnimationDefinitions(seqId);
   report.add("WOODCUTTING "+base.itemId+" -> "+aug+" "+d.name+" level="+base.level+" power="+base.power+" sequence="+seqId+" length="+seq.getEmoteTime()+" left="+seq.leftHandItem+" right="+seq.rightHandItem);
   if(seq.getEmoteTime()<=0)throw new AssertionError("No authored chop duration");pin(pins,"item",base.itemId);pin(pins,"item",aug);pin(pins,"sequence",seqId);
  }
  List<String> output=new ArrayList<>();output.add("# Paired950 augmented gathering tools: reciprocal item links and authored/held-item sequences.");
  for(Map.Entry<String,String> e:pins.entrySet())output.add(e.getKey()+"="+e.getValue());
  Files.write(Paths.get(args[1]),String.join("\r\n",output).concat("\r\n").getBytes(StandardCharsets.UTF_8));
  Files.write(Paths.get(args[2]),String.join("\r\n",report).concat("\r\n").getBytes(StandardCharsets.UTF_8));
  for(String line:report)System.out.println(line);System.out.println("PINS "+pins.size());
 }
 private static void pin(Map<String,String> pins,String kind,int id)throws Exception{
  int index="item".equals(kind)?19:20,shift="item".equals(kind)?8:7;byte[] raw=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));
  if(raw==null)throw new AssertionError("Missing "+kind+" "+id);StringBuilder out=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))out.append(String.format("%02x",b&255));pins.put(kind+"."+id,out.toString());
 }
}
