package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real owned minion deaths and encrypted shatters; fixed-damage receipt boundary probes. */
public final class Native950GlacyteCoreAcceptance {
    static int checks;static void check(boolean b,String label){if(!b)throw new AssertionError(label);System.out.println("ok "+(++checks)+" "+label);}
    static void tick(int n){Native950BossSeamAcceptance.tick(n);}
    static java.lang.reflect.Field callbacks()throws Exception{java.lang.reflect.Field f=Native950BossCombat.class.getDeclaredField("damageCallbacks");f.setAccessible(true);return f;}
    static void drain()throws Exception{java.lang.reflect.Method m=Native950BossCombat.class.getDeclaredMethod("drainReentrant");m.setAccessible(true);m.invoke(null);}
    static int claim(Native950BArchGlacorEncounter e,Player p,NPC n){return Native950BossCombat.glacyteCore(e.fight,p,()->e.cores.contains(n)&&Native950BossBattle.of(n)==e.battle&&!n.hasFinished(),()->{e.cores.remove(n);e.battle.remove(n);});}
    static void queued(Native950BArchGlacorEncounter e,Player p,NPC n)throws Exception{java.lang.reflect.Field f=callbacks();f.setInt(null,1);try{check(claim(e,p,n)==0,"Nested source defers fixed damage");}finally{f.setInt(null,0);}}
    static void run(Native950World w,Native950SaveStore store)throws Exception{
        Native950BossHooks.preload();w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));w.addAuthoredNpc(bank,null,0);
        Native950BossSeamAcceptance.Client a=new Native950BossSeamAcceptance.Client(w,"core-a",1,new int[]{17,23,29,31},Native950BArchGlacor.OUTSIDE,content,store,bank);Player p=a.player;
        try{
            Native950BArchGlacor m=(Native950BArchGlacor)Native950BossRegistry.module("arch-glacor");
            for(int s=0;s<25;s++)Native950KingBlackDragonAcceptance.level(p,s,99);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(861));p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(882,10000));p.getAppearence().generateAppearenceData();p.getCombatDefinitions().setAutoRetaliate(false);
            Native950BArchGlacorAcceptance.enterSoloAllMechanics(a);tick(8); // BOSSAUTH fronts: the retail setup panel + instance window replaced the chat menus
            Native950BArchGlacorEncounter e=m.encounter(p);check(e!=null&&e.mask==31,"Encrypted all-mechanic solo entry");a.move(e.real(1762,1068));tick(2);e.nextSpecial=Long.MAX_VALUE;e.fight.setNextAttack(100000);
            e.begin(0);tick(2);NPC minion=e.minions.iterator().next();minion.setHitpoints(1);w.nativeCombat().abilityHit(p,minion,1000,false,Hit.HitLook.RANGE_DAMAGE,1);tick(2);
            check(e.cores.size()==1&&e.minions.size()==3,"Actual first minion death creates a core while shield remains");
            check(!Native950BossLoot.ranking(e.battle,e.boss).containsKey(p),"No direct boss damage exists before shatter");NPC core=e.cores.iterator().next();int before=e.boss.getHitpoints();WorldTile location=new WorldTile(p);a.npc(core,1);tick(1);int dealt=before-e.boss.getHitpoints();
            // BOSSAUTH fronts: the minion barrier still takes 98 % of a core (Strategies 37180168: "Unstable glacyte cores clicked before all
            // minions are killed ... will reduce damage dealt to the Arch-Glacor to around 50 each"): 1,249 LP -> ~25 LP
            check(dealt>=2&&dealt<=3&&!e.cores.contains(core),"Encrypted remote core is cut 98 % by the live minion barrier (1249 LP -> ~25) dealt="+dealt);check(location.matches(p),"Remote shatter does not approach the core");check(Native950BossLoot.ranking(e.battle,e.boss).get(p)==dealt*10,"Clicker receives actual core contribution");
            for(NPC n:new ArrayList<>(e.minions)){n.setHitpoints(1);w.nativeCombat().abilityHit(p,n,1000,false,Hit.HitLook.RANGE_DAMAGE,1);}tick(3);e.nextSpecial=Long.MAX_VALUE;e.fight.setNextAttack(100000);check(e.cores.size()==3,"Remaining actual minion deaths provide three sources");core=e.cores.iterator().next();
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canHit(com.rs.game.Entity n){return false;}});before=e.boss.getHitpoints();a.npc(core,1);tick(1);check(e.cores.contains(core)&&e.boss.getHitpoints()==before,"Controller veto preserves core and boss HP");p.getControlerManager().removeControlerWithoutCheck();
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canHit(com.rs.game.Entity n){p.getControlerManager().startControler(new Controller(){public void start(){}});return true;}});before=e.boss.getHitpoints();check(claim(e,p,core)==0&&e.cores.contains(core)&&e.boss.getHitpoints()==before,"Controller replacement during canHit preserves the source");p.getControlerManager().removeControlerWithoutCheck();
            queued(e,p,core);p.getControlerManager().startControler(new Controller(){public void start(){}});drain();check(e.cores.contains(core)&&e.boss.getHitpoints()==before,"Queued controller replacement preserves source");p.getControlerManager().removeControlerWithoutCheck();
            final NPC failedCore=core;boolean failed=false;try{Native950AchievementImpact.resolve(e.fight,()->{try{queued(e,p,failedCore);}catch(Exception ex){throw new RuntimeException(ex);}throw new IllegalStateException("expected outer impact failure");});}catch(IllegalStateException expected){failed=true;}drain();check(failed&&e.cores.contains(core)&&e.boss.getHitpoints()==before,"Failed outer impact cannot consume a queued core");
            Native950TargetModifiers.apply(e.boss,Native950TargetModifiers.HEX_VULNERABILITY,"Vulnerability",Native950TargetModifiers.Stat.DAMAGE_TAKEN,1.1,60000);Native950NecromancyAbilityExpansion.haunt(p,e.boss,10000);
            before=e.boss.getHitpoints();a.npc(core,1);tick(1);dealt=before-e.boss.getHitpoints();check(dealt>=148&&dealt<=150,"Real core includes Vulnerability and Haunted without weapon scaling");Native950TargetModifiers.clear(e.boss);Native950NecromancyAbilityExpansion.resetNpc(e.boss);
            core=e.cores.iterator().next();e.begin(4);tick(6);e.fight.setNextAttack(100000);before=e.boss.getHitpoints();queued(e,p,core);queued(e,p,core);drain();dealt=before-e.boss.getHitpoints();check(dealt>=124&&dealt<=125&&!e.cores.contains(core),"Duplicate queued shatters consume once and retain barrier-bypass provenance");
            core=e.cores.iterator().next();e.boss.setHitpoints(1);a.npc(core,1);tick(2);check(e.complete&&e.boss.isDead(),"Core alone supplies the genuine terminal hit through exposed-core immunity");check(Native950BossKillCount.kills(p,m.KEY)==1,"Core-attributed terminal kill dispatches normal kill credit");check(Native950BArchGlacorAcceptance.marked(p,3685),"Real all-mechanic completion accepts a core-only boss contributor");
            final NPC gone=core;check(claim(e,p,gone)==0,"Late source/dead owner cannot replay damage");check(Native950BossHooks.failures().isEmpty(),"No isolated callback failures "+Native950BossHooks.failures());
        }finally{p.getControlerManager().removeControlerWithoutCheck();w.releaseForTest(a.session);a.released=true;}
    }
    public static void main(String[] args){try{System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.9));Native950World w=Native950World.getInstance();w.manualTicksForTest(true);Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-glacyte-core-"));w.execute(()->{run(w,store);return null;}).get(600,TimeUnit.SECONDS);System.out.println("PASS Native950GlacyteCoreAcceptance "+checks+" checks");System.exit(0);}catch(Throwable failure){failure.printStackTrace();System.exit(1);}}
}
