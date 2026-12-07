package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950LayoutActions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.*;
import java.util.*;

/** Native client-owned layout words, checkpointed per character. Scratch/editor variables never
 * enter the save. Uploads are deltas: a final chunk commits the whole staged batch before ACK136. */
public final class Native950InterfaceLayouts {
    public static final int TAG=241,VERSION=1;
    private static final Map<Integer,Integer> MASKS=table("interface-layout-masks-950.tsv",true);
    private static final Map<Integer,Integer> VISIBILITY=table("interface-layout-visibility-950.tsv",false);
    private static final Object EDITOR=new Object();
    private static final class Editor {
        final Channel channel;boolean finishing,settings;
        Editor(Channel channel){this.channel=channel;}
    }
    private final Player player;private final Channel channel;private final Runnable checkpoint;
    private final Map<Integer,Integer> staged=new TreeMap<>();
    private long started;private int records,chunks;private boolean complete;
    Native950InterfaceLayouts(Player player,Channel channel,Runnable checkpoint) {
        this.player=player;this.channel=channel;this.checkpoint=checkpoint;
    }
    private static Map<Integer,Integer> table(String file,boolean hex) {
        Map<Integer,Integer> result=new LinkedHashMap<>();
        try(BufferedReader in=new BufferedReader(new InputStreamReader(Native950InterfaceLayouts.class
                .getResourceAsStream("/native950/"+file),"UTF-8"))) {
            for(String line;(line=in.readLine())!=null;) {
                if(line.isEmpty()||line.startsWith("#"))continue;String[] f=line.split("\t");
                int value=hex?(int)Long.decode(f[1]).longValue():Integer.parseInt(f[1]);
                if(result.put(Integer.parseInt(f[0]),value)!=null)throw new IOException("Duplicate layout schema row");
            }
            if(result.size()!=(hex?925:90))throw new IOException("Incomplete layout schema");
        }catch(IOException|RuntimeException e){throw new ExceptionInInitializerError(e);}
        return Collections.unmodifiableMap(result);
    }
    public static void verifyCacheBindings(){Native950QuestPinFile.verify("/native950/interface-layout-pins-950.properties");}
    static Map<Integer,Integer> decode(byte[] data) {
        Map<Integer,Integer> rows=new TreeMap<>();if(data==null)return rows;
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(data))) {
            if(in.readUnsignedByte()!=VERSION)throw new IOException("Unknown interface layout version");
            int count=in.readUnsignedShort();if(count>2048||data.length!=3+count*6)throw new IOException("Invalid layout size");
            for(int i=0;i<count;i++)if(rows.put(in.readUnsignedShort(),in.readInt())!=null)throw new IOException("Duplicate layout word");
            return rows;
        }catch(IOException e){throw new IllegalArgumentException("Unreadable interface layout",e);}
    }
    static byte[] encode(Map<Integer,Integer> rows) {
        if(rows.size()>2048)throw new IllegalArgumentException("Too many saved layout words");
        try {ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);
            out.writeByte(VERSION);out.writeShort(rows.size());
            for(Map.Entry<Integer,Integer> e:new TreeMap<>(rows).entrySet()) {
                if(e.getKey()<0||e.getKey()>65535)throw new IllegalArgumentException("Invalid saved VARC id");
                out.writeShort(e.getKey());out.writeInt(e.getValue());
            }return bytes.toByteArray();
        }catch(IOException impossible){throw new IllegalStateException(impossible);}
    }
    /** Unknown versions remain opaque in the save and cannot overwrite the client's baseline. */
    public static Map<Integer,Integer> savedVarcs(Native950Save save) {
        if(save==null)return Collections.emptyMap();
        try {Map<Integer,Integer> rows=decode(save.skillProgress().features().get(TAG));
            rows.keySet().retainAll(MASKS.keySet());return Collections.unmodifiableMap(rows);
        }catch(IllegalArgumentException e){return Collections.emptyMap();}
    }
    /** Same bounded projection after the character has been admitted to a native session. */
    public static Map<Integer,Integer> savedVarcs(Player player) {
        if(player==null)return Collections.emptyMap();
        try {Map<Integer,Integer> rows=decode(Native950FeatureState.stored(player).get(TAG));
            rows.keySet().retainAll(MASKS.keySet());return Collections.unmodifiableMap(rows);
        }catch(IllegalArgumentException e){return Collections.emptyMap();}
    }
    public static void overlay(Map<Integer,Integer> baseline,Map<Integer,Integer> saved) {
        for(Map.Entry<Integer,Integer> e:saved.entrySet()) {
            Integer mask=MASKS.get(e.getKey());if(mask==null)continue;
            int before=baseline.containsKey(e.getKey())?baseline.get(e.getKey()):0;
            baseline.put(e.getKey(),(before&~mask)|(e.getValue()&mask));
        }
    }
    public static Boolean savedVisibility(Map<Integer,Integer> saved,int layoutSlot) {
        Integer id=VISIBILITY.get(layoutSlot);Integer value=id==null?null:saved.get(id);
        return value==null?null:(value&0x80000000)!=0;
    }
    void accept(Native950LayoutActions.Upload upload) {
        accept(upload,true);
    }
    void accept(Native950LayoutActions.Upload upload,boolean checkpointAvailable) {
        if(player.getRealChannel()!=channel||!channel.isActive()||!player.isActive())return;
        verifyCacheBindings();long now=System.nanoTime();if(chunks==0)started=now;
        if(complete||++chunks>32||(records+=upload.records)>4096||now-started>30000000000L) {
            clear();channel.close();return;
        }
        for(Map.Entry<Integer,Integer> e:upload.values.entrySet())if(MASKS.containsKey(e.getKey()))staged.put(e.getKey(),e.getValue());
        if(!upload.complete)return;
        complete=true;if(checkpointAvailable)commitPending();
    }
    /** A bilateral trade can temporarily freeze checkpoints; retain the complete delta until it unfreezes. */
    void commitPending() {
        if(!complete||player.getRealChannel()!=channel||!channel.isActive()||!player.isActive())return;
        byte[] before=Native950FeatureState.stored(player).get(TAG);
        try {
            Map<Integer,Integer> merged=decode(before);
            for(Map.Entry<Integer,Integer> e:staged.entrySet()) {
                int mask=MASKS.get(e.getKey()),old=merged.containsKey(e.getKey())?merged.get(e.getKey()):0;
                merged.put(e.getKey(),(old&~mask)|(e.getValue()&mask));
            }
            if(!staged.isEmpty())Native950FeatureState.put(player,TAG,encode(merged));
        }catch(IllegalArgumentException opaque) {
            clear();player.sendMessage("Your existing interface layout could not be updated. Its saved data was preserved.");return;
        }
        clear();
        try {checkpoint.run();}
        catch(RuntimeException failure) {
            Native950FeatureState.put(player,TAG,before);channel.close();throw failure;
        }
        Native950HudFrames.refreshAfterLayout(player);
        channel.writeAndFlush(Native950Packets.layoutUploadAcknowledged());
    }
    void clear(){staged.clear();started=0;records=0;chunks=0;complete=false;}
    private static boolean ready(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()
            &&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    private static boolean ownsEditor(Player p){Object state=p.getTemporaryAttributtes().get(EDITOR);
        return ready(p)&&state instanceof Editor&&((Editor)state).channel==p.getRealChannel()
                &&p.getInterfaceManager().getInterfaceParentId(1475)==((1477<<16)|693);}
    public static void openEditor(Player p) {
        if(!ready(p)||ownsEditor(p))return;verifyCacheBindings();
        p.stopAll();
        Channel c=p.getRealChannel();p.getTemporaryAttributtes().put(EDITOR,new Editor(c));
        // CS2462 onLoad applies scratch9; populate it from the live widgets first.
        c.write(Native950Packets.runClientScript(8702,-1,9));
        c.write(Native950Packets.openSub(1477,693,1475,true));p.getInterfaceManager().registerNativeOpen(1475,1477,693);
        for(int component:new int[]{20,36,45})c.write(Native950Packets.interfaceEvents(1475,component,-1,-1,2));
        c.write(Native950Packets.interfaceEvents(1475,48,6,7,2));
        c.writeAndFlush(Native950Packets.interfaceEvents(1475,48,12,13,2));
        Native950HudFrames.refreshAfterLayout(p);
    }
    static boolean handleEditor(Player p,Native950Actions.Action action) {
        if(action instanceof Native950Actions.CloseModalAction&&ownsEditor(p)) {
            Editor state=(Editor)p.getTemporaryAttributtes().get(EDITOR);
            if(!state.finishing) {
                // A spontaneous modal close must also relock widgets and leave client edit mode.
                state.finishing=true;p.getRealChannel().writeAndFlush(Native950Packets.runClientScript(8754,0,0));
            } else {
                closeEditor(p);if(state.settings)p.getInterfaceManager().openNative950GameplaySettings();
            }
            return true;
        }
        if(!(action instanceof Native950Actions.InterfaceAction))return false;
        Native950Actions.InterfaceAction a=(Native950Actions.InterfaceAction)action;
        if(a.interfaceId()!=1475)return false;
        if(!ownsEditor(p)||a.option()!=1||a.itemId()!=-1)return true;
        Editor state=(Editor)p.getTemporaryAttributtes().get(EDITOR);if(state.finishing)return true;
        if(a.componentId()==48&&(a.slot()==6||a.slot()==7||a.slot()==12||a.slot()==13)) {
            // Child id comes from CS20512's selected custom preset; bound it server-side.
            p.getRealChannel().write(Native950Packets.varc(8373,a.slot()));
            state.finishing=true;
            p.getRealChannel().writeAndFlush(Native950Packets.runClientScript(8754,0,1));
        } else if(a.componentId()==45&&a.slot()==-1) {
            // Reload the active saved bank while retaining the editor's scratch mode.
            p.getRealChannel().writeAndFlush(Native950Packets.runClientScript(8741,8));
            Native950HudFrames.refreshAfterLayout(p);
        } else if((a.componentId()==20||a.componentId()==36)&&a.slot()==-1) {
            state.finishing=true;state.settings=a.componentId()==36;
            p.getRealChannel().writeAndFlush(Native950Packets.runClientScript(8754,0,0));
        }
        return true;
    }
    static void closeEditor(Player p) {
        p.getTemporaryAttributtes().remove(EDITOR);
        if(p.getInterfaceManager().getInterfaceParentId(1475)==((1477<<16)|693)) {
            p.getRealChannel().write(Native950Packets.closeSub(1477,693));p.getInterfaceManager().unregisterNativeOpen(1475);
            Native950HudFrames.refreshAfterLayout(p);
        }
    }
}
