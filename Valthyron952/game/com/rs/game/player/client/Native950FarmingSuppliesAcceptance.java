package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.client.Native950ProductionUiAcceptance.Fixture;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Complete compost and scarecrow item-use paths through encrypted inventory/object packets and real map scenery. */
public final class Native950FarmingSuppliesAcceptance {
    private static int checks;
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{
            Native950FarmingSupplies.verifyCacheBindings();Native950FarmingExtras.verifyCacheBindings();
            try(Fixture f=new Fixture()){buckets(f);bins(f);scarecrow(f);}
            return null;
        }).get(180,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"No scheduler failure");
        System.out.println("PASS: "+checks+" Farming supply checks: compost dose/bucket/mound, pending priority/caps/atomicity, real hay and complete scarecrow chain");
    }
    static void buckets(Fixture f){
        for(int id:new int[]{6470,6472,6474,6476}){
            f.clear();f.give(id,1);f.give(6032,1);f.give(1925,26);f.run(2);double xp=f.xp(Skills.FARMING);
            if(id==6472)f.use(6032,id);else f.use(id,6032);f.run(2);
            check(f.amount(id)==0&&f.amount(6032)==0&&f.amount(6034)==1&&f.amount(id==6476?229:id+2)==1,"Dose and final vial with full backpack "+id);
            check(f.xp(Skills.FARMING)==xp,"Potion conversion gives no invented Farming XP");
        }
        f.clear();f.give(6470,1);f.give(6034,1);f.run(2);
        check(!Native950FarmingSupplies.handlesPair(6470,6034),"Supercompost cannot upgrade to ultracompost");
        check(!Native950FarmingSupplies.handlesPair(6471,6032)&&!Native950FarmingSupplies.handlesPair(6470,6033),"Noted ingredients refused");
        f.clear();f.give(6470,1);f.give(6032,1);f.run(2);Item metadata=new Item(1205,1,9);f.player.getInventory().items.set(27,metadata);f.run(2);
        f.use(6470,6032);f.run(2);check(f.player.getInventory().getItem(27)==metadata&&metadata.getCharges()==9,"Unrelated item metadata retained");
        for(int mode=0;mode<5;mode++){
            f.clear();f.give(6470,1);f.give(6032,1);f.run(2);final int action=mode,slot=f.slot(6470);
            f.player.getControlerManager().startControler(new Controller(){public void start(){}
                public boolean canDeleteInventoryItem(int id,int amount){if(action==0)return false;if(action==1)f.player.lock();if(action==2)f.player.getInventory().items.set(slot,new Item(6470));if(action==3)f.player.getControlerManager().forceStop();if(action==4)f.player.setNextWorldTile(new WorldTile(f.player));return true;}});
            check(!Native950FarmingSupplies.combine(f.player,slot,6470,f.slot(6032),6032),"Callback change refused "+mode);
            check(f.amount(6470)==1&&f.amount(6032)==1&&f.amount(6034)==0,"Callback preserved both materials "+mode);
            f.player.getControlerManager().forceStop();f.player.unlock();f.player.setNextWorldTile(null);f.player.resetMasks();
        }
    }
    static void state(Fixture f,int pending,int ready,int superReady,int ultraPending){
        Native950FarmingExtras.State s=new Native950FarmingExtras.State();s.pending[0]=pending;s.ready[0]=ready;s.ready[1]=superReady;s.pending[2]=ultraPending;s.processedAt=s.processing()?System.currentTimeMillis():0;
        Native950FeatureState.put(f.player,6,Native950FarmingExtras.encode(s));
    }
    static void use(Fixture f,WorldObject object,int item){f.useObject(item,f.slot(item),(1473<<16)|5,object);f.run(3);}
    static void bins(Fixture f){
        WorldObject bin=Native950FarmingExtrasAcceptance.object(12229,3056,3312);Native950FarmingExtrasAcceptance.approach(f,bin);
        f.clear();f.give(6470,1);f.run(2);state(f,20,7,9,0);double xp=f.xp(Skills.FARMING);use(f,bin,6470);
        Native950FarmingExtras.State s=Native950FarmingExtras.read(f.player);
        check(s.pending[0]==5&&s.ready[0]==7&&s.ready[1]==24&&f.amount(6472)==1,"Bin dose prefers pending compost and creates ready supercompost");
        check(s.processedAt>0&&f.xp(Skills.FARMING)==xp,"Remaining pending timer retained; conversion no XP");
        state(f,8,12,0,0);use(f,bin,6472);s=Native950FarmingExtras.read(f.player);
        check(s.pending[0]==0&&s.ready[0]==5&&s.ready[1]==15&&s.processedAt==0&&f.amount(6474)==1,"Mixed pending/ready exact fifteen resets exhausted timer");
        state(f,0,30,985,5);long when=Native950FarmingExtras.read(f.player).processedAt;use(f,bin,6474);s=Native950FarmingExtras.read(f.player);
        check(s.ready[0]==15&&s.ready[1]==1000&&s.pending[2]==5&&s.processedAt==when,"Processed-only conversion reaches cap and preserves unrelated pending timer");
        byte[] before=Native950FeatureState.stored(f.player).get(6);use(f,bin,6476);
        check(f.amount(6476)==1&&Arrays.equals(before,Native950FeatureState.stored(f.player).get(6)),"Full output queue preserves potion and inputs");
        state(f,7,7,0,0);before=Native950FeatureState.stored(f.player).get(6);use(f,bin,6476);
        check(f.amount(6476)==1&&Arrays.equals(before,Native950FeatureState.stored(f.player).get(6)),"Fourteen ordinary compost cannot spend dose");
        state(f,15,0,0,0);use(f,bin,6476);check(f.amount(229)==1&&Native950FarmingExtras.read(f.player).ready[1]==15,"Final bin dose returns vial");
        f.clear();f.give(6470,1);f.run(2);Native950FeatureState.put(f.player,6,new byte[]{2,7});use(f,bin,6470);
        check(f.amount(6470)==1&&Arrays.equals(new byte[]{2,7},Native950FeatureState.stored(f.player).get(6)),"Future mound state remains opaque");
        state(f,15,0,0,0);final int slot=f.slot(6470);before=Native950FeatureState.stored(f.player).get(6);
        f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){return false;}});
        check(!Native950FarmingExtras.convert(f.player,bin,slot,6470)&&Arrays.equals(before,Native950FeatureState.stored(f.player).get(6))&&f.amount(6470)==1,"Denied dose replacement cannot edit queue");f.player.getControlerManager().forceStop();
    }
    static void scarecrow(Fixture f){
        WorldObject hay=Native950FarmingExtrasAcceptance.object(36892,3139,3305);Native950FarmingExtrasAcceptance.approach(f,hay);
        f.clear();f.give(5418,1);f.level(Skills.FARMING,22);f.run(2);double xp=f.xp(Skills.FARMING);use(f,hay,5418);
        check(f.amount(5418)==1&&f.amount(6057)==0,"Filling hay sack requires Farming23");f.level(Skills.FARMING,23);xp=f.xp(Skills.FARMING);use(f,hay,5418);
        check(f.amount(5418)==0&&f.amount(6057)==1&&f.xp(Skills.FARMING)==xp,"Real hay sack fill grants no XP");
        f.give(1237,1);f.give(5982,1);f.run(2);f.level(Skills.FARMING,22);f.use(6057,1237);f.run(2);
        check(f.amount(6057)==1&&f.amount(1237)==1&&f.amount(6058)==0,"Spear stage requires Farming23");f.level(Skills.FARMING,23);xp=f.xp(Skills.FARMING);f.use(1237,6057);f.run(2);
        check(f.amount(1237)==0&&f.amount(6057)==0&&f.amount(6058)==1&&f.xp(Skills.FARMING)==xp,"Reversed spear pair yields intermediate and no XP");
        f.level(Skills.FARMING,22);f.use(6058,5982);f.run(2);check(f.amount(6058)==1&&f.amount(5982)==1&&f.amount(6059)==0,"Final stage requires Farming23");
        f.level(Skills.FARMING,23);xp=f.xp(Skills.FARMING);f.use(5982,6058);f.run(2);
        check(f.amount(6058)==0&&f.amount(5982)==0&&f.amount(6059)==1&&f.xp(Skills.FARMING)-xp==25,"Completed scarecrow exact25 Farming XP");
        check(!Native950FarmingSupplies.handlesPair(6057,1239)&&!Native950FarmingSupplies.acceptsHay(new WorldObject(85044,10,0,hay),5418),"Nonbronze spear and excluded cylindrical hay refused");
        WorldObject flower=Native950FarmingExtrasAcceptance.object(7847,3054,3307);Native950FarmingExtrasAcceptance.approach(f,flower);
        f.give(952,1);f.run(2);Native950Farming.restore(f.player,java.util.Collections.singletonList(new Native950Farming.Plot(7847,flower.getX(),flower.getY(),0,0,0,true,0,0)));
        Native950Farming.refresh(f.player);f.drain();use(f,flower,6059);f.run(8);
        check(f.amount(6059)==0&&Native950FarmingExtras.occupied(f.player,7847),"Freshly crafted scarecrow follows original planting path");
    }
    static void check(boolean okay,String why){if(!okay)throw new AssertionError(why);checks++;}
}
