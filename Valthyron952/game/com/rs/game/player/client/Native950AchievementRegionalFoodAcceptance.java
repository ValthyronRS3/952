package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementRegionalFoodAcceptance {
    static int checks;
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    static boolean done(Native950QuestTestFixture f,int id){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,id);}
    static WorldObject object(int id,int x,int y){
        for(WorldObject o:World.getRegion(new WorldTile(x,y,0).getRegionId(),true).getAllObjects())if(o.getId()==id&&o.getX()==x&&o.getY()==y&&o.getPlane()==0)return o;
        throw new AssertionError("Missing placed object "+id+" at "+x+","+y);
    }
    static void cook()throws Exception{
        int[][] rows={{830,114,3212,3215,377,379},{690,99813,3052,3356,15270,15272},{816,70755,3210,3170,2134,2142},{845,70755,3608,3525,3363,3369},{927,45319,2796,3451,383,385}};
        for(int[] r:rows){
            Native950QuestTestFixture f=new Native950QuestTestFixture("cook-diary",new WorldTile(r[2],r[3]-2,0));WorldObject station=null;
            try{
                f.level(Skills.COOKING,99);Native950QuestProgress.set(f.player,Native950CooksAssistant.QUEST_KEY,Native950CooksAssistant.COMPLETE,0);
                f.player.getEquipment().getItems().set(Equipment.SLOT_CAPE,new Item(9771,1));
                if(r[1]==70755){station=new WorldObject(r[1],10,0,r[2],r[3],0);World.spawnObject(station);}else station=object(r[1],r[2],r[3]);
                f.approach(station);f.give(r[4],7);
                Native950AchievementFarmActionsAcceptance.refuse(f);Native950Cooking.start(f.player,station,r[4],r[5],1);f.run(12);
                check(f.amount(r[4])==7&&!done(f,r[0]),"Refused ingredient/output transaction does not award "+r[0]);f.player.getControlerManager().removeControlerWithoutCheck();
                if(r[0]==927){
                    check(Native950Cooking.start(f.player,station,r[4],r[5],1),"Cook shark without gloves");f.run(12);
                    check(f.amount(r[5])==1&&!done(f,927),"Gloveless successful shark does not count");
                }
                f.player.getEquipment().getItems().set(Equipment.SLOT_HANDS,new Item(775,1));
                int count=r[0]==927?5:1;
                for(int i=0;i<count;i++){
                    check(Native950Cooking.start(f.player,station,r[4],r[5],1),"Native recipe starts at verified station "+r[0]);f.run(12);
                    check(done(f,r[0])==(i==count-1),"Only successful qualifying count awards "+r[0]+" "+i);
                    if(r[0]==927&&i==1){f=f.relog("shark-half");f.approach(station);}
                }
                f=f.relog("cook-save");check(done(f,r[0]),"Regional cooking survives relog "+r[0]);
            }finally{if(r[1]==70755&&station!=null)World.removeObject(station);f.close();}
        }
    }
    static void farm()throws Exception{
        int[][] rows={{539,7771,3315,3202,5280},{854,7850,3601,3525,5100},{872,8337,3451,3472,5282}};
        for(int[] r:rows){
            Native950QuestTestFixture f=new Native950QuestTestFixture("farm-diary",new WorldTile(r[2],r[3]-2,0));
            try{
                f.level(Skills.FARMING,120);WorldObject patch=object(r[1],r[2],r[3]);f.approach(patch);f.give(952,1);
                Native950Farming.Crop c=Native950Farming.crop(r[4]);Native950AchievementFarmActionsAcceptance.mature(f,patch,c);
                Native950AchievementFarmActionsAcceptance.refuse(f);Native950Farming.harvest(f.player,patch);f.run(5);
                check(!done(f,r[0])&&f.amount(c.produce)==0,"Refused harvest cannot award "+r[0]);f.player.getControlerManager().removeControlerWithoutCheck();
                check(Native950Farming.harvest(f.player,patch),"Actual regional plot harvest starts "+r[0]);f.run(5);f.player.getActionManager().forceStop();
                check(f.amount(c.produce)>0&&done(f,r[0]),"Committed produce completes regional achievement "+r[0]+" "+f.messages());
                f=f.relog("crop-save");check(done(f,r[0]),"Regional harvest survives relog "+r[0]);
            }finally{f.close();}
        }
        Native950QuestTestFixture f=new Native950QuestTestFixture("jute-diary",new WorldTile(2666,3522,0));
        try{
            f.level(Skills.FARMING,120);WorldObject patch=object(8176,2666,3523);f.approach(patch);
            Native950Farming.restore(f.player,Arrays.asList(Native950FarmingConstructionAcceptance.empty(patch)));Native950Farming.refresh(f.player);f.give(5343,1);f.give(5306,3);
            Native950AchievementFarmActionsAcceptance.refuse(f);Native950Farming.plant(f.player,patch,5306);f.run(5);
            check(!done(f,902)&&f.amount(5306)==3,"Refused planting cannot award jute");f.player.getControlerManager().removeControlerWithoutCheck();
            check(Native950Farming.plant(f.player,patch,5306),"Native jute planting starts");f.run(5);
            check(done(f,902)&&f.amount(5306)==0,"Actual McGrubor patch planting consumes three seeds and awards");
            f=f.relog("jute-save");check(done(f,902),"Planted jute survives relog");
        }finally{f.close();}
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{cook();farm();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950AchievementRegionalFoodAcceptance: "+checks+" checks");System.exit(0);
    }
}
