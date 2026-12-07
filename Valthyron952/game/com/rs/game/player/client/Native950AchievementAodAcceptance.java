package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Encrypted entry/actor targeting, committed combat, scheduled mechanics, and full character relogs. */
public final class Native950AchievementAodAcceptance {
    static Native950World world;static Native950Content content;static Native950SaveStore saves;static NPC banker;
    static Native950BNexAngelOfDeath module;static Native950BossSeamAcceptance.Client a;
    static final List<Native950BossSeamAcceptance.Client> clients=new ArrayList<>();static int checks;
    static final int[] IDS={1374,3751,3752,3753,3754,3755,3756,3757,3758,3759,3760,3761,3762,3763,3764,3765,3766,3767,3768,3769,3770,3771};
    static void check(boolean b,String message){checks++;if(!b)throw new AssertionError(message);}
    static void tick(int n){for(int i=0;i<n;i++){for(Native950BossSeamAcceptance.Client c:clients)if(!c.released&&!c.player.isDead())c.player.setHitpoints(50000);Native950BossSeamAcceptance.tick(1);}}
    static Native950BossSeamAcceptance.Client login(String name,int index)throws Exception{
        Native950BossSeamAcceptance.Client c=new Native950BossSeamAcceptance.Client(world,name,index,new int[]{101+index,71,59,37},module.EXIT,content,saves,banker);
        Native950NexAcceptance.equip(c.player);if(!c.player.getInventory().containsItem(20120,1))c.give(20120,1);clients.add(c);return c;
    }
    static void clear(Player p){TreeMap<Integer,Integer> j=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301));
        for(int id:IDS){Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(id);
            for(int i=0;i<d.completion.size();i++){j.remove(id<<16|i);Native950AchievementDefinitions.Condition c=d.completion.get(i);if(c.kind==Native950AchievementDefinitions.Kind.VARBIT)for(int bit:c.ids)Native950AchievementSources.bit(p,bit,0);}}
        Native950FeatureState.put(p,301,Native950AchievementEvents.encode(j));
    }
    static boolean done(Player p,int id){Native950Achievements.refresh(p);return Native950Achievements.complete(p,id);}
    static void expect(int id,boolean expected,String why){check(done(a.player,id)==expected,why+" task="+id+" expected="+expected);}
    static Native950AodRun start(int size,boolean practice)throws Exception{
        for(Native950BossSeamAcceptance.Client c:clients)if(!c.released)Native950BossInstances.leave(c.player);tick(3);
        clear(a.player);a.move(module.EXIT);tick(2);
        WorldObject door=Native950BossSeamAcceptance.objectAt(100801,new WorldTile(2904,5198,0));check(door!=null,"Cache Hidden Door");
        a.object(door,1,100801);tick(4);Native950BossInstanceWindowAcceptance.awaitWindow(a);if(practice)Native950BossInstanceWindowAcceptance.press(a,109);Native950BossInstanceWindowAcceptance.startOpen(a);tick(4);
        Native950AodRun run=module.of(a.player);check(run!=null&&run.battle.practice()==practice,"Encrypted mode entry");
        for(int i=1;i<size;i++){Native950BossSeamAcceptance.Client c=i<clients.size()?clients.get(i):login("aodmaster"+i,i+1);clear(c.player);c.move(module.EXIT);
            check(Native950BossInstances.join(c.player,module.key(),a.name),"Actual party admission "+i);}
        tick(3);a.move(run.tile(2848,1823));tick(2);a.npc(run.energy,1);tick(3);Native950NexAcceptance.reply(a,8);tick(8);
        check(run.started&&run.startCount==size&&run.nex!=null,"Actual energy starts fixed participant cohort");Native950AodAcceptance.freeze(run);
        for(int i=0;i<size;i++)target(clients.get(i),run.nex.npc,100);
        return run;
    }
    static void target(Native950BossSeamAcceptance.Client c,NPC n,int damage){
        Native950BossFight f=Native950BossCombat.fight(n);WorldTile place=null;
        for(int dx=-1;dx<=n.getSize();dx++)for(int dy=-1;dy<=n.getSize();dy++){
            WorldTile t=new WorldTile(n.getX()+dx,n.getY()+dy,n.getPlane());if(Native950BossAreas.floorFree(t,1)&&f.battle().arena().contains(t))place=t;}
        check(place!=null,"Real actor approach "+n.getId());c.move(place);tick(2);c.npc(n,2);tick(2);world.nativeCombat().cancelAttack(c.player);
        int actual=world.nativeCombat().abilityHit(c.player,n,damage,false);
        if(actual==0)System.out.println("Zero ability receipt id="+n.getId()+" hp="+n.getHitpoints()+" player="+c.player+" npc="+n+" dead="+c.player.isDead()+" status="+Native950BossStatus.attackRefusal(c.player));
        check(actual>=0,"Accepted combat target "+n.getId());
    }
    static void damage(NPC n,int amount){check(world.nativeCombat().abilityHit(a.player,n,amount,false)>0,"Positive real damage "+n.getId());}
    static void weakMages(Native950AodRun r,boolean strong){
        r.nex.npc.setHitpoints(210000);target(a,r.nex.npc,10);tick(18);Native950AodAcceptance.freeze(r);
        check(r.nex.phase==1,"Actual phase one gate");
        if(strong){tick(55);Native950AodAcceptance.freeze(r);}else{
            List<NPC> ns=new ArrayList<>(r.battle.npcs());for(NPC n:ns)if(n.getId()>=24005&&n.getId()<=24008){n.setHitpoints(1);target(a,n,100);tick(3);Native950AodAcceptance.freeze(r);}}
        check(r.mages.size()==4,"Four real emerged Praesul");r.nex.busy=0;r.nex.npc.setHitpoints(180000);target(a,r.nex.npc,10);Native950AodAcceptance.freeze(r);check(r.nex.phase==2,"Actual phase two gate");
    }
    static void mages(Native950AodRun r,boolean late){
        if(late){r.nex.npc.setHitpoints(60001);target(a,r.nex.npc,100);check(r.nex.fight().lifePoints()==600000,"Real damage reaches 600,000 LP gate");}
        for(Native950AodActors.Praesul m:r.mages){m.npc.setHitpoints(1);target(a,m.npc,100);check(m.dead,"Owned mage death "+m.ordinal);Native950AodAcceptance.freeze(r);}
        r.nex.npc.setHitpoints(60000);target(a,r.nex.npc,10);check(r.nex.phase==3,"Real final phase transition");Native950AodAcceptance.freeze(r);
    }
    static void pillars(Native950AodRun r,boolean slow){
        // Aim first through a real actor click, then accepted ability impacts test the exact same-tick boundary.
        for(int ordinal:r.order){Native950AodActors.Crystal c=r.crystals[ordinal];
            c.npc.setHitpoints(1);target(a,c.npc,100);check(c.dead,"Owned pillar death "+ordinal);
            if(slow&&r.crystalIndex==1)tick(26);Native950AodAcceptance.freeze(r);}
        check(r.crystalIndex==4,"All four authentic pillar receipts");
    }
    static void bomb(Native950AodRun r,boolean outside){
        for(Native950BossSeamAcceptance.Client c:clients)if(r.entrants.contains(c.player))c.move(r.tile(2848,1824));
        for(int i=0;i<38;i++){if(outside&&i==20)for(Native950BossSeamAcceptance.Client c:clients)if(r.entrants.contains(c.player))c.move(r.tile(2835,1810));r.markAt=Long.MAX_VALUE;tick(1);}
        check(!r.hazards.isEmpty(),"Real scheduled elemental bomb");
    }
    static void finish(Native950AodRun r,long ticks){
        r.markAt=Long.MAX_VALUE;r.nex.npc.setHitpoints(100);target(a,r.nex.npc,1);
        r.battle.restartClock();r.battle.resumeClock(ticks);r.nex.npc.setHitpoints(1);damage(r.nex.npc,100);
        check(r.finished&&r.nex.npc.isDead(),"Actual final boss death");
        byte[] saved=Native950FeatureState.stored(a.player).get(301);r.nex.died(r.nex.fight(),a.player);
        check(Arrays.equals(saved,Native950FeatureState.stored(a.player).get(301)),"Duplicate callback cannot change awards");
    }
    static void title(int struct){
        List<Native950Packets.Packet> packets=Arrays.asList(Native950Packets.openSub(1477,65,1431,true));Native950World.mirrorBootstrapInterfaces(a.player,packets);for(Native950Packets.Packet p:packets)a.channel.write(p);
        a.button(1431,0,1,1,-1);tick(1);a.button(1477,715,1,19,-1);tick(1);
        RS3ClientScriptMap rows=RS3ClientScriptMap.getMap(5991);int row=-1;for(int i=0;i<rows.getSize();i++)if(rows.getIntValue(i)==struct)row=i;
        check(row>=0,"Cache title selection row");int grid=RS3ClientScriptMap.getMap(5961).getIntValue(GeneralRequirementMap.getMap(struct).getIntValue(2532))&65535;
        a.button(1311,grid,1,row*3,-1);tick(1);a.button(1311,478,1,-1,-1);tick(1);
        check(a.player.getAppearence().getTitleId()==GeneralRequirementMap.getMap(struct).getIntValue(2543),"Encrypted earned title Apply");
    }
    static void relog(int... tasks)throws Exception{
        Native950BossInstances.leave(a.player);world.releaseForTest(a.session);a.released=true;clients.remove(a);a=login("aodmaster",1);clients.remove(a);clients.add(0,a);tick(3);
        for(int id:tasks)expect(id,true,"Full character save/relog");
    }
    static void cleanAndBoundaries()throws Exception{
        for(long time:new long[]{109,110,134,135,249,250}){
            Native950AodRun r=start(1,false);r.nex.died(r.nex.fight(),a.player);check(!r.finished,"Living owner completion refused");
            weakMages(r,false);mages(r,false);bomb(r,false);pillars(r,false);finish(r,time);
            expect(3751,time<250,"Strict speed boundary");expect(3752,time<135,"Strict speed boundary");expect(3753,time<110,"Strict speed boundary");
            for(int id:new int[]{1374,3754,3755,3756,3757,3758,3759,3760,3761,3762,3763,3766,3768,3770,3771})expect(id,true,"Clean authentic solo");
            for(int id:new int[]{3764,3765,3767,3769})expect(id,false,"Absent unorthodox evidence");
            if(time==109){title(51634);relog(1374,3751,3752,3753,3761,3771);}
        }
    }
    static void unorthodox()throws Exception{
        Native950AodRun r=start(1,false);a.move(r.tile(2844,1820));
        for(int wave=0;wave<2;wave++){r.nex.lockdown(r.nex.fight());tick(115);Native950AodAcceptance.freeze(r);}
        check(r.reavers.isEmpty(),"Two real reaver waves absorbed through encounter movement/time");
        weakMages(r,true);a.move(r.tile(2844,1820));r.nex.smokeWalls(r.nex.fight());tick(13);
        a.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON,new com.rs.game.item.Item(1277));
        a.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_SHIELD,new com.rs.game.item.Item(1173));
        Native950DefensiveAcceptance.ready(a.player);Native950DefensiveAcceptance.cast(a,"barricade");tick(1);
        check(a.player.getHitpoints()==50000,"Actual Barricade produces accepted zero-damage smoke pulses");tick(20);Native950AodAcceptance.freeze(r);
        r.nex.smokePool(r.nex.fight());tick(11);check(r.smoke==null,"Actual timed smoke explosion");
        mages(r,true);bomb(r,false);pillars(r,false);finish(r,600);
        for(int id:new int[]{1374,3762,3763,3764,3765,3766,3767,3768,3769,3770,3771})expect(id,true,"Unorthodox actual mechanics");
        for(int id:new int[]{3755,3757,3759,3760,3761})expect(id,false,"Unorthodox disqualifies opposite conditions");title(51633);relog(3769,3767,3764,3765,3766);
    }
    static void negatives()throws Exception{
        Native950AodRun r=start(2,false);Native950BossSeamAcceptance.Client b=clients.get(1);a.move(r.tile(2853,1830));b.move(r.tile(2853,1830));
        r.nex.lockdown(r.nex.fight());tick(19);Native950AodAcceptance.freeze(r);check(!r.reavers.isEmpty(),"Actual reaver spawn");
        Native950AodActors.Reaver reaver=r.reavers.get(0);target(a,reaver.npc,100);tick(105);Native950AodAcceptance.freeze(r);
        weakMages(r,false);a.move(r.tile(2844,1820));b.move(r.tile(2844,1820));r.nex.ice(r.nex.fight());tick(5);check(!r.icicles.isEmpty(),"Scheduled actual icicle");
        Native950AodActors.Icicle ice=r.icicles.get(0);Native950BossSeamAcceptance.Client rescuer=ice.victim==a.player?b:a;ice.npc.setHitpoints(1);target(rescuer,ice.npc,100);check(ice.ended,"Actual ally kill frees ice");
        a.move(r.tile(2844,1820));b.move(r.tile(2844,1820));r.nex.smokeWalls(r.nex.fight());tick(15);a.move(r.tile(2835,1810));tick(20);Native950AodAcceptance.freeze(r);
        r.nex.smokePool(r.nex.fight());a.move(r.smoke.tile);tick(1);check(r.smoke.npc!=null,"Real unstable crystal spawns on approach");a.npc(r.smoke.npc,1);tick(3);check(r.smoke==null,"Encrypted Consume resolves smoke");
        mages(r,false);bomb(r,true);
        pillars(r,true);finish(r,500);
        for(int id:new int[]{1374,3754,3756,3758,3759,3760,3761,3762,3763,3764,3765,3766,3767,3768,3769,3771})expect(id,false,"Actual disqualifying mechanics");
        expect(3755,true,"Consumed crystal avoids auto explosion");expect(3757,true,"All weak mages");expect(3770,true,"Genuine duo");
    }
    static void rosters()throws Exception{
        for(int size:new int[]{6,8}){Native950AodRun r=start(size,false);
            for(int i=1;i<size;i++)Native950BossInstances.leave(clients.get(i).player);tick(2);
            weakMages(r,false);mages(r,false);bomb(r,false);pillars(r,false);finish(r,0);
            expect(1374,size<=7,"Historical party cap survives departures");expect(3761,false,"Five-player perfect cap");expect(3770,false,"Duo excludes departed members");expect(3771,false,"Solo excludes departed members");}
        Native950AodRun r=start(1,true);weakMages(r,false);mages(r,false);bomb(r,false);pillars(r,false);finish(r,0);for(int id:IDS)expect(id,false,"Practice never awards");
    }
    static void interrupted()throws Exception{
        for(int elapsed:new int[]{13,23}){
            Native950AodRun r=start(1,false);weakMages(r,false);mages(r,false);bomb(r,false);pillars(r,false);
            target(a,r.nex.npc,1);a.move(r.tile(2844,1820));r.nex.smokeWalls(r.nex.fight());tick(elapsed);r.nex.npc.setHitpoints(1);damage(r.nex.npc,100);
            check(r.finished,"Actual terminal hit during smoke blade wave");expect(3766,false,"Incomplete blade duration "+elapsed);
        }
        Native950AodRun r=start(1,false);weakMages(r,false);mages(r,false);bomb(r,false);pillars(r,false);target(a,r.nex.npc,1);
        final Native950AodRun failed=r;IllegalStateException expected=new IllegalStateException("Failed terminal AoD receipt");
        try{Native950AchievementImpact.resolve(r.nex.fight(),()->{failed.nex.npc.setHitpoints(1);damage(failed.nex.npc,100);throw expected;});throw new AssertionError("Expected receipt failure");}
        catch(IllegalStateException caught){check(caught==expected,"Original failure propagates");}
        check(r.finished,"Failed terminal receipt retains actual death cleanup");for(int id:IDS)expect(id,false,"Failed terminal receipt does not award");
        r=start(2,false);weakMages(r,false);mages(r,false);bomb(r,false);pillars(r,false);
        Player guest=clients.get(1).player;r.battle.hazardHit(guest,Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("AoD acceptance lethal hazard").hardness(Native950BossAttack.Hardness.HARD).instakill().bypass(Native950BossAttack.Bypass.IMMORTALITY).build());
        check(guest.isDead(),"Actual party death before completion");finish(r,0);expect(3761,false,"Party death invalidates perfect");expect(3770,true,"Surviving contributor still earns duo");
    }
    static void run()throws Exception{
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.2));world.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);
        content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());banker=NPC.createNative950Diagnostic(3418,new WorldTile(3215,3255,0));
        module=(Native950BNexAngelOfDeath)Native950BossRegistry.module(Native950BNexAngelOfDeath.KEY);module.verifyCacheBindings();a=login("aodmaster",1);
        cleanAndBoundaries();unorthodox();negatives();rosters();interrupted();check(Native950BossHooks.failures().isEmpty(),"No native hook failures "+Native950BossHooks.failures());
        for(Native950BossSeamAcceptance.Client c:clients)if(!c.released){world.releaseForTest(c.session);c.released=true;}
    }
    public static void main(String[] args)throws Exception{try{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        world=Native950World.getInstance();world.manualTicksForTest(true);saves=new Native950SaveStore(Files.createTempDirectory("950-aod-masteries-"));
        world.execute(()->{run();return null;}).get(900,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementAodAcceptance: "+checks+" checks");System.exit(0);
    }catch(Throwable t){t.printStackTrace();System.exit(1);}}
}
