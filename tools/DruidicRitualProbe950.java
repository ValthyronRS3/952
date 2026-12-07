import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import com.rs.game.*;
import com.rs.game.player.client.*;
import com.rs.game.route.*;
import com.rs.game.route.strategy.*;
import java.nio.file.Paths;
import java.util.*;
public class DruidicRitualProbe950 {
 public static void main(String[] a)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(a[0]));
  for(int id:new int[]{67043,67044,67045,67686,67687}){
   ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
   System.out.println("OBJ "+id+" "+d.name+" options="+Arrays.toString(d.options)+" size="+d.sizeX+"x"+d.sizeY+" morph="+d.configFileId+"/"+d.configId+"/"+Arrays.toString(d.transforms));
  }
  for(int id:new int[]{229,23096,23097,23098,23099,23100,200,222,199,221,307,1755}){
   ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   System.out.println("ITEM "+id+" "+d.name+" options="+Arrays.toString(d.inventoryOptions)+" note="+d.certTemplateId+"/"+d.certId);
  }
  Native950World.getInstance().execute(()->{
   for(int[] row:new int[][]{{67043,2915,3465},{67044,2220,4531},{67045,2206,4489},{67686,2906,3398}}){
    WorldTile tile=new WorldTile(row[1],row[2],0);World.getRegion(tile.getRegionId(),true);
    WorldObject o=World.getObjectWithSlot(tile,2);System.out.println("PLACED "+o+" matches="+(o!=null&&o.getId()==row[0]));
    if(o==null)continue;
    for(int x=row[1]-6;x<=row[1]+6;x++)for(int y=row[2]-6;y<=row[2]+6;y++){
     if(row[0]==67044&&World.isFloorFree(0,x,y,1))System.out.println("EXIT FREE "+x+","+y);
     if(World.isFloorFree(0,x,y,1)&&RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,x,y,0,1,new ObjectStrategy(o),false)==0)
      System.out.println("APPROACH "+row[0]+" "+x+","+y);
    }
   }
   return null;
  }).get();
 }
}
