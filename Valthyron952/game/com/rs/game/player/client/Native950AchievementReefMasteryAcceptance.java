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

/** Native encrypted entry, real combat/mechanic receipts and isolated account save/relog. */
public final class Native950AchievementReefMasteryAcceptance {
    static final int[][] IDS={{3903,3904,3905},{3908},{3913,3914,3915,3916,3917}};
    static int checks;static Native950World world;static Native950BTheShadowReef module;static Native950Content content;static Native950SaveStore store;static NPC banker;
    static Native950BossSeamAcceptance.Client[] cs;
    static void check(boolean yes,String why){checks++;if(!yes)throw new AssertionError(why);System.out.println("ok "+checks+" "+why);}
    static void tick(int n){for(int i=0;i<n;i++){for(Native950BossSeamAcceptance.Client c:cs)if(!c.released&&!c.player.isDead())c.player.setHitpoints(50000);Native950BossSeamAcceptance.tick(1);}}
    static boolean done(Player p,int id){Native950Achievements.refresh(p);return Native950Achievements.complete(p,id);}
    static void awards(int player,int index,boolean... expected){for(int i=0;i<IDS[index].length;i++)check(done(cs[player].player,IDS[index][i])==expected[i],"Member"+player+" task"+IDS[index][i]+"="+expected[i]);}
    static Native950BossSeamAcceptance.Client login(String name,int index)throws Exception{
        Native950BossSeamAcceptance.Client c=new Native950BossSeamAcceptance.Client(world,name,index,new int[]{77+index,3,8,5},module.EXIT,content,store,banker);
        Native950AchievementLeviathanAcceptance.prepare(c.player);return c;
    }
    static void clean(Player p){
        TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG));
        for(int[] tasks:IDS)for(int id:tasks){journal.remove(id<<16);Native950AchievementSources.value(p,id,0,0);}
        for(int id:new int[]{1579,1581,1582,1613,1614,1615}){journal.remove(id<<16);Native950AchievementSources.value(p,id,0,0);}
        Native950FeatureState.put(p,Native950AchievementEvents.TAG,Native950AchievementEvents.encode(journal));
        Native950Abilities.reset(p);Native950BossStatus.clearAll(p);p.getPrayer().closeAllPrayers();p.getPrayer().setPrayerBook(false);p.setPrayerDelay(-1);
        p.getTemporaryAttributtes().remove("skills11.weaponPoison");Native950FeatureState.put(p,Native950WeaponPoison.TAG,null);p.getEquipment().getItems().set(Equipment.SLOT_HANDS,null);
    }
    static void halt(Native950ShadowReefBoss e){
        e.f.setNextAttack(1000000);for(Native950BossSeamAcceptance.Client c:cs)world.nativeCombat().cancelAttack(c.player);
        if(e instanceof Native950ShadowReefLeviathan)((Native950ShadowReefLeviathan)e).healing=Long.MAX_VALUE;
        if(e instanceof Native950ShadowReefTaraket){Native950ShadowReefTaraket t=(Native950ShadowReefTaraket)e;t.nextRift=t.nextConsume=Long.MAX_VALUE;}
        if(e instanceof Native950ShadowReefAmbassador){Native950ShadowReefAmbassador a=(Native950ShadowReefAmbassador)e;a.firstBeam=a.nextHand=a.nextKeepers=Long.MAX_VALUE;}
    }
    static Native950ShadowReefBoss start(int index,boolean story,boolean group){
        for(Native950BossSeamAcceptance.Client c:cs){Native950BossInstances.leave(c.player);clean(c.player);}tick(2);
        cs[0].move(module.EXIT);tick(3);WorldObject entry=Native950BossSeamAcceptance.objectAt(5999,module.ENTRANCE);check(entry!=null,"Authored Reef entry");
        cs[0].object(entry,1,5999);tick(10);Native950BossAminishiAcceptance.reply(cs[0],story?18:13);tick(5);
        Native950ShadowReefRun r=module.of(cs[0].player);check(r!=null&&r.progress.story==story,"Encrypted entry selects Story="+story);
        if(group)for(int i=1;i<cs.length;i++)check(Native950BossInstances.join(cs[i].player,module.KEY,cs[0].name),"Actual group admission "+i);
        r.progress.bosses=(1<<index)-1;Native950ShadowReefBoss e=index==0?r.leviathan:index==1?r.taraket:r.ambassador;
        WorldTile[] positions=index==0?new WorldTile[]{new WorldTile(5474,9115,2),new WorldTile(5471,9113,2),new WorldTile(5475,9111,2)}:index==1?new WorldTile[]{new WorldTile(5284,9130,1),new WorldTile(5286,9130,1),new WorldTile(5300,9138,1)}:new WorldTile[]{new WorldTile(5413,9184,1),new WorldTile(5415,9184,1),new WorldTile(5430,9204,1)};
        for(int i=0;i<(group?cs.length:1);i++)cs[i].move(r.tile(positions[i]));tick(1);cs[0].npc(e.f.npc(),2);tick(1);halt(e);check(e.started&&!e.done,"Encrypted Attack starts Reef boss "+index);
        if(group)world.nativeCombat().abilityHit(cs[1].player,e.f.npc(),100,false);return e;
    }
    static void kill(Native950ShadowReefBoss e){
        halt(e);if(e instanceof Native950ShadowReefTaraket){Native950ShadowReefTaraket t=(Native950ShadowReefTaraket)e;t.crystals=2;t.flying=false;t.finalPhase=true;}
        if(e instanceof Native950ShadowReefAmbassador){Native950ShadowReefAmbassador a=(Native950ShadowReefAmbassador)e;a.phase=3;a.beams=false;e.f.setInvulnerable(false);}
        Native950BossAminishiAcceptance.damage(world,cs[0],e.f.npc());check(e.done&&e.f.npc().isDead(),"Actual combat death commits Reef boss "+e.index);
    }
    static void relog(int index,boolean... expected)throws Exception{
        Native950BossSeamAcceptance.Client old=cs[0];Native950BossInstances.leave(old.player);world.releaseForTest(old.session);old.released=true;cs[0]=login(old.name,old.index);awards(0,index,expected);
    }
    static void move(int player,Native950ShadowReefBoss e,int x,int y){cs[player].move(e.run.tile(new WorldTile(x,y,e.index==0?2:1)));}
    static void leviathan()throws Exception{
        Native950ShadowReefLeviathan e=(Native950ShadowReefLeviathan)start(0,false,true);kill(e);awards(0,0,true,true,true);awards(1,0,true,true,true);awards(2,0,false,false,false);relog(0,true,true,true);
        e=(Native950ShadowReefLeviathan)start(0,false,true);move(0,e,5475,9111);e.breath();tick(7);kill(e);awards(0,0,false,true,true);awards(1,0,false,true,true);
        e=(Native950ShadowReefLeviathan)start(0,false,false);move(0,e,5471,9113);Native950DefensiveAcceptance.ready(cs[0].player);Native950DefensiveAcceptance.cast(cs[0],"barricade");int hp=cs[0].player.getHitpoints();e.breath();Native950BossSeamAcceptance.tick(3);check(cs[0].player.getHitpoints()==hp,"Accepted zero-damage breath under real Barricade");kill(e);awards(0,0,false,true,true);
        e=(Native950ShadowReefLeviathan)start(0,false,true);move(0,e,5475,9111);e.sweep();tick(13);kill(e);awards(0,0,true,false,true);awards(1,0,true,false,true);
        e=(Native950ShadowReefLeviathan)start(0,false,false);move(0,e,5471,9113);Native950DefensiveAcceptance.ready(cs[0].player);Native950DefensiveAcceptance.cast(cs[0],"barricade");hp=cs[0].player.getHitpoints();e.sweep();Native950BossSeamAcceptance.tick(5);check(cs[0].player.getHitpoints()==hp,"Accepted zero-damage sweep under real Barricade");kill(e);awards(0,0,true,false,true);
        e=(Native950ShadowReefLeviathan)start(0,false,true);cs[1].give(25487,1);tick(2);int slot=cs[1].player.getInventory().getItems().getThisItemSlot(25487);cs[1].itemOption(slot,1);tick(1);check(Native950WeaponPoison.tierActive(cs[1].player)==1,"Encrypted weapon poison Apply installs player buff");world.nativeCombat().abilityHit(cs[1].player,e.f.npc(),100,false);check(Native950WeaponPoison.poisonOn(cs[1].player,e.f.npc())!=null,"Real teammate ability installs weapon poison status");kill(e);awards(0,0,true,true,false);awards(1,0,true,true,false);
        e=(Native950ShadowReefLeviathan)start(0,false,false);cs[0].player.getEquipment().getItems().set(Equipment.SLOT_HANDS,new Item(41106));e.f.npc().setHitpoints(2);world.nativeCombat().abilityHit(cs[0].player,e.f.npc(),1,false);check(e.done&&e.f.npc().isDead(),"Initial Cinderbane poison hit actually kills boss");awards(0,0,true,true,false);
        e=(Native950ShadowReefLeviathan)start(0,false,false);world.nativeCombat().abilityDotHit(cs[0].player,e.f.npc(),100,false,Hit.HitLook.POISON_DAMAGE,0);check(Native950WeaponPoison.poisonOn(cs[0].player,e.f.npc())==null,"Generic poison damage is not weapon poison state");kill(e);awards(0,0,true,true,true);
        e=(Native950ShadowReefLeviathan)start(0,false,false);move(0,e,5471,9113);e.breath();tick(7);e.resetFight();e.begin(cs[0].player);halt(e);kill(e);awards(0,0,true,true,true);
        e=(Native950ShadowReefLeviathan)start(0,false,false);cs[0].give(25487,1);tick(2);slot=cs[0].player.getInventory().getItems().getThisItemSlot(25487);cs[0].itemOption(slot,1);tick(1);world.nativeCombat().abilityHit(cs[0].player,e.f.npc(),100,false);
        check(Native950WeaponPoison.poisonOn(cs[0].player,e.f.npc())!=null,"Weapon status exists before actual encounter reset");e.resetFight();e.begin(cs[0].player);halt(e);hp=e.f.npc().getHitpoints();tick(17);
        check(Native950WeaponPoison.tierActive(cs[0].player)==1&&Native950WeaponPoison.poisonOn(cs[0].player,e.f.npc())==null&&e.f.npc().getHitpoints()==hp,"Reset expires old NPC poison across its next tick while preserving the player's potion buff");Native950WeaponPoison.reset(cs[0].player);kill(e);awards(0,0,true,true,true);
    }
    static void taraket()throws Exception{
        Native950ShadowReefTaraket e=(Native950ShadowReefTaraket)start(1,false,true);NPC rift=e.rift();Native950BossFight rf=e.run.battle.fight(rift);rf.encounter().died(rf,cs[0].player);check(!rift.isDead(),"Forged living rift death remains alive");e.rifts.put(rift,e.f.now());tick(1);check(!e.rifts.containsKey(rift),"Actual rift timed expiry removes it");kill(e);awards(0,1,true);awards(1,1,true);awards(2,1,false);relog(1,true);
        e=(Native950ShadowReefTaraket)start(1,false,true);rift=e.rift();Native950BossAminishiAcceptance.damage(world,cs[2],rift);check(rift.isDead(),"Non-boss-damaging teammate defeats a real rift");kill(e);awards(0,1,false);awards(1,1,false);awards(2,1,false);
        e=(Native950ShadowReefTaraket)start(1,false,false);rift=e.rift();Native950BossAminishiAcceptance.damage(world,cs[0],rift);e.resetFight();e.begin(cs[0].player);halt(e);kill(e);awards(0,1,true);
    }
    static void flame(Native950ShadowReefAmbassador e,boolean different){
        e.flame();tick(6);check(!e.flames.isEmpty(),"First actual delayed flame placement exists");if(different)for(int i=0;i<cs.length;i++)if(e.players().contains(cs[i].player))cs[i].move(cs[i].player.transform(1,0,0));tick(2);check(e.flames.size()>=2,"Second delayed flame placement exists");halt(e);
    }
    static void ambassador()throws Exception{
        Native950ShadowReefAmbassador e=(Native950ShadowReefAmbassador)start(2,false,true);flame(e,false);kill(e);awards(0,2,true,true,true,true,true);awards(1,2,true,true,true,true,true);awards(2,2,false,false,false,false,false);relog(2,true,true,true,true,true);
        e=(Native950ShadowReefAmbassador)start(2,false,false);kill(e);awards(0,2,true,true,false,true,true);
        e=(Native950ShadowReefAmbassador)start(2,false,true);flame(e,true);e.finalPhase();halt(e);e.nextHand=Long.MAX_VALUE;tick(Native950ReefIntervention.durationTicks());check(e.flames.isEmpty(),"Completed Seiryu breath clears active flame tiles");halt(e);kill(e);awards(0,2,true,true,false,true,true);awards(1,2,true,true,false,true,true);
        e=(Native950ShadowReefAmbassador)start(2,false,false);move(0,e,5430,9204);e.blackHoles();NPC hole=e.holes.keySet().iterator().next();move(0,e,5392,9168);check(!cs[0].player.withinDistance(hole,19),"Outside black hole radius");e.holes.put(hole,e.f.now());tick(1);check(e.holes.isEmpty(),"Real out-of-radius hole expires and explodes");kill(e);awards(0,2,false,true,false,true,true);
        e=(Native950ShadowReefAmbassador)start(2,false,false);e.blackHoles();hole=e.holes.keySet().iterator().next();Native950BossFight hf=e.run.battle.fight(hole);check(Native950BossCombat.applyStatus(cs[0].player,hole,Native950BossFight.StatusKind.STUN,3),"Actual applied stun removes owned black hole");check(e.holes.isEmpty(),"Stun removal precedes any explosion");kill(e);awards(0,2,true,true,false,true,true);
        e=(Native950ShadowReefAmbassador)start(2,false,false);e.beginBeams();e.absorb();check(!e.beams&&e.fragments.isEmpty(),"Real phase absorbs live fragments");kill(e);awards(0,2,true,false,false,true,true);
        e=(Native950ShadowReefAmbassador)start(2,false,false);e.beginBeams();for(NPC n:new ArrayList<>(e.fragments))Native950BossAminishiAcceptance.damage(world,cs[0],n);e.absorb();kill(e);awards(0,2,true,true,false,true,true);
        e=(Native950ShadowReefAmbassador)start(2,false,false);e.finalPhase();halt(e);move(0,e,5392,9168);e.f.npc().setHitpoints(e.f.profile().hp);e.hand=0;e.handPulse();check(e.f.lifePoints()==e.f.maxLifePoints(),"Hand heal attempt at full health has no positive delta");kill(e);awards(0,2,true,true,false,true,true);
        e=(Native950ShadowReefAmbassador)start(2,false,true);e.finalPhase();halt(e);for(int i=0;i<cs.length;i++)move(i,e,5392+i,9168);e.f.npc().setHitpoints(e.f.profile().hp/2);int before=e.f.lifePoints();e.hand=0;e.handPulse();check(e.f.lifePoints()>before,"Actual unblocked hand energy restores HP");kill(e);awards(0,2,true,true,false,false,true);awards(1,2,true,true,false,false,true);
        e=(Native950ShadowReefAmbassador)start(2,false,true);e.finalPhase();halt(e);move(0,e,5392,9168);move(1,e,5411,9190);move(2,e,5393,9168);Native950DefensiveAcceptance.ready(cs[1].player);Native950DefensiveAcceptance.cast(cs[1],"barricade");int hp=cs[1].player.getHitpoints();e.hand=0;e.handPulse();check(cs[1].player.getHitpoints()==hp,"Teammate intercepts actual hand pulse with zero Barricade damage");kill(e);awards(0,2,true,true,false,true,false);awards(1,2,true,true,false,true,false);
        e=(Native950ShadowReefAmbassador)start(2,false,false);flame(e,true);e.beginBeams();e.absorb();e.resetFight();e.begin(cs[0].player);halt(e);flame(e,false);kill(e);awards(0,2,true,true,true,true,true);
    }
    static void retaliation(){
        for(int mode=0;mode<2;mode++)for(int mechanic=0;mechanic<3;mechanic++){
            Native950ShadowReefLeviathan e=(Native950ShadowReefLeviathan)start(0,false,false);move(0,e,5471,mechanic==2?9106:9113);
            if(mode==0)Native950LunarCombat.armVengeance(cs[0].player);else{Native950DefensiveAcceptance.ready(cs[0].player);Native950DefensiveAcceptance.cast(cs[0],"reflect");}
            e.f.npc().setHitpoints(1);
            if(mechanic==0){e.breath();tick(4);}else if(mechanic==1){e.sweep();tick(7);}else{e.pools=true;e.poolTick=e.f.now();tick(1);}
            if(mode==0){check(!e.done,"Typeless hazard does not trigger Vengeance");kill(e);}else check(e.done&&e.f.npc().isDead(),"Actual Reflect kill mechanic"+mechanic);
            awards(0,0,mechanic!=0,mechanic!=1,true);if(mechanic==2)check(!done(cs[0].player,1582),"Final poison-pool stun receipt precedes reflected death award");
            if(mode==1)check(!e.pools&&e.headPoison.isEmpty(),"Reflected death leaves pool and venom state cleared");
        }
        Native950ShadowReefLeviathan group=(Native950ShadowReefLeviathan)start(0,false,true);for(int i=0;i<cs.length;i++)move(i,group,5470+i,9106);
        Player first=group.players().get(0);int firstIndex=first==cs[0].player?0:first==cs[1].player?1:2;Native950DefensiveAcceptance.ready(first);Native950DefensiveAcceptance.cast(cs[firstIndex],"reflect");group.f.npc().setHitpoints(1);group.pools=true;group.poolTick=group.f.now();tick(1);
        check(group.done&&first.isStunned(),"First group pool victim receives stun before actual Reflect kill cleanup");for(Native950BossSeamAcceptance.Client c:cs)if(c.player!=first)check(!c.player.isStunned(),"Later snapshot member receives no post-defeat stun");check(!group.pools&&group.headPoison.isEmpty(),"Group reflected defeat leaves cleared mechanic state");
        for(int mode=0;mode<2;mode++){
            Native950ShadowReefAmbassador e=(Native950ShadowReefAmbassador)start(2,false,false);e.flame();tick(4);if(mode==0)Native950LunarCombat.armVengeance(cs[0].player);else{Native950DefensiveAcceptance.ready(cs[0].player);Native950DefensiveAcceptance.cast(cs[0],"reflect");}e.phase=3;e.f.npc().setHitpoints(1);tick(2);if(mode==0){check(!e.done,"Typeless flame does not trigger Vengeance");kill(e);}else check(e.done,"First real flame Reflect hit kills Ambassador");check(!done(cs[0].player,1614),"Actual lethal flame hit recorded before Happy Trails award");
        }
    }
    static void guards()throws Exception{
        for(int index=0;index<3;index++){
            Native950ShadowReefBoss e=start(index,true,false);kill(e);for(int id:IDS[index])check(!done(cs[0].player,id),"Story refuses "+id);
            e=start(index,false,false);e.run.battle.setPractice(true);kill(e);for(int id:IDS[index])check(!done(cs[0].player,id),"Practice refuses "+id);
            e=start(index,false,false);e.died(e.f,cs[0].player);for(int id:IDS[index])check(!done(cs[0].player,id),"Living forged callback refuses "+id);
        }
        Native950ShadowReefLeviathan e=(Native950ShadowReefLeviathan)start(0,false,true);WorldTile back=new WorldTile(cs[0].player);cs[0].move(e.run.tile(module.ARRIVAL));tick(1);cs[0].move(back);tick(1);halt(e);kill(e);awards(0,0,false,false,false);awards(1,0,true,true,true);
        e=(Native950ShadowReefLeviathan)start(0,false,true);move(0,e,5475,9111);e.breath();tick(7);Native950BossSeamAcceptance.Client old=cs[1];world.releaseForTest(old.session);old.released=true;cs[1]=login(old.name,old.index);check(Native950BossInstances.rejoin(cs[1].player,module.KEY),"Actual account rejoins ongoing attempt after logout");move(1,e,5471,9113);tick(1);world.nativeCombat().abilityHit(cs[1].player,e.f.npc(),100,false);halt(e);kill(e);awards(0,0,false,true,true);awards(1,0,false,false,false);
        e=(Native950ShadowReefLeviathan)start(0,false,true);Native950BossCombat.playerDied(cs[1].player);kill(e);awards(1,0,false,false,false);
        e=(Native950ShadowReefLeviathan)start(0,false,false);kill(e);byte[] before=Native950FeatureState.stored(cs[0].player).get(Native950AchievementEvents.TAG);e.died(e.f,cs[0].player);check(Arrays.equals(before,Native950FeatureState.stored(cs[0].player).get(Native950AchievementEvents.TAG)),"Duplicate callback preserves durable journal");
    }
    static void run(Native950World w,Native950SaveStore saves)throws Exception{
        world=w;store=saves;module=(Native950BTheShadowReef)Native950BossRegistry.module("the-shadow-reef");content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());banker=NPC.createNative950Diagnostic(394,new WorldTile(3217,3257,0));w.addAuthoredNpc(banker,null,0);
        cs=new Native950BossSeamAcceptance.Client[3];for(int i=0;i<cs.length;i++)cs[i]=login("reefmast"+i,i+1);
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.5));w.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);tick(2);
        int bit=57590;for(int[] ids:IDS)for(int id:ids){Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(id).completion.get(0);check(c.kind==Native950AchievementDefinitions.Kind.VARBIT&&c.ids[0]==bit++&&c.target==1,"Cache exact single completion bit "+id);}
        leviathan();taraket();ambassador();retaliation();guards();check(Native950BossHooks.failures().isEmpty(),"Clean callback failure ledger "+Native950BossHooks.failures());
        for(Native950BossSeamAcceptance.Client c:cs){c.healthy("Reef mastery");Native950BossInstances.leave(c.player);w.releaseForTest(c.session);c.released=true;}Native950BossRandom.overrideForTests(null);
    }
    public static void main(String[] args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World w=Native950World.getInstance();w.manualTicksForTest(true);Native950SaveStore saves=new Native950SaveStore(Files.createTempDirectory("950-ach-reef-mastery-"));w.execute(()->{run(w,saves);return null;}).get(900,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementReefMasteryAcceptance "+checks+" checks");System.exit(0);}catch(Throwable t){System.out.println("FAIL after "+checks);t.printStackTrace();System.exit(1);}}
}
