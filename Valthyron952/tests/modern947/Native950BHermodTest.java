package com.rs.game.player.client;

import org.junit.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

/** BOSSES10 hermod: pure rules of Hermod, the Spirit of War (data from R/bosses/hermod, wiki citations in attacks.tsv). */
public class Native950BHermodTest {

    /** "He starts the fight with four basic attacks and then cycles through a smash attack, basic attack, smash attack, three
     * basic attacks, summon, and two basic attacks before repeating." */
    @Test public void rotationMatchesTheStrategiesPage() {
        String[] expected = {"Necromancy", "Necromancy", "Necromancy", "Necromancy",
            "Obliterate", "Necromancy", "Obliterate", "Necromancy", "Necromancy", "Necromancy", "Summon", "Necromancy", "Necromancy",
            "Obliterate", "Necromancy", "Obliterate", "Necromancy", "Necromancy", "Necromancy", "Summon", "Necromancy", "Necromancy"};
        for (int step = 0; step < expected.length; step++) assertEquals("step " + step, expected[step], Native950BHermodEncounter.action(step));
        int summons = 0;
        for (int step = 4; step < 4 + 9 * 100; step++) if ("Summon".equals(Native950BHermodEncounter.action(step))) summons++;
        assertEquals("one summon per nine-step cycle", 100, summons);
    }

    @Test(expected = IllegalArgumentException.class) public void negativeStepsAreRefused() { Native950BHermodEncounter.action(-1); }

    /** "200,000 life points for each player present in the instance when he spawns, up to a maximum of 1,000,000." */
    @Test public void lifePointsScaleWithPlayersPresentAndCapAtFive() {
        assertEquals(200000, Native950BHermodEncounter.scaledLifePoints(0));
        assertEquals(200000, Native950BHermodEncounter.scaledLifePoints(1));
        assertEquals(400000, Native950BHermodEncounter.scaledLifePoints(2));
        assertEquals(1000000, Native950BHermodEncounter.scaledLifePoints(5));
        assertEquals(1000000, Native950BHermodEncounter.scaledLifePoints(9));
        assertEquals(60000, Native950BHermodEncounter.scaledProfile(3).hp);
    }

    /** Instance spawn speeds: Standard 72 s, Fast 50 s, Fastest 27 s (0.6 s ticks). */
    @Test public void respawnFollowsTheInstanceSpawnSpeed() {
        assertEquals(120, Native950BHermodEncounter.respawnTicks(0));
        assertEquals(83, Native950BHermodEncounter.respawnTicks(1));
        assertEquals(45, Native950BHermodEncounter.respawnTicks(2));
        assertEquals(Native950BossClock.ticks(72), Native950BHermodEncounter.respawnTicks(0));
        assertEquals(Native950BossClock.ticks(50), Native950BHermodEncounter.respawnTicks(1));
        assertEquals(Native950BossClock.ticks(27), Native950BHermodEncounter.respawnTicks(2));
    }

    /** "1/64 ... The denominator decreases by 1 for every kill until the drop is guaranteed at 64 kills." */
    @Test public void drumsticksBadLuckMitigation() {
        assertEquals(64, Native950BHermodLoot.drumsticksDenominator(1));
        assertEquals(63, Native950BHermodLoot.drumsticksDenominator(2));
        assertEquals(2, Native950BHermodLoot.drumsticksDenominator(63));
        assertEquals(1, Native950BHermodLoot.drumsticksDenominator(64));
        assertEquals(1, Native950BHermodLoot.drumsticksDenominator(500));
        assertEquals(64, Native950BHermodLoot.drumsticksDenominator(0));
    }

    @Test public void attacksCarryTheWikiNumbers() {
        Native950BossAttacks a = Native950BossAttacks.load("hermod");
        Native950BossAttack basic = a.attack("Necromancy"), smash = Native950BHermodEncounter.obliterate(), phantom = a.attack("Phantom melee");
        assertEquals(Native950BossAttack.Type.NECROMANCY, basic.type());
        assertEquals(1750, basic.maxLifePoints());
        assertEquals(0.5, basic.prayer(), 1e-9);
        assertEquals(Native950BossAttack.Type.NECROMANCY, smash.type());
        assertEquals(2250, smash.maxLifePoints());
        assertEquals(0.0, smash.prayer(), 1e-9);
        assertEquals(Native950BossAttack.Accuracy.ALWAYS, smash.accuracy());
        assertEquals(1, smash.onLand().size());
        assertEquals(1, a.constant("obliterateRadius"));
        assertEquals(2, a.constant("phantomsPerSummon"));
        assertEquals(Native950BossAttack.Type.MELEE, phantom.type());
        assertEquals(1102, phantom.maxLifePoints());
        assertEquals(5, a.cooldownTicks("Necromancy"));
        assertEquals(5, a.cooldownTicks("Phantom melee"));
    }

    @Test public void profilesCarryTheInfoboxStats() {
        Native950BossProfiles.Row h = Native950BossProfiles.row("hermod", 30163), p = Native950BossProfiles.row("hermod", 30164);
        assertEquals(200000, h.lifePoints);
        assertEquals(3, h.size);
        assertEquals(5, h.speedTicks);
        assertEquals(1486, h.armour);
        assertEquals(1386, h.accuracy[3]);
        assertEquals(3, h.primaryStyle);
        assertEquals(1386, Native950BossProfiles.accuracy(Native950BossProfiles.profile("hermod", 30163), 3));
        assertEquals(6400, p.lifePoints);
        assertEquals(1132, p.accuracy[0]);
        assertEquals(850, p.armour);
        assertTrue(p.immunePoison);
        assertFalse(h.immunePoison);
    }

    /** "Hermod can only be damaged using Necromancy attacks" / "cannot be damaged by Summoning familiars ... melee, ranged, or magic". */
    @Test public void hermodIsImmuneToEverythingButNecromancy() {
        Native950BossDefences d = Native950BHermodEncounter.defences();
        assertTrue(d.immune(Native950BossDefences.MELEE));
        assertTrue(d.immune(Native950BossDefences.RANGED));
        assertTrue(d.immune(Native950BossDefences.MAGIC));
        assertFalse(d.immune(Native950BossDefences.NECROMANCY));
        assertTrue(d.immuneToFamiliars());
        assertFalse(d.stunImmune());
        assertFalse(d.deflectImmune());
    }

    @Test public void phantomsFlankHermodTwoTilesFromHisFootprint() {
        com.rs.game.WorldTile[] t = Native950BHermodEncounter.phantomSources();
        assertEquals(2, t.length);
        assertEquals(861, t[0].getX()); assertEquals(1763, t[0].getY());
        assertEquals(867, t[1].getX()); assertEquals(1763, t[1].getY());
    }

    /** The common table is the wiki's Seeds/Multipliers/Salvage/Other rows, x/128 each, summing to exactly one roll. */
    @Test public void dropCatalogueMatchesTheWiki() throws Exception {
        Native950DropTables.Data data;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(Native950BHermodTest.class.getResourceAsStream("/native950/bosses/hermod/drops.tsv"), StandardCharsets.UTF_8))) {
            data = Native950DropTables.parse(in, false);
        }
        Set<String> groups = new HashSet<String>();
        long numerator = 0; Set<Integer> items = new HashSet<Integer>();
        for (Native950DropTables.Table t : data.byKey.values()) {
            groups.add(t.group);
            if ("main".equals(t.group)) for (Native950DropTables.Row r : t.rows()) { numerator += r.numerator * (128 / r.denominator); items.add(r.itemId); }
        }
        assertEquals(new HashSet<String>(Arrays.asList("main", "uniques", "drumsticks", "trophy")), groups);
        assertEquals(128, numerator);
        assertEquals(14, items.size());
        assertTrue("noted salvage/essence/dragonstone/mementoes", items.containsAll(Arrays.asList(47283, 52946, 53504, 7937, 1632, 55628, 55630)));
        assertFalse("Hermod's armour spike is the pet token, not a table row", items.contains(55673));
    }
}
