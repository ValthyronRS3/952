package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;import java.nio.file.*;import java.util.*;
/** Dumps every client-script param of selected Construction items/structs to locate where furniture XP and speed data live. Read-only. */
public final class Native950ConstructionParamProbe {
 public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
  int[] items=a.length>1?parse(a[1]):new int[]{960,8778,61929,61951,62547,62545,61977,62557,62565,62407,62583,62581,62015,55168,54444,54452,63190,1539,4819};
  for(int id:items){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println("ITEM "+id+" "+d.name+" stack="+d.isStackable());if(d.clientScriptData==null){System.out.println("  no params");continue;}TreeMap<Integer,Object> m=new TreeMap<>(d.clientScriptData);for(Map.Entry<Integer,Object> e:m.entrySet())System.out.println("  "+e.getKey()+"="+e.getValue());}
  for(int st:new int[]{33784,33785,33786,33787,53296,53297,53298,47491,47505}){RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(st);System.out.println("STRUCT "+st);if(m==null||m.getValues()==null){System.out.println("  null");continue;}TreeMap<Long,Object> t=new TreeMap<>(m.getValues());for(Map.Entry<Long,Object> e:t.entrySet())System.out.println("  "+e.getKey()+"="+e.getValue());}
  System.out.println("ENUM 8083");ClientScriptMap e=ClientScriptMap.getMap(8083);TreeMap<Long,Object> t=new TreeMap<>(e.getValues());for(Map.Entry<Long,Object> x:t.entrySet()){int id=((Number)x.getValue()).intValue();ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println("  "+x.getKey()+"="+id+" "+(d==null?"?":d.name+" cat="+d.getCSOpcode(2640,0)+" lvl="+d.getCSOpcode(2645,0)+" xp10="+d.getCSOpcode(2697,0)));}
  // scan: params whose value equals 58/580 on 61929 and 480/4800 on 61977
  ItemDefinitions c=ItemDefinitions.getItemDefinitions(61929),l=ItemDefinitions.getItemDefinitions(61977);if(c.clientScriptData!=null&&l.clientScriptData!=null)for(Map.Entry<Integer,Object> x:c.clientScriptData.entrySet()){Object o=l.clientScriptData.get(x.getKey());System.out.println("CMP "+x.getKey()+" chair="+x.getValue()+" larder="+o);}
 }
 static int[] parse(String s){String[] p=s.split(",");int[] r=new int[p.length];for(int i=0;i<p.length;i++)r[i]=Integer.parseInt(p[i].trim());return r;}
}
