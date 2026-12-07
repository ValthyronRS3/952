package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real encrypted admission, owned combat/mechanics, achievement boundaries, title Apply and full profile relog. */
public final class Native950BArchGlacorHardAcceptance {
    static int checks;static Native950World w;static Native950BossSeamAcceptance.Client a;static Native950BArchGlacor m;
    static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    static Player p(){return a.player;}static void tick(int n){Native950BossSeamAcceptance.tick(n);}
    static void heal(int n){for(int i=0;i<n;i++){p().setHitpoints(p().getMaxHitpoints());tick(1);}}
    // BOSSAUTH fronts: hard mode is switched on at the setup panel (box 22; or Azzanadra's "Toggle hardmode") and entered through
    // the instance window (struct 41050), whose Start asks the enrage; the old chat menus were inauthentic.
    static void hardOn(){if(!Native950BArchGlacorLobby.shown(p()))Native950BArchGlacorLobby.open(p());if(!Native950BArchGlacorLobby.hardOn(p()))Native950BArchGlacorAcceptance.panel(a,22);check(Native950BArchGlacorLobby.hardOn(p()),"Encrypted setup-panel box 22 switches hard mode on");}
    /** Portal Enter with hard mode on: the 41050 window, its practice box when asked, Start; leaves the enrage prompt open. */
    static void window(boolean practice){hardOn();a.object(Native950BArchGlacorAcceptance.portal(),1,121338);tick(2);Native950BossInstanceWindowAcceptance.awaitWindow(a);check(Native950BossInstanceWindow.isOpen(a.player),"Enter with hard mode on opens the instance window");if(practice)Native950BossInstanceWindowAcceptance.press(a,109);a.button(1591,56,1,-1,-1);tick(1);}
    static boolean mark(int task){return Native950BArchGlacorAcceptance.marked(p(),task);}
    static void leave(){Native950BArchGlacorEncounter e=m.encounter(p());if(e!=null&&e.complete){a.move(e.real(1748,1068));heal(2);WorldObject exit=Native950BossSeamAcceptance.objectAt(121339,e.battle.tile(Native950BArchGlacor.EXIT));a.object(exit,1,121341);heal(4);check(Native950BossInstances.of(p())==null,"Encrypted completed/claimed Exit leaves instance");}else{Native950BossInstances.leave(p());tick(3);}a.move(Native950BArchGlacor.OUTSIDE);tick(1);}
    static void quiet(Native950BArchGlacorEncounter e){e.nextSpecial=Long.MAX_VALUE;e.fight.setNextAttack(10000);}
    static void hit(NPC n,int lp){w.nativeCombat().abilityHit(p(),n,lp,false,Hit.HitLook.RANGE_DAMAGE,1);}
    static void kill(Native950BArchGlacorEncounter e){quiet(e);e.boss.setHitpoints(1);hit(e.boss,1000);tick(1);check(e.complete&&e.boss.isDead(),"Actual terminal hard death");}
    static void claim(){Native950BArchGlacorHardRewards.open(p());a.button(863,114,1,-1,-1);tick(1);check(Native950BArchGlacorHardRewards.contents(p()).isEmpty(),"Encrypted claim ends owned chest");}
    static Native950BArchGlacorEncounter enter(int enrage,boolean practice){
        if(m.encounter(p())!=null)leave();
        window(practice);check(p().getInterfaceManager().getInterfaceParentId(1469)==((1418<<16)|2),"Actual custom-enrage prompt");
        a.text(Integer.toString(enrage));heal(8);
        Native950BArchGlacorEncounter e=m.encounter(p());check(e!=null&&e.hard&&e.enrage==enrage&&e.battle.practice()==practice,"Encrypted text starts chosen hard attempt "+enrage);a.move(e.real(1762,1068));heal(2);quiet(e);return e;
    }
    public static void main(String[] args){try{
        System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();w=Native950World.getInstance();w.manualTicksForTest(true);Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-glacor-hard-"));w.execute(()->{run(store);return null;}).get(900,TimeUnit.SECONDS);System.out.println("PASS Native950BArchGlacorHardAcceptance "+checks+" checks");System.exit(0);
    }catch(Throwable t){t.printStackTrace();System.exit(1);}}
    static void run(Native950SaveStore store)throws Exception{
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.9));Native950BossHooks.preload();w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));w.addAuthoredNpc(bank,null,0);a=new Native950BossSeamAcceptance.Client(w,"glacor_hm",1,new int[]{11,17,23,29},Native950BArchGlacor.OUTSIDE,content,store,bank);m=(Native950BArchGlacor)Native950BossRegistry.module("arch-glacor");
        try{
            for(int s=0;s<25;s++)Native950KingBlackDragonAcceptance.level(p(),s,99);p().getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(861));p().getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(882,10000));p().getCombatDefinitions().setAutoRetaliate(false);m.verifyCacheBindings();
            check(!m.startHard(p(),0),"Fresh player cannot bypass all-mechanics unlock");WorldObject portal=Native950BossSeamAcceptance.objectAt(121338,Native950BArchGlacor.PORTAL);Native950BArchGlacorAcceptance.enterSoloAllMechanics(a);heal(8);Native950BArchGlacorEncounter normal=m.encounter(p());check(normal!=null&&!normal.hard&&normal.mask==31,"Real configuration and normal solo entry");a.move(normal.real(1762,1068));heal(2);kill(normal);check(Native950BArchGlacor.unlocked(p()),"Genuine normal kill unlocks hard mode");leave();
            window(false);a.move(new WorldTile(1760,1104,0));a.text("4000");tick(1);check(m.encounter(p())==null&&Native950BArchGlacorHardRewards.enrage(p())==0,"Moved-away stale enrage prompt cannot start or mutate selection");a.move(Native950BArchGlacor.OUTSIDE);tick(1);
            Native950BArchGlacorEncounter e=enter(250,false);check(e.boss.getMaxHitpoints()==55500&&e.mechanics==5&&e.battle.session().settings().maxPlayers==1,"250percent exact555000LP and forced five mechanics solo");Native950AchievementSources.publish(p());check(!Native950Achievements.complete(p(),3042),"Chosen250 is not defeated250");
            a.npc(e.boss,2);heal(3);check(w.nativeCombat().engagedTarget(p())==e.boss,"Encrypted Attack reaches owned boss combat");hit(e.boss,10);heal(1);w.nativeCombat().stop(p());quiet(e);check(m.teleportRefusal(p(),Native950BArchGlacor.OUTSIDE)!=null&&m.safeDeath(p())==null,"Active hard fight blocks teleport and has ordinary death policy");
            mechanics(e);kill(e);Native950AchievementSources.publish(p());check(Native950BArchGlacorHardRewards.best(p())==250&&Native950Achievements.complete(p(),3042),"Genuine250 win publishes completed best");check(Native950BossKillCount.hardModeKills(p(),m.KEY)==1,"Hard kill has separate real counter");claim();
            int count=Native950BossKillCount.hardModeKills(p(),m.KEY);e=enter(4000,true);kill(e);Native950AchievementSources.publish(p());check(Native950BossKillCount.hardModeKills(p(),m.KEY)==count&&!mark(3047)&&Native950BArchGlacorHardRewards.best(p())==250,"Practice4000 excludes KC enrage achievements and chest");leave();
            boundaries();titles();
            check(Native950BossHooks.failures().isEmpty(),"No isolated hook failures "+Native950BossHooks.failures());a.healthy("Arch-Glacor hard mode");w.releaseForTest(a.session);a.released=true;
            NPC bank2=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));w.addAuthoredNpc(bank2,null,0);a=new Native950BossSeamAcceptance.Client(w,"glacor_hm",1,new int[]{31,37,41,43},Native950BArchGlacor.OUTSIDE,content,store,bank2);Native950AchievementSources.publish(p());check(Native950BArchGlacorHardRewards.best(p())==4000&&Native950Achievements.complete(p(),3047)&&Native950Achievements.complete(p(),3687),"Actual codec relog restores completed best and200 streak achievement");check(p().getAppearence().getTitleId()==557,"Actual codec relog restores earned gold Iceborn title");
        }finally{Native950BossRandom.overrideForTests(null);if(!a.released){w.releaseForTest(a.session);a.released=true;}}
    }
    static void mechanics(Native950BArchGlacorEncounter e){
        e.begin(0);heal(1);check(e.minions.size()==4,"250percent first minion mechanic excludes bolstered");for(NPC n:new ArrayList<>(e.minions)){check(n.getMaxHitpoints()==1350,"Exact13500LP ordinary HM glacyte");hit(n,50000);}heal(2);check(e.minions.isEmpty()&&e.cores.size()==4,"Real full-health glacyte deaths leave four cores");quiet(e);
        e.begin(0);heal(1);check(e.minions.size()==5,"Later250percent mechanic includes fifth bolstered");int beforeCores=e.cores.size();for(NPC n:new ArrayList<>(e.minions)){check(n.getMaxHitpoints()==(n.getId()==28247?2700:1350),"Exact bolstered health");hit(n,50000);}heal(2);check(e.cores.size()==beforeCores+4,"Bolstered death cannot fabricate fifth core");quiet(e);
        NPC core=e.cores.iterator().next();int hp=e.boss.getHitpoints();a.npc(core,1);heal(1);check(!e.cores.contains(core)&&hp-e.boss.getHitpoints()==Native950CombatUnits.engine(2499,Native950BossSeamAcceptance.HARMLESS.round()),"Remote encrypted HM core deals2499LP rounded engine units; actual="+(hp-e.boss.getHitpoints()));quiet(e);
        e.begin(4);heal(6);check(e.arms.size()==2,"Two HM core arms spawned");for(NPC arm:e.arms)check(arm.getMaxHitpoints()==3250,"Exact32500LP HM arm");hp=e.boss.getHitpoints();hit(e.boss,10000);check(hp==e.boss.getHitpoints(),"Exposed core makes boss immune");NPC targetArm=e.arms.iterator().next();for(int strikes=0;strikes<5&&!targetArm.isDead();strikes++)hit(targetArm,50000);heal(1);check(e.arms.isEmpty()&&e.core==null,"Genuine full-health arm death releases cage");quiet(e);
        e.begin(2);heal(20);check(e.pillars.size()==3&&e.pillars.get(2).drain,"Third HM pillar has adrenaline drain");e.finishMechanic();quiet(e);
        e.begin(1);heal(26);check(e.mechanic==-1&&e.autos>0,"HM Flurry attacks and ends");quiet(e);
        p().getEquipment().getItems().set(Equipment.SLOT_WEAPON,null);p().getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));e.begin(3);heal(6);Native950DefensiveAcceptance.ready(p());Native950DefensiveAcceptance.cast(a,"barricade");heal(6);check(!p().isDead(),"Real Barricade protects three-hit cannon");heal(10);e.finishMechanic();quiet(e);p().getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);p().getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(861));
        check(Native950BArchGlacorEncounter.hardLp(4000)==3330000&&Native950BArchGlacorEncounter.hardArmLp(2503)==32500&&Native950BArchGlacorEncounter.hardMinionLp(2503)==13635,"Wiki integer health step boundaries");
    }
    static void boundaries(){
        int[][] rows={{500,500,3682},{500,499,3682},{1000,250,3683},{1000,249,3683},{3000,550,3684},{3000,549,3684}};
        for(int[] row:rows){Native950BArchGlacorAcceptance.removeMark(p(),row[2]);Native950BArchGlacorEncounter e=enter(row[0],false);e.battle.resumeClock(row[1]);kill(e);check(mark(row[2])==(row[1]==499||row[1]==249||row[1]==549),"Strict speed threshold at "+row[0]+"% / "+row[1]+"ticks");claim();}
        Native950BArchGlacorEncounter e=enter(4000,false);check(e.boss.getMaxHitpoints()==333000,"4000percent actual boss max LP");kill(e);check(mark(3046)&&mark(3047),"Actual4000 terminal earns silver and gold thresholds");claim();leave();
        for(int target:new int[]{100,200}){Native950BArchGlacorHardRewards.Meta meta=Native950BArchGlacorHardRewards.meta(p());meta.enrage=0;meta.streak=target-1;meta.status=0;Native950BArchGlacorHardRewards.plan(Native950FeatureState.stored(p()),meta,Collections.emptyList()).commit(p());check(m.startHard(p(),0),"Continue saved streak boundary fixture");heal(7);e=m.encounter(p());a.move(e.real(1762,1068));heal(1);kill(e);check(mark(target==100?3686:3687),"Real final kill earns saved streak boundary "+target);claim();leave();}
        for(int task=3034;task<=3039;task++){int target=Native950AchievementDefinitions.get(task).completion.get(0).target;Native950BossState.setInt(p(),m.KEY,15,1,target-1);e=enter(0,false);kill(e);Native950AchievementSources.publish(p());check(Native950Achievements.complete(p(),task),"Real final HM kill reaches cache counter "+task);claim();}
    }
    static void titles(){
        Native950AchievementSources.publish(p());for(int struct:new int[]{45601,45602,45603}){check(Native950AchievementTitles.owned(p(),struct),"Real completed enrage owns title "+struct);a.button(1431,0,1,1,-1);a.button(1477,715,1,19,-1);tick(1);RS3ClientScriptMap titles=RS3ClientScriptMap.getMap(5991);int row=-1;for(int i=0;i<titles.getSize();i++)if(titles.getIntValue(i)==struct)row=i;int category=GeneralRequirementMap.getMap(struct).getIntValue(2532),grid=RS3ClientScriptMap.getMap(5961).getIntValue(category)&65535;a.button(1311,grid,1,row*3,-1);a.button(1311,478,1,-1,-1);tick(1);check(p().getAppearence().getTitleId()==GeneralRequirementMap.getMap(struct).getIntValue(2543),"Encrypted Apply accepts earned Iceborn title "+struct);Native950CustomizationsUi.bootstrap(p());}
    }
}
