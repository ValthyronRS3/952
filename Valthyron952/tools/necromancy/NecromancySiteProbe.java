import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.client.Native950CombatStyles;
import com.rs.game.player.client.Native950IdValidity;
import com.rs.game.player.client.Native950World;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Read-only: lists the actual 950 map scenery of the City of Um ritual site / smithy regions and identity verdicts. */
public final class NecromancySiteProbe {
 public static void main(String[] a)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(a[0]));
  Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);
 }
 static void run(){
  int[][] anchors={{1038,1776,1},{1084,1768,1},{1144,1812,1},{1095,1796,1},{1037,1786,1},{1100,1840,1},{1160,1780,1}};
  Set<Integer> seen=new HashSet<>();
  for(int[] t:anchors){
   int regionId=new WorldTile(t[0],t[1],t[2]).getRegionId();if(!seen.add(regionId))continue;
   Collection<WorldObject> objects=World.getRegion(regionId,true).getObjects().values();
   System.out.println("REGION "+regionId+" ("+(regionId>>8)+","+(regionId&255)+") objects="+objects.size());
   List<String> rows=new ArrayList<>();
   for(WorldObject o:objects){
    int id=o.getId();
    if((id>=127200&&id<=127400)||id==126520||id==126833||id==126834||id==127311||id==127317||id==127318||id==127273||id==127678||(id>=127186&&id<=127189)||id==128807||id==127267||id==127268||id==127376||id==127378||(id>=127380&&id<=127383))
     rows.add("  OBJ "+id+" '"+o.getDefinitions().name+"' type="+o.getType()+" rot="+o.getRotation()+" at "+o.getX()+","+o.getY()+","+o.getPlane());
   }
   Collections.sort(rows);for(String r:rows)System.out.println(r);
  }
  for(int id:new int[]{30425,30426,30308,30265,30266,30267,30166,30167,30168,30432,30433,30482,30434,30493,30303,30260,30017,30020,30019})
   System.out.println("NPCVERDICT "+id+" "+Native950IdValidity.get().verdict(Native950IdValidity.Kind.NPC,id));
  for(int id:new int[]{55502,55503,55336,55594,55598,55634,55667,55341,55608,55602})
   System.out.println("ITEMVERDICT "+id+" "+Native950IdValidity.get().verdict(Native950IdValidity.Kind.ITEM,id));
  for(int id:new int[]{127205,127206,127224,127319,127273,127311,127317,127318,127370})
   System.out.println("OBJVERDICT "+id+" "+Native950IdValidity.get().verdict(Native950IdValidity.Kind.OBJECT,id));
  for(int id:new int[]{55502,55504,55540,55503}){
   try{Native950CombatStyles.Profile p=Native950CombatStyles.profile(id);System.out.println("PROFILE "+id+" style="+p.style+" skill="+p.skill+" tier="+p.tier+" speed="+p.speed+" range="+p.range+" anim="+p.animation+" block="+p.block);}
   catch(RuntimeException e){System.out.println("PROFILE "+id+" refused: "+e.getMessage());}
  }
 }
}
