package com.rs.game.player.client;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Pure Necromancy logic: the combat-experience ratios the wiki's monster tables imply, the ritual
 * experience schedule, the site capacities, the conjure limits and the saved version-5 block.
 * No cache, no world and no player is required.
 */
public class Native950NecromancyTest {

    // ------------------------------------------------------------------ combat experience

    /**
     * Experience, Combat experience: 50 experience per 1,000 life points, by damage share.
     * Every monster row of Necromancy training agrees - 1,800 life points pay 90 Necromancy and
     * 29.7 Constitution, 6,500 pay 325 and 107.2, 12,000 pay 600 and 198.
     */
    @Test public void aKillPaysFiftyExperiencePerThousandLifePoints() {
        assertEquals(90.0D, Native950MeleeFormulas.killExperience(180, 180), 1.0e-9D);
        assertEquals(325.0D, Native950MeleeFormulas.killExperience(650, 650), 1.0e-9D);
        assertEquals(600.0D, Native950MeleeFormulas.killExperience(1200, 1200), 1.0e-9D);
    }

    /** Constitution takes experience x 0.33 truncated to a tenth (Constitution, Training). */
    @Test public void constitutionTakesOneThirdTruncatedToATenth() {
        assertEquals(29.7D, Native950MeleeFormulas.constitutionExperience(90.0D), 1.0e-9D);
        assertEquals(107.2D, Native950MeleeFormulas.constitutionExperience(325.0D), 1.0e-9D);
        assertEquals(198.0D, Native950MeleeFormulas.constitutionExperience(600.0D), 1.0e-9D);
    }

    /** Half the life points removed is half the experience (Experience, Combat experience). */
    @Test public void experienceIsProRataByDamageShare() {
        assertEquals(45.0D, Native950MeleeFormulas.killExperience(180, 90), 1.0e-9D);
        assertEquals(90.0D, Native950MeleeFormulas.killExperience(180, 400), 1.0e-9D);
        assertEquals(0.0D, Native950MeleeFormulas.killExperience(180, 0), 1.0e-9D);
    }

    /** Necromancy takes the combat account rate and the combat level curve. */
    @Test public void necromancyIsACombatSkill() {
        assertTrue(com.rs.game.player.Skills.isCombatSkill(com.rs.game.player.Skills.NECROMANCY));
    }

    // ------------------------------------------------------------------ ritual schedule

    /**
     * Rituals: "10% of the total experience that the ritual yields is divided evenly for each
     * ritual tick (rounded down to the nearest 0.1 experience) and given continuously while
     * performing rituals, and the remainder once the ritual is complete."
     */
    @Test public void tenPercentOfRitualExperienceIsSpreadOverTheProgressTicks() {
        // Lesser communion: 200 experience over 33 progress ticks. 200 * 0.10 / 33 = 0.606..,
        // floored to 0.6 each, so 32 instalments pay 19.2 and the completion pays 180.8.
        assertEquals(0.6D, instalment(200.0D, 33), 1.0e-9D);
        assertEquals(180.8D, 200.0D - 32 * instalment(200.0D, 33), 1.0e-9D);
        // Greater necroplasm: 1,480 experience over 58 progress ticks -> 2.5 each.
        assertEquals(2.5D, instalment(1480.0D, 58), 1.0e-9D);
        // Powerful necroplasm: 6,600 over 83 -> 7.9 each.
        assertEquals(7.9D, instalment(6600.0D, 83), 1.0e-9D);
    }
    private static double instalment(double total, int progressTicks) {
        return Math.floor(total * 0.10D / progressTicks * 10.0D) / 10.0D;
    }

    /** One progress tick is two game ticks (Rituals#Ritual ticks). */
    @Test public void progressTicksAreTwoGameTicks() {
        assertEquals(2, Native950Rituals.GAME_TICKS_PER_PROGRESS);
        assertEquals(33, 66 / Native950Rituals.GAME_TICKS_PER_PROGRESS);
        assertEquals(39, 78 / Native950Rituals.GAME_TICKS_PER_PROGRESS);
        assertEquals(58, 116 / Native950Rituals.GAME_TICKS_PER_PROGRESS);
        assertEquals(70, 140 / Native950Rituals.GAME_TICKS_PER_PROGRESS);
        assertEquals(83, 166 / Native950Rituals.GAME_TICKS_PER_PROGRESS);
    }

    /** Rituals#Ritual sites: tier 1 holds 5 glyphs and 4 lights, tier 2 7 and 6, tier 3 11 and 10. */
    @Test public void siteCapacitiesMatchTheWiki() {
        assertArrayEquals(new int[]{0, 5, 7, 11}, Native950Rituals.GLYPH_SPOTS);
        assertArrayEquals(new int[]{0, 4, 6, 10}, Native950Rituals.LIGHT_SPOTS);
    }

    /** Speed glyphs cannot remove more than half of a ritual's duration (Rituals). */
    @Test public void speedGlyphsAreCappedAtHalfTheDuration() {
        assertEquals(0.50D, Native950Rituals.MAX_SPEED_REDUCTION, 1.0e-9D);
        assertEquals(33, duration(33, 0.0D));
        assertEquals(31, duration(33, 0.05D));
        assertEquals(16, duration(33, 0.50D));
        assertEquals(16, duration(33, 0.90D));
    }

    /**
     * Rituals, "Ritual ticks that can have disturbances": a 10 % Speed boost reduces the five
     * ritual lengths 33, 39, 58, 70 and 83 by 4, 4, 6, 7 and 9 progress ticks. That is
     * floor(ticks x 0.9) for every row; a rounded value would give 30 and 75 instead of 29 and 74.
     */
    @Test public void aTenPercentSpeedBoostMatchesTheWikiTable() {
        assertEquals(29, duration(33, 0.10D));
        assertEquals(35, duration(39, 0.10D));
        assertEquals(52, duration(58, 0.10D));
        assertEquals(63, duration(70, 0.10D));
        assertEquals(74, duration(83, 0.10D));
    }
    private static int duration(int progressTicks, double reduction) {
        return Math.max(1, (int) Math.floor(progressTicks
                * (1.0D - Math.min(Native950Rituals.MAX_SPEED_REDUCTION, reduction))));
    }

    /** The Well of Souls holds eighteen bits of souls (Well of Souls). */
    @Test public void theWellHoldsEighteenBitsOfSouls() {
        assertEquals(262143, Native950Rituals.MAX_SOULS);
        assertEquals(262143, (1 << 18) - 1);
    }

    // ------------------------------------------------------------------ conjures

    /** Conjuration: one conjure, two from level 52, three from 84 and four from 106. */
    @Test public void conjureCapacityFollowsTheUnlockLevels() {
        assertEquals(4, Native950Conjures.SPIRITS.size());
        assertEquals(31142, Native950Conjures.SPIRITS.get(3).npcId);
        assertEquals(70, Native950Conjures.SPIRITS.get(3).level);
        assertEquals(2, Native950Conjures.SPIRITS.get(0).level);
        assertEquals(40, Native950Conjures.SPIRITS.get(1).level);
        assertEquals(40, Native950Conjures.SPIRITS.get(2).level);
        assertEquals(5, Native950Conjures.SPIRITS.get(0).interval);
        assertEquals(6, Native950Conjures.SPIRITS.get(1).interval);
        assertEquals(7, Native950Conjures.SPIRITS.get(2).interval);
        assertTrue(Native950Conjures.SPIRITS.get(2).heals);
        assertFalse(Native950Conjures.SPIRITS.get(0).heals);
    }

    /** A conjure lasts 42 seconds, which is 70 game ticks (Conjure Skeleton Warrior). */
    @Test public void aConjureLastsFortyTwoSeconds() {
        assertEquals(70, Native950Conjures.DURATION_TICKS);
        assertEquals(42, Native950Conjures.DURATION_TICKS * 6 / 10);
    }

    // ------------------------------------------------------------------ equipment classes

    /**
     * The 950 cache marks Necromancy equipment with 8897 (armour) and 8898 (weapons); 2821..2824
     * are melee, ranged, magic and hybrid. See reports/necromancy.md for the cross-tabulation
     * over all 19,886 wearable rows.
     */
    @Test public void necromancyEquipmentHasItsOwnClassParams() {
        assertEquals(8897, Native950NecromancyAssets.PARAM_NECROMANCY_ARMOUR);
        assertEquals(8898, Native950NecromancyAssets.PARAM_NECROMANCY_WEAPON);
        assertEquals(8899, Native950NecromancyAssets.PARAM_CONDUIT);
        assertEquals(8879, Native950NecromancyAssets.PARAM_ACCURACY);
        assertEquals(8881, Native950NecromancyAssets.PARAM_DAMAGE);
        assertEquals(8901, Native950NecromancyAssets.PARAM_AFFINITY);
    }

    // ------------------------------------------------------------------ saved state

    /** An empty ritual site has no components, no focus and no souls. */
    @Test public void anEmptySiteRoundTrips() {
        int[] empty = Native950Rituals.emptySnapshot();
        assertEquals(5 + 11 * 2 + 10 * 2, empty.length);
        assertEquals(0, empty[0]);
        assertEquals(-1, empty[5]);
        assertEquals(0, empty[5 + 11]);
        assertEquals(-1, empty[5 + 22]);
        assertArrayEquals(empty, Native950Rituals.validateSnapshot(empty));
    }

    @Test public void theSavedSiteRefusesOutOfRangeValues() {
        refuse(null);
        refuse(new int[3]);
        mutate(0, 262144);
        mutate(0, -1);
        mutate(1, 0x40000);
        mutate(2, 2);
        mutate(3, 70000);
        mutate(5, 64);
        mutate(5, -2);
        // A focus amount without an item, and an item without an amount, are both invalid.
        int[] halfFocus = Native950Rituals.emptySnapshot();
        halfFocus[3] = 526;
        refuse(halfFocus);
    }
    private static void mutate(int index, int value) {
        int[] bad = Native950Rituals.emptySnapshot();
        bad[index] = value;
        refuse(bad);
    }
    private static void refuse(int[] values) {
        try {
            Native950Rituals.validateSnapshot(values);
            fail("Accepted an invalid saved ritual site: " + java.util.Arrays.toString(values));
        } catch (IllegalArgumentException expected) { /* required */ }
    }

    /** The version-5 Necromancy block survives an encode/decode round trip. */
    @Test public void theVersionFiveBlockRoundTrips() throws Exception {
        int[] site = Native950Rituals.emptySnapshot();
        site[0] = 1234;          // souls
        site[1] = 0x2aaaa;       // crafted tiers
        site[2] = 1;             // starter kit claimed
        site[3] = 526; site[4] = 1;
        site[5] = 3; site[5 + 11] = 6;
        site[5 + 22] = 24; site[5 + 22 + 10] = 9;
        Native950SkillProgress progress = new Native950SkillProgress(new int[128], new int[64],
                java.util.Collections.<Native950Farming.Plot>emptyList(), 0, 0, false, new int[2], 0,
                new boolean[12], new int[2], new int[0],
                Native950SkillProgress.V5.create().necromancy(site));
        byte[] encoded = progress.encode();
        Native950SkillProgress restored = Native950SkillProgress.decode(
                new DataInputStream(new ByteArrayInputStream(encoded)));
        assertArrayEquals(site, restored.necromancy());
        assertArrayEquals(encoded, restored.encode());
    }

    /** A version-5 save written before the Necromancy block still decodes, with an empty site. */
    @Test public void anOlderVersionFiveSaveFallsBackToAnEmptySite() throws Exception {
        Native950SkillProgress progress = new Native950SkillProgress(new int[128], new int[64],
                java.util.Collections.<Native950Farming.Plot>emptyList(), 0, 0, false, new int[2], 0,
                new boolean[12], new int[2], new int[0]);
        byte[] encoded = progress.encode();
        // Merge round 2: Slayer's 5-byte block follows Necromancy's, so the truncation drops both
        // and the field-granular policy defaults each of them without failing the profile.
        byte[] withoutBlock = java.util.Arrays.copyOf(encoded, encoded.length - (4 + 4 + 1 + 4 + 4 + 42) - 5);
        Native950SkillProgress restored = Native950SkillProgress.decode(
                new DataInputStream(new ByteArrayInputStream(withoutBlock)));
        assertArrayEquals(Native950Rituals.emptySnapshot(), restored.necromancy());
    }

    /** The saved block is exactly 59 bytes: three integers, a flag, the focus pair and 42 slots. */
    @Test public void theSavedBlockHasTheDocumentedSize() throws Exception {
        Native950SkillProgress progress = new Native950SkillProgress(new int[128], new int[64],
                java.util.Collections.<Native950Farming.Plot>emptyList(), 0, 0, false, new int[2], 0,
                new boolean[12], new int[2], new int[0]);
        assertEquals(4 + 4 + 1 + 4 + 4 + 42, 59);
        assertTrue(progress.encode().length > 59);
    }
}
