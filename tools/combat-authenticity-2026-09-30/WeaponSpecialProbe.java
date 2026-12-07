package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.*;
/** Strict paired-cache special ownership and parent-chain census, without game actors. */
public final class WeaponSpecialProbe{
 public static void main(String[]args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));Set<String> names=new HashSet<String>(Arrays.asList("Draconic Puncture","Slice & Dice","Warstrike","Claws of Guthix","Igneous Showdown","Instability","Crystal Rain","Balance by Force","Split Soul","Icy Tempest","Draconic Cleave","Healing Blade","Draconic Blow","Armadyl's Judgement"));
  int limit=(Cache.STORE.getIndexes()[19].getLastArchiveId()+1)*256;
  for(int id=0;id<limit;id++){
   ItemDefinitions d=Native950CacheItems.definition(id);if(d==null||d.isNoted())continue;
   int parent=d.getCSOpcode(4338,-1);ItemDefinitions special=parent<0?d:Native950CacheItems.definition(parent);if(special==null)continue;
   if(id==55540||id==55542||names.contains(special.getStringOpcode(4333))||d.name.toLowerCase(Locale.ROOT).contains("dragon claw")||d.name.toLowerCase(Locale.ROOT).contains("dragon dagger")||d.name.toLowerCase(Locale.ROOT).contains("saradomin godsword")||d.name.toLowerCase(Locale.ROOT).contains("dragon longsword")||d.name.toLowerCase(Locale.ROOT).contains("armadyl godsword")||d.name.toLowerCase(Locale.ROOT).contains("dragon mace"))System.out.println("ITEM "+id+" "+d.name+" slot="+d.equipSlot+" options="+Arrays.toString(d.inventoryOptions)+" params="+(d.clientScriptData==null?null:new TreeMap<Integer,Object>(d.clientScriptData)));
  }
  System.exit(0);
 }
}



