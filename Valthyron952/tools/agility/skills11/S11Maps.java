import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import com.rs.game.route.Flags;
import java.nio.file.*;
import java.util.*;

/**
 * SKILLS11 agility: several small collision maps in one run. Each argument is "cx,cy,plane,radius".
 * '.' free, '#' blocked floor; wall flags are drawn as lowercase n/e/s/w when a free tile has one;
 * a digit marks the origin tile of the Nth object with an option (legend printed below each map).
 */
public class S11Maps {
 static boolean free(int p,int x,int y){try{return World.isFloorFree(p,x,y,1);}catch(Throwable t){return false;}}
 public static void main(String[] a)throws Exception{
  System.setProperty("native950.spawns","false");Cache.initFlatReadOnly(Paths.get(a[0]));
  for(int i=1;i<a.length;i++){
   String[] s=a[i].split(",");int cx=Integer.parseInt(s[0]),cy=Integer.parseInt(s[1]),pl=Integer.parseInt(s[2]),r=Integer.parseInt(s[3]);
   Set<Integer> regions=new LinkedHashSet<>();for(int x=cx-r-8;x<=cx+r+8;x+=8)for(int y=cy-r-8;y<=cy+r+8;y+=8)regions.add(((x>>6)<<8)|(y>>6));
   Map<Long,Character> marks=new HashMap<>();List<String> legend=new ArrayList<>();char next='A';
   for(int region:regions){Collection<WorldObject> objs;try{objs=World.getRegion(region,true).getObjects().values();}catch(Throwable t){continue;}
    List<WorldObject> sorted=new ArrayList<>(objs);sorted.sort(Comparator.comparingInt(WorldObject::getY).thenComparingInt(WorldObject::getX));
    for(WorldObject o:sorted){if(o.getPlane()!=pl||Math.abs(o.getX()-cx)>r||Math.abs(o.getY()-cy)>r)continue;ObjectDefinitions d=o.getDefinitions();
     boolean any=false;if(d.options!=null)for(String op:d.options)if(op!=null)any=true;if(!any&&(d.transforms==null||d.transforms.length==0))continue;
     if(d.options!=null&&d.options[0]!=null&&(d.options[0].startsWith("Chop")||d.options[0].equals("Pick")))continue;
     long k=(long)o.getX()<<32|o.getY();if(!marks.containsKey(k)){marks.put(k,next);next=next=='Z'?'a':(char)(next+1);}
     legend.add("   "+marks.get(k)+" "+o.getId()+" "+o.getX()+","+o.getY()+",p"+pl+" t"+o.getType()+" r"+o.getRotation()+" "+d.sizeX+"x"+d.sizeY+" \""+d.name+"\" "+Arrays.toString(d.options));}}
   System.out.println("== "+a[i]);
   for(int y=cy+r;y>=cy-r;y--){StringBuilder b=new StringBuilder(String.format("%5d ",y));
    for(int x=cx-r;x<=cx+r;x++){Character m=marks.get((long)x<<32|y);if(m!=null){b.append(m);continue;}
     boolean f=free(pl,x,y);int w=0;try{w=World.getMask(pl,x,y);}catch(Throwable t){}
     char c=f?'.':'#';if(f&&(w&(Flags.WALLOBJ_NORTH|Flags.WALLOBJ_EAST|Flags.WALLOBJ_SOUTH|Flags.WALLOBJ_WEST))!=0){c=(w&Flags.WALLOBJ_NORTH)!=0?'^':(w&Flags.WALLOBJ_SOUTH)!=0?'v':(w&Flags.WALLOBJ_EAST)!=0?'>':'<';}
     b.append(c);}System.out.println(b);}
   StringBuilder h=new StringBuilder("      ");for(int x=cx-r;x<=cx+r;x++)h.append(Math.abs(x)%10);System.out.println(h+"   x0="+(cx-r));
   for(String l:legend)System.out.println(l);
  }
  System.exit(0);
 }
}
