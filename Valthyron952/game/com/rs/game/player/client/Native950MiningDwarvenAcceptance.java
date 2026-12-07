package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.mining.Mining;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual mapped rocks and original Mining action: ramhammer swing, progress and award ownership. */
public final class Native950MiningDwarvenAcceptance{
 static int checks;static Method find;static Field progress;
 static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static boolean near(double a,double b){return Math.abs(a-b)<.0001;}
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  find=Native950MiningFourthPassAcceptance.class.getDeclaredMethod("findRock",com.rs.game.player.Player.class,String.class);find.setAccessible(true);progress=Mining.class.getDeclaredField("oreProgress");progress.setAccessible(true);
  Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("PASS: "+checks+" ramhammer checks: native swings, twice XP/no progress, twice progress/no XP, zero-fill urn, full backpack, last use, pickaxe charges and item XP");
 }
 static int charges(Native950MiningFourthPassAcceptance.Fixture f){for(Item i:f.player.getInventory().items.getItems())if(i!=null&&i.getId()==34519)return i.getCharges();return 0;}
 static void mode(Native950MiningFourthPassAcceptance.Fixture f,boolean resource,int charges){Native950FeatureState.put(f.player,196,new byte[]{1,(byte)(resource?2:0)});f.player.getInventory().items.set(0,new Item(34519,1,charges));}
 static Mining swing(Native950MiningFourthPassAcceptance.Fixture f,WorldObject rock)throws Exception{int n=charges(f);f.object(rock,1);for(int t=0;t<200&&charges(f)==n;t++)f.tick();check(charges(f)==n-1,"One hammer charge per successful swing");Mining mining=(Mining)f.player.getActionManager().getAction();check(mining!=null,"Original Mining action remains active");return mining;}
 static void run()throws Exception{
  for(boolean resource:new boolean[]{false,true})try(Native950MiningFourthPassAcceptance.Fixture f=new Native950MiningFourthPassAcceptance.Fixture("ram"+resource,1,3285,3365,0)){
   double x=f.player.getSkills().getXp(Skills.MINING);f.player.getSkills().addXp(Skills.MINING,1);double rate=f.player.getSkills().getXp(Skills.MINING)-x;
   mode(f,resource,3);check(Native950Skilling.giveItem(f.player,1265,1)&&Native950Skilling.giveItem(f.player,20406,1),"Pickaxe and urn installed");
   WorldObject rock=(WorldObject)find.invoke(null,f.player,"copper");Native950MiningData.Rock row=Native950Mining.rock(rock);x=f.player.getSkills().getXp(Skills.MINING);Mining action=swing(f,rock);
   int damage=Native950Mining.lastSwingDamage;Item urn=f.player.getInventory().getItem(f.player.getInventory().items.lookupSlot(20407));
   if(resource){
    check(near(f.player.getSkills().getXp(Skills.MINING),x),"Resource swing pays no Mining XP");check(urn!=null&&urn.getCharges()==0,"Resource swing starts an empty urn without filling it");
    check(progress.getInt(action)+f.player.getInventory().getAmountOf(436)*row.durability==2*damage,"Resource swing applies twice normal damage");
   }else{
    check(progress.getInt(action)==0&&f.player.getInventory().getAmountOf(436)==0,"Experience swing gives neither progress nor ore");
    check(near(f.player.getSkills().getXp(Skills.MINING)-x,damage*row.xpMultiplier*.8*rate),"Experience swing awards twice base XP");
    check(urn!=null&&urn.getCharges()==Math.round(damage*row.xpMultiplier*8),"Experience swing fills urn at double rate");
   }
   f.player.getActionManager().forceStop();f.tick();
  }
  try(Native950MiningFourthPassAcceptance.Fixture f=new Native950MiningFourthPassAcceptance.Fixture("ramfull",1,3285,3365,0)){
   mode(f,false,1);for(int i=1;i<28;i++)f.player.getInventory().items.set(i,new Item(1511));
   WorldObject rock=(WorldObject)find.invoke(null,f.player,"copper");double x=f.player.getSkills().getXp(Skills.MINING);swing(f,rock);check(charges(f)==0&&f.player.getSkills().getXp(Skills.MINING)>x&&f.player.getInventory().getFreeSlots()==1,"Full-backpack XP mode consumes its last charge");
   f.player.getActionManager().forceStop();f.tick();
  }
  for(boolean resource:new boolean[]{false,true})try(Native950MiningFourthPassAcceptance.Fixture f=new Native950MiningFourthPassAcceptance.Fixture("ramaug"+resource,1,3285,3365,0)){
   f.player.getSkills().setXp(Skills.MINING,Skills.getXPForLevel(Skills.MINING,80));f.player.getSkills().set(Skills.MINING,80);
   mode(f,resource,3);Native950FeatureState.put(f.player,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
   Item pick=Native950InventionPerksAcceptance.augmented(32646,0);f.player.getEquipment().getItems().set(3,pick);double pack=Native950ChargePack.charges(f.player),ix=pick.getInventionData().getXp();
   java.util.function.IntUnaryOperator rolls=Native950SkillcapeBoost.perkRolls;
   if(resource){f.player.getSkills().setXpWithoutRefresh(Skills.MINING,Skills.getXPForLevel(Skills.MINING,99));f.player.getSkills().setLevelWithoutRefresh(Skills.MINING,99);f.player.getEquipment().getItems().set(1,new Item(9792));Native950SkillcapeBoost.perkRolls=bound->0;}
   WorldObject rock=(WorldObject)find.invoke(null,f.player,"copper");double xp=f.player.getSkills().getXp(Skills.MINING);try{swing(f,rock);}finally{Native950SkillcapeBoost.perkRolls=rolls;}
   check(Native950ChargePack.charges(f.player)<pack&&pick.getInventionData().getXp()>ix,"Underlying augmented pickaxe keeps charge drain and item XP in mode "+resource);
   if(resource)check(near(xp,f.player.getSkills().getXp(Skills.MINING))&&f.inventoryAmount(436)>=4,"Resource mode cape duplicates ores without leaking its normally awarded XP");
   f.player.getActionManager().forceStop();f.tick();
  }
 }
}
