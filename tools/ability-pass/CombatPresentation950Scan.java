package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import java.nio.file.Paths;
import java.util.*;
/** Read-only trace of Defence/Necromancy presentation identities in the paired cache. */
public final class CombatPresentation950Scan {
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(Native950AbilityBook.Ability a:Native950AbilityBook.all())if(a.book==3||a.book==29){
   GeneralRequirementMap m=GeneralRequirementMap.getMap(a.struct);
   System.out.println("ABILITY\t"+a.book+"\t"+a.row+"\t"+a.struct+"\t"+a.name+"\t"+new TreeMap<>(m.getValues()));
   Set<Integer> seqs=new TreeSet<>();
   for(int key:new int[]{2914,2919})if(m.getIntValue(key)>0)seqs.add(m.getIntValue(key));
   int en=m.getIntValue(2915);
   if(en>0){RS3ClientScriptMap em=RS3ClientScriptMap.getMap(en);seqs.add(em.getDefaultIntValue());if(em.getValues()!=null)for(Object v:em.getValues().values())if(v instanceof Integer)seqs.add((Integer)v);}
   if(a.book==3&&a.row==7)seqs.add(18107);if(a.book==3&&a.row==10)seqs.add(18091);
   for(int seq:seqs)if(seq>0){AnimationDefinitions d=AnimationDefinitions.getAnimationDefinitions(seq);
    Set<Integer> sounds=new TreeSet<>();if(d.handledSounds!=null)for(int[] ss:d.handledSounds)if(ss!=null)for(int i=0;i<ss.length;i++)sounds.add(i==0?ss[i]>>>8:ss[i]);
    System.out.println("SEQ\t"+seq+"\t"+d.clientScriptData+"\t"+sounds+"\t"+d.decodeFailure);
   }
  }
  System.exit(0);
 }
}
