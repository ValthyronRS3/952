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
import static com.rs.game.player.client.Native950AchievementLaboratoryAcceptance.*;

/** Real encounter events and encrypted entry/prayer inputs. Earlier progression, levels and phase endpoints are fixtures. */
public final class Native950AchievementLaboratoryMasteryAcceptance {
    static final int[][] IDS={{3888,3889},{3892,3893,3894},{3899,3900}};
    static void clearMastery(Player p){
        TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG));
        for(int[] tasks:IDS)for(int id:tasks){journal.remove(id<<16);Native950AchievementSources.value(p,id,0,0);}
        Native950FeatureState.put(p,Native950AchievementEvents.TAG,Native950AchievementEvents.encode(journal));
        p.getPrayer().closeAllPrayers();p.getPrayer().setPrayerBook(false);p.setPrayerDelay(-1);
    }
    static Native950LaboratoryBoss start(int index,boolean story,boolean group){
        for(Native950BossSeamAcceptance.Client c:cs){Native950BossInstances.leave(c.player);clean(c.player);clearMastery(c.player);}tick(2);
        cs[0].move(module.EXIT);tick(3);WorldObject entrance=Native950BossSeamAcceptance.objectAt(111737,module.ENTRANCE);
        check(entrance!=null,"Authored Laboratory entrance");cs[0].object(entrance,1,111737);tick(10);Native950BossAminishiAcceptance.reply(cs[0],story?18:13);tick(5);
        Native950LaboratoryRun r=module.of(cs[0].player);check(r!=null&&r.progress.story==story,"Encrypted entry selects Story="+story);
        if(group)for(int i=1;i<cs.length;i++)check(Native950BossInstances.join(cs[i].player,module.KEY,cs[0].name),"Actual group admission "+i);
        r.progress.bosses=(1<<index)-1;Native950LaboratoryBoss e=index==0?r.astellarn:index==1?r.verak:r.dragon;
        WorldTile[] at=index==0?new WorldTile[]{new WorldTile(4959,9133,0),new WorldTile(4961,9133,0),new WorldTile(4980,9150,0)}:index==1?new WorldTile[]{new WorldTile(5120,9026,0),new WorldTile(5115,9030,0),new WorldTile(5130,9038,0)}:new WorldTile[]{new WorldTile(4898,9030,0),new WorldTile(4900,9020,0),new WorldTile(4930,9045,0)};
        for(int i=0;i<(group?cs.length:1);i++)cs[i].move(r.tile(at[i]));tick(1);cs[0].npc(e.f.npc(),2);tick(2);halt(e);check(e.started&&!e.done,"Encrypted Attack starts boss "+index);
        if(group)world.nativeCombat().abilityHit(cs[1].player,e.f.npc(),100,false);
        return e;
    }
    static void awards(int player,int index,boolean... expected){for(int i=0;i<IDS[index].length;i++)check(done(cs[player].player,IDS[index][i])==expected[i],"Member"+player+" task"+IDS[index][i]+"="+expected[i]);}
    static void astellarnMastery()throws Exception{
        Native950LaboratoryAstellarn a=(Native950LaboratoryAstellarn)start(0,false,true);a.pulsar();a.pulsar();kill(a);awards(0,0,true,true);awards(1,0,true,true);awards(2,0,false,false);roundtrip(cs[0].player,3888,3889);
        a=(Native950LaboratoryAstellarn)start(0,false,true);a.placeHole(a.clearNear(a.run.tile(new WorldTile(4970,9140,0)),1));NPC star=a.star(cs[1].player);star.setNextWorldTile(a.holeTile);tick(1);check(a.stable,"Actual owned neutron star stabilises wyrmhole");kill(a);awards(0,0,false,true);awards(1,0,false,true);
        a=(Native950LaboratoryAstellarn)start(0,false,true);a.pulsar();NPC pulsar=a.pulsars.keySet().iterator().next();Native950BossAminishiAcceptance.damage(world,cs[2],pulsar);check(pulsar.isDead(),"Spectator actually kills owned pulsar");kill(a);awards(0,0,true,false);awards(1,0,true,false);awards(2,0,false,false);
        a=(Native950LaboratoryAstellarn)start(0,false,false);a.pulsar();pulsar=a.pulsars.keySet().iterator().next();Native950BossFight pf=a.run.battle.fight(pulsar);pf.encounter().died(pf,cs[0].player);a.pulsars.put(pulsar,a.f.now());tick(1);check(!a.pulsars.containsKey(pulsar)&&!pulsar.isDead(),"Actual expiry removes live pulsar");kill(a);awards(0,0,true,true);
        a=(Native950LaboratoryAstellarn)start(0,false,false);a.pulsar();pulsar=a.pulsars.keySet().iterator().next();Native950BossAminishiAcceptance.damage(world,cs[0],pulsar);a.resetFight();a.begin(cs[0].player);halt(a);kill(a);awards(0,0,true,true);
    }
    static void prayer(int player,boolean curses,int style){
        Player p=cs[player].player;p.getPrayer().closeAllPrayers();p.getPrayer().setPrayerBook(curses);p.getPrayer().setPrayerpoints(990);p.setPrayerDelay(-1);
        int engine=13-style,row=-1;for(int i=0;i<60;i++)if(Native950PrayerSlots.engineIndex(curses,i)==engine){row=i;break;}
        check(row>=0,"Cache protection prayer row found");cs[player].button(1458,40,1,row,-1);tick(2);check(Native950CombatPrayer.protecting(p,style),"Encrypted "+(curses?"Deflect":"Protect")+" prayer active: "+cs[player].messages());
    }
    static void spires(Native950LaboratoryVerak v){v.spires();tick(3);for(NPC n:new ArrayList<>(v.spires))Native950BossAminishiAcceptance.damage(world,cs[0],n);tick(1);halt(v);check(v.spires.isEmpty(),"Real spire actors destroyed after impact");}
    static void verakMastery()throws Exception{
        Native950LaboratoryVerak v=(Native950LaboratoryVerak)start(1,false,false);kill(v);awards(0,1,true,true,false);
        v=(Native950LaboratoryVerak)start(1,false,true);v.dive(cs[0].player);tick(7);kill(v);awards(0,1,false,true,false);awards(1,1,true,true,false);awards(2,1,false,false,false);roundtrip(cs[1].player,3892,3893);
        v=(Native950LaboratoryVerak)start(1,false,false);v.dive(cs[0].player);tick(4);cs[0].move(v.clearNear(cs[0].player.transform(4,4,0),1));tick(3);kill(v);awards(0,1,true,true,false);
        v=(Native950LaboratoryVerak)start(1,false,false);Native950DefensiveAcceptance.ready(cs[0].player);Native950DefensiveAcceptance.cast(cs[0],"barricade");v.dive(cs[0].player);tick(7);kill(v);awards(0,1,false,true,false);
        v=(Native950LaboratoryVerak)start(1,false,true);v.vortex(cs[0].player);v.vortexStarts=v.f.now();if((v.f.now()+1)%2==0)tick(1);cs[0].move(v.vortex);tick(1);kill(v);awards(0,1,true,false,false);awards(1,1,true,true,false);
        v=(Native950LaboratoryVerak)start(1,false,false);Native950DefensiveAcceptance.ready(cs[0].player);Native950DefensiveAcceptance.cast(cs[0],"barricade");v.vortex(cs[0].player);v.vortexStarts=v.f.now();if((v.f.now()+1)%2==0)tick(1);cs[0].move(v.vortex);tick(1);kill(v);awards(0,1,true,false,false);
        v=(Native950LaboratoryVerak)start(1,false,false);v.spires();prayer(0,false,0);tick(2);for(NPC n:new ArrayList<>(v.spires))Native950BossAminishiAcceptance.damage(world,cs[0],n);tick(1);halt(v);kill(v);awards(0,1,true,true,true);roundtrip(cs[0].player,3894);
        v=(Native950LaboratoryVerak)start(1,false,false);prayer(0,true,0);spires(v);spires(v);kill(v);awards(0,1,true,true,true);
        v=(Native950LaboratoryVerak)start(1,false,false);prayer(0,false,0);v.spires();prayer(0,false,1);tick(2);for(NPC n:new ArrayList<>(v.spires))Native950BossAminishiAcceptance.damage(world,cs[0],n);tick(1);halt(v);kill(v);awards(0,1,true,true,false);
        v=(Native950LaboratoryVerak)start(1,false,false);spires(v);prayer(0,false,0);spires(v);kill(v);awards(0,1,true,true,false);
        v=(Native950LaboratoryVerak)start(1,false,true);prayer(0,false,0);spires(v);kill(v);awards(0,1,true,true,true);awards(1,1,true,true,false);
    }
    static void dragonMastery()throws Exception{
        Native950LaboratoryDragon d=(Native950LaboratoryDragon)start(2,false,true);d.shards();for(Native950BossSeamAcceptance.Client c:cs)c.move(d.clearNear(c.player.transform(2,2,0),1));tick(4);kill(d);awards(0,2,true,true);awards(1,2,true,true);awards(2,2,false,false);roundtrip(cs[0].player,3899,3900);
        d=(Native950LaboratoryDragon)start(2,false,true);WorldTile at=new WorldTile(cs[2].player);d.line(at.transform(-1,0,0),at);tick(1);kill(d);awards(0,2,false,true);awards(1,2,false,true);
        d=(Native950LaboratoryDragon)start(2,false,false);Native950DefensiveAcceptance.ready(cs[0].player);Native950DefensiveAcceptance.cast(cs[0],"barricade");at=new WorldTile(cs[0].player);d.line(at.transform(-1,0,0),at);tick(1);kill(d);awards(0,2,false,true);
        d=(Native950LaboratoryDragon)start(2,false,false);at=new WorldTile(cs[0].player);d.shadowline(at.transform(-1,0,0),at);tick(1);kill(d);awards(0,2,true,true);
        d=(Native950LaboratoryDragon)start(2,false,true);d.shards();cs[0].move(d.clearNear(cs[0].player.transform(2,2,0),1));cs[1].move(d.clearNear(cs[1].player.transform(2,2,0),1));tick(4);kill(d);awards(0,2,true,false);awards(1,2,true,false);
        d=(Native950LaboratoryDragon)start(2,false,false);Native950DefensiveAcceptance.ready(cs[0].player);Native950DefensiveAcceptance.cast(cs[0],"barricade");d.shards();tick(4);kill(d);awards(0,2,true,false);
    }
    static void reflectedFinalHits(){
        for(int mode=0;mode<3;mode++){
            Native950LaboratoryVerak v=(Native950LaboratoryVerak)start(1,false,false);
            if(mode==0)prayer(0,true,2);
            else if(mode==1)Native950LunarCombat.armVengeance(cs[0].player);
            else{Native950DefensiveAcceptance.ready(cs[0].player);Native950DefensiveAcceptance.cast(cs[0],"reflect");check(Native950DefensiveAbilities.effectRemaining(cs[0].player,7)>0,"Real Reflect ability active before dive");}
            v.f.npc().setHitpoints(1);v.dive(cs[0].player);tick(7);
            check(v.done&&v.f.npc().isDead(),"Actual retaliatory dive kill mode"+mode);awards(0,1,false,true,false);
            Native950LaboratoryDragon d=(Native950LaboratoryDragon)start(2,false,false);d.phase=3;d.outraged=true;
            if(mode==0)prayer(0,true,0);
            else if(mode==1)Native950LunarCombat.armVengeance(cs[0].player);
            else{Native950DefensiveAcceptance.ready(cs[0].player);Native950DefensiveAcceptance.cast(cs[0],"reflect");check(Native950DefensiveAbilities.effectRemaining(cs[0].player,7)>0,"Real Reflect ability active before shards");}
            d.f.npc().setHitpoints(1);d.shards();tick(4);check(d.done&&d.f.npc().isDead(),"Actual retaliatory shards kill mode"+mode);awards(0,2,true,false);
        }
        Native950LaboratoryVerak v=(Native950LaboratoryVerak)start(1,false,false);prayer(0,false,0);spires(v);
        cs[0].player.getPrayer().closeAllPrayers();Native950LunarCombat.armVengeance(cs[0].player);v.spires();
        for(NPC n:new ArrayList<>(v.spires))Native950BossAminishiAcceptance.damage(world,cs[0],n);tick(1);halt(v);v.f.npc().setHitpoints(1);tick(2);
        check(v.done&&v.f.npc().isDead(),"Vengeance on final unprotected spire kills Verak");awards(0,1,true,true,false);
    }
    static void interruptedReceipts(){
        for(boolean caught:new boolean[]{false,true}){
            Native950LaboratoryBoss e=start(1,false,false);IllegalStateException expected=new IllegalStateException("test interrupted impact receipt");
            java.util.function.Supplier<Void> body=()->{Native950BossAminishiAcceptance.damage(world,cs[0],e.f.npc());check(e.f.npc().isDead()&&!e.done,"Actual boss death waits for the pending receipt");throw expected;};
            try{Native950AchievementImpact.resolve(e.f,()->{
                if(!caught)return body.get();
                try{Native950AchievementImpact.resolve(e.f,body);}catch(IllegalStateException failure){check(failure==expected,"Nested scope preserves original receipt failure");}
                check(!e.done,"Caught inner failure still waits for outer receipt");return null;
            });check(caught,"Uncaught receipt must propagate");}
            catch(IllegalStateException failure){check(!caught&&failure==expected,"Original receipt exception preserved during death cleanup");}
            check(e.done&&(e.run.progress.bosses&2)!=0,"Interrupted receipt still commits actual boss death and cleanup");awards(0,1,false,false,false);
            check(!Native950AchievementImpact.failed(e.f),"Failed receipt state released after cleanup");
        }
        Native950LaboratoryBoss next=start(1,false,false);kill(next);awards(0,1,true,true,false);
    }
    static void guards()throws Exception{
        for(int i=0;i<3;i++){
            Native950LaboratoryBoss e=start(i,true,false);if(i==1){prayer(0,false,0);spires((Native950LaboratoryVerak)e);}kill(e);for(int id:IDS[i])check(!done(cs[0].player,id),"Story refuses mastery "+id);
            e=start(i,false,false);e.run.battle.setPractice(true);if(i==1){prayer(0,false,0);spires((Native950LaboratoryVerak)e);}kill(e);for(int id:IDS[i])check(!done(cs[0].player,id),"Practice refuses mastery "+id);
            e=start(i,false,false);e.died(e.f,cs[0].player);for(int id:IDS[i])check(!done(cs[0].player,id),"Living forged callback refuses mastery "+id);
        }
        Native950LaboratoryBoss e=start(0,false,true);WorldTile back=new WorldTile(cs[0].player);cs[0].move(e.run.tile(new WorldTile(4950,9124,0)));tick(2);cs[0].move(back);tick(2);halt(e);kill(e);awards(0,0,false,false);awards(1,0,true,true);
        e=start(0,false,false);kill(e);byte[] before=Native950FeatureState.stored(cs[0].player).get(Native950AchievementEvents.TAG);e.died(e.f,cs[0].player);check(Arrays.equals(before,Native950FeatureState.stored(cs[0].player).get(Native950AchievementEvents.TAG)),"Duplicate death leaves durable journal unchanged");
    }
    static void run(Native950World w,Native950SaveStore store)throws Exception{
        world=w;module=(Native950BDragonkinLaboratory)Native950BossRegistry.module("dragonkin-laboratory");Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC banker=NPC.createNative950Diagnostic(394,new WorldTile(3217,3257,0));w.addAuthoredNpc(banker,null,0);
        cs=new Native950BossSeamAcceptance.Client[3];for(int i=0;i<3;i++){cs[i]=new Native950BossSeamAcceptance.Client(w,"labmast"+i,i+1,new int[]{77+i,3,8,5},module.EXIT,content,store,banker);Native950BossAminishiAcceptance.prepare(cs[i].player);for(int s=0;s<25;s++)Native950KingBlackDragonAcceptance.level(cs[i].player,s,99);cs[i].player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1277));cs[i].player.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));cs[i].player.getCombatDefinitions().setAutoRetaliate(false);}
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.5));w.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);tick(2);
        for(int[] ids:IDS)for(int id:ids){Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(id).completion.get(0);check(c.kind==Native950AchievementDefinitions.Kind.VARBIT&&c.target==1,"Cache single completion bit "+id);}
        astellarnMastery();verakMastery();dragonMastery();reflectedFinalHits();interruptedReceipts();guards();
        Native950BossSeamAcceptance.Client old=cs[0];Native950BossInstances.leave(old.player);w.releaseForTest(old.session);old.released=true;cs[0]=new Native950BossSeamAcceptance.Client(w,old.name,old.index,new int[]{88,3,8,5},module.EXIT,content,store,banker);awards(0,0,true,true);
        check(Native950BossHooks.failures().isEmpty(),"Clean callback ledger");for(Native950BossSeamAcceptance.Client c:cs){c.healthy("Laboratory mastery");Native950BossInstances.leave(c.player);w.releaseForTest(c.session);c.released=true;}Native950BossRandom.overrideForTests(null);
    }
    public static void main(String[] args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World w=Native950World.getInstance();w.manualTicksForTest(true);Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-ach-lab-mastery-"));w.execute(()->{run(w,store);return null;}).get(900,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementLaboratoryMasteryAcceptance "+checks+" checks");System.exit(0);}catch(Throwable t){System.out.println("FAIL after "+checks);t.printStackTrace();System.exit(1);}}
}
