package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.client.Native950FishingOutfitAcceptance.Fixture;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.IntUnaryOperator;

/** Actual-cache item routes, charged instances and per-spirit degradation. */
public final class Native950FiremakingTinderboxAcceptance {
    static int checks;
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Fixture f=new Fixture()){run(f);}return null;}).get(180,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"Scheduler healthy");
        System.out.println("PASS: "+checks+" crystal tinderbox checks, encrypted wield/check, instance persistence, 28/56 spirits, failed rolls and augmented tool isolation");
    }
    static Item worn(Fixture f){return f.p.getEquipment().getItem(Equipment.SLOT_WEAPON);}
    static void check(boolean ok,String text){checks++;if(!ok)throw new AssertionError(text);}
    static void message(Fixture f,String text){check(f.messages.stream().anyMatch(s->s.contains(text)),"Native message: "+text);f.messages.clear();}
    static void run(Fixture f){
        Native950FiremakingTinderbox.verifyCacheBindings();f.clear();f.give(32637,2);f.run(2);f.messages.clear();
        f.button(89,1473,5,0,32637);message(f,"hasn't been used yet");
        f.p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canEquip(int slot,int id){return false;}});
        f.button(122,1473,5,0,32637);check(worn(f)==null&&f.p.getInventory().getAmountOf(32637)==2,"Refused wield leaves two new tools");f.p.getControlerManager().forceStop();f.run(2);
        f.button(122,1473,5,0,32637);check(worn(f)!=null&&worn(f).getId()==32638&&worn(f).getCharges()==5600&&f.p.getInventory().getAmountOf(32637)==1,"Accepted wield marks one tool used");
        UUID identity=Native950ItemState.capture(worn(f)).instanceId();f.run(2);f.messages.clear();f.button(122,1462,31,Equipment.SLOT_WEAPON,32638);message(f,"100% of its charges");
        Native950FiremakingBoosts.degradeCrystalTinderbox(f.p);check(worn(f).getCharges()==5400,"Ordinary spirit costs200");
        check(identity.equals(Native950ItemState.capture(worn(f)).instanceId()),"Charge changes retain exact item UUID");
        Item restored=Native950ItemState.decode(Native950ItemState.capture(worn(f)).encode()).materialize(32638,1);check(restored.getCharges()==5400&&identity.equals(Native950ItemState.capture(restored).instanceId()),"Checkpoint retains partial charge and identity");
        f.p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,restored);f.run(2);f.messages.clear();f.button(122,1462,31,Equipment.SLOT_WEAPON,32638);message(f,"97% of its charges");
        f.button(18,1462,31,Equipment.SLOT_WEAPON,32638);check(worn(f)==null&&f.p.getInventory().getItem(f.p.getInventory().items.lookupSlot(32638)).getCharges()==5400,"Remove retains used charge");
        f.run(2);f.button(122,1473,5,f.p.getInventory().items.lookupSlot(32638),32638);check(worn(f).getCharges()==5400&&identity.equals(Native950ItemState.capture(worn(f)).instanceId()),"Re-wield keeps same instance");
        int count=1;while(worn(f)!=null&&count<40){Native950FiremakingBoosts.degradeCrystalTinderbox(f.p);count++;}check(count==28&&f.p.getInventory().getAmountOf(32208)==1,"28ordinary spirits exhaust to one seed");
        f.clear();f.p.setLocation(new WorldTile(2207,3361,1));World.updateEntityRegion(f.p);f.p.resetMasks();f.wear(32637);count=0;
        while(worn(f)!=null&&count<60){Native950FiremakingBoosts.degradeCrystalTinderbox(f.p);count++;}check(count==56&&f.p.getInventory().getAmountOf(32208)==1,"56Prifddinas spirits exhaust to one seed");
        check(Native950CrystalTools.inPrifddinas(new WorldTile(2208,3367,2)),"Tower of Voices is city");
        for(WorldTile tile:new WorldTile[]{new WorldTile(2207,3361,0),new WorldTile(2111,3361,1),new WorldTile(2304,3361,1),new WorldTile(2207,3263,1),new WorldTile(2207,3456,1),new WorldTile(2207,3361,3)})check(!Native950CrystalTools.inPrifddinas(tile),"Outside footprint or wrong plane has no discount "+tile);
        f.p.setLocation(new WorldTile(3217,3258,0));World.updateEntityRegion(f.p);f.p.resetMasks();f.clear();f.wear(32637);IntUnaryOperator saved=Native950FireSpirit.spawnRolls;
        try{
            WorldObject fire=new WorldObject(2732,10,0,3219,3258,0);Native950FireSpirit.spawnRolls=n->1;
            check(Native950FireSpirit.roll(f.p,fire)==null&&Native950FiremakingBoosts.crystalCharge(f.p)==5600,"Failed spirit roll spends no charge");
            Native950FireSpirit.spawnRolls=n->0;NPC spirit=Native950FireSpirit.roll(f.p,fire);check(spirit!=null&&Native950FiremakingBoosts.crystalCharge(f.p)==5400,"Actual spawned spirit consumes one activation");Native950FireSpirit.despawn(spirit);
            f.wear(39657);Item augmented=worn(f);Native950FiremakingBoosts.degradeCrystalTinderbox(f.p);check(worn(f)==augmented&&Native950FiremakingBoosts.crystalCharge(f.p)==-1&&Native950FiremakingBoosts.crystalTinderbox(f.p),"Augmented retains bonus without ordinary degradation");
        }finally{Native950FireSpirit.spawnRolls=saved;}
        f.wear(32638);worn(f).setCharges(5700);worn(f).generateUUID();Native950FiremakingBoosts.degradeCrystalTinderbox(f.p);
        check(worn(f).getCharges()==5700&&!Native950FiremakingBoosts.crystalTinderbox(f.p),"Invalid charge retained without granting crystal bonus");
        f.clear();f.wear(32638);worn(f).setCharges(200);worn(f).generateUUID();for(int i=0;i<28;i++)f.p.getInventory().items.set(i,new Item(1942));
        int before=World.getRegion(f.p.getRegionId()).getGroundItemsSafe().size();Native950FiremakingBoosts.degradeCrystalTinderbox(f.p);
        check(worn(f)==null&&World.getRegion(f.p.getRegionId()).getGroundItemsSafe().size()==before+1,"Full backpack places spent tool seed on ground");
    }
}
