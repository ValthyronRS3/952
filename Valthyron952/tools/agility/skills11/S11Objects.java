import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import java.nio.file.*;
import java.util.*;

/** SKILLS11 agility: every object (with or without options) in a box: S11Objects cache x1 y1 x2 y2 plane [nameFilterRegex]. */
public class S11Objects {
 public static void main(String[] a)throws Exception{
  System.setProperty("native950.spawns","false");Cache.initFlatReadOnly(Paths.get(a[0]));
  int x1=Integer.parseInt(a[1]),y1=Integer.parseInt(a[2]),x2=Integer.parseInt(a[3]),y2=Integer.parseInt(a[4]),pl=Integer.parseInt(a[5]);
  String filter=a.length>6?a[6]:null;
  Set<Integer> regions=new LinkedHashSet<>();for(int x=x1;x<=x2+8;x+=8)for(int y=y1;y<=y2+8;y+=8)regions.add(((x>>6)<<8)|(y>>6));
  List<WorldObject> all=new ArrayList<>();
  for(int r:regions){try{all.addAll(World.getRegion(r,true).getObjects().values());}catch(Throwable t){}}
  all.sort(Comparator.comparingInt(WorldObject::getY).thenComparingInt(WorldObject::getX));
  for(WorldObject o:all){if(o.getPlane()!=pl||o.getX()<x1||o.getX()>x2||o.getY()<y1||o.getY()>y2)continue;ObjectDefinitions d=o.getDefinitions();
   if(filter!=null&&(d.name==null||!d.name.matches(filter)))continue;
   System.out.println(o.getId()+"\t"+o.getX()+"\t"+o.getY()+"\t"+pl+"\tt"+o.getType()+"\tr"+o.getRotation()+"\t"+d.sizeX+"x"+d.sizeY+"\t"+d.name+"\t"+Arrays.toString(d.options)+(d.transforms!=null&&d.transforms.length>0?"\tvarbit="+d.configFileId+" varp="+d.configId+" to="+Arrays.toString(d.transforms):""));}
  System.exit(0);
 }
}
