package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

/** Real patch harvest delivery into the native herb bag, including full backpack and cleaning exceptions. */
public final class Native950FarmingHerbBagAcceptance {
    private static int checks;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" actual Farming herb-bag checks: full backpack, capacity, clean-herb bypass, controller refusal and cape notes");
    }
    private static WorldObject patch(Native950ProductionUiAcceptance.Fixture f,boolean full){
        f.player.getControlerManager().removeControlerWithoutCheck();f.clear();
        for(int s=0;s<f.player.getEquipment().getItems().getSize();s++)f.player.getEquipment().getItems().set(s,null);
        Native950FeatureState.put(f.player,Native950Dnd.TAG,null);
        f.give(Native950HerbloreBag.ITEM,1);if(full)f.give(229,27);
        WorldObject o=Native950FarmingExtrasAcceptance.object(8150,3058,3311);Native950FarmingExtrasAcceptance.approach(f,o);
        Native950Farming.Crop c=Native950Farming.crop(5291);long now=System.currentTimeMillis();
        Native950Farming.restore(f.player,Collections.singletonList(new Native950Farming.Plot(8150,3058,3311,0,5291,now-c.growMillis-1000,true,0,1,c.cycles<<13,now)));
        Native950Farming.refresh(f.player);f.run(2);return o;
    }
    private static int stored(Native950ProductionUiAcceptance.Fixture f){return Native950HerbloreBag.state(f.player).count(Native950HerbloreBag.index(199));}
    private static void harvest(Native950ProductionUiAcceptance.Fixture f,WorldObject o){check(Native950Farming.harvest(f.player,o),"Actual Farming harvest starts");f.run(8);f.player.getActionManager().forceStop();}
    private static void run()throws Exception{
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            f.level(Skills.FARMING,120);f.level(Skills.HERBLORE,99);
            WorldObject o=patch(f,true);double xp=f.xp(Skills.FARMING);harvest(f,o);
            check(stored(f)==1&&f.amount(199)==0&&f.player.getInventory().getFreeSlots()==0,"Full backpack harvest stores primary grimy herb");
            check(f.xp(Skills.FARMING)>xp&&Native950Farming.plot(f.player,o).seedId==0,"Successful bag delivery awards XP and empties patch");
            o=patch(f,true);Native950HerbloreBag.State state=Native950HerbloreBag.state(f.player);state.count(Native950HerbloreBag.index(199),state.capacity());Native950HerbloreBag.save(f.player,state);
            xp=f.xp(Skills.FARMING);harvest(f,o);check(stored(f)==50&&f.xp(Skills.FARMING)==xp&&Native950Farming.plot(f.player,o).seedId==5291,"Full compartment and backpack retain harvest and XP");
            o=patch(f,true);for(int id:Native950FarmingBoosts.ELITE[Native950FarmingBoosts.CROP])f.player.getEquipment().getItems().set(ItemDefinitions.getItemDefinitions(id).getEquipSlot(),new Item(id));
            xp=f.xp(Skills.FARMING);double herbXp=f.xp(Skills.HERBLORE);harvest(f,o);
            check(stored(f)==0&&f.amount(249)==0&&f.xp(Skills.FARMING)==xp&&f.xp(Skills.HERBLORE)==herbXp&&Native950Farming.plot(f.player,o).seedId==5291,"Auto-cleaned herbs cannot enter bag or disappear with full backpack");
            f.player.getInventory().items.set(f.slot(229),null);harvest(f,o);
            check(stored(f)==0&&f.amount(249)==1&&f.xp(Skills.HERBLORE)>herbXp,"Clean herb goes into freed backpack slot and grants cleaning XP");
            o=patch(f,true);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){return false;}});
            xp=f.xp(Skills.FARMING);harvest(f,o);check(stored(f)==0&&f.xp(Skills.FARMING)==xp&&Native950Farming.plot(f.player,o).seedId==5291,"Controller refusal retains bag custody and patch");
            o=patch(f,false);f.player.getEquipment().getItems().set(ItemDefinitions.getItemDefinitions(9810).getEquipSlot(),new Item(9810));
            java.util.function.IntUnaryOperator old=Native950Farming.capeRoll;try{Native950Farming.capeRoll=b->0;harvest(f,o);}finally{Native950Farming.capeRoll=old;}
            check(stored(f)==0&&f.amount(200)==1,"Cape's noted instant harvest remains in backpack");f.run(2);
        }
    }
}
