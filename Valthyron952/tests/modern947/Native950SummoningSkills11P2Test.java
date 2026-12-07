// SKILLS11P2 summoning: wiki tables behind the new familiar combat rows, combat scrolls, scroll storage/autofire (no cache).
package com.rs.game.player.client;

import org.junit.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.junit.Assert.*;

public class Native950SummoningSkills11P2Test {

    static Map<Integer, String[]> combatRows() throws Exception {
        Map<Integer, String[]> rows = new LinkedHashMap<>();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                Native950SummoningSkills11P2Test.class.getResourceAsStream("/native950/familiar-combat-950.tsv"), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) if (!line.startsWith("#") && !line.isEmpty()) {
                String[] c = line.split("\t", -1);
                assertNull("duplicate row " + c[0], rows.put(Integer.parseInt(c[0]), c));
            }
        }
        return rows;
    }

    /** Every new row equals its familiar page's {{Infobox Monster}} (29 Sep 2026): LP, attack/ranged/magic, defence, style. */
    @Test public void newFamiliarCombatRowsMatchTheirWikiInfoboxes() throws Exception {
        Map<Integer, String[]> rows = combatRows();
        assertEquals(Native950FamiliarCombat.CATALOGUE, rows.size());
        assertEquals(63, rows.size()); // Includes the independently verified Ancient Hellhound.
        for (int[] w : Native950SummoningSkills11P2Acceptance.WIKI_ROWS) {
            String[] r = rows.get(w[0]);
            assertNotNull("row " + w[0], r);
            for (int i = 1; i <= 6; i++) assertEquals("pouch " + w[0] + " column " + i, w[i], Integer.parseInt(r[i + 1]));
            int anim = Integer.parseInt(r[8]);
            assertTrue("sequence " + w[0], anim == -1 || anim > 0);
        }
        assertFalse("ice nihil is Necromancy-styled", rows.containsKey(31416));
    }

    /** Every combat scroll page's number and effect, as the table implements it. */
    @Test public void combatScrollsMatchTheirWikiPages() {
        int[][] caps = { // scroll, max LP (-1 = familiar's own), hits, extra targets, stun ticks, bind ticks
            {12459, 80, 1, 0, 0, 0}, {12839, -1, 1, 4, 0, 0}, {12446, -1, 1, 4, 0, 0}, {12834, -1, 1, 8, 0, 0},
            {12447, -1, 1, 0, 0, 0}, {12448, -1, 1, 0, 0, 0}, {12458, 100, 1, 0, 0, 0}, {12454, -1, 1, 0, 0, 0},
            {12453, 720, 1, 0, 0, 0}, {12836, -1, 1, 0, 0, 0}, {12840, -1, 1, 0, 0, 0}, {12835, -1, 2, 0, 0, 0},
            {12455, 763, 1, 0, 0, 0}, {12468, 791, 1, 5, 0, 0}, {12467, 1036, 1, 0, 0, 0}, {12452, -1, 1, 0, 0, 0},
            {12451, 921, 1, 0, 3, 0}, {14622, -1, 1, 0, 0, 0}, {34834, -1, 1, 0, 0, 0}, {12449, 964, 1, 0, 0, 0},
            {12450, -1, 1, 0, 0, 3}, {12841, 853, 1, 0, 0, 0}, {12831, 1008, 3, 0, 0, 0}, {12457, 1022, 1, 0, 0, 0},
            {12456, 1080, 1, 0, 2, 0}, {12837, 1300, 1, 0, 0, 0}, {12832, 1108, 1, 0, 0, 0}, {31401, -1, 1, 0, 6, 0},
            {12833, -1, 1, 0, 0, 0}, {34146, -1, 1, 6, 0, 0}};
        for (int[] c : caps) {
            Native950FamiliarCombatScrolls.Spec s = Native950FamiliarCombatScrolls.spec(c[0]);
            assertNotNull("spec " + c[0], s);
            assertEquals("max " + c[0], c[1], s.maxLp);
            assertEquals("hits " + c[0], c[2], s.hits);
            assertEquals("targets " + c[0], c[3], s.extraTargets);
            assertEquals("stun " + c[0], c[4], s.stunTicks);
            assertEquals("bind " + c[0], c[5], s.bindTicks);
            assertTrue(Native950FamiliarCombat.offensive(c[0]));
        }
        assertEquals(Native950FamiliarCombatScrolls.Effect.HEAL_HALF, Native950FamiliarCombatScrolls.spec(12447).effect);
        assertEquals(Native950FamiliarCombatScrolls.Effect.PRAYER, Native950FamiliarCombatScrolls.spec(12454).effect);
        assertEquals(Native950FamiliarCombatScrolls.Effect.TRIPLE, Native950FamiliarCombatScrolls.spec(12836).effect);
        assertEquals(Native950FamiliarCombatScrolls.Effect.POISON_HALF, Native950FamiliarCombatScrolls.spec(12467).effect);
        assertEquals(Native950FamiliarCombatScrolls.Effect.POISON, Native950FamiliarCombatScrolls.spec(12832).effect);
        assertEquals(Native950FamiliarCombatScrolls.Effect.EXPLODE, Native950FamiliarCombatScrolls.spec(12834).effect);
        assertEquals(Native950FamiliarCombatScrolls.Effect.BOIL, Native950FamiliarCombatScrolls.spec(12833).effect);
        assertEquals(4, Native950FamiliarCombatScrolls.spec(34146).radius);
        assertEquals(200, Native950FamiliarCombatScrolls.POISON_LP);
        assertEquals(50, Native950FamiliarCombatScrolls.PRAYER_POINTS);
        assertEquals(5312, Native950FamiliarCombatScrolls.ACORN);
        assertEquals(592, Native950FamiliarCombatScrolls.ASHES);
    }

    /** Autofire modes from the {{Infobox Summoning familiar}} "autofire" field; storage limits from [[Summoning scrolls]]. */
    @Test public void scrollStoreAndAutofireFollowTheWiki() throws Exception {
        assertEquals(500, Native950FamiliarScrollStore.MAX_STORED);
        assertEquals(30, Native950FamiliarScrollStore.MAX_AUTOFIRE_SECONDS);
        int seconds = 0, attacks = 0, none = 0;
        for (String[] r : Native950SummoningSkills11Test.wikiScrolls()) {
            int id = Integer.parseInt(r[0]);
            switch (Native950FamiliarScrollStore.mode(id)) {
                case SECONDS: seconds++; assertFalse(r[1], Native950FamiliarCombat.offensive(id)); break;
                case FAMILIAR_ATTACKS: attacks++; break;
                default: none++;
            }
        }
        assertEquals(9, seconds);
        assertEquals(38, attacks); // every combat scroll except Explode and Rise From the Ashes (x2)
        assertEquals(28, none);
        assertEquals(Native950FamiliarScrollStore.Mode.NONE, Native950FamiliarScrollStore.mode(12834));
        assertEquals(Native950FamiliarScrollStore.Mode.NONE, Native950FamiliarScrollStore.mode(14622));
        assertEquals(Native950FamiliarScrollStore.Mode.SECONDS, Native950FamiliarScrollStore.mode(12441));
        assertEquals(2, Native950FamiliarScrollStore.intervalTicks(1));
        assertEquals(5, Native950FamiliarScrollStore.intervalTicks(3));
        assertEquals(50, Native950FamiliarScrollStore.intervalTicks(30));
        assertTrue(Native950FamiliarScrollStore.validSaved(new byte[]{1, 0, 0, 0x30, (byte) 0xc9, 1, (byte) 0xf4, 30}));   // 12489? any id, 500, 30 s
        assertTrue(Native950FamiliarScrollStore.validSaved(new byte[]{1, 0, 0, 0, 0, 0, 0, 5}));                        // no scrolls, autofire 5
        assertFalse(Native950FamiliarScrollStore.validSaved(new byte[]{1, 0, 0, 0x30, (byte) 0xc9, 1, (byte) 0xf5, 0}));  // 501
        assertFalse(Native950FamiliarScrollStore.validSaved(new byte[]{1, 0, 0, 0, 0, 0, 3, 0}));                        // count without a scroll
        assertFalse(Native950FamiliarScrollStore.validSaved(new byte[]{2, 0, 0, 0, 0, 0, 0, 0}));                        // unknown version
        assertFalse(Native950FamiliarScrollStore.validSaved(new byte[]{1, 0, 0, 0, 0, 0, 0}));                           // short
    }

    @Test public void objectScrollsAndPerks() {
        assertEquals(new HashSet<>(Arrays.asList("tree", "oak", "hollow", "willow", "arctic_pine", "eucalyptus", "maple", "yew", "magic")),
                Native950FamiliarScrollTargets.MULTICHOP_FAMILIES);
        assertEquals(15, Native950FamiliarScrollTargets.GENERATE_COMPOST_BUCKETS);
        assertEquals(10, Native950FamiliarScrollTargets.SUPERCOMPOST_PERCENT);
        assertEquals(60_000L, Native950FamiliarScrollTargets.DIG_MS);
        assertEquals(300_000L, Native950FamiliarScrollTargets.DIG_MAX_MS);
        assertEquals(50, Native950FamiliarScrollTargets.VENOM_TICKS);
        assertEquals(92000, Native950SummoningCape.CHAROS_PRICE);
        assertEquals(19893, Native950SummoningPerks.SPIRIT_CAPE);
    }
}
