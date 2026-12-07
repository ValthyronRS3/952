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

/** Cooking urns use real native settings, backpack packets and actual Cooking actions. */
public final class Native950CookingUrnsAcceptance {
    private static int checks;
    private static double rate;
    private static void check(boolean value, String message) { checks++; if (!value) throw new AssertionError(message); }
    private static boolean near(double a,double b) { return Math.abs(a-b)<0.0001; }
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{ run(); return null; }).get(120,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" Cooking urn checks: cap, exquisite exception, automatic and native manual teleport, enhancer charges, exact-once/veto, real Cooking and duplicate-food overflow");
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
            f.level(Skills.COOKING,120); double xp=f.xp(Skills.COOKING); f.player.getSkills().addXp(Skills.COOKING,100); rate=(f.xp(Skills.COOKING)-xp)/100;
            caps(f); effigies(f); restore(f); teleport(f); realCook(f); duplicate(f); f.run(2); f.drain();
        }
    }
    private static void caps(Native950ProductionUiAcceptance.Fixture f) {
        reset(f); f.player.getBank().bankTabs=new Item[][]{{new Item(20354,9)}}; f.give(20360,1); f.give(20352,2);
        check(Native950CookingBoosts.started(f.player)==10,"All non-exquisite tiers count bank and backpack");
        check(Native950CookingBoosts.fillUrn(f.player,1,30)==0&&f.amount(20352)==2,"Ten started urns refuse another ordinary urn");
        f.give(59126,1); check(Native950CookingBoosts.fillUrn(f.player,1,30)==300&&f.amount(59127)==1,"Exquisite starts despite ordinary cap");
        check(Native950CookingBoosts.started(f.player)==10,"Exquisite does not count toward ordinary cap");
        reset(f); f.player.getBank().bankTabs=new Item[][]{{new Item(20354,9)}}; f.give(20353,1); f.give(20352,1);
        f.player.getInventory().getItem(f.slot(20353)).setCharges(19900);
        check(Native950CookingBoosts.fillUrn(f.player,1,30)==100&&f.amount(20354)==1&&f.amount(20352)==1,"Tenth partial finishes but excess cannot start eleventh");
        reset(f); f.give(20352,2); check(Native950CookingBoosts.fillUrn(f.player,1,2030)==20300,"Excess base XP crosses one urn boundary");
        check(f.amount(20354)==1&&f.player.getInventory().getItem(f.slot(20353)).getCharges()==300,"Leftover enters next urn with automatic teleport disabled");
    }
    private static void effigies(Native950ProductionUiAcceptance.Fixture f) {
        reset(f); f.give(20352,1); f.give(50508,1);
        check(Native950CookingBoosts.fillUrn(f.player,1,30)==0&&f.amount(20352)==1&&f.amount(20353)==0,"Empty volatile effigy takes priority over starting Cooking urn");
        reset(f); f.give(20353,1); f.give(50512,1); Item urn=f.player.getInventory().getItem(f.slot(20353)); urn.setCharges(700);
        check(Native950CookingBoosts.fillUrn(f.player,1,30)==0&&urn.getCharges()==700,"Active explosive effigy takes priority over partially filled Cooking urn");
        reset(f); f.give(20352,1); f.give(50514,1);
        check(Native950CookingBoosts.fillUrn(f.player,1,30)==300&&f.amount(20353)==1,"Unrelated erratic effigy does not suppress Cooking urn");
        reset(f); f.give(20352,1); f.give(50510,1);
        check(Native950CookingBoosts.fillUrn(f.player,1,30)==300&&f.amount(20353)==1,"Full volatile effigy no longer suppresses Cooking urn");
    }
    private static void restore(Native950ProductionUiAcceptance.Fixture f) {
        reset(f); Item partial=new Item(20353);partial.setCharges(400);partial.generateUUID();
        java.util.UUID identity=Native950ItemState.capture(partial).instanceId();
        f.player.getBank().bankTabs=new Item[][]{{partial}};f.give(20352,2);
        check(Native950CookingBoosts.fillUrn(f.player,1,30)==300,"Banked partial urn resumes filling");
        Item current=f.player.getInventory().getItem(f.slot(20353));
        check(current.getCharges()==700&&identity.equals(Native950ItemState.capture(current).instanceId())&&f.amount(20352)==2&&f.player.getBank().getItem(20353)==null,"Bank transfer preserves progress, identity and unused empty urns");
        f.give(20376,1);check(Native950CookingBoosts.fillUrn(f.player,90,20)==0&&f.amount(20377)==0,"Unsuitable existing partial cannot start another Cooking tier");
        reset(f);partial=new Item(20353);partial.setCharges(700);partial.generateUUID();f.player.getBank().bankTabs=new Item[][]{{partial}};f.give(20352,1);f.give(229,27);
        check(Native950CookingBoosts.fillUrn(f.player,1,30)==0&&f.amount(20352)==1&&f.player.getBank().bankTabs[0][0]==partial,"Full backpack conserves banked partial and empty urn");
        f.player.getInventory().items.set(f.slot(229),null);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){return false;}});
        check(Native950CookingBoosts.fillUrn(f.player,1,30)==0&&f.player.getBank().bankTabs[0][0]==partial,"Controller veto cannot move banked urn or begin second urn");
        f.player.getControlerManager().removeControlerWithoutCheck();
    }
    private static void teleport(Native950ProductionUiAcceptance.Fixture f) {
        reset(f); f.give(20354,1); f.give(36837,1);
        Native950FeatureState.put(f.player,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,40*Native950ChargePack.UNIT).encode());
        f.run(2); int op=option(20354,"Teleport urn"); double xp=f.xp(Skills.COOKING); f.button(20354,op);f.run(2);
        check(f.amount(20354)==0&&near(f.xp(Skills.COOKING)-xp,500*rate)&&Native950ChargePack.charges(f.player)==20,"Encrypted manual teleport awards400+25% and spends20 charges");
        int slot=0; xp=f.xp(Skills.COOKING);check(!Native950CookingBoosts.urnOption(f.player,slot,20354,"Teleport urn")&&f.xp(Skills.COOKING)==xp&&Native950ChargePack.charges(f.player)==20,"Stale urn teleport cannot duplicate XP or spend charges");
        f.give(20354,1); f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){return false;}});
        xp=f.xp(Skills.COOKING);check(!Native950CookingBoosts.urnOption(f.player,f.slot(20354),20354,"Teleport urn")&&f.amount(20354)==1&&f.xp(Skills.COOKING)==xp&&Native950ChargePack.charges(f.player)==20,"Controller veto retains urn, XP and enhancer charges");
        f.player.getControlerManager().removeControlerWithoutCheck(); Native950FeatureState.put(f.player,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,19*Native950ChargePack.UNIT).encode());
        xp=f.xp(Skills.COOKING); f.button(20354,op); f.run(2);check(near(f.xp(Skills.COOKING)-xp,400*rate)&&Native950ChargePack.charges(f.player)==19,"Insufficient enhancer power keeps19 charges and grants ordinary XP");
        reset(f); check(Native950GameSettings.set(f.player,41748,1),"Automatic urn setting enabled"); f.give(20353,1);f.give(20352,1);f.give(36837,1);
        f.player.getInventory().getItem(f.slot(20353)).setCharges(19900);Native950FeatureState.put(f.player,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,20*Native950ChargePack.UNIT).encode());
        xp=f.xp(Skills.COOKING);Native950CookingBoosts.fillUrn(f.player,1,30);
        check(f.amount(20354)==0&&near(f.xp(Skills.COOKING)-xp,500*rate)&&Native950ChargePack.charges(f.player)==0,"Automatic teleport uses enhancer once at exact balance");
        check(f.player.getInventory().getItem(f.slot(20353)).getCharges()==200,"Automatic teleport preserves leftover fill");
    }
    private static void realCook(Native950ProductionUiAcceptance.Fixture f) {
        reset(f); WorldObject range=f.station(9682); f.level(Skills.COOKING,120); check(Native950GameSettings.set(f.player,41748,1),"Actual cook automatic setting");
        f.give(20353,1);f.player.getInventory().getItem(f.slot(20353)).setCharges(19900);f.give(317,1);f.run(2);
        double xp=f.xp(Skills.COOKING);check(Native950Cooking.start(f.player,range,317,315,1),"Actual range cooking starts");f.run(8);
        check(f.amount(315)==1&&f.amount(20354)==0&&f.amount(20353)==0&&near(f.xp(Skills.COOKING)-xp,430*rate),"Actual shrimp completion fills and automatically teleports urn");
        reset(f); f.give(20352,1); f.give(50509,1); f.give(317,1);
        f.player.getInventory().getItem(f.slot(50509)).setCharges(599990); f.run(2);
        check(Native950Cooking.start(f.player,range,317,315,1),"Effigy-finishing actual shrimp starts"); f.run(8);
        check(f.amount(315)==1&&f.amount(50510)==1&&f.amount(20352)==1&&f.amount(20353)==0,"Cooking award finishing an effigy cannot also start an urn");
    }
    private static void duplicate(Native950ProductionUiAcceptance.Fixture f) {
        reset(f);f.player.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(34924));
        for(int product:new int[]{26313,42254,48688})check(Native950CookingBoosts.duplicates(f.player,null,product,0,99)==0,"Toque excludes soup or primal feast "+product);
        check(Native950CookingBoosts.duplicates(f.player,null,60774,0,99)==1,"Toque includes apex sinew");
        f.player.getBank().bankTabs=new Item[][]{{new Item(315,Integer.MAX_VALUE)}};int before=ground(f,315);
        Native950CookingBoosts.bankOrDrop(f.player,315);check(f.player.getBank().bankTabs[0][0].getAmount()==Integer.MAX_VALUE&&ground(f,315)==before+1,"Bank stack overflow leaves exactly one recoverable duplicate");
        check(Native950CookingBoosts.duplicate(f.player,null,315,0,99)==1&&f.amount(315)==1&&ground(f,315)==before+1,"Toque bank overflow first delivers to available backpack");
        f.give(229,27);Native950CookingBoosts.duplicate(f.player,null,315,0,99);
        check(ground(f,315)==before+2,"Toque with full bank and backpack drops exactly one serving");
        for(FloorItem item:new ArrayList<FloorItem>(World.getRegion(f.player.getRegionId()).getGroundItemsSafe()))if(item.getId()==315)World.removeGroundItem(item);
    }
    private static int ground(Native950ProductionUiAcceptance.Fixture f,int id){int count=0;for(FloorItem item:World.getRegion(f.player.getRegionId()).getGroundItemsSafe())if(item.getId()==id)count+=item.getAmount();return count;}
    private static int option(int id,String name){String[] options=ItemDefinitions.getItemDefinitions(id).inventoryOptions;for(int i=0;i<options.length;i++)if(name.equals(options[i]))return i+1;throw new AssertionError("Missing cache menu "+id+" "+name);}
}