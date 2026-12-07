import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;

/**
 * Collision probe for the fourth-pass Agility courses. For every obstacle of a course it prints the
 * object definition, its occupied footprint and an 11x11 walkability map, and — when the course order
 * is known — the automatically chosen entry tile (walkable, closest to the previous obstacle) and end
 * tile (walkable, closest to the next obstacle) that the TSV rows use.
 */
public class AgilityRoute950Probe {

 static boolean free(int p,int x,int y){try{return World.isFloorFree(p,x,y,1);}catch(Throwable t){return false;}}

 static int[][] footprint(WorldObject o){
  ObjectDefinitions d=o.getDefinitions();
  int sx=d.sizeX,sy=d.sizeY;
  if((o.getRotation()&1)!=0){int t=sx;sx=sy;sy=t;}
  int[][] tiles=new int[sx*sy][2];int i=0;
  for(int x=0;x<sx;x++)for(int y=0;y<sy;y++){tiles[i][0]=o.getX()+x;tiles[i][1]=o.getY()+y;i++;}
  return tiles;
 }

 /**
  * Opposite free tiles at the two ends of the obstacle's long axis, ordered so that the first is the
  * one nearest (tx,ty) — the side the previous obstacle is on. Steps out up to three tiles so a
  * footprint flanked by its own blocking scenery still resolves.
  */
 static int[][] pair(WorldObject o,int tx,int ty){
  int[][] fp=footprint(o);int p=o.getPlane();
  int minX=Integer.MAX_VALUE,maxX=Integer.MIN_VALUE,minY=Integer.MAX_VALUE,maxY=Integer.MIN_VALUE;
  for(int[] t:fp){minX=Math.min(minX,t[0]);maxX=Math.max(maxX,t[0]);minY=Math.min(minY,t[1]);maxY=Math.max(maxY,t[1]);}
  int w=maxX-minX+1,h=maxY-minY+1;
  List<int[][]> axes=new ArrayList<>();
  if(w>=h)axes.add(new int[][]{{-1,0},{1,0}});
  if(h>=w)axes.add(new int[][]{{0,-1},{0,1}});
  for(int[][] axis:axes){
   int cx=(minX+maxX)/2,cy=(minY+maxY)/2;
   int[] a=walk(p,axis[0][0]<0?minX:cx,axis[0][1]<0?minY:cy,axis[0]);
   int[] b=walk(p,axis[1][0]>0?maxX:cx,axis[1][1]>0?maxY:cy,axis[1]);
   if(a==null||b==null)continue;
   long da=(long)(a[0]-tx)*(a[0]-tx)+(long)(a[1]-ty)*(a[1]-ty);
   long db=(long)(b[0]-tx)*(b[0]-tx)+(long)(b[1]-ty)*(b[1]-ty);
   return da<=db?new int[][]{a,b}:new int[][]{b,a};
  }
  return null;
 }
 static int[] walk(int p,int x,int y,int[] dir){
  for(int step=1;step<=3;step++){int nx=x+dir[0]*step,ny=y+dir[1]*step;if(free(p,nx,ny))return new int[]{nx,ny,p};}
  return null;
 }

 static WorldObject find(int id,int x,int y,int plane){
  try{for(WorldObject o:World.getRegion(new WorldTile(x,y,plane).getRegionId(),true).getObjects().values())
   if(o.getId()==id&&o.getX()==x&&o.getY()==y&&o.getPlane()==plane)return o;}catch(Throwable t){}
  return null;
 }

 static void dump(String label,WorldObject o){
  ObjectDefinitions d=o.getDefinitions();
  System.out.println(label+" OBJ "+o.getId()+" "+o.getX()+","+o.getY()+","+o.getPlane()+" type="+o.getType()+" rot="+o.getRotation()
    +" size="+d.sizeX+"x"+d.sizeY+" clip="+d.clipType+" name=\""+d.name+"\" opts="+Arrays.toString(d.options));
  for(int y=o.getY()+5;y>=o.getY()-5;y--){
   StringBuilder line=new StringBuilder("   "+y+" ");
   for(int x=o.getX()-5;x<=o.getX()+5;x++){
    boolean f=free(o.getPlane(),x,y);
    boolean fp=false;for(int[] t:footprint(o))if(t[0]==x&&t[1]==y)fp=true;
    line.append(fp?(f?'o':'X'):(f?'.':'#'));
   }
   System.out.println(line);
  }
  System.out.println("       x="+(o.getX()-5)+".."+(o.getX()+5));
 }

 public static void main(String[] args)throws Exception {
  System.setProperty("native950.spawns","false");Cache.initFlatReadOnly(Paths.get(args[0]));
  String mode=args.length>1?args[1]:"ALL";

  // course, id, x, y, plane (in lap order)
  int[][] chains={
   // Burthorpe (level 1) — Burthorpe Agility Course
   {1,66894,2917,3578,0},{1,66912,2913,3578,0},{1,66909,2910,3572,1},{1,66902,2911,3570,1},
   {1,66904,2912,3573,1},{1,66897,2914,3575,1},{1,66897,2920,3575,1},{1,66910,2921,3575,1},
   // Advanced Gnome (85)
   {2,69506,2472,3419,2},{2,69514,2478,3417,3},{2,43529,2485,3425,3},{2,69389,2485,3433,3},
   // Advanced Barbarian (90)
   {3,43533,2538,3541,0},{3,43597,2537,3546,2},{3,43587,2532,3544,3},{3,43527,2534,3553,3},{3,43531,2537,3553,3},{3,43532,2540,3553,2},
   // Hefin (77)
   {4,94050,2176,3403,1},{4,94051,2179,3420,1},{4,94055,2170,3438,1},{4,94056,2178,3447,2},{4,94057,2188,3442,2},
   // Ape Atoll (48)
   {5,12568,2754,2742,0},{5,12570,2752,2741,0},{5,12575,2747,2741,2},{5,95626,2744,2741,0},{5,12578,2752,2731,0},{5,12618,2757,2734,0},
   // Het's Oasis (65)
   {6,122443,3339,3242,0},{6,122462,3369,3223,0},{6,122452,3367,3236,0},{6,122454,3368,3236,1},{6,122456,3376,3236,1},
   {6,122457,3385,3242,0},{6,122458,3391,3239,0},{6,122459,3390,3226,0},{6,122461,3381,3223,0},{6,122451,3364,3237,0},
   {6,122450,3364,3241,0},{6,122463,3349,3223,0},{6,122465,3329,3223,0},{6,122466,3329,3226,0},{6,122467,3327,3232,0},
   {6,122468,3329,3240,0},{6,122469,3330,3242,0},
   // Werewolf (60)
   {7,35996,3538,9875,0},{7,35996,3538,9877,0},{7,35996,3540,9877,0},{7,35996,3540,9879,0},{7,35996,3540,9881,0},
   {7,5135,3537,9893,0},{7,5133,3539,9896,0},{7,5134,3542,9899,0},{7,5152,3538,9905,0},{7,5136,3532,9909,0},{7,5140,3527,9910,0},
   // Wilderness pit ladder
   {8,14758,3005,3963,0},
  };
  int[] anachronia=new int[52];for(int i=0;i<52;i++)anachronia[i]=113687+i;

  if(mode.equals("MAPS")){
   // Plane transitions and landing tiles that a single obstacle's own 11x11 map cannot show.
   int[][] spots={
    {2921,3575,0},{2472,3419,3},{2478,3418,3},{2484,3418,3},{2485,3436,0},
    {2538,3545,2},{2536,3546,3},{2532,3553,3},{2538,3553,2},{2544,3553,0},{2541,3553,1},
    {2180,3419,1},{2171,3437,1},{2177,3448,2},{2187,3443,2},{2176,3400,1},{2176,3407,1},
    {2752,2741,1},{2752,2741,2},{2747,2741,2},{2745,2741,0},{2757,2734,1},{2756,2731,0},
    {3005,3963,0},{3005,3962,0},
   };
   for(int[] s:spots){
    for(int dx=-8;dx<=8;dx+=8)for(int dy=-8;dy<=8;dy+=8)
     try{World.getRegion(new WorldTile(s[0]+dx,s[1]+dy,s[2]).getRegionId(),true);}catch(Throwable t){}
    System.out.println("MAP "+s[0]+","+s[1]+",p"+s[2]);
    for(int y=s[1]+6;y>=s[1]-6;y--){
     StringBuilder line=new StringBuilder("   "+y+" ");
     for(int x=s[0]-6;x<=s[0]+6;x++)line.append(free(s[2],x,y)?(x==s[0]&&y==s[1]?'@':'.'):(x==s[0]&&y==s[1]?'0':'#'));
     System.out.println(line);
    }
    System.out.println("       x="+(s[0]-6)+".."+(s[0]+6));
   }
  }

  if(mode.equals("ALL")||mode.equals("CHAINS")){
   int last=-1;
   for(int i=0;i<chains.length;i++){
    int[] r=chains[i];
    WorldObject o=find(r[1],r[2],r[3],r[4]);
    if(o==null){System.out.println("MISSING "+r[1]+" @ "+r[2]+","+r[3]+","+r[4]);continue;}
    if(r[0]!=last){System.out.println("==== COURSE "+r[0]+" ====");last=r[0];}
    dump("C"+r[0],o);
    int[] prev=i>0&&chains[i-1][0]==r[0]?new int[]{chains[i-1][2],chains[i-1][3]}:new int[]{r[2],r[3]-6};
    int[] next=i+1<chains.length&&chains[i+1][0]==r[0]?new int[]{chains[i+1][2],chains[i+1][3]}:new int[]{r[2],r[3]+6};
    int[][] ends=pair(o,prev[0],prev[1]);
    System.out.println("   SUGGEST "+(ends==null?"none":Arrays.toString(ends[0])+" -> "+Arrays.toString(ends[1])+"  (next hint "+next[0]+","+next[1]+")"));
   }
  }

  if(mode.equals("SHORTCUTS")){
   // Agility shortcut scenery found by tools/agility/AgilityShortcut950Probe.java: id, x, y, plane.
   int[][] cuts={
    {11844,2935,3355,0},
    {2322,2705,3209,0},{2323,2703,3205,0},
    {9300,3230,3331,0},
    {127964,3121,9964,0},{127966,3120,9969,0},
    {9301,2575,3108,0},{9302,2575,3111,0},
    {2296,2599,3477,0},{2296,2602,3477,0},
    {9311,3139,3516,0},{9312,3143,3514,0},
    {77423,2655,9567,0},{77423,2655,9572,0},
    {19849,2324,3497,0},{19849,2322,3501,0},
    {9309,2948,3310,0},{9310,2948,3312,0},
    {2333,2925,2950,0},{2335,2925,2948,0},
    {35997,2599,3336,0},{35998,2600,3336,0},{35999,2601,3336,0},
    {77424,2698,9493,0},{77424,2698,9498,0},
    {91251,2458,3516,0},{91250,2458,3513,0},
    {76210,3294,3308,0},
    {5906,3029,9806,0},{5906,3034,9806,0},
    {9322,2722,3593,0},{9323,2722,3594,0},{9324,2722,3595,0},
    {35390,2907,3709,0},
    {44339,2769,10002,0},
    {102085,3426,3480,0},
    {9293,2887,9799,0},{9293,2891,9799,0},
    {82605,3416,3546,2},{82605,3416,3549,2},
    {9294,2879,9813,0},
   };
   for(int[] c:cuts){
    WorldObject o=find(c[0],c[1],c[2],c[3]);
    if(o==null){System.out.println("MISSING "+c[0]+" @ "+c[1]+","+c[2]+","+c[3]);continue;}
    dump("CUT",o);
    int[][] ends=pair(o,o.getX(),o.getY()-6);
    System.out.println("   SUGGEST "+(ends==null?"none":Arrays.toString(ends[0])+" -> "+Arrays.toString(ends[1])));
   }
  }

  if(mode.equals("ALL")||mode.equals("ANACHRONIA")){
   System.out.println("==== ANACHRONIA ====");
   // Locate each obstacle by scanning the island regions once.
   Map<Integer,WorldObject> found=new LinkedHashMap<>();
   Set<Integer> regions=new LinkedHashSet<>();
   for(int x=5350;x<=5760;x+=8)for(int y=2140;y<=2570;y+=8)regions.add(((x>>6)<<8)|(y>>6));
   for(int region:regions){try{for(WorldObject o:World.getRegion(region,true).getObjects().values())
    if(o.getId()>=113687&&o.getId()<=113738&&!found.containsKey(o.getId()))found.put(o.getId(),o);}catch(Throwable t){}}
   for(int i=0;i<anachronia.length;i++){
    WorldObject o=found.get(anachronia[i]);
    if(o==null){System.out.println("MISSING "+anachronia[i]);continue;}
    dump("ANA",o);
    WorldObject prev=i>0?found.get(anachronia[i-1]):null;
    int[][] ends=pair(o,prev==null?o.getX():prev.getX(),prev==null?o.getY():prev.getY());
    System.out.println("   SUGGEST "+(ends==null?"none":Arrays.toString(ends[0])+" -> "+Arrays.toString(ends[1])));
   }
  }
  System.exit(0);
 }
}
