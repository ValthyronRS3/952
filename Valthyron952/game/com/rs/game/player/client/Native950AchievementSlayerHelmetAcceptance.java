package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** The account-wide lens unlock must precede an accepted equip of the highest helmet tier. */
public final class Native950AchievementSlayerHelmetAcceptance {
 static int checks;
 static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
 static boolean done(Native950QuestTestFixture f){return Native950AchievementRegionalChainsAcceptance.done(f,3611);}
 static void wear(Native950QuestTestFixture f,int id){
  int option=0;for(int op=1;op<=8;op++)if(Native950InventoryMenu.equipmentCacheOption(f.player,id,op)>0){option=op;break;}
  check(option>0,"Cache-authored helmet menu has Wear");f.run(2);f.itemOption(f.slot(id),option);f.run(2);
 }
 static void takeOff(Native950QuestTestFixture f){int id=f.player.getEquipment().getItem(Equipment.SLOT_HAT).getId();check(Native950EquipmentActions.remove(f.player,Native950Skilling.containers(f.player),Equipment.SLOT_HAT,id).accepted,"Remove worn helmet");f.run(2);}
 static void run()throws Exception{
  Native950QuestTestFixture f=Native950AchievementProductionChainsAcceptance.fixture("lens-diary",3217,3258);
  try{
   Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(3611).completion.get(0);
   check(c.kind==Native950AchievementDefinitions.Kind.VARBIT&&c.target==1&&c.ids.length==1&&c.ids[0]==56741,"Paired cache completion binding");
   f.give(40377,1);f.run(2);wear(f,40377);
   check(Native950SlayerHelmet.wornTier(f.player)==5&&!done(f),"Plain corrupted helmet cannot award without permanent lens upgrade");takeOff(f);
   f.give(Native950SlayerHelmet.ENSOULED_LENS,1);f.give(15492,1);f.run(2);
   Native950AchievementRegionalSkillAcceptance.refuse(f);f.useItemOnItem(Native950SlayerHelmet.ENSOULED_LENS,15492);f.run(2);
   check(f.amount(Native950SlayerHelmet.ENSOULED_LENS)==1&&!Native950AbilityUnlocks.has(f.player,Native950SlayerHelmet.LENS_UNLOCK)&&!done(f),"Refused lens attachment preserves lens, unlock and achievement");
   f.player.getControlerManager().removeControlerWithoutCheck();f.useItemOnItem(Native950SlayerHelmet.ENSOULED_LENS,15492);f.run(2);
   check(f.amount(Native950SlayerHelmet.ENSOULED_LENS)==0&&Native950AbilityUnlocks.has(f.player,Native950SlayerHelmet.LENS_UNLOCK)&&!done(f),"Actual lens-on-full-helmet consumes lens; attachment alone earns nothing");
   wear(f,15492);check(!done(f),"Lower tier helmet remains excluded after upgrade");takeOff(f);
   f=f.relog("lens-stage");check(Native950AbilityUnlocks.has(f.player,Native950SlayerHelmet.LENS_UNLOCK)&&!done(f),"Lens upgrade persists before qualifying equip");
   f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canEquip(int slot,int id){return false;}});
   wear(f,40377);check(f.amount(40377)==1&&!done(f),"Refused equip preserves inventory and earns nothing");f.player.getControlerManager().removeControlerWithoutCheck();
   f.level(Skills.DEFENCE,69);wear(f,40377);check(f.amount(40377)==1&&!done(f),"Equipment level gate rejects low Defence");f.level(Skills.DEFENCE,99);
   wear(f,40377);check(Native950SlayerHelmet.necromancyTier(f.player)==5&&done(f),"Accepted corrupted helmet after lens unlock completes achievement");
   f=f.relog("lens-done");check(done(f),"Completed achievement survives full save/relog");
   takeOff(f);check(done(f),"Earned achievement remains after removing helmet");
  }finally{f.close();}
 }
 public static void main(String[]a){try{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));
  Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
  System.out.println("PASS Native950AchievementSlayerHelmetAcceptance: "+checks+" checks");System.exit(0);
 }catch(Throwable e){e.printStackTrace();System.exit(1);}}
}
