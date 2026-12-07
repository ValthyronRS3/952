package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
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

/** Encrypted entry and combat deaths, native phase timers/defences, and isolated full character saves. */
public final class Native950AchievementAmbassadorAcceptance {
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
        Native950BossAminishiAcceptance.prepare(c.player);c.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1277));c.player.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));c.player.getAppearence().generateAppearenceData();clients.add(c);return c;
    }
    private static void close(Native950BossSeamAcceptance.Client c){world.releaseForTest(c.session);c.released=true;c.channel.finishAndReleaseAll();clients.remove(c);}
    private static void ticks(int n){for(int i=0;i<n;i++){for(Native950BossSeamAcceptance.Client c:clients)if(!c.player.isDead())c.player.setHitpoints(50000);Native950BossSeamAcceptance.tick(1);}}
    private static int earned(Player p){Native950Achievements.refresh(p);int mask=0;for(int i=0;i<3;i++)if(Native950Achievements.complete(p,1613+i))mask|=1<<i;return mask;}
    private static void damage(Native950BossSeamAcceptance.Client c,NPC n){Native950BossAminishiAcceptance.damage(world,c,n);}
    private static void halt(Native950ShadowReefAmbassador e){e.f.setNextAttack(100000);e.firstBeam=Long.MAX_VALUE;for(Native950BossSeamAcceptance.Client c:clients)world.nativeCombat().stop(c.player);}
    private static void move(Native950BossSeamAcceptance.Client c,Native950ShadowReefRun r,int x,int y){c.move(r.tile(new WorldTile(x,y,1)));}
    private static Native950ShadowReefRun enter(Native950BossSeamAcceptance.Client c,boolean story){
        c.object(Native950BossSeamAcceptance.objectAt(5999,module.ENTRANCE),1,5999);ticks(10);Native950BossAminishiAcceptance.reply(c,story?18:13);ticks(5);
        Native950ShadowReefRun r=module.of(c.player);check(r!=null&&r.progress.story==story,"Encrypted Sail dialogue creates requested mode");
        c.move(r.tile(new WorldTile(5474,9115,2)));ticks(2);c.npc(r.leviathan.f.npc(),2);ticks(3);check(r.leviathan.started,"Encrypted Leviathan Attack is accepted");world.nativeCombat().stop(c.player);r.leviathan.f.setNextAttack(100000);damage(c,r.leviathan.f.npc());ticks(3);
        move(c,r,5284,9130);ticks(2);c.npc(r.taraket.f.npc(),2);ticks(3);check(r.taraket.started,"Encrypted Taraket Attack is accepted");world.nativeCombat().stop(c.player);r.taraket.nextRift=r.taraket.nextConsume=Long.MAX_VALUE;
        for(int i=0;i<2;i++){r.taraket.f.setNextAttack(100000);damage(c,r.taraket.f.npc());ticks(9);}r.taraket.f.setNextAttack(100000);damage(c,r.taraket.f.npc());ticks(3);
        check(r.progress.bosses==3,"Actual prerequisite boss deaths unlock Ambassador");return r;
    }
    private static void start(Native950BossSeamAcceptance.Client c,Native950ShadowReefRun r){move(c,r,5413,9184);ticks(2);c.npc(r.ambassador.f.npc(),2);ticks(3);halt(r.ambassador);check(r.ambassador.started,"Encrypted Ambassador Attack begins attempt");}
    private static void holeWave(Native950ShadowReefAmbassador e,Native950BossSeamAcceptance.Client a,boolean barricade){
        e.blackHoles();check(e.holes.size()==e.players().size(),"Owner spawns one real black hole per present player");ticks(13);
        if(barricade){Native950DefensiveAcceptance.ready(a.player);Native950DefensiveAcceptance.cast(a,"barricade");check(Native950DefensiveAbilities.effectRemaining(a.player,10)>0,"Encrypted Barricade activates before explosion");}else ticks(1);
        int before=a.player.getHitpoints();Native950BossSeamAcceptance.tick(1);
        check(e.holes.isEmpty(),"Actual fifteen-tick explosion consumes every black hole");
        check(barricade?a.player.getHitpoints()==before:a.player.getHitpoints()<before,"Explosion applies "+(barricade?"zero Barricade damage":"real damage"));
    }
    private static void beams(Native950ShadowReefAmbassador e,Native950BossSeamAcceptance.Client damager,boolean destroy){
        e.beginBeams();check(e.fragments.size()==6&&e.f.invulnerable(),"Native phase creates six protected-boss sinister fragments");
        NPC fragment=e.fragments.get(0);world.nativeCombat().abilityHit(damager.player,fragment,10,false);check(!fragment.isDead(),"Damaging an intact fragment is not a destruction");
        if(destroy){damage(damager,fragment);check(fragment.isDead(),"Teammate actually destroys a fragment through combat");}
        ticks(80);halt(e);check(!e.beams&&e.fragments.isEmpty()&&!e.f.invulnerable(),"Timed absorption removes surviving fragments without combat deaths");
    }
    private static void finish(Native950ShadowReefAmbassador e,Native950BossSeamAcceptance.Client a){
        check(earned(a.player)==0,"Conditions alone never award before Ambassador death");damage(a,e.f.npc());ticks(3);
        check(e.done&&e.f.npc().isDead()&&e.run.progress.bosses==7,"Actual combat death commits Ambassador completion");
    }
    // mode 0: four, 1: three, 2: team failures, 3: whole-attempt reset, 4: Story, 5: practice, 6: personal lifecycle.
    private static void scenario(String name,int mode)throws Exception{
        Native950BossSeamAcceptance.Client a=login(name,1),b=null,c=null;
        try{
            Native950ShadowReefRun r=enter(a,mode==4);boolean group=mode==2||mode==6;
            if(group){b=login(name+"b",2);c=login(name+"c",3);check(Native950BossInstances.join(b.player,module.KEY,a.name)&&Native950BossInstances.join(c.player,module.KEY,a.name),"Damager and observer join actual group session");move(b,r,5415,9184);move(c,r,5430,9204);}
            start(a,r);Native950ShadowReefAmbassador e=r.ambassador;if(mode==5)r.battle.setPractice(true);
            if(mode==2){
                world.nativeCombat().abilityHit(b.player,e.f.npc(),100,false);
                // Keep B alone in the arena so the real flame owner must target the teammate.
                a.move(r.tile(module.ARRIVAL));c.move(r.tile(module.ARRIVAL));e.flame();ticks(8);
                check(!e.flames.isEmpty()&&!e.flameStacks.isEmpty(),"Teammate takes actual periodic Black Stone Flames damage");
                move(a,r,5393,9168);move(c,r,5430,9204);beams(e,b,true);finish(e,a);
                check(earned(a.player)==0&&earned(b.player)==0,"Teammate fragment kill and flame damage invalidate both team conditions");check(earned(c.player)==0,"Non-damaging group observer earns nothing");
            }else if(mode==6){
                // C remains outside both nearby holes. Move away from its own source before it detonates.
                for(int i=0;i<2;i++){
                    move(c,r,5430,9204);e.blackHoles();move(c,r,5392,9204);ticks(15);halt(e);
                }
                world.nativeCombat().abilityHit(b.player,e.f.npc(),100,false);
                a.move(r.tile(module.ARRIVAL));ticks(1);move(a,r,5413,9184);ticks(1);
                // The dispatcher death event is the actual callback fan-out; no helper receipt is called directly.
                Native950BossCombat.playerDied(b.player);
                Native950BossSeamAcceptance.Client old=a;close(old);a=login(name,1);
                check(Native950BossInstances.rejoin(a.player,module.KEY),"Full logout/relog rejoins still-active group attempt");move(a,r,5413,9184);ticks(2);halt(e);
                world.nativeCombat().abilityHit(a.player,e.f.npc(),100,false);beams(e,a,false);finish(e,a);
                check(earned(a.player)==3&&earned(b.player)==3,"Arena departure/logout and death callback discard each player's explosion count");check(earned(c.player)==0,"Out-of-radius nonparticipant gains no personal or boss awards");
            }else{
                int waves=mode==1?3:4;for(int i=0;i<waves;i++)holeWave(e,a,mode==0&&i==3);
                if(mode==1){e.blackHoles();NPC hole=e.holes.keySet().iterator().next();move(a,r,5392,9168);check(!a.player.withinDistance(hole,19),"Fourth black hole is outside actual explosion radius");ticks(13);int hp=a.player.getHitpoints();Native950BossSeamAcceptance.tick(1);check(e.holes.isEmpty()&&a.player.getHitpoints()==hp,"Out-of-radius fourth explosion resolves without a player hit");}
                if(mode==3){
                    e.flame();ticks(8);beams(e,a,true);a.move(r.tile(module.ARRIVAL));ticks(2);check(!e.started,"Empty arena resets entire attempt");start(a,r);e=r.ambassador;
                }
                if(mode==0){
                    // Only accepted damage fails Happy Trails: genuine Barricade also blocks a native flame tick.
                    e.flame();ticks(5);Native950DefensiveAcceptance.ready(a.player);int hp=a.player.getHitpoints();Native950DefensiveAcceptance.cast(a,"barricade");
                    check(!e.flames.isEmpty()&&a.player.getHitpoints()==hp,"Actual Black Stone Flames hit blocked to zero preserves no-damage condition");move(a,r,5393,9168);ticks(3);move(a,r,5430,9168);
                }
                beams(e,a,false);finish(e,a);int expected=mode==4||mode==5?0:mode==1||mode==3?3:7;
                check(earned(a.player)==expected,"Exact mode/boundary/reset achievement mask: "+name+" -> "+expected+", actual="+earned(a.player));
            }
            int expected=earned(a.player);byte[] before=Native950FeatureState.stored(a.player).get(Native950AchievementEvents.TAG);e.died(e.f,a.player);
            check(Arrays.equals(before,Native950FeatureState.stored(a.player).get(Native950AchievementEvents.TAG)),"Duplicate death callback cannot alter the journal");
            check(!Native950Achievements.complete(a.player,1616),"Deferred keeper achievement is never synthesized");a.healthy(name);close(a);a=login(name,1);check(earned(a.player)==expected,"Full save/relog restores exact Ambassador completion mask");
        }finally{if(b!=null&&clients.contains(b))close(b);if(c!=null&&clients.contains(c))close(c);if(clients.contains(a))close(a);}
    }
    private static void run(Path root)throws Exception{
        module=(Native950BTheShadowReef)Native950BossRegistry.module("the-shadow-reef");module.verifyCacheBindings();content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());Files.createDirectories(root);saves=new Native950SaveStore(Files.createTempDirectory(root,"test-save-"));
        Native950BossRandom.overrideForTests(()->Native950BossRandom.seeded(9503));world.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);
        for(int i=0;i<7;i++)scenario("ambach"+i,i);
        check(Native950BossHooks.failures().isEmpty(),"Boss callback failure ledger stays empty: "+Native950BossHooks.failures());Native950BossRandom.overrideForTests(null);
    }
    public static void main(String[] args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");Cache.initFlatReadOnly(Paths.get(args[0]));world=Native950World.getInstance();world.manualTicksForTest(true);world.execute(()->{run(Paths.get(args[1]));return null;}).get(600,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementAmbassadorAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable t){System.out.println("FAIL after "+checks);t.printStackTrace();System.exit(1);}}
}
