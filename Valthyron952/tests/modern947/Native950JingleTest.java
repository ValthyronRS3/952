package modern947;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import static org.junit.Assert.*;
/** Literals derived from parser14010a410, independently of the current writer. */
public final class Native950JingleTest {
    @Test public void jingleUsesItsOwnFixedWidthAndTransforms() {
        assertEquals(105,Native950Protocol.ServerPacket.MUSIC_JINGLE.opcode());
        assertEquals(5,Native950Protocol.ServerPacket.MUSIC_JINGLE.size());
        assertArrayEquals(new byte[]{105,0x56,0x78,0x12,0x34,127},Native950Packets.musicJingle(0x12345678,255).frame(()->0));
        assertArrayEquals(new byte[]{0,(byte)148,0,0,(byte)128},Native950Packets.musicJingle(148,0).payload());
        assertArrayEquals(new byte[]{0,0,0,0,0},Native950Packets.musicJingle(0,128).payload());
    }
    @Test public void encryptedMusicAndJingleFramesStayIndependent() {
        int[] seed={9,5,0,3};Native950Isaac cipher=new Native950Isaac(seed);
        EmbeddedChannel channel=new EmbeddedChannel(new Native950GameTransport(()->0,new Native950Isaac(seed),Thread.currentThread()));
        try {
            channel.writeAndFlush(Native950Packets.music(36067,255));channel.writeAndFlush(Native950Packets.musicJingle(148,255));
            int[] opcodes={107,105};byte[][] bodies={{0,0,(byte)140,(byte)227,(byte)129},{0,(byte)148,0,0,127}};
            for(int i=0;i<2;i++){ByteBuf bytes=channel.readOutbound();try{assertEquals(opcodes[i],(bytes.readUnsignedByte()-cipher.getAsInt())&255);
                byte[] body=new byte[5];bytes.readBytes(body);assertArrayEquals(bodies[i],body);assertFalse(bytes.isReadable());}finally{bytes.release();}}
        }finally{channel.finishAndReleaseAll();}
    }
    @Test public void invalidArchivesAndVolumesCannotReachTheWire() {
        assertThrows(IllegalArgumentException.class,()->Native950Packets.musicJingle(-1,255));
        assertThrows(IllegalArgumentException.class,()->Native950Packets.musicJingle(148,-1));
        assertThrows(IllegalArgumentException.class,()->Native950Packets.musicJingle(148,256));
    }
}
