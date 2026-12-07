package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Real session entry, boss transformations and combat death receipts; test-only saves and combat damage fixtures. */
public final class Native950AchievementTaraketAcceptance {
    private static int checks;
    private static Native950World world;
    private static Native950BTheShadowReef module;
    private static Native950Content content;
    private static Native950SaveStore saves;
    private static final List<Native950BossSeamAcceptance.Client> clients=new ArrayList<>();

    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    private static Native950BossSeamAcceptance.Client login(String name,int index)throws Exception{
        NPC banker=NPC.createNative950Diagnostic(394,new WorldTile(3217,3257,0));world.addAuthoredNpc(banker,null,0);
        Native950BossSeamAcceptance.Client c=new Native950BossSeamAcceptance.Client(world,name,index,new int[]{17+index,31,43,59},module.EXIT,content,saves,banker);
        Native950BossAminishiAcceptance.prepare(c.player);clients.add(c);return c;
    }
    private static void close(Native950BossSeamAcceptance.Client c){world.releaseForTest(c.session);c.released=true;c.channel.finishAndReleaseAll();clients.remove(c);}
    private static void ticks(int count){for(int i=0;i<count;i++){for(Native950BossSeamAcceptance.Client c:clients)c.player.setHitpoints(50000);Native950BossSeamAcceptance.tick(1);}}
    private static int earned(Player p){Native950Achievements.refresh(p);int mask=0;for(int i=0;i<3;i++)if(Native950Achievements.complete(p,1596+i))mask|=1<<i;return mask;}
    private static void damage(Native950BossSeamAcceptance.Client c,NPC n){Native950BossAminishiAcceptance.damage(world,c,n);}
    private static Native950ShadowReefRun enter(Native950BossSeamAcceptance.Client c,boolean story){
        WorldObject entrance=Native950BossSeamAcceptance.objectAt(5999,module.ENTRANCE);
        check(entrance!=null,"Mapped Shadow Reef Sail entrance exists");c.object(entrance,1,5999);ticks(10);Native950BossAminishiAcceptance.reply(c,story?18:13);ticks(5);
        Native950ShadowReefRun r=module.of(c.player);check(r!=null&&r.progress.story==story,"Encrypted Sail dialogue creates requested mode");return r;
    }
    private static void leviathan(Native950BossSeamAcceptance.Client c,Native950ShadowReefRun r){
        c.move(r.tile(new WorldTile(5474,9115,2)));ticks(2);c.npc(r.leviathan.f.npc(),2);ticks(3);world.nativeCombat().stop(c.player);
        check(r.leviathan.started,"Encrypted Attack begins prerequisite Leviathan encounter");r.leviathan.f.setNextAttack(100000);damage(c,r.leviathan.f.npc());ticks(3);
        check(r.leviathan.done&&(r.progress.bosses&1)!=0,"Actual Leviathan combat death unlocks Taraket");
    }
    private static void start(Native950BossSeamAcceptance.Client c,Native950ShadowReefRun r){
        c.move(r.tile(new WorldTile(5284,9130,1)));ticks(2);c.npc(r.taraket.f.npc(),2);ticks(3);world.nativeCombat().stop(c.player);
        Native950ShadowReefTaraket e=r.taraket;e.nextRift=e.nextConsume=Long.MAX_VALUE;e.f.setNextAttack(100000);
        check(e.started&&e.east!=null&&e.west!=null,"Encrypted attack starts Taraket with both source crystals");
    }
    private static void transforms(Native950BossSeamAcceptance.Client c,Native950ShadowReefRun r){
        Native950ShadowReefTaraket e=r.taraket;
        for(int i=0;i<2;i++){
            damage(c,e.f.npc());check(e.f.lifePoints()==e.f.maxLifePoints()/2,"Production damage clamps at crystal threshold "+i);
            ticks(1);check(e.flying,"Threshold enters crystal flight "+i);ticks(8);e.f.setNextAttack(100000);
            check(e.crystals==i+1&&!e.flying,"Actual timed crystal transformation completes "+i);
        }
        check(e.bloated!=null&&e.bloated.getId()==26057&&e.carrier!=null&&e.carrier.getId()==26056,"Real transformations own exact bloated and carrier actors");
        check(earned(c.player)==0,"Living boss and both giants alone award no Taraket achievement");
    }
    private static void scenario(String name,int survivors,boolean story,boolean group,boolean wipe,boolean practice,boolean forged)throws Exception{
        Native950BossSeamAcceptance.Client a=login(name,1),b=null,observer=null;
        try{
            Native950ShadowReefRun r=enter(a,story);leviathan(a,r);
            if(group){
                b=login(name+"b",2);observer=login(name+"c",3);
                check(Native950BossInstances.join(b.player,module.KEY,a.name)&&Native950BossInstances.join(observer.player,module.KEY,a.name),"Native group admission accepts damager and observer");
                b.move(r.tile(new WorldTile(5285,9130,1)));observer.move(r.tile(new WorldTile(5286,9130,1)));
            }
            start(a,r);transforms(a,r);Native950ShadowReefTaraket e=r.taraket;
            if(wipe){
                NPC oldBloated=e.bloated,oldCarrier=e.carrier;
                a.move(r.tile(module.ARRIVAL));ticks(2);
                check(!e.started&&e.bloated==null&&e.carrier==null&&Native950BossBattle.of(oldBloated)==null&&Native950BossBattle.of(oldCarrier)==null,"Leaving arena clears prior-attempt giants and references");
                check(earned(a.player)==0,"Wiped attempt awards no survivor achievement");start(a,r);transforms(a,r);
                check(e.bloated!=oldBloated&&e.carrier!=oldCarrier,"Retry owns fresh giant instances");
            }
            if((survivors&1)==0){damage(a,e.bloated);check(e.bloated.isDead(),"Real combat kills bloated before boss");}
            if((survivors&2)==0){damage(a,e.carrier);check(e.carrier.isDead(),"Real combat kills carrier before boss");}
            if(b!=null){world.nativeCombat().abilityHit(b.player,e.f.npc(),100,false);check(Native950BossLoot.ranking(r.battle,e.f.npc()).containsKey(b.player),"Guest has actual boss damage credit");}
            check(earned(a.player)==0,"Giant deaths cannot award boss survivor achievements");
            if(practice)r.battle.setPractice(true);
            if(forged){
                check(!e.f.npc().isDead(),"Forged callback fixture keeps boss alive");e.died(e.f,a.player);
                check(earned(a.player)==0,"Alive-boss death callback cannot award achievements");return;
            }
            NPC bloated=e.bloated,carrier=e.carrier;damage(a,e.f.npc());ticks(3);
            check(e.done&&e.f.npc().isDead()&&(r.progress.bosses&2)!=0,"Actual Taraket combat death commits boss progress");
            int expected=story||practice?0:survivors==3?7:survivors;
            check(earned(a.player)==expected,"Achievement mask matches pre-death survivors and mode: "+name+" -> "+expected);
            check(e.bloated==null&&e.carrier==null&&Native950BossBattle.of(bloated)==null&&Native950BossBattle.of(carrier)==null,"Receipts survive normal post-death add cleanup");
            if(b!=null){check(earned(b.player)==expected,"Present damaging group member receives same survivor receipts");check(earned(observer.player)==0,"Present non-damaging observer receives no boss receipt");}
            byte[] journal=Native950FeatureState.stored(a.player).get(Native950AchievementEvents.TAG);e.died(e.f,a.player);
            check(Arrays.equals(journal,Native950FeatureState.stored(a.player).get(Native950AchievementEvents.TAG)),"Duplicate death callback leaves journal unchanged");
            check(!Native950Achievements.complete(a.player,1599),"Deferred timed skeleton achievement remains unawarded");
            a.healthy(name);close(a);a=login(name,1);
            check(earned(a.player)==expected,"Full character save and relog preserve exact receipt mask: "+name);
        }finally{if(b!=null&&clients.contains(b))close(b);if(observer!=null&&clients.contains(observer))close(observer);if(clients.contains(a))close(a);}
    }
    private static void run(Path root)throws Exception{
        module=(Native950BTheShadowReef)Native950BossRegistry.module("the-shadow-reef");module.verifyCacheBindings();content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        Files.createDirectories(root);saves=new Native950SaveStore(Files.createTempDirectory(root,"test-save-"));
        Native950BossRandom.overrideForTests(()->Native950BossRandom.seeded(9503));world.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);
        scenario("tarbloated",1,false,false,false,false,false);
        scenario("tarcarrier",2,false,false,false,false,false);
        scenario("tarboth",3,false,true,false,false,false);
        scenario("tarneither",0,false,false,true,false,false);
        scenario("tarstory",3,true,false,false,false,false);
        scenario("tarpractice",3,false,false,false,true,false);
        scenario("tarforged",3,false,false,false,false,true);
        check(Native950BossHooks.failures().isEmpty(),"Native boss callback failure ledger stays clean: "+Native950BossHooks.failures());
        Native950BossRandom.overrideForTests(null);
    }
    public static void main(String[] args){try{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");Cache.initFlatReadOnly(Paths.get(args[0]));
        world=Native950World.getInstance();world.manualTicksForTest(true);world.execute(()->{run(Paths.get(args[1]));return null;}).get(300,TimeUnit.SECONDS);
        System.out.println("PASS Native950AchievementTaraketAcceptance: "+checks+" checks");System.exit(0);
    }catch(Throwable t){System.out.println("FAIL after "+checks);t.printStackTrace();System.exit(1);}}
}
