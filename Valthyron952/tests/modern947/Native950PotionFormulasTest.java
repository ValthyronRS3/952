package com.rs.game.player.client;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Cacheless checks of the wiki potion formulas, the six-minute renewal schedule, the tag-19 timer
 * codec and the dose ladders the fourth-pass Herblore table publishes. No player, world or cache.
 */
public class Native950PotionFormulasTest {

    /** "Temporary skill boost": floor(level x percentage) + flat on the base level. */
    @Test public void boostsRoundDownOnTheBaseLevelForEveryWikiTier() {
        // Attack potion 8% + 1: 50 -> 55 (the pinned acceptance value), 99 -> 107 (7.92 rounds down), 1 -> 2.
        assertEquals(55, Native950PotionEffects.boost(50, 50, 8, 1));
        assertEquals(107, Native950PotionEffects.boost(99, 99, 8, 1));
        assertEquals(2, Native950PotionEffects.boost(1, 1, 8, 1));
        // Super 12% + 2: 99 -> 112. Extreme 15% + 3: 99 -> 116, 120 -> 141 (wiki: +21 at 120).
        assertEquals(112, Native950PotionEffects.boost(99, 99, 12, 2));
        assertEquals(116, Native950PotionEffects.boost(99, 99, 15, 3));
        assertEquals(141, Native950PotionEffects.boost(120, 120, 15, 3));
        // Grand 14% + 2, supreme 16% + 4 (wiki: +19 at 99), elder 17% + 5 (wiki: +25 at 120).
        assertEquals(114, Native950PotionEffects.boost(99, 99, 14, 2));
        assertEquals(118, Native950PotionEffects.boost(99, 99, 16, 4));
        assertEquals(145, Native950PotionEffects.boost(120, 120, 17, 5));
        // Overload tiers.
        assertEquals(17, Native950PotionEffects.amount(99, Native950PotionEffects.overloadPercent(Native950PotionEffects.OVERLOAD), Native950PotionEffects.overloadFlat(Native950PotionEffects.OVERLOAD)));
        assertEquals(19, Native950PotionEffects.amount(99, Native950PotionEffects.overloadPercent(Native950PotionEffects.SUPREME), Native950PotionEffects.overloadFlat(Native950PotionEffects.SUPREME)));
        assertEquals(21, Native950PotionEffects.amount(99, Native950PotionEffects.overloadPercent(Native950PotionEffects.ELDER), Native950PotionEffects.overloadFlat(Native950PotionEffects.ELDER)));
        // Flat skilling boosts.
        assertEquals(102, Native950PotionEffects.boost(99, 99, 0, 3));
        assertEquals(104, Native950PotionEffects.boost(99, 99, 0, 5));
    }

    /** "Temporary boosts do not stack ... only the higher boost counts"; a drained stat boosts from where it is. */
    @Test public void aWeakerBoostNeverLowersAStrongerOneAndDrainedStatsBoostFromCurrent() {
        assertEquals(116, Native950PotionEffects.boost(116, 99, 8, 1));   // overloaded then attack potion
        assertEquals(107, Native950PotionEffects.boost(105, 99, 8, 1));   // decayed to 105, attack potion re-sip -> 107
        assertEquals(98, Native950PotionEffects.boost(90, 99, 8, 1));     // drained to 90: 90 + 8 = 98, not 108
        assertEquals(99, Native950PotionEffects.boost(99, 99, 0, 0));
    }

    /** "Template:Extreme Skilling Potion Boost Table": every 150,000 XP is +1, to +17 at 2,550,000. */
    @Test public void extremeSkillingPotionsFollowTheXpLadderNotTheLevel() {
        assertEquals(0, Native950PotionEffects.extremeSkillingBoost(0));
        assertEquals(0, Native950PotionEffects.extremeSkillingBoost(149_999));
        assertEquals(1, Native950PotionEffects.extremeSkillingBoost(150_000));
        assertEquals(3, Native950PotionEffects.extremeSkillingBoost(450_000));
        assertEquals(10, Native950PotionEffects.extremeSkillingBoost(1_500_000));
        assertEquals(16, Native950PotionEffects.extremeSkillingBoost(2_400_000));
        assertEquals(17, Native950PotionEffects.extremeSkillingBoost(2_550_000));
        assertEquals(17, Native950PotionEffects.extremeSkillingBoost(200_000_000));
        // The old 15% + 3 shape only agreed with the table at high levels: at level 65 (450,000 XP)
        // the wiki gives +3 where 15% + 3 gave +12.
        assertEquals(3, Native950PotionEffects.extremeSkillingBoost(450_000));
        assertEquals(12, Native950PotionEffects.amount(65, 15, 3));
    }

    @Test public void drainsAndRestoresFollowTheWikiShapes() {
        // Zamorak brew Defence -(8% + 1): 99 -> 91. Saradomin brew -(4% + 1): 99 -> 95. Never below 0.
        assertEquals(91, Native950PotionEffects.drain(99, 99, 8, 1));
        assertEquals(95, Native950PotionEffects.drain(99, 99, 4, 1));
        assertEquals(0, Native950PotionEffects.drain(3, 99, 8, 1));
        // Restore potion 30% + 10 and super restore 25% + 8, capped at the base, never lowering.
        assertEquals(99, Native950PotionEffects.restore(70, 99, 30, 10));
        assertEquals(89, Native950PotionEffects.restore(50, 99, 30, 10));
        assertEquals(82, Native950PotionEffects.restore(50, 99, 25, 8));
        assertEquals(116, Native950PotionEffects.restore(116, 99, 25, 8));
        // Summoning potion: 25% + 7 levels (70 + 25% of maximum points).
        assertEquals(81, Native950PotionEffects.restore(50, 99, 25, 7));
    }

    /** Module:Prayer restore comparison, instant_99 values. */
    @Test public void prayerPointsMatchTheWikiComparisonModuleAtLevel99() {
        assertEquals(317, Native950PotionEffects.points(99, 2.5, 70));   // prayer potion
        assertEquals(327, Native950PotionEffects.points(99, 2.5, 80));   // super restore
        assertEquals(337, Native950PotionEffects.points(99, 3.0, 40));   // sanfew serum
        assertEquals(99, Native950PotionEffects.points(99, 0.8, 20));    // zamorak brew
        assertEquals(416, Native950PotionEffects.points(99, 3.5, 70));   // super prayer
        assertEquals(565, Native950PotionEffects.points(99, 5.0, 70));   // extreme prayer
        assertEquals(545, Native950PotionEffects.renewalTotal(99, false)); // prayer renewal 4.3L + 120
        assertEquals(595, Native950PotionEffects.renewalTotal(99, true));  // super renewal 4.7L + 130.5
        assertEquals(124, Native950PotionEffects.renewalTotal(1, false));
    }

    /** The renewal schedule lands the whole dose exactly once over 600 ticks, one point at a time. */
    @Test public void renewalScheduleSumsToTheDoseTotalWithoutDrift() {
        for (int total : new int[] {1, 124, 545, 595, 5000}) {
            int sum = 0, max = 0;
            for (int remaining = Native950PotionEffects.EFFECT_TICKS + 1; remaining >= 2; remaining--) {
                int due = Native950PotionEffects.renewalDue(total, remaining);
                assertTrue("negative due", due >= 0);
                sum += due; max = Math.max(max, due);
            }
            assertEquals("total " + total, total, sum);
            assertTrue("burst " + max, max <= (total + Native950PotionEffects.EFFECT_TICKS - 1) / Native950PotionEffects.EFFECT_TICKS + 1);
        }
        assertEquals(0, Native950PotionEffects.renewalDue(545, 1));   // the expiry tick restores nothing
        assertEquals(0, Native950PotionEffects.renewalDue(545, 999)); // out of range
        assertEquals(0, Native950PotionEffects.renewalDue(0, 300));
    }

    @Test public void timerRecordRoundTripsAndRefusesCorruption() throws Exception {
        Native950PotionTimers.Record r = new Native950PotionTimers.Record();
        r.overloadExpiry = 1_800_000_000_000L; r.overloadTier = Native950PotionEffects.ELDER;
        r.renewalExpiry = 1_800_000_100_000L; r.renewalTotal = 545;
        r.antifireExpiry = 1_800_000_200_000L; r.superAntifireExpiry = 1_800_000_300_000L;
        r.poisonImmunityExpiry = 1_800_000_400_000L; r.adrenalineCooldownExpiry = 1_800_000_050_000L;
        byte[] raw = Native950PotionTimers.encode(r);
        assertEquals(Native950PotionTimers.LENGTH + 1, raw.length);   // version 2 with no extras
        Native950PotionTimers.Record back = Native950PotionTimers.decode(raw);
        assertEquals(r.overloadExpiry, back.overloadExpiry); assertEquals(r.overloadTier, back.overloadTier);
        assertEquals(r.renewalExpiry, back.renewalExpiry); assertEquals(r.renewalTotal, back.renewalTotal);
        assertEquals(r.antifireExpiry, back.antifireExpiry); assertEquals(r.superAntifireExpiry, back.superAntifireExpiry);
        assertEquals(r.poisonImmunityExpiry, back.poisonImmunityExpiry); assertEquals(r.adrenalineCooldownExpiry, back.adrenalineCooldownExpiry);
        Native950PotionTimers.validateSaved(raw);
        assertNull(Native950PotionTimers.decode(null));
        for (byte[] bad : new byte[][] {new byte[0], new byte[53], new byte[55], corrupt(raw, 0, (byte) 3), corrupt(raw, 9, (byte) 3), corrupt(raw, 1, (byte) 0x80)}) {
            try { Native950PotionTimers.validateSaved(bad); fail("accepted corrupt record"); }
            catch (java.io.IOException expected) { }
        }
        byte[] tierWithoutOverload = raw.clone();
        for (int i = 1; i <= 8; i++) tierWithoutOverload[i] = 0;
        try { Native950PotionTimers.validateSaved(tierWithoutOverload); fail("accepted tier without overload"); }
        catch (java.io.IOException expected) { }
        assertEquals(1, Native950PotionTimers.ticks(1));
        assertEquals(1, Native950PotionTimers.ticks(600));
        assertEquals(2, Native950PotionTimers.ticks(601));
        assertEquals(Native950PotionEffects.MAX_TIMER_TICKS, Native950PotionTimers.ticks(10_000_000));   // bounded by the longest supported cauldron timer, including incense
    }

    private static byte[] corrupt(byte[] raw, int index, byte value) { byte[] c = raw.clone(); c[index] = value; return c; }

    /** The fourth-pass dose TSV: every ladder is 4 (vial), or 6 (flask, crystal) unique ids with the stated empty container. */
    @Test public void doseLaddersAreWellFormed() throws Exception {
        int rows = 0, juju = 0; Set<Integer> seen = new HashSet<>();
        try (InputStream in = Native950PotionFormulasTest.class.getResourceAsStream("/native950/herblore-doses-950.tsv")) {
            assertNotNull("dose table missing", in);
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, "ISO-8859-1"));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("#") || line.trim().isEmpty()) continue;
                String[] f = line.split("\t");
                assertEquals(line, 5, f.length);
                int cap = Integer.parseInt(f[2]), empty = Integer.parseInt(f[3]);
                String[] ids = f[4].split(",");
                assertEquals(line, cap, ids.length);
                if ("vial".equals(f[1])) { assertEquals(line, 4, cap); assertEquals(line, 229, empty); }
                else if ("juju".equals(f[1])) { assertEquals(line, 4, cap); assertEquals(line, 19996, empty); juju++; }
                else { assertTrue(line, "flask".equals(f[1]) || "crystal".equals(f[1])); assertEquals(line, 6, cap); assertEquals(line, 0, empty); }
                for (String id : ids) assertTrue("duplicate dose id " + id, seen.add(Integer.parseInt(id.trim())));
                rows++;
            }
        }
        assertTrue("rows " + rows, rows >= 200);
        assertEquals("Exactly nineteen canonical juju vial families", 19, juju);
    }

    /** The pin file the native route requires exists and is well formed (hashes are checked against the cache by the acceptance). */
    @Test public void pinFileIsWellFormed() throws Exception {
        Properties pins = new Properties();
        try (InputStream in = Native950PotionFormulasTest.class.getResourceAsStream(Native950Potions.PIN_RESOURCE)) {
            assertNotNull("pin file missing", in); pins.load(in);
        }
        assertTrue("pins " + pins.size(), pins.size() >= 1000);
        for (String key : pins.stringPropertyNames()) {
            assertTrue(key, key.startsWith("item."));
            assertTrue(key, Integer.parseInt(key.substring(5)) > 0);
            assertTrue(key, pins.getProperty(key).matches("[0-9a-f]{64}"));
        }
    }

    /**
     * "Summoning renewal": the wiki states only the level-99 total, "545 summoning points and 60
     * special move points". Summoning points here are the Summoning level while RS3's are ten times
     * larger, so the dose is 54; the rule is the prayer renewal's own curve divided by ten, which
     * Native950PotionBuffs.summoningRenewalTotal writes down as the one interpolation used.
     */
    @Test public void summoningRenewalReproducesTheWikisOnlyStatedValue() {
        assertEquals(545, Native950PotionEffects.renewalTotal(99, false));
        assertEquals(54, Native950PotionBuffs.summoningRenewalTotal(99));
        assertEquals(Native950PotionEffects.renewalTotal(99, false) / 10, Native950PotionBuffs.summoningRenewalTotal(99));
        assertEquals(12, Native950PotionBuffs.summoningRenewalTotal(1));
        assertEquals(0, Native950PotionBuffs.summoningRenewalTotal(-5));
        assertTrue(Native950PotionBuffs.summoningRenewalTotal(99) < 99);   // never more than the maximum points
        // "Special moves": "The maximum spell points are always 60"; a renewal restores a full bar
        // over the dose, level-independently, on the same no-drift schedule.
        assertEquals(60, Native950PotionBuffs.SUMMONING_RENEWAL_SPECIAL);
        int special = 0;
        for (int remaining = Native950PotionEffects.EFFECT_TICKS + 1; remaining >= 2; remaining--)
            special += Native950PotionEffects.renewalDue(Native950PotionBuffs.SUMMONING_RENEWAL_SPECIAL, remaining);
        assertEquals(60, special);
    }

    /** "Harvest potion" produce analysis: seven one-way substitutions and nothing else. */
    @Test public void harvestSubstitutesExactlyTheSevenAllotmentProduceIds() {
        int[][] rows = Native950PotionBuffs.megaProduce();
        assertEquals(7, rows.length);
        Set<Integer> bases = new HashSet<Integer>(), megas = new HashSet<Integer>();
        for (int[] row : rows) {
            assertEquals(2, row.length);
            assertTrue("duplicate base " + row[0], bases.add(row[0]));
            assertTrue("duplicate mega " + row[1], megas.add(row[1]));
            assertEquals(row[1], Native950PotionBuffs.megaProduce(row[0]));
            assertEquals(row[1], Native950PotionBuffs.megaProduce(row[1]));   // one-way
        }
        assertEquals(new HashSet<Integer>(Arrays.asList(1942, 1957, 1965, 1982, 5986, 5504, 5982)), bases);
        assertEquals(new HashSet<Integer>(Arrays.asList(48929, 48939, 48931, 48927, 48933, 48937, 48935)), megas);
        for (int other : new int[] {0, 6055, 229, 995, 48928, 65535})
            assertEquals(other, Native950PotionBuffs.megaProduce(other));
    }

    /** The juju codes are an on-disk key: stable, unique, and every one must still name an effect. */
    @Test public void jujuCodesAreStableAndRoundTrip() {
        assertEquals(20, Native950PotionBuffs.jujuCodeCount());
        Set<String> names = new HashSet<String>();
        for (int code = 0; code < Native950PotionBuffs.jujuCodeCount(); code++) {
            com.rs.game.player.content.Pots.Effects effect = Native950PotionBuffs.jujuEffect(code);
            assertNotNull("code " + code + " names no effect", effect);
            assertTrue("duplicate juju code name " + effect, names.add(effect.name()));
            assertEquals(code, Native950PotionBuffs.jujuCode(effect));
        }
        assertNull(Native950PotionBuffs.jujuEffect(-1));
        assertNull(Native950PotionBuffs.jujuEffect(Native950PotionBuffs.jujuCodeCount()));
        assertEquals(-1, Native950PotionBuffs.jujuCode(null));
        assertEquals(-1, Native950PotionBuffs.jujuCode(com.rs.game.player.content.Pots.Effects.OVERLOAD));
    }

    /** Version 2 of the tag-19 block: the version 1 prefix plus a bounded, validated extras list. */
    @Test public void timerRecordVersionTwoCarriesBoundedExtras() throws Exception {
        Native950PotionTimers.Record r = new Native950PotionTimers.Record();
        r.overloadExpiry = 1_800_000_000_000L; r.overloadTier = Native950PotionEffects.SUPREME;
        List<Native950PotionTimers.Extra> extras = new ArrayList<Native950PotionTimers.Extra>();
        extras.add(new Native950PotionTimers.Extra(Native950PotionBuffs.KIND_STAMINA, 0, 1_800_000_100_000L, 0));
        extras.add(new Native950PotionTimers.Extra(Native950PotionBuffs.KIND_SUMMONING_RENEWAL, 0, 1_800_000_200_000L, 54));
        extras.add(new Native950PotionTimers.Extra(Native950PotionBuffs.KIND_TIMED_BOOST, com.rs.game.player.Skills.COOKING, 1_800_000_300_000L, 0));
        extras.add(new Native950PotionTimers.Extra(Native950PotionBuffs.KIND_TIMED_BOOST, com.rs.game.player.Skills.HUNTER, 1_800_000_300_000L, 0));
        extras.add(new Native950PotionTimers.Extra(Native950PotionBuffs.KIND_CHARMING, 0, 1_800_000_400_000L, 0));
        extras.add(new Native950PotionTimers.Extra(Native950PotionBuffs.KIND_HARVEST, 0, 1_800_000_500_000L, 0));
        extras.add(new Native950PotionTimers.Extra(Native950PotionBuffs.KIND_SPIRIT_ATTRACTION, 0, 1_800_000_600_000L, 0));
        extras.add(new Native950PotionTimers.Extra(Native950PotionBuffs.KIND_JUJU, 3, 1_800_000_700_000L, 0));
        r.extras = extras;
        byte[] raw = Native950PotionTimers.encode(r);
        assertEquals(Native950PotionTimers.LENGTH + 1 + extras.size() * Native950PotionTimers.EXTRA_LENGTH, raw.length);
        Native950PotionTimers.Record back = Native950PotionTimers.decode(raw);
        assertEquals(extras.size(), back.extras.size());
        for (Native950PotionTimers.Extra e : extras) {
            Native950PotionTimers.Extra got = back.extra(e.kind, e.detail);
            assertNotNull("lost extra " + e, got);
            assertEquals(e.expiry, got.expiry);
            assertEquals(e.amount, got.amount);
        }
        assertNull(back.extra(Native950PotionBuffs.KIND_TIMED_BOOST, com.rs.game.player.Skills.MINING));
        assertFalse(back.empty());

        // Fail-closed: a bad kind, a detail on a kind that has none, a skill or juju code out of
        // range, a duplicated pair, a truncated body and a count that does not match the body all
        // drop the whole block rather than guessing.
        int first = Native950PotionTimers.LENGTH + 1;
        byte[][] bad = {
            corrupt(raw, first, (byte) 0),
            corrupt(raw, first, (byte) (Native950PotionBuffs.MAX_KIND + 1)),
            corrupt(raw, first + 1, (byte) 1),
            corrupt(raw, first + 2 * Native950PotionTimers.EXTRA_LENGTH + 1, (byte) com.rs.game.player.Skills.SKILL_COUNT),
            Arrays.copyOf(raw, raw.length - 1),
            corrupt(raw, Native950PotionTimers.LENGTH, (byte) (extras.size() + 1)),
            corrupt(raw, Native950PotionTimers.LENGTH, (byte) (Native950PotionTimers.MAX_EXTRAS + 1))};
        for (byte[] block : bad) {
            try { Native950PotionTimers.validateSaved(block); fail("accepted a corrupt version 2 record"); }
            catch (java.io.IOException expected) { }
        }
        byte[] duplicate = raw.clone();
        duplicate[first + 3 * Native950PotionTimers.EXTRA_LENGTH] = (byte) Native950PotionBuffs.KIND_TIMED_BOOST;
        duplicate[first + 3 * Native950PotionTimers.EXTRA_LENGTH + 1] = (byte) com.rs.game.player.Skills.COOKING;
        try { Native950PotionTimers.validateSaved(duplicate); fail("accepted a duplicated (kind, detail) pair"); }
        catch (java.io.IOException expected) { }
        byte[] jujuTooHigh = raw.clone();
        jujuTooHigh[first + 7 * Native950PotionTimers.EXTRA_LENGTH + 1] = (byte) Native950PotionBuffs.jujuCodeCount();
        try { Native950PotionTimers.validateSaved(jujuTooHigh); fail("accepted an unknown juju code"); }
        catch (java.io.IOException expected) { }

        // A version 1 block, written before this round, still decodes and carries no extras.
        byte[] legacy = Arrays.copyOf(raw, Native950PotionTimers.LENGTH); legacy[0] = 1;
        Native950PotionTimers.Record old = Native950PotionTimers.decode(legacy);
        assertTrue(old.extras.isEmpty());
        assertEquals(r.overloadExpiry, old.overloadExpiry);
    }

    /** The round-2 pin file: the fourteen allotment produce ids, well formed. */
    @Test public void harvestPinFileIsWellFormed() throws Exception {
        Properties pins = new Properties();
        try (InputStream in = Native950PotionFormulasTest.class.getResourceAsStream(Native950PotionBuffs.PIN_RESOURCE)) {
            assertNotNull("harvest pin file missing", in); pins.load(in);
        }
        assertEquals(14, pins.size());
        for (int[] row : Native950PotionBuffs.megaProduce())
            for (int id : row) {
                String hash = pins.getProperty("item." + id);
                assertNotNull("unpinned produce " + id, hash);
                assertTrue(hash, hash.matches("[0-9a-f]{64}"));
            }
    }
}
