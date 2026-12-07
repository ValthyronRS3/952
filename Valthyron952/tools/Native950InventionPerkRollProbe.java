package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.player.actions.invention.InventionData.Perk;import java.nio.file.Paths;import java.util.*;
/** Read-only Monte Carlo of the gizmo roll: args cache level type(0/1/2) ancient(0/1) trials material-names(comma). */
public class Native950InventionPerkRollProbe{public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
 int level=Integer.parseInt(a[1]),type=Integer.parseInt(a[2]);boolean anc=a[3].equals("1");int n=Integer.parseInt(a[4]);String[] names=a[5].split(",");
 int[] slots=new int[names.length];for(int i=0;i<names.length;i++){slots[i]=-1;for(Native950InventionPerkData.MaterialDef d:Native950InventionPerkData.materials())if(d.name.equalsIgnoreCase(names[i].trim()+" components")||d.name.equalsIgnoreCase(names[i].trim()+" parts")||d.name.equalsIgnoreCase(names[i].trim()))slots[i]=d.index;if(slots[i]<0)throw new IllegalArgumentException(names[i]);}
 Map<String,Integer> c=new TreeMap<>();Random r=new Random(1);int fail=0;
 for(int t=0;t<n;t++){List<Perk> ps=Native950InventionPerkRoll.generate(level,type,slots,anc,r);if(ps.isEmpty()){fail++;continue;}String k=Native950InventionGizmos.describe(ps);c.merge(k,1,Integer::sum);}
 List<Map.Entry<String,Integer>> l=new ArrayList<>(c.entrySet());l.sort((x,y)->y.getValue()-x.getValue());
 System.out.printf("fail %.3f%%%n",100.0*fail/n);for(int i=0;i<Math.min(25,l.size());i++)System.out.printf("%7.3f%%  %s%n",100.0*l.get(i).getValue()/(n-fail),l.get(i).getKey());}}
