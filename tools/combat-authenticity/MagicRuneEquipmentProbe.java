package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import java.nio.file.Paths;import java.util.*;
public final class MagicRuneEquipmentProbe {
 public static void main(String[]args)throws Exception{Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{15486,15502,22207,22209,22211,22213,34155,25664,25665,25666,25667,19643,19644,19645,19646}){
   ItemDefinitions d=Native950CacheItems.definition(id);System.out.println("ITEM "+id+" "+d.name+" slot="+d.equipSlot+" params="+(d.clientScriptData==null?null:new TreeMap<Integer,Object>(d.clientScriptData)));
   int augmented=Native950InventionItems.augmentedId(id);if(augmented>0){d=Native950CacheItems.definition(augmented);System.out.println("AUG "+augmented+" "+d.name+" params="+new TreeMap<Integer,Object>(d.clientScriptData));}
  }System.exit(0);
 }
}
