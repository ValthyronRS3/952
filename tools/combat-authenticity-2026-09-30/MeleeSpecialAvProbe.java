package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import java.nio.file.Paths;import java.util.*;
/** Research only: inherited named-special sequences checked against typed950 fields. */
public final class MeleeSpecialAvProbe{
 public static void main(String[]args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{23933,11989,24010,12033,1062,1060,1665}){
   AnimationDefinitions d=AnimationDefinitions.getAnimationDefinitions(id);
   System.out.println("SEQ "+id+" error="+d.decodeFailure+" frames="+Arrays.toString(d.anIntArray2139)+" clip="+d.modernInt25+" sounds="+Arrays.deepToString(d.handledSounds)+" params="+d.clientScriptData);
   if(d.clientScriptData!=null)for(int key:new int[]{2920,2933,2940}){Object value=d.clientScriptData.get(key);if(value instanceof Integer){int graphic=(Integer)value;if(graphic>0){GraphicDefinitions g=GraphicDefinitions.getGraphicDefinitions(graphic);System.out.println(" BOUND SPOT key="+key+" id="+graphic+" model="+g.modelId+" sequence="+g.emoteId);}}}
  }
  for(int id:new int[]{2109,2113,1950,3527,2117,252,251,282}){GraphicDefinitions g=GraphicDefinitions.getGraphicDefinitions(id);System.out.println("INHERITED SPOT "+id+" model="+g.modelId+" sequence="+g.emoteId);}
  System.exit(0);
 }
}
