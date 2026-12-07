package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.utils.Utils;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementFarmActionsAcceptance {
    static int checks;
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    static boolean done(Native950QuestTestFixture f,int task){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,task);}
    static void refuse(Native950QuestTestFixture f){f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}public boolean canAddInventoryItem(int id,int n){return false;}});}
    static void honey()throws Exception{
        Native950PofActorsAcceptance.population();
        Native950QuestTestFixture f=new Native950QuestTestFixture("honey-ach",new WorldTile(2647,3340,0));
        try{
            f.level(Skills.FARMING,120);Native950PofState s=Native950PofState.of(f.player);
            s.tutorial=Native950PofTutorial.DONE;s.builtMask=1;s.pens[0].animals.add(Native950PofAcceptance.animal(2,true,Native950PofData.ADULT));Native950Pof.commit(f.player,s);
            NPC animal=Native950PofActorsAcceptance.actor(25760);f.approachNpc(animal);f.sync();
            for(int i=0;i<Native950AchievementFarm.HONEY.length;i++){
                int item=Native950AchievementFarm.HONEY[i];f.give(item,2);
                refuse(f);f.useItemOnNpc(item,animal);f.run(3);check(f.amount(item)==2,"Refused feed consumes nothing "+item);f.player.getControlerManager().removeControlerWithoutCheck();
                f.approachNpc(animal);f.sync();f.useItemOnNpc(item,animal);f.run(3);
                check(f.amount(item)==1,"Encrypted successful feeding consumes one "+item+" "+f.messages());
                check(done(f,3105)==(i==9),"Honey checklist needs every variety "+i);
                if(i==4){f=f.relog("honey-save");Native950PofActorsAcceptance.population();animal=Native950PofActorsAcceptance.actor(25760);Native950Pof.commit(f.player,Native950PofState.of(f.player));f.approachNpc(animal);f.sync();}
            }
            f=f.relog("honey-done");check(done(f,3105),"All ten fed honeycombs survive relog");
        }finally{f.close();}
    }
    static WorldObject range(){for(WorldObject o:World.getRegion(new WorldTile(3211,3215,0).getRegionId(),true).getAllObjects())if(o.getId()==114)return o;throw new AssertionError("Lumbridge range absent");}
    static void cooking()throws Exception{
        Native950QuestTestFixture f=new Native950QuestTestFixture("shrimp-ach",new WorldTile(3211,3215,0));
        WorldObject fire=null;
        try{
            f.level(Skills.COOKING,99);WorldObject range=range();f.approach(range);f.give(317,3);
            Native950Cooking.start(f.player,range,317,315,1);f.run(10);check(f.amount(317)==3&&!done(f,2503),"Cook's Assistant gate cannot award");
            Native950QuestProgress.set(f.player,Native950CooksAssistant.QUEST_KEY,Native950CooksAssistant.COMPLETE,0);
            refuse(f);Native950Cooking.start(f.player,range,317,315,1);f.run(10);check(!done(f,2503),"Refused cooking cannot award");f.player.getControlerManager().removeControlerWithoutCheck();
            fire=new WorldObject(70755,10,0,3224,3218,0);World.spawnObject(fire);f.approach(fire);
            check(Native950Cooking.start(f.player,fire,317,315,1),"Shrimp cooking on real fire starts");f.run(10);
            check(f.amount(315)==1&&!done(f,2503),"Successful fire cooking is not a range achievement");
            f.approach(range);check(Native950Cooking.start(f.player,range,317,315,1),"Range cooking starts");f.run(10);
            check(f.amount(315)==2&&done(f,2503),"Successful Lumbridge range cooking completes achievement");
            f=f.relog("shrimp-save");check(done(f,2503),"Cooked shrimp achievement survives relog");
        }finally{if(fire!=null)World.removeObject(fire);f.close();}
    }
    static Native950Farming.Plot mature(Native950QuestTestFixture f,WorldObject o,Native950Farming.Crop c){
        long now=System.currentTimeMillis();int flags=Native950Farming.CHECKED|(c.maxPicks<<6)|(c.cycles<<13);
        Native950Farming.Plot p=new Native950Farming.Plot(o.getId(),o.getX(),o.getY(),o.getPlane(),c.seed,now-c.growMillis-1000,true,0,Math.max(1,c.maximumYield()),flags,now);
        Native950Farming.restore(f.player,Arrays.asList(p));Native950Farming.refresh(f.player);return p;
    }
    static WorldObject fruitPatch(){
        for(int x=2752;x<=2880;x+=64)for(int y=3392;y<=3456;y+=64)
            for(WorldObject o:World.getRegion(new WorldTile(x,y,0).getRegionId(),true).getAllObjects())
                if(o.getPlane()==0&&Native950Farming.family(o.getId())==Native950FarmingPatches.FRUIT_TREE)return o;
        throw new AssertionError("Catherby fruit patch absent");
    }
    static void fruit()throws Exception{
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("fruit-sixty",new WorldTile(2849,3435,0))){
            f.level(Skills.FARMING,120);WorldObject o=fruitPatch();f.approach(o);Native950Farming.Crop c=Native950Farming.crop(5283);
            int total=0;
            for(int i=0;i<10;i++){
                f.clearInventory();mature(f,o,c);check(Native950Farming.harvest(f.player,o),"Harvest mature native fruit tree "+i);f.run(30);
                total+=f.amount(c.produce);check(total==(i+1)*6,"Six actual fruits per patch "+i);
                check(done(f,2590)==(i==9),"All sixty delivered fruits required "+total);
            }
        }
        for(int mode=0;mode<3;mode++){
            Native950QuestTestFixture f=new Native950QuestTestFixture("fruit-ach",new WorldTile(2849,3435,0));
            try{
                f.level(Skills.FARMING,120);WorldObject o=fruitPatch();f.approach(o);Native950Farming.Crop c=Native950Farming.crop(5283);
                Native950AchievementFarm.fruit(f.player,59);check(!done(f,2590),"Fifty-nine cannot award");
                if(mode==0)Utils.advanceClockForTests(239000);if(mode==1)Utils.advanceClockForTests(241000);if(mode==2){f=f.relog("fruit-reset");f.approach(o);}
                Native950Farming.Plot plot=mature(f,o,c);
                refuse(f);Native950Farming.harvest(f.player,o);f.run(4);check(!done(f,2590),"Failed harvest cannot supply last fruit");f.player.getControlerManager().removeControlerWithoutCheck();
                check(Native950Farming.harvest(f.player,o),"Native fruit harvesting starts");f.run(3);f.player.getActionManager().forceStop();
                check(f.amount(c.produce)>0,"Native crop yields actual fruit");check(done(f,2590)==(mode==0),"Four-minute boundary and relog reset "+mode);
                if(mode==1){
                    Native950AchievementFarm.fruit(f.player,58);plot=mature(f,o,c);
                    check(Native950Farming.deliverAll(f.player,o,c,plot,c.maximumYield(),0),"Native instant harvest commits noted fruit");
                    check(done(f,2590),"Instant/cape fruit counts after delivery");
                }
                f=f.relog("fruit-saved");check(done(f,2590)==(mode!=2),"Completed timed harvest survives relog");
            }finally{f.close();}
        }
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{honey();cooking();fruit();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950AchievementFarmActionsAcceptance: "+checks+" checks");System.exit(0);
    }
}
