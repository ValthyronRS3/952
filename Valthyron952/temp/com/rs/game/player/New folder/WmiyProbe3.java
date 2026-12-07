package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.*;
public class WmiyProbe3 {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    for (int id: new int[]{78041,78042,78043,78044,78045,78046,78047,78048,78049,78050,11390,2782,2783}) {
      try {
        ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
        System.out.println("obj "+id+" name="+d.name+" opts="+Arrays.toString(d.options)+" transforms="+Arrays.toString(d.transforms)+" varbit="+d.configFileId+" varp="+d.configId);
      } catch (Throwable t) { System.out.println("obj "+id+" ERR"); }
    }
    // Find Doric anvil/furnace by scanning larger area and any object with dwarven/high-quality
    System.out.println("--- wide hut scan all objects ---");
    for (int x=2940;x<=2965;x++) for (int y=3200;y<=3230;y++) {
      for (int plane=0;plane<=3;plane++) {
        Region r=World.getRegion(new WorldTile(x,y,plane).getRegionId(), true);
        for (int slot=0;slot<4;slot++) {
          WorldObject o=r.getObjectWithSlot(plane,x&63,y&63,slot);
          if (o==null||o.getDefinitions()==null) continue;
          String n=o.getDefinitions().name;
          if (n==null) {
            if (o.getId()>=78000 && o.getId()<=78100) System.out.println("nullname "+o.getId()+" @"+x+","+y+","+plane+" t="+o.getType()+" transforms="+Arrays.toString(o.getDefinitions().transforms));
            continue;
          }
          String low=n.toLowerCase();
          if (low.contains("anvil")||low.contains("furnace")||low.contains("forge")||o.getId()==78041||low.contains("stair")||low.contains("ladder")||low.contains("cave")||low.contains("mine"))
            System.out.println(o.getId()+" "+n+" @"+x+","+y+","+plane+" t="+o.getType()+" opts="+Arrays.toString(o.getDefinitions().options));
        }
      }
    }
    // Search entire object defs for high-quality / doric / gofannon related
    System.out.println("--- object name scan ---");
    for (int id=77000;id<79000;id++) {
      try {
        ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
        if (d==null||d.name==null) continue;
        String n=d.name.toLowerCase();
        if (n.contains("anvil")||n.contains("furnace")||n.contains("ore rock")||n.contains("blocking")||n.contains("rubble")||n.contains("cave"))
          System.out.println("obj "+id+" "+d.name+" opts="+Arrays.toString(d.options));
      } catch (Throwable t) {}
    }
  }
}
