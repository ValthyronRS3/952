package com.rs.game.player.client;
import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.util.*;
public class DiscoveryCacheProbe {
 public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));for(Native950InventionBlueprints.Blueprint b:Native950InventionBlueprints.table()){
  Native950InventionPerkData.Row row=Native950InventionPerkData.decode(b.dbRow);
  for(int col:new int[]{10,11,13})if(!row.column(col).isEmpty())System.out.println(b.index+"/"+b.id+"/"+b.dbRow+" "+b.name+" col"+col+"="+Arrays.deepToString(row.column(col).toArray()));
 }}
}
