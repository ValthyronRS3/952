package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.game.player.controllers.Controller;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real admission/entry damage, credited combat and encrypted terminal mauls.
 * Earlier phase objectives/role piles, rotations, exact elapsed ticks and HM host qualification are fixtures;
 * Native950BVoragoAcceptance separately traverses all five/eleven actual owner phases. */
public final class Native950AchievementVoragoAcceptance {
    static int checks;static Native950World world;static Native950Content content;static Native950SaveStore saves;static NPC banker;
    static Native950BVorago module;static Native950BVoragoEncounter e;
    static final List<Native950BossSeamAcceptance.Client> clients=new ArrayList<>();
    static final int[] TASKS={3836,3837,3838,3839,3840,3841,3864,3865,3868,3869,3870,3871,3872,3873,3874};
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static Player p(){return clients.get(0).player;}
    static Native950BossSeamAcceptance.Client a(){return clients.get(0);}
    static void tick(int count){for(int i=0;i<count;i++){for(Native950BossSeamAcceptance.Client c:clients)if(!c.released)c.player.setHitpoints(50000);Native950BossSeamAcceptance.tick(1);}}
    static boolean done(int task){Native950Achievements.refresh(p());return Native950Achievements.complete(p(),task);}
    static Native950BossSeamAcceptance.Client login(String name,int index)throws Exception{
        Native950BossSeamAcceptance.Client c=new Native950BossSeamAcceptance.Client(world,name,index,new int[]{17+index,31,43,59},Native950BVorago.OUT,content,saves,banker);
        Native950AchievementKbdKingAcceptance.prepare(c.player);return c;
    }
    static void clear(){
        TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(Native950FeatureState.stored(p()).get(Native950AchievementEvents.TAG));
        for(int task:TASKS){journal.keySet().removeIf(k->(k>>>16)==task);Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(task);for(int i=0;i<d.completion.size();i++)Native950AchievementSources.value(p(),task,i,0);}
        Native950FeatureState.put(p(),Native950AchievementEvents.TAG,Native950AchievementEvents.encode(journal));
        Native950BossState.set(p(),"vorago",2,null);Native950BossState.set(p(),"vorago",3,null);
    }
    static void exit(){
        for(Native950BossSeamAcceptance.Client c:clients)if(!c.released){c.player.getControlerManager().removeControlerWithoutCheck();module.leave(c.player);c.move(Native950BVorago.OUT);world.nativeCombat().cancelAttack(c.player);}
        if(e!=null&&!e.battle.closed())e.battle.close();e=null;tick(2);
    }
    static Native950BVoragoEncounter fresh(boolean hard,int party,boolean practice,boolean reset){
        exit();if(reset)clear();if(hard)Native950BVorago.setFlags(p(),1,63);
        Native950BossInstances.Settings settings=new Native950BossInstances.Settings();settings.maxPlayers=50;settings.hardMode=hard;settings.practice=practice;
        check(Native950BossInstances.create(p(),module.spec,settings)!=null,"Actual private Vorago admission");tick(3);e=module.encounter(p());check(e!=null,"Native Vorago owner exists");
        for(int i=1;i<party;i++){Native950BossSeamAcceptance.Client c=clients.get(i);check(Native950BossInstances.join(c.player,"vorago",a().name),"Party joins private lobby");c.move(e.tile(3043+i,6129));}
        a().move(e.tile(3043,6129));tick(2);/* BOSSAUTH vorago: the face speaks Transcript:Vorago now; an eligible player's encrypted right-click Challenge starts the fight */Native950BVoragoAcceptance.challenge(a(),e);tick(4);
        for(int i=1;i<party;i++)e.challenge(clients.get(i).player);
        tick(32);check(e.phase==1&&e.fight!=null&&e.achievement.started,"Encrypted challenge starts accepted attempt");
        check(e.achievement.members.size()==party&&e.battle.startTick()>=0,"Only accepted entrants freeze into party");
        e.fight.setNextAttack(1000000);return e;
    }
    static void terminal(boolean hard){
        long start=e.achievement.startedAt;e.phase=hard?9:4;e.nextPhase();e.fight.setNextAttack(1000000);tick(8);e.fight.setNextAttack(1000000);e.busyUntil=0;e.transition=false;
        for(Player q:new ArrayList<>(e.players()))q.setHitpoints(50000);
        a().move(e.tile(hard?3095:3101,5984));tick(2);
        world.nativeCombat().abilityHit(p(),e.npc,100,false,Hit.HitLook.RANGE_DAMAGE,1);
        check(Native950BossLoot.ranking(e.battle,e.npc).containsKey(p()),"Actual combat establishes mauler kill credit");
        world.nativeCombat().cancelAttack(p());a().give(28606,1);tick(1);
        if(hard){
            e.push=7;a().itemOption(a().slot(28606),3);tick(1);
            check(e.phase==11&&!e.complete&&a().amount(28606)==1,"Encrypted phase-ten maul only enters phase eleven");
            check(Native950BVorago.flags(p(),2)==0||done(3871),"Phase ten cannot create first HM progress");
            e.fight.setNextAttack(1000000);e.busyUntil=0;tick(2);
        }
        e.roles.clear();for(int i=0;i<4;i++)e.roles.add(new Native950BVoragoRewards.Roles(new HashMap<Player,Integer>(),p(),new HashMap<Player,Integer>()));
        check(e.achievement.startedAt==start,"Phase transition retains whole challenge clock despite combat ledger resets");
        e.push=hard?14:7;
    }
    static void time(long target){
        // The encrypted item action drains during the next processed world tick.
        e.achievement.startedAt=Native950BossClock.now()+1-target;
    }
    static void finish(){
        int kc=e.hard()?Native950BossKillCount.hardModeKills(p(),"vorago"):Native950BossKillCount.kills(p(),"vorago");
        a().itemOption(a().slot(28606),3);tick(1);
        check(e.complete&&e.mauler==p()&&a().amount(28606)==0,"Encrypted final maul consumes once and completes");
        int next=e.hard()?Native950BossKillCount.hardModeKills(p(),"vorago"):Native950BossKillCount.kills(p(),"vorago");
        check(next==kc+(e.battle.practice()?0:1),"Accepted manual kill credits exactly once");
    }
    static void binding(){
        int[][] bits={{3836,57382},{3837,57383},{3838,57384},{3839,57385},{3840,57386},{3841,57387},{3864,57502},{3865,57503},{3868,57507},{3869,57508},{3870,57509},{3871,20407}};
        for(int[] row:bits){Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(row[0]).completion.get(0);check(c.kind==Native950AchievementDefinitions.Kind.VARBIT&&c.ids.length==1&&c.ids[0]==row[1]&&c.target==1,"Pinned cache completion "+row[0]);}
        int[][] masks={{26485,26486,26487,26488,26489,26490},{46702,46703,46704,46705,57223,57224},{57225,57226,57227,57228,57229,57230}};
        for(int task=0;task<3;task++){Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(3872+task);check(d.completion.size()==6,"Six rotations in cache "+task);for(int i=0;i<6;i++)check(d.completion.get(i).ids[0]==masks[task][i]&&d.completion.get(i).target==1,"Rotation binding "+task+":"+i);}
        check(Native950AchievementTitles.titles().get(23130)==3871,"Plain Defeater title is cache-backed");
    }
    static void speed(){
        for(Native950AchievementBossSpeed.Rule rule:Native950AchievementVorago.SPEED){
            long edge=(rule.seconds*1000L+599)/600;
            check(!rule.within(edge)&&rule.within(edge-1),"Strict timing predicate "+rule.task);
            for(int offset=0;offset>=-1;offset--){fresh(rule.hard,rule.maxParty,false,true);terminal(rule.hard);time(edge+offset);finish();
                check(Native950BossClock.now()-e.achievement.startedAt==edge+offset,"Real processed-tick final receipt "+rule.task);
                for(Native950AchievementBossSpeed.Rule other:Native950AchievementVorago.SPEED)check(done(other.task)==(other.hard==rule.hard&&other.within(edge+offset)&&rule.maxParty<=other.maxParty),"Accepted timer tier "+other.task+" at "+(edge+offset));
            }
        }
    }
    static void parties(){
        for(boolean hard:new boolean[]{false,true})for(int size:new int[]{1,2,3,4,7,8}){
            fresh(hard,size,false,true);terminal(hard);time(1600);finish();
            check(done(3864)==(!hard&&size<=2)&&done(3865)==(!hard&&size==1),"Normal party boundaries "+size);
            check(done(3868)==(hard&&size<=3)&&done(3869)==(hard&&size<=2)&&done(3870)==(hard&&size==1),"Hard party boundaries "+size);
            for(Native950AchievementBossSpeed.Rule rule:Native950AchievementVorago.SPEED)check(!done(rule.task),"Slow completion is not a speed "+rule.task);
        }
        fresh(false,2,false,true);Player guest=clients.get(1).player;module.leave(guest);tick(1);terminal(false);time(400);finish();
        check(done(3864)&&!done(3865),"Departed accepted partner retains duo provenance");
        fresh(false,1,false,true);check(Native950BossInstances.join(guest,"vorago",a().name),"Late spectator can enter private lobby");tick(3);
        check(e.battle.roster().contains(guest)&&!e.accepted.contains(guest),"Late lobby spectator is outside accepted challenge");terminal(false);time(400);finish();check(done(3865)&&done(3838),"Late lobby spectator does not spoil actual solo");
        fresh(false,1,false,true);terminal(false);e.achievement.observe(guest);for(int i=0;i<Native950BossBattle.DAMAGE_EVENT_BOUND+1;i++)e.battle.recordDamage(p(),1);time(400);finish();check(!done(3865),"Historical assisted identity survives bounded damage-log eviction");
    }
    static void refusal(){
        fresh(true,1,false,true);terminal(true);int rotation=e.rotation;
        e.push=13;a().itemOption(a().slot(28606),3);tick(1);check(!e.complete&&!done(3871)&&a().amount(28606)==1,"Early final maul refuses");e.push=14;
        p().getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){return false;}});
        a().itemOption(a().slot(28606),3);tick(1);check(!e.complete&&!done(3871)&&a().amount(28606)==1,"Controller refusal retains maul and progress");p().getControlerManager().removeControlerWithoutCheck();
        Native950FeatureState saved=Native950FeatureState.stored(p());Native950BossState.set(p(),"vorago",3,new byte[]{1,64,0});
        a().itemOption(a().slot(28606),3);tick(1);check(!e.complete&&a().amount(28606)==1&&!done(3871),"Malformed party evidence refuses atomically");saved.commit(p());
        Native950BossState.set(p(),"vorago",15,new byte[255-Native950BossState.get(p(),"vorago",1).length]);
        a().itemOption(a().slot(28606),3);tick(1);check(!e.complete&&a().amount(28606)==1&&!done(3871),"Boss storage exhaustion retains final maul");saved.commit(p());
        p().getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){Native950FeatureState.put(p(),65000,new byte[]{1});return true;}});
        a().itemOption(a().slot(28606),3);tick(1);check(!e.complete&&a().amount(28606)==1&&!done(3871)&&Native950FeatureState.stored(p()).get(65000)!=null,"Reentrant saved-state change refuses without overwriting");p().getControlerManager().removeControlerWithoutCheck();Native950FeatureState.put(p(),65000,null);
        finish();check(done(3871)&&Native950BVorago.flags(p(),2)==(1<<rotation),"Retry performs accepted personal HM maul");
        byte[] before=Native950FeatureState.stored(p()).get(Native950BossState.TAG);e.maul(p());check(Arrays.equals(before,Native950FeatureState.stored(p()).get(Native950BossState.TAG)),"Duplicate maul is inert");
        fresh(true,1,true,true);terminal(true);time(400);finish();for(int task:TASKS)check(!done(task),"Practice excludes "+task);
        fresh(false,1,false,true);terminal(false);e.battle.setRecordTime(false);finish();check(done(3865),"Untimed actual solo retains party award");for(Native950AchievementBossSpeed.Rule rule:Native950AchievementVorago.SPEED)check(!done(rule.task),"Untimed attempt cannot earn "+rule.task);
    }
    static void rotations()throws Exception{
        clear();Native950BVorago.setFlags(p(),2,63);Native950AchievementVorago.publish(p());check(done(3871)&&done(3872)&&!done(3873)&&!done(3874),"Legacy personal mask restores only proven rewards");check(Native950AchievementTitles.owned(p(),23130)&&Native950AchievementTitles.owned(p(),51186),"Old genuine HM mauls own plain and Bronze titles");clear();
        for(int rotation=0;rotation<6;rotation++){
            fresh(true,2,false,false);e.rotation=rotation;terminal(true);time(500);finish();
            check(done(3871)&&done(3872)==(rotation==5)&&done(3873)==(rotation==5)&&!done(3874),"Distinct duo rotation progress "+rotation);
        }
        check(Native950AchievementTitles.owned(p(),51187)&&!Native950AchievementTitles.owned(p(),51188),"Duo unlocks Silver without Gold");
        byte[] before=Native950BossState.get(p(),"vorago",3);fresh(true,2,false,false);e.rotation=5;terminal(true);finish();check(Arrays.equals(before,Native950BossState.get(p(),"vorago",3)),"Duplicate rotation cannot fill other slots");
        for(int rotation=0;rotation<6;rotation++){fresh(true,1,false,false);e.rotation=rotation;terminal(true);time(500);finish();check(done(3874)==(rotation==5),"Distinct solo rotation progress "+rotation);}
        fresh(false,1,false,false);terminal(false);time(400);finish();
        for(int task:TASKS)check(done(task),"All fifteen tasks proven through actual completions "+task);
        check(Native950AchievementTitles.owned(p(),51188),"Six solo mauls unlock Gold");
        exit();world.releaseForTest(a().session);a().released=true;clients.set(0,login("vormastery",1));
        for(int task:TASKS)check(done(task),"Full character save/new session preserves "+task);
        check(Native950AchievementTitles.owned(p(),23130)&&Native950AchievementTitles.owned(p(),51188),"Title ownership survives full relog");
    }
    static void run()throws Exception{
        Native950BossHooks.preload();world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);module=(Native950BVorago)Native950BossRegistry.module("vorago");content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());banker=NPC.createNative950Diagnostic(3418,new WorldTile(3215,3255,0));
        tick(2000);clients.add(login("vormastery",1));for(int i=1;i<8;i++)clients.add(login("vorguest"+i,i+1));
        try{binding();speed();parties();refusal();rotations();check(Native950BossHooks.failures().isEmpty(),"No isolated boss callbacks "+Native950BossHooks.failures());for(Native950BossSeamAcceptance.Client c:clients)c.healthy("Vorago achievements");}
        finally{exit();for(Native950BossSeamAcceptance.Client c:clients)if(!c.released){world.releaseForTest(c.session);c.released=true;}}
    }
    public static void main(String[] args){try{
        System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.9));
        world=Native950World.getInstance();world.manualTicksForTest(true);saves=new Native950SaveStore(Files.createTempDirectory("950-vorago-mastery-"));world.execute(()->{run();return null;}).get(1200,TimeUnit.SECONDS);
        System.out.println("PASS Native950AchievementVoragoAcceptance: "+checks+" checks");System.exit(0);
    }catch(Throwable failure){failure.printStackTrace();System.exit(1);}}
}
