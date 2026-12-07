package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.*;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.reflect.Proxy;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.*;
import static org.junit.Assert.*;

/** Public reader literals plus privacy/session behavior; full encrypted sessions have a separate acceptance. */
public final class Native950PublicChatTest {
    private static final String TABLE =
            "1616161616161516161416161615161616161616161616161616161616161616"
            + "03081610161011070d0d0d10070a06100a0b0c0c0c0c0d0d0e0e0b0e130f1108"
            + "0b090a0a0a0a0b0a09070c0b0a0a090a0a0c0a09080c0c090e080c111011160d"
            + "150407060503060605040a0705060404060a0504040507060a060a1613160e16"
            + "1616161616161616161616161616161616161616161616161616161616161616"
            + "1616161616161616161616161616161616161616161616161616161616161616"
            + "1616161616161616161616161616161616161616161616161616161616161616"
            + "1616161616161616161616161616161616161616161616151615161616151616";
    @Before public void codec(){Native950Actions.installHuffman(hex(TABLE));}
    @After public void reset(){Native950Actions.resetHuffman();}
    @Test public void nativeChannelSelectionIsStrictlyFramedAndOnlyLocalCanBroadcast() {
        assertEquals(2,Native950Protocol.clientSize(99));assertTrue(Native950Actions.isImplemented(99));
        for(int[] values:new int[][]{{0,0},{1,0},{2,0},{2,1},{3,0},{255,255},{0,1}}) {
            Native950SocialActions.ChatChannel channel=(Native950SocialActions.ChatChannel)Native950Actions.decode(99,new byte[]{(byte)values[0],(byte)values[1]});
            assertEquals(values[0],channel.channel());assertEquals(values[1],channel.guest());
            assertEquals(values[0]==0&&values[1]==0,channel.local());
        }
        assertNull(Native950Actions.decode(99,new byte[0]));assertNull(Native950Actions.decode(99,new byte[1]));assertNull(Native950Actions.decode(99,new byte[3]));
    }
    @Test public void actualParserLiteralIncludesIndexStyleRightsAndNoNestedLength() {
        assertArrayEquals(hex("59 08 0201 0b05 00 02 8480"),Native950PublicChatPackets.message(513,11,5,"hi").frame(()->0));
        assertArrayEquals(hex("59 08 0201 0b05 02 02 8480"),Native950PublicChatPackets.message(513,11,5,"hi",2).frame(()->0));
        assertArrayEquals(hex("59 08 07ff 0000 00 02 8480"),Native950PublicChatPackets.message(2047,0,0,"hi").frame(()->0));
        invalid(()->Native950PublicChatPackets.message(1,0,0,"hi",1));
        invalid(()->Native950PublicChatPackets.message(1,0,0,"hi",3));
        invalid(()->Native950PublicChatPackets.message(0,0,0,"hi"));invalid(()->Native950PublicChatPackets.message(2048,0,0,"hi"));
        invalid(()->Native950PublicChatPackets.message(1,12,0,"hi"));invalid(()->Native950PublicChatPackets.message(1,0,6,"hi"));
        invalid(()->Native950PublicChatPackets.message(1,0,0,"\u2603"));invalid(()->Native950PublicChatPackets.message(1,0,0,"x\ny"));
    }
    @Test public void onlyHarryGetsTheModeratorCrown() {
        EmbeddedChannel channel=new EmbeddedChannel();
        try {
            assertEquals(2,Native950ChatCrown.rights(Player.createNative950("harry",new WorldTile(3217,3258,0),channel)));
            assertEquals(2,Native950ChatCrown.rights(Player.createNative950("Harry",new WorldTile(3217,3258,0),channel)));
            assertEquals(0,Native950ChatCrown.rights(Player.createNative950("alice",new WorldTile(3217,3258,0),channel)));
            assertEquals(0,Native950ChatCrown.rights(null));
        } finally { channel.finishAndReleaseAll(); }
    }
    @Test public void oneByteOutputBoundIsCheckedAfterHuffman() {
        int largest=0;while(Native950Actions.encodeHuffman(repeat("h",largest+1)).length+5<=255)largest++;
        assertTrue(Native950PublicChatPackets.message(1,0,0,repeat("h",largest)).payload().length<=255);
        final int oversized=largest+1;invalid(()->Native950PublicChatPackets.message(1,0,0,repeat("h",oversized)));
        try(Rig r=new Rig()) {
            assertFalse(r.hub.sendPublic(r.a,0,0,repeat("<",200)));assertEquals(0,r.a.messages.size());
            assertTrue(r.hub.sendPublic(r.a,0,0,"<img=1> euro \u20ac"));r.flush();
            assertEquals("<img=1> euro \u20ac",text(r.b.messages.get(0)));
        }
    }
    @Test public void waitsForFrameAndDoesNotReplayToLaterVisibleOrNewSession() {
        try(Rig r=new Rig()) {
            assertTrue(r.hub.sendPublic(r.a,0,0,"Hello"));assertTrue(r.a.messages.isEmpty());assertTrue(r.b.messages.isEmpty());
            r.b.visible=false;r.flush();assertEquals(1,r.a.messages.size());assertTrue(r.b.messages.isEmpty());
            r.b.visible=true;r.flush();assertTrue(r.b.messages.isEmpty());assertEquals(1,r.a.messages.size());
            try(Client late=new Client("late",3)) {r.hub.join(late);r.hub.flushPublic(late,r.frames);assertTrue(late.messages.isEmpty());r.hub.leave(late);}
        }
    }
    @Test public void currentRecipientFiltersFriendsAndBothKindsOfIgnoreApplyAtDelivery() {
        try(Rig r=new Rig()) {
            r.hub.filters(r.b,1,2,0);r.send();assertEquals(0,r.b.messages.size());
            r.hub.change(r.b,true,true,"alice");r.send();assertEquals(1,r.b.messages.size());
            r.hub.filters(r.b,2,0,0);r.send();assertEquals(1,r.b.messages.size());
            r.hub.filters(r.b,3,0,0);r.send();assertEquals(2,r.b.messages.size());
            r.hub.change(r.b,true,false,"alice");r.hub.change(r.b,false,true,"alice",true);r.send();assertEquals(2,r.b.messages.size());
            r.hub.change(r.b,false,false,"alice");r.hub.change(r.b,false,true,"alice");r.send();assertEquals(2,r.b.messages.size());
            r.hub.change(r.b,false,false,"alice");r.hub.filters(r.b,0,2,0);r.send();assertEquals(3,r.b.messages.size());
            r.now.addAndGet(600);assertTrue(r.hub.sendPublic(r.a,0,0,"pending"));r.hub.filters(r.b,2,0,0);r.flush();assertEquals(3,r.b.messages.size());
        }
    }
    @Test public void localRangePlaneAndOwnEchoFollowPublishedViewport() {
        try(Rig r=new Rig()) {
            r.b.player.setLocation(new WorldTile(3241,3282,0));r.send();assertEquals(1,r.b.messages.size());
            r.b.player.setLocation(new WorldTile(3242,3282,0));r.send();assertEquals(1,r.b.messages.size());
            r.b.player.setLocation(new WorldTile(3217,3258,1));r.send();assertEquals(1,r.b.messages.size());
            r.hub.filters(r.a,2,2,0);r.send();assertEquals(4,r.a.messages.size());
            r.a.visible=false;r.send();assertEquals(4,r.a.messages.size());
        }
    }
    @Test public void cadenceMuteControlBoundsAndExpiredMessagesFailClosed() {
        try(Rig r=new Rig()) {
            assertFalse(r.hub.sendPublic(r.a,0,0," "));assertFalse(r.hub.sendPublic(r.a,0,0,"bad\0text"));assertFalse(r.hub.sendPublic(r.a,0,0,repeat("h",257)));
            assertTrue(r.hub.sendPublic(r.a,0,0,"one"));assertFalse(r.hub.sendPublic(r.a,0,0,"burst"));
            r.a.player.setPermMuted(true);r.flush();assertTrue(r.b.messages.isEmpty());r.now.addAndGet(600);assertFalse(r.hub.sendPublic(r.a,0,0,"muted"));
            r.a.player.setPermMuted(false);r.a.player.setMuted(r.now.get()+500);assertFalse(r.hub.sendPublic(r.a,0,0,"timed"));
            r.now.addAndGet(600);assertTrue(r.hub.sendPublic(r.a,0,0,"expired"));r.now.addAndGet(1201);r.flush();assertTrue(r.b.messages.isEmpty());
        }
    }
    @Test public void retiredSenderOrRecipientAndReusedIndexCannotReceiveOrImpersonate() {
        try(Rig r=new Rig()) {
            assertTrue(r.hub.sendPublic(r.a,0,0,"old speaker"));r.hub.leave(r.a);
            try(Client replacement=new Client("alice",1)) {
                r.hub.join(replacement);r.hub.flushPublic(r.b,r.frames);assertTrue(r.b.messages.isEmpty());
                assertFalse(r.hub.sendPublic(r.a,0,0,"stale"));r.hub.leave(r.a);assertEquals(2,r.hub.size());r.hub.leave(replacement);
            }
            r.hub.join(r.a);r.now.addAndGet(600);assertTrue(r.hub.sendPublic(r.a,0,0,"old recipient"));r.hub.leave(r.b);
            try(Client replacement=new Client("bob",2)) {r.hub.join(replacement);r.hub.flushPublic(replacement,r.frames);assertTrue(replacement.messages.isEmpty());r.hub.leave(replacement);}
            r.b.active=false;r.hub.flushPublic(r.b,r.frames);assertTrue(r.b.messages.isEmpty());
        }
    }
    @Test public void realViewportRequiresPublishedAppearanceAndExactReusedSlotIdentity()throws Exception {
        Native950EntityFrames frames=new Native950EntityFrames();
        try(Client a=new Client("alice",1);Client b=new Client("bob",2);Client replacement=new Client("replacement",2)) {
            appearance(a.player);List<Player> roster=Arrays.asList(a.player,b.player);
            frames.admit(a.player,new Native950World.SceneConfig(3217,3258,0,1,5,0,0,0),roster);
            assertTrue(frames.canReceivePublicChat(a.player,a.player));assertFalse(frames.canReceivePublicChat(a.player,b.player));
            appearance(b.player);publish(frames,a,roster);assertTrue(frames.canReceivePublicChat(a.player,b.player));
            frames.release(b.player);appearance(replacement.player);roster=Arrays.asList(a.player,replacement.player);
            publish(frames,a,roster);assertFalse(frames.canReceivePublicChat(a.player,replacement.player));assertFalse(frames.canReceivePublicChat(a.player,b.player));
            publish(frames,a,roster);assertTrue(frames.canReceivePublicChat(a.player,replacement.player));assertFalse(frames.canReceivePublicChat(a.player,b.player));
        }
    }
    @Test public void unmountedAndWrongParentPublicControlCannotChangeFilter() {
        Native950Actions.InterfaceAction button=(Native950Actions.InterfaceAction)Native950Actions.decode(89,hex("ffffff 8900da00 ffff"));
        assertTrue(Native950PublicChatUi.matches(button));
        try(Client client=new Client("alice",1)) {
            assertEquals(-1,Native950PublicChatUi.selection(client.player,button));
            client.player.getInterfaceManager().registerNativeOpen(137,1477,405);
            assertEquals(-1,Native950PublicChatUi.selection(client.player,button));
        }
    }
    private static void appearance(Player player)throws Exception {
        int[] equipment=new int[19];Arrays.fill(equipment,-1);
        byte[] body=new Native950Appearance(new int[]{0,0,0,0,0,0,0,0,0,0,0,0,1,1,0,0,0,1,0}).encode(player.getUsername(),equipment);
        java.lang.reflect.Field data=player.getAppearence().getClass().getDeclaredField("appeareanceData");data.setAccessible(true);data.set(player.getAppearence(),body);
        java.lang.reflect.Field hash=player.getAppearence().getClass().getDeclaredField("md5AppeareanceDataHash");hash.setAccessible(true);hash.set(player.getAppearence(),java.security.MessageDigest.getInstance("MD5").digest(body));
    }
    private static void publish(Native950EntityFrames frames,Client viewer,List<Player> roster){frames.beginFrames(roster);frames.encode(new Native950Frames.Frame(viewer.player,viewer.channel,roster,Collections.emptyList(),null,false,5,3217,3258,0));}
    private static final class Rig implements AutoCloseable {
        final AtomicLong now=new AtomicLong(1000);final Native950Social hub=new Native950Social(Thread.currentThread(),now::get);
        final Client a=new Client("alice",1),b=new Client("bob",2);
        final Native950Frames frames=(Native950Frames)Proxy.newProxyInstance(Native950Frames.class.getClassLoader(),new Class<?>[]{Native950Frames.class},(proxy,method,args)-> {
            if(method.getName().equals("canReceivePublicChat")){Player p=(Player)args[0];return p==a.player?a.visible:p==b.player&&b.visible;}
            throw new AssertionError(method.getName());
        });
        Rig(){hub.join(a);hub.join(b);}void flush(){hub.flushPublic(a,frames);hub.flushPublic(b,frames);}
        void send(){now.addAndGet(600);assertTrue(hub.sendPublic(a,0,0,"Hello"));flush();}
        public void close(){hub.leave(a);hub.leave(b);a.close();b.close();}
    }
    private static final class Client implements Native950Social.Endpoint,AutoCloseable {
        final EmbeddedChannel channel=new EmbeddedChannel();final Player player;boolean active=true,visible=true;
        final List<Native950Packets.Packet> messages=new ArrayList<>();
        Client(String name,int index){player=Player.createNative950(name,new WorldTile(3217,3258,0),channel);player.setIndex(index);player.setActive(true);player.setRunning(true);}
        public Player player(){return player;}public boolean ready(){return active&&channel.isActive();}
        public void friends(List<Native950Social.Presence> rows){}public void ignores(List<Native950Social.Ignored> rows){}
        public void privacy(int value){}public void filters(int a,int b){}public void message(String n,long id,String text){}public void echo(String n,String text){}public void error(String text){}
        public void publicMessage(Native950Packets.Packet packet){if(packet.frame(()->0)[0]==(byte)89)messages.add(packet);}public void close(){channel.finishAndReleaseAll();}
    }
    private static String text(Native950Packets.Packet packet){byte[] p=packet.payload(),in=new byte[p.length-3];in[0]=p[2];in[1]=p[3];System.arraycopy(p,5,in,2,p.length-5);return ((Native950Actions.PublicChatAction)Native950Actions.decode(87,in)).text();}
    private static byte[] hex(String text){text=text.replace(" ","");byte[] out=new byte[text.length()/2];for(int i=0;i<out.length;i++)out[i]=(byte)Integer.parseInt(text.substring(i*2,i*2+2),16);return out;}
    private static String repeat(String s,int n){return String.join("",Collections.nCopies(n,s));}
    private static void invalid(Runnable run){try{run.run();fail("accepted invalid public wire");}catch(IllegalArgumentException expected){}}
}
