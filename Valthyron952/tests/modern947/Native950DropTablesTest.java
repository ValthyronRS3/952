package com.rs.game.player.client;

import com.rs.game.item.Item;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.*;

/** r6 drops: the harvested wiki tables and the RS3 roll model (Always, pre-roll, one main roll, tertiary groups). */
public final class Native950DropTablesTest {
    /** Scripted random: every unit() returns {@code u}; quantities take the low end. */
    private static Native950DropTables.Rolls fixed(final double u) {
        return new Native950DropTables.Rolls() {
            public double unit() { return u; }
            public int between(int low, int high) { return low; }
        };
    }
    private static Native950DropTables.Rolls seeded(long seed) {
        final Random r = new Random(seed);
        return new Native950DropTables.Rolls() {
            public double unit() { return r.nextDouble(); }
            public int between(int low, int high) { return low + r.nextInt(high - low + 1); }
        };
    }
    private static Set<Integer> ids(List<Item> items) { Set<Integer> s = new HashSet<Integer>(); for (Item i : items) s.add(i.getId()); return s; }

    @Test public void harvestCoversThePlacedAttackableIdentities() {
        assertTrue(Native950DropTables.tableCount() >= 600);
        assertTrue(Native950DropTables.npcCount() >= 1200);
        assertTrue(Native950DropTables.fallbackCount() > 0);
        // Carnivorous chinchompa's page has no drops section: it keeps the flagged 910 fallback, with the reason.
        assertNull(Native950DropTables.table(5080));
        assertTrue(Native950DropTables.fallbackReason(5080).contains("no parseable drops section"));
    }

    @Test public void cowIsAlwaysBonesHideAndBeefWithABeginnerWeaponOnlyAsATertiary() {
        for (int cow : new int[]{81, 14999}) {
            Native950DropTables.Table t = Native950DropTables.table(cow);
            assertNotNull(t);
            assertEquals("Cow", t.page);
            assertTrue(t.revid > 0);
            assertEquals(0.0, t.mainTotal(), 0);
            List<Item> quiet = Native950DropTables.roll(t, fixed(0.999999), false);
            assertEquals(new HashSet<Integer>(java.util.Arrays.asList(526, 1739, 2132)), ids(quiet));
            assertEquals(3, quiet.size());
            // The lowest roll takes the first row of each tertiary group: one beginner weapon, one spirit gem.
            List<Item> lucky = Native950DropTables.roll(t, fixed(0), false);
            assertTrue(ids(lucky).contains(19830));
            assertFalse("chargebow and staff of air share one roll", ids(lucky).contains(1381));
            assertTrue(ids(lucky).contains(30447));
            for (Native950DropTables.Row r : t.rows())
                if (r.itemId == 1381) { assertEquals(1, r.numerator); assertEquals(200, r.denominator); }
        }
    }

    @Test public void goblinRollsExactlyOneMainTableSlot() {
        Native950DropTables.Table t = Native950DropTables.table(12353);
        assertEquals("Goblin (Lumbridge)", t.page);
        assertEquals("127/128 of items plus the page's own 1/128 \"Nothing\"", 1.0, t.mainTotal(), 1e-12);
        Set<Integer> main = new HashSet<Integer>();
        for (Native950DropTables.Row r : t.rows()) if (r.kind == Native950DropTables.Kind.MAIN && r.itemId > 0) main.add(r.itemId);
        Native950DropTables.Rolls random = seeded(12353);
        for (int k = 0; k < 20000; k++) {
            int stacks = 0;
            for (Item i : Native950DropTables.roll(t, random, false)) if (main.contains(i.getId())) stacks++;
            assertTrue("one main roll per kill", stacks <= 1);
        }
        List<Item> first = Native950DropTables.roll(t, fixed(0), false);
        assertTrue(ids(first).contains(526));
        assertTrue("first main row, Wood spirit 9/128", ids(first).contains(54915));
        assertFalse("the easy clue is owned by Native950Clues, never emitted here", ids(first).contains(Native950DropTables.EASY_CLUE));
    }

    @Test public void everyTableIsWellFormedAndCarriesProvenance() {
        Set<Native950DropTables.Table> seen = new HashSet<Native950DropTables.Table>();
        for (int npc = 1; npc < 65535; npc++) {
            Native950DropTables.Table t = Native950DropTables.table(npc);
            if (t == null || !seen.add(t)) continue;
            assertFalse(t.page.isEmpty()); assertTrue(t.revid > 0); assertTrue(t.timestamp.startsWith("2026-"));
            assertTrue(t.key, t.mainTotal() <= 1 + 1e-9);
            for (Native950DropTables.Row r : t.rows()) {
                assertFalse(r.rarity.isEmpty()); assertFalse(r.name.isEmpty());
                assertTrue(r.chance > 0 && r.chance <= 1);
                assertTrue(r.low <= r.high);
                if (r.kind == Native950DropTables.Kind.ALWAYS) assertEquals(1.0, r.chance, 0);
            }
            Native950DropTables.Rolls random = seeded(npc);
            for (int k = 0; k < 20; k++)
                for (Item i : Native950DropTables.roll(t, random, false)) assertTrue(i.getAmount() > 0 && i.getId() > 0);
        }
        assertTrue(seen.size() >= 600);
    }

    @Test public void preRollHitReplacesTheMainRoll() {
        Native950DropTables.Table withPre = null;
        for (int npc = 1; npc < 65535 && withPre == null; npc++) {
            Native950DropTables.Table t = Native950DropTables.table(npc);
            if (t == null || t.mainTotal() <= 0) continue;
            for (Native950DropTables.Row r : t.rows())
                if (r.kind == Native950DropTables.Kind.PRE && r.itemId != Native950DropTables.EASY_CLUE) { withPre = t; break; }
        }
        assertNotNull("the harvest contains at least one pre-roll table", withPre);
        Set<Integer> main = new HashSet<Integer>(), pre = new HashSet<Integer>(), other = new HashSet<Integer>();
        for (Native950DropTables.Row r : withPre.rows()) {
            if (r.kind == Native950DropTables.Kind.MAIN && r.itemId > 0) main.add(r.itemId);
            else if (r.kind == Native950DropTables.Kind.PRE) pre.add(r.itemId);
            else other.add(r.itemId);
        }
        main.removeAll(pre); main.removeAll(other);
        List<Item> hit = Native950DropTables.roll(withPre, fixed(0), false);
        boolean preSeen = false;
        for (Item i : hit) { if (pre.contains(i.getId())) preSeen = true; assertFalse(withPre.key + " main item after a pre-roll hit", main.contains(i.getId()) && !pre.contains(i.getId())); }
        assertTrue(preSeen);
    }

    @Test public void easyClueRatesComeFromTheWikiTables() {
        assertEquals(128, Native950DropTables.easyClue(12353).denominator);
        assertEquals(128, Native950DropTables.easyClue(7873).denominator);
        assertNull(Native950DropTables.easyClue(81));
        assertNull(Native950DropTables.easyClue(41));
    }

    @Test public void quantitiesStayInsideThePublishedRange() {
        Native950DropTables.Table man = Native950DropTables.table(7873);
        Native950DropTables.Rolls random = seeded(7873);
        for (int k = 0; k < 20000; k++)
            for (Item i : Native950DropTables.roll(man, random, false))
                if (i.getId() == 877) assertTrue("bronze bolts 2-12", i.getAmount() >= 2 && i.getAmount() <= 12);
        List<Item> doubled = Native950DropTables.roll(Native950DropTables.table(81), fixed(0.999999), true);
        for (Item i : doubled) assertEquals("the operator's global double-drops setting doubles a stack", 2, i.getAmount());
    }
}
