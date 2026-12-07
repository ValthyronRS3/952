package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.Skills;

/** Amulet of zealots37162385: amplifies only a single-stat prayer's contribution. */
public final class Native950Zealots {
    public static final int ITEM=19892;
    private Native950Zealots(){}

    static boolean worn(Player p){
        if(p==null||!p.isNative950()||p.getEquipment()==null||p.getSkills().getLevelForXp(Skills.PRAYER)<48)return false;
        Item item=p.getEquipment().getItem(Equipment.SLOT_AMULET);
        if(item==null||item.getId()!=ITEM||item.getAmount()!=1)return false;
        verify();return true;
    }
    private static boolean prayer(Player p,int normal,int curse){
        if(!worn(p))return false;Prayer q=p.getPrayer();
        return q!=null&&q.getPrayerpoints()>0&&q.hasPrayersOn()
                &&(normal>=0&&q.usingPrayer(0,normal)||curse>=0&&q.usingPrayer(1,curse));
    }
    /** Flat percentage points, not ten percent of the existing damage bonus. */
    public static int damageBonus(Player p,int style){
        int normal=style==0?1:style==1?3:style==2?5:style==3?Prayer.DECAY:-1;
        int curse=style==0?22:style==1?16:style==2?18:style==3?Prayer.LEECH_NECROMANCY_STRENGTH:-1;
        return prayer(p,normal,curse)?10:0;
    }
    static boolean ratingBoost(Player p,int skill){
        int normal=skill==Skills.ATTACK?2:skill==Skills.RANGE?4:skill==Skills.MAGIC?6
                :skill==Skills.NECROMANCY?Prayer.HAND_OF_JUDGEMENT:skill==Skills.DEFENCE?0:-1;
        int curse=skill==Skills.ATTACK?14:skill==Skills.RANGE?15:skill==Skills.MAGIC?17
                :skill==Skills.NECROMANCY?Prayer.LEECH_NECROMANCY_ATTACK:skill==Skills.DEFENCE?19:-1;
        return prayer(p,normal,curse);
    }
    /** Adds10% of f(boosted)-f(unboosted), never10% of the weapon or worn armour. */
    static double ratingExtra(int currentLevel,int boostedLevel){
        return Math.max(0,Native950MeleeFormulas.levelBonus(boostedLevel)-Native950MeleeFormulas.levelBonus(Math.max(1,currentLevel)))*.1;
    }
    static double ratingExtra(Player p,int skill){
        return ratingBoost(p,skill)?ratingExtra(p.getSkills().getLevel(skill),Native950CombatPrayer.level(p,skill)):0;
    }
    static void verify(){
        Native950QuestPinFile.verify("/native950/zealots-prayer-950.properties");
        ItemDefinitions d=Native950CacheItems.definition(ITEM);
        if(d==null||!d.loaded||d.certTemplateId!=-1||d.getEquipSlot()!=Equipment.SLOT_AMULET
                ||d.getCSOpcode(2946,0)!=-5||!"Amulet of zealots".equals(d.getName()))
            throw new IllegalStateException("Changed Amulet of zealots definition");
    }
}
