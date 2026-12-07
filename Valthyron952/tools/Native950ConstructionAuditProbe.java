package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;import java.nio.file.*;import java.security.MessageDigest;import java.util.*;
/** Fourth-pass Construction audit probe: dumps every current-cache Construction production item (param 2640 == 22), the sawmill/workbench scenery and the sawmill NPCs. Read-only. */
public final class Native950ConstructionAuditProbe {
 static String sha(int index,int group,int file)throws Exception{byte[] b=Cache.STORE.getIndexes()[index].getFile(group,file);if(b==null)return "ABSENT";StringBuilder h=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(b))h.append(String.format("%02x",v&255));return h.toString();}
 static String item(int id)throws Exception{return sha(19,id>>>8,id&255);}static String obj(int id)throws Exception{return sha(16,id>>>8,id&255);}static String npc(int id)throws Exception{return sha(18,id>>>7,id&127);}static String struct(int id)throws Exception{return sha(22,id>>>5,id&31);}static String seq(int id)throws Exception{return sha(20,id>>>7,id&127);}
 static String name(int id){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);return d==null||!d.loaded?"?":d.name;}
 public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));int max=a.length>1?Integer.parseInt(a[1]):70000;
  System.out.println("# CONSTRUCTION PRODUCTS (param 2640==22): id\tname\tlevel(2645)\txp10(2697)\tcount(2653)\tinputs(2655..:2665..)\taltStructs(2675..)\ttools(2650..)\tstackable\tsha");
  int products=0;Set<Integer> structs=new TreeSet<>();Set<Integer> inputs=new TreeSet<>();
  for(int id=0;id<max;id++){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);if(d==null||!d.loaded||d.isNoted()||d.isLended())continue;if(d.getCSOpcode(2640,0)!=22)continue;products++;StringBuilder in=new StringBuilder(),alt=new StringBuilder(),tools=new StringBuilder();
   for(int i=0;i<10;i++){int it=d.getCSOpcode(2655+i,0),am=d.getCSOpcode(2665+i,0);if(it>0){in.append(it).append('(').append(name(it)).append(")x").append(am).append(' ');inputs.add(it);}int st=d.getCSOpcode(2675+i,0);if(st>0){alt.append(st).append(' ');structs.add(st);}}
   for(int i=0;i<3;i++){int t=d.getCSOpcode(2650+i,0);if(t>0)tools.append(t).append('(').append(name(t)).append(") ");}
   System.out.println(id+"\t"+d.name+"\t"+d.getCSOpcode(2645,0)+"\t"+d.getCSOpcode(2697,0)+"\t"+d.getCSOpcode(2653,0)+"\t"+in+"\t"+alt+"\t"+tools+"\t"+d.isStackable()+"\t"+item(id));}
  System.out.println("# products="+products);
  System.out.println("# ALT STRUCTS: struct\tsha\tentries(2655+n:2665+n)");
  for(int st:structs){RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(st);StringBuilder s=new StringBuilder();for(int n=0;n<10;n++){int it=m.getIntValue(2655+n),am=m.getIntValue(2665+n);if(it>0)s.append(it).append('(').append(name(it)).append(")x").append(am).append(' ');}System.out.println(st+"\t"+struct(st)+"\t"+s);}
  System.out.println("# INPUT ITEMS: id\tname\tstackable\tsha");for(int it:inputs)System.out.println(it+"\t"+name(it)+"\t"+ItemDefinitions.getItemDefinitions(it).isStackable()+"\t"+item(it));
  System.out.println("# EXTRA ITEMS (params 2640/2645/2697 + sha)");
  for(int id:new int[]{960,8778,8780,8782,54860,54862,54864,54866,54868,54870,63190,1511,1521,1519,6333,1517,40285,6332,1515,1513,29556,63188,63189,1539,4819,4820,4821,4822,4823,4824,2347,8794,8790,2353,8784,8786,3420,1761,1775,8788,51022,9625,30037,53604}){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);if(d==null||!d.loaded){System.out.println(id+"\tABSENT");continue;}StringBuilder in=new StringBuilder();for(int i=0;i<10;i++){int it=d.getCSOpcode(2655+i,0),am=d.getCSOpcode(2665+i,0);if(it>0)in.append(it).append('(').append(name(it)).append(")x").append(am).append(' ');}System.out.println(id+"\t"+d.name+"\tcat="+d.getCSOpcode(2640,0)+"\tlvl="+d.getCSOpcode(2645,0)+"\txp10="+d.getCSOpcode(2697,0)+"\tcount="+d.getCSOpcode(2653,0)+"\tin="+in+"\tstack="+d.isStackable()+"\t"+item(id));}
  System.out.println("# OBJECTS: id\tname\toptions\tsizeX\tsizeY\ttransforms\tsha");
  for(int id:new int[]{139147,139586,139148,139146,138127,138128,138129,125052,125265,89769,13704,13705,13706,13707,13708,15439,139706,139707,139708,140149,140150}){ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);System.out.println(id+"\t"+d.name+"\t"+Arrays.toString(d.options)+"\t"+d.sizeX+"\t"+d.sizeY+"\t"+(d.transforms==null?"-":d.transforms.length+"@"+d.configFileId+"/"+d.configId)+"\t"+obj(id));}
  System.out.println("# NPCS: id\tname\toptions\tsha");
  for(int id:new int[]{4250,12239,20309,18560,22674,42,5152,4247,6715,20105,14862,22768,4248,5262,28957}){NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);System.out.println(id+"\t"+d.name+"\t"+Arrays.toString(d.menuOptions)+"\t"+npc(id));}
  System.out.println("# SEQUENCES: 3683 3652 3645 sha");for(int id:new int[]{3683,3652,3645,899,898}){System.out.println(id+"\t"+seq(id));}
  System.out.println("# ENUM 8083 (tablet making list): ");try{ClientScriptMap m=ClientScriptMap.getMap(8083);System.out.println(m==null?"null":("size="+m.getValues().size()+" first="+m.getValues().values().iterator().next()));}catch(Throwable t){System.out.println("ERR "+t);}
 }
}
