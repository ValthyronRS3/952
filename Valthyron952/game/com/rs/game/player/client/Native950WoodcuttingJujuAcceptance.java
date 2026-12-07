package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.content.Pots;
import com.rs.game.player.content.jujupotions.JujuPotionManager;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.DoubleSupplier;

/** Native ordinary juju banking, exact online duration, refund guards and logout semantics. */
public final class Native950WoodcuttingJujuAcceptance {
 static int checks;static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static void reset(Native950WoodcuttingAcceptance.Fixture f){Native950WoodcuttingSpiritsAcceptance.reset(f);Native950WoodcuttingJuju.forget(f.p);Native950Abilities.attach(f.p);Native950WoodcuttingItems.restore(f.p,new int[0]);f.p.jujuPotions.addActive(Pots.Effects.WOODCUTTING_JUJU,0,6);}
 static int bank(Native950WoodcuttingAcceptance.Fixture f,int id){Item i=f.p.getBank().getItem(id);return i==null?0:i.getAmount();}
 static void noPotion(Native950WoodcuttingAcceptance.Fixture f){f.p.jujuPotions=new JujuPotionManager();f.p.jujuPotions.setPlayer(f.p);}
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS: "+checks+" ordinary juju Woodcutting checks: native dose/action, 10% boundary, 30s timer, paired outputs/porters, full backpack, callback refusal and saved logout exclusions");}
 static void run()throws Exception{
  DoubleSupplier prior=Native950WoodcuttingJuju.rolls,perfect=Native950GatheringDwarvenTools.jujuRolls;
  try(Native950WoodcuttingAcceptance.Fixture f=new Native950WoodcuttingAcceptance.Fixture()){
   reset(f);noPotion(f);f.p.getInventory().items.set(1,new Item(20015));Native950Potions.Result drank=Native950Potions.drink(f.p,Native950Skilling.containers(f.p),1,20015);
   check(drank.accepted&&f.amount(20016)==1&&f.p.jujuPotions.isActive(Pots.Effects.WOODCUTTING_JUJU),"Native Drink consumes exactly one ordinary juju dose");
   Native950WoodcuttingJuju.rolls=()->0;double xp=Native950WoodcuttingSpiritsAcceptance.chop(f,38731);check(Math.abs(xp-37.5)<.001&&bank(f,1521)==1&&f.amount(1521)==0&&Native950WoodcuttingJuju.active(f.p),"Actual oak grants base XP and initiates banking");
   reset(f);Native950WoodcuttingJuju.rolls=()->.1;check(Native950WoodcuttingSpirits.receive(f.p,1521,1,null)==1&&!Native950WoodcuttingJuju.active(f.p)&&f.amount(1521)==1,"Exactly10% boundary misses");
   reset(f);Native950WoodcuttingJuju.rolls=()->.099999;check(Native950WoodcuttingSpirits.receive(f.p,1521,1,null)==1&&Native950WoodcuttingJuju.active(f.p)&&bank(f,1521)==1,"Below10% boundary triggers");
   noPotion(f);long start=Native950Abilities.clock(f.p);for(int i=0;i<49;i++){Native950Abilities.tick(f.p);f.tick();}check(Native950Abilities.clock(f.p)-start==49&&Native950WoodcuttingJuju.active(f.p),"Banking lasts49 ticks after potion expires");
   Native950Abilities.tick(f.p);f.tick();check(!Native950WoodcuttingJuju.active(f.p)&&Native950WoodcuttingSpirits.receive(f.p,1521,1,null)==1&&f.amount(1521)==1,"Banking expires at exactly50 ticks/30seconds");
   reset(f);Native950WoodcuttingJuju.rolls=()->0;Native950WoodcuttingSpirits.receive(f.p,1521,1,null);for(int i=0;i<25;i++){Native950Abilities.tick(f.p);f.tick();}Native950WoodcuttingSpirits.receive(f.p,1521,1,null);for(int i=0;i<25;i++){Native950Abilities.tick(f.p);f.tick();}check(!Native950WoodcuttingJuju.active(f.p),"Existing banking does not refresh on every log");
   reset(f);f.p.getInventory().items.set(1,new Item(54916,4));f.p.getInventory().items.set(2,new Item(29276));Native950DivinationPorter.save(f.p,0,1);
   check(Native950WoodcuttingSpirits.receive(f.p,1521,1,null)==2&&bank(f,1521)==2&&Native950DivinationPorter.charges(f.p)==1&&f.amount(54916)==3,"Juju banks both spirit logs without consuming a porter");
   for(int i=0;i<28;i++)if(f.p.getInventory().getItem(i)==null)f.p.getInventory().items.set(i,new Item(1511));check(Native950WoodcuttingSpirits.canReceive(f.p,1521,1,null)&&Native950WoodcuttingSpirits.receive(f.p,1521,1,null)==2&&bank(f,1521)==4,"Active banking supports full backpack");
   reset(f);Native950GatheringDwarvenTools.jujuRolls=()->0;f.p.jujuPotions.addActive(Pots.Effects.PERFECT_WOODCUTTING_JUJU,1,0);xp=Native950WoodcuttingSpiritsAcceptance.chop(f,38731);check(Math.abs(xp-75)<.001&&bank(f,1521)==2&&f.amount(1521)==0,"Ordinary and perfect juju stack on actual action");
   reset(f);Native950GatheringDwarvenTools.jujuRolls=()->1;f.p.getInventory().items.set(1,new Item(34518,1,3));Native950FeatureState.put(f.p,196,new byte[]{1,1});f.p.getInventory().items.set(2,new Item(54916,3));xp=Native950WoodcuttingSpiritsAcceptance.chop(f,38731);check(xp==0&&bank(f,1521)==4&&f.amount(54916)==1,"Resource-mode chainaxe and bottled spirits all bank without XP");
   reset(f);Native950WoodcuttingJuju.rolls=()->{throw new AssertionError("Preview must not roll juju");};check(Native950WoodcuttingSpirits.canReceive(f.p,1521,1,null)&&!Native950WoodcuttingJuju.active(f.p),"Capacity previews cannot grant or roll juju");
   Native950WoodcuttingJuju.rolls=()->0;f.p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});check(Native950WoodcuttingSpirits.receive(f.p,1521,1,null)<0&&!Native950WoodcuttingJuju.active(f.p)&&bank(f,1521)==0,"Controller veto cannot grant banking timer or logs");
   reset(f);f.p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){noPotion(f);return true;}});check(Native950WoodcuttingSpirits.receive(f.p,1521,1,null)<0&&!Native950WoodcuttingJuju.active(f.p)&&bank(f,1521)==0,"Reentrant potion replacement invalidates pending proc");
   reset(f);f.p.jujuPotions.addActive(Pots.Effects.PERFECT_WOODCUTTING_JUJU,1,0);byte[] timers=Native950PotionTimers.capture(f.p);List<Native950PotionTimers.Extra> extras=Native950PotionBuffs.capture(f.p);
   check(extras.stream().noneMatch(e->e.kind==Native950PotionBuffs.KIND_JUJU&&e.detail==Native950PotionBuffs.jujuCode(Pots.Effects.WOODCUTTING_JUJU)),"Ordinary potion does not enter saved timer payload");
   check(extras.stream().anyMatch(e->e.kind==Native950PotionBuffs.KIND_JUJU&&e.detail==Native950PotionBuffs.jujuCode(Pots.Effects.PERFECT_WOODCUTTING_JUJU)),"Perfect potion still enters saved timer payload");
   noPotion(f);Native950PotionTimers.restore(f.p,timers);check(!f.p.jujuPotions.isActive(Pots.Effects.WOODCUTTING_JUJU)&&f.p.jujuPotions.isActive(Pots.Effects.PERFECT_WOODCUTTING_JUJU),"Actual potion-timer restore retains perfect but not ordinary");
   Native950PotionBuffs.restore(f.p,Collections.singletonList(new Native950PotionTimers.Extra(Native950PotionBuffs.KIND_JUJU,Native950PotionBuffs.jujuCode(Pots.Effects.WOODCUTTING_JUJU),System.currentTimeMillis()+360000,0)));check(!f.p.jujuPotions.isActive(Pots.Effects.WOODCUTTING_JUJU),"Older saves cannot resurrect ordinary juju after logout");
   reset(f);Native950WoodcuttingSpirits.receive(f.p,1521,1,null);check(Native950WoodcuttingJuju.active(f.p),"Disconnect fixture active");f.channel.close();check(!Native950WoodcuttingJuju.active(f.p),"Disconnect invalidates transient banking immediately");
  }finally{Native950WoodcuttingJuju.rolls=prior;Native950GatheringDwarvenTools.jujuRolls=perfect;}
 }
}
