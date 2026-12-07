package com.rs.game.player.client;

import java.io.*;
import java.util.*;

/** Saved friends, ignores and private visibility; no messages or live presence are persisted. */
final class Native950SocialState {
    static final int TAG=15, CAPACITY=400, ON=0, FRIENDS=1, OFF=2;
    static final Native950SocialState EMPTY=new Native950SocialState(Collections.emptyList(),Collections.emptyList(),ON);
    static final Native950SocialState RECOVERED=new Native950SocialState(Collections.emptyList(),Collections.emptyList(),OFF,0,2);
    final List<String> friends, ignores;
    final int privacy, publicChat, trade;
    final int[] channelFilters; // Friends Chat, Clan, Guest Clan, Group. 0=On,1=Friends/Team,2=Off.

    Native950SocialState(Collection<String> friends,Collection<String> ignores,int privacy) {
        this(friends,ignores,privacy,0,0);
    }
    Native950SocialState(Collection<String> friends,Collection<String> ignores,int privacy,int publicChat,int trade) {this(friends,ignores,privacy,publicChat,trade,new int[4]);}
    Native950SocialState(Collection<String> friends,Collection<String> ignores,int privacy,int publicChat,int trade,int[] channels) {
        if(channels==null||channels.length!=4)throw new IllegalArgumentException("Channel filters");for(int value:channels)if(value<0||value>2)throw new IllegalArgumentException("Channel filter");channelFilters=channels.clone();
        if(publicChat<0||publicChat>3||trade<0||trade>2)throw new IllegalArgumentException("Invalid chat filter");
        this.publicChat=publicChat;this.trade=trade;
        if(privacy<ON||privacy>OFF)throw new IllegalArgumentException("Invalid private visibility");
        this.friends=names(friends);this.ignores=names(ignores);this.privacy=privacy;
        for(String name:this.friends)if(this.ignores.contains(name))throw new IllegalArgumentException("Friend is ignored");
    }
    private static List<String> names(Collection<String> names) {
        if(names==null||names.size()>CAPACITY)throw new IllegalArgumentException("Social list exceeds capacity");
        LinkedHashSet<String> values=new LinkedHashSet<>();
        for(String name:names) {
            if(name==null||!name.equals(Native950Save.canonicalUsername(name))||!values.add(name))
                throw new IllegalArgumentException("Invalid or duplicate social name");
        }
        return Collections.unmodifiableList(new ArrayList<>(values));
    }
    static String canonical(String name) {
        try{return Native950Save.canonicalUsername(name);}catch(IllegalArgumentException|NullPointerException invalid){return null;}
    }
    Native950SocialState change(boolean friend,boolean add,String name) {
        List<String> changed=new ArrayList<>(friend?friends:ignores);
        if(add)changed.add(name);else changed.remove(name);
        return new Native950SocialState(friend?changed:friends,friend?ignores:changed,privacy,publicChat,trade,channelFilters);
    }
    Native950SocialState privacy(int value){return new Native950SocialState(friends,ignores,value,publicChat,trade,channelFilters);}
    Native950SocialState filters(int publicValue,int privateValue,int tradeValue){return new Native950SocialState(friends,ignores,privateValue,publicValue,tradeValue,channelFilters);}
    Native950SocialState withoutSelf(String self) {
        if(!friends.contains(self)&&!ignores.contains(self))return this;
        List<String> f=new ArrayList<>(friends),i=new ArrayList<>(ignores);f.remove(self);i.remove(self);
        return new Native950SocialState(f,i,privacy,publicChat,trade,channelFilters);
    }
    Native950SocialState channelFilter(int channel,int value){int[] f=channelFilters.clone();f[channel]=value;if((channel==1||channel==2)&&value!=2&&f[channel==1?2:1]!=2)f[channel==1?2:1]=value;return new Native950SocialState(friends,ignores,privacy,publicChat,trade,f);}
    byte[] encode() {
        boolean extended=false;for(int value:channelFilters)extended|=value!=0;
        if(friends.isEmpty()&&ignores.isEmpty()&&privacy==ON&&publicChat==0&&trade==0&&!extended)return null;
        try {
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);
            out.writeByte(extended?2:1);out.writeByte(privacy);out.writeByte(publicChat);out.writeByte(trade);writeNames(out,friends);writeNames(out,ignores);if(extended)for(int value:channelFilters)out.writeByte(value);return bytes.toByteArray();
        }catch(IOException impossible){throw new AssertionError(impossible);}
    }
    private static void writeNames(DataOutputStream out,List<String> names)throws IOException {
        out.writeShort(names.size());for(String name:names)out.writeUTF(name);
    }
    static Native950SocialState decode(byte[] bytes) {
        if(bytes==null)return EMPTY;
        // This optional non-economic field cannot prevent an otherwise valid character login.
        // A malformed list recovers with private visibility OFF, never exposing presence/PMs.
        if(bytes.length<8||bytes.length>11212)return RECOVERED;
        try {
            DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes));
            int version=in.readUnsignedByte();if(version!=1&&version!=2)return RECOVERED;
            int privacy=in.readUnsignedByte(),publicChat=in.readUnsignedByte(),trade=in.readUnsignedByte();List<String> friends=readNames(in),ignores=readNames(in);
            int[] channels=new int[4];if(version==2)for(int i=0;i<4;i++)channels[i]=in.readUnsignedByte();
            if(in.available()!=0)return RECOVERED;
            return new Native950SocialState(friends,ignores,privacy,publicChat,trade,channels);
        }catch(IOException|IllegalArgumentException invalid){return RECOVERED;}
    }
    private static List<String> readNames(DataInputStream in)throws IOException {
        int count=in.readUnsignedShort();if(count>CAPACITY)throw new IOException("Social count exceeds capacity");
        List<String> names=new ArrayList<>(count);for(int n=0;n<count;n++)names.add(in.readUTF());return names;
    }
}
