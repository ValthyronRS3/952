package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.TreeMap;

/** Regional diaries consume the ordinary combat owner's single, most-damage kill receipt.
 * Cache index 57 owns the completion bits. Regions follow the RS3 Wiki location pins already
 * used by the native population tables (Falador, Port Sarim, Rellekka, Jungle Potion) and
 * the existing Fremennik/Brimhaven dungeon population. No quest or combat admission is waived.
 */
final class Native950AchievementRegionalKills {
    // The cache stores only a boolean for the five-crab task. As in the existing Slayer and
    // Legiones journal, reserved step 65535 is private durable evidence, not a client input.
    private Native950AchievementRegionalKills(){}

    static void killed(Player p,NPC n){
        if(p==null||n==null||!p.isNative950()||!p.isActive()||p.hasFinished()||!com.rs.cache.Cache.isFlatReadOnly()
                ||!n.isDead()||n.getMostDamageReceivedSourcePlayer()!=p)return;
        Native950AchievementIceIcy.killed(p,n);
        int id=n.getId();
        // Gross Misconduct uses one creature per kill, independent of Slayer task weighting.
        // Native Wilderness currently establishes only the surface bounds; dungeon regions remain unaudited.
        if(Native950Wilderness.contains(n)&&(Native950InventionCombatPerks.isKind(n,"demon")
                ||Native950SlayerTaskCredit.credits(174,id)))Native950AchievementEvents.add(p,3158,0,1);
        // Dukes of Khazard accepts either army (or another creature) on the battlefield.
        if(inside(n,2480,3220,2559,3263,0))mark(p,464);
        if((id==46||id==2693||id==6113)&&inside(n,2980,3370,3015,3398,0))mark(p,661);
        if((id==180||id==2677||id==7443)&&inside(n,2980,3264,3071,3327,0))mark(p,662);
        if(id>=1600&&id<=1603&&inside(n,2688,9984,2815,10175,0))mark(p,696);
        if((id==1265||id==1267)&&(inside(n,2656,3700,2735,3743,0)
                ||inside(n,2496,3712,2559,3775,0)))count(p,697,5);
        if(id==133)mark(p,705); // Adult only; neither white unicorns nor black unicorn foals.
        // First layer is separate from the deeper Waterbirth floors at world x=1800+.
        if((id==2455||id==2456)&&inside(n,2432,10112,2559,10175,0))count(p,717,3);
        if(id==5363)mark(p,724); // The non-combat key-fusing variant (8424) is excluded.
        if((id==113||id==3449||id==3450)&&inside(n,2816,9472,2879,9535,0))mark(p,744);
        if((id==1590||id==1591||id==1592||id==21198)&&inside(n,2624,9408,2751,9535,0))mark(p,773);
        Native950LeaguesLumbridge.killed(p, n);
        Native950LeaguesKaramja.killed(p, n);
        Native950LeaguesDesert.killed(p, n);
        Native950LeaguesDraynor.demon(p, n);
        Native950LeaguesEdgeville.mugger(p, n);
        Native950LeaguesVarrock.wizard(p, n);
        Native950LeaguesGlobal.killed(p, n);
        Native950LeagueRelics.inventionKillMats(p);
    }

    private static boolean inside(WorldTile t,int x0,int y0,int x1,int y1,int plane){
        return t.getPlane()==plane&&t.getX()>=x0&&t.getX()<=x1&&t.getY()>=y0&&t.getY()<=y1;
    }
    private static void mark(Player p,int task){Native950AchievementEvents.mark(p,task,0);}
    static int crabCount(Player p){
        return count(p,697);
    }
    static int count(Player p,int task){
        return Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG)).getOrDefault(task<<16|65535,0);
    }
    private static void count(Player p,int task,int target){
        TreeMap<Integer,Integer> state=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG));
        int key=task<<16|65535,previous=state.getOrDefault(key,0);if(previous>=target)return;
        int next=previous+1;state.put(key,next);
        if(next==target)state.put(task<<16,1);
        // Counter and completion commit together; a full envelope cannot publish an unearned bit.
        try{Native950FeatureState.put(p,Native950AchievementEvents.TAG,Native950AchievementEvents.encode(state));}
        catch(IllegalArgumentException full){p.sendMessage("Your achievement progress could not be saved. Please try again later.");return;}
        Native950AchievementEvents.publish(p);
    }
}
