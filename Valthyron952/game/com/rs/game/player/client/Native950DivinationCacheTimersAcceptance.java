package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Actual Cache HUD/statue/automaton inputs with the original countdown callback packets. */
public final class Native950DivinationCacheTimersAcceptance {
 static int checks,inputs;
 static Native950DndGuthixianCache gc;
 static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 static void advance(Native950QuestTestFixture f,int n){for(int i=0;i<n;i++){gc.tick++;gc.playerTick(f.player);f.run(1);}f.drain();}
 static void statue(Native950QuestTestFixture f,WorldObject s){f.approach(s);f.objectClick(s,1,s.getId());f.run(2);f.drain();}
 static void button(Native950QuestTestFixture f,int child){f.button(1545,child,1,-1,-1);f.run(1);f.drain();}
 static void reset(Native950QuestTestFixture f,Native950DndGuthixianCache.Visit v){
  f.input.walking();f.player.getDialogueManager().finishDialogue();f.player.unlock();
  if(v.cres)gc.endCres(f.player,v);
  v.cres=false;v.cresDoubleScores=false;v.pausedCresDouble=0;v.cresDoubleUntil=0;v.cooldownUntil=0;v.doubleUntil=0;v.immunityUntil=0;
  v.points=0;v.memories=0;v.subdued=0;v.chDouble=2;v.chCresDouble=2;v.chImmunity=1;v.chSubdueAll=1;gc.publish(f.player,v);
 }
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
  System.out.println("PASS Cres countdown: "+checks+" checks / "+inputs+" encrypted inputs; natural pause, exact resumed timer packets, documented scoring quirk and lifecycle boundaries.");System.exit(0);
 }
 static void run()throws Exception{
  gc=Native950DndGuthixianCache.live();check(gc!=null,"Real Cache module loaded");gc.random=Native950BossRandom.scripted(.99);
  Native950Divination.Colony colony=Native950Divination.colony("flickering");
  try(Native950QuestTestFixture f=new Native950QuestTestFixture("cachetimer",colony.standing())){
   f.level(Skills.DIVINATION,90);Native950DndGuthixianCache.setCounter(f.player,800);
   WorldObject rift=World.getObjectWithType(new WorldTile(colony.riftX,colony.riftY,0),10);check(rift!=null,"Native entry rift");
   f.objectClick(rift,5,rift.getId());f.run(3);gc.worldTick();gc.playerTick(f.player);f.drain();
   Native950DndGuthixianCache.Visit v=gc.visit(f.player);check(v!=null&&f.opened(1477,639,1545),"Actual encrypted entry mounts native HUD");
   WorldObject s=World.getObjectWithType(new WorldTile(5773,5774,2),10);check(s!=null&&s.getId()==93485,"Original Cres statue");
   for(Native950DndGuthixianCache.Auto a:gc.autos)a.swipeAt=Long.MAX_VALUE;
   List<Native950Packets.Packet> packets=Native950DivinationCacheBoostAcceptance.packets(f);
   for(int remaining=1;remaining<=20;remaining++){
    reset(f,v);statue(f,s);check(v.cres,"Actual statue transforms "+remaining);
    v.cresUntil=gc.tick+20-remaining;button(f,36);check(v.chCresDouble==1&&v.cresDoubleScores&&v.cresDoubleUntil==gc.tick+20,"Actual ability spends one charge and starts12seconds "+remaining);
    advance(f,20-remaining);gc.playerTick(f.player);f.drain();
    check(!v.cres&&v.pausedCresDouble==remaining&&v.cresDoubleUntil==0&&!v.cresDoubleScores,"Natural expiry stores exactly remaining ticks "+remaining);
    check(Native950DndPass2Acceptance.varbit(f,25559)==0,"Human form clears active timer bit "+remaining);
    advance(f,99);statue(f,s);check(!v.cres&&v.pausedCresDouble==remaining,"Cooldown does not consume paused duration "+remaining);
    advance(f,1);packets.clear();statue(f,s);
    check(v.cres&&v.cresDoubleUntil==gc.tick+remaining&&v.pausedCresDouble==0&&!v.cresDoubleScores,"Natural re-entry resumes timer without scoring multiplier "+remaining);
    int frames=remaining*30,seconds=frames/50+1,phase=50-frames%50;
    check(Native950DivinationCacheBoostAcceptance.has(packets,Native950Packets.runClientScript(10694,(706<<16)|3,(1545<<16)|39,(1545<<16)|46,seconds,phase)),"Exact original five-argument countdown callback "+remaining);
    check(Native950DivinationCacheBoostAcceptance.has(packets,Native950Packets.hideInterface(1545,39,false)),"Restore authored timer overlay "+remaining);
    check(Native950DivinationCacheBoostAcceptance.has(packets,Native950Packets.interfaceText(1545,46,Integer.toString((frames+49)/50))),"Rounded-up native countdown label "+remaining);
    // Execute the verified CS10694 modulo/decrement contract, including synchronous runClientScript.
    int callbacks=0;boolean stopped=false;while(!stopped&&callbacks<1000){if(phase%50==0){if(seconds==1)stopped=true;else seconds--;}phase++;if(!stopped)callbacks++;}
    check(callbacks==frames,"Synchronous initializer preserves exact50Hz client duration "+remaining+" got"+callbacks);
    advance(f,remaining-1);check(v.cresDoubleUntil>gc.tick,"Timer remains active before final tick "+remaining);advance(f,1);
    check(v.cresDoubleUntil==0&&!v.cresDoubleScores&&Native950DndPass2Acceptance.varbit(f,25559)==0,"Exact final tick ends timer "+remaining);
   }
   scoring(f,v,s);lifecycle(f,v,s,packets);inputs=f.inputs;
  }finally{gc.random=null;}
 }
 static void scoring(Native950QuestTestFixture f,Native950DndGuthixianCache.Visit v,WorldObject s){
  reset(f,v);statue(f,s);v.cresUntil=gc.tick+1;button(f,36);advance(f,1);advance(f,100);statue(f,s);
  Native950DndGuthixianCache.Auto a=gc.autos.get(0);gc.reactivate(a);int before=v.points;
  f.approachNpc(a.npc);f.npcClick(a.npc,1);f.run(2);check(v.points==before+a.kind.points&&!a.active(),"Resumed active timer does not double actual automaton score");
  advance(f,19);button(f,36);check(v.cresDoubleScores&&v.chCresDouble==0,"Next earned charge restores double scoring");
  gc.reactivate(a);before=v.points;f.approachNpc(a.npc);f.npcClick(a.npc,1);f.run(2);check(v.points==before+2*a.kind.points,"Fresh charge doubles actual automaton score");
  int base=0;for(Native950DndGuthixianCache.Auto auto:gc.autos){gc.reactivate(auto);base+=auto.kind.points;}before=v.points;button(f,40);
  check(v.points==before+base&&v.chSubdueAll==0,"Subdue all remains undoubled during fresh charge");
 }
 static void lifecycle(Native950QuestTestFixture f,Native950DndGuthixianCache.Visit v,WorldObject s,List<Native950Packets.Packet> ps){
  reset(f,v);statue(f,s);button(f,36);advance(f,1);statue(f,s);check(!v.cres&&v.pausedCresDouble==0&&v.cresDoubleUntil==0,"Early voluntary cancellation retains prior policy");
  reset(f,v);button(f,25);check(v.doubleUntil==gc.tick+40,"Human double-points24seconds unchanged");statue(f,s);advance(f,40);check(v.doubleUntil==0,"Human timer still elapses while Cres; no invented human pause");
  reset(f,v);statue(f,s);v.cresUntil=gc.tick+20;button(f,36);advance(f,20);check(v.pausedCresDouble==0,"Equal ability/form deadlines do not revive expired ability");
  reset(f,v);statue(f,s);v.cresUntil=gc.tick+1;button(f,36);advance(f,1);v.points=7;Native950Dnd.put(f.player,"gc.pts",7);
  check(v.pausedCresDouble==19,"Paused state exists before logout");gc.onLogout(f.player);gc.onLogin(f.player);f.drain();v=gc.visit(f.player);
  check(v!=null&&v.points==7&&!v.cres&&v.pausedCresDouble==0&&!v.cresDoubleScores&&v.cresDoubleUntil==0&&v.chCresDouble==0&&v.cooldownUntil==gc.tick+100,"Logout preserves points but resets charges, paused timer and Cres cooldown");
  // Invalid remaining values must never emit a callback.
  ps.clear();Native950DivinationCacheTimers.resume(f.player,0);Native950DivinationCacheTimers.resume(f.player,-1);Native950DivinationCacheTimers.resume(f.player,21);check(ps.isEmpty(),"Out-of-range timer restoration is refused");
 }
}
