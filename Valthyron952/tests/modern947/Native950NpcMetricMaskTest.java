package modern947;

import com.rs.network.protocol.modern950.Native950NpcMasks;
import com.rs.network.protocol.modern950.Native950NpcMasks.Update;
import org.junit.Test;
import static org.junit.Assert.*;

/** Literal expectations derive from native950 parser120E96, not a matching decoder. */
public final class Native950NpcMetricMaskTest {
    @Test public void modernLifePointsUseIndependentCurrentAndMaximumFields() {
        // Bit19 -> header10 20 08; count1; index3+128; current0x12345678 LE;
        // maximum0xabcdef consumes high,low,middle under selector2.
        assertArrayEquals(hex("00 00 10 20 08 01 83 78 56 34 12 ab ef cd"),
                Native950NpcMasks.maskBlock(new Update().metric(3, 0x12345678, 0xabcdef)));
    }
    @Test public void metricPrecedesNameAndFaceRatherThanSortingByMaskBit() {
        assertArrayEquals(hex("00 00 90 20 0c 01 83 10 27 00 00 00 20 4e 4e 00 00 03 05 00"),
                Native950NpcMasks.maskBlock(new Update().name("N").faceCoordinate(1,2).metric(3,10000,20000)));
    }
    @Test public void repeatedIndexReplacesOnlyThatMetric() {
        assertArrayEquals(hex("00 00 10 20 08 02 80 01 00 00 00 00 02 00 83 03 00 00 00 00 04 00"),
                Native950NpcMasks.maskBlock(new Update().metric(3,99,99).metric(0,1,2).metric(3,3,4)));
    }
    @Test public void rejectsClientArrayOverflowBeforeEncoding() {
        reject(7,1,1);reject(-1,1,1);reject(3,-1,1);reject(3,1,-1);reject(3,1,0x1000000);
    }
    private static void reject(int index,int current,int maximum){
        try {new Update().metric(index,current,maximum);fail("Invalid actor metric accepted");}
        catch(IllegalArgumentException expected){}
    }
    private static byte[] hex(String value){
        String[] parts=value.split(" ");byte[] out=new byte[parts.length];
        for(int i=0;i<out.length;i++)out[i]=(byte)Integer.parseInt(parts[i],16);
        return out;
    }
}
