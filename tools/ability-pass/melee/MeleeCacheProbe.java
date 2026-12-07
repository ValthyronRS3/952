package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import java.nio.file.*;
import java.util.*;
public final class MeleeCacheProbe {
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{40320,40322,52028,52030}){String key=Native950QuestPinFile.itemKey(id);System.out.println("PIN "+key+"="+Native950QuestPinFile.sha(Native950QuestPinFile.raw(key)));}
  List<Native950AbilityBook.Ability> abilities=new ArrayList<>();for(Native950AbilityBook.Ability a:Native950AbilityBook.all())if(a.book==1)abilities.add(a);
  abilities.addAll(Arrays.asList(Native950MeleeAbilityExpansion.GREATER_BARGE,Native950MeleeAbilityExpansion.GREATER_FURY,Native950MeleeAbilityExpansion.GREATER_FLURRY,Native950MeleeAbilityExpansion.SLAUGHTER,Native950MeleeAbilityExpansion.MASSACRE));
  Set<Integer> allSeq=new TreeSet<>(),allSounds=new TreeSet<>();
  for(Native950AbilityBook.Ability a:abilities){System.out.println("ABILITY "+a.name+" struct="+a.struct+" params="+GeneralRequirementMap.getMap(a.struct).getValues());if(a.animationEnum<=0)continue;
   RS3ClientScriptMap map=RS3ClientScriptMap.getMap(a.animationEnum);Set<Integer> sequences=new TreeSet<>();for(Object v:map.getValues().values())if(v instanceof Integer&&(Integer)v>0)sequences.add((Integer)v);
   System.out.println("ENUM "+a.name+" "+a.animationEnum+" "+map.getValues());
   for(int seq:sequences){allSeq.add(seq);AnimationDefinitions d=AnimationDefinitions.getAnimationDefinitions(seq);Set<Integer> sounds=new TreeSet<>();if(d.handledSounds!=null)for(int[] row:d.handledSounds)if(row!=null&&row.length>0){sounds.add(row[0]>>>8);for(int n=1;n<row.length;n++)sounds.add(row[n]);}allSounds.addAll(sounds);
    System.out.println("SEQ "+seq+" sounds="+sounds+" sha="+Native950QuestPinFile.sha(Native950QuestPinFile.raw(Native950QuestPinFile.animationKey(seq))));}
  }
  System.out.println("TOTAL sequences="+allSeq.size()+" sounds="+allSounds.size());
 }
}
