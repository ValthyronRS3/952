package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.*;

/** Pure Nakatra mechanics: geometry, cited numbers, rotation shape, heal formula, loot tables and frequencies (W). */
public final class Native950BNakatraTest {
    static Set<WorldTile> set(List<WorldTile> tiles) { return new HashSet<WorldTile>(tiles); }

    @Test public void arenaIsNineSquaresOfNineByNine() {
        assertEquals(0, Native950BNakatraGeometry.square(new WorldTile(5650, 1356, 1)));
        assertEquals(8, Native950BNakatraGeometry.square(new WorldTile(5676, 1382, 1)));
        assertEquals(4, Native950BNakatraGeometry.square(new WorldTile(5663, 1369, 1)));
        assertEquals(-1, Native950BNakatraGeometry.square(new WorldTile(5649, 1369, 1)));
        assertEquals(-1, Native950BNakatraGeometry.square(new WorldTile(5663, 1369, 0)));
        Set<WorldTile> all = new HashSet<WorldTile>();
        for (int s = 0; s < 9; s++) { List<WorldTile> t = Native950BNakatraGeometry.squareTiles(s); assertEquals(81, t.size()); all.addAll(t); for (WorldTile w : t) assertEquals(s, Native950BNakatraGeometry.square(w)); }
        assertEquals(729, all.size());
    }

    @Test public void hieroglyphsSpareExactlyTheSafeSquares() {
        Native950BossRandom r = Native950BossRandom.seeded(7);
        for (int i = 0; i < 200; i++) {
            Set<Integer> safe = Native950BNakatraGeometry.safeSquares(r, 3);
            assertEquals(3, safe.size());
            List<WorldTile> hit = Native950BNakatraGeometry.hieroglyphTiles(safe);
            assertEquals(6 * 81, hit.size());
            for (WorldTile t : hit) assertFalse(safe.contains(Native950BNakatraGeometry.square(t)));
        }
    }

    @Test public void soulfireLanesFollowTheTwoWikiVariants() {
        Set<WorldTile> sides = set(Native950BNakatraGeometry.soulfireTiles(false, true));
        Set<WorldTile> centre = set(Native950BNakatraGeometry.soulfireTiles(true, true));
        assertEquals(18 * 27, sides.size());
        assertEquals(15 * 27, centre.size()); // 9 + 3 + 3 (the small lanes are the 3 x 27 telegraph strip's width)
        assertTrue(sides.contains(new WorldTile(5650, 1356, 1)) && sides.contains(new WorldTile(5676, 1382, 1)));
        assertFalse(sides.contains(new WorldTile(5663, 1369, 1)));
        assertTrue(centre.contains(new WorldTile(5663, 1369, 1)));
        // the two variants leave different safe lanes; the combined hard-mode pair only leaves the small-side gaps
        Set<WorldTile> both = new HashSet<WorldTile>(sides); both.addAll(centre);
        assertEquals(27 * 27, both.size());
        Set<WorldTile> columns = set(Native950BNakatraGeometry.soulfireTiles(false, false));
        assertTrue(columns.contains(new WorldTile(5650, 1369, 1)) && !columns.contains(new WorldTile(5663, 1356, 1)));
        assertTrue(Native950BNakatraGeometry.travelAlongX(new WorldTile(5675, 1370, 1)));
        assertFalse(Native950BNakatraGeometry.travelAlongX(new WorldTile(5664, 1380, 1)));
    }

    @Test public void shockwaveRingsPartitionTheArenaFromTheMiddle() {
        Set<WorldTile> all = new HashSet<WorldTile>();
        int[] sizes = new int[5];
        for (int ring = 0; ring < 5; ring++) {
            List<WorldTile> t = Native950BNakatraGeometry.shockwaveRing(ring);
            sizes[ring] = t.size();
            for (WorldTile w : t) assertTrue("rings overlap", all.add(w));
        }
        assertEquals(729, all.size());
        assertEquals(9, sizes[0]);
        assertTrue(Native950BNakatraGeometry.shockwaveRing(0).contains(new WorldTile(5663, 1369, 1)));
        assertTrue(Native950BNakatraGeometry.shockwaveRing(4).contains(new WorldTile(5650, 1356, 1)));
    }

    @Test public void crosswaveIsOctal() {
        Set<WorldTile> x = set(Native950BNakatraGeometry.crosswaveTiles());
        assertTrue(x.contains(new WorldTile(5650, 1369, 1)) && x.contains(new WorldTile(5663, 1382, 1)));
        assertTrue(x.contains(new WorldTile(5650, 1356, 1)) && x.contains(new WorldTile(5676, 1382, 1)));
        assertFalse(x.contains(new WorldTile(5656, 1375, 1) ) && x.contains(new WorldTile(5652, 1376, 1)));
    }

    @Test public void barragePuzzleHidesExactlyOneFloorGlyph() {
        Native950BossRandom r = Native950BossRandom.seeded(11);
        for (int slots : new int[]{3, 5}) for (int i = 0; i < 300; i++) {
            Native950BNakatraGeometry.Puzzle p = Native950BNakatraGeometry.puzzle(r, slots);
            assertEquals(slots, p.floor.length);
            assertEquals(slots - 1, p.shown.length);
            Set<Integer> floor = new LinkedHashSet<Integer>();
            for (int v : p.floor) { assertTrue(Arrays.binarySearch(Native950BNakatraGeometry.GLYPH_VALUES, v) >= 0); floor.add(v); }
            assertEquals("distinct glyphs", slots, floor.size());
            for (int v : p.shown) assertNotEquals(p.floor[p.safeSlot], v);
            assertEquals(new WorldTile(Native950BNakatraGeometry.FLOOR_GLYPHS[p.safeSlot][0], Native950BNakatraGeometry.FLOOR_GLYPHS[p.safeSlot][1], 1), p.safeTile());
        }
    }

    @Test public void citedNumbersLoad() {
        Native950BossAttacks a = Native950BNakatraFight.A;
        assertEquals(3000, a.attack("Magic auto").maxLifePoints());
        assertEquals(3000, a.attack("Ranged auto").maxLifePoints());
        assertEquals(14400, a.attack("Obliterate").maxLifePoints());
        assertEquals(7, a.telegraphTicks("Obliterate"));
        assertEquals(3, a.telegraphTicks("Soulfire waves (sides)"));
        assertEquals(4, a.telegraphTicks("Sanctum hieroglyphs"));
        assertEquals(3, a.telegraphTicks("Sanctum hieroglyphs (hard)"));
        assertEquals(2125, a.attack("Nefthys melee").maxLifePoints());
        assertEquals(6300, a.attack("Volatile explosion").maxLifePoints());
        assertEquals(Native950BossAttack.Hardness.HARD, a.attack("Sanctum shockwave").hardness());
        assertEquals(5, a.constant("autoTicks")); assertEquals(4, a.constant("autoTicksHard"));
        assertEquals(80, a.constant("phase2Percent")); assertEquals(40, a.constant("phase3Percent"));
        assertEquals(50, a.constant("shadowsandsTicks")); assertEquals(8, a.constant("barrageDelay"));
        assertEquals(19, a.constant("stunTicks")); assertEquals(9, a.constant("stunTicksHard"));
        assertEquals(24, a.constant("howlTicks")); assertEquals(25, a.constant("howlStacks"));
        assertEquals(200, a.constant("hardStartStacks")); assertEquals(1000, a.constant("corruptionCap"));
        assertEquals(3, a.constant("divineStacks")); assertEquals(5, a.constant("resurrectedTicks")); assertEquals(20, a.constant("sicknessTicks"));
    }

    @Test public void rotationShapeMatchesTheWikiTable() {
        long specials = Arrays.stream(Native950BNakatraFight.P1).filter(s -> s != Native950BNakatraFight.Step.AUTO).count();
        assertEquals(4, specials);
        assertEquals(10, Native950BNakatraFight.P1.length - specials);
        assertEquals(2, Native950BNakatraFight.P1_OPENING.length);
        assertEquals(Native950BNakatraFight.Step.HIEROGLYPHS2, Native950BNakatraFight.P2[0]);
        assertEquals(12, Arrays.stream(Native950BNakatraFight.P2).filter(s -> s == Native950BNakatraFight.Step.AUTO).count());
        assertEquals(Native950BNakatraFight.Step.NEFTHYS, Native950BNakatraFight.P3[0]);
        assertEquals(Arrays.asList(Native950BNakatraFight.Step.DEVOUR, Native950BNakatraFight.Step.SHOCKWAVE, Native950BNakatraFight.Step.OBLITERATE,
            Native950BNakatraFight.Step.HIEROGLYPHS3, Native950BNakatraFight.Step.SOULFIRE, Native950BNakatraFight.Step.HIEROGLYPHS3), Arrays.asList(Native950BNakatraFight.P4));
    }

    @Test public void soulSplitHealUsesTheFullManualBands() {
        assertEquals(100, Native950BNakatraFight.soulSplitHeal(1000));
        assertEquals(200, Native950BNakatraFight.soulSplitHeal(2000));
        assertEquals(300, Native950BNakatraFight.soulSplitHeal(4000));
        assertEquals(325, Native950BNakatraFight.soulSplitHeal(6000));
    }

    @Test public void nefthysDamageFallsWithDistanceLikeLegiones() {
        assertEquals(1.0, Native950BNakatraAdds.distanceMultiplier(1), 1e-9);
        assertEquals(0.9, Native950BNakatraAdds.distanceMultiplier(2), 1e-9);
        assertEquals(0.1, Native950BNakatraAdds.distanceMultiplier(15), 1e-9);
    }

    @Test public void lootTablesTotalOne() {
        for (String g : new String[]{"relic", "common", "commonRare", "scripture", "weapon"}) Native950BNakatraRewards.pick(g, Native950BossRandom.seeded(1));
        assertEquals(125, Native950BNakatraRewards.one("rate").denominator);
        assertEquals(100, Native950BNakatraRewards.one("rateHard").denominator);
        assertEquals(75, Native950BNakatraRewards.one("weaponRate").denominator);
        assertEquals(60, Native950BNakatraRewards.one("weaponRateHard").denominator);
        assertEquals(2, Native950BNakatraRewards.one("commonRolls").low);
        assertEquals(4, Native950BNakatraRewards.one("commonRollsHard").low);
    }

    @Test public void seededFrequenciesMatchTheWikiRates() {
        Native950BossRandom r = Native950BossRandom.seeded(20260927L);
        int n = 200000, codex = 0, roar = 0, shard = 0, relicCommon = 0, moonstone = 0, journalAt16 = 0;
        for (int i = 0; i < n; i++) {
            for (Item it : Native950BNakatraRewards.roll(false, 0, true, r)) {
                if (it.getId() == 57156) codex++;
                if (it.getId() == 57162) roar++;
                if (it.getId() == 57118) relicCommon++;
                if (it.getId() == 56398) moonstone++;
            }
        }
        for (int i = 0; i < 20000; i++) for (Item it : Native950BNakatraRewards.roll(true, 0, true, r)) if (it.getId() == 57128) shard++;
        for (int i = 0; i < 1000; i++) for (Item it : Native950BNakatraRewards.roll(false, 15, false, r)) if (it.getId() == 57123) journalAt16++;
        assertEquals(1.0 / 250, codex / (double) n, 0.0006);
        assertEquals(1.0 / 150, roar / (double) n, 0.0008);
        assertEquals(0.58, relicCommon / (double) n, 0.01);
        assertEquals(2 * 15.0 / 1000, moonstone / (double) n, 0.003);
        assertEquals(1.0 / 75, shard / 20000.0, 0.004);
        assertEquals("guaranteed at the 16th kill", 1000, journalAt16);
    }

    // ------------------------------------------------------------------ visuals (v-nakatra): the telegraph IS the damage
    /** Footprint (width across x, height across y) of each floor telegraph spotanim (decoded model bounds). */
    static int[] footprint(int spot) {
        switch (spot) {
            case Native950BNakatraVisuals.STRIP_3: return new int[]{3, 27};
            case Native950BNakatraVisuals.STRIP_9: return new int[]{9, 27};
            case Native950BNakatraVisuals.SQUARE_3_T3: case 8340: return new int[]{3, 3};
            case Native950BNakatraVisuals.SQUARE_9_T3: case Native950BNakatraVisuals.SQUARE_9_T4: return new int[]{9, 9};
            case 8342: return new int[]{15, 15};
            case 8343: return new int[]{21, 21};
            case 8344: return new int[]{27, 27};
            default: throw new AssertionError("not a floor telegraph " + spot);
        }
    }
    static Set<WorldTile> covered(List<Native950BNakatraVisuals.Mark> marks) {
        Set<WorldTile> out = new HashSet<WorldTile>();
        for (Native950BNakatraVisuals.Mark m : marks) {
            int[] f = footprint(m.spot);
            for (int dx = -f[0] / 2; dx <= f[0] / 2; dx++) for (int dy = -f[1] / 2; dy <= f[1] / 2; dy++)
                out.add(new WorldTile(m.tile.getX() + dx, m.tile.getY() + dy, m.tile.getPlane()));
        }
        return out;
    }

    @Test public void soulfireTelegraphCoversExactlyTheBurningLanes() {
        for (boolean centre : new boolean[]{false, true}) for (boolean alongX : new boolean[]{false, true}) {
            List<Native950BNakatraVisuals.Mark> marks = Native950BNakatraVisuals.soulfireMarks(centre, alongX);
            assertEquals("variant centre=" + centre + " alongX=" + alongX, set(Native950BNakatraGeometry.soulfireTiles(centre, alongX)), covered(marks));
            for (Native950BNakatraVisuals.Mark m : marks) assertTrue(alongX ? m.spot == Native950BNakatraVisuals.SQUARE_9_T3 || m.spot == Native950BNakatraVisuals.SQUARE_3_T3
                : m.spot == Native950BNakatraVisuals.STRIP_9 || m.spot == Native950BNakatraVisuals.STRIP_3);
        }
        assertEquals(2, Native950BNakatraVisuals.soulfireMarks(false, false).size());      // two 9 x 27 strips
        assertEquals(2 * 3, Native950BNakatraVisuals.soulfireMarks(false, true).size());   // two rows of three 9x9 squares
        assertEquals(3 + 9 + 9, Native950BNakatraVisuals.soulfireMarks(true, true).size());
    }

    @Test public void hieroglyphTelegraphCoversExactlyTheExplodingSquares() {
        Native950BossRandom r = Native950BossRandom.seeded(3);
        for (int i = 0; i < 50; i++) {
            Set<Integer> safe = Native950BNakatraGeometry.safeSquares(r, 3);
            assertEquals(set(Native950BNakatraGeometry.hieroglyphTiles(safe)), covered(Native950BNakatraVisuals.hieroglyphMarks(safe, false)));
            for (Native950BNakatraVisuals.Mark m : Native950BNakatraVisuals.hieroglyphMarks(safe, false)) assertEquals(Native950BNakatraVisuals.SQUARE_9_T4, m.spot);
            for (Native950BNakatraVisuals.Mark m : Native950BNakatraVisuals.hieroglyphMarks(safe, true)) assertEquals(Native950BNakatraVisuals.SQUARE_9_T3, m.spot);
        }
    }

    @Test public void shockwaveTelegraphIsTheRingsOuterSquare() {
        Set<WorldTile> inner = new HashSet<WorldTile>();
        for (int ring = 0; ring < 5; ring++) {
            inner.addAll(Native950BNakatraGeometry.shockwaveRing(ring));
            // each concentric square is exactly the ring plus everything inside it
            assertEquals(inner, covered(java.util.Collections.singletonList(Native950BNakatraVisuals.shockwaveMark(ring))));
        }
    }

    @Test public void crosswaveTelegraphIsTheDamage() {
        assertEquals(set(Native950BNakatraGeometry.crosswaveTiles()), covered(Native950BNakatraVisuals.crosswaveMarks()));
        assertEquals(33, Native950BNakatraVisuals.crosswaveMarks().size());
    }

    @Test public void everyVisualIdIsAPinnedPresentationRow() {
        Set<String> rows = new HashSet<String>();
        // BOSSAUTH sanctum: the voice-over SOUND rows are grade c by nature (the cache does not tie a speech archive to an NPC;
        // the id is the wiki File page's {{Voice license|id=}}), so each must cite exactly that page and be a voice.tsv row;
        // every other (visual/UI) row stays cache-proven (grade a).
        java.util.Map<Integer, String> voices = new java.util.HashMap<Integer, String>();
        for (java.util.Map<String, String> v : Native950BossDataTable.load("nakatra", "voice.tsv")) voices.put(Integer.valueOf(v.get("soundId")), v.get("file"));
        for (java.util.Map<String, String> row : Native950BossDataTable.load("nakatra", "presentation.tsv")) {
            if ("SOUND".equals(row.get("kind"))) {
                assertEquals("voice evidence c " + row.get("id"), "c", row.get("evidence"));
                String file = voices.get(Integer.valueOf(row.get("id")));
                assertNotNull("SOUND " + row.get("id") + " is a voice.tsv line", file);
                assertTrue("SOUND " + row.get("id") + " cites " + file, row.get("quoteOrLink").contains(file) && row.get("quoteOrLink").contains("id=" + row.get("id") + "}}"));
            } else assertEquals("evidence a", "a", row.get("evidence"));
            assertTrue(row.get("sha256").matches("[a-f0-9]{64}"));
            rows.add(row.get("kind") + ":" + row.get("id"));
        }
        assertEquals("every voice line has its SOUND row", voices.size(), rows.stream().filter(r -> r.startsWith("SOUND:")).count());
        for (int seq : Native950BNakatraVisuals.SEQUENCES) assertTrue("SEQ row " + seq, rows.contains("SEQ:" + seq));
        for (int spot : Native950BNakatraVisuals.SPOTANIMS) assertTrue("SPOT row " + spot, rows.contains("SPOT:" + spot));
        for (int spot : Native950BNakatraVisuals.SHOCKWAVE_RINGS) assertTrue("SPOT row " + spot, rows.contains("SPOT:" + spot));
    }

    @Test public void clockFormatsLikeTheCompletionMessage() {
        assertEquals("01:00.00", Native950BNakatra.clock(100));
        assertEquals("00:00.60", Native950BNakatra.clock(1));
    }
}
