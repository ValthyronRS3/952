package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.util.TreeMap;

/** Ezreal's permanent upgrades and the ten actual outfit pieces. */
final class Native950AchievementArchaeologyShop {
    private static final int OUTFITS=2300<<16|65535;
    static void publish(Player p){
        Native950ArchaeologyState.Progress s=Native950ArchaeologyState.progress(p);
        int[] tiers={s.soilTier,s.storageTier,s.workbenchTier,s.mattockTier,s.autoScreener};
        for(int i=0;i<tiers.length;i++)Native950AchievementSources.value(p,2300,i,tiers[i]);
        Native950AchievementSources.value(p,2300,7,s.extraLoadout);
        TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG));
        int before=journal.getOrDefault(OUTFITS,0),owned=before;
        for(int i=0;i<10;i++)if(Native950ArchaeologyGuild.owns(p,49936+i))owned|=1<<i;
        if(owned!=before){journal.put(OUTFITS,owned);Native950FeatureState.put(p,Native950AchievementEvents.TAG,Native950AchievementEvents.encode(journal));}
        for(int i=0;i<10;i++)if((owned&(1<<i))!=0)Native950AchievementSources.bit(p,47010+i,1);
    }
    private Native950AchievementArchaeologyShop(){}
}
