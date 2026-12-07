package com.rs.game.player.client;

import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.game.player.Player;
import java.util.*;

/** Paired-cache title rewards share the achievement's actual completion gate. */
final class Native950AchievementTitles {
    private static Map<Integer,Integer> titles;
    static Map<Integer,Integer> titles(){
        if(titles==null){Map<Integer,Integer> next=new HashMap<Integer,Integer>();
            for(String[] row:Native950CookingAssets.table("achievement-titles-950.tsv")){
                int struct=Integer.parseInt(row[0]),task=Integer.parseInt(row[1]);
                if(Native950AchievementDefinitions.get(task)==null||!GeneralRequirementMap.getMap(struct).getStringValue(2533).equals(row[2])||next.put(struct,task)!=null)
                    throw new IllegalStateException("Changed achievement title "+struct);
            }
            titles=Collections.unmodifiableMap(next);
        }
        return titles;
    }
    static boolean owned(Player p,int struct){Integer task=titles().get(struct);return task!=null&&Native950Achievements.complete(p,task);}
    private Native950AchievementTitles(){}
}
