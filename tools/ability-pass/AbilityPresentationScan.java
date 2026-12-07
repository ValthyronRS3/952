package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import java.nio.file.Paths;
import java.util.*;
public final class AbilityPresentationScan {
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int param:new int[]{2914,2915,2919,2920,2933,2940,9410,9411,9412,9413})System.out.println("PARAM\t"+com.rs.cache.loaders.ParamTypeDefinitions.getParamTypeDefinitions(param));
  System.out.println("FROST\t"+new TreeMap<>(GeneralRequirementMap.getMap(44950).getValues()));
  for(Native950AbilityBook.Ability a:Native950AbilityBook.all())if(a.book==1||a.book==5||a.book==6){
   GeneralRequirementMap m=GeneralRequirementMap.getMap(a.struct);
   System.out.println("ABILITY\t"+a.book+"\t"+a.row+"\t"+a.struct+"\t"+a.name+"\t"+new TreeMap<>(m.getValues()));
   int en=m.getIntValue(2915);if(en<=0)continue;
   RS3ClientScriptMap em=RS3ClientScriptMap.getMap(en);
   System.out.println("ENUM\t"+en+"\t"+em.getDefaultIntValue()+"\t"+em.getValues());
   Set<Integer> seqs=new TreeSet<>();seqs.add(em.getDefaultIntValue());if(em.getValues()!=null)for(Object v:em.getValues().values())if(v instanceof Integer)seqs.add((Integer)v);
   for(int seq:seqs)if(seq>0){AnimationDefinitions d=AnimationDefinitions.getAnimationDefinitions(seq);
    Set<Integer> sounds=new TreeSet<>();if(d.handledSounds!=null)for(int[] ss:d.handledSounds)if(ss!=null)for(int i=0;i<ss.length;i++)sounds.add(i==0?ss[i]>>>8:ss[i]);
    System.out.println("SEQ\t"+seq+"\t"+d.clientScriptData+"\t"+sounds+"\t"+d.decodeFailure);
   }
  }
  System.exit(0);
 }
}
