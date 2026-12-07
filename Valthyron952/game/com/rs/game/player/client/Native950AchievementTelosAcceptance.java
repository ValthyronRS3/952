package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Encrypted admission/fonts and actual credited deaths. Earlier platform health/font objectives,
 * streak prefixes and exact elapsed time are accelerated fixtures; the original owner suite
 * separately traverses the entire real five-phase encounter. No fixture directly grants these tasks. */
public final class Native950AchievementTelosAcceptance {
    static int checks;static Native950World world;static Native950SaveStore saves;static Native950Content content;static NPC banker;
    static Native950BossSeamAcceptance.Client a;static Native950BTelos module;static Native950BTelosEncounter e;
    static final int[] TASKS={3825,3826,3827,3828,3829,3830,3831,3832,3833,3834,1408};
    static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    static Player p(){return a.player;}
    static void tick(int n){for(int i=0;i<n;i++){if(a!=null&&!a.released)p().setHitpoints(50000);if(e!=null&&!e.complete&&!e.transition)freeze();Native950BossSeamAcceptance.tick(1);}}
    static boolean done(int id){Native950Achievements.refresh(p());return Native950Achievements.complete(p(),id);}
    static void none(){for(int id:TASKS)check(!done(id),"No unearned achievement "+id);}
    static void clear(){
        TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(Native950FeatureState.stored(p()).get(Native950AchievementEvents.TAG));
        for(int id:TASKS){journal.remove(id<<16);Native950AchievementSources.value(p(),id,0,0);}
        Native950FeatureState.put(p(),Native950AchievementEvents.TAG,Native950AchievementEvents.encode(journal));
    }
    static void exit(){if(a==null||a.released)return;world.nativeCombat().cancelAttack(p());module.leave(p());a.move(Native950BTelos.LOBBY);e=null;tick(3);}
    static void rewards(int enrage,int streak){Native950BTelosRewards.plan(p(),new Native950BTelosRewards.Meta(),Collections.emptyList(),Collections.emptyList(),enrage,streak,-1).commit(p());}
    static void fresh(int enrage,boolean practice,boolean reset){
        exit();if(reset)clear();rewards(enrage,0);Native950DefensiveAbilities.reset(p(),true);p().getPrayer().closeAllPrayers();
        p().getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(861));p().getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);
        p().getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(882,10000));
        module.prompt(p(),practice);a.text(Integer.toString(enrage));tick(8);e=module.encounter(p());
        check(e!=null&&e.enrage==enrage&&e.battle.practice()==practice,"Encrypted custom enrage admits real solo Telos "+enrage);
        a.move(e.tile(3802,7060,0));tick(4);freeze();check(e.achievement.startedAt>=0&&e.awake&&!e.transition,"Actual wake starts whole-attempt clock");
    }
    static void freeze(){e.fight.setNextAttack(1000000);e.mechanics.rockAt=Long.MAX_VALUE;e.mechanics.streamAt=Long.MAX_VALUE;e.mechanics.streamUntil=0;for(Native950BTelosMechanics.Add add:e.mechanics.adds)add.fight.setNextAttack(1000000);}
    static void platform(){e.transitionToNext();tick(6);freeze();tick(1);freeze();}
    static void phaseFour(){while(e.phase<4)platform();e.fontsDone=3;freeze();}
    static void terminal(){phaseFour();if(e.enrage>=100){platform();check(e.phase==5&&e.npc.getId()==22908,"Actual phase-five replacement owner");}position();}
    static void position(){WorldTile s=e.source(e.npc);a.move(e.battle.tile(e.mechanics.free(new WorldTile(s.getX()-1,s.getY()+2,s.getPlane()),1)));tick(2);freeze();}
    static void credit(){
        world.nativeCombat().abilityHit(p(),e.npc,100,false,Hit.HitLook.RANGE_DAMAGE,1);
        check(Native950BossLoot.ranking(e.battle,e.npc).containsKey(p()),"Real final-actor damage establishes accepted owner credit");world.nativeCombat().cancelAttack(p());
    }
    static void kill(){
        int kc=Native950BossKillCount.kills(p(),"telos");e.npc.setHitpoints(1);world.nativeCombat().abilityHit(p(),e.npc,1000,false,Hit.HitLook.RANGE_DAMAGE,1);
        check(e.complete&&e.npc.isDead(),"Actual owned terminal death completes");
        check(Native950BossKillCount.kills(p(),"telos")==kc+(e.battle.practice()?0:1),"Exactly one real kill credit");
    }
    static void binding(){int[] bits={57403,57404,57405,57430,57431,57432,57433,57434,57435,57436,37108};int index=0;for(int id:TASKS){Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(id);check(d.completion.size()==1,"Single completion condition "+id);Native950AchievementDefinitions.Condition c=d.completion.get(0);check(c.kind==Native950AchievementDefinitions.Kind.VARBIT&&c.ids.length==1&&c.ids[0]==bits[index++]&&c.target==1,"Boolean cache completion "+id);System.out.println("binding "+id+" "+c.ids[0]);}}
    static void speed(){
        int[][] rules={{3825,300,400},{3826,1000,325},{3827,4000,250}};
        for(int[] rule:rules)for(int offset:new int[]{-1,0,1}){
            fresh(rule[1],false,true);terminal();credit();e.achievement.startedAt=e.now()-rule[2]-offset;kill();
            check(done(rule[0])==(offset<0),"Strict speed boundary "+rule[0]+" offset "+offset);
        }
        for(int[] rule:rules){fresh(rule[1]-1,false,true);terminal();credit();e.achievement.startedAt=e.now()-1;kill();check(!done(rule[0]),"Speed requires actual enrage "+rule[0]);}
        fresh(4000,false,true);terminal();credit();e.battle.setRecordTime(false);kill();for(int id=3825;id<=3827;id++)check(!done(id),"Untimed refuses "+id);
    }
    static void phaseFourAuto(){
        fresh(1000,false,true);phaseFour();e.auto(false);tick(2);terminal();credit();kill();check(!done(3828),"Hidden phase-four basic attack fails Waiting For His Turn");
        fresh(1000,false,true);terminal();credit();kill();check(done(3828),"No phase-four basic attack earns Waiting For His Turn");
        fresh(999,false,true);terminal();credit();kill();check(!done(3828),"P4 challenge requires1000percent");
    }
    static Native950BTelosMechanics.Add golem(int colour){
        WorldTile s=e.source(p());e.mechanics.spawnColour(colour,e.mechanics.free(new WorldTile(s.getX()+1,s.getY(),s.getPlane()),1));
        Native950BTelosMechanics.Add add=e.mechanics.adds.get(e.mechanics.adds.size()-1);add.fight.setNextAttack(1000000);tick(1);return add;
    }
    static void golems(){
        fresh(100,false,true);terminal();credit();Native950BTelosMechanics.Add add=golem(0);add.fight.setNextAttack(0);add.tick(add.fight);freeze();kill();check(!done(3829),"Actual accepted anima-golem strike refuses avoidance");
        fresh(100,false,true);terminal();credit();add=golem(0);p().getEquipment().getItems().set(Equipment.SLOT_WEAPON,null);p().getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));Native950DefensiveAcceptance.ready(p());Native950DefensiveAcceptance.cast(a,"barricade");
        check(Native950DefensiveAbilities.effectRemaining(p(),10)>0,"Encrypted Barricade active");add.fight.setNextAttack(0);add.tick(add.fight);freeze();kill();check(!done(3829),"Blocked zero-damage golem hit still fails avoidance");
        fresh(100,false,true);terminal();credit();kill();check(done(3829),"No successful golem hit earns avoidance");
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.999999));fresh(100,false,true);Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.9));terminal();credit();p().getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(20135));p().getEquipment().getItems().set(Equipment.SLOT_CHEST,new Item(20139));p().getEquipment().getItems().set(Equipment.SLOT_LEGS,new Item(20143));add=golem(0);add.fight.setNextAttack(0);add.tick(add.fight);freeze();kill();check(done(3829),"Actual missed golem attack preserves avoidance");
    }
    static void font(int colour,boolean realCharge){
        NPC font=e.mechanics.fonts.get(colour);WorldTile fs=e.source(font);WorldTile place=e.mechanics.free(new WorldTile(fs.getX()-1,fs.getY(),1),1);
        if(realCharge)for(int i=0;i<4;i++){
            e.mechanics.spawnColour(colour,place);Native950BTelosMechanics.Add add=e.mechanics.adds.get(e.mechanics.adds.size()-1);add.fight.setNextAttack(1000000);
            a.move(e.battle.tile(e.mechanics.free(new WorldTile(place.getX()-1,place.getY(),1),1)));tick(2);freeze();
            add.npc.setHitpoints(1);world.nativeCombat().abilityHit(p(),add.npc,1000,false,Hit.HitLook.RANGE_DAMAGE,1);check(add.dead,"Real nearby golem death charges font "+colour+":"+i);
        }else e.mechanics.charges[colour]=4;
        check(e.mechanics.charges[colour]==4,"Font has four real charges "+colour);e.mechanics.golemCycle=colour+1;e.mechanics.finalBomb();
        a.move(e.battle.tile(e.mechanics.free(new WorldTile(fs.getX()-1,fs.getY(),1),1)));tick(2);freeze();a.npc(font,1);tick(2);freeze();
        check(!e.bombCharging&&e.mechanics.charges[colour]==0,"Encrypted Use consumes matching charged font "+colour);
    }
    static void fonts(){
        fresh(1000,false,true);terminal();for(int i=0;i<3;i++)font(i,true);position();credit();kill();check(done(3830)&&done(3831)&&!done(3834),"All three actual charged fonts at1000percent");
        fresh(4000,false,true);terminal();font(2,true);position();credit();kill();check(done(3834)&&!done(3830)&&!done(3831),"One actual4000percent font awards only one-font task");
        fresh(999,false,true);terminal();for(int i=0;i<3;i++)font(i,false);position();credit();kill();check(done(3830)&&!done(3831),"All-font higher tier enrage boundary");
        fresh(4000,false,true);terminal();NPC font=e.mechanics.fonts.get(0);e.mechanics.useFont(font);e.mechanics.charges[0]=4;e.mechanics.useFont(font);e.mechanics.bombColour=1;e.bombCharging=true;e.mechanics.useFont(font);e.bombCharging=false;credit();kill();check(!done(3834)&&!done(3830),"Uncharged, inactive and mismatched fonts do not count");
    }
    static void virus(){
        fresh(100,false,true);terminal();credit();e.mechanics.virus(2);tick(49);check(!done(1408),"Virus neither ends nor awards before50ticks");tick(1);kill();check(done(1408),"All25 actual virus hits followed by a genuine kill");
        fresh(100,false,true);terminal();credit();e.mechanics.virus(2);tick(48);e.mechanics.clearVirus();kill();check(!done(1408),"Cleansing before expiry refuses full virus");
        fresh(100,false,true);terminal();credit();e.mechanics.virus(2);tick(46);e.mechanics.virusUntil=e.now();tick(2);kill();check(!done(1408),"Shortened expiry cannot fabricate full duration");
        fresh(100,false,true);terminal();credit();e.mechanics.virus(2);tick(48);p().getEquipment().getItems().set(Equipment.SLOT_WEAPON,null);p().getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));Native950DefensiveAcceptance.ready(p());Native950DefensiveAcceptance.cast(a,"reflect");
        check(Native950DefensiveAbilities.effectRemaining(p(),7)>0,"Encrypted Reflect active for final virus hit");e.npc.setHitpoints(1);tick(2);check(e.complete&&e.npc.isDead()&&done(1408),"Final reflected virus kill awards after its accepted receipt");
        fresh(100,false,true);terminal();credit();e.mechanics.virus(0);tick(48);p().getEquipment().getItems().set(Equipment.SLOT_WEAPON,null);p().getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));Native950DefensiveAcceptance.ready(p());Native950DefensiveAcceptance.cast(a,"barricade");check(Native950DefensiveAbilities.effectRemaining(p(),10)>0,"Barricade active for final virus receipt");tick(1);kill();check(done(1408),"Accepted blocked final virus hit satisfies lifecycle");
    }
    static void guards(){
        fresh(4000,true,true);terminal();credit();kill();none();
        fresh(4000,false,true);terminal();credit();e.left(e.fight,p(),Native950BossFight.Leave.LOGOUT);kill();none();
        fresh(4000,false,true);terminal();e.died(e.fight,p());none();check(Native950BossEnrage.streak(p(),"telos")<=1,"Forged alive callback cannot award achievements");
        fresh(4000,false,true);terminal();e.npc.setHitpoints(0);e.died(e.fight,p());none();
        fresh(4000,false,true);e.mechanics.clearPhase();e.battle.remove(e.npc);e.phase=5;e.battle.setPhase(5);a.move(e.tile(3871,6995,1));e.npc=e.battle.spawn(22908,new WorldTile(3866,7003,1),e);tick(2);position();credit();kill();none();
        fresh(4000,false,true);terminal();credit();e.achievement.startedAt=-1;kill();none();
        fresh(4000,false,true);terminal();credit();IllegalStateException expected=new IllegalStateException("fixture failed Telos receipt");try{Native950AchievementImpact.resolve(e.fight,()->{e.npc.setHitpoints(1);world.nativeCombat().abilityHit(p(),e.npc,1000,false,Hit.HitLook.RANGE_DAMAGE,1);check(e.npc.isDead()&&!e.complete,"Terminal cleanup waits for receipt");throw expected;});}catch(IllegalStateException failure){check(failure==expected,"Original receipt failure preserved");}none();
        fresh(4000,false,true);terminal();credit();Native950FeatureState before=Native950FeatureState.stored(p());TreeMap<Integer,Integer> full=new TreeMap<>();for(int i=0;i<Native950AchievementEvents.MAX_ENTRIES;i++)full.put(100000000+i,1);Native950FeatureState.put(p(),Native950AchievementEvents.TAG,Native950AchievementEvents.encode(full));byte[] boss=Native950FeatureState.stored(p()).get(Native950BossState.TAG),chest=Native950FeatureState.stored(p()).get(Native950BossRewardContainers.TAG);kill();
        check(Arrays.equals(boss,Native950FeatureState.stored(p()).get(Native950BossState.TAG))&&Arrays.equals(chest,Native950FeatureState.stored(p()).get(Native950BossRewardContainers.TAG)),"Full journal refuses trove and streak atomically");check(Native950AchievementEvents.decode(Native950FeatureState.stored(p()).get(Native950AchievementEvents.TAG)).equals(full),"Full journal remains byte-for-byte equivalent");before.commit(p());
    }
    static void streaks()throws Exception{
        fresh(0,false,true);terminal();credit();rewards(0,99);kill();check(done(3832)&&!done(3833),"Authentic hundredth kill awards first streak");
        Native950BTelosRewards.claim(p());check(done(3832),"Cashing out does not erase earned streak");
        fresh(4000,false,false);terminal();for(int i=0;i<3;i++)font(i,true);position();credit();e.mechanics.virus(2);tick(50);rewards(4000,199);e.achievement.startedAt=e.now()-100;kill();
        for(int id:TASKS)check(done(id),"All eleven achievements earned through owner "+id);
        byte[] journal=Native950FeatureState.stored(p()).get(Native950AchievementEvents.TAG);e.died(e.fight,p());check(Arrays.equals(journal,Native950FeatureState.stored(p()).get(Native950AchievementEvents.TAG)),"Duplicate callback is inert");
        Native950BTelosRewards.claim(p());check(done(3833)&&Native950BossEnrage.streak(p(),"telos")==0,"Cashing out200 retains durable achievement");exit();
        world.releaseForTest(a.session);a.released=true;a=login();for(int id:TASKS)check(done(id),"Full save/relog retains "+id);
        clear();rewards(0,199);check(Native950BTelosRewards.credit(p(),0,Native950BossRandom.scripted(.9)),"Compatibility reward fixture still works");none();
    }
    static Native950BossSeamAcceptance.Client login()throws Exception{Native950BossSeamAcceptance.Client c=new Native950BossSeamAcceptance.Client(world,"telmastery",1,new int[]{19,29,41,53},Native950BTelos.LOBBY,content,saves,banker);Native950AchievementKbdKingAcceptance.prepare(c.player);c.player.getCombatDefinitions().setAutoRetaliate(false);return c;}
    static void run()throws Exception{
        Native950BossHooks.preload();world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);module=(Native950BTelos)Native950BossRegistry.module("telos");content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());banker=NPC.createNative950Diagnostic(3418,new WorldTile(3215,3255,0));tick(2000);a=login();
        try{binding();speed();phaseFourAuto();golems();fonts();virus();guards();streaks();check(Native950BossHooks.failures().isEmpty(),"No isolated boss callbacks "+Native950BossHooks.failures());a.healthy("Telos achievements");}
        finally{exit();if(!a.released){world.releaseForTest(a.session);a.released=true;}}
    }
    public static void main(String[]args){try{System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.9));world=Native950World.getInstance();world.manualTicksForTest(true);saves=new Native950SaveStore(Files.createTempDirectory("950-telos-mastery-"));world.execute(()->{run();return null;}).get(1200,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementTelosAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable failure){System.out.println("FAIL after "+checks);failure.printStackTrace();System.exit(1);}}
}
