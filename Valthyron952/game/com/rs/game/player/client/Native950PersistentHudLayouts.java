package com.rs.game.player.client;

import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.util.Map;

/** Applies saved visibility only to permanent faces already mounted by their native owner.
 * Transient bank, dialogue, boss, editor and service-owned overlays are deliberately absent. */
public final class Native950PersistentHudLayouts {
    private Native950PersistentHudLayouts() { }
    // layout slot, owner face, root attach, root wrapper; enum7716 params3505/3503.
    static final int[][] OWNERS={
        {1000,1482,31,29},{1002,1431,65,62},{1004,1465,95,93},
        {2,1473,104,102},{3,1462,115,113},{18,137,421,419},
        {0,1466,301,299},{1003,1430,71,68},{4,1458,137,135},
        {9,590,410,408},{10,187,312,310},
        {6,1460,148,146},{7,1452,159,157},{5,1461,170,168},
        {33,1884,181,179},{34,1885,192,190},{35,1887,203,201},{36,1886,214,212},
        {42,1219,225,223},{43,1220,236,234},{44,1221,247,245},
        {8,1883,258,256},{39,1449,269,267},{40,1882,280,278},
        {11,34,546,544},{12,662,126,124},{31,1783,377,375},
        {14,1441,502,500},{15,1109,557,555},{16,1440,513,511},
        {19,1467,432,430},{20,1472,442,440},{21,1471,452,450},{22,1470,462,460},
        {23,464,472,470},{25,1529,482,480},{46,1317,492,490},
        {28,1681,344,342},{29,1679,355,353},{30,1733,366,364},
        {27,1528,524,522},{32,1855,388,386},
        {1009,284,616,614},{1038,291,612,610},{1026,1213,667,665}
    };
    public static boolean hasSaved(Player p){return !Native950InterfaceLayouts.savedVarcs(p).isEmpty();}
    /** The cache-content equipment recipe mixes initial geometry with container/events setup. */
    public static boolean allowEquipmentBootstrap(Player p,Native950Packets.Packet packet){
        if(packet.type()!=ServerPacket.RUNCLIENTSCRIPT||!hasSaved(p))return true;
        byte[] body=packet.payload();if(body.length<4)return true;
        int i=body.length-4,id=(body[i]&255)<<24|(body[i+1]&255)<<16|(body[i+2]&255)<<8|(body[i+3]&255);
        return id!=11145&&id!=13268&&id!=2330&&id!=8707&&id!=8708;
    }
    static boolean mounted(Player p,int[] row){
        int parent=(1477<<16)|row[2];
        return p.getInterfaceManager().getInterfaceParentId(row[1])==parent
                ||row[0]==0&&p.getInterfaceManager().getInterfaceParentId(320)==parent;
    }
    public static void restore(Player p){
        Map<Integer,Integer> saved=Native950InterfaceLayouts.savedVarcs(p);
        if(saved.isEmpty()||p.getRealChannel()==null)return;
        Native950InterfaceLayouts.verifyCacheBindings();
        for(int[] row:OWNERS){
            GeneralRequirementMap slot=GeneralRequirementMap.getMap(ClientScriptMap.getMap(7716).getIntValue(row[0]));
            if(slot.getIntValue(3505)!=((1477<<16)|row[2])||slot.getIntValue(3503)!=((1477<<16)|row[3]))
                throw new IllegalStateException("Changed permanent HUD layout slot "+row[0]);
            Boolean visible=Native950InterfaceLayouts.savedVisibility(saved,row[0]);
            if(visible!=null&&mounted(p,row))
                p.getRealChannel().write(Native950Packets.hideInterface(1477,row[3],!visible));
        }
    }
}
