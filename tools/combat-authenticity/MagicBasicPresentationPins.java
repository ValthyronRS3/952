package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.security.MessageDigest;import java.util.*;
/** Exact authored Constitution rows, including embedded audio and frame/base dependencies. */
public final class MagicBasicPresentationPins{
 static final Map<String,String> pins=new TreeMap<>();static final Set<Integer> seqs=new TreeSet<>(),spots=new TreeSet<>(),sounds=new TreeSet<>(),bases=new TreeSet<>();static int frames;
 static byte[] pin(int i,int g,int f)throws Exception{byte[] b=Cache.STORE.getIndexes()[i].getFile(g,f);if(b==null||b.length==0)throw new IllegalStateException("Missing "+i+"/"+g+"/"+f);pins.put(i+"."+g+"."+f,Native950AbilityPresentation.hex(MessageDigest.getInstance("SHA-256").digest(b)));return b;}
 static void sequence(int id)throws Exception{
  if(id<=0||!seqs.add(id))return;pin(20,id>>>7,id&127);AnimationDefinitions d=AnimationDefinitions.getAnimationDefinitions(id);if(d.decodeFailure!=null)throw new IllegalStateException(d.decodeFailure);
  if(d.modernInt25>=0)pin(56,d.modernInt25,0);
  if(d.anIntArray2139!=null)for(int frame:d.anIntArray2139){byte[] b=pin(48,frame>>>16,frame&65535);frames++;if(b.length>=3){int base=(b[1]&255)<<8|(b[2]&255);if(bases.add(base))pin(1,base,0);}}
  if(d.handledSounds!=null)for(int[] row:d.handledSounds)if(row!=null)for(int k=0;k<row.length;k++){int sound=k==0?row[k]>>>8:row[k];if(sound>0&&sounds.add(sound))pin(14,sound,0);}
  if(d.clientScriptData!=null)for(int key:new int[]{2920,2933,2940}){Object v=d.clientScriptData.get(key);if(v instanceof Integer)spot((Integer)v);}
 }
 static void spot(int id)throws Exception{if(id<=0||!spots.add(id))return;pin(21,id>>>8,id&255);GraphicDefinitions d=GraphicDefinitions.getGraphicDefinitions(id);if(d.modelId>0)pin(47,d.modelId,0);sequence(d.emoteId);}
 public static void main(String[]args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  List<Native950Magic.Spell> spells=new ArrayList<>(Native950Magic.spells());spells.addAll(Native950MagicBooks.spells());
  for(Native950Magic.Spell spell:spells)if(Native950Magic.autocastable(spell)){
   int id=spell.struct;pin(22,id>>>5,id&31);GeneralRequirementMap st=GeneralRequirementMap.getMap(id);
   for(int seq:new int[]{spell.animation,spell.altAnimation})if(seq>0){sequence(seq);AnimationDefinitions def=AnimationDefinitions.getAnimationDefinitions(seq);
    System.out.println("ROLE spell="+id+" name="+spell.name+" sequence="+seq+" params="+def.clientScriptData);}
   for(int key:new int[]{2920,2933,2940})spot(st.getIntValue(key));
  }
  for(int param:new int[]{2914,2915,2919,2920,2933,2940})pin(2,11,param);
  List<String> lines=new ArrayList<>();lines.add("# Typed basic combat spell actor/spot animations, frames, models and embedded audio dependencies.");lines.add("count="+pins.size());for(Map.Entry<String,String> e:pins.entrySet())lines.add(e.getKey()+"="+e.getValue());Files.write(Paths.get(args[1]),lines,StandardCharsets.UTF_8);
  System.out.println("PASS "+pins.size()+" pins; sequences="+seqs+" spots="+spots+" audio="+sounds+" frames="+frames+" bases="+bases);System.exit(0);
 }
}
