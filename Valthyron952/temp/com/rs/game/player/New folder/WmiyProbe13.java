package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import java.nio.file.Paths;
public class WmiyProbe13 {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    // Warm regions
    for (int x=3025;x<=3055;x++) for (int y=3330;y<=3360;y++) World.getRegion(new WorldTile(x,y,0).getRegionId(),true);
    for (int x=1615;x<=1645;x++) for (int y=5975;y<=6005;y++) World.getRegion(new WorldTile(x,y,0).getRegionId(),true);
    for (int x=2945;x<=2970;x++) for (int y=3425;y<=3455;y++) World.getRegion(new WorldTile(x,y,0).getRegionId(),true);
    System.out.println("search aksel area free tiles:");
    for (int y=3335;y<=3350;y++) for (int x=3030;x<=3050;x++)
      if (World.isFloorFree(0,x,y,1)) System.out.println("free "+x+","+y);
    System.out.println("search cave free:");
    for (int y=5980;y<=5995;y++) for (int x=1620;x<=1640;x++)
      if (World.isFloorFree(0,x,y,1)) System.out.println("cave free "+x+","+y);
    System.out.println("search hut free:");
    for (int y=3430;y<=3450;y++) for (int x=2950;x<=2965;x++)
      if (World.isFloorFree(0,x,y,1)) System.out.println("hut free "+x+","+y);
    // dwarven copper sample
    int count=0;
    for (int x=3010;x<=3060;x++) for (int y=9720;y<=9800;y++) {
      Region r=World.getRegion(new WorldTile(x,y,0).getRegionId(),true);
      for (int slot=0;slot<4;slot++) {
        WorldObject o=r.getObjectWithSlot(0,x&63,y&63,slot);
        if (o!=null && o.getDefinitions().name!=null && o.getDefinitions().name.toLowerCase().contains("copper") && o.getDefinitions().options!=null && "Mine".equals(o.getDefinitions().options[0])) {
          if (count++<5) System.out.println("dwarven "+o.getId()+" @"+x+","+y);
        }
      }
    }
    System.out.println("dwarven copper count="+count);
  }
}
