import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.*;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/**
 * Fourth-pass Runecrafting audit probe #2.
 *  - full Runecrafting skill guide (struct param 2215 == 12), no string filter
 *  - enum sweep for tables that reference rune / essence / talisman item ids
 *  - combination rune, necromancy rune and new-essence item definitions
 *  - floor-free arrival candidates around every altar / ruins / portal
 *  - SHA-256 pins (baseline conventions) for every id the plan will need
 */
public class Native950RunecraftingGuideProbe {

 static final int[] PIN_OBJECTS = {
  2452,2453,2454,2455,2456,2457,2458,2459,2460,2461,2462,2464,
  2465,2466,2467,2468,2469,2470,2471,2472,2473,2474,2475,2476,2477,
  2478,2479,2480,2481,2482,2483,2484,2485,2486,2487,2488,
  17010,30624,30529,30530,109425,109428,109429,26847,132565,132566,132584,132582,
  6948,7129,7130,7131,7132,7133,7134,7135,7136,7137,7138,7139,7140,7141,7171,85951,116736};
 static final int[] PIN_ITEMS = {
  1436,7936,55667,39806,
  554,555,556,557,558,559,560,561,562,563,564,565,566,9075,58450,
  4694,4695,4696,4697,4698,4699,
  1438,1440,1442,1444,1446,1448,1450,1452,1454,1456,1458,1460,1462,5516,13649,
  5525,5527,5529,5531,5533,5535,5537,5539,5541,5543,5545,5547,5549,5551,9106,13655,
  5509,5510,5511,5512,5513,5514,5515,6819,24204,24205,58451,58453,
  22332,5521,21484,21485,21486,21487,
  55337,55338,55339,52215,38450,38452,13625,39164,9765};
 static final int[] PIN_NPCS = {2260,6370,24241,24242,1001,2262,2263,2264,2265,8029,6362};
 static final int[] PIN_SEQ = {791,2750,2751,16700};
 static final int[] PIN_GFX = {186,187,188};

 // name, x, y, plane
 static final Object[][] TILES = {
  {"Air ruins",3126,3404,0},{"Air altar",2843,4833,0},{"Air portal",2841,4828,0},
  {"Mind ruins",2981,3513,0},{"Mind altar",2785,4840,0},{"Mind portal",2793,4827,0},
  {"Water ruins",3182,3157,0},{"Water altar",3483,4835,0},{"Water portal",3495,4832,0},
  {"Earth ruins",3305,3473,0},{"Earth altar",2657,4840,0},{"Earth portal",2655,4829,0},
  {"Fire ruins",3312,3254,0},{"Fire altar",2584,4837,0},{"Fire portal",2576,4846,0},
  {"Body ruins",3052,3444,0},{"Body altar",2522,4839,0},{"Body portal",2521,4833,0},
  {"Cosmic ruins",2407,4376,0},{"Cosmic altar",2141,4832,0},{"Cosmic portal",2121,4833,0},
  {"Cosmic portal2",2142,4812,0},{"Cosmic portal3",2142,4854,0},{"Cosmic portal4",2163,4833,0},
  {"Chaos ruins",3059,3590,0},{"Chaos altar",2270,4841,0},{"Chaos portal",2282,4837,0},
  {"Nature ruins",2868,3018,0},{"Nature altar",2399,4840,0},{"Nature portal",2400,4834,0},
  {"Law ruins",2857,3380,0},{"Law altar",2463,4831,0},{"Law portal",2464,4817,0},
  {"Death ruins",1860,4638,0},{"Death altar",2204,4835,0},{"Death portal",2208,4829,0},
  {"Blood stones",3560,9780,0},{"Blood altar",2461,4894,1},{"Blood portal",2468,4888,1},
  {"Soul ruins",2018,6877,0},{"Soul altar",1952,6686,0},{"Soul portal",1952,6669,0},{"Soul charger",1956,6688,0},
  {"Astral altar",2157,3863,0},{"Ourania altar",3315,4810,0},{"Time altar",3614,4905,0},{"Time portal",3615,4878,0}};

 public static void main(String[] args) throws Exception {
  System.setProperty("native950.spawns","false");
  Cache.initFlatReadOnly(Paths.get(args[0]));

  System.out.println("=== FULL RUNECRAFTING SKILL GUIDE (struct param 2215==12)");
  int lastStruct = Cache.STORE.getIndexes()[22].getLastArchiveId();
  List<String> guide = new ArrayList<>();
  for (int id = 0; id < (lastStruct + 1) * 32; id++) {
   RS3GeneralRequirementMap m;
   try { m = RS3GeneralRequirementMap.getMap(id); } catch (Throwable t) { continue; }
   if (m == null || m.getValues() == null || m.getValues().isEmpty()) continue;
   Object cat = m.getValues().get(2215L);
   if (cat == null) cat = m.getValues().get((long) 2215);
   if (!(cat instanceof Number) || ((Number) cat).intValue() != 12) continue;
   guide.add("GUIDE " + id + " " + new TreeMap<Long,Object>(m.getValues()));
  }
  for (String s : guide) System.out.println(s);
  System.out.println("GUIDE rows=" + guide.size());

  System.out.println("=== ENUM SWEEP (enums referencing rune/essence/talisman ids)");
  Set<Integer> marks = new HashSet<>();
  for (int r : new int[]{554,555,556,557,558,559,560,561,562,563,564,565,566,9075,58450,4694,4695,4696,4697,4698,4699,55337,55338,55339}) marks.add(r);
  int lastEnum = Cache.STORE.getIndexes()[17].getLastArchiveId();
  int enumHits = 0;
  for (int id = 0; id < (lastEnum + 1) * 256; id++) {
   com.rs.cache.loaders.rs3.RS3ClientScriptMap e;
   try { e = com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(id); } catch (Throwable t) { continue; }
   if (e == null || e.getValues() == null || e.getValues().isEmpty() || e.getValues().size() > 64) continue;
   int hit = 0;
   for (Map.Entry<Long,Object> en : e.getValues().entrySet()) {
    Object v = en.getValue();
    if (v instanceof Number && marks.contains(((Number) v).intValue())) hit++;
    Long k = en.getKey();
    if (k != null && marks.contains(k.intValue())) hit++;
   }
   if (hit >= 3) { System.out.println("ENUM " + id + " size=" + e.getValues().size() + " " + new TreeMap<Long,Object>(e.getValues())); enumHits++; }
  }
  System.out.println("ENUM hits=" + enumHits + " lastArchive=" + lastEnum);

  System.out.println("=== EXTRA ITEM DEFINITIONS");
  for (int id : new int[]{55337,55338,55339,55667,58453,52215,38450,38452,13625,39164,9765,5509,5510,5511,5512,5513,5514,5515,24204,24205,58451,6819,4694,4695,4696,4697,4698,4699,9106,5516,13649,22332}) {
   ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
   System.out.println("ITEMDEF " + id + " name=" + d.getName() + " stack=" + d.stackable + " equipSlot=" + d.equipSlot
     + " invOptions=" + Arrays.toString(d.inventoryOptions)
     + " params=" + (d.clientScriptData == null ? "{}" : new TreeMap<Integer,Object>(d.clientScriptData)));
  }

  System.out.println("=== FLOOR PROBE (5x5 around each anchor: F=free, X=blocked)");
  for (Object[] t : TILES) {
   String label = (String) t[0];
   int cx = (Integer) t[1], cy = (Integer) t[2], plane = (Integer) t[3];
   World.getRegion(new WorldTile(cx, cy, plane).getRegionId(), true);
   StringBuilder sb = new StringBuilder();
   for (int dy = 3; dy >= -3; dy--) {
    sb.append("\n  y=").append(cy + dy).append(" ");
    for (int dx = -3; dx <= 3; dx++) {
     boolean free;
     try { free = World.isFloorFree(plane, cx + dx, cy + dy); } catch (Throwable th) { free = false; }
     sb.append(free ? 'F' : 'X');
    }
   }
   System.out.println("FLOOR " + label + " anchor=" + cx + "," + cy + "," + plane + " area=" + Native950MapAreasProbeShim.areaType(cx, cy) + sb + "\n  x=" + (cx-3) + ".." + (cx+3));
  }

  System.out.println("=== PINS (sha256 of raw definition bytes)");
  for (int id : PIN_OBJECTS) pin("object", 16, 8, id);
  for (int id : PIN_ITEMS) pin("item", 19, 8, id);
  for (int id : PIN_NPCS) pin("npc", 18, 7, id);
  for (int id : PIN_SEQ) pin("sequence", 20, 7, id);
  for (int id : PIN_GFX) pin("graphic", 21, 8, id);
  for (int id : new int[]{2965,2966,2967,2968,2969,2970,2971,2972,2973,2974,2975,2976,2977,2978,2979,2980,2981,2982,2983,2984,2985,2986,2987,2988,2989,2990,2991,2992,2993,2994,2995,2996,2997,3000,3003,3009,10225,51240,51241,51242,51243,51250}) pin("struct", 22, 5, id);

  System.out.println("=== OBJECT NAME SWEEP (altar/ruins/rift/charger/pouch keywords)");
  int lastObj = Cache.STORE.getIndexes()[16].getLastArchiveId();
  for (int id = 0; id < (lastObj + 1) * 256; id++) {
   ObjectDefinitions d;
   try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { continue; }
   if (d == null || !d.loaded || d.name == null) continue;
   String n = d.name.toLowerCase(Locale.ROOT);
   if (!(n.endsWith(" altar") || n.endsWith(" ruins") || n.contains("rune altar") || n.equals("charger"))) continue;
   if (d.options == null) continue;
   boolean useful = false;
   for (String o : d.options) if (o != null && (o.contains("Craft") || o.contains("Enter") || o.contains("Charge"))) useful = true;
   if (!useful) continue;
   System.out.println("OBJSWEEP " + id + " " + d.name + " " + Arrays.toString(d.options) + " size=" + d.sizeX + "x" + d.sizeY
     + (d.transforms != null ? " transforms=" + Arrays.toString(d.transforms) : ""));
  }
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

/** Keeps the map-area lookup optional so the probe still runs if the helper signature differs. */
final class Native950MapAreasProbeShim {
 static int areaType(int x, int y) {
  try {
   Class<?> c = Class.forName("com.rs.game.player.client.Native950MapAreas");
   java.lang.reflect.Method m = c.getDeclaredMethod("resolvedAreaType", int.class, int.class);
   m.setAccessible(true);
   return (Integer) m.invoke(null, x, y);
  } catch (Throwable t) { return -999; }
 }
}
