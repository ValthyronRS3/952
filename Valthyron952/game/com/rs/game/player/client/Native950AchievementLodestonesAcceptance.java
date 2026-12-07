package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementLodestonesAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    private static WorldObject object(int[] row){
        WorldTile anchor=Native950Lodestones.byComponent(row[1]).anchor();
        for(WorldObject o:World.getRegion(anchor.getRegionId(),true).getAllObjects())if(Native950AchievementLodestones.row(o)==row)return o;
        throw new AssertionError("Missing actual stone "+row[0]);
    }
    private static void run()throws Exception{
        Native950AchievementLodestones.verify();int activated=0;
        for(int[] row:Native950AchievementLodestones.ROWS){
            Native950Lodestones.Destination d=Native950Lodestones.byComponent(row[1]);WorldObject stone=object(row);
            Native950QuestTestFixture f=new Native950QuestTestFixture("stone-earn",d.arrival());
            try{
                Native950Achievements.refresh(f.player);f.drain();
                check(!Native950Achievements.complete(f.player,row[0]),"Login grants no discovery "+d.name);
                check(Integer.valueOf(0).equals(f.varbits.get(d.unlockVarbit)),"Inactive world appearance at login "+d.name);
                f.button(1465,34,1,-1,-1);
                check(!f.player.getInterfaceManager().containsInterface(1092),"Network waits for reconciled variables");
                f.run(2);check(f.player.getInterfaceManager().containsInterface(1092),"Network mounts after two engine passes");
                check(Integer.valueOf(1).equals(f.varbits.get(d.unlockVarbit))&&!Native950Achievements.complete(f.player,row[0]),"Free travel display grants no earned progress");
                f.button(1092,66,1,-1,-1);
                check(Integer.valueOf(0).equals(f.varbits.get(d.unlockVarbit)),"Close restores earned world state");
                f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processObjectClick1(WorldObject o){return false;}});
                f.objectClick(stone,1,row[3]);f.run(5);
                check(!Native950Achievements.complete(f.player,row[0]),"Controller refusal cannot activate "+d.name);
                f.player.getControlerManager().removeControlerWithoutCheck();
                f.objectClick(stone,5,row[3]);f.run(5);
                check(!Native950Achievements.complete(f.player,row[0]),"Info cannot activate "+d.name);
                if(row[0]==1964){
                    f.objectClick(stone,1,row[3]);f.run(5);
                    check(!Native950Achievements.complete(f.player,row[0]),"Canifis enforces its partial Priest in Peril prerequisite");
                    Native950ArchaeologyUi.varbit(f.player,9663,1); // Seed prerequisite; this suite tests activation, not that quest.
                }
                if(row[0]==1972){
                    f.objectClick(stone,1,row[3]);f.run(5);
                    check(!Native950Achievements.complete(f.player,row[0]),"Prifddinas enforces its canonical quest prerequisite");
                    // The quest is not implemented here; only seed its saved completion to test this activation branch.
                    for(Native950QuestCatalog.Quest q:Native950QuestCatalog.all())if(q.id==222){
                        int completed=0;for(int[] v:q.varps)completed=Math.max(completed,v[2]);for(int[] v:q.varbits)completed=Math.max(completed,v[2]);
                        Native950QuestProgress.set(f.player,q.key,completed,0);
                    }
                    check(Native950Achievements.eligible(f.player,1972),"Saved prerequisite setup is authoritative");
                }
                f.objectClick(stone,1,row[3]);f.run(10);
                check(Native950Achievements.complete(f.player,row[0]),"Actual routed activation earns "+d.name+"; "+f.messages());
                com.rs.cache.loaders.VarBitDefinitions bit=com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(d.unlockVarbit);
                check(((f.varps.getOrDefault(bit.baseVar,0)>>>bit.startBit)&1)==1,"Actual activation reaches client base varp "+d.name);
                byte[] before=Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG);
                f.objectClick(stone,1,row[3]);f.run(3);
                check(Arrays.equals(before,Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG)),"Stale activation replay is idempotent");
                f=f.relog("stone-save");Native950Achievements.refresh(f.player);f.drain();
                check(Native950Achievements.complete(f.player,row[0])&&((f.varps.getOrDefault(bit.baseVar,0)>>>bit.startBit)&1)==1,"Earned activation persists "+d.name);
                f.button(1465,34,1,-1,-1);f.run(2);f.button(1092,66,1,-1,-1);
                check(Integer.valueOf(1).equals(f.varbits.get(d.unlockVarbit)),"Network close preserves earned discovery after relog "+d.name);activated++;
            }finally{f.close();}
        }
        check(activated==24,"All ordinary Activate stones covered");
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS: 24 lodestone activations, "+checks+" input, presentation, gate and relog checks (Canifis/Prifddinas quest prerequisites seeded)");System.exit(0);
    }
}
