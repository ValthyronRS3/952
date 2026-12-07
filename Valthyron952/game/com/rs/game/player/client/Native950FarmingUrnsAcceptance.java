package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

/** Farming urns use real native settings, backpack packets and actual Farming actions. */
public final class Native950FarmingUrnsAcceptance {
    private static int checks;
    private static double rate;
    private static void check(boolean value, String message) { checks++; if (!value) throw new AssertionError(message); }
    private static boolean near(double a,double b) { return Math.abs(a-b)<0.0001; }
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{ run(); return null; }).get(120,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" Farming urn checks: cap, exquisite exception, automatic and native manual teleport, enhancer charges, exact-once/veto, real Farming, malformed state and overflow");
    }
    private static void reset(Native950ProductionUiAcceptance.Fixture f) {
        f.player.getControlerManager().removeControlerWithoutCheck(); f.clear();
        f.player.getBank().bankTabs=new Item[][]{new Item[0]};
        for(int slot=0;slot<15;slot++)f.player.getEquipment().getItems().set(slot,null);
        Native950FeatureState.put(f.player,Native950ChargePack.TAG,null);
        check(Native950GameSettings.set(f.player,41748,0),"Automatic urn setting can be disabled");
    }
    private static void run() throws Exception {
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()) {
            f.level(Skills.FARMING,120); double xp=f.xp(Skills.FARMING); f.player.getSkills().addXp(Skills.FARMING,100); rate=(f.xp(Skills.FARMING)-xp)/100;
            caps(f); restore(f); teleport(f); realHarvest(f); effigy(f); malformed(f); f.run(2); f.drain();
        }
    }
    private static void caps(Native950ProductionUiAcceptance.Fixture f) {
        reset(f); f.player.getBank().bankTabs=new Item[][]{{new Item(40810,9)}}; f.give(40818,1); f.give(40808,2);
        check(Native950FarmingBoosts.started(f.player)==10,"All non-exquisite tiers count bank and backpack");
        check(Native950FarmingBoosts.fillUrn(f.player,1,30)==0&&f.amount(40808)==2,"Ten started urns refuse another ordinary urn");
        f.give(59145,1); check(Native950FarmingBoosts.fillUrn(f.player,1,30)==300&&f.amount(59146)==1,"Exquisite starts despite ordinary cap");
        check(Native950FarmingBoosts.started(f.player)==10,"Exquisite does not count toward ordinary cap");
        reset(f); f.player.getBank().bankTabs=new Item[][]{{new Item(40810,9)}}; f.give(40809,1); f.give(40808,1);
        f.player.getInventory().getItem(f.slot(40809)).setCharges(10900);
        check(Native950FarmingBoosts.fillUrn(f.player,1,30)==100&&f.amount(40810)==1&&f.amount(40808)==1,"Tenth partial finishes but excess cannot start eleventh");
        reset(f); f.give(40808,2); check(Native950FarmingBoosts.fillUrn(f.player,1,1130)==11300,"Excess base XP crosses one urn boundary");
        check(f.amount(40810)==1&&f.player.getInventory().getItem(f.slot(40809)).getCharges()==300,"Leftover enters next urn with automatic teleport disabled");
    }
    private static void restore(Native950ProductionUiAcceptance.Fixture f) {
        reset(f); Item partial=new Item(40809);partial.setCharges(400);partial.generateUUID();
        java.util.UUID identity=Native950ItemState.capture(partial).instanceId();
        f.player.getBank().bankTabs=new Item[][]{{partial}};f.give(40808,2);
        check(Native950FarmingBoosts.fillUrn(f.player,1,30)==300,"Banked partial urn resumes filling");
        Item current=f.player.getInventory().getItem(f.slot(40809));
        check(current.getCharges()==700&&identity.equals(Native950ItemState.capture(current).instanceId())&&f.amount(40808)==2&&f.player.getBank().getItem(40809)==null,"Bank transfer preserves progress, identity and unused empty urns");
        f.give(40840,1);check(Native950FarmingBoosts.fillUrn(f.player,90,20)==0&&f.amount(40841)==0,"Unsuitable existing partial cannot start another Farming tier");
        reset(f);partial=new Item(40809);partial.setCharges(700);partial.generateUUID();f.player.getBank().bankTabs=new Item[][]{{partial}};f.give(40808,1);f.give(229,27);
        check(Native950FarmingBoosts.fillUrn(f.player,1,30)==0&&f.amount(40808)==1&&f.player.getBank().bankTabs[0][0]==partial,"Full backpack conserves banked partial and empty urn");
        f.player.getInventory().items.set(f.slot(229),null);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){return false;}});
        check(Native950FarmingBoosts.fillUrn(f.player,1,30)==0&&f.player.getBank().bankTabs[0][0]==partial,"Controller veto cannot move banked urn or begin second urn");
        f.player.getControlerManager().removeControlerWithoutCheck();
    }
    private static void teleport(Native950ProductionUiAcceptance.Fixture f) {
        reset(f); f.give(40810,1); f.give(36837,1);
        Native950FeatureState.put(f.player,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,40*Native950ChargePack.UNIT).encode());
        f.run(2); int op=option(40810,"Teleport urn"); double xp=f.xp(Skills.FARMING); f.button(40810,op);f.run(2);
        check(f.amount(40810)==0&&near(f.xp(Skills.FARMING)-xp,275*rate)&&Native950ChargePack.charges(f.player)==20,"Encrypted manual teleport awards220+25% and spends20 charges");
        int slot=0; xp=f.xp(Skills.FARMING);check(!Native950FarmingBoosts.urnOption(f.player,slot,40810,"Teleport urn")&&f.xp(Skills.FARMING)==xp&&Native950ChargePack.charges(f.player)==20,"Stale urn teleport cannot duplicate XP or spend charges");
        f.give(40810,1); f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){return false;}});
        xp=f.xp(Skills.FARMING);check(!Native950FarmingBoosts.urnOption(f.player,f.slot(40810),40810,"Teleport urn")&&f.amount(40810)==1&&f.xp(Skills.FARMING)==xp&&Native950ChargePack.charges(f.player)==20,"Controller veto retains urn, XP and enhancer charges");
        f.player.getControlerManager().removeControlerWithoutCheck(); Native950FeatureState.put(f.player,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,19*Native950ChargePack.UNIT).encode());
        xp=f.xp(Skills.FARMING); f.button(40810,op); f.run(2);check(near(f.xp(Skills.FARMING)-xp,220*rate)&&Native950ChargePack.charges(f.player)==19,"Insufficient enhancer power keeps19 charges and grants ordinary XP");
        reset(f); check(Native950GameSettings.set(f.player,41748,1),"Automatic urn setting enabled"); f.give(40809,1);f.give(40808,1);f.give(36837,1);
        f.player.getInventory().getItem(f.slot(40809)).setCharges(10900);Native950FeatureState.put(f.player,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,20*Native950ChargePack.UNIT).encode());
        xp=f.xp(Skills.FARMING);Native950FarmingBoosts.fillUrn(f.player,1,30);
        check(f.amount(40810)==0&&near(f.xp(Skills.FARMING)-xp,275*rate)&&Native950ChargePack.charges(f.player)==0,"Automatic teleport uses enhancer once at exact balance");
        check(f.player.getInventory().getItem(f.slot(40809)).getCharges()==200,"Automatic teleport preserves leftover fill");
    }
    private static void realHarvest(Native950ProductionUiAcceptance.Fixture f) {
        reset(f);f.level(Skills.FARMING,120);WorldObject herb=Native950FarmingExtrasAcceptance.object(8150,3058,3311);Native950FarmingExtrasAcceptance.approach(f,herb);
        check(Native950GameSettings.set(f.player,41748,1),"Actual harvest automatic setting");f.give(40809,1);f.player.getInventory().getItem(f.slot(40809)).setCharges(10900);f.run(2);
        Native950Farming.Crop crop=Native950Farming.crop(5291);long now=System.currentTimeMillis();Native950Farming.restore(f.player,java.util.Collections.singletonList(new Native950Farming.Plot(8150,3058,3311,0,5291,now-crop.growMillis-1000,true,0,1,crop.cycles<<13,now)));
        Native950Farming.refresh(f.player);f.drain();double xp=f.xp(Skills.FARMING);check(Native950Farming.harvest(f.player,herb),"Actual herb harvesting starts");f.run(8);
        check(f.amount(crop.produce)==1&&f.amount(40810)==0&&f.amount(40809)==0&&near(f.xp(Skills.FARMING)-xp,232.5*rate),"Actual final Guam harvest fills and automatically teleports urn");
    }
    private static void malformed(Native950ProductionUiAcceptance.Fixture f) {
        reset(f);Item partial=new Item(40809,1,-1);f.player.getInventory().items.set(0,partial);
        check(Native950FarmingBoosts.fillUrn(f.player,1,30)==0&&partial.getCharges()==-1,"Negative charge data preserved without granting fill");partial.setCharges(11001);
        check(Native950FarmingBoosts.fillUrn(f.player,1,30)==0&&partial.getCharges()==11001,"Overfilled data never creates negative XP");partial.setCharges(0);
        check(Native950FarmingBoosts.fillUrn(f.player,1,Double.NaN)==0&&Native950FarmingBoosts.fillUrn(f.player,1,Double.POSITIVE_INFINITY)==0&&partial.getCharges()==0,"Invalid XP input remains a no-op");
        f.player.getBank().bankTabs=new Item[][]{{new Item(40810,Integer.MAX_VALUE),new Item(40818,Integer.MAX_VALUE)}};
        check(Native950FarmingBoosts.started(f.player)==Integer.MAX_VALUE,"Corrupt large quantities cannot overflow ten-urn cap");
    }
    private static void effigy(Native950ProductionUiAcceptance.Fixture f) {
        reset(f);f.give(40808,1);f.give(50514,1);
        check(Native950FarmingBoosts.fillUrn(f.player,9,12.5)==0&&f.amount(40808)==1,"Empty compatible effigy takes priority before activation");
        f.player.getInventory().items.set(f.slot(50514),new Item(50515,1,599990));
        Native950Farming.award(f.player,8150,1,Native950Farming.XP_GATHER,9);
        check(f.amount(50516)==1&&f.amount(40808)==1&&f.amount(40809)==0,"Award completing an effigy cannot also start an urn");
        check(Native950FarmingBoosts.fillUrn(f.player,9,12.5)==125&&f.amount(40809)==1,"Next award fills urn after effigy is full");
    }
    private static int option(int id,String name){String[] options=ItemDefinitions.getItemDefinitions(id).inventoryOptions;for(int i=0;i<options.length;i++)if(name.equals(options[i]))return i+1;throw new AssertionError("Missing cache menu "+id+" "+name);}
}
