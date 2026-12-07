package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.client.Native950ProductionUiAcceptance.Fixture;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Garden stock and seed teleports exercised through real native option packets and engine ticks. */
public final class Native950FarmingSandSeedAcceptance {
    static int checks;
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{Native950FarmingSandSeed.verify();try(Fixture f=new Fixture()){shop(f);teleports(f);refusals(f);wilderness(f);}return null;}).get(120,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"Scheduler healthy");System.out.println("PASS: "+checks+" Garden sand seed checks: purchased reward, encrypted Plant, single/reusable items, atomic interruptions and Wilderness limits");
    }
    static void reset(Fixture f){f.player.getControlerManager().forceStop();f.player.unlock();f.player.setAttackedBy(null);f.player.setAttackedByDelay(0);f.player.setAttackingDelay(0);f.player.setCanPvp(false);f.player.setNextWorldTile(null);f.clear();at(f,3217,3258);}
    static void at(Fixture f,int x,int y){f.player.setLocation(new WorldTile(x,y,0));World.updateEntityRegion(f.player);f.player.loadMapRegions();f.player.setClientHasLoadedMapRegion();f.player.resetMasks();f.run(2);}
    static boolean arrived(Fixture f){return f.player.getX()==3320&&f.player.getY()==3307&&f.player.getPlane()==0;}
    static void plant(Fixture f,int id){f.button(id,1);f.run(8);}
    static void response(Fixture f,int choice){f.response(1188,8+5*choice);}
    static void shop(Fixture f){
        reset(f);f.level(Skills.FARMING,50);Native950FarmingGarden.join(f.player);Native950FarmingGarden.State s=Native950FarmingGarden.state(f.player);s.favour=1000;Native950FeatureState.put(f.player,192,Native950FarmingGarden.encode(s));
        NPC npc=NPC.createNative950Diagnostic(3341,f.player.transform(1,0,0));World.addNative950Npc(npc);World.updateEntityRegion(npc);f.run(2);
        try{Native950FarmingGarden.interact(f.player,npc,3);response(f,3);response(f,3);response(f,3);response(f,0);
            check(f.amount(54003)==0&&Native950FarmingGarden.favour(f.player)==1000,"Sand seed purchase waits for confirmation");response(f,0);
            check(f.amount(54003)==1&&Native950FarmingGarden.favour(f.player)==500,"Final consumable page sells pinned Sand seed for500");f.input.walking();
        }finally{World.removeNative950Npc(npc);}
    }
    static void teleports(Fixture f){
        f.give(54003,1);f.run(2);double xp=f.xp(Skills.FARMING),magic=f.xp(Skills.MAGIC);f.button(54003,1);f.run(1);
        check(f.amount(54003)==2&&!arrived(f),"Seed remains carried before departure");f.run(7);
        check(arrived(f)&&f.amount(54003)==1&&!f.player.isLocked(),"Encrypted Plant consumes exactly one seed at successful arrival");
        check(f.xp(Skills.FARMING)==xp&&f.xp(Skills.MAGIC)==magic,"Item teleport grants no invented skill XP");
        reset(f);f.give(54004,1);f.run(2);Item item=f.player.getInventory().getItem(f.slot(54004));plant(f,54004);
        check(arrived(f)&&f.player.getInventory().getItem(f.slot(54004))==item,"Mystical seed remains the same item after teleport");at(f,3217,3258);plant(f,54004);check(arrived(f)&&f.amount(54004)==1,"Mystical seed permits repeated teleports");
        check(!Native950FarmingSandSeed.handles(54005,"Plant")&&!Native950FarmingSandSeed.handles(54003,"Destroy"),"Noted seed and unrelated options excluded");
    }
    static void refusals(Fixture f){
        reset(f);f.give(54003,1);f.run(2);f.player.setAttackedByDelay(com.rs.utils.Utils.currentTimeMillis());plant(f,54003);
        check(!arrived(f)&&f.amount(54003)==1,"Recent combat prevents teleport and keeps seed");
        for(int mode=0;mode<5;mode++){
            reset(f);f.give(54003,1);f.run(2);final int kind=mode,slot=f.slot(54003);
            f.player.getControlerManager().startControler(new Controller(){int calls;public void start(){}public boolean processItemTeleport(WorldTile to){calls++;return kind!=0||calls<2;}
                public boolean canDeleteInventoryItem(int id,int amount){if(kind==1)return false;if(kind==2)f.player.getInventory().items.set(slot,new Item(54003));if(kind==3)f.player.getControlerManager().forceStop();if(kind==4)f.player.lock(300);return true;}});
            plant(f,54003);check(!arrived(f)&&f.amount(54003)==1,"Departure callback refuses without item loss mode"+mode);
        }
        reset(f);f.give(54003,1);f.run(2);int slot=f.slot(54003);f.button(54003,1);f.run(1);f.player.getInventory().items.set(slot,new Item(54003));f.run(7);
        check(!arrived(f)&&f.amount(54003)==1,"Replaced selected item interrupts pending trip");
        reset(f);f.give(54003,1);f.give(229,27);f.run(2);plant(f,54003);check(arrived(f)&&f.amount(54003)==0&&f.amount(229)==27,"Full backpack can consume one seed without unrelated loss");
    }
    static void wilderness(Fixture f){
        reset(f);f.give(54004,1);at(f,3040,3680);f.player.setCanPvp(true);plant(f,54004);check(!arrived(f)&&f.amount(54004)==1,"PvP level21 refuses both seed forms");
        at(f,3040,3679);plant(f,54004);check(arrived(f),"PvP level20 permits seed teleport");
        reset(f);f.give(54004,1);at(f,3040,3800);plant(f,54004);check(arrived(f),"Non-PvP surface Wilderness does not impose the PvP level cap");
    }
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);checks++;}
}
