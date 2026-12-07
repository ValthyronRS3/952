package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import java.nio.file.Paths;import java.util.*;
/** Read-only next-special identity and presentation census against immutable compiled readers. */
public final class NextMeleeSpecialProbe{
 public static void main(String[]args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{11971,2876,11991}){AnimationDefinitions d=AnimationDefinitions.getAnimationDefinitions(id);System.out.println("SEQ "+id+" error="+d.decodeFailure+" frames="+Arrays.toString(d.anIntArray2139)+" sounds="+Arrays.deepToString(d.handledSounds)+" params="+d.clientScriptData);}
  for(int id:new int[]{2108,479,2114}){GraphicDefinitions g=GraphicDefinitions.getGraphicDefinitions(id);System.out.println("SPOT "+id+" model="+g.modelId+" sequence="+g.emoteId);}
  int limit=(Cache.STORE.getIndexes()[19].getLastArchiveId()+1)*256;
  for(int id=0;id<limit;id++){
   ItemDefinitions d=Native950CacheItems.definition(id);if(d==null||d.isNoted())continue;
   int parent=d.getCSOpcode(4338,-1);ItemDefinitions special=parent<0?d:Native950CacheItems.definition(parent);if(special==null)continue;
   String name=special.getStringOpcode(4333),item=d.name.toLowerCase(Locale.ROOT);
   if("Energy Drain".equals(name)||"Powerstab".equals(name)||item.contains("abyssal whip")||item.contains("dragon 2h"))System.out.println("ITEM "+id+" "+d.name+" slot="+d.equipSlot+" options="+Arrays.toString(d.inventoryOptions)+" params="+(d.clientScriptData==null?null:new TreeMap<Integer,Object>(d.clientScriptData)));
  }
  System.exit(0);
 }
}
