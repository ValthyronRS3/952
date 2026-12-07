import com.rs.cache.Cache;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;
/** SKILLS11 divination: dumps every named object in the Hall of Memories region (8846) and the Memorial surface pool area. */
public class DivinationHallDumpProbe {
 public static void main(String[] args)throws Exception {
  System.setProperty("valthyron952.npcSpawns","false");System.setProperty("valthyron952.npcSpawns","false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Map<String,Integer> counts=new TreeMap<>();
  for(int region:new int[]{(34<<8)|142,(34<<8)|141,(35<<8)|142}){Region reg;try{reg=World.getRegion(region,true);if(reg==null||reg.getObjects()==null)continue;}catch(Throwable t){continue;}
   for(WorldObject o:reg.getObjects().values()){com.rs.cache.loaders.ObjectDefinitions d=o.getDefinitions();if(d==null||d.name==null||"null".equals(d.name))continue;
    if(o.getX()<2180||o.getX()>2240||o.getY()<9090||o.getY()>9145)continue;
    counts.merge(d.name+"#"+o.getId(),1,Integer::sum);
    if(d.name.matches("(?i).*(generator|pillar|automaton|pool|bud|rift|depot|plinth|statue|archiv|door|exit|stairs|ladder|bank|pipe|machine|column|conduit).*"))
     System.out.println("OBJ "+o.getId()+" "+o.getX()+","+o.getY()+","+o.getPlane()+" t="+o.getType()+" r="+o.getRotation()+" "+d.sizeX+"x"+d.sizeY+" "+d.name+" "+Arrays.toString(d.options));}}
  for(Map.Entry<String,Integer> e:counts.entrySet())System.out.println("NAME "+e.getKey()+" x"+e.getValue());
  // surface around the memorial pool
  Region reg=World.getRegion(((2270>>6)<<8)|(3551>>6),true);
  for(WorldObject o:reg.getObjects().values()){com.rs.cache.loaders.ObjectDefinitions d=o.getDefinitions();if(d==null||d.name==null||"null".equals(d.name))continue;
   if(Math.abs(o.getX()-2272)>25||Math.abs(o.getY()-3554)>25)continue;
   if(d.options!=null&&Arrays.stream(d.options).anyMatch(s->s!=null))System.out.println("SURF "+o.getId()+" "+o.getX()+","+o.getY()+","+o.getPlane()+" "+d.sizeX+"x"+d.sizeY+" "+d.name+" "+Arrays.toString(d.options));}
  int[][] hs={{2203,9106},{2221,9114},{2227,9118},{2219,9118},{2196,9121},{2221,9105},{2211,9134},{2193,9110},{2198,9105},{2212,9119},{2223,9121},{2203,9127},{2199,9122},{2218,9102},{2195,9125},{2191,9114},{2219,9112},{2223,9112},{2220,9126},{2212,9106},{2219,9121},{2203,9113},{2212,9127},{2189,9118},{2185,9110},{2201,9130},{2213,9104},{2192,9106},{2196,9112},{2205,9112},{2208,9118},{2204,9104},{2206,9100}};
  for(int[] h:hs){StringBuilder sb=new StringBuilder("FREE "+h[0]+","+h[1]+":");for(int dx=-2;dx<=3;dx++)for(int dy=-2;dy<=3;dy++)if(World.isFloorFree(0,h[0]+dx,h[1]+dy))sb.append(" "+(h[0]+dx)+","+(h[1]+dy));System.out.println(sb);}
  System.out.println("floor 2205,9100 free="+World.isFloorFree(0,2205,9100)+" 2206,9103="+World.isFloorFree(0,2206,9103)+" 2272,3548="+World.isFloorFree(0,2272,3548));
  System.exit(0);
 }
}
