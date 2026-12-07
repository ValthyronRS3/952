package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.WorldTile;import com.rs.game.item.Item;import com.rs.game.player.Skills;import com.rs.game.player.controllers.Controller;import java.nio.file.Paths;import java.util.concurrent.TimeUnit;
/** Actual encrypted activation, all six personal pipe vars and world-area buff lifecycle. */
public final class Native950SmithingWorkshopEffectsAcceptance {
 static int checks,inputs;static long now=1000000000L;static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static void reset(Native950QuestTestFixture f){f.input.walking();f.player.getControlerManager().removeControlerWithoutCheck();f.clearInventory();f.player.setLocation(new WorldTile(3040,3339,0));f.run(2);}
 static void activate(Native950QuestTestFixture f){f.itemOption(f.slot(44837),1);f.run(1);}
 public static void main(String[]a)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS native workshop Luminite effects: "+checks+" checks, "+inputs+" encrypted inputs");}
 static void run()throws Exception{
  Native950SmithingWorkshopEffects.verify();Native950BuffBar.verifyCacheBindings();Native950SmithingWorkshop.resetInjector();Native950SmithingWorkshop.clock=()->now;
  Native950QuestTestFixture f=new Native950QuestTestFixture("luminite-a",new WorldTile(3040,3339,0)),g=new Native950QuestTestFixture("luminite-b",new WorldTile(3041,3339,0),2);
  Native950BuffBar.attach(f.player);Native950BuffBar.bootstrap(f.player);Native950BuffBar.attach(g.player);Native950BuffBar.bootstrap(g.player);
  try{
   f.player.getVarsManager().setVar(5730,0x80400201);Native950SmithingWorkshop.setBurst(f.player,0x15);Native950SmithingWorkshop.setBurst(g.player,0x2a);f.run(1);g.run(1);
   check(f.varps.containsKey(5730)&&g.varps.containsKey(5730),"Actual native pipe parent packet survives encrypted transport");
   check((f.varps.get(5730)&~0x7ffc00)==0x80000201,"Native parent preserves every unrelated bit");
   for(int i=0;i<6;i++){check(((f.varps.get(5730)>>(10+i*2))&3)==((0x15>>i)&1),"First player personal burst form "+i);check(((g.varps.get(5730)>>(10+i*2))&3)==((0x2a>>i)&1),"Second player personal burst form "+i);}
   f.give(44837,3);activate(f);g.run(1);check(f.amount(44837)==2&&Native950SmithingWorkshop.injectorRemainingMs()==300000,"Native Activate consumes exactly one stacked injector for five minutes");
   check(Native950BuffBar.shown(f.player,43721)==500&&Native950BuffBar.shown(g.player,43721)==500,"Both native players see actual 500-tick Luminite buff");
   check(Native950HunterMarkShopAcceptance.script(f,4252,43721,500)&&Native950HunterMarkShopAcceptance.script(g,4252,43721,500),"Both channels invoke authored varc6645 timer writer");
   for(int i=0;i<6;i++){check(((f.varps.get(5730)>>(10+i*2))&3)==(((0x15>>i)&1)|2),"First player blue pipe retains burst "+i);check(((g.varps.get(5730)>>(10+i*2))&3)==(((0x2a>>i)&1)|2),"Second player blue pipe retains burst "+i);}
   activate(f);g.run(1);check(f.amount(44837)==1&&Native950SmithingWorkshop.injectorRemainingMs()==600000&&Native950BuffBar.shown(g.player,43721)==1000,"Second activation extends everyone's existing deadline");
   long old=Native950SmithingWorkshop.injectorDeadline();g.player.setLocation(new WorldTile(3200,3200,0));g.run(1);check(Native950BuffBar.shown(g.player,43721)==-1&&Native950SmithingWorkshop.injectorBase(g.player)==0&&Native950SmithingWorkshop.injectorDeadline()==old,"Leaving removes personal icon/benefit but preserves world timer");g.player.setLocation(new WorldTile(3041,3339,0));g.run(1);check(Native950BuffBar.shown(g.player,43721)==1000&&Native950SmithingWorkshop.injectorBase(g.player)==1,"Re-entry acquires remaining world buff");
   now+=600000;f.run(1);g.run(1);check(!Native950SmithingWorkshop.injectorActive()&&Native950BuffBar.shown(f.player,43721)==-1&&Native950BuffBar.shown(g.player,43721)==-1,"World expiry clears both HUD entries");check(((f.varps.get(5730)>>10)&3)==1&&((g.varps.get(5730)>>10)&3)==0,"Expiry returns independent ordinary pipe forms");
   reset(f);f.give(44837,1);f.player.setLocation(new WorldTile(3200,3200,0));activate(f);check(f.amount(44837)==1&&!Native950SmithingWorkshop.injectorActive(),"Outside workshop cannot consume or start buff");
   for(int mode=0;mode<7;mode++){
    Native950SmithingWorkshop.resetInjector();reset(f);f.give(44837,2);final int m=mode;final Native950QuestTestFixture other=g;
    f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){if(m==0)return false;if(m==1)player.setLocation(new WorldTile(3042,3339,0));if(m==2)player.getInventory().items.set(0,new Item(44837,2));if(m==3)player.getInventory().getItem(0).setAmount(3);if(m==4)check(!Native950SmithingWorkshopEffects.activate(player,0),"Recursive activation refused");if(m==5){other.clearInventory();other.give(44837,1);check(Native950SmithingWorkshopEffects.activate(other.player,other.slot(44837)),"Other player's valid activation commits during callback");}if(m==6)player.getInventory().items.set(1,new Item(1511));return true;}});
    activate(f);check(f.amount(44837)==(m==3?3:m==4?1:2),"Exact token custody after callback mode "+m);check(Native950SmithingWorkshop.injectorRemainingMs()==((m==4||m==5)?300000:0),"No free time or overwritten new deadline after callback mode "+m);
   }
   f.player.getControlerManager().removeControlerWithoutCheck();Native950SmithingWorkshop.resetInjector();reset(f);for(int i=0;i<1728;i++)Native950SmithingWorkshop.extendInjector();f.run(1);check(Native950SmithingWorkshop.injectorRemainingMs()==518400000&&Native950BuffBar.shown(f.player,43721)==864000,"Six-day accumulated world buff is not clamped to generic five-hour HUD cap");
   inputs+=g.inputs;g=g.relog("luminite-c");Native950BuffBar.attach(g.player);Native950BuffBar.bootstrap(g.player);g.run(1);check(Native950SmithingWorkshop.burst(g.player)==0&&Native950BuffBar.shown(g.player,43721)==864000,"Relog clears personal burst state and reacquires live world timer");
   Native950SmithingWorkshop.resetInjector();f.run(1);g.run(1);check(Native950BuffBar.shown(g.player,43721)==-1&&Native950SmithingWorkshop.injectorRemainingMs()==0,"Server-reset seam clears shared timer without persistence");
  }finally{Native950SmithingWorkshop.clock=System::currentTimeMillis;Native950SmithingWorkshop.resetInjector();inputs+=f.inputs+g.inputs;f.close();g.close();}
 }
}


