package modern947;

import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950InboundDecoder;
import com.rs.network.protocol.modern950.Native950SocialActions;
import com.rs.network.protocol.modern950.Native950SocialPackets;
import com.rs.network.protocol.modern950.Native950Packets.Packet;
import com.rs.network.modern.Native950Isaac;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

/** Literal native-reader/sender fixtures, incremental encrypted framing and malformed boundaries. */
public final class Native950SocialPacketsTest {
    private static final String HUFFMAN_TABLE_HEX =
            "1616161616161516161416161615161616161616161616161616161616161616"
            + "03081610161011070d0d0d10070a06100a0b0c0c0c0c0d0d0e0e0b0e130f1108"
            + "0b090a0a0a0a0b0a09070c0b0a0a090a0a0c0a09080c0c090e080c111011160d"
            + "150407060503060605040a0705060404060a0504040507060a060a1613160e16"
            + "1616161616161616161616161616161616161616161616161616161616161616"
            + "1616161616161616161616161616161616161616161616161616161616161616"
            + "1616161616161616161616161616161616161616161616161616161616161616"
            + "1616161616161616161616161616161616161616161616151615161616151616";
    @Before public void codec() { Native950Actions.installHuffman(hex(HUFFMAN_TABLE_HEX)); }
    @After public void reset() { Native950Actions.resetHuffman(); }

    @Test public void friendDeltaOfflineOnlineAndLoadedLiteralFrames() {
        assertArrayEquals(hex("03 0000"), Native950SocialPackets.friends(Collections.emptyList()).frame(() -> 0));
        assertArrayEquals(hex("03 000b 00 426f6200 00 0000 00 00 00"),
                Native950SocialPackets.friend("Bob", 0).frame(() -> 0));
        assertArrayEquals(hex("03 0018 00 426f6200 00 0001 00 00 576f726c64203100 00 00000000 00"),
                Native950SocialPackets.friend("Bob", 1).frame(() -> 0));
        byte[] both = Native950SocialPackets.friends(Arrays.asList(
                new Native950SocialPackets.Friend("Bob", 0), new Native950SocialPackets.Friend("Ana", 1))).payload();
        assertEquals(35, both.length);
        assertEquals(0, both[11]);
        invalid(() -> Native950SocialPackets.friend("Bob", -1));
        invalid(() -> Native950SocialPackets.friend("Bob", 65536));
        invalid(() -> Native950SocialPackets.friend("1234567890123", 1));
    }
    @Test public void permanentAndTemporaryIgnoreRowsHaveNoCountPrefix() {
        assertArrayEquals(hex("0a 0000"), Native950SocialPackets.ignores(Collections.emptyList()).frame(() -> 0));
        assertArrayEquals(hex("0a 0007 00 426f6200 00 00"),
                Native950SocialPackets.ignores(Collections.singletonList("Bob")).frame(() -> 0));
        assertArrayEquals(hex("0a 0007 02 426f6200 00 00"),
                Native950SocialPackets.ignore("Bob", true).frame(() -> 0));
        invalid(() -> Native950SocialPackets.ignore("A\0B", false));
        invalid(() -> Native950SocialPackets.ignores(Collections.nCopies(401, "Bob")));
    }
    @Test public void filtersUseNativeByteOrderAndPublicTransform() {
        for (int privacy = 0; privacy <= 2; privacy++)
            assertArrayEquals(new byte[] {40, (byte) privacy}, Native950SocialPackets.privateFilter(privacy).frame(() -> 0));
        assertArrayEquals(hex("3e 02 7d"), Native950SocialPackets.chatFilters(3, 2).frame(() -> 0));
        invalid(() -> Native950SocialPackets.privateFilter(3));
        invalid(() -> Native950SocialPackets.chatFilters(4, 0));
        invalid(() -> Native950SocialPackets.chatFilters(0, -1));
    }
    @Test public void privateEchoAndReceiveHaveIndependentLiteralHuffmanBodies() {
        assertArrayEquals(hex("0f 0007 426f6200 02 8480"), Native950SocialPackets.privateEcho("Bob", "hi").frame(() -> 0));
        assertArrayEquals(hex("4e 000e 00 426f6200 1234 56789a 00 02 8480"),
                Native950SocialPackets.privateReceived("Bob", 0x123456789aL, "hi").frame(() -> 0));
        assertArrayEquals(hex("4e 000e 00 426f6200 1234 56789a 02 02 8480"),
                Native950SocialPackets.privateReceived("Bob", 0x123456789aL, "hi", 2).frame(() -> 0));
        assertArrayEquals(hex("0b 0db8c70fd958a8"), Native950Actions.encodeHuffman("Hello world"));
        invalid(() -> Native950SocialPackets.privateReceived("Bob", -1, "hi"));
        invalid(() -> Native950SocialPackets.privateReceived("Bob", 0x10000000000L, "hi"));
        invalid(() -> Native950SocialPackets.privateEcho("Bob", "bad\0value"));
        invalid(() -> Native950SocialPackets.privateEcho("Bob", "\u2603"));
    }
    @Test public void huffmanSmartBoundaryAndExpandedEscapedMessageRoundTrip() {
        for (int length : new int[] {0, 1, 127, 128, 256, 1536}) {
            char[] chars = new char[length]; Arrays.fill(chars, 'h'); String text = new String(chars);
            Packet packet = Native950SocialPackets.privateEcho("Bob", text);
            Native950Actions.PrivateChatAction decoded = (Native950Actions.PrivateChatAction) Native950Actions.decode(72, packet.payload());
            assertNotNull(decoded); assertEquals(text, decoded.text()); assertEquals("Bob", decoded.recipient());
            assertEquals(length < 128 ? length : 128 | (length >>> 8), packet.payload()[4] & 255);
        }
        char[] longText = new char[1537]; Arrays.fill(longText, 'x');
        invalid(() -> Native950SocialPackets.privateEcho("Bob", new String(longText)));
    }
    @Test public void nativeMutationAndFilterFramesAtEveryTcpSplitWithIsaac() {
        // Each variable length belongs to transport, not the decoded body. Zero-ISAAC native literals:
        byte[] wire = hex("04 04 426f6200 32 04 416e6100 6f 05 546f6d00 01 01 04 426f6200 74 03 02 01 68");
        // Last byte 104 is an empty keepalive; one ISAAC word per client opcode.
        int[] positions = {0, 6, 12, 19, 25, 29};
        for (int split = 0; split <= wire.length; split++) {
            Native950Isaac send = new Native950Isaac(new int[] {17, 99, 4, 23});
            Native950Isaac receive = new Native950Isaac(new int[] {17, 99, 4, 23});
            byte[] encrypted = wire.clone();
            for (int position : positions) encrypted[position] += send.getAsInt();
            Native950InboundDecoder decoder = new Native950InboundDecoder(receive::getAsInt);
            List<Native950InboundDecoder.Frame> frames = new ArrayList<>();
            frames.addAll(decoder.feed(Arrays.copyOfRange(encrypted, 0, split)));
            frames.addAll(decoder.feed(Arrays.copyOfRange(encrypted, split, encrypted.length)));
            assertEquals(6, frames.size());
            assertMutation(frames.get(0), Native950SocialActions.Kind.ADD_FRIEND, "Bob", false);
            assertMutation(frames.get(1), Native950SocialActions.Kind.REMOVE_FRIEND, "Ana", false);
            assertMutation(frames.get(2), Native950SocialActions.Kind.ADD_IGNORE, "Tom", true);
            assertMutation(frames.get(3), Native950SocialActions.Kind.REMOVE_IGNORE, "Bob", false);
            Native950SocialActions.Filters filters = (Native950SocialActions.Filters) Native950Actions.decode(frames.get(4));
            assertEquals(3, filters.publicChat()); assertEquals(2, filters.privateChat()); assertEquals(1, filters.trade());
            assertTrue(Native950Actions.decode(frames.get(5)) instanceof Native950Actions.KeepAliveAction);
        }
    }
    @Test public void malformedSocialBodiesFailWithoutAcceptingTrailingFields() {
        for (int op : new int[] {1, 4, 50}) {
            assertNull(Native950Actions.decode(op, hex("426f62")));
            assertNull(Native950Actions.decode(op, hex("426f6200 01")));
            assertNull(Native950Actions.decode(op, hex("426f6200 00")));
            assertNull(Native950Actions.decode(op, hex("8100")));
            assertNotNull(Native950Actions.decode(op, hex("00"))); // semantic rejection belongs to world
        }
        assertNull(Native950Actions.decode(111, hex("426f6200")));
        assertNull(Native950Actions.decode(111, hex("426f6200 02")));
        assertNull(Native950Actions.decode(116, hex("0000")));
        assertNull(Native950Actions.decode(116, hex("00000000")));
        assertNotNull(Native950Actions.decode(116, hex("ffffff"))); // bounded by world, not disconnect
    }
    private static void assertMutation(Native950InboundDecoder.Frame frame, Native950SocialActions.Kind kind, String name, boolean temporary) {
        Native950SocialActions.Mutation value = (Native950SocialActions.Mutation) Native950Actions.decode(frame);
        assertEquals(kind, value.kind()); assertEquals(name, value.name()); assertEquals(temporary, value.temporary());
    }
    private static byte[] hex(String text) {
        text = text.replaceAll("\\s", ""); byte[] bytes = new byte[text.length() / 2];
        for (int i = 0; i < bytes.length; i++) bytes[i] = (byte) Integer.parseInt(text.substring(2 * i, 2 * i + 2), 16);
        return bytes;
    }
    private static void invalid(Runnable action) {
        try { action.run(); fail("invalid input accepted"); } catch (IllegalArgumentException expected) { }
    }
}
