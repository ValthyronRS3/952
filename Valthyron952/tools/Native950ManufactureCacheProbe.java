package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import java.nio.file.Paths;
import java.util.*;
public final class Native950ManufactureCacheProbe {
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  RS3ClientScriptMap root=RS3ClientScriptMap.getMap(10738),names=RS3ClientScriptMap.getMap(10739);
  for(int i=0;i<root.getSize();i++){
   int id=root.getIntValue(i);RS3ClientScriptMap cat=RS3ClientScriptMap.getMap(id);StringJoiner products=new StringJoiner(",");
   for(int j=0;j<cat.getSize();j++)products.add(""+cat.getIntValue(j));
   System.out.println("category."+id+".title="+names.getStringValue(i));System.out.println("category."+id+".root=10738");System.out.println("category."+id+".names=10739");System.out.println("category."+id+".products="+products);
  }
  for(int id:new int[]{36388,39659}){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println("ITEM "+id+" "+d.name+" options="+Arrays.toString(d.inventoryOptions)+" params="+d.clientScriptData);}
 }
}
