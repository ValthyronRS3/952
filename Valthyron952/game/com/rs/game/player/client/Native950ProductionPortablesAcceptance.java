package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.game.tasks.WorldTasksManager;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import java.util.function.IntSupplier;

/** Real world objects, inventory transactions, timers and encrypted portable options. No saves/listener. */
public final class Native950ProductionPortablesAcceptance {
    private static int checks;
    private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" portable checks: all three deploy/extend paths, original-expiry survival, repeated 60-minute cap, exact token conservation, replacement identity, controller/stale-item refusals, shared use, attunement replacement and both brooch variants");
    }
    private static void ticks(int n){for(int i=0;i<n;i++)WorldTasksManager.processTasks();}
    private static void free(Native950ProductionUiAcceptance.Fixture f){
        for(int y=3255;y<3290;y++)for(int x=3205;x<3250;x++){
            boolean valid=true;for(int dx=-2;dx<=2;dx++)for(int dy=-2;dy<=2;dy++)if(!World.isFloorFree(0,x+dx,y+dy,1)||World.getObjectWithType(new WorldTile(x+dx,y+dy,0),10)!=null)valid=false;
            if(!valid)continue;f.player.setLocation(new WorldTile(x,y,0));World.updateEntityRegion(f.player);f.player.resetMasks();f.player.resetWalkSteps();f.run(2);return;
        }throw new AssertionError("No portable deployment tile");
    }
    private static WorldObject deploy(Native950ProductionUiAcceptance.Fixture f,int id){
        f.clear();free(f);f.give(id,14);f.run(2);f.button(id,1);f.run(5);
        WorldObject result=null;for(WorldObject object:Native950ProductionPortables.live())if(Native950ProductionPortables.item(object)==id&&Native950ProductionPortables.remaining(object)>0&&Native950Mining.inReach(f.player,object)){result=object;break;}
        check(result!=null&&f.amount(id)==13,"Native deploy consumes exactly one "+id);check(Native950ProductionPortables.remaining(result)==500,"Initial five-minute timer "+id);return result;
    }
    private static void run()throws Exception{
        for(int id:new int[]{31042,31044,35226})try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            WorldObject object=deploy(f,id);
            f.moveAway(object);f.useObject(id,f.slot(id),(1473<<16)|5,object);
            for(int i=0;i<100&&!f.menu().isOpen();i++)f.run(1);
            check(f.menu().isOpen(),"Distant item-on-portable approaches and opens extension "+id);f.choose(0);f.run(2);
            check(f.amount(id)==12&&Native950ProductionPortables.remaining(object)==1000,"Item-on-object extension "+id);
            ticks(500);check(World.getObjectWithType(object,10)==object&&Native950ProductionPortables.remaining(object)==500,"Extension survives original expiry "+id);
            f.button(id,2);check(f.menu().isOpen(),"Inventory Extend existing opens native choices "+id);f.choose(1);f.run(2);
            check(Native950ProductionPortables.remaining(object)==6000&&f.amount(id)==1,"Max choice adds exactly eleven tokens "+id);
            f.button(id,2);f.run(1);check(f.amount(id)==1&&Native950ProductionPortables.remaining(object)==6000,"Cap refuses without consuming "+id);
            ticks(500);check(Native950ProductionPortables.extend(f.player,object,f.slot(id),id,1)&&Native950ProductionPortables.remaining(object)==6000&&f.amount(id)==0,"Soft cap can be reached again "+id);
            f.give(id,1);f.run(2);ticks(500);Native950ProductionPortables.open(f.player,object,f.slot(id),id,f.menu());
            WorldObject replacement=new WorldObject(object.getId(),object.getType(),object.getRotation(),object.getX(),object.getY(),object.getPlane());Native950ProductionPortables.spawn(replacement);
            f.choose(0);f.run(2);check(f.amount(id)==1&&Native950ProductionPortables.remaining(replacement)==500,"Stale menu cannot extend replacement "+id);
            ticks(1);check(World.getObjectWithType(replacement,10)==replacement&&Native950ProductionPortables.remaining(replacement)==499,"Old scheduled expiry cannot remove replacement "+id);
            ticks(498);check(World.getObjectWithType(replacement,10)==replacement,"Replacement lives for its full duration "+id);
            ticks(1);check(World.getObjectWithType(replacement,10)!=replacement&&Native950ProductionPortables.remaining(replacement)==0,"Replacement expires at five minutes "+id);
        }
        guards();shared();boosts();
    }
    private static void guards()throws Exception{
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            WorldObject object=deploy(f,31042);int slot=f.slot(31042);
            Native950ProductionPortables.open(f.player,object,slot,31042,f.menu());
            f.player.getInventory().items.set(slot,new Item(31042,13));f.choose(0);f.run(2);
            check(f.amount(31042)==13&&Native950ProductionPortables.remaining(object)==500,"Replacement inventory instance rejects deferred extension");
            f.player.getControlerManager().startControler(new Controller(){public void start(){}@Override public boolean canDeleteInventoryItem(int id,int count){return false;}});
            check(!Native950ProductionPortables.extend(f.player,object,slot,31042,1)&&f.amount(31042)==13&&Native950ProductionPortables.remaining(object)==500,"Controller refusal keeps item and timer");
            f.player.getControlerManager().removeControlerWithoutCheck();
            f.player.getControlerManager().startControler(new Controller(){public void start(){}@Override public boolean canDeleteInventoryItem(int id,int count){World.removeObject(object);return true;}});
            check(!Native950ProductionPortables.extend(f.player,object,slot,31042,1)&&f.amount(31042)==13,"Controller removal between preview and commit cannot eat token");
            f.player.getControlerManager().removeControlerWithoutCheck();ticks(1);
        }
    }
    private static void shared()throws Exception{
        WorldObject object;Player owner;
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){object=deploy(f,31044);owner=f.player;}
        try(Native950ProductionUiAcceptance.Fixture other=new Native950ProductionUiAcceptance.Fixture()){
            other.player.setLocation(new WorldTile(object.getX()-1,object.getY(),object.getPlane()));World.updateEntityRegion(other.player);other.player.resetMasks();other.run(2);other.give(31044,1);other.run(2);
            check(owner!=other.player&&Native950ProductionPortables.extend(other.player,object,other.slot(31044),31044,1),"Another player extends station after original owner leaves");
            check(other.amount(31044)==0&&Native950ProductionPortables.remaining(object)==1000,"Shared extension exact debit/timer");World.removeObject(object);ticks(1);
        }
    }
    private static void boosts()throws Exception{
        IntSupplier original=Native950PortableCrafter.rolls;
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            WorldObject well=f.station(89770);WorldObject crafter=new WorldObject(106594,10,0,well.getX()+1,well.getY(),well.getPlane());World.spawnObject(crafter);f.stations.add(crafter);
            f.player.setLocation(new WorldTile(well.getX(),well.getY()-1,well.getPlane()));World.updateEntityRegion(f.player);f.player.resetMasks();f.run(2);
            Native950HerbloreBoosts.object(f.player,well,1,f.menu());check(Native950HerbloreBoosts.attunedWell(f.player)==well,"Well attunes within its nine-square-wide effect");
            Native950PortableCrafter.attune(f.player,crafter);check(Native950HerbloreBoosts.attunedWell(f.player)==null&&Native950PortableCrafter.attuned(f.player)==crafter,"Crafter replaces well attunement");
            Native950HerbloreBoosts.object(f.player,well,1,f.menu());check(Native950PortableCrafter.attuned(f.player)==null,"Well replaces crafter attunement");
            Native950PortableCrafter.attune(f.player,crafter);
            Native950Production.Recipe gem=null;for(Native950Production.Recipe r:Native950Crafting.recipes())if(r.label.startsWith("Cut gem:")&&r.usesInput(1617)){gem=r;break;}
            check(gem!=null,"Diamond cutting row");Native950PortableCrafter.rolls=()->9;
            for(int brooch:new int[]{50462,50464}){
                f.clear();f.player.getEquipment().getItems().set(Equipment.SLOT_POCKET,new Item(brooch));Native950PortableCrafter.attune(f.player,crafter);
                Native950PortableCrafter.completed(f.player,gem);check(f.amount(1617)==1,"Brooch variant doubles gem save chance "+brooch);
                WorldObject range=new WorldObject(89768,10,0,well.getX(),well.getY(),well.getPlane());
                check(Native950CookingBoosts.duplicates(f.player,range,99,9)==1&&Native950CookingBoosts.duplicates(f.player,range,99,10)==0,"Brooch variant doubles range food chance "+brooch);
                Native950Cooking.choices(f.player,range);check(Native950PortableCrafter.attuned(f.player)==null,"Cooking portable replaces crafter attunement");
            }
            f.player.getEquipment().getItems().set(Equipment.SLOT_POCKET,null);
        }finally{Native950PortableCrafter.rolls=original;}
    }
}