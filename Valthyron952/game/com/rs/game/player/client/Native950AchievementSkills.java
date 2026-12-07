package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import static com.rs.game.player.client.Native950AchievementDefinitions.*;

/** Virtual milestones use earned XP even when virtual-level display is disabled. */
final class Native950AchievementSkills {
    // task, native skill. The paired achievement owns the varbit, so sibling bits are preserved.
    static final int[][] VIRTUAL={
        {3167,Skills.AGILITY},{3168,Skills.AGILITY},
        {3171,Skills.HITPOINTS},{3172,Skills.HITPOINTS},
        {3173,Skills.DEFENCE},{3174,Skills.DEFENCE},
        {3181,Skills.COOKING},{3182,Skills.COOKING},{3184,Skills.CRAFTING},
        {3185,Skills.DIVINATION},{3186,Skills.DIVINATION},{3188,Skills.FIREMAKING},
        {3189,Skills.FISHING},{3190,Skills.FISHING},{3192,Skills.FLETCHING},
        {3194,Skills.HUNTER},{3198,Skills.MINING},{3199,Skills.PRAYER},
        {3200,Skills.PRAYER},{3202,Skills.RUNECRAFTING},{3204,Skills.SMITHING},
        {3205,Skills.SUMMONING},{3206,Skills.SUMMONING},{3210,Skills.WOODCUTTING}
    };
    static int virtualLevel(Player p,int skill){
        double xp=p.getSkills().getXp(skill);
        for(int level=120;level>1;level--)if(xp>=Skills.getXPForLevel(skill,level))return level;
        return 1;
    }
    static void publish(Player p){
        for(int[] row:VIRTUAL){
            Definition d=get(row[0]);
            if(d==null||d.completion.size()!=1||d.completion.get(0).kind!=Kind.VARBIT
                    ||!d.name.equals(Skills.SKILL_NAME[row[1]]+" "+d.completion.get(0).target))
                throw new IllegalStateException("Changed virtual skill achievement "+row[0]);
            Native950AchievementSources.value(p,row[0],0,virtualLevel(p,row[1]));
        }
    }
    private Native950AchievementSkills(){}
}
