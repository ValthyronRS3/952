package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Live overlay path, deliberately without loading the legacy NPC spawn parser. */
public final class Native950DukeSpawnAcceptance {
    private static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
    private static void run()throws Exception{
        Native950Lumbridge.verifyCacheBindings();
        Native950Lumbridge.populateRegion(12850);
        Native950Lumbridge.populateRegion(12850);
        NPC duke=null;int count=0;
        for(NPC n:Native950Lumbridge.placed())if(n.getId()==741){duke=n;count++;}
        check(count==1,"Repeated region population must place exactly one Duke");
        check(Native950AchievementLumbridgeSocial.DUKE.matches(duke),"Duke stands upstairs in the castle");
        check(Native950AchievementLumbridgeSocial.mapped(duke)==784,"Authored Duke is the achievement's actual actor");
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("dukespawn",new WorldTile(3211,3220,1))){
            Native950Achievements.refresh(f.player);
            f.talk(duke);
            check(Native950AchievementLumbridgeSocial.GREETING.equals(f.text(1184,10)),"Normal Talk-to presents the Duke greeting");
            check(Native950Achievements.complete(f.player,784),"Actual greeting earns the achievement");
            Native950Achievements.refresh(f.player);
            check(f.player.getInterfaceManager().getInterfaceParentId(1853)==((1477<<16)|626),"New achievement opens completion popup");
            NPC forged=NPC.createNative950Diagnostic(741,new WorldTile(3212,3220,1));
            Native950World.getInstance().addDiagnosticNpc(forged);
            try{check(Native950AchievementLumbridgeSocial.mapped(forged)==-1,"Diagnostic duplicate cannot claim achievement authority");}
            finally{World.removeNative950Npc(forged);}
        }finally{Native950Lumbridge.clearPopulation();}
    }
    public static void main(String[] args){try{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        System.setProperty(Native950Lumbridge.OVERLAY_PROPERTY,"true");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);
        System.out.println("PASS Duke live overlay: unique spawn, genuine greeting, achievement, popup, duplicate rejection.");System.exit(0);
    }catch(Throwable t){t.printStackTrace();System.exit(1);}}
}
