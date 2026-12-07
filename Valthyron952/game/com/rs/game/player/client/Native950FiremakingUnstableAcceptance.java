package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.firemaking.defs.Log;
import java.nio.ByteBuffer;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import java.util.function.IntUnaryOperator;

/** Original Bonfire/Firemaking actions: protean batch limit, powerup cadence and no Bernie roll. */
public final class Native950FiremakingUnstableAcceptance {
    static int checks;
    static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
    static void boosts(Native950QuestTestFixture f,int power,long prolong){Native950FeatureState.put(f.player,199,ByteBuffer.allocate(13).put((byte)1).putInt(power).putLong(prolong).array());}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();routesAndTools();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" protean Firemaking checks: 60/120 batch boundaries, captured prolonger, powerup cadence, ordinary-log isolation and no protean pet rolls");
    }
    static boolean near(double a,double b){return Math.abs(a-b)<.005;}
    static void routesAndTools()throws Exception{
        IntUnaryOperator prior=Native950Firemaking.rolls;Native950Firemaking.rolls=n->n-1;java.util.Random random=Native950InventionSkillDevices.random;Native950InventionSkillDevices.random=Native950InventionDevicesAcceptance.NEVER;
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("unst-fire",new WorldTile(3217,3258,0))){
            f.level(Skills.FIREMAKING,99);f.level(Skills.INVENTION,120);Native950InventionDiscovery.discoverAll(f.player);check(Log.forId(56649)==Log.UNSTABLE_PROTEAN&&Native950Firemaking.supports(Log.UNSTABLE_PROTEAN),"Actual unstable definition and Fire object are pinned");
            f.give(56649,2);f.give(590,1);f.give(42517,1);double xp=f.xp(Skills.FIREMAKING);WorldTile tile=new WorldTile(f.player);f.itemOption(f.player.getInventory().items.lookupSlot(56649),2);WorldObject made=World.getObjectWithType(tile,10);check(made!=null&&made.getId()==128811&&f.amount(56649)==1,"Encrypted Light consumes exactly one and creates Wiki unstable fire128811");check(near(f.xp(Skills.FIREMAKING)-xp,836),"Level99 line XP is836");World.removeObject(made);f.input.walking();f.run(2);f.clearInventory();f.move(3217,3258,0);
            WorldObject fire=new WorldObject(70755,10,0,3217,3259,0);World.spawnObject(fire);try{
                f.give(56649,5);f.run(2);f.objectClick(fire,5,fire.getId());f.run(2);check(f.player.getActionManager().getAction() instanceof com.rs.game.player.actions.firemaking.Bonfire&&!f.player.getNative950Dialogues().isOpen(1188),"Only unstable logs start directly via encrypted fire Use");f.run(1);check(f.amount(56649)==4,"Native routed bonfire consumed unstable log");f.input.walking();f.clearInventory();f.give(56649,2);f.give(34528,2);check(Native950Bonfire.usable(f.player,fire).size()==2&&Native950Bonfire.choices(f.player,fire).size()==2,"Stable and unstable coexist as two distinct bonfire choices");
                f.clearInventory();f.give(56649,5);Native950FeatureState.put(f.player,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());com.rs.game.item.Item tool=new com.rs.game.item.Item(39649);com.rs.game.player.actions.invention.InventionData data=new com.rs.game.player.actions.invention.InventionData(0);data.setOriginalItemId(39648);data.getGizmos()[0]=Native950InventionDevicesAcceptance.gizmo(Native950InventionPerks.PYROMANIAC,4,0,0);tool.setInventionData(data);f.player.getEquipment().getItems().set(3,tool);Native950InventionSkillDevices.random=Native950InventionDevicesAcceptance.ALWAYS;double base=Native950Bonfire.baseExperience(f.player,Log.UNSTABLE_PROTEAN);xp=f.xp(Skills.FIREMAKING);double pack=Native950ChargePack.charges(f.player);check(Native950Firemaking.burnBonfireLog(f.player,Log.UNSTABLE_PROTEAN,fire)>=0&&f.amount(56649)==4,"Guaranteed Pyromaniac does not mass-burn unstable stack");check(near(f.xp(Skills.FIREMAKING)-xp,base)&&near(data.getXp(),Native950InventionExperience.skillXp(Skills.FIREMAKING,base/2,0)),"Unstable player XP and half pyro-matic XP");check(Native950ChargePack.charges(f.player)<pack,"Unstable bonfire retains augmented charge use");
                f.clearInventory();f.player.getEquipment().getItems().set(3,null);f.player.getEquipment().getItems().set(9,new com.rs.game.item.Item(13851,1,2));f.give(56649,1);xp=f.xp(Skills.FIREMAKING);check(Native950Firemaking.burnBonfireLog(f.player,Log.UNSTABLE_PROTEAN,fire)>=0&&near(f.xp(Skills.FIREMAKING)-xp,base*1.5)&&Native950ProductionGloves.left(f.player.getEquipment().getItem(9))==1,"Unstable retains permitted brawling bonus and one charge");
            }finally{World.removeObject(fire);}
        }finally{Native950Firemaking.rolls=prior;Native950InventionSkillDevices.random=random;}
    }
    static void run()throws Exception{
        IntUnaryOperator prior=Native950Firemaking.rolls;Native950Firemaking.rolls=n->n-1;
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("prot-fire",new WorldTile(3217,3258,0))){
            f.level(Skills.FIREMAKING,99);WorldObject fire=new WorldObject(70755,10,0,3217,3259,0);World.spawnObject(fire);
            int[] petRolls={0};Native950SkillingPets.binding(f.player,true,()->{petRolls[0]++;return 1;});
            try{
                for(int power:new int[]{0,2000})for(int limit:new int[]{60,120}){
                    f.input.walking();f.clearInventory();f.give(56649,200);boosts(f,power,limit==120?2000:0);f.run(2);
                    int burnt=f.player.getLogsBurned(),last=-1,events=0,period=power==0?8:7;
                    check(Native950Bonfire.start(f.player,Log.UNSTABLE_PROTEAN,fire),"Native protean bonfire starts");
                    // Batch limit is chosen once. An expiring prolonger cannot truncate an ongoing 120-log run.
                    if(limit==120)boosts(f,power,0);
                    for(int tick=0;tick<1200&&f.player.getActionManager().getAction()!=null;tick++){
                        f.run(1);
                        if(f.player.getLogsBurned()!=burnt){
                            check(f.player.getLogsBurned()==burnt+1,"Exactly one protean award per action");
                            if(last>=0)check(tick-last==period,"Exact "+period+" tick protean gap");
                            burnt++;events++;last=tick;
                        }
                    }
                    check(events==limit&&f.amount(56649)==200-limit,"Bonfire stops after "+limit+" awarded actions");
                    check(f.player.getActionManager().getAction()==null&&f.said("Your arms grew tired"),"Finished batch has stopped with rest message");
                    f.run(20);check(f.amount(56649)==200-limit,"No deferred extra burn beyond batch boundary");
                }
                check(petRolls[0]==0,"All protean bonfires excluded from Bernie roll");
                f.input.walking();f.clearInventory();boosts(f,2000,2000);f.give(1511,2);int before=petRolls[0];
                check(Native950Bonfire.interval(f.player,Log.NORMAL)==11,"Powerup does not speed ordinary log cadence");
                check(Native950Bonfire.start(f.player,Log.NORMAL,fire),"Ordinary bonfire still starts");for(int i=0;i<30&&f.player.getActionManager().getAction()!=null;i++)f.run(1);
                check(f.amount(1511)==0&&petRolls[0]==before+2,"Ordinary bonfires retain both pet rolls");
                World.removeObject(fire);
                for(int power:new int[]{0,2000}){
                    f.input.walking();f.player.resetMasks();f.clearInventory();f.give(590,1);f.give(56649,1);boosts(f,power,0);f.player.getTemporaryAttributtes().remove("Fire");f.run(2);
                    before=petRolls[0];Native950Firemaking.Attempt attempt=Native950Firemaking.begin(f.player,Log.UNSTABLE_PROTEAN);
                    check(attempt!=null&&attempt.delay()==2,"Line fire delay unchanged by protean powerup: "+power+" / "+(attempt==null?"refused":attempt.delay()));
                    attempt.finish();for(int i=0;i<5;i++)f.run(1);
                    check(f.amount(56649)==0&&petRolls[0]==before,"Protean line fire consumes log without pet roll");
                    WorldObject made=World.getObjectWithType(f.player.transform(1,0,0),10);
                    if(made!=null&&made.getId()==128811)World.removeObject(made);
                    // Reset to a clear tile after the original westward step.
                    f.move(3217,3258,0);made=World.getObjectWithType(f.player,10);if(made!=null&&made.getId()==128811)World.removeObject(made);
                }
            }finally{World.removeObject(fire);}
        }finally{Native950Firemaking.rolls=prior;}
    }
}
