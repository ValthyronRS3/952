package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.Arrays;

/** Read-only projections for the existing gem grids in native hover script13776. Storage remains in tags191/188. */
public final class Native950CraftingGemTooltip {
    // State order: opal, jade, red topaz, sapphire, emerald, ruby, diamond, dragonstone.
    static final int[] UPGRADED={61475,61474,61476,61469,61470,61471,61472,61473};
    static final int[] MEASURE={61477,61478,61479,48172,48173,48174,48175,48176};
    private static final Object KEY=new Object();
    private static Object store;
    private Native950CraftingGemTooltip() {}
    /** The regular bag reader2154 is domain5,parent0,bits0..30; CS4743 unpacks four unsigned bytes. */
    static int packed(Player p){
        if(p==null)return -1;
        Native950CraftingGemBags.State state=Native950CraftingGemBags.state(p);
        if(!state.valid)return 0;
        int packed=0;for(int i=0;i<4;i++)packed|=state.regular[i]<<(i*8);return packed;
    }
    static boolean plain(Item item){return item!=null&&item.getId()==Native950CraftingGemBags.REGULAR&&item.getAmount()==1&&Native950ItemState.supported(item)&&Native950ItemState.capture(item).isEmpty();}
    static int[] variables(int packed){
        if(packed<0||Cache.STORE==null||!Cache.isFlatReadOnly())return new int[0];verify();return new int[]{0,packed};
    }
    static int[] variables(Player p,Item item){return plain(item)?variables(packed(p)):new int[0];}
    private static final class Sent {final Object channel;final int[] counts;Sent(Object c,int[] n){channel=c;counts=n;}}
    public static void tick(Player p){
        if(p==null||!p.isNative950()||p.getRealChannel()==null||!p.getRealChannel().isActive()||Cache.STORE==null||!Cache.isFlatReadOnly())return;
        verify();Native950CraftingGemBags.State bags=Native950CraftingGemBags.state(p);Native950CraftingPerks.State measure=Native950CraftingPerks.state(p);
        int[] counts=new int[16];if(bags.valid)System.arraycopy(bags.upgraded,0,counts,0,8);if(measure.valid)System.arraycopy(measure.gems,0,counts,8,8);
        Object old=p.getTemporaryAttributtes().get(KEY);Sent sent=old instanceof Sent?(Sent)old:null;
        if(sent!=null&&sent.channel==p.getRealChannel()&&Arrays.equals(sent.counts,counts))return;
        for(int i=0;i<16;i++)if(sent==null||sent.channel!=p.getRealChannel()||sent.counts[i]!=counts[i])Native950ArchaeologyUi.varbit(p,i<8?UPGRADED[i]:MEASURE[i-8],counts[i]);
        p.getTemporaryAttributtes().put(KEY,new Sent(p.getRealChannel(),counts));
    }
    static synchronized void verify(){
        if(store==Cache.STORE&&store!=null)return;Native950QuestPinFile.verify("/native950/crafting-gem-tooltip-950.properties");
        VarBitDefinitions regular=VarBitDefinitions.getClientVarpBitDefinitions(2154);
        if(regular.varDomain!=5||regular.baseVar!=0||regular.startBit!=0||regular.endBit!=30)throw new IllegalStateException("Changed native regular gem-bag reader");
        for(int[] bits:new int[][]{UPGRADED,MEASURE})for(int id:bits){VarBitDefinitions bit=VarBitDefinitions.getClientVarpBitDefinitions(id);if(bit.varDomain!=0||bit.endBit-bit.startBit<6)throw new IllegalStateException("Changed native gem count reader "+id);}
        for(int id:new int[]{18338,31455,50805})if(!Integer.valueOf(1).equals(Native950CacheItems.definition(id).clientScriptData.get(6833)))throw new IllegalStateException("Changed native gem-grid gate");
        store=Cache.STORE;
    }
}
