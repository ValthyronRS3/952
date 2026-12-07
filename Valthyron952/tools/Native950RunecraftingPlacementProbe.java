import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/**
 * Fourth-pass Runecrafting audit probe #3: remaining world placements
 * (necromantic temple, time ruins, abyss rift ring, wicked-hood/outfit metadata)
 * plus pins for the ids the first two probes did not cover.
 */
public class Native950RunecraftingPlacementProbe {

 static final Set<Integer> WANTED = new HashSet<>(Arrays.asList(
   127380,127381,127382,127383,132565,132566,132582,132584,132523,132524,132613,
   109425,109428,109429,2476,26844,26845,26847,6948,7171,116736,85951,2464,30529,30530,
   7129,7130,7131,7132,7133,7134,7135,7136,7137,7138,7139,7140,7141,
   7154,7156,7158,7159,7161,7162,7164,7165,7166,7167,7168,7169,7170,2471,2472,2473,2474,2475,2477,2458,2459,2460,2461,2462));

 // label, centre x, centre y, radius
 static final Object[][] AREAS = {
  {"Necromantic temple",1220,1780,60},
  {"Necromantic temple alt",3300,6100,60},
  {"Time ruins Anachronia wide",3810,4470,80},
  {"Time temple",3614,4900,60},
  {"Abyss inner ring",3039,4832,28},
  {"Abyss outer ring",3039,4832,60},
  {"Menaphos fountain",3086,2697,40},
  {"Ourania cave entrance",2453,3232,25},
  {"Mage of Zamorak wilderness",3106,3558,20}};

 public static void main(String[] args) throws Exception {
  System.setProperty("native950.spawns","false");
  Cache.initFlatReadOnly(Paths.get(args[0]));

  System.out.println("=== NECROMANTIC / TIME / ABYSS OBJECT DEFINITIONS");
  for (int id : new int[]{127380,127381,127382,127383,132565,132566,132582,132523,132524,132613,116736,7171,6948}) {
   ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
   System.out.println("OBJDEF " + id + " loaded=" + d.loaded + " name=" + d.name + " size=" + d.sizeX + "x" + d.sizeY
     + " options=" + Arrays.toString(d.options) + " transforms=" + Arrays.toString(d.transforms)
     + " varbit=" + d.configFileId + " varp=" + d.configId);
  }

  System.out.println("=== OUTFIT / HOOD ITEM METADATA");
  for (int id : new int[]{21484,21485,21486,21487,21516,21517,21518,21519,22332,24208,24209,24210,24211,
    32342,32343,32344,32345,32346,32347,32348,32349,32350,32351,32352,32353,32354,32355,32356,32357,32358,32359,32360,32361,
    13630,13631,13632,13633,13634,13635,13636,13637,13638,13639,13640,13641,13642,40354,13629,5523,5525}) {
   ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
   System.out.println("ITEMDEF " + id + " name=" + d.getName() + " equipSlot=" + d.equipSlot
     + " invOptions=" + Arrays.toString(d.inventoryOptions)
     + " params=" + (d.clientScriptData == null ? "{}" : new TreeMap<Integer,Object>(d.clientScriptData)));
  }

  System.out.println("=== AREA SWEEPS");
  for (Object[] a : AREAS) {
   String label = (String) a[0];
   int cx = (Integer) a[1], cy = (Integer) a[2], r = (Integer) a[3];
   Set<Integer> regions = new LinkedHashSet<>();
   for (int x = cx - r; x <= cx + r; x += 8) for (int y = cy - r; y <= cy + r; y += 8) regions.add(((x >> 6) << 8) | (y >> 6));
   List<WorldObject> objects = new ArrayList<>();
   for (int region : regions) { try { List<WorldObject> l = World.getRegion(region, true).getAllObjects(); if (l != null) objects.addAll(l); } catch (Throwable t) { } }
   int shown = 0;
   for (WorldObject o : objects) {
    if (Math.abs(o.getX() - cx) > r || Math.abs(o.getY() - cy) > r) continue;
    ObjectDefinitions d = o.getDefinitions();
    String n = d.name == null ? "" : d.name.toLowerCase(Locale.ROOT);
    if (!WANTED.contains(o.getId()) && !(n.endsWith(" altar") || n.endsWith(" ruins") || n.endsWith(" rift") || n.equals("charger") || n.equals("fountain") || n.equals("portal"))) continue;
    System.out.println("AREA " + label + " OBJ " + o.getId() + " " + o.getX() + "," + o.getY() + "," + o.getPlane()
      + " type=" + o.getType() + " rot=" + o.getRotation() + " size=" + d.sizeX + "x" + d.sizeY + " " + d.name + " " + Arrays.toString(d.options));
    shown++;
   }
   System.out.println("AREA " + label + " hits=" + shown);
  }

  System.out.println("=== EXTRA PINS");
  for (int id : new int[]{127380,127381,127382,127383,132523,132524,132613,132582}) pin("object", 16, 8, id);
  for (int id : new int[]{21516,21517,21518,21519,24208,24209,24210,24211,5523,55340,58454,58455,58456,47661,
    32347,32348,32349,32350,32351,32352,32353,32354,32355,32356,13630,13631,13632,13633,13634,13635,13636,13637,13638,13639,13640,13641,13642,40354,13629,21773,21774}) pin("item", 19, 8, id);
  for (int id : new int[]{2257,2258,2259,2261,24243,24244}) pin("npc", 18, 7, id);
  for (int id : new int[]{2965,2966,2967,2968,2969,2970,2971,2972,2973,2974,2975,2976,2977,2978,2979,2980,2981,2982,2983,2984,2985,2986,2987,2988,2989,2990,2991,2992,2993,2994,2995,2996,
    51240,51241,51242,51243,9718,51220,51221,51222,51223,51224,51225,51226,51227,51228,51229,51230,51231,51232,51233,51234,51235,51236,51237,51238,51239,51245}) pin("struct", 22, 5, id);
  System.exit(0);
 }

 static void pin(String kind, int index, int shift, int id) {
  try {
   byte[] raw = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
   if (raw == null) { System.out.println("# missing " + kind + "." + id); return; }
   StringBuilder hash = new StringBuilder();
   for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
   System.out.println(kind + "." + id + "=" + hash);
  } catch (Exception e) { System.out.println("# failed " + kind + "." + id + " " + e); }
 }
}
