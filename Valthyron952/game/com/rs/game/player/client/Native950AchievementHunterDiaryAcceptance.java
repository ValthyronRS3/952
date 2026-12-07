package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Real trap setup/spring/collection; fixture creatures and anchors make failures deterministic. */
public final class Native950AchievementHunterDiaryAcceptance {
 static int checks;
 static void check(boolean ok,String s){if(!ok)throw new AssertionError(s);checks++;}
 static boolean done(Native950HunterTrapsAcceptance.Fixture f,int task){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,task);}
 static void attempt(String name,int task,int x,int y,boolean qualifies)throws Exception{
  try(Native950HunterTrapsAcceptance.Fixture f=new Native950HunterTrapsAcceptance.Fixture()){
   f.level(Skills.HUNTER,99);Native950HunterCreatures.Row row=f.row(name);WorldTile spot=new WorldTile(x,y,0);Native950HunterTraps.Laid laid;
   if(row.trap==Native950HunterCreatures.Trap.SNARE){f.give(10006,1);spot=f.layAt(spot,10006);laid=Native950HunterTraps.at(spot);}
   else{
    f.player.setNextWorldTile(spot.transform(1,0,0));f.ticks(2);f.player.setNextWorldTile(null);f.ticks(1);
    WorldObject anchor=new WorldObject(19652,10,0,spot);World.spawnObject(anchor);f.placed.add(anchor);f.give(954,1);f.give(303,1);
    check(Native950HunterTraps.interact(f.player,anchor,1),"Actual net trap starts");f.ticks(5);laid=Native950HunterTraps.at(spot);
   }
   check(laid!=null&&!done(f,task),"Setting a trap cannot award "+task);
   NPC npc=f.spawn(row.npcIds[0],spot.transform(1,0,0));Native950HunterTraps.spring(laid,npc,row,b->0);check(laid.caught==row&&!done(f,task),"Uncollected caught creature cannot award "+task);
   for(int slot=0;slot<28;slot++)f.player.getInventory().items.set(slot,new Item(1511));WorldObject caught=World.getObjectWithId(spot,laid.currentId);
   check(!Native950HunterTraps.interact(f.player,caught,1),"Full backpack refuses collection start");f.ticks(4);check(!done(f,task)&&Native950HunterTraps.at(spot)!=null,"Full backpack preserves trap and achievement");
   for(int slot=0;slot<8;slot++)f.player.getInventory().items.set(slot,null);check(Native950HunterTraps.interact(f.player,caught,1),"Retry collection starts");f.ticks(4);
   check(Native950HunterTraps.at(spot)==null&&done(f,task)==qualifies,"Accepted collection and region decide task "+task);
   Native950FeatureState.capture(f.player).commit(f.player);check(done(f,task)==qualifies,"Hunter task survives saved feature restore");
  }
 }
 public static void main(String[] args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{attempt("Golden warbler",511,3402,3090,true);attempt("Red salamander",499,2450,3220,true);attempt("Red salamander",499,2600,3090,false);attempt("Black salamander",1015,3319,3662,true);attempt("Black salamander",1015,2602,3090,false);return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementHunterDiaryAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}
