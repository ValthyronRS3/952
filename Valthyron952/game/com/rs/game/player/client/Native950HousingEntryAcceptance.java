package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.actions.Action;
import com.rs.game.player.controllers.Controller;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Prepaid item/object travel admission, including actual live/offline homestead preparation. */
public final class Native950HousingEntryAcceptance {
 static int checks;static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 static void settle(Native950ProductionThirdPassAcceptance.Fixture f){Native950HousingConfirmUiAcceptance.settle(f);}
 static void outside(Native950ProductionThirdPassAcceptance.Fixture f)throws Exception{Native950HousingTeleportAcceptance.controller(f.player,null);if(Native950Instances.of(f.player)!=null)Native950Housing.leave(f.player);settle(f);Native950Instances.sweep(f.player);f.player.setLocation(new WorldTile(3217,3258,0));World.updateEntityRegion(f.player);f.player.resetMasks();}
 public static void main(String[]args)throws Exception{Cache.initFlatReadOnly(Paths.get(args[0]));System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Native950Homesteads.useStoreForTests(new Native950HomesteadsStore(null));Native950World.getInstance().execute(()->{try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){run(f);}finally{Native950Instances.releaseAll();}return null;}).get(120,TimeUnit.SECONDS);System.out.println("PASS prepared house entry: "+checks+" checks; item/object policy, cleanup callbacks, one payment boundary, own plot and live/new homesteads");System.exit(0);}
 static void run(Native950ProductionThirdPassAcceptance.Fixture f)throws Exception{
  Player p=f.player;final int[] paid={0};p.setUsername("entryalpha");f.level(Skills.CONSTRUCTION,120);Native950HousingState.EMPTY.withOwned(true).withTutorial(11).commit(p);
  check(!Native950Housing.enterWithPayment(p,()->false,()->{paid[0]++;return true;})&&paid[0]==0&&Native950Instances.of(p)==null,"Initial guard refusal spends nothing and never publishes prepared region");
  check(!Native950Housing.enterWithPayment(p,()->true,()->false)&&paid[0]==0&&Native950Instances.of(p)==null,"Failed prepared item transaction publishes no house");
  Native950HousingTeleportAcceptance.controller(p,new Controller(){public void start(){}public boolean processItemTeleport(WorldTile t){return false;}public boolean processObjectTeleport(WorldTile t){return true;}});
  check(!Native950Housing.enterWithPayment(p,()->true,()->{paid[0]++;return true;})&&paid[0]==0,"Item controller policy refuses before charge");
  check(Native950Housing.enterWithPayment(p,false,()->true,()->{paid[0]++;return true;})&&paid[0]==1&&Native950HousingScene.inside(p),"Object policy has independent native admission");settle(f);check(Native950HousingScene.owner(p)==p&&!Native950Housing.building(p),"Normal arrival opens own plot with build mode off");
  check(Native950Housing.enterWithPayment(p,false,()->true,()->{paid[0]++;return true;})&&paid[0]==2,"Travel within one's current private house charges once and preserves owned scene");settle(f);outside(f);
  for(int mode=0;mode<6;mode++){final int mutation=mode;final int count=paid[0];Native950HousingTeleportAcceptance.controller(p,new Controller(){public void start(){}public boolean processItemTeleport(WorldTile t){if(mutation==0)Native950HousingState.get(p).withCounter("entry_callback",1).commit(p);if(mutation==1)p.setLocation(new WorldTile(p.getX()+1,p.getY(),p.getPlane()));if(mutation==2)Native950FeatureState.stored(p).with(239,new byte[]{7}).commit(p);if(mutation==3)try{Native950HousingTeleportAcceptance.controller(p,null);}catch(Exception e){throw new RuntimeException(e);}if(mutation==4)check(!Native950Housing.enterWithPayment(p,()->true,()->{paid[0]++;return true;}),"Nested entry callback refused by shared busy guard");return mutation!=4;}});
   if(mode==5)p.getActionManager().setAction(new Action(){public boolean start(Player x){return true;}public boolean process(Player x){return true;}public int processWithDelay(Player x){return 100;}public void stop(Player x){Native950HousingState.get(x).withCounter("entry_cleanup",1).commit(x);}});
   boolean result=Native950Housing.enterWithPayment(p,()->true,()->{paid[0]++;return true;});check(!result&&paid[0]==count&&Native950Instances.of(p)==null,"Callback mutation refused before charge mode "+mode+" result="+result+" paid="+paid[0]+" before="+count+" instance="+Native950Instances.of(p));outside(f);
  }
  final boolean[] source={true};Native950HousingTeleportAcceptance.controller(p,new Controller(){public void start(){}public boolean processObjectTeleport(WorldTile t){source[0]=false;return true;}});int priorPaid=paid[0];check(!Native950Housing.enterWithPayment(p,false,()->true,()->source[0],()->{paid[0]++;return true;})&&paid[0]==priorPaid&&Native950Instances.of(p)==null,"Native source owner replaced during policy callback cannot enter or spend");outside(f);
  f.clear();f.give(995,2);Native950Containers containers=Native950Skilling.containers(p);int slot=p.getInventory().getItems().getThisItemSlot(995);Native950Containers.EquipmentChange exchange=containers.prepareItemExchange(new int[]{slot},new int[]{995},new int[]{1},new Item[0]);check(exchange!=null&&exchange.result.moved>0,"Exact input custody staged before entry");
  check(Native950Housing.enterWithPayment(p,()->true,()->exchange.commit().moved>0)&&f.amount(995)==1&&Native950HousingScene.inside(p),"Exact prepared inventory payment and house admission complete together");settle(f);outside(f);
  Native950HousingState.EMPTY.commit(p);int n=paid[0];check(!Native950Housing.enterWithPayment(p,()->true,()->{paid[0]++;return true;})&&paid[0]==n,"Missing ownership refuses without payment");Native950HousingState.EMPTY.withOwned(true).withTutorial(11).commit(p);
  Player second=Native950HomesteadsAcceptance.player("entrybeta",2);second.setLocation(new WorldTile(p.getX()+1,p.getY(),0));World.updateEntityRegion(second);
  try{
   check(Native950Homesteads.create(p)&&Native950Homesteads.invite(p,second)&&Native950Homesteads.accept(second)&&Native950Homesteads.finalise(p,"Entry Home"),"Earned finalised homestead fixture");
   check(Native950Housing.enterWithPayment(p,()->true,()->{paid[0]++;return true;}),"Payment admits newly prepared homestead");settle(f);check(Native950Homesteads.inside(p)&&Native950HousingScene.owner(p)==p&&Native950Homesteads.plot(p)==0,"Active membership chooses actual shared plot instead of private fallback");Native950Instances.Instance shared=Native950Instances.of(p);
   check(Native950Homesteads.enter(second,false),"Another member holds shared estate open");Native950HomesteadsAcceptance.arrive(second);outside(f);check(!shared.released(),"Other member retains estate while payer leaves");n=paid[0];check(Native950Housing.enterWithPayment(p,false,()->true,()->{paid[0]++;return true;}),"Existing shared instance supports object-policy paid admission");settle(f);check(Native950Instances.of(p)==shared&&paid[0]==n+1&&Native950HousingScene.owner(p)==p,"Existing shared entry attaches exactly once and arrives at owned plot");outside(f);
   n=paid[0];Native950HousingTeleportAcceptance.controller(p,new Controller(){public void start(){}public boolean processItemTeleport(WorldTile t){Native950Homesteads.setPublic(p,true);return true;}});check(!Native950Housing.enterWithPayment(p,()->true,()->{paid[0]++;return true;})&&paid[0]==n&&Native950Instances.of(p)==null,"Changed homestead registry invalidates prepared admission before payment");outside(f);
  }finally{Native950Instances.releaseAll();World.removeNative950Player(second);}
 }
}
