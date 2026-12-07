package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import java.nio.file.Paths;
public final class InternalArmourContractProbe {
 public static void main(String[]args)throws Exception {Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int[]r:new int[][]{{36519,30008},{36521,30011},{36523,28611},{36525,28614},{36527,29857},{36529,29860}}){
   ItemDefinitions c=Native950CacheItems.definition(r[0]),u=Native950CacheItems.definition(r[0]+1),b=Native950CacheItems.definition(r[1]);
   System.out.println(r[0]+" "+c.name+" baseLink="+b.getCSOpcode(7226,0)+" stack="+c.stackable+" chargedWear="+(Native950EquipmentTypes.resolve(r[0])!=null)+" emptyWear="+(Native950EquipmentTypes.resolve(r[0]+1)!=null)+" modelsEqual="+(c.maleEquip1==u.maleEquip1&&c.maleEquip2==u.maleEquip2&&c.femaleEquip1==u.femaleEquip1&&c.femaleEquip2==u.femaleEquip2));
   if(b.getCSOpcode(7226,0)!=r[0])throw new AssertionError("Reciprocal manufacture link");
  }System.out.println("PASS six T90 contracts");System.exit(0);
 }
}
