package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Equipment;
import com.rs.game.item.Item;

/** Attempt diaries follow action validation; successful-theft diaries follow committed loot. */
final class Native950AchievementThieving {
    /** Cache safe roots are ordered by the five regional checklists, including reused low-ID roots. */
    static void safe(Player p,Native950Safecracking.Safe safe){
        int index=safe.index,task,step,bit;
        if(index<11){task=2913;step=index;bit=40340;}
        else if(index<21){task=2912;step=index-11;bit=40341;}
        else if(index<31){task=2910;step=index-21;bit=40342;}
        else if(index<40){task=2911;step=index-31;bit=40343;}
        else {task=2914;step=index-40;bit=40344;}
        int expected=index<3?29403+index:index==3?89089:111181+index;
        Native950AchievementDefinitions.Definition definition=Native950AchievementDefinitions.get(task);
        if(index<0||index>=49||safe.id!=expected||step>=definition.completion.size())throw new IllegalStateException("Changed achievement safe binding");
        Native950AchievementDefinitions.Condition condition=definition.completion.get(step);
        if(condition.ids.length!=1||condition.ids[0]!=bit||condition.shift!=step)throw new IllegalStateException("Changed regional safe checklist");
        Native950AchievementEvents.mark(p,task,step);
    }
    private static boolean in(WorldTile t,int west,int south,int east,int north){
        return t.getX()>=west&&t.getX()<=east&&t.getY()>=south&&t.getY()<=north;
    }
    static void attempt(Player p,Native950ThievingTables.Target target){
        if("GUARD".equals(target.key)||"PORT_SARIM_GUARD".equals(target.key))Native950AchievementEvents.mark(p,448,0);
    }
    static void picked(Player p,NPC npc,Native950ThievingTables.Target target){
        String key=target.key;
        Native950LeaguesGlobal.picked(p,key);
        if("MASTER_FARMER".equals(key)&&npc.getPlane()==0&&in(npc,2630,3355,2675,3388))Native950AchievementEvents.mark(p,482,0);
        if("WATCHMAN".equals(key)&&in(npc,2535,3070,2618,3125)){
            Item gloves=p.getEquipment().getItem(Equipment.SLOT_HANDS);
            if(gloves!=null&&gloves.getId()==Native950ThievingBoosts.GLOVES_OF_SILENCE)Native950AchievementEvents.mark(p,492,0);
        }
        if("TRAHAEARN_WORKER".equals(key)&&Native950ThievingBoosts.exoskeletonPieces(p)==4)Native950AchievementEvents.mark(p,643,0);
        if("GUARD".equals(key)&&npc.getPlane()==0){
            if(in(npc,2944,3300,3071,3395))Native950AchievementEvents.mark(p,673,0);
            if(in(npc,3202,3465,3233,3498))Native950AchievementEvents.mark(p,966,0);
        }
        if("ROGUE".equals(key)&&npc.getPlane()==0&&in(npc,3275,3915,3303,3955))Native950AchievementEvents.mark(p,1014,0);
    }
    static void stallAttempt(Player p,WorldObject object){
        if(object.getPlane()==0&&in(object,2645,3284,2675,3320))Native950AchievementEvents.mark(p,448,0);
    }
    static void stallLoot(Player p,WorldObject object,String table){
        Native950LeaguesGlobal.stall(p);
        if ("tea".equals(table)) Native950LeaguesVarrock.tea(p, object);
        if("fish".equals(table)&&object.getPlane()==0&&in(object,2639,3667,2671,3683))Native950AchievementEvents.mark(p,716,0);
    }
    static void chestAttempt(Player p,Native950ThievingTables.Chest chest){
        if("SECURE_CHEST_NATURE".equals(chest.key))Native950AchievementEvents.mark(p,483,0);
    }
    private Native950AchievementThieving(){}
}
