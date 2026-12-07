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

/** Real native fight, sweep scheduler, mitigation, immunity, death receipt and saved journal. */
public final class Native950AchievementLeviathanAcceptance {
    static int checks;static Native950World world;static Native950BTheShadowReef module;
    static Native950BossSeamAcceptance.Client[] clients;
    static void check(boolean yes,String why){checks++;if(!yes)throw new AssertionError(why);System.out.println("ok "+checks+" "+why);}
    static boolean done(Player p,int id){Native950Achievements.refresh(p);return Native950Achievements.complete(p,id);}
    static void noAwards(Player p,String why){for(int id:new int[]{1579,1581,1582})check(!done(p,id),why+" task "+id);}
    static void ticks(int n){for(int i=0;i<n;i++){for(Native950BossSeamAcceptance.Client c:clients)if(!c.released&&!c.player.isDead())c.player.setHitpoints(50000);Native950BossSeamAcceptance.tick(1);}}
    static void halt(Native950ShadowReefLeviathan e){e.f.setNextAttack(1000000);e.healing=Long.MAX_VALUE;for(Native950BossSeamAcceptance.Client c:clients)if(!c.released)world.nativeCombat().cancelAttack(c.player);}
    static Native950ShadowReefLeviathan fresh(boolean story,boolean group){
        for(Native950BossSeamAcceptance.Client c:clients){Native950BossInstances.leave(c.player);Native950BossStatus.clearAll(c.player);Native950Abilities.reset(c.player);}ticks(2);
        module.create(clients[0].player,story,false);ticks(3);Native950ShadowReefRun r=module.of(clients[0].player);
        if(group)for(int i=1;i<clients.length;i++)check(Native950BossInstances.join(clients[i].player,module.KEY,clients[0].name),"Group member joins "+i);
        for(int i=0;i<(group?clients.length:1);i++)clients[i].move(r.tile(new WorldTile(5471+i*2,i==0?9113:9111,2)));
        ticks(2);Native950ShadowReefLeviathan e=r.leviathan;clients[0].npc(e.f.npc(),2);ticks(1);halt(e);
        check(e.started&&!e.done,"Encrypted Attack starts fresh "+(story?"Story":"normal")+" attempt");return e;
    }
    static void sweep(Native950ShadowReefLeviathan e,int hits){
        clients[0].move(e.run.tile(new WorldTile(5471,9113,2)));halt(e);
        for(int i=0;i<hits/2;i++){e.sweep();ticks(13);halt(e);}
        if(hits%2!=0){e.sweep();ticks(7);clients[0].move(e.run.tile(new WorldTile(5471,9111,2)));ticks(6);halt(e);}
    }
    static void regenerate(Native950ShadowReefLeviathan e,int hp){
        e.f.npc().setHitpoints(hp);int guard=0;
        while(e.f.lifePoints()<e.f.maxLifePoints()&&guard++<200){e.healing=e.f.now();ticks(1);}
        check(e.f.lifePoints()==e.f.maxLifePoints(),"Actual periodic regeneration reaches full from "+hp*10+" LP");halt(e);
    }
    static void stun(Native950ShadowReefLeviathan e,Native950BossSeamAcceptance.Client c){
        c.move(e.run.tile(new WorldTile(5471,9106,2)));e.pools=true;e.poolTick=e.f.now();ticks(1);e.pools=false;halt(e);
    }
    static void kill(Native950ShadowReefLeviathan e){
        clients[0].move(e.run.tile(new WorldTile(5471,e.north?9113:9099,2)));ticks(1);halt(e);
        Native950BossAminishiAcceptance.damage(world,clients[0],e.f.npc());ticks(5);
        check(e.done&&(e.run.progress.bosses&1)!=0,"Actual native combat kill commits boss completion");
    }
    static void run(Native950World w,Native950SaveStore store)throws Exception{
        world=w;module=(Native950BTheShadowReef)Native950BossRegistry.module("the-shadow-reef");
        Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC banker=NPC.createNative950Diagnostic(394,new WorldTile(3217,3257,0));w.addAuthoredNpc(banker,null,0);
        clients=new Native950BossSeamAcceptance.Client[3];
        for(int i=0;i<3;i++){clients[i]=new Native950BossSeamAcceptance.Client(w,"levach"+i,i+1,new int[]{17+i,3,8,5},module.EXIT,content,store,banker);prepare(clients[i].player);}
        Native950BossRandom.overrideForTests(()->Native950BossRandom.seeded(95031));w.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);ticks(3);
        for(int[] row:new int[][]{{1579,43498},{1581,43499},{1582,43501}}){Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(row[0]).completion.get(0);check(c.kind==Native950AchievementDefinitions.Kind.VARBIT&&c.ids[0]==row[1]&&c.target==1,"Cache condition "+row[0]);}
        Native950ShadowReefLeviathan e=fresh(false,false);
        e.died(e.f,clients[0].player);noAwards(clients[0].player,"Forged alive callback refuses awards");

        e=fresh(false,false);sweep(e,7);regenerate(e,19000);stun(e,clients[0]);check(clients[0].player.isStunned(),"Real pool applies stun");Native950BossStatus.clearAll(clients[0].player);kill(e);
        noAwards(clients[0].player,"Seven hits, exact half health and cleared stun all fail");

        e=fresh(false,false);sweep(e,8);regenerate(e,18999);e.resetFight();e.begin(clients[0].player);halt(e);stun(e,clients[0]);Native950BossStatus.clearAll(clients[0].player);kill(e);
        noAwards(clients[0].player,"Reset discards sweep and regeneration receipts");

        e=fresh(true,false);sweep(e,8);regenerate(e,9499);kill(e);noAwards(clients[0].player,"Story mode excludes all three achievements");

        e=fresh(false,true);sweep(e,8);regenerate(e,18999);
        // Real logout keeps the shared attempt alive. A replacement Player cannot erase its account's failure.
        Native950BossSeamAcceptance.Client old=clients[0];w.releaseForTest(old.session);old.released=true;
        clients[0]=new Native950BossSeamAcceptance.Client(w,old.name,old.index,new int[]{37,3,8,5},module.EXIT,content,store,banker);prepare(clients[0].player);
        check(Native950BossInstances.rejoin(clients[0].player,module.KEY),"Actual released player rejoins the same active group run");clients[0].move(e.run.tile(new WorldTile(5471,9113,2)));ticks(2);halt(e);
        // Exact callback path is tested without ending the fixture; the native lethal path is covered below.
        Native950BossCombat.playerDied(clients[1].player);
        check(Native950BossInstances.leave(clients[2].player),"Third member leaves active attempt");ticks(2);
        check(Native950BossInstances.rejoin(clients[2].player,module.KEY),"Third member rejoins active attempt");clients[2].move(e.run.tile(new WorldTile(5475,9113,2)));ticks(2);halt(e);
        world.nativeCombat().abilityHit(clients[1].player,e.f.npc(),100,false);world.nativeCombat().abilityHit(clients[2].player,e.f.npc(),100,false);
        clients[1].player.setCreationDate(Utils.currentTimeMillis()-100L*60*60*1000);Native950DeathLedger.acknowledge(clients[1].player);clients[1].player.setHitpoints(1);
        Native950BossFight.Result lethal=e.f.hit(clients[1].player,e.run.attack("Leviathan lethal fixture",Native950BossAttack.Type.TYPELESS,10000,10000).build());
        check(lethal.applied()&&lethal.killed()&&clients[1].player.isDead(),"Real boss damage executes native lethal player callback");kill(e);
        for(Native950BossSeamAcceptance.Client c:clients)noAwards(c.player,"Logout, death callback or leave cannot restore eligibility");
        w.releaseForTest(clients[1].session);clients[1].released=true;
        clients[1]=new Native950BossSeamAcceptance.Client(w,"levguest",2,new int[]{39,3,8,5},module.EXIT,content,store,banker);prepare(clients[1].player);

        e=fresh(false,true);Native950DefensiveAcceptance.ready(clients[0].player);Native950DefensiveAcceptance.cast(clients[0],"barricade");int hp=clients[0].player.getHitpoints();
        e.sweep();for(int i=0;i<7;i++)Native950BossSeamAcceptance.tick(1);
        check(clients[0].player.getHitpoints()==hp,"Real Barricade blocks the first accepted sweep hit");ticks(6);halt(e);sweep(e,6);
        // Only A took eight head sweeps. B contributes damage, then actually suffers the poison-head stun.
        world.nativeCombat().abilityHit(clients[1].player,e.f.npc(),100,false);regenerate(e,18999);
        Native950DefensiveAcceptance.ready(clients[0].player);Native950DefensiveAcceptance.cast(clients[0],"anticipation");
        stun(e,clients[0]);check(!clients[0].player.isStunned()&&Native950Abilities.stunImmune(clients[0].player),"Actual Anticipation immunity prevents poison-head stun");
        stun(e,clients[1]);check(clients[1].player.isStunned(),"Unprotected contributor is actually stunned");Native950BossStatus.clearAll(clients[1].player);
        kill(e);Player a=clients[0].player,b=clients[1].player,c=clients[2].player;
        check(done(a,1579)&&done(a,1581)&&done(a,1582),"Eight pre-modifier sweeps, full recovery and immunity complete all three");
        check(!done(b,1579)&&done(b,1581)&&!done(b,1582),"Group contributor shares regeneration, not another player's sweep or immunity");
        noAwards(c,"Undamaging spectator receives no completion");
        byte[] before=Native950FeatureState.stored(a).get(Native950AchievementEvents.TAG);e.died(e.f,a);check(Arrays.equals(before,Native950FeatureState.stored(a).get(Native950AchievementEvents.TAG)),"Duplicate death callback cannot mutate achievement journal");
        Native950Save base=Native950Skilling.containers(a).saveSnapshot(a.getUsername(),a.getX(),a.getY(),a.getPlane());Native950Save saved=Native950PlayerBinder.capture(a,base,1234);
        java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);
        Native950Save loaded=(Native950Save)decode.invoke(null,Native950SaveStore.encode(saved),saved.username());
        Native950BossInstances.leave(a);w.releaseForTest(clients[0].session);clients[0].released=true;
        clients[0]=new Native950BossSeamAcceptance.Client(w,"levsaved",1,new int[]{41,3,8,5},module.EXIT,content,store,banker);
        clients[0].clearInventory();Native950Skilling.containers(clients[0].player).restore(loaded);Native950PlayerBinder.restore(clients[0].player,loaded);
        for(int id:new int[]{1579,1581,1582})check(done(clients[0].player,id),"Full save codec restores task "+id);
        check(Native950BossHooks.failures().isEmpty(),"Boss callback failure ledger is empty");
        for(Native950BossSeamAcceptance.Client q:clients){q.healthy("Leviathan achievements");Native950BossInstances.leave(q.player);w.releaseForTest(q.session);q.released=true;}Native950BossRandom.overrideForTests(null);
    }
    static void prepare(Player p){Native950BossAminishiAcceptance.prepare(p);for(int i=0;i<25;i++)Native950KingBlackDragonAcceptance.level(p,i,99);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1277));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));p.getAppearence().generateAppearenceData();p.getCombatDefinitions().setAutoRetaliate(false);}
    public static void main(String[] args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World w=Native950World.getInstance();w.manualTicksForTest(true);Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-ach-leviathan-"));w.execute(()->{run(w,store);return null;}).get(600,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementLeviathanAcceptance "+checks+" checks");System.exit(0);}catch(Throwable t){System.out.println("FAIL after "+checks);t.printStackTrace();System.exit(1);}}
}
