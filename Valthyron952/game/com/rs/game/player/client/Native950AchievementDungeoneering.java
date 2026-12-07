package com.rs.game.player.client;

import com.rs.game.player.Player;

/** Earned Ring of Kinship upgrades survive refunds in the achievement history. */
final class Native950AchievementDungeoneering {
    static final long[][] SPEED_LIMITS={{720000,480000,375000},{360000,240000,150000}};
    /** Called after the genuine, exactly-once floor reward has committed. */
    static void completed(Player p,Native950Dungeoneering.Run run,long elapsed){
        if(run==null||!run.bossDefeated||run.generated==null||elapsed<0||run.size!=Native950DungeoneeringRewards.LARGE||run.complexity!=Native950DungeoneeringRewards.COMPLEXITY_HIGH)return;
        Native950DgFloor floor=run.generated;
        int mode=run.partySize==1?0:run.partySize==5?1:-1;
        if(mode<0||floor.ended||floor.difficulty!=run.partySize||floor.members.size()!=run.partySize||!floor.members.contains(p)
                ||floor.floor!=run.floor||floor.size!=run.size||floor.complexity!=run.complexity||floor.rooms.size()!=floor.layout.rooms().size())return;
        for(Native950DgFloor.RoomState room:floor.rooms.values())if(!room.revealed)return;
        int theme=run.floor<=11?0:run.floor<=17?1:run.floor<=29?2:run.floor<=35?3:run.floor<=47?4:5;
        int first=4952+mode*21;
        for(int tier=0;tier<3;tier++){
            if(elapsed>SPEED_LIMITS[mode][tier])continue;
            markSpeed(p,first+theme*3+tier);
            boolean all=true;for(int other=0;other<6;other++)if(!Native950Achievements.complete(p,first+other*3+tier))all=false;
            if(all)markSpeed(p,first+18+tier);
        }
    }
    private static void markSpeed(Player p,int id){
        Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(id).completion.get(0);
        if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.ids[0]!=39153+id-4952||c.target!=1)throw new IllegalStateException("Dungeon speed achievement binding changed");
        Native950AchievementEvents.mark(p,id,0);
    }
    static void ring(Player p){
        byte[] saved=Native950DgRing.state(p);if(saved==null)return;
        int[] starts={0,3,6,12},tasks={2565,2562,2561,2564};
        for(int i=0;i<starts.length;i++){
            boolean full=true;for(int role=starts[i];role<starts[i]+3;role++)if((saved[role+1]&255)<10)full=false;
            if(full)Native950AchievementEvents.mark(p,tasks[i],0);
        }
    }
    private Native950AchievementDungeoneering(){}
}
