package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.player.Player;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Existing earned masterwork owners checked against the achievement evaluator. */
public final class Native950AchievementMasterworkAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static boolean done(Player p,int id){Native950Achievements.refresh(p);return Native950Achievements.complete(p,id);}
    private static void run()throws Exception{
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            check(!done(f.player,3613),"Fresh Fletch Quest is incomplete");
            Native950FletchQuestAcceptance.earned(f);
            check(done(f.player,3613),"All ten real production steps complete Fletch Quest");
            byte[] earned=Native950FeatureState.stored(f.player).get(Native950FletchingMasterwork.TAG);
            for(int missing=0;missing<10;missing++){
                Native950FeatureState.put(f.player,Native950FletchingMasterwork.TAG,null);
                for(int i=0;i<10;i++)if(i!=missing)Native950FletchingMasterwork.completed(f.player,Native950FletchingMasterwork.STEPS[i]);
                check(!done(f.player,3613),"Every distinct step required "+missing);
            }
            Native950FeatureState.put(f.player,Native950FletchingMasterwork.TAG,earned);Native950FeatureState.capture(f.player).commit(f.player);
            check(done(f.player,3613),"Earned bow unlock survives save projection");
        }
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            check(!done(f.player,4040)&&!done(f.player,4937),"Fresh armour achievements are incomplete");
            Native950CraftingMasterworkAcceptance.earned(f);
            check(done(f.player,4040)&&done(f.player,4937),"Actual ten Design/Draft/Craft upgrades complete both armour achievements");
            byte[] earned=Native950FeatureState.stored(f.player).get(Native950CraftingMasterwork.TAG);
            for(int missing=0;missing<10;missing++){
                Native950FeatureState.put(f.player,Native950CraftingMasterwork.TAG,Native950CraftingMasterwork.encode(1023^(1<<missing)));
                check(done(f.player,4040)==(missing>=5),"Magic set requires each of its five upgrades "+missing);
                check(done(f.player,4937)==(missing<5),"Ranged set requires each of its five upgrades "+missing);
            }
            Native950FeatureState.put(f.player,Native950CraftingMasterwork.TAG,earned);Native950FeatureState.capture(f.player).commit(f.player);
            check(done(f.player,4040)&&done(f.player,4937),"Earned armour unlocks survive save projection");
        }
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);
        System.out.println("PASS: Three masterwork achievements, "+checks+" evaluator checks after actual production plus existing route assertions");System.exit(0);
    }
}
