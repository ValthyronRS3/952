package com.rs.game.player.client;
import org.junit.Test;
import static org.junit.Assert.*;
public class Native950PrayerRegenerationTest {
    @Test public void capeStacksAdditivelyAndOnlyRenewalCanAccelerateItInCombat() {
        assertEquals(18,Native950Vitals.naturalLifePoints(9900,false,true));
        assertEquals(30,Native950Vitals.naturalLifePoints(10900,true,true));
        assertEquals(2,Native950Vitals.naturalInterval(true,false,true,true));
        assertEquals(10,Native950Vitals.naturalInterval(true,true,false,true));
        assertEquals(10,Native950Vitals.naturalInterval(true,false,true,false));
        assertEquals(5,Native950Vitals.naturalInterval(false,true,false,true));
    }
}
