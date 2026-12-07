package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.function.IntUnaryOperator;
import java.util.function.LongSupplier;

/** Every cache-placed world safe opens through the real action before its regional checklist advances. */
public final class Native950AchievementSafesAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static void run()throws Exception{
        IntUnaryOperator rolls=Native950Safecracking.rolls;LongSupplier clock=Native950Safecracking.clock;
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Native950Safecracking.clock=()->Native950SafecrackingAcceptance.tick;
            Native950Safecracking.verify();Native950SafecrackingAcceptance.clear(f);
            Native950Safecracking.Safe first=Native950Safecracking.safes().get(0);
            WorldObject object=Native950SafecrackingAcceptance.at(f,first);
            f.level(Skills.THIEVING,first.level-1);
            Native950Safecracking.start(f.player,object,1);check(Native950Safecracking.cracking(f.player)==null,"Underlevel attempt refused");
            check(Native950AchievementEvents.decode(Native950FeatureState.stored(f.player).get(301)).isEmpty(),"Refusal writes no checklist");
            f.level(Skills.THIEVING,99);Native950Safecracking.start(f.player,object,1);
            f.player.getActionManager().forceStop();Native950SafecrackingAcceptance.run(f,5);
            check(Native950AchievementEvents.decode(Native950FeatureState.stored(f.player).get(301)).isEmpty(),"Cancelled action writes no checklist");
            int[] tasks={2913,2912,2910,2911,2914};int[] ends={10,20,30,39,48};
            int opened=0;
            for(Native950Safecracking.Safe safe:Native950Safecracking.safes()){
                Native950SafecrackingAcceptance.clear(f);object=Native950SafecrackingAcceptance.at(f,safe);
                check(Native950Safecracking.start(f.player,object,1),"Actual safe starts "+safe.id);
                Native950SafecrackingAcceptance.run(f,safe.dials*3+2);
                check(Native950Safecracking.state(f.player).remaining[safe.index]>0,"Actual safe becomes looted "+safe.id);
                check(Native950AchievementEvents.decode(Native950FeatureState.stored(f.player).get(301)).size()==++opened,"Exactly one new safe checklist entry "+safe.id);
                byte[] journal=Native950FeatureState.stored(f.player).get(301);
                Native950Safecracking.start(f.player,object,1);check(Native950Safecracking.cracking(f.player)==null,"Looted safe refuses repeat "+safe.id);
                check(Arrays.equals(journal,Native950FeatureState.stored(f.player).get(301)),"Repeat cannot add checklist progress "+safe.id);
                Native950Achievements.refresh(f.player);
                for(int i=0;i<tasks.length;i++)check(Native950Achievements.complete(f.player,tasks[i])==(safe.index>=ends[i]),"Region requires all its exact locations "+tasks[i]+" at "+safe.id);
                check(Native950Achievements.complete(f.player,2916)==(safe.index==48),"Global checklist requires all five regions");
            }
            Native950FeatureState.capture(f.player).commit(f.player);Native950AchievementSources.publish(f.player);
            for(int task:new int[]{2910,2911,2912,2913,2914,2916})check(Native950Achievements.complete(f.player,task),"Completed safe checklist survives save restore "+task);
            Native950SafecrackingAcceptance.cadence(f);Native950SafecrackingAcceptance.nativeRoute(f);Native950SafecrackingAcceptance.state(f);
        }finally{Native950Safecracking.rolls=rolls;Native950Safecracking.clock=clock;}
        System.out.println("PASS: safe achievements, "+checks+" checks; native cadence/router/state regression "+Native950SafecrackingAcceptance.checks);
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.exit(0);
    }
}
