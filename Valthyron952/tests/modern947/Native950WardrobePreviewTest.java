package modern947;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;
public final class Native950WardrobePreviewTest {
 @Test public void selfModelPacketMatchesIndependentNative101Reader(){Native950Packets.Packet p=Native950Packets.playerModelSelf(1840,3);assertEquals(101,p.type().opcode());assertEquals(4,p.type().size());assertArrayEquals(new byte[]{0,3,7,48},p.payload());assertArrayEquals(new byte[]{101,0,3,7,48},p.frame(()->0));}
 @Test public void equippedPreviewKeepsItemsAndSuppressesOnlyCoveredBodyParts(){int[] equipment=new int[16];Arrays.fill(equipment,-1);equipment[0]=1038;equipment[3]=58486;int[] kits={3,14,18,26,34,38,42},colours={3,16,16,0,0,0,0,0,0,0};byte[] raw=Native950Packets.appearancePreview(true,kits,colours,equipment,(1<<8)|(1<<6)).payload();int at=1;int[] parts=new int[16];for(int i=0;i<16;i++){int shift=0,b;do{b=raw[at++]&255;parts[i]|=(b&127)<<shift;shift+=7;}while((b&128)!=0);}assertEquals(1038+2048,parts[0]);assertEquals(58486+2048,parts[3]);assertEquals(0,parts[6]);assertEquals(0,parts[8]);assertEquals(18+2,parts[4]);assertEquals(14+2,parts[11]);assertEquals(24,raw.length-at);assertEquals(0,raw[at]);assertEquals(0,raw[at+1]);assertEquals(0x0a,raw[raw.length-2]&255);assertEquals(0x8b,raw[raw.length-1]&255);assertEquals(1038,equipment[0]);assertEquals(58486,equipment[3]);}
 @Test public void unboundedPreviewInputsAreRejected(){int[] e=new int[16];Arrays.fill(e,-1);assertThrows(IllegalArgumentException.class,()->Native950Packets.appearancePreview(true,new int[7],new int[10],e,1<<16));assertThrows(IllegalArgumentException.class,()->Native950Packets.appearancePreview(true,new int[7],new int[10],new int[15],0));e[0]=-2;assertThrows(IllegalArgumentException.class,()->Native950Packets.appearancePreview(true,new int[7],new int[10],e,0));}
}
