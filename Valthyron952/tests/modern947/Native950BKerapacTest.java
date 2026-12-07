package com.rs.game.player.client;

import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Kerapac, the bound (BOSSES10 module 146): pure fight rules pinned against the wiki (Strategies 37174287, main 37182367). */
public final class Native950BKerapacTest {
    static final Native950BossAttacks A = Native950BKerapacMechanics.A;

    @Test public void rotationIsThreeShatterThreeSlamThreeLightningFourRepeat() {
        List<Native950BKerapacMechanics.Step> r = Native950BKerapacMechanics.rotation();
        assertEquals(16, r.size());
        assertEquals(Native950BKerapacMechanics.Step.SHATTER, r.get(3));
        assertEquals(Native950BKerapacMechanics.Step.SLAM, r.get(7));
        assertEquals(Native950BKerapacMechanics.Step.LIGHTNING, r.get(11));
        int autos = 0; for (Native950BKerapacMechanics.Step s : r) if (s == Native950BKerapacMechanics.Step.AUTO) autos++;
        assertEquals(13, autos);
        assertEquals(Native950BKerapacMechanics.Step.AUTO, Native950BKerapacMechanics.step(16));
        assertEquals(Native950BKerapacMechanics.Step.SHATTER, Native950BKerapacMechanics.step(19));
    }

    @Test public void phaseLifePointsMatchBothTables() {
        for (int phase = 1; phase <= 3; phase++) {
            assertEquals(200000, Native950BKerapacMechanics.phaseStartLp(phase, false));
            assertEquals(450000, Native950BKerapacMechanics.phaseStartLp(phase, true));
            assertEquals(50000, Native950BKerapacMechanics.phaseEndLp(phase));
        }
        assertEquals(75000, Native950BKerapacMechanics.phaseStartLp(4, false));
        assertEquals(200000, Native950BKerapacMechanics.phaseStartLp(4, true));
        assertEquals(0, Native950BKerapacMechanics.phaseEndLp(4));
        // normal: 3 x 150,000 + 75,000 = 525,000; hard: 3 x 400,000 + 200,000 = 1,400,000 (+ echoes 3 x 100,000 = 1,700,000)
        int normal = 0, hard = 0;
        for (int p = 1; p <= 4; p++) {
            normal += Native950BKerapacMechanics.phaseStartLp(p, false) - Native950BKerapacMechanics.phaseEndLp(p);
            hard += Native950BKerapacMechanics.phaseStartLp(p, true) - Native950BKerapacMechanics.phaseEndLp(p);
        }
        assertEquals(525000, normal);
        assertEquals(1700000, hard + 3 * Native950BossProfiles.row("kerapac", 28076).lifePoints);
        assertEquals(10000D, Native950BKerapacMechanics.clampToPhase(1, 60000, 25000), 1e-9);
        assertEquals(5000D, Native950BKerapacMechanics.clampToPhase(1, 200000, 5000), 1e-9);
    }

    @Test public void furyTriplesDamageAndHalvesPrayerAtTwoHundredStacks() {
        int fury = A.constant("furyStart");
        assertEquals(25, fury);
        int autos = 0;
        while (fury < 200) { fury = Native950BKerapacMechanics.furyAfterAuto(fury); autos++; }
        assertEquals("200 stacks (requiring 19 auto-attacks to do so)", 18, autos); // 25 + 18 x 10 caps; the 19th auto is the first at 200
        assertEquals(200, Native950BKerapacMechanics.furyAfterAuto(200));
        assertEquals(4104, Native950BKerapacMechanics.furyDamage(1368, 200));
        assertEquals(0.25D, Native950BKerapacMechanics.furyPrayer(0.5D, 200), 1e-9);
        assertEquals(1368, Native950BKerapacMechanics.furyDamage(1368, 0));
    }

    @Test public void attackRowsCarryTheWikiNumbers() {
        assertEquals(1368, A.attack("Magic auto-attack").maxLifePoints());
        assertEquals(4, A.cooldownTicks("Magic auto-attack"));
        assertEquals(1339, A.attack("Jumping Slam").maxLifePoints());
        assertEquals(Native950BossAttack.Accuracy.ALWAYS, A.attack("Jumping Slam").accuracy());
        assertEquals(1500, A.attack("Rooted strike").minLifePoints());
        assertEquals(2000, A.attack("Lightning Strike").minLifePoints());
        assertEquals(4000, A.attack("Lightning Strike").maxLifePoints());
        assertEquals(Native950BossAttack.Hardness.SOFT, A.attack("Lightning Strike").hardness());
        assertEquals(0D, A.attack("Lightning Strike").prayer(), 0D);
        assertEquals(500, A.attack("Time thread tear energy").maxLifePoints());
        assertEquals(2123, A.attack("Echo magic attack").maxLifePoints());
        assertEquals(3, A.constant("shatterStunTicks"));
        assertEquals(75, A.constant("rootMaxTicks"));
        assertEquals(17, A.constant("warpTicks"));
    }

    @Test public void slamRootsTwiceAndIntensifies() {
        assertTrue(Native950BKerapacMechanics.roots(1));
        assertTrue(Native950BKerapacMechanics.roots(2));
        assertFalse(Native950BKerapacMechanics.roots(3));
        assertEquals(1500, Native950BKerapacMechanics.rootStrike(0));
        assertEquals(1650, Native950BKerapacMechanics.rootStrike(1));
        assertTrue(Native950BKerapacMechanics.rootStrike(5) > Native950BKerapacMechanics.rootStrike(4));
    }

    @Test public void geometryOfShatterSlamAndLightning() {
        // 7x7: a 3x3 body at 10,10 reaches tiles 8..14
        assertEquals(2, Native950BKerapacMechanics.distance(8, 8, 10, 10, 3));
        assertEquals(3, Native950BKerapacMechanics.distance(7, 10, 10, 10, 3));
        assertEquals(0, Native950BKerapacMechanics.distance(11, 11, 10, 10, 3));
        assertTrue(Native950BKerapacMechanics.underCentre(11, 11, 10, 10, 3));
        assertFalse(Native950BKerapacMechanics.underCentre(10, 11, 10, 10, 3));
        assertArrayEquals(new int[]{20, 11}, Native950BKerapacMechanics.tearTile(17, 11, 11, 11));
        assertTrue(Native950BKerapacMechanics.nearSegment(15, 12, 20, 11, 11, 11));
        assertFalse(Native950BKerapacMechanics.nearSegment(15, 14, 20, 11, 11, 11));
        // a north wall two tiles wide sweeps south one tile per tick
        assertTrue(Native950BKerapacMechanics.inWall(0, 0, 350, 177, 334, 142, 366, 177));
        assertTrue(Native950BKerapacMechanics.inWall(0, 0, 350, 178 - 1, 334, 142, 366, 177));
        assertFalse(Native950BKerapacMechanics.inWall(0, 0, 350, 175, 334, 142, 366, 177));
        assertTrue(Native950BKerapacMechanics.inWall(0, 10, 350, 167, 334, 142, 366, 177));
        assertTrue(Native950BKerapacMechanics.inWall(3, 5, 339, 150, 334, 142, 366, 177));
        assertEquals(37, Native950BKerapacMechanics.wallTicks(0, 334, 142, 366, 177));
        assertEquals(1, Native950BKerapacMechanics.lightningWalls(1));
        assertEquals(2, Native950BKerapacMechanics.lightningWalls(2));
        assertEquals(3, Native950BKerapacMechanics.lightningWalls(3));
        assertEquals(0, Native950BKerapacMechanics.echoes(1));
        assertEquals(1, Native950BKerapacMechanics.echoes(2));
        assertEquals(2, Native950BKerapacMechanics.echoes(3));
    }

    @Test public void echoesStopWhereKerapacWasKeptInPlace() {
        int[] start = {349, 158};
        assertTrue(Native950BKerapacMechanics.echoSlams(start, Arrays.asList(new int[]{349, 158}, new int[]{340, 150})).isEmpty());
        List<int[]> path = Native950BKerapacMechanics.echoSlams(start, Arrays.asList(new int[]{340, 150}, new int[]{340, 150}, new int[]{355, 160}));
        assertEquals(1, path.size());
        assertEquals(3, Native950BKerapacMechanics.echoSlams(start, Arrays.asList(new int[]{340, 150}, new int[]{345, 160}, new int[]{355, 160})).size());
    }

    @Test public void pilesGoSoloAllDuoTopDamagerTrioEach() {
        assertArrayEquals(new int[]{0, 0, 0}, Native950BKerapacMechanics.pileOwners(1));
        assertArrayEquals(new int[]{0, 1, 0}, Native950BKerapacMechanics.pileOwners(2));
        assertArrayEquals(new int[]{0, 1, 2}, Native950BKerapacMechanics.pileOwners(3));
    }

    @Test public void staffPiecesFollowShaftGemSymbol() {
        assertEquals(2, Native950BKerapacMechanics.staffPiece(new int[]{0, 0, 0}, 2));
        assertEquals(0, Native950BKerapacMechanics.staffPiece(new int[]{0, 1, 0}, 2)); // gem first: shaft then symbol
        assertEquals(2, Native950BKerapacMechanics.staffPiece(new int[]{1, 1, 0}, 0));
        assertEquals(1, Native950BKerapacMechanics.staffPiece(new int[]{1, 0, 0}, 0));
        assertEquals(1, Native950BKerapacMechanics.staffPiece(new int[]{1, 1, 1}, 1));
    }

    @Test public void petThresholdAndEffigy() {
        assertEquals(1D / 3000, Native950BKerapacMechanics.petChance(0, 3000, 500), 1e-12);
        assertEquals(2D / 3000, Native950BKerapacMechanics.petChance(500, 3000, 500), 1e-12);
        assertEquals(10D / 1500, Native950BKerapacMechanics.petChance(100000, 1500, 500), 1e-12);
        assertEquals(1D / 256, Native950BKerapacMechanics.effigyChance(0, 256), 1e-12);
        assertEquals(1D / 1280, Native950BKerapacMechanics.effigyChance(4, 256), 1e-12);
        assertEquals(0D, Native950BKerapacMechanics.effigyChance(5, 256), 0D);
    }

    @Test public void lootTablesMatchTheWiki() {
        assertEquals(1D / 256, Native950BKerapacRewards.rate("uniqueNormal"), 1e-12);
        assertEquals(1D / 400, Native950BKerapacRewards.rate("staffHard"), 1e-12);
        assertEquals(1D / 180, Native950BKerapacRewards.rate("uniqueHard"), 1e-12);
        assertEquals(12, Native950BKerapacRewards.TABLES.get("common").size());
        Native950BKerapacRewards.Row coins = Native950BKerapacRewards.find("common", 995);
        assertEquals(100000, coins.lowNormal); assertEquals(150000, coins.highNormal);
        assertEquals(250000, coins.lowHard); assertEquals(400000, coins.highHard);
        // seeded frequency (W): the common table's weights over 200,000 rolls
        Native950BossRandom r = Native950BossRandom.seeded(146L);
        Map<Integer, Integer> seen = new HashMap<Integer, Integer>();
        int n = 200000;
        for (int i = 0; i < n; i++) seen.merge(Native950BKerapacRewards.common(false, r).getId(), 1, Integer::sum);
        for (Native950BKerapacRewards.Row row : Native950BKerapacRewards.TABLES.get("common"))
            assertEquals("weight of " + row.item, row.weight / 100D, seen.get(row.item) / (double) n, 0.005D);
        // charms: 5 per stack, ~92.9 % of piles carry one
        int charms = 0;
        for (int i = 0; i < n; i++) if (Native950BKerapacRewards.charm(r) != null) charms++;
        assertEquals(0.928636D, charms / (double) n, 0.005D);
    }

    @Test public void hitChanceUsesTheWikiMagicAccuracy() {
        Native950NpcCombatProfile p = Native950BossProfiles.profile("kerapac", 28069);
        assertEquals(3862, Native950BossProfiles.accuracy(p, 2));
        assertEquals(20000, p.hp);
        // reference player: neutral affinity 60, armour rating 2212 (tier-90 body + f(99))
        assertEquals(1D, Native950CombatUnits.hitChance(60, 3862, 2212), 1e-9);
        assertEquals(60D * 3862 / (100D * 5000), Native950CombatUnits.hitChance(60, 3862, 5000), 1e-9);
        // player -> Kerapac: affinity 55 against armour 1924 + f(80)
        double rating = 1924 + Native950CombatUnits.levelBonusExact(80);
        assertEquals(55D * 2500 / (100D * rating), Native950CombatUnits.hitChance(55, 2500, (int) Math.round(rating)), 1e-3);
    }
}
