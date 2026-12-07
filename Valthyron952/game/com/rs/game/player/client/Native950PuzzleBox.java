package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;

/** Wiki37131004 and cache4253/16798/16800: tier3+ preserves adrenaline when carried or tooled. */
final class Native950PuzzleBox {
    static final int ITEM=53443,PROGRESS=51563;
    private static final int[] QUESTS={322,323,324,325,326},COMPLETE={210,30,30,35,255};
    private Native950PuzzleBox(){}
    static boolean carried(Player p){return p!=null&&p.isNative950()&&(Native950Toolbelt.has(p,ITEM)||p.getInventory().containsItem(ITEM,1));}
    /** Existing saved belt ownership predates this gate; retain it as an earned tier6 entitlement.
     * New carried progress comes only from saved server quest stages, never the transient UI bits. */
    static int tier(Player p){
        if(p==null||!p.isNative950())return 1;
        if(Native950Toolbelt.has(p,ITEM))return 6;
        int tier=1;for(int i=0;i<QUESTS.length;i++){if(Native950QuestProgress.stage(p,QUESTS[i])<COMPLETE[i])break;tier++;}
        return tier;
    }
    static boolean preventsDrain(Player p){return carried(p)&&tier(p)>=3;}
    static String beltRefusal(Player p,int item){return item==ITEM&&tier(p)<6?"Complete Succession and fully upgrade the Infernal Puzzle Box before adding it to your tool belt.":null;}
    static void refresh(Player p){
        if(p==null||!p.isNative950()||p.getRealChannel()==null||!p.getRealChannel().isActive()||Cache.STORE==null||!Cache.isFlatReadOnly())return;
        int value=(1<<(tier(p)-1))-1;
        if(p.getVarsManager().getBitValue(PROGRESS)==value)return;
        Native950HeartControls.verify();p.getVarsManager().setVarBit(PROGRESS,value);p.getRealChannel().write(Native950Packets.varbitSmall(PROGRESS,value));
    }
}
