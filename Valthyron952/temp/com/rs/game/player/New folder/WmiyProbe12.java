package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;
public class WmiyProbe12 {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    // Find copper/tin rock object ids from mining data pins
    Set<Integer> copper=new TreeSet<>(), tin=new TreeSet<>();
    // Scan falador dwarven mine area
    for (int x=3010;x<=3060;x++) for (int y=9720;y<=9800;y++) {
      Region r=World.getRegion(new WorldTile(x,y,0).getRegionId(),true);
      for (int slot=0;slot<4;slot++) {
        WorldObject o=r.getObjectWithSlot(0,x&63,y&63,slot);
        if (o==null||o.getDefinitions().name==null) continue;
        String n=o.getDefinitions().name.toLowerCase();
        if (n.contains("copper")&&o.getDefinitions().options!=null&&"Mine".equals(o.getDefinitions().options[0])) copper.add(o.getId());
        if (n.contains("tin")&&o.getDefinitions().options!=null&&"Mine".equals(o.getDefinitions().options[0])) tin.add(o.getId());
      }
    }
    // Rimmington
    for (int x=2960;x<=3000;x++) for (int y=3220;y<=3260;y++) {
      Region r=World.getRegion(new WorldTile(x,y,0).getRegionId(),true);
      for (int slot=0;slot<4;slot++) {
        WorldObject o=r.getObjectWithSlot(0,x&63,y&63,slot);
        if (o==null||o.getDefinitions().name==null) continue;
        String n=o.getDefinitions().name.toLowerCase();
        if (n.contains("copper")&&o.getDefinitions().options!=null&&"Mine".equals(o.getDefinitions().options[0])) { copper.add(o.getId()); System.out.println("rim "+o.getId()+" "+o.getDefinitions().name+" @"+x+","+y); }
        if (n.contains("tin")&&o.getDefinitions().options!=null&&"Mine".equals(o.getDefinitions().options[0])) { tin.add(o.getId()); System.out.println("rim "+o.getId()+" "+o.getDefinitions().name+" @"+x+","+y); }
      }
    }
    System.out.println("copper ids="+copper);
    System.out.println("tin ids="+tin);
    // Aksel tile free check near 3038,3343
    System.out.println("floor free aksel "+World.isFloorFree(0,3038,3343,1));
    System.out.println("floor free aksel alt "+World.isFloorFree(0,3039,3344,1));
    // Cave stairs destinations
    System.out.println("cave floor "+World.isFloorFree(0,1635,5987,1));
    System.out.println("hut floor near stairs "+World.isFloorFree(0,2958,3443,1));
    // Check 5469 options again / 6663
    for (int id: new int[]{5469,6663,6664}) {
      NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);
      System.out.println(id+" "+d.getName()+" opts="+Arrays.toString(d.menuOptions)+" size="+d.size);
    }
  }
}
