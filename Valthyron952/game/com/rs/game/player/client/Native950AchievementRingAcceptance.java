package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import static com.rs.game.player.client.Native950DgRing.*;

/** Native upgrade quotes, token debits, exact role thresholds, and retained awards after a refund. */
public final class Native950AchievementRingAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static void run()throws Exception{
        try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("ring-tasks")){
            verify();Native950DgRingAcceptance.reset(f);Native950DgRingAcceptance.openRing(f);
            Native950DgRingAcceptance.click(f,UPGRADE[0],2);
            check(view(f.player).mode==0&&!Native950Achievements.complete(f.player,2565),"Unfunded ring upgrade cannot award");
            Native950Dungeoneering.changeTokens(f.player,2000000);
            int[] starts={0,3,12},tasks={2565,2562,2564};
            for(int family=0;family<starts.length;family++){
                Native950DgRingAcceptance.page(f,starts[family]/3+1);
                for(int n=0;n<3;n++){
                    int role=starts[family]+n;
                    if(n<2){
                        int tokens=Native950Dungeoneering.tokens(f.player);
                        Native950DgRingAcceptance.click(f,UPGRADE[n],2);
                        check(tier(f.player,role)==0&&!Native950Achievements.complete(f.player,tasks[family]),"Quote cannot award "+role);
                        Native950DgRingAcceptance.click(f,143,1);
                        check(tier(f.player,role)==10&&Native950Dungeoneering.tokens(f.player)==tokens-cost(0,true),"Bulk upgrade exact debit "+role);
                    }else{
                        for(int tier=0;tier<10;tier++){
                            Native950DgRingAcceptance.click(f,UPGRADE[n],1);
                            check(!Native950Achievements.complete(f.player,tasks[family]),"Final role incomplete until committed tier ten "+tier);
                            Native950DgRingAcceptance.click(f,143,1);
                            check(Native950Achievements.complete(f.player,tasks[family])==(tier==9),"Exact role threshold "+tasks[family]+":"+tier);
                        }
                    }
                }
            }
            check(!Native950Achievements.complete(f.player,2561)&&!Native950Achievements.complete(f.player,2563),"Missing magic roles keep mage and global achievements incomplete");
            Native950DgRingAcceptance.click(f,41,1);Native950DgRingAcceptance.click(f,7,1);
            check(total(state(f.player))==0&&Native950Dungeoneering.tokens(f.player)==2000000,"Actual refund returns exact token cost");
            Native950FeatureState.capture(f.player).commit(f.player);Native950AchievementSources.publish(f.player);
            for(int task:tasks)check(Native950Achievements.complete(f.player,task),"Previously earned ring achievement survives reset and restoration "+task);
        }
        System.out.println("PASS: Ring of Kinship achievements, "+checks+" checks / "+Native950DgRingAcceptance.inputs+" encrypted inputs");
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.exit(0);
    }
}
