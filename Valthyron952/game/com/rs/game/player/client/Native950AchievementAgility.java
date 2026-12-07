package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Equipment;
import com.rs.game.item.Item;
import static com.rs.game.player.client.Native950AchievementDefinitions.get;

/** Course counters are restored by SkillProgress; conditional lap awards commit when the lap ends. */
final class Native950AchievementAgility {
    private static final Object ISLAND_RUN=new Object(),ISLAND_START=new Object();
    private static final int[] COURSES={3,0,-1,-1,12,-1,1,10,2,-1,11,8,6,17,4,5};
    static void publish(Player p){
        for(int step=0;step<COURSES.length;step++)if(COURSES[step]>=0&&Native950AgilityProgress.laps(p,COURSES[step])>0)
            Native950AchievementSources.publishAtLeast(p,get(2241).completion.get(step),1);
        if(Native950AgilityProgress.laps(p,1)>0)Native950AchievementSources.publishAtLeast(p,get(719).completion.get(0),1);
        if(Native950AgilityProgress.laps(p,2)>0)Native950AchievementSources.publishAtLeast(p,get(1008).completion.get(0),1);
        if(Native950AgilityProgress.laps(p,Native950AgilityProgress.PERFECT_GNOME_ADVANCED)>=250)
            Native950AchievementSources.publishAtLeast(p,get(2240).completion.get(0),1);
        if(Native950AgilityProgress.laps(p,Native950AgilityProgress.PERFECT_BARBARIAN_ADVANCED)>=250)
            Native950AchievementSources.publishAtLeast(p,get(2240).completion.get(1),1);
    }
    static void lap(Player p,int course){
        for(int step=0;step<COURSES.length;step++)if(COURSES[step]==course)Native950AchievementEvents.mark(p,2241,step);
        if(course==Native950AgilityCourses.BARBARIAN)Native950AchievementEvents.mark(p,719,0);
        if(course==Native950AgilityCourses.WILDERNESS)Native950AchievementEvents.mark(p,1008,0);
        if(course==Native950AgilityCourses.BARBARIAN_ADVANCED){
            Item top=p.getEquipment().getItem(Equipment.SLOT_CHEST);
            if(top!=null&&(top.getId()==14936||top.getId()==14937))Native950AchievementEvents.mark(p,727,0);
        }
        if(course==Native950AgilityCourses.HEFIN){
            Native950Familiars.Profile familiar=Native950Familiars.active(p);
            if(familiar!=null&&"Light creature".equalsIgnoreCase(familiar.name)&&Native950Familiars.activeNpc(p)!=null)
                Native950AchievementEvents.mark(p,631,0);
        }
    }
    static final class IslandRun {
        int previous=-1,direction,count;long started;
        // Cache obstacle coordinates in index order form a counter-clockwise loop (positive signed area).
        int step(int obstacle,long began,long ended){
            if(obstacle<0||obstacle>=52||began>ended)return 0;
            if(obstacle==previous)return 0;
            int next=previous<0?0:obstacle==(previous+1)%52?1:obstacle==(previous+51)%52?-1:0;
            if(count==0||next==0||direction!=0&&next!=direction){count=1;direction=0;started=began;}
            else{direction=next;count++;}
            previous=obstacle;return count==52?direction:0;
        }
    }
    static void started(Player p,Native950AgilityCourses.Obstacle row){
        if(row.course==Native950AgilityCourses.ANACHRONIA)p.getTemporaryAttributtes().put(ISLAND_START,new long[]{row.stage,com.rs.utils.Utils.currentTimeMillis()});
    }
    /** Called only after the obstacle action has arrived, never when its click is accepted. */
    static void shortcut(Player p,Native950AgilityCourses.Obstacle r){
        if(r.course!=Native950AgilityCourses.SHORTCUT||!r.end.matches(p))return;
        int task=-1,step=0;
        if(r.plane==0){
            if(r.id==9300&&r.x==3230&&r.y==3331)task=940;
            else if(r.id>=35997&&r.id<=35999&&r.y==3336&&r.x>=2599&&r.x<=2601)task=481;
            else if((r.id==9309&&r.x==2948&&r.y==3310||r.id==9310&&r.x==2948&&r.y==3312)
                    &&(r.end.getY()==3309||r.end.getY()==3313))task=668;
            else if(r.id>=9322&&r.id<=9324&&r.x==2722&&r.y>=3593&&r.y<=3595)task=907;
            else if((r.id==2322&&r.x==2705&&r.y==3209||r.id==2323&&r.x==2703&&r.y==3205)
                    &&r.end.getX()<r.entry.getX())task=736;
            // Brimhaven spiky pit: any authored bank-end row (and any middle stone aliased onto those rows)
            // that arrives on the opposite bank completes Points of No Return.
            else if(r.entry.getX()==2647&&r.entry.getY()==9557&&r.end.getX()==2649&&r.end.getY()==9562
                    ||r.entry.getX()==2649&&r.entry.getY()==9562&&r.end.getX()==2647&&r.end.getY()==9557)task=760;
            else if(r.id==10536&&r.x==2860&&r.y==2974)task=780;
            else if((r.id==241&&r.x==3246||r.id==244&&r.x==3256)&&r.y==3180)task=522;
            else if(r.id==251&&r.x==2840&&r.y==3425&&r.end.getY()==3434)task=929;
            else if((r.id==215&&r.y==3075||r.id==216&&r.y==3073)&&r.x==2556)task=472;
            else if(r.id==244&&r.x==2872&&(r.y==3128||r.y==3138))task=770;
            else if(r.id==102085&&r.x==3426&&r.y==3480)task=879;
            else if(r.id==213&&r.x==3006&&r.y==3395||r.id==214&&r.x==3005&&r.y==3392){task=669;step=1;}
        }else if(r.plane==1&&(r.id==17051&&r.x==3006&&r.y==3395||r.id==17052&&r.x==3005&&r.y==3392))task=669;
        if(task>=0)Native950AchievementEvents.mark(p,task,step);
    }
    static void crossed(Player p,Native950AgilityCourses.Obstacle row){
        if(row.course!=Native950AgilityCourses.ANACHRONIA)return;
        Object pending=p.getTemporaryAttributtes().remove(ISLAND_START);
        if(!(pending instanceof long[])||((long[])pending)[0]!=row.stage){resetIsland(p);return;}
        Object prior=p.getTemporaryAttributtes().get(ISLAND_RUN);IslandRun run=prior instanceof IslandRun?(IslandRun)prior:new IslandRun();
        p.getTemporaryAttributtes().put(ISLAND_RUN,run);long ended=com.rs.utils.Utils.currentTimeMillis();
        int direction=run.step(row.stage,((long[])pending)[1],ended);
        if(direction==0)return;
        Native950AchievementEvents.mark(p,1851,direction<0?0:1);
        if(ended>=run.started&&ended-run.started<420000)Native950AchievementEvents.mark(p,1849,0);
        resetIsland(p);
    }
    static void resetIsland(Player p){p.getTemporaryAttributtes().remove(ISLAND_RUN);p.getTemporaryAttributtes().remove(ISLAND_START);}
    private Native950AchievementAgility(){}
}
