package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;
public class WmiyProbe6 {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    for (int id: new int[]{284,730,4233,5469,6512,6513,6514,6515,6663,6664,6665,15946,26276,27688}) {
      NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);
      System.out.println("npc "+id+" name="+d.getName()+" combat="+d.combatLevel+" opts="+Arrays.toString(d.menuOptions)
        +" varbit="+d.varbitId+" var="+d.varId+" transforms="+(d.transformTo==null?"null":Arrays.toString(d.transformTo)));
    }
    for (int id=25320;id<=25355;id++) {
      ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
      if (d==null||d.getName()==null||"null".equals(d.getName())) continue;
      String n=d.getName().toLowerCase();
      if (n.contains("high")||n.contains("ore bag")||n.contains("mining sites")||n.contains("gofannon")||n.contains("ornament")||n.contains("shop sign")||n.contains("wizard")||n.contains("broken")||n.contains("amulet"))
        System.out.println("item "+id+" "+d.getName()+" inv="+Arrays.toString(d.inventoryOptions));
    }
    System.out.println("--- Doric hut RS3 ---");
    for (int x=2945;x<=2970;x++) for (int y=3425;y<=3450;y++) for (int plane=0;plane<=3;plane++) {
      Region r=World.getRegion(new WorldTile(x,y,plane).getRegionId(), true);
      for (int slot=0;slot<4;slot++) {
        WorldObject o=r.getObjectWithSlot(plane,x&63,y&63,slot);
        if (o==null) continue;
        int id=o.getId();
        String n=o.getDefinitions().name;
        if ((id>=78040 && id<=78200) || id==78735 || (n!=null && (n.toLowerCase().contains("stair")||n.toLowerCase().contains("ladder")||n.toLowerCase().contains("anvil")||n.toLowerCase().contains("furnace")||n.toLowerCase().contains("rock")||n.toLowerCase().contains("cave")||n.toLowerCase().contains("door")||n.toLowerCase().contains("rubble")||n.toLowerCase().contains("sign"))))
          System.out.println(id+" "+n+" @"+x+","+y+","+plane+" t="+o.getType()+" rot="+o.getRotation()+" opts="+Arrays.toString(o.getDefinitions().options)+" transforms="+Arrays.toString(o.getDefinitions().transforms)+" cfgFile="+o.getDefinitions().configFileId);
      }
    }
    System.out.println("--- stairs/multilocs ---");
    for (int id=78045;id<=78060;id++) {
      ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
      System.out.println(id+" name="+d.name+" opts="+Arrays.toString(d.options)+" transforms="+Arrays.toString(d.transforms)+" cfgFile="+d.configFileId);
      if (d.transforms!=null) for (int t: d.transforms) if (t>0) {
        ObjectDefinitions td=ObjectDefinitions.getObjectDefinitions(t);
        System.out.println("  -> "+t+" "+td.name+" opts="+Arrays.toString(td.options));
      }
    }
    for (int id=78067;id<=78150;id++) {
      ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
      if (d.name==null||"null".equals(d.name)) continue;
      String n=d.name.toLowerCase();
      if (n.contains("stair")||n.contains("rock")||n.contains("rubble")||n.contains("cave")||n.contains("anvil")||n.contains("furnace")||n.contains("sign")||n.contains("door")||n.contains("ore"))
        System.out.println(id+" "+d.name+" opts="+Arrays.toString(d.options)+" cfgFile="+d.configFileId+" transforms="+Arrays.toString(d.transforms));
    }
  }
}
