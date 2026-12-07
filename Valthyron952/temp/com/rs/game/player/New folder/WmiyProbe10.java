package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import com.rs.game.*;
import java.lang.reflect.*;
import java.nio.file.Paths;
import java.util.*;
public class WmiyProbe10 {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    Native950QuestCatalog.Quest q = Native950QuestCatalog.get(3);
    Field varbits=q.getClass().getDeclaredField("varbits"); varbits.setAccessible(true);
    Field skills=q.getClass().getDeclaredField("skills"); skills.setAccessible(true);
    @SuppressWarnings("unchecked") List<int[]> vbs=(List<int[]>)varbits.get(q);
    @SuppressWarnings("unchecked") List<int[]> sk=(List<int[]>)skills.get(q);
    for (int[] r: vbs) System.out.println("varbit row="+Arrays.toString(r));
    for (int[] r: sk) System.out.println("skill row="+Arrays.toString(r));
    // Varbit related to stairs unlock - 10015, 10034, 10035 mapping to 9998 values
    for (int vb: new int[]{9998,10015,10019,10034,10035}) {
      VarBitDefinitions d=VarBitDefinitions.getClientVarpBitDefinitions(vb);
      System.out.println("vb "+vb+" baseVar="+d.baseVar+" start="+d.startBit+" end="+d.endBit);
    }
    // Stairs destination - check ObjectDefinitions for 78070
    ObjectDefinitions stairs=ObjectDefinitions.getObjectDefinitions(78070);
    System.out.println("stairs size="+stairs.sizeX+","+stairs.sizeY+" types?");
    // Search Native950ObjectDestinations style - look for climb destinations in dumps
    // Look for underground objects near Doric hut with different region - maybe instance
    // Check if 78041 anvils in cave area at 1624,5983 from pins (mapid 99?)
    System.out.println("--- mapid99 anvil area ---");
    for (int x=1610;x<=1640;x++) for (int y=5970;y<=6000;y++) {
      Region r=World.getRegion(new WorldTile(x,y,0).getRegionId(), true);
      for (int slot=0;slot<4;slot++) {
        WorldObject o=r.getObjectWithSlot(0,x&63,y&63,slot);
        if (o==null) continue;
        int id=o.getId();
        if ((id>=78040&&id<=78150)||id==78735) System.out.println(id+" "+o.getDefinitions().name+" @"+x+","+y+" opts="+Arrays.toString(o.getDefinitions().options));
      }
    }
    // Search for 78053 anywhere by scanning object-pins style: check every region that has map data - try reading RegionLoader
    // Broader: look at all objects named Rocks with Mine near 2958 with high y
    System.out.println("--- Rocks Mine near 2950 ---");
    for (int x=2930;x<=2980;x++) for (int y=3400;y<=3500;y++) for (int plane=0;plane<=3;plane++) {
      Region r=World.getRegion(new WorldTile(x,y,plane).getRegionId(), true);
      for (int slot=0;slot<4;slot++) {
        WorldObject o=r.getObjectWithSlot(plane,x&63,y&63,slot);
        if (o==null||o.getDefinitions().name==null) continue;
        if ("Rocks".equals(o.getDefinitions().name) && o.getDefinitions().options!=null && "Mine".equals(o.getDefinitions().options[0]))
          System.out.println(o.getId()+" Rocks @"+x+","+y+","+plane+" cfgFile="+o.getDefinitions().configFileId+" transforms="+Arrays.toString(o.getDefinitions().transforms));
      }
    }
  }
}
