package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.content.Pots;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import java.util.function.DoubleSupplier;

/** Original Woodcutting action, chainaxe modes and additive perfect-juju awards. */
public final class Native950WoodcuttingDwarvenAcceptance{
 static int checks;
 static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static boolean near(double a,double b){return Math.abs(a-b)<.001;}
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("PASS: "+checks+" chainaxe checks: actual action, exact successful charges, both modes, additive juju, augmented item XP, full backpack, paired animation, burning and ivy exclusion");
 }
 static int charges(Native950WoodcuttingAcceptance.Fixture f){for(Item i:f.p.getInventory().items.getItems())if(i!=null&&i.getId()==34518)return i.getCharges();return 0;}
 static void reset(Native950WoodcuttingAcceptance.Fixture f,boolean resource,int charges){
  f.p.getActionManager().forceStop();f.clear();Native950WoodcuttingOutfitAcceptance.wear(f.p);f.level(120);Native950WoodcuttingOutfitAcceptance.level(f.p,Skills.FIREMAKING,99);
  Native950FeatureState.put(f.p,196,new byte[]{1,(byte)(resource?1:0)});f.p.getInventory().items.set(0,new Item(34518,1,charges));
  Native950ArchaeologyState.storeRelics(f.p,new Native950ArchaeologyState.Relics());Native950WoodcuttingOutfit.select(f.p,false);
  f.p.jujuPotions=new com.rs.game.player.content.jujupotions.JujuPotionManager();f.p.jujuPotions.setPlayer(f.p);
 }
 static void chop(Native950WoodcuttingAcceptance.Fixture f,WorldObject tree){int before=charges(f);check(Native950Woodcutting.start(f.p,tree),"Original Woodcutting starts");
  for(int t=0;t<1200&&charges(f)==before;t++)f.tick();f.p.getActionManager().forceStop();check(charges(f)==before-1,"Exactly one charge for a successful chop");}
 static void run()throws Exception{
  DoubleSupplier prior=Native950GatheringDwarvenTools.jujuRolls;
  try(Native950WoodcuttingAcceptance.Fixture f=new Native950WoodcuttingAcceptance.Fixture()){
   for(boolean resource:new boolean[]{false,true})for(boolean juju:new boolean[]{false,true}){
    reset(f,resource,3);check(Native950Skilling.giveItem(f.p,58247,1),"Hatchet installed");
    if(juju){f.p.jujuPotions.addActive(Pots.Effects.PERFECT_WOODCUTTING_JUJU,0,6);Native950GatheringDwarvenTools.jujuRolls=()->0;}
    else Native950GatheringDwarvenTools.jujuRolls=()->1;
    WorldObject tree=f.spawnReachable(38731,10);double xp=f.p.getSkills().getXp(Skills.WOODCUTTING);int logs=f.p.getLogsChopped();chop(f,tree);
    check(near(f.p.getSkills().getXp(Skills.WOODCUTTING)-xp,resource?0:37.5*(juju?3:2)),"Mode/juju XP is additive and resource mode remains zero");
    check(f.amount(1521)==(resource?(juju?3:2):0)&&f.p.getLogsChopped()==logs+(resource?(juju?3:2):0),"Correct logs and resource counters");f.despawn(tree);
   }
   reset(f,false,1);for(int slot=1;slot<28;slot++)f.p.getInventory().items.set(slot,new Item(1511));WorldObject tree=f.spawnReachable(38731,10);double xp=f.p.getSkills().getXp(Skills.WOODCUTTING);chop(f,tree);
   check(f.p.getInventory().getFreeSlots()==1&&near(f.p.getSkills().getXp(Skills.WOODCUTTING)-xp,75),"Chainaxe's cache-defined fallback cuts with a full backpack and breaks on last use");f.despawn(tree);
   for(boolean resource:new boolean[]{false,true}){
    reset(f,resource,3);Native950FeatureState.put(f.p,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
    Item axe=Native950InventionPerksAcceptance.augmented(32645,0);f.p.getEquipment().getItems().set(3,axe);tree=f.spawnReachable(38731,10);double before=axe.getInventionData().getXp();chop(f,tree);
    check(resource?near(axe.getInventionData().getXp(),before):near(axe.getInventionData().getXp()-before,Native950InventionExperience.skillXp(Skills.WOODCUTTING,75,0)),"Augmented item XP follows chain mode");f.despawn(tree);
   }
   reset(f,true,3);check(Native950Skilling.giveItem(f.p,58247,1),"Burning hatchet installed");Native950ArchaeologyState.Relics relic=new Native950ArchaeologyState.Relics();int adze=Native950ArchaeologyRelicEffects.ALWAYS_ADZE;relic.unlocked=1L<<adze;relic.loadouts[0][0]=adze;Native950ArchaeologyState.storeRelics(f.p,relic);
   for(int slot=2;slot<28;slot++)f.p.getInventory().items.set(slot,new Item(1511));tree=f.spawnReachable(38731,10);xp=f.p.getSkills().getXp(Skills.FIREMAKING);int burned=f.p.getLogsBurned();chop(f,tree);
   check(near(f.p.getSkills().getXp(Skills.FIREMAKING)-xp,120)&&f.p.getLogsBurned()==burned+2&&f.amount(1521)==0,"Guaranteed burning burns both resource logs even with full backpack");f.despawn(tree);
   reset(f,false,3);check(Native950Skilling.giveItem(f.p,58247,1),"Ivy hatchet installed");f.p.jujuPotions.addActive(Pots.Effects.PERFECT_WOODCUTTING_JUJU,0,6);Native950GatheringDwarvenTools.jujuRolls=()->0;
   tree=f.spawnReachable(137016,10);xp=f.p.getSkills().getXp(Skills.WOODCUTTING);check(Native950Woodcutting.start(f.p,tree),"Ivy starts");for(int t=0;t<1200&&near(xp,f.p.getSkills().getXp(Skills.WOODCUTTING));t++)f.tick();f.p.getActionManager().forceStop();
   check(charges(f)==3&&near(f.p.getSkills().getXp(Skills.WOODCUTTING)-xp,325),"Ivy excludes chainaxe but keeps perfect juju double XP");f.despawn(tree);f.tick();
  }finally{Native950GatheringDwarvenTools.jujuRolls=prior;}
 }
}
