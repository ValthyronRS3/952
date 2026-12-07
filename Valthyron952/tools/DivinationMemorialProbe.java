import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;
/** SKILLS11P2 divination: dumps the Memorial to Guthix surface objects (with multiloc children) and the engram tiles. */
public class DivinationMemorialProbe {
 static String kids(ObjectDefinitions d){if(d.transforms==null)return "";StringBuilder b=new StringBuilder(" vb="+d.configFileId+" cfg="+d.configId+" [");
  for(int t:d.transforms){if(t<0){b.append("-1,");continue;}ObjectDefinitions c=ObjectDefinitions.getObjectDefinitions(t);b.append(t+":"+(c==null?"?":c.name+Arrays.toString(c.options))+", ");}return b.append("]").toString();}
 static void dump(int cx,int cy,int plane,int r,boolean all){
  Set<Integer> regs=new TreeSet<>();for(int x=cx-r;x<=cx+r;x+=8)for(int y=cy-r;y<=cy+r;y+=8)regs.add(((x>>6)<<8)|(y>>6));
  for(int region:regs){Region reg;try{reg=World.getRegion(region,true);if(reg==null||reg.getObjects()==null)continue;}catch(Throwable t){System.out.println("ERR region "+region+" "+t);continue;}
   for(WorldObject o:reg.getObjects().values()){if(Math.abs(o.getX()-cx)>r||Math.abs(o.getY()-cy)>r)continue;if(plane>=0&&o.getPlane()!=plane)continue;
    ObjectDefinitions d=o.getDefinitions();if(d==null)continue;boolean named=d.name!=null&&!"null".equals(d.name);
    boolean opts=d.options!=null&&Arrays.stream(d.options).anyMatch(s->s!=null);
    if(!all&&!opts&&d.transforms==null)continue;
    System.out.println("OBJ "+o.getId()+" "+o.getX()+","+o.getY()+","+o.getPlane()+" t="+o.getType()+" r="+o.getRotation()+" "+d.sizeX+"x"+d.sizeY+" "+d.name+" "+Arrays.toString(d.options)+kids(d));}}
 }
 public static void main(String[] args)throws Exception {
  System.setProperty("valthyron952.npcSpawns","false");System.setProperty("valthyron952.npcSpawns","false");Cache.initFlatReadOnly(Paths.get(args[0]));
  System.out.println("== memorial");dump(2272,3554,0,22,false);
  int[][] eng={{106297,1993,6007,2},{106297,1993,6007,1},{106300,2676,2648,0},{106324,3144,3710,0},{106327,3242,9499,2},{106327,3242,9499,0},{106309,2376,3374,0},{106312,2923,3480,0},{106330,3038,3399,0},{106318,3203,3292,0},{106321,2555,3440,0},{106303,2438,4444,0},{106306,2530,3148,0},{106315,1699,5606,0}};
  for(int[] e:eng){System.out.println("== engram "+e[0]+" pin "+e[1]+","+e[2]+","+e[3]);
   boolean found=false;for(int dx=-12;dx<=12&&!found;dx++)for(int dy=-12;dy<=12;dy++){int x=e[1]+dx,y=e[2]+dy;Region reg;try{reg=World.getRegion(((x>>6)<<8)|(y>>6),true);}catch(Throwable t){continue;}
    if(reg==null||reg.getObjects()==null)continue;for(WorldObject o:reg.getObjects().values())if(o.getId()==e[0]&&o.getX()==x&&o.getY()==y){System.out.println("FOUND "+o.getId()+" "+x+","+y+","+o.getPlane()+" t="+o.getType()+kids(o.getDefinitions()));found=true;}}
   if(!found)System.out.println("NOT FOUND");}
  for(int id:new int[]{23784,23937,23938,23939,23940,17129,19884,19951,19970,17039}){NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);System.out.println("NPC "+id+" "+d.getName()+" "+Arrays.toString(d.menuOptions)+" size="+d.size+" morph="+Arrays.toString(d.transformTo)+" vb="+d.varbitId);}
  System.exit(0);
 }
}
