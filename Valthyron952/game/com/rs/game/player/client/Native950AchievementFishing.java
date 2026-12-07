package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.util.TreeMap;

/** Regional catch rules, using the native fishing-spawn sites and the actual committed catch count. */
final class Native950AchievementFishing {
    // task, fish (0 = any), barehand required, west, south, east, north. All these sites are on plane 0.
    private static final int[][] RULES={
        {480,0,0,2786,3268,2799,3287}, // Fishing Platform: net/bait spots 316.
        {689,15270,0,3584,5056,3711,5183}, // Living Rock Caverns; other rocktail sites do not count.
        {703,0,0,2630,3683,2651,3714}, // Rellekka's piers.
        {726,383,1,2397,3774,2428,3793}, // Jatizso.
        {741,0,0,2917,3172,2931,3183}, // Musa Point, north of the banana plantation.
        {800,317,0,3237,3138,3261,3164}, // Lumbridge Swamp's east shore.
        {810,349,0,3234,3237,3244,3261}, // River Lum east of the castle.
        {833,331,0,3234,3237,3244,3261},
        {890,383,1,3467,3173,3498,3203}, // Burgh de Rott docks (western spots, not the east coast).
        {951,335,0,3100,3421,3114,3445}, // Barbarian Village's river.
        {1982,0,0,3126,2621,3218,2665} // Menaphos Ports District, excluding the VIP skilling area.
    };
    private static boolean inside(Player p,int west,int south,int east,int north){
        return p.getPlane()==0&&p.getX()>=west&&p.getX()<=east&&p.getY()>=south&&p.getY()<=north;
    }
    static boolean catherby(Player p){return inside(p,2784,3392,2865,3455);}
    static void caught(Player p,int fish,boolean barehand,int quantity){
        if(quantity<=0)return;
        Native950AchievementRegionalChains.fished(p,fish);
        for(int[] r:RULES)if((r[1]==0||r[1]==fish)&&(r[2]==0||barehand)&&inside(p,r[3],r[4],r[5],r[6]))
            Native950AchievementEvents.mark(p,r[0],0);
        if(catherby(p)){
            if(fish==383)Native950AchievementEvents.add(p,926,0,quantity);
            if(fish==363){
                TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG));
                if(journal.put(918<<16|65535,1)==null)Native950FeatureState.put(p,Native950AchievementEvents.TAG,Native950AchievementEvents.encode(journal));
            }
        }
    }
    static void cooked(Player p,int item){
        if(item==365&&catherby(p)&&Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG)).containsKey(918<<16|65535))
            Native950AchievementEvents.mark(p,918,0);
    }
    private Native950AchievementFishing(){}
}
