package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.item.Item;

/** Current Wiki Pernix's quiver37098474 / details37023378: only the upper
 * damage window rises by4%, strictly below25% target health. The lower bound
 * (including Precise) remains unchanged; this is not a4% multiplier on every hit. */
final class Native950PernixCombat {
    private static Object verified;
    private Native950PernixCombat() { }
    static double maxWindowBonus(Player p,NPC target,int style,int maxPercent){
        if(style!=Native950CombatStyles.RANGED||p==null||target==null||maxPercent<=0
                ||!belowQuarter(target.getHitpoints(),target.getMaxHitpoints()))return 0;
        Item item=p.getEquipment().getItem(Equipment.SLOT_ARROWS);
        if(item==null||item.getAmount()!=1||!Native950PernixQuiver.equipped(p))return 0;
        verify();return maxPercent*.04;
    }
    static boolean belowQuarter(int current,int maximum){return current>0&&maximum>0&&(long)current*4<maximum;}
    static synchronized void verify(){
        if(Cache.STORE!=null&&verified==Cache.STORE)return;
        Native950QuestPinFile.verify("/native950/pernix-combat-950.properties");verified=Cache.STORE;
    }
}
