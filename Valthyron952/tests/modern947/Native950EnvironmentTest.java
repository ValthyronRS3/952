package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.*;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import static org.junit.Assert.*;

/** Literal current-native reader contract, plus region/rebuild and saved-mode lifecycle. */
public final class Native950EnvironmentTest {
    @Test public void nativeMaskIsEightBytesAndOpcodeUsesTwoIsaacDraws() {
        Native950Packets.Packet packet=Native950Packets.environmentLighting(0x112233,1.0f,0xaabbcc,0x1234,0x5678);
        byte[] expected={0,0,0,0,0,0,0,(byte)0xc3,0,0x11,0x22,0x33,0x3f,(byte)0x80,0,0,0,(byte)0xaa,(byte)0xbb,(byte)0xcc,0x12,0x34,0x56,0x78};
        assertEquals(Native950Protocol.ServerPacket.ENVIRONMENT_OVERRIDE,packet.type());
        assertArrayEquals(expected,packet.payload());AtomicInteger cipher=new AtomicInteger();
        byte[] framed=packet.frame(()->cipher.incrementAndGet());
        assertEquals(2,cipher.get());assertEquals(0x81,framed[0]&255);assertEquals(0xd3,framed[1]&255);assertEquals(24,framed[2]&255);
        assertArrayEquals(expected,Arrays.copyOfRange(framed,3,framed.length));
        assertArrayEquals(new byte[]{0,0,0,0,0,0,0,0,0x13,(byte)0x88},Native950Packets.clearEnvironment(5000).payload());
    }
    @Test public void invalidFieldsNeverReachTheWire() {
        for(float bad:new float[]{Float.NaN,Float.POSITIVE_INFINITY,-1,8.1f})reject(()->Native950Packets.environmentLighting(0,bad,0,0,0));
        for(int bad:new int[]{-1,0x1000000}){reject(()->Native950Packets.environmentLighting(bad,1,0,0,0));reject(()->Native950Packets.environmentLighting(0,1,bad,0,0));}
        for(int bad:new int[]{-1,65536}){reject(()->Native950Packets.environmentLighting(0,1,0,bad,0));reject(()->Native950Packets.clearEnvironment(bad));}
    }
    @Test public void automaticCycleChangesOnlyAtPhaseOrAreaBoundaries() {
        try(Fixture f=new Fixture()){
            Native950Environment.tick(f.player,false,0);assertNull(f.next());
            Native950FeatureState.put(f.player,10,new byte[]{1,1});
            assertTrue(Native950Environment.automaticArea(f.player));
            Native950Environment.tick(f.player,false,0);assertLight(f.next(),0xffd7ab);
            Native950Environment.tick(f.player,false,1799999);assertNull(f.next());
            Native950Environment.tick(f.player,false,1800000);assertLight(f.next(),0xffffff);
            Native950Environment.tick(f.player,false,3600000);assertLight(f.next(),0xffa570);
            Native950Environment.tick(f.player,false,5400000);assertLight(f.next(),0x8da4dc);
            Native950Environment.tick(f.player,false,7200000);assertLight(f.next(),0xffd7ab);
            f.player.setLocation(new WorldTile(1103,1776,1));Native950Environment.tick(f.player,true,0);
            assertArrayEquals(Native950Packets.clearEnvironment(5000).payload(),f.next().payload());
            Native950Environment.tick(f.player,true,0);assertNull(f.next());
            f.player.setLocation(new WorldTile(3222,9622,0));assertFalse(Native950Environment.automaticArea(f.player));
            f.player.setLocation(new WorldTile(3222,3222,0));Native950Environment.tick(f.player,true,0);assertLight(f.next(),0xffd7ab);
        }
        assertEquals(5,Native950Environment.phase(-1));assertEquals(2,Native950Environment.phase(-7200000));
    }
    @Test public void manualChoiceSurvivesRebuildAndDefaultRestoresMap() {
        try(Fixture f=new Fixture()){
            assertTrue(Native950Environment.command(f.player,new String[]{"NIGHT"}).contains("night"));assertLight(f.next(),0x8da4dc);
            Native950Environment.tick(f.player,false,0);assertNull(f.next());
            f.player.setLocation(new WorldTile(1103,1776,1));Native950Environment.tick(f.player,true,0);assertLight(f.next(),0x8da4dc);
            assertTrue(Native950Environment.command(f.player,new String[]{"bad"}).startsWith("Usage"));assertEquals(5,Native950Environment.mode(f.player));assertNull(f.next());
            assertTrue(Native950Environment.command(f.player,new String[]{"default"}).contains("restored"));
            assertArrayEquals(Native950Packets.clearEnvironment(5000).payload(),f.next().payload());assertNull(Native950FeatureState.stored(f.player).get(10));
            Native950Environment.tick(f.player,true,0);assertNull(f.next());
        }
    }
    @Test public void skillSaveRoundTripPreservesModeAndOldOrBadModesDefault() throws Exception {
        try(Fixture a=new Fixture();Fixture b=new Fixture()){
            Native950Environment.command(a.player,new String[]{"dusk"});a.next();
            byte[] encoded=Native950SkillProgress.capture(a.player).encode();
            Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(encoded))).restore(b.player);
            assertEquals(4,Native950Environment.mode(b.player));Native950Environment.tick(b.player,false,0);assertLight(b.next(),0xffa570);
            for(byte[] bad:new byte[][]{null,{}, {1}, {1,6},{2,3},{1,-1},{1,3,0}}){
                Native950FeatureState.put(a.player,10,bad);assertEquals(0,Native950Environment.mode(a.player));
            }
        }
    }
    @Test public void inactiveOrDisconnectedPlayersCannotChangeOrPublishLighting() {
        try(Fixture f=new Fixture()){
            f.player.setActive(false);assertTrue(Native950Environment.command(f.player,new String[]{"night"}).startsWith("Enter"));
            assertEquals(0,Native950Environment.mode(f.player));Native950Environment.tick(f.player,true,0);assertNull(f.next());
            f.player.setActive(true);Native950FeatureState.put(f.player,10,new byte[]{1,5});f.channel.close();
            Native950Environment.tick(f.player,true,0);assertNull(f.next());
        }
    }
    private static void reject(Runnable action){try{action.run();fail("Invalid field accepted");}catch(IllegalArgumentException expected){}}
    private static void assertLight(Native950Packets.Packet p,int rgb){assertNotNull(p);byte[] b=p.payload();assertEquals(24,b.length);assertEquals(0xc3,b[7]&255);assertEquals(rgb,((b[9]&255)<<16)|((b[10]&255)<<8)|(b[11]&255));}
    private static final class Fixture implements AutoCloseable {
        final EmbeddedChannel channel=new EmbeddedChannel();final Player player=Player.createNative950("lighting-test",new WorldTile(3222,3222,0),channel);
        Fixture(){player.setActive(true);while(channel.readOutbound()!=null){}}
        Native950Packets.Packet next(){channel.flush();return channel.readOutbound();}
        @Override public void close(){Native950Environment.close(player);channel.finishAndReleaseAll();}
    }
}
