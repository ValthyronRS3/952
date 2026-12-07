package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.actions.Action;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.client.Native950DivinationMemorial.Engram;
import com.rs.game.player.client.Native950DivinationMemorial.State;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import static com.rs.game.player.client.Native950DivinationMemorial.*;

/** Real Check/continue/Yes packets; exact selected item and both currencies remain one receipt. */
public final class Native950DivinationEngramChargeAcceptance {
 static int checks,inputs;
 static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
 static void reset(Native950QuestTestFixture f,Engram e,int prestige,int pouch,int backpack){
  f.player.getControlerManager().removeControlerWithoutCheck();f.input.walking();f.player.getActionManager().forceStop();
  f.player.getDialogueManager().finishDialogue();f.player.unlock();f.clearInventory();f.move(3217,3258,0);
  Native950InventionScreens.closeAll(f.player);Native950FeatureState.put(f.player,TAG,null);
  State s=new State();s.tutorial=T_DONE;s.prestige=prestige;s.pouch=pouch;save(f.player,s);
  f.give(e.item,1);f.give(e.energy,e.energyCost(prestige)+9);if(backpack>0)f.give(STRAND,backpack);f.run(2);
 }
 static void prompt(Native950QuestTestFixture f,int slot){f.run(2);f.itemOption(slot,1);f.run(1);check(Native950DivinationSkills11P2Acceptance.pages(f),"Actual Check opens documented charge dialogue");}
 static void accept(Native950QuestTestFixture f){f.choose(1);f.run(1);}
 public static void main(String[]args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
  System.out.println("PASS engram charging: "+checks+" checks / "+inputs+" encrypted inputs; twelve engrams, prestige costs, exact-source callbacks and save/relog.");System.exit(0);
 }
 static void run()throws Exception{
  Native950QuestTestFixture f=new Native950QuestTestFixture("engramcharge",new WorldTile(3217,3258,0));
  try{
   f.level(Skills.DIVINATION,1);
   for(Engram e:Engram.values())for(int prestige:new int[]{0,1,2,250}){
    int cost=e.strandCost(prestige);reset(f,e,prestige,cost/2,cost-cost/2+7);double xp=f.xp(Skills.DIVINATION);
    prompt(f,f.slot(e.item));accept(f);
    check(f.amount(e.item)==0&&f.amount(e.charged)==1&&f.amount(e.energy)==9,"All material costs and exact charged form "+e+"/"+prestige);
    check(state(f.player).pouch==0&&f.amount(STRAND)==7&&state(f.player).prestige==prestige,"Exact pouch/backpack split "+e+"/"+prestige);
    check(f.xp(Skills.DIVINATION)==xp,"Charging awards no hand-in XP and needs no energy-gathering level");
   }
   Engram e=Engram.NARAGI;
   reset(f,e,0,100,0);for(int i=0;i<26;i++)f.give(1511,1);prompt(f,f.slot(e.item));accept(f);
   check(f.amount(e.charged)==1&&f.amount(1511)==26&&f.amount(e.energy)==9&&state(f.player).pouch==20,"Full28-slot exact replacement succeeds");
   reset(f,e,0,80,0);Item first=f.player.getInventory().getItem(f.slot(e.item));f.give(e.item,1);int selected=-1;for(int n=0;n<28;n++)if(f.player.getInventory().getItem(n)!=first&&f.player.getInventory().getItem(n)!=null&&f.player.getInventory().getItem(n).getId()==e.item)selected=n;
   prompt(f,selected);accept(f);check(f.player.getInventory().getItem(0)==first&&f.amount(e.item)==1&&f.amount(e.charged)==1,"Second identical engram converts only the clicked source");
   reset(f,e,0,79,0);f.itemOption(f.slot(e.item),1);f.run(1);check(f.dialogue()!=1188&&f.amount(e.energy)==509&&state(f.player).pouch==79,"Unaffordable Check reports costs without spending energy");
   reset(f,e,0,80,0);prompt(f,f.slot(e.item));f.choose(2);f.run(1);check(f.amount(e.item)==1&&f.amount(e.energy)==509&&state(f.player).pouch==80,"No keeps all resources");
   for(int mode=0;mode<8;mode++){
    reset(f,e,0,80,0);int slot=f.slot(e.item);prompt(f,slot);
    if(mode==0)f.player.getInventory().items.set(slot,new Item(e.item));
    if(mode==1)f.player.getInventory().items.set(slot,new Item(1511));
    if(mode==2)state(f.player).pouch--;
    if(mode==3)state(f.player).prestige=1;
    if(mode==4)f.player.setLocation(new WorldTile(3218,3258,0));
    if(mode==5)f.player.getInventory().getItem(slot).setCharges(1);
    if(mode==6)Native950FeatureState.put(f.player,TAG,new byte[]{99,1,2});
    if(mode==7)f.player.getActionManager().setAction(new Replacement());
    f.response(1188,8);f.run(1);
    check(f.amount(e.charged)==0&&f.amount(e.energy)==509,"Deferred changed quote refuses before costs "+mode);
    if(mode==1)check(f.amount(1511)==1,"Unrelated replacement slot preserved");
    if(mode==6)check(Arrays.equals(Native950FeatureState.stored(f.player).get(TAG),new byte[]{99,1,2}),"Future payload preserved");
   }
   for(int mode=0;mode<14;mode++){
    reset(f,e,0,40,47);final int m=mode;final int slot=f.slot(e.item);final Engram row=e;
    f.player.getControlerManager().startControler(new Controller(){boolean fired;public void start(){}
     public boolean canDeleteInventoryItem(int id,int count){if(fired)return true;fired=true;
      if(m==0)return false;
      if(m==1)state(player).pouch=39;
      if(m==2)state(player).prestige=1;
      if(m==3)player.getInventory().items.set(slot,new Item(row.item));
      if(m==4)player.getInventory().items.set(slot,new Item(1511));
      if(m==5)player.setLocation(new WorldTile(3218,3258,0));
      if(m==6)player.getActionManager().setAction(new Replacement());
      if(m==7)Native950PofDialogue.open(player,Native950PofDialogue.textPage("Replacement conversation"));
      if(m==8)Native950FeatureState.put(player,TAG,new byte[]{99,4,5});
      if(m==9)Native950FeatureState.put(player,62001,new byte[]{1});
      if(m==10)check(!Native950DivinationMemorial.charge(player,row),"Recursive charging refuses without second payment");
      if(m==11){int s=player.getInventory().items.lookupSlot(row.energy);player.getInventory().items.set(s,new Item(row.energy,509));}
      if(m==12)player.lock(3);
      return true;
     }
     public boolean canAddInventoryItem(int id,int count){return m!=13;}
    });
    prompt(f,slot);accept(f);boolean allowed=m==10;
    check(f.amount(e.charged)==(allowed?1:0)&&f.amount(e.energy)==(allowed?9:509)&&f.amount(STRAND)==(allowed?7:47),"Callback material receipt "+m);
    if(m!=8)check(state(f.player).pouch==(allowed?0:m==1?39:40),"Callback pouch only commits with output "+m);
    if(m==4)check(f.amount(1511)==1,"Callback replacement slot remains intact");
    if(m==6)check(f.player.getActionManager().getAction() instanceof Replacement,"Callback replacement action survives");
    if(m==7)check(Native950PofDialogue.current(f.player)!=null,"Callback replacement dialogue survives");
    if(m==8)check(Arrays.equals(Native950FeatureState.stored(f.player).get(TAG),new byte[]{99,4,5}),"Callback future payload survives");
   }
   reset(f,e,0,80,0);byte[] future={99,2,1};Native950FeatureState.put(f.player,TAG,future);f.itemOption(f.slot(e.item),1);f.run(1);
   check(f.amount(e.item)==1&&f.amount(e.energy)==509&&Arrays.equals(future,Native950FeatureState.stored(f.player).get(TAG)),"Unknown saved Memorial state never reset by charging");
   for(int id:new int[]{e.item,e.energy,STRAND}){reset(f,e,0,40,47);f.player.getInventory().getItem(f.slot(id)).setCharges(3);
    check(!Native950DivinationMemorial.charge(f.player,e)&&f.amount(e.item)==1&&f.amount(e.energy)==509&&f.amount(STRAND)==47&&state(f.player).pouch==40,"Opaque source/resource state is preserved "+id);}
   reset(f,e,0,80,0);Native950FeatureState beforeFull=Native950FeatureState.stored(f.player),crowded=beforeFull.with(TAG,null);
   for(int tag=61000;tag<61500;tag++){try{crowded=crowded.with(tag,new byte[]{1});}catch(IllegalArgumentException full){break;}}
   crowded.commit(f.player);check(!Native950DivinationMemorial.charge(f.player,e)&&f.amount(e.item)==1&&f.amount(e.energy)==509&&state(f.player).pouch==80&&Native950FeatureState.stored(f.player)==crowded,"Full feature envelope refuses before any cost");beforeFull.commit(f.player);
   reset(f,e,1,120,8);prompt(f,f.slot(e.item));accept(f);int expectedPouch=state(f.player).pouch;
   inputs+=f.inputs;f=f.relog("engramreload");check(f.amount(e.charged)==1&&f.amount(e.energy)==9&&state(f.player).pouch==expectedPouch&&state(f.player).prestige==1,"Real character codec keeps charged item and exact currency together");
  }finally{inputs+=f.inputs;f.close();}
 }
 static final class Replacement extends Action {public boolean start(Player p){setActionDelay(p,31);return true;}public boolean process(Player p){return true;}public int processWithDelay(Player p){return 0;}public void stop(Player p){}}
}
