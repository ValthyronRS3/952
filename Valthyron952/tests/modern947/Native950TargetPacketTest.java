package modern947;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import org.junit.Test;
import static org.junit.Assert.*;

public final class Native950TargetPacketTest {
    @Test public void activeNpcContextHasLiteral950BodyAndFixedFraming(){
        Native950Packets.Packet p=Native950Packets.openSubActiveNpc(1488,4,1490,true,0x1234);
        assertEquals(ServerPacket.IF_OPENSUB_ACTIVE_NPC,p.type());assertEquals(42,p.type().opcode());assertEquals(25,p.type().size());
        assertArrayEquals(hex("00 00 00 00 12 b4 d2 05 00 00 00 00 d0 05 04 00 00 00 00 00 00 00 00 00 ff"),p.payload());
        assertArrayEquals(hex("2a 00 00 00 00 12 b4 d2 05 00 00 00 00 d0 05 04 00 00 00 00 00 00 00 00 00 ff"),p.frame(()->0));
    }
    @Test public void upperIndexAndZeroTypeAreRepresentable(){
        byte[] body=Native950Packets.openSubActiveNpc(65535,65535,65535,false,65534).payload();
        assertEquals(255,body[4]&255);assertEquals(126,body[5]&255);assertEquals(0,body[24]);
    }
    @Test public void npcSentinelCannotBecomeAnActiveContext(){
        try{Native950Packets.openSubActiveNpc(1488,4,1490,true,65535);fail();}catch(IllegalArgumentException expected){}
        try{Native950Packets.openSubActiveNpc(1488,4,1490,true,-1);fail();}catch(IllegalArgumentException expected){}
    }
    private static byte[] hex(String value){String[] parts=value.split(" ");byte[] out=new byte[parts.length];
        for(int i=0;i<out.length;i++)out[i]=(byte)Integer.parseInt(parts[i],16);return out;}
}
