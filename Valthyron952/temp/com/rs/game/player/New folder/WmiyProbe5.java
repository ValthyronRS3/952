package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;
public class WmiyProbe5 {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    // Find Doric NPC definitions and any multilocs
    for (int id: new int[]{284,730,4233,6512,6514,6663,6664,15946,26276,27688}) {
      NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);
      System.out.println("npc "+id+" name="+d.getName()+" opts="+Arrays.toString(d.options)+" transforms="+Arrays.toString(d.transforms)+" cfgFile="+d.configFileId+" size="+d.size);
    }
    // Search map for Doric-related objects by name in Falador/Doric area broader
    System.out.println("--- broader hut object names ---");
    Set<String> interesting=new HashSet<>(Arrays.asList("anvil","furnace","door","stairs","ladder","trapdoor","cave","rock"));
    for (int x=2930;x<=2980;x++) for (int y=3190;y<=3250;y++) for (int plane=0;plane<=3;plane++) {
      Region r=World.getRegion(new WorldTile(x,y,plane).getRegionId(), true);
      for (int slot=0;slot<4;slot++) {
        WorldObject o=r.getObjectWithSlot(plane,x&63,y&63,slot);
        if (o==null) continue;
        String n=o.getDefinitions().name;
        if (n==null) continue;
        String low=n.toLowerCase();
        for (String k: interesting) if (low.contains(k)) {
          System.out.println(o.getId()+" "+n+" @"+x+","+y+","+plane+" opts="+Arrays.toString(o.getDefinitions().options));
          break;
        }
      }
    }
    // Scan ALL regions for object 78040/78041/78111/78042 placements - expensive but limited
    System.out.println("--- global search for doric objects (sample regions) ---");
    int[] regions={11826,11827,12082,12083,11570,11571}; // Falador/Doric regions approx
    // Doric hut ~2951,3212 region id?
    WorldTile doric=new WorldTile(2951,3212,0);
    System.out.println("doric region="+doric.getRegionId());
    for (int rx=45;rx<=48;rx++) for (int ry=48;ry<=52;ry++) {
      int rid=(rx<<8)|ry;
      Region r=World.getRegion(rid, true);
      // walk the 64x64
      for (int lx=0;lx<64;lx++) for (int ly=0;ly<64;ly++) for (int plane=0;plane<=3;plane++) {
        for (int slot=0;slot<4;slot++) {
          WorldObject o=r.getObjectWithSlot(plane,lx,ly,slot);
          if (o==null) continue;
          int id=o.getId();
          if (id>=78040 && id<=78150 || id==78735) {
            int wx=(rid>>8)*64+lx, wy=(rid&0xff)*64+ly;
            System.out.println("FOUND "+id+" "+o.getDefinitions().name+" @"+wx+","+wy+","+plane+" region="+rid);
          }
        }
      }
    }
  }
}
