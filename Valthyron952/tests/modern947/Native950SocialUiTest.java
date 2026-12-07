package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950SocialActions;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;

/** Static claim validation, frame ownership and native prompt lifecycle without changing social state. */
public final class Native950SocialUiTest {
    private EmbeddedChannel channel;private Player player;private Native950SocialUi ui;
    private boolean available;private int checks;private long nanos;
    @Before public void setup(){
        channel=new EmbeddedChannel();player=Player.createNative950("alice",new WorldTile(3222,3222,0),channel);
        player.setActive(true);player.getInterfaceManager().registerNativeOpen(1441,1448,9);available=true;
        ui=new Native950SocialUi(player,channel,()->available,()->checks++,()->nanos);
    }
    @After public void cleanup(){channel.finishAndReleaseAll();}
    @Test public void fourButtonsOpenCurrentClientModesAndMutationRetiresOnlyOwnedFrame(){
        int[] components={20,28,55,63},scripts={103,104,105,1419},opcodes={4,50,111,1};
        for(int i=0;i<components.length;i++){
            assertTrue(ui.handle(button(1441,components[i],-1,-1,1)));assertTrue(ui.active());
            assertEquals((1477<<16)|750,player.getInterfaceManager().getInterfaceParentId(1418));
            assertEquals((1418<<16)|2,player.getInterfaceManager().getInterfaceParentId(1469));
            List<Native950Packets.Packet> opened=packets();assertEquals(4,opened.size());
            assertPacket(opened,Native950Packets.openSub(1477,750,1418,true));
            assertPacket(opened,Native950Packets.openSub(1418,2,1469,true));
            assertPacket(opened,Native950Packets.runClientScript(scripts[i]));
            byte[] body=opcodes[i]==111?new byte[]{66,111,98,0,0}:new byte[]{66,111,98,0};
            ui.submitted((Native950SocialActions.Mutation)Native950Actions.decode(opcodes[i],body));
            assertFalse(ui.active());assertEquals(-1,player.getInterfaceManager().getInterfaceParentId(1418));
            List<Native950Packets.Packet> closed=packets();assertPacket(closed,Native950Packets.runClientScript(1548,i+2));
            assertPacket(closed,Native950Packets.closeSub(1418,2));assertPacket(closed,Native950Packets.closeSub(1477,750));
            if(i==1)assertPacket(closed,Native950Packets.closeSub(1477,881));
            assertEquals((1448<<16)|9,player.getInterfaceManager().getInterfaceParentId(1441));
            ui.close();assertTrue(packets().isEmpty());
        }
        assertEquals(4,checks);
    }
    @Test public void wrongMountSlotsItemsOperationsAndOtherComponentsNeverAcquire(){
        assertFalse(ui.handle(button(1441,19,-1,-1,1)));assertFalse(ui.handle(button(1440,20,-1,-1,1)));
        for(Native950Actions.InterfaceAction bad:Arrays.asList(button(1441,20,0,-1,1),button(1441,20,-1,0,1),button(1441,20,-1,-1,2)))assertTrue(ui.handle(bad));
        player.getInterfaceManager().registerNativeOpen(1441,1448,7);assertTrue(ui.handle(button(1441,20,-1,-1,1)));
        assertFalse(ui.active());assertEquals(0,checks);assertTrue(packets().isEmpty());
    }
    @Test public void anotherInputOrDeniedOwnerCannotBeInterrupted(){
        available=false;assertTrue(ui.handle(button(1441,20,-1,-1,1)));available=true;
        player.getInterfaceManager().registerNativeOpen(1469,1418,2);assertTrue(ui.handle(button(1441,20,-1,-1,1)));
        assertEquals((1418<<16)|2,player.getInterfaceManager().getInterfaceParentId(1469));
        player.getInterfaceManager().unregisterNativeOpen(1469);player.getInterfaceManager().registerNativeOpen(1418,1477,750);
        assertTrue(ui.handle(button(1441,20,-1,-1,1)));assertFalse(ui.active());assertEquals(0,checks);assertTrue(packets().isEmpty());
    }
    @Test public void openingEchoCannotTearDownPromptButEscapeAlwaysCan(){
        ui.handle(button(1441,20,-1,-1,1));packets();assertTrue(ui.closeModal());assertTrue(ui.active());assertTrue(packets().isEmpty());
        assertTrue(ui.cancelInput());assertFalse(ui.active());packets();assertFalse(ui.cancelInput());assertFalse(ui.closeModal());
        ui.handle(button(1441,20,-1,-1,1));packets();nanos=1500000000L;assertTrue(ui.closeModal());assertFalse(ui.active());assertFalse(packets().isEmpty());
    }
    @Test public void changedCacheCannotAcquireAndDifferentMountedFrameCannotBeClosed(){
        ui=new Native950SocialUi(player,channel,()->true,()->{throw new IllegalStateException("changed cache");});
        try{ui.handle(button(1441,20,-1,-1,1));fail();}catch(IllegalStateException expected){}
        assertFalse(ui.active());assertTrue(packets().isEmpty());
        ui=new Native950SocialUi(player,channel,()->true,()->{});ui.handle(button(1441,20,-1,-1,1));packets();
        player.getInterfaceManager().registerNativeOpen(1469,1418,3);ui.close();assertFalse(ui.active());assertTrue(packets().isEmpty());
        assertEquals((1418<<16)|3,player.getInterfaceManager().getInterfaceParentId(1469));
    }
    @Test public void committedLastRowRemovalRebuildsFriendsAndIgnoresWithoutChangingVisibleMode(){
        Native950Social hub=new Native950Social(Thread.currentThread());
        Native950SocialSession session=new Native950SocialSession(hub,player,channel,()->true);session.attachUi(ui);session.open();packets();
        assertTrue(hub.change(session,true,true,"q"));packets();
        Native950Actions.Action removeFriend=Native950Actions.decode(50,new byte[]{'q',0});
        assertTrue(session.handle(removeFriend));assertTrue(hub.state(session).friends.isEmpty());
        List<Native950Packets.Packet> out=packets();assertEquals(2,out.size());
        assertArrayEquals(Native950Packets.runClientScript(4552,(1441<<16)|4).payload(),out.get(0).payload());
        assertArrayEquals(Native950Packets.runClientScript(124,(1441<<16)|4).payload(),out.get(1).payload());
        // A duplicate/stale removal cannot replay a refresh; list mode and input ownership stay unchanged.
        assertTrue(session.handle(removeFriend));assertTrue(packets().isEmpty());assertFalse(ui.active());
        for(boolean temporary:new boolean[]{false,true}){
            assertTrue(hub.change(session,false,true,"q",temporary));packets();
            assertTrue(session.handle(Native950Actions.decode(1,new byte[]{'q',0})));
            out=packets();assertEquals(1,out.size());assertPacket(out,Native950Packets.runClientScript(128,(1441<<16)|43));
            assertTrue(hub.state(session).ignores.isEmpty());
        }
        assertTrue(hub.change(session,true,true,"q"));packets();
        player.getInterfaceManager().unregisterNativeOpen(1441);
        assertTrue(session.handle(removeFriend));assertTrue(packets().isEmpty());session.close();
    }
    @Test public void friendsPopoutUsesSameFourNativeInputsAndRemovalRedraw(){
        player.getInterfaceManager().registerNativeOpen(1441,1477,502);
        assertTrue(ui.handle(button(1441,20,-1,-1,1)));assertTrue(ui.active());
        assertPacket(packets(),Native950Packets.runClientScript(103));ui.cancelInput();packets();
        ui.refreshAfterMutation((Native950SocialActions.Mutation)Native950Actions.decode(50,new byte[]{'q',0}));
        assertPacket(packets(),Native950Packets.runClientScript(124,(1441<<16)|4));
    }
    @Test public void missingPinnedFileFailsClosed(){
        try{Native950SocialUi.verifyFiles((i,g,f)->null);fail();}catch(IllegalStateException expected){assertTrue(expected.getMessage().startsWith("Missing social UI cache file"));}
    }
    @Test public void ownerCannotBeAccessedFromNetworkThread()throws Exception {
        CompletableFuture<Throwable> result=CompletableFuture.supplyAsync(()->{try{ui.close();return null;}catch(Throwable e){return e;}});
        assertTrue(result.get() instanceof IllegalStateException);assertFalse(ui.active());
    }
    private List<Native950Packets.Packet> packets(){channel.flush();List<Native950Packets.Packet> all=new ArrayList<>();Object packet;while((packet=channel.readOutbound())!=null)all.add((Native950Packets.Packet)packet);return all;}
    private static void assertPacket(List<Native950Packets.Packet> all,Native950Packets.Packet expected){
        for(Native950Packets.Packet p:all)if(p.type()==expected.type()&&Arrays.equals(p.payload(),expected.payload()))return;fail("Missing "+expected.type());
    }
    private static Native950Actions.InterfaceAction button(int face,int component,int slot,int item,int option){
        int hash=face<<16|component;return (Native950Actions.InterfaceAction)Native950Actions.decode(option==1?18:122,new byte[]{
          (byte)(item>>>16),(byte)(item>>>8),(byte)item,(byte)(hash>>>16),(byte)(hash>>>24),(byte)hash,(byte)(hash>>>8),(byte)(slot>>>8),(byte)slot});
    }
}
