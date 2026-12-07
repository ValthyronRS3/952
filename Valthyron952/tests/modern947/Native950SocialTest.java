package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.*;
import java.util.concurrent.atomic.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Tests privacy relationships and exact session ownership independent of the binary wire fixtures. */
public final class Native950SocialTest {
    @Test public void presenceUsesTargetsPrivacyAndMutualFriendsNotViewersOwnName() {
        Native950Social hub=new Native950Social(Thread.currentThread());
        try(Client a=new Client("alice");Client b=new Client("bob")) {
            hub.join(a);hub.join(b);assertTrue(hub.change(a,true,true,"BOB"));assertEquals(1,a.lastWorld());
            assertTrue(hub.privacy(b,1));assertEquals(0,a.lastWorld());
            assertTrue(hub.change(b,true,true,"alice"));assertEquals(1,a.lastWorld());
            hub.privacy(a,2);assertEquals(1,a.lastWorld());assertEquals(0,b.lastWorld());
            hub.change(b,true,false,"alice");assertEquals(0,a.lastWorld());hub.leave(b);hub.leave(a);assertEquals(0,hub.size());
        }
    }
    @Test public void ignoreAndTemporaryIgnoreBlockMessagesWithoutLeakingToOtherPlayers() {
        AtomicLong now=new AtomicLong(1000);Native950Social hub=new Native950Social(Thread.currentThread(),now::get);
        try(Client a=new Client("alice");Client b=new Client("bob");Client c=new Client("charlie")) {
            hub.join(a);hub.join(b);hub.join(c);assertTrue(hub.send(a,"bob","Hello"));assertEquals(1,b.messages.size());assertEquals(1,a.echoes.size());assertTrue(c.messages.isEmpty());
            hub.change(b,false,true,"alice",true);now.addAndGet(600);assertFalse(hub.send(a,"bob","Blocked"));assertEquals(1,b.messages.size());
            assertNull(Native950FeatureState.stored(b.player).get(15));hub.leave(b);hub.join(b);
            assertTrue(hub.send(a,"bob","Back"));assertEquals(2,b.messages.size());
            hub.change(b,false,true,"alice");hub.leave(b);hub.join(b);now.addAndGet(600);assertFalse(hub.send(a,"bob","Still blocked"));
            hub.leave(a);hub.leave(b);hub.leave(c);
        }
    }
    @Test public void selfAliasesDuplicatesCrossListsAndStaleSessionsAreRejected() {
        Native950Social hub=new Native950Social(Thread.currentThread());
        try(Client a=new Client("a b");Client replacement=new Client("a b")) {
            hub.join(a);assertFalse(hub.change(a,true,true,"A__B"));assertTrue(hub.change(a,true,true,"charlie"));
            assertFalse(hub.change(a,true,true,"CHARLIE"));assertFalse(hub.change(a,false,true,"charlie"));
            hub.leave(a);hub.join(replacement);assertFalse(hub.change(a,true,true,"bob"));hub.leave(a);assertEquals(1,hub.size());hub.leave(replacement);
        }
    }
    @Test public void filtersPersistAndGovernIncomingTradeIncludingTemporaryIgnore() {
        Native950Social hub=new Native950Social(Thread.currentThread());
        try(Client a=new Client("alice");Client b=new Client("bob")) {
            hub.join(a);hub.join(b);hub.filters(b,3,1,1);assertFalse(Native950Social.allowsTrade(b.player,a.player));
            hub.change(b,true,true,"alice");assertTrue(Native950Social.allowsTrade(b.player,a.player));hub.filters(b,3,1,2);assertFalse(Native950Social.allowsTrade(b.player,a.player));
            hub.leave(b);hub.join(b);assertEquals(3,hub.state(b).publicChat);assertEquals(2,hub.state(b).trade);
            hub.change(b,true,false,"alice");hub.filters(b,0,0,0);hub.change(b,false,true,"alice",true);assertFalse(Native950Social.allowsTrade(b.player,a.player));hub.leave(b);hub.join(b);assertTrue(Native950Social.allowsTrade(b.player,a.player));
            hub.leave(a);hub.leave(b);
        }
    }
    @Test public void messagesBoundedRateLimitedAndMuted() {
        AtomicLong now=new AtomicLong(1000);Native950Social hub=new Native950Social(Thread.currentThread(),now::get);
        try(Client a=new Client("alice");Client b=new Client("bob")) {
            hub.join(a);hub.join(b);assertFalse(hub.send(a,"bob",""));assertFalse(hub.send(a,"bob",String.join("",Collections.nCopies(257,"x"))));
            assertFalse(hub.send(a,"bob","a\nb"));assertTrue(hub.send(a,"bob","<img=1>"));assertEquals("<img=1>",b.messages.get(0));assertFalse(hub.send(a,"bob","Too soon"));
            now.addAndGet(600);a.player.setPermMuted(true);assertFalse(hub.send(a,"bob","Muted"));a.player.setPermMuted(false);
            a.player.setMuted(2000);assertFalse(hub.send(a,"bob","Timed mute"));now.set(2500);assertTrue(hub.send(a,"bob","Unmuted"));
            hub.privacy(a,2);now.addAndGet(600);assertFalse(hub.send(a,"bob","Off"));hub.leave(a);hub.leave(b);
        }
    }
    @Test public void savedDisplayAliasesNeverChangeWireIdentityOrLeaveStaleOnlineRows() {
        for(String savedDisplay:Arrays.asList("Robert","Display Name Longer Than Twelve")) {
            // Both are valid saved identities; social names remain the stable 1-12 character profile key.
            new Native950Save.Identity(savedDisplay,0,0);
            Native950Social hub=new Native950Social(Thread.currentThread());
            try(Client a=new Client("alice");Client b=new Client("bob")) {
                a.player.setDisplayName("Another Long Display Name");b.player.setDisplayName(savedDisplay);
                hub.join(a);assertTrue(hub.change(a,true,true,"bob"));
                assertEquals("Bob",a.lastPresence().display);assertEquals(0,a.lastWorld());
                hub.join(b);assertEquals("Bob",a.lastPresence().display);assertEquals(1,a.lastWorld());
                assertTrue(hub.send(b,"alice","Hello"));assertEquals("Bob",a.senders.get(0));assertEquals("Alice",b.recipients.get(0));
                assertTrue(hub.send(a,"bob","Reply"));assertEquals("Alice",b.senders.get(0));assertEquals("Bob",a.recipients.get(0));
                hub.leave(b);assertEquals("Bob",a.lastPresence().display);assertEquals(0,a.lastWorld());
                assertEquals(Arrays.asList("bob"),hub.state(a).friends);
                for(Native950Social.Presence row:a.presence)assertEquals("Bob",row.display);
                hub.leave(a);
            }
        }
    }
    @Test public void wrongThreadAndInactiveEndpointCannotMutate()throws Exception {
        Native950Social hub=new Native950Social(Thread.currentThread());
        try(Client a=new Client("alice")) {
            hub.join(a);AtomicReference<Throwable> thrown=new AtomicReference<>();Thread t=new Thread(()->{try{hub.change(a,true,true,"bob");}catch(Throwable e){thrown.set(e);}});t.start();t.join();assertTrue(thrown.get() instanceof IllegalStateException);
            a.active=false;assertFalse(hub.change(a,true,true,"bob"));assertTrue(hub.state(a).friends.isEmpty());hub.leave(a);
        }
    }
    @Test public void fullFeatureEnvelopeRefusesExpansionWithoutChangingLists() {
        Native950Social hub=new Native950Social(Thread.currentThread());
        try(Client a=new Client("alice")) {
            Native950FeatureState.put(a.player,30,new byte[16000]);Native950FeatureCapacityTestSupport.fill(a.player,0);hub.join(a);
            assertFalse(hub.change(a,true,true,"bob"));assertTrue(hub.state(a).friends.isEmpty());assertEquals(16000,Native950FeatureState.stored(a.player).get(30).length);hub.leave(a);
        }
    }
    private static final class Client implements Native950Social.Endpoint,AutoCloseable {
        final EmbeddedChannel channel=new EmbeddedChannel();final Player player;boolean active=true;
        final List<Native950Social.Presence> presence=new ArrayList<>();final List<String> messages=new ArrayList<>(),echoes=new ArrayList<>(),senders=new ArrayList<>(),recipients=new ArrayList<>();
        Client(String name){player=Player.createNative950(name,new WorldTile(3217,3258,0),channel);player.setActive(true);}
        public Player player(){return player;}public boolean ready(){return active&&channel.isActive();}
        public void friends(List<Native950Social.Presence> rows){presence.addAll(rows);}Native950Social.Presence lastPresence(){return presence.get(presence.size()-1);}int lastWorld(){return lastPresence().world;}
        public void ignores(List<Native950Social.Ignored> rows){}public void privacy(int value){}public void filters(int publicChat,int trade){}
        public void message(String sender,long id,String text){senders.add(sender);messages.add(text);}public void echo(String recipient,String text){recipients.add(recipient);echoes.add(text);}public void error(String text){}
        public void close(){channel.finishAndReleaseAll();}
    }
}
