package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Existing enrage and aggregate counters audited through their owning completion callbacks. */
public final class Native950AchievementProgressionAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static boolean done(Player p,int id){Native950Achievements.refresh(p);return Native950Achievements.complete(p,id);}
    private static void enrage()throws Exception{
        for(int id=1410;id<=1415;id++)try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            int threshold=Native950AchievementDefinitions.get(id).completion.get(0).target;
            Native950BossEnrage.set(f.player,"telos",threshold);check(!done(f.player,id),"Selecting Telos enrage cannot award "+id);
            Native950BossEnrage.completed(f.player,"telos",threshold-1);check(!done(f.player,id),"Telos one percent short "+id);
            Native950BossEnrage.completed(f.player,"telos",threshold);check(done(f.player,id),"Actual completed-enrage record reaches tier "+id);
            Native950BossEnrage.set(f.player,"telos",0);Native950FeatureState.capture(f.player).commit(f.player);
            check(done(f.player,id),"Telos best kill survives selected-enrage reset/save "+id);
        }
        for(int id=3135;id<=3140;id++)try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            int threshold=Native950AchievementDefinitions.get(id).completion.get(0).target;
            Native950BZamorakFight fight=new Native950BZamorakFight(null,null,null,Native950BZamorakRules.Mode.HARD,threshold);fight.team=2;
            Native950BZamorakRewards.completed(fight,Collections.singletonList(f.player),100);check(!done(f.player,id),"Group kill cannot award solo Zamorak tier "+id);
            fight=new Native950BZamorakFight(null,null,null,Native950BZamorakRules.Mode.HARD,threshold-1);fight.team=1;
            Native950BZamorakRewards.completed(fight,Collections.singletonList(f.player),100);check(!done(f.player,id),"Zamorak one percent short "+id);
            fight=new Native950BZamorakFight(null,null,null,Native950BZamorakRules.Mode.HARD,threshold);fight.team=1;
            Native950BZamorakRewards.completed(fight,Collections.singletonList(f.player),100);check(done(f.player,id),"Actual solo kill record reaches tier "+id);
            Native950FeatureState.capture(f.player).commit(f.player);check(done(f.player,id),"Solo best enrage persists "+id);
        }
    }
    private static void bossTotals()throws Exception{
        Map<Integer,Native950AchievementKillCountersAcceptance.Counter> owners=Native950AchievementKillCountersAcceptance.counters();
        for(int id=1434;id<=1439;id++)try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Native950AchievementDefinitions.Condition condition=Native950AchievementDefinitions.get(id).completion.get(0);
            int a=condition.ids[0],b=condition.ids[1],half=(condition.target-1)/2;
            check(owners.containsKey(a)&&owners.containsKey(b),"Native aggregate counter owners exist");
            owners.get(a).seed(f.player,half);owners.get(b).seed(f.player,condition.target-1-half);
            check(!done(f.player,id),"Cross-boss total one short "+id);
            owners.get(a).kill(f.player);check(done(f.player,id),"Actual credited kill completes aggregate total "+id);
            Native950FeatureState.capture(f.player).commit(f.player);check(done(f.player,id),"Cross-boss total survives restore "+id);
        }
    }
    private static void clues()throws Exception{
        Native950Clues.verifyCacheBindings();
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Native950NpcView view=new Native950NpcView(null,null);java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("npcView");field.setAccessible(true);field.set(f.input,view);
            for(int id=432;id<=441;id++){
                Native950CluesAcceptance.reset(f);Native950CluesAcceptance.seed(f,(id-432)%Native950Clues.STEPS.length,2);
                Native950Clues.State s=Native950Clues.read(f.player);int threshold=Native950AchievementDefinitions.get(id).completion.get(0).target;
                s.completed=threshold-1;Native950FeatureState.put(f.player,Native950Clues.FEATURE_TAG,Native950Clues.encode(s));
                check(!done(f.player,id),"Treasure total one trail short "+id);
                Native950CluesAcceptance.solve(f,view);
                check(Native950Clues.read(f.player).completed==threshold&&done(f.player,id),"Actual final clue step awards treasure tier "+id);
                check(!Native950Clues.complete(f.player,()->true,b->0)&&Native950Clues.read(f.player).completed==threshold,"Replayed finished trail cannot increment total");
                Native950CluesAcceptance.save(f);check(done(f.player,id),"Treasure tier survives actual feature codec "+id);
            }
        }
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{enrage();bossTotals();clues();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS: 28 existing progression achievements, "+checks+" boundary/mode/callback/save checks");System.exit(0);
    }
}
