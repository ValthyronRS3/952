import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;
/** Prints the definition (name, transforms, varbit/varp) of every object placed within 3 tiles of each wiki rift coordinate. */
public class DivinationRiftTransformProbe {
 static void def(int id){ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);System.out.println("DEF "+id+" name="+d.name+" size="+d.sizeX+"x"+d.sizeY+" options="+Arrays.toString(d.options)+" varbit="+d.configFileId+" varp="+d.configId+" transforms="+(d.transforms==null?"null":Arrays.toString(d.transforms)));}
 public static void main(String[] args)throws Exception {
  System.setProperty("valthyron952.npcSpawns","false");System.setProperty("valthyron952.npcSpawns","false");Cache.initFlatReadOnly(Paths.get(args[0]));
  int[][] centres={{3120,3215},{3006,3401},{3302,3395},{2734,3412},{2768,3598},{2889,3046},{2421,2863},{3467,3538},{4275,6320},{3404,3293},{3804,3551},{3314,2657},{2281,3047}};
  String[] names={"pale","flickering","bright","glowing","sparkling","gleaming","vibrant","lustrous","elder","brilliant","radiant","luminous","incandescent"};
  Set<Integer> defs=new TreeSet<>();
  for(int c=0;c<centres.length;c++){int cx=centres[c][0],cy=centres[c][1];
   System.out.println("== "+names[c]+" "+cx+","+cy);
   Set<Integer> visited=new TreeSet<>();for(int x=cx-4;x<=cx+4;x+=4)for(int y=cy-4;y<=cy+4;y+=4)visited.add(((x>>6)<<8)|(y>>6));
   for(int region:visited){Region reg;try{reg=World.getRegion(region,true);}catch(Throwable t){System.out.println("fail "+region+" "+t);continue;}
    List<WorldObject> objs=new ArrayList<>(reg.getObjects().values());objs.sort(Comparator.comparingInt(WorldObject::getX).thenComparingInt(WorldObject::getY));
    for(WorldObject o:objs){if(Math.abs(o.getX()-cx)>3||Math.abs(o.getY()-cy)>3||o.getType()==22)continue;ObjectDefinitions d=o.getDefinitions();
     System.out.println("OBJ "+o.getId()+" "+o.getX()+","+o.getY()+","+o.getPlane()+" type="+o.getType()+" rot="+o.getRotation()+" name="+d.name+" size="+d.sizeX+"x"+d.sizeY+" transforms="+(d.transforms==null?"null":Arrays.toString(d.transforms))+" varbit="+d.configFileId+" varp="+d.configId);
     if(d.transforms!=null)defs.add(o.getId());}}
  }
  for(int id:defs){def(id);ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);Set<Integer> seen=new TreeSet<>();for(int t:d.transforms)if(t>0&&seen.add(t))def(t);}
  System.exit(0);
 }
}
