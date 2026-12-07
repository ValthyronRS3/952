import com.rs.cache.Cache;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;
public class CookingSceneProbe {
 public static void main(String[] args)throws Exception {
  System.setProperty("native950.spawns","false");Cache.initFlatReadOnly(Paths.get(args[0]));
  int[][] areas={{2880,3130,3400,3560},{2760,3400,2880,3560}}; // F2P surface incl. Catherby/Seers, Lumbridge..Falador..Varrock..Edgeville..Al Kharid
  for(int[] area:areas){
   Set<Integer> visited=new TreeSet<>();
   for(int x=area[0];x<=area[2];x+=8)for(int y=area[1];y<=area[3];y+=8)visited.add(((x>>6)<<8)|(y>>6));
   List<WorldObject> objects=new ArrayList<>();
   for(int region:visited){try{objects.addAll(World.getRegion(region,true).getObjects().values());}catch(Throwable t){System.out.println("region "+region+" failed: "+t);}}
   objects.sort(Comparator.comparingInt(WorldObject::getId).thenComparingInt(WorldObject::getX).thenComparingInt(WorldObject::getY));
   for(WorldObject o:objects){
    if(o.getX()<area[0]||o.getX()>area[2]||o.getY()<area[1]||o.getY()>area[3])continue;
    com.rs.cache.loaders.ObjectDefinitions d=o.getDefinitions();String n=d.name==null?"":d.name.toLowerCase();
    boolean cook=false;if(d.options!=null)for(String s:d.options)if(s!=null&&(s.toLowerCase().startsWith("cook")||s.equalsIgnoreCase("Churn")))cook=true;
    if(cook||n.matches("range|cooking range|dairy churn|spit roast|stove|cooking pot|clay oven|oven|sulphur pit|gnome cooker|cooks' guild range|bonfire|fireplace|firepit"))
     System.out.println("OBJ "+o.getId()+" "+o.getX()+","+o.getY()+","+o.getPlane()+" type="+o.getType()+" rot="+o.getRotation()+" size="+d.sizeX+"x"+d.sizeY+" "+d.name+" "+Arrays.toString(d.options));
   }
  }
  System.exit(0);
 }
}
