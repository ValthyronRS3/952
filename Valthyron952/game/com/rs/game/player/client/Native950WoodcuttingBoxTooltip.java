package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.Arrays;

/** Native wood-box hover reads the shared30-slot inventory937 via CS13776/18330. */
public final class Native950WoodcuttingBoxTooltip {
    private Native950WoodcuttingBoxTooltip(){ }
    static final int CONTAINER=937,SLOTS=30;
    private static boolean verified;
    static synchronized void verify(){if(verified)return;Native950QuestPinFile.verify("/native950/wood-box-tooltip-950.properties");
        for(Native950WoodcuttingTables.Box box:Native950WoodcuttingTables.boxes()){
            com.rs.cache.loaders.ItemDefinitions d=Native950CacheItems.definition(box.itemId);
            if(d.itemCategory!=5297||!Integer.valueOf(1).equals(d.clientScriptData.get(6833)))throw new IllegalStateException("Changed wood-box tooltip gate");
        }
        verified=true;
    }
    private static final Object KEY=new Object();
    private static final class Sent {final Object channel;final int[] values;Sent(Object c,int[] v){channel=c;values=v;}}
    /** Read-only publication covers explicit Fill, Grove collection, spirit consumption and every bank path. */
    public static void tick(Player p){if(p==null||!p.isNative950()||p.getRealChannel()==null||!p.getRealChannel().isActive()||com.rs.cache.Cache.STORE==null||!com.rs.cache.Cache.isFlatReadOnly())return;verify();
        int[] state;try{state=Native950WoodcuttingBox.snapshot(p);}catch(IllegalArgumentException malformed){return;}
        Object old=p.getTemporaryAttributtes().get(KEY);if(old instanceof Sent&&((Sent)old).channel==p.getRealChannel()&&Arrays.equals(((Sent)old).values,state))return;
        int[] ids=new int[SLOTS],counts=new int[SLOTS];Arrays.fill(ids,-1);
        // Old per-box saves may merge beyond30 types. Display the native30 slots without discarding that custody;
        // all retained rows remain available through Inspect and bank-empty until the overflow is resolved.
        for(int i=0;state.length>0&&i<Math.min(SLOTS,state[2]);i++){ids[i]=state[3+i*2];counts[i]=state[4+i*2];}
        p.getRealChannel().write(Native950Packets.inventoryFull(CONTAINER,false,ids,counts));
        p.getTemporaryAttributtes().put(KEY,new Sent(p.getRealChannel(),state));
    }
}
