package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import java.nio.file.Paths;import java.util.*;
/** Read-only current950 Rampage role and item census; never writes cache or production resources. */
public final class RampageProbe{
 public static void main(String[]args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  AnimationDefinitions seq=AnimationDefinitions.getAnimationDefinitions(1056);
  System.out.println("SEQ1056 error="+seq.decodeFailure+" frames="+Arrays.toString(seq.anIntArray2139)+" sounds="+Arrays.deepToString(seq.handledSounds)+" params="+seq.clientScriptData);
  GraphicDefinitions g=GraphicDefinitions.getGraphicDefinitions(246);System.out.println("SPOT246 model="+g.modelId+" sequence="+g.emoteId);
  AnimationDefinitions effect=AnimationDefinitions.getAnimationDefinitions(g.emoteId);System.out.println("SPOTSEQ frames="+Arrays.toString(effect.anIntArray2139)+" sounds="+Arrays.deepToString(effect.handledSounds)+" params="+effect.clientScriptData);
  for(int id=0;id<(Cache.STORE.getIndexes()[20].getLastArchiveId()+1)*128;id++){AnimationDefinitions d=AnimationDefinitions.getAnimationDefinitions(id);if(d.clientScriptData!=null)for(int key:new int[]{2920,2933,2940})if(Integer.valueOf(246).equals(d.clientScriptData.get(key)))System.out.println("TYPED246 sequence="+id+" role="+key+" params="+d.clientScriptData);}
  int limit=(Cache.STORE.getIndexes()[19].getLastArchiveId()+1)*256;
  for(int id=0;id<limit;id++){
   ItemDefinitions d=Native950CacheItems.definition(id);if(d==null||d.isNoted())continue;
   int parent=d.getCSOpcode(4338,-1);ItemDefinitions special=parent<0?d:Native950CacheItems.definition(parent);if(special==null)continue;
   if("Rampage".equals(special.getStringOpcode(4333))||d.name.toLowerCase(Locale.ROOT).contains("dragon battleaxe"))System.out.println("ITEM "+id+" "+d.name+" slot="+d.equipSlot+" options="+Arrays.toString(d.inventoryOptions)+" params="+(d.clientScriptData==null?null:new TreeMap<Integer,Object>(d.clientScriptData)));
  }
  System.exit(0);
 }
}
