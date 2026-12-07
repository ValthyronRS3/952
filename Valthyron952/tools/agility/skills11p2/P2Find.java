import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import java.nio.file.*;
import java.util.*;

/** SKILLS11P2 agility: every placement of the given object ids anywhere in the 950 map. P2Find cache id,id,... [maxRegionX maxRegionY] */
public class P2Find {
 public static void main(String[] a)throws Exception{
  System.setProperty("native950.spawns","false");Cache.initFlatReadOnly(Paths.get(a[0]));
  Set<Integer> ids=new HashSet<>();for(String s:a[1].split(","))ids.add(Integer.parseInt(s.trim()));
  int mx=a.length>2?Integer.parseInt(a[2]):110,my=a.length>3?Integer.parseInt(a[3]):210;
  int hits=0;
  for(int rx=0;rx<mx;rx++)for(int ry=0;ry<my;ry++){int r=(rx<<8)|ry;
   Region reg;try{reg=World.getRegion(r,true);}catch(Throwable t){continue;}
   try{for(WorldObject o:reg.getObjects().values()){if(!ids.contains(o.getId()))continue;hits++;ObjectDefinitions d=o.getDefinitions();
    System.out.println(o.getId()+"\t"+o.getX()+","+o.getY()+",p"+o.getPlane()+"\tt"+o.getType()+" r"+o.getRotation()+"\t"+d.sizeX+"x"+d.sizeY+"\t"+d.name+"\t"+Arrays.toString(d.options)
     +(d.transforms!=null&&d.transforms.length>0?"\tvarbit="+d.configFileId+" varp="+d.configId+" to="+Arrays.toString(d.transforms):""));}}catch(Throwable t){}
   World.getRegions().remove(r);
  }
  System.out.println("hits "+hits);System.exit(0);
 }
}
