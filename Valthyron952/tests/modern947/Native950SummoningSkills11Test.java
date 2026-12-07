// SKILLS11 summoning: wiki tables behind the special moves, passives, foragers and the Summoning cape (no cache).
package com.rs.game.player.client;

import com.rs.game.player.Skills;
import org.junit.After;
import org.junit.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.junit.Assert.*;

public class Native950SummoningSkills11Test {

    @After public void restoreRolls() {
        Native950FamiliarSpecialMoves.rolls = com.rs.utils.Utils::random;
        Native950FamiliarForaging.rolls = com.rs.utils.Utils::random;
    }

    static List<String[]> wikiScrolls() throws Exception {
        List<String[]> rows = new ArrayList<String[]>();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                Native950SummoningSkills11Test.class.getResourceAsStream("/native950/summoning-specials-wiki-950.tsv"), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) if (!line.startsWith("#") && !line.isEmpty()) rows.add(line.split("\t", -1));
        }
        return rows;
    }

    /** 75 surface scrolls (the obelisk's 91 scroll records share scrolls within families), each with its wiki cost and XP. */
    @Test public void everySurfaceScrollHasItsWikiCostAndHandling() throws Exception {
        List<String[]> rows = wikiScrolls();
        assertEquals(75, rows.size());
        int moves = 0, strikes = 0, refused = 0;
        for (String[] r : rows) {
            int id = Integer.parseInt(r[0]);
            int cost = Integer.parseInt(r[3]);
            assertTrue(r[1] + " cost " + cost, cost >= 3 && cost <= 30);
            assertTrue(r[1] + " xp", Double.parseDouble(r[2]) > 0);
            if (Native950FamiliarSpecials.WIKI_COST.containsKey(id)) assertEquals(r[1], cost, (int) Native950FamiliarSpecials.WIKI_COST.get(id));
            boolean move = Native950FamiliarSpecials.hasMove(id), strike = Native950FamiliarCombat.offensive(id);
            if ("move".equals(r[4])) { moves++; assertTrue(r[1] + " should resolve as a move", move && !strike); }
            else if ("strike".equals(r[4])) { strikes++; assertTrue(r[1] + " should resolve as a strike", strike && !move); }
            else { refused++; assertFalse(r[1] + " is listed as refused", move || strike); assertTrue(r[5].contains("|")); }
        }
        assertEquals(26 + 5, moves); // SKILLS11P2 summoning: Multichop, Regrowth, Generate Compost, Dig for Soil, Venom Shot
        // SKILLS11P2 summoning: 29 more combat scrolls resolve now that their familiars have wiki combat profiles.
        assertEquals(12 + 29, strikes);
        assertEquals(37 - 29 - 5, refused); // Howl, Famine, Enlightenment
    }

    /** [[Muspah scroll (Siphon Self)]] "costs 6" (cache 20); reborn phoenix scroll redirects to Phoenix scroll "costs 12". */
    @Test public void wikiCostOverridesAreExactlyTheTwoDisagreements() {
        assertEquals(2, Native950FamiliarSpecials.WIKI_COST.size());
        assertEquals(6, (int) Native950FamiliarSpecials.WIKI_COST.get(31332));
        assertEquals(12, (int) Native950FamiliarSpecials.WIKI_COST.get(34834));
    }

    /** Bull Rush maxima printed on the scroll pages; Dreadfowl Strike "up to 51 life points". */
    @Test public void offensiveScrollMaximaAreTheWikiFigures() {
        assertEquals(800, Native950FamiliarCombat.STRIKES.get(12461)[0]);
        assertEquals(734, Native950FamiliarCombat.STRIKES.get(12463)[0]);
        assertEquals(864, Native950FamiliarCombat.STRIKES.get(12464)[0]);
        assertEquals(993, Native950FamiliarCombat.STRIKES.get(12465)[0]);
        assertEquals(1123, Native950FamiliarCombat.STRIKES.get(12466)[0]);
        assertEquals(51, Native950FamiliarCombat.STRIKES.get(12445)[0]);
        for (int bull = 12461; bull <= 12466; bull++) assertEquals("Bull Rush is ranged", 1, Native950FamiliarCombat.STRIKES.get(bull)[1]);
        assertEquals("Ring of Fire is magic", 2, Native950FamiliarCombat.STRIKES.get(34146)[1]);
    }

    /** [[Summoning familiars]] Boost column and the familiar pages. */
    @Test public void passivesAreTheWikiBoosts() {
        Map<String, Integer> expected = new LinkedHashMap<String, Integer>();
        expected.put("12810/HUNTER", 5); expected.put("12812/HUNTER", 5); expected.put("12784/HUNTER", 5);
        expected.put("12057/HUNTER", 7); expected.put("12089/HUNTER", 5);
        expected.put("12049/MINING_DAMAGE", 1); expected.put("12818/MINING_DAMAGE", 3); expected.put("12792/MINING_DAMAGE", 7); expected.put("12788/MINING_DAMAGE", 10);
        expected.put("12818/MINING", 1);
        expected.put("52825/PRAYER_DRAIN_PERCENT", 50); expected.put("12780/HEAL_LP_PER_15S", 10); expected.put("12814/TELEPORT_BELOW_10_PERCENT", 10);
        expected.put("12816/FIREMAKING", 3); expected.put("12782/FIREMAKING", 4); expected.put("14623/FIREMAKING", 6); expected.put("12788/FIREMAKING", 10); expected.put("34852/FIREMAKING", 12);
        expected.put("12043/FARMING", 1); expected.put("12021/WOODCUTTING", 2); expected.put("12009/FISHING", 1); expected.put("12531/FISHING", 3); expected.put("12069/FISHING", 4);
        Map<String, Integer> actual = new LinkedHashMap<String, Integer>();
        for (Native950FamiliarPassives.Row r : Native950FamiliarPassives.ROWS) {
            String key = r.pouch + "/" + (r.kind == Native950FamiliarPassives.Kind.INVISIBLE_LEVEL ? Skills.SKILL_NAME[r.skill].toUpperCase(Locale.ROOT) : r.kind.name());
            assertNull("duplicate passive " + key, actual.put(key, r.amount));
        }
        assertEquals(expected, actual);
        // Only Hunter levels, Mining, the scarab, spinner and shifter are applied by the passives class itself.
        for (Native950FamiliarPassives.Row r : Native950FamiliarPassives.ROWS) {
            boolean ours = r.kind != Native950FamiliarPassives.Kind.INVISIBLE_LEVEL || r.skill == Skills.HUNTER || r.skill == Skills.MINING;
            assertEquals(r.wiki, ours, r.appliedHere);
        }
    }

    /** [[Forager]] table: the items each forager gathers. */
    @Test public void foragersGatherTheWikiItems() {
        Map<Integer, Set<Integer>> expected = new HashMap<Integer, Set<Integer>>();
        expected.put(12059, set(223));
        expected.put(12009, set(341, 349, 401, 407));
        expected.put(12021, set(1511, 1521, 1519, 1517, 1515, 960, 8778));
        expected.put(12818, set(434, 440, 442, 453, 444, 447));
        expected.put(12071, set(199, 201, 203, 205, 211, 207));
        expected.put(12051, set(12136));
        for (int trice : new int[] {12095, 12097, 12099, 12101, 12103, 12105, 12107}) expected.put(trice, set(12109));
        expected.put(12041, set(1623, 1621, 1619, 1617, 1637, 1639, 1641, 1643, 2550, 2568, 2570));
        expected.put(12531, set(359, 371));
        expected.put(12045, set(464));
        expected.put(12033, set(5504, 5982, 2114, 5972, 5974, 5323, 5321));
        expected.put(12069, set(371, 383));
        expected.put(12013, set(1521));
        expected.put(12091, set(6032, 6034));
        assertEquals(expected.keySet(), Native950FamiliarForaging.FORAGERS.keySet());
        for (Native950FamiliarForaging.Forager f : Native950FamiliarForaging.FORAGERS.values()) {
            Set<Integer> items = new HashSet<Integer>();
            for (int[] row : f.items) { items.add(row[0]); assertTrue(row[1] > 0); }
            assertEquals(f.source, expected.get(f.pouch), items);
        }
        // Only the three fishing foragers wait for the player to fish; their XP is the wiki's.
        assertTrue(Native950FamiliarForaging.FORAGERS.get(12009).whileFishing && Native950FamiliarForaging.FORAGERS.get(12531).whileFishing
                && Native950FamiliarForaging.FORAGERS.get(12069).whileFishing);
        assertEquals(55, xpOf(12009, 341)); assertEquals(100, xpOf(12531, 371)); assertEquals(110, xpOf(12069, 383)); assertEquals(0, xpOf(12531, 359));
    }

    private static int xpOf(int pouch, int item) { for (int[] r : Native950FamiliarForaging.FORAGERS.get(pouch).items) if (r[0] == item) return r[2]; return -1; }
    private static Set<Integer> set(int... ids) { Set<Integer> s = new HashSet<Integer>(); for (int id : ids) s.add(id); return s; }

    /** [[Skilling success chance]]: 10,000 x interpolate against a roll of 0..2,550,000; Fish Rain's mackerel check. */
    @Test public void statRandomIsTheWikiFormula() {
        int[] next = {0};
        Native950FamiliarSpecialMoves.rolls = n -> next[0];
        next[0] = 149999; assertTrue(Native950FamiliarSpecialMoves.statRandom(15, 195, 1));
        next[0] = 150000; assertFalse(Native950FamiliarSpecialMoves.statRandom(15, 195, 1));   // 5.9% at level 1
        next[0] = 1049999; assertTrue(Native950FamiliarSpecialMoves.statRandom(15, 195, 50));   // 15 + floor(180*49/98) = 105 (41.0%)
        next[0] = 1050000; assertFalse(Native950FamiliarSpecialMoves.statRandom(15, 195, 50));
        next[0] = 1949999; assertTrue(Native950FamiliarSpecialMoves.statRandom(15, 195, 99));   // 195 (76.2%)
        next[0] = 1950000; assertFalse(Native950FamiliarSpecialMoves.statRandom(15, 195, 99));
    }

    /** [[Holy scarab scroll (Bone Conjure)]] Bucket drop table: x/33,611, monkey skull 1/3,000. */
    @Test public void boneConjureUsesTheWikiRarities() {
        int total = 0; for (int[] r : Native950FamiliarSpecialMoves.BONE_CONJURE) total += r[1];
        assertEquals(33603, total);
        assertEquals(33611, Native950FamiliarSpecialMoves.BONE_CONJURE_DENOMINATOR);
        Deque<Integer> queue = new ArrayDeque<Integer>();
        Native950FamiliarSpecialMoves.rolls = n -> queue.isEmpty() ? 0 : queue.poll();
        queue.add(0); assertEquals(4034, Native950FamiliarSpecialMoves.BoneConjure.roll());                       // monkey skull 1/3000
        queue.add(1); queue.add(0); assertEquals(526, Native950FamiliarSpecialMoves.BoneConjure.roll());           // bones 16,691
        queue.add(1); queue.add(16691); assertEquals(3125, Native950FamiliarSpecialMoves.BoneConjure.roll());     // jogre bones next
        queue.add(1); queue.add(33602); assertEquals(10977, Native950FamiliarSpecialMoves.BoneConjure.roll());    // curved bone last
        queue.add(1); queue.add(33610); assertEquals(526, Native950FamiliarSpecialMoves.BoneConjure.roll());      // unlisted 8/33,611 -> bones
    }

    /** [[Spirit Cobra scroll (Ophidian Incubation)]] transformations. */
    @Test public void incubationIsTheWikiTable() {
        assertEquals(12109, Native950FamiliarSpecialMoves.OphidianIncubation.variant(1944));
        assertEquals(12113, Native950FamiliarSpecialMoves.OphidianIncubation.variant(5077));
        assertEquals(12115, Native950FamiliarSpecialMoves.OphidianIncubation.variant(5076));
        assertEquals(12111, Native950FamiliarSpecialMoves.OphidianIncubation.variant(5078));
        assertEquals(12119, Native950FamiliarSpecialMoves.OphidianIncubation.variant(11964));
        assertEquals(12117, Native950FamiliarSpecialMoves.OphidianIncubation.variant(12483));
        assertEquals(12121, Native950FamiliarSpecialMoves.OphidianIncubation.variant(11965));
        assertEquals(-1, Native950FamiliarSpecialMoves.OphidianIncubation.variant(12109));
    }

    /** Fruitfall's per-tile chance averages the wiki's two fruit over eight tiles; Fish Rain rolls 19 of 0..100. */
    @Test public void scrollConstants() {
        assertEquals(200, 8 * Native950FamiliarSpecialMoves.Fruitfall.PER_TILE_PERCENT);
        assertEquals(4, Native950FamiliarSpecialMoves.CheeseFeast.PIECES);
        assertEquals(100, Native950FamiliarSpecialMoves.BloodDrain.DAMAGE_LP);
        assertEquals(99000, Native950SummoningCape.PRICE);
        assertEquals(120000, Native950SummoningCape.MASTER_PRICE);
        assertEquals(2, Native950SummoningCape.PERK_PERCENT);
        assertEquals(6, Native950SummoningCape.FAMILY.length);
    }
}
