package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.*;
import io.netty.channel.Channel;
import java.io.*;
import java.util.*;
import java.security.MessageDigest;
/** Authored137 filter controls and950 CS28531/8532/8533/10486 per-window varbit bindings. */
final class Native950ChannelFilters {
 static final int[] COMPONENTS={228,233,238,248};
 private static final int[][][] BITS={{{18802,18810},{18817,18825},{18832,18840},{18847,18855},{18862,18870},{20818,20826},{24568,24576},{56255,56263}},{{18803,18811},{18818,18826},{18833,18841},{18848,18856},{18863,18871},{20819,20827},{24569,24577},{56256,56264}},{{18804,18811},{18819,18826},{18834,18841},{18849,18856},{18864,18871},{20820,20827},{24570,24577},{56257,56264}},{{24578,24586},{24579,24587},{24580,24588},{24581,24589},{24582,24590},{24583,24591},{24585,24592},{56265,56266}}};
 private static Object verified;
 static int index(int component){for(int i=0;i<4;i++)if(COMPONENTS[i]==component)return i;return -1;}
 static boolean matches(Native950Actions.InterfaceAction a){return a.interfaceId()==137&&index(a.componentId())>=0&&a.option()>=2&&a.option()<=4;}
 static boolean valid(Player p,Native950Actions.InterfaceAction a){return matches(a)&&a.slot()==-1&&a.itemId()==-1&&p.getInterfaceManager().getInterfaceParentId(137)==((1477<<16)|421);}
 static void publish(Player p,Channel channel,Native950SocialState state){verify();for(int i=0;i<4;i++){int mode=state.channelFilters[i];for(int[] pair:BITS[i]){bit(p,channel,pair[0],mode==2?0:1);bit(p,channel,pair[1],(i==1||i==2)?(state.channelFilters[1]==1||state.channelFilters[2]==1?1:0):(mode==1?1:0));}channel.write(Native950Packets.interfaceText(137,COMPONENTS[i]+4,mode==0?"On":mode==2?"Off":i==3?"Team":"Friends"));}channel.write(Native950Packets.varc(4505,state.channelFilters[3]));channel.write(Native950Packets.varc(4506,state.channelFilters[3]==1?1:0));}
 private static void bit(Player p,Channel c,int id,int v){p.getVarsManager().setVarBit(id,v);c.write(Native950Packets.varbitSmall(id,v));}
 static synchronized void verify(){if(Cache.STORE!=null&&Cache.STORE==verified)return;if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Channel filters require current950cache");Properties pins=new Properties();try(InputStream in=Native950ChannelFilters.class.getResourceAsStream("/native950/channel-filters-950.properties")){if(in==null)throw new IllegalStateException("Missing channel-filter bindings");pins.load(in);if(pins.size()!=65)throw new IllegalStateException("Incomplete channel-filter bindings");for(String key:pins.stringPropertyNames()){String[] p=key.split("\\.");byte[] b=Cache.STORE.getIndexes()[Integer.parseInt(p[0])].getFile(Integer.parseInt(p[1]),Integer.parseInt(p[2]));if(b==null)throw new IllegalStateException("Missing filter cache file "+key);StringBuilder h=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(b))h.append(String.format("%02x",v&255));NativeCacheVerification.requireBinding("Channel filters",key,pins.getProperty(key),h.toString());}verified=Cache.STORE;}catch(IOException|java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
}
