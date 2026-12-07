package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import com.rs.cache.loaders.rs3.*;import java.nio.file.Paths;import java.util.*;
public final class AbilityMotionScan{
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id=0;id<=54000;id++){
   GeneralRequirementMap d=GeneralRequirementMap.getMap(id);Map<Long,Object> v=d.getValues();if(v==null)continue;
   boolean named=false,ref=false;
   for(Object x:v.values()){if(x instanceof String&&((String)x).matches("(?i).*(berserk|bladed.?dive|surge|escape|death.s.?swiftness).*"))named=true;if(x instanceof Integer&&Arrays.asList(18358,18527,3537,3526).contains((Integer)x))ref=true;}
   if(named||ref)System.out.println("STRUCT\t"+id+"\t"+new TreeMap<Long,Object>(v));
  }
  for(int id:new int[]{18358,18527}){AnimationDefinitions d=AnimationDefinitions.getAnimationDefinitions(id);System.out.println("SEQ\t"+id+"\t"+d.clientScriptData+"\t"+Arrays.deepToString(d.handledSounds)+"\t"+d.decodeFailure);}
  System.exit(0);
 }
}

