package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import java.nio.file.Paths;
import java.util.*;
public class WmiyProbe11 {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    for (int id=25320;id<=25360;id++) {
      ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
      if (d==null||d.getName()==null||"null".equals(d.getName())) continue;
      System.out.println(id+" "+d.getName()+" inv="+Arrays.toString(d.inventoryOptions));
    }
    // Mine area copper/tin rock sample IDs - look up copper rock / tin rock
    for (String name: new String[]{"copper rock","tin rock","Copper ore rocks","Tin ore rocks"}) {
      Native950MiningData.Rock r=Native950MiningData.rock(name);
      System.out.println("rock '"+name+"' -> "+(r==null?"null":("out="+r.outputItem+" lvl="+r.level)));
    }
    // Sample object ids for copper/tin near known mines
    int[][] samples={{3015,3445},{2985,3145},{3180,3370},{3285,3365},{3045,9755},{3025,9740}};
    for (int[] t: samples) {
      com.rs.game.Region reg=com.rs.game.World.getRegion(new com.rs.game.WorldTile(t[0],t[1],0).getRegionId(),true);
      for (int x=t[0]-15;x<=t[0]+15;x++) for (int y=t[1]-15;y<=t[1]+15;y++) {
        for (int slot=0;slot<4;slot++) {
          com.rs.game.WorldObject o=reg.getObjectWithSlot(0,x&63,y&63,slot);
          if (o==null||o.getDefinitions().name==null) continue;
          String n=o.getDefinitions().name.toLowerCase();
          if ((n.contains("copper")||n.contains("tin")) && o.getDefinitions().options!=null && "Mine".equals(o.getDefinitions().options[0]))
            System.out.println("rock "+o.getId()+" "+o.getDefinitions().name+" @"+x+","+y);
        }
        // refresh region when crossing
        if ((x&63)==0||(y&63)==0) reg=com.rs.game.World.getRegion(new com.rs.game.WorldTile(x,y,0).getRegionId(),true);
      }
    }
  }
}
