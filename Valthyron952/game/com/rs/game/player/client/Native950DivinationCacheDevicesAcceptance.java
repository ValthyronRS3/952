package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.actions.Action;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import static com.rs.game.player.client.Native950DndGuthixianCache.*;

/** Native Weave/Throw/Destroy and real activity actors; cursor activation is deliberately not asserted. */
public final class Native950DivinationCacheDevicesAcceptance {
 static int checks,inputs;static Native950DndGuthixianCache gc;
 static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 public static void main(String[]a)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));
  Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("PASS Cache device custody and9x9: "+checks+" checks / "+inputs+" encrypted inputs");System.exit(0);
 }
 static void reset(Native950QuestTestFixture f,int memories,int energy,int devices){
  f.player.getControlerManager().forceStop();f.player.getActionManager().forceStop();f.player.getDialogueManager().finishDialogue();f.player.unlock();
  f.move(5791,5786,2);f.clearInventory();gc.devices.clear();if(memories>0)f.give(UNSTABLE_MEMORY,memories);if(energy>0)f.give(ENERGY,energy);if(devices>0)f.give(DEVICE,devices);
 }
 static void run()throws Exception{
  gc=Native950DndGuthixianCache.live();Native950Divination.Colony colony=Native950Divination.colony("flickering");Native950QuestTestFixture f=new Native950QuestTestFixture("deviceproof",colony.standing());
  try{
   f.level(Skills.DIVINATION,90);setCounter(f.player,800);WorldObject rift=World.getObjectWithType(new WorldTile(colony.riftX,colony.riftY,0),10);
   f.objectClick(rift,5,rift.getId());f.run(3);gc.worldTick();gc.playerTick(f.player);Visit v=gc.visit(f.player);check(v!=null,"Real Cache entry creates owned visit");
   for(int clicked:new int[]{ENERGY,UNSTABLE_MEMORY}){
    reset(f,7,15,2);double xp=f.player.getSkills().getXp(Skills.DIVINATION);int points=v.points,subdued=v.subdued;
    f.itemOption(f.slot(clicked),1);f.run(1);check(f.amount(UNSTABLE_MEMORY)==1&&f.amount(ENERGY)==3&&f.amount(DEVICE)==5,"Actual native Weave consumes2+4 for each of3devices from source"+clicked);
    check(f.player.getSkills().getXp(Skills.DIVINATION)==xp&&v.points==points&&v.subdued==subdued,"Weave grants no XP/score/subdual");
   }
   reset(f,3,5,0);while(f.player.getInventory().getFreeSlots()>0)f.give(1511,1);int logs=f.amount(1511);f.itemOption(f.slot(ENERGY),1);f.run(1);
   check(f.amount(UNSTABLE_MEMORY)==1&&f.amount(ENERGY)==1&&f.amount(DEVICE)==1&&f.amount(1511)==logs,"Full backpack with remainders uses slots freed by six nonstackable ingredients");
   reset(f,2,4,0);while(f.player.getInventory().getFreeSlots()>0)f.give(1511,1);logs=f.amount(1511);f.itemOption(f.slot(UNSTABLE_MEMORY),1);f.run(1);
   check(f.amount(DEVICE)==1&&f.amount(UNSTABLE_MEMORY)==0&&f.amount(ENERGY)==0&&f.amount(1511)==logs,"Slots freed by consumed ingredients permit full-pack completion");
   reset(f,2,4,Integer.MAX_VALUE);f.itemOption(f.slot(ENERGY),1);f.run(1);check(f.amount(DEVICE)==Integer.MAX_VALUE&&f.amount(ENERGY)==4&&f.amount(UNSTABLE_MEMORY)==2,"Device-stack overflow preserves all inputs");
   for(int clicked:new int[]{ENERGY,UNSTABLE_MEMORY,DEVICE}){
    reset(f,7,15,4);f.itemOption(f.slot(clicked),8);f.run(1);check(f.amount(ENERGY)==0&&f.amount(UNSTABLE_MEMORY)==0&&f.amount(DEVICE)==0,"Actual Destroy deletes all three unstable types atomically"+clicked);
   }
   for(int kind=0;kind<3;kind++)for(int mode=0;mode<12;mode++){
    reset(f,7,15,4);final int operation=kind,m=mode,slot=f.slot(kind==0?ENERGY:DEVICE);final Item source=f.player.getInventory().getItem(slot);final Visit owner=gc.visit(f.player);
    f.player.getControlerManager().startControler(new Controller(){boolean fired;public void start(){}
     public boolean canDeleteInventoryItem(int id,int amount){if(fired)return true;fired=true;
      if(m==0)return false;
      if(m==1)player.getInventory().items.set(slot,new Item(source.getId(),source.getAmount()));
      if(m==2)player.setLocation(new WorldTile(5792,5786,2));
      if(m==3)player.getActionManager().setAction(new Replacement());
      if(m==4)Native950PofDialogue.open(player,Native950PofDialogue.textPage("Keep this replacement."));
      if(m==5)Native950FeatureState.put(player,62002,new byte[]{1});
      if(m==6)gc.visits.put(player.getUsername().toLowerCase(java.util.Locale.ROOT),new Visit(player));
      if(m==7)player.lock(3);
      if(m==8)player.getInventory().getItem(slot).setCharges(4);
      if(m==9)check(!Native950DivinationCacheDevices.item(gc,player,slot,source.getId(),operation==0?"Weave":operation==1?"Throw":"Destroy"),"Recursive operation is refused");
      if(m==10){player.reset(true);check(!Native950DivinationCacheDevices.item(gc,player,slot,source.getId(),operation==0?"Weave":operation==1?"Throw":"Destroy"),"Reset cannot bypass recursion guard");player.lock(3);}
      return true;
     }
     public boolean canAddInventoryItem(int id,int amount){return m!=11;}
    });
    int option=kind==2?8:1;
    if(mode==8){Native950DivinationCacheDevices.item(gc,f.player,slot,source.getId(),kind==0?"Weave":kind==1?"Throw":"Destroy");source.setCharges(0);}
    else {f.itemOption(slot,option);f.run(1);}boolean allowed=mode==9||mode==11&&kind!=0;
    check(f.amount(DEVICE)==(allowed?(kind==0?7:kind==1?3:0):4),"Callback preserves exact devices kind="+kind+" mode="+mode);
    check(f.amount(UNSTABLE_MEMORY)==(allowed?(kind==0?1:kind==1?7:0):7)&&f.amount(ENERGY)==(allowed?(kind==0?3:kind==1?15:0):15),"Callback ingredients agree with output kind="+kind+" mode="+mode);
    check(gc.devices.size()==(allowed&&kind==1?1:0),"No device field before committed exact debit kind="+kind+" mode="+mode);
    if(mode==3)check(f.player.getActionManager().getAction() instanceof Replacement,"Replacement action retained");
    gc.visits.put(f.player.getUsername().toLowerCase(java.util.Locale.ROOT),owner);
   }
   reset(f,0,0,2);int pts=v.points,sub=v.subdued;double xp=f.player.getSkills().getXp(Skills.DIVINATION);f.itemOption(f.slot(DEVICE),1);f.run(1);
   check(f.amount(DEVICE)==1&&gc.devices.size()==1,"Native Throw commits exactly one device");long[] field=gc.devices.get(0);check(field[0]==5791&&field[1]==5786,"Current documented feet fallback kept, no false native cursor claim");
   check(v.points==pts&&v.subdued==sub&&f.player.getSkills().getXp(Skills.DIVINATION)==xp,"Thrown field never awards subduals/points/XP");
   Native950DndGuthixianCache.Auto auto=gc.autos.get(0);WorldTile old=new WorldTile(auto.npc);
   for(int dx=-5;dx<=5;dx++)for(int dy=-5;dy<=5;dy++){
    auto.npc.setLocation(new WorldTile(5791+dx,5786+dy,2));check((gc.device(auto)!=null)==(Math.abs(dx)<=4&&Math.abs(dy)<=4),"Exactly81tiles inside9x9 dx="+dx+" dy="+dy);
   }
   auto.npc.setLocation(new WorldTile(5791,5786,1));check(gc.device(auto)==null,"Different plane cannot be distracted");auto.npc.setLocation(old);
   long time=gc.tick;gc.tick=field[2];check(gc.device(auto)==null,"Expired field refuses before housekeeping");gc.tick=time;
   reset(f,2,4,1);gc.onLogout(f.player);check(!Native950DivinationCacheDevices.item(gc,f.player,f.slot(ENERGY),ENERGY,"Weave")&&f.amount(ENERGY)==4&&f.amount(UNSTABLE_MEMORY)==2,"No active visit refuses unchanged");
   check(Native950DivinationCacheDevices.item(gc,f.player,f.slot(DEVICE),DEVICE,"Destroy")&&f.amount(ENERGY)==0&&f.amount(UNSTABLE_MEMORY)==0&&f.amount(DEVICE)==0,"Destroy remains allowed outside an owned visit");
  }finally{inputs=f.inputs;gc.onLogout(f.player);f.close();}
 }
 static final class Replacement extends Action{public boolean start(Player p){setActionDelay(p,31);return true;}public boolean process(Player p){return true;}public int processWithDelay(Player p){return 0;}public void stop(Player p){}}
}
