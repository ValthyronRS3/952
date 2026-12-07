package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.nio.file.Paths;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;
import java.util.function.IntUnaryOperator;

/** Crystal-geode achievement receipts through encrypted native actions and in-memory full saves. */
public final class Native950AchievementGeodesAcceptance {
 static int checks;
 static final int GEODE=29558,KEY=2932<<16;
 static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 static int progress(Player p){return Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG)).getOrDefault(KEY,0);}
 static Native950QuestTestFixture fixture(String name)throws Exception{
  Native950QuestTestFixture f=new Native950QuestTestFixture(name.substring(0,Math.min(12,name.length())),new WorldTile(3217,3258,0));f.level(Skills.WOODCUTTING,99);return f;
 }
 static boolean done(Player p,int id){Native950Achievements.refresh(p);return Native950Achievements.complete(p,id);}
 static void batch(Native950QuestTestFixture f,int quantity){
  f.clearInventory();f.give(GEODE,quantity);f.run(2);int before=progress(f.player);
  f.itemOption(f.slot(GEODE),2);f.run(quantity*3+4);
  check(f.amount(GEODE)==0&&f.amount(1631)==quantity,"Encrypted Shatter-all delivers one reward per geode");
  check(progress(f.player)==Math.min(25,before+quantity),"Shatter-all counts only committed geodes");
 }
 static void chain()throws Exception{
  int[] thresholds={1,5,10,25};
  for(int i=0;i<4;i++){
   Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(2929+i);
   Native950AchievementDefinitions.Condition c=d.completion.get(0);
   check(d.completion.size()==1&&c.kind==Native950AchievementDefinitions.Kind.VARBIT&&c.ids.length==1&&c.ids[0]==42420&&c.target==thresholds[i],"Actual cache shared counter threshold "+thresholds[i]);
  }
  Native950QuestTestFixture f=fixture("geode-chain");try{
   f.give(GEODE,1);f.run(2);check(progress(f.player)==0&&!done(f.player,2929),"Possession alone does not count");
   int selected=f.slot(GEODE);f.itemOption(selected,1);f.run(2);
   check(f.amount(GEODE)==0&&f.amount(1631)==1&&progress(f.player)==1&&done(f.player,2929),"Encrypted Shatter commits reward and tier I");
   f.button(1473,5,1,selected,GEODE);f.run(2);check(progress(f.player)==1&&f.amount(1631)==1,"Duplicate stale client Shatter gives no second credit");
   check(f.player.getVarsManager().getBitValue(42420)==1,"Shared client counter published");
   f=f.relog("geode-one");check(progress(f.player)==1&&done(f.player,2929)&&!done(f.player,2930),"Tier I persists across full save/relog");
   batch(f,3);check(!done(f.player,2930),"Four shatters cannot complete tier II");
   batch(f,1);check(done(f.player,2930)&&!done(f.player,2931),"Five shatters complete tier II only");
   batch(f,4);check(!done(f.player,2931),"Nine shatters cannot complete tier III");
   f=f.relog("geode-nine");check(progress(f.player)==9&&!done(f.player,2931),"Partial next tier persists");
   batch(f,1);check(done(f.player,2931)&&!done(f.player,2932),"Ten shatters complete tier III only");
   batch(f,14);check(!done(f.player,2932),"Twenty-four shatters cannot complete tier IV");
   batch(f,1);for(int id=2929;id<=2932;id++)check(done(f.player,id),"All chain tiers complete at twenty-five: "+id);
   batch(f,1);check(progress(f.player)==25,"Completed shared journal saturates at twenty-five while reward still arrives");
   f=f.relog("geode-done");for(int id=2929;id<=2932;id++)check(done(f.player,id),"Full chain survives native save/relog: "+id);
   check(f.player.getVarsManager().getBitValue(42420)==25,"Relog republishes shared counter");
  }finally{f.close();}
  try(Native950QuestTestFixture cancel=fixture("geode-cancel")){
   cancel.give(GEODE,4);cancel.run(2);cancel.itemOption(cancel.slot(GEODE),2);cancel.input.walking();int earned=progress(cancel.player);cancel.run(12);
   check(cancel.amount(GEODE)>0&&progress(cancel.player)==earned,"Walking cancels uncommitted remainder without extra credit");
  }
 }
 static void refusals()throws Exception{
  for(int mode=0;mode<5;mode++)try(Native950QuestTestFixture f=fixture("geode-custody"+mode)){
   Player p=f.player;f.give(GEODE,1);f.run(2);final int slot=f.slot(GEODE),m=mode;final Item input=p.getInventory().getItem(slot);
   p.getControlerManager().startControler(new Controller(){boolean used;public void start(){}
    public boolean canDeleteInventoryItem(int id,int n){if(!used){used=true;if(m==0)return false;if(m==1)p.getInventory().items.set(slot,new Item(GEODE));if(m==2)Native950CrystalGeodes.open(p,slot,()->true);if(m==3)Native950FeatureState.put(p,1000,new byte[]{1});}return true;}
    public boolean canAddInventoryItem(int id,int n){return m!=4;}
   });
   boolean accepted=Native950CrystalGeodes.open(p,slot,()->true);
   check(m==2?accepted&&f.amount(GEODE)==0&&f.amount(1631)==1&&progress(p)==1:!accepted&&f.amount(GEODE)==1&&f.amount(1631)==0&&progress(p)==0,"Refused, stale, reentrant or changed-feature receipt "+m);
   if(m==0||m==3||m==4)check(p.getInventory().getItem(slot)==input,"Refusal preserves exact input custody "+m);
   if(m==3)check(Native950FeatureState.stored(p).get(1000)[0]==1,"Stale outer receipt preserves callback feature change");
   p.getControlerManager().removeControlerWithoutCheck();
  }
  try(Native950QuestTestFixture f=fixture("geode-unavailable")){
   f.give(GEODE,1);int slot=f.slot(GEODE);final int[] calls={0};
   check(!Native950CrystalGeodes.open(f.player,slot,()->++calls[0]==1)&&progress(f.player)==0&&f.amount(GEODE)==1,"Availability lost during transaction refuses reward and progress");
   check(!Native950CrystalGeodes.open(f.player,-1,()->true)&&progress(f.player)==0,"Invalid slot gives no credit");
  }
 }
 static int size(Native950FeatureState state)throws Exception{ByteArrayOutputStream b=new ByteArrayOutputStream();state.encode(new DataOutputStream(b));return b.size()==0?8:b.size();}
 static Native950FeatureState fill(Native950FeatureState state,int spare)throws Exception{
  int remaining=Native950FeatureState.MAX_BYTES-size(state)-spare,tag=1000;
  while(remaining>0){check(remaining>=6,"Feature padding is representable");int n=Math.min(Native950FeatureState.MAX_FIELD_BYTES,remaining-6);state=state.with(tag++,new byte[n]);remaining-=n+6;}
  return state;
 }
 static void capacity()throws Exception{
  try(Native950QuestTestFixture f=fixture("geode-full")){
   f.give(GEODE,1);f.run(2);Player p=f.player;int slot=f.slot(GEODE);Item input=p.getInventory().getItem(slot);
   Native950FeatureState original=Native950FeatureState.stored(p),full=fill(Native950FeatureState.capture(p),0);full.commit(p);
   check(!Native950CrystalGeodes.open(p,slot,()->true)&&progress(p)==0&&p.getInventory().getItem(slot)==input&&f.amount(1631)==0,"Full feature envelope refuses before consuming geode");
   check(Native950FeatureState.stored(p)==full,"Full envelope refusal keeps feature snapshot");
   original.commit(p);check(Native950CrystalGeodes.open(p,slot,()->true)&&progress(p)==1&&f.amount(1631)==1,"Same geode remains usable after capacity restored");
  }
  for(boolean preference:new boolean[]{false,true}){
   Native950QuestTestFixture f=fixture("geode-boundary"+preference);try{
    f.give(GEODE,1);f.run(2);Player p=f.player;TreeMap<Integer,Integer> row=new TreeMap<>();row.put(KEY,1);
    int journalBytes=6+Native950AchievementEvents.encode(row).length;
    Native950FeatureState before=fill(Native950FeatureState.capture(p),journalBytes);before.commit(p);
    if(preference)p.getBank().restoreNativePlaceholders(true);
    boolean accepted=Native950CrystalGeodes.open(p,f.slot(GEODE),()->true);
    check(accepted!=preference,"Live checkpoint preferences participate in journal-capacity preflight");
    if(preference){check(progress(p)==0&&f.amount(GEODE)==1&&Native950FeatureState.stored(p)==before,"Preference overflow preserves item and journal");}
    else{check(progress(p)==1&&f.amount(GEODE)==0&&size(Native950FeatureState.capture(p))==Native950FeatureState.MAX_BYTES,"Exact-capacity transaction fits complete checkpoint");f=f.relog("geode-saved");check(progress(f.player)==1&&f.amount(1631)==1,"Exact-capacity geode and reward survive full save codec");}
   }finally{f.close();}
  }
 }
 static void bank()throws Exception{
  try(Native950BankAcceptance.Fixture f=new Native950BankAcceptance.Fixture()){
   f.player.getSkills().setXpWithoutRefresh(Skills.WOODCUTTING,Skills.getXPForLevel(Skills.WOODCUTTING,99));f.player.getSkills().setLevelWithoutRefresh(Skills.WOODCUTTING,99);
   f.seed(28,new Item(995,1));f.player.getInventory().items.set(0,new Item(GEODE));f.nextTick();f.nextTick();
   f.button(15,0,GEODE,8);check(f.amount(GEODE)==0&&f.amount(1631)==1&&progress(f.player)==1,"Encrypted bank backpack Shatter atomically counts with a full backpack");
   f.button(15,0,GEODE,8);f.nextTick();check(progress(f.player)==1&&f.amount(1631)==1,"Duplicate bank Shatter cannot give extra credit");
   check(done(f.player,2929)&&f.transport.terminalFailure()==null,"Bank path completes tier I with healthy native transport");
  }
 }
 public static void main(String[] args){try{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().manualTicksForTest(true);
  Native950World.getInstance().execute(()->{IntUnaryOperator old=Native950CrystalGeodes.random;try{Native950CrystalGeodes.random=n->n-1;chain();refusals();capacity();bank();Native950CrystalGeodeAcceptance.run();}finally{Native950CrystalGeodes.random=old;}return null;}).get(300,TimeUnit.SECONDS);
  System.out.println("PASS Native950AchievementGeodesAcceptance: "+checks+" checks; original geode regression "+Native950CrystalGeodeAcceptance.checks+" checks");System.exit(0);
 }catch(Throwable e){e.printStackTrace();System.exit(1);}}
}
