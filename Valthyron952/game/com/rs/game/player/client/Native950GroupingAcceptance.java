package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.*;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.*;
import java.nio.file.Paths;
import java.util.*;
/** Native-derived payload parsing, decoded950 UI inputs and two isolated sessions; no live saves. */
public final class Native950GroupingAcceptance {
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));Native950Grouping.verify();
  EmbeddedChannel a=new EmbeddedChannel(),b=new EmbeddedChannel();try{
   Player p=Player.createNative950("groupone",new WorldTile(3217,3258,0),a),q=Player.createNative950("grouptwo",new WorldTile(3218,3258,0),b);p.setActive(true);q.setActive(true);
   Native950Social social=new Native950Social(Thread.currentThread());social.join(new Endpoint(p));social.join(new Endpoint(q));
   Native950Grouping.bootstrap(p,a,()->{});Native950Grouping.bootstrap(q,b,()->{});take(a);take(b);
   require(p.getInterfaceManager().getInterfaceParentId(1528)==((1477<<16)|524),"Wrong native group HUD slot");
   p.getInterfaceManager().registerNativeOpen(1524,1448,3);Native950Grouping.opened(p,4,4);
   click(p,1524,11,5,1,-1);click(p,1524,21,-1,1,-1);require(p.getVarsManager().getValue(4696)==5,"Catalogue actor mapping");
   click(p,1528,74,-1,1,-1);List<Native950Packets.Packet> first=take(a);Roster solo=last(first);require(solo!=null&&solo.names.equals(Arrays.asList("groupone"))&&solo.activity==4,"Create must publish actual solo roster/activity");
   click(p,1528,39,-1,1,-1);require(p.getInterfaceManager().getInterfaceParentId(1469)==((1418<<16)|2),"Invite input not opened");
   Native950Grouping.handle(p,(Native950Actions.StringDialogueAction)Native950Actions.decode(17,"grouptwo\0".getBytes("windows-1252")));take(a);take(b);
   click(q,1528,74,-1,1,-1);Roster joined=last(take(a));take(b);require(joined!=null&&joined.names.size()==2&&joined.names.contains("grouptwo"),"Accepted invitation did not join exact party");
   Native950Grouping.tick(p);Native950Grouping.tick(q);take(a);take(b);Native950Grouping.tick(p);Native950Grouping.tick(q);require(take(a).isEmpty()&&take(b).isEmpty(),"Unchanged HP must not send group updates");
   p.setHitpoints(50);Native950Grouping.tick(p);List<Native950Packets.Packet> damaged=take(a);List<Native950Packets.Packet> remote=take(b);require(health(damaged,0,500,p.getMaxHitpoints()*10)&&health(remote,0,500,p.getMaxHitpoints()*10),"Group HP did not follow actual damage in both views");require(last(damaged)==null&&last(remote)==null,"HP changes unnecessarily replace full roster");
   click(q,1528,31,-1,1,-1);List<Native950Packets.Packet> refreshed=take(a);Roster ready=last(refreshed);take(b);require(ready.state.get(1)==1,"Ready did not update native roster");require(health(refreshed,0,500,p.getMaxHitpoints()*10),"Full roster replacement lost live HP variables");
   Native950Grouping.send(p,"Hello group",false,(recipient,sender)->true);take(a);List<Native950Packets.Packet> received=take(b);require(count(received,22)==1,"Group chat not routed");
   p.setPermMuted(true);Native950Grouping.send(p,"Muted",false,(recipient,sender)->true);take(a);require(count(take(b),22)==0,"Muted sender leaked chat");p.setPermMuted(false);
   click(p,1528,67,-1,1,-1);take(a);Roster promoted=last(take(b));require(promoted!=null&&promoted.names.size()==1&&promoted.rank.get(0)==4,"Leader leave did not promote remaining member");
   q.setHitpoints(40);Native950Grouping.tick(q);require(health(take(b),0,400,q.getMaxHitpoints()*10),"Membership compaction used a stale HP ordinal");require(take(a).isEmpty(),"Former member still received group health");
   Native950Grouping.close(q);require(last(take(b))==null,"Logout must clear native group");Native950Grouping.close(p);
   memberManagement();
   System.out.println("Grouping PASS: native full-group210 parse, activity selection/details, two-session invite/accept, ready, groupchat, mute, leader transfer and logout; native member-menu confirmation, cancellation, role checks, stale selection and removal.");
  }finally{a.finishAndReleaseAll();b.finishAndReleaseAll();}
 }
 static void memberManagement()throws Exception{
  EmbeddedChannel a=new EmbeddedChannel(),b=new EmbeddedChannel();Player p=null,q=null;try{
   p=Player.createNative950("leader",new WorldTile(3217,3258,0),a);q=Player.createNative950("member",new WorldTile(3218,3258,0),b);p.setActive(true);q.setActive(true);
   final Player leader=p,member=q;p.setNative950Dialogues(new Native950Dialogues(p,a,()->Native950Grouping.cancelInput(leader)));q.setNative950Dialogues(new Native950Dialogues(q,b,()->Native950Grouping.cancelInput(member)));
   Native950Social social=new Native950Social(Thread.currentThread());social.join(new Endpoint(p));social.join(new Endpoint(q));Native950Grouping.bootstrap(p,a,()->{});Native950Grouping.bootstrap(q,b,()->{});take(a);take(b);
   click(p,1528,74,-1,1,-1);take(a);invite(p,"member");take(a);take(b);click(q,1528,74,-1,1,-1);take(a);take(b);
   click(q,1528,1,0,8,-1);require(!q.getNative950Dialogues().isOpen(),"Nonleader gained removal confirmation");
   click(p,1528,1,0,6,-1);click(p,1528,1,9,8,-1);click(p,1528,1,1,8,123);click(p,1528,3,1,8,-1);require(!p.getNative950Dialogues().isOpen(),"Self/malformed/drawing-child input opened management");take(a);take(b);
   click(p,1528,1,1,8,-1);require(p.getNative950Dialogues().isOpen(1188),"Native op8 did not open a named confirmation");require(text(take(a),"Remove Member from the group?"),"Removal confirmation failed to identify target");answer(p,13);require(last(take(a))==null&&last(take(b))==null,"Cancel unexpectedly changed roster");
   click(p,1528,1,1,6,-1);require(text(take(a),"Make Member group leader?"),"Leadership confirmation failed to identify target");answer(p,8);Roster transfer=last(take(a));take(b);require(transfer!=null&&transfer.rank.equals(Arrays.asList(0,4)),"Transfer must update exact existing members' ranks");
   click(p,1528,1,1,8,-1);require(!p.getNative950Dialogues().isOpen(),"Former leader retained management rights");take(a);
   click(q,1528,1,0,6,-1);answer(q,8);Roster returned=last(take(a));take(b);require(returned!=null&&returned.rank.equals(Arrays.asList(4,0)),"New leader cannot transfer back");
   click(p,1528,1,1,8,-1);take(a);click(q,1528,67,-1,1,-1);take(a);take(b);answer(p,8);List<Native950Packets.Packet> stale=take(a);require(text(stale,"The group has changed"),"Stale confirmation did not revalidate captured party membership");require(last(stale)==null,"Stale member row removed another player");
   click(q,1528,74,-1,1,-1);take(b);click(p,1528,67,-1,1,-1);take(a);invite(q,"leader");take(a);take(b);click(p,1528,74,-1,1,-1);take(a);take(b);
   click(q,1528,1,1,8,-1);answer(q,8);Roster removed=last(take(b));List<Native950Packets.Packet> expelled=take(a);require(removed!=null&&removed.names.equals(Arrays.asList("member"))&&removed.rank.get(0)==4,"Kick did not preserve exact leader");require(clear(expelled)&&text(expelled,"You were removed"),"Removed member was not notified/cleared");require(!q.getNative950Dialogues().consumeResponse(1188,8,-1),"Repeated confirmation was accepted");
  }finally{if(p!=null)Native950Grouping.close(p);if(q!=null)Native950Grouping.close(q);a.finishAndReleaseAll();b.finishAndReleaseAll();}
 }
 static void invite(Player p,String name)throws Exception{click(p,1528,39,-1,1,-1);require(p.getInterfaceManager().getInterfaceParentId(1469)==((1418<<16)|2),"Invitation input missing");Native950Grouping.handle(p,(Native950Actions.StringDialogueAction)Native950Actions.decode(17,(name+"\0").getBytes("windows-1252")));}
 static void answer(Player p,int child)throws Exception{
  io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(6);b.writeInt((1188<<16)|child);b.writeByte(255);b.writeByte(127);byte[] bytes=new byte[6];b.readBytes(bytes);b.release();Native950Actions.DialogueClickAction action=(Native950Actions.DialogueClickAction)Native950Actions.decode(101,bytes);
  Native950Dialogues d=p.getNative950Dialogues();require(d.consumeResponse(action.interfaceId(),action.componentId(),action.slot()),"Native dialogue response refused");p.getDialogueManager().continueDialogue(d.routedInterfaceId(),d.routedComponentId());
 }
 static boolean text(List<Native950Packets.Packet> packets,String text)throws Exception{for(Native950Packets.Packet p:packets)if(new String(p.payload(),"windows-1252").contains(text))return true;return false;}
 static boolean clear(List<Native950Packets.Packet> packets){for(Native950Packets.Packet p:packets)if(p.type()==Native950Protocol.ServerPacket.PLAYER_GROUP_FULL&&p.payload().length==0)return true;return false;}
 static final class Endpoint implements Native950Social.Endpoint {
  final Player p;Endpoint(Player p){this.p=p;}public Player player(){return p;}public boolean ready(){return p.isActive();}
  public void friends(List<Native950Social.Presence> rows){}public void ignores(List<Native950Social.Ignored> rows){}public void privacy(int n){}public void filters(int a,int b){}public void message(String s,long n,String t){}public void echo(String s,String t){}public void error(String s){}
 }
 static void click(Player p,int f,int c,int slot,int option,int item){int[] op={18,122,89,100,81,126,49,66,31,59};io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(9);int hash=(f<<16)|c;b.writeMedium(item);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);byte[] bytes=new byte[9];b.readBytes(bytes);b.release();require(Native950Grouping.handle(p,(Native950Actions.InterfaceAction)Native950Actions.decode(op[option-1],bytes)),"Unclaimed native input");}
 static List<Native950Packets.Packet> take(EmbeddedChannel c){c.flush();List<Native950Packets.Packet> out=new ArrayList<>();Object p;while((p=c.readOutbound())!=null){require(p instanceof Native950Packets.Packet,"Unexpected outbound");out.add((Native950Packets.Packet)p);}return out;}
 static final class Roster {int activity;final List<String> names=new ArrayList<>();final List<Integer> rank=new ArrayList<>(),state=new ArrayList<>();}
 static Roster last(List<Native950Packets.Packet> packets)throws Exception{Roster last=null;for(Native950Packets.Packet packet:packets)if(packet.type()==Native950Protocol.ServerPacket.PLAYER_GROUP_FULL){byte[] body=packet.payload();last=body.length==0?null:parse(body);}return last;}
 static Roster parse(byte[] bytes)throws Exception{
  DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes));require(in.readUnsignedByte()==1&&in.readUnsignedByte()==4,"Native version/name flags");in.readInt();require(in.readLong()>0,"Group identity");str(in);require(in.readUnsignedShort()==5,"Group cap");in.readInt();in.readLong();int n=in.readUnsignedShort();require(n>=1&&n<=5,"Member count");Roster r=new Roster();
  for(int i=0;i<n;i++){r.names.add(str(in));require(in.readUnsignedByte()==2,"Online member bit1/native0040");int skills=in.readUnsignedByte();require(skills<=29,"Skill count");for(int j=0;j<skills;j++)in.readInt();require(in.readUnsignedShort()==0,"Member variable count");require(in.readUnsignedShort()==1,"World");r.rank.add(in.readUnsignedByte());r.state.add(in.readUnsignedByte());require(in.readUnsignedByte()==0,"Local single team");}
  require(in.readUnsignedShort()==0&&in.readUnsignedShort()==1&&in.readUnsignedShort()==16,"Bans/group-variable framing");r.activity=in.readInt();require(in.available()==0,"Trailing group bytes");return r;
 }
 static boolean health(List<Native950Packets.Packet> packets,int slot,int current,int maximum)throws Exception{
  for(Native950Packets.Packet packet:packets)if(packet.type()==Native950Protocol.ServerPacket.PLAYER_GROUP_MEMBER_VARS){DataInputStream in=new DataInputStream(new ByteArrayInputStream(packet.payload()));int ordinal=in.readUnsignedShort();require(in.readUnsignedByte()==1,"Group HP map must reset atomically");require(in.readUnsignedShort()==13537,"Native current-HP variable");int hp=in.readInt();require(in.readUnsignedShort()==13538,"Native maximum-HP variable");int max=in.readInt();require(in.available()==0,"Trailing member-var data");if(ordinal==slot&&hp==current&&max==maximum)return true;}return false;
 }
 static int count(List<Native950Packets.Packet> packets,int type){int n=0;for(Native950Packets.Packet p:packets)if(p.type()==Native950Protocol.ServerPacket.MESSAGE_GAME&&(p.payload()[0]&255)==type)n++;return n;}
 static String str(DataInputStream in)throws Exception{ByteArrayOutputStream b=new ByteArrayOutputStream();int c;while((c=in.readUnsignedByte())!=0)b.write(c);return new String(b.toByteArray(),"windows-1252");}
 static void require(boolean v,String message){if(!v)throw new AssertionError(message);}
}
