package modern947;

import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Actions.ItemOnGroundItemAction;
import com.rs.network.protocol.modern950.Native950Actions.ItemOnPlayerAction;
import com.rs.network.protocol.modern950.Native950Protocol;
import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * SKILLS11P2 magic: framing of the two selected-component target frames derived from the 950 client for Magic HUD
 * spell targeting - 112 (ground item, sender 0x1400e5d80) and 102 (player, sender 0x1400e6a60). Fixtures are written
 * byte by byte from the writers' store order (see Native950Actions.decodeItemOnGroundItem / decodeItemOnPlayer).
 */
public final class Native950SpellTargetFramesTest {
    @Test public void groundItemTargetAsymmetricFixture() {
        // x 0x1234 LE; flags mod|flag2 = 3 negated; slot 0x2345 BE+128; item 0x56789a LE; y 0x3456 BE; hash BE; ground [i>>8,i>>16,i].
        ItemOnGroundItemAction a = (ItemOnGroundItemAction) Native950Actions.decode(112,
                hex("34 12 fd 23 c5 9a 78 56 34 56 89 ab cd ef 0b 0a 0c"));
        assertNotNull(a);
        assertEquals(0x1234, a.x()); assertEquals(0x3456, a.y());
        assertEquals(1, a.modifier()); assertEquals(1, a.secondFlag());
        assertEquals(0x2345, a.sourceSlot()); assertEquals(0x56789a, a.sourceItemId());
        assertEquals(0x89abcdef, a.sourceHash()); assertEquals(0x0a0b0c, a.groundItemId());
    }
    @Test public void telekineticGrabFromTheMagicHudOnLogs() {
        // 1461:1 slot 32 (Telekinetic Grab), no selected item, logs 1511 at 3222,3218.
        ItemOnGroundItemAction a = (ItemOnGroundItemAction) Native950Actions.decode(112,
                hex("96 0c 00 00 a0 ff ff ff 0c 92 05 b5 00 01 05 00 e7"));
        assertEquals(1461, a.sourceInterfaceId()); assertEquals(1, a.sourceComponentId()); assertEquals(32, a.sourceSlot());
        assertEquals(-1, a.sourceItemId()); assertEquals(1511, a.groundItemId());
        assertEquals(3222, a.x()); assertEquals(3218, a.y()); assertEquals(0, a.modifier()); assertEquals(0, a.secondFlag());
    }
    @Test public void playerTargetAsymmetricFixture() {
        ItemOnPlayerAction a = (ItemOnPlayerAction) Native950Actions.decode(102, hex("ff 01 a3 23 c5 56 78 9a cd ef 89 ab"));
        assertNotNull(a);
        assertEquals(1, a.modifier()); assertEquals(0x0123, a.index());
        assertEquals(0x2345, a.sourceSlot()); assertEquals(0x56789a, a.sourceItemId()); assertEquals(0x89abcdef, a.sourceHash());
    }
    @Test public void healOtherFromTheMagicHudOnPlayerTwo() {
        ItemOnPlayerAction a = (ItemOnPlayerAction) Native950Actions.decode(102, hex("00 00 82 00 13 ff ff ff 00 01 05 b5"));
        assertEquals(2, a.index()); assertEquals(0, a.modifier()); assertEquals(147, a.sourceSlot());
        assertEquals(-1, a.sourceItemId()); assertEquals(1461, a.sourceInterfaceId()); assertEquals(1, a.sourceComponentId());
    }
    @Test public void sizesAgreeWithTheClientDescriptorTableAndBothAreDerived() {
        assertEquals(17, Native950Protocol.clientSize(112));
        assertEquals(12, Native950Protocol.clientSize(102));
        for (int opcode : new int[] {112, 102}) {
            assertTrue(Native950Actions.isImplemented(opcode));
            assertNull(Native950Actions.underivedReason(opcode));
            Native950Actions.requireDerived(opcode);
            assertTrue(Arrays.binarySearch(Native950Actions.implementedOpcodes(), opcode) >= 0);
        }
    }
    @Test public void malformedFramesNeverBecomeActions() {
        for (int opcode : new int[] {112, 102}) {
            int size = Native950Protocol.clientSize(opcode);
            assertNull(Native950Actions.decode(opcode, null));
            assertNull(Native950Actions.decode(opcode, new byte[size - 1]));
            assertNull(Native950Actions.decode(opcode, new byte[size + 1]));
        }
        byte[] ground = hex("00 00 00 00 80 ff ff ff 00 00 00 00 00 00 00 00 00");
        assertNotNull(Native950Actions.decode(112, ground));
        ground[2] = (byte) 0xfb; assertNull("flags above 3", Native950Actions.decode(112, ground)); ground[2] = 0;
        ground[1] = 0x40; assertNull("x above 16383", Native950Actions.decode(112, ground)); ground[1] = 0;
        ground[8] = 0x40; assertNull("y above 16383", Native950Actions.decode(112, ground));
        byte[] player = hex("00 00 80 00 80 ff ff ff 00 00 00 00");
        assertNotNull(Native950Actions.decode(102, player));
        player[0] = 2; assertNull("modifier is 0 or 1", Native950Actions.decode(102, player)); player[0] = 0;
        player[1] = (byte) 0xff; player[2] = 0x7f; assertNull("index 65535", Native950Actions.decode(102, player));
    }
    @Test public void theNpcTargetOfTheSameSizeIsNotConfusedWithThePlayerTarget() {
        // 19 and 102 are both size 12 but lay out differently: 19 = index BE, item LE, modifier at b5.
        byte[] frame = hex("00 00 82 00 13 ff ff ff 00 01 05 b5");
        assertTrue(Native950Actions.decode(102, frame) instanceof ItemOnPlayerAction);
        assertFalse(Native950Actions.decode(19, frame) instanceof ItemOnPlayerAction);
    }
    private static byte[] hex(String s) {
        String[] w = s.split(" "); byte[] r = new byte[w.length];
        for (int i = 0; i < w.length; i++) r[i] = (byte) Integer.parseInt(w[i], 16);
        return r;
    }
}
