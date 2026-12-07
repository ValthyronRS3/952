package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;
/** Real encrypted navigation and outgoing empty-state frames; no retail network or saved accounts. */
public final class Native950CalendarAcceptance {
 private static int checks,clicks,frames;private static final Map<Integer,Integer> varps=new HashMap<>(),varcs=new HashMap<>();private static final List<Integer> scripts=new ArrayList<>();private static final Map<Integer,Boolean> hidden=new HashMap<>();private static final Map<Integer,String> texts=new HashMap<>();
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);System.out.println("PASS Calendar lifecycle: "+checks+" checks, "+clicks+" encrypted operations, "+frames+" decoded frames");}
 private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
  Native950CalendarUi.verify();f.drain();click(f,1431,0,3);click(f,1477,715,3);clear();Native950CalendarUi.opened(f.player,3,1);drain(f);
  check(parent(f,1284)==((1448<<16)|3),"Calendar uses native Adventures mount");
  int day=Native950CalendarUi.runeDay(java.time.LocalDate.now(java.time.ZoneOffset.UTC));
  check(varps.get(3079)==day&&varps.get(6601)==day,"Both native date domains are populated");
  check(varcs.get(7418)==Native950CalendarUi.weekStart(java.time.LocalDate.now(java.time.ZoneOffset.UTC)),"Explicit selected week is current UTC Monday");
  int[] events={7419,7454,7489,7524,7559,7594,7629,7664,7699,7734,7808,7843,7878,7913,7948,7983,8018,8053,8088,8123};
  for(int id:events)check(varcs.get(id)==-1,"Optional event identity is empty "+id);
  check(hide(1284,29),"Cached retail event cards are hidden");check(scripts.contains(18883)&&!scripts.contains(18867),"First batch does not recalculate from uncommitted date VARPs");
  clear();Native950CalendarUi.tick(f.player);Native950CalendarUi.tick(f.player);drain(f);check(scripts.isEmpty(),"No immediate post-load redraw");
  Native950CalendarUi.tick(f.player);drain(f);check(scripts.equals(java.util.Collections.singletonList(18867)),"Third tick runs native current-week initialization once");check(hide(1284,29),"Delayed native redraw retains local-only events");
  check(texts.get(hash(1284,34)).contains("No server events"),"Local calendar state is explicit");
  clear();int before=frames;for(int n=0;n<10;n++)Native950CalendarUi.tick(f.player);drain(f);check(frames==before,"Settled page does not reset user week navigation every tick");
  Native950CalendarUi.opened(f.player,3,1);drain(f);click(f,1477,715,7);clear();before=frames;for(int n=0;n<3;n++)Native950CalendarUi.tick(f.player);drain(f);check(frames==before,"Page replacement cancels pending Calendar refresh");
  Native950CalendarUi.opened(f.player,3,1);drain(f);check(frames==before,"Stale unmounted Calendar open sends nothing");
  click(f,1477,715,3);clear();Native950CalendarUi.opened(f.player,3,1);drain(f);check(varps.get(3079)==day,"Reopening reinitializes the current date");click(f,1477,718,1);clear();before=frames;for(int n=0;n<3;n++)Native950CalendarUi.tick(f.player);drain(f);check(frames==before&&parent(f,1284)==-1,"Close releases Calendar and suppresses stale refresh");
 }}
 private static int hash(int face,int child){return face<<16|child;}private static int parent(Native950ProductionUiAcceptance.Fixture f,int face){return f.player.getInterfaceManager().getInterfaceParentId(face);}private static boolean hide(int face,int child){Boolean v=hidden.get(hash(face,child));check(v!=null,"authored child received hide state "+face+":"+child);return v;}
 private static void clear(){hidden.clear();texts.clear();varps.clear();varcs.clear();scripts.clear();}private static void click(Native950ProductionUiAcceptance.Fixture f,int face,int child,int slot){f.nativeButton(face,child,slot,-1);drain(f);clicks++;}
 private static void drain(Native950ProductionUiAcceptance.Fixture f){f.channel.flush();f.channel.runPendingTasks();Object raw;while((raw=f.channel.readOutbound())!=null)try{ByteBuf b=(ByteBuf)raw;while(b.isReadable()){int opcode=(b.readUnsignedByte()-f.cipher.getAsInt())&255;if(opcode>=128)opcode=((opcode-128)<<8)|((b.readUnsignedByte()-f.cipher.getAsInt())&255);ServerPacket kind=null;for(ServerPacket candidate:ServerPacket.values())if(candidate.opcode()==opcode)kind=candidate;if(kind==null)throw new AssertionError("Unknown opcode "+opcode);int n=kind.size();if(n==-1)n=b.readUnsignedByte();else if(n==-2)n=b.readUnsignedShort();if(n<0||n>b.readableBytes())throw new AssertionError("Truncated frame");int end=b.readerIndex()+n;if(kind==ServerPacket.VARP_LARGE){int id=((b.readUnsignedByte()-128)&255)|(b.readUnsignedByte()<<8);int a=b.readUnsignedByte(),c=b.readUnsignedByte(),d=b.readUnsignedByte(),e=b.readUnsignedByte();varps.put(id,(d<<24)|(e<<16)|(a<<8)|c);}else if(kind==ServerPacket.CLIENT_SETVARC_SMALL){int id=b.readUnsignedShortLE();varcs.put(id,(int)(byte)(128-b.readUnsignedByte()));}else if(kind==ServerPacket.CLIENT_SETVARC_LARGE){int id=(b.readUnsignedByte()<<8)|((b.readUnsignedByte()-128)&255);int a=b.readUnsignedByte(),c=b.readUnsignedByte(),d=b.readUnsignedByte(),e=b.readUnsignedByte();varcs.put(id,(c<<24)|(a<<16)|(e<<8)|d);}else if(kind==ServerPacket.RUNCLIENTSCRIPT){scripts.add(b.getInt(end-4));}else if(kind==ServerPacket.IF_SETHIDE){int a=b.readUnsignedByte(),c=b.readUnsignedByte(),d=b.readUnsignedByte(),e=b.readUnsignedByte();hidden.put((d<<24)|(e<<16)|(a<<8)|c,b.readUnsignedByte()!=0);}else if(kind==ServerPacket.IF_SETTEXT){int key=b.readInt();byte[] text=new byte[n-5];b.readBytes(text);if(b.readUnsignedByte()!=0)throw new AssertionError("Unterminated UI text");texts.put(key,new String(text,StandardCharsets.ISO_8859_1));}b.readerIndex(end);f.output.add(kind);frames++;}}finally{ReferenceCountUtil.release(raw);}f.channel.checkException();}
 private static void check(boolean condition,String why){checks++;if(!condition)throw new AssertionError(why);}
}
