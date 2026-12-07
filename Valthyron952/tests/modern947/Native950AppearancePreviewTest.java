package modern947;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import static org.junit.Assert.*;
public final class Native950AppearancePreviewTest {
    private static final int[] KITS={3,14,18,26,34,38,42},COLOURS={3,16,16,0,0,0,0,0,0,0};
    private static byte[] hex(String s){s=s.replace(" ","");byte[] b=new byte[s.length()/2];for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(s.substring(i*2,i*2+2),16);return b;}
    @Test public void previewIsGenderThenNakedNativeLookWithoutPlayerMaskPrefixOrName() {
        assertArrayEquals(hex("00 00000000 14 00 1c 28 05 24 2c 10 00000000 0000 03101000000000000000 00000000000000000000 0a8b"),Native950Packets.appearancePreview(true,KITS,COLOURS).payload());
        assertArrayEquals(hex("01 00000000 3b 00 43 4f 32 46 52 00 00000000 0000 03101000000000000000 00000000000000000000 0a8b"),Native950Packets.appearancePreview(false,new int[]{48,-1,57,65,68,77,80},COLOURS).payload());
    }
    @Test public void kitVarintsDoNotBecomeLegacyShortsOrItems() {
        int[] kits=KITS.clone();kits[2]=866;byte[] p=Native950Packets.appearancePreview(true,kits,COLOURS).payload();
        assertEquals(0xe4,p[5]&255);assertEquals(6,p[6]&255);
        kits[2]=2045;p=Native950Packets.appearancePreview(true,kits,COLOURS).payload();assertEquals(0xff,p[5]&255);assertEquals(15,p[6]&255);
        kits[2]=2046;assertThrows(IllegalArgumentException.class,()->Native950Packets.appearancePreview(true,kits,COLOURS));
        kits[2]=-2;assertThrows(IllegalArgumentException.class,()->Native950Packets.appearancePreview(true,kits,COLOURS));
        int[] bad=COLOURS.clone();bad[3]=256;assertThrows(IllegalArgumentException.class,()->Native950Packets.appearancePreview(true,KITS,bad));
        assertThrows(IllegalArgumentException.class,()->Native950Packets.appearancePreview(true,new int[6],COLOURS));
    }
    @Test public void encryptedPreviewUsesSmart163OpcodeAndUnsignedShortLength() {
        int[] seed={9,5,0,6};Native950Isaac cipher=new Native950Isaac(seed);
        EmbeddedChannel channel=new EmbeddedChannel(new Native950GameTransport(()->0,new Native950Isaac(seed),Thread.currentThread()));
        try{channel.writeAndFlush(Native950Packets.appearancePreview(true,KITS,COLOURS));ByteBuf b=channel.readOutbound();try {
            assertEquals(128,(b.readUnsignedByte()-cipher.getAsInt())&255);assertEquals(163,(b.readUnsignedByte()-cipher.getAsInt())&255);
            assertEquals(41,b.readUnsignedShort());assertEquals(41,b.readableBytes());assertEquals(0,b.readUnsignedByte());
        }finally{b.release();}}finally{channel.finishAndReleaseAll();}
    }
}
