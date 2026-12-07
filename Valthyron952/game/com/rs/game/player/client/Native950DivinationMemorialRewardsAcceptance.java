package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950DivinationMemorial.State;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import static com.rs.game.player.client.Native950DivinationMemorial.*;

/** Real Orla reward selection, preserved first-completion entitlement, capacity and save boundaries. */
public final class Native950DivinationMemorialRewardsAcceptance {
 static int checks,inputs;
 static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
 static void reset(Native950QuestTestFixture f,int prestige,int pouch,int unlocked,int flags){
  f.player.getControlerManager().removeControlerWithoutCheck();f.input.walking();f.player.getActionManager().forceStop();f.player.unlock();
  f.player.getDialogueManager().finishDialogue();f.clearInventory();Native950InventionScreens.closeAll(f.player);
  State s=new State();s.tutorial=T_DONE;s.prestige=prestige;s.pouch=pouch;s.unlocked=unlocked;s.flags=flags;save(f.player,s);
  f.level(Skills.DIVINATION,99);f.approachNpc(orla());f.run(2);
 }
 static void claim(Native950QuestTestFixture f){f.npcClick(orla(),1);f.run(2);check(f.dialogue()==1188,"Native Orla reward menu");f.choose(1);f.run(1);}
 public static void main(String[]args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
  System.out.println("PASS Memorial strand rewards: "+checks+" checks / "+inputs+" encrypted inputs; permanent entitlement, capacity refusal and saved exactly-once claims.");System.exit(0);
 }
 static void run()throws Exception{
  resetWorld();World.getRegion(MEMORIAL_REGION,true);populate(MEMORIAL_REGION);
  Native950QuestTestFixture f=new Native950QuestTestFixture("memreward",new WorldTile(2287,3554,0));
  try{
   reset(f,1,0,ALL_ECHOES,16);check(state(f.player).echoes==0,"After prestige no current echoes");double xp=f.xp(Skills.DIVINATION);claim(f);
   check(state(f.player).pouch==2000&&(state(f.player).flags&3)==3&&(state(f.player).flags&16)!=0,"First-completion and99 rewards remain earned after prestige");
   check(f.xp(Skills.DIVINATION)==xp,"Strand reward has no extra XP");claim(f);check(state(f.player).pouch==2000,"Native replay pays no duplicate rewards");
   for(int prestige:new int[]{0,1,250})for(int level:new int[]{98,99,120}){
    reset(f,prestige,0,ALL_ECHOES,0);f.level(Skills.DIVINATION,level);claim(f);
    int expected=1000+(prestige>0&&level>=99?1000:0)+(prestige>0&&level>=120?1000:0);
    check(state(f.player).pouch==expected,"Exact reward entitlement level "+level+" prestige "+prestige);
   }
   reset(f,1,0,ALL_ECHOES,0);f.player.getSkills().setXpWithoutRefresh(Skills.DIVINATION,200000000);claim(f);
   check(state(f.player).pouch==4000&&(state(f.player).flags&15)==15,"All four earned1000 rewards");
   for(int room:new int[]{0,1,999,1000,1999,2000,3000,3999,4000}){
    reset(f,1,POUCH_CAP-room,ALL_ECHOES,16);f.player.getSkills().setXpWithoutRefresh(Skills.DIVINATION,200000000);int before=state(f.player).pouch;claim(f);
    check(state(f.player).pouch==(room>=4000?before+4000:before)&&state(f.player).flags==(room>=4000?31:16),"Insufficient complete bundle capacity keeps all entitlement: room "+room);
    if(room<4000)check(f.said("Your rewards remain unclaimed."),"Capacity refusal explicitly preserves reward");
   }
   reset(f,1,9500,ALL_ECHOES,14);claim(f);check(state(f.player).pouch==9500&&(state(f.player).flags&1)==0,"Even a single1000 bundle cannot be silently truncated");
   State s=state(f.player);s.pouch=9000;save(f.player,s);claim(f);check(state(f.player).pouch==10000&&(state(f.player).flags&1)!=0,"Making room allows full saved reward later");
   reset(f,0,0,0,0);claim(f);check(state(f.player).flags==0&&state(f.player).pouch==0,"Uncompleted player has no completion entitlement");
   reset(f,1,0,ALL_ECHOES,0);byte[] future={99,4,2};Native950FeatureState.put(f.player,TAG,future);claim(f);
   check(Arrays.equals(Native950FeatureState.stored(f.player).get(TAG),future)&&state(f.player).pouch==0&&state(f.player).flags==0,"Unknown future tag survives unclaimed");
   reset(f,1,0,ALL_ECHOES,0);Native950FeatureState saved=Native950FeatureState.stored(f.player),full=saved.with(TAG,null);
   for(int tag=61000;tag<61500;tag++){try{full=full.with(tag,new byte[]{1});}catch(IllegalArgumentException limit){break;}}
   full.commit(f.player);claim(f);check(state(f.player).pouch==0&&state(f.player).flags==0&&Native950FeatureState.stored(f.player)==full,"Full feature envelope preserves payout entitlement");saved.commit(f.player);
   reset(f,1,9000,ALL_ECHOES,14);claim(f);inputs+=f.inputs;f=f.relog("rewardreload");
   check(state(f.player).pouch==10000&&state(f.player).flags==15,"Actual character codec persists pouch and claim flag together");
   f.approachNpc(orla());claim(f);check(state(f.player).pouch==10000,"Re-login cannot reclaim saved entitlement");
  }finally{inputs+=f.inputs;f.close();resetWorld();}
 }
}
