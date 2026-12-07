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

/** All16 strict timer boundaries through real six-boss death owners, mode/party refusals and full saves. */
public final class Native950AchievementEliteSpeedAcceptance {
    static int checks;static Native950World world;static Native950Content content;static Native950SaveStore saves;static NPC banker;
    static Native950BossSeamAcceptance.Client a,b;
    static void check(boolean yes,String why){checks++;if(!yes)throw new AssertionError(why);}
    static void tick(int n){for(int i=0;i<n;i++){if(a!=null&&!a.player.isDead())a.player.setHitpoints(50000);if(b!=null&&!b.player.isDead())b.player.setHitpoints(50000);Native950BossSeamAcceptance.tick(1);}}
    static Native950BossSeamAcceptance.Client login(String name,int index)throws Exception{
        Native950BossSeamAcceptance.Client c=new Native950BossSeamAcceptance.Client(world,name,index,new int[]{19+index,31,43,59},new WorldTile(3217,3257,0),content,saves,banker);
        Native950BossAminishiAcceptance.prepare(c.player);return c;
    }
    static final class Attempt {
        final int boss;final Native950LaboratoryBoss lab;final Native950ShadowReefBoss reef;final Native950BossFight f;final Native950BossBattle battle;final String key;
        Attempt(int boss,Native950LaboratoryBoss lab,Native950ShadowReefBoss reef){this.boss=boss;this.lab=lab;this.reef=reef;f=lab==null?reef.f:lab.f;battle=f.battle();key=lab==null?"the-shadow-reef":"dragonkin-laboratory";}
        void time(long elapsed){if(lab!=null)lab.start=f.now()-elapsed;else reef.start=f.now()-elapsed;}
        boolean done(){return lab==null?reef.done:lab.done;}
        void forged(){if(lab!=null)lab.died(f,a.player);else reef.died(f,a.player);}
        void kill(){
            if(lab instanceof Native950LaboratoryAstellarn){Native950LaboratoryAstellarn e=(Native950LaboratoryAstellarn)lab;e.phase=true;e.stable=true;e.holeTile=new WorldTile(a.player);}
            if(lab instanceof Native950LaboratoryDragon){Native950LaboratoryDragon e=(Native950LaboratoryDragon)lab;e.phase=3;e.outraged=true;e.spiralUntil=0;f.setInvulnerable(false);}
            if(reef instanceof Native950ShadowReefTaraket){Native950ShadowReefTaraket e=(Native950ShadowReefTaraket)reef;e.crystals=2;e.flying=false;e.finalPhase=true;}
            if(reef instanceof Native950ShadowReefAmbassador){Native950ShadowReefAmbassador e=(Native950ShadowReefAmbassador)reef;e.phase=3;e.beams=false;f.setInvulnerable(false);}
            Native950BossAminishiAcceptance.damage(world,a,f.npc());
            check(f.npc().isDead()&&done(),"Actual boss death "+boss);
        }
    }
    static void clear(int boss){
        TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(Native950FeatureState.stored(a.player).get(Native950AchievementEvents.TAG));
        for(int[] r:Native950AchievementEliteSpeed.RULES[boss]){journal.remove(r[0]<<16);Native950AchievementSources.bit(a.player,r[2],0);}
        Native950FeatureState.put(a.player,Native950AchievementEvents.TAG,Native950AchievementEvents.encode(journal));
    }
    static Attempt fresh(int boss,boolean story){
        Native950BossInstances.leave(a.player);Native950BossInstances.leave(b.player);tick(2);clear(boss);
        boolean lab=boss<3;int index=boss%3;WorldTile outside=lab?Native950BDragonkinLaboratory.EXIT:Native950BTheShadowReef.EXIT;
        a.move(outside);tick(3);int id=lab?111737:5999;
        WorldObject entrance=Native950BossSeamAcceptance.objectAt(id,lab?Native950BDragonkinLaboratory.ENTRANCE:Native950BTheShadowReef.ENTRANCE);
        check(entrance!=null,"Native entry placement");a.object(entrance,1,id);tick(10);Native950BossAminishiAcceptance.reply(a,story?18:13);tick(5);
        Attempt attempt;
        if(lab){
            Native950LaboratoryRun r=((Native950BDragonkinLaboratory)Native950BossRegistry.module("dragonkin-laboratory")).of(a.player);
            check(r!=null&&r.progress.story==story,"Encrypted Laboratory mode choice");r.progress.bosses=(1<<index)-1;
            Native950LaboratoryBoss e=index==0?r.astellarn:index==1?r.verak:r.dragon;
            WorldTile at=index==0?new WorldTile(4959,9133,0):index==1?new WorldTile(5120,9026,0):new WorldTile(4898,9030,0);
            a.move(r.tile(at));tick(2);a.npc(e.f.npc(),2);tick(3);check(e.started,"Encrypted Laboratory attack "+index);
            if(e instanceof Native950LaboratoryAstellarn){Native950LaboratoryAstellarn ast=(Native950LaboratoryAstellarn)e;ast.nextPulsar=ast.nextHole=ast.nextRain=Long.MAX_VALUE;}
            attempt=new Attempt(boss,e,null);
        }else{
            Native950ShadowReefRun r=((Native950BTheShadowReef)Native950BossRegistry.module("the-shadow-reef")).of(a.player);
            check(r!=null&&r.progress.story==story,"Encrypted Reef mode choice");r.progress.bosses=(1<<index)-1;
            Native950ShadowReefBoss e=index==0?r.leviathan:index==1?r.taraket:r.ambassador;
            WorldTile at=index==0?new WorldTile(5474,9115,2):index==1?new WorldTile(5284,9130,1):new WorldTile(5413,9184,1);
            a.move(r.tile(at));tick(2);a.npc(e.f.npc(),2);tick(3);check(e.started,"Encrypted Reef attack "+index);
            if(e instanceof Native950ShadowReefTaraket){Native950ShadowReefTaraket t=(Native950ShadowReefTaraket)e;t.nextRift=t.nextConsume=Long.MAX_VALUE;}
            if(e instanceof Native950ShadowReefAmbassador)((Native950ShadowReefAmbassador)e).firstBeam=Long.MAX_VALUE;
            attempt=new Attempt(boss,null,e);
        }
        world.nativeCombat().cancelAttack(a.player);world.nativeCombat().cancelAttack(b.player);attempt.f.setNextAttack(1000000);return attempt;
    }
    static boolean done(int task){Native950Achievements.refresh(a.player);return Native950Achievements.complete(a.player,task);}
    static void none(int boss,String reason){for(int[] r:Native950AchievementEliteSpeed.RULES[boss])check(!done(r[0]),reason+" "+r[0]);}
    static void run()throws Exception{
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.5));world.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);
        tick(1000);content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());banker=NPC.createNative950Diagnostic(3418,new WorldTile(3215,3255,0));
        a=login("edspeed",1);b=login("speedguest",2);
        for(int boss=0;boss<6;boss++){
            Attempt e=fresh(boss,false);e.forged();none(boss,"Forged living death refused");
            e=fresh(boss,true);e.time(0);e.kill();none(boss,"Story speed refused");
            e=fresh(boss,false);e.battle.setPractice(true);e.time(0);e.kill();none(boss,"Practice speed refused");
            if(boss==0||boss==3){
                e=fresh(boss,false);check(Native950BossInstances.join(b.player,e.key,a.name),"Real late group admission");tick(2);Native950BossInstances.leave(b.player);tick(2);e.time(0);e.kill();none(boss,"Departed spectator cannot restore solo eligibility");
                e=fresh(boss,false);Native950EliteDungeonRecords.record(a.player,e.key,boss%3,boss==0?40945:4555,true,1);none(boss,"Historical best does not grant timed awards");
            }
            for(int[] r:Native950AchievementEliteSpeed.RULES[boss])for(int offset=0;offset>=-1;offset--){
                long elapsed=(r[1]*1000L+599)/600+offset;e=fresh(boss,false);e.time(elapsed);e.kill();
                for(int[] tier:Native950AchievementEliteSpeed.RULES[boss])check(done(tier[0])==(elapsed<(tier[1]*1000L+599)/600),"Real death strict timer "+tier[0]+" at"+elapsed);
                byte[] before=Native950FeatureState.stored(a.player).get(Native950AchievementEvents.TAG);e.forged();check(Arrays.equals(before,Native950FeatureState.stored(a.player).get(Native950AchievementEvents.TAG)),"Duplicate death preserves journal");
            }
        }
        // Dungeon-wide battle identity must not reject a solo owner who relogs BETWEEN bosses.
        Attempt first=fresh(0,false);first.time(0);first.kill();Native950LaboratoryRun continued=first.lab.run;clear(1);
        Native950BossInstances.leave(a.player);world.releaseForTest(a.session);a.released=true;a=login("edspeed",1);
        a.move(Native950BDragonkinLaboratory.EXIT);tick(3);a.object(Native950BossSeamAcceptance.objectAt(111737,Native950BDragonkinLaboratory.ENTRANCE),1,111737);tick(10);Native950BossAminishiAcceptance.reply(a,8);tick(5);
        check(((Native950BDragonkinLaboratory)Native950BossRegistry.module("dragonkin-laboratory")).of(a.player)==continued&&!continued.progress.group,"Encrypted Continue rejoins the original solo dungeon after relog");
        a.move(continued.tile(new WorldTile(5120,9026,0)));tick(2);a.npc(continued.verak.f.npc(),2);tick(3);world.nativeCombat().cancelAttack(a.player);continued.verak.f.setNextAttack(1000000);
        Attempt second=new Attempt(1,continued.verak,null);second.time(0);second.kill();for(int[] r:Native950AchievementEliteSpeed.RULES[1])check(done(r[0]),"Solo speed remains earnable after between-boss relog "+r[0]);
        for(int[][] rules:Native950AchievementEliteSpeed.RULES)for(int[] r:rules)check(done(r[0]),"All16 earned through actual death callbacks "+r[0]);
        Native950BossInstances.leave(a.player);world.releaseForTest(a.session);a.released=true;a=login("edspeed",1);
        for(int[][] rules:Native950AchievementEliteSpeed.RULES)for(int[] r:rules)check(done(r[0]),"Full save and new session restores "+r[0]);
        check(Native950BossHooks.failures().isEmpty(),"No callback failures "+Native950BossHooks.failures());
        for(Native950BossSeamAcceptance.Client c:Arrays.asList(a,b)){Native950BossInstances.leave(c.player);world.releaseForTest(c.session);c.released=true;}
    }
    public static void main(String[]args){try{
        System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        world=Native950World.getInstance();world.manualTicksForTest(true);saves=new Native950SaveStore(Files.createTempDirectory("950-ed-speed-"));world.execute(()->{run();return null;}).get(900,TimeUnit.SECONDS);
        System.out.println("PASS Native950AchievementEliteSpeedAcceptance: "+checks+" checks, all16 real boss speed awards");System.exit(0);
    }catch(Throwable t){t.printStackTrace();System.exit(1);}}
}
