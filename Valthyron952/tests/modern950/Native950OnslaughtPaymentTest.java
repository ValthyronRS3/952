package com.rs.game.player.client;
import org.junit.Test;
import static org.junit.Assert.*;
public final class Native950OnslaughtPaymentTest {
    @Test public void selfDamageMatchesCurrentTwelfthHitExample(){
        assertEquals(2500,Native950Onslaught.recoil(10000,10),0);
        assertEquals(3500,Native950Onslaught.recoil(10000,11),0);
        assertEquals(4500,Native950Onslaught.recoil(10000,12),0);
        assertEquals(18500,Native950Onslaught.recoil(10000,26),0);
    }
}
