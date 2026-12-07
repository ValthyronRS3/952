package com.rs.game.player.client;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.*;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.nio.file.*;
import java.io.*;
import org.junit.*;
import static org.junit.Assert.*;

public final class Native950ClansTest {
 @Before public void codec(){byte[] sizes=new byte[256];Arrays.fill(sizes,(byte)8);Native950Actions.installHuffman(sizes);}
 @After public void reset(){Native950Actions.resetHuffman();}
 @Test public void packetBodiesMatchIndependentNative950Readers(){
  List<Native950ClanPackets.Member> rows=Arrays.asList(new Native950ClanPackets.Member("Alice",126,1),new Native950ClanPackets.Member("Bob",-1,1));
  assertArrayEquals(hex("00 02 0000000000000001 0000000000000002 5465616d00 00 64 ff 0002 416c69636500 7e 0001 426f6200 ff 0001"),Native950ClanPackets.roster(0,1,2,"Team",true,rows).payload());
  assertArrayEquals(hex("ff 03 02 00000002 00000000 0001 01 5465616d00 01 ff 64 7f 00 416c69636500 7e 00000000 426f6200 0001 80000001 486900"),Native950ClanPackets.settings(-1,2,"Team",true,true,rows.subList(0,1),Arrays.asList("Bob"),"Hi").payload());
  assertArrayEquals(hex("ff 416c69636500 1234 56789a 00 02 6869"),Native950ClanPackets.message(-1,"Alice",0x123456789aL,"hi").payload());
  assertArrayEquals(hex("400001ff"),Native950ClanPackets.clearRoster(-1).frame(()->0));assertArrayEquals(hex("42000100"),Native950ClanPackets.clearSettings(0).frame(()->0));
  try{Native950ClanPackets.roster(1,1,1,"Team",true,rows);fail();}catch(IllegalArgumentException expected){}
 }
 @Test public void createInviteAcceptRankAndOwnerSuccessionUseActualMembership(){
  Native950Social s=new Native950Social(Thread.currentThread());try(Client a=new Client("alice");Client b=new Client("bob");Client outsider=new Client("charlie")){
   s.join(a);s.join(b);s.join(outsider);assertTrue(s.clans.create(a,"Our Team"));assertNull(s.clans.own(b));assertFalse(s.clans.create(b,"our team"));assertFalse(s.clans.accept(b));assertFalse(s.clans.invite(outsider,"bob"));
   assertTrue(s.clans.invite(a,"bob"));assertTrue(s.clans.pendingInvite(b));assertTrue(s.clans.accept(b));assertEquals(0,s.clans.own(b).rank("bob"));assertFalse(s.clans.rank(b,"alice",0));assertTrue(s.clans.rank(a,"bob",125));assertFalse(s.clans.rank(a,"bob",126));
   assertTrue(s.clans.leave(a));assertEquals("bob",s.clans.own(b).owner);assertEquals(126,s.clans.own(b).rank("bob"));assertNull(s.clans.own(a));assertTrue(s.clans.leave(b));assertNull(s.clans.own(b));s.leave(a);s.leave(b);s.leave(outsider);
  }
 }
 @Test public void nativeRosterAndSettingsNamesMatchAppearanceWithoutChangingAuthority()throws Exception{
  Native950Social s=new Native950Social(Thread.currentThread());try(Client a=new Client("lower_user");Client b=new Client("bob")){
   b.player.setDisplayName("MiXeD");s.join(a);s.join(b);assertTrue(s.clans.create(a,"Team"));assertTrue(s.clans.invite(a,"bob"));assertTrue(s.clans.accept(b));
   assertEquals(Arrays.asList("lower_user","MiXeD"),wireNames(a,64));assertEquals(Arrays.asList("lower_user","MiXeD"),wireNames(a,66));
   assertTrue(s.clans.own(b).members.containsKey("bob"));assertFalse(s.clans.own(b).members.containsKey("MiXeD"));assertTrue(s.clans.rank(a,"bob",100));
   s.leave(b);assertEquals(Arrays.asList("lower_user","bob"),wireNames(a,66));s.leave(a);
  }
 }
 private static List<String> wireNames(Client client,int opcode)throws IOException{
  Native950Packets.Packet packet=null;for(Native950Packets.Packet p:client.packets)if((p.frame(()->0)[0]&255)==opcode&&p.payload().length>1&&p.payload()[0]==0)packet=p;
  assertNotNull(packet);DataInputStream in=new DataInputStream(new ByteArrayInputStream(packet.payload()));in.readByte();int count;
  if(opcode==64){assertEquals(2,in.readUnsignedByte());in.readLong();in.readLong();zeroText(in);in.skipBytes(3);count=in.readUnsignedShort();}
  else{assertEquals(3,in.readUnsignedByte());assertEquals(2,in.readUnsignedByte());in.readInt();in.readInt();count=in.readUnsignedShort();in.readUnsignedByte();zeroText(in);in.skipBytes(5);}
  List<String> names=new ArrayList<>();for(int n=0;n<count;n++){names.add(zeroText(in));in.readByte();if(opcode==64)in.readUnsignedShort();else in.readInt();}return names;
 }
 private static String zeroText(DataInputStream in)throws IOException{ByteArrayOutputStream bytes=new ByteArrayOutputStream();for(int b;(b=in.readUnsignedByte())!=0;)bytes.write(b);return new String(bytes.toByteArray(),"windows-1252");}
 @Test public void nativeOwnAndGuestMessagesRespectMembershipMuteRateAndIgnore(){
  AtomicLong now=new AtomicLong(1000);Native950Social s=new Native950Social(Thread.currentThread(),now::get);try(Client a=new Client("alice");Client b=new Client("bob");Client c=new Client("charlie")){
   s.join(a);s.join(b);s.join(c);s.clans.create(a,"Team");assertTrue(s.clans.joinGuest(b,"Team"));assertFalse(s.clans.send(c,false,"unjoined"));assertTrue(s.clans.send(a,false,"hi"));assertEquals(1,a.count(22));assertEquals(1,b.count(22));assertEquals(0,c.count(22));assertEquals(0,a.last(22).payload()[0]);assertEquals(-1,b.last(22).payload()[0]);
   assertFalse(s.clans.send(a,false,"flood"));now.addAndGet(600);s.change(b,false,true,"alice",true);assertTrue(s.clans.send(a,false,"ignore me"));assertEquals(1,b.count(22));a.player.setPermMuted(true);now.addAndGet(600);assertFalse(s.clans.send(a,false,"muted"));a.player.setPermMuted(false);
   assertTrue(s.clans.configure(a,true,false,"Real local clan"));assertFalse(s.clans.send(b,true,"guest blocked"));assertTrue(s.clans.configure(a,false,false,""));assertNull(s.clans.guest(b));assertFalse(s.clans.joinGuest(b,"Team"));s.leave(a);s.leave(b);s.leave(c);
  }
 }
 @Test public void exactSessionInviteExpiresAndCannotBeReusedAfterReplacement(){
  AtomicLong now=new AtomicLong(1);Native950Social s=new Native950Social(Thread.currentThread(),now::get);try(Client a=new Client("alice");Client b=new Client("bob");Client b2=new Client("bob")){
   s.join(a);s.join(b);s.clans.create(a,"Team");s.clans.invite(a,"bob");now.addAndGet(300001);assertFalse(s.clans.accept(b));s.clans.invite(a,"bob");s.leave(b);s.join(b2);assertFalse(s.clans.accept(b2));assertFalse(s.clans.accept(b));assertFalse(s.clans.create(b,"Old session"));s.leave(a);s.leave(b2);
  }
 }
 @Test public void temporaryGuestKicksAndPermanentMemberBansEnforceRanks(){
  AtomicLong now=new AtomicLong(1);Native950Social s=new Native950Social(Thread.currentThread(),now::get);try(Client a=new Client("alice");Client b=new Client("bob")){
   s.join(a);s.join(b);s.clans.create(a,"Team");s.clans.joinGuest(b,"Team");assertFalse(s.clans.kickGuest(b,"alice"));assertTrue(s.clans.kickGuest(a,"bob"));assertNull(s.clans.guest(b));assertFalse(s.clans.joinGuest(b,"Team"));now.addAndGet(3600000);assertTrue(s.clans.joinGuest(b,"Team"));s.clans.invite(a,"bob");s.clans.accept(b);assertNull(s.clans.guest(b));assertFalse(s.clans.ban(b,"alice",true));assertTrue(s.clans.ban(a,"bob",true));assertNull(s.clans.own(b));assertFalse(s.clans.joinGuest(b,"Team"));assertTrue(s.clans.ban(a,"bob",false));assertTrue(s.clans.joinGuest(b,"Team"));s.leave(a);s.leave(b);
  }
 }
 @Test public void durableClansSurviveRestartWithoutTrustingCharacterPreferenceMembership()throws Exception{
  Path dir=Files.createTempDirectory("n950-clans-test-");Native950Social s=new Native950Social(Thread.currentThread(),System::currentTimeMillis,new Native950ClansStore(dir));
  try(Client a=new Client("alice");Client b=new Client("bob")){
   s.join(a);s.join(b);assertTrue(s.clans.create(a,"Saved Team"));s.clans.invite(a,"bob");s.clans.accept(b);s.clans.rank(a,"bob",100);s.clans.configure(a,true,false,"Saved motto");assertTrue(Files.exists(dir.resolve("clans950.dat.bak")));s.leave(a);s.leave(b);
   Native950Social restored=new Native950Social(Thread.currentThread(),System::currentTimeMillis,new Native950ClansStore(dir));restored.join(a);restored.join(b);assertEquals("Saved Team",restored.clans.own(a).title);assertEquals(100,restored.clans.own(b).rank("bob"));assertEquals("Saved motto",restored.clans.own(b).motto);assertFalse(restored.clans.own(b).guestTalk);restored.leave(a);restored.leave(b);
  }finally{deleteOwn(dir);}
 }
 @Test public void checksumAndConcurrentFileChangeNeverOverwriteExistingProgress()throws Exception{
  Path dir=Files.createTempDirectory("n950-clans-test-");try{
   Native950ClansStore store=new Native950ClansStore(dir);store.load();Map<String,Integer> m=new LinkedHashMap<>();m.put("alice",126);Native950ClansStore.Clan c=new Native950ClansStore.Clan(1,1,"Team","alice",m,Collections.emptySet(),true,true,"");Map<Long,Native950ClansStore.Clan> clans=new LinkedHashMap<>();clans.put(1L,c);Native950ClansStore.State state=new Native950ClansStore.State(2,clans);store.save(state);
   byte[] valid=Files.readAllBytes(dir.resolve("clans950.dat"));byte[] changed=valid.clone();changed[30]^=1;Files.write(dir.resolve("clans950.dat"),changed);
   try{new Native950ClansStore(dir).load();fail();}catch(IOException expected){}try{store.save(state);fail();}catch(IOException expected){}assertArrayEquals(changed,Files.readAllBytes(dir.resolve("clans950.dat")));
   Native950Social broken=new Native950Social(Thread.currentThread(),System::currentTimeMillis,new Native950ClansStore(dir));try(Client p=new Client("alice")){broken.join(p);assertFalse(broken.clans.create(p,"Overwrite"));assertArrayEquals(changed,Files.readAllBytes(dir.resolve("clans950.dat")));broken.leave(p);}
  }finally{deleteOwn(dir);}
 }
 @Test public void absentEnvironmentIsMemoryOnlyForLegacyTestBootstrapButRelativePathsReject()throws Exception{assertTrue(Native950ClansStore.configured((String)null).load().clans.isEmpty());assertTrue(Native950ClansStore.configured(" ").load().clans.isEmpty());try{Native950ClansStore.configured("players");fail();}catch(IllegalArgumentException expected){}}
 @Test public void invalidDuplicateAndOverlongClanStateFailsBeforeAnyWrite()throws Exception{
  Map<String,Integer> m=new LinkedHashMap<>();m.put("alice",126);Native950ClansStore.Clan c=new Native950ClansStore.Clan(1,1,"Team","alice",m,Collections.emptySet(),true,true,"");
  Map<Long,Native950ClansStore.Clan> all=new LinkedHashMap<>();all.put(1L,c);all.put(2L,new Native950ClansStore.Clan(2,1,"Other","alice",m,Collections.emptySet(),true,true,""));try{new Native950ClansStore.State(3,all);fail();}catch(IllegalArgumentException expected){}
  assertFalse(Native950ClansStore.validMotto("<img=1>"));assertFalse(Native950ClansStore.validMotto("a\nb"));assertFalse(Native950ClansStore.validMotto("\ud83d\ude00"));assertTrue(Native950ClansStore.validMotto(String.join("",Collections.nCopies(80,"x"))));
  for(byte[] pref:new byte[][]{new byte[0],new byte[]{1},new byte[11],hex("010000000000000000ff")}){Native950Clans.Preference d=Native950Clans.decodePreference(pref);assertTrue(d.guest>=0);}
 }
 private static void deleteOwn(Path dir)throws IOException{try(java.util.stream.Stream<Path> paths=Files.walk(dir)){for(Path p:(Iterable<Path>)paths.sorted(Comparator.reverseOrder())::iterator)Files.deleteIfExists(p);}}
 private static byte[] hex(String s){s=s.replace(" ","");byte[] b=new byte[s.length()/2];for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(s.substring(i*2,i*2+2),16);return b;}
 static final class Client implements Native950Social.Endpoint,AutoCloseable {
  final Player player;final EmbeddedChannel channel=new EmbeddedChannel();final List<Native950Packets.Packet> packets=new ArrayList<>();final List<String> errors=new ArrayList<>();
  Client(String n){player=Player.createNative950(n,new com.rs.game.WorldTile(3217,3258,0),channel);player.setActive(true);}
  int count(int op){int n=0;for(Native950Packets.Packet p:packets)if((p.frame(()->0)[0]&255)==op)n++;return n;}Native950Packets.Packet last(int op){for(int i=packets.size()-1;i>=0;i--)if((packets.get(i).frame(()->0)[0]&255)==op)return packets.get(i);return null;}
  public Player player(){return player;}public boolean ready(){return channel.isActive();}public void friends(List<Native950Social.Presence> p){}public void ignores(List<Native950Social.Ignored> p){}public void privacy(int n){}public void filters(int p,int t){}public void message(String s,long i,String t){}public void echo(String r,String t){}public void error(String s){errors.add(s);}public void publicMessage(Native950Packets.Packet p){packets.add(p);}public void close(){channel.finishAndReleaseAll();}
 }
}
