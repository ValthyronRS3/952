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

/** Real solo entry, phase damage, encrypted artefacts, owner timers/clouds and isolated full saves.
 * Gear, levels, actor positioning, deterministic rolls/healing and large registered ability hits are fixtures. */
public final class Native950AchievementQbdMasteryAcceptance {
    static int checks;static Native950World world;static Native950BQueenBlackDragon module;static Native950Content content;
    static Native950SaveStore saves;static NPC bank;static Native950BossSeamAcceptance.Client client;
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    static void ticks(int n){for(int i=0;i<n;i++){if(client!=null&&!client.player.isDead())client.player.setHitpoints(50000);Native950BossSeamAcceptance.tick(1);}}
    static void login(String name)throws Exception{
        client=new Native950BossSeamAcceptance.Client(world,name,1,new int[]{71,89,107,131},module.OUTSIDE,content,saves,bank);
        Native950BossAminishiAcceptance.prepare(client.player);client.player.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);client.player.getAppearence().generateAppearenceData();ticks(1);
    }
    static void close(){world.releaseForTest(client.session);client.released=true;client.channel.finishAndReleaseAll();client=null;}
    static int mask(){Native950Achievements.refresh(client.player);int result=0;for(int i=0;i<4;i++)if(Native950Achievements.complete(client.player,3774+i))result|=1<<i;return result;}
    static Native950BQueenBlackDragonEncounter enter(boolean practice){
        WorldObject portal=Native950BossSeamAcceptance.objectAt(70812,new WorldTile(1200,6498,0));check(portal!=null,"Actual QBD cache portal exists");client.object(portal,practice?1:2,70812);ticks(8);if(practice){Native950BossAminishiAcceptance.reply(client,13);ticks(8);}ticks(15);
        Native950BQueenBlackDragonEncounter e=module.encounter(client.player);check(e!=null&&e.battle.practice()==practice,"Encrypted QBD entry creates requested normal/practice encounter");e.nextAttack=Long.MAX_VALUE;return e;
    }
    static void attack(Native950BQueenBlackDragonEncounter e){client.move(e.battle.tile(module.ENTRY));ticks(3);client.npc(e.queen,2);ticks(3);check(world.nativeCombat().engagedTarget(client.player)==e.queen,"Encrypted Attack engages real QBD weapon="+client.player.getEquipment().getWeaponId()+" arrows="+client.player.getEquipment().getItem(Equipment.SLOT_ARROWS));world.nativeCombat().stop(client.player);}
    static void damage(NPC target){world.nativeCombat().abilityHit(client.player,target,1000000,false,Hit.HitLook.RANGE_DAMAGE,1);}
    static void phaseFour(Native950BQueenBlackDragonEncounter e){
        Native950BossAminishiAcceptance.prepare(client.player);
        for(int phase=e.phase;phase<=3;phase++){attack(e);damage(e.queen);check(e.unguarded&&!e.queen.isDead()&&e.phase==phase,"Actual phase depletion exposes artefact "+phase);WorldObject artefact=e.artefacts[phase-1].object();client.object(artefact,1,artefact.getId());ticks(30);e.nextAttack=Long.MAX_VALUE;check(e.phase==phase+1&&!e.unguarded,"Encrypted artefact advances QBD to phase "+e.phase);}
        attack(e);check(e.phase==4,"Real four-phase progression reached final phase");
    }
    static void suppressSouls(Native950BQueenBlackDragonEncounter e){for(NPC n:e.battle.npcs()){Native950BossFight f=e.battle.fight(n);if(f!=null&&f.encounter() instanceof Native950BQueenBlackDragonEncounter.Soul){((Native950BQueenBlackDragonEncounter.Soul)f.encounter()).nextCloud=Long.MAX_VALUE;f.setNextAttack(100000);}}}
    static List<NPC> souls(Native950BQueenBlackDragonEncounter e){List<NPC> out=new ArrayList<>();for(NPC n:e.battle.npcs())if(n.getId()==15510&&!n.isDead()&&!n.hasFinished())out.add(n);return out;}
    static NPC spawnSoul(Native950BQueenBlackDragonEncounter e){e.souls(client.player);suppressSouls(e);check(!souls(e).isEmpty(),"Native phase owner spawns actual tortured souls");NPC chosen=souls(e).get(0);int i=0;for(NPC n:souls(e))if(n!=chosen)e.battle.fight(n).teleport(e.battle.tile(module.tile(1448,6368+i++)));return chosen;}
    static void cloudKill(Native950BQueenBlackDragonEncounter e,boolean dirty){
        NPC soul=spawnSoul(e);Native950BossFight sf=e.battle.fight(soul);sf.teleport(e.battle.tile(module.tile(1439,6367)));client.move(e.battle.tile(module.tile(1439,6368)));ticks(1);
        if(dirty){int before=soul.getHitpoints();world.nativeCombat().abilityHit(client.player,soul,10,false,Hit.HitLook.RANGE_DAMAGE,1);world.nativeCombat().stop(client.player);check(soul.getHitpoints()<before,"Soul first takes committed player damage");}
        for(int i=0;i<12&&!soul.isDead();i++){
            sf.teleport(e.battle.tile(module.tile(1439,6367)));client.move(e.battle.tile(module.tile(1439,6368)));ticks(1);int before=soul.getHitpoints();e.cloud(sf,client.player);client.move(e.battle.tile(module.tile(1439,6366)));ticks(3);check(soul.getHitpoints()<before,"A native chaos cloud collides with and damages its soul");
        }
        check(soul.isDead(),"Only actual cloud impacts finish the chosen soul");check(e.achievement.cloudSoul!=dirty,"Actual soul provenance accepts clean and rejects player-damaged cloud kill");
    }
    static void cancel(Native950BQueenBlackDragonEncounter e,boolean despawn){
        e.startTimeStop(client.player);ticks(1);suppressSouls(e);NPC caster=e.caster;check(caster!=null&&e.stopLine>0&&e.stopCharge>=0,"Actual time-stop caster has begun warning");
        if(despawn)e.battle.remove(caster);else{client.move(caster.transform(0,1,0));client.npc(caster,2);ticks(1);damage(caster);world.nativeCombat().stop(client.player);check(caster.isDead(),"Actual combat kills the charging soul");}
        ticks(1);check(e.stopCharge<0&&e.caster==null,"Native time-stop charging cancels");check(e.achievement.cancelledTimeStop!=despawn,"Caster combat death qualifies; despawn never qualifies");
    }
    static void stop(Native950BQueenBlackDragonEncounter e,boolean wall,boolean lethal,boolean revive){
        client.move(e.battle.tile(module.ENTRY));e.startTimeStop(client.player);ticks(15);suppressSouls(e);
        if(revive){client.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1277));client.player.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));Native950DefensiveAcceptance.ready(client.player);Native950DefensiveAcceptance.cast(client,"immortality");}else ticks(1);
        ticks(1);check(e.frozen()&&Native950BossStatus.timeStopped(client.player),"Seventeen real ticks complete the warning and freeze player");
        e.hit(client.player,e.attacks.attack("Cloud"));check(!e.heldHits.isEmpty(),"Native attack is stored while time stops");
        if(wall)e.firewall(client.player);
        int remaining=(int)(e.stopUntil-e.fight.now());ticks(Math.max(0,remaining-1));check(!e.achievement.fullTimeStop,"Last frozen tick has not yet committed full survival");
        client.player.setHitpoints(lethal||revive?1:50000);Native950BossSeamAcceptance.tick(1);
        check(e.heldHits.isEmpty()&&!e.frozen(),"Expiry actually resolves all stored hits");check(e.achievement.fullTimeStop==!lethal,"Only surviving the final delayed hit commits full time-stop receipt");
        if(lethal)check(client.player.isDead(),"Delayed native damage really kills player");
        if(revive)check(!client.player.isDead()&&client.player.getHitpoints()>1,"Real Immortality rescues delayed lethal damage and counts as survival");
        if(wall)check(e.achievement.firewallHit,"Queued real firewall resolves into hit failure before future completion");
    }
    static void finish(Native950BQueenBlackDragonEncounter e){
        check(!e.complete,"Mechanics alone cannot finish QBD");Native950BossStatus.clearAll(client.player);client.player.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);client.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(861));attack(e);damage(e.queen);check(e.unguarded&&e.phase==4,"Actual last phase unlocks final artefact");WorldObject last=e.artefacts[3].object();client.object(last,1,last.getId());ticks(30);check(e.complete&&!e.queen.isDead()&&e.queen.getId()==15509,"Encrypted final artefact completes live Queen encounter");
    }
    // 0 all clean,1 contaminated soul,2 siphon,3 caster despawn,4 delayed death,
    // 5 early completion,6 queued firewall,7 practice,8 reset,9 zero firewall,10 Immortality.
    static void scenario(int mode)throws Exception{
        String name="qbdma"+mode;login(name);Native950BQueenBlackDragonEncounter e=null;int expected=8;
        try{
            e=enter(mode==7);phaseFour(e);check(mask()==0,"No mastery awards before accepted final artefact");
            if(mode==0||mode==7){cloudKill(e,false);cancel(e,false);stop(e,false,false,false);expected=mode==7?0:15;}
            if(mode==1)cloudKill(e,true);
            if(mode==2){NPC soul=spawnSoul(e);e.siphon=true;ticks(80);e.siphon=false;check(soul.isDead()&&e.achievement.cloudSoul,"Actual Queen life siphon satisfies Wiki's documented exception");expected=10;}
            if(mode==3)cancel(e,true);
            if(mode==4){stop(e,false,true,false);check(mask()==0,"Lethal queued damage awards no mastery");return;}
            if(mode==5){e.startTimeStop(client.player);ticks(1);check(e.stopCharge>=0&&!e.achievement.fullTimeStop,"Incomplete time-stop has no survival receipt");}
            if(mode==6){stop(e,true,false,false);expected=1;}
            if(mode==8){stop(e,false,false,false);e.reset(e.fight);e.nextAttack=Long.MAX_VALUE;ticks(13);check(!e.achievement.fullTimeStop,"Production reset discards prior attempt survival");phaseFour(e);}
            if(mode==9){client.move(e.battle.tile(module.tile(1439,6372)));e.firewall(client.player);ticks(1);client.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1277));client.player.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));Native950DefensiveAcceptance.ready(client.player);Native950DefensiveAcceptance.cast(client,"barricade");int hp=client.player.getHitpoints();Native950BossSeamAcceptance.tick(1);check(e.achievement.firewallHit&&client.player.getHitpoints()==hp,"Actual connected firewall blocked by Barricade still fails no-hit condition");expected=0;}
            if(mode==10){stop(e,false,false,true);expected=9;}
            finish(e);check(mask()==expected,"Exact QBD mastery mask mode="+mode+" expected="+expected+" actual="+mask());
            byte[] journal=Native950FeatureState.stored(client.player).get(Native950AchievementEvents.TAG);e.activate(client.player,3);check(Arrays.equals(journal,Native950FeatureState.stored(client.player).get(Native950AchievementEvents.TAG)),"Repeat artefact cannot alter achievement journal");
            Native950BossInstances.leave(client.player);close();login(name);check(mask()==expected,"Full save/relog preserves QBD mastery mask "+expected);
        }finally{if(client!=null)close();if(e!=null&&!e.battle.closed())e.battle.close();}
    }
    static void run(Path root)throws Exception{
        Native950BossHooks.preload();module=(Native950BQueenBlackDragon)Native950BossRegistry.module("queen-black-dragon");module.verifyCacheBindings();content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());Files.createDirectories(root);saves=new Native950SaveStore(Files.createTempDirectory(root,"save-"));bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));world.addAuthoredNpc(bank,null,0);world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        for(int i=0;i<11;i++)scenario(i);check(Native950BossHooks.failures().isEmpty(),"No native callback errors: "+Native950BossHooks.failures());
    }
    public static void main(String[] args){try{System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.9));world=Native950World.getInstance();world.manualTicksForTest(true);world.execute(()->{run(Paths.get(args[1]));return null;}).get(900,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementQbdMasteryAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable t){System.out.println("FAIL after "+checks);t.printStackTrace();System.exit(1);}}
}
