import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Pattern;

/** Dumps Agility-option scenery in small boxes around the wiki's normal shortcut locations (950 map). */
public class AgilityShortcut950Probe {
 static final Pattern OPTION=Pattern.compile("(?i)^(walk|climb|squeeze|swing|cross|jump|run|leap|traverse|scale|vault|slide|tread|hop|grapple|balance|enter|descend|crawl|lift|scramble|step|use|climb-over|climb-under|climb-through|jump-over|jump-across|walk-across|walk-on|squeeze-through|squeeze-past|swing-on|swing-across)");
 public static void main(String[] args)throws Exception {
  System.setProperty("native950.spawns","false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Object[][] spots={
   {"Falador west bank crumbling wall (5)",2935,3355,0},{"Varrock south fence (13)",3240,3335,0},{"Edgeville dungeon monkey bars/stepping stone (15)",3120,9963,0},
   {"Yanille underwall tunnel (16)",2575,3111,0},{"Coal truck log balance (20)",2598,3477,0},{"Grand Exchange underwall tunnel (21)",3138,3516,0},
   {"Brimhaven dungeon pipe (22)",2655,9573,0},{"Eagles' Peak rocks (25)",2322,3502,0},{"Falador SW underwall tunnel (26)",2947,3313,0},
   {"Draynor Manor broken railing (28)",3106,3364,0},{"Draynor/Champions stepping stones (31)",3150,3363,0},{"Ardougne log balance (33)",2602,3336,0},
   {"Brimhaven dungeon pipe 2 (34)",2698,9500,0},{"Grand Tree shortcut tree (37)",2470,3517,0},{"Al Kharid mine rocks (38)",3305,3315,0},
   {"Trollheim cliffs (41-47)",2887,3680,0},{"Dwarven mine crevice (42)",3034,9806,0},{"Isafdar log balance (45)",2260,3167,0},
   {"Sinclair log balance (48)",2721,3592,0},{"Edgeville/Varrock crevice (51)",3117,9850,0},{"Taverley stepping stone (52)",2925,3374,0},
   {"Ectofuntus weathered wall (58)",3650,3496,0},{"GWD boulder (60)",2907,3709,0},{"Fremennik slayer chasm (61/62/81)",2772,10003,0},
   {"Paterdomus statue (65)",3428,3486,0},{"Taverley dungeon pipe (70)",2888,9799,0},{"Slayer tower plank (71)",3419,3543,2},
   {"Taverley dungeon spiked blades (80)",2879,9813,0},{"Kuradal low wall/gap (86/90)",1660,5257,0},{"Port Phasmatys low wall (92)",3654,3468,0},
   {"Karamja moss giant ropeswing (10)",2709,3209,0},{"Karamja SE stepping stones (30)",2925,2952,0},{"Lumbridge/Al Kharid strong tree grapple (8)",3252,3179,0},
   {"Falador wall grapple (11)",3033,3390,0},{"Catherby rocks grapple (32)",2868,3429,0},{"Yanille wall grapple (39)",2556,3072,0},{"Karamja strong tree grapple (53)",2874,3143,0}
  };
  for(Object[] spot:spots){
   String label=(String)spot[0];int cx=(Integer)spot[1],cy=(Integer)spot[2];int r=12;
   Set<Integer> regions=new LinkedHashSet<>();
   for(int x=cx-r;x<=cx+r;x+=8)for(int y=cy-r;y<=cy+r;y+=8)regions.add(((x>>6)<<8)|(y>>6));
   List<WorldObject> objects=new ArrayList<>();
   for(int region:regions){try{objects.addAll(World.getRegion(region,true).getObjects().values());}catch(Throwable t){}}
   objects.sort(Comparator.comparingInt(WorldObject::getPlane).thenComparingInt(WorldObject::getY).thenComparingInt(WorldObject::getX));
   System.out.println("== "+label+" around "+cx+","+cy);
   for(WorldObject o:objects){
    if(Math.abs(o.getX()-cx)>r||Math.abs(o.getY()-cy)>r)continue;
    ObjectDefinitions d=o.getDefinitions();String[] opts=d.options;boolean hit=false;
    if(opts!=null)for(String s:opts)if(s!=null&&OPTION.matcher(s).find())hit=true;
    boolean transform=d.transforms!=null&&d.transforms.length>0;
    if(!hit&&!transform)continue;
    if(d.name!=null&&d.name.toLowerCase().matches("(door|large door|gate|trapdoor|bank booth|bank chest|chest|crate|barrel|sack|table|bed|drawers|cupboard|wardrobe|counter|bookcase|ladder|staircase|stairs|stair|steps)"))continue;
    StringBuilder line=new StringBuilder("  OBJ "+o.getId()+" "+o.getX()+","+o.getY()+","+o.getPlane()+" type="+o.getType()+" rot="+o.getRotation()+" size="+d.sizeX+"x"+d.sizeY+" name=\""+d.name+"\" opts="+Arrays.toString(opts).replace(", null",""));
    if(transform){line.append(" varbit=").append(d.configFileId).append(" varp=").append(d.configId);StringBuilder names=new StringBuilder();
     Set<Integer> seen=new HashSet<>();for(int child:d.transforms){if(child<=0||!seen.add(child))continue;try{ObjectDefinitions c=ObjectDefinitions.getObjectDefinitions(child);names.append(child).append(':').append(c.name).append(Arrays.toString(c.options).replace(", null","")).append(' ');}catch(Throwable t){}}
     line.append(" children=").append(names);}
    System.out.println(line);
   }
  }
  System.exit(0);
 }
}
