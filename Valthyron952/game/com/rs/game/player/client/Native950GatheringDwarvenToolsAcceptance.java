package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

public final class Native950GatheringDwarvenToolsAcceptance {
    private static int checks;
    private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();menus();return null;}).get(120,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" dwarven tool lifecycle checks: power, mode, exact charges, merge, overflow, callbacks, save and sound-bearing animations");
    }
    private static void reset(Native950ProductionUiAcceptance.Fixture f){f.player.getControlerManager().removeControlerWithoutCheck();f.clear();Native950FeatureState.put(f.player,Native950GatheringDwarvenTools.TAG,null);}
    private static Item active(Native950ProductionUiAcceptance.Fixture f,int family){return f.player.getInventory().getItem(f.slot(34518+family));}
    private static void giveCharged(Native950ProductionUiAcceptance.Fixture f,int family,int charges){Item item=new Item(34518+family,1,charges);item.generateUUID();for(int s=0;s<28;s++)if(f.player.getInventory().getItem(s)==null){f.player.getInventory().items.set(s,item);return;}throw new AssertionError("No fixture slot");}
    private static void run()throws Exception{
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            for(int family=0;family<3;family++){
                reset(f);f.give(34523+family,2);Native950GatheringDwarvenTools.item(f.player,f.slot(34523+family),"Power-up");
                check(active(f,family).getCharges()==100&&f.amount(34523+family)==1,"One inactive tool becomes100 charges "+family);
                java.util.UUID identity=Native950ItemState.capture(active(f,family)).instanceId();Native950GatheringDwarvenTools.item(f.player,f.slot(34523+family),"Power-up");
                check(active(f,family).getCharges()==200&&f.amount(34523+family)==0&&identity.equals(Native950ItemState.capture(active(f,family)).instanceId()),"Power merges and preserves identity "+family);
                check(Native950GatheringDwarvenTools.mode(f.player,family)==Native950GatheringDwarvenTools.XP,"Initial XP mode "+family);
                Native950GatheringDwarvenTools.item(f.player,f.slot(34518+family),"Change mode");check(Native950GatheringDwarvenTools.mode(f.player,family)==Native950GatheringDwarvenTools.RESOURCE,"Mode toggles "+family);
                Native950GatheringDwarvenTools.Claim claim=Native950GatheringDwarvenTools.claim(f.player,family);check(claim.commit(new Item[]{new Item(317,2)})&&f.amount(317)==2&&active(f,family).getCharges()==199,"Resources and one charge commit together "+family);
                check(!claim.commit(new Item[]{new Item(317,2)})&&f.amount(317)==2,"Claim is single use "+family);
            }
            reset(f);giveCharged(f,2,150);giveCharged(f,2,50);java.util.UUID identity=Native950ItemState.capture(active(f,2)).instanceId();
            check(Native950GatheringDwarvenTools.claim(f.player,2).commit(new Item[0])&&f.amount(34520)==1&&active(f,2).getCharges()==199&&identity.equals(Native950ItemState.capture(active(f,2)).instanceId()),"Existing active tools aggregate on use");
            reset(f);giveCharged(f,2,Integer.MAX_VALUE);check(Native950GatheringDwarvenTools.claim(f.player,2).commit(new Item[0])&&active(f,2).getCharges()==Integer.MAX_VALUE-1,"Large bounded charge does not overflow Item setter");
            f.give(34525,1);Native950GatheringDwarvenTools.item(f.player,f.slot(34525),"Power-up");check(f.amount(34525)==1&&active(f,2).getCharges()==Integer.MAX_VALUE-1,"Overflowing power retains inactive and active charges");
            reset(f);giveCharged(f,2,1);check(Native950GatheringDwarvenTools.claim(f.player,2).commit(new Item[]{new Item(317,2)})&&f.amount(34520)==0&&f.amount(317)==2,"Last charge removes tool only with committed reward");
            reset(f);giveCharged(f,2,10);f.give(229,27);Native950GatheringDwarvenTools.Claim claim=Native950GatheringDwarvenTools.claim(f.player,2);
            check(!claim.canReceive(new Item[]{new Item(317,2)})&&!claim.commit(new Item[]{new Item(317,2)})&&active(f,2).getCharges()==10,"Full backpack retains charge and refuses resources");
            check(claim.commit(new Item[0])&&active(f,2).getCharges()==9,"XP mode can spend while full");
            reset(f);giveCharged(f,2,10);claim=Native950GatheringDwarvenTools.claim(f.player,2);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){return false;}});
            check(!claim.commit(new Item[]{new Item(317,2)})&&active(f,2).getCharges()==10,"Changed controller refuses claim");
            reset(f);giveCharged(f,2,10);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){f.player.getInventory().items.set(f.slot(34520),new Item(34520,1,10));return true;}});claim=Native950GatheringDwarvenTools.claim(f.player,2);
            check(!claim.commit(new Item[]{new Item(317,2)})&&f.amount(317)==0,"Controller item substitution cannot claim rewards");
            reset(f);f.give(34525,1);byte[] bad={2,0};Native950FeatureState.put(f.player,Native950GatheringDwarvenTools.TAG,bad);Native950GatheringDwarvenTools.item(f.player,f.slot(34525),"Power-up");
            check(f.amount(34525)==1&&f.amount(34520)==0&&Arrays.equals(bad,Native950FeatureState.stored(f.player).get(Native950GatheringDwarvenTools.TAG)),"Future mode data preserved without activation");
            reset(f);f.give(34520,1);check(Native950GatheringDwarvenTools.claim(f.player,2).commit(new Item[0])&&active(f,2).getCharges()==99,"Historical uninitialised active tool starts at100");
            Native950GatheringDwarvenTools.item(f.player,f.slot(34520),"Change mode");Native950FeatureState.put(f.player,65000,new byte[]{4,8});
            java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();Native950FeatureState.capture(f.player).encode(new java.io.DataOutputStream(bytes));Native950FeatureState.put(f.player,Native950GatheringDwarvenTools.TAG,null);
            Native950FeatureState.decode(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray()))).restore(f.player);check(Native950GatheringDwarvenTools.mode(f.player,2)==Native950GatheringDwarvenTools.RESOURCE&&Arrays.equals(new byte[]{4,8},Native950FeatureState.stored(f.player).get(65000)),"Mode checkpoint retains unknown features");
            f.player.reset(true);check(Native950GatheringDwarvenTools.mode(f.player,2)==Native950GatheringDwarvenTools.RESOURCE,"Mode survives death reset");
            for(int i=0;i<3;i++)check(com.rs.cache.loaders.AnimationDefinitions.getAnimationDefinitions(Native950GatheringDwarvenTools.animation(i)).handledSounds!=null,"Matching native tool animation carries sounds "+i);
            f.run(2);
        }
    }
    private static void menus()throws Exception{
        try(Native950FishingOutfitAcceptance.Fixture f=new Native950FishingOutfitAcceptance.Fixture()){
            for(int family=0;family<3;family++){
                f.clear();Native950FeatureState.put(f.p,Native950GatheringDwarvenTools.TAG,null);f.give(34523+family,1);f.run(2);
                f.button(18,1473,5,f.p.getInventory().items.lookupSlot(34523+family),34523+family);
                f.run(2);
                int slot=f.p.getInventory().items.lookupSlot(34518+family);Item active=f.p.getInventory().getItem(slot);
                check(active!=null&&active.getCharges()==100&&f.p.getInventory().getAmountOf(34523+family)==0,"Encrypted Power-up route "+family);
                f.button(49,1473,5,slot,34518+family);
                check(Native950GatheringDwarvenTools.mode(f.p,family)==Native950GatheringDwarvenTools.RESOURCE&&active.getCharges()==100,"Encrypted Change mode route "+family);
                f.button(89,1473,5,slot,34518+family);
                check(active==f.p.getInventory().getItem(slot)&&active.getCharges()==100,"Encrypted Check charges preserves selected tool "+family);
            }
            f.run(2);
        }
    }
}
