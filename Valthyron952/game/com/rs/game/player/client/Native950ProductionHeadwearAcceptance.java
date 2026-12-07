package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.io.*;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/** Cache-backed encrypted addon, backpack and worn daily-teleport acceptance. */
public final class Native950ProductionHeadwearAcceptance {
    private static int checks;
    private static long now=20000L*86400000L;
    private static final WorldTile HOME=new WorldTile(3217,3258,0);
    private static void check(boolean ok,String text){checks++;if(!ok)throw new AssertionError(text);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" production headwear checks: all four addon recipes, actual native backpack/worn teleports, daily caps/reset/save, exact item/controller guards and cancellation");
    }
    private static void reset(Native950ProductionUiAcceptance.Fixture f){
        f.player.getControlerManager().removeControlerWithoutCheck();f.clear();f.player.unlock();f.player.setNextWorldTile(null);f.player.setAttackedByDelay(0);f.player.setAttackingDelay(0);
        for(int i=0;i<15;i++)f.player.getEquipment().getItems().set(i,null);
        f.player.setLocation(HOME);World.updateEntityRegion(f.player);f.player.loadMapRegions();f.player.setClientHasLoadedMapRegion();f.player.resetMasks();
        Native950FeatureState.put(f.player,Native950ProductionHeadwear.TAG,null);f.run(2);
    }
    private static void run()throws Exception{
        LongSupplier saved=Native950ProductionHeadwear.clock;Native950ProductionHeadwear.clock=()->now;
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Native950ProductionHeadwear.verify(); assembly(f); teleports(f); guards(f); daily(f);f.run(2);f.drain();
        }finally{Native950ProductionHeadwear.clock=saved;}
    }
    private static void assembly(Native950ProductionUiAcceptance.Fixture f){
        for(int i=0;i<4;i++){
            reset(f);int[] r=Native950ProductionHeadwear.ROWS[i];f.give(r[0],1);f.give(r[1],1);f.run(2);
            double[] before=f.player.getSkills().getXp().clone();
            if(i==3)f.button(r[1],1);else if(i%2==0)f.use(r[0],r[1]);else f.use(r[1],r[0]);f.run(2);
            check(f.amount(r[2])==1&&f.amount(r[0])==0&&f.amount(r[1])==0,"Native addon assembly row "+i);
            check(Arrays.equals(before,f.player.getSkills().getXp()),"Headwear assembly grants no skill XP "+i);
            check(!Native950ProductionHeadwear.combine(f.player,0,r[0],1,r[1])&&f.amount(r[2])==1,"Stale addon claims cannot duplicate output "+i);
        }
        reset(f);f.give(25180,1);f.give(34920,1);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}});
        check(!Native950ProductionHeadwear.combine(f.player,f.slot(25180),25180,f.slot(34920),34920)&&f.amount(25180)==1&&f.amount(34920)==1,"Assembly deletion veto preserves both components");
        f.player.getControlerManager().removeControlerWithoutCheck();
    }
    private static void teleports(Native950ProductionUiAcceptance.Fixture f){
        for(int i=0;i<4;i++){
            reset(f);int[] r=Native950ProductionHeadwear.ROWS[i];WorldTile target=new WorldTile(r[3],r[4],0);World.getRegion(target.getRegionId(),true);
            check(World.isFloorFree(0,r[3],r[4],1),"Exact Wiki teleport tile is walkable "+i);
            f.give(r[2],1);f.run(2);backpack(f,r[2]);check(f.player.getDialogueManager().hasDialogue(),"Backpack Teleport opens confirmation "+i);f.response(1188,13);f.run(2);
            check(HOME.matches(f.player)&&Native950ProductionHeadwear.state(f.player).used[i]==0,"Cancelled confirmation spends no daily use "+i);
            if(i%2==1){f.button(r[2],2);f.run(2);equipment(f,r[2]);}else backpack(f,r[2]);
            f.response(1188,8);f.run(8);
            check(target.matches(f.player)&&Native950ProductionHeadwear.state(f.player).used[i]==1,"Native confirmed teleport lands exactly and spends once "+i);
            check(!f.player.isLocked(),"Teleport releases its own movement lock "+i);
        }
    }
    private static void guards(Native950ProductionUiAcceptance.Fixture f){
        reset(f);f.give(34924,1);f.run(2);backpack(f,34924);int slot=f.slot(34924);f.player.getInventory().items.set(slot,new Item(34924));f.response(1188,8);f.run(7);
        check(HOME.matches(f.player)&&Native950ProductionHeadwear.state(f.player).used[0]==0,"Replacing headwear during confirmation refuses teleport");
        f.run(2);backpack(f,34924);f.response(1188,8);f.player.getInventory().items.set(slot,new Item(34924));f.run(8);
        check(HOME.matches(f.player)&&Native950ProductionHeadwear.state(f.player).used[0]==0&&!f.player.isLocked(),"Replacing headwear during departure spends nothing and unlocks");
        f.player.getControlerManager().startControler(new Controller(){int calls;public void start(){}public boolean processItemTeleport(WorldTile to){return ++calls<2;}});
        f.run(2);backpack(f,34924);f.response(1188,8);f.run(8);
        check(HOME.matches(f.player)&&Native950ProductionHeadwear.state(f.player).used[0]==0&&!f.player.isLocked(),"Arrival controller veto conserves daily use");
        f.player.getControlerManager().removeControlerWithoutCheck();
        f.player.setAttackedByDelay(com.rs.utils.Utils.currentTimeMillis()+10000);backpack(f,34924);f.response(1188,8);f.run(2);
        check(HOME.matches(f.player)&&Native950ProductionHeadwear.state(f.player).used[0]==0,"Common combat refusal conserves daily use");f.player.setAttackedByDelay(0);
    }
    private static void daily(Native950ProductionUiAcceptance.Fixture f)throws Exception{
        reset(f);f.give(34924,1);f.run(2);
        for(int i=1;i<=3;i++){backpack(f,34924);f.response(1188,8);f.run(8);check(Native950ProductionHeadwear.state(f.player).used[0]==i,"Daily teleport "+i+" spends exactly one");}
        backpack(f,34924);check(!f.player.getDialogueManager().hasDialogue()&&Native950ProductionHeadwear.state(f.player).used[0]==3,"Fourth teleport refused");
        ByteArrayOutputStream out=new ByteArrayOutputStream();Native950FeatureState.stored(f.player).encode(new DataOutputStream(out));Native950FeatureState saved=Native950FeatureState.decodeSaved(new DataInputStream(new ByteArrayInputStream(out.toByteArray())));
        Native950FeatureState.put(f.player,195,null);saved.restore(f.player);check(Native950ProductionHeadwear.state(f.player).used[0]==3,"Actual feature envelope retains exhausted daily count");
        f.clear();f.give(34924,1);f.run(2);backpack(f,34924);check(!f.player.getDialogueManager().hasDialogue(),"Replacing the physical item does not reset daily allowance");
        now+=86400000L;check(Native950ProductionHeadwear.state(f.player).used[0]==0,"UTC day rollover refreshes all three uses");backpack(f,34924);f.response(1188,8);f.run(8);check(Native950ProductionHeadwear.state(f.player).used[0]==1,"New day teleport commits new day and one use");
        f.give(32281,1);f.run(2);backpack(f,32281);f.response(1188,8);f.run(8);check(Native950ProductionHeadwear.state(f.player).used[0]==1&&Native950ProductionHeadwear.state(f.player).used[1]==1,"Crafting and Cooking daily allowances are independent");
        byte[] invalid=new Native950ProductionHeadwear.State(Native950ProductionHeadwear.day()).encode();invalid[5]=4;Native950FeatureState.put(f.player,195,invalid);backpack(f,34924);
        check(!Native950ProductionHeadwear.state(f.player).valid&&Arrays.equals(invalid,Native950FeatureState.stored(f.player).get(195)),"Invalid count refuses without overwriting saved bytes");
    }
    private static void backpack(Native950ProductionUiAcceptance.Fixture f,int id){
        int hash=(1473<<16)|5;io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(10);b.writeByte((49+f.clientCipher.getAsInt())&255);b.writeMedium(id);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(f.slot(id));f.send(b);
    }
    private static void equipment(Native950ProductionUiAcceptance.Fixture f,int id){
        int hash=(1462<<16)|31;io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(10);b.writeByte((81+f.clientCipher.getAsInt())&255);b.writeMedium(id);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(Equipment.SLOT_HAT);f.send(b);
    }
}