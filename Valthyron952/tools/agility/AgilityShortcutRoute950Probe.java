import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;

/**
 * Endpoint finder for Agility shortcuts.
 *
 * <p>A shortcut joins two places that are NOT joined by ordinary walking, so for every candidate pair
 * of tiles on opposite sides of the scenery this probe checks three things: both tiles are walkable,
 * they are separated by the object's footprint, and a bounded flood fill using the route finder's own
 * {@code World.checkWalkStep} cannot get from one to the other. The pair that satisfies all three is
 * the shortcut's real crossing; a pair that is already walkable is rejected, which is what makes the
 * axis of a 1x1 wall, fence or tunnel unambiguous.</p>
 */
public class AgilityShortcutRoute950Probe {

 static final int FILL = 22;   // flood-fill radius: far enough to walk around any ordinary obstacle

 static boolean free(int p,int x,int y){try{return World.isFloorFree(p,x,y,1);}catch(Throwable t){return false;}}

 /** True when b can be walked to from a without using the shortcut, inside a bounded box. */
 static boolean connected(int plane,int[] a,int[] b){
  Set<Long> seen=new HashSet<>();ArrayDeque<int[]> queue=new ArrayDeque<>();
  queue.add(a);seen.add((long)a[0]<<32|(a[1]&0xffffffffL));
  int[][] steps={{0,1},{0,-1},{1,0},{-1,0}};
  while(!queue.isEmpty()){
   int[] at=queue.poll();
   if(at[0]==b[0]&&at[1]==b[1])return true;
   for(int[] s:steps){
    int nx=at[0]+s[0],ny=at[1]+s[1];
    if(Math.abs(nx-a[0])>FILL||Math.abs(ny-a[1])>FILL)continue;
    long key=(long)nx<<32|(ny&0xffffffffL);
    if(!seen.add(key))continue;
    boolean ok;try{ok=World.checkWalkStep(plane,at[0],at[1],s[0],s[1],1);}catch(Throwable t){ok=false;}
    if(ok)queue.add(new int[]{nx,ny});
   }
  }
  return false;
 }

 static int[][] footprint(WorldObject o){
  ObjectDefinitions d=o.getDefinitions();
  int sx=d.sizeX,sy=d.sizeY;
  if((o.getRotation()&1)!=0){int t=sx;sx=sy;sy=t;}
  int[][] tiles=new int[sx*sy][2];int i=0;
  for(int x=0;x<sx;x++)for(int y=0;y<sy;y++){tiles[i][0]=o.getX()+x;tiles[i][1]=o.getY()+y;i++;}
  return tiles;
 }

 /** First free tile stepping out from (x,y) along dir, up to reach tiles. */
 static int[] out(int plane,int x,int y,int[] dir,int reach){
  for(int step=1;step<=reach;step++){int nx=x+dir[0]*step,ny=y+dir[1]*step;if(free(plane,nx,ny))return new int[]{nx,ny};}
  return null;
 }

 static WorldObject find(int id,int x,int y,int plane){
  try{for(WorldObject o:World.getRegion(new WorldTile(x,y,plane).getRegionId(),true).getObjects().values())
   if(o.getId()==id&&o.getX()==x&&o.getY()==y&&o.getPlane()==plane)return o;}catch(Throwable t){}
  return null;
 }

 public static void main(String[] args)throws Exception {
  System.setProperty("native950.spawns","false");Cache.initFlatReadOnly(Paths.get(args[0]));
  int[][] cuts={
   {11844,2935,3355,0},{2322,2705,3209,0},{2323,2703,3205,0},{9300,3230,3331,0},
   {127964,3121,9964,0},{127966,3120,9969,0},{9301,2575,3108,0},{9302,2575,3111,0},
   {2296,2599,3477,0},{2296,2602,3477,0},{9311,3139,3516,0},{9312,3143,3514,0},
   {77423,2655,9567,0},{77423,2655,9572,0},{19849,2324,3497,0},{19849,2322,3501,0},
   {9309,2948,3310,0},{9310,2948,3312,0},{2333,2925,2950,0},{2335,2925,2948,0},
   {35997,2599,3336,0},{35998,2600,3336,0},{35999,2601,3336,0},
   {77424,2698,9493,0},{77424,2698,9498,0},{91251,2458,3516,0},{91250,2458,3513,0},
   {76210,3294,3308,0},{5906,3029,9806,0},{5906,3034,9806,0},{9323,2722,3594,0},
   {35390,2907,3709,0},{44339,2769,10002,0},{102085,3426,3480,0},
   {9293,2887,9799,0},{9293,2891,9799,0},{82605,3416,3546,2},{82605,3416,3549,2},
   {9294,2879,9813,0},
  };
  for(int[] c:cuts){
   WorldObject o=find(c[0],c[1],c[2],c[3]);
   if(o==null){System.out.println("MISSING "+c[0]+" @ "+c[1]+","+c[2]+","+c[3]);continue;}
   ObjectDefinitions d=o.getDefinitions();
   int plane=o.getPlane();
   int minX=Integer.MAX_VALUE,maxX=Integer.MIN_VALUE,minY=Integer.MAX_VALUE,maxY=Integer.MIN_VALUE;
   for(int[] t:footprint(o)){minX=Math.min(minX,t[0]);maxX=Math.max(maxX,t[0]);minY=Math.min(minY,t[1]);maxY=Math.max(maxY,t[1]);}
   System.out.println("CUT "+o.getId()+" "+o.getX()+","+o.getY()+",p"+plane+" type="+o.getType()+" rot="+o.getRotation()
     +" size="+d.sizeX+"x"+d.sizeY+" name=\""+d.name+"\" opt=\""+(d.options==null?"":d.options[0])+"\"");
   List<String> accepted=new ArrayList<>(),rejected=new ArrayList<>();
   for(int axis=0;axis<2;axis++)for(int lane=-1;lane<=1;lane++){
    int[] low,high;
    if(axis==0){
     int lineY=Math.max(minY,Math.min(maxY,(minY+maxY)/2+lane));
     low=out(plane,minX,lineY,new int[]{-1,0},5);high=out(plane,maxX,lineY,new int[]{1,0},5);
    } else {
     int lineX=Math.max(minX,Math.min(maxX,(minX+maxX)/2+lane));
     low=out(plane,lineX,minY,new int[]{0,-1},5);high=out(plane,lineX,maxY,new int[]{0,1},5);
    }
    if(low==null||high==null)continue;
    String pair=(axis==0?"EW":"NS")+" lane"+lane+" ["+low[0]+","+low[1]+","+plane+"] <-> ["+high[0]+","+high[1]+","+plane+"]";
    if(connected(plane,low,high))rejected.add(pair+" (already walkable)");
    else accepted.add(pair);
   }
   for(String s:accepted)System.out.println("   CROSSING "+s);
   if(accepted.isEmpty())for(String s:rejected)System.out.println("   rejected "+s);
   if(accepted.isEmpty()&&rejected.isEmpty())System.out.println("   no free pair within 5 tiles");
  }
  System.exit(0);
 }
}
