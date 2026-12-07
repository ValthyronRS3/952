package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/** Mount the cache-authored ribbon pop-outs before its client-local visibility switches run. */
public final class Native950HudPanels {
    private Native950HudPanels() { }
    // key, interface, parent, wrapper. Chat faces come from script8552's exact switch table.
    static final int[][] PANELS={
        {11,34,546,544},{14,1441,502,500},{15,1109,557,555},{16,1440,513,511},
        {19,1467,432,430},{20,1472,442,440},{21,1471,452,450},{22,1470,462,460},
        {23,464,472,470},{25,1529,482,480},{46,1317,492,490},
        {28,1681,344,342},{29,1679,355,353},{30,1733,366,364}
    };
    private static Object verified;
    public static void bootstrap(Player p){
        if(Cache.STORE==null&&!NativeCacheVerification.isEnforced())return;
        verify();
        boolean saved=Native950PersistentHudLayouts.hasSaved(p);
        for(int[] row:PANELS){
            p.getRealChannel().write(Native950Packets.openSub(1477,row[2],row[1],true));
            p.getInterfaceManager().registerNativeOpen(row[1],1477,row[2]);
            // A zero-sized saved hidden panel otherwise stays invisible when its icon is selected.
            if(!saved){int wrapper=(1477<<16)|row[3];
            int width=isChat(row[0])?420:row[0]==11?240:330,height=isChat(row[0])?220:320;
            p.getRealChannel().write(Native950Packets.runClientScript(11145,width,height,0,0,wrapper));
            p.getRealChannel().write(Native950Packets.runClientScript(13268,12,80,2,2,wrapper));
            p.getRealChannel().write(Native950Packets.runClientScript(8361,row[0]));
            p.getRealChannel().write(Native950Packets.hideInterface(1477,row[3],true));
            p.getRealChannel().write(Native950Packets.runClientScript(8707,row[0]));
            p.getRealChannel().write(Native950Packets.runClientScript(8708,row[0],8));
            }
            if(isChat(row[0])){
                p.getRealChannel().write(Native950Packets.runClientScript(1362,row[0]));
                p.getRealChannel().write(Native950Packets.runClientScript(8491,row[0]));
            }
        }
        // Optional legacy-layout controls under137:208 have no client onOp. Modern toolbar
        // filters are dynamic137:62 children with native8494 hooks; keep those window-local.
        for(int component:new int[]{218,223,228,233,238,243,248})
            p.getRealChannel().write(Native950Packets.interfaceEvents(137,component,-1,-1,component==218||component==243?62:30));
    }
    private static boolean isChat(int slot){return slot>=19&&slot<=23||slot==25||slot==46;}
    static int viewSlot(int component){switch(component){case 218:return 18;case 223:return 19;case 228:return 20;case 233:return 21;case 238:return 22;case 243:return 23;case 248:return 25;default:return -1;}}
    public static boolean handle(Player p,InterfaceAction a){
        if(a.interfaceId()!=137||a.option()!=1||a.slot()!=-1||a.itemId()!=-1)return false;
        int key=viewSlot(a.componentId());if(key<0)return false;
        if(p.getInterfaceManager().getInterfaceParentId(137)==-1)return true;
        show(p,key);return true;
    }
    public static void show(Player p,int key){
        int wrapper=key==18?418:-1;
        for(int[] row:PANELS)if(row[0]==key)wrapper=row[3];
        if(wrapper<0)return;
        p.getRealChannel().write(Native950Packets.hideInterface(1477,wrapper,false));
        p.getRealChannel().write(Native950Packets.runClientScript(2330,(1477<<16)|wrapper));
        p.getRealChannel().write(Native950Packets.runClientScript(8707,key));
        p.getRealChannel().write(Native950Packets.runClientScript(8708,key,8));
    }
    public static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Ribbon HUD requires paired950 cache");
        try(InputStream in=Native950HudPanels.class.getResourceAsStream("/native950/ribbon-hud-950.properties")){
            if(in==null)throw new IllegalStateException("Missing ribbon HUD pins");Properties pins=new Properties();pins.load(in);
            for(String key:pins.stringPropertyNames()){
                String[] ids=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(ids[0])].getFile(Integer.parseInt(ids[1]),Integer.parseInt(ids[2]));
                if(raw==null)throw new IllegalStateException("Missing ribbon HUD asset "+key);
                StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Changed ribbon HUD asset "+key);
            }
            for(int[] row:PANELS){GeneralRequirementMap slot=GeneralRequirementMap.getMap(ClientScriptMap.getMap(7716).getIntValue(row[0]));
                if(slot.getIntValue(3505)!=((1477<<16)|row[2])||slot.getIntValue(3503)!=((1477<<16)|row[3]))throw new IllegalStateException("Changed ribbon slot "+row[0]);}
        }catch(Exception ex){throw new IllegalStateException("Ribbon HUD verification failed",ex);}
        verified=Cache.STORE;
    }
}
