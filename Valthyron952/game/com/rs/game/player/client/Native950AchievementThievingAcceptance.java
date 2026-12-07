package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementThievingAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static int option(NPC npc){for(int i=1;i<=5;i++)if(Native950Thieving.target(npc,i)!=null)return i;throw new AssertionError("No Pickpocket option");}
    private static void rules()throws Exception{
        try(Native950ThievingFourthPassAcceptance.Fixture f=new Native950ThievingFourthPassAcceptance.Fixture()){
            int[][] sites={{482,2234,2645,3368},{492,34,2548,3113},{966,9,3210,3476},{1014,187,3286,3933}};
            for(int[] s:sites){
                NPC n=NPC.createNative950Diagnostic(s[1],new WorldTile(3217,3258,0));
                Native950ThievingTables.Target t=Native950ThievingTables.target(s[1]);
                Native950AchievementThieving.picked(f.player,n,t);
                check(!Native950Achievements.complete(f.player,s[0]),"Wrong-location pickpocket rejected "+s[0]);
                n.setLocation(new WorldTile(s[2],s[3],0));
                if(s[0]==492){
                    Native950AchievementThieving.picked(f.player,n,t);
                    check(!Native950Achievements.complete(f.player,492),"Watchman without gloves does not count");
                    f.player.getInventory().addItem(10075,1);Native950AchievementThieving.picked(f.player,n,t);
                    check(!Native950Achievements.complete(f.player,492),"Backpack gloves do not count as worn");
                    f.wear(Equipment.SLOT_HANDS,10075);
                }
                Native950AchievementThieving.picked(f.player,n,t);
                check(Native950Achievements.complete(f.player,s[0]),"Matching pickpocket awards "+s[0]);
            }
            f.unwearAll();NPC elf=NPC.createNative950Diagnostic(20153,new WorldTile(2240,3300,1));
            int[] slots={Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_HANDS};
            for(int i=0;i<3;i++)f.wear(slots[i],Native950ThievingBoosts.EXOSKELETON[i][0]);
            Native950AchievementThieving.picked(f.player,elf,Native950ThievingTables.target(20153));
            check(!Native950Achievements.complete(f.player,643),"Partial exoskeleton is insufficient");
            f.wear(slots[3],Native950ThievingBoosts.EXOSKELETON[3][0]);
            Native950AchievementThieving.picked(f.player,elf,Native950ThievingTables.target(20153));
            check(Native950Achievements.complete(f.player,643),"Four actual exoskeleton pieces satisfy elf diary");
            Native950AchievementThieving.stallLoot(f.player,new WorldObject(104420,10,0,2800,3440,0),"fish");
            check(!Native950Achievements.complete(f.player,716),"Catherby fish stall does not count as Rellekka");
        }
    }
    private static void actions()throws Exception{
        try(Native950ThievingFourthPassAcceptance.Fixture f=new Native950ThievingFourthPassAcceptance.Fixture()){
            f.npc=NPC.createNative950Diagnostic(9,new WorldTile(3218,3258,0));World.addNative950Npc(f.npc);World.updateEntityRegion(f.npc);
            int op=option(f.npc);Native950ThievingTables.Target guard=Native950ThievingTables.target(9);
            f.level(Skills.THIEVING,39);
            check(!new Native950Thieving.Journey(f.npc,op,guard,b->b-1,b->b-1).start(f.player)&&!Native950Achievements.complete(f.player,448),"Refused guard click cannot award attempt diary");
            f.level(Skills.THIEVING,40);
            Native950Thieving.Journey failed=new Native950Thieving.Journey(f.npc,op,guard,b->b-1,b->b-1);
            check(failed.start(f.player)&&Native950Achievements.complete(f.player,448),"Valid guard attempt awards Yoink before success");
            failed.finish(f.player);failed.stop(f.player);f.clear();
            World.removeNative950Npc(f.npc);f.npc=null;
            f.move(new WorldTile(2990,3382,0));f.npc=NPC.createNative950Diagnostic(9,new WorldTile(2991,3382,0));World.addNative950Npc(f.npc);World.updateEntityRegion(f.npc);
            f.level(Skills.THIEVING,120);for(int i=0;i<28;i++)f.player.getInventory().items.set(i,new Item(1511));
            check(!new Native950Thieving.Journey(f.npc,op,guard,b->0,b->b-1).start(f.player)&&!Native950Achievements.complete(f.player,673),"No-room pickpocket awards no success diary");
            f.clear();Native950Thieving.Journey success=new Native950Thieving.Journey(f.npc,op,guard,b->0,b->b-1);
            check(success.start(f.player)&&!Native950Achievements.complete(f.player,673),"Accepted pickpocket waits for loot");
            success.finish(f.player);success.stop(f.player);
            check(Native950Achievements.complete(f.player,673),"Actual Falador guard loot commits diary");
            World.removeNative950Npc(f.npc);f.npc=null;f.clear();f.move(new WorldTile(3217,3258,0));
            WorldObject chest=f.spawn(135680,10,3218,3258);f.level(Skills.THIEVING,27);
            check(!Native950ThievingChests.start(f.player,chest)&&!Native950Achievements.complete(f.player,483),"Underlevel chest attempt refused");
            f.level(Skills.THIEVING,28);check(Native950ThievingChests.start(f.player,chest)&&Native950Achievements.complete(f.player,483),"Nature chest attempt counts without waiting for successful loot");
            f.clear();
            Native950ThievingDoors.Door yanille=null;for(Native950ThievingDoors.Door d:Native950ThievingDoors.doors())if(d.key.equals("YANILLE_AGILITY_DUNGEON_DOOR"))yanille=d;
            check(yanille!=null,"Native Yanille door exists");WorldObject door=f.mapDoor(yanille);check(door!=null&&f.standBeside(door),"Real Yanille door reachable");
            f.level(Skills.THIEVING,82);
            check(!new Native950ThievingDoors.DoorAction(door,yanille,b->b-1).start(f.player)&&!Native950Achievements.complete(f.player,505),"Missing lockpick refuses diary attempt");
            f.player.getInventory().addItem(1523,1);
            check(new Native950ThievingDoors.DoorAction(door,yanille,b->b-1).start(f.player)&&Native950Achievements.complete(f.player,505),"Validated Yanille door attempt counts");
            f.clear();f.level(Skills.THIEVING,120);f.move(new WorldTile(2642,3672,0));
            WorldObject stall=f.spawn(4277,10,2643,3672);check(f.standBeside(stall),"Fish stall reachable");
            Native950ThievingTables.Stall data=Native950ThievingTables.stall(stall.getId());
            int slot=0;for(int i=1;i<=5;i++)if(Native950Thieving.stall(stall,i)!=null)slot=i;
            Native950Thieving.StallAction stealing=new Native950Thieving.StallAction(stall,slot,data,b->0);
            check(stealing.start(f.player)&&!Native950Achievements.complete(f.player,716),"Fish stall start waits for stolen fish");
            stealing.processWithDelay(f.player);stealing.stop(f.player);
            check(Native950Achievements.complete(f.player,716),"Committed Rellekka fish theft counts");
            Native950FeatureState.stored(f.player).commit(f.player);Native950AchievementSources.publish(f.player);
            for(int id:new int[]{448,673,483,505,716})check(Native950Achievements.complete(f.player,id),"Thieving diary persists "+id);
        }
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{rules();actions();return null;}).get(240,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"No failed scheduled actions");
        System.out.println("PASS: thieving achievements "+checks+" checks");System.exit(0);
    }
}
