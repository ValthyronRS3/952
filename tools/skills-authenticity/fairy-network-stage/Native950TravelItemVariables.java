package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.item.Item;
/** Native5828 displays10 minus the device's own five-bit used-charge counter. */
final class Native950TravelItemVariables {
    private static Object store;
    static boolean supports(int id){return id==41076||id==41078;}
    static int[] of(Item item){
        if(item==null||!supports(item.getId())||item.getAmount()!=1||item.getCharges()<1||item.getCharges()>10)return new int[0];
        verify();return new int[]{0,(10-item.getCharges())<<(item.getId()==41078?5:0)};
    }
    static synchronized void verify(){
        if(store==Cache.STORE&&store!=null)return;
        Native950QuestPinFile.verify("/native950/travel-item-variables-950.properties");
        for(int[] row:new int[][]{{37518,0,4},{37519,5,9}}){VarBitDefinitions d=VarBitDefinitions.getClientVarpBitDefinitions(row[0]);
            if(d.varDomain!=5||d.baseVar!=0||d.startBit!=row[1]||d.endBit!=row[2])throw new IllegalStateException("Changed travel charge field "+row[0]);}
        store=Cache.STORE;
    }
}
