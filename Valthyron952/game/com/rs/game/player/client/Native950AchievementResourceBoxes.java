package com.rs.game.player.client;
import com.rs.game.player.Player;
import java.util.Map;

/** Resource counts are recorded after gathering succeeds; box contents never confer progress. */
final class Native950AchievementResourceBoxes {
    static final int[] LOGS={1511,1521,1519,6333,1517,40285,6332,1515,1513,29556};
    static final int ETERNAL=58250;
    static void woodcut(Player p,int log,int quantity){
        if(quantity<=0)return;
        for(int i=0;i<LOGS.length;i++)if(log==LOGS[i])Native950AchievementEvents.add(p,3616,i,quantity);
        if(log==ETERNAL)Native950AchievementEvents.add(p,3617,0,quantity);
    }
    static void mined(Player p,int ore,int quantity){
        if(quantity>0&&ore>=57175&&ore<=57193&&(ore&1)==1)Native950AchievementEvents.add(p,3517,(ore-57175)/2,quantity);
    }
    private static boolean all(Map<Integer,Integer> state,int id,int count){
        for(int i=0;i<count;i++)if(state.getOrDefault(id<<16|i,0)<100)return false;
        return true;
    }
    static int woodBonus(Player p,int log){
        boolean eligible=log==ETERNAL;for(int id:LOGS)if(id==log)eligible=true;
        if(!eligible)return 0;
        Map<Integer,Integer> state=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301));
        return (all(state,3616,10)?20:0)+(all(state,3617,1)?10:0);
    }
    static int oreBonus(Player p){return all(Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301)),3517,10)?10:0;}
    private Native950AchievementResourceBoxes(){}
}
