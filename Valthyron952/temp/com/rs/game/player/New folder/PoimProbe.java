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
public class PoimProbe {
  static Object invOpts(ItemDefinitions d) {
    for (String n: new String[]{"inventoryOptions","options","groundOptions"}) {
      try { Field f=ItemDefinitions.class.getDeclaredField(n); f.setAccessible(true); return f.get(d);} catch(Exception e){}
    }
    return null;
  }
  static void dumpQuest(int key) throws Exception {
    Native950QuestCatalog.Quest q = Native950QuestCatalog.get(key);
    System.out.println("=== QUEST key="+key+" def="+q.id+" name="+q.name+" points="+q.points+" members="+q.members+" difficulty="+q.difficulty);
    for (Field f: q.getClass().getDeclaredFields()) {
      f.setAccessible(true); Object v=f.get(q);
      if (v instanceof List) {
        List<?> list=(List<?>)v;
        System.out.println(f.getName()+" size="+list.size());
        for (Object row: list) if (row instanceof int[]) System.out.println("  "+Arrays.toString((int[])row));
        else System.out.println("  "+row);
      } else if (v instanceof Map) {
        Map<?,?> m=(Map<?,?>)v;
        System.out.println("params size="+m.size());
        for (Map.Entry<?,?> e: new TreeMap<>(m).entrySet()) System.out.println("  param "+e.getKey()+"="+e.getValue());
      } else System.out.println(f.getName()+"="+v);
    }
  }
  static void scanNpcs(String[] needles) {
    System.out.println("--- npc defs ---");
    for (int id=0;id<40000;id++) {
      try {
        NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);
        if (d==null||d.name==null||d.name.isEmpty()) continue;
        String n=d.name.toLowerCase();
        for (String needle: needles) if (n.contains(needle.toLowerCase())) {
          System.out.println("npc "+id+" \""+d.name+"\" combat="+d.combatLevel+" menu="+Arrays.toString(d.menuOptions));
          break;
        }
      } catch (Throwable t) {}
    }
  }
  static void scanItems(int[] ids, String[] needles) {
    System.out.println("--- items ---");
    for (int id: ids) {
      try {
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
        System.out.println("item "+id+" "+d.getName()+" opts="+invOpts(d));
      } catch (Throwable t) {}
    }
    for (int id=13220;id<=13240;id++) {
      try {
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
        if (d==null||d.getName()==null||d.getName().isEmpty()) continue;
        System.out.println("item "+id+" "+d.getName());
      } catch (Throwable t) {}
    }
    for (int id=0;id<60000;id++) {
      try {
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
        if (d==null||d.getName()==null||d.getName().isEmpty()) continue;
        String n=d.getName().toLowerCase();
        for (String needle: needles) if (n.contains(needle.toLowerCase())) {
          System.out.println("item "+id+" "+d.getName()+" opts="+invOpts(d));
          break;
        }
      } catch (Throwable t) {}
    }
  }
  static void regionObjects(int x1,int y1,int x2,int y2,int plane,String nameNeedle) {
    System.out.println("--- objects "+x1+","+y1+".."+x2+","+y2+" p="+plane+" needle="+nameNeedle+" ---");
    for (int x=x1;x<=x2;x++) for (int y=y1;y<=y2;y++) {
      Region r=World.getRegion(new WorldTile(x,y,plane).getRegionId(), true);
      for (int slot=0;slot<4;slot++) {
        WorldObject o=r.getObjectWithSlot(plane,x&63,y&63,slot);
        if (o==null||o.getDefinitions()==null) continue;
        String nm=o.getDefinitions().name;
        if (nm==null) continue;
        if (nameNeedle==null||nm.toLowerCase().contains(nameNeedle.toLowerCase())||hasOpt(o,"Search")||hasOpt(o,"Open")||hasOpt(o,"Pick")||hasOpt(o,"Use"))
          if (nameNeedle!=null&&!nm.toLowerCase().contains(nameNeedle.toLowerCase())&&!nm.toLowerCase().contains("perils")&&!nm.toLowerCase().contains("rose")&&!nm.toLowerCase().contains("tent")&&!nm.toLowerCase().contains("bush")&&!nm.toLowerCase().contains("chest")&&!nm.toLowerCase().contains("oracle")&&!nm.toLowerCase().contains("ladder"))
            continue;
        if (nameNeedle==null) continue;
        System.out.println("obj "+o.getId()+" \""+nm+"\" @"+x+","+y+","+plane+" type="+o.getType()+" opts="+Arrays.toString(o.getDefinitions().options));
      }
    }
  }
  static boolean hasOpt(WorldObject o,String opt) {
    if (o.getDefinitions().options==null) return false;
    for (String s: o.getDefinitions().options) if (opt.equalsIgnoreCase(s)) return true;
    return false;
  }
  static void scanObjectIds(int[] ids) {
    System.out.println("--- object defs ---");
    for (int id: ids) {
      ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
      System.out.println("obj "+id+" \""+d.name+"\" opts="+Arrays.toString(d.options)+" varbit="+d.configFileId+" varp="+d.configId+" transforms="+Arrays.toString(d.transforms));
    }
  }
  static void findPlaced(int[] ids) {
    System.out.println("--- placements ---");
    Set<Integer> want=new HashSet<>();
    for (int i: ids) want.add(i);
    for (int rx=2900;rx<=3100;rx+=8) for (int ry=3400;ry<=3520;ry+=8) {
      Region r=World.getRegion(new WorldTile(rx,ry,0).getRegionId(), false);
      if (r==null) continue;
      for (int lx=0;lx<64;lx++) for (int ly=0;ly<64;ly++) for (int slot=0;slot<4;slot++) {
        WorldObject o=r.getObjectWithSlot(0,lx,ly,slot);
        if (o==null||!want.contains(o.getId())) continue;
        int x=(r.getRegionId()>>8)*64+lx, y=(r.getRegionId()&0xff)*64+ly;
        System.out.println("placed "+o.getId()+" @"+x+","+y+",0 type="+o.getType());
      }
    }
    for (int rx=2980;rx<=3040;rx+=8) for (int ry=9800;ry<=9900;ry+=8) {
      Region r=World.getRegion(new WorldTile(rx,ry,0).getRegionId(), false);
      if (r==null) continue;
      for (int lx=0;lx<64;lx++) for (int ly=0;ly<64;ly++) for (int slot=0;slot<4;slot++) {
        WorldObject o=r.getObjectWithSlot(0,lx,ly,slot);
        if (o==null||!want.contains(o.getId())) continue;
        int x=(r.getRegionId()>>8)*64+lx, y=(r.getRegionId()&0xff)*64+ly;
        System.out.println("placed "+o.getId()+" @"+x+","+y+",0 type="+o.getType());
      }
    }
  }
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    dumpQuest(136);
    scanNpcs(new String[]{"lakki","drorkar","bordiss","althric","arblenap","nurmof","baby icefiend","icefiend"});
    scanItems(new int[]{13227,13228,13229,13230,13231,13232,13233,13234,13235,13236,41216},
        new String[]{"knowledge of ice","dwarven key","icefiend net","wrecked tent","letter","crate","plans"});
    scanObjectIds(new int[]{30804,30805,30806,30807,30942,30962,30963,31002,31012,30803,30808,30809});
    findPlaced(new int[]{30804,30805,30806,30807,30942,30962,30963,31002,31012});
    regionObjects(2990,3495,3060,3510,0,"rose");
    regionObjects(2990,3495,3060,3510,0,"Perils");
    regionObjects(3005,3430,3025,3460,0,"bush");
    regionObjects(3005,3430,3025,3460,0,"crate");
    regionObjects(3010,3495,3025,3510,0,"tent");
    regionObjects(3010,3495,3025,3510,0,"Oracle");
    regionObjects(2990,9840,3010,9860,0,"ladder");
    regionObjects(3025,9840,3045,9865,0,"chest");
  }
}
