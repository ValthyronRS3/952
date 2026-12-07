import com.rs.cache.Cache;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;
/** Lists energy rifts, colony portals and other Divination scenery in the actual 950 map near each wiki colony centre. */
public class DivinationSceneProbe {
 public static void main(String[] args)throws Exception {
  System.setProperty("valthyron952.npcSpawns","false");System.setProperty("valthyron952.npcSpawns","false");Cache.initFlatReadOnly(Paths.get(args[0]));
  int[][] centres={{3120,3215,0},{3006,3401,0},{3302,3395,0},{2734,3412,0},{2768,3598,0},{2889,3046,0},{2421,2863,0},{3467,3538,0},{4275,6320,0},{3404,3293,0},{3804,3551,0},{3314,2657,0},{2281,3047,0},{3117,3220,0}};
  String[] names={"pale","flickering","bright","glowing","sparkling","gleaming","vibrant","lustrous","elder","brilliant","radiant","luminous","incandescent","divination camp"};
  for(int c=0;c<centres.length;c++){
   int cx=centres[c][0],cy=centres[c][1];int r=24;
   Set<Integer> visited=new TreeSet<>();
   for(int x=cx-r;x<=cx+r;x+=8)for(int y=cy-r;y<=cy+r;y+=8)visited.add(((x>>6)<<8)|(y>>6));
   List<WorldObject> objects=new ArrayList<>();
   for(int region:visited){try{objects.addAll(World.getRegion(region,true).getObjects().values());}catch(Throwable t){System.out.println("region "+region+" failed: "+t);}}
   objects.sort(Comparator.comparingInt(WorldObject::getId).thenComparingInt(WorldObject::getX).thenComparingInt(WorldObject::getY));
   System.out.println("== "+names[c]+" colony centre "+cx+","+cy+" regions="+visited);
   for(WorldObject o:objects){
    if(Math.abs(o.getX()-cx)>r||Math.abs(o.getY()-cy)>r)continue;
    com.rs.cache.loaders.ObjectDefinitions d=o.getDefinitions();String n=d.name==null?"":d.name.toLowerCase();
    boolean convert=false;if(d.options!=null)for(String s:d.options)if(s!=null&&(s.startsWith("Convert")||s.equals("Empower")||s.equals("Enter cache")))convert=true;
    if(convert||n.contains("rift")||n.contains("wisp")||n.contains("divin")||n.contains("bank")||n.contains("portal")||n.contains("map")||n.contains("chronicle"))
     System.out.println("OBJ "+o.getId()+" "+o.getX()+","+o.getY()+","+o.getPlane()+" type="+o.getType()+" rot="+o.getRotation()+" size="+d.sizeX+"x"+d.sizeY+" "+d.name+" "+Arrays.toString(d.options)+" floorFree="+World.isFloorFree(o.getPlane(),o.getX(),o.getY()));
   }
  }
  System.exit(0);
 }
}
