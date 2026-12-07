package com.rs.game.player.client;

import com.rs.game.player.Skills;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Pure-logic cover for the fourth-pass Fishing tables: the wiki catch values, the catch curve, the attempt and
 * bait priority orders, the tool substitution rules and the saved flag byte. Nothing here needs a cache; the
 * acceptance program is what proves the same rows against the real 950 definitions.
 */
public final class Native950FishingTablesTest {

    private static Native950FishingTables.Catch fish(String key) {
        Native950FishingTables.Catch fish = Native950FishingTables.fish(key);
        assertNotNull("missing catch row " + key, fish);
        return fish;
    }

    private static void row(String key, int item, int level, double xp, int low, int high) {
        Native950FishingTables.Catch fish = fish(key);
        assertEquals(key + " item", item, fish.itemId);
        assertEquals(key + " level", level, fish.level);
        assertEquals(key + " xp", xp, fish.xp, 0.0001);
        assertEquals(key + " lowchance", low, fish.low);
        assertEquals(key + " highchance", high, fish.high);
    }

    /** Every value is Module:Fishing chance calculator/data, cross-checked with the named item page. */
    @Test public void catchTableMatchesTheWikiChanceModule() {
        row("SHRIMPS", 317, 1, 10, 48, 256);
        row("CRAYFISH", 13435, 1, 10, 200, 256);
        row("MINNOW", 30076, 1, 12, 200, 256);
        row("SARDINE", 327, 5, 20, 32, 192);
        row("KARAMBWANJI", 3150, 5, 5, 100, 250);
        row("HERRING", 345, 10, 30, 24, 128);
        row("ANCHOVIES", 321, 15, 40, 24, 128);
        row("MACKEREL", 353, 16, 20, 5, 65);
        row("OYSTER", 407, 16, 10, 3, 7);
        row("SEAWEED", 401, 16, 1, 10, 10);
        row("CASKET", 405, 16, 0, 1, 2);
        row("LEATHER_GLOVES", 1059, 16, 1, 10, 10);
        row("LEATHER_BOOTS", 1061, 16, 1, 10, 10);
        row("TROUT", 335, 20, 50, 32, 192);
        row("COD", 341, 23, 45, 4, 55);
        row("PIKE", 349, 25, 60, 16, 96);
        row("SLIMY_EEL", 3379, 28, 65, 10, 80);
        row("SALMON", 331, 30, 70, 16, 96);
        row("FROG_SPAWN", 5004, 33, 75, 16, 96);
        row("SWAMP_WEED", 10978, 33, 1, 10, 10);
        row("TUNA", 359, 35, 80, 8, 64);
        row("RAINBOW_FISH", 10138, 38, 80, 8, 64);
        row("CAVE_EEL", 5001, 38, 80, 10, 80);
        row("LOBSTER", 377, 40, 90, 6, 95);
        row("BASS", 363, 46, 100, 3, 40);
        row("LEAPING_TROUT", 11328, 48, 50, 32, 192);
        row("SWORDFISH", 371, 50, 100, 4, 48);
        row("DESERT_SOLE", 40287, 52, 60, 28, 170);
        // Raw lava eel: the item page says 60 XP, the chance module still says 30. The item page wins here.
        row("LAVA_EEL", 2148, 53, 60, 16, 96);
        row("LEAPING_SALMON", 11330, 58, 70, 16, 96);
        row("CATFISH", 40289, 60, 85, 18, 80);
        row("MONKFISH", 7944, 62, 120, 48, 90);
        row("KARAMBWAN", 3142, 65, 105, 100, 250);
        row("LEAPING_STURGEON", 11332, 70, 80, 8, 64);
        row("BELTFISH", 40291, 72, 92, 7, 62);
        row("SHARK", 383, 76, 110, 3, 40);
        row("GREAT_WHITE_SHARK", 34727, 80, 130, 3, 40);
        row("CAVEFISH", 15264, 85, 300, 1, 36);
        row("ROCKTAIL", 15270, 90, 380, 1, 32);
        row("SMALL_URCHIN", 35721, 93, 310, 10, 55);
        row("MEDIUM_URCHIN", 35722, 95, 330, 10, 55);
        row("LARGE_URCHIN", 35723, 97, 350, 10, 55);
    }

    /** Barbarian Fishing: the split is 50/70/80 Fishing plus 5/6/7 Strength and Agility, not the summed figures. */
    @Test public void barbarianAndBarehandedCatchesCarryTheirSideSkills() {
        Native950FishingTables.Catch trout = fish("LEAPING_TROUT");
        assertEquals(2, trout.extraSkill.length);
        assertEquals(Skills.STRENGTH, trout.extraSkill[0]);
        assertEquals(Skills.AGILITY, trout.extraSkill[1]);
        assertEquals(15, trout.extraLevel[0]);
        assertEquals(5, trout.extraXp[0], 0.0001);
        Native950FishingTables.Catch sturgeon = fish("LEAPING_STURGEON");
        assertEquals(45, sturgeon.extraLevel[0]);
        assertEquals(7, sturgeon.extraXp[1], 0.0001);
        row("TUNA_BAREHAND", 359, 55, 80, 8, 64);
        row("SWORDFISH_BAREHAND", 371, 70, 100, 4, 48);
        row("SHARK_BAREHAND", 383, 96, 110, 3, 40);
        assertEquals(35, fish("TUNA_BAREHAND").extraLevel[0]);
        assertEquals(8, fish("TUNA_BAREHAND").extraXp[0], 0.0001);
        assertEquals(76, fish("SHARK_BAREHAND").extraLevel[0]);
        assertEquals(11, fish("SHARK_BAREHAND").extraXp[0], 0.0001);
        assertTrue(fish("GREAT_WHITE_SHARK").greatWhiteToggle);
        assertFalse(fish("SHARK").greatWhiteToggle);
    }

    /**
     * jagexInterpolation from Module:Fishing chance calculator, rolled against 0..255. The boosted level is used
     * unclamped and the chance is clamped to 0..256/256, so 256 is a certainty and a negative interpolation is 0.
     */
    @Test public void catchRollIsTheWikiInterpolationWithTheWikiClamps() {
        assertEquals(200, Native950Fishing.catchRoll(1, 200, 256));
        assertEquals(228, Native950Fishing.catchRoll(50, 200, 256));   // wiki worked example: crayfish at 50
        assertEquals(76, Native950Fishing.catchRoll(50, 24, 128));     // wiki worked example: anchovies at 50
        assertEquals(152, Native950Fishing.catchRoll(50, 48, 256));    // wiki worked example: shrimps at 50
        assertEquals(48, Native950Fishing.catchRoll(1, 48, 256));
        assertEquals(256, Native950Fishing.catchRoll(99, 48, 256));
        assertEquals(256, Native950Fishing.catchRoll(104, 48, 256));   // a boost above 99 is not clamped away
        assertEquals(32, Native950Fishing.catchRoll(1, 32, 192));
        assertEquals(192, Native950Fishing.catchRoll(99, 32, 192));
        assertEquals(0, Native950Fishing.catchRoll(1, -11, 59));       // deep-sea magical spot lowchance
        assertEquals(59, Native950Fishing.catchRoll(99, -11, 59));
        assertTrue(Native950Fishing.catchRoll(50, 3, 40) > Native950Fishing.catchRoll(1, 3, 40));
    }

    /** Attempt order is the module's list order: the rolling chance stops at the first success. */
    @Test public void spotRowsKeepTheModuleAttemptOrderAndBaitPriority() {
        Native950FishingTables.Spot net = Native950FishingTables.row(327, 1);
        assertEquals(303, net.tool);
        assertEquals(4, net.delay);
        assertEquals(1, net.modes.length);
        assertEquals(0, net.modes[0].bait);
        assertEquals(321, net.modes[0].fish[0].itemId);
        assertEquals(317, net.modes[0].fish[1].itemId);

        Native950FishingTables.Spot bait = Native950FishingTables.row(327, 3);
        assertEquals(307, bait.tool);
        assertEquals(313, bait.modes[0].bait);
        assertEquals(345, bait.modes[0].fish[0].itemId);
        assertEquals(327, bait.modes[0].fish[1].itemId);

        // Stripy feathers take precedence and change what is caught (rainbow fish, not trout/salmon).
        Native950FishingTables.Spot lure = Native950FishingTables.row(328, 1);
        assertEquals(309, lure.tool);
        assertEquals(2, lure.modes.length);
        assertEquals(10087, lure.modes[0].bait);
        assertEquals(10138, lure.modes[0].fish[0].itemId);
        assertEquals(314, lure.modes[1].bait);
        assertEquals(331, lure.modes[1].fish[0].itemId);
        assertEquals(335, lure.modes[1].fish[1].itemId);

        // A1: 6267 is the crayfish spot. A2: the Lure/Bait "Bait" option is pike only.
        Native950FishingTables.Spot crayfish = Native950FishingTables.row(6267, 1);
        assertEquals(13431, crayfish.tool);
        assertEquals(13435, crayfish.modes[0].fish[0].itemId);
        assertEquals(1, crayfish.modes[0].fish.length);
        assertEquals(1, Native950FishingTables.row(329, 3).modes[0].fish.length);
        assertEquals(349, Native950FishingTables.row(329, 3).modes[0].fish[0].itemId);

        // A4: the big net's eight module rows, in the module's order.
        int[] bigNet = { 1061, 401, 1059, 353, 407, 405, 341, 363 };
        Native950FishingTables.Catch[] caught = Native950FishingTables.row(313, 1).modes[0].fish;
        assertEquals(bigNet.length, caught.length);
        for (int i = 0; i < bigNet.length; i++) assertEquals("big net slot " + i, bigNet[i], caught[i].itemId);

        // A5: shark, then the toggled great white; 5 ticks.
        Native950FishingTables.Spot harpoon = Native950FishingTables.row(313, 3);
        assertEquals(5, harpoon.delay);
        assertEquals(383, harpoon.modes[0].fish[0].itemId);
        assertEquals(34727, harpoon.modes[0].fish[1].itemId);
        assertEquals(1, harpoon.barehand.length);
        assertEquals(96, harpoon.barehand[0].level);

        // Barbarian rod: bait, then feathers, then offcuts, then caviar, then roe.
        int[] baits = { 313, 314, 11334, 11326, 11324 };
        Native950FishingTables.Spot otto = Native950FishingTables.row(2722, 1);
        assertEquals(11323, otto.tool);
        assertEquals(baits.length, otto.modes.length);
        for (int i = 0; i < baits.length; i++) assertEquals("otto bait " + i, baits[i], otto.modes[i].bait);
    }

    /** Cadence: 5 ticks for the module's delay=5 fish, 4 everywhere else. */
    @Test public void cadenceMatchesTheModuleDelayColumn() {
        assertEquals(4, Native950FishingTables.row(327, 1).delay);
        assertEquals(4, Native950FishingTables.row(328, 1).delay);
        assertEquals(4, Native950FishingTables.row(6267, 1).delay);
        assertEquals(5, Native950FishingTables.row(312, 3).delay);   // swordfish/tuna
        assertEquals(5, Native950FishingTables.row(313, 3).delay);   // shark
        assertEquals(5, Native950FishingTables.row(952, 1).delay);   // monkfish
        assertEquals(5, Native950FishingTables.row(3848, 1).delay);  // monkfish
        assertEquals(5, Native950FishingTables.row(8841, 1).delay);  // cavefish
        assertEquals(5, Native950FishingTables.row(8842, 1).delay);  // rocktail
        assertEquals(5, Native950FishingTables.row(800, 1).delay);   // lava eel
        assertEquals(4, Native950FishingTables.row(24571, 1).delay); // Menaphos
    }

    /** Every row is keyed by (npc, slot), carries a wiki page and only ever uses pinned families. */
    @Test public void everySpotRowIsWellFormed() {
        Set<Integer> keys = new HashSet<Integer>();
        assertTrue(Native950FishingTables.rows().size() > 100);
        for (Native950FishingTables.Spot spot : Native950FishingTables.rows()) {
            assertTrue("duplicate row " + spot, keys.add(Integer.valueOf(spot.key())));
            assertTrue(spot.slot == 1 || spot.slot == 3);
            assertTrue(spot.option.length() > 0);
            assertTrue(spot.wiki.length() > 0);
            assertTrue(spot.site.length() > 0);
            assertTrue(spot.delay == 4 || spot.delay == 5);
            assertTrue(spot.modes.length > 0);
            assertTrue(spot.lowestLevel() >= 1);
            for (Native950FishingTables.Mode mode : spot.modes) assertTrue(mode.fish.length > 0);
            assertTrue("6996 is repurposed in 950 and must never be a spot", spot.npcId != 6996);
            for (Native950FishingTables.Mode mode : spot.modes)
                for (Native950FishingTables.Catch fish : mode.fish) {
                    // Sea turtle and manta ray come only from the Fishing Trawler or the deep-sea magical spot.
                    assertTrue("trawler-only fish at " + spot, fish.itemId != 395 && fish.itemId != 389 || spot.npcId == 25216 || spot.npcId == 25217); // SKILLS15 fishing: the magical spots now exist
                }
        }
        assertTrue(Native950FishingTables.spotCandidate(6267));
        assertTrue(Native950FishingTables.spotCandidate(21778));
        assertFalse(Native950FishingTables.spotCandidate(6996));
        assertFalse(Native950FishingTables.spotCandidate(2725));
    }

    /** Substitutes follow the module's tool groups; the rod-o-matic is the only cross-family tool. */
    @Test public void toolSubstitutesAndBonusesFollowTheModuleGroups() {
        assertEquals(1.14, Native950FishingTables.toolBonus(42276), 0.0001);   // Tavia's rod
        assertEquals(1.08, Native950FishingTables.toolBonus(35719), 0.0001);   // crystal fishing rod
        assertEquals(1.09, Native950FishingTables.toolBonus(60101), 0.0001);   // dragon harpoon
        assertEquals(1.03, Native950FishingTables.toolBonus(36953), 0.0001);   // fishing rod-o-matic
        assertEquals(1.04, Native950FishingTables.toolBonus(50153), 0.0001);   // enhanced rod-o-matic
        assertEquals(1.0, Native950FishingTables.toolBonus(10129), 0.0001);    // barb-tail harpoon: no bonus
        assertEquals(1.0, Native950FishingTables.toolBonus(307), 0.0001);
        assertEquals(35, Native950FishingTables.toolLevel(10129));
        assertEquals(60, Native950FishingTables.toolLevel(60101));
        assertEquals(16, Native950FishingTables.toolLevel(20892));
        assertEquals(1, Native950FishingTables.toolLevel(307));
        assertTrue(contains(Native950FishingTables.substitutes("ROD"), 42276));
        assertTrue(contains(Native950FishingTables.substitutes("FLYROD"), 35719));
        assertTrue(contains(Native950FishingTables.substitutes("BARBROD"), 36953));
        assertTrue(contains(Native950FishingTables.substitutes("HARPOON"), 60101));
        assertTrue(contains(Native950FishingTables.substitutes("BIGNET"), 20892));
        assertTrue(contains(Native950FishingTables.substitutes("NET"), 20891));
        // The oily fishing rod has no substitute at all: the rod-o-matic cannot catch lava eels.
        assertEquals(0, Native950FishingTables.substitutes("OILYROD").length);
        assertEquals(0, Native950FishingTables.substitutes("VESSEL").length);
        assertTrue(Native950FishingTables.row(800, 1).noRodOMatic);
        assertTrue(Native950FishingTables.row(1236, 1).noRodOMatic);
        assertFalse(Native950FishingTables.row(327, 1).noRodOMatic);
    }

    private static boolean contains(int[] values, int wanted) {
        for (int value : values) if (value == wanted) return true;
        return false;
    }

    /** The version-5 save byte: four documented bits, everything else refused. */
    @Test public void savedFlagsAreBounded() {
        for (int flags = 0; flags <= Native950FishingTables.FLAG_MASK; flags++)
            assertEquals(flags, Native950FishingTables.validateFlags(flags));
        for (int flags : new int[] { 16, 32, 255, -1 }) {
            try {
                Native950FishingTables.validateFlags(flags);
                fail("accepted out-of-range Fishing flags " + flags);
            } catch (IllegalArgumentException expected) { /* bounded */ }
        }
        assertEquals(15, Native950FishingTables.FLAG_ROD_LEARNED | Native950FishingTables.FLAG_BAREHAND_LEARNED
                | Native950FishingTables.FLAG_BAREHAND_ACTIVE | Native950FishingTables.FLAG_GWS);
    }

    /** The extra natural spawns are real, regioned and only ever name spot ids the table knows. */
    @Test public void extraSpawnRowsAreRegionedAndOnlyNameKnownSpots() {
        int catherby = ((2846 >> 6) << 8) + (3431 >> 6);
        assertFalse(Native950FishingTables.spawnRows(catherby).isEmpty());
        assertTrue(Native950FishingTables.spawnRows(0).isEmpty());
        int rows = 0;
        for (int region = 0; region <= 0xFFFF; region++)
            for (Native950FishingTables.SpawnRow row : Native950FishingTables.spawnRows(region)) {
                assertEquals(region, row.regionId());
                assertTrue(row.plane >= 0 && row.plane <= 3);
                assertTrue("spawn row " + row.npcId + " is not a known spot",
                        row.npcId == Native950FishingTables.OTTO_NPC || Native950FishingTables.spotCandidate(row.npcId));
                assertTrue(row.wiki.length() > 0);
                rows++;
            }
        assertTrue("expected the wiki sites the 910 roster misses", rows > 120);
    }
}
