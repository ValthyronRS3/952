package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;
public final class Native950TailoringUiProbe {
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));RS3ClientScriptMap root=RS3ClientScriptMap.getMap(8466),names=RS3ClientScriptMap.getMap(8467);
  Set<Integer> pins=new LinkedHashSet<>(Arrays.asList(8466,8467));StringJoiner categories=new StringJoiner(",");
  for(int i=0;i<root.getSize();i++){
   int id=root.getIntValue(i);pins.add(id);categories.add(""+id);RS3ClientScriptMap cat=RS3ClientScriptMap.getMap(id);StringJoiner products=new StringJoiner(",");
   for(int j=0;j<cat.getSize();j++)products.add(""+cat.getIntValue(j));
   System.out.println("category."+id+".title="+names.getStringValue(i));System.out.println("category."+id+".root=8466");System.out.println("category."+id+".names=8467");System.out.println("category."+id+".products="+products);
  }
  System.out.println("TAILORING_CATEGORIES="+categories);
  for(int id:pins){byte[] raw=Cache.STORE.getIndexes()[17].getFile(id>>>8,id&255);StringBuilder h=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))h.append(String.format("%02x",b&255));System.out.println("enum."+id+"="+h);}
 }
}
