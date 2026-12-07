package com.rs.game.player.client;
import com.rs.cache.Cache;import java.nio.file.Paths;import java.security.MessageDigest;
/** Read-only: prints kind.id=sha256 pin lines for the given item ids (args after the cache path: item:ID or object:ID ...). */
public class Native950InventionPinProbe{public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
 for(int k=1;k<a.length;k++){String[] s=a[k].split(":");int id=Integer.parseInt(s[1]);int index,group,file;
  if(s[0].equals("item")){index=19;group=id>>>8;file=id&255;}else if(s[0].equals("object")){index=16;group=id>>>8;file=id&255;}else if(s[0].equals("sequence")){index=20;group=id>>>7;file=id&127;}else{index=2;group=41;file=id;}
  byte[] raw=Cache.STORE.getIndexes()[index].getFile(group,file);StringBuilder h=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))h.append(String.format("%02x",b&255));
  System.out.println(s[0]+"."+id+"="+h+"  # "+(s[0].equals("item")?com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).name+" ops="+java.util.Arrays.toString(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).inventoryOptions):""));}}}
