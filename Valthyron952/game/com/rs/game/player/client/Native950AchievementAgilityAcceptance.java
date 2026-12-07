package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Diary progress from real encrypted obstacle clicks, including refused and cancelled attempts. */
public final class Native950AchievementAgilityAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static Native950AgilityCourses.Obstacle row(int id,int x,int y,int plane,int endX,int endY){
        for(Native950AgilityCourses.Obstacle r:Native950AgilityCourses.OBSTACLES)
            if(r.course==Native950AgilityCourses.SHORTCUT&&r.id==id&&r.x==x&&r.y==y&&r.plane==plane
                    &&r.end.getX()==endX&&r.end.getY()==endY)return r;
        throw new AssertionError("Missing native shortcut "+id+"@"+x+","+y);
    }
    private static void run()throws Exception{
        try(Native950AgilitySkills11Acceptance.Fixture f=new Native950AgilitySkills11Acceptance.Fixture()){
            Native950AgilitySkills11P2Acceptance routed=new Native950AgilitySkills11P2Acceptance(f);
            Native950AgilityCourses.Obstacle fence=row(9300,3230,3331,0,3230,3332);
            f.level(12);f.relocate(fence.entry);
            WorldObject object=f.find(fence.id,fence.x,fence.y,fence.plane);
            routed.click(object,1);for(int i=0;i<8;i++)f.tick();
            check(!Native950Achievements.complete(f.p,940)&&fence.entry.matches(f.p),"Low-level click awards no diary");
            f.level(99);routed.click(object,1);f.tick();
            check(f.p.getActionManager().hasSkillWorking(),"Cancellation attempt started");
            f.p.getActionManager().forceStop();f.tick();f.tick();
            check(!Native950Achievements.complete(f.p,940),"Cancelled crossing awards no diary");
            f.p.setLocation(new WorldTile(3210,3210,0));Native950AchievementAgility.shortcut(f.p,fence);
            check(!Native950Achievements.complete(f.p,940),"Non-arrival cannot award shortcut progress");
            f.p.getSkills().set(Skills.RANGE,99);f.p.getSkills().set(Skills.STRENGTH,99);
            f.equip(Equipment.SLOT_WEAPON,9174);f.equip(Equipment.SLOT_ARROWS,9419);
            Native950QuestProgress.set(f.p,Native950AgilitySkills11P2.PRIEST_IN_PERIL,60,0);
            // task, object, x, y, plane, arrival x/y. Reused ids must match their actual location.
            int[][] bindings={
                {940,9300,3230,3331,0,3230,3332},
                {481,35998,2600,3336,0,2602,3336},
                {668,9310,2948,3312,0,2948,3313},
                {907,9324,2722,3593,0,2722,3596},
                {736,2322,2705,3209,0,2704,3209},
                {760,77572,2647,9558,0,2649,9562},
                {780,10536,2860,2974,0,2860,2977},
                {522,241,3246,3180,0,3259,3180},
                {929,251,2840,3425,0,2841,3434},
                {472,216,2556,3073,0,2556,3074},
                {770,244,2872,3128,0,2873,3141},
                {879,102085,3426,3480,0,3436,3480}
            };
            for(int[] b:bindings){
                check(!Native950Achievements.complete(f.p,b[0]),"Unrelated crossings cannot award "+b[0]);
                Native950AgilityCourses.Obstacle r=row(b[1],b[2],b[3],b[4],b[5],b[6]);
                f.relocate(r.entry);routed.run(r);
                check(Native950Achievements.complete(f.p,b[0]),"Arrived shortcut awards "+b[0]);
            }
            Native950AgilityCourses.Obstacle grapple=row(213,3006,3395,0,3006,3394);
            f.relocate(grapple.entry);routed.run(grapple);
            check(!Native950Achievements.complete(f.p,669),"Falador grapple alone leaves the jump checklist incomplete");
            Native950AgilityCourses.Obstacle jump=row(17052,3005,3392,1,3005,3391);
            f.walk(jump.entry);routed.run(jump);
            check(Native950Achievements.complete(f.p,669),"Falador grapple and opposite-side jump complete both steps");
            f.clearInventory();
            check(!Native950Achievements.complete(f.p,525)&&Native950AgilitySkills11.sellTops(f.p)==0,"No top means no sale achievement");
            f.p.getInventory().addItem(Native950AgilitySkills11.PYRAMID_TOP,1);
            f.p.getInventory().addItem(995,Integer.MAX_VALUE);
            check(Native950AgilitySkills11.sellTops(f.p)==0&&!Native950Achievements.complete(f.p,525)
                    &&f.p.getInventory().containsItem(Native950AgilitySkills11.PYRAMID_TOP,1),"Coin overflow refuses sale and retains top");
            f.p.getInventory().deleteItem(995,Integer.MAX_VALUE);
            check(Native950AgilitySkills11.sellTops(f.p)==1000&&Native950Achievements.complete(f.p,525),"Committed top sale awards All Square");
            Native950FeatureState snapshot=Native950FeatureState.stored(f.p);snapshot.commit(f.p);
            Native950AchievementSources.publish(f.p);
            for(int[] b:bindings)check(Native950Achievements.complete(f.p,b[0]),"Shortcut diary survives restore "+b[0]);
            check(Native950Achievements.complete(f.p,669)&&Native950Achievements.complete(f.p,525),"Checklist and sale survive restore");
            System.out.println("PASS: achievement agility "+checks+" checks / "+f.clicks+" routed clicks");
        }
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950Agility.verifyCacheBindings();
        Native950AgilityCourses.rolls=Native950AgilitySkills11Acceptance.ALWAYS_PASS;
        Native950World.getInstance().execute(()->{run();return null;}).get(600,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"No failed scheduled actions");System.exit(0);
    }
}
