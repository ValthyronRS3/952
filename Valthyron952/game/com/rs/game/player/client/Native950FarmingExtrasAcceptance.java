package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real map bins and flower patch, actual encrypted native inventory/object/dialogue routes. */
public final class Native950FarmingExtrasAcceptance {
 public static void main(String[]args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{check();return null;}).get(120,TimeUnit.SECONDS);
  System.out.println("PASS: 194 cache pins/89 compost inputs; current real-map shared bins; encrypted weeds/noted inputs/50-propellant exchange and collection; deterministic five-minute priority/caps/offline timer/feature round-trip; scarecrow level/placement/morph/protection/weeds/raking/recovery/destructive Clear and capacity/stale refusal.");
  System.out.println("LIMIT: verified compost inputs and ordinary bucket collection; compost-potion conversion has separate acceptance; no animal perks, bucket-free unlock, familiar generation, automatic leprechaun composting ; scarecrow crafting has separate acceptance.");
 }
 private static void check()throws Exception{
  Native950FarmingExtras.verifyCacheBindings();arithmetic();
  try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   WorldObject bin=object(12229,3056,3312),other=object(12229,2782,3464);approach(f,bin);
   f.clear();f.give(6055,9);f.run(2);Item unrelated=new Item(1205,1,8);f.player.getInventory().items.set(27,unrelated);f.run(2);
   double xp=f.xp(Skills.FARMING);f.object(bin,3);f.run(4);
   require(f.amount(6055)==0&&Native950FarmingExtras.read(f.player).pending[0]==9&&f.xp(Skills.FARMING)>xp,"Add all weeds did not enter the current shared mound");
   require(f.player.getInventory().getItem(27)==unrelated&&unrelated.getCharges()==8,"Mound deposit lost unrelated metadata");
   f.clear();f.give(2115,5);f.run(2);use(f,bin,2115);f.run(3);f.response(1188,13);f.run(2);
   require(f.amount(2115)==0&&Native950FarmingExtras.read(f.player).pending[1]==5,"Noted pineapples did not make pending supercompost");
   f.give(53390,3);f.run(2);use(f,bin,53390);f.run(3);f.response(1188,13);f.run(2);
   f.give(53073,149);f.run(2);use(f,bin,53073);f.run(3);f.response(1188,13);f.run(2);
   require(f.amount(53073)==49&&Native950FarmingExtras.read(f.player).pending[2]==5,"Propellant did not consume exactly fifty per unit");
   Native950FarmingExtras.State aged=Native950FarmingExtras.read(f.player);aged.processedAt=System.currentTimeMillis()-2*Native950FarmingExtras.PERIOD-1000;put(f,aged);
   f.object(bin,2);f.run(3);Native950FarmingExtras.State ready=Native950FarmingExtras.read(f.player);
   require(ready.ready[2]==5&&ready.pending[2]==0&&ready.ready[1]==0&&ready.pending[1]==5,"Two elapsed batches did not honour highest-tier priority");
   ByteArrayOutputStream bytes=new ByteArrayOutputStream();Native950FeatureState.capture(f.player).encode(new DataOutputStream(bytes));Native950FeatureState.put(f.player,6,null);
   Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()))).restore(f.player);f.drain();
   require(Native950FarmingExtras.read(f.player).ready[2]==5&&Native950FarmingExtras.read(f.player).processedAt==ready.processedAt,"Offline timer/counts were not restored together");
   f.clear();f.give(1925,28);f.run(2);approach(f,other);f.object(other,1);f.run(3);f.response(1188,18);f.run(2);
   require(f.amount(43966)==5&&f.amount(1925)==23&&Native950FarmingExtras.read(f.player).ready[2]==0,"Another real bin failed full-backpack bucket exchange");
   Native950FarmingExtras.State capped=Native950FarmingExtras.read(f.player);capped.pending[0]=1000;put(f,capped);f.clear();f.give(6055,1);f.run(2);
   f.object(other,3);f.run(3);require(f.amount(6055)==1&&Native950FarmingExtras.read(f.player).pending[0]==1000,"Full pending queue destroyed weeds");
   // Changed source identity while an amount dialogue is open cannot submit a replacement item.
   f.clear();f.give(2115,4);f.run(2);use(f,other,2115);f.run(3);int slot=f.slot(2115);Item replacement=new Item(2115,4);f.player.getInventory().items.set(slot,replacement);f.response(1188,13);f.run(2);
   require(f.player.getInventory().getItem(slot)==replacement&&f.amount(2115)==4,"Stale compost amount selection consumed replacement source");
   byte[] valid=Native950FeatureState.stored(f.player).get(6);Native950FeatureState.put(f.player,6,new byte[]{1});
   require(!Native950FarmingExtras.deposit(f.player,other,slot,2115,1)&&f.amount(2115)==4,"Corrupt persisted queue changed inventory");Native950FeatureState.put(f.player,6,valid);
   scarecrow(f);
  }
 }
 private static void arithmetic(){
  Native950FarmingExtras.State s=new Native950FarmingExtras.State();s.pending[0]=5;s.pending[1]=4;s.pending[2]=2;s.processedAt=1000000;
  require(Native950FarmingExtras.advance(s,1299999).ready[2]==0,"Mound processed before five minutes");
  Native950FarmingExtras.State one=Native950FarmingExtras.advance(s,1300000);require(one.ready[2]==2&&one.pending[1]==4,"First batch mixed tiers");
  Native950FarmingExtras.State all=Native950FarmingExtras.advance(s,2500000);require(Arrays.equals(all.ready,new int[]{5,4,2})&&!all.processing()&&all.processedAt==0,"Offline catch-up lost or duplicated compost");
  require(Native950FarmingExtras.advance(s,999999).processedAt==s.processedAt,"Clock rollback advanced processing");
  s.ready[2]=1000;Native950FarmingExtras.State full=Native950FarmingExtras.advance(s,1900000);require(full.ready[2]==1000&&full.pending[2]==2&&full.pending[1]==4&&full.processedAt==1900000,"Full queue bypassed priority or banked time");
  s.pending[0]=65536;boolean bad=false;try{Native950FarmingExtras.encode(s);}catch(IllegalArgumentException expected){bad=true;}require(bad,"Overflowed persisted count silently wrapped");
  require(Native950FarmingExtras.input(199).tier==0&&Native950FarmingExtras.input(211).tier==0&&Native950FarmingExtras.input(261).tier==1,"Current grimy/clean compost tier distinction was lost");
 }
 private static void scarecrow(Native950ProductionUiAcceptance.Fixture f){
  WorldObject flower=object(7847,3054,3307);approach(f,flower);f.clear();long now=System.currentTimeMillis();
  Native950Farming.Plot empty=new Native950Farming.Plot(7847,flower.getX(),flower.getY(),0,0,0,true,0,0);
  Native950Farming.Plot corn=new Native950Farming.Plot(8550,3050,3307,0,5320,now,true,0,6,0,now);
  Native950Farming.restore(f.player,Arrays.asList(empty,corn));Native950Farming.refresh(f.player);f.drain();
  f.give(6059,1);f.give(952,1);f.give(5341,1);f.level(Skills.FARMING,22);f.run(2);use(f,flower,6059);f.run(8);
  require(f.amount(6059)==1&&!Native950FarmingExtras.occupied(f.player,7847),"Scarecrow ignored level23 gate");
  f.level(Skills.FARMING,23);double xp=f.xp(Skills.FARMING);use(f,flower,6059);f.run(8);
  require(f.amount(6059)==0&&Native950FarmingExtras.occupied(f.player,7847)&&Native950Farming.definition(f.player,flower).id==7915,"Scarecrow placement/morph failed");
  require(f.xp(Skills.FARMING)==xp&&Native950Farming.flowered(f.player,corn),"Placement invented XP or did not protect sweetcorn");
  Native950Farming.Plot potato=new Native950Farming.Plot(8550,3050,3307,0,5318,now,true,0,6,0,now);
  require(!Native950Farming.flowered(f.player,potato),"Scarecrow protected unrelated crop");
  Native950Farming.Plot safe=Native950Farming.advance(corn,now+600000,Native950Farming.flowered(f.player,corn),bound->0);
  require(!safe.diseased()&&safe.stage()>0,"Scarecrow protection missed actual growth calculation");
  Native950FarmingExtras.State aged=Native950FarmingExtras.read(f.player);aged.scarecrows[0]=System.currentTimeMillis()-3*Native950FarmingExtras.PERIOD-1000;put(f,aged);Native950Farming.refresh(f.player);f.drain();
  require(Native950Farming.definition(f.player,flower).id==7918&&Native950Farming.flowered(f.player,corn),"Weedy scarecrow lost appearance or protection");
  f.object(new WorldObject(7918,flower.getType(),flower.getRotation(),flower),1);f.run(12);
  require(f.amount(6055)==3&&Native950Farming.definition(f.player,flower).id==7915&&Native950FarmingExtras.occupied(f.player,7847),"Raking removed scarecrow or did not clear its weeds");
  f.clear();f.give(1925,27);f.give(952,1);f.run(2);use(f,flower,952);f.run(8);
  require(Native950FarmingExtras.occupied(f.player,7847)&&f.amount(6059)==0,"Full backpack lost the recoverable scarecrow");
  f.clear();f.give(952,1);f.run(2);use(f,flower,952);f.run(8);
  require(!Native950FarmingExtras.occupied(f.player,7847)&&f.amount(6059)==1,"Spade did not return scarecrow");
  use(f,flower,6059);f.run(8);require(Native950FarmingExtras.occupied(f.player,7847),"Recovered scarecrow could not be replaced");
  f.object(new WorldObject(7915,flower.getType(),flower.getRotation(),flower),3);f.run(8);
  require(!Native950FarmingExtras.occupied(f.player,7847)&&f.amount(6059)==0,"Clear incorrectly returned a scarecrow instead of discarding it");
 }
 private static void put(Native950ProductionUiAcceptance.Fixture f,Native950FarmingExtras.State s){Native950FeatureState.put(f.player,6,Native950FarmingExtras.encode(s));}
 private static void use(Native950ProductionUiAcceptance.Fixture f,WorldObject o,int id){f.useObject(id,f.slot(id),(1473<<16)|5,o);}
 static WorldObject object(int id,int x,int y){WorldTile tile=new WorldTile(x,y,0);World.getRegion(tile.getRegionId(),true);WorldObject o=World.getObjectWithSlot(tile,2);require(o!=null&&o.getId()==id,"Real map object unavailable: "+id+" at "+tile);return o;}
 static void approach(Native950ProductionUiAcceptance.Fixture f,WorldObject o){
  f.input.walking();f.player.resetWalkSteps();f.player.unlock();f.player.setNextWorldTile(null);
  for(int r=1;r<=6;r++)for(int dx=-r;dx<=r;dx++)for(int dy=-r;dy<=r;dy++){int x=o.getX()+dx,y=o.getY()+dy;if(!World.isFloorFree(o.getPlane(),x,y))continue;
   if(RouteFinder.findRoute(0,x,y,o.getPlane(),1,new ObjectStrategy(o),false)!=0||RouteFinder.lastIsAlternative())continue;
   f.player.setLocation(new WorldTile(x,y,o.getPlane()));World.updateEntityRegion(f.player);f.player.loadMapRegions();f.player.setClientHasLoadedMapRegion();f.player.resetMasks();f.run(2);return;
  }throw new IllegalStateException("No station approach");
 }
 private static void require(boolean b,String m){if(!b)throw new IllegalStateException(m);}
}
