package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementDoubleMovementAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static boolean done(Native950QuestTestFixture f){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,1848);}
    private static void run()throws Exception{
        for(int[] order:new int[][]{{47926,47929},{47930,47927}}){
            Native950QuestTestFixture f=new Native950QuestTestFixture("double-read",new WorldTile(3217,3258,0));
            try{
                for(int id:order)f.give(id,1);check(!done(f),"Owning both codices grants no achievement");
                f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}});
                f.itemOption(f.slot(order[0]),1);f.run(2);check(f.amount(order[0])==1&&!done(f),"Refused codex consumption cannot unlock");
                f.player.getControlerManager().removeControlerWithoutCheck();f.itemOption(f.slot(order[0]),1);f.run(2);
                check(f.amount(order[0])==0&&!done(f),"One real learned upgrade leaves achievement incomplete");
                f=f.relog("double-half");check(!done(f),"Half-completed checklist persists");
                f.give(order[0],1);f.itemOption(f.slot(order[0]),1);f.run(2);check(f.amount(order[0])==1&&!done(f),"Duplicate codex remains and does not count twice");
                f.itemOption(f.slot(order[1]),1);f.run(2);check(f.amount(order[1])==0&&done(f),"Both distinct actual codices complete achievement");
                f=f.relog("double-full");check(done(f),"Full unlock survives real relog");
            }finally{f.close();}
        }
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: Double movement achievement, "+checks+" codex input and relog checks");System.exit(0);
    }
}
