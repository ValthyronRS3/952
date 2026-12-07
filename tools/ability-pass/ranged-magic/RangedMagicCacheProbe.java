package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.TreeMap;
public final class RangedMagicCacheProbe {
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{53444,19251,19254,52799,52796,44947,44950}){
   System.out.println("STRUCT "+id+" "+new TreeMap<>(GeneralRequirementMap.getMap(id).getValues()));
   byte[] raw=Cache.STORE.getIndexes()[22].getFile(id>>>5,id&31);StringBuilder sha=new StringBuilder();
   for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))sha.append(String.format("%02x",b&255));
   System.out.println("22."+(id>>>5)+"."+(id&31)+"="+sha);
  }
  for(int id:new int[]{51767,51770,52036,52039,52032,52034}){
   System.out.println("ITEM "+id+" "+Native950CacheItems.definition(id).getName());
   byte[] raw=Cache.STORE.getIndexes()[19].getFile(id>>>8,id&255);StringBuilder sha=new StringBuilder();
   for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))sha.append(String.format("%02x",b&255));
   System.out.println("19."+(id>>>8)+"."+(id&255)+"="+sha);
  }
  for(int id:new int[]{20171,15486,4212,21777,24497})System.out.println("AUGMENT "+id+" "+Native950CacheItems.definition(id).getName()+" -> "+Native950InventionItems.augmentedId(id));
  System.exit(0);
 }
}
