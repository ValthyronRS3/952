package com.rs.game.player.client;

import com.rs.game.item.Item;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

/** Pure mechanics of Zemouregal & Vorkath (bosses10, module 151): data tables, power meter, rotations, chest rolls. */
public final class Native950BZemouregalVorkathTest {
    static final String KEY = "zemouregal-vorkath";

    @Test public void attacksCarryTheWikiNumbers() {
        Native950BossAttacks a = Native950BossAttacks.load(KEY);
        assertEquals(1224, a.attack("Auto attack").maxLifePoints());
        assertEquals(8500, a.attack("Dragon breath").maxLifePoints());
        assertEquals(11000, a.attack("Dragon breath (hard)").maxLifePoints());
        assertEquals("VORKATH", a.attack("Dragon breath").dragonfireTier());
        assertEquals(4500, a.attack("Ice spikes").maxLifePoints());
        assertEquals(4500, a.attack("Ice slam").maxLifePoints());
        assertEquals(Native950BossAttack.Type.MELEE, a.attack("Ice slam").type());
        assertEquals(4000, a.attack("Poison pool").maxLifePoints());
        assertEquals(Native950BossAttack.Type.TYPELESS, a.attack("Bone spikes").type());
        assertEquals(3000, a.attack("Bone spikes").maxLifePoints());
        assertEquals(3600, a.attack("Soul Strike").maxLifePoints());
        assertEquals(3800, a.attack("Volley of Souls").maxLifePoints());
        assertEquals(6000, a.attack("Death Skulls").maxLifePoints());
        assertEquals(6500, a.attack("Finger of Death").maxLifePoints());
        assertEquals(11000, a.attack("Finger of Death (hard)").maxLifePoints());
        assertEquals(Native950BossAttack.Type.NECROMANCY, a.attack("Necromancy").type());
        assertEquals(10000, a.constant("turnDamage"));
        assertEquals(90, a.constant("barrierReduction"));
        assertEquals(25, a.constant("shielderReduction"));
        assertEquals(1000, a.constant("healerHeal"));
        assertEquals(50, a.constant("ballistaCooldownTicks"));
        assertEquals(2, a.constant("hardModeLifeMultiplier"));
    }

    @Test public void powerMeterFollowsThePhases() {
        // "starts at 75% ... increase 25% after every phase, capping at 125% at phase 3"; P1 surplus reverts to 100, P2 to 125
        assertEquals(75, Native950BZemouregalVorkathFight.phasePower(1, 75, 25, 100, 125));
        assertEquals(100, Native950BZemouregalVorkathFight.phasePower(2, 75, 25, 100, 125));
        assertEquals(125, Native950BZemouregalVorkathFight.phasePower(3, 75, 25, 100, 125));
        // empowered zombies: +25 (normal) / +50 (hard), capping at 175
        assertEquals(100, Native950BZemouregalVorkathFight.boosted(75, 25, 175));
        assertEquals(175, Native950BZemouregalVorkathFight.boosted(150, 50, 175));
    }

    @Test public void phaseThreeRotationIsThePublishedLoop() {
        List<Native950BZemouregalVorkathVorkath.Action> r = Native950BZemouregalVorkathVorkath.rotation(3, 4);
        // "2 auto-attacks, Ice Barrage, 1 auto-attack, Dragonfire, Auto-attacks, Zonal Ice Breath, Auto-attacks, Pools, Auto-attacks,
        //  Dragonfire, Auto-attacks, Zonal Ice Breath, Auto-attacks, Pools, Loops from top"
        assertEquals(Native950BZemouregalVorkathVorkath.Action.AUTO, r.get(0));
        assertEquals(Native950BZemouregalVorkathVorkath.Action.AUTO, r.get(1));
        assertEquals(Native950BZemouregalVorkathVorkath.Action.BARRAGE, r.get(2));
        assertEquals(Native950BZemouregalVorkathVorkath.Action.AUTO, r.get(3));
        assertEquals(Native950BZemouregalVorkathVorkath.Action.DRAGONFIRE, r.get(4));
        int breaths = 0, pools = 0, fires = 0;
        for (Native950BZemouregalVorkathVorkath.Action a : r) {
            if (a == Native950BZemouregalVorkathVorkath.Action.ICE_BREATH) breaths++;
            if (a == Native950BZemouregalVorkathVorkath.Action.POOLS) pools++;
            if (a == Native950BZemouregalVorkathVorkath.Action.DRAGONFIRE) fires++;
        }
        assertEquals(2, breaths); assertEquals(2, pools); assertEquals(2, fires);
        assertFalse(Native950BZemouregalVorkathVorkath.rotation(1, 4).contains(Native950BZemouregalVorkathVorkath.Action.POOLS));
        assertTrue(Native950BZemouregalVorkathVorkath.rotation(2, 4).contains(Native950BZemouregalVorkathVorkath.Action.POOLS));
        assertFalse(Native950BZemouregalVorkathVorkath.rotation(2, 4).contains(Native950BZemouregalVorkathVorkath.Action.BARRAGE));
    }

    @Test public void chestTablesMatchTheLootPages() {
        assertEquals(1, Native950BZemouregalVorkathRewards.rolls("story"));
        assertEquals(4, Native950BZemouregalVorkathRewards.rolls("normal"));
        assertEquals(8, Native950BZemouregalVorkathRewards.rolls("hard"));
        assertTrue(Native950BZemouregalVorkathRewards.rows("story", "UNIQUE").isEmpty());
        List<Native950BZemouregalVorkathRewards.Row> hard = Native950BZemouregalVorkathRewards.rows("hard", "UNIQUE");
        assertEquals(3, hard.size());
        // one roll in wiki order: spikes 1/15, codex 1/150, scale 1/150
        assertEquals(56079, Native950BZemouregalVorkathRewards.unique(hard, 0.0).item);
        assertEquals(56068, Native950BZemouregalVorkathRewards.unique(hard, 1 / 15.0 + 0.001).item);
        assertEquals(56321, Native950BZemouregalVorkathRewards.unique(hard, 1 / 15.0 + 1 / 150.0 + 0.001).item);
        assertNull(Native950BZemouregalVorkathRewards.unique(hard, 1 / 15.0 + 2 / 150.0 + 0.001));
        List<Native950BZemouregalVorkathRewards.Row> commons = Native950BZemouregalVorkathRewards.rows("normal", "COMMON");
        assertEquals(37227, Native950BZemouregalVorkathRewards.common(commons, 0).item);
        assertEquals(11286, Native950BZemouregalVorkathRewards.common(commons, 999).item);   // draconic visage 1/1000, last
        assertEquals(56071, Native950BZemouregalVorkathRewards.casket(Native950BZemouregalVorkathFight.Mode.NORMAL));
        assertEquals("hard", Native950BZemouregalVorkathRewards.modeOfCasket(56072));
    }

    @Test public void seededChestFrequenciesFollowTheRates() {
        Native950BossRandom random = Native950BossRandom.seeded(151L);
        int chests = 60000, spikes = 0, codex = 0, rolls = 0;
        for (int i = 0; i < chests; i++) {
            List<Item> loot = Native950BZemouregalVorkathRewards.rollRaw("normal", random);
            rolls += loot.size();
            for (Item item : loot) { if (item.getId() == 56079) { spikes++; assertTrue(item.getAmount() >= 4 && item.getAmount() <= 7); } if (item.getId() == 56068) codex++; }
        }
        assertEquals(4 * chests, rolls);
        assertEquals(chests / 45.0, spikes, chests / 45.0 * 0.15);   // 1/45
        assertEquals(chests / 249.0, codex, chests / 249.0 * 0.35);  // 1/249
    }

    @Test public void scaledAttacksKeepTheirRules() {
        Native950BossAttack strike = Native950BossAttacks.load(KEY).attack("Soul Strike");
        Native950BossAttack doubled = Native950BZemouregalVorkathZemouregal.scaled(strike, 2.0);
        assertEquals(7200, doubled.maxLifePoints());
        assertEquals(strike.type(), doubled.type());
        assertEquals(strike.prayer(), doubled.prayer(), 0);
        assertEquals(strike.onLand().size(), doubled.onLand().size());   // stun + bind still land
        Native950BossAttack fire = Native950BZemouregalVorkathZemouregal.scaled(Native950BossAttacks.load(KEY).attack("Dragon breath"), 175 / 125.0);
        assertEquals(11900, fire.maxLifePoints());
        assertEquals("VORKATH", fire.dragonfireTier());
    }
}
