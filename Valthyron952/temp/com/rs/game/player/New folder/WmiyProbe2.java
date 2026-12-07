package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import java.nio.file.Paths;
import java.util.*;
public class WmiyProbe2 {
  static void scanBox(int x1,int y1,int x2,int y2,int plane, String label) {
    System.out.println("--- "+label+" ---");
    for (int x=x1;x<=x2;x++) for (int y=y1;y<=y2;y++) {
      Region r=World.getRegion(new WorldTile(x,y,plane).getRegionId(), true);
      for (int slot=0;slot<4;slot++) {
        WorldObject o=r.getObjectWithSlot(plane,x&63,y&63,slot);
        if (o==null||o.getDefinitions()==null||o.getDefinitions().name==null) continue;
        String n=o.getDefinitions().name.toLowerCase();
        if (n.contains("anvil")||n.contains("furnace")||n.contains("stair")||n.contains("ladder")||n.contains("cave")||n.contains("rock")||n.contains("rubble")||n.contains("doorway")||n.contains("entrance")||n.contains("trapdoor"))
          System.out.println(o.getId()+" "+o.getDefinitions().name+" @"+x+","+y+","+plane+" t="+o.getType()+" opts="+Arrays.toString(o.getDefinitions().options));
      }
    }
  }
  static void findNpc(int id) {
    // scan common areas
    int[][] boxes={{2940,3205,2965,3225},{3030,3330,3060,3360},{3000,3320,3040,3360},{3170,3360,3200,3390},{3270,3350,3300,3380},{2960,3360,3000,3390},{3135,3400,3165,3430}};
    for (int[] b: boxes) {
      for (int x=b[0];x<=b[2];x+=1) for (int y=b[1];y<=b[3];y+=1) {
        World.getRegion(new WorldTile(x,y,0).getRegionId(), true);
      }
    }
  }
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    for (int id: new int[]{25324,25325,25326,25327,25328,25329,25330,25331,25334,25335,25336,25348,25349}) {
      ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
      System.out.println("item "+id+" "+d.getName()+" inv="+Arrays.toString(d.inventoryOptions)+" noted="+d.noted);
    }
    // Doric hut wider scan including plane 1 and underground
    scanBox(2945,3208,2958,3220,0,"hut0");
    scanBox(2945,3208,2958,3220,1,"hut1");
    // Doric's cave typical coords - wiki mentions stairs in hut. Try nearby underground regions
    // Falador castle west tower for Cerlyn
    scanBox(2954,3334,2968,3348,0,"falador west tower");
    // Artisans workshop SE Falador
    scanBox(3030,3330,3065,3355,0,"artisans");
    // Find NPCs by walking regions' NPC lists after loading
    int[][] areas={{2948,3212},{3035,3340},{2960,3340},{3180,3370},{3285,3365},{2975,3230},{3080,3420},{3150,3410}};
    Set<Integer> want=new HashSet<>(Arrays.asList(284,730,4233,5469,6512,6663,6664,15946,26276,27688));
    for (int[] t: areas) {
      int region=new WorldTile(t[0],t[1],0).getRegionId();
      World.getRegion(region,true);
      List<Integer> idxs=World.getRegion(region).getNPCsIndexes();
      if (idxs==null) continue;
      for (int idx: idxs) {
        NPC n=World.getNPCs().get(idx);
        if (n!=null && want.contains(n.getId()))
          System.out.println("spawn npc "+n.getId()+" "+n.getDefinitions().name+" @"+n.getX()+","+n.getY()+","+n.getPlane());
      }
    }
    // Also dump spawns.json for these
  }
}
