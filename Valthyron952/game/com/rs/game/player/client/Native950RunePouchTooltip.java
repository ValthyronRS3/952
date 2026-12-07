package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.item.Item;

/** Script 5828 -> 13776, item param 6835: four icons from enum 11885 and 31-bit quantities. */
final class Native950RunePouchTooltip {
    private static Object store;
    private static final int[] RUNES={556,555,557,554,4696,4699,4695,4698,4697,4694,558,559,564,562,561,563,560,9075,565,566,21773,58450};
    static int[] of(Item item){
        if(item==null||!Native950RunePouches.filled(item.getId())||!Native950ItemState.supported(item))return new int[0];
        verify();Native950RunePouches.Data data=Native950RunePouches.data(item);int packed=0;int[] amounts=new int[4];
        for(int i=0;i<data.size();i++)if(data.amount(i)>0){int code=0;for(int j=0;j<RUNES.length;j++)if(RUNES[j]==data.id(i))code=j+1;if(code==0)throw new IllegalStateException("Unknown native pouch rune");packed|=code<<(i*6);amounts[i]=data.amount(i);}
        return new int[]{0,amounts[0],1,packed,2,amounts[1],3,amounts[2],4,amounts[3]};
    }
    static synchronized void verify(){
        if(store==Cache.STORE&&store!=null)return;
        Native950QuestPinFile.verify("/native950/rune-pouch-tooltip-950.properties");
        for(int[] row:new int[][]{{33774,1,0,5},{33775,1,6,11},{33776,1,12,17},{21604,1,18,23},{33777,0,0,30},{33778,2,0,30},{33779,3,0,30},{21605,4,0,30}}){
            VarBitDefinitions d=VarBitDefinitions.getClientVarpBitDefinitions(row[0]);if(d.varDomain!=5||d.baseVar!=row[1]||d.startBit!=row[2]||d.endBit!=row[3])throw new IllegalStateException("Changed pouch tooltip field "+row[0]);
        }
        java.util.Map<Long,Object> values=RS3ClientScriptMap.getMap(11885).getValues();
        for(int i=0;i<RUNES.length;i++)if(!Integer.valueOf(RUNES[i]).equals(values.get((long)i+1)))throw new IllegalStateException("Changed pouch rune enum");
        store=Cache.STORE;
    }
}
