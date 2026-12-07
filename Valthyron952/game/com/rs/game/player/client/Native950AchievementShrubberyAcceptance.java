package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Native encrypted use-item inputs; the fish is retained and no hatchet or Woodcutting level is needed. */
public final class Native950AchievementShrubberyAcceptance {
    static int checks;
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static boolean done(Native950QuestTestFixture f){return Native950AchievementRegionalChainsAcceptance.done(f,354);}
    static void use(Native950QuestTestFixture f,int fish,WorldObject tree){f.run(2);f.useItemOnObject(fish,tree);f.run(5);}
    static void run()throws Exception{
        for(int fish:new int[]{345,347}){
            Native950QuestTestFixture f=new Native950QuestTestFixture("shrubbery",new WorldTile(3235,3230,0));
            try{
                f.level(Skills.WOODCUTTING,1);Native950Toolbelt.state(f.player).remove(1351);
                WorldObject tree=Native950AchievementRegionalCraftAcceptance.object(38616,3235,3232,0);
                f.approach(tree);f.give(fish,1);f.give(329,1);f.run(2);
                use(f,329,tree);check(!done(f)&&f.amount(329)==1,"Wrong fish cannot award");
                f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean handleItemOnObject(WorldObject o,Item i){return false;}});
                use(f,fish,tree);check(!done(f)&&f.amount(fish)==1,"Refused item-on-tree operation preserves fish and progress");
                f.player.getControlerManager().removeControlerWithoutCheck();
                f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean handleItemOnObject(WorldObject o,Item i){frozenReplacement(player,i);return true;}});
                use(f,fish,tree);check(!done(f)&&f.amount(fish)==1,"Controller replacing selected fish cannot award on stale identity");
                f.player.getControlerManager().removeControlerWithoutCheck();
                Native950AchievementShrubbery.use(f.player,new WorldObject(tree.getId(),tree.getType(),tree.getRotation(),tree.getX(),tree.getY(),1),f.slot(fish),fish);
                check(!done(f),"Wrong-plane target cannot award");
                use(f,fish,tree);check(done(f)&&f.amount(fish)==1&&f.amount(1519)==0,"Actual herring use completes without consuming fish or chopping willow");
                byte[] before=Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG);use(f,fish,tree);
                check(Arrays.equals(before,Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG)),"Repeated use is idempotent");
                f=f.relog("shrub-saved");check(done(f)&&f.amount(fish)==1,"Achievement and retained fish survive full save/relog");
            }finally{f.close();}
        }
    }
    static void frozenReplacement(com.rs.game.player.Player p,Item original){
        int slot=p.getInventory().getItems().getThisItemSlot(original.getId());p.getInventory().getItems().set(slot,new Item(original.getId(),original.getAmount()));
    }
    public static void main(String[]a){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementShrubberyAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}
