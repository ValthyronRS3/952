package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.GeneralRequirementMap;

/**
 * Translates between the 950 prayer catalogue and the 910 {@code Prayer} engine's prayer numbers.
 *
 * <p>The 950 client builds its prayer lists from enum 6759 (normal prayers, 28 rows) and enum 6760
 * (curses, 45 rows), and a click reports the row. The 910 engine numbers prayers its own way - 22
 * normal and 38 curses - and hard-codes that numbering throughout: {@code isProtectingItem} is
 * normal prayer 9, the melee protection is 13, the Smite drain is 16, the headicon table walks 10..16,
 * and {@code getPrayerMap} looks each number up in the enum as though the two agreed.
 *
 * <p>They stop agreeing at row 7. The 950 catalogue inserts the Necromancy prayers where their
 * level puts them - Decay and Hand of Judgement at rows 7 and 8, Protect from Necromancy at 16,
 * Sanctity at 25, the two codex prayers at the end - and the curses gain seven such rows. Passing a
 * clicked row straight to {@code delayUsePrayer}, as the first adapter did, would therefore have
 * toggled Protect from Magic for a click on Protect from Melee, and {@code getPrayerMap} would have
 * checked the wrong prayer's level and printed the wrong prayer's refusal.
 *
 * <p>Every row below was matched BY NAME: the 950 side is the catalogue's own name (param 2794, or
 * the first tier's name for a prayer that upgrades with level), measured from the paired cache, and
 * the 910 side is fixed by what the engine does with that number (buffs, headicons, drain table,
 * protect-item and protection predicates). {@link #verify()} re-reads every 950 name and the two
 * enum sizes, so a cache that reorders the catalogue refuses the table instead of mis-toggling.
 *
 * <p>Round 2 appended engine numbers for the thirteen Necromancy rows the 910 engine never had:
 * normal 22 Decay, 23 Hand of Judgement, 24 Protect from Necromancy, 25 Sanctity, 26 Eclipsed Soul,
 * 27 Divine Rage; curses 38/39 Sap Necromancy Attack/Strength, 40 Deflect Necromancy, 41/42 Leech
 * Necromancy Attack/Strength, 43 Sorrow, 44 Ruination. They are appended rather than inserted, so
 * every 910 number keeps its meaning and only this table knows where the rows are.
 *
 * <p>A row with no counterpart would still map to -1; there is none left in either book. A -1 is
 * refused with the prayer's name rather than toggling the wrong prayer.
 */
public final class Native950PrayerSlots {

    static final int NORMAL_ENUM = 6759, CURSES_ENUM = 6760;

    /** Catalogue row (enum 6759 key) to 910 normal-prayer index, or -1 for a 950-only prayer. */
    static final int[] NORMAL = {
        0, 1, 2, 3, 4, 5, 6,          // the seven prayers that upgrade with level
        22, 23,                       // Decay, Hand of Judgement (Necromancy)
        7, 8, 9,                      // Rapid Restore, Rapid Heal, Protect Item
        10, 11, 12, 13,               // Protect from Summoning, Magic, Ranged, Melee
        24,                           // Protect from Necromancy
        14, 15, 16,                   // Retribution, Redemption, Smite
        17, 18, 19, 20, 21,           // Chivalry, Rapid Renewal, Piety, Rigour, Augury
        25, 26, 27                    // Sanctity, Eclipsed Soul, Divine Rage
    };

    static final String[] NORMAL_NAMES = {
        "Thick Skin", "Burst of Strength", "Clarity of Thought", "Unstoppable Force", "Sharp Eye", "Charge",
        "Mystic Will", "Decay", "Hand of Judgement", "Rapid Restore", "Rapid Heal", "Protect Item",
        "Protect from Summoning", "Protect from Magic", "Protect from Ranged", "Protect from Melee",
        "Protect from Necromancy", "Retribution", "Redemption", "Smite", "Chivalry", "Rapid Renewal", "Piety",
        "Rigour", "Augury", "Sanctity", "Eclipsed Soul", "Divine Rage"
    };

    /** Catalogue row (enum 6760 key) to 910 curse index, or -1 for a 950-only curse. */
    static final int[] CURSES = {
        0, 1, 2, 3, 4, 5, 6, 7, 8, 9, // Protect Item, the eight saps, Berserker
        38, 39,                       // Sap Necromancy Attack, Sap Necromancy Strength
        10, 11, 12, 13,               // Deflect Summoning, Magic, Ranged, Melee
        40,                           // Deflect Necromancy
        14, 15, 16, 17, 18, 19,       // Leech Melee/Ranged Attack, Ranged Strength, Magic Attack/Strength, Defence
        20, 21,                       // Light Form, Dark Form
        22,                           // Leech Melee Strength
        41,                           // Leech Necromancy Attack
        23,                           // Leech Run Energy
        42,                           // Leech Necromancy Strength
        24,                           // Leech Adrenaline
        25, 26, 27, 28, 29, 30, 31,   // Chronicle Attraction, Soul Link, Wrath, Teamwork Protection, Superheat Form, Soul Split, Fortitude
        32, 33, 34,                   // Turmoil, Anguish, Torment
        43,                           // Sorrow
        35, 36, 37,                   // Malevolence, Desolation, Affliction
        44                            // Ruination
    };

    static final String[] CURSE_NAMES = {
        "Protect Item", "Sap Melee Attack", "Sap Ranged Attack", "Sap Ranged Strength", "Sap Magic Attack",
        "Sap Magic Strength", "Sap Adrenaline", "Sap Defence", "Sap Melee Strength", "Berserker",
        "Sap Necromancy Attack", "Sap Necromancy Strength", "Deflect Summoning", "Deflect Magic", "Deflect Ranged",
        "Deflect Melee", "Deflect Necromancy", "Leech Melee Attack", "Leech Ranged Attack", "Leech Ranged Strength",
        "Leech Magic Attack", "Leech Magic Strength", "Leech Defence", "Light Form", "Dark Form",
        "Leech Melee Strength", "Leech Necromancy Attack", "Leech Run Energy", "Leech Necromancy Strength",
        "Leech Adrenaline", "Chronicle Attraction", "Soul Link", "Wrath", "Teamwork Protection", "Superheat Form",
        "Soul Split", "Fortitude", "Turmoil", "Anguish", "Torment", "Sorrow", "Malevolence", "Desolation",
        "Affliction", "Ruination"
    };

    /**
     * The varps the 950 client reads prayer state from, in the order {@link #stateVarps} returns
     * them. Client script 12004 hooks every prayer row to transmits of exactly these four.
     */
    public static final int[] STATE_VARPS = {3272, 3273, 3275, 5859};

    /**
     * Each catalogue row's state varbit, as client script 7083 (the "prayer state proc") reads it,
     * with the base varp and bit this cache decodes for that varbit: {varbit, varp, bit}. A tiered
     * prayer's four structs all read the same varbit.
     *
     * <p>The 910 engine already wrote these varps, with its own table ({@code Prayer.VARBIT_SLOTS}),
     * and matches the 950 layout for every engine prayer except normal 3..6: it puts Unstoppable
     * Force on bit 12 and Sharp Eye on bit 14, Charge on 13 and Mystic Will on 15, where the 950
     * client reads 14, 12, 15 and 13. The engine's own buffs fix which prayer each number is (4 raises
     * ranged accuracy, 3 ranged damage, 6 magic accuracy, 5 magic damage).
     */
    static final int[][] NORMAL_STATE = {
        {16739, 3272, 0}, {16740, 3272, 1}, {16741, 3272, 2}, {16753, 3272, 14}, {16751, 3272, 12},
        {16754, 3272, 15}, {16752, 3272, 13}, {53272, 3273, 1}, {53271, 3273, 0}, {16742, 3272, 3},
        {16743, 3272, 4}, {16744, 3272, 5}, {16755, 3272, 16}, {16745, 3272, 6}, {16746, 3272, 7},
        {16747, 3272, 8}, {53274, 3273, 3}, {16748, 3272, 9}, {16749, 3272, 10}, {16750, 3272, 11},
        {16756, 3272, 17}, {16758, 3272, 19}, {16757, 3272, 18}, {16760, 3272, 21}, {16759, 3272, 20},
        {53273, 3273, 2}, {55986, 3273, 5}, {55729, 3273, 4}
    };

    /** As {@link #NORMAL_STATE}, for the curses (enum 6760). */
    static final int[][] CURSE_STATE = {
        {16761, 3275, 0}, {16762, 3275, 1}, {16763, 3275, 2}, {16786, 3275, 25}, {16764, 3275, 3},
        {16785, 3275, 24}, {16765, 3275, 4}, {16788, 3275, 27}, {16787, 3275, 26}, {16766, 3275, 5},
        {53275, 5859, 11}, {53276, 5859, 12}, {16767, 3275, 6}, {16768, 3275, 7}, {16769, 3275, 8},
        {16770, 3275, 9}, {53281, 5859, 17}, {16771, 3275, 10}, {16772, 3275, 11}, {16781, 3275, 20},
        {16773, 3275, 12}, {16782, 3275, 21}, {16774, 3275, 13}, {29066, 3275, 29}, {29067, 3275, 30},
        {16775, 3275, 14}, {53277, 5859, 13}, {16776, 3275, 15}, {53278, 5859, 14}, {16777, 3275, 16},
        {49330, 5859, 1}, {29068, 3275, 31}, {16778, 3275, 17}, {29069, 5859, 0}, {29071, 5859, 2},
        {16779, 3275, 18}, {29065, 3275, 28}, {16780, 3275, 19}, {16783, 3275, 22}, {16784, 3275, 23},
        {53279, 5859, 15}, {34866, 5859, 8}, {34867, 5859, 9}, {34868, 5859, 10}, {53280, 5859, 16}
    };

    /**
     * The four state varps for a book whose engine prayers are {@code enginePrayers}, in
     * {@link #STATE_VARPS} order. Rows the engine has no prayer for are always off. Only meaningful
     * once {@link #verify()} has passed.
     */
    public static int[] stateVarps(boolean curses, boolean[] enginePrayers) {
        int[] values = new int[STATE_VARPS.length];
        int[] rows = curses ? CURSES : NORMAL;
        int[][] state = curses ? CURSE_STATE : NORMAL_STATE;
        for (int row = 0; row < rows.length; row++) {
            int engine = rows[row];
            if (engine < 0 || enginePrayers == null || engine >= enginePrayers.length || !enginePrayers[engine]) continue;
            for (int i = 0; i < STATE_VARPS.length; i++)
                if (STATE_VARPS[i] == state[row][1]) values[i] |= 1 << state[row][2];
        }
        return values;
    }

    /** Normal prayers whose first tier carries the name; the row's own struct has none. */
    private static final long FIRST_TIER = 2964L, NAME = 2794L;

    private static Object verifiedStore;
    private static boolean verified;
    private static String problem = "not verified";

    private Native950PrayerSlots() { }

    /** The 910 engine's prayer number for a catalogue row, or -1 (950-only, or outside the catalogue). */
    public static int engineIndex(boolean curses, int row) {
        int[] table = curses ? CURSES : NORMAL;
        return row < 0 || row >= table.length ? -1 : table[row];
    }

    /** The catalogue row for a 910 engine prayer number, or -1 when there is none. */
    public static int catalogueRow(boolean curses, int engineIndex) {
        // -1 marks a 950-only row, so asking for engine -1 must not find Decay (the first such row).
        if (engineIndex < 0) return -1;
        int[] table = curses ? CURSES : NORMAL;
        for (int row = 0; row < table.length; row++) if (table[row] == engineIndex) return row;
        return -1;
    }

    /** The prayer's name as the verified catalogue gives it, or null outside the catalogue. */
    public static String name(boolean curses, int row) {
        String[] names = curses ? CURSE_NAMES : NORMAL_NAMES;
        return row < 0 || row >= names.length ? null : names[row];
    }

    /** Why {@link #verify()} last refused, for a log line. */
    public static synchronized String problem() { return problem; }

    /**
     * Confirms both enums still have the sizes and the names this table was built from. Cached per
     * cache store, and fails closed: any mismatch, missing struct or decode failure returns false.
     */
    public static synchronized boolean verify() {
        if (verifiedStore == Cache.STORE && verifiedStore != null) return verified;
        verifiedStore = Cache.STORE;
        verified = false;
        try {
            if (Cache.STORE == null || !Cache.isFlatReadOnly()) { problem = "no paired read-only cache"; return false; }
            String normal = check(NORMAL_ENUM, NORMAL_NAMES, NORMAL);
            if (normal != null) { problem = normal; return false; }
            String curses = check(CURSES_ENUM, CURSE_NAMES, CURSES);
            if (curses != null) { problem = curses; return false; }
            String state = checkState(NORMAL_STATE, NORMAL_NAMES);
            if (state == null) state = checkState(CURSE_STATE, CURSE_NAMES);
            if (state != null) { problem = state; return false; }
            problem = null;
            verified = true;
        } catch (RuntimeException failure) {
            problem = "catalogue did not decode: " + failure;
        }
        return verified;
    }

    /** Every row's state varbit must still decode to its one-bit slot in one of the state varps. */
    private static String checkState(int[][] state, String[] names) {
        if (state.length != names.length) return "state table length mismatch";
        for (int row = 0; row < state.length; row++) {
            com.rs.cache.loaders.VarBitDefinitions definition =
                    com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(state[row][0]);
            if (definition == null || definition.baseVar != state[row][1]
                    || definition.startBit != state[row][2] || definition.endBit != state[row][2])
                return names[row] + "'s state varbit " + state[row][0] + " no longer decodes to varp "
                        + state[row][1] + " bit " + state[row][2];
        }
        return null;
    }

    private static String check(int enumId, String[] names, int[] table) {
        if (names.length != table.length) return "table/name length mismatch for enum " + enumId;
        ClientScriptMap map = ClientScriptMap.getMap(enumId);
        if (map == null) return "enum " + enumId + " is absent";
        if (map.getSize() != names.length)
            return "enum " + enumId + " holds " + map.getSize() + " prayers, the table was built for " + names.length;
        for (int row = 0; row < names.length; row++) {
            GeneralRequirementMap struct = GeneralRequirementMap.getMap(map.getIntValue(row));
            if (struct == null) return "enum " + enumId + " row " + row + " has no struct";
            if (struct.getValues().containsKey(FIRST_TIER))
                struct = GeneralRequirementMap.getMap(struct.getIntValue(FIRST_TIER));
            String actual = struct == null ? null : struct.getStringValue(NAME);
            if (!names[row].equals(actual))
                return "enum " + enumId + " row " + row + " is \"" + actual + "\", expected \"" + names[row] + "\"";
        }
        return null;
    }
}
