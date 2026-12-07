package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.firemaking.Firemaking;
import com.rs.game.player.actions.firemaking.defs.Log;
import com.rs.game.player.actions.invention.InventionData;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual native Firemaking supplies the protean half-item-XP flag to the existing Invention tool owner. */
public final class Native950FiremakingToolXpAcceptance {
    static int checks;
    static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
    static boolean near(double a,double b){return Math.abs(a-b)<0.000001;}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" Firemaking item-XP checks: ordinary/protean bonfires, deferred and pitch-can lines, unchanged player XP and powered-tool charges");
    }
    static void run()throws Exception{
        java.util.Random old=Native950InventionSkillDevices.random;Native950InventionSkillDevices.random=Native950InventionDevicesAcceptance.NEVER;
        java.util.function.IntUnaryOperator oldRolls=Native950Firemaking.rolls;Native950Firemaking.rolls=n->n-1;
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("fire-toolxp",new WorldTile(3217,3258,0))){
            f.level(Skills.FIREMAKING,99);f.level(Skills.INVENTION,120);Native950InventionDiscovery.discoverAll(f.player);
            double x=f.xp(Skills.FIREMAKING);f.player.getSkills().addXp(Skills.FIREMAKING,100);double rate=(f.xp(Skills.FIREMAKING)-x)/100;
            for(int method=0;method<3;method++)for(Log log:new Log[]{Log.NORMAL,Log.PROTEAN}){
                f.input.walking();f.clearInventory();f.move(3217,3258,0);f.player.getTemporaryAttributtes().remove("Fire");
                Native950FeatureState.put(f.player,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
                Item tool=new Item(39649);InventionData data=new InventionData(0);data.setOriginalItemId(39648);tool.setInventionData(data);f.player.getEquipment().getItems().set(3,tool);f.give(log.getLogId(),1);
                if(method==2)f.give(42517,1);f.run(2);x=f.xp(Skills.FIREMAKING);double pack=Native950ChargePack.charges(f.player);
                WorldTile origin=new WorldTile(f.player);WorldObject fire=null;double base;
                if(method==0){
                    fire=new WorldObject(70755,10,0,3217,3259,0);World.spawnObject(fire);base=Native950Bonfire.baseExperience(f.player,log);
                    check(Native950Firemaking.burnBonfireLog(f.player,log,fire)>=0,"Actual native bonfire award");
                }else{
                    base=Native950Firemaking.lightingExperience(f.player,log);check(Firemaking.isFiremaking(f.player,log.getLogId()),"Original line action starts");
                    for(int tick=0;tick<10&&f.xp(Skills.FIREMAKING)==x;tick++)f.run(1);fire=World.getObjectWithType(origin,10);
                    check(fire!=null&&fire.getId()==log.getFireId(),"Line fire object exists");
                }
                double expected=Native950InventionExperience.skillXp(Skills.FIREMAKING,base/(log==Log.PROTEAN?2:1),0);
                check(near(data.getXp(),expected),"Actual tool XP "+method+"/"+log+" expected "+expected+" got "+data.getXp());
                check(near(f.xp(Skills.FIREMAKING)-x,base*rate),"Protean flag changes item XP only");
                check(Native950ChargePack.charges(f.player)<pack,"Tool still uses its normal charge");
                if(fire!=null)World.removeObject(fire);f.input.walking();f.run(2);
            }
        }finally{Native950InventionSkillDevices.random=old;Native950Firemaking.rolls=oldRolls;}
    }
}
