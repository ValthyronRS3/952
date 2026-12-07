package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

/** BOSSES10 amascut: pure data and formula checks (wiki "Amascut, the Devourer" 37182388 and its Strategies pages). */
public final class Native950BAmascutTest {
    @Test public void enrageColumnsFollowTheListedOptions() {
        assertEquals(0, Native950BAmascutData.column(0));
        assertEquals(1, Native950BAmascutData.column(100));
        assertEquals(1, Native950BAmascutData.column(499));
        assertEquals(2, Native950BAmascutData.column(500));
        assertEquals(5, Native950BAmascutData.column(2000));
        assertEquals(6, Native950BAmascutData.column(4000));
    }

    @Test public void lifePointsAndCapsMatchTheStrategyTables() {
        assertEquals(4000000, Native950BAmascutData.value("start", 0));
        assertEquals(2800000, Native950BAmascutData.value("cap1", 0));
        assertEquals(2000000, Native950BAmascutData.value("cap2", 0));
        assertEquals(1200000, Native950BAmascutData.value("cap3", 0));
        assertEquals(600000, Native950BAmascutData.value("cap4", 0));
        assertEquals(5500000, Native950BAmascutData.value("start", 100));
        assertEquals(16000000, Native950BAmascutData.value("start", 4000));
        assertEquals(825000, Native950BAmascutData.value("cap5_4", 100));
        assertEquals(800000, Native950BAmascutData.value("cap6", 4000));
        for (int enrage : Native950BAmascutData.COLUMNS) {
            int previous = Native950BAmascutData.value("start", enrage);
            for (String row : new String[]{"cap1", "cap2", "cap3", "cap4"}) {
                int cap = Native950BAmascutData.value(row, enrage);
                assertTrue(row + " below the previous cap at " + enrage, cap < previous);
                previous = cap;
            }
            if (enrage > 0) {
                assertTrue(Native950BAmascutData.value("cap5_1", enrage) <= Native950BAmascutData.value("cap4", enrage));
                assertTrue(Native950BAmascutData.value("cap5_4", enrage) <= Native950BAmascutData.value("cap5_1", enrage));
                assertTrue(Native950BAmascutData.value("cap6", enrage) < Native950BAmascutData.value("cap5_4", enrage));
            }
        }
        assertEquals(45000, Native950BAmascutData.value("gorilla", 0));
        assertEquals(150000, Native950BAmascutData.value("chainwarden", 4000));
        assertEquals(67500, Native950BAmascutData.value("chainwarden", 750));
    }

    @Test public void attackTableHoldsTheInfoboxNumbers() {
        assertEquals(3000, Native950BAmascutData.attack("Magic orb").maxLifePoints());
        assertEquals(3000, Native950BAmascutData.attack("Melee swipe").maxLifePoints());
        assertEquals(3000, Native950BAmascutData.attack("Ricochet spike").maxLifePoints());
        assertEquals(32000, Native950BAmascutData.attack("Crushing soul").maxLifePoints());
        assertEquals(2500, Native950BAmascutData.attack("Cleanse backfire").maxLifePoints());
        assertEquals(12000, Native950BAmascutData.attack("Shadow burst").maxLifePoints());
        assertEquals(160, Native950BAmascutData.constant("phaseTicks"));
        assertEquals(5, Native950BAmascutData.constant("autoSpeed"));
        assertEquals(3, Native950BAmascutData.constant("burdenInterval"));
        assertEquals(8, Native950BAmascutData.constant("burdenMaxStacks"));
        assertEquals(12, Native950BAmascutData.value("burdenTicks", 0));
        assertEquals(30, Native950BAmascutData.value("burdenTicks", 2000));
        assertEquals(333, Native950BAmascutData.value("destructionTicks", 0));
        assertEquals(167, Native950BAmascutData.value("destructionTicks", 2000));
        assertEquals(10000, Native950BAmascutData.constant("finalDamage"));
        assertEquals(400000, Native950BAmascutData.constant("tumekenLifePoints"));
        assertEquals(1D, Native950BAmascutData.enrageDamage(0), 0);
        assertEquals(2D, Native950BAmascutData.enrageDamage(1000), 1e-9);
        assertEquals(64000, Native950BAmascutData.attack("Crushing soul", 2).maxLifePoints());
        assertTrue(Native950BAmascutData.attack("Crushing soul", 2).oversized());
    }

    @Test public void lootPilesFollowTheTeamSizeRule() {
        Player[] p = new Player[5];
        for (int i = 0; i < 5; i++) p[i] = Player.createNative950("amascut-t" + i, new WorldTile(3222, 3218, 0), new EmbeddedChannel());
        // byDamage order p1 > p2 > p0 ...; the base tank is p0
        for (int n = 1; n <= 5; n++) {
            List<Player> team = new ArrayList<>(Arrays.asList(p).subList(0, n));
            List<Player> byDamage = new ArrayList<>(team);
            Collections.rotate(byDamage, -1);
            Map<Player, Integer> piles = Native950BAmascutRewards.piles(team, p[0], byDamage);
            int total = 0; for (int v : piles.values()) total += v;
            assertEquals("five piles for " + n + " players", 5, total);
            if (n == 5) for (Player q : team) assertEquals(1, (int) piles.get(q));
            if (n == 4) { assertEquals(2, (int) piles.get(p[0])); assertEquals(1, (int) piles.get(p[1])); }
            if (n == 3) { assertEquals(2, (int) piles.get(p[0])); assertEquals(2, (int) piles.get(p[1])); assertEquals(1, (int) piles.get(p[2])); }
            if (n == 2) { assertEquals(3, (int) piles.get(p[0])); assertEquals(2, (int) piles.get(p[1])); }
            if (n == 1) assertEquals(5, (int) piles.get(p[0]));
        }
    }

    @Test public void lootTablesCoverEveryModeAndSplitUniquesLikeTheWiki() {
        Native950BAmascutRewards.verify();
        for (int enrage : Native950BAmascutData.COLUMNS) {
            assertEquals(6, Native950BAmascutRewards.rows("potions", enrage).size());
            assertEquals(4, Native950BAmascutRewards.rows("salvage", enrage).size());
            assertEquals(5, Native950BAmascutRewards.rows("misc", enrage).size());
            assertEquals(7, Native950BAmascutRewards.rows("weapon", enrage).size());
            int multiplier = Native950BAmascutData.value("potionMultiplier", enrage);
            for (Native950BAmascutRewards.Row r : Native950BAmascutRewards.rows("potions", enrage)) assertEquals(multiplier, r.low);
        }
        double guard = 0, total = 0;
        for (Native950BAmascutRewards.Row r : Native950BAmascutRewards.rows("weapon", 0)) { total += Native950BAmascutRewards.fraction(r.rarity); if (r.item == 59354) guard = Native950BAmascutRewards.fraction(r.rarity); }
        assertEquals("Devourer's Guard is 1/8 of the weapon and armour table", 0.125, guard / total, 1e-9);
        assertEquals("the weapon table sums to its 1/600 chance", 1D / 600, total, 1e-9);
    }

    @Test public void rareTableFrequencyFollowsItsWeights() {
        Native950BossRandom random = Native950BossRandom.seeded(143);
        Map<String, Integer> counts = new HashMap<>();
        List<Native950BAmascutRewards.Row> rows = Native950BAmascutRewards.rows("rare", 1000);
        int n = 200000;
        for (int i = 0; i < n; i++) { Native950BAmascutRewards.Row r = Native950BAmascutRewards.weighted(rows, random); counts.merge(r.item + ":" + r.low, 1, Integer::sum); }
        assertEquals(0.5, counts.get("40324:25") / (double) n, 0.01);
        assertEquals(0.3, counts.get("40324:50") / (double) n, 0.01);
        assertEquals(0.2, counts.get("42893:1") / (double) n, 0.01);
    }

    @Test public void pilesRollFourCommonsAndUniquesAtTheirEnrageChance() {
        Native950BossRandom random = Native950BossRandom.seeded(7);
        int n = 100000, weapons = 0, nexus = 0, shards = 0;
        Set<Integer> weaponIds = new HashSet<>();
        for (Native950BAmascutRewards.Row r : Native950BAmascutRewards.rows("weapon", 2000)) weaponIds.add(r.item);
        for (int i = 0; i < n; i++) {
            List<Item> pile = Native950BAmascutRewards.pile(2000, random);
            assertTrue(pile.size() >= 4);
            for (Item it : pile) { if (weaponIds.contains(it.getId())) weapons++; if (it.getId() == 59358) nexus++; if (it.getId() == 57128) shards++; }
        }
        assertEquals(1D / 25, weapons / (double) n, 0.004);
        assertEquals(1D / 100, nexus / (double) n, 0.002);
        assertEquals(1D / 100, shards / (double) n, 0.002);
        for (int i = 0; i < 1000; i++) for (Item it : Native950BAmascutRewards.pile(0, random)) assertNotEquals("no Shard of Genesis in normal mode", 57128, it.getId());
    }

    @Test public void strikeLineIsAContinuousPathBetweenBothEnds() {
        List<WorldTile> line = Native950BAmascutFinale.line(new WorldTile(2271, 1930, 0), new WorldTile(2254, 1922, 0));
        assertTrue(line.get(0).matches(new WorldTile(2271, 1930, 0)));
        assertTrue(line.get(line.size() - 1).matches(new WorldTile(2254, 1922, 0)));
        for (int i = 1; i < line.size(); i++)
            assertTrue(Math.max(Math.abs(line.get(i).getX() - line.get(i - 1).getX()), Math.abs(line.get(i).getY() - line.get(i - 1).getY())) == 1);
    }

    @Test public void modestyAcceptsBasicAbilitiesOnly() {
        assertTrue(Native950BAmascutAdd.basicAbility("Slice"));
        assertTrue(Native950BAmascutAdd.basicAbility("Piercing Shot"));
        assertTrue(Native950BAmascutAdd.basicAbility("Wrack"));
        assertFalse(Native950BAmascutAdd.basicAbility("Assault"));
        assertFalse(Native950BAmascutAdd.basicAbility("Omnipower"));
        assertFalse(Native950BAmascutAdd.basicAbility("Death's Swiftness"));
    }
}
