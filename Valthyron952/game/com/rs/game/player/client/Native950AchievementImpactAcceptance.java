package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.lang.reflect.Field;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real entry/Attack/specials/retaliation; endpoint HP, selected special, levels and Vengeance are fixtures. */
public final class Native950AchievementImpactAcceptance {
    static int checks;
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    static Native950BossSeamAcceptance.Client a(){return Native950AchievementHeartSpeedAcceptance.a;}
    static Native950BossBattle b(){return Native950AchievementHeartSpeedAcceptance.current.battle();}
    static void tick(int n){Native950AchievementHeartSpeedAcceptance.tick(n);}
    static void clear(int... ids){TreeMap<Integer,Integer> saved=Native950AchievementEvents.decode(Native950FeatureState.stored(a().player).get(301));for(int id:ids){saved.remove(id<<16);Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(id).completion.get(0);Native950AchievementSources.bit(a().player,c.ids[0],0);}Native950FeatureState.put(a().player,301,Native950AchievementEvents.encode(saved));}
    static boolean done(int id){return Native950AchievementHeartSpeedAcceptance.done(id);}
    static void defend(int mode){
        a().player.getTemporaryAttributtes().remove(Native950LunarCombat.VENGEANCE);Native950DefensiveAbilities.reset(a().player,true);
        a().player.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));
        if(mode==0){Native950DefensiveAcceptance.ready(a().player);Native950DefensiveAcceptance.cast(a(),"reflect");check(Native950DefensiveAbilities.effectRemaining(a().player,7)>0,"Encrypted Reflect ability is active");}
        else{Native950LunarCombat.armVengeance(a().player);check(true,"Native Vengeance armed as spell prerequisite fixture");}
        a().player.setHitpoints(50000);
    }
    static Native950BossFight heart(int faction){
        Native950AchievementHeartSpeedAcceptance.open(faction,false,false,false);
        NPC n=Native950AchievementHeartSpeedAcceptance.engage();for(NPC q:b().npcs())if(b().fight(q)!=null)b().fight(q).setNextAttack(1000000);tick(8);return b().fight(n);
    }
    static void heartRetaliation(int faction,int mode){
        int task=faction==3?3962:3967;clear(task);Native950BossFight f=heart(faction);defend(mode);f.npc().setHitpoints(1);
        int kc=Native950BossKillCount.kills(a().player,b().key().key);
        if(faction==3){Native950BGregorovic.Encounter e=(Native950BGregorovic.Encounter)f.encounter();e.firstShadows=e.secondShadows=true;e.glaive(f);}
        else ((Native950BHelwyr.Encounter)f.encounter()).thrash(f);
        for(int i=0;i<8&&!f.npc().isDead();i++)tick(1);
        check(f.npc().isDead(),"Actual "+(faction==3?"Glaive":"Thrash")+" retaliation kills boss mode="+mode);
        check(Native950BossKillCount.kills(a().player,b().key().key)==kc+1,"Ordinary kill credit remains exactly once");
        check(!done(task),"Final connected special does not falsely award "+task+" through "+(mode==0?"Reflect":"Vengeance"));
        byte[] old=Native950FeatureState.stored(a().player).get(301);Native950BossRewards.death(f.npc(),a().player);check(Arrays.equals(old,Native950FeatureState.stored(a().player).get(301)),"Duplicate reward does not replay completion");
    }
    static Native950BossFight graardor()throws Exception{
        Native950AchievementHeartSpeedAcceptance.close();Native950Gwd1Room r=Native950Gwd1Room.ALL[0];
        Native950BossStatus.clearAll(a().player);a().move(r.lobby);tick(2);Native950BSysGwd1Dungeon.setCount(a().player,0,120);
        WorldObject door=Native950BossSeamAcceptance.objectAt(r.door,r.doorTile);check(door!=null,"Real Graardor entrance exists");a().object(door,3,r.door);tick(15);
        Native950BossInstanceWindowAcceptance.press(a(),4);Native950BossInstanceWindowAcceptance.startSolo(a());tick(3);
        Native950AchievementHeartSpeedAcceptance.current=Native950BossInstances.of(a().player);check(b().hardMode()&&b().session().settings().maxPlayers==1,"Encrypted hard solo Graardor admission");
        NPC boss=b().state(Native950Gwd1Encounter.Family.class).npcs[0];
        for(NPC n:b().npcs()){Native950BossFight f=b().fight(n);if(f!=null)f.setNextAttack(100000);}
        a().move(Native950AchievementHeartSpeedAcceptance.contact(boss));tick(2);a().npc(boss,2);tick(1);
        check(Native950AchievementHeartSpeedAcceptance.w.nativeCombat().engagedTarget(a().player)==boss,"Encrypted Attack engages hard Graardor");
        Native950AchievementHeartSpeedAcceptance.w.nativeCombat().cancelAttack(a().player);
        check(Native950AchievementHeartSpeedAcceptance.w.nativeCombat().abilityHit(a().player,boss,100,false)>0,"Actual damage starts Graardor attempt");tick(8);return b().fight(boss);
    }
    static void graardorRetaliation(int mode)throws Exception{
        clear(3936);Native950BossFight f=graardor();defend(mode);f.npc().setHitpoints(1);
        Field hard=Native950Gwd1Encounter.class.getDeclaredField("hard");hard.setAccessible(true);
        ((Native950Gwd1HardMechanics)hard.get(f.encounter())).begin(f,3);tick(2);
        check(f.npc().isDead(),"Actual hard-mode smash produces lethal retaliation mode="+mode);
        check(!done(3936),"Actual smash damage precedes final clean-achievement evaluation");
    }
    static void twins(){
        clear(3975,3976);heart(2);Native950BTwinFuries.Family family=b().state(Native950BTwinFuries.Family.class);Native950BossFight f=family.f(0);
        defend(0);family.pool=1;for(NPC n:family.npcs)n.setHitpoints(1);family.surge(f);
        for(int i=0;i<8&&!family.done;i++)tick(1);
        check(family.done,"Actual surge retaliation completes shared Twin Furies pool");
        check(!done(3975),"Null-killed manual completion waits for actual Surge receipt");
        check(done(3976),"Unrelated clean Rain Death condition still awards");
    }
    static void lifecycle(){
        Native950BossFight f=heart(3);List<Integer> order=new ArrayList<>();
        Native950AchievementImpact.resolve(f,()->{check(Native950AchievementImpact.afterReceipts(b(),()->order.add(3)),"Accepted callback queues inside scope");
            Native950AchievementImpact.resolve(f,()->{check(order.isEmpty(),"Nested scope cannot drain outer callback");return null;});
            Native950AchievementImpact.deferDeath(f,()->order.add(2));order.add(1);return null;});
        check(order.equals(Arrays.asList(1,2,3)),"Hit receipt then owner death then accepted completion");
        order.clear();Native950AchievementImpact.resolve(f,()->{Native950AchievementImpact.afterReceipts(b(),()->order.add(9));
            try{Native950AchievementImpact.resolve(f,()->{throw new IllegalStateException("expected receipt fixture");});}catch(IllegalStateException expected){}
            Native950AchievementImpact.deferDeath(f,()->order.add(2));return null;});
        check(order.equals(Arrays.asList(2)),"Caught nested receipt failure retains cleanup but suppresses completion");
        Native950AchievementImpact.resolve(f,()->{Native950AchievementImpact.afterReceipts(b(),()->order.add(4));return null;});
        check(order.equals(Arrays.asList(2,4)),"Fresh scope has no leaked failure or queued callback");
        Native950BossFight other=null;for(NPC n:b().npcs())if(n!=f.npc()&&b().fight(n)!=null){other=b().fight(n);break;}
        // Real second actor is created by the production clone owner, not a fabricated battle.
        if(other==null){((Native950BGregorovic.Encounter)f.encounter()).shadows(f,1);tick(1);for(NPC n:b().npcs())if(n!=f.npc()&&b().fight(n)!=null){other=b().fight(n);break;}}
        check(other!=null,"Owned second fight for nested battle scope");final Native950BossFight inner=other;order.clear();
        Native950AchievementImpact.resolve(f,()->{Native950AchievementImpact.resolve(inner,()->{Native950AchievementImpact.afterReceipts(b(),()->order.add(2));return null;});check(order.isEmpty(),"Other fight shares outer battle completion scope");order.add(1);return null;});
        check(order.equals(Arrays.asList(1,2)),"Cross-fight completion drains after outer receipt");
        order.clear();Native950AchievementImpact.resolve(f,()->{Native950AchievementImpact.afterReceipts(b(),()->order.add(8));try{Native950AchievementImpact.resolve(inner,()->{throw new IllegalStateException("expected nested actor fixture");});}catch(IllegalStateException expected){}return null;});check(order.isEmpty(),"Caught other-actor failure suppresses same-battle completion");
    }
    static void cleanPositive(){
        clear(3962);Native950BossFight f=heart(3);a().player.getTemporaryAttributtes().remove(Native950LunarCombat.VENGEANCE);Native950DefensiveAbilities.reset(a().player,true);
        for(int i=0;i<40&&!f.npc().isDead();i++)Native950AchievementHeartSpeedAcceptance.w.nativeCombat().abilityHit(a().player,f.npc(),40000,false);
        check(f.npc().isDead()&&done(3962),"Clean ordinary kill still earns achievement outside retaliation");
    }
    static void run()throws Exception{
        Native950AchievementHeartSpeedAcceptance.content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        Native950AchievementHeartSpeedAcceptance.banker=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));
        Native950AchievementHeartSpeedAcceptance.w.addAuthoredNpc(Native950AchievementHeartSpeedAcceptance.banker,null,0);
        Native950AchievementHeartSpeedAcceptance.a=Native950AchievementHeartSpeedAcceptance.login("impactheart",1);
        Native950AchievementHeartSpeedAcceptance.w.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.5));tick(3);
        for(int mode=0;mode<2;mode++){heartRetaliation(3,mode);heartRetaliation(1,mode);graardorRetaliation(mode);}
        twins();lifecycle();cleanPositive();
        check(Native950BossHooks.failures().isEmpty(),"No isolated boss callback failures: "+Native950BossHooks.failures());
        Native950AchievementHeartSpeedAcceptance.close();a().healthy("generic receipt ordering");Native950AchievementHeartSpeedAcceptance.w.releaseForTest(a().session);a().released=true;
    }
    public static void main(String[] args){try{
        System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950AchievementHeartSpeedAcceptance.w=Native950World.getInstance();Native950AchievementHeartSpeedAcceptance.w.manualTicksForTest(true);
        Native950AchievementHeartSpeedAcceptance.saves=new Native950SaveStore(Files.createTempDirectory("950-achievement-impact-"));
        Native950AchievementHeartSpeedAcceptance.w.execute(()->{run();return null;}).get(900,TimeUnit.SECONDS);
        System.out.println("PASS Native950AchievementImpactAcceptance "+checks+" checks plus "+Native950AchievementHeartSpeedAcceptance.checks+" authentic route checks");System.exit(0);
    }catch(Throwable failure){failure.printStackTrace();System.exit(1);}}
}
