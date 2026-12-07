package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.item.Item;
import java.nio.file.Paths;
import java.security.MessageDigest;
public final class Native950CraftingPerksProbe {
 static void pin(String kind,int index,int shift,int id)throws Exception {byte[] raw=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));StringBuilder h=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))h.append(String.format("%02x",b&255));System.out.println(kind+"."+id+"="+h);}
 public static void main(String[]args)throws Exception {Cache.initFlatReadOnly(Paths.get(args[0]));for(int id:new int[]{31452,50805,25545,25547,25551,25549,6289,1745,2505,2507,2509,24374,1625,1626,1627,1628,1629,1630,1623,1624,1621,1622,1619,1620,1617,1618,1631,1632}){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println(id+" "+d.name+" inv="+java.util.Arrays.toString(d.inventoryOptions)+" worn="+java.util.Arrays.toString(d.getEquipmentOptions())+" cert="+d.certId+" template="+d.certTemplateId);pin("item",19,8,id);}
 System.out.println("measure1264="+ItemDefinitions.getItemDefinitions(50805).clientScriptData.get(1264)+" 1265="+ItemDefinitions.getItemDefinitions(50805).clientScriptData.get(1265));System.out.println("measure4840="+ItemDefinitions.getItemDefinitions(50805).getCSOpcode(4840,-1));System.out.println("buff="+RS3GeneralRequirementMap.getMap(44879).getValues());pin("struct",22,5,44879);for(int id:new int[]{4252,11073,11077,6468,14419})pin("script",12,0,id);
 for(Native950Production.Recipe r:Native950Crafting.recipes())if(r.label.startsWith("Weave:")||r.label.toLowerCase().contains("glass")||r.label.toLowerCase().contains("urn"))System.out.println("ROW "+r.label+" "+java.util.Arrays.toString(r.consumed())+" -> "+java.util.Arrays.toString(r.produced()));
 }
}