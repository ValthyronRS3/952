package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950CacheReader;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.InputStream;
import java.util.Properties;

/** Initializes Summary's native onStat renderers after mounting, before any new XP event occurs. */
public final class Native950HeroSummary {
    private static final Properties PINS=load();
    private static Object verified;
    private Native950HeroSummary() { }
    public static void opened(Player player,Channel channel,int menu,int page){
        if(menu!=0||page!=1||player.getRealChannel()!=channel||!channel.isActive()
          ||player.getInterfaceManager().getInterfaceParentId(1446)!=((1448<<16)|5)
          ||player.getInterfaceManager().getInterfaceParentId(320)!=((1448<<16)|3))return;
        verify();Native950BossRecords.publish(player,channel);
        channel.write(Native950Packets.runClientScript(8488,20971520,20971536,20971523,20971530,20971524,20971525,20971526,20971527,20971528,20971529,20971533,20971534,20971535));
        channel.write(Native950Packets.runClientScript(8272,(1446<<16)|6));
        channel.write(Native950Packets.runClientScript(8273,(1446<<16)|9));
        channel.write(Native950Packets.runClientScript(8274,(1446<<16)|14));
        // Native950Quests owns the truthful quest-count/pouch fields; do not overwrite with
        // retail default varp states, which can mark unimplemented quests complete.
    }
    public static synchronized void verify(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Hero summary requires paired950 cache");
        if(verified==Cache.STORE)return;Native950CacheReader reader=new Native950CacheReader.Flat();
        for(String key:PINS.stringPropertyNames())if(key.startsWith("pin.")){
            String[] id=key.substring(4).split("/");if(!PINS.getProperty(key).equals(reader.sha256(Integer.parseInt(id[0]),Integer.parseInt(id[1]),Integer.parseInt(id[2]))))throw new IllegalStateException("Changed Hero summary binding "+key);
        }verified=Cache.STORE;
    }
    private static Properties load(){Properties p=new Properties();try(InputStream in=Native950HeroSummary.class.getResourceAsStream("/native950/hero-summary-950.properties")){
        if(in==null)throw new IllegalStateException("Missing Hero summary pins");p.load(in);return p;
    }catch(java.io.IOException e){throw new IllegalStateException(e);}}
}
