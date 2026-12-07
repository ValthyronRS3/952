package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950ProductionUiAcceptance.Fixture;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

/** Potato patch's explicit Wiki exclusion of patch bombs and the Farming cape instant harvest. */
public final class Native950FarmingTaverleyAcceptance {
    static int checks;
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Fixture f=new Fixture()){run(f);}finally{Native950Farming.capeRoll=b->java.util.concurrent.ThreadLocalRandom.current().nextInt(b);}return null;}).get(120,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"Scheduler healthy");System.out.println("PASS: "+checks+" real Taverley potato checks: both patch bombs preserved, cape excluded, ordinary harvest retained, normal allotment perk retained");
    }
    static WorldObject taverley(){for(int x=2886;x<=2894;x++)for(int y=3463;y<=3471;y++){WorldTile tile=new WorldTile(x,y,0);World.getRegion(tile.getRegionId(),true);WorldObject o=World.getObjectWithSlot(tile,2);if(o!=null&&o.getId()==66572)return o;}throw new AssertionError("No actual Taverley potato patch near Wiki map marker");}
    static void grown(Fixture f,WorldObject o){Native950Farming.Crop crop=Native950Farming.crop(5318);long now=System.currentTimeMillis();Native950Farming.restore(f.player,Collections.singletonList(new Native950Farming.Plot(o.getId(),o.getX(),o.getY(),0,crop.seed,now-crop.growMillis-1000,true,0,3,crop.cycles<<13,now)));Native950Farming.refresh(f.player);f.drain();}
    static void run(Fixture f){
        f.level(Skills.FARMING,120);WorldObject o=taverley();Native950FarmingExtrasAcceptance.approach(f,o);f.clear();grown(f,o);
        for(int bomb:new int[]{31186,41087}){f.give(bomb,1);f.run(2);f.useObject(bomb,f.slot(bomb),(1473<<16)|5,o);f.run(7);check(f.amount(bomb)==1&&Native950Farming.plot(f.player,o).harvestRemaining==3&&f.amount(1942)==0&&f.amount(1943)==0,"Native item-on-patch preserves excluded bomb"+bomb);}
        f.clear();f.give(952,1);f.player.getEquipment().getItems().set(Equipment.SLOT_CAPE,new Item(9810));f.player.getEquipment().refresh(Equipment.SLOT_CAPE);f.run(2);Native950Farming.capeRoll=b->0;
        check(Native950SkillcapePerks.farming(f.player),"Actual Farming cape active");double xp=f.xp(Skills.FARMING);check(Native950Farming.harvest(f.player,o),"Ordinary Taverley potato harvest starts");f.run(14);
        check(f.amount(1942)==3&&f.amount(1943)==0&&Native950Farming.plot(f.player,o).seedId==0,"Forced winning cape roll still yields three ordinary unnoted Taverley picks");
        check(Math.abs(f.xp(Skills.FARMING)-xp-27)<0.001,"Ordinary Taverley harvest XP retained");
        f.clear();WorldObject normal=Native950FarmingExtrasAcceptance.object(8550,3050,3307);Native950FarmingExtrasAcceptance.approach(f,normal);f.give(952,1);f.run(2);grown(f,normal);
        check(Native950Farming.harvest(f.player,normal),"Normal allotment harvest starts");f.run(8);
        check(f.amount(1942)==0&&f.amount(1943)==3&&Native950Farming.plot(f.player,normal).seedId==0,"Same guaranteed cape roll keeps noted instant harvest on ordinary allotment");
    }
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);checks++;}
}
