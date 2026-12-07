import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Pattern;

/** Dumps every scenery object with an Agility-like option inside the retail course areas of the 950 map. */
public class AgilityScenery950Probe {
 static final Pattern OPTION=Pattern.compile("(?i)^(walk|climb|squeeze|swing|cross|jump|run|leap|traverse|scale|vault|slide|teeth|tread|hop|fire|merge|grapple|balance|enter|descend|open|take|clear|swing-on|swing-across|jump-to|jump-over|jump-down|climb-on|walk-across|walk-on|climb-up|climb-down|climb-over|squeeze-through|run-across|run-up|slide-down|teeth-grip|give)");
 public static void main(String[] args)throws Exception {
  System.setProperty("native950.spawns","false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Object[][] areas={
   {"GNOME",2468,3412,2492,3442},{"BARBARIAN",2527,3538,2557,3565},{"WILDERNESS",2988,3910,3010,3968},
   {"APEATOLL",2735,2720,2780,2765},{"WEREWOLF",3510,9850,3575,9925},{"HEFIN",2160,3390,2200,3465},
   {"HETS",3320,3190,3400,3280},{"BURTHORPE",2885,3540,2940,3590},{"PYRAMID",3335,2825,3380,2905},
   {"BRIMARENA",2755,9525,2815,9585},{"DORGESH",2690,5250,2760,5385},{"PENGUIN",2600,3975,2700,4085},
   {"ANACHRONIA",5350,2150,5750,2560},{"YUBIUSK",2150,4220,2260,4310},{"GWDAGILITY",2900,3700,2930,3730},{"SKULLBALL",3520,3450,3565,3485}
  };
  String only=args.length>1?args[1]:null;
  for(Object[] area:areas){
   String label=(String)area[0];if(only!=null&&!only.equalsIgnoreCase(label))continue;
   int x1=(Integer)area[1],y1=(Integer)area[2],x2=(Integer)area[3],y2=(Integer)area[4];
   Set<Integer> regions=new LinkedHashSet<>();
   for(int x=x1;x<=x2;x+=8)for(int y=y1;y<=y2;y+=8)regions.add(((x>>6)<<8)|(y>>6));
   regions.add(((x2>>6)<<8)|(y2>>6));
   List<WorldObject> objects=new ArrayList<>();
   for(int region:regions){try{objects.addAll(World.getRegion(region,true).getObjects().values());}catch(Throwable t){System.out.println(label+" region "+region+" failed: "+t);}}
   objects.sort(Comparator.comparingInt(WorldObject::getPlane).thenComparingInt(WorldObject::getY).thenComparingInt(WorldObject::getX));
   int count=0;
   for(WorldObject o:objects){
    if(o.getX()<x1||o.getX()>x2||o.getY()<y1||o.getY()>y2)continue;
    ObjectDefinitions d=o.getDefinitions();
    boolean hit=false;String[] opts=d.options;
    if(opts!=null)for(String s:opts)if(s!=null&&OPTION.matcher(s).find())hit=true;
    boolean transform=d.transforms!=null&&d.transforms.length>0;
    if(!hit&&!transform)continue;
    if(d.name!=null&&d.name.toLowerCase().matches("(door|large door|trapdoor|bank booth|bank chest|chest|crate|barrel|sack|table|bed|drawers|cupboard|wardrobe|counter|bookcase)"))continue;
    StringBuilder line=new StringBuilder();
    line.append(label).append(" OBJ ").append(o.getId()).append(' ').append(o.getX()).append(',').append(o.getY()).append(',').append(o.getPlane())
     .append(" type=").append(o.getType()).append(" rot=").append(o.getRotation()).append(" size=").append(d.sizeX).append('x').append(d.sizeY)
     .append(" clip=").append(d.clipType).append(" name=\"").append(d.name).append("\" opts=").append(Arrays.toString(opts));
    if(transform){
     line.append(" varbit=").append(d.configFileId).append(" varp=").append(d.configId).append(" to=").append(Arrays.toString(d.transforms));
     StringBuilder names=new StringBuilder();
     for(int child:d.transforms){if(child<=0)continue;try{ObjectDefinitions c=ObjectDefinitions.getObjectDefinitions(child);names.append(child).append(':').append(c.name).append(Arrays.toString(c.options)).append(' ');}catch(Throwable t){names.append(child).append(":?");}}
     line.append(" children=").append(names);
    }
    System.out.println(line);count++;
   }
   System.out.println(label+" total="+count);
  }
  System.exit(0);
 }
}
