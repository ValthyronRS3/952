package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.utils.Utils;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.*;
import org.junit.*;
import static org.junit.Assert.*;

/** Online-time progression, offline pause, opaque save compatibility and death/reset persistence. */
public class Native950FiremakingStateTest {
    private EmbeddedChannel channel;
    private Player p;
    @Before public void setUp() {
        channel=new EmbeddedChannel();
        p=Player.createNative950("firemaking-state",new WorldTile(3217,3258,0),channel);
    }
    @After public void close() {channel.finishAndReleaseAll();}

    @Test public void onlineTimeElapsesButAWeekOfflineDoesNot() {
        long start=1700000000000L;
        Native950FiremakingState.restore(p,Native950FiremakingState.encode(300000,4),start);
        byte[] saved=Native950FiremakingState.capture(p,start+12345);
        Native950FireSpirit.forget(p);
        long login=start+7L*86400000L;
        Native950FiremakingState.restore(p,saved,login);
        assertEquals(287655,Native950FiremakingBoosts.firelighterMillis(p,login));
        assertEquals(280000,Native950FiremakingBoosts.firelighterMillis(p,login+7655));
        assertEquals(4,Native950FireSpirit.boostedLogs(p));
        assertEquals(1.5,Native950FireSpirit.consumeBoost(p),0);
        assertEquals(3,Native950FireSpirit.boostedLogs(p));
        assertEquals(0,Native950FiremakingBoosts.firelighterMillis(p,login+300000));
    }

    @Test public void characterFeatureRoundTripRestoresCurrentRemainingTime() throws Exception {
        Native950FiremakingState.restore(p,Native950FiremakingState.encode(300000,7));
        Native950FeatureState.put(p,65000,new byte[]{9,8,7});
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        Native950FeatureState.capture(p).encode(new DataOutputStream(out));
        Native950FireSpirit.forget(p);
        Native950FeatureState.EMPTY.commit(p);
        Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(out.toByteArray()))).restore(p);
        long left=Native950FiremakingBoosts.firelighterMillis(p,Utils.currentTimeMillis());
        assertTrue(left>290000&&left<=300000);
        assertEquals(7,Native950FireSpirit.boostedLogs(p));
        assertArrayEquals(new byte[]{9,8,7},Native950FeatureState.stored(p).get(65000));
    }

    @Test public void resetSnapshotPreservesBothBuffsAndUnrelatedState() {
        Native950FeatureState.put(p,65000,new byte[]{5});
        Native950FiremakingState.restore(p,Native950FiremakingState.encode(123456,6));
        Object kept=Native950FeatureState.snapshotAcrossReset(p);
        p.getTemporaryAttributtes().clear();
        Native950FeatureState.restoreAfterReset(p,kept);
        assertEquals(6,Native950FireSpirit.boostedLogs(p));
        long left=Native950FiremakingBoosts.firelighterMillis(p,Utils.currentTimeMillis());
        assertTrue(left>120000&&left<=123456);
        assertArrayEquals(new byte[]{5},Native950FeatureState.stored(p).get(65000));
    }

    @Test public void badAndFutureFieldsCannotGrantTimeOrBoosts() {
        assertFalse(Native950FiremakingState.validSaved(null));
        assertFalse(Native950FiremakingState.validSaved(new byte[5]));
        byte[] corrupt=Native950FiremakingState.encode(300000,5);corrupt[5]=127;
        Native950FiremakingState.restore(p,corrupt);
        assertEquals(0,Native950FireSpirit.boostedLogs(p));
        assertEquals(0,Native950FiremakingBoosts.firelighterTicks(p));
        byte[] future={2,9,9};
        Native950FeatureState.put(p,Native950FiremakingState.TAG,future);
        assertArrayEquals(future,Native950FiremakingState.capture(p));
        try {Native950FiremakingState.encode(3600001,0);fail("Over-cap duration accepted");}
        catch(IllegalArgumentException expected) { }
    }
}
