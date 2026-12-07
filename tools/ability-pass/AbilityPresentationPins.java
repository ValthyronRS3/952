package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Read-only generation of exact cache dependencies, including sounds embedded in actor/spot SEQs. */
public final class AbilityPresentationPins {
 static final Map<String,String> pins=new TreeMap<>();static final Set<Integer> sequences=new TreeSet<>(),spots=new TreeSet<>(),sounds=new TreeSet<>();
 static void pin(int index,int group,int file)throws Exception{
  String key=index+"."+group+"."+file;if(pins.containsKey(key))return;
  byte[] raw=Cache.STORE.getIndexes()[index].getFile(group,file);
  if(raw==null||raw.length==0)throw new IllegalStateException("Missing asset "+key);
  pins.put(key,Native950AbilityPresentation.hex(MessageDigest.getInstance("SHA-256").digest(raw)));
 }
 static void sound(int id)throws Exception{if(id>0&&sounds.add(id))pin(14,id,0);}
 static void sequence(int id)throws Exception{
  if(id<=0||!sequences.add(id))return;pin(20,id>>>7,id&127);AnimationDefinitions d=AnimationDefinitions.getAnimationDefinitions(id);
  if(d.decodeFailure!=null)throw new IllegalStateException("Undecodable SEQ "+id+": "+d.decodeFailure);
  if(d.handledSounds!=null)for(int[] row:d.handledSounds)if(row!=null)for(int i=0;i<row.length;i++)sound(i==0?row[i]>>>8:row[i]);
  if(d.clientScriptData!=null)for(int key:new int[]{2920,2933,2940}){Object v=d.clientScriptData.get(key);if(v instanceof Integer)spot((Integer)v);}
 }
 static void spot(int id)throws Exception{
  if(id<=0||!spots.add(id))return;pin(21,id>>>8,id&255);GraphicDefinitions d=GraphicDefinitions.getGraphicDefinitions(id);
  if(d.modelId>0)pin(47,d.modelId,0);sequence(d.emoteId);
 }
 static void enumeration(int id)throws Exception{
  if(id<=0)return;pin(17,id>>>8,id&255);RS3ClientScriptMap map=RS3ClientScriptMap.getMap(id);sequence(map.getDefaultIntValue());
  if(map.getValues()!=null)for(Object v:map.getValues().values())if(v instanceof Integer)sequence((Integer)v);
 }
 static void struct(int id)throws Exception{
  pin(22,id>>>5,id&31);GeneralRequirementMap m=GeneralRequirementMap.getMap(id);enumeration(m.getIntValue(2915));
  for(int key:new int[]{2914,2919})sequence(m.getIntValue(key));for(int key:new int[]{2920,2933,2940})spot(m.getIntValue(key));
 }
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{2914,2915,2919,2920,2933,2940})pin(2,11,id);
  for(Native950AbilityBook.Ability a:Native950AbilityBook.all())if(a.book==1||a.book==3||a.book==5||a.book==6||a.book==29)struct(a.struct);
  struct(24188); // Constitution row10 Sacrifice: enum8108 and its typed per-weapon effects.
  pin(19,4151>>>8,4151&255);pin(19,36621>>>8,36621&255);pin(22,14935>>>5,14935&31); // Whip profile uses Anticipation enum6698's explicit default.
  // CS2 8247/8248's named greater variants and melee recast/empowerment selectors.
  for(int variant:new int[]{40935,40936,40941,52788,52789,52782,52785,45048,46276,47221,45450,45046,46275,53444})struct(variant);
  for(int variant:new int[]{48303,48305,48307,48312,48313,32342})struct(variant);
  pin(2,11,2535);sequence(GeneralRequirementMap.getMap(48324).getIntValue(2535)); // Living Death's authored transformation.
  sequence(18358);sequence(18527); // ActionBar.triggerAbility named Surge/Escape roles, current typed cast links.
  List<String> lines=new ArrayList<>();lines.add("# OpenRS2 2721 / 950.1; generated from named ability struct -> animation enum -> typed SEQ/spot references.");
  for(Map.Entry<String,String> e:pins.entrySet())lines.add(e.getKey()+"="+e.getValue());Files.write(Paths.get(args[1]),lines,StandardCharsets.UTF_8);
  System.out.println("PASS ability presentation pins: "+pins.size()+" assets, "+sequences.size()+" sequences, "+spots.size()+" spots, "+sounds.size()+" sound archives");System.exit(0);
 }
}
