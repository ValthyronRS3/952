package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
/** Original5828 jar/bot hover fields. Tag155 remains authoritative; wire snapshots capture its values immutably. */
final class Native950DivinationHallTooltip {
    private static Object verified;private Native950DivinationHallTooltip(){}
    static boolean supports(int id){return id==42899||id>=42902&&id<=42907;}
    static int index(int id){return id==42899?0:id>=42902&&id<=42907?id-42901:-1;}
    static int[] capture(Player p,int[] ids,int[] amounts,Native950ItemState[] states){
        if(p==null||Cache.STORE==null||!Cache.isFlatReadOnly())return null;
        boolean found=false;for(int i=0;i<ids.length;i++)if(amounts[i]==1&&supports(ids[i])&&states[i].isEmpty()){found=true;break;}if(!found)return null;
        byte[] bytes=Native950FeatureState.stored(p).get(Native950DivinationHall.TAG);if(bytes!=null&&!Native950DivinationHall.validSaved(bytes))return null;
        Native950DivinationHall.State s=Native950DivinationHall.state(p);int[] counts=new int[7];counts[0]=s.jarProgress*10;
        if(s.botIssued){if(s.botsDone<5)counts[s.botsDone+1]=s.botCount[s.botsDone];else for(int i=0;i<5;i++)counts[6]|=Math.min(50,s.botCount[i])<<(i*6);}
        verify();return counts;
    }
    static int[] variables(Player p,Item item){if(item==null||item.getAmount()!=1||!supports(item.getId())||!Native950QuestExchange.ordinary(item))return new int[0];
        int[] counts=capture(p,new int[]{item.getId()},new int[]{1},new Native950ItemState[]{Native950ItemState.EMPTY});return variables(counts,item.getId());}
    static int[] variables(int[] counts,int id){int i=index(id);return counts==null||i<0?new int[0]:new int[]{0,counts[i]};}
    static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;Native950QuestPinFile.verify("/native950/divination-hall-tooltip-950.properties");
        for(int i=0;i<6;i++){VarBitDefinitions d=VarBitDefinitions.getClientVarpBitDefinitions(40679+i);int from=i==0?0:(i-1)*6,to=i==0?30:from+5;
            if(d.varDomain!=5||d.baseVar!=0||d.startBit!=from||d.endBit!=to)throw new IllegalStateException("Changed Hall item progress reader "+(40679+i));}
        for(int id:new int[]{42899,42902,42903,42904,42905,42906,42907})if(Native950CacheItems.definition(id).getCSOpcode(7176,0)!=(id==42899?10000:id==42907?50:250))throw new IllegalStateException("Changed Hall item progress capacity");verified=Cache.STORE;}
}
