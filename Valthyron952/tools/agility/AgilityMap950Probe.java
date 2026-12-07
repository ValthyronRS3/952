import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import com.rs.game.route.Flags;
import java.nio.file.Paths;
import java.util.*;

/**
 * Collision/route probe for one rectangle of the 950 map.
 *
 * <pre>AgilityMap950Probe &lt;cache&gt; x1 y1 x2 y2 plane [startX startY]</pre>
 *
 * Prints a walkability map ('.' free, '#' blocked floor), the wall flags of every tile that has one
 * (N/E/S/W and the four corners), the reachable set from an optional start tile using the same
 * {@code World.checkWalkStep} the route finder uses, and every object with an option inside the box.
 */
public class AgilityMap950Probe {

 static boolean free(int p,int x,int y){try{return World.isFloorFree(p,x,y,1);}catch(Throwable t){return false;}}

 static String walls(int p,int x,int y){
  int m;try{m=World.getMask(p,x,y);}catch(Throwable t){return "";}
  StringBuilder s=new StringBuilder();
  if((m&Flags.WALLOBJ_NORTH)!=0)s.append('N');
  if((m&Flags.WALLOBJ_EAST)!=0)s.append('E');
  if((m&Flags.WALLOBJ_SOUTH)!=0)s.append('S');
  if((m&Flags.WALLOBJ_WEST)!=0)s.append('W');
  if((m&Flags.CORNEROBJ_NORTHWEST)!=0)s.append("nw");
  if((m&Flags.CORNEROBJ_NORTHEAST)!=0)s.append("ne");
  if((m&Flags.CORNEROBJ_SOUTHEAST)!=0)s.append("se");
  if((m&Flags.CORNEROBJ_SOUTHWEST)!=0)s.append("sw");
  return s.toString();
 }

 public static void main(String[] args)throws Exception {
  System.setProperty("native950.spawns","false");Cache.initFlatReadOnly(Paths.get(args[0]));
  int x1=Integer.parseInt(args[1]),y1=Integer.parseInt(args[2]),x2=Integer.parseInt(args[3]),y2=Integer.parseInt(args[4]),plane=Integer.parseInt(args[5]);
  Set<Integer> regions=new LinkedHashSet<>();
  for(int x=x1-8;x<=x2+8;x+=8)for(int y=y1-8;y<=y2+8;y+=8)regions.add(((x>>6)<<8)|(y>>6));
  List<WorldObject> objects=new ArrayList<>();
  for(int region:regions){try{objects.addAll(World.getRegion(region,true).getObjects().values());}catch(Throwable t){}}

  boolean[][] reachable=null;
  if(args.length>7){
   int sx=Integer.parseInt(args[6]),sy=Integer.parseInt(args[7]);
   reachable=new boolean[x2-x1+1][y2-y1+1];
   ArrayDeque<int[]> queue=new ArrayDeque<>();
   if(sx>=x1&&sx<=x2&&sy>=y1&&sy<=y2){reachable[sx-x1][sy-y1]=true;queue.add(new int[]{sx,sy});}
   int[][] steps={{0,1},{0,-1},{1,0},{-1,0}};
   while(!queue.isEmpty()){
    int[] at=queue.poll();
    for(int[] step:steps){
     int nx=at[0]+step[0],ny=at[1]+step[1];
     if(nx<x1||nx>x2||ny<y1||ny>y2||reachable[nx-x1][ny-y1])continue;
     boolean ok;try{ok=World.checkWalkStep(plane,at[0],at[1],step[0],step[1],1);}catch(Throwable t){ok=false;}
     if(!ok)continue;
     reachable[nx-x1][ny-y1]=true;queue.add(new int[]{nx,ny});
    }
   }
   System.out.println("REACHABLE from "+sx+","+sy+",p"+plane+" ('+' reachable, '-' free but unreachable)");
  }

  System.out.println("MAP plane "+plane+" x="+x1+".."+x2+" y="+y1+".."+y2);
  for(int y=y2;y>=y1;y--){
   StringBuilder line=new StringBuilder(String.format("%5d ",y));
   for(int x=x1;x<=x2;x++){
    boolean f=free(plane,x,y);
    if(reachable!=null)line.append(f?(reachable[x-x1][y-y1]?'+':'-'):'#');
    else line.append(f?'.':'#');
   }
   System.out.println(line);
  }
  StringBuilder header=new StringBuilder("      ");
  for(int x=x1;x<=x2;x++)header.append(x%10);
  System.out.println(header);
  System.out.println("      x="+x1+".."+x2);

  System.out.println("WALL FLAGS");
  for(int y=y2;y>=y1;y--)for(int x=x1;x<=x2;x++){String w=walls(plane,x,y);if(!w.isEmpty())System.out.println("   "+x+","+y+" "+w);}

  System.out.println("OBJECTS");
  objects.sort(Comparator.comparingInt(WorldObject::getY).thenComparingInt(WorldObject::getX));
  for(WorldObject o:objects){
   if(o.getPlane()!=plane||o.getX()<x1||o.getX()>x2||o.getY()<y1||o.getY()>y2)continue;
   ObjectDefinitions d=o.getDefinitions();
   boolean named=d.options!=null;boolean any=false;
   if(named)for(String s:d.options)if(s!=null)any=true;
   if(!any&&(d.transforms==null||d.transforms.length==0))continue;
   StringBuilder line=new StringBuilder("   OBJ "+o.getId()+" "+o.getX()+","+o.getY()+",p"+o.getPlane()+" type="+o.getType()+" rot="+o.getRotation()
     +" size="+d.sizeX+"x"+d.sizeY+" clip="+d.clipType+" name=\""+d.name+"\" opts="+Arrays.toString(d.options));
   if(d.transforms!=null&&d.transforms.length>0)line.append(" varbit=").append(d.configFileId).append(" varp=").append(d.configId).append(" to=").append(Arrays.toString(d.transforms));
   System.out.println(line);
  }
  System.exit(0);
 }
}
