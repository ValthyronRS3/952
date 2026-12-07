package com.rs.game.player.client;

import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Pure Magic logic: the cache-derived spell table, the elemental damage rule, alchemy rounding,
 * the autocast save value and the bone/jewellery/bolt tables. No cache handle and no player is
 * needed - the tables are the pinned TSVs that ship with the build.
 */
public final class Native950MagicTest {

    @Test public void theTwentyElementalSpellsAreTheCacheLadderAndNothingElse() {
        List<Native950Magic.Spell> ladder = Native950Magic.elementalSpells();
        assertEquals(20, ladder.size());
        int[] elements = new int[5];
        for (Native950Magic.Spell spell : ladder) {
            elements[spell.element]++;
            // Elemental spells (RuneScape Wiki): damage is 9.6 x the spell's own level.
            assertEquals(96 * spell.level, spell.damage10);
            assertEquals(0.0D, spell.castExperience(), 1e-9);
            assertTrue(spell.basic);
            assertEquals(4, spell.cooldown);
        }
        for (int element = Native950Magic.AIR; element <= Native950Magic.FIRE; element++)
            assertEquals("five spells per element", 5, elements[element]);
        // Slayer Dart, Divine Storm, Storm of Armadyl and Crumble Undead are combat spells with an
        // element and the same damage curve, but the cache does not flag them as the basic ladder.
        for (int struct : new int[] {14767, 14777, 14790, 51273}) {
            Native950Magic.Spell spell = Native950Magic.spell(struct);
            assertNotNull("missing special combat spell " + struct, spell);
            assertFalse(spell.name + " must not be an autocast ladder spell", spell.elemental());
        }
    }

    @Test public void theAirLadderStillMatchesTheSecondPassRows() {
        for (Native950AutoSpells.Spell row : Native950AutoSpells.Spell.values()) {
            Native950Magic.Spell spell = Native950Magic.spell(row.struct);
            assertNotNull(row.name, spell);
            assertEquals(row.name, spell.name);
            assertEquals(row.level, spell.level);
            assertEquals(row.damageCap, spell.scaleCap);
            assertEquals(row.airRunes, spell.rune(556));
        }
        // Air Surge scales to 100, which is the value the cache and the Elemental spells table give.
        assertEquals(100, Native950AutoSpells.Spell.SURGE.damageCap);
    }

    @Test public void damageScaleTakesTheLowestOfLevelSpellCapAndWeaponTier() {
        Native950Magic.Spell strike = Native950Magic.spell(14738);
        Native950Magic.Spell surge = Native950Magic.spell(14793);
        assertEquals(16, Native950Magic.damageScale(strike, 99, 99));
        assertEquals(5, Native950Magic.damageScale(strike, 99, 5));
        assertEquals(1, Native950Magic.damageScale(strike, 1, 99));
        assertEquals(30, Native950Magic.damageScale(surge, 99, 30));
        assertEquals(99, Native950Magic.damageScale(surge, 99, 120));
        assertEquals(100, Native950Magic.damageScale(surge, 120, 120));
        // The same rule the second pass shipped for the air ladder.
        assertEquals(Native950AutoSpells.damageTier(99, 30, Native950AutoSpells.Spell.SURGE),
                Native950Magic.damageScale(surge, 99, 30));
        // 9.6 life points per scaled level, 14.4 for a two-handed staff (Ability damage).
        assertEquals(9.6D * 16, Native950Magic.spellDamage(strike, 99, 99, false), 1e-9);
        assertEquals(9.6D * 16 * 1.5D, Native950Magic.spellDamage(strike, 99, 99, true), 1e-9);
        assertEquals(9.6D * 5, Native950Magic.spellDamage(strike, 99, 5, false), 1e-9);
    }

    @Test public void magicWeaponTiersComeFromTheStoredWeaponAccuracy() {
        // Equipment tier: weapon accuracy is t^3/500 + 10t + 100.
        assertEquals(5, Native950MeleeFormulas.tierFromAccuracy(150));
        assertEquals(30, Native950MeleeFormulas.tierFromAccuracy(454));
        assertEquals(40, Native950MeleeFormulas.tierFromAccuracy(628));
        assertEquals(77, Native950MeleeFormulas.tierFromAccuracy(1783));
        assertEquals(100, Native950MeleeFormulas.tierFromAccuracy(3100));
        assertEquals(-1, Native950MeleeFormulas.tierFromAccuracy(151));
    }

    @Test public void skillingSpellsCarryTheWikiExperienceAndCastRate() {
        assertEquals(17.5D, Native950Magic.spell(14742).castExperience(), 1e-9);   // Lvl-1 Enchant
        assertEquals(37.0D, Native950Magic.spell(14754).castExperience(), 1e-9);   // Lvl-2 Enchant
        assertEquals(59.0D, Native950Magic.spell(14765).castExperience(), 1e-9);   // Lvl-3 Enchant
        assertEquals(67.0D, Native950Magic.spell(14772).castExperience(), 1e-9);   // Lvl-4 Enchant
        assertEquals(78.0D, Native950Magic.spell(14785).castExperience(), 1e-9);   // Lvl-5 Enchant
        assertEquals(97.0D, Native950Magic.spell(14797).castExperience(), 1e-9);   // Lvl-6 Enchant
        assertEquals(31.0D, Native950Magic.spell(14751).castExperience(), 1e-9);   // Low Level Alchemy
        assertEquals(65.0D, Native950Magic.spell(14770).castExperience(), 1e-9);   // High Level Alchemy
        assertEquals(53.0D, Native950Magic.spell(14762).castExperience(), 1e-9);   // Superheat Item
        assertEquals(25.0D, Native950Magic.spell(14747).castExperience(), 1e-9);   // Bones to Bananas
        assertEquals(35.5D, Native950Magic.spell(14776).castExperience(), 1e-9);   // Bones to Peaches
        // Cast rates: High Level Alchemy 5 ticks, Superheat 3, everything else 2.
        assertEquals(5, Native950Magic.castTicks(Native950Magic.spell(14770)));
        assertEquals(3, Native950Magic.castTicks(Native950Magic.spell(14751)));
        assertEquals(3, Native950Magic.castTicks(Native950Magic.spell(14762)));
        assertEquals(2, Native950Magic.castTicks(Native950Magic.spell(14742)));
        assertEquals(2, Native950Magic.castTicks(Native950Magic.spell(14740)));
    }

    @Test public void teleportRowsCarryTheirCacheArrivalTileAndExperience() {
        assertTile(11762, 2912, 3423, 0, 38.0D);   // Taverley
        assertTile(14753, 3212, 3434, 0, 35.0D);   // Varrock
        assertTile(14756, 3219, 3248, 0, 41.0D);   // Lumbridge
        assertTile(14759, 2965, 3378, 0, 48.0D);   // Falador
        assertTile(14763, 2757, 3478, 0, 55.5D);   // Camelot
        assertTile(14773, 2933, 4712, 2, 68.0D);   // Watchtower, first floor
        for (Native950Magic.Spell spell : Native950Magic.teleports())
            assertTrue(spell.name, spell.x > 0 && spell.y > 0 && spell.plane >= 0 && spell.plane <= 3);
    }

    private static void assertTile(int struct, int x, int y, int plane, double xp) {
        Native950Magic.Spell spell = Native950Magic.spell(struct);
        assertNotNull(spell);
        assertEquals(spell.name, x, spell.x);
        assertEquals(spell.name, y, spell.y);
        assertEquals(spell.name, plane, spell.plane);
        assertEquals(spell.name, xp, spell.castExperience(), 1e-9);
    }

    /* Alchemy coin values and the rune bill read ItemDefinitions, which needs the read-only cache
     * this JUnit run does not open; Native950MagicFourthPassAcceptance covers them against it. */

    @Test public void theBoneJewelleryAndBoltTablesAreComplete() {
        assertEquals(10, Native950MagicUtility.bones().size());
        // "Any bones up to and including big bones" (Bones to Bananas): both spells share the set.
        for (int bone : new int[] {526, 528, 530, 532, 2859, 3125, 3183, 3185, 3186, 3187})
            assertTrue("missing bone " + bone, Native950MagicUtility.bones().contains(Integer.valueOf(bone)));
        for (int excluded : new int[] {534, 536, 6729, 14793})
            assertFalse("bone " + excluded + " must be excluded",
                    Native950MagicUtility.bones().contains(Integer.valueOf(excluded)));
        assertEquals(49, Native950MagicUtility.enchants().size());
        assertArrayEquals(new int[] {14742, 2550}, Native950MagicUtility.enchants().get(Integer.valueOf(1637)));
        assertArrayEquals(new int[] {14797, 39808}, Native950MagicUtility.enchants().get(Integer.valueOf(6575)));
        assertArrayEquals(new int[] {14785, 1712}, Native950MagicUtility.enchants().get(Integer.valueOf(1702)));
        assertEquals(22, Native950MagicUtility.bolts().size());
        assertEquals(4, Native950MagicUtility.bolt(879).level);
        assertEquals(9236, Native950MagicUtility.bolt(879).product);
        assertEquals(10, Native950MagicUtility.bolt(879).count);
        assertEquals(9.0D, Native950MagicUtility.bolt(879).xp, 1e-9);
        // Cache experience wins over the wiki for the two rows that disagree.
        assertEquals(29.5D, Native950MagicUtility.bolt(880).xp, 1e-9);     // Pearl, wiki says 29
        assertEquals(33.5D, Native950MagicUtility.bolt(9336).xp, 1e-9);    // Topaz, wiki says 33
        assertEquals(99, Native950MagicUtility.bolt(41684).level);
        assertEquals(131.6D, Native950MagicUtility.bolt(41684).xp, 1e-9);
    }

    @Test public void cursesAndBindsCarryTheirCacheFlagsAndHoldTimes() {
        List<Native950Magic.Spell> targeted = Native950MagicTargetSpells.spells();
        assertEquals(9, targeted.size());
        // Bind 20 ticks, Snare 30, Entangle 40; the descriptions quote 12, 18 and 24 seconds.
        assertEquals(20, Native950Magic.spell(14750).freezeTicks);
        assertEquals(30, Native950Magic.spell(14766).freezeTicks);
        assertEquals(40, Native950Magic.spell(14791).freezeTicks);
        for (int struct : new int[] {14750, 14766, 14791}) {
            Native950Magic.Spell spell = Native950Magic.spell(struct);
            assertTrue(spell.name, spell.bind);
            assertFalse(spell.name, spell.curse);
            assertTrue(spell.name, spell.targeted());
        }
        // Every curse lasts one minute (param 8115) and changes a statistic, not life points.
        for (int struct : new int[] {14739, 14745, 14749, 14784, 14787, 14792}) {
            Native950Magic.Spell spell = Native950Magic.spell(struct);
            assertTrue(spell.name, spell.curse);
            assertFalse(spell.name, spell.bind);
            assertEquals(spell.name, 60, spell.curseSeconds);
            assertEquals(spell.name, 0, spell.damage10);
        }
        // Experience straight from param 2891: Confuse 13, Weaken 21, Curse 29, Bind 30, Snare 60,
        // Vulnerability 76, Enfeeble 83, Entangle 89, Stagger 90.
        assertEquals(13.0D, Native950Magic.spell(14739).castExperience(), 1e-9);
        assertEquals(21.0D, Native950Magic.spell(14745).castExperience(), 1e-9);
        assertEquals(29.0D, Native950Magic.spell(14749).castExperience(), 1e-9);
        assertEquals(30.0D, Native950Magic.spell(14750).castExperience(), 1e-9);
        assertEquals(60.0D, Native950Magic.spell(14766).castExperience(), 1e-9);
        assertEquals(76.0D, Native950Magic.spell(14784).castExperience(), 1e-9);
        assertEquals(83.0D, Native950Magic.spell(14787).castExperience(), 1e-9);
        assertEquals(89.0D, Native950Magic.spell(14791).castExperience(), 1e-9);
        assertEquals(90.0D, Native950Magic.spell(14792).castExperience(), 1e-9);
        // Teleport Block is a player-only spell and is never a creature target.
        for (Native950Magic.Spell spell : targeted) assertNotEquals(14795, spell.struct);
        // Confuse is level 1 in the cache and the infobox; the level-up table's 3 is stale.
        assertEquals(1, Native950Magic.spell(14739).level);
    }

    @Test public void lecternTabletsAreMagicProductionRecords() {
        // Enum 681 maps production category 4 to skill 6 Magic; every lectern record carries 2640 = 4,
        // so tablet making belongs to Magic, not Construction.
        assertEquals(43, Native950MagicUtility.tablets().size());
        assertEquals(36, Native950MagicUtility.lecterns().size());
        Native950MagicUtility.Tablet varrock = Native950MagicUtility.tablets().get(Integer.valueOf(8007));
        assertNotNull(varrock);
        assertEquals(25, varrock.level);
        assertEquals(35.0D, varrock.xp, 1e-9);
        assertFalse(varrock.gated);
        Native950MagicUtility.Tablet ghorrock = Native950MagicUtility.tablets().get(Integer.valueOf(38470));
        assertNotNull(ghorrock);
        assertEquals(96, ghorrock.level);
        assertEquals(106.0D, ghorrock.xp, 1e-9);
        assertTrue("the Ancient rows carry an extra requirement type", ghorrock.gated);
        Native950MagicUtility.Tablet enchant = Native950MagicUtility.tablets().get(Integer.valueOf(8021));
        assertNotNull(enchant);
        assertEquals(87, enchant.level);
        assertEquals(72.8D, enchant.xp, 1e-9);
        // Every row starts from soft clay and every level sits inside the skill's range.
        for (Native950MagicUtility.Tablet tablet : Native950MagicUtility.tablets().values()) {
            assertTrue(tablet.name, tablet.level >= 1 && tablet.level <= 120);
            assertTrue(tablet.name, tablet.xp > 0);
            boolean clay = false;
            for (com.rs.game.item.Item input : tablet.inputs)
                if (input.getId() == Native950MagicUtility.SOFT_CLAY) clay = true;
            assertTrue(tablet.name + " must start from soft clay", clay);
        }
        // The six Menaphos district tablets carry no Magic skill or experience and are excluded.
        for (int excluded : new int[] {40259, 40260, 40261, 40262, 40263, 40264})
            assertNull(Native950MagicUtility.tablets().get(Integer.valueOf(excluded)));
    }

    @Test public void theSavedAutocastValueOnlyAcceptsElementalSpells() {
        assertEquals(14738, Native950MagicProgress.validate(14738));
        assertEquals(14800, Native950MagicProgress.validate(14800));
        assertEquals(-1, Native950MagicProgress.validate(-1));
        assertEquals(-1, Native950MagicProgress.validate(14751));      // Low Level Alchemy
        assertEquals(-1, Native950MagicProgress.validate(14753));      // Varrock Teleport
        // SKILLS11 magic: Slayer Dart is an autocast spell once its staff requirement holds (wiki Slayer Dart), and the
        // Ancient combat rows are saved too (Ice Barrage).
        assertEquals(14767, Native950MagicProgress.validate(14767));   // Slayer Dart
        assertEquals(14823, Native950MagicProgress.validate(14823));   // Ice Barrage
        assertEquals(-1, Native950MagicProgress.validate(0));
        assertEquals(-1, Native950MagicProgress.validate(Integer.MAX_VALUE));
        assertEquals(-1, Native950MagicProgress.validate(Integer.MIN_VALUE));
    }

    @Test public void combinationRunesAndStavesAreDeclaredForEveryElement() {
        assertEquals(4, Native950Magic.RUNE_IDS.length - 11);
        assertEquals(556, Native950Magic.RUNE_IDS[0]);
        assertEquals(555, Native950Magic.RUNE_IDS[1]);
        assertEquals(557, Native950Magic.RUNE_IDS[2]);
        assertEquals(554, Native950Magic.RUNE_IDS[3]);
        // Every ordered element pair has exactly one combination rune (Combination runes).
        boolean[][] seen = new boolean[5][5];
        for (int[] row : Native950Magic.COMBINATION) {
            assertFalse(seen[row[1]][row[2]]);
            seen[row[1]][row[2]] = true;
            assertTrue(Native950MagicUtility.elementalRune(row[0]));
        }
        assertEquals(6, Native950Magic.COMBINATION.length);
        for (int element = Native950Magic.AIR; element <= Native950Magic.FIRE; element++) {
            assertTrue(Native950Magic.supplies(1 << (element - 1), element));
            assertFalse(Native950Magic.supplies(0, element));
        }
        assertTrue(Native950Magic.supplies(15, Native950Magic.FIRE));   // elemental battlestaff
    }

}
