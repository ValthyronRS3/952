package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementSpriteAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static void align(Native950ArchaeologyTimeSprites.State s,WorldObject o){s.hotspot=o.getId();s.x=o.getX();s.y=o.getY();s.plane=o.getPlane();s.lastAttempt=System.currentTimeMillis();}
    private static void run()throws Exception{
        Native950QuestTestFixture f=new Native950QuestTestFixture("spr-streak",new WorldTile(3217,3258,0));
        WorldObject a=new WorldObject(116393,10,0,3218,3258,0),b=new WorldObject(116393,10,0,3220,3258,0);World.spawnObject(a);World.spawnObject(b);
        try{
            f.level(Skills.ARCHAEOLOGY,120);f.give(49539,1);f.approach(a);f.run(2);
            Native950ArchaeologyTimeSprites.State s=Native950ArchaeologyTimeSprites.state(f.player);align(s,a);
            // Fifty initial +2 attempts, then twenty per proc from the post-proc 60% baseline.
            for(int proc=1;proc<=4;proc++){
                for(int i=0;i<(proc==1?50:20);i++){align(s,a);Native950ArchaeologyTimeSprites.attempt(f.player,a);}
                check(s.streak==proc&&s.focus==60&&!Native950Achievements.complete(f.player,2257),"Four procs are not five "+proc);
            }
            align(s,b);Native950ArchaeologyTimeSprites.attempt(f.player,a);check(s.streak==4&&s.focus==58,"Small focus loss retains streak");
            s.focus=2;align(s,b);Native950ArchaeologyTimeSprites.attempt(f.player,a);check(s.focus==0&&s.streak==0,"Wrong-spot depletion resets at zero");
            s.focus=2;s.streak=4;align(s,a);s.lastAttempt-=4L*600*4;Native950ArchaeologyTimeSprites.attempt(f.player,a);
            check(s.streak==0&&!Native950Achievements.complete(f.player,2257),"Idle decay to zero resets before next attempt");
            s.focus=98;s.streak=4;f=f.relog("sprite-reset");s=Native950ArchaeologyTimeSprites.state(f.player);
            check(s.streak==0&&s.focus==0&&!Native950Achievements.complete(f.player,2257),"Incomplete streak does not survive logout");
            f.approach(a);f.run(2);s.focus=98;s.streak=4;align(s,a);
            f.objectClick(a,1,a.getId());
            for(int tick=0;tick<12&&!Native950Achievements.complete(f.player,2257);tick++)f.run(1);
            check(Native950Achievements.complete(f.player,2257)&&s.streak==5,"Actual excavation input reaches fifth focus and awards");
            f.player.getActionManager().forceStop();Native950ArchaeologyTimeSprites.setFocus(f.player,0);
            f=f.relog("spr-earned");Native950Achievements.refresh(f.player);
            check(Native950Achievements.complete(f.player,2257),"Earned achievement persists despite later focus loss and relog");
        }finally{World.removeObject(a);World.removeObject(b);f.close();}
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: Sprite streak achievement, "+checks+" focus boundary, native excavation and relog checks");System.exit(0);
    }
}
