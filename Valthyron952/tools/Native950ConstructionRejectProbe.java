package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;import java.nio.file.*;import java.util.*;
/** Names the TSV rows the table builder rejects and why. Read-only. */
public final class Native950ConstructionRejectProbe {
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));
  Set<Integer> loaded=new HashSet<>();
  for(Native950ConstructionTables.Row r:Native950ConstructionTables.rows())loaded.add(r.itemId);
  int rows=0;
  for(String[] c:Native950ConstructionAssets.rows("construction-fourthpass-950.tsv")){
   if(c.length<5)continue;rows++;int id=Integer.parseInt(c[0]);
   if(loaded.contains(id))continue;
   ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   StringBuilder why=new StringBuilder();
   if(!Native950ConstructionAssets.item(id))why.append("product not pinned/valid; ");
   if(d!=null&&d.loaded){
    if(d.getCSOpcode(2640,0)!=22)why.append("category=").append(d.getCSOpcode(2640,0)).append("; ");
    int lvl=d.getCSOpcode(2645,0);if(lvl<1||lvl>120)why.append("level=").append(lvl).append("; ");
    if(d.getCSOpcode(5446,-1)<1&&c.length<6)why.append("no ticks; ");
    for(int i=0;i<10;i++){int it=d.getCSOpcode(2655+i,0);
     if(it>0&&!Native950ConstructionAssets.item(it))why.append("input ").append(it).append(" (").append(name(it)).append(") unpinned; ");
     int st=d.getCSOpcode(2675+i,0);
     if(st>0&&!Native950ConstructionAssets.pin("struct",st))why.append("struct ").append(st).append(" unpinned; ");
     if(st>0&&Native950ConstructionAssets.pin("struct",st)){RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(st);
      boolean nail=false;for(int n=0;n<10;n++){int mi=m.getIntValue(2655+n);if(mi>0&&Native950ConstructionTables.isNail(mi))nail=true;}
      if(!nail)why.append("struct ").append(st).append(" is not a nail struct; ");}}
    for(int i=0;i<3;i++){int t=d.getCSOpcode(2650+i,0);
     if(t>0&&!Native950ConstructionAssets.item(t))why.append("tool ").append(t).append(" unpinned; ");}
   } else why.append("definition not loaded; ");
   System.out.println("REJECT\t"+id+"\t"+c[4]+"\t"+(why.length()==0?"unknown":why));
  }
  System.out.println("tsv rows="+rows+" loaded="+loaded.size());
 }
 static String name(int id){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);return d==null||d.name==null?"?":d.name;}
}
