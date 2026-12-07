package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;import java.nio.file.*;import java.util.*;
/**
 * Fourth-pass audit: exhaustive search for a 950-cache home for post-rework furniture experience.
 * Scans every enum (index 17) and every struct (index 22) for a reference to the probe furniture items
 * (61929 Crude wooden chair = 58 xp on the wiki, 61977 Oak larder = 480 xp, 62079 Teak clock = 202 xp)
 * and prints any container that mentions them, plus any container holding the matching xp value.
 * Read-only. Usage: <cachePath> [maxEnum] [maxStruct]
 */
public final class Native950ConstructionXpSearchProbe {
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));
  int maxEnum=a.length>1?Integer.parseInt(a[1]):18000,maxStruct=a.length>2?Integer.parseInt(a[2]):70000;
  int[] wanted={61929,61977,62079,62051,61961};
  int[] wantedXp={58,480,202,117,360,580,4800,2020,1170,3600};
  Set<Integer> want=new HashSet<>(),wantXp=new HashSet<>();
  for(int w:wanted)want.add(w);for(int w:wantedXp)wantXp.add(w);
  System.out.println("# scanning enums 0.."+maxEnum);
  int enums=0;
  for(int id=0;id<maxEnum;id++){ClientScriptMap m;try{m=ClientScriptMap.getMap(id);}catch(Throwable t){continue;}
   if(m==null)continue;Map<Long,Object> v;try{v=m.getValues();}catch(Throwable t){continue;}if(v==null||v.isEmpty())continue;enums++;
   boolean hitKey=false,hitVal=false;
   for(Map.Entry<Long,Object> e:v.entrySet()){
    long k=e.getKey();Object o=e.getValue();
    if(want.contains((int)k))hitKey=true;
    if(o instanceof Number&&want.contains(((Number)o).intValue()))hitVal=true;}
   if(hitKey||hitVal){StringBuilder s=new StringBuilder();int shown=0;
    for(Map.Entry<Long,Object> e:new TreeMap<>(v).entrySet()){if(shown++>=12){s.append("...");break;}s.append(e.getKey()).append('=').append(e.getValue()).append(' ');}
    System.out.println("ENUM\t"+id+"\tsize="+v.size()+"\tkeyHit="+hitKey+"\tvalHit="+hitVal+"\t"+s);}}
  System.out.println("# enums with data="+enums);
  System.out.println("# scanning structs 0.."+maxStruct);
  int structsSeen=0;
  for(int id=0;id<maxStruct;id++){RS3GeneralRequirementMap m;try{m=RS3GeneralRequirementMap.getMap(id);}catch(Throwable t){continue;}
   if(m==null)continue;Map<Long,Object> v;try{v=m.getValues();}catch(Throwable t){continue;}if(v==null||v.isEmpty())continue;structsSeen++;
   boolean hit=false;
   for(Object o:v.values())if(o instanceof Number&&want.contains(((Number)o).intValue()))hit=true;
   if(hit){StringBuilder s=new StringBuilder();for(Map.Entry<Long,Object> e:new TreeMap<>(v).entrySet())s.append(e.getKey()).append('=').append(e.getValue()).append(' ');
    System.out.println("STRUCT\t"+id+"\t"+s);}}
  System.out.println("# structs with data="+structsSeen);
  System.out.println("# distinct params present on Construction (2640==22) items and how often:");
  TreeMap<Integer,int[]> counts=new TreeMap<>();
  for(int id=0;id<80000;id++){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   if(d==null||!d.loaded||d.isNoted()||d.isLended()||d.getCSOpcode(2640,0)!=22||d.clientScriptData==null)continue;
   for(Map.Entry<Integer,Object> e:d.clientScriptData.entrySet()){int[] c=counts.get(e.getKey());if(c==null)counts.put(e.getKey(),c=new int[]{0,0});c[0]++;
    if(e.getValue() instanceof Number&&wantXp.contains(((Number)e.getValue()).intValue()))c[1]++;}}
  for(Map.Entry<Integer,int[]> e:counts.entrySet())System.out.println("PARAM\t"+e.getKey()+"\tcount="+e.getValue()[0]+"\tmatchesProbeXpValue="+e.getValue()[1]);
 }
}
