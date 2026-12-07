package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.firemaking.Firemaking;
import com.rs.game.player.actions.firemaking.defs.Log;
import com.rs.game.player.actions.invention.InventionData;
import java.lang.reflect.Method;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
/** Native gathering awards, exact pair custody and the Pyromaniac one-charge group. */
public final class Native950GatheringGlovesAcceptance {
 static int checks;static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}static boolean near(double a,double b){return Math.abs(a-b)<.005;}
 static void wear(Player p,int id,int charges){Item i=new Item(id,1,charges);if(charges>0)i.generateUUID();p.getEquipment().getItems().set(9,i);}
 static int left(Player p){return Native950ProductionGloves.left(p.getEquipment().getItem(9));}
 static double rate(Player p,int skill){double x=p.getSkills().getXp(skill);p.getSkills().addXp(skill,100);return (p.getSkills().getXp(skill)-x)/100;}
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{lifecycle();mining();fishing();woodcutting();firemaking();return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS: "+checks+" gathering brawlers: genuine native mining/fishing/woodcutting/firemaking, player-only XP, zero-XP modes, last use, consolidated counts, cache checks and Pyromaniac group");}
 static void lifecycle()throws Exception{
  try(Native950QuestTestFixture f=new Native950QuestTestFixture("g-brawlers",new WorldTile(3217,3258,0))){
   Native950ProductionGloves.verify();for(int[] row:new int[][]{{Skills.MINING,13852,700},{Skills.FISHING,13856,442},{Skills.WOODCUTTING,13850,925},{Skills.FIREMAKING,13851,1277}}){
    wear(f.player,row[1],0);check(left(f.player)==row[2],"Fresh capacity "+row[1]);check(near(Native950ProductionGloves.boost(f.player,row[0],100),150)&&left(f.player)==row[2]-1,"One successful bonus charge");
    java.util.UUID uuid=Native950ItemState.capture(f.player.getEquipment().getItem(9)).instanceId();Native950ProductionGloves.consume(f.player,row[0],2);check(left(f.player)==row[2]-3&&uuid.equals(Native950ItemState.capture(f.player.getEquipment().getItem(9)).instanceId()),"Multi-charge consumption preserves identity");
    wear(f.player,row[1],2000);check(near(Native950ProductionGloves.boost(f.player,row[0],100),150)&&left(f.player)==1999,"Consolidated pair retains above-factory charges");wear(f.player,row[1],-1);check(near(Native950ProductionGloves.boost(f.player,row[0],100),100),"Negative corrupt count grants no bonus");
    f.clearInventory();f.player.getInventory().items.set(0,new Item(row[1],1,37));f.itemOption(0,3);f.drain();check(f.said("37 charges remaining"),"Actual encrypted Check for "+row[1]);
   }
  }
 }
 static void mining()throws Exception{
  Method find=Native950MiningFourthPassAcceptance.class.getDeclaredMethod("findRock",Player.class,String.class);find.setAccessible(true);
  for(boolean resource:new boolean[]{false,true})try(Native950MiningFourthPassAcceptance.Fixture f=new Native950MiningFourthPassAcceptance.Fixture("gm"+resource,1,3285,3365,0)){
   double rate=rate(f.player,Skills.MINING);Native950MiningDwarvenAcceptance.mode(f,resource,3);Native950Skilling.giveItem(f.player,1265,1);wear(f.player,13852,2);WorldObject rock=(WorldObject)find.invoke(null,f.player,"copper");Native950MiningData.Rock row=Native950Mining.rock(rock);double x=f.player.getSkills().getXp(Skills.MINING);int before=Native950MiningDwarvenAcceptance.charges(f);f.object(rock,1);for(int t=0;t<200&&Native950MiningDwarvenAcceptance.charges(f)==before;t++)f.tick();
   check(Native950MiningDwarvenAcceptance.charges(f)==before-1,"Native ramhammer swing completed");check(near(f.player.getSkills().getXp(Skills.MINING)-x,resource?0:Native950Mining.lastSwingDamage*row.xpMultiplier*.8*rate*1.5),"Mining multiplier on actual proportional XP");check(left(f.player)==(resource?2:1),"Mining resource mode spends no glove charge");f.player.getActionManager().forceStop();
  }
 }
 static void fishing()throws Exception{
  try(Native950FishingOutfitAcceptance.Fixture f=new Native950FishingOutfitAcceptance.Fixture()){
   double rate=rate(f.p,Skills.FISHING);
   for(boolean resource:new boolean[]{false,true}){Native950FishingDwarvenAcceptance.reset(f,resource,3);wear(f.p,13856,2);double x=f.p.getSkills().getXp(Skills.FISHING);Native950FishingDwarvenAcceptance.catchOne(f);double xp=(f.p.getSkills().getXp(Skills.FISHING)-x)/rate;check(resource?near(xp,0):(near(xp,60)||near(xp,90)),"Fishing extractor native XP with brawler");check(left(f.p)==(resource?2:1),"Fishing resource mode retains charge");}
   Native950FishingDwarvenAcceptance.reset(f,false,3);f.p.getInventory().items.set(1,null);f.give(313,10);wear(f.p,13856,1);double x=f.p.getSkills().getXp(Skills.FISHING);int n=f.p.getFishCaught();check(Native950Fishing.start(f.p,f.npc,3),"Ordinary baited fishing starts");for(int t=0;t<1200&&f.p.getFishCaught()==n;t++)f.run(1);f.p.getActionManager().forceStop();double xp=(f.p.getSkills().getXp(Skills.FISHING)-x)/rate;check((near(xp,30)||near(xp,45))&&left(f.p)==0,"Ordinary fish earns boosted last charge then pair expires");
  }
 }
 static void woodcutting()throws Exception{
  try(Native950WoodcuttingAcceptance.Fixture f=new Native950WoodcuttingAcceptance.Fixture()){
   Native950WoodcuttingSpiritsAcceptance.reset(f);wear(f.p,13850,1);check(near(Native950WoodcuttingSpiritsAcceptance.chop(f,38731),56.25)&&left(f.p)==0,"Ordinary oak final glove charge");
   for(boolean resource:new boolean[]{false,true}){Native950WoodcuttingSpiritsAcceptance.reset(f);wear(f.p,13850,2);f.p.getInventory().items.set(2,new Item(34518,1,3));Native950FeatureState.put(f.p,196,new byte[]{1,(byte)(resource?1:0)});check(near(Native950WoodcuttingSpiritsAcceptance.chop(f,38731),resource?0:112.5)&&left(f.p)==(resource?2:1),"Chainaxe award mode "+resource);}
  }
 }
 static void firemaking()throws Exception{
  java.util.Random random=Native950InventionSkillDevices.random;java.util.function.IntUnaryOperator rolls=Native950Firemaking.rolls;Native950Firemaking.rolls=n->n-1;
  try(Native950QuestTestFixture f=new Native950QuestTestFixture("gf-brawlers",new WorldTile(3217,3258,0))){
   f.level(Skills.FIREMAKING,99);f.level(Skills.INVENTION,120);Native950InventionDiscovery.discoverAll(f.player);double rate=rate(f.player,Skills.FIREMAKING);
   wear(f.player,13851,1);f.give(1511,1);f.give(42517,1);double x=f.xp(Skills.FIREMAKING);WorldTile tile=new WorldTile(f.player);check(Firemaking.isFiremaking(f.player,1511),"Native immediate line fire starts");check(near(f.xp(Skills.FIREMAKING)-x,40*1.5*rate)&&left(f.player)==0,"Line fire boosts final charge");Native950FiremakingPitchCanAcceptance.removeFire(tile);f.input.walking();f.run(2);f.clearInventory();
   WorldObject fire=new WorldObject(70755,10,0,3217,3259,0);World.spawnObject(fire);try{
    for(int charges:new int[]{2,1}){f.clearInventory();f.move(3217,3258,0);wear(f.player,13851,charges);f.give(1513,5);Native950FeatureState.put(f.player,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());Item tool=new Item(39649);InventionData data=new InventionData(0);data.setOriginalItemId(39648);data.getGizmos()[0]=Native950InventionDevicesAcceptance.gizmo(Native950InventionPerks.PYROMANIAC,4,0,0);tool.setInventionData(data);f.player.getEquipment().getItems().set(3,tool);Native950InventionSkillDevices.random=Native950InventionDevicesAcceptance.ALWAYS;x=f.xp(Skills.FIREMAKING);double base=Native950Bonfire.experience(f.player,Log.MAGIC,fire);check(Native950Firemaking.burnBonfireLog(f.player,Log.MAGIC,fire)>=0&&f.amount(1513)==0,"Actual Pyromaniac burns five logs");check(near(f.xp(Skills.FIREMAKING)-x,base*5*1.5*rate)&&left(f.player)==charges-1,"All five Pyromaniac logs boosted for exactly one charge, including last pair");check(near(data.getXp(),Native950InventionExperience.skillXp(Skills.FIREMAKING,base,0)*5),"Brawlers do not multiply pyro-matic item XP");}
    f.clearInventory();f.player.getEquipment().getItems().set(3,null);Native950InventionSkillDevices.random=Native950InventionDevicesAcceptance.NEVER;wear(f.player,13851,1);int[] belt=Native950Toolbelt.snapshot(f.player),next=Arrays.copyOf(belt,belt.length+1);next[belt.length]=53443;Arrays.sort(next);Native950Toolbelt.restore(f.player,next);f.give(1511,1);double base=Native950Bonfire.experience(f.player,Log.NORMAL,fire);x=f.xp(Skills.FIREMAKING);check(Native950Firemaking.burnBonfireLog(f.player,Log.NORMAL,fire)>=0&&near(f.xp(Skills.FIREMAKING)-x,base*1.75*rate)&&left(f.player)==0,"Belted puzzlebox improves native bonfire brawler to75 percent");
   }finally{World.removeObject(fire);}
  }finally{Native950InventionSkillDevices.random=random;Native950Firemaking.rolls=rolls;}
 }
}
