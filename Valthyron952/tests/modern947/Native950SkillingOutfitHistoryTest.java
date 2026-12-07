package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Save compatibility and privilege boundaries for the outfit-wear history. */
public class Native950SkillingOutfitHistoryTest {
    @Test public void aliasesShareOnlyTheIntendedRole() {
        assertEquals(Native950SkillingOutfitHistory.role(24423),Native950SkillingOutfitHistory.role(24427));
        assertEquals(Native950SkillingOutfitHistory.role(10939),Native950SkillingOutfitHistory.role(10945));
        assertEquals(Native950SkillingOutfitHistory.role(31347),Native950SkillingOutfitHistory.role(34926));
        assertEquals(Native950SkillingOutfitHistory.role(29865),Native950SkillingOutfitHistory.role(32279));
        assertNotEquals(Native950SkillingOutfitHistory.role(24423),Native950SkillingOutfitHistory.role(24424));
        assertEquals(-1,Native950SkillingOutfitHistory.role(34215)); // owning an elite piece cannot unlock its base bonus
    }

    @Test public void saveRoundTripPreservesHistoryAndUnrelatedFields() throws Exception {
        long mask=(1L<<Native950SkillingOutfitHistory.role(24423))|(1L<<Native950SkillingOutfitHistory.role(21483));
        byte[] history=Native950SkillingOutfitHistory.encode(mask,4);
        Native950FeatureState state=Native950FeatureState.EMPTY.with(Native950SkillingOutfitHistory.TAG,history).with(65530,new byte[]{7,8,9});
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        state.encode(new DataOutputStream(bytes));
        Native950FeatureState decoded=Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
        assertArrayEquals(history,decoded.get(Native950SkillingOutfitHistory.TAG));
        assertEquals(mask,Native950SkillingOutfitHistory.mask(decoded.get(Native950SkillingOutfitHistory.TAG)));
        assertArrayEquals(new byte[]{7,8,9},decoded.get(65530));
    }

    @Test public void oldAndMalformedHistoriesNeverGrantBonuses() {
        assertFalse(Native950SkillingOutfitHistory.validSaved(null));
        assertFalse(Native950SkillingOutfitHistory.validSaved(new byte[9]));
        byte[] data=Native950SkillingOutfitHistory.encode(1,6);
        data[0]=2;
        assertFalse(Native950SkillingOutfitHistory.validSaved(data));
        assertEquals(0,Native950SkillingOutfitHistory.mask(data));
        data=Native950SkillingOutfitHistory.encode(1,6);data[9]=7;
        assertFalse(Native950SkillingOutfitHistory.validSaved(data));
        try { Native950SkillingOutfitHistory.encode(Long.MIN_VALUE,0); fail("Reserved roles accepted"); }
        catch (IllegalArgumentException expected) { }
    }

    @Test public void futureHistorySurvivesReadAndEquipmentRefresh() {
        EmbeddedChannel channel=new EmbeddedChannel();
        try {
            Player p=Player.createNative950("outfit-history",new WorldTile(3217,3258,0),channel);
            assertFalse(Native950SkillingOutfitHistory.wasWorn(p,24423));
            byte[] future={2,5,4,3};
            Native950FeatureState.put(p,Native950SkillingOutfitHistory.TAG,future);
            Native950SkillingOutfitHistory.recordWorn(p);
            assertFalse(Native950SkillingOutfitHistory.wasWorn(p,24423));
            assertEquals(0,Native950SkillingOutfitHistory.goldenPeak(p));
            assertArrayEquals(future,Native950FeatureState.stored(p).get(Native950SkillingOutfitHistory.TAG));
        } finally {channel.finishAndReleaseAll();}
    }
}
