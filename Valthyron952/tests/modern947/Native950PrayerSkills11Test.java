package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * SKILLS11 prayer pass: the wiki values behind the per-prayer tiers and drain, Rapid Restore, the
 * Dungeoneering bone necklaces, the Dragon Rider amulet, the ectoplasmator, cleansing crystals and the
 * Prayer cape boost. Every expected number is quoted from the RS3 wiki (fetched 28 Sep 2026).
 */
public class Native950PrayerSkills11Test {
    private EmbeddedChannel channel;
    private Player player;

    @Before public void setup() {
        channel = new EmbeddedChannel();
        player = Player.createNative950("prayer-skills11", new WorldTile(3217, 3258, 0), channel);
        player.setActive(true);
    }
    @After public void cleanup() { channel.finishAndReleaseAll(); }

    private void level(int skill, int value) {
        player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, value));
        player.getSkills().setLevelWithoutRefresh(skill, value);
    }

    // ------------------------------------------------------------------ tiers (wiki infobox_prayer bucket)

    @Test public void tierLevelsMatchTheWiki() {
        int[][] expected = { // engine, tier levels
            {0, 1, 10, 28}, {1, 4, 13, 31}, {2, 7, 16, 34}, {3, 8, 26, 44}, {4, 8, 26, 44},
            {5, 9, 27, 45}, {6, 9, 27, 45}, {22, 10, 28, 46}, {23, 10, 28, 46}};
        for (int[] row : expected)
            assertArrayEquals("tiers of engine prayer " + row[0], new int[]{row[1], row[2], row[3]},
                    Native950PrayerTiers.levels(row[0]));
        assertFalse(Native950PrayerTiers.tiered(7));
        assertFalse(Native950PrayerTiers.tiered(Prayer.SANCTITY));
    }

    @Test public void tierNamesBuffsAndBoundaries() {
        // Burst of Strength 4 / Superhuman Strength 13 / Ultimate Strength 31: +2% / +4% / +6% melee damage.
        assertEquals(2, Native950PrayerTiers.buff(1, 3));  // below tier one reads as tier one (the book refuses activation)
        assertEquals(2, Native950PrayerTiers.buff(1, 4));
        assertEquals(2, Native950PrayerTiers.buff(1, 12)); // the 910 engine gave +4 here (threshold 10)
        assertEquals(4, Native950PrayerTiers.buff(1, 13));
        assertEquals(4, Native950PrayerTiers.buff(1, 30));
        assertEquals(6, Native950PrayerTiers.buff(1, 31));
        assertEquals("Superhuman Strength", Native950PrayerTiers.name(1, 13));
        // Sharp Eye 8 / Hawk Eye 26 / Eagle Eye 44.
        assertEquals(2, Native950PrayerTiers.buff(4, 25));
        assertEquals(4, Native950PrayerTiers.buff(4, 26));
        assertEquals("Eagle Eye", Native950PrayerTiers.name(4, 44));
        // Mystic Will 9 / Mystic Lore 27 / Mystic Might 45.
        assertEquals(4, Native950PrayerTiers.buff(6, 44));
        assertEquals(6, Native950PrayerTiers.buff(6, 45));
        assertEquals("Hand of Doom", Native950PrayerTiers.name(23, 46));
        assertEquals("Steel Skin", Native950PrayerTiers.name(0, 99));
    }

    @Test public void tierDrainMatchesTheWiki() {
        // drain2 (seconds per point): tier one 6, tier three 0.6, tier two 1.5 except Super Charge 1.2 and Hand of Fate 6.
        assertEquals(6.0, Native950PrayerTiers.drainSeconds(0, 1), 0);
        assertEquals(1.5, Native950PrayerTiers.drainSeconds(0, 10), 0);   // Rock Skin 40 a minute
        assertEquals(0.6, Native950PrayerTiers.drainSeconds(0, 28), 0);   // Steel Skin 100 a minute
        assertEquals(6.0, Native950PrayerTiers.drainSeconds(1, 12), 0);   // still Burst of Strength
        assertEquals(1.5, Native950PrayerTiers.drainSeconds(1, 13), 0);
        assertEquals(1.2, Native950PrayerTiers.drainSeconds(5, 27), 0);   // Super Charge 50 a minute
        assertEquals(1.5, Native950PrayerTiers.drainSeconds(6, 27), 0);   // Mystic Lore 40 a minute
        assertEquals(6.0, Native950PrayerTiers.drainSeconds(23, 28), 0);  // Hand of Fate 10 a minute (wiki)
        assertEquals(1.5, Native950PrayerTiers.drainSeconds(22, 28), 0);  // Hastened Decay 40 a minute
        assertEquals(0.6, Native950PrayerTiers.drainSeconds(23, 46), 0);  // Hand of Doom
        assertEquals(-1, Native950PrayerTiers.drainSeconds(13, 99), 0);
    }

    /** Prayer points#Prayer drain: interval x 100 / max(100 - bonus, 0), never beyond one point per six seconds. */
    @Test public void drainIntervalsAtTwoPrayerBonuses() {
        assertEquals(400, Prayer.drainInterval(0.4, 0));   // Protect from Melee, bonus 0: 0.4 s
        assertEquals(500, Prayer.drainInterval(0.4, 20));  // bonus +20: 0.5 s (the wiki's own example)
        assertEquals(1200, Prayer.drainInterval(1.2, 0));  // Super Charge
        assertEquals(1500, Prayer.drainInterval(1.2, 20));
        assertEquals(6000, Prayer.drainInterval(6, 0));    // tier-one prayers
        assertEquals(6000, Prayer.drainInterval(6, 20));   // capped at six seconds
        assertEquals(6000, Prayer.drainInterval(0.4, 100));
    }

    @Test public void nativeBuffAndDrainUseTheTiers() {
        level(Skills.PRAYER, 12);
        Prayer prayer = player.getPrayer();
        assertEquals("Burst of Strength at 12", 2, prayer.getBuffByTier(1));
        assertEquals("Thick Skin reaches Rock Skin at 10", 4, prayer.getBuffByTier(0));
        assertEquals(6.0, prayer.getDrainRateByTier(1), 0);
        assertEquals(1.5, prayer.getDrainRateByTier(0), 0);
        level(Skills.PRAYER, 27);
        assertEquals(1.2, prayer.getDrainRateByTier(5), 0);
        assertEquals(4, prayer.getBuffByTier(5));
    }

    // ------------------------------------------------------------------ Rapid Restore

    @Test public void rapidRestoreSkipsConstitutionPrayerAndSummoning() {
        assertTrue(Native950PrayerEffects.affected(Skills.ATTACK));
        assertTrue(Native950PrayerEffects.affected(Skills.MINING));
        assertFalse(Native950PrayerEffects.affected(Skills.HITPOINTS));
        assertFalse(Native950PrayerEffects.affected(Skills.PRAYER));
        assertFalse(Native950PrayerEffects.affected(Skills.SUMMONING));
        // Without the prayer: one decay step, and the task's own restore count.
        assertEquals(1, Native950PrayerEffects.decaySteps(player, Skills.ATTACK));
        assertEquals(1, Native950PrayerEffects.restoreSteps(player, Skills.ATTACK, 1));
    }

    // ------------------------------------------------------------------ bone necklaces / Dragon Rider

    @Test public void necklacePointsPerWikiPage() {
        int twisted = Native950PrayerEquipment.TWISTED_BIRD_SKULL_NECKLACE, split = Native950PrayerEquipment.SPLIT_DRAGONTOOTH_NECKLACE,
                demon = Native950PrayerEquipment.DEMON_HORN_NECKLACE;
        assertEquals(50, Native950PrayerEquipment.necklacePoints(twisted, 526));
        assertEquals(50, Native950PrayerEquipment.necklacePoints(twisted, 536));
        assertEquals(0, Native950PrayerEquipment.necklacePoints(twisted, 3125));   // jogre is not on the twisted list
        assertEquals(50, Native950PrayerEquipment.necklacePoints(split, 530));
        assertEquals(100, Native950PrayerEquipment.necklacePoints(split, 3125));
        assertEquals(100, Native950PrayerEquipment.necklacePoints(split, 536));
        assertEquals(100, Native950PrayerEquipment.necklacePoints(split, 51858)); // dragonkin: split only
        assertEquals(0, Native950PrayerEquipment.necklacePoints(split, 2859));    // "0 Prayer points for burying wolf bones"
        assertEquals(50, Native950PrayerEquipment.necklacePoints(demon, 528));
        assertEquals(100, Native950PrayerEquipment.necklacePoints(demon, 6812));
        assertEquals(150, Native950PrayerEquipment.necklacePoints(demon, 18832));
        assertEquals(150, Native950PrayerEquipment.necklacePoints(demon, 48075));
        assertEquals(0, Native950PrayerEquipment.necklacePoints(demon, 51858));
        assertEquals(0, Native950PrayerEquipment.necklacePoints(demon, 2859));
        assertEquals(0, Native950PrayerEquipment.necklacePoints(1704, 536));      // an ordinary amulet
    }

    @Test public void wornNecklaceAndHolyWrench() {
        player.getEquipment().getItems().set(Equipment.SLOT_AMULET, new Item(Native950PrayerEquipment.DEMON_HORN_NECKLACE));
        assertEquals(150, Native950PrayerEquipment.restoredPoints(player, 536, 1));
        assertEquals(300, Native950PrayerEquipment.restoredPoints(player, 536, 2));
        player.getInventory().items.set(0, new Item(Native950PrayerEquipment.HOLY_WRENCH));
        // "wearing the Demon horn necklace and killing an adult dragon restores 165 prayer points instead of 150"
        assertEquals(165, Native950PrayerEquipment.restoredPoints(player, 536, 1));
        player.getEquipment().getItems().set(Equipment.SLOT_AMULET, new Item(Native950PrayerEquipment.SPLIT_DRAGONTOOTH_NECKLACE));
        // "the split dragontooth necklace and killing an adult dragon restores 110 prayer points instead of 100"
        assertEquals(110, Native950PrayerEquipment.restoredPoints(player, 536, 1));
    }

    @Test public void dragonRiderAmuletBones() {
        assertFalse(Native950PrayerEquipment.dragonRider(player, 536));
        player.getEquipment().getItems().set(Equipment.SLOT_AMULET, new Item(Native950PrayerEquipment.DRAGON_RIDER_AMULET));
        for (int id : new int[]{536, 534, 18832, 35008, 35010, 51858}) assertTrue("dragon bone " + id, Native950PrayerEquipment.dragonRider(player, id));
        for (int id : new int[]{526, 532, 6812, 4834, 48075}) assertFalse("not a dragon bone " + id, Native950PrayerEquipment.dragonRider(player, id));
    }

    // ------------------------------------------------------------------ ectoplasmator (wiki Prayer experience table)

    @Test public void ectoplasmatorTable() {
        assertEquals(4.5, Native950PrayerEquipment.ectoplasmatorXp("Ghost"), 0);
        assertEquals(4.5, Native950PrayerEquipment.ectoplasmatorXp("Mighty banshee"), 0);
        assertEquals(4.5, Native950PrayerEquipment.ectoplasmatorXp("Fiyr Shade"), 0);
        assertEquals(4.5, Native950PrayerEquipment.ectoplasmatorXp("Death wing"), 0);
        assertEquals(15, Native950PrayerEquipment.ectoplasmatorXp("Aberrant spectre"), 0);
        assertEquals(15, Native950PrayerEquipment.ectoplasmatorXp("Dharok the Wretched"), 0);
        assertEquals(15, Native950PrayerEquipment.ectoplasmatorXp("Revenant knight"), 0);
        assertEquals(15, Native950PrayerEquipment.ectoplasmatorXp("Risen ghost"), 0);
        assertEquals(0, Native950PrayerEquipment.ectoplasmatorXp("Goblin"), 0);
        assertEquals(0, Native950PrayerEquipment.ectoplasmatorXp(null), 0);
    }

    // ------------------------------------------------------------------ cleansing crystals

    @Test public void cleansingCrystalPhases() {
        assertEquals(9800, Native950PrayerCleansing.TOTAL_XP);
        assertEquals(190, Native950PrayerCleansing.finishTick());
        double total = 0; int chunks = 0;
        for (int t = 0; t <= 200; t++) {
            double xp = Native950PrayerCleansing.experienceAt(t);
            total += xp;
            if (xp == 275) chunks++;
        }
        assertEquals(9800, total, 0);
        assertEquals(19, chunks);
        assertEquals(2100, Native950PrayerCleansing.experienceAt(0), 0);
        assertEquals(275, Native950PrayerCleansing.experienceAt(5), 0);   // 3 seconds after the start
        assertEquals(275, Native950PrayerCleansing.experienceAt(15), 0);  // then every 6 seconds
        assertEquals(275, Native950PrayerCleansing.experienceAt(185), 0);
        assertEquals(2475, Native950PrayerCleansing.experienceAt(190), 0);
        assertEquals(0, Native950PrayerCleansing.experienceAt(10), 0);
    }

    // ------------------------------------------------------------------ Prayer cape

    @Test public void prayerCapeBoostNeedsFullPoints() {
        level(Skills.PRAYER, 99);
        player.getPrayer().setPrayerpoints(500);
        assertFalse(Native950PrayerEffects.capeBoost(player, 99));
        assertEquals(500, player.getPrayer().getPrayerpoints());
        player.getPrayer().setPrayerpoints(990);
        assertTrue(Native950PrayerEffects.capeBoost(player, 99));
        assertEquals(1000, player.getPrayer().getPrayerpoints());
    }
}
