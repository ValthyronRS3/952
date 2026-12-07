import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** Checks that the sequences the original 910 course handlers used still exist in the 950 cache and prints their durations. */
public class AgilityAnimation950Probe {
 public static void main(String[] args)throws Exception {
  System.setProperty("native950.spawns","false");Cache.initFlatReadOnly(Paths.get(args[0]));
  int[][] groups={
   {155,157,295,330,662,739,741,744,760,156}, // render (BAS) ids used by 910 handlers (index 2? printed separately)
  };
  int[] sequences={828,751,497,753,759,4853,10580,741,3378,762,763,844,2338,
   2922,2923,2924,11784,11785,11789,2586,2588,10492,10493,4189,11819,16079,11792,11790,11791,10023,11794,9908,
   1381,1382,1392,24587,25011,25014,25015,25016,27447,27449,27450,27451,27452,3381,3382,27454,27455,27457,
   15811,15765,752,758,15782,16069,16070,7269,1603,1604,1605,1606,3067,3068,3069,3070,3071,3072,1148,1122,1120,10981,5131,5134,5135,5137,5138,5139,5140};
  for(int id:sequences){
   byte[] raw=Cache.STORE.getIndexes()[20].getFile(id>>>7,id&127);
   String time="missing";
   if(raw!=null){try{AnimationDefinitions d=AnimationDefinitions.getAnimationDefinitions(id);time=d==null?"null":(d.getEmoteTime()+"ms");}catch(Throwable t){time="err "+t;}}
   System.out.println("SEQ "+id+" "+(raw==null?"MISSING":"present "+raw.length+"b")+" duration="+time);
  }
  for(int id:new int[]{155,156,157,295,330,662,739,741,744,760}){
   byte[] raw=Cache.STORE.getIndexes()[2].getFile(32,id);
   System.out.println("BAS "+id+" "+(raw==null?"MISSING":"present "+raw.length+"b"));
  }
  for(int id:new int[]{162,607,437,1661,1663,1664,1665,2021,2022,1425,4004}){
   try{NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);System.out.println("NPC "+id+" "+d.name+" "+" size="+d.size+" combat="+d.combatLevel);}catch(Throwable t){System.out.println("NPC "+id+" err "+t);}
  }
  for(int id:new int[]{4179,9702,13849,14936,14938,9771,37905,47704,36890,30920,7218,3032,3008,3016,48221,32791,4202,4025,4024,10595,9419,42453,47925}){
   try{ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println("ITEM "+id+" "+d.getName()+" stack="+d.isStackable());}catch(Throwable t){System.out.println("ITEM "+id+" err "+t);}
  }
  System.exit(0);
 }
}
