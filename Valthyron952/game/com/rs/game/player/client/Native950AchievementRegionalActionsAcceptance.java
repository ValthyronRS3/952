package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Encrypted inputs on real map scenery, accepted/refused actions, and in-memory full save/relog. */
public final class Native950AchievementRegionalActionsAcceptance {
    private static int checks;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    private static boolean done(Native950QuestTestFixture f, int task) {
        Native950Achievements.refresh(f.player); return Native950Achievements.complete(f.player, task);
    }
    private static WorldObject object(int id, int x, int y) {
        return Native950AchievementRegionalCraftAcceptance.object(id, x, y, 0);
    }
    private static void refuseClicks(Native950QuestTestFixture f) {
        f.player.getControlerManager().startControler(new Controller() {
            public void start() { }
            public boolean processObjectClick1(WorldObject o) { return false; }
        });
    }
    private static int ores(Native950QuestTestFixture f, int task) {
        return task == 484 ? f.amount(453) : f.amount(6979) + f.amount(6981) + f.amount(6983);
    }
    private static void mining() throws Exception {
        for (int[] row : new int[][] {{484,113163,2704,3328,453,20}, {527,112955,3169,2903,6979,45}}) {
            Native950QuestTestFixture f = new Native950QuestTestFixture("regionalmine", new WorldTile(row[2], row[3]-2, 0));
            try {
                WorldObject rock = object(row[1], row[2], row[3]);
                check(Native950Mining.rock(rock) != null, "Actual native rock exists " + row[0]);
                f.approach(rock); f.level(Skills.MINING, 99); f.give(45548, 1); f.run(2);
                Native950AchievementRegionalActions.mined(f.player, rock, row[4], 0);
                Native950AchievementRegionalActions.mined(f.player, rock, 436, 1);
                Native950AchievementRegionalActions.mined(f.player, new WorldObject(rock.getId(), rock.getType(), rock.getRotation(), rock.getX(), rock.getY(), 1), row[4], 1);
                Native950AchievementRegionalActions.mined(f.player, new WorldObject(rock.getId(), rock.getType(), rock.getRotation(), 3220, 3220, 0), row[4], 1);
                check(!done(f,row[0]), "Zero yield, wrong output, plane and site excluded " + row[0]);
                f.level(Skills.MINING, row[5]-1); f.objectClick(rock,1,rock.getId()); f.run(5);
                check(ores(f,row[0])==0 && !done(f,row[0]), "Underlevel input excluded " + row[0]);
                f.level(Skills.MINING,99); f.objectClick(rock,1,rock.getId()); f.input.walking(); f.player.resetWalkSteps(); f.run(5);
                check(ores(f,row[0])==0 && !done(f,row[0]), "Cancelled input earns nothing " + row[0]);
                for(int i=0;i<28;i++) if(f.player.getInventory().getItem(i)==null) f.player.getInventory().items.set(i,new Item(1511,1));
                f.objectClick(rock,1,rock.getId()); f.run(8);
                check(ores(f,row[0])==0 && !done(f,row[0]), "Full backpack earns nothing " + row[0]);
                f.clearInventory(); f.give(45548,1);
                f.player.getControlerManager().startControler(new Controller(){public void start(){} public boolean canAddInventoryItem(int id,int n){return false;}});
                f.objectClick(rock,1,rock.getId()); f.run(100); f.player.getActionManager().forceStop();
                check(ores(f,row[0])==0 && !done(f,row[0]), "Refused ore delivery earns nothing " + row[0]);
                f.player.getControlerManager().removeControlerWithoutCheck();
                f.objectClick(rock,1,rock.getId());
                for(int n=0;n<400 && ores(f,row[0])==0;n++) f.run(1);
                f.player.getActionManager().forceStop();
                check(ores(f,row[0])>0 && done(f,row[0]), "Actual mining yield awards " + row[0] + " " + f.messages());
                f=f.relog("regionalmine-save"); check(done(f,row[0]), "Mining receipt survives full save/relog " + row[0]);
            } finally { f.close(); }
        }
    }
    private static void teak() throws Exception {
        Native950QuestTestFixture f = new Native950QuestTestFixture("regionalteak",new WorldTile(3510,3071,0));
        try {
            WorldObject tree=object(9036,3510,3073); f.approach(tree); f.level(Skills.WOODCUTTING,30); f.run(2);
            Native950Toolbelt.state(f.player).remove(1351);
            check(Native950Woodcutting.row(f.player,tree)!=null,"Actual Uzer teak exists");
            f.objectClick(tree,1,tree.getId()); f.run(4);
            check(!done(f,529),"Missing hatchet rejects teak attempt");
            f.give(1351,1); f.level(Skills.WOODCUTTING,29); f.objectClick(tree,1,tree.getId()); f.run(4);
            check(!done(f,529),"Level29 rejects teak attempt");
            f.level(Skills.WOODCUTTING,30); refuseClicks(f); f.objectClick(tree,1,tree.getId()); f.run(4);
            check(!done(f,529),"Controller-refused teak input earns nothing"); f.player.getControlerManager().removeControlerWithoutCheck();
            Native950AchievementRegionalActions.woodcuttingStarted(f.player,new WorldObject(9036,10,0,3511,3073,0));
            Native950AchievementRegionalActions.woodcuttingStarted(f.player,new WorldObject(9036,10,0,3510,3073,1));
            check(!done(f,529),"Other tree location and plane excluded");
            f.move(3502,3071,0); f.run(2); check(!Native950Woodcutting.start(f.player,tree)&&!done(f,529),"Remote teak start rejected");
            f.approach(tree); f.run(2); f.objectClick(tree,1,tree.getId());
            for(int n=0;n<3&&!done(f,529);n++)f.run(1);
            f.player.getActionManager().forceStop();
            check(done(f,529)&&f.amount(6333)==0,"Accepted level30 teak attempt awards before any log");
            f=f.relog("regionalteak-save"); check(done(f,529),"Teak attempt persists through full save/relog");
        } finally { f.close(); }
    }
    private static void obelisks() throws Exception {
        Native950SummoningAssets.verifyAll();
        for(int[] row:new int[][]{{460,29954,2626,3155},{704,29944,2674,3640}}) for(boolean drained:new boolean[]{false,true}) {
            Native950QuestTestFixture f=new Native950QuestTestFixture("diaryobelisk",new WorldTile(row[2],row[3]-2,0));
            try {
                WorldObject obelisk=object(row[1],row[2],row[3]); check(Native950Summoning.isSmallObelisk(obelisk),"Actual admitted small obelisk "+row[0]);
                f.approach(obelisk); f.level(Skills.SUMMONING,drained?10:1); if(drained)f.player.getSkills().setLevelWithoutRefresh(Skills.SUMMONING,2); f.run(2);
                Native950AchievementRegionalActions.obeliskUsed(f.player,new WorldObject(row[1],10,0,row[2]+1,row[3],0));
                Native950AchievementRegionalActions.obeliskUsed(f.player,new WorldObject(row[1],10,0,row[2],row[3],1));
                check(!done(f,row[0]),"Wrong site/plane obelisk excluded "+row[0]);
                refuseClicks(f);f.objectClick(obelisk,1,obelisk.getId());f.run(4);
                check(!done(f,row[0]),"Controller-refused obelisk input earns nothing "+row[0]);f.player.getControlerManager().removeControlerWithoutCheck();
                f.move(row[2]-8,row[3]-8,0);f.run(2);
                check(!Native950Summoning.renewPoints(f.player,obelisk)&&!done(f,row[0]),"Remote obelisk use refused "+row[0]);
                f.approach(obelisk);f.run(2);f.objectClick(obelisk,1,obelisk.getId());f.run(3);
                check(done(f,row[0])&&f.player.getSkills().getLevel(Skills.SUMMONING)==(drained?10:1),"Real encrypted obelisk use at "+(drained?"drained":"full")+" points awards "+row[0]+" "+f.messages());
                f=f.relog("regionalobelisk-save");check(done(f,row[0]),"Obelisk receipt survives full save/relog "+row[0]);
            } finally {f.close();}
        }
    }
    public static void main(String[] args) {
        try {
            System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().manualTicksForTest(true);
            Native950World.getInstance().execute(()->{mining();teak();obelisks();return null;}).get(300,TimeUnit.SECONDS);
            System.out.println("PASS Native950AchievementRegionalActionsAcceptance: "+checks+" checks; five real-map achievements");System.exit(0);
        } catch(Throwable failure) {failure.printStackTrace();System.exit(1);}
    }
}
