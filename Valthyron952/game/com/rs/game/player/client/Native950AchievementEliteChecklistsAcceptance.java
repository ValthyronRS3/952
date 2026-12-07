package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** All29 real randomly selected miniboss actors, production combat deaths and persisted individual checklist bits. */
public final class Native950AchievementEliteChecklistsAcceptance {
    private static int checks;
    private static Native950World world;
    private static Native950Content content;
    private static Native950SaveStore saves;
    private static NPC banker;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static void tick(int n){Native950BossSeamAcceptance.tick(n);}
    private static Native950BossSeamAcceptance.Client login(String name,int index)throws Exception{
        Native950BossSeamAcceptance.Client c=new Native950BossSeamAcceptance.Client(world,name,index,new int[]{19+index,31,43,59},new WorldTile(3217,3257,0),content,saves,banker);
        Native950AchievementEliteDungeonKillsAcceptance.prepare(c);return c;
    }
    private static int count(Player p,int task){Map<Integer,Integer> journal=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG));int total=0;for(int step=0;step<(task==1501?13:16);step++)total+=journal.getOrDefault(task<<16|step,0)>0?1:0;return total;}
    private static boolean step(Player p,int task,int step){return Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG)).getOrDefault(task<<16|step,0)>0;}
    private static Object enter(Native950BossSeamAcceptance.Client c,int task,boolean story,int required){
        Native950BossInstances.leave(c.player);tick(2);
        int size=task==1501?13:16,seed=Native950AchievementEliteDungeonKillsAcceptance.seed(size,required);
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(seed/2147483648D,.5));
        WorldTile outside=task==1501?Native950BDragonkinLaboratory.EXIT:Native950BTheShadowReef.EXIT;
        WorldTile entrance=task==1501?Native950BDragonkinLaboratory.ENTRANCE:Native950BTheShadowReef.ENTRANCE;
        int objectId=task==1501?111737:5999;
        c.move(outside);tick(3);WorldObject entry=Native950BossSeamAcceptance.objectAt(objectId,entrance);check(entry!=null,"Real entrance for "+task);
        c.object(entry,1,objectId);tick(10);Native950BossAminishiAcceptance.reply(c,story?18:13);tick(5);
        Object run=task==1501?((Native950BDragonkinLaboratory)Native950BossRegistry.module("dragonkin-laboratory")).of(c.player):((Native950BTheShadowReef)Native950BossRegistry.module("the-shadow-reef")).of(c.player);
        check(run!=null,"Encrypted entry creates checklist run");return run;
    }
    private static Map<Integer,NPC> actors(Object r){return r instanceof Native950LaboratoryRun?((Native950LaboratoryRun)r).rooms.actors:((Native950ShadowReefRun)r).rooms.actors;}
    private static Native950BossBattle battle(Object r){return r instanceof Native950LaboratoryRun?((Native950LaboratoryRun)r).battle:((Native950ShadowReefRun)r).battle;}
    private static String key(Object r){return r instanceof Native950LaboratoryRun?"dragonkin-laboratory":"the-shadow-reef";}
    private static int required(int task,int step){
        int id=(task==1501?25688:26203)+step;
        if(task==1501){for(int i=0;i<Native950LaboratoryRooms.MINIS.length;i++)if(Native950LaboratoryRooms.MINIS[i][0]==id)return i;}
        else for(Map<String,String> row:Native950BossDataTable.load("the-shadow-reef","rooms.tsv"))if(Integer.parseInt(row.get("npcId"))==id)return Integer.parseInt(row.get("index"))-280;
        throw new AssertionError("Missing miniboss selection "+id);
    }
    private static void checklist(int task)throws Exception{
        Native950BossSeamAcceptance.Client a=login("check"+task,1),b=login("checkguest",2),observer=login("checkwatch",3);
        try{
            int size=task==1501?13:16,base=task==1501?200:280,idBase=task==1501?25688:26203;
            Object refused=enter(a,task,false,0);NPC n=actors(refused).get(base);Native950AchievementEliteDungeonKillsAcceptance.approach(n,a);
            battle(refused).setPractice(true);Native950AchievementEliteDungeonKillsAcceptance.kill(world,a,n);check(count(a.player,task)==0,"Practice miniboss cannot count");
            refused=enter(a,task,false,0);n=actors(refused).get(base);
            if(task==1501)((Native950LaboratoryRun)refused).rooms.defeated(base,n,true);else ((Native950ShadowReefRun)refused).rooms.defeated(base,n,true,3);
            check(count(a.player,task)==0,"Forged callback on living miniboss cannot count");
            int runs=0;
            while(count(a.player,task)<size){
                int missing=0;while(step(a.player,task,missing))missing++;
                Object r=enter(a,task,runs++%2==0,required(task,missing));
                boolean group=runs==1;
                if(group){check(Native950BossInstances.join(b.player,key(r),a.name)&&Native950BossInstances.join(observer.player,key(r),a.name),"Real group admission");tick(2);}
                for(Map.Entry<Integer,NPC> row:new ArrayList<>(actors(r).entrySet())){
                    if(row.getKey()<base)continue;n=row.getValue();int s=n.getId()-idBase;
                    if(step(a.player,task,s))continue;
                    Native950AchievementEliteDungeonKillsAcceptance.approach(n,a);
                    if(group){Native950AchievementEliteDungeonKillsAcceptance.approach(n,b,observer);Native950AchievementEliteDungeonKillsAcceptance.hurt(world,b,n);}
                    int before=count(a.player,task);Native950AchievementEliteDungeonKillsAcceptance.kill(world,a,n);
                    check(step(a.player,task,s)&&count(a.player,task)==before+1,"Actual miniboss death sets only its cache step "+n.getId());
                    byte[] saved=Native950FeatureState.stored(a.player).get(Native950AchievementEvents.TAG);
                    battle(r).fight(n).encounter().died(battle(r).fight(n),a.player);
                    check(Arrays.equals(saved,Native950FeatureState.stored(a.player).get(Native950AchievementEvents.TAG)),"Duplicate kill leaves checklist unchanged");
                    if(group){check(step(b.player,task,s),"Damaging group member receives this step");check(count(observer.player,task)==0,"Nondamaging observer receives no step");}
                    Native950Achievements.refresh(a.player);check(Native950Achievements.complete(a.player,task)==(count(a.player,task)==size),"Exact all-miniboss threshold");
                }
                if(group){Native950BossInstances.leave(b.player);Native950BossInstances.leave(observer.player);}
                if(runs==1){int partial=count(a.player,task);Native950BossInstances.leave(a.player);world.releaseForTest(a.session);a.released=true;a=login("check"+task,1);check(count(a.player,task)==partial&&partial<size,"Partial checklist survives fullsave and relog");}
                check(runs<=size,"All minibosses reachable through ordinary production selection");
            }
            Native950BossInstances.leave(a.player);world.releaseForTest(a.session);a.released=true;a=login("check"+task,1);
            Native950Achievements.refresh(a.player);check(count(a.player,task)==size&&Native950Achievements.complete(a.player,task),"Complete checklist survives fullsave and relog");
        }finally{for(Native950BossSeamAcceptance.Client c:Arrays.asList(a,b,observer)){Native950BossInstances.leave(c.player);world.releaseForTest(c.session);c.released=true;}}
    }
    public static void main(String[]args){try{
        System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        world=Native950World.getInstance();world.manualTicksForTest(true);saves=new Native950SaveStore(Files.createTempDirectory("950-ed-checklists-"));
        world.execute(()->{content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());banker=NPC.createNative950Diagnostic(3418,new WorldTile(3215,3255,0));world.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);checklist(1501);checklist(1556);check(Native950BossHooks.failures().isEmpty(),"Clean callback failure ledger "+Native950BossHooks.failures());Native950BossRandom.overrideForTests(null);return null;}).get(600,TimeUnit.SECONDS);
        System.out.println("PASS Native950AchievementEliteChecklistsAcceptance: "+checks+" checks, all29 real minibosses");System.exit(0);
    }catch(Throwable t){t.printStackTrace();System.exit(1);}}
}
