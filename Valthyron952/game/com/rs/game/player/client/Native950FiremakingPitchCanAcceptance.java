package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.firemaking.Firemaking;
import com.rs.game.player.actions.firemaking.defs.Log;
import java.nio.ByteBuffer;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import java.util.function.IntUnaryOperator;

/** Paired-cache pitch can charge lifecycle and actual line/bonfire actions. */
public final class Native950FiremakingPitchCanAcceptance {
    static int checks;
    static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
    static Item can(Native950QuestTestFixture f){for(Item i:f.player.getInventory().getItems().getItems())if(i!=null&&(i.getId()==42517||i.getId()==42519||i.getId()==42520))return i;return null;}
    static void reset(Native950QuestTestFixture f,int id,int charges){
        f.input.walking();f.clearInventory();f.move(3217,3258,0);f.player.getInventory().items.set(0,new Item(id,1,charges));f.give(590,1);
        Native950FeatureState.put(f.player,199,null);Native950Familiars.restore(f.player,new int[]{0,0});f.run(2);
    }
    static void removeFire(WorldTile tile){WorldObject o=World.getObjectWithType(tile,10);if(o!=null&&Native950Firemaking.isFireObject(o))World.removeObject(o);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();save();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" pitch can checks: instant original action, bonfire timing, last charge, powerup stacking, phoenix, exact identity and charge persistence");
    }
    static void run()throws Exception{
        Native950FiremakingPitchCan.verify();IntUnaryOperator prior=Native950Firemaking.rolls;Native950Firemaking.rolls=n->n-1;
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("pitch-a",new WorldTile(3217,3258,0))){
            f.level(Skills.FIREMAKING,99);reset(f,42517,0);f.give(1511,1);WorldTile origin=new WorldTile(f.player);double xp=f.xp(Skills.FIREMAKING);
            check(Firemaking.isFiremaking(f.player,1511),"Original line action accepts normal log");
            WorldObject made=World.getObjectWithType(origin,10);
            check(made!=null&&made.getId()==70755&&f.xp(Skills.FIREMAKING)>xp&&f.amount(1511)==0,"Pitch can lights fire immediately on original action start");
            check(can(f).getId()==42519&&can(f).getCharges()==1999,"Full tradable can becomes used1999");
            java.util.UUID uuid=Native950ItemState.capture(can(f)).instanceId();f.run(4);check(can(f).getCharges()==1999,"Deferred action cannot spend twice");removeFire(origin);
            reset(f,42519,1);f.give(1511,1);origin=new WorldTile(f.player);Firemaking.isFiremaking(f.player,1511);
            check(can(f).getId()==42520&&Native950ItemState.capture(can(f)).isEmpty(),"Final charge becomes ordinary tradable empty can");f.run(3);removeFire(origin);
            reset(f,42517,0);f.give(1511,1);origin=new WorldTile(f.player);WorldObject blocker=new WorldObject(70755,10,0,origin.getX(),origin.getY(),origin.getPlane());World.spawnObject(blocker);
            check(Native950Firemaking.begin(f.player,Log.NORMAL)==null&&can(f).getId()==42517&&f.amount(1511)==1,"Blocked line consumes neither can nor log");World.removeObject(blocker);
            reset(f,42519,33);Native950FiremakingPitchCan.Token stale=Native950FiremakingPitchCan.active(f.player);f.player.getInventory().items.set(0,new Item(42519,1,33));
            check(!stale.spend(1)&&can(f).getCharges()==33,"Replaced same-ID can cannot spend captured charge");
            for(int invalid:new int[]{0,-1,2000,Integer.MAX_VALUE})check(Native950FiremakingPitchCan.remaining(new Item(42519,1,invalid))<0,"Invalid used can count refused "+invalid);
            check(Native950FiremakingPitchCan.remaining(new Item(42517,1,100))<0&&Native950FiremakingPitchCan.remaining(new Item(42517,2))<0,"Altered full/stacked can rejected");
            WorldObject fire=new WorldObject(70755,10,0,3217,3259,0);World.spawnObject(fire);
            try{
                reset(f,42519,1);f.give(6333,3);int[] gaps=burns(f,fire,Log.TEAK,3);
                check(gaps[0]==5&&gaps[1]==6,"Last pitch charge speeds its own interval, next plain log restores six ticks");
                check(can(f).getId()==42520,"Bonfire exhausts pitch can");
                reset(f,42519,3);f.give(34528,5);Native950FeatureState.put(f.player,199,ByteBuffer.allocate(13).put((byte)1).putInt(2000).putLong(0).array());gaps=burns(f,fire,Log.PROTEAN,5);
                check(gaps[0]==6&&gaps[1]==6&&gaps[2]==6&&gaps[3]==7,"Pitch can and powerup stack8->6, then powerup-only7 after depletion");
                reset(f,42519,5);f.give(1513,4);int pouch=0;for(Native950Familiars.Profile profile:Native950Familiars.profiles())if(profile.npcId==21092)pouch=profile.pouchId;
                Native950Familiars.restore(f.player,new int[]{pouch,3000});Native950Firemaking.rolls=n->0;
                check(Native950Firemaking.burnBonfireLog(f.player,Log.MAGIC,fire)==4&&f.amount(1513)==2&&can(f).getCharges()==3,"Phoenix burns two logs and spends two pitch charges with five-tick interval");
                Native950Familiars.restore(f.player,new int[]{0,0});Native950Firemaking.rolls=n->n-1;
                reset(f,42520,0);f.give(6333,1);check(Native950Firemaking.burnBonfireLog(f.player,Log.TEAK,fire)==5&&can(f).getId()==42520,"Empty can cannot speed a bonfire");
                reset(f,42519,5);f.give(1513,5);f.level(Skills.INVENTION,120);Native950InventionDiscovery.discoverAll(f.player);
                Native950FeatureState.put(f.player,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
                Item pyro=new Item(39649);com.rs.game.player.actions.invention.InventionData data=new com.rs.game.player.actions.invention.InventionData(0);data.setOriginalItemId(39648);
                data.getGizmos()[0]=Native950InventionDevicesAcceptance.gizmo(Native950InventionPerks.PYROMANIAC,4,0,0);pyro.setInventionData(data);f.player.getEquipment().getItems().set(3,pyro);
                java.util.Random beforeRandom=Native950InventionSkillDevices.random;Native950InventionSkillDevices.random=Native950InventionDevicesAcceptance.ALWAYS;
                try{check(Native950Firemaking.burnBonfireLog(f.player,Log.MAGIC,fire)==4&&f.amount(1513)==0&&can(f).getCharges()==4,"Pyromaniac burns five logs for one pitch charge");}
                finally{Native950InventionSkillDevices.random=beforeRandom;f.player.getEquipment().getItems().set(3,null);}
            }finally{World.removeObject(fire);}
            reset(f,42517,0);f.itemOption(0,1);f.drain();check(f.said("2000 charges remaining"),"Encrypted full can Check");
            reset(f,42519,45);f.itemOption(0,1);f.drain();check(f.said("45 charges remaining"),"Encrypted used can Check");
            f.itemOption(0,3);check(f.dialogue()==1188,"Native Empty opens confirmation");f.choose(2);check(can(f).getCharges()==45,"Keeping pitch leaves charges intact");
            f.itemOption(0,3);f.player.getInventory().items.set(0,new Item(42519,1,45));f.choose(1);check(can(f).getId()==42519&&can(f).getCharges()==45,"Replacing selected same-ID can invalidates Empty confirmation");
            f.run(2);f.itemOption(0,3);f.choose(1);check(can(f).getId()==42520&&Native950ItemState.capture(can(f)).isEmpty(),"Confirmed Empty creates ordinary empty can");
        }finally{Native950Firemaking.rolls=prior;}
    }
    static int[] burns(Native950QuestTestFixture f,WorldObject fire,Log log,int n){
        check(Native950Bonfire.start(f.player,log,fire),"Bonfire starts");int before=f.player.getLogsBurned(),last=-1,events=0;int[] gaps=new int[n-1];
        for(int tick=0;tick<200&&events<n;tick++){f.run(1);if(f.player.getLogsBurned()>before){check(f.player.getLogsBurned()==++before,"One log per award");if(last>=0)gaps[events-1]=tick-last;last=tick;events++;}}
        f.input.walking();check(events==n,"All requested logs burned");return gaps;
    }
    static void save()throws Exception{
        Native950QuestTestFixture f=new Native950QuestTestFixture("pitch-save",new WorldTile(3217,3258,0));
        try{
            f.player.getInventory().items.set(0,new Item(42519,1,345));java.util.UUID uuid=Native950ItemState.capture(can(f)).instanceId();
            f=f.relog("pitch-load");check(can(f).getId()==42519&&can(f).getCharges()==345&&uuid.equals(Native950ItemState.capture(can(f)).instanceId()),"Actual save/relog preserves remaining pitch and UUID");
            check(Native950FiremakingPitchCan.active(f.player).spend(1)&&can(f).getCharges()==344&&uuid.equals(Native950ItemState.capture(can(f)).instanceId()),"Restored can spends one without changing identity");
        }finally{f.close();}
    }
}
