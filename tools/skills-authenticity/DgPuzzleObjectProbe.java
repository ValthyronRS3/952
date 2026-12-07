package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;
public class DgPuzzleObjectProbe {
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));
  for(int id:new int[]{35243,35242,35241,35245,35246,49561,49562,49563,54298,35347,49940}){
   ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
   System.out.println(id+" "+d.name+" options="+Arrays.toString(d.options));
  }
 }
}
