package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
public final class BorrowedWeaponProbe {
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{14486,25557,13465}){ItemDefinitions d=Native950CacheItems.definition(id);Native950EquipmentTypes.Type t=Native950EquipmentTypes.resolve(id);System.out.println(id+" lendTemplate="+d.lendTemplateId+" source="+d.lendId+" wearable="+(t!=null)+" transform="+(t==null?null:t.transform));}
  System.exit(0);
 }
}
