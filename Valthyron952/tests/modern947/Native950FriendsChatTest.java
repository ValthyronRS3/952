package com.rs.game.player.client;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.*;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.*;
import static org.junit.Assert.*;

public final class Native950FriendsChatTest {
    @Before public void codec(){byte[] sizes=new byte[256];Arrays.fill(sizes,(byte)8);Native950Actions.installHuffman(sizes);}
    @After public void reset(){Native950Actions.resetHuffman();}
    @Test public void rosterAndMessageMatchIndependentNativeReaderFields(){
        Native950Packets.Packet p=Native950FriendsChatPackets.roster("Alice","Alice",Arrays.asList(new Native950FriendsChatPackets.Member("Alice",1,7),new Native950FriendsChatPackets.Member("Bob",1,-1)));
        assertArrayEquals(hex("1d0000"),Native950FriendsChatPackets.leave().frame(()->0));
        byte[] expected=hex("416c69636500 00 416c69636500 07 03 416c69636500 00 0001 07 576f726c64203100 426f6200 00 0001 ff 576f726c64203100");
        assertArrayEquals(expected,p.payload());assertEquals(29,p.frame(()->0)[0]);
        assertArrayEquals(hex("00 426f6200 416c69636500 1234 56789a 00 02 6869"),Native950FriendsChatPackets.message("Bob","Alice",0x123456789aL,"hi").payload());
        try{Native950FriendsChatPackets.message("Bob","Alice",1,String.join("",Collections.nCopies(256,"x")));fail();}catch(IllegalArgumentException expectedFailure){}
    }
    @Test public void nativeRosterKeepsExactAppearanceNameForSelfRank()throws Exception{
        Native950Social hub=new Native950Social(Thread.currentThread());
        try(Client a=new Client("lower_user");Client b=new Client("bob")){
            b.player.setDisplayName("MiXeD");hub.join(a);hub.join(b);hub.friendsChat.request(a,"lower_user");hub.friendsChat.request(b,"lower_user");
            Native950Packets.Packet roster=null;for(Native950Packets.Packet packet:a.packets)if((packet.frame(()->0)[0]&255)==29&&packet.payload().length>0)roster=packet;
            assertNotNull(roster);java.io.DataInputStream in=new java.io.DataInputStream(new java.io.ByteArrayInputStream(roster.payload()));
            assertEquals("lower_user",nul(in));assertEquals(0,in.readUnsignedByte());nul(in);in.readByte();assertEquals(3,in.readUnsignedByte());
            Map<String,Integer> ranks=new HashMap<>();for(int n=0;n<2;n++){String member=nul(in);assertEquals(0,in.readUnsignedByte());assertEquals(1,in.readUnsignedShort());ranks.put(member,(int)in.readByte());assertEquals("World 1",nul(in));}
            assertEquals(0,in.available());assertEquals(Integer.valueOf(7),ranks.get("lower_user"));assertEquals(Integer.valueOf(-1),ranks.get("MiXeD"));
            assertTrue(hub.friendsChat.canKick(a));assertFalse(hub.friendsChat.canKick(b));assertEquals("lower user",hub.friendsChat.channel(b));hub.leave(b);hub.leave(a);
        }
    }
    private static String nul(java.io.DataInputStream in)throws Exception{StringBuilder value=new StringBuilder();int ch;while((ch=in.readUnsignedByte())!=0)value.append((char)ch);return value.toString();}
    @Test public void nativeJoinDecoderAcceptsOnlyCompleteNulAndNeverOtherMutation(){
        Native950SocialActions.Mutation m=(Native950SocialActions.Mutation)Native950SocialActions.decode(74,hex("416c69636500"));
        assertEquals(Native950SocialActions.Kind.JOIN_FRIENDS_CHAT,m.kind());assertEquals("Alice",m.name());
        assertEquals("",((Native950SocialActions.Mutation)Native950SocialActions.decode(74,new byte[]{0})).name());
        for(byte[] bad:new byte[][]{new byte[0],hex("416c696365"),hex("41004200")})assertNull(Native950SocialActions.decode(74,bad));
    }
    @Test public void realMembersExchangeChannelOnlyMessagesWithMuteIgnoreAndRatePolicies(){
        AtomicLong time=new AtomicLong(1000);Native950Social hub=new Native950Social(Thread.currentThread(),time::get);
        try(Client a=new Client("alice");Client b=new Client("bob");Client c=new Client("charlie")){
            hub.join(a);hub.join(b);hub.join(c);assertTrue(hub.friendsChat.request(a,"alice"));assertTrue(hub.friendsChat.request(b,"ALICE"));
            assertTrue(hub.send(a,"bob","private first"));assertTrue(hub.friendsChat.send(a,"hi"));assertNotEquals(b.lastPrivateId,b.lastChannelId());assertEquals(1,a.count(60));assertEquals(1,b.count(60));assertEquals(0,c.count(60));assertEquals(0,b.count(89));
            assertFalse(hub.friendsChat.send(a,"flood"));time.addAndGet(600);hub.change(b,false,true,"alice",true);
            assertTrue(hub.friendsChat.send(a,"ignored"));assertEquals(1,b.count(60));hub.change(b,false,false,"alice");time.addAndGet(600);
            a.player.setPermMuted(true);assertFalse(hub.friendsChat.send(a,"muted"));a.player.setPermMuted(false);
            assertTrue(hub.friendsChat.request(b,""));assertFalse(hub.friendsChat.send(b,"outside"));
            assertTrue(hub.friendsChat.send(a,"alone"));assertEquals(1,b.count(60));assertNull(Native950FeatureState.stored(b.player).get(29));
            hub.leave(a);hub.leave(b);hub.leave(c);
        }
    }
    @Test public void rememberedMembershipSurvivesSessionReplacementAndOwnerLogout(){
        Native950Social hub=new Native950Social(Thread.currentThread());
        try(Client a=new Client("alice");Client b=new Client("bob");Client other=new Client("bob")){
            hub.join(a);hub.join(b);assertTrue(hub.friendsChat.request(b,"alice"));byte[] saved=Native950FeatureState.stored(b.player).get(29);
            assertEquals("alice",Native950FriendsChat.decode(saved));hub.leave(a);assertTrue(hub.friendsChat.send(b,"owner offline"));
            hub.join(a);hub.leave(b);Native950FeatureState.put(other.player,29,saved);hub.join(other);assertEquals("alice",hub.friendsChat.channel(other));
            assertFalse(hub.friendsChat.request(b,"alice"));assertFalse(hub.friendsChat.send(b,"stale"));hub.leave(b);assertTrue(hub.friendsChat.joined(other));hub.leave(other);hub.leave(a);
        }
    }
    @Test public void unknownLocalChannelAndFullSavedEnvelopeLeaveMembershipUnchanged(){
        Native950Social hub=new Native950Social(Thread.currentThread());
        try(Client a=new Client("alice");Client b=new Client("bob")){
            hub.join(a);hub.join(b);assertFalse(hub.friendsChat.request(a,"unknown"));assertFalse(hub.friendsChat.joined(a));
            Native950FeatureCapacityTestSupport.fill(a.player,0);
            assertFalse(hub.friendsChat.request(a,"bob"));assertNull(Native950FeatureState.stored(a.player).get(29));assertFalse(hub.friendsChat.joined(a));
            hub.leave(a);hub.leave(b);
        }
    }
    @Test public void onlyOwnerCanKickAndBanSurvivesTargetRelogUntilOneHour(){
        AtomicLong now=new AtomicLong(1000);Native950Social hub=new Native950Social(Thread.currentThread(),now::get);
        try(Client a=new Client("alice");Client b=new Client("bob")){
            hub.join(a);hub.join(b);hub.friendsChat.request(a,"alice");hub.friendsChat.request(b,"alice");
            assertFalse(hub.friendsChat.kick(b,"alice"));assertFalse(hub.friendsChat.kick(a,"alice"));assertTrue(hub.friendsChat.kick(a,"bob"));
            assertFalse(hub.friendsChat.joined(b));assertFalse(hub.friendsChat.request(b,"alice"));assertNull(Native950FeatureState.stored(b.player).get(29));
            hub.leave(b);hub.join(b);assertFalse(hub.friendsChat.request(b,"alice"));now.addAndGet(3600000L);assertTrue(hub.friendsChat.request(b,"alice"));hub.leave(b);hub.leave(a);
        }
    }
    @Test public void nativeRankDecoderUsesNameThenPlainUnsignedRank(){
        Native950SocialActions.Rank r=(Native950SocialActions.Rank)Native950SocialActions.decode(105,hex("426f6200 06"));assertEquals("Bob",r.name());assertEquals(6,r.rank());
        assertNull(Native950SocialActions.decode(105,hex("426f6200")));assertNull(Native950SocialActions.decode(105,hex("426f62000006")));
    }
    @Test public void prefixPermissionsRanksAndDisableAreAuthoritativeAndPersisted(){
        Native950Social hub=new Native950Social(Thread.currentThread());
        try(Client a=new Client("alice");Client b=new Client("bob");Client c=new Client("charlie")){
            hub.join(a);hub.join(b);hub.join(c);hub.friendsChat.request(a,"alice");hub.friendsChat.request(b,"alice");
            assertFalse(hub.friendsChat.setRank(a,"bob",6));hub.change(a,true,true,"bob");assertTrue(hub.friendsChat.setRank(a,"bob",6));
            assertTrue(hub.friendsChat.configure(a,9,1,"Our team"));assertTrue(hub.friendsChat.configure(a,11,3,null));assertFalse(hub.friendsChat.request(c,"alice"));
            assertTrue(hub.friendsChat.configure(a,13,9,null));assertFalse(hub.friendsChat.send(b,"blocked by speak threshold"));assertTrue(hub.friendsChat.configure(a,13,3,null));assertTrue(hub.friendsChat.send(b,"allowed"));
            assertTrue(hub.friendsChat.configure(a,15,8,null));assertTrue(hub.friendsChat.canKick(b));assertFalse(hub.friendsChat.kick(b,"alice"));
            Native950FriendsChatSettings saved=Native950FriendsChatSettings.decode(Native950FeatureState.stored(a.player).get(29));assertEquals("Our team",saved.title);assertEquals(6,(int)saved.ranks.get("bob"));assertEquals(1,saved.enter);
            hub.leave(a);hub.join(a);assertEquals("Our team",hub.friendsChat.settings(a).title);assertTrue(hub.friendsChat.canKick(b));
            hub.change(a,true,false,"bob");assertFalse(hub.friendsChat.joined(b));assertFalse(hub.friendsChat.settings(a).ranks.containsKey("bob"));
            assertTrue(hub.friendsChat.configure(a,9,2,null));assertFalse(hub.friendsChat.joined(a));assertFalse(hub.friendsChat.request(a,"alice"));
            assertTrue(hub.friendsChat.configure(a,9,1,"Reopened"));assertTrue(hub.friendsChat.request(a,"alice"));hub.leave(a);hub.leave(b);hub.leave(c);
        }
    }
    @Test public void versionOnePreferencesMigrateAndMaximumRanksAreBounded(){
        Native950FriendsChatSettings s=Native950FriendsChatSettings.decode(hex("01 616c696365"));assertEquals("alice",s.channel);assertTrue(s.enabled);assertEquals(7,s.kick);
        s.title="Test";for(int i=0;i<400;i++)s.ranks.put("person"+i,1);byte[] encoded=s.encode();assertTrue(encoded.length<6500);assertEquals(400,Native950FriendsChatSettings.decode(encoded).ranks.size());
        for(int i=0;i<encoded.length;i++)assertNull(Native950FriendsChatSettings.decode(Arrays.copyOf(encoded,i)).channel);
        s.ranks.put("overflow",1);try{s.encode();fail();}catch(IllegalArgumentException expected){}
    }
    @Test public void savedAutoJoinCannotOverflowNativeRosterCapacity(){
        Native950Social hub=new Native950Social(Thread.currentThread());List<Client> clients=new ArrayList<>();
        try{
            Client owner=new Client("owner");clients.add(owner);hub.join(owner);
            for(int i=0;i<Native950FriendsChatPackets.CAPACITY;i++){Client c=new Client("person"+i);clients.add(c);hub.join(c);assertTrue(hub.friendsChat.request(c,"owner"));}
            Native950FeatureState.put(owner.player,29,Native950FriendsChat.encode("owner"));hub.leave(owner);hub.join(owner);
            assertFalse(hub.friendsChat.joined(owner));assertFalse(hub.friendsChat.request(owner,"owner"));
            hub.leave(clients.get(1));assertTrue(hub.friendsChat.request(owner,"owner"));
        }finally{for(Client c:clients){hub.leave(c);c.close();}}
    }
    @Test public void corruptPreferencesNeverCreateMembership(){
        for(byte[] b:new byte[][]{new byte[0],hex("00 616263"),hex("01"),hex("01 3c783e"),hex("01 ff"),hex("01 416c696365")})assertNull(Native950FriendsChat.decode(b));
        assertArrayEquals(hex("01 616c696365"),Native950FriendsChat.encode("alice"));
    }
    private static byte[] hex(String s){s=s.replace(" ","");byte[] b=new byte[s.length()/2];for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(s.substring(i*2,i*2+2),16);return b;}
    private static final class Client implements Native950Social.Endpoint,AutoCloseable {
        long lastPrivateId;final Player player;final EmbeddedChannel channel=new EmbeddedChannel();final List<Native950Packets.Packet> packets=new ArrayList<>();
        Client(String n){player=Player.createNative950(n,new com.rs.game.WorldTile(3217,3258,0),channel);player.setActive(true);}
        int count(int op){int count=0;for(Native950Packets.Packet p:packets)if((p.frame(()->0)[0]&255)==op)count++;return count;}
        long lastChannelId(){for(int n=packets.size()-1;n>=0;n--){Native950Packets.Packet p=packets.get(n);if((p.frame(()->0)[0]&255)!=60)continue;byte[] b=p.payload();int i=1;while(b[i++]!=0){}while(b[i++]!=0){}long id=0;for(int k=0;k<5;k++)id=(id<<8)|(b[i++]&255);return id;}return -1;}
        public Player player(){return player;}public boolean ready(){return channel.isActive();}public void friends(List<Native950Social.Presence> p){}public void ignores(List<Native950Social.Ignored> p){}public void privacy(int n){}public void filters(int p,int t){}public void message(String s,long i,String t){lastPrivateId=i;}public void echo(String r,String t){}public void error(String s){}public void publicMessage(Native950Packets.Packet p){packets.add(p);}public void close(){channel.finishAndReleaseAll();}
    }
}

