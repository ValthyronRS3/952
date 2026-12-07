package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;import java.nio.file.*;import java.security.MessageDigest;import java.util.*;
/**
 * Fourth-pass Construction audit probe. Read-only. Emits one tab-separated block per section:
 *   PRODUCT  - every item whose production category param (2640) is 22 (Construction), with level (2645/23),
 *              base XP x10 (2697), output count (2653), craft ticks (5446), plan-gated flag (4135),
 *              interface group (2195), tools (2650..2652), fixed inputs (2655+n / 2665+n) and
 *              alternative-ingredient structs (2675+n), plus the SHA-256 of the raw item definition.
 *   STRUCT   - every alternative-ingredient struct referenced above.
 *   MAT      - every distinct input item.
 *   OBJ/NPC/SEQ/ENUM - the stations, plank sellers, animations and tablet enum the port needs.
 * Usage: Native950ConstructionFourthPassProbe <cachePath> [maxItemId]
 */
public final class Native950ConstructionFourthPassProbe {
 static String sha(int index,int group,int file){try{byte[] b=Cache.STORE.getIndexes()[index].getFile(group,file);if(b==null)return "ABSENT";StringBuilder h=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(b))h.append(String.format("%02x",v&255));return h.toString();}catch(Exception e){return "ABSENT";}}
 static String item(int id){return sha(19,id>>>8,id&255);}
 static String obj(int id){return sha(16,id>>>8,id&255);}
 static String npc(int id){return sha(18,id>>>7,id&127);}
 static String struct(int id){return sha(22,id>>>5,id&31);}
 static String seq(int id){return sha(20,id>>>7,id&127);}
 static String enu(int id){return sha(17,id>>>8,id&255);}
 static String name(int id){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);return d==null||!d.loaded||d.name==null?"?":d.name;}
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));int max=a.length>1?Integer.parseInt(a[1]):80000;
  Set<Integer> structs=new TreeSet<>(),mats=new TreeSet<>();int n=0;
  System.out.println("PRODUCT\tid\tname\tlevel\txp10\tcount\tticks\tplans\tgroup\ttools\tinputs\taltStructs\tstackable\tnoted\tsha");
  for(int id=0;id<max;id++){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   if(d==null||!d.loaded||d.isNoted()||d.isLended()||d.getCSOpcode(2640,0)!=22)continue;n++;
   StringBuilder in=new StringBuilder(),alt=new StringBuilder(),tools=new StringBuilder();
   for(int i=0;i<10;i++){int it=d.getCSOpcode(2655+i,0),am=d.getCSOpcode(2665+i,0);
    if(it>0){in.append(it).append('(').append(name(it)).append(")x").append(am).append(' ');mats.add(it);}
    int st=d.getCSOpcode(2675+i,0);if(st>0){alt.append(st).append(' ');structs.add(st);}}
   for(int i=0;i<3;i++){int t=d.getCSOpcode(2650+i,0);if(t>0)tools.append(t).append('(').append(name(t)).append(") ");}
   int noteId=-1;try{noteId=d.getCertId();}catch(Throwable t){}
   System.out.println("PRODUCT\t"+id+"\t"+d.name+"\t"+d.getCSOpcode(2645,0)+"\t"+d.getCSOpcode(2697,0)+"\t"+d.getCSOpcode(2653,0)
    +"\t"+d.getCSOpcode(5446,-1)+"\t"+d.getCSOpcode(4135,-1)+"\t"+d.getCSOpcode(2195,-1)+"\t"+tools.toString().trim()
    +"\t"+in.toString().trim()+"\t"+alt.toString().trim()+"\t"+d.isStackable()+"\t"+noteId+"\t"+item(id));}
  System.out.println("# products="+n);
  System.out.println("STRUCT\tid\tentries\tsha");
  for(int st:structs){RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(st);StringBuilder s=new StringBuilder();
   for(int i=0;i<10;i++){int it=m.getIntValue(2655+i),am=m.getIntValue(2665+i);if(it>0)s.append(it).append('(').append(name(it)).append(")x").append(am).append(' ');}
   System.out.println("STRUCT\t"+st+"\t"+s.toString().trim()+"\t"+struct(st));}
  System.out.println("MAT\tid\tname\tstackable\tsha");
  for(int it:mats)System.out.println("MAT\t"+it+"\t"+name(it)+"\t"+ItemDefinitions.getItemDefinitions(it).isStackable()+"\t"+item(it));
  System.out.println("OBJ\tid\tname\toptions\tsizeX\tsizeY\ttransform\tsha");
  for(int id:new int[]{139147,139586,139148,139146,139151,138127,138128,138129,125052,125265,89769,13704,13705,13706,13707,13708,15439,4875,2097,11666,66116,2031,84208,84217}){
   ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
   System.out.println("OBJ\t"+id+"\t"+(d==null?"?":d.name)+"\t"+(d==null?"":Arrays.toString(d.options))+"\t"+(d==null?0:d.sizeX)+"\t"+(d==null?0:d.sizeY)+"\t"+(d==null||d.transforms==null?"-":d.transforms.length+"@"+d.configFileId+"/"+d.configId)+"\t"+obj(id));}
  System.out.println("NPC\tid\tname\toptions\tsha");
  for(int id:new int[]{4250,12239,20309,18560,22674,42,5152,4247,6715,20105,14862,22768,4248,5262,28957,1041,7748,11202,15062}){
   NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);
   System.out.println("NPC\t"+id+"\t"+(d==null?"?":d.name)+"\t"+(d==null?"":Arrays.toString(d.menuOptions))+"\t"+npc(id));}
  System.out.println("SEQ\tid\tsha");
  for(int id:new int[]{3683,3652,3645,899,898,4702,11902,11903})System.out.println("SEQ\t"+id+"\t"+seq(id));
  System.out.println("ENUM\t8083\t"+enu(8083));
  ClientScriptMap e=ClientScriptMap.getMap(8083);
  if(e!=null)for(Map.Entry<Long,Object> x:new TreeMap<>(e.getValues()).entrySet()){int id=((Number)x.getValue()).intValue();ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   System.out.println("TABLET\t"+x.getKey()+"\t"+id+"\t"+(d==null||!d.loaded?"?":d.name)+"\tcat="+(d==null?-1:d.getCSOpcode(2640,0))+"\tlvl="+(d==null?-1:d.getCSOpcode(2645,0))+"\txp10="+(d==null?-1:d.getCSOpcode(2697,0))+"\t"+item(id));}
 }
}
