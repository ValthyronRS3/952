package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Actual Prifddinas planting, farmed-tree chop and native bow Make-X; elapsed growth is fixture supplied. */
public final class Native950AchievementElderAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static int step(Native950QuestTestFixture f,int n){return Native950AchievementRegionalChainsAcceptance.progress(f,648,n);}
    private static boolean done(Native950QuestTestFixture f){return Native950AchievementRegionalChainsAcceptance.done(f,648);}
    private static Native950ProductionMenu menu(Native950QuestTestFixture f)throws Exception{
        Field field=Native950Interactions.class.getDeclaredField("productionMenu");field.setAccessible(true);return (Native950ProductionMenu)field.get(f.input);
    }
    private static void bow(Native950QuestTestFixture f)throws Exception{
        f.run(2);f.useItemOnItem(946,29556);Native950ProductionMenu menu=menu(f);
        check(menu.isNativeOpen(),"Knife on elder log opens native Make-X");
        Native950ProductionUiCatalog.Category category=Native950ProductionUiCatalog.byId(menu.currentCategoryId());int ordinal=-1;
        for(int i=0;i<category.displayIds.length;i++)if(category.displayIds[i]==29736)ordinal=i;
        check(ordinal>=0,"Native category contains elder shortbow unstrung");
        f.button(1371,22,1,1+4*ordinal,29736);f.button(1371,20,1,0,-1);f.response(1370,30);f.run(10);
    }
    private static void chopClick(Native950QuestTestFixture f,WorldObject patch){
        ObjectDefinitions d=Native950Farming.definition(f.player,patch);int option=0;
        for(int i=0;i<5;i++)if(d.options[i]!=null&&d.options[i].toLowerCase().startsWith("chop"))option=i+1;
        check(option>0,"Grown elder presents a Chop option");f.objectClick(patch,option,d.id);
    }
    private static void run()throws Exception{
        Native950QuestTestFixture f=new Native950QuestTestFixture("elder-diary",new WorldTile(2268,3387,1));
        try{
            f.level(Skills.FLETCHING,90);f.level(Skills.WOODCUTTING,90);f.level(Skills.FARMING,90);f.give(946,1);f.give(29556,1);
            bow(f);check(f.amount(29736)==1&&step(f,0)==0&&step(f,1)==0,"Fletching an elder log before own harvest earns neither step");
            f.clearInventory();f.give(1359,1);f.give(946,1);
            WorldObject patch=Native950AchievementRegionalCraftAcceptance.object(93367,2270,3387,1);f.approach(patch);f.run(2);
            check(Native950Farming.isPatch(patch),"Real Prifddinas elder patch exists");
            Native950Farming.Crop crop=Native950Farming.crop(31437);
            Native950Farming.restore(f.player,Arrays.asList(Native950FarmingConstructionAcceptance.empty(patch)));Native950Farming.refresh(f.player);
            check(Native950Farming.chop(f.player,patch)&&step(f,0)==0,"Empty personal patch cannot award own log");
            f.give(crop.plantTool(),1);f.give(crop.planted(),1);f.level(Skills.FARMING,89);
            f.useItemOnObject(crop.planted(),patch);f.run(6);
            check(f.amount(crop.planted())==1&&Native950Farming.plot(f.player,patch).seedId==0,"Farming89 refuses elder planting");
            f.level(Skills.FARMING,90);f.useItemOnObject(crop.planted(),patch);f.run(6);
            check(f.amount(crop.planted())==0&&Native950Farming.plot(f.player,patch).seedId==31437,"Encrypted planting commits own elder sapling");
            Native950Farming.Plot planted=Native950Farming.plot(f.player,patch);long now=System.currentTimeMillis();
            // Preserve the actual planting's identity and ownership, advancing only elapsed growth in the fixture.
            Native950Farming.restore(f.player,Arrays.asList(new Native950Farming.Plot(planted.objectId,planted.x,planted.y,planted.plane,planted.seedId,now-crop.growMillis-1000,true,planted.compost,planted.harvestRemaining,Native950Farming.PROTECTED|(crop.cycles<<13),now)));
            Native950Farming.refresh(f.player);Native950FarmingFamilyTreeAcceptance.health(f,patch);
            check(step(f,0)==0&&!done(f),"Planting and health check do not count a log");
            Native950AchievementFarm.treeLog(f.player,new WorldObject(93367,10,0,2271,3387,1),31437,29556);
            Native950AchievementFarm.treeLog(f.player,patch,5316,29556);Native950AchievementFarm.treeLog(f.player,patch,31437,1513);
            check(step(f,0)==0,"Wrong patch, seed and log receipts excluded");
            f.level(Skills.WOODCUTTING,89);chopClick(f,patch);f.run(10);check(f.amount(29556)==0&&step(f,0)==0,"Woodcutting89 refuses own elder chop");f.level(Skills.WOODCUTTING,90);
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});
            chopClick(f,patch);f.run(150);f.player.getActionManager().forceStop();
            check(f.amount(29556)==0&&step(f,0)==0,"Refused log delivery cannot award harvest");f.player.getControlerManager().removeControlerWithoutCheck();
            chopClick(f,patch);for(int n=0;n<500&&f.amount(29556)==0;n++)f.run(1);f.player.getActionManager().forceStop();
            check(f.amount(29556)>0&&step(f,0)==1&&step(f,1)==0&&!done(f),"Real farmed elder log commits first checklist bit only");
            int logs=f.amount(29556);f=f.relog("elder-half");check(f.amount(29556)==logs&&step(f,0)==1&&!done(f),"Actual earned log and first step persist together");
            f.level(Skills.FLETCHING,89);bow(f);check(f.amount(29556)==logs&&f.amount(29736)==0&&step(f,1)==0,"Fletching89 cannot award final bit");
            f.level(Skills.FLETCHING,90);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});
            bow(f);check(f.amount(29556)==logs&&f.amount(29736)==0&&step(f,1)==0,"Refused bow transaction preserves log and final bit");f.player.getControlerManager().removeControlerWithoutCheck();
            bow(f);check(f.amount(29556)==logs-1&&f.amount(29736)==1&&done(f),"Native unstrung bow consumes harvested log and completes both bits");
            f=f.relog("elder-done");check(done(f)&&f.amount(29736)==1,"Completed achievement and bow survive full save/relog");
        }finally{f.close();}
    }
    public static void main(String[]a){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementElderAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}
