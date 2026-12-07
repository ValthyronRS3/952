package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import java.io.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

public final class Native950LuckPotionAcceptance {
 static int checks;
 static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  try{Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);}catch(Throwable e){e.printStackTrace();System.exit(1);return;}
  System.out.println("PASS Native950LuckPotionAcceptance: "+checks+" native drinks, active-time persistence, luck tiers, buffs and transaction checks");System.exit(0);
 }
 static void run()throws Exception{
  try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   Player p=f.player;Native950BuffBar.attach(p);Native950BuffBar.bootstrap(p);
   check(Native950Potions.supports(37963)&&Native950Potions.supports(39820),"Both single-dose drinks match pinned cache");
   check(com.rs.game.player.content.Pots.getPot(37963).isPotion()&&com.rs.game.player.content.Pots.getPot(39820).isPotion(),"Single-dose potions return ordinary vials");
   f.give(37963,1);f.run(2);f.button(37963,1);f.drain();
   check(f.amount(37963)==0&&f.amount(229)==1,"Encrypted Drink consumes potion and leaves vial");
   check(Native950LuckPotions.tier(p)==2&&Native950SerenSpirit.luckTier(p)==2&&Native950MiningBoosts.metamorphicPercent(p)==2,"Tier2 reaches Seren and geode reward hosts");
   check(Native950BuffBar.shown(p,33985)==6000,"Client receives one-hour luck buff");
   check(!Native950Potions.drink(p,Native950Skilling.containers(p),f.slot(229),37963).accepted,"Stale drink cannot reuse vial");
   int[] s=Native950LuckPotions.state(p);Native950LuckPotions.tick(p);check(Native950LuckPotions.state(p)[0]==s[0]-1,"Active native tick decrements once");
   ByteArrayOutputStream bytes=new ByteArrayOutputStream();Native950FeatureState.stored(p).encode(new DataOutputStream(bytes));
   Native950FeatureState saved=Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
   Native950FeatureState.put(p,225,null);saved.commit(p);check(Native950LuckPotions.state(p)[0]==5999,"Save-load preserves remaining ticks, not a wall-clock deadline");
   Object death=Native950FeatureState.snapshotAcrossReset(p);Native950FeatureState.put(p,225,null);Native950FeatureState.restoreAfterReset(p,death);
   check(Native950LuckPotions.state(p)[0]==5999,"Death feature snapshot preserves potion effect");
   Native950LuckPotions.start(p,3);check(Native950SerenSpirit.luckTier(p)==3,"Enhanced potion supersedes lower luck");
   p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(39812));check(Native950SerenSpirit.luckTier(p)==4,"Tier4 ring supersedes potions");
   p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(39818));check(Native950SerenSpirit.luckTier(p)==3,"Tier1 ring cannot downgrade enhanced luck");
   p.getEquipment().getItems().set(Equipment.SLOT_RING,null);
   Native950FeatureState.put(p,225,Native950LuckPotions.encode(new int[]{7,1}));Native950LuckPotions.tick(p);
   check(Native950SerenSpirit.luckTier(p)==2&&Native950LuckPotions.state(p)[0]==6,"Expired enhanced effect falls back to remaining ordinary effect");
   check(Native950BuffBar.shown(p,34527)==-1,"Expired enhanced countdown removed");
   for(int i=0;i<6;i++)Native950LuckPotions.tick(p);
   check(Native950LuckPotions.tier(p)==0&&Native950MiningBoosts.metamorphicPercent(p)==1&&Native950FeatureState.stored(p).get(225)==null,"Final expiry removes luck and empty persisted record");
   check(!Native950LuckPotions.valid(new byte[9])&&!Native950LuckPotions.valid(Native950LuckPotions.encode(new int[]{6001,0})),"Corrupt or overlong timers rejected");
   Native950LuckPotions.start(p,2);Native950GraceAcceptance.wear(p,490);f.give(29285,1);
   Native950GraceOfTheElves.charge(p,Equipment.SLOT_AMULET,true,-1,false,false);Native950LuckPotions.tick(p);f.response(1188,8);
   check(Native950GraceAcceptance.held(p)==500&&f.amount(29285)==0,"Unrelated ticking luck timer does not invalidate porter overflow consent");
   f.drain();check(f.transport.terminalFailure()==null,"Healthy native potion and buff transport");
  }
  for(int mode=0;mode<4;mode++)try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   Player p=f.player;f.give(39820,1);final int m=mode;
   p.getControlerManager().startControler(new Controller(){boolean used;public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(!used){used=true;
    if(m==0)return false;if(m==1)p.getInventory().items.set(f.slot(39820),new Item(39820));if(m==2)Native950FeatureState.put(p,225,Native950LuckPotions.encode(new int[]{1,0}));if(m==3)Native950Potions.drink(p,Native950Skilling.containers(p),f.slot(39820),39820);
   }return true;}});
   boolean accepted=Native950Potions.drink(p,Native950Skilling.containers(p),f.slot(39820),39820).accepted;
   if(mode==3)check(accepted&&f.amount(39820)==0&&f.amount(229)==1&&Native950LuckPotions.tier(p)==3,"Reentrant controller only consumes one potion");
   else check(!accepted&&f.amount(39820)==1&&f.amount(229)==0&&Native950LuckPotions.tier(p)!=3,"Rejected/stale callback never pays enhanced effect "+mode);
  }
 }
}
