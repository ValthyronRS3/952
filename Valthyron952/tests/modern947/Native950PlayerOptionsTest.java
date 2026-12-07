package modern947;

import com.rs.game.player.client.Native950Viewport;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950PlayerInfo;
import com.rs.network.protocol.modern950.Native950PlayerInfo.Actor;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import static org.junit.Assert.*;

/** Literal950 client parser fixtures; no expected bytes are built using the writer under test. */
public final class Native950PlayerOptionsTest {
    @Test public void tradeLabelUsesCurrentFieldTransformsAndFrameWidth() {
        byte[] expected={99,15,(byte)128,84,114,97,100,101,32,119,105,116,104,0,(byte)252,(byte)255,127};
        assertArrayEquals(expected,Native950Packets.playerOption("Trade with",4,false,-1).frame(()->0));
    }
    @Test public void priorityCursorAndClearingHaveLiteralEncodings() {
        assertArrayEquals(new byte[]{127,88,0,(byte)248,0x12,(byte)0xb4},Native950Packets.playerOption("X",8,true,0x1234).payload());
        assertArrayEquals(new byte[]{(byte)128,110,117,108,108,0,(byte)255,(byte)255,127},Native950Packets.playerOption("Null",1,false,-1).payload());
        assertArrayEquals(Native950Packets.playerOption("null",1,false,-1).payload(),Native950Packets.playerOption(null,1,false,-1).payload());
    }
    @Test public void actualIsaacTransportPreservesTheCompleteLiteralBody() {
        int[] seed={9,5,0,2};EmbeddedChannel channel=new EmbeddedChannel(new Native950GameTransport(()->0,new Native950Isaac(seed),Thread.currentThread()));
        Native950Isaac decoder=new Native950Isaac(seed);
        try {
            channel.writeAndFlush(Native950Packets.playerOption("Trade with",4,false,-1));
            channel.writeAndFlush(Native950Packets.playerOption("null",4,false,-1));
            for(byte[] expected:new byte[][]{{(byte)128,84,114,97,100,101,32,119,105,116,104,0,(byte)252,(byte)255,127},{(byte)128,110,117,108,108,0,(byte)252,(byte)255,127}}) {
                ByteBuf wire=channel.readOutbound();try {
                    assertEquals(99,(wire.readUnsignedByte()-decoder.getAsInt())&255);assertEquals(expected.length,wire.readUnsignedByte());
                    byte[] body=new byte[expected.length];wire.readBytes(body);assertArrayEquals(expected,body);assertFalse(wire.isReadable());
                }finally{wire.release();}
            }
        }finally{channel.finishAndReleaseAll();}
    }
    @Test public void invalidWireClaimsFailClosed() {
        for(int slot:new int[]{-1,0,9,10,255})assertThrows(IllegalArgumentException.class,()->Native950Packets.playerOption("X",slot,false,-1));
        for(int cursor:new int[]{-2,65535,65536})assertThrows(IllegalArgumentException.class,()->Native950Packets.playerOption("X",4,false,cursor));
        assertThrows(IllegalArgumentException.class,()->Native950Packets.playerOption("a\0b",4,false,-1));
        assertThrows(IllegalArgumentException.class,()->Native950Packets.playerOption("\u2603",4,false,-1));
        assertThrows(IllegalArgumentException.class,()->Native950Packets.playerOption(new String(new char[251]).replace('\0','x'),4,false,-1));
    }
    @Test public void visibleIndexMustMatchThePublishedOccupancyIdentity() {
        Native950Viewport view=new Native950Viewport(1);Actor[] actors=new Actor[Native950PlayerInfo.SLOTS];
        actors[1]=Actor.builder(1,3200,3200,0).identity(11).build();actors[2]=Actor.builder(2,3201,3200,0).identity(22).build();
        assertFalse(view.tracks(2,22));view.initialScene(actors,7,0,0,0);view.frame(actors);
        assertTrue(view.tracks(2,22));assertFalse(view.tracks(2,23));assertFalse(view.tracks(2,0));assertFalse(view.tracks(-1,22));assertFalse(view.tracks(2048,22));
        actors[2]=Actor.builder(2,3201,3200,0).identity(23).build();
        assertFalse(view.tracks(2,23));view.frame(actors);assertFalse(view.tracks(2,22));assertFalse(view.tracks(2,23));
        view.frame(actors);assertTrue(view.tracks(2,23));
    }
}
