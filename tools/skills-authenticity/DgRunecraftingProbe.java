package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;
public final class DgRunecraftingProbe {
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{17776,17780,17784,17781,17782,17783,17788,17789,17785,17790,17791,17792,17786,17787,61418,61419,61420,61421,27707,27957,17013,16967,27709,27959,17015,27695,27705,27945,27955,16985,16995}){
   ItemDefinitions d=Native950CacheItems.definition(id);System.out.print(id+" "+d.name+" stack="+d.stackable+" opts="+Arrays.toString(d.inventoryOptions));
   for(int key=2640;key<=2690;key++){int n=d.getCSOpcode(key,-1);if(n!=-1)System.out.print(" "+key+"="+n);}for(int key:new int[]{2989,3115,3944}){int n=d.getCSOpcode(key,-1);if(n!=-1)System.out.print(" "+key+"="+n);}System.out.println();
  }
  for(int id:new int[]{50035,50036,50037,53844,55994,11501}){ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);System.out.println("OBJECT "+id+" "+d.name+" "+Arrays.toString(d.options));}
  System.exit(0);
 }
}
