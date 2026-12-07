package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;

/** BOSSAUTH araxxor: the Starved ancient effigy rate (wiki Template:DropsLineEffigy) used by The Magister (level 899) and the
 *  Corporeal Beast (level 785): rarity 1/floor(45000000/floor(level/2)^2), altrarity (four owned)
 *  1/floor(floor(45000000*100/(100-(20*4)))/floor(level/2)^2), level capped at 1000, no drop below level 20. */
public class Native950BTheMagisterFormulasTest {
    @Test public void effigyRateAtTheBossLevels() {
        assertEquals(899, Native950BTheMagisterLoot.LEVEL);
        assertEquals(223, Native950BTheMagisterLoot.effigyDenominator(899, 0));
        assertEquals(785, Native950BCorporealBeastLoot.LEVEL);
        assertEquals(292, Native950BTheMagisterLoot.effigyDenominator(785, 0));
    }
    @Test public void everyOwnedEffigyLowersTheRateUpToFour() {
        assertEquals(366, Native950BTheMagisterLoot.effigyDenominator(785, 1));
        assertEquals(488, Native950BTheMagisterLoot.effigyDenominator(785, 2));
        assertEquals(732, Native950BTheMagisterLoot.effigyDenominator(785, 3));
        assertEquals(1464, Native950BTheMagisterLoot.effigyDenominator(785, 4));
        assertEquals(1464, Native950BTheMagisterLoot.effigyDenominator(785, 5));
        assertEquals(1116, Native950BTheMagisterLoot.effigyDenominator(899, 4));
    }
    @Test public void levelIsCappedAt1000AndBelow20NeverDrops() {
        assertEquals(180, Native950BTheMagisterLoot.effigyDenominator(1000, 0));
        assertEquals(180, Native950BTheMagisterLoot.effigyDenominator(3000, 0));
        assertEquals(450000, Native950BTheMagisterLoot.effigyDenominator(20, 0));
        assertEquals(Long.MAX_VALUE, Native950BTheMagisterLoot.effigyDenominator(19, 0));
    }
}
