package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.actions.Action;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.client.Native950DivinationMemorial.Engram;
import com.rs.game.player.client.Native950DivinationMemorial.State;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import static com.rs.game.player.client.Native950DivinationMemorial.*;

/** Actual Orla NPC and encrypted Continue inputs, including callbacks at both hand-in boundaries. */
public final class Native950DivinationEngramHandInAcceptance {
 static int checks,inputs;
 static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
 static void reset(Native950QuestTestFixture f,int tutorial,int prestige,Engram...rows){
  f.player.getControlerManager().removeControlerWithoutCheck();f.input.walking();f.player.getActionManager().forceStop();
  f.player.getDialogueManager().finishDialogue();f.player.unlock();f.clearInventory();Native950InventionScreens.closeAll(f.player);
  State s=new State();s.tutorial=tutorial;s.prestige=prestige;save(f.player,s);f.level(Skills.DIVINATION,99);
  for(Engram e:rows)f.give(e.charged,1);f.approachNpc(orla());f.run(2);
 }
 static void open(Native950QuestTestFixture f){f.npcClick(orla(),1);f.run(2);check(f.dialogue()==1191,"Actual NPC starts player speech before taking item");}
 static void first(Native950QuestTestFixture f){f.cont();f.run(1);check(f.dialogue()==1184,"Orla examines first engram before transfer");f.cont();f.run(1);}
 static void rest(Native950QuestTestFixture f){f.cont();f.run(1);check(f.dialogue()==1191,"Further engrams are offered separately");f.cont();f.run(1);check(f.dialogue()==1184,"Orla acknowledges remaining engrams");f.cont();f.run(1);}
 public static void main(String[]args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
  System.out.println("PASS engram hand-in: "+checks+" checks / "+inputs+" encrypted inputs; transcript boundaries, exact custody, saved echoes and earned XP.");System.exit(0);
 }
 static void run()throws Exception{
  Native950DivinationMemorial.resetWorld();World.getRegion(MEMORIAL_REGION,true);populate(MEMORIAL_REGION);
  Native950QuestTestFixture f=new Native950QuestTestFixture("engramhandin",new WorldTile(2287,3554,0));
  try{
   for(Engram e:Engram.values())for(int prestige:new int[]{0,1,2,250}){
    reset(f,T_DONE,prestige,e);double xp=f.xp(Skills.DIVINATION);open(f);
    check(f.amount(e.charged)==1&&state(f.player).echoes==0&&f.xp(Skills.DIVINATION)==xp,"Opening never spends an engram "+e+"/"+prestige);
    first(f);check(f.amount(e.charged)==0&&state(f.player).echoes==e.bit()&&state(f.player).unlocked==e.bit(),"Exact echo unlocked "+e+"/"+prestige);
    check(Math.abs(f.xp(Skills.DIVINATION)-xp-engramXp(99))<.01,"Single hand-in XP "+e+"/"+prestige);
    f.cont();f.run(1);check(f.player.getDialogueManager().getDialogue()==null,"Single offer finishes");
   }
   reset(f,T_CHARGE,0,Engram.NARAGI,Engram.SHEEP);open(f);first(f);
   check(state(f.player).tutorial==T_PLINTH&&f.amount(Engram.SHEEP.charged)==1&&state(f.player).echoes==Engram.NARAGI.bit(),"Tutorial takes only Naragi and advances exact stage");
   f.cont();f.run(1);check(f.player.getDialogueManager().getDialogue()==null,"Tutorial does not accept out-of-order other engrams");
   reset(f,T_DONE,2,Engram.values());double xp=f.xp(Skills.DIVINATION);open(f);first(f);
   check(Integer.bitCount(state(f.player).echoes)==1&&f.amount(Engram.NARAGI.charged)==0&&f.amount(Engram.SHEEP.charged)==1,"Bulk offer only consumes first before further dialogue");
   rest(f);check(state(f.player).echoes==ALL_ECHOES&&state(f.player).unlocked==ALL_ECHOES,"All twelve are earned through two confirmed exchanges");
   check(Math.abs(f.xp(Skills.DIVINATION)-xp-12*engramXp(99))<.01,"All twelve XP awards exactly once");
   f.response(1184,15);f.run(1);check(Math.abs(f.xp(Skills.DIVINATION)-xp-12*engramXp(99))<.01,"Stale replay grants no further XP");
   reset(f,T_DONE,0,Engram.NARAGI,Engram.NARAGI);Item duplicate=f.player.getInventory().getItem(1);open(f);first(f);
   check(f.amount(Engram.NARAGI.charged)==1&&f.player.getInventory().getItem(1)==duplicate,"Duplicate second item retained; no duplicate echo credit");
   reset(f,T_DONE,0,Engram.NARAGI);for(int i=0;i<27;i++)f.give(1511,1);open(f);first(f);
   check(f.amount(1511)==27&&f.amount(Engram.NARAGI.charged)==0,"Full backpack hand-in preserves every other slot");
   for(int mode=0;mode<10;mode++){
    reset(f,T_DONE,0,Engram.NARAGI);open(f);double before=f.xp(Skills.DIVINATION);int slot=f.slot(Engram.NARAGI.charged);
    if(mode==0)f.player.getInventory().items.set(slot,new Item(Engram.NARAGI.charged));
    if(mode==1)f.player.getInventory().getItem(slot).setCharges(1);
    if(mode==2)state(f.player).prestige++;
    if(mode==3)state(f.player).echoes|=Engram.SHEEP.bit();
    if(mode==4)f.player.setLocation(f.player.transform(1,0,0));
    if(mode==5)f.player.getActionManager().setAction(new Replacement());
    if(mode==6)Native950FeatureState.put(f.player,TAG,new byte[]{99,1});
    if(mode==7)f.player.getSkills().setXpWithoutRefresh(Skills.DIVINATION,before+1);
    if(mode==8)orla().setLocation(orla().transform(1,0,0));
    if(mode==9)f.player.lock(3);
    f.response(1191,15);f.run(1);check(f.amount(Engram.NARAGI.charged)==1&&f.xp(Skills.DIVINATION)==before+(mode==7?1:0),"Deferred change refuses before hand-in "+mode);
    if(mode==8)orla().setLocation(ORLA_TILE);
   }
   for(int mode=0;mode<13;mode++){
    reset(f,T_DONE,0,Engram.NARAGI);final int m=mode;final int slot=f.slot(Engram.NARAGI.charged);double before=f.xp(Skills.DIVINATION);
    f.player.getControlerManager().startControler(new Controller(){boolean fired;public void start(){}
     public boolean canDeleteInventoryItem(int id,int amount){if(fired)return true;fired=true;
      if(m==0)return false;
      if(m==1)player.getInventory().items.set(slot,new Item(id));
      if(m==2)player.getInventory().items.set(slot,new Item(1511));
      if(m==3)state(player).prestige++;
      if(m==4)player.setLocation(player.transform(1,0,0));
      if(m==5)player.getActionManager().setAction(new Replacement());
      if(m==6)Native950PofDialogue.open(player,Native950PofDialogue.textPage("Replacement conversation"));
      if(m==7)Native950FeatureState.put(player,TAG,new byte[]{99,2});
      if(m==8)Native950FeatureState.put(player,62002,new byte[]{1});
      if(m==9)check(!Native950DivinationEngramHandIn.open(player,orla()),"Recursive hand-in refuses while receipt commits");
      if(m==10)player.lock(3);
      if(m==11)player.getSkills().setXpWithoutRefresh(Skills.DIVINATION,before+1);
      if(m==12)orla().setLocation(orla().transform(1,0,0));
      return true;
     }
    });open(f);first(f);boolean allowed=mode==9;
    check(f.amount(Engram.NARAGI.charged)==(allowed||mode==2?0:1),"Callback exact item receipt "+mode);
    check(Math.abs(f.xp(Skills.DIVINATION)-before-(allowed?engramXp(99):mode==11?1:0))<.01,"Callback cannot award unearned XP "+mode);
    if(mode!=7)check((state(f.player).echoes&Engram.NARAGI.bit())==(allowed?Engram.NARAGI.bit():0),"Callback cannot earn echo without item "+mode);
    if(mode==2)check(f.amount(1511)==1,"Replacement inventory item survives");
    if(mode==5)check(f.player.getActionManager().getAction() instanceof Replacement,"Replacement action survives");
    if(mode==6)check(Native950PofDialogue.current(f.player)!=null,"Replacement conversation survives");
    if(mode==7)check(Arrays.equals(Native950FeatureState.stored(f.player).get(TAG),new byte[]{99,2}),"Future Memorial payload survives");
    if(mode==12)orla().setLocation(ORLA_TILE);
   }
   reset(f,T_DONE,0,Engram.values());open(f);first(f);xp=f.xp(Skills.DIVINATION);int earned=state(f.player).echoes;
   final int last=Engram.values()[Engram.values().length-1].charged;
   // A late callback refusal must preserve the entire second receipt, including its earlier candidates.
   f.player.getControlerManager().removeControlerWithoutCheck();f.player.getDialogueManager().finishDialogue();
   f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){return id!=last;}});
   open(f);first(f); // The next engram is independently earned before offering the remainder.
   int earnedAfterFirst=state(f.player).echoes;double afterFirst=f.xp(Skills.DIVINATION);rest(f);
   check(state(f.player).echoes==earnedAfterFirst&&f.xp(Skills.DIVINATION)==afterFirst&&f.amount(last)==1,"Late remainder veto preserves whole remaining batch");
   reset(f,T_DONE,0,Engram.NARAGI);byte[] future={99,4};Native950FeatureState.put(f.player,TAG,future);f.npcClick(orla(),1);f.run(2);
   check(f.amount(Engram.NARAGI.charged)==1&&Arrays.equals(Native950FeatureState.stored(f.player).get(TAG),future),"Unknown state never reset by hand-in");
   reset(f,T_DONE,0,Engram.NARAGI);f.player.getInventory().getItem(0).setCharges(4);f.npcClick(orla(),1);f.run(2);
   check(f.amount(Engram.NARAGI.charged)==1&&state(f.player).echoes==0,"Opaque engram refuses without deleting metadata");
   reset(f,T_DONE,0,Engram.NARAGI);Native950FeatureState savedState=Native950FeatureState.stored(f.player),crowded=savedState.with(TAG,null);
   for(int tag=61000;tag<61500;tag++){try{crowded=crowded.with(tag,new byte[]{1});}catch(IllegalArgumentException full){break;}}
   crowded.commit(f.player);open(f);xp=f.xp(Skills.DIVINATION);first(f);
   check(f.amount(Engram.NARAGI.charged)==1&&state(f.player).echoes==0&&f.xp(Skills.DIVINATION)==xp&&Native950FeatureState.stored(f.player)==crowded,"Full save envelope refuses before deleting charged item");savedState.commit(f.player);
   reset(f,T_DONE,0,Engram.values());f.level(Skills.DIVINATION,1);double expectedXp=f.xp(Skills.DIVINATION);
   for(int i=0;i<12;i++)expectedXp+=engramXp(Skills.getLevelForXp(Skills.DIVINATION,expectedXp));
   open(f);first(f);rest(f);check(Math.abs(f.xp(Skills.DIVINATION)-expectedXp)<.01,"Bulk reward preserves each earned base-level increase");
   reset(f,T_DONE,0,Engram.values());open(f);first(f);earned=state(f.player).echoes;xp=f.xp(Skills.DIVINATION);
   f.player.getInventory().items.set(f.slot(Engram.SHEEP.charged),new Item(Engram.SHEEP.charged));f.response(1184,15);f.run(1);
   check(state(f.player).echoes==earned&&f.xp(Skills.DIVINATION)==xp&&f.amount(Engram.SHEEP.charged)==1,"Changed remaining source ends offer while preserving prior completed receipt");
   reset(f,T_DONE,0,Engram.SHEEP);open(f);first(f);inputs+=f.inputs;f=f.relog("handinreload");
   check(f.amount(Engram.SHEEP.charged)==0&&(state(f.player).echoes&Engram.SHEEP.bit())!=0&&(state(f.player).unlocked&Engram.SHEEP.bit())!=0,"Actual character save/relog preserves consumed item and earned echo");
  }finally{inputs+=f.inputs;f.close();resetWorld();}
 }
 static final class Replacement extends Action {public boolean start(Player p){setActionDelay(p,31);return true;}public boolean process(Player p){return true;}public int processWithDelay(Player p){return 0;}public void stop(Player p){}}
}
