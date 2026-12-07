package com.rs.game.player.client;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

/**
 * SKILLS11 magic: every Ancient Magicks and Lunar row of magic-books-950.tsv against the RuneScape Wiki infobox of its page
 * (level, rune bill including time runes, and cast experience - the cache's 2891 where it carries it, the wiki's
 * {@code exp} where it does not). The rows below were read from the wiki pages on 28 Sep 2026 (Infobox Spell
 * |level= |runeN= |runeNqty= |exp= |id=).
 */
public class Native950MagicSkills11Test {
    /** {struct, level, xp, rune id, count, ...} straight from each wiki page. */
    static final int[][] WIKI = {
        {44946, 84, 194, 557, 30, 560, 15, 565, 15, 566, 6}, // Animate Dead
        {14821, 90, 100, 563, 2, 565, 2}, // Annakarl Teleport
        {14825, 65, 60, 555, 4, 554, 5, 9075, 1}, // Bake Pie
        {14841, 75, 76, 554, 3, 9075, 2, 563, 2}, // Barbarian Teleport
        {14822, 92, 0, 554, 5, 565, 2}, // Blood Barrage
        {14816, 80, 0, 554, 5, 565, 1}, // Blood Blitz
        {14810, 68, 0, 554, 4, 560, 2}, // Blood Burst
        {14804, 56, 0, 554, 3, 560, 1}, // Blood Rush
        {14874, 99, 0, 9075, 3}, // Borrowed Power
        {14818, 84, 94, 563, 2, 566, 2}, // Carrallangar Teleport
        {14860, 87, 92, 555, 10, 9075, 3, 563, 3}, // Catherby Teleport
        {32257, 90, 112, 557, 7, 554, 6, 559, 5, 566, 4}, // Crystal Mask
        {32256, 88, 95, 555, 6, 554, 6, 562, 6, 566, 6}, // Crystallise
        {14839, 74, 74, 564, 2, 9075, 2}, // Cure Group
        {14834, 71, 69, 564, 2, 9075, 2}, // Cure Me
        {14829, 68, 65, 557, 10, 9075, 1}, // Cure Other
        {14826, 66, 60, 557, 8, 9075, 1}, // Cure Plant
        {14815, 78, 88, 556, 2, 554, 3, 563, 2}, // Dareeyak Teleport
        {14865, 90, 97, 559, 10, 9075, 3, 565, 3}, // Disruption Shield
        {14849, 79, 82, 559, 5, 564, 1, 9075, 2}, // Dream
        {32246, 79, 0, 557, 3, 566, 1}, // Emerald Aurora
        {44947, 96, 0, 554, 2, 565, 1}, // Exsanguinate
        {14855, 83, 87, 557, 15, 561, 2, 9075, 3}, // Fertile Soil
        {44703, 82, 86, 555, 5, 557, 5, 554, 10, 9075, 1}, // Fire Urn
        {14857, 85, 89, 555, 8, 9075, 3, 563, 3}, // Fishing Guild Teleport
        {14824, 96, 106, 555, 8, 563, 2}, // Ghorrock Teleport
        {14872, 95, 124, 9075, 4, 563, 3, 565, 2}, // Heal Group
        {14866, 92, 101, 9075, 3, 563, 3, 565, 1}, // Heal Other
        {14830, 68, 65, 555, 3, 554, 1, 9075, 1}, // Humidify
        {14823, 94, 0, 555, 5, 565, 2}, // Ice Barrage
        {14817, 82, 0, 555, 5, 565, 1}, // Ice Blitz
        {14811, 70, 0, 555, 4, 560, 2}, // Ice Burst
        {14863, 89, 96, 555, 8, 9075, 3, 563, 3}, // Ice Plateau Teleport
        {14805, 58, 0, 555, 3, 560, 1}, // Ice Rush
        {44950, 98, 0, 555, 10, 565, 2, 566, 1}, // Incite Fear
        {32258, 77, 80, 556, 3, 557, 3, 566, 2}, // Intercept
        {14809, 66, 76, 563, 2, 565, 1}, // Kharyrll Teleport
        {14847, 78, 80, 555, 4, 9075, 2, 563, 2}, // Khazard Teleport
        {14812, 72, 82, 555, 4, 563, 2}, // Lassar Teleport
        {14853, 82, 86, 554, 7, 555, 7, 9075, 2}, // Magic Imbue
        {14854, 83, 87, 554, 2, 559, 2, 9075, 2}, // Make Leather
        {14827, 66, 61, 558, 1, 564, 1, 9075, 1}, // Monster Examine
        {14831, 69, 66, 557, 2, 9075, 2, 563, 1}, // Moonclan Teleport
        {51275, 83, 87, 9075, 3, 563, 3, 58450, 1}, // Mountain Camp Teleport
        {14828, 67, 63, 556, 2, 564, 1, 9075, 1}, // NPC Contact
        {14843, 76, 76, 555, 5, 9075, 2, 563, 1}, // North Ardougne Teleport
        {32244, 75, 0, 556, 3, 566, 1}, // Opal Aurora
        {14833, 71, 69, 557, 6, 9075, 2, 563, 1}, // Ourania Teleport
        {51279, 88, 97, 562, 8, 9075, 4, 566, 2, 58450, 7}, // Paradox
        {53080, 67, 131, 559, 30, 562, 20, 563, 3, 566, 10}, // Penance
        {14859, 86, 90, 557, 15, 9075, 2, 561, 1}, // Plank Make
        {44700, 81, 84, 555, 10, 557, 10, 9075, 2}, // Potion Share
        {32254, 86, 103, 557, 3, 554, 3, 561, 3, 566, 3}, // Prism of Dowsing
        {32252, 82, 97, 9075, 6, 565, 2, 566, 6}, // Prism of Loyalty
        {32250, 76, 84, 9075, 6, 565, 2, 566, 6}, // Prism of Restoration
        {32251, 80, 89, 9075, 6, 565, 2, 566, 6}, // Prism of Salvation
        {32259, 88, 95, 555, 3, 557, 3, 561, 3, 566, 3}, // Rapid Growth
        {14840, 75, 75, 564, 1, 9075, 1, 563, 1}, // Repair Rune Pouch
        {32247, 81, 0, 554, 3, 566, 1}, // Ruby Aurora
        {32245, 77, 0, 555, 3, 566, 1}, // Sapphire Aurora
        {14806, 60, 70, 563, 2, 566, 1}, // Senntisten Teleport
        {14820, 88, 0, 557, 5, 565, 2}, // Shadow Barrage
        {14814, 76, 0, 557, 5, 565, 1}, // Shadow Blitz
        {14808, 64, 0, 557, 4, 560, 2}, // Shadow Burst
        {14802, 52, 0, 557, 3, 560, 1}, // Shadow Rush
        {32253, 84, 87, 555, 3, 557, 3, 566, 3}, // Shield Dome
        {44704, 91, 93, 555, 10, 557, 5, 9075, 1}, // Sift Soil
        {14819, 86, 0, 556, 5, 565, 2}, // Smoke Barrage
        {14813, 74, 0, 556, 5, 565, 1}, // Smoke Blitz
        {14807, 62, 0, 556, 4, 560, 2}, // Smoke Burst
        {44912, 74, 192, 556, 10, 562, 5, 565, 5, 566, 5}, // Smoke Cloud
        {14801, 50, 0, 556, 3, 560, 1}, // Smoke Rush
        {14836, 72, 70, 556, 2, 9075, 2, 563, 1}, // South Falador Teleport
        {39785, 81, 83, 556, 5, 9075, 1, 561, 2}, // Spin Flax
        {44699, 80, 81, 559, 5, 564, 3, 9075, 2}, // Spiritual Healing
        {14842, 75, 76, 559, 5, 564, 2, 9075, 2}, // Stat Spy
        {14851, 80, 83, 555, 5, 557, 10, 9075, 2}, // String Jewellery
        {14845, 77, 78, 556, 10, 554, 6, 9075, 2}, // Superglass Make
        {14844, 76, 77, 554, 6, 9075, 2, 563, 2}, // Tele-group Barbarian
        {14862, 88, 93, 555, 12, 9075, 3, 563, 3}, // Tele-group Catherby
        {14858, 86, 90, 555, 10, 9075, 3, 563, 3}, // Tele-group Fishing Guild
        {14864, 90, 99, 555, 16, 9075, 3, 563, 3}, // Tele-group Ice Plateau
        {14848, 79, 81, 555, 8, 9075, 2, 563, 2}, // Tele-group Khazard
        {14832, 70, 67, 557, 4, 9075, 2, 563, 1}, // Tele-group Moonclan
        {14868, 92, 102, 555, 20, 9075, 3, 563, 3}, // Tele-group Trollheim Farm
        {14838, 73, 72, 555, 5, 9075, 2, 563, 1}, // Tele-group Waterbirth
        {44701, 85, 89, 563, 1, 9075, 2}, // Telekinetic Grind
        {44702, 97, 132, 556, 5, 9075, 2, 563, 1}, // Trap Telekinesis
        {14867, 92, 101, 555, 10, 9075, 3, 563, 3}, // Trollheim Farm Teleport
        {14861, 87, 90, 557, 4, 9075, 2}, // Tune Bane
        {53079, 69, 155, 554, 40, 560, 10, 565, 15, 566, 6}, // Vampyrism
        {14870, 94, 112, 557, 10, 9075, 4, 560, 2}, // Vengeance
        {14871, 95, 120, 557, 11, 9075, 4, 560, 3}, // Vengeance Group
        {14869, 93, 108, 557, 10, 9075, 3, 560, 3}, // Vengeance Other
        {14837, 72, 71, 555, 1, 9075, 2, 563, 1}, // Waterbirth Teleport
        {51274, 81, 83, 9075, 3, 563, 2, 58450, 1}, // Western Kharazi Jungle Teleport
    };

    @Test public void everyBookRowMatchesItsWikiInfobox() {
        int checked = 0;
        for (int[] row : WIKI) {
            Native950Magic.Spell spell = Native950MagicBooks.spell(row[0]);
            assertNotNull("missing book row " + row[0], spell);
            assertEquals(spell.name + " level", row[1], spell.level);
            assertEquals(spell.name + " experience", row[2], Native950LunarSpells.xp(spell), 1e-9);
            Map<Integer, Integer> wiki = new HashMap<Integer, Integer>();
            for (int i = 3; i + 1 < row.length; i += 2) wiki.put(row[i], row[i + 1]);
            for (int i = 0; i < Native950Magic.RUNE_IDS.length; i++) {
                Integer want = wiki.get(Native950Magic.RUNE_IDS[i]);
                assertEquals(spell.name + " rune " + Native950Magic.RUNE_IDS[i], want == null ? 0 : want.intValue(), spell.runes()[i]);
            }
            Integer time = wiki.get(Native950MagicBooks.TIME_RUNE);
            assertEquals(spell.name + " time runes", time == null ? 0 : time.intValue(), Native950MagicBooks.timeRunes(spell));
            checked++;
        }
        assertEquals(WIKI.length, checked);
    }

    @Test public void sixteenDesertTreasureSpellsWithWikiFreezeAndArea() {
        int zarosian = 0;
        for (Native950Magic.Spell s : Native950MagicBooks.ancientCombat()) if (Native950AncientMagicks.zarosian(s)) {
            zarosian++;
            assertTrue(s.name + " is a basic-attack spell", s.elemental());
            assertEquals(s.name + " 9.6 per level", 96 * s.level, s.damage10);
            boolean area = s.name.endsWith("Burst") || s.name.endsWith("Barrage");
            assertEquals(s.name + " area", area, Native950AncientMagicks.area(s));
        }
        assertEquals(16, zarosian);
        // Ice Rush / Burst / Blitz / Barrage freeze for 2.4 / 4.8 / 7.2 / 9.6 seconds.
        assertEquals(2400L, Native950AncientMagicks.FREEZE_MILLIS[Native950AncientMagicks.tier(Native950MagicBooks.spell(14805))]);
        assertEquals(4800L, Native950AncientMagicks.FREEZE_MILLIS[Native950AncientMagicks.tier(Native950MagicBooks.spell(14811))]);
        assertEquals(7200L, Native950AncientMagicks.FREEZE_MILLIS[Native950AncientMagicks.tier(Native950MagicBooks.spell(14817))]);
        assertEquals(9600L, Native950AncientMagicks.FREEZE_MILLIS[Native950AncientMagicks.tier(Native950MagicBooks.spell(14823))]);
        assertEquals(0.65D, Native950AncientMagicks.SECONDARY_DAMAGE, 1e-9);
        assertEquals(0.05D, Native950AncientMagicks.BLOOD_PRIMARY, 1e-9);
        assertEquals(0.03D, Native950AncientMagicks.BLOOD_SECONDARY, 1e-9);
    }

    @Test public void teleportArrivalsAndSpellbookSwap() {
        // Ancient teleports (cache 2941 = wiki map): Paddewwa 3098,9882; Ghorrock 2976,3872.
        Native950Magic.Spell paddewwa = Native950MagicBooks.spell(14803), ghorrock = Native950MagicBooks.spell(14824);
        assertEquals(3098, paddewwa.x); assertEquals(9882, paddewwa.y); assertEquals(0, paddewwa.plane);
        assertEquals(2976, ghorrock.x); assertEquals(3872, ghorrock.y);
        assertEquals(8, Native950MagicBooks.teleports(Native950MagicBooks.ANCIENT).size());
        // Lunar: 11 single + 8 Tele-group + Western Kharazi Jungle + Mountain Camp.
        assertEquals(21, Native950MagicBooks.teleports(Native950MagicBooks.LUNAR).size());
        for (int id : new int[] {14873, 6845, 6846, 32261, 6847, 6848}) {
            Native950Magic.Spell swap = Native950MagicBooks.spell(id);
            assertEquals(96, swap.level);
            assertEquals(3, swap.rune(9075)); assertEquals(2, swap.rune(564)); assertEquals(1, swap.rune(563));
        }
        assertEquals(130D, Native950MagicBooks.SWAP_XP, 1e-9);
        assertEquals(120_000L, Native950MagicBooks.SWAP_MILLIS);
    }

    @Test public void savedBookFieldIsValidatedAlone() {
        assertTrue(Native950MagicBooks.validSaved(new byte[] {1, 1}));
        assertTrue(Native950MagicBooks.validSaved(new byte[] {1, 2}));
        assertFalse(Native950MagicBooks.validSaved(new byte[] {1, 3}));
        assertFalse(Native950MagicBooks.validSaved(new byte[] {2, 1}));
        assertFalse(Native950MagicBooks.validSaved(new byte[] {1}));
        assertEquals(110, Native950MagicBooks.TAG);
    }

    @Test public void plankMakeFeesAreSeventyPercentOfTheSawmill() {
        // Plank Make table: 70, 175, 175, 350, 350, 350, 1050, 1400, 2450, 3500, 4200 coins.
        int[] fees = {70, 175, 175, 350, 350, 350, 1050, 1400, 2450, 3500, 4200};
        assertEquals(fees.length, Native950LunarSpells.PLANKS.length);
        for (int i = 0; i < fees.length; i++) assertEquals(fees[i], Native950LunarSpells.PLANKS[i][2]);
    }
}
