package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementNecromancyServicesAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static boolean done(Native950QuestTestFixture f,int id){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,id);}
    private static void storage()throws Exception{
        Native950QuestTestFixture f=new Native950QuestTestFixture("focus-check",new WorldTile(3217,3258,0));
        try{
            f.give(526,1);check(Native950NecromancyStorage.depositAll(f.player)==1&&!done(f,3378),"Remote storage helper is not an Um-site deposit");
            WorldObject storage=null;for(WorldObject o:World.getRegion(Native950NecromancyUngael.UM_PEDESTAL.getRegionId(),true).getAllObjects())if(o.getId()==127318)storage=o;
            check(storage!=null,"Actual Um focus storage exists");f.approach(storage);
            Native950NecromancyUngael.enter(f.player,Native950NecromancyUngael.UNGAEL);
            check(Native950NecromancyUngael.atUngael(f.player),"Previously selected Ungael layout retained");
            f.give(1511,1);f.objectClick(storage,1,127318);f.run(2);f.response(1188,8);f.run(2);
            check(!done(f,3378)&&f.amount(1511)==1,"Non-focus object cannot award deposit");
            f.give(526,1);f.objectClick(storage,1,127318);f.run(2);f.response(1188,8);f.run(2);
            check(f.amount(526)==0&&Native950NecromancyStorage.storageAmount(f.player,526)==2&&done(f,3378),"Actual Um deposit awards despite previous Ungael layout");
            f=f.relog("focus-save");check(done(f,3378),"Um deposit achievement survives real relog");
        }finally{f.close();}
    }
    private static void shop()throws Exception{
        Native950QuestTestFixture f=new Native950QuestTestFixture("lupe-check",new WorldTile(1038,1775,1));
        NPC lupe=NPC.createNative950Diagnostic(30306,new WorldTile(1039,1775,1));World.addNative950Npc(lupe);World.updateEntityRegion(lupe);
        try{
            f.level(Skills.NECROMANCY,99);int trade=0;for(int option=1;option<=5;option++)if("Trade".equals(lupe.getNative950MenuOption(option)))trade=option;
            check(trade>0,"Lupe's real Trade option exists");
            for(int mode=0;mode<2;mode++){
                f.approachNpc(lupe);if(mode==1)f.give(995,3);f.npcClick(lupe,trade);f.run(2);
                f.response(1188,8);f.run(1);f.response(1188,8);f.run(2);
                check(done(f,3377)==(mode==1),"Only funded actual shop purchase awards "+mode);
            }
            check(f.amount(55634)==1&&f.amount(995)==0,"Exact Lupe stock and price");f=f.relog("lupe-save");check(done(f,3377),"Shop achievement survives real relog");
        }finally{World.removeNative950Npc(lupe);f.close();}
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{storage();shop();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: Necromancy service achievements, "+checks+" actual object/shop input and relog checks");System.exit(0);
    }
}
