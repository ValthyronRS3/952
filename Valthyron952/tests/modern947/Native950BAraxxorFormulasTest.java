package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;

/** BOSSAUTH araxxor: pure Araxxor/Araxxi reward formulas against the current RS3 wiki. */
public class Native950BAraxxorFormulasTest {
    /** Araxyte pet (revid in status/araxxor-report.md): "The chances to get the initial pet starts at 1/1,000 ... For every 1% enrage that
     *  Araxxi gains, the denominator decreases by 1, to cap at a drop rate of 1/500" - the enrage from the start of a kill does not count. */
    @Test public void petDenominatorFallsOnePerEnrageGainedAndCapsAt500() {
        assertEquals(1000, Native950BAraxxorRewards.petDenominator(0, 0));
        assertEquals(1000, Native950BAraxxorRewards.petDenominator(100, 100));
        assertEquals(880, Native950BAraxxorRewards.petDenominator(120, 0));
        assertEquals(880, Native950BAraxxorRewards.petDenominator(220, 100));
        assertEquals(500, Native950BAraxxorRewards.petDenominator(600, 100));
        assertEquals(500, Native950BAraxxorRewards.petDenominator(700, 100));
        assertEquals(500, Native950BAraxxorRewards.petDenominator(4000, 0));
        assertEquals(1000, Native950BAraxxorRewards.petDenominator(50, 100));
    }
    /** "if the kill is started at 100% enrage, the pet chance caps at 600% enrage". */
    @Test public void killStartedAt100CapsAt600() {
        assertEquals(501, Native950BAraxxorRewards.petDenominator(599, 100));
        assertEquals(500, Native950BAraxxorRewards.petDenominator(600, 100));
    }
}
