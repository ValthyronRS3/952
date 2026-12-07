package modern950;
import com.rs.network.protocol.modern950.Native950HousingActions;
import com.rs.network.protocol.modern950.Native950HousingPackets;
import com.rs.network.protocol.modern950.Native950Protocol;
import org.junit.Test;
import static org.junit.Assert.*;
/** Literal fixtures independently derived from paired WIN64 instructions, not production writers. */
public class Native950HousingWireTest {
    private static byte[] bytes(String hex){byte[] a=new byte[hex.length()/2];for(int i=0;i<a.length;i++)a[i]=(byte)Integer.parseInt(hex.substring(i*2,i*2+2),16);return a;}
    @Test public void nativePlacement128FiveByteFixture(){Native950HousingActions.Placement p=Native950HousingActions.decode(bytes("832423b94c"));assertEquals(3217,p.x);assertEquals(3257,p.y);assertEquals(2,p.plane);assertEquals(3,p.rotation);}
    @Test public void zeroAndMaximumCoordinates(){Native950HousingActions.Placement p=Native950HousingActions.decode(bytes("8000000000"));assertEquals(0,p.x);assertEquals(0,p.y);assertEquals(0,p.rotation);p=Native950HousingActions.decode(bytes("83ff3fffff"));assertEquals(16383,p.x);assertEquals(16383,p.y);assertEquals(3,p.plane);}
    @Test(expected=IllegalArgumentException.class)public void refusesExtraBytes(){Native950HousingActions.decode(bytes("800000000000"));}
    @Test(expected=IllegalArgumentException.class)public void refusesInvalidRotation(){Native950HousingActions.decode(bytes("8400000000"));}
    @Test(expected=IllegalArgumentException.class)public void refusesCoordinateReservedBits(){Native950HousingActions.decode(bytes("8000c00000"));}
    @Test public void previewSetupMatchesNativeReader(){assertArrayEquals(bytes("3351000081800c2023fd232bccaf"),Native950HousingPackets.setup(true,3200,3200,2,3247,3247,2,3).payload());assertEquals(216,Native950HousingPackets.setup(true,0,0,0,0,0,0,0).type().opcode());assertEquals(14,Native950Protocol.ServerPacket.HOUSING_PREVIEW_SETUP.size());}
    @Test public void previewFurnitureMatchesNativeReader(){assertArrayEquals(bytes("7d021b61000256"),Native950HousingPackets.object(138081,10,2,-2,3).payload());assertEquals(135,Native950HousingPackets.object(138081,10,2,-2,3).type().opcode());assertEquals(-1,Native950Protocol.ServerPacket.HOUSING_PREVIEW_LOC.size());}
    @Test public void disableAndClearAreNativePackets(){assertArrayEquals(bytes("3351000080000000000000000000"),Native950HousingPackets.setup(false,0,0,0,0,0,0,0).payload());assertEquals(131,Native950HousingPackets.clear().type().opcode());assertEquals(0,Native950HousingPackets.clear().payload().length);}
    @Test(expected=IllegalArgumentException.class)public void refusesUnencodableOffset(){Native950HousingPackets.object(138081,10,0,-128,0);}
    @Test(expected=IllegalArgumentException.class)public void refusesExtendedTransformWithoutBody(){Native950HousingPackets.object(138081,32,0,0,0);}
}
