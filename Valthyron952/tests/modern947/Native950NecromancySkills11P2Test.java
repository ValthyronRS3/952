package com.rs.game.player.client;

import java.io.*;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * SKILLS11P2 necromancy: wiki tables and rules that need no cache - Necromancy cape prices and perk records, the Ungael
 * ritual site numbers, Lupe's weekly supplies, the Underworld Grimoire teleports and bone lists, the Raising Rituals ritual
 * types, and the saved blocks (progress version 1 and 2, the Ungael tag 142).
 */
public class Native950NecromancySkills11P2Test {

    /** [[Necromancy cape]] / [[The Spirit of Mastery]]: 99,000, 92,000 with a ring of charos (a), master 120,000. */
    @Test public void capePricesAndPerkNumbers() {
        assertEquals(99000, Native950NecromancyCape.PRICE);
        assertEquals(92000, Native950NecromancyCape.CHAROS_PRICE);
        assertEquals(120000, Native950NecromancyCape.MASTER_PRICE);
        assertEquals(10, Native950NecromancyCape.BONE_SHIELD_SAVE_PERCENT);
        assertEquals(30310, Native950NecromancyCape.SPIRIT_OF_ACCOMPLISHMENT);
        assertEquals(30312, Native950NecromancyCape.SPIRIT_OF_MASTERY);
        // Alteration glyph records: Multiply I (55650) .. Attraction III (55661), nothing else.
        assertTrue(Native950NecromancyCape.isAlterationRecord(55650));
        assertTrue(Native950NecromancyCape.isAlterationRecord(55661));
        assertFalse(Native950NecromancyCape.isAlterationRecord(55649)); // Change III is foundational
        assertFalse(Native950NecromancyCape.isAlterationRecord(55662)); // a light source
        assertEquals(5, Native950NecromancyCape.GLYPH_CAPES.length); // cape, (t), hooded, hooded (t), master
    }

    /** [[Glyphs]] durability table, Ungael in parentheses: 6 (7), 12 (14), 18 (21), 3 (3), 6 (7), 9 (10). */
    @Test public void ungaelDurabilityIsTwentyPercentRoundedDown() {
        int[][] rows = {{6, 7}, {12, 14}, {18, 21}, {3, 3}, {6, 7}, {9, 10}};
        for (int[] row : rows) assertEquals(row[1], Native950NecromancyUngael.ungaelDurability(row[0]));
    }

    /** The disturbance pages' Ungael multipliers are 0.8 x the Um ones (e.g. Wandering soul 0.22848, Defile 1.14272). */
    @Test public void ungaelDisturbanceMultipliers() {
        assertEquals(Native950NecromancyDisturbances.lampXp(99, 0.22848),
                Native950NecromancyDisturbances.lampXp(99, Native950NecromancyDisturbances.Type.WANDERING_SOUL.lamp * 0.8D), 1e-9);
        assertEquals(Native950NecromancyDisturbances.lampXp(99, 1.14272),
                Native950NecromancyDisturbances.lampXp(99, Native950NecromancyDisturbances.Type.DEFILE.lamp * 0.8D), 1e-9);
        assertEquals(Native950NecromancyDisturbances.lampXp(99, 0.91424),
                Native950NecromancyDisturbances.lampXp(99, Native950NecromancyDisturbances.Type.SOUL_STORM.lamp * 0.8D), 1e-9);
    }

    /** [[Lupe]] weekly supplies, cumulative by grimoire tier. */
    @Test public void lupeWeeklySupplies() {
        assertEquals("[527x60]", describe(Native950NecromancyLupe.supplies(1)));
        assertEquals("[527x60, 535x20, 55635x20, 55595x20]", describe(Native950NecromancyLupe.supplies(2)));
        assertEquals("[527x60, 535x20, 55635x20, 55595x20, 537x20, 55636x12, 55596x12]", describe(Native950NecromancyLupe.supplies(3)));
        assertEquals("[527x60, 535x20, 55635x20, 55595x20, 537x20, 55636x12, 55596x12, 55597x8]", describe(Native950NecromancyLupe.supplies(4)));
        assertEquals(100, Native950NecromancyLupe.SLIME_PRICE);
    }
    static String describe(List<com.rs.game.item.Item> items) {
        List<String> out = new ArrayList<String>();
        for (com.rs.game.item.Item i : items) out.add(i.getId() + "x" + i.getAmount());
        return out.toString();
    }

    /** {{Underworld Grimoire}}: destinations per tier and the bone lists. */
    @Test public void grimoireDestinationsAndBones() {
        assertEquals(Arrays.asList("Um Smithy"), Native950NecromancyGrimoire.destinations(1));
        assertEquals(Arrays.asList("Um Smithy", "Um Ritual Site", "Ungael Ritual Site"), Native950NecromancyGrimoire.destinations(3));
        assertEquals(Arrays.asList("Um Smithy", "Um Ritual Site", "Ungael Ritual Site", "Lupe"), Native950NecromancyGrimoire.destinations(4));
        assertTrue(Native950NecromancyGrimoire.collects(1, 532));    // big bones
        assertFalse(Native950NecromancyGrimoire.collects(1, 534));   // baby dragon bones need G2
        assertTrue(Native950NecromancyGrimoire.collects(2, 6812));   // wyvern bones
        assertTrue(Native950NecromancyGrimoire.collects(3, 51858));  // dragonkin bones
        assertFalse(Native950NecromancyGrimoire.collects(3, 18830)); // frost dragon bones need G4
        assertTrue(Native950NecromancyGrimoire.collects(4, 35010));  // reinforced dragon bones
        assertFalse(Native950NecromancyGrimoire.collects(4, 4834));  // ordinary ourg bones are not listed
    }

    /** [[Unfinished business]] preferred types. */
    @Test public void unfinishedBusinessTypes() {
        assertEquals(Arrays.asList("Communion", "Ectoplasm", "Ensoul", "Essence", "Miscellaneous", "Necroplasm"),
                Arrays.asList(Native950NecromancyRitualExtras.TYPES));
    }

    /** Tag 141: version 1 blocks still decode; version 2 round-trips; a bad cape glyph is refused. */
    @Test public void progressBlockVersions() throws IOException {
        assertTrue(Native950NecromancyStorage.validProgress(new byte[]{1, 0, 5, 0, 1, (byte) 0xD8, (byte) 0xC0})); // 5 moths, crafted 55488
        Native950NecromancyStorage.Progress p = new Native950NecromancyStorage.Progress();
        p.moths = 3; p.capeGlyph = 55651; p.lupeWeek = 2910; p.impGlyph = 55659; p.ubTarget = 6; p.ubDone = 2; p.ubPreferred = 5; p.ubXp = 400.0D;
        p.grimoireFlags = 1; p.teleportDay = 20360; p.smithyTeleports = 4; p.siteTeleports = 10; p.lupeTeleportDay = 20359;
        byte[] data = p.encode();
        assertEquals(2, data[0]);
        Native950NecromancyStorage.Progress back = Native950NecromancyStorage.Progress.decode(data);
        assertEquals(55651, back.capeGlyph); assertEquals(2910, back.lupeWeek); assertEquals(55659, back.impGlyph);
        assertEquals(6, back.ubTarget); assertEquals(2, back.ubDone); assertEquals(5, back.ubPreferred); assertEquals(400.0D, back.ubXp, 0);
        assertEquals(1, back.grimoireFlags); assertEquals(20360, back.teleportDay); assertEquals(4, back.smithyTeleports);
        assertEquals(10, back.siteTeleports); assertEquals(20359, back.lupeTeleportDay);
        p.capeGlyph = 55640; // Elemental III is not an alteration glyph
        assertFalse(Native950NecromancyStorage.validProgress(p.encode()));
    }

    /** Tag 142: the Ungael block (site, Zorgoth counter, other layout) validates like the ritual snapshot. */
    @Test public void ungaelBlock() throws IOException {
        Native950NecromancyUngael.Saved s = new Native950NecromancyUngael.Saved();
        assertNull(s.encode());
        s.site = Native950NecromancyUngael.UNGAEL; s.zorgoth = 42; s.other = Native950Rituals.emptySnapshot();
        byte[] data = s.encode();
        assertTrue(Native950NecromancyUngael.validSaved(data));
        Native950NecromancyUngael.Saved back = Native950NecromancyUngael.Saved.decode(data);
        assertEquals(1, back.site); assertEquals(42, back.zorgoth); assertArrayEquals(Native950Rituals.emptySnapshot(), back.other);
        data[1] = 7; // unknown site
        assertFalse(Native950NecromancyUngael.validSaved(data));
    }
}
