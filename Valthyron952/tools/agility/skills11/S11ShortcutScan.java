import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import java.nio.file.*;
import java.util.*;

/**
 * SKILLS11 agility: shortcut census probe. Reads a spec file (label level xp ids hintX hintY [plane]) built from
 * the RS3 wiki "Shortcuts" table + each obstacle's infobox (id, Object map), finds every placement of those ids
 * within 24 tiles of the hint on every plane of the 950 map, and proposes a crossing for each placement: two
 * walkable tiles on opposite sides of the footprint that a bounded flood fill cannot join by walking.
 * Usage: S11ShortcutScan <cache> <spec.tsv>
 */
public class S11ShortcutScan {
 static int FILL=30;
 static boolean free(int p,int x,int y){try{return World.isFloorFree(p,x,y,1);}catch(Throwable t){return false;}}
 static boolean connected(int plane,int[] a,int[] b){
  Set<Long> seen=new HashSet<>();ArrayDeque<int[]> q=new ArrayDeque<>();q.add(a);seen.add((long)a[0]<<32|(a[1]&0xffffffffL));
  int[][] st={{0,1},{0,-1},{1,0},{-1,0}};
  while(!q.isEmpty()){int[] at=q.poll();if(at[0]==b[0]&&at[1]==b[1])return true;
   for(int[] s:st){int nx=at[0]+s[0],ny=at[1]+s[1];if(Math.abs(nx-a[0])>FILL||Math.abs(ny-a[1])>FILL)continue;long k=(long)nx<<32|(ny&0xffffffffL);if(!seen.add(k))continue;
    boolean ok;try{ok=World.checkWalkStep(plane,at[0],at[1],s[0],s[1],1);}catch(Throwable t){ok=false;}if(ok)q.add(new int[]{nx,ny});}}
  return false;
 }
 static int[] out(int plane,int x,int y,int[] d,int reach){for(int s=1;s<=reach;s++){int nx=x+d[0]*s,ny=y+d[1]*s;if(free(plane,nx,ny))return new int[]{nx,ny};}return null;}
 public static void main(String[] a)throws Exception{
  System.setProperty("native950.spawns","false");Cache.initFlatReadOnly(Paths.get(a[0]));
  for(String line:Files.readAllLines(Paths.get(a[1]))){
   if(line.trim().isEmpty()||line.startsWith("#"))continue;
   String[] r=line.split("\t");String label=r[0];Set<Integer> ids=new HashSet<>();for(String s:r[3].split("[ ,]+"))if(!s.isEmpty())ids.add(Integer.parseInt(s.trim()));
   int hx=Integer.parseInt(r[r.length-2].trim()),hy=Integer.parseInt(r[r.length-1].trim());
   System.out.println("== "+label+" lvl "+r[1]+" xp "+r[2]+" ids "+ids+" hint "+hx+","+hy);
   Set<Integer> regions=new LinkedHashSet<>();for(int x=hx-24;x<=hx+24;x+=8)for(int y=hy-24;y<=hy+24;y+=8)regions.add(((x>>6)<<8)|(y>>6));
   int found=0;
   for(int region:regions){Collection<WorldObject> objs;try{objs=World.getRegion(region,true).getObjects().values();}catch(Throwable t){continue;}
    for(WorldObject o:objs){if(!ids.contains(o.getId())||Math.abs(o.getX()-hx)>24||Math.abs(o.getY()-hy)>24)continue;found++;
     ObjectDefinitions d=o.getDefinitions();int sx=d.sizeX,sy=d.sizeY;if((o.getRotation()&1)!=0){int t=sx;sx=sy;sy=t;}
     int plane=o.getPlane();int minX=o.getX(),maxX=o.getX()+sx-1,minY=o.getY(),maxY=o.getY()+sy-1;
     System.out.println("  OBJ "+o.getId()+" "+o.getX()+","+o.getY()+",p"+plane+" type="+o.getType()+" rot="+o.getRotation()+" size="+d.sizeX+"x"+d.sizeY+" name=\""+d.name+"\" opts="+Arrays.toString(d.options)
       +(d.transforms!=null&&d.transforms.length>0?" varbit="+d.configFileId+" varp="+d.configId+" to="+Arrays.toString(d.transforms):""));
     for(int axis=0;axis<2;axis++)for(int lane=-1;lane<=1;lane++){
      int[] lo,hi;
      if(axis==0){int ly=Math.max(minY,Math.min(maxY,(minY+maxY)/2+lane));lo=out(plane,minX,ly,new int[]{-1,0},8);hi=out(plane,maxX,ly,new int[]{1,0},8);}
      else{int lx=Math.max(minX,Math.min(maxX,(minX+maxX)/2+lane));lo=out(plane,lx,minY,new int[]{0,-1},8);hi=out(plane,lx,maxY,new int[]{0,1},8);}
      if(lo==null||hi==null)continue;
      boolean c=connected(plane,lo,hi);
      System.out.println("     "+(c?"walkable ":"CROSSING ")+(axis==0?"EW":"NS")+" lane"+lane+" "+lo[0]+","+lo[1]+" <-> "+hi[0]+","+hi[1]);
     }
    }}
   if(found==0)System.out.println("  NOT FOUND");
  }
  System.exit(0);
 }
}
