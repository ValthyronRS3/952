package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementRunecraftingAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static boolean step(Player p,int n){Native950Achievements.refresh(p);return p.getVarsManager().getBitValue(57699+n)==1;}
    private static void run()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            f.level(Skills.FLETCHING,110);f.level(Skills.RUNECRAFTING,110);
            int finished=0;
            for(Native950RunecraftingEternal.Weapon w:Native950RunecraftingEternal.Weapon.values()){
                f.clear();int inert=w.tiers[0];Native950Production.Recipe recipe=Native950FletchQuestAcceptance.recipe(inert);
                f.give(inert,1);check(!step(f.player,w.ordinal()*3),"Ownership cannot earn inert creation "+w);f.clear();
                for(Item i:recipe.consumed())f.give(i.getId(),i.getAmount());for(int tool:recipe.tools())f.give(tool,1);
                check(f.player.getActionManager().setAction(new Native950ProductionAction(recipe,1)),"Actual inert Fletching begins "+w);f.run(20);
                check(f.amount(inert)==1&&step(f.player,w.ordinal()*3),"Actual inert creation records step "+w);
                WorldObject altar=f.station(2478);f.give(7936,20);
                for(int tier=0;tier<6;tier++){
                    check(f.amount(w.tiers[tier])==1,"Previous actual tier is input "+w+"/"+tier);f.run(2);
                    f.useObject(w.tiers[tier],f.slot(w.tiers[tier]),(1473<<16)|5,altar);
                    for(int t=0;t<2000&&f.amount(w.tiers[tier+1])==0;t++){if(f.amount(7936)==0)f.give(7936,20);f.run(1);}
                    check(f.amount(w.tiers[tier+1])==1,"Actual imbuing produces tier "+w+"/"+(tier+1));
                    check(step(f.player,w.ordinal()*3+1),"Initial imbue is recorded "+w);
                    check(step(f.player,w.ordinal()*3+2)==(tier==5),"Only saturation earns final step "+w+"/"+tier);
                }
                finished++;check(Native950Achievements.complete(f.player,4031)==(finished==3),"All three complete weapons needed "+w);
            }
            Native950FeatureState.capture(f.player).commit(f.player);Native950Achievements.refresh(f.player);
            check(Native950Achievements.complete(f.player,4031),"Nine earned stages survive save projection");
        }
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Native950RunecraftingEternal.Weapon w=Native950RunecraftingEternal.Weapon.WAND;f.level(Skills.RUNECRAFTING,110);
            WorldObject altar=f.station(2478);f.give(Native950RunecraftingEternal.UNFINISHED,1);
            Native950RunecraftingProgress.project(f.player,w.ordinal(),0,0,w.needed(0));
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return id!=w.tiers[1];}});
            f.run(2);f.useObject(Native950RunecraftingEternal.UNFINISHED,f.slot(Native950RunecraftingEternal.UNFINISHED),(1473<<16)|5,altar);f.run(10);
            check(f.amount(w.tiers[1])==0&&!step(f.player,4),"Refused output cannot award initial imbue");
            check(f.amount(Native950RunecraftingEternal.UNFINISHED)==1&&Native950RunecraftingProgress.readAll(f.player)[6]==w.needed(0),"Finished work retained after refusal");
            f.player.getControlerManager().removeControlerWithoutCheck();f.run(2);
            f.useObject(Native950RunecraftingEternal.UNFINISHED,f.slot(Native950RunecraftingEternal.UNFINISHED),(1473<<16)|5,altar);f.run(10);
            check(f.amount(w.tiers[1])==1&&step(f.player,4)&&f.amount(7936)==0,"Retry delivers once without extra essence and earns step");
            check(!Native950Achievements.complete(f.player,4031),"One successful imbue is not the full checklist");
        }
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS: Eternal weapon achievement, "+checks+" actual creation, imbuing, refusal, retry and save checks");System.exit(0);
    }
}
