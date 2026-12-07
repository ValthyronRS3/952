package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import com.rs.cache.loaders.rs3.RS3ClientScriptMap;import java.nio.file.*;import java.util.*;
/** Read-only exact authored actor and auxiliary enum type census. */
public final class Tuska25Probe {
 public static void main(String[]args)throws Exception{Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{10070,10071}){RS3ClientScriptMap m=RS3ClientScriptMap.getMap(id);System.out.println("ENUM "+id+" default="+m.getDefaultIntValue()+" values="+m.getValues());if(id==10070){OnslaughtPresentationPins.sequence(m.getDefaultIntValue());for(Object v:m.getValues().values())if(v instanceof Integer){int seq=(Integer)v;System.out.println("SEQ "+seq+" params="+AnimationDefinitions.getAnimationDefinitions(seq).clientScriptData);OnslaughtPresentationPins.sequence(seq);}}}
  for(int id:new int[]{5520,5521,5522,5523}){GraphicDefinitions d=GraphicDefinitions.getGraphicDefinitions(id);System.out.println("SPOT "+id+" model="+d.modelId+" sequence="+d.emoteId);}
  for(int id:new int[]{59412,59414,54792}){ItemDefinitions d=Native950CacheItems.definition(id);System.out.println("ITEM "+id+" "+d.name+" options="+Arrays.toString(d.inventoryOptions));}
  System.out.println("TYPED chains "+OnslaughtPresentationPins.pins.size()+" seq="+OnslaughtPresentationPins.seqs+" spots="+OnslaughtPresentationPins.spots+" sounds="+OnslaughtPresentationPins.sounds+" bases="+OnslaughtPresentationPins.bases);System.exit(0);
 }
}
