package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual mapped altar, native pouch/familiar owners, encrypted actions, refusals and save/relog. */
public final class Native950AchievementOuraniaAcceptance {
 static int checks;
 static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 static int progress(Player p,int task){return Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG)).getOrDefault(task<<16,0);}
 static boolean done(Player p,int task){Native950Achievements.refresh(p);return Native950Achievements.complete(p,task);}
 static Native950QuestTestFixture fixture(String name)throws Exception{Native950QuestTestFixture f=new Native950QuestTestFixture(name,new WorldTile(3217,3258,0));f.level(Skills.RUNECRAFTING,110);f.level(Skills.SUMMONING,99);return f;}
 static WorldObject altar(){WorldObject o=Native950AchievementRuneDiaryAcceptance.altar(26847,3273,4861);check(o.getX()==3315&&o.getY()==4810&&o.getPlane()==0,"Paired-cache Ourania altar location");return o;}
 static int option(int id,String name){String[] values=Native950CacheItems.definition(id).inventoryOptions;for(int i=0;i<values.length;i++)if(name.equalsIgnoreCase(values[i]))return i+1;throw new AssertionError("Missing native menu "+id+" "+name);}
 static void menu(Native950QuestTestFixture f,int id,String name){f.run(2);f.itemOption(f.slot(id),option(id,name));f.run(2);}
 static void fill(Native950QuestTestFixture f,int pouch,int essence,int n){f.clearInventory();f.give(pouch,1);f.give(essence,n);menu(f,pouch,"Fill");check(Native950RunecraftingPouches.stored(f.player,Native950RunecraftingPouches.pouch(pouch))==n&&f.amount(essence)==0,"Actual Fill moves essence into native pouch");}
 static void manual()throws Exception{
  for(int pouch:new int[]{5514,5515,58451})for(int essence:new int[]{7936,55667}){
   Native950QuestTestFixture f=fixture("our-pouch");try{
    fill(f,pouch,essence,2);menu(f,pouch,"Empty");check(progress(f.player,506)==0&&f.amount(essence)==2,"Manual Empty outside Ourania gives no credit");menu(f,pouch,"Fill");
    f.approach(altar());check(Native950AchievementRunecrafting.atOurania(f.player),"Native altar-reachable tile qualifies");
    f=f.relog("our-packed");check(progress(f.player,506)==0&&Native950RunecraftingPouches.stored(f.player,Native950RunecraftingPouches.pouch(pouch))==2,"Stored pouch persists without unearned credit");
    menu(f,pouch,"Empty");check(f.amount(essence)==2&&progress(f.player,506)==1&&done(f.player,506),"Committed manual Empty qualifies variant "+pouch+" essence "+essence);
    menu(f,pouch,"Empty");check(progress(f.player,506)==1&&f.amount(essence)==2,"Empty pouch cannot award or duplicate essence");
    f=f.relog("our-empty");check(done(f.player,506)&&f.amount(essence)==2,"Manual Empty and achievement survive native save");
   }finally{f.close();}
  }
  for(int[] pair:new int[][]{{5514,1436},{5509,7936},{5510,55667},{5512,7936},{24204,7936}})try(Native950QuestTestFixture f=fixture("our-wrong")){
   fill(f,pair[0],pair[1],1);f.approach(altar());int held=pair[0]==24204?24205:pair[0];menu(f,held,"Empty");check(progress(f.player,506)==0&&f.amount(pair[1])==1,"Wrong pouch/essence excludes506 "+pair[0]+"/"+pair[1]);
  }
  try(Native950QuestTestFixture f=fixture("our-auto")){
   fill(f,5514,7936,1);WorldObject o=altar();f.approach(o);f.objectClick(o,1,o.getId());f.run(8);
   check(Native950RunecraftingPouches.stored(f.player,Native950RunecraftingPouches.Pouch.GIANT)==0&&progress(f.player,473)==1&&progress(f.player,506)==0,"Actual automatic altar pouch consumption never counts manual Empty");
  }
 }
 static void emptyRefusals()throws Exception{
  for(int mode=0;mode<4;mode++)try(Native950QuestTestFixture f=fixture("our-refuse")){
   fill(f,5514,7936,2);f.approach(altar());Player p=f.player;final int m=mode;
   if(m==0){for(int i=1;i<28;i++)p.getInventory().items.set(i,new Item(526));}
   else if(m==1)p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});
   else if(m==2)p.getControlerManager().startControler(new Controller(){boolean once;public void start(){}public boolean canAddInventoryItem(int id,int n){if(!once){once=true;Native950FeatureState.put(p,1000,new byte[]{1});}return true;}});
   else Native950AchievementGeodesAcceptance.fill(Native950FeatureState.capture(p),0).commit(p);
   menu(f,5514,"Empty");check(Native950RunecraftingPouches.stored(p,Native950RunecraftingPouches.Pouch.GIANT)==2&&f.amount(7936)==0&&progress(p,506)==0,"Refused manual Empty preserves pouch and achievement "+m);p.getControlerManager().removeControlerWithoutCheck();
  }
  try(Native950QuestTestFixture f=fixture("our-partial")){
   fill(f,5514,7936,2);f.approach(altar());for(int i=1;i<27;i++)f.player.getInventory().items.set(i,new Item(526));menu(f,5514,"Empty");
   check(f.amount(7936)==1&&Native950RunecraftingPouches.stored(f.player,Native950RunecraftingPouches.Pouch.GIANT)==1&&progress(f.player,506)==1,"One accepted essence removed from a partial pouch is enough");
  }
  try(Native950QuestTestFixture f=fixture("our-reenter")){
   fill(f,5514,7936,2);f.approach(altar());Player p=f.player;
   p.getControlerManager().startControler(new Controller(){boolean once;public void start(){}public boolean canAddInventoryItem(int id,int n){if(!once){once=true;Native950RunecraftingPouches.empty(p,Native950RunecraftingPouches.Pouch.GIANT);}return true;}});
   menu(f,5514,"Empty");check(f.amount(7936)==2&&Native950RunecraftingPouches.stored(p,Native950RunecraftingPouches.Pouch.GIANT)==0&&progress(p,506)==1,"Reentrant callback commits one inner removal; stale outer transaction cannot duplicate");p.getControlerManager().removeControlerWithoutCheck();
  }
 }
 static NPC summon(Native950QuestTestFixture f,int pouch){
  f.give(pouch,1);menu(f,pouch,"Summon");NPC n=Native950Familiars.activeNpc(f.player);check(n!=null&&Native950Familiars.active(f.player).pouchId==pouch&&f.amount(pouch)==0,"Encrypted Summon creates requested native familiar");return n;
 }
 static void store(Native950QuestTestFixture f,int essence){f.clearInventory();f.give(essence,1);check(Native950FamiliarStorage.storeBackpack(f.player)==1&&f.amount(essence)==0,"Committed native familiar storage holds supplied essence");}
 static void craft(Native950QuestTestFixture f,WorldObject o){f.run(2);f.objectClick(o,1,o.getId());f.run(8);}
 static void valet()throws Exception{
  for(int mode=0;mode<7;mode++){
   Native950QuestTestFixture f=fixture("our-valet");try{
    WorldObject o=altar();f.approach(o);NPC n=null;
    if(mode!=0)n=summon(f,mode==2?12037:12796);
    if(mode!=0&&mode!=1)store(f,mode==3?1436:7936);
    f.give(7936,1);Player p=f.player;
    if(mode==4)p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int count){return false;}});
    if(mode==5)p.getControlerManager().startControler(new Controller(){boolean once;public void start(){}public boolean canDeleteInventoryItem(int id,int count){if(!once){once=true;Native950FamiliarStorage.discard(p);}return true;}});
    craft(f,o);
    if(mode==6){check(progress(p,504)==1&&done(p,504)&&f.amount(7936)==0,"Actual successful Ourania runecrafting with pure-bearing titan awards504");f=f.relog("our-vsaved");check(done(f.player,504),"Valet survives full native save/relog");}
    else check(progress(p,504)==0&&(mode<4?f.amount(7936)==0:f.amount(7936)==1),"Missing/wrong titan or failed/custody-changed craft gives no award "+mode);
    f.player.getControlerManager().removeControlerWithoutCheck();Native950Familiars.clear(f.player);
   }finally{Native950Familiars.clear(f.player);f.close();}
  }
  try(Native950QuestTestFixture f=fixture("our-vpouch")){
   WorldObject o=altar();f.approach(o);summon(f,12796);store(f,7936);fill(f,5514,7936,1);craft(f,o);
   check(progress(f.player,504)==1&&progress(f.player,506)==0&&Native950RunecraftingPouches.stored(f.player,Native950RunecraftingPouches.Pouch.GIANT)==0,"Titan qualifies with craft essence from pouch; manual Empty task remains unearned");Native950Familiars.clear(f.player);
  }
  try(Native950QuestTestFixture f=fixture("our-vmass")){
   WorldObject o=altar();f.approach(o);summon(f,12796);store(f,7936);fill(f,24204,7936,1);
   check(Native950FeatureState.stored(f.player).get(Native950RunecraftingPouchTxn.TAG)!=null,"Filled massive pouch has exact saved custody");craft(f,o);
   check(progress(f.player,504)==1&&Native950RunecraftingPouches.stored(f.player,Native950RunecraftingPouches.Pouch.MASSIVE)==0&&Native950FeatureState.stored(f.player).get(Native950RunecraftingPouchTxn.TAG)==null,"Achievement reservation retains massive-pouch custody retirement");Native950Familiars.clear(f.player);
  }
 }
 public static void main(String[] args){try{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().manualTicksForTest(true);
  Native950World.getInstance().execute(()->{manual();emptyRefusals();valet();Native950AchievementRuneDiaryAcceptance.run();return null;}).get(300,TimeUnit.SECONDS);
  System.out.println("PASS Native950AchievementOuraniaAcceptance: "+checks+" checks");System.exit(0);
 }catch(Throwable e){e.printStackTrace();System.exit(1);}}
}
