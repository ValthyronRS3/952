package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.Arrays;
public final class Native950HerbloreRefundProbe {
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(Native950Production.Recipe r:Native950Production.recipes())if(r.skill==Skills.HERBLORE&&(r.alternativeIds().length>0||r.produced()[0].getId()==48951||r.produced()[0].getId()==35739||r.produced()[0].getId()==10919||r.produced()[0].getId()==10927)){
   System.out.print(r.productName()+" ["+r.produced()[0].getId()+"] level="+r.level+" input=");
   for(Item i:r.consumed())System.out.print(i.getId()+" "+Native950Production.name(i.getId())+" x"+i.getAmount()+"; ");
   System.out.println(" alternatives="+Arrays.toString(r.alternativeIds()));
  }
 }
}