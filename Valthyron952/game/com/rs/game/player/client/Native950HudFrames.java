package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;

/** The root HUD owns its frame; a management column owns the framed face itself. */
public final class Native950HudFrames {
    private Native950HudFrames() { }
    private static final Properties DATA=load();
    // slot, face, rootAttach, background, content, chrome, slotStruct.
    static final List<int[]> FRAMES=frames();
    private static Object verified;
    private static final Object PENDING=new Object();

    /** Call after native skin/layout changes and after the login owners have mounted. */
    public static void refresh(Player player) {
        if(!available(player))return;
        verify();
        Native950BackpackLayout.refresh(player);
        for(int[] frame:FRAMES) {
            int parent=player.getInterfaceManager().getInterfaceParentId(frame[1]);
            if(parent==((1477<<16)|frame[2]))write(player,hudPackets(frame));
        }
    }

    /** Native var-transmit/layout callbacks run after their triggering packet. One
     * bounded retry lets those callbacks finish; later requests supersede older ones. */
    public static void refreshAfterLayout(Player player) {
        if(!available(player))return;
        refresh(player);
        queueRefresh(player);
    }
    private static void queueRefresh(Player player) {
        final Object marker=new Object();
        final io.netty.channel.Channel owner=player.getRealChannel();
        player.getTemporaryAttributtes().put(PENDING,marker);
        com.rs.game.tasks.WorldTasksManager.schedule(new com.rs.game.tasks.WorldTask(){
            @Override public void run() {
                if(player.getTemporaryAttributtes().get(PENDING)!=marker)return;
                player.getTemporaryAttributtes().remove(PENDING);
                if(player.getRealChannel()==owner&&player.isActive()&&!player.hasFinished())refresh(player);
            }
        },1);
    }

    /** Keeps frame ownership correct when a face moves into or out of management. */
    public static void onMount(Player player,int face,int parent,int component) {
        if(!available(player))return;
        List<Native950Packets.Packet> packets=mountPackets(face,parent,component);
        if(packets.isEmpty())return;
        verify();write(player,packets);
        // A remounted face's onLoad can finish after its IF_OPENSUB burst.
        if(parent==1477)queueRefresh(player);
    }

    static List<Native950Packets.Packet> mountPackets(int face,int parent,int component) {
        for(int[] frame:FRAMES)if(frame[1]==face) {
            if(parent==1477&&component==frame[2])return hudPackets(frame);
            if(parent==1448&&component>=3&&component<=11&&(component&1)==1)
                return Arrays.asList(Native950Packets.hideInterface(face,frame[3],false),
                        Native950Packets.hideInterface(face,frame[5],false),
                        Native950Packets.runClientScript(8410,frame[0]));
        }
        return Collections.emptyList();
    }

    private static List<Native950Packets.Packet> hudPackets(int[] frame) {
        int face=frame[1],content=(face<<16)|frame[4];
        // Keep the root title, close/drag controls, and resizing handles. The child's
        // background/title are decoration layers, never ancestors of its content.
        // 11145/13268 are the cache's generic size/position setters. Relative size1
        // fills the available body on subsequent resizes without an absolute box.
        return Arrays.asList(Native950Packets.hideInterface(face,frame[3],true),
                Native950Packets.hideInterface(face,frame[5],true),
                Native950Packets.runClientScript(13268,0,0,0,0,content),
                Native950Packets.runClientScript(11145,0,0,1,1,content));
    }

    private static boolean available(Player p) {
        return p!=null&&p.isNative950()&&p.getInterfaceManager()!=null&&p.getRealChannel()!=null
                &&p.getRealChannel().isActive()&&(Cache.STORE!=null||NativeCacheVerification.isEnforced());
    }
    private static void write(Player p,List<Native950Packets.Packet> packets) {
        for(Native950Packets.Packet packet:packets)p.getRealChannel().write(packet);
    }
    private static Properties load() {
        Properties result=new Properties();
        try(InputStream in=Native950HudFrames.class.getResourceAsStream("/native950/hud-frames-950.properties")) {
            if(in==null)throw new IllegalStateException("Missing HUD frame contracts");result.load(in);
        }catch(java.io.IOException error){throw new IllegalStateException(error);}
        return result;
    }
    private static List<int[]> frames() {
        SortedMap<Integer,int[]> ordered=new TreeMap<>();
        for(String key:DATA.stringPropertyNames())if(key.startsWith("frame.")) {
            String[] parts=DATA.getProperty(key).split(",");
            if(parts.length!=6)throw new IllegalStateException("Malformed HUD frame "+key);
            int[] row=new int[7];row[0]=Integer.parseInt(key.substring(6));
            for(int i=0;i<parts.length;i++)row[i+1]=Integer.parseInt(parts[i]);ordered.put(row[0],row);
        }
        return Collections.unmodifiableList(new ArrayList<>(ordered.values()));
    }
    public static synchronized void verify() {
        if(verified==Cache.STORE&&verified!=null)return;
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("HUD frames require paired950 cache");
        try {
            for(String key:DATA.stringPropertyNames())if(key.startsWith("pin.")) {
                String[] ids=key.substring(4).split("\\.");
                byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(ids[0])].getFile(Integer.parseInt(ids[1]),Integer.parseInt(ids[2]));
                if(raw==null)throw new IllegalStateException("Missing HUD frame asset "+key);
                StringBuilder hash=new StringBuilder();
                for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!DATA.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Changed HUD frame asset "+key);
            }
            for(int[] row:FRAMES) {
                if(ClientScriptMap.getMap(7716).getIntValue(row[0])!=row[6])throw new IllegalStateException("Changed HUD frame slot "+row[0]);
                GeneralRequirementMap slot=GeneralRequirementMap.getMap(row[6]);
                if(slot.getIntValue(3505)!=((1477<<16)|row[2])||slot.getIntValue(3515)!=((row[1]<<16)|row[3])
                        ||slot.getIntValue(3516)!=((row[1]<<16)|row[4])||slot.getIntValue(3517)!=((row[1]<<16)|row[5]))
                    throw new IllegalStateException("Changed HUD frame geometry "+row[0]);
            }
        }catch(Exception error){throw new IllegalStateException("HUD frame verification failed",error);}
        verified=Cache.STORE;
    }
}
