package modern950;
import com.rs.network.protocol.modern950.*;
import org.junit.Test;import static org.junit.Assert.*;
public class Native950ComponentValueActionsTest {
    private static byte[] bytes(String h){byte[] b=new byte[h.length()/2];for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(h.substring(i*2,i*2+2),16);return b;}
    @Test public void houseArrivalLiteral(){Native950ComponentValueActions.Selection a=Native950ComponentValueActions.decode(bytes("00010000310113006d017f"));assertEquals(365,a.interfaceId());assertEquals(19,a.componentId());assertEquals(12545,a.slot);assertEquals(1,a.value);assertTrue(a.selected);assertEquals(11,Native950Protocol.clientSize(124));assertTrue(Native950Actions.decode(124,bytes("00010000310113006d017f")) instanceof Native950ComponentValueActions.Selection);}
    @Test public void signedValueAndStaticSlot(){Native950ComponentValueActions.Selection a=Native950ComponentValueActions.decode(bytes("ffffffffffff13006d0180"));assertEquals(-1,a.value);assertEquals(-1,a.slot);assertFalse(a.selected);}
    @Test public void malformedIsRejectedWithoutDisconnect(){assertNull(Native950Actions.decode(124,bytes("00010000310113006d01")));assertNull(Native950Actions.decode(124,bytes("00010000310113006d017e")));assertNull(Native950Actions.decode(124,null));}
    @Test public void endianFixture(){Native950ComponentValueActions.Selection a=Native950ComponentValueActions.decode(bytes("567812343456efcdab897f"));assertEquals(0x12345678,a.value);assertEquals(0x3456,a.slot);assertEquals(0x89abcdef,a.hash);}
}
