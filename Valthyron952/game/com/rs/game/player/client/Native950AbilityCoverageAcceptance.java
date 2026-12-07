package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** An exhaustive cache row inventory, kept separate from the behavioral acceptance programs. */
public final class Native950AbilityCoverageAcceptance {
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));Native950Abilities.verify();
  List<String> output=new ArrayList<>();output.add("Style\tCache row\tStruct\tAbility\tLevel\tCooldown ticks\tAdrenaline cost\tAdrenaline gain");
  int count=0;
  for(int book:new int[]{1,5,6,29}){
   Map<Long,Object> entries=RS3ClientScriptMap.getMap(Native950AbilityBook.enumOf(book)).getValues();
   int styleCount=0;
   for(Long key:new TreeSet<Long>(entries.keySet())){
    Object value=entries.get(key);if(!(value instanceof Integer)||(Integer)value<=0)continue;
    // Magic enum includes ordinary spellbook spells, which have no ability-kind parameter.
    if(book==6&&key!=258L&&com.rs.cache.loaders.GeneralRequirementMap.getMap((Integer)value).getIntValue(2799)==0)continue;
    Ability a=Native950AbilityBook.byRow(book,key.intValue());
    if(a==null||a.struct!=(Integer)value)throw new AssertionError("Unimplemented cache ability book="+book+" row="+key+" struct="+value);
    output.add(a.bookName()+"\t"+a.row+"\t"+a.struct+"\t"+a.name+"\t"+a.level+"\t"+a.cooldown+"\t"+(a.cost/10.0)+"\t"+(a.gain/10.0));styleCount++;count++;
   }
   System.out.println("PASS book "+book+": "+styleCount+" combat ability rows mapped (spellbook spells excluded)");
  }
  if(args.length>1)Files.write(Paths.get(args[1]),output,StandardCharsets.UTF_8);
  System.out.println("PASS exhaustive coverage: "+count+" current-cache melee, ranged, magic and necromancy rows; shared unlock/animation/resource pins verified.");
 }
}
