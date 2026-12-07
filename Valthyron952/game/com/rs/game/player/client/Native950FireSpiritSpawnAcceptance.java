package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.WorldObject;import com.rs.game.WorldTile;import com.rs.game.item.Item;import com.rs.game.npc.NPC;import com.rs.game.player.actions.firemaking.defs.Log;import java.nio.file.Paths;import java.util.concurrent.TimeUnit;import java.util.function.IntUnaryOperator;
/** Each successful ordinary roll must create one owned event, including automatic/divine replacement. */
public final class Native950FireSpiritSpawnAcceptance {
 static int checks;static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 static int count(int id){int n=0;for(NPC npc:com.rs.game.World.getNPCs())if(npc!=null&&npc.getId()==id&&!npc.hasFinished())n++;return n;}
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS: "+checks+" fire-spirit spawn conservation checks: one NPC per success, multiple distinct events, single crystal use, one automatic reward, divine replacement and failed-roll conservation");}
 static void run()throws Exception{
  IntUnaryOperator old=Native950FireSpirit.spawnRolls;
  try(Native950QuestTestFixture f=new Native950QuestTestFixture("spirit-once",new WorldTile(3217,3258,0))){
   WorldObject fire=new WorldObject(70755,10,0,3218,3258,0);
   for(boolean divine:new boolean[]{false,true}){
    Native950DivinationMemorial.State state=Native950DivinationMemorial.state(f.player);state.active=divine?Native950DivinationMemorial.Engram.FAIRY.bit():0;state.unlocked=state.active;Native950DivinationMemorial.save(f.player,state);check(Native950DivinationBuffs.fairyFire(f.player)==divine,"Fairy Fire fixture exact active selection");
    int id=divine?Native950DivinationBuffs.DIVINE_FIRE_SPIRIT:Native950FireSpirit.NPC_ID;
    for(boolean auto:new boolean[]{false,true}){
     Native950FireSpirit.forget(f.player);for(NPC n:Native950DivinationBuffs.spirits(f.player))Native950DivinationBuffs.collectSpirit(f.player,n);f.clearInventory();f.player.getEquipment().getItems().set(3,new Item(32638,1,5600));
     if(auto){f.give(7329,1);check(Native950FiremakingBoosts.strike(f.player,f.player.getInventory().items.lookupSlot(7329),7329),"Firelighter activates auto collection");}
     f.drain();f.frames.clear();int before=count(id);Native950FireSpirit.spawnRolls=n->0;NPC spirit=Native950FireSpirit.roll(f.player,fire,Log.MAGIC);f.drain();
     check(spirit!=null&&spirit.getId()==id,"Rolled spirit has correct ordinary/divine type");long emerges=f.messages().stream().filter(m->m.contains("emerges from the fire")).count();check(emerges==1,"Exactly one emergence from one roll, got "+emerges);
     check(count(id)==before+(auto?0:1),"Exactly one live NPC or one automatically retired event divine="+divine+" auto="+auto+" before="+before+" after="+count(id));check(Native950FiremakingBoosts.crystalCharge(f.player)==5400,"Exactly one crystal activation");
     if(auto){check(spirit.hasFinished(),"Automatically collected spirit retires");long rewards=f.messages().stream().filter(m->m.contains("experience of your next")||m.contains("next ")&&m.contains("Divination")).count();if(!divine)check(rewards==1&&Native950FireSpirit.boostedLogs(f.player)>=1&&Native950FireSpirit.boostedLogs(f.player)<=5,"One ordinary reward grants one1-5-log boost");}
     else {NPC second=Native950FireSpirit.roll(f.player,fire,Log.MAGIC);check(second!=spirit&&count(id)==before+2,"Separate successful rolls still allow simultaneous spirits");}
     before=count(id);int charges=Native950FiremakingBoosts.crystalCharge(f.player);Native950FireSpirit.spawnRolls=n->1;check(Native950FireSpirit.roll(f.player,fire,Log.MAGIC)==null&&count(id)==before&&Native950FiremakingBoosts.crystalCharge(f.player)==charges,"Failed roll creates no NPC and spends no charge");
    }
   }
   Native950FireSpirit.forget(f.player);for(NPC n:Native950DivinationBuffs.spirits(f.player))Native950DivinationBuffs.collectSpirit(f.player,n);
  }finally{Native950FireSpirit.spawnRolls=old;}
 }
}
