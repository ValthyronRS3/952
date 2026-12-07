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

/** Encrypted entrance/join/Attack, owned attacks, actual deaths and isolated full saves.
 * Levels, gear, heal ticks, fixed random rolls and large registered ability damage are explicit fixtures. */
public final class Native950AchievementKalphiteKingAcceptance {
    static int checks;static Native950World world;static Native950Content content;static Native950SaveStore saves;
    static NPC bank;static Native950BKalphiteKing module;static final List<Native950BossSeamAcceptance.Client> clients=new ArrayList<>();
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    static void ticks(int n){for(int i=0;i<n;i++){for(Native950BossSeamAcceptance.Client c:clients)if(!c.player.isDead())c.player.setHitpoints(50000);Native950BossSeamAcceptance.tick(1);}}
    static Native950BossSeamAcceptance.Client login(String name,int index)throws Exception{
        Native950BossSeamAcceptance.Client c=new Native950BossSeamAcceptance.Client(world,name,index,new int[]{31+index,57,91,123},module.OUTSIDE,content,saves,bank);
        for(int skill=0;skill<25;skill++)Native950KingBlackDragonAcceptance.level(c.player,skill,99);
        c.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1277));c.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(882,10000));c.player.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));c.player.getAppearence().generateAppearenceData();c.player.getCombatDefinitions().setAutoRetaliate(false);clients.add(c);ticks(1);return c;
    }
    static void close(Native950BossSeamAcceptance.Client c){world.releaseForTest(c.session);c.released=true;c.channel.finishAndReleaseAll();clients.remove(c);}
    static WorldObject door(){WorldObject o=Native950BossSeamAcceptance.objectAt(82014,new WorldTile(2971,1657,0));check(o!=null,"Cache-authored KK entrance exists");return o;}
    static Native950BKalphiteKingEncounter enter(Native950BossSeamAcceptance.Client a){
        a.object(door(),1,82014);Native950BossInstanceWindowAcceptance.startOpen(a);ticks(12);Native950BossInstances.Session s=Native950BossInstances.of(a.player);check(s!=null&&module.KEY.equals(s.key()),"Encrypted Enter builds a real KK session");
        for(NPC n:s.battle().npcs())if(n.getId()>=16697&&n.getId()<=16699){Native950BKalphiteKingEncounter e=(Native950BKalphiteKingEncounter)s.battle().fight(n).encounter();halt(e);return e;}throw new AssertionError("No King");
    }
    static void halt(Native950BKalphiteKingEncounter e){e.next=Long.MAX_VALUE;e.fight.setNextAttack(100000);for(Native950BossSeamAcceptance.Client c:clients)world.nativeCombat().stop(c.player);}
    static void contact(Native950BossSeamAcceptance.Client c,Native950BKalphiteKingEncounter e){c.move(e.fight.battle().tile(new WorldTile(2975,1757,0)));ticks(3);}
    static void start(Native950BossSeamAcceptance.Client c,Native950BKalphiteKingEncounter e){contact(c,e);c.npc(e.fight.npc(),2);ticks(1);check(world.nativeCombat().engagedTarget(c.player)==e.fight.npc(),"Encrypted Attack engages native King");world.nativeCombat().abilityHit(c.player,e.fight.npc(),100,false,Hit.HitLook.RANGE_DAMAGE,1);halt(e);}
    static int mask(Player p){Native950Achievements.refresh(p);int result=0;for(int i=0;i<4;i++)if(Native950Achievements.complete(p,3721+i))result|=1<<i;return result;}
    static void kill(Native950BossSeamAcceptance.Client c,Native950BKalphiteKingEncounter e){
        Native950BossStatus.clearAll(c.player);e.fight.setUntargetable(false);e.barricadeUntil=e.immortalityUntil=0;e.aura=0;
        for(int i=0;i<40&&!e.fight.npc().isDead();i++)world.nativeCombat().abilityHit(c.player,e.fight.npc(),1000000,false,Hit.HitLook.RANGE_DAMAGE,1);
        check(e.fight.npc().isDead(),"Registered combat damage really kills the King");ticks(2);
    }
    static void joined(Native950BossSeamAcceptance.Client c,Native950BossSeamAcceptance.Client a,Native950BKalphiteKingEncounter e){c.object(door(),2,82014);ticks(12);c.text(a.name);ticks(4);check(Native950BossInstances.of(c.player)==e.fight.battle().session(),"Encrypted Join admits actual teammate");start(c,e);}
    static void bomb(Native950BKalphiteKingEncounter e,Player victim,String name,boolean avoid){
        e.changeForm(1);e.execute(name,victim);check(!e.orbs.isEmpty(),"Owned "+name+" creates real orange bombs");
        if(avoid)for(Native950BossSeamAcceptance.Client c:clients)c.move(e.fight.battle().tile(new WorldTile(2961,1747,0)));
        ticks(18);halt(e);check(e.orbs.isEmpty(),"Owned orange bombs resolve on their real timers");
    }
    // 0 clean, 1..3 orange variants, 4 charge, 5 wall impale, 6 burrow, 7 fatal beetle,
    // 8 rescue, 9 four people, 10 five/one leaves, 11 practice, 12 respawn, 13 zero-damage bomb.
    static void scenario(int mode)throws Exception{
        String name="kkach"+mode;Native950BossSeamAcceptance.Client a=login(name,1);List<Native950BossSeamAcceptance.Client> group=new ArrayList<>();group.add(a);
        Native950BKalphiteKingEncounter e=null;
        try{
            e=enter(a);int people=mode==9?4:mode==10?5:mode==7||mode==8?2:1;
            for(int i=2;i<=people;i++){Native950BossSeamAcceptance.Client c=login(name+"p"+i,i);group.add(c);joined(c,a,e);}start(a,e);
            check(mask(a.player)==0,"No award before real King completion");int expected=15;
            if(mode==0){bomb(e,a.player,"Wrack",true);contact(a,e);e.hit(a.player,e.attacks.attack("Incendiary"));check(!e.achievement.bomb,"Ranged Incendiary is not an orange Bomb");}
            if(mode>=1&&mode<=3){bomb(e,a.player,new String[]{"Wrack","Combust","Wild Magic"}[mode-1],false);expected=13;}
            if(mode==4){e.changeForm(0);e.charge(a.player);ticks(6);halt(e);expected=11;check(e.achievement.charge,"Real charge path lands");}
            if(mode==5){e.hit(a.player,e.attacks.attack("Wall impale"));expected=11;}
            if(mode==6){e.dig(a.player);ticks(12);halt(e);expected=7;}
            if(mode==7){Player victim=group.get(1).player;e.fight.setTarget(victim);e.beetlejuice(victim);victim.setHitpoints(20);Native950BossSeamAcceptance.tick(12);check(victim.isDead(),"Actual delayed Beetlejuice kills a teammate");halt(e);expected=14;}
            if(mode==8){Native950BossSeamAcceptance.Client rescuer=group.get(1);rescuer.npc(e.fight.npc(),2);ticks(1);e.fight.setTarget(a.player);e.beetlejuice(a.player);Native950DefensiveAcceptance.ready(rescuer.player);Native950DefensiveAcceptance.cast(rescuer,"provoke");check(e.fight.target()==rescuer.player,"Encrypted Provoke redirects Beetlejuice");ticks(3);Native950DefensiveAcceptance.cast(rescuer,"resonance");Native950BossSeamAcceptance.tick(8);halt(e);check(!rescuer.player.isDead()&&!Native950DefensiveAbilities.resonance(rescuer.player),"Real Resonance is consumed while rescuing the lethal hit");}
            if(mode==10){Native950BossInstances.leave(group.get(4).player);ticks(2);check(!e.fight.battle().partyAtMost(a.player,4),"Fifth teammate still counts after leaving");expected=0;}
            if(mode==11){e.fight.battle().setPractice(true);expected=0;}
            if(mode==12){bomb(e,a.player,"Wrack",false);kill(a,e);check(mask(a.player)==13,"First failed-bomb attempt awards other conditions");ticks(125);check(!e.fight.npc().isDead(),"Native respawn creates the next combat life");halt(e);ticks(5);start(a,e);}
            if(mode==14){Native950BossSeamAcceptance.Client outsider=login(name+"out",2);group.add(outsider);Native950BossFight.Result refused=e.hit(outsider.player,e.attacks.attack("Wrack"));check(!refused.applied()&&!e.achievement.bomb,"Actual foreign-instance Bomb refusal cannot fail the owner attempt");}
            if(mode==13){Native950DefensiveAcceptance.ready(a.player);Native950DefensiveAcceptance.cast(a,"barricade");int hp=a.player.getHitpoints();Native950BossFight.Result zero=e.hit(a.player,e.attacks.attack("Wrack"));check(zero.applied()&&!zero.missed()&&zero.lifePoints()==0&&a.player.getHitpoints()==hp,"Actual Barricade blocks a connected Bomb to zero damage");expected=13;}
            contact(a,e);kill(a,e);check(mask(a.player)==expected,"Exact achievement mask mode="+mode+" expected="+expected+" actual="+mask(a.player));
            if(mode==9)for(Native950BossSeamAcceptance.Client c:group)check(mask(c.player)==15,"Each of four actual contributors receives clean team awards");
            byte[] journal=Native950FeatureState.stored(a.player).get(Native950AchievementEvents.TAG);Native950BossRewards.death(e.fight.npc(),a.player);check(Arrays.equals(journal,Native950FeatureState.stored(a.player).get(Native950AchievementEvents.TAG)),"Duplicate ordinary death reward cannot rewrite the journal");
            for(int i=group.size()-1;i>0;i--)close(group.remove(i));Native950BossInstances.leave(a.player);close(a);group.clear();a=login(name,1);group.add(a);check(mask(a.player)==expected,"Full character save/relog retains KK mask "+expected);
        }finally{for(Native950BossSeamAcceptance.Client c:new ArrayList<>(group))if(clients.contains(c))close(c);if(e!=null&&!e.fight.battle().closed())e.fight.battle().close();}
    }
    static void retaliation(int kind)throws Exception{
        String name="kkret"+kind;Native950BossSeamAcceptance.Client a=login(name,1);Native950BKalphiteKingEncounter e=null;
        try{e=enter(a);start(a,e);e.changeForm(1);
            if(kind==0){Native950DefensiveAcceptance.ready(a.player);Native950DefensiveAcceptance.cast(a,"reflect");}
            else if(kind==1)Native950LunarCombat.armVengeance(a.player);
            else{a.player.getPrayer().setPrayerBook(true);a.player.getPrayer().setPrayerpoints(990);a.player.setPrayerDelay(0);a.player.getPrayer().switchPrayer(11,false);check(a.player.getPrayer().usingPrayer(1,11),"Deflect Magic actually active");java.lang.reflect.Field r=Native950BossBattle.class.getDeclaredField("random");r.setAccessible(true);r.set(e.fight.battle(),Native950BossRandom.scripted(.9,0,.9));}
            e.fight.npc().setHitpoints(1);Native950BossFight.Result hit=e.hit(a.player,e.attacks.attack("Wrack"));check(hit.applied()&&!hit.missed(),"Actual orange Bomb resolves for retaliation route "+kind);ticks(1);
            check(e.fight.npc().isDead(),"Real retaliation kills the King route="+kind);check(mask(a.player)==13,"Accepted Bomb failure precedes retaliatory completion route="+kind+" mask="+mask(a.player));
        }finally{close(a);if(e!=null&&!e.fight.battle().closed())e.fight.battle().close();}
    }
    static void run(Path root)throws Exception{
        Native950BossHooks.preload();module=(Native950BKalphiteKing)Native950BossRegistry.module("kalphite-king");module.verifyCacheBindings();content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());Files.createDirectories(root);saves=new Native950SaveStore(Files.createTempDirectory(root,"save-"));bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));world.addAuthoredNpc(bank,null,0);
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);for(int i=0;i<15;i++)scenario(i);for(int i=0;i<3;i++)retaliation(i);check(Native950BossHooks.failures().isEmpty(),"No isolated native callback errors: "+Native950BossHooks.failures());
    }
    public static void main(String[] args){try{System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.9));world=Native950World.getInstance();world.manualTicksForTest(true);world.execute(()->{run(Paths.get(args[1]));return null;}).get(900,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementKalphiteKingAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable t){System.out.println("FAIL after "+checks);t.printStackTrace();System.exit(1);}}
}
