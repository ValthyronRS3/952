package com.rs.game.player.client;
import java.io.*;
import java.util.*;
/** Bounded tag29/v2. v1 preferred-channel records remain readable. */
final class Native950FriendsChatSettings {
    String channel,title="";boolean enabled=true;int enter=-1,talk=-1,kick=7;
    final Map<String,Integer> ranks=new LinkedHashMap<>();
    Native950FriendsChatSettings copy(){Native950FriendsChatSettings s=new Native950FriendsChatSettings();s.channel=channel;s.title=title;s.enabled=enabled;s.enter=enter;s.talk=talk;s.kick=kick;s.ranks.putAll(ranks);return s;}
    String title(String owner){return title.isEmpty()?Native950FriendsChat.display(owner):title;}
    byte[] encode(){
        if(channel!=null&&!channel.equals(Native950SocialState.canonical(channel))||title.length()>12||!title.isEmpty()&&Native950SocialState.canonical(title)==null||enter<-1||enter>7||talk<-1||talk>7||kick<2||kick>7||ranks.size()>400)throw new IllegalArgumentException("Friends Chat settings");
        if(channel==null&&title.isEmpty()&&enabled&&enter==-1&&talk==-1&&kick==7&&ranks.isEmpty())return null;
        try{ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(b);out.writeByte(2);out.writeUTF(channel==null?"":channel);out.writeUTF(title);out.writeBoolean(enabled);out.writeByte(enter);out.writeByte(talk);out.writeByte(kick);out.writeShort(ranks.size());for(Map.Entry<String,Integer> r:ranks.entrySet()){if(!r.getKey().equals(Native950SocialState.canonical(r.getKey()))||r.getValue()<1||r.getValue()>6)throw new IllegalArgumentException("Rank");out.writeUTF(r.getKey());out.writeByte(r.getValue());}out.close();return b.toByteArray();}catch(IOException impossible){throw new AssertionError(impossible);}
    }
    static Native950FriendsChatSettings decode(byte[] b){
        Native950FriendsChatSettings s=new Native950FriendsChatSettings();if(b==null)return s;
        try{if(b.length>6500||b.length<2)return s;if(b[0]==1){String old=new String(b,1,b.length-1,java.nio.charset.StandardCharsets.US_ASCII);if(b.length<=13&&old.equals(Native950SocialState.canonical(old)))s.channel=old;return s;}
            DataInputStream in=new DataInputStream(new ByteArrayInputStream(b));if(in.readUnsignedByte()!=2)return s;
            s.channel=in.readUTF();if(s.channel.isEmpty())s.channel=null;s.title=in.readUTF();s.enabled=in.readBoolean();s.enter=in.readByte();s.talk=in.readByte();s.kick=in.readByte();int count=in.readUnsignedShort();if(count>400)throw new IOException();
            for(int i=0;i<count;i++)if(s.ranks.put(in.readUTF(),in.readUnsignedByte())!=null)throw new IOException();if(in.available()!=0)throw new IOException();s.encode();return s;
        }catch(IOException|IllegalArgumentException bad){return new Native950FriendsChatSettings();}
    }
}
