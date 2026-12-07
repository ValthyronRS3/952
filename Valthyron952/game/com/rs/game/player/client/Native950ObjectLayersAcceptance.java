package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.player.Player;import java.nio.file.Paths;
/** Real-cache layer-ledger regression: co-located locs deliberately share WorldTile.equals. */
public final class Native950ObjectLayersAcceptance {
 static int checks;static void check(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
 static WorldObject loc(int type,int id){return new WorldObject(id,type,0,96,96,0);}
 static void spawn(Region r,WorldObject o,boolean original,int variant){if(variant==0)r.spawnObject(o,0,32,32,original);else r.spawnObject((Player)null,o,0,32,32,original);}
 static void remove(Region r,WorldObject o,int variant){switch(variant){case 0:r.removeObject(o,0,32,32);break;case 1:r.removeObject((Player)null,o,0,32,32);break;case 2:r.removeObject(o,0,32,32,true);break;default:r.removeObject((Player)null,o,0,32,32,true);}}
 public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
  for(int variant=0;variant<4;variant++){
   Native950InstanceRegion r=new Native950InstanceRegion(257);
   WorldObject floor=loc(22,137533),wall=loc(0,137476),decor=loc(4,137476),furniture=loc(10,138995);
   WorldObject[] objects={wall,decor,furniture,floor};
   // Floor first is the observed regression: replacing the corner used to delete this one.
   spawn(r,floor,false,variant&1);spawn(r,wall,false,variant&1);spawn(r,decor,false,variant&1);spawn(r,furniture,false,variant&1);
   WorldObject corner=loc(2,137476);spawn(r,corner,false,variant&1);
   check(r.getSpawnedObjects().size()==4,"replacement must not leave duplicate wall records");
   check(r.getObjectWithSlot(0,32,32,3)==floor,"corner replacement preserves same-tile floor");
   check(r.getObjectWithSlot(0,32,32,0)==corner,"corner becomes authoritative wall");
   remove(r,corner,variant);check(r.getObjectWithSlot(0,32,32,0)==null,"only requested wall is removed");
   check(r.getObjectWithSlot(0,32,32,3)==floor&&r.getObjectWithSlot(0,32,32,1)==decor&&r.getObjectWithSlot(0,32,32,2)==furniture,"removal preserves all other layers");
   r=new Native950InstanceRegion(257);for(WorldObject o:objects)spawn(r,o,true,variant&1);
   remove(r,floor,variant);remove(r,wall,variant);remove(r,decor,variant);remove(r,furniture,variant);
   check(r.getRemovedOriginalObjects().size()==4,"all original layers may independently be hidden");
   spawn(r,wall,false,variant&1);check(r.getRemovedOriginalObjects().size()==3,"restoring one original consumes one exact marker");
   check(r.getObjectWithSlot(0,32,32,0)==wall,"wall original restored");
   for(int layer=1;layer<4;layer++)check(r.getObjectWithSlot(0,32,32,layer)==null,"other original layers remain hidden");
   r.spawnPreparedReplacement(corner);check(r.getObjectWithSlot(0,32,32,0)==corner,"prepared replacement still installs authored wall");
  }
  System.out.println("PASS: "+checks+" object-layer ledger checks across spawn/removal overloads.");System.exit(0);
 }
}
