package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Eight strict time boundaries through actual death/crystal owners, encrypted entry/climb and full relog. */
public final class Native950AchievementAminishiSpeedAcceptance {
    static int checks;static Native950World world;static Native950Content content;static Native950SaveStore saves;static NPC banker;
    static Native950BossSeamAcceptance.Client a,b;static Native950BTempleOfAminishi module;
    static void check(boolean yes,String why){checks++;if(!yes)throw new AssertionError(why);}
    static void tick(int n){for(int i=0;i<n;i++){for(Native950BossSeamAcceptance.Client c:Arrays.asList(a,b))if(c!=null&&!c.player.isDead())c.player.setHitpoints(50000);Native950BossSeamAcceptance.tick(1);}}
    static Native950BossSeamAcceptance.Client login(String name,int index)throws Exception{
        Native950BossSeamAcceptance.Client c=new Native950BossSeamAcceptance.Client(world,name,index,new int[]{19+index,31,43,59},Native950BTempleOfAminishi.EXIT,content,saves,banker);
        Native950BossAminishiAcceptance.prepare(c.player);return c;
    }
    static final class Attempt {
        final Native950AminishiRun run;final Native950BossFight f;final int boss;NPC finalCrystal;
        Attempt(Native950AminishiRun r,int index){run=r;boss=index;f=index==0?r.guardian.f:index==1?r.masuta.f:r.seiryu.f;}
        void time(long elapsed){if(boss==0)run.guardian.start=f.now()-elapsed;else if(boss==1)run.masuta.start=f.now()-elapsed;else run.seiryu.start=f.now()-elapsed;}
        boolean done(){return boss==0?run.guardian.done:boss==1?run.masuta.done:run.seiryu.done;}
        void forged(){if(boss==0)run.guardian.died(f,a.player);else if(boss==1)run.masuta.died(f,a.player);else run.seiryu.finish();}
        void prepareFinal(){
            if(boss!=2)return;
            Native950AminishiSeiryu se=run.seiryu;
            Native950BossFight c0=run.battle.fight(se.crystals[0]);c0.encounter().died(c0,a.player);
            check(se.crystalsDead==0&&se.crystalReceipts==0,"Forged living crystal cannot advance completion");
            Native950BossAminishiAcceptance.damage(world,a,f.npc());tick(2);
            check(se.down&&se.phaseDamage==0,"Actual 300k damage collapses Seiryu");
            WorldObject shackle=Native950BossSeamAcceptance.objectAt(111439,run.tile(new WorldTile(4733,8990,1)));
            check(shackle!=null,"Real cache shackle");a.move(run.tile(new WorldTile(4734,8995,1)));tick(2);a.object(shackle,1,111439);tick(10);
            check(run.source(a.player).getY()==8985,"Encrypted shackle climb reaches collar");
            for(int i=0;i<2;i++){
                NPC crystal=se.crystals[i];a.move(Native950BossAminishiAcceptance.adjacent(crystal));tick(2);a.npc(crystal,2);tick(2);world.nativeCombat().cancelAttack(a.player);
                Native950BossAminishiAcceptance.damage(world,a,crystal);check(crystal.isDead()&&se.crystalsDead==i+1,"Real crystal death "+i);
                Native950BossFight cf=run.battle.fight(crystal);cf.encounter().died(cf,a.player);
                check(se.crystalsDead==i+1&&!se.done,"Duplicate crystal does not complete prematurely");tick(2);
            }
            finalCrystal=se.crystals[2];a.move(Native950BossAminishiAcceptance.adjacent(finalCrystal));tick(2);a.npc(finalCrystal,2);tick(2);world.nativeCombat().cancelAttack(a.player);
        }
        void kill(){
            if(boss==1){run.masuta.phase=3;run.masuta.hurricane=false;run.masuta.immuneUntil=0;run.masuta.busyUntil=0;}
            Native950BossAminishiAcceptance.damage(world,a,boss==2?finalCrystal:f.npc());
            check(done()&&(run.progress.bosses&(1<<boss))!=0,"Actual owner completion "+boss);
        }
    }
    static void clear(int boss){
        TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(Native950FeatureState.stored(a.player).get(Native950AchievementEvents.TAG));
        for(int[] r:Native950AchievementAminishiSpeed.RULES[boss]){journal.remove(r[0]<<16);Native950AchievementSources.bit(a.player,r[2],0);}
        Native950FeatureState.put(a.player,Native950AchievementEvents.TAG,Native950AchievementEvents.encode(journal));
    }
    static Attempt begin(Native950AminishiRun run,int boss){
        WorldTile where=boss==0?new WorldTile(4743,9146,1):boss==1?new WorldTile(4639,9245,1):new WorldTile(4743,9008,1);
        Attempt e=new Attempt(run,boss);a.move(run.tile(where));tick(2);a.npc(e.f.npc(),2);tick(4);
        check(boss==0?run.guardian.started:boss==1?run.masuta.started:run.seiryu.started,"Encrypted boss attack "+boss);
        world.nativeCombat().cancelAttack(a.player);world.nativeCombat().cancelAttack(b.player);e.f.setNextAttack(1000000);
        // Kill-credit comes from a real accepted hit even though harmless auto rolls are used in fixtures.
        check(world.nativeCombat().abilityHit(a.player,e.f.npc(),100,false)>0,"Positive real boss contribution");
        return e;
    }
    static Attempt fresh(int boss,boolean story){
        Native950BossInstances.leave(a.player);Native950BossInstances.leave(b.player);tick(2);clear(boss);
        a.move(Native950BTempleOfAminishi.EXIT);tick(3);
        WorldObject door=Native950BossSeamAcceptance.objectAt(103952,Native950BTempleOfAminishi.ENTRANCE);
        check(door!=null,"Real Aminishi entrance");a.object(door,1,103952);tick(6);Native950BossAminishiAcceptance.reply(a,story?18:13);tick(5);
        Native950AminishiRun run=module.of(a.player);check(run!=null&&run.progress.story==story&&!run.progress.group,"Encrypted solo/mode entry");
        return begin(run,boss);
    }
    static boolean complete(int task){Native950Achievements.refresh(a.player);return Native950Achievements.complete(a.player,task);}
    static void none(int boss,String why){for(int[] r:Native950AchievementAminishiSpeed.RULES[boss])check(!complete(r[0]),why+" "+r[0]);}
    static void run()throws Exception{
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.5));world.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);
        tick(1000);content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());banker=NPC.createNative950Diagnostic(3418,new WorldTile(3215,3255,0));
        module=(Native950BTempleOfAminishi)Native950BossRegistry.module(Native950BTempleOfAminishi.KEY);a=login("aminispeed",1);b=login("aminiguest",2);
        for(int boss=0;boss<3;boss++){
            Attempt e=fresh(boss,false);e.forged();check(!e.done(),"Forged owner completion refused");none(boss,"Forged completion");
            e=fresh(boss,true);e.prepareFinal();e.time(0);e.kill();none(boss,"Story refused");
            e=fresh(boss,false);e.prepareFinal();e.run.battle.setPractice(true);e.time(0);e.kill();none(boss,"Practice refused");
            e=fresh(boss,false);check(Native950BossInstances.join(b.player,e.run.KEY,a.name),"Real late group admission");tick(2);Native950BossInstances.leave(b.player);tick(2);e.prepareFinal();e.time(0);e.kill();none(boss,"Departed group member retains group classification");
            e=fresh(boss,false);Native950EliteDungeonRecords.record(a.player,e.run.KEY,boss,40570+boss,true,1);none(boss,"Historical best does not award");
            // Leave and rejoin the same active attempt while another member keeps the arena active.
            if(boss==0){Native950BossInstances.leave(a.player);tick(1);check(Native950BossInstances.rejoin(a.player,e.run.KEY),"Rejoin attempt");a.move(e.run.tile(new WorldTile(4743,9146,1)));tick(2);if(e.run.guardian.started){e.time(0);e.kill();none(boss,"Interrupted attempt refused");}}
            for(int[] r:Native950AchievementAminishiSpeed.RULES[boss])for(int offset=0;offset>=-1;offset--){
                long elapsed=(r[1]*1000L+599)/600+offset;e=fresh(boss,false);e.prepareFinal();e.time(elapsed);e.kill();
                for(int[] tier:Native950AchievementAminishiSpeed.RULES[boss])check(complete(tier[0])==(elapsed<(tier[1]*1000L+599)/600),"Strict boundary "+tier[0]+" at "+elapsed);
                byte[] journal=Native950FeatureState.stored(a.player).get(Native950AchievementEvents.TAG);e.forged();check(Arrays.equals(journal,Native950FeatureState.stored(a.player).get(Native950AchievementEvents.TAG)),"Duplicate finish preserves journal");
            }
        }
        for(boolean caught:new boolean[]{false,true}){
            final Attempt e=fresh(2,false);e.prepareFinal();e.time(0);Native950BossFight crystal=e.run.battle.fight(e.finalCrystal);
            IllegalStateException expected=new IllegalStateException("Interrupted final crystal receipt");
            java.util.function.Supplier<Void> body=()->{Native950BossAminishiAcceptance.damage(world,a,e.finalCrystal);check(e.finalCrystal.isDead()&&!e.done(),"Crystal completion waits for receipt");throw expected;};
            try{Native950AchievementImpact.resolve(crystal,()->{if(!caught)return body.get();try{Native950AchievementImpact.resolve(crystal,body);}catch(IllegalStateException failure){check(failure==expected,"Caught nested original failure");}return null;});check(caught,"Original receipt failure propagates");}
            catch(IllegalStateException failure){check(!caught&&failure==expected,"Uncaught original failure");}
            check(e.done()&&(e.run.progress.bosses&4)!=0,"Failed final receipt preserves actual cleanup");none(2,"Failed final receipt suppresses speed");
        }
        Attempt finalSeiryu=fresh(2,false);finalSeiryu.prepareFinal();finalSeiryu.time(0);finalSeiryu.kill();
        Attempt first=fresh(0,false);first.time(0);first.kill();Native950AminishiRun continued=first.run;clear(1);
        Native950BossInstances.leave(a.player);world.releaseForTest(a.session);a.released=true;a=login("aminispeed",1);
        a.move(Native950BTempleOfAminishi.EXIT);tick(3);a.object(Native950BossSeamAcceptance.objectAt(103952,Native950BTempleOfAminishi.ENTRANCE),1,103952);tick(6);Native950BossAminishiAcceptance.reply(a,8);tick(5);
        check(module.of(a.player)==continued&&!continued.progress.group,"Same solo dungeon after between-boss relog");
        Attempt second=begin(continued,1);second.time(0);second.kill();
        for(int[][] rows:Native950AchievementAminishiSpeed.RULES)for(int[] row:rows)check(complete(row[0]),"All eight earned "+row[0]);
        Native950BossInstances.leave(a.player);world.releaseForTest(a.session);a.released=true;a=login("aminispeed",1);
        for(int[][] rows:Native950AchievementAminishiSpeed.RULES)for(int[] row:rows)check(complete(row[0]),"Full save/relog "+row[0]);
        check(Native950BossHooks.failures().isEmpty(),"No callback failures "+Native950BossHooks.failures());
        for(Native950BossSeamAcceptance.Client c:Arrays.asList(a,b)){Native950BossInstances.leave(c.player);world.releaseForTest(c.session);c.released=true;}
    }
    public static void main(String[]args){try{
        System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        world=Native950World.getInstance();world.manualTicksForTest(true);saves=new Native950SaveStore(Files.createTempDirectory("950-amini-speed-"));world.execute(()->{run();return null;}).get(900,TimeUnit.SECONDS);
        System.out.println("PASS Native950AchievementAminishiSpeedAcceptance: "+checks+" checks, eight speed awards");System.exit(0);
    }catch(Throwable t){System.out.println("FAIL after "+checks);t.printStackTrace();System.exit(1);}}
}
