package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.*;
public class WmiyProbe4 {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    int[] ids={78040,78041,78042,78043,78044,78045,78046,78047,78048,78049,78050,78111,78735};
    for (int id: ids) {
      ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
      System.out.println(id+" name="+d.name+" opts="+Arrays.toString(d.options)+" transforms="+Arrays.toString(d.transforms)+" cfgFile="+d.configFileId+" cfg="+d.configId);
    }
    for (int vb: new int[]{9998,10015,10034,10035}) {
      VarBitDefinitions v=VarBitDefinitions.getClientVarpBitDefinitions(vb);
      System.out.println("varbit "+vb+" base="+v.baseVar+" bits="+v.startBit+"-"+v.endBit);
    }
    // Scan Doric area for any of these object IDs including multilocs with null names
    Set<Integer> want=new HashSet<>();
    for (int id=78040;id<=78150;id++) want.add(id);
    want.add(78735);
    System.out.println("--- placements near Doric ---");
    for (int x=2935;x<=2970;x++) for (int y=3195;y<=3235;y++) for (int plane=0;plane<=3;plane++) {
      Region r=World.getRegion(new WorldTile(x,y,plane).getRegionId(), true);
      for (int slot=0;slot<4;slot++) {
        WorldObject o=r.getObjectWithSlot(plane,x&63,y&63,slot);
        if (o==null) continue;
        if (want.contains(o.getId()) || (o.getId()>=78040 && o.getId()<=78200))
          System.out.println("place "+o.getId()+" name="+o.getDefinitions().name+" @"+x+","+y+","+plane+" t="+o.getType()+" rot="+o.getRotation());
      }
    }
    // Also check underground near 2950 - Doric cave
    System.out.println("--- underground scan ---");
    for (int x=2940;x<=2965;x++) for (int y=9800;y<=9850;y++) {
      Region r=World.getRegion(new WorldTile(x,y,0).getRegionId(), true);
      for (int slot=0;slot<4;slot++) {
        WorldObject o=r.getObjectWithSlot(0,x&63,y&63,slot);
        if (o==null) continue;
        if (want.contains(o.getId()) || (o.getDefinitions().name!=null && (o.getDefinitions().name.toLowerCase().contains("rock")||o.getDefinitions().name.toLowerCase().contains("stair")||o.getDefinitions().name.toLowerCase().contains("cave"))))
          System.out.println("ug "+o.getId()+" "+o.getDefinitions().name+" @"+x+","+y+" opts="+Arrays.toString(o.getDefinitions().options));
      }
    }
  }
}
