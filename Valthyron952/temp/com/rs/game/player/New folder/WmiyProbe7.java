package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;
public class WmiyProbe7 {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    // Find 78053 and 78088 and 78079 placements - scan regions around hut and underground
    // Stairs climb-down typically go to x,y-6400 or similar - try 2958, 3444-6400= - wait RS3 uses different
    // Often cave is same x,y on plane 0 underground map - Doric cave wiki says under hut
    // Search for 78053, 78079, 78088 globally in nearby region ids
    int hutRegion = new WorldTile(2958,3444,0).getRegionId();
    System.out.println("hut region="+hutRegion+" rx="+(hutRegion>>8)+" ry="+(hutRegion&0xff));
    // Scan regions around hut and common underground offsets
    int[][] centers={{2958,3444},{2958,9844},{2958,9044},{2958,10444},{4558,3444},{1558,9844}};
    for (int[] c: centers) {
      System.out.println("--- scan around "+c[0]+","+c[1]+" ---");
      for (int x=c[0]-20;x<=c[0]+20;x++) for (int y=c[1]-20;y<=c[1]+20;y++) {
        if (x<0||y<0||x>16000||y>16000) continue;
        Region r=World.getRegion(new WorldTile(x,y,0).getRegionId(), true);
        for (int slot=0;slot<4;slot++) {
          WorldObject o=r.getObjectWithSlot(0,x&63,y&63,slot);
          if (o==null) continue;
          int id=o.getId();
          if (id==78053||id==78079||id==78080||id==78088||id==78735||(id>=78079&&id<=78089))
            System.out.println(id+" "+o.getDefinitions().name+" @"+x+","+y+" opts="+Arrays.toString(o.getDefinitions().options)+" transforms="+Arrays.toString(o.getDefinitions().transforms)+" cfgFile="+o.getDefinitions().configFileId);
        }
      }
    }
    // Also search object-pins for 78053, 78079, 78088
    System.out.println("--- object transform names for 78042 (signpost stages) ---");
    ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(78042);
    for (int t: d.transforms) if (t>0) {
      ObjectDefinitions td=ObjectDefinitions.getObjectDefinitions(t);
      System.out.println(t+" "+td.name+" opts="+Arrays.toString(td.options));
    }
    // Quest catalog for key 3
    Native950QuestCatalog.Quest q = Native950QuestCatalog.get(3);
    System.out.println("quest name="+q.name+" def="+q.definition+" points="+q.points+" members="+q.members);
    System.out.println("varps="+q.varps+" varbits="+q.varbits);
    System.out.println("started="+q.started+" completed="+q.completed);
    System.out.println("skills="+q.skills);
    System.out.println("rewards texts:");
    for (int p: new int[]{7818,7819,7820,7821,7822,7823,7814,7816}) {
      try { System.out.println("  param "+p+"="+q.text(p)); } catch(Exception e) { System.out.println("  param "+p+" missing"); }
    }
  }
}
