package com.rs.game.player.client;
import org.junit.Test;
import static org.junit.Assert.*;

public final class Native950ZealotsRatingTest {
    @Test public void contributionUsesNonlinearRatingNotSkillLevels(){
        assertEquals(2.4,Native950Zealots.ratingExtra(1,7),1e-9);
        assertEquals(17.4,Native950Zealots.ratingExtra(99,105),1e-9);
        assertEquals(24.2,Native950Zealots.ratingExtra(120,126),1e-9);
    }
    @Test public void absentOrNegativePrayerDeltaNeverAddsAccuracy(){
        assertEquals(0,Native950Zealots.ratingExtra(99,99),0);
        assertEquals(0,Native950Zealots.ratingExtra(99,95),0);
    }
}
