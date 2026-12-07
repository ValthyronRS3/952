package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;
public class WmiyProbe15 {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    Map<String,Integer> names=new TreeMap<>();
    Set<Integer> ids=new TreeSet<>();
    for (int x=2980;x<=3080;x++) for (int y=9600;y<=9900;y++) {
      Region r=World.getRegion(new WorldTile(x,y,0).getRegionId(),true);
      for (int slot=0;slot<4;slot++) {
        WorldObject o=r.getObjectWithSlot(0,x&63,y&63,slot);
        if (o==null) continue;
        Native950MiningData.Rock row=Native950Mining.rock(o);
        if (row==null) continue;
        ids.add(o.getId());
        String n=o.getDefinitions().name;
        names.put(n+"#"+o.getId()+" out="+row.outputItem, names.getOrDefault(n+"#"+o.getId()+" out="+row.outputItem,0)+1);
      }
    }
    System.out.println("ids="+ids);
    for (Map.Entry<String,Integer> e: names.entrySet()) System.out.println(e.getValue()+"x "+e.getKey());
    // Also check Rock fields
    Native950MiningData.Rock sample=Native950MiningData.rock("copper rock");
    System.out.println("copper rock fields: "+sample);
    for (var f: sample.getClass().getFields()) System.out.println("  "+f.getName()+"="+f.get(sample));
  }
}
