import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;

/** Fourth-pass Runecrafting audit probe: object/item/npc definitions, real map placements and skill-guide structs. */
public class Native950RunecraftingAuditProbe {
 static final int[] OBJECTS={2452,2453,2454,2455,2456,2457,2458,2459,2460,2461,2462,2463,2464,2465,2466,2467,2468,2469,2470,2471,2472,2473,2474,2475,2476,2477,
  2478,2479,2480,2481,2482,2483,2484,2485,2486,2487,2488,17010,134406,134435,30624,85951,30529,30530,109425,109429,109428,100058,132565,132566,132584,132523,132524,132613,
  26847,6948,7129,7130,7131,7132,7133,7134,7135,7136,7137,7138,7139,7140,7141,7171,7154,7156,7158,7159,7161,7162,7164,7165,7166,7167,7168,7169,7170,116736};
 static final int[] ITEMS={1436,7936,39806,55667,554,555,556,557,558,559,560,561,562,563,564,565,566,9075,21773,21774,58450,4694,4695,4696,4697,4698,4699,
  1438,1440,1442,1444,1446,1448,1450,1452,1454,1456,1458,1460,1462,5516,13649,5525,5527,5529,5531,5533,5535,5537,5539,5541,5543,5545,5547,5549,5551,9106,13655,
  5509,5510,5511,5512,5513,5514,5515,6819,24204,24205,58451,22332,5521,13629,13630,13631,13632,13633,13634,13635,13636,13637,13638,13639,13640,13641,13642,40354,
  21484,21485,21486,21487,32342,32343,32344,32345,32346,32357,32358,32359,32360,32361};
 static final int[] NPCS={2260,2753,2754,2755,6370,24241,24242,1001,2262,31651,2263,2264,2265,8029,14752,15278,6362};
 // name, centre x, centre y, plane, radius
 static final Object[][] AREAS={
  {"Air altar",2843,4833,0,30},{"Mind altar",2785,4840,0,30},{"Water altar",3483,4835,0,30},{"Earth altar",2657,4840,0,30},{"Fire altar",2584,4837,0,30},{"Body altar",2522,4839,0,30},
  {"Cosmic altar",2141,4832,0,30},{"Chaos altar",2270,4841,0,30},{"Nature altar",2399,4840,0,30},{"Law altar",2463,4831,0,30},{"Death altar",2204,4835,0,30},{"Blood altar",2461,4894,0,30},
  {"Soul altar",1952,6686,0,40},{"Time altar",3614,4905,0,40},{"Astral altar Lunar Isle",2158,3864,0,35},{"Ourania altar",3315,4810,0,40},
  {"Cosmic ruins Zanaris",2407,4376,0,20},{"Chaos ruins Wilderness",3059,3590,0,20},{"Nature ruins Karamja",2868,3018,0,20},{"Law ruins Entrana",2857,3380,0,20},{"Death ruins Temple of Light",1860,4638,0,20},
  {"Blood stones Meiyerditch",3560,9780,0,20},{"Soul ruins Menaphos",2018,6877,0,25},{"Time ruins Anachronia",3813,4468,0,25},{"Abyss",3040,4835,0,50},
  {"Air ruins",3126,3404,0,10},{"Mind ruins",2981,3513,0,10},{"Water ruins",3182,3157,0,10},{"Earth ruins",3305,3473,0,10},{"Fire ruins",3312,3254,0,10},{"Body ruins",3052,3444,0,10}};
 public static void main(String[] args)throws Exception{
  System.setProperty("native950.spawns","false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Set<Integer> ids=new HashSet<>();for(int id:OBJECTS)ids.add(id);
  System.out.println("=== OBJECT DEFINITIONS");
  for(int id:OBJECTS){ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
   System.out.println("OBJDEF "+id+" loaded="+d.loaded+" name="+d.name+" size="+d.sizeX+"x"+d.sizeY+" options="+Arrays.toString(d.options)+" transforms="+Arrays.toString(d.transforms)+" varbit="+d.configFileId+" varp="+d.configId);}
  System.out.println("=== NPC DEFINITIONS");
  for(int id:NPCS){NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);System.out.println("NPCDEF "+id+" name="+d.name+" options="+Arrays.toString(d.menuOptions)+" combat="+d.combatLevel);}
  System.out.println("=== ITEM DEFINITIONS");
  for(int id:ITEMS){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   System.out.println("ITEMDEF "+id+" name="+d.getName()+" stack="+d.stackable+" equipSlot="+d.equipSlot+" invOptions="+Arrays.toString(d.inventoryOptions)+" wearOptions="+Arrays.toString(d.getEquipmentOptions())+" params="+(d.clientScriptData==null?"{}":new TreeMap<Integer,Object>(d.clientScriptData)));}
  System.out.println("=== MAP AREAS");
  for(Object[] area:AREAS){
   String label=(String)area[0];int cx=(Integer)area[1],cy=(Integer)area[2],plane=(Integer)area[3],r=(Integer)area[4];
   Set<Integer> regions=new LinkedHashSet<>();for(int x=cx-r;x<=cx+r;x+=8)for(int y=cy-r;y<=cy+r;y+=8)regions.add(((x>>6)<<8)|(y>>6));
   List<WorldObject> objects=new ArrayList<>();
   for(int region:regions){try{List<WorldObject> l=World.getRegion(region,true).getAllObjects();if(l!=null)objects.addAll(l);}catch(Throwable t){System.out.println("AREA "+label+" region "+region+" failed: "+t);}}
   objects.sort(Comparator.comparingInt(WorldObject::getId).thenComparingInt(WorldObject::getX).thenComparingInt(WorldObject::getY));
   int shown=0;
   for(WorldObject o:objects){if(Math.abs(o.getX()-cx)>r||Math.abs(o.getY()-cy)>r)continue;ObjectDefinitions d=o.getDefinitions();String n=d.name==null?"":d.name.toLowerCase(Locale.ROOT);
    if(ids.contains(o.getId())||n.matches(".*(altar|ruins|portal|rift|charger|fountain|bloodied|passage|blockage|boil|eyes|tendrils|gap|rock|bank|chest|ladder|crack|stones|obelisk|door|gate).*")){
     System.out.println("AREA "+label+" OBJ "+o.getId()+" "+o.getX()+","+o.getY()+","+o.getPlane()+" type="+o.getType()+" rot="+o.getRotation()+" size="+d.sizeX+"x"+d.sizeY+" "+d.name+" "+Arrays.toString(d.options)+(d.transforms!=null?" transforms="+Arrays.toString(d.transforms)+" varbit="+d.configFileId+" varp="+d.configId:""));shown++;}
   }
   System.out.println("AREA "+label+" objectsInRadius="+shown+" regions="+regions);
  }
  System.out.println("=== STRUCT SCAN (strings mentioning essence/altar/pouch/tiara/talisman)");
  int last=Cache.STORE.getIndexes()[22].getLastArchiveId();int hits=0;
  for(int id=0;id<(last+1)*32;id++){RS3GeneralRequirementMap m;try{m=RS3GeneralRequirementMap.getMap(id);}catch(Throwable t){continue;}
   if(m==null||m.getValues()==null||m.getValues().isEmpty())continue;boolean match=false;
   for(Object v:m.getValues().values())if(v instanceof String){String s=((String)v).toLowerCase(Locale.ROOT);if(s.contains("essence")||s.contains("runecrafting altar")||s.contains("rune altar")||s.contains("runes per")||s.contains("pouch")||s.contains("tiara")||s.contains("talisman")||s.contains("runecrafting")){match=true;break;}}
   if(match){System.out.println("STRUCT "+id+" "+new TreeMap<Long,Object>(m.getValues()));hits++;}}
  System.out.println("STRUCT hits="+hits+" lastArchive="+last);
  System.exit(0);
 }
}
