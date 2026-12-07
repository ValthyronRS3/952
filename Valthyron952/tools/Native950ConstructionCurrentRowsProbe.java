package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;import com.rs.game.item.Item;import com.rs.game.player.content.construction.HouseConstants.HObject;import java.io.*;import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.util.*;
/**
 * Fourth-pass audit: prints, for every row of resources/native950/construction-furniture-950.tsv,
 * the value the running port uses (HObject level/XP/materials from the 910 HouseConstants enum) next to the
 * value the 950 cache stores for the same item id (param 2645 level, 2655+/2665+ inputs, 2675+ alt structs,
 * 5446 ticks). Read-only. Usage: <cachePath>
 */
public final class Native950ConstructionCurrentRowsProbe {
 static String mats(Item[] r){StringBuilder s=new StringBuilder();for(Item i:r)s.append(i.getId()).append('(').append(nm(i.getId())).append(")x").append(i.getAmount()).append(' ');return s.toString().trim();}
 static String nm(int id){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);return d==null||!d.loaded||d.name==null?"?":d.name;}
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));
  InputStream in=Native950ConstructionCurrentRowsProbe.class.getResourceAsStream("/native950/construction-furniture-950.tsv");
  BufferedReader r=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8));String line;
  System.out.println("enum\titemId\tcacheName\tportLevel\tcacheLevel\tportXP\tcacheXP10\tportMaterials\tcacheInputs\tcacheAltStructs\tcacheTicks\tportObjectId\tportItemId");
  while((line=r.readLine())!=null){
   if(line.isEmpty()||line.startsWith("#"))continue;String[] f=line.split("\t");
   HObject o=HObject.valueOf(f[0]);int id=Integer.parseInt(f[1]);
   ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   StringBuilder ci=new StringBuilder(),ca=new StringBuilder();
   for(int i=0;i<10;i++){int it=d.getCSOpcode(2655+i,0),am=d.getCSOpcode(2665+i,0);if(it>0)ci.append(it).append('(').append(nm(it)).append(")x").append(am).append(' ');
    int st=d.getCSOpcode(2675+i,0);if(st>0){RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(st);StringBuilder e=new StringBuilder();
     for(int k=0;k<10;k++){int x=m.getIntValue(2655+k),y=m.getIntValue(2665+k);if(x>0)e.append(x).append('(').append(nm(x)).append(")x").append(y).append(',');}
     ca.append(st).append('[').append(e).append("] ");}}
   System.out.println(f[0]+"\t"+id+"\t"+d.name+"\t"+o.getLevel()+"\t"+d.getCSOpcode(2645,0)+"\t"+o.getXP()+"\t"+d.getCSOpcode(2697,0)
     +"\t"+mats(o.getRequirements())+"\t"+ci.toString().trim()+"\t"+ca.toString().trim()+"\t"+d.getCSOpcode(5446,-1)+"\t"+o.getId()+"\t"+o.getItemId());}
  r.close();
 }
}
