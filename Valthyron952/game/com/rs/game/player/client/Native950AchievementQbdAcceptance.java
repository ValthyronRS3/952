package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;

/** Real native hits, spawned worms and travelling waves; encrypted portal and four artefacts. */
public final class Native950AchievementQbdAcceptance {
    static int checks;
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    static void tick(Player p,int n){Native950BQueenBlackDragonAcceptance.healed(p,n);}
    static boolean marked(Player p,int task){return Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301)).containsKey(task<<16);}
    static void weapon(Player p,int id){p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(id,1));p.getAppearence().generateAppearenceData();}
    static void wave(Native950BossSeamAcceptance.Client a,Native950BQueenBlackDragonEncounter e,boolean avoid){
        e.firewall(a.player);int gap=e.walls.get(0).gap;
        a.move(e.battle.tile(Native950BQueenBlackDragon.tile(avoid?gap:gap==1436?1440:1436,6364)));
        tick(a.player,21);check(e.walls.isEmpty(),"Actual wave traverses platform");
    }
    static void worms(Native950World world,Native950BossSeamAcceptance.Client a,Native950BQueenBlackDragonEncounter e,int count){
        e.nextWorm=Long.MAX_VALUE;
        for(int i=0;i<count;i++){
            e.worm(a.player);tick(a.player,6);
            NPC worm=null;for(NPC n:e.battle.npcs())if(n.getId()==15464&&!n.isDead()&&!n.hasFinished()){worm=n;break;}
            check(worm!=null,"Mechanic spawns live grotworm");
            worm.setHitpoints(1);world.nativeCombat().abilityHit(a.player,worm,100000,false,Hit.HitLook.RANGE_DAMAGE,1);tick(a.player,2);
            check(worm.isDead()||worm.hasFinished(),"Native combat kills grotworm");
        }
    }
    static void run(Native950World world,Native950SaveStore store)throws Exception{
        Native950BossHooks.preload();world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));world.addAuthoredNpc(bank,null,0);
        Native950BQueenBlackDragon module=(Native950BQueenBlackDragon)Native950BossRegistry.module(Native950BQueenBlackDragon.KEY);
        for(int mode=0;mode<3;mode++){
            Native950BossSeamAcceptance.Client a=new Native950BossSeamAcceptance.Client(world,"qbd-ach"+mode,mode+1,new int[]{17,23,29,31},Native950BQueenBlackDragon.OUTSIDE,content,store,bank);
            try{
                for(int skill=0;skill<25;skill++)Native950KingBlackDragonAcceptance.level(a.player,skill,99);
                a.player.getCombatDefinitions().setAutoRetaliate(false);weapon(a.player,mode==0?861:24338);
                a.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(24336,10000));
                if(mode==2)module.enter(a.player,true);else{
                    WorldObject portal=Native950BossSeamAcceptance.objectAt(70812,new WorldTile(1200,6498,0));a.object(portal,2,70812);
                }
                tick(a.player,14);Native950BQueenBlackDragonEncounter e=module.encounter(a.player);check(e!=null,"Native encounter entered");
                e.nextAttack=Long.MAX_VALUE;tick(a.player,15);
                world.nativeCombat().abilityHit(a.player,e.queen,10,false,Hit.HitLook.RANGE_DAMAGE,1);
                check(!marked(a.player,1384),"One royal hit cannot award");
                if(mode==0){
                    wave(a,e,true);check(e.achievement.safeWaves==1,"Avoided wave counts");
                    e.stopUntil=e.fight.now()+50;wave(a,e,false);
                    check(e.achievement.safeWaves==1&&!e.heldHits.isEmpty(),"Expired wave waits for frozen hits to resolve");
                    tick(a.player,31);check(e.achievement.safeWaves==1&&e.heldHits.isEmpty(),"Deferred damage excludes its original wave");
                    e.reset(e.fight);e.nextAttack=Long.MAX_VALUE;tick(a.player,15);
                    check(e.achievement.safeWaves==0&&e.achievement.worms==0&&!e.achievement.started,"Reset clears all attempt evidence");
                    world.nativeCombat().abilityHit(a.player,e.queen,10,false,Hit.HitLook.RANGE_DAMAGE,1);
                }
                for(int i=0;i<19;i++)wave(a,e,true);
                check(!marked(a.player,1383),"Nineteen waves insufficient");
                wave(a,e,false);check(!marked(a.player,1383),"Damaging wave excluded");
                wave(a,e,true);check(marked(a.player,1383)==(mode!=2),"Twentieth safe wave awards without killing; practice excluded");
                for(int phase=1;phase<=4;phase++){
                    a.move(e.battle.tile(Native950BQueenBlackDragon.ENTRY));tick(a.player,2);
                    if(mode==0&&phase>1)weapon(a.player,24338);
                    e.queen.setHitpoints(1);world.nativeCombat().abilityHit(a.player,e.queen,100000,false,Hit.HitLook.RANGE_DAMAGE,1);
                    check(e.unguarded&&e.phase==phase,"Actual lethal hit opens phase artefact");
                    if(phase<=3)worms(world,a,e,mode==0&&phase==3?9:10);
                    check(!marked(a.player,1382)&&!marked(a.player,1384),"No kill achievements before final artefact");
                    WorldObject artefact=e.artefacts[phase-1].object();a.object(artefact,1,artefact.getId());tick(a.player,30);e.nextAttack=Long.MAX_VALUE;
                }
                check(e.complete,"Four encrypted artefacts complete fight");
                check(marked(a.player,1382)==(mode==1),"Thirty worms plus accepted kill; twenty-nine and practice denied");
                check(marked(a.player,1384)==(mode==1),"Royal crossbow throughout; last-phase swap and practice denied");
                Native950Achievements.refresh(a.player);
                for(int task:new int[]{1382,1383,1384})check(Native950Achievements.complete(a.player,task)==marked(a.player,task),"Native achievement UI reflects committed result "+task);
                int kills=Native950BossKillCount.kills(a.player,module.key());e.activate(a.player,3);
                check(Native950BossKillCount.kills(a.player,module.key())==kills,"Final artefact replay rejected");
                Native950FeatureState.capture(a.player).commit(a.player);Native950Achievements.refresh(a.player);
                check(marked(a.player,1382)==(mode==1)&&marked(a.player,1383)==(mode!=2)&&marked(a.player,1384)==(mode==1),"Earned journal survives save codec");
                check(Native950BossHooks.failures().isEmpty(),"No isolated hook failure "+Native950BossHooks.failures());
                check(Native950AchievementQbd.royal(24338)&&Native950AchievementQbd.royal(36633)&&!Native950AchievementQbd.royal(24337)&&!Native950AchievementQbd.royal(24339)&&!Native950AchievementQbd.royal(36634),"Forged and augmented bindings exclude unfinished, broken and uncharged weapons");
            }finally{world.releaseForTest(a.session);a.released=true;}
        }
    }
    public static void main(String[] args){try{
        System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.9));Native950World world=Native950World.getInstance();world.manualTicksForTest(true);
        Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-ach-qbd-"));world.execute(()->{run(world,store);return null;}).get(900,TimeUnit.SECONDS);
        System.out.println("PASS Native950AchievementQbdAcceptance: "+checks+" checks");System.exit(0);
    }catch(Throwable t){t.printStackTrace();System.exit(1);}}
}
