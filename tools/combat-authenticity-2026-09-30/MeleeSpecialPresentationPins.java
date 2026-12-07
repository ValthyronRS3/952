package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.security.MessageDigest;import java.util.*;
/** Exact950 dependencies for inherited named special roles confirmed by typed SEQ cast links. */
public final class MeleeSpecialPresentationPins{
 static final Map<String,String> pins=new TreeMap<>();static final Set<Integer> seqs=new TreeSet<>(),spots=new TreeSet<>(),sounds=new TreeSet<>(),bases=new TreeSet<>();static int frames;
 static byte[] pin(int i,int g,int f)throws Exception{byte[] b=Cache.STORE.getIndexes()[i].getFile(g,f);if(b==null||b.length==0)throw new IllegalStateException("Missing "+i+"/"+g+"/"+f);String k=i+"."+g+"."+f;pins.put(k,Native950AbilityPresentation.hex(MessageDigest.getInstance("SHA-256").digest(b)));return b;}
 static void sequence(int id)throws Exception{
  if(id<=0||!seqs.add(id))return;pin(20,id>>>7,id&127);AnimationDefinitions d=AnimationDefinitions.getAnimationDefinitions(id);if(d.decodeFailure!=null)throw new IllegalStateException(d.decodeFailure);
  if(d.anIntArray2139!=null)for(int frame:d.anIntArray2139){byte[] b=pin(48,frame>>>16,frame&65535);frames++;if(b.length>=3){int base=(b[1]&255)<<8|(b[2]&255);if(bases.add(base))pin(1,base,0);}}
  if(d.handledSounds!=null)for(int[] row:d.handledSounds)if(row!=null)for(int k=0;k<row.length;k++){int sound=k==0?row[k]>>>8:row[k];if(sound>0&&sounds.add(sound))pin(14,sound,0);}
  if(d.clientScriptData!=null)for(int key:new int[]{2920,2933,2940}){Object v=d.clientScriptData.get(key);if(v instanceof Integer)spot((Integer)v);}
 }
 static void spot(int id)throws Exception{if(id<=0||!spots.add(id))return;pin(21,id>>>8,id&255);GraphicDefinitions d=GraphicDefinitions.getGraphicDefinitions(id);if(d.modelId>0)pin(47,d.modelId,0);sequence(d.emoteId);}
 public static void main(String[]args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  int[][] roles={{14484,24010,1950,2920},{1215,1062,252,2920},{1305,12033,2117,2920},{11698,23933,2109,2920},{1434,1060,251,2920},{11694,11989,2113,2920},{4151,11971,2108,2933},{7158,2876,479,2920},{52511,18540,9079,2920}};
  for(int[] row:roles){ItemDefinitions item=Native950CacheItems.definition(row[0]);pin(19,row[0]>>>8,row[0]&255);AnimationDefinitions seq=AnimationDefinitions.getAnimationDefinitions(row[1]);if(seq.clientScriptData==null||!Integer.valueOf(row[2]).equals(seq.clientScriptData.get(row[3])))throw new IllegalStateException("Changed typed role binding "+row[1]);System.out.println("ROLE "+item.getStringOpcode(4333)+" item="+row[0]+" sequence="+row[1]+" effect="+row[2]+" parameter="+row[3]);sequence(row[1]);}
  // Player.java's named1377/13472 branch owns body1056. There is no current typed
  // graphic/audio link for Rampage; retain only exact body/frame/base dependencies.
  pin(19,1377>>>8,1377&255);pin(19,13472>>>8,13472&255);sequence(1056);
  // Current Pulverise37076153 explicitly shares Showdown's animation. Its native
  // struct14709 -> enum6729 resolves the actual EZK weapon profile14930 to18540.
  pin(22,14709>>>5,14709&31);pin(17,6729>>>8,6729&255);pin(22,14930>>>5,14930&31);pin(2,11,2915);
  if(com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(6729).getIntValue(14930)!=18540)throw new IllegalStateException("Changed EZK/Pulverise weapon animation binding");
  pin(2,11,2920);pin(2,11,2933);List<String> lines=new ArrayList<>();lines.add("# Named special roles, independently retained by typed950 SEQ cast/impact links.");lines.add("count="+pins.size());for(Map.Entry<String,String> e:pins.entrySet())lines.add(e.getKey()+"="+e.getValue());Files.write(Paths.get(args[1]),lines,StandardCharsets.UTF_8);
  System.out.println("PASS "+pins.size()+" pins; "+seqs.size()+" sequences, "+spots.size()+" spots, "+sounds.size()+" authored audio archives, "+frames+" frame references, bases="+bases);System.exit(0);
 }
}
