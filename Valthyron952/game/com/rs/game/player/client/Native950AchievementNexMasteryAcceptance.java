package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real private dialogue, native five-phase gates, actual movement/hits/heals and isolated saves.
 * Levels/gear, deterministic rolls, HP restoration and large registered ability damage are fixture aids. */
public final class Native950AchievementNexMasteryAcceptance {
    static int checks;static Native950World world;static Native950BNex module;static Native950Content content;
    static Native950SaveStore saves;static NPC bank;static Native950BossSeamAcceptance.Client client;
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    static void ticks(int n){for(int i=0;i<n;i++){if(client!=null&&!client.player.isDead())client.player.setHitpoints(50000);Native950BossSeamAcceptance.tick(1);}}
    static void login(String name)throws Exception{client=new Native950BossSeamAcceptance.Client(world,name,1,new int[]{173,191,211,233},new WorldTile(2909,5203,0),content,saves,bank);Native950BossAminishiAcceptance.prepare(client.player);client.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(841));client.player.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);client.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(882,10000));client.player.getAppearence().generateAppearenceData();ticks(3);}
    static void close(){world.releaseForTest(client.session);client.released=true;client.channel.finishAndReleaseAll();client=null;}
    static void reply(int component){Native950NexAcceptance.reply(client,component);ticks(1);}
    static WorldObject barrier(){WorldObject o=Native950BossSeamAcceptance.objectAt(57225,new WorldTile(2910,5201,0));check(o!=null,"Cache-authored Nex barrier exists");return o;}
    static Native950NexEncounter enter(boolean practice,boolean group){client.object(barrier(),3,66011);ticks(3);Native950BossInstanceWindowAcceptance.awaitWindow(client);if(practice)Native950BossInstanceWindowAcceptance.press(client,109);check(module.of(client.player)==null,"The window alone does not create an instance");Native950BossInstanceWindowAcceptance.press(client,68);Native950BossInstanceWindowAcceptance.count(client,group?20:1);Native950BossInstanceWindowAcceptance.startOpen(client);ticks(5);Native950NexRun run=module.of(client.player);check(run!=null&&run.session!=null&&run.battle.practice()==practice&&run.session.settings().maxPlayers==(group?20:1),"Encrypted mode and capacity replies create requested Nex instance");check(run.nex!=null&&run.nex.phase==0,"Actual first Nex generation is Smoke");freeze(run.nex);return run.nex;}
    static Native950NexEncounter enterPublic(){client.object(barrier(),1,66011);ticks(3);reply(8);ticks(5);Native950NexRun r=module.of(client.player);check(r!=null&&r.session==null&&r.nex!=null,"Encrypted Enter creates the real public Nex encounter");freeze(r.nex);return r.nex;}
    static void freeze(Native950NexEncounter e){e.chase=false;e.npc.resetWalkSteps();e.fight().setNextAttack(100000);for(Native950NexEncounter.Mage m:e.mages)if(m!=null&&!m.npc.isDead())Native950BossCombat.fight(m.npc).setNextAttack(100000);}
    static void attack(Native950NexEncounter e,NPC npc){freeze(e);client.move(new WorldTile(npc.getX()+1,npc.getY(),npc.getPlane()));ticks(3);client.npc(npc,2);ticks(2);check(world.nativeCombat().engagedTarget(client.player)==npc,"Encrypted Attack engages actual phase actor "+npc.getId());world.nativeCombat().stop(client.player);freeze(e);}
    static void damage(NPC n,int amount){world.nativeCombat().abilityHit(client.player,n,amount,false,Hit.HitLook.RANGE_DAMAGE,1);}
    static void threshold(Native950NexEncounter e){for(int i=0;i<40&&e.fight().lifePoints()>e.threshold();i++)damage(e.npc,1000000);check(e.called&&e.fight().lifePoints()==e.threshold(),"Actual damage reaches phase threshold "+e.phase);}
    static void advance(Native950NexEncounter e){int phase=e.phase;threshold(e);Native950NexEncounter.Mage mage=e.mages[phase];attack(e,mage.npc);for(int i=0;i<40&&!mage.npc.isDead();i++)damage(mage.npc,1000000);check(mage.npc.isDead(),"Actual ability kills unlocked phase mage "+phase);attack(e,e.npc);damage(e.npc,1000);check(e.phase==phase+1&&!e.called,"Actual hit advances native phase "+e.phase);freeze(e);}
    static void invoke(Native950NexEncounter e,String method)throws Exception{boolean auto="auto".equals(method);java.lang.reflect.Method m=auto?Native950NexEncounter.class.getDeclaredMethod(method,Native950BossFight.class,Player.class):Native950NexEncounter.class.getDeclaredMethod(method,Native950BossFight.class);m.setAccessible(true);if(auto)m.invoke(e,e.fight(),client.player);else m.invoke(e,e.fight());}
    static void fullBlood(Native950NexEncounter e)throws Exception{
        check(e.phase==2&&e.fight().lifePoints()<e.fight().maxLifePoints(),"Blood starts below maximum LP");e.autos=0;e.nextSpecial=0;e.busy=0;e.fight().setTarget(client.player);e.fight().setNextAttack(0);e.tick(e.fight());freeze(e);check(e.siphon>e.fight().now()&&e.run.reavers.size()==2,"Actual Blood siphon summons two reavers");for(NPC n:e.run.reavers)e.run.battle.fight(n).setNextAttack(100000);for(int i=0;i<40&&e.fight().lifePoints()<e.fight().maxLifePoints();i++)damage(e.npc,1000000);check(e.fight().lifePoints()==e.fight().maxLifePoints()&&e.achievement.bloodFull,"Actual absorbed attack fully restores Nex during Blood");ticks(9);freeze(e);
    }
    static void barricade(){client.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1277));client.player.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));Native950DefensiveAcceptance.ready(client.player);Native950DefensiveAcceptance.cast(client,"barricade");}
    static void bow(){client.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(841));client.player.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);client.player.getAppearence().generateAppearenceData();}
    static int mask(){Native950Achievements.refresh(client.player);int mask=0;for(int i=0;i<8;i++)if(Native950Achievements.complete(client.player,3743+i))mask|=1<<i;return mask;}
    static int speed(long tick){return (tick<300?1:0)|(tick<225?2:0)|(tick<135?4:0);}
    static void finish(Native950NexEncounter e,long exactTick,int mechanics,boolean eligible)throws Exception{
        check(e.phase==4&&!e.dying,"Real phase progression reaches Zaros");freeze(e);world.nativeCombat().stop(client.player);
        if(exactTick>=0){check(e.run.battle.elapsedTicks()<=exactTick,"Fixture reaches final phase before requested boundary "+exactTick);while(e.run.battle.elapsedTicks()<exactTick)ticks(1);}
        long lethal=e.run.battle.elapsedTicks();for(int i=0;i<40&&!e.dying;i++)damage(e.npc,1000000);check(e.dying&&e.npc.getId()==13450&&!e.npc.isDead(),"Actual lethal hit enters living Wrath form");check(e.achievement.lethalTicks==lethal,"Saved speed tick is actual lethal receipt");ticks(1);
        int expected=eligible?mechanics|(e.achievement.timed?speed(lethal):0):0;check(mask()==expected,"Accepted delayed credit produces expected eight-task mask expected="+expected+" actual="+mask()+" lethalTick="+lethal);
        check(e.run.battle.elapsedTicks()==lethal+1,"Manual accepted reward occurs one tick after lethal");e.run.battle.creditKill(e.npc,client.player);check(mask()==expected,"Duplicate native manual completion cannot alter result");
        String name=client.player.getUsername();Native950BossInstances.leave(client.player);close();login(name);check(mask()==expected,"Full save and fresh login retain completed achievements");close();
    }
    static void scenario(int mode)throws Exception{
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.2));login("nex-new"+mode);Native950NexEncounter e=mode==13?enterPublic():enter(mode==9,mode==8||mode==12);attack(e,e.npc);if(mode==12){damage(e.npc,100);check(e.run.battle.startTick()>=0,"Actual damage starts attempt before helper arrives");Native950BossSeamAcceptance.Client guest=new Native950BossSeamAcceptance.Client(world,"nex-depart",2,new int[]{271,277,281,283},Native950BNex.LOBBY,content,saves,bank);check(Native950BossInstances.join(guest.player,"nex",client.player.getUsername()),"Actual helper joins group attempt");ticks(3);Native950BossInstances.leave(guest.player);ticks(3);world.releaseForTest(guest.session);guest.released=true;guest.channel.finishAndReleaseAll();check(!e.run.battle.soloAttempt(client.player),"Departed helper remains in the attempt history");}
        if(mode==2||mode==10||mode==11){
            WorldTile before=new WorldTile(client.player);Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.1));
            world.nativeCombat().rollsForTest(new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return max;}public double round(){return 0;}});
            // Stand outside melee but inside the owner's genuine ancient-spell reach.
            client.move(e.run.battle.tile(new WorldTile(2925,5209,0)));ticks(3);e.fight().setTarget(client.player);e.dragAt=0;java.lang.reflect.Field random=Native950BossBattle.class.getDeclaredField("random");random.setAccessible(true);random.set(e.run.battle,Native950BossRandom.scripted(.1,.5,.9,.9,.1));invoke(e,"auto");random.set(e.run.battle,Native950BossRandom.scripted(.2));
            check(client.player.getNextNative950ForceMovement()!=null,"Actual Smoke spell schedules Drag");WorldTile dragOrigin=new WorldTile(client.player);
            if(mode==10)client.player.setNextForceMovement(null);
            if(mode==11)client.player.setNextWorldTile(new WorldTile(client.player));
            world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.2));freeze(e);ticks(3);
            check(e.achievement.dragMoved==(mode==2),"Only completed owned Drag displacement fails, mode="+mode);if(mode==2)check(!client.player.matches(dragOrigin),"Actual Drag changed the authoritative tile");
            ticks(6);Native950BossStatus.clearAll(client.player);attack(e,e.npc);
        }
        advance(e); // Smoke -> Shadow, with the player already stationary at Nex.
        if(mode==1){invoke(e,"trap");ticks(3);freeze(e);check(e.achievement.shadowSmash,"Actual native Shadow Smash landing recorded");}
        if(mode==14){invoke(e,"trap");barricade();int hp=client.player.getHitpoints();Native950BossSeamAcceptance.tick(3);freeze(e);check(e.achievement.shadowSmash&&client.player.getHitpoints()==hp,"Barricade-zero actual Shadow Smash still fails no-hit task");bow();}
        if(mode==5){WorldTile old=new WorldTile(client.player);client.move(old.transform(1,0,0));ticks(3);client.move(old);ticks(3);check(e.achievement.shadowMoved,"Completed move-away-and-back above120000LP is retained");}
        if(mode==6){threshold(e);WorldTile old=new WorldTile(client.player);client.move(old.transform(1,0,0));ticks(3);client.move(old);ticks(3);check(!e.achievement.shadowMoved,"Movement after actual120000LP threshold is permitted");}
        advance(e); // Shadow -> Blood
        if(mode!=7)fullBlood(e);
        advance(e); // Blood -> Ice
        if(mode==3){e.run.cage(client.player);check(e.achievement.cold,"Accepted Ice Prison immediately fails before its delayed blast");ticks(11);freeze(e);}
        if(mode==4){client.move(new WorldTile(e.npc.getX()+1,e.npc.getY(),e.npc.getPlane()));ticks(3);freeze(e);check(client.player.withinDistance(e.npc,2),"Contain target is inside actual two-tile hazard radius");invoke(e,"contain");ticks(6);freeze(e);check(e.achievement.cold,"Actual Contain landing fails Cold Spell");ticks(6);}
        advance(e); // Ice -> Zaros
        int mechanics=248;if(mode==1||mode==14)mechanics&=~8;if(mode==2)mechanics&=~16;if(mode==3||mode==4)mechanics&=~32;if(mode==5)mechanics&=~64;if(mode==7)mechanics&=~128;
        finish(e,-1,mechanics,mode!=9&&mode!=12);
    }
    static void boundary(int ticks)throws Exception{login("nex-speed"+ticks);Native950NexEncounter e=enter(false,false);attack(e,e.npc);for(int i=0;i<4;i++)advance(e);finish(e,ticks,120,true);}
    static void resetAttempt()throws Exception{
        login("nex-reset");Native950NexEncounter old=enter(false,false);attack(old,old.npc);advance(old);invoke(old,"trap");ticks(3);check(old.achievement.shadowSmash&&mask()==0,"Actual failed mechanic has no award before completion");Native950BossInstances.leave(client.player);ticks(4);check(old.run.nex==null,"Empty native arena removes failed encounter generation");client.move(new WorldTile(2909,5203,0));ticks(3);client.object(barrier(),5,66011);ticks(6);Native950NexRun run=module.of(client.player);check(run==old.run&&run.nex!=null&&run.nex!=old&&run.nex.phase==0,"Encrypted Rejoin creates a fresh Smoke generation in the same session");Native950NexEncounter fresh=run.nex;freeze(fresh);attack(fresh,fresh.npc);for(int i=0;i<4;i++)advance(fresh);finish(fresh,-1,120,true);
    }
    static void departureThenDot()throws Exception{
        login("nex-exit");Native950NexEncounter e=enterPublic();attack(e,e.npc);advance(e);WorldTile back=new WorldTile(client.player);int before=e.fight().lifePoints();
        client.move(new WorldTile(2895,5203,0));check(module.of(client.player)==null,"Actual public arena exit loses module lookup");check(e.achievement.shadowMoved,"Phase-owner receipt records exit immediately above120000, before any return");
        int refused=world.nativeCombat().abilityDotHit(client.player,e.npc,1000000,false,Hit.HitLook.RANGE_DAMAGE,1);check(refused==0&&e.fight().lifePoints()==before,"Out-of-arena DOT damage remains refused by native combat");
        client.move(back);check(module.of(client.player)==e.run&&e.run.nex==e,"Immediate return preserves the same live encounter generation");for(int i=0;i<40&&e.fight().lifePoints()>120000;i++)world.nativeCombat().abilityDotHit(client.player,e.npc,1000000,false,Hit.HitLook.RANGE_DAMAGE,1);check(e.fight().lifePoints()==120000&&e.achievement.shadowMoved,"Actual accepted DOT reaches120000 after departure and cannot erase movement failure");
        for(int i=0;i<3;i++)advance(e);finish(e,-1,56,true);
    }
    static void entryNegatives()throws Exception{
        login("nex-cancel");client.object(barrier(),3,66011);ticks(3);Native950BossInstanceWindowAcceptance.press(client,51);check(module.of(client.player)==null&&!Native950BossInstanceWindow.isOpen(client.player),"Close consumes no instance");
        client.object(barrier(),3,66011);ticks(3);client.move(new WorldTile(2898,5203,0));ticks(3);client.button(1591,56,1,-1,-1);ticks(2);check(module.of(client.player)==null&&!Native950BossInstanceWindow.isOpen(client.player),"Leaving the prison lobby side retires the window; Start cannot create");close();
        login("nex-solo");Native950NexEncounter e=enter(false,false);Native950BossSeamAcceptance.Client guest=new Native950BossSeamAcceptance.Client(world,"nex-overflow",2,new int[]{241,251,257,263},Native950BNex.LOBBY,content,saves,bank);check(!Native950BossInstances.join(guest.player,"nex",client.player.getUsername()),"Real solo capacity refuses second player");world.releaseForTest(guest.session);guest.released=true;guest.channel.finishAndReleaseAll();close();
    }
    public static void main(String[] args)throws Exception{try{System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();world=Native950World.getInstance();world.manualTicksForTest(true);saves=new Native950SaveStore(Files.createTempDirectory("950-nex-new-"));world.execute(()->{Native950BossHooks.preload();module=(Native950BNex)Native950BossRegistry.module("nex");content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));world.addAuthoredNpc(bank,null,0);Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.2));world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);entryNegatives();for(int mode=0;mode<15;mode++)scenario(mode);for(int at:new int[]{134,135,224,225,299,300})boundary(at);resetAttempt();departureThenDot();check(Native950BossHooks.failures().isEmpty(),"No isolated native callback errors "+Native950BossHooks.failures());return null;}).get(1200,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementNexMasteryAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable t){t.printStackTrace();System.exit(1);}}
}
