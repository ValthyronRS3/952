package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.*;
import java.util.*;
import static org.junit.Assert.*;

public class Native950LodestonesTest {
    private EmbeddedChannel channel;
    private Player player;
    private Native950Lodestones network;
    private int verifications;
    private boolean accept;
    private List<WorldTile> attempts;
    @Before public void setup() {
        channel=new EmbeddedChannel(); player=Player.createNative950("lodestone-test",new WorldTile(3217,3258,0),channel);
        player.setActive(true); player.getInterfaceManager().registerNativeOpen(1482,1477,31);
        attempts=new ArrayList<>(); accept=true;
        network=new Native950Lodestones(player,channel,()->verifications++, (p,t,q)->{attempts.add(t);return accept;});
    }
    @After public void cleanup() { channel.finishAndReleaseAll(); }
    @Test public void bootstrapPublishesEarnedStateWithoutGrantingAchievements() {
        assertEquals(0,verifications); assertTrue(packets().isEmpty()); network.bootstrap();
        List<Native950Packets.Packet> out=packets();
        assertEquals(1,verifications); assertFalse(network.isOpen());
        for(Native950Lodestones.Destination row:Native950Lodestones.destinations())
            assertTrue(contains(out,Native950Packets.varbitLarge(row.unlockVarbit,0)));
        assertTrue(contains(out,Native950Packets.varbitLarge(23198,0)));
        assertTrue(contains(out,Native950Packets.varbitLarge(36140,0)));
        assertTrue(contains(out,Native950Packets.varp(2102,0)));
        assertTrue(contains(out,Native950Packets.interfaceEvents(1465,34,-1,-1,6)));
        assertFalse(contains(out,Native950Packets.openSub(1477,736,1092,false)));
        handle(button(1465,34,-1,-1,1));
        assertTrue(network.isOpen()); assertEquals(1,verifications);
    }
    @Test public void changedCacheCannotPublishUnlocksDuringBootstrap() {
        network=new Native950Lodestones(player,channel,()->{throw new IllegalStateException("changed cache");},(p,t,q)->true);
        try {network.bootstrap();fail();} catch(IllegalStateException expected){assertEquals("changed cache",expected.getMessage());}
        assertFalse(network.isOpen());assertTrue(packets().isEmpty());
    }
    @Test public void rejectsWrongStaticSentinelsTargetsAndClosedDestinationPackets() {
        assertTrue(Native950Lodestones.isOpenRequest(button(1465,34,-1,-1,1)));
        assertTrue(Native950Lodestones.isOpenRequest(button(1465,34,-1,-1,2)));
        for(Native950Actions.InterfaceAction bad:Arrays.asList(button(1465,33,-1,-1,1),button(1465,34,0,-1,1),button(1465,34,-1,0,1),button(1092,17,-1,-1,1)))
            assertFalse(handle(bad));
        assertEquals(0,verifications); assertTrue(attempts.isEmpty()); assertTrue(packets().isEmpty());
    }
    @Test public void aChangedCacheDoesNotMutateTheUi() {
        network=new Native950Lodestones(player,channel,()->{throw new IllegalStateException("changed cache");},(p,t,q)->true);
        try {handle(button(1465,34,-1,-1,1));fail();} catch(IllegalStateException expected){assertEquals("changed cache",expected.getMessage());}
        assertFalse(network.isOpen());assertFalse(player.getInterfaceManager().containsInterface(1092));assertTrue(packets().isEmpty());
    }
    @Test public void mountsCentralNetworkAndClosesKeyboardContextWithoutClosingScene() {
        handle(button(1465,34,-1,-1,1));
        assertTrue(network.isOpen()); assertEquals(1,verifications);
        assertEquals((1477<<16)|736,player.getInterfaceManager().getInterfaceParentId(1092));
        List<Native950Packets.Packet> out=packets();
        int mount=index(out,Native950Packets.openSub(1477,736,1092,false));
        int wrapper=index(out,Native950Packets.runClientScript(11145,576,376,0,0,(1477<<16)|733));
        int host=index(out,Native950Packets.runClientScript(11145,576,360,0,0,(1477<<16)|736));
        assertTrue("Both clipping ancestors must fit before mounting the panel",wrapper>=0&&host>wrapper&&mount>host);
        assertTrue(contains(out,Native950Packets.hideInterface(1477,733,false)));
        for(Native950Lodestones.Destination row:Native950Lodestones.destinations()) {
            assertTrue(contains(out,Native950Packets.varbitLarge(row.unlockVarbit,row.unlockValue)));
            assertTrue(contains(out,Native950Packets.interfaceEvents(1092,row.component,-1,-1,6)));
        }
        for(int component=36;component<=40;component++) assertTrue(contains(out,Native950Packets.hideInterface(1092,component,true)));
        assertFalse(contains(out,Native950Packets.closeSub(1477,31)));
        handle(button(1092,66,-1,-1,1)); assertFalse(network.isOpen());
        out=packets();assertTrue(contains(out,Native950Packets.runClientScript(8841,30,0)));assertTrue(contains(out,Native950Packets.closeSub(1477,736)));
        assertTrue(index(out,Native950Packets.runClientScript(11145,512,352,0,0,(1477<<16)|733))
                >index(out,Native950Packets.closeSub(1477,736)));
        assertTrue(contains(out,Native950Packets.runClientScript(8389)));
        assertFalse(contains(out,Native950Packets.closeSub(1477,31)));assertTrue(player.getInterfaceManager().containsInterface(1482));
        assertFalse(player.getInterfaceManager().containsInterface(1092));network.close();assertTrue(packets().isEmpty());
    }
    @Test public void everyOrdinaryDestinationUsesCurrentCacheCoordinatesAndNoSeasonalCanTeleport() {
        assertEquals(29,Native950Lodestones.destinations().size());
        assertEquals(34213704,Native950Lodestones.byComponent(9).packedAnchor);
        assertEquals("Fort Forinthry",Native950Lodestones.byComponent(22).name);
        assertEquals("City of Um",Native950Lodestones.byComponent(35).name);
        assertEquals("Wendlewick",Native950Lodestones.byComponent(41).name);
        for(Native950Lodestones.Destination row:Native950Lodestones.destinations()) {
            handle(button(1465,34,-1,-1,1));packets();
            assertTrue(handle(button(1092,row.component,-1,-1,1)));assertFalse(network.isOpen());
            WorldTile target=attempts.get(attempts.size()-1);assertEquals(row.arrival(),target);
            assertEquals(1,Math.abs(row.anchor().getX()-target.getX())+Math.abs(row.anchor().getY()-target.getY()));
            assertTrue(contains(packets(),Native950Packets.varbitSmall(41,row.networkId)));
        }
        assertEquals(29,attempts.size());handle(button(1465,34,-1,-1,1));packets();
        for(int component=36;component<=40;component++) assertFalse(handle(button(1092,component,-1,-1,1)));
        assertEquals(29,attempts.size());
    }
    @Test public void deniedTeleportKeepsNetworkAndPreviousDestinationUnchanged() {
        handle(button(1465,34,-1,-1,1));packets();accept=false;
        assertTrue(handle(button(1092,17,-1,-1,1)));assertTrue(network.isOpen());assertTrue(packets().isEmpty());
        network.close();packets();handle(button(1465,34,-1,-1,2));assertTrue(network.isOpen());assertEquals(1,attempts.size());
    }
    @Test public void previousDestinationAndQuickFallbackUseTheSameOrdinaryAction() {
        handle(button(1465,34,-1,-1,1));packets();
        assertTrue(handle(button(1092,17,-1,-1,2)));assertFalse(network.isOpen());
        WorldTile first=attempts.get(0);packets();handle(button(1465,34,-1,-1,2));
        assertEquals(2,attempts.size());assertEquals(first,attempts.get(1));assertFalse(network.isOpen());
    }
    @Test public void wrongDestinationSentinelsAndQuickChargeControlsCannotConsumeOrTeleport() {
        handle(button(1465,34,-1,-1,1));packets();
        assertFalse(handle(button(1092,17,0,-1,1)));assertFalse(handle(button(1092,17,-1,0,1)));
        assertTrue(handle(button(1092,64,-1,-1,1)));assertTrue(handle(button(1092,61,-1,-1,1)));
        assertTrue(attempts.isEmpty());assertTrue(network.isOpen());
        assertEquals(0,Native950LodestoneCharges.charges(player));
    }
    @Test public void visWaxAddsQuickChargesAndTheOpenNetworkShowsTheRemainder() {
        assertTrue(Native950LodestoneCharges.handles(32092,"Activate"));
        assertFalse(Native950LodestoneCharges.handles(32092,"Drop"));
        assertFalse(Native950LodestoneCharges.activate(player,channel,0));
        assertEquals(10,Native950LodestoneCharges.grant(player,channel));
        assertEquals(10,Native950LodestoneCharges.charges(player));
        assertTrue(contains(packets(),Native950Packets.varbitSmall(28623,10)));
        assertEquals(10,Native950LodestoneCharges.grant(player,channel));
        assertEquals(20,Native950LodestoneCharges.charges(player));
        assertTrue(contains(packets(),Native950Packets.varbitSmall(28623,20)));
        handle(button(1465,34,-1,-1,1));
        assertTrue(contains(packets(),Native950Packets.varbitSmall(28623,20)));
        assertTrue(handle(button(1092,17,-1,-1,2)));
        assertFalse(network.isOpen());
        assertEquals(20,Native950LodestoneCharges.charges(player));
        assertEquals(1,attempts.size());
        handle(button(1465,34,-1,-1,1));
        assertTrue(contains(packets(),Native950Packets.varbitSmall(28623,20)));
        assertTrue(handle(button(1092,64,-1,-1,1)));
        assertTrue(network.isOpen());assertTrue(attempts.size()==1);
        assertTrue(contains(packets(),Native950Packets.varbitSmall(28622,1)));
        assertTrue(handle(button(1092,17,-1,-1,1)));
        assertEquals(20,Native950LodestoneCharges.charges(player));
        accept=false;
        handle(button(1465,34,-1,-1,1));packets();
        assertTrue(handle(button(1092,17,-1,-1,2)));
        assertTrue(network.isOpen());
        assertEquals(20,Native950LodestoneCharges.charges(player));
        Native950FeatureState.put(player,Native950LodestoneCharges.TAG,new byte[]{1,(byte)0x0f,(byte)0x96,0});
        assertEquals(10,Native950LodestoneCharges.grant(player,channel));
        assertEquals(4000,Native950LodestoneCharges.charges(player));
        assertTrue(contains(packets(),Native950Packets.varbitLarge(28623,4000)));
        assertEquals(0,Native950LodestoneCharges.grant(player,channel));
        assertEquals(4000,Native950LodestoneCharges.charges(player));
    }
    private boolean handle(Native950Actions.InterfaceAction action) {
        boolean accepted=network.handle(action);
        if(Native950Lodestones.isOpenRequest(action)) {
            com.rs.game.tasks.WorldTasksManager.processTasks();
            com.rs.game.tasks.WorldTasksManager.processTasks();
        }
        return accepted;
    }
    @Test public void pendingOpenIsDelayedAndCancellationCannotReopenIt() {
        network.handle(button(1465,34,-1,-1,1));
        assertFalse(network.isOpen());
        assertFalse(contains(packets(),Native950Packets.openSub(1477,736,1092,false)));
        network.close();packets();
        com.rs.game.tasks.WorldTasksManager.processTasks();com.rs.game.tasks.WorldTasksManager.processTasks();
        assertFalse(network.isOpen());assertTrue(packets().isEmpty());
        network.handle(button(1465,34,-1,-1,1));
        com.rs.game.tasks.WorldTasksManager.processTasks();assertFalse(network.isOpen());
        com.rs.game.tasks.WorldTasksManager.processTasks();assertTrue(network.isOpen());
    }
    private List<Native950Packets.Packet> packets() {
        channel.flush();List<Native950Packets.Packet> result=new ArrayList<>();Object packet;
        while((packet=channel.readOutbound())!=null)result.add((Native950Packets.Packet)packet);return result;
    }
    private static int index(List<Native950Packets.Packet> packets,Native950Packets.Packet expected) {
        for(int i=0;i<packets.size();i++)if(packets.get(i).type()==expected.type()
                && Arrays.equals(packets.get(i).payload(),expected.payload()))return i;
        return -1;
    }
    private static boolean contains(List<Native950Packets.Packet> packets,Native950Packets.Packet expected) {
        for(Native950Packets.Packet packet:packets) if(packet.type()==expected.type() && Arrays.equals(packet.payload(),expected.payload()))return true;return false;
    }
    private static Native950Actions.InterfaceAction button(int panel,int component,int slot,int item,int option) {
        int hash=(panel<<16)|component;
        return (Native950Actions.InterfaceAction)Native950Actions.decode(option==1?18:122,new byte[]{(byte)(item>>>16),(byte)(item>>>8),(byte)item,
                (byte)(hash>>>16),(byte)(hash>>>24),(byte)hash,(byte)(hash>>>8),(byte)(slot>>>8),(byte)slot});
    }
}
