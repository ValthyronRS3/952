package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;

/** Encrypted six-laboratory admission, shared-key debit, per-form mechanics and repeatable native kill credit. */
public final class Native950BLegionesAcceptance {
    static int checks;
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args){try{
        System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.3));Native950World world=Native950World.getInstance();world.manualTicksForTest(true);
        Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-legiones-acceptance-"));
        world.execute(()->{run(world,store);return null;}).get(900,TimeUnit.SECONDS);
        System.out.println("PASS Native950BLegionesAcceptance: "+checks+" checks; six encrypted entrances, exact key debits, wiki profiles, damage gates, threshold mechanics, shared KC, restart and copied exits.");System.exit(0);
    }catch(Throwable t){t.printStackTrace();System.exit(1);}}
    static void run(Native950World world,Native950SaveStore store)throws Exception{
        Native950BossHooks.preload();Native950BLegiones module=(Native950BLegiones)Native950BossRegistry.module("legiones");check(module!=null,"Legiones registered "+Native950BossRegistry.failures());module.verifyCacheBindings();Native950BossDropTables.verify("legiones");
        Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));world.addAuthoredNpc(bank,null,0);
        Native950BossSeamAcceptance.Client a=new Native950BossSeamAcceptance.Client(world,"legiones-a",1,new int[]{51,57,61,63},Native950BLegiones.outside(0),content,store,bank);
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        try{
            a.give(28445,12);tick(2);WorldObject first=door(0);check(first!=null,"first door exists");a.object(first,1,84726);tick(2);check(Native950BossInstances.of(a.player)==null&&a.player.getInventory().getAmountOf(28445)==12,"Slayer gate consumes no key");
            Native950BKalphiteQueenAcceptance.prepare(a.player);Native950KingBlackDragonAcceptance.level(a.player,Skills.SLAYER,99);
            for(int lab=0;lab<6;lab++){
                int[] row=Native950BLegiones.LABS[lab];a.move(Native950BLegiones.outside(lab));WorldObject entrance=door(lab);check(entrance!=null,"door "+lab);
                int keys=a.player.getInventory().getAmountOf(28445);if(lab==0)a.object(entrance,1,84726);else a.itemOnObject(28445,entrance);tick(5);
                Native950BossInstances.Session s=Native950BossInstances.of(a.player);check(s!=null&&"legiones".equals(s.key()),"encrypted admission "+lab);check(a.player.getInventory().getAmountOf(28445)==keys-1,"one unified key spent "+lab);
                NPC boss=find(s,lab);check(boss!=null&&boss.getMaxHitpoints()==3000,"wiki 30000LP "+lab);Native950BossFight f=s.battle().fight(boss);Native950BLegionesEncounter encounter=(Native950BLegionesEncounter)f.encounter();
                check(Native950BossHud.shownStruct(a.player)==4937+lab,"correct Legio HUD reaches player "+lab);check(!module.restart(a.player,s,lab)&&a.player.getInventory().getAmountOf(28445)==keys-1,"cannot spawn duplicate boss "+lab);
                a.move(new WorldTile(boss.getX()-1,boss.getY(),boss.getPlane()));tick(1);a.npc(boss,2);tick(2);check(world.nativeCombat().engagedTarget(a.player)==boss,"encrypted attack "+lab);
                for(int style=0;style<4;style++){int actual=world.nativeCombat().abilityHit(a.player,boss,10,false,Native950BKalphiteQueenAcceptance.look(style),style);check(style==0||style==2?actual==0:actual>0,"style gate "+lab+":"+style);}
                for(int stage=1;stage<=3;stage++){
                    boss.setHitpoints((4-stage)*750-1);if(lab==3){encounter.cycle=2;f.setNextAttack(0);}a.player.setHitpoints(a.player.getMaxHitpoints());tick(1);check(encounter.phase==stage,"threshold "+lab+":"+stage);
                    if(lab==2)check(s.battle().npcs().size()==(stage==1?4:stage==2?5:6),"Tertius adds at threshold "+stage);
                    if(lab==3){
                        check(encounter.cycle==2&&f.nextAttackTick()<=f.now()+1,"BOSSAUTH: Quartus pull lightning is on top of his regular attacks (the due swing only waits one tick) "+stage);
                        // Boss TELEPORT is queued during combat and applied by the next player movement tick.
                        WorldTile bossAtPull=new WorldTile(boss),pull=a.player.getNextWorldTile();check(pull!=null&&!encounter.bolts.isEmpty()&&encounter.bolts.get(encounter.bolts.size()-1).tile.matches(pull)&&encounter.invulnerableUntil>f.now(),"Quartus queues pull, matching extra lightning and invulnerability "+stage);
                        tick(1);check(a.player.matches(pull)&&f.distance(a.player)<=1,"Quartus pull resolves beside boss on next movement tick "+stage+" player="+new WorldTile(a.player)+" destination="+pull+" bossAtPull="+bossAtPull+" bossNow="+new WorldTile(boss)+" distance="+f.distance(a.player));
                    }
                    if(lab==4)check(!encounter.lineObjects.isEmpty(),"Quintus line tiles exist");
                }
                if(lab==0){check(Native950BLegionesEncounter.distanceMultiplier(1)==1&&Math.abs(Native950BLegionesEncounter.distanceMultiplier(10)-.1)<1e-9,"distance damage bounds");}
                if(lab==5){encounter.lightning(f,new WorldTile(a.player));encounter.lightning(f,new WorldTile(a.player));encounter.lightning(f,new WorldTile(a.player));encounter.lightning(f,new WorldTile(a.player));check(encounter.bolts.size()==3,"Sextus oldest bolt replaced");}
                int kc=Native950BossKillCount.kills(a.player,"legiones");Native950BKalphiteQueenAcceptance.healed(a.player,3);boss.setHitpoints(1);world.nativeCombat().abilityHit(a.player,boss,100,false,Hit.HitLook.RANGE_DAMAGE,1);
                check(boss.isDead(),"native terminal death "+lab);check(Native950BossKillCount.kills(a.player,"legiones")==kc+1,"one shared family KC "+lab);check(encounter.bolts.isEmpty()&&encounter.lineObjects.isEmpty(),"hazards removed on death "+lab);
                tick(7);check(module.restart(a.player,s,lab),"restart without leaving "+lab);check(a.player.getInventory().getAmountOf(28445)==keys-2,"restart spends exactly one key "+lab);check(find(s,lab)!=boss,"restart has new encounter identity "+lab);
                WorldTile exitSource=Native950BLegiones.tile(lab==4?1192:row[2],row[3]);WorldTile mapped=s.instance().tileOf(exitSource);WorldObject exit=Native950BossSeamAcceptance.objectAt(84732+lab,mapped);check(exit!=null,"copied exit "+lab);a.move(s.instance().tileOf(Native950BLegiones.tile(row[2],row[3])));a.object(exit,2,84732+lab);tick(4);check(Native950BossInstances.of(a.player)==null&&a.player.matches(Native950BLegiones.outside(lab)),"encrypted quick exit "+lab);
            }
            a.healthy("six Legiones laboratories");check(Native950BossHooks.failures().isEmpty(),"boss hook failures "+Native950BossHooks.failures());
        }finally{world.releaseForTest(a.session);a.released=true;}
    }
    static WorldObject door(int lab){int[] a=Native950BLegiones.LABS[lab];return Native950BossSeamAcceptance.objectAt(84726+lab,Native950BLegiones.tile(a[0],a[1]));}
    static NPC find(Native950BossInstances.Session s,int lab){for(NPC n:s.battle().npcs())if(n.getId()==17149+lab)return n;return null;}
    static void tick(int n){Native950BossSeamAcceptance.tick(n);}
}
