package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.item.Item;
/** Native5828 reads the massive pouch's remaining charges through domain5 field16523. */
final class Native950RunecraftingPouchTooltip {
    private static Object store;
    static int[] of(Item item){
        if(item==null||item.getId()!=24205||item.getAmount()!=1)return new int[0];
        int charges=Native950RunecraftingPouchTxn.charges(item);if(charges<0)return new int[0];
        verify();return new int[]{0,charges<<6};
    }
    static synchronized void verify(){
        if(store==Cache.STORE&&store!=null)return;
        Native950QuestPinFile.verify("/native950/massive-pouch-tooltip-950.properties");
        VarBitDefinitions d=VarBitDefinitions.getClientVarpBitDefinitions(16523);
        if(d.varDomain!=5||d.baseVar!=0||d.startBit!=6||d.endBit!=28)throw new IllegalStateException("Changed native massive pouch charge field");
        store=Cache.STORE;
    }
}
