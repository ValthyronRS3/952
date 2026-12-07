package com.rs.game.player.client;

import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import static org.junit.Assert.*;

public class Native950PlayerOptionsTest {
    @Test public void otherPlayerModelMatchesNative37Reader() {
        Native950Packets.Packet packet=Native950Packets.playerModelOther(1831,10,0x1234,0x56789abc);
        assertEquals(37,packet.type().opcode());
        assertArrayEquals(new byte[]{(byte)0x9a,(byte)0xbc,0x56,0x78,0x34,0x12,7,0x27,0,10},packet.payload());
    }
    @Test public void publishesVerifiedFollowAndExamineSlotsWithoutOverwritingTrade() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Native950PlayerOptions.advertise(channel);
            channel.flush();
            Native950Packets.Packet follow = channel.readOutbound(), examine = channel.readOutbound();
            assertEquals("PLAYER_OPTION", follow.type().name());
            assertArrayEquals(new byte[]{(byte)128,'F','o','l','l','o','w',0,(byte)254,(byte)255,127}, follow.payload());
            assertArrayEquals(new byte[]{(byte)128,'E','x','a','m','i','n','e',0,(byte)251,(byte)255,127}, examine.payload());
            assertNull(channel.readOutbound());
        } finally { channel.finishAndReleaseAll(); }
    }
    @Test public void clicksDecodeToTheAdvertisedOperationsAndExactPlayerIndex() {
        byte[] bytes = {52, 2, (byte)128};
        Native950Actions.PlayerAction follow = (Native950Actions.PlayerAction) Native950Actions.decode(46, bytes);
        Native950Actions.PlayerAction examine = (Native950Actions.PlayerAction) Native950Actions.decode(37, bytes);
        assertEquals(Native950PlayerOptions.FOLLOW, follow.option());
        assertEquals(Native950PlayerOptions.EXAMINE, examine.option());
        assertEquals(564, follow.index());
        assertEquals(564, examine.index());
        assertNull(Native950Actions.decode(46, new byte[]{-1,-1,(byte)128}));
    }
}
