package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.TreeMap;
import java.util.Map;
public final class Native950CraftingEquipmentProbe {
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{1755,32642,32643,32208,25185,25186,25187,25188,25189,32281,1625,1627,1629,1623,1621,1619,1617,1631,1609,1611,1613,1607,1605,1603,1601,1615}) {
   ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   System.out.println(id+" "+d.name+" inv="+java.util.Arrays.toString(d.inventoryOptions)+" worn="+java.util.Arrays.toString(d.getEquipmentOptions()));
   for(int p:new int[]{3382,3384,3385})System.out.println(p+"="+d.getCSOpcode(p,-1));
   byte[] raw=Cache.STORE.getIndexes()[19].getFile(id>>>8,id&255);StringBuilder hash=new StringBuilder();
   for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
   System.out.println("item."+id+"="+hash);
  }
  Map<Integer,String> materials=new TreeMap<Integer,String>();
  for(Native950Production.Recipe r:Native950Crafting.recipes())for(Item i:r.consumed()){
   String name=Native950Production.name(i.getId()).toLowerCase();
   if(name.contains("hide")||name.contains("leather")||name.contains("cloth")||name.contains("snakeskin"))materials.put(i.getId(),Native950Production.name(i.getId())+" / "+r.label);
  }
  for(Map.Entry<Integer,String> e:materials.entrySet())System.out.println("MATERIAL "+e.getKey()+" "+e.getValue());
 }
}
