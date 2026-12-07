package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Raksha, the Shadow Colossus: encrypted surface door, stairway and Security gate, solo encounter start, break-free, every
 * phase threshold, pools and siphon, energy-wave damage reduction, mind flay orbs expelled through the real NPC option,
 * shadow bombardment clouds, shadow manifestations, the phase-4 gate and grate, shadow detonation dome + fragments + Inner
 * Power, the kill (Beasts KC, solo-mode KC, projector reward, subdued form), the instance exit, and a joined duo encounter.
 * Negative control: on master Native950BRaksha does not exist, so this program fails before its first scenario.
 */
public final class Native950BRakshaAcceptance {
    static int checks;
    static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);System.out.println("ok "+(++checks)+" "+what);}
    public static void main(String[] args){try{
        System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.3));Native950World w=Native950World.getInstance();w.manualTicksForTest(true);
        Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-raksha-acceptance-"));
        w.execute(()->{run(w,store);return null;}).get(900,TimeUnit.SECONDS);
        System.out.println("PASS Native950BRakshaAcceptance: "+checks+" checks");System.exit(0);
    }catch(Throwable t){t.printStackTrace();System.exit(1);}}
    static void tick(int n){Native950BossSeamAcceptance.tick(n);}
    static void safe(Player p,int n){for(int i=0;i<n;i++){p.setHitpoints(50000);tick(1);}}
    static void reply(Native950BossSeamAcceptance.Client a,int c){Native950BAraxxorAcceptance.reply(a,c);}
    static void prepare(Player p){for(int skill=0;skill<25;skill++)Native950KingBlackDragonAcceptance.level(p,skill,99);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(861));p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(882,10000));p.getAppearence().generateAppearenceData();p.getCombatDefinitions().setAutoRetaliate(false);Native950QuestProgress.set(p,304,100,Native950QuestRewards.DELIVERED);if(Native950QuestRegistry.implementation(304)!=null)Native950QuestRegistry.implementation(304).publish(p);}
    static WorldTile free(Native950BRakshaFight e,WorldTile source){WorldTile t=e.tile(source);return Native950BossSeamAcceptance.nearestFree(t);}
    static void hit(Native950World w,Native950BossSeamAcceptance.Client a,Native950BRakshaFight e,int lp){w.nativeCombat().abilityHit(a.player,e.npc,lp,false,Hit.HitLook.RANGE_DAMAGE,1);}
    static void adjacent(Native950BossSeamAcceptance.Client a,Native950BRakshaFight e){WorldTile t=Native950BossSeamAcceptance.nearestFree(new WorldTile(e.npc.getX()-1,e.npc.getY()+2,e.npc.getPlane()));a.player.setHitpoints(50000);a.move(t);safe(a.player,1);}

    static void run(Native950World w,Native950SaveStore store)throws Exception{
        Native950BossHooks.preload();w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));w.addAuthoredNpc(bank,null,0);
        Native950BossSeamAcceptance.Client a=new Native950BossSeamAcceptance.Client(w,"rakshaa",1,new int[]{23,29,31,37},Native950BRaksha.SURFACE,content,store,bank),b=null;
        try{
            Native950BRaksha m=(Native950BRaksha)Native950BossRegistry.module("raksha");check(m!=null,"Raksha module registered "+Native950BossRegistry.failures());m.verifyCacheBindings();check(true,"pins, profiles, presentation, entrance, drops and floor verified");
            prepare(a.player);
            // ---- access
            WorldObject door=Native950BossSeamAcceptance.objectAt(Native950BRaksha.DOOR,Native950BRaksha.DOOR_TILE);check(door!=null,"surface door multiloc 118552 at 5630,2127");
            a.object(door,1,Native950BRaksha.DOOR);safe(a.player,6);check(a.player.matches(Native950BRaksha.DUNGEON),"encrypted door click descends to the oubliette stairway "+new WorldTile(a.player));
            WorldObject stairs=Native950BossSeamAcceptance.objectAt(Native950BRaksha.STAIRS,Native950BRaksha.STAIRS_TILE);check(stairs!=null,"stairway 118555");
            a.object(stairs,1,Native950BRaksha.STAIRS);safe(a.player,6);check(a.player.matches(Native950BRaksha.SURFACE),"stairway Exit returns to the surface");
            a.move(Native950BRaksha.OUTSIDE);WorldObject gate=Native950BossSeamAcceptance.objectAt(Native950BRaksha.GATE,Native950BRaksha.GATE_TILE);check(gate!=null,"Security gate 118556 at 5759,2844");
            a.object(gate,1,Native950BRaksha.GATE);safe(a.player,4);check(Native950BossInstanceWindow.isOpen(a.player),"Enter opens the 1591 instance window (1-2 players)");Native950BossInstanceWindowAcceptance.startSolo(a);safe(a.player,6);
            Native950BRakshaFight e=m.fight(a.player);check(e!=null&&!e.duo,"solo instance created");check(a.player.matches(e.tile(Native950BRaksha.ARRIVAL)),"arrival east of the gate");
            check(e.npc!=null&&e.npc.getId()==Native950BRaksha.SHACKLED&&e.phase==0,"Raksha starts shackled at the shackles");
            check(Native950BossSeamAcceptance.objectAt(Native950BRaksha.GATE_INSTANCE,e.tile(Native950BRaksha.GATE_TILE))!=null,"instance gate 118557 (Exit/Quick-exit) placed");
            // ---- break free
            a.move(free(e,new WorldTile(5776,2847,1)));safe(a.player,3);e.busyUntil=Long.MAX_VALUE;safe(a.player,1);
            check(e.phase==1&&e.npc.getId()==Native950BRaksha.RAKSHA&&e.fight.maxLifePoints()==800000,"approach breaks the chains: 800,000 LP phase 1 hp="+e.fight.maxLifePoints()+" phase="+e.phase);
            check(a.said("The flow has been interrupted! He is roused!"),"Keeper roused line");
            e.fight.setNextAttack(10000);e.busyUntil=Long.MAX_VALUE;
            adjacent(a,e);safe(a.player,1);a.npc(e.npc,2);safe(a.player,2);check(w.nativeCombat().engagedTarget(a.player)==e.npc,"encrypted Attack engages Raksha target="+w.nativeCombat().engagedTarget(a.player)+" at="+new WorldTile(a.player)+" npc="+new WorldTile(e.npc)+" msgs="+a.messages()+" refusals="+e.battle.refusalReasons());
            // ---- auto-attacks never repeat a style in melee
            int last=-1;boolean repeated=false;for(int i=0;i<8;i++){e.auto(a.player);if(e.lastStyle==last)repeated=true;last=e.lastStyle;}
            check(!repeated,"melee-range autos never repeat a style");safe(a.player,3);
            // ---- tail sweep + pools
            a.player.setHitpoints(a.player.getMaxHitpoints());int before=a.player.getHitpoints();e.tailSweep(a.player);tick(3);
            check(a.player.getHitpoints()<before,"tail sweep lands (typeless) hp "+before+"->"+a.player.getHitpoints());check(Native950BossStatus.walkRefusal(a.player)!=null,"tail sweep stuns/binds");
            check(e.livePools()==3,"three pools drip after the sweep: "+e.livePools());safe(a.player,6);
            Native950BRakshaFight.Pool pool=e.pools.get(0);pool.npc.setHitpoints(1);w.nativeCombat().abilityHit(a.player,pool.npc,1000,false,Hit.HitLook.RANGE_DAMAGE,1);safe(a.player,2);
            check(e.livePools()==2,"a destroyed pool is gone");
            // ---- energy waves: siphon and 90 % reduction
            e.npc.setHitpoints(70000);int hpBefore=e.fight.lifePoints();e.energyWaves();check(e.anima==10&&e.fight.lifePoints()==hpBefore+10000,"siphon: +5% anima and 5,000 LP per pool (anima="+e.anima+")");
            Native950BossFight.Incoming in=new Native950BossFight.Incoming(a.player,null,1000,Hit.HitLook.RANGE_DAMAGE,1,Native950BossFight.Kind.ABILITY,"fixture",false,-1);e.incoming(e.fight,in);
            check(Math.abs(in.lifePoints()-1000*0.1*(1-0.25*0.10))<0.01,"waves cut damage 90% and hide cuts 2.5% at 10% anima: "+in.lifePoints());
            safe(a.player,12);e.fight.setNextAttack(10000);e.busyUntil=Long.MAX_VALUE;
            // ---- phase 1 -> 2
            e.npc.setHitpoints(60001);adjacent(a,e);hit(w,a,e,1000);safe(a.player,2);
            check(e.phase==2&&e.fight.lifePoints()==600000,"phase 1 stops at 600,000: phase="+e.phase+" lp="+e.fight.lifePoints());check(e.livePools()==8,"eight transition pools (the waves siphoned the rest): "+e.livePools());
            check(a.said("Raksha begins to stamp the ground in anger. Watch out!"),"colossal stomp message");safe(a.player,12);e.fight.setNextAttack(10000);e.busyUntil=Long.MAX_VALUE;
            // ---- mind flay through the real Expel option
            e.mindFlay();Native950BRakshaFight.Flay flay=e.flays.get(a.player);check(flay!=null&&flay.orbs.size()==Native950BRakshaFight.orbCount(e.anima),"mind flay orbs 2 + anima/25: "+(flay==null?-1:flay.orbs.size()));
            check(Native950BossStatus.walkRefusal(a.player)!=null,"mind flay holds the player in place");
            safe(a.player,1);for(NPC orb:new ArrayList<>(flay.orbs)){a.npc(orb,1);safe(a.player,2);}
            check(e.flays.get(a.player)==null&&a.said("You expel the poisonous shadow energy from your mind."),"every orb expelled through the encrypted NPC option");
            safe(a.player,14);e.fight.setNextAttack(10000);e.busyUntil=Long.MAX_VALUE;
            // ---- bombardment leaves clouds
            int clouds=e.clouds.size();e.bombard(a.player);safe(a.player,Native950BRakshaFight.bombardCount(e.anima)*2+4);check(e.clouds.size()-clouds==Native950BRakshaFight.bombardCount(e.anima),"bombardment: 3 + anima/25 bombs, each leaves a cloud");
            e.clouds.clear();e.fight.setNextAttack(10000);e.busyUntil=Long.MAX_VALUE;
            // ---- phase 2 -> 3, manifestations
            e.npc.setHitpoints(40001);adjacent(a,e);hit(w,a,e,1000);safe(a.player,2);check(e.phase==3&&e.fight.lifePoints()==400000,"phase 2 stops at 400,000");
            safe(a.player,12);e.fight.setNextAttack(10000);e.busyUntil=Long.MAX_VALUE;e.manifest();safe(a.player,1);check(e.manifestations.size()==1&&e.manifestations.get(0).npc.getId()==Native950BRaksha.MANIFESTATION,"one shadow manifestation per player");
            int poolsNow=e.livePools(),anima=e.anima;e.step=1;e.autosDone=0;e.busyUntil=0;e.fight.setNextAttack(0);safe(a.player,1);
            check(e.anima==Math.min(100,anima+5*poolsNow)&&e.livePools()==0,"phase 3 siphons the pools as the next special begins (anima "+anima+"->"+e.anima+")");
            safe(a.player,16);e.fight.setNextAttack(10000);e.busyUntil=Long.MAX_VALUE;
            // ---- phase 3 -> 4: gate, grate, heal
            e.npc.setHitpoints(20001);adjacent(a,e);hit(w,a,e,1000);safe(a.player,2);
            check(e.transition&&e.manifestations.isEmpty()&&Native950BossSeamAcceptance.objectAt(Native950BRaksha.BLOCKER,e.tile(Native950BRaksha.BLOCKER_TILE))==null,"phase 3 ends: manifestations die and the gate opens transition="+e.transition+" phase="+e.phase+" manif="+e.manifestations.size()+" blocker="+Native950BossSeamAcceptance.objectAt(Native950BRaksha.BLOCKER,e.tile(Native950BRaksha.BLOCKER_TILE))+" lp="+e.fight.lifePoints()+" hooks="+Native950BossHooks.failures());
            check(a.said("It's too dangerous. I'll open the gates. Lure him through!"),"Keeper opens the gates");
            a.move(free(e,new WorldTile(5752,2847,1)));safe(a.player,3);
            check(e.phase==4&&!e.transition&&e.npc.matches(e.tile(Native950BRaksha.GRATE))&&e.fight.lifePoints()==400000,"Raksha trapped on the grate at 400,000 LP: phase="+e.phase+" at="+new WorldTile(e.npc)+" lp="+e.fight.lifePoints());
            safe(a.player,2);check(Native950BossSeamAcceptance.objectAt(Native950BRaksha.BLOCKER,e.tile(Native950BRaksha.BLOCKER_TILE))!=null,"gate closes behind the players");
            e.fight.setNextAttack(10000);e.busyUntil=Long.MAX_VALUE;
            // ---- shadow detonation dome, fragments, Inner Power
            e.detonation();check(e.charging&&e.shieldLeft==Native950BRakshaFight.shieldHealth(e.anima,false),"dome health 10,000 + 500 per anima %: "+e.shieldLeft);
            int lp=e.fight.lifePoints();adjacent(a,e);hit(w,a,e,1000);safe(a.player,1);int spilled=e.fragmentsSpilled;check(e.charging&&e.shieldLeft<e.shieldMax&&spilled>0&&spilled<15&&e.fight.lifePoints()==lp,"attacking the dome spills fragments without hurting Raksha: shield="+e.shieldLeft+" spilled="+spilled);
            for(int i=0;i<12&&e.charging;i++){hit(w,a,e,10000);safe(a.player,1);}
            check(!e.charging&&e.fight.lifePoints()==lp,"dome absorbs the damage and shatters shield="+e.shieldLeft+" lp="+e.fight.lifePoints()+"/"+lp);check(e.fragmentsSpilled==15,"fifteen shattered shadow anima fragments in solo: "+e.fragmentsSpilled);
            check(a.said("You interrupt Raksha's powerful attack before he could finish charging it."),"interrupt message");
            FloorItem frag=e.fragments.get(0);a.move(Native950BossSeamAcceptance.nearestFree(frag.getTile()));safe(a.player,1);
            check(e.innerPower.get(a.player)!=null&&e.innerPower.get(a.player)[0]>=1&&e.innerPowerMultiplier(a.player)>1,"walking within 3 tiles absorbs fragments into Inner Power");
            e.fight.setNextAttack(10000);e.busyUntil=Long.MAX_VALUE;
            // ---- hiding behind a hydraulic post survives the full detonation
            WorldTile hide=null;for(int[] c:new int[][]{{5736,2841},{5735,2840},{5736,2840},{5735,2841},{5737,2840},{5736,2839},{5748,2841},{5749,2840},{5736,2853},{5748,2853}}){WorldTile t=e.tile(new WorldTile(c[0],c[1],1));if(Native950BossAreas.floorFree(t,1)){a.move(t);safe(a.player,1);if(!e.fight.lineOfSight(a.player,32)){hide=t;break;}}}
            check(hide!=null,"a tile behind a hydraulic post hides the player from Raksha");
            e.fight.setNextAttack(10000);e.detonation();e.detonateAt=e.now();a.player.setHitpoints(a.player.getMaxHitpoints());tick(1);
            check(!a.player.isDead()&&a.player.getHitpoints()>0&&!e.charging,"hiding behind a post survives the full shadow detonation at "+e.source(hide));
            e.fight.setNextAttack(10000);e.busyUntil=Long.MAX_VALUE;
            // ---- the unbroken detonation kills a player in line of sight
            adjacent(a,e);e.fight.setNextAttack(10000);e.detonation();e.detonateAt=e.now();a.player.setHitpoints(a.player.getMaxHitpoints());tick(1);
            check(a.player.isDead()||a.player.getHitpoints()==0,"a full shadow detonation is instant death in line of sight hp="+a.player.getHitpoints()+" dead="+a.player.isDead()+" los="+e.fight.lineOfSight(a.player,32)+" charging="+e.charging);
            for(int i=0;i<12&&(a.player.isDead()||Native950BossInstances.of(a.player)!=null&&!e.players().contains(a.player));i++)tick(1);
            // A lone player's death resets the encounter to its shackles.
            safe(a.player,4);check(e.phase==0&&e.npc!=null&&e.npc.getId()==Native950BRaksha.SHACKLED,"death of the last player resets Raksha to his shackles");
            // ---- kill: rejoin, fast-forward to phase 4
            if(Native950BossInstances.of(a.player)==null){Native950DeathsOffice.leaveIfInside(a.player);safe(a.player,4);a.move(Native950BRaksha.OUTSIDE);a.object(gate,3,Native950BRaksha.GATE);safe(a.player,6);}
            check(m.fight(a.player)==e,"Rejoin last instance returns to the same encounter");prepare(a.player);
            a.move(free(e,new WorldTile(5776,2847,1)));safe(a.player,4);check(e.phase==1,"re-armed encounter wakes again");e.fight.setNextAttack(10000);e.busyUntil=Long.MAX_VALUE;
            for(int floor:new int[]{60001,40001,20001}){e.npc.setHitpoints(floor);adjacent(a,e);hit(w,a,e,1000);safe(a.player,14);e.fight.setNextAttack(10000);e.busyUntil=Long.MAX_VALUE;}
            a.move(free(e,new WorldTile(5752,2847,1)));safe(a.player,3);check(e.phase==4,"back in phase 4");e.fight.setNextAttack(10000);e.busyUntil=Long.MAX_VALUE;
            int kc=Native950BossKillCount.kills(a.player,"raksha"),solo=Native950BRaksha.modeKills(a.player,false);
            e.npc.setHitpoints(1);adjacent(a,e);hit(w,a,e,1000);safe(a.player,3);
            check(e.complete&&Native950BossKillCount.kills(a.player,"raksha")==kc+1,"kill credits one Beasts kill ("+kc+"->"+Native950BossKillCount.kills(a.player,"raksha")+")");
            check(Native950Achievements.complete(a.player,2951)==(e.anima==0),"Solo shadow energy challenge uses the winning attempt");
            check(Native950Achievements.complete(a.player,2952)==e.achievementPhaseOneFullAnima,"Full shadow energy must have occurred during phase one");
            check(Native950Achievements.complete(a.player,2953)&&e.achievementInnerPower.isEmpty(),"Inner Power used in a failed attempt does not disqualify the fresh winning attempt");
            check(Native950BRaksha.modeKills(a.player,false)==solo+1&&Native950BRaksha.modeKills(a.player,true)==0,"solo-mode kill tracked separately");
            WorldTile reward=e.tile(Native950BRaksha.REWARD);int atProjector=0;for(FloorItem f:World.getRegion(reward.getRegionId()).getGroundItemsSafe())if(f.getTile().matches(reward))atProjector++;
            check(atProjector>=1,"the Keeper places the reward in front of the security projector ("+atProjector+" item stacks)");
            check(a.said("The Keeper places a reward in front of the security projector."),"projector loot is announced (loot is not on the corpse)");
            check(a.said("Well done. I will return Raksha to his confinement."),"Keeper confinement line");
            safe(a.player,12);/* the death sequence 33700 lasts 13 ticks before the subdued form */boolean subdued=false;for(NPC n:e.battle.npcs())if(n.getId()==Native950BRaksha.SUBDUED)subdued=true;check(subdued,"Raksha lies subdued after the kill");
            safe(a.player,14);check(e.phase==0&&e.npc!=null&&e.npc.getId()==Native950BRaksha.SHACKLED,"Keeper returns Raksha to his confinement for another attempt");
            WorldObject exit=Native950BossSeamAcceptance.objectAt(Native950BRaksha.GATE_INSTANCE,e.tile(Native950BRaksha.GATE_TILE));a.move(free(e,new WorldTile(5757,2847,1)));a.object(exit,2,Native950BRaksha.GATE_INSTANCE);safe(a.player,4);
            check(Native950BossInstances.of(a.player)==null&&a.player.matches(Native950BRaksha.OUTSIDE),"Quick-exit leaves to the antechamber outside the gate");
            // ---- duo encounter: second player joins, 1,600,000 LP
            b=new Native950BossSeamAcceptance.Client(w,"rakshab",2,new int[]{41,43,47,53},Native950BRaksha.OUTSIDE,content,store,bank);prepare(b.player);
            a.object(gate,1,Native950BRaksha.GATE);safe(a.player,4);Native950BossInstanceWindowAcceptance.awaitWindow(a);Native950BossInstanceWindowAcceptance.press(a,21);Native950BossInstanceWindowAcceptance.startOpen(a);safe(a.player,6);Native950BRakshaFight d=m.fight(a.player);check(d!=null&&d.duo,"duo instance created");
            b.object(gate,2,Native950BRaksha.GATE);safe(b.player,6);b.text("rakshaa");safe(b.player,6);check(m.fight(b.player)==d,"second player joins the duo instance by name "+b.messages());
            a.move(free(d,new WorldTile(5776,2847,1)));b.move(free(d,new WorldTile(5776,2849,1)));safe(a.player,4);
            check(d.phase==1&&d.fight.maxLifePoints()==1600000,"duo Raksha has 1,600,000 LP");
            d.fight.setNextAttack(10000);d.busyUntil=Long.MAX_VALUE;d.tailSweep(a.player);safe(a.player,3);check(d.livePools()==6,"six pools per drip in duo: "+d.livePools());
            check(Native950BRakshaFight.shieldHealth(0,true)==20000,"duo dome minimum 20,000");
            // ---- free-running rotation: Raksha acts on his own for 120 ticks per phase (duo), nothing throws
            java.util.Set<String> seen=new java.util.TreeSet<>();
            for(int ph=1;ph<=3;ph++){d.busyUntil=0;d.fight.setNextAttack(0);for(int i=0;i<120;i++){a.player.setHitpoints(50000);b.player.setHitpoints(50000);tick(1);seen.add(d.phase+":"+d.step);}
                if(ph<3){d.npc.setHitpoints((ph==1?1200000:800000)/10+1);WorldTile t=Native950BossSeamAcceptance.nearestFree(new WorldTile(d.npc.getX()-1,d.npc.getY()+2,d.npc.getPlane()));a.move(t);safe(a.player,1);w.nativeCombat().abilityHit(a.player,d.npc,1000,false,Hit.HitLook.RANGE_DAMAGE,1);safe(a.player,2);}}
            check(d.phase==3&&seen.size()>=10,"free-running rotations advance through phases 1-3 ("+seen.size()+" rotation steps seen)");
            check(Native950BossHooks.failures().isEmpty(),"no hook failures while Raksha runs freely "+Native950BossHooks.failures());
            System.out.println("refusals "+d.battle.refusalReasons()+" / "+e.battle.refusalReasons());
            check(Native950BossHooks.failures().isEmpty(),"no isolated hook failures "+Native950BossHooks.failures());
            a.healthy("raksha a");b.healthy("raksha b");
        }finally{w.releaseForTest(a.session);a.released=true;if(b!=null){w.releaseForTest(b.session);b.released=true;}}
    }
}
