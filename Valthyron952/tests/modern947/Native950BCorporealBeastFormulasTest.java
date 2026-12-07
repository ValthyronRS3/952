package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;

/** BOSSAUTH araxxor: the per-attack dark energy core chance. The wiki gives the inputs only ("When the core appears is dependent on how
 *  many players are in the room and how fast the Beast is losing health"; boss guide struct 30623: "As the Corporeal Beast's life points
 *  drop, there is a greater chance he will spawn a dark core"), so the shape (players + 1) / 40 x (1 + missing life) is APPROXIMATED
 *  (attacks.tsv APX-corp-core / APX-corp-core-life). These tests pin that shape and its monotonicity. */
public class Native950BCorporealBeastFormulasTest {
    @Test public void moreDamageAndMorePlayersRaiseTheChance() {
        assertEquals(.05, Native950BCorporealBeastEncounter.coreChance(1, 0), 1e-9);
        assertEquals(.095, Native950BCorporealBeastEncounter.coreChance(1, .9), 1e-9);
        assertEquals(.1, Native950BCorporealBeastEncounter.coreChance(1, 1), 1e-9);
        assertEquals(.125, Native950BCorporealBeastEncounter.coreChance(4, 0), 1e-9);
        double last = 0;
        for (int players = 0; players <= 40; players++) { double c = Native950BCorporealBeastEncounter.coreChance(players, .5); assertTrue(c >= last); last = c; }
        last = 0;
        for (int i = 0; i <= 10; i++) { double c = Native950BCorporealBeastEncounter.coreChance(2, i / 10D); assertTrue(c > last); last = c; }
    }
    @Test public void theChanceIsAProbability() {
        assertEquals(1D, Native950BCorporealBeastEncounter.coreChance(39, 0), 1e-9);
        assertEquals(1D, Native950BCorporealBeastEncounter.coreChance(200, 1), 1e-9);
        assertEquals(.025, Native950BCorporealBeastEncounter.coreChance(0, -5), 1e-9);
        assertEquals(.05, Native950BCorporealBeastEncounter.coreChance(0, 7), 1e-9);
    }
    /** Corporeal Beast drops: the main table's unassigned 10/512 is "Gem drop table" rolled ten times; Charm drop quantity 13. */
    @Test public void gemTableRollsTen() {
        assertEquals(10, Native950BCorporealBeastLoot.GEM_ROLLS);
    }
}
