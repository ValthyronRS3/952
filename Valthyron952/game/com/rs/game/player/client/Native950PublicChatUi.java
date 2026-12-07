package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.*;
import java.security.MessageDigest;
import java.util.Properties;

/** Current chatbox137:218 right-click On/Friends/Off/Hide; the cache gives this button no local onOp. */
final class Native950PublicChatUi {
    static final int FACE=137,COMPONENT=218,PARENT=(1477<<16)|421;
    private static Object verified;
    /** Native chat controls have a separate legacy onboarding gate from ribbon script15532. */
    static void bootstrap(Player player,Channel channel) {
        verify();
        player.getVarsManager().setVar(1295,1000);
        channel.write(Native950Packets.varp(1295,1000));
        // Clear only the filter lock bit; both server and client retain every sibling in1293.
        player.getVarsManager().setVarBit(3617,0);
        channel.write(Native950Packets.varbitSmall(3617,0));
        Native950ChannelFilters.publish(player,channel,Native950SocialState.decode(Native950FeatureState.stored(player).get(Native950SocialState.TAG)));
        Native950ChatToolbar.login(player,channel);
    }
    static boolean matches(Native950Actions.InterfaceAction a){return a.interfaceId()==FACE&&
            (a.componentId()==COMPONENT&&a.option()>=2&&a.option()<=5
              ||(a.componentId()==223||a.componentId()==243)&&a.option()>=2&&a.option()<=4);}
    static int selection(Player player,Native950Actions.InterfaceAction a) {
        if(!matches(a)||a.slot()!=-1||a.itemId()!=-1||player.getInterfaceManager().getInterfaceParentId(FACE)!=PARENT)return -1;
        verify();return a.option()-2;
    }
    static synchronized void verify() {
        if(Cache.STORE!=null&&Cache.STORE==verified)return;
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Public chat controls require current flat cache");
        Properties pins=new Properties();
        try(InputStream in=Native950PublicChatUi.class.getResourceAsStream("/native950/public-chat-950.properties")) {
            if(in==null)throw new IllegalStateException("Missing public chat bindings");pins.load(in);
            if(pins.size()!=11)throw new IllegalStateException("Incomplete public chat bindings");
            for(String key:pins.stringPropertyNames()) {
                String[] p=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(p[0])].getFile(Integer.parseInt(p[1]),Integer.parseInt(p[2]));
                if(raw==null)throw new IllegalStateException("Missing public chat cache file "+key);
                StringBuilder digest=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))digest.append(String.format("%02x",b&255));
                NativeCacheVerification.requireBinding("Public chat",key,pins.getProperty(key),digest.toString());
            }
        }catch(IOException e){throw new IllegalStateException(e);}catch(java.security.NoSuchAlgorithmException impossible){throw new AssertionError(impossible);}
        verified=Cache.STORE;
    }
    private Native950PublicChatUi(){}
}
