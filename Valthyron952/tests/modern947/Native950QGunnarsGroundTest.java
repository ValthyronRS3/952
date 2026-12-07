package com.rs.game.player.client;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static com.rs.game.player.client.Native950QGunnarsGround.*;
import static org.junit.Assert.*;

/**
 * Gunnar's Ground rules that need no cache: every (stage, flags) row the module writes is legal and nothing else is, the
 * post-quest flag packing, and the poem game's word sets (four distinct words of the gap, one of each wrong category, the
 * right word three times in four, every hint category reachable, labels as the Quick guide writes them).
 */
public final class Native950QGunnarsGroundTest {
    private final Native950QGunnarsGround q = new Native950QGunnarsGround();

    @Test public void stagesAreMonotonicInsideTheCacheRange() {
        int[] expected = {0, 5, 10, 15, 20, 25, 30, 35, 40, 45, 46, 47, 50, 55, 60, 100};
        assertArrayEquals(expected, STAGES);
        for (int i = 1; i < STAGES.length; i++) assertTrue(STAGES[i] > STAGES[i - 1]);
        Set<Integer> legal = new HashSet<>(); for (int s : STAGES) legal.add(s);
        for (int stage = 0; stage <= 255; stage++) assertEquals("stage " + stage, legal.contains(stage), q.legal(stage, 0));
    }

    @Test public void flagsOnlyAfterCompletion() {
        for (int s : STAGES) if (s != COMPLETE) for (int f = 1; f < 256; f++) assertFalse(s + "/" + f, q.legal(s, f));
        for (int boots = 0; boots <= 15; boots++) for (int jewel = 0; jewel <= 7; jewel++) {
            int f = boots | (jewel << JEWEL_SHIFT);
            assertEquals(boots + "/" + jewel, boots <= MAX_FREE_BOOTS && jewel <= AMULET_DONE, q.legal(COMPLETE, f));
            if (q.legal(COMPLETE, f)) { assertEquals(boots, bootsGiven(f)); assertEquals(jewel, jewel(f)); }
        }
        assertFalse(q.legal(COMPLETE, 1 << 7));
        assertFalse(q.legal(COMPLETE, 1 << 29));
        assertTrue("the framework's DELIVERED bit stays outside the quest's flags", (COMPLETE_FLAGS & Native950QuestRewards.DELIVERED) == 0);
    }

    @Test public void jewelleryStatesMatchTheAchievementTargets() {
        // achievement 2163 "Gunning for Jewellery" reads varbit 9195 >= 2, >= 4 and >= 6
        assertEquals(2, BRACELET_DONE); assertEquals(4, NECKLACE_DONE); assertEquals(6, AMULET_DONE);
        assertEquals(BRACELET_DONE - 1, BRACELET_DECLINED); assertEquals(NECKLACE_DONE - 1, NECKLACE_DECLINED); assertEquals(AMULET_DONE - 1, AMULET_DECLINED);
        assertTrue("3 bits", AMULET_DONE < 8);
    }

    @Test public void wordSetsAreWellFormed() {
        Random r = new Random(5);
        for (int gap = 0; gap < 3; gap++) {
            int withRight = 0; Set<Integer> hinted = new HashSet<>();
            for (int n = 0; n < 4000; n++) {
                String[] set = Native950QGunnarsGroundDialogue.words(gap, b -> r.nextInt(b));
                assertEquals(4, set.length);
                assertEquals("distinct words", 4, new HashSet<>(Arrays.asList(set)).size());
                Set<Integer> categories = new HashSet<>();
                boolean right = false;
                for (String label : set) {
                    assertTrue(label, label.endsWith("."));
                    int c = Native950QGunnarsGroundDialogue.category(gap, label.substring(0, label.length() - 1));
                    if (c < 0) right = true; else { categories.add(c); hinted.add(c); }
                }
                assertEquals("one word of each wrong category", 3, categories.size());
                if (right) withRight++;
            }
            assertTrue("the right word in most sets: " + withRight, withRight > 2700 && withRight < 3300);
            assertEquals(3, hinted.size());
        }
        assertEquals("Stray.", Native950QGunnarsGroundDialogue.label(Native950QGunnarsGroundDialogue.RIGHT[0]));
        assertEquals("Threat.", Native950QGunnarsGroundDialogue.label(Native950QGunnarsGroundDialogue.RIGHT[1]));
        assertEquals("Swept to war.", Native950QGunnarsGroundDialogue.label(Native950QGunnarsGroundDialogue.RIGHT[2]));
    }

    @Test public void theWrongWordsAreNeverTheRightOne() {
        for (int gap = 0; gap < 3; gap++) {
            List<String> right = Arrays.asList(Native950QGunnarsGroundDialogue.RIGHT[gap]);
            for (String[] category : Native950QGunnarsGroundDialogue.WRONG[gap]) for (String w : category) assertFalse(w, right.contains(w));
            assertEquals(3, Native950QGunnarsGroundDialogue.HINTS[gap].length);
        }
    }

    @Test public void allDiceCornersStillGiveFourWords() {
        for (int gap = 0; gap < 3; gap++) {
            assertEquals(4, Native950QGunnarsGroundDialogue.words(gap, b -> 0).length);
            assertEquals(4, Native950QGunnarsGroundDialogue.words(gap, b -> b - 1).length);
            assertEquals(4, new HashSet<>(Arrays.asList(Native950QGunnarsGroundDialogue.words(gap, b -> b - 1))).size());
        }
    }
}
