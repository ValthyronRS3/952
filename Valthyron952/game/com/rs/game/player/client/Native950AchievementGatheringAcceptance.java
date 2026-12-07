package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.divination.MemoryInfo;
import com.rs.game.player.actions.divination.WispInfo;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual mining and Divination actions, with delivery/refusal and saved achievement checks. */
public final class Native950AchievementGatheringAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static boolean done(Native950QuestTestFixture f,int id){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,id);}
    private static void mine(Native950QuestTestFixture f,WorldObject rock){
        f.objectClick(rock,1,rock.getId());
        for(int i=0;i<400&&f.amount(436)==0;i++)f.run(1);
        check(f.amount(436)>0,"Actual mining damage loop delivered copper");
        f.input.walking();f.player.resetWalkSteps();f.run(2);
    }
    private static void mining()throws Exception{
        for(int item:new int[]{442,444,57175,32262})try(Native950ProductionThirdPassAcceptance.Fixture ore=new Native950ProductionThirdPassAcceptance.Fixture()){
            Native950AchievementEvents.mined(ore.player,item,0,20);Native950AchievementEvents.mined(ore.player,item,1,10);
            check(!Native950Achievements.complete(ore.player,2793),"Zero yield and lower tool cannot earn Swift Pick "+item);
            Native950AchievementEvents.mined(ore.player,item,1,20);
            check(Native950Achievements.complete(ore.player,2793),"Ore binding includes precious, primal and corrupted ores "+item);
        }
        Native950QuestTestFixture f=new Native950QuestTestFixture("swift-pick",new WorldTile(3229,3149,0));
        try{
            WorldObject rock=null;
            for(WorldObject o:World.getRegion(new WorldTile(3229,3148,0).getRegionId(),true).getObjects().values())
                if(o.getId()==113146&&o.getX()==3229&&o.getY()==3148)rock=o;
            check(rock!=null,"Actual Lumbridge copper rock exists");f.approach(rock);f.level(Skills.MINING,99);f.run(2);
            Native950Toolbelt.state(f.player).remove(1265); // Equipped/belt tools take precedence over backpack tools.
            f.clearInventory();f.give(1267,1);mine(f,rock);
            check(!done(f,2793),"Successful iron-pick ore does not award Swift Pick");
            f.clearInventory();f.give(45467,1);f.objectClick(rock,1,rock.getId());f.input.walking();f.player.resetWalkSteps();f.run(5);
            check(!done(f,2793)&&f.amount(436)==0,"Cancelled steel-pick attempt awards nothing");
            for(int i=0;i<28;i++)if(f.player.getInventory().getItem(i)==null)f.player.getInventory().items.set(i,new Item(1511,1));
            check(!Native950Mining.start(f.player,rock)&&!done(f,2793),"Full backpack cannot award Swift Pick");
            f.clearInventory();f.give(45467,1);check(Native950Mining.bestPickaxe(f.player).level>=20,"Selected actual steel pickaxe");mine(f,rock);check(done(f,2793),"Actual steel-pick ore awards Swift Pick: journal="+Native950AchievementEvents.decode(Native950FeatureState.stored(f.player).get(301))+", bit="+f.player.getVarsManager().getBitValue(3550));
            f=f.relog("swift-save");check(done(f,2793),"Swift Pick survives real relog");
        }finally{f.close();}
    }
    private static void divination()throws Exception{
        Native950QuestTestFixture f=new Native950QuestTestFixture("div-achieve",new WorldTile(3122,3215,0));
        NPC spring=null;WorldObject rift=null;
        try{
            f.level(Skills.DIVINATION,99);f.run(2);
            spring=NPC.createNative950Diagnostic(WispInfo.GLEAMING.getEnrichedNpcId(),f.player.transform(1,0,0));World.addNative950Npc(spring);World.updateEntityRegion(spring);
            for(int i=0;i<28;i++)f.player.getInventory().items.set(i,new Item(1511,1));
            check(!Native950Divination.startHarvest(f.player,spring,1)&&!done(f,2519)&&!done(f,2522),"Full backpack awards no harvest achievement");
            f.clearInventory();check(Native950Divination.startHarvest(f.player,spring,1),"Real enriched spring starts");
            for(int i=0;i<120&&f.amount(WispInfo.GLEAMING.getEnrichedMemoryId())==0;i++)f.run(1);
            check(f.amount(WispInfo.GLEAMING.getEnrichedMemoryId())>0&&done(f,2519)&&done(f,2522),"Delivered enriched memory awards both harvest achievements");
            f.player.getActionManager().forceStop();spring.finish();spring=null;
            rift=Native950Divination.colonies().get(0).rift();World.spawnObject(rift);f.approach(rift);f.run(2);
            // Enhanced mode without energy falls back to ordinary XP and must not earn the paid-mode task.
            f.clearInventory();f.give(MemoryInfo.PALE.getMemoryId(),1);
            Native950DivinationConversionUi.open(f.player,rift);f.button(131,16,1,-1,-1);f.button(131,8,1,-1,-1);
            f.objectClick(rift,1,rift.getId());f.run(6);
            check(f.amount(MemoryInfo.PALE.getMemoryId())==0&&done(f,2523)&&!done(f,2525)&&!done(f,2524),"Unfunded enhanced conversion awards only ordinary XP achievement");
            for(int component:new int[]{10,16}){
                f.clearInventory();f.give(MemoryInfo.PALE.getMemoryId(),1);f.give(MemoryInfo.PALE.getEnergyId(),10);
                Native950DivinationConversionUi.open(f.player,rift);f.button(131,component,1,-1,-1);f.button(131,8,1,-1,-1);
                f.objectClick(rift,1,rift.getId());f.run(6);
                check(f.amount(MemoryInfo.PALE.getMemoryId())==0&&done(f,component==10?2524:2525),"Committed conversion awards selected mode "+component);
                check(component==10?f.amount(MemoryInfo.PALE.getEnergyId())>10:f.amount(MemoryInfo.PALE.getEnergyId())==5,"Actual energy transfer "+component);
            }
            f=f.relog("div-save");for(int id:new int[]{2519,2522,2523,2524,2525})check(done(f,id),"Divination achievement survives real relog "+id);
        }finally{if(spring!=null)spring.finish();if(rift!=null)World.removeObject(rift);f.close();}
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{mining();divination();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: gathering achievements, "+checks+" action/refusal/relog checks");System.exit(0);
    }
}
