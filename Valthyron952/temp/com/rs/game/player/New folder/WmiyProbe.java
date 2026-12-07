package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.*;
public class WmiyProbe {
  static Object invOpts(ItemDefinitions d) {
    for (String n: new String[]{"inventoryOptions","options","groundOptions"}) {
      try { Field f=ItemDefinitions.class.getDeclaredField(n); f.setAccessible(true); return f.get(d);} catch(Exception e){}
    }
    return null;
  }
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    Native950QuestCatalog.Quest q = Native950QuestCatalog.get(3);
    System.out.println("quest name="+q.name+" id="+q.id+" points="+q.points+" members="+q.members);
    for (Field f: q.getClass().getDeclaredFields()) {
      f.setAccessible(true); Object v=f.get(q);
      if (v instanceof List) {
        List<?> list=(List<?>)v;
        System.out.println(f.getName()+" size="+list.size());
        for (Object row: list) if (row instanceof int[]) System.out.println("  "+Arrays.toString((int[])row));
        else System.out.println("  "+row);
      } else if (v instanceof Map) {
        System.out.println(f.getName()+"="+v);
      } else System.out.println(f.getName()+"="+v);
    }
    System.out.println("--- items ---");
    String[] needles={"ore bag","mining sites map","high-quality","high quality","gofannon","wizard's diary","wizards diary","broken anvil","ornamental","shop sign"};
    for (int id=0;id<60000;id++) {
      try {
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
        if (d==null||d.getName()==null||d.getName().isEmpty()) continue;
        String n=d.getName().toLowerCase();
        for (String needle: needles) if (n.contains(needle)) {
          System.out.println("item "+id+" "+d.getName()+" opts="+invOpts(d));
          break;
        }
      } catch (Throwable t) {}
    }
    System.out.println("--- npcs ---");
    String[] nn={"doric","boric","aksel","cerlyn","living rock","elijah"};
    for (int id=0;id<40000;id++) {
      try {
        NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);
        if (d==null||d.name==null) continue;
        String n=d.name.toLowerCase();
        for (String needle: nn) if (n.contains(needle)) {
          System.out.println("npc "+id+" "+d.name+" combat="+d.combatLevel+" menu="+Arrays.toString(d.menuOptions));
          break;
        }
      } catch (Throwable t) {}
    }
    System.out.println("--- doric hut ---");
    for (int x=2945;x<=2960;x++) for (int y=3205;y<=3220;y++) {
      Region r=World.getRegion(new WorldTile(x,y,0).getRegionId(), true);
      for (int slot=0;slot<4;slot++) {
        WorldObject o=r.getObjectWithSlot(0,x&63,y&63,slot);
        if (o==null||o.getDefinitions()==null||o.getDefinitions().name==null) continue;
        String n=o.getDefinitions().name.toLowerCase();
        if (n.contains("anvil")||n.contains("furnace")||n.contains("stair")||n.contains("door")||n.contains("trap")||n.contains("cave")||n.contains("ladder")||n.contains("entrance"))
          System.out.println("hut "+o.getId()+" "+o.getDefinitions().name+" @"+x+","+y+" t="+o.getType()+" opts="+Arrays.toString(o.getDefinitions().options));
      }
    }
  }
}
