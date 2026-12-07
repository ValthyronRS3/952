package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;import java.io.*;import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.security.MessageDigest;import java.util.*;
/**
 * Fourth-pass Construction pin generator. Read-only.
 * Reads resources/native950/construction-fourthpass-950.tsv, walks every product's cache definition and
 * emits resources/native950/construction-fourthpass-950.properties with one SHA-256 pin per cache asset:
 *   item.<id>      every product, every fixed input, every alternative-struct member, every tool,
 *                  every sawmill-operator log/plank pair, the Barlak bones, coins, the boost items
 *                  and every "Furniture plans: ..." unlock item
 *   object.<id>    furniture workbenches, POH workbenches, legacy workbenches, sawmills
 *   npc.<id>       sawmill operators / plank makers / Bill, Barlak
 *   struct.<id>    every alternative-ingredient struct referenced by a shipped row
 *   sequence.<id>  the build animation
 * It also prints a VERIFY block: TSV xp vs cache param 2697/10 for every cache-sourced row, and the
 * inventory options of the furniture-plan items.
 * Usage: Native950ConstructionPinProbe <cachePath> <worktreeRoot>
 */
public final class Native950ConstructionPinProbe {
 static String sha(int index,int group,int file){try{byte[] b=Cache.STORE.getIndexes()[index].getFile(group,file);if(b==null)return null;StringBuilder h=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(b))h.append(String.format("%02x",v&255));return h.toString();}catch(Exception e){return null;}}
 static String pin(String kind,int id){
  switch(kind){case "item":return sha(19,id>>>8,id&255);case "object":return sha(16,id>>>8,id&255);
   case "npc":return sha(18,id>>>7,id&127);case "struct":return sha(22,id>>>5,id&31);
   case "sequence":return sha(20,id>>>7,id&127);default:throw new IllegalArgumentException(kind);}
 }
 static String name(int id){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);return d==null||!d.loaded||d.name==null?"?":d.name;}
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));Path root=Paths.get(a[1]);
  Path tsv=root.resolve("resources/native950/construction-fourthpass-950.tsv");
  TreeSet<Integer> items=new TreeSet<>(),structs=new TreeSet<>();
  List<String> verify=new ArrayList<>();int rows=0;
  for(String line:Files.readAllLines(tsv,StandardCharsets.UTF_8)){
   if(line.isEmpty()||line.startsWith("#"))continue;String[] c=line.split("\t");
   int id=Integer.parseInt(c[0]);String family=c[1];double xp=Double.parseDouble(c[2]);String source=c[3];rows++;
   ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   if(d==null||!d.loaded)throw new IllegalStateException("Unloaded product "+id);
   if(d.getCSOpcode(2640,0)!=22)throw new IllegalStateException("Product "+id+" is not production category 22");
   items.add(id);
   for(int i=0;i<3;i++){int t=d.getCSOpcode(2650+i,0);if(t>0)items.add(t);}
   for(int i=0;i<10;i++){int it=d.getCSOpcode(2655+i,0);if(it>0)items.add(it);
    int st=d.getCSOpcode(2675+i,0);if(st>0){structs.add(st);RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(st);
     for(int n=0;n<10;n++){int member=m.getIntValue(2655+n);if(member>0)items.add(member);}}}
   int cacheXp10=d.getCSOpcode(2697,0);
   if("cache".equals(source)){
    if(Math.abs(cacheXp10/10.0-xp)>0.0001)verify.add("MISMATCH\t"+id+"\t"+name(id)+"\tTSV="+xp+"\tcache="+cacheXp10/10.0);
   }else if(cacheXp10>0)verify.add("UNEXPECTED-CACHE-XP\t"+id+"\t"+name(id)+"\tcache="+cacheXp10/10.0);
   if(d.getCSOpcode(2645,0)<1||d.getCSOpcode(2645,0)>120)verify.add("BAD-LEVEL\t"+id+"\t"+d.getCSOpcode(2645,0));
   if(family.isEmpty())verify.add("BAD-FAMILY\t"+id);
  }
  // Sawmill-operator logs and planks, Barlak bones, coins, hidden-boost items, special logs.
  for(int id:new int[]{995,1511,1521,1519,6333,1517,40285,6332,1515,1513,29556,58250,
                       960,8778,54860,8780,54862,54864,8782,54866,54868,54870,63190,
                       10976,10977,9625,32633,32634,26573,26574,26575,26576,32271,15289,15290,
                       1539,4819,4820,4821,4822,4823,4824,2347,8794,30037,56718,3420,54460})items.add(id);
  // Every unnoted "Furniture plans: ..." unlock item.
  TreeSet<Integer> plans=new TreeSet<>();
  for(int id=0;id<80000;id++){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   if(d==null||!d.loaded||d.name==null||d.isNoted()||d.isLended())continue;
   if(d.name.startsWith("Furniture plans: ")){plans.add(id);items.add(id);}}
  int[] objects={139147,139586,138127,138128,138129,139148,125052,125053,125054,13704,13705,13706,13707,13708};
  int[] npcs={4250,20309,18560,22674,42,5152,5828};
  int[] sequences={3683};  // only the build animation is actually used; 11902/11903 had no derivation
  StringBuilder out=new StringBuilder();
  out.append("# Fourth-pass Construction cache pins (SHA-256 of the raw definition bytes).\n");
  out.append("# Generated by tools/Native950ConstructionPinProbe.java against the read-only 950 cache.\n");
  out.append("# Index/shift: item 19/8, object 16/8, npc 18/7, struct 22/5, sequence 20/7.\n");
  int written=0;
  for(int id:items){String h=pin("item",id);if(h==null)throw new IllegalStateException("Absent item "+id);out.append("item.").append(id).append('=').append(h).append('\n');written++;}
  for(int id:objects){String h=pin("object",id);if(h==null)throw new IllegalStateException("Absent object "+id);out.append("object.").append(id).append('=').append(h).append('\n');written++;}
  for(int id:npcs){String h=pin("npc",id);if(h==null)throw new IllegalStateException("Absent npc "+id);out.append("npc.").append(id).append('=').append(h).append('\n');written++;}
  for(int id:structs){String h=pin("struct",id);if(h==null)throw new IllegalStateException("Absent struct "+id);out.append("struct.").append(id).append('=').append(h).append('\n');written++;}
  for(int id:sequences){String h=pin("sequence",id);if(h==null)throw new IllegalStateException("Absent sequence "+id);out.append("sequence.").append(id).append('=').append(h).append('\n');written++;}
  Files.write(root.resolve("resources/native950/construction-fourthpass-950.properties"),out.toString().getBytes(StandardCharsets.UTF_8));
  System.out.println("rows="+rows+" items="+items.size()+" objects="+objects.length+" npcs="+npcs.length+" structs="+structs.size()+" sequences="+sequences.length+" pins="+written);
  System.out.println("OBJ\tid\tname\toptions\tsize");
  for(int id:objects){ObjectDefinitions o=ObjectDefinitions.getObjectDefinitions(id);
   System.out.println("OBJ\t"+id+"\t"+o.name+"\t"+Arrays.toString(o.options)+"\t"+o.sizeX+"x"+o.sizeY);}
  System.out.println("PLAN\tid\tname\toptions");
  for(int id:plans){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   System.out.println("PLAN\t"+id+"\t"+d.name+"\t"+Arrays.toString(d.inventoryOptions));}
  System.out.println("VERIFY issues="+verify.size());
  for(String v:verify)System.out.println(v);
 }
}
