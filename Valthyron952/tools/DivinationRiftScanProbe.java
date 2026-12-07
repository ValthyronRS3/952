import com.rs.cache.Cache;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;
/** Scans the whole surface (and Freneskae) for every energy rift / colony portal object placement, then dumps everything within 8 tiles of the flickering colony. */
public class DivinationRiftScanProbe {
 public static void main(String[] args)throws Exception {
  System.setProperty("valthyron952.npcSpawns","false");System.setProperty("valthyron952.npcSpawns","false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Set<Integer> want=new HashSet<>(Arrays.asList(2342,66523,87306,89975,93489,93495,110307,119345,92246,92247,92248,92249,87313));
  int found=0;
  for(int rx=30;rx<=70;rx++)for(int ry=35;ry<=110;ry++){
   int region=(rx<<8)|ry;Region reg;
   try{reg=World.getRegion(region,true);}catch(Throwable t){continue;}
   Collection<WorldObject> objs;try{objs=reg.getObjects().values();}catch(Throwable t){continue;}
   if(objs==null)continue;
   for(WorldObject o:objs){if(!want.contains(o.getId()))continue;com.rs.cache.loaders.ObjectDefinitions d=o.getDefinitions();
    System.out.println("RIFT "+o.getId()+" "+o.getX()+","+o.getY()+","+o.getPlane()+" type="+o.getType()+" rot="+o.getRotation()+" size="+d.sizeX+"x"+d.sizeY+" "+d.name+" "+Arrays.toString(d.options));found++;}
  }
  System.out.println("found="+found);
  int[][] centres={{3006,3401},{3302,3395},{2734,3412}};
  for(int[] c:centres){int cx=c[0],cy=c[1];Set<Integer> visited=new TreeSet<>();for(int x=cx-10;x<=cx+10;x+=8)for(int y=cy-10;y<=cy+10;y+=8)visited.add(((x>>6)<<8)|(y>>6));
   System.out.println("== all objects within 10 of "+cx+","+cy);
   for(int region:visited){Region reg;try{reg=World.getRegion(region,true);}catch(Throwable t){System.out.println("fail "+region+" "+t);continue;}
    for(WorldObject o:reg.getObjects().values()){if(Math.abs(o.getX()-cx)>10||Math.abs(o.getY()-cy)>10)continue;com.rs.cache.loaders.ObjectDefinitions d=o.getDefinitions();
     System.out.println("OBJ "+o.getId()+" "+o.getX()+","+o.getY()+","+o.getPlane()+" type="+o.getType()+" "+d.name+" "+Arrays.toString(d.options));}}
  }
  System.exit(0);
 }
}
