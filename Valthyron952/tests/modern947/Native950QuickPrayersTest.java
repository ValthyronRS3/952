package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.Prayer.QuickPrayerPrest;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Pure-logic cover for the quick-prayer tables and the feature-tag-17 field: the preset-bit table
 * (struct param 6670 per catalogue row, as scripts 6805/6807/6808 read it), the varp layouts the
 * client reads, and the bounded encode/decode. Nothing here opens the cache; the identity of every
 * bit against the paired cache is Native950QuickPrayers.verifyCacheBindings() and the acceptance.
 */
public class Native950QuickPrayersTest {
    private EmbeddedChannel channel;
    private Player player;

    @Before public void setup() {
        channel = new EmbeddedChannel();
        player = Player.createNative950("quick-prayers-test", new WorldTile(3217, 3258, 0), channel);
        player.setActive(true);
    }
    @After public void cleanup() { channel.finishAndReleaseAll(); }

    // ------------------------------------------------------------------ tables

    @Test public void presetBitTablesAreBijectionsOfTheCatalogueRows() {
        assertEquals(Native950PrayerSlots.NORMAL_NAMES.length, Native950QuickPrayers.NORMAL_PRESET_BITS.length);
        assertEquals(Native950PrayerSlots.CURSE_NAMES.length, Native950QuickPrayers.CURSE_PRESET_BITS.length);
        for (int[] table : new int[][] {Native950QuickPrayers.NORMAL_PRESET_BITS, Native950QuickPrayers.CURSE_PRESET_BITS}) {
            Set<Integer> seen = new HashSet<Integer>();
            for (int bit : table) {
                assertTrue("bit " + bit + " outside 0.." + (table.length - 1), bit >= 0 && bit < table.length);
                assertTrue("bit " + bit + " used twice", seen.add(bit));
            }
        }
    }

    @Test public void presetBitOfAnEnginePrayerIsItsCatalogueRowsBitAndNothingElse() {
        for (boolean curses : new boolean[] {false, true}) {
            int engines = curses ? Prayer.CURSE_PRAYERS_SIZE : Prayer.NORMAL_PRAYERS_SIZE;
            int[] table = curses ? Native950QuickPrayers.CURSE_PRESET_BITS : Native950QuickPrayers.NORMAL_PRESET_BITS;
            for (int engine = 0; engine < engines; engine++) {
                int row = Native950PrayerSlots.catalogueRow(curses, engine);
                assertEquals(table[row], Native950QuickPrayers.presetBit(curses, engine));
            }
            assertEquals(-1, Native950QuickPrayers.presetBit(curses, engines));
            assertEquals(-1, Native950QuickPrayers.presetBit(curses, -1));
        }
        // Spot values measured from the cache (temp/top50/out/prayers-probe-rows.log).
        assertEquals("Protect from Melee (row 15)", 12, Native950QuickPrayers.presetBit(false, 13));
        assertEquals("Unstoppable Force (row 3)", 3, Native950QuickPrayers.presetBit(false, 3));
        assertEquals("Soul Split (row 35)", 18, Native950QuickPrayers.presetBit(true, 30));
        assertEquals("Soul Link (row 31)", 31, Native950QuickPrayers.presetBit(true, 26));
        assertEquals("Affliction (row 43)", 37, Native950QuickPrayers.presetBit(true, 37));
        // The thirteen Necromancy rows that gained an engine number in round 2, with the preset
        // bit each row's struct carries in param 6670 (tools/prayer/PrayerIconProbe.java necro).
        assertEquals("Decay (row 7)", 23, Native950QuickPrayers.presetBit(false, Prayer.DECAY));
        assertEquals("Hand of Judgement (row 8)", 22, Native950QuickPrayers.presetBit(false, Prayer.HAND_OF_JUDGEMENT));
        assertEquals("Protect from Necromancy (row 16)", 25, Native950QuickPrayers.presetBit(false, Prayer.PROTECT_FROM_NECROMANCY));
        assertEquals("Sanctity (row 25)", 24, Native950QuickPrayers.presetBit(false, Prayer.SANCTITY));
        assertEquals("Eclipsed Soul (row 26)", 27, Native950QuickPrayers.presetBit(false, Prayer.ECLIPSED_SOUL));
        assertEquals("Divine Rage (row 27)", 26, Native950QuickPrayers.presetBit(false, Prayer.DIVINE_RAGE));
        assertEquals("Sap Necromancy Attack (row 10)", 38, Native950QuickPrayers.presetBit(true, Prayer.SAP_NECROMANCY_ATTACK));
        assertEquals("Sap Necromancy Strength (row 11)", 39, Native950QuickPrayers.presetBit(true, Prayer.SAP_NECROMANCY_STRENGTH));
        assertEquals("Deflect Necromancy (row 16)", 44, Native950QuickPrayers.presetBit(true, Prayer.DEFLECT_NECROMANCY));
        assertEquals("Leech Necromancy Attack (row 26)", 40, Native950QuickPrayers.presetBit(true, Prayer.LEECH_NECROMANCY_ATTACK));
        assertEquals("Leech Necromancy Strength (row 28)", 41, Native950QuickPrayers.presetBit(true, Prayer.LEECH_NECROMANCY_STRENGTH));
        assertEquals("Sorrow (row 40)", 42, Native950QuickPrayers.presetBit(true, Prayer.SORROW));
        assertEquals("Ruination (row 44)", 43, Native950QuickPrayers.presetBit(true, Prayer.RUINATION));
    }

    @Test public void presetVarpsPackBitsBelowThirtyTwoLowAndTheRestHigh() {
        QuickPrayerPrest normal = new QuickPrayerPrest(1, false);
        normal.getOnPrayers()[0] = true;   // Thick Skin, bit 0
        normal.getOnPrayers()[13] = true;  // Protect from Melee, bit 12
        assertArrayEquals(new int[] {1 | 1 << 12, 0}, Native950QuickPrayers.presetVarps(normal));

        QuickPrayerPrest curses = new QuickPrayerPrest(2, true);
        curses.getOnPrayers()[26] = true;  // Soul Link, bit 31: the low varp goes negative on the wire
        curses.getOnPrayers()[37] = true;  // Affliction, bit 37 -> high bit 5
        curses.getOnPrayers()[33] = true;  // Anguish, bit 25
        assertArrayEquals(new int[] {Integer.MIN_VALUE | 1 << 25, 1 << 5}, Native950QuickPrayers.presetVarps(curses));

        assertArrayEquals(new int[] {0, 0}, Native950QuickPrayers.presetVarps(null));
        assertArrayEquals(new int[] {0, 0}, Native950QuickPrayers.presetVarps(new QuickPrayerPrest(3, false)));
    }

    @Test public void nameVarpsPackFourEightBitSlotsPerVarpInPresetOrder() {
        List<QuickPrayerPrest> presets = new ArrayList<QuickPrayerPrest>();
        for (int slot = 1; slot <= 5; slot++) presets.add(new QuickPrayerPrest(slot, false));
        assertArrayEquals(new int[] {1 | 2 << 8 | 3 << 16 | 4 << 24, 5, 0}, Native950QuickPrayers.nameVarps(presets));
        presets.set(2, null);
        assertArrayEquals(new int[] {1 | 2 << 8 | 4 << 24, 5, 0}, Native950QuickPrayers.nameVarps(presets));
        for (int slot = 6; slot <= 12; slot++) presets.add(new QuickPrayerPrest(slot, true));
        assertEquals("presets past the tenth are not published", 9 | 10 << 8, Native950QuickPrayers.nameVarps(presets)[2]);
    }

    // ------------------------------------------------------------------ feature tag 17

    private static List<QuickPrayerPrest> sample() {
        List<QuickPrayerPrest> presets = new ArrayList<QuickPrayerPrest>();
        QuickPrayerPrest melee = new QuickPrayerPrest(1, false);
        melee.getOnPrayers()[19] = true; melee.getOnPrayers()[13] = true; melee.getOnPrayers()[9] = true;
        QuickPrayerPrest curses = new QuickPrayerPrest(7, true);
        curses.getOnPrayers()[30] = true; curses.getOnPrayers()[32] = true; curses.getOnPrayers()[26] = true;
        QuickPrayerPrest empty = new QuickPrayerPrest(255, false);
        presets.add(melee); presets.add(curses); presets.add(empty);
        return presets;
    }

    private static void assertSame(List<QuickPrayerPrest> expected, List<QuickPrayerPrest> actual) {
        assertEquals(expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i).getNameSlot(), actual.get(i).getNameSlot());
            assertEquals(expected.get(i).isAncientcurses(), actual.get(i).isAncientcurses());
            assertTrue(Arrays.equals(expected.get(i).getOnPrayers(), actual.get(i).getOnPrayers()));
        }
    }

    @Test public void encodeDecodeRoundTripKeepsPresetsSelectionLeftClickAndLastUsed() {
        byte[] field = Native950QuickPrayers.encode(sample(), 2, 1, 1);
        assertNotNull(field);
        // Layout version 2: 5 header bytes, three presets of (name, book, six prayer bytes), one codex byte.
        assertEquals(5 + 3 * 8 + 1, field.length);
        assertTrue(field.length <= Native950QuickPrayers.MAX_BYTES);
        Native950QuickPrayers.Restored restored = Native950QuickPrayers.decode(field);
        assertSame(sample(), restored.presets);
        assertEquals(2, restored.selected);
        assertEquals(1, restored.leftClick);
        assertEquals(1, restored.lastUsed);

        byte[] last = Native950QuickPrayers.encode(sample(), 0, Native950QuickPrayers.LEFT_CLICK_LAST_USED, 2);
        assertEquals(Native950QuickPrayers.LEFT_CLICK_LAST_USED, Native950QuickPrayers.decode(last).leftClick);
        assertEquals(2, Native950QuickPrayers.decode(last).lastUsed);
    }

    @Test public void tenPresetsFitTheFieldBound() {
        List<QuickPrayerPrest> presets = new ArrayList<QuickPrayerPrest>();
        for (int i = 0; i < 10; i++) { QuickPrayerPrest p = new QuickPrayerPrest(i + 1, i % 2 == 1); p.getOnPrayers()[i] = true; presets.add(p); }
        byte[] field = Native950QuickPrayers.encode(presets, 9, 9, 9);
        assertEquals(Native950QuickPrayers.MAX_BYTES, field.length);
        assertSame(presets, Native950QuickPrayers.decode(field).presets);
        presets.add(new QuickPrayerPrest(11, false));
        assertEquals("an eleventh preset is dropped at the bound, never written past it", 10, Native950QuickPrayers.decode(Native950QuickPrayers.encode(presets, 0, 0, 0)).presets.size());
    }

    @Test public void emptyStateIsAbsentAndAbsentDecodesToNothing() {
        assertNull(Native950QuickPrayers.encode(new ArrayList<QuickPrayerPrest>(), 0, Native950QuickPrayers.LEFT_CLICK_LAST_USED, 0));
        assertNotNull("a chosen left-click option with no presets is still state", Native950QuickPrayers.encode(new ArrayList<QuickPrayerPrest>(), 0, 0, 0));
        Native950QuickPrayers.Restored restored = Native950QuickPrayers.decode(null);
        assertTrue(restored.presets.isEmpty());
        assertEquals(0, restored.selected);
        assertEquals(Native950QuickPrayers.LEFT_CLICK_LAST_USED, restored.leftClick);
        assertTrue(Native950QuickPrayers.decode(new byte[0]).presets.isEmpty());
    }

    /**
     * Layout version 2 keeps the codex unlocks the praesul, Divine Rage and Eclipsed Soul codices
     * set, and a version-1 field written before those prayers had engine numbers still decodes -
     * with five prayer bytes per preset and no codex byte.
     */
    @Test public void layoutTwoCarriesTheCodexUnlocksAndStillReadsAVersionOneField() {
        byte[] field = Native950QuickPrayers.encode(sample(), 0, 0, 0, 0b101001);
        assertEquals(0b101001, Native950QuickPrayers.decode(field).codex);
        assertEquals("the codex byte is the last one", 0b101001, field[field.length - 1] & 255);
        assertSame(sample(), Native950QuickPrayers.decode(field).presets);

        assertNull("no presets, no state and no unlocks is still nothing to save",
                Native950QuickPrayers.encode(new ArrayList<QuickPrayerPrest>(), 0, Native950QuickPrayers.LEFT_CLICK_LAST_USED, 0, 0));
        byte[] unlocksOnly = Native950QuickPrayers.encode(new ArrayList<QuickPrayerPrest>(), 0,
                Native950QuickPrayers.LEFT_CLICK_LAST_USED, 0, 1);
        assertNotNull("an unlock on its own is state worth keeping", unlocksOnly);
        assertEquals(1, Native950QuickPrayers.decode(unlocksOnly).codex);

        // A version-1 field: the same header, one normal preset with Thick Skin and Protect from
        // Melee in five bytes, and no trailing codex byte.
        byte[] old = bytes(Native950QuickPrayers.VERSION_1, 255, 0, 0, 1, 1, 0, 1, 0x20, 0, 0, 0);
        Native950QuickPrayers.Restored restored = Native950QuickPrayers.decode(old);
        assertEquals(1, restored.presets.size());
        assertTrue(restored.presets.get(0).getOnPrayers()[0]);
        assertTrue(restored.presets.get(0).getOnPrayers()[13]);
        assertEquals("a version-1 character has read no codex", 0, restored.codex);
        assertEquals(Prayer.CURSE_PRAYERS_SIZE, new QuickPrayerPrest(1, true).getOnPrayers().length);
    }

    private static byte[] bytes(int... values) { byte[] out = new byte[values.length]; for (int i = 0; i < values.length; i++) out[i] = (byte) values[i]; return out; }

    private static void refused(String why, byte[] field) {
        try { Native950QuickPrayers.decode(field); fail("accepted " + why); }
        catch (IllegalArgumentException expected) { /* fail-closed */ }
    }

    @Test public void decodeRefusesEveryBoundViolationInsteadOfShiftingState() {
        byte[] good = Native950QuickPrayers.encode(sample(), 0, 0, 0);
        assertNotNull(Native950QuickPrayers.decode(good));
        refused("a field past the maximum", new byte[Native950QuickPrayers.MAX_BYTES + 1]);
        byte[] version = good.clone(); version[0] = 3; refused("an unknown version", version);
        byte[] left = good.clone(); left[1] = 10; refused("a left-click index past the presets", left);
        byte[] selected = good.clone(); selected[2] = 10; refused("a selected index past the presets", selected);
        byte[] last = good.clone(); last[3] = 10; refused("a last-used index past the presets", last);
        byte[] count = good.clone(); count[4] = 11; refused("eleven presets", count);
        byte[] name = good.clone(); name[5] = 0; refused("name slot 0 (the client counts presets by the first zero name)", name);
        byte[] book = good.clone(); book[6] = 2; refused("book 2", book);
        byte[] beyond = good.clone(); beyond[7 + 3] = (byte) (beyond[7 + 3] | 1 << 4); refused("normal-book bit 28 (no such engine prayer)", beyond);
        byte[] codex = good.clone(); codex[codex.length - 1] = (byte) (1 << Prayer.CODEX_COUNT); refused("a codex mask past the six codex prayers", codex);
        byte[] trailing = Arrays.copyOf(good, good.length + 1); refused("trailing bytes", trailing);
        byte[] truncated = Arrays.copyOf(good, good.length - 1); refused("a truncated preset", truncated);
        refused("a header with no presets behind it", bytes(1, 0, 0, 0, 3));
        assertEquals("a refused field leaves nothing behind: the good field still decodes", 3, Native950QuickPrayers.decode(good).presets.size());
    }

    @Test public void selectionPastTheRestoredPresetsIsClampedNotRefused() {
        byte[] field = Native950QuickPrayers.encode(sample(), 2, 0, 0);
        field[2] = 5; // inside MAX_PRESETS, past the three presets
        assertEquals(2, Native950QuickPrayers.decode(field).selected);
    }

    @Test public void persistWritesTag17AndTheFeatureStateEnvelopeRoundTripsIt() throws Exception {
        Prayer prayer = player.getPrayer();
        prayer.restorePresets(sample(), 1, 0, 1);
        Native950QuickPrayers.persist(player, prayer);
        byte[] field = Native950FeatureState.stored(player).get(Native950QuickPrayers.TAG);
        assertNotNull(field);
        assertEquals(17, Native950QuickPrayers.TAG);
        assertSame(sample(), Native950QuickPrayers.decode(field).presets);

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        Native950FeatureState.capture(player).encode(new DataOutputStream(bytes));
        Native950FeatureState decoded = Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
        assertArrayEquals(field, decoded.get(Native950QuickPrayers.TAG));

        EmbeddedChannel other = new EmbeddedChannel();
        try {
            Player again = Player.createNative950("quick-prayers-again", new WorldTile(3217, 3258, 0), other);
            decoded.restore(again);
            Native950QuickPrayers.Restored restored = Native950QuickPrayers.decode(Native950FeatureState.stored(again).get(Native950QuickPrayers.TAG));
            again.getPrayer().restorePresets(restored.presets, restored.selected, restored.leftClick, restored.lastUsed);
            assertSame(sample(), again.getPrayer().getPrayerPresets());
            assertEquals(1, again.getPrayer().getSelectedPresetIndex());
            assertEquals(0, again.getPrayer().getLeftClickOption());
            assertEquals(1, again.getPrayer().getLastUsed());
        } finally { other.finishAndReleaseAll(); }
    }

    @Test public void clearingThePresetsRemovesTheField() {
        Prayer prayer = player.getPrayer();
        prayer.restorePresets(sample(), 0, Native950QuickPrayers.LEFT_CLICK_LAST_USED, 0);
        Native950QuickPrayers.persist(player, prayer);
        assertNotNull(Native950FeatureState.stored(player).get(Native950QuickPrayers.TAG));
        prayer.restorePresets(new ArrayList<QuickPrayerPrest>(), 0, Native950QuickPrayers.LEFT_CLICK_LAST_USED, 0);
        Native950QuickPrayers.persist(player, prayer);
        assertNull(Native950FeatureState.stored(player).get(Native950QuickPrayers.TAG));
    }

    @Test public void prayerRefusesAnEleventhPresetAndKeepsTheSelectionInsideTheList() {
        Prayer prayer = player.getPrayer();
        for (int i = 0; i < 11; i++) prayer.createPreset(i + 1, false);
        assertEquals(10, prayer.getPrayerPresets().size());
        assertEquals(9, prayer.getSelectedPresetIndex());
        prayer.deletePreset(9);
        assertEquals(9, prayer.getPrayerPresets().size());
        assertTrue(prayer.getSelectedPresetIndex() < 9);
        prayer.restorePresets(sample(), 7, 9, 9);
        assertEquals("restore clamps the selection", 2, prayer.getSelectedPresetIndex());
    }
}
