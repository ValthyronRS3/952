package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.security.MessageDigest;import java.util.*;
/** Exact authored Constitution rows, including embedded audio and frame/base dependencies. */
public final class OnslaughtPresentationPins{
 static final Map<String,String> pins=new TreeMap<>();static final Set<Integer> seqs=new TreeSet<>(),spots=new TreeSet<>(),sounds=new TreeSet<>(),bases=new TreeSet<>();static int frames;
 static byte[] pin(int i,int g,int f)throws Exception{byte[] b=Cache.STORE.getIndexes()[i].getFile(g,f);if(b==null||b.length==0)throw new IllegalStateException("Missing "+i+"/"+g+"/"+f);pins.put(i+"."+g+"."+f,Native950AbilityPresentation.hex(MessageDigest.getInstance("SHA-256").digest(b)));return b;}
 static void sequence(int id)throws Exception{
  if(id<=0||!seqs.add(id))return;pin(20,id>>>7,id&127);AnimationDefinitions d=AnimationDefinitions.getAnimationDefinitions(id);if(d.decodeFailure!=null)throw new IllegalStateException(d.decodeFailure);
  if(d.anIntArray2139!=null)for(int frame:d.anIntArray2139){byte[] b=pin(48,frame>>>16,frame&65535);frames++;if(b.length>=3){int base=(b[1]&255)<<8|(b[2]&255);if(bases.add(base))pin(1,base,0);}}
  if(d.handledSounds!=null)for(int[] row:d.handledSounds)if(row!=null)for(int k=0;k<row.length;k++){int sound=k==0?row[k]>>>8:row[k];if(sound>0&&sounds.add(sound))pin(14,sound,0);}
  if(d.clientScriptData!=null)for(int key:new int[]{2920,2933,2940}){Object v=d.clientScriptData.get(key);if(v instanceof Integer)spot((Integer)v);}
 }
 static void spot(int id)throws Exception{if(id<=0||!spots.add(id))return;pin(21,id>>>8,id&255);GraphicDefinitions d=GraphicDefinitions.getGraphicDefinitions(id);if(d.modelId>0)pin(47,d.modelId,0);sequence(d.emoteId);}
 public static void main(String[]args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{31984}){
   pin(22,id>>>5,id&31);GeneralRequirementMap s=GeneralRequirementMap.getMap(id);int enumId=s.getIntValue(2915);pin(17,enumId>>>8,enumId&255);
   RS3ClientScriptMap map=RS3ClientScriptMap.getMap(enumId);sequence(map.getDefaultIntValue());if(map.getValues()!=null)for(Object v:map.getValues().values())if(v instanceof Integer)sequence((Integer)v);
   for(int key:new int[]{2914,2919})sequence(s.getIntValue(key));for(int key:new int[]{2920,2933,2940})spot(s.getIntValue(key));
   System.out.println("ROLE struct="+id+" enum="+enumId+" cast="+s.getIntValue(2920)+" impact="+s.getIntValue(2933)+" projectile="+s.getIntValue(2940));
  }
  pin(12,6570,0);pin(12,15411,0);pin(2,69,28754);
  for(int param:new int[]{2914,2915,2919,2920,2933,2940})pin(2,11,param);
  List<String> lines=new ArrayList<>();lines.add("# Typed Onslaught default actor/cast/projectile, frames and embedded audio. Orange/red stage linkage unresolved.");lines.add("count="+pins.size());for(Map.Entry<String,String> e:pins.entrySet())lines.add(e.getKey()+"="+e.getValue());Files.write(Paths.get(args[1]),lines,StandardCharsets.UTF_8);
  System.out.println("PASS "+pins.size()+" pins; sequences="+seqs+" spots="+spots+" audio="+sounds+" frames="+frames+" bases="+bases);System.exit(0);
 }
}

