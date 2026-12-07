package com.rs.game.player.client;

/**
 * The nine normal-book prayers that upgrade with Prayer level (SKILLS11 prayer pass).
 *
 * <p>The 910 engine gave every tiered prayer the same two thresholds, 10 and 28 (Thick Skin's own), so a
 * level-10 player's Burst of Strength already gave Superhuman Strength's +4% and Charge drained like Super
 * Charge from level 10. The RS3 wiki's {@code infobox_prayer} bucket (the table behind "Prayers", fetched
 * 28 Sep 2026) gives each prayer its own three tiers, and the 950 catalogue structs agree on every level
 * (enum 6759 rows 0-8: param 2963 tier one, 2965 tier two, 2967 tier three):
 * <pre>
 *   Thick Skin / Rock Skin / Steel Skin                          1 / 10 / 28   Defence +2 / +4 / +6
 *   Burst of Strength / Superhuman Strength / Ultimate Strength  4 / 13 / 31   Melee damage +2% / +4% / +6%
 *   Clarity of Thought / Improved Reflexes / Incredible Reflexes 7 / 16 / 34   Attack +2 / +4 / +6
 *   Unstoppable Force / Unrelenting Force / Overpowering Force   8 / 26 / 44   Ranged damage +2% / +4% / +6%
 *   Sharp Eye / Hawk Eye / Eagle Eye                             8 / 26 / 44   Ranged +2 / +4 / +6
 *   Charge / Super Charge / Overcharge                           9 / 27 / 45   Magic damage +2% / +4% / +6%
 *   Mystic Will / Mystic Lore / Mystic Might                     9 / 27 / 45   Magic +2 / +4 / +6
 *   Decay / Hastened Decay / Accelerated Decay                  10 / 28 / 46   Necromancy damage +2% / +4% / +6%
 *   Hand of Judgement / Hand of Fate / Hand of Doom             10 / 28 / 46   Necromancy +2 / +4 / +6
 * </pre>
 * Drain (wiki {@code drain2}, seconds per point at Prayer bonus 0): tier one 6, tier three 0.6, tier two 1.5
 * except <b>Super Charge 1.2</b> (50 points a minute) and <b>Hand of Fate 6</b> (10 points a minute). The
 * cache's param 2945 says 5 (50 a minute) for every tier two; the wiki wins every contradiction, so the
 * wiki's per-prayer figures are used and the disagreement is recorded in the skills11 prayer report.
 */
public final class Native950PrayerTiers {
    /** Engine normal-prayer numbers (Native950PrayerSlots.NORMAL) of the tiered prayers. */
    public static final int THICK_SKIN = 0, BURST_OF_STRENGTH = 1, CLARITY_OF_THOUGHT = 2, UNSTOPPABLE_FORCE = 3,
            SHARP_EYE = 4, CHARGE = 5, MYSTIC_WILL = 6, DECAY = 22, HAND_OF_JUDGEMENT = 23;

    /** {engine prayer, tier-one level, tier-two level, tier-three level} (wiki infobox_prayer levels). */
    static final int[][] LEVELS = {
        {THICK_SKIN, 1, 10, 28}, {BURST_OF_STRENGTH, 4, 13, 31}, {CLARITY_OF_THOUGHT, 7, 16, 34},
        {UNSTOPPABLE_FORCE, 8, 26, 44}, {SHARP_EYE, 8, 26, 44}, {CHARGE, 9, 27, 45}, {MYSTIC_WILL, 9, 27, 45},
        {DECAY, 10, 28, 46}, {HAND_OF_JUDGEMENT, 10, 28, 46}
    };

    /** Tier names in the wiki's order, for tests and messages. */
    static final String[][] NAMES = {
        {"Thick Skin", "Rock Skin", "Steel Skin"}, {"Burst of Strength", "Superhuman Strength", "Ultimate Strength"},
        {"Clarity of Thought", "Improved Reflexes", "Incredible Reflexes"},
        {"Unstoppable Force", "Unrelenting Force", "Overpowering Force"}, {"Sharp Eye", "Hawk Eye", "Eagle Eye"},
        {"Charge", "Super Charge", "Overcharge"}, {"Mystic Will", "Mystic Lore", "Mystic Might"},
        {"Decay", "Hastened Decay", "Accelerated Decay"}, {"Hand of Judgement", "Hand of Fate", "Hand of Doom"}
    };

    /** Wiki drain2 per tier (seconds per prayer point), same row order as {@link #LEVELS}. */
    static final double[][] DRAIN = {
        {6, 1.5, 0.6}, {6, 1.5, 0.6}, {6, 1.5, 0.6}, {6, 1.5, 0.6}, {6, 1.5, 0.6},
        {6, 1.2, 0.6}, // Super Charge: 50 points a minute
        {6, 1.5, 0.6}, {6, 1.5, 0.6},
        {6, 6, 0.6}    // Hand of Fate: 10 points a minute
    };

    /** The boost of each tier: +2, +4, +6 levels or percent. */
    static final int[] BUFF = {2, 4, 6};

    private Native950PrayerTiers() { }

    private static int row(int engine) {
        for (int i = 0; i < LEVELS.length; i++) if (LEVELS[i][0] == engine) return i;
        return -1;
    }

    /** True for the nine tiered normal prayers. */
    public static boolean tiered(int engine) { return row(engine) >= 0; }

    /**
     * 0, 1 or 2 for the tier {@code prayerLevel} reaches; -1 for an untiered prayer. Below tier one the prayer
     * cannot be switched on at all (the book refuses it), so a level below it reads as tier one.
     */
    public static int tier(int engine, int prayerLevel) {
        int r = row(engine);
        if (r < 0) return -1;
        return prayerLevel >= LEVELS[r][3] ? 2 : prayerLevel >= LEVELS[r][2] ? 1 : 0;
    }

    /** Levels (or damage percent) the prayer gives at {@code prayerLevel}; 0 for an untiered prayer. */
    public static int buff(int engine, int prayerLevel) {
        int t = tier(engine, prayerLevel);
        return t < 0 ? 0 : BUFF[t];
    }

    /** Seconds per drained point at Prayer bonus 0, or -1 for an untiered prayer. */
    public static double drainSeconds(int engine, int prayerLevel) {
        int r = row(engine);
        if (r < 0) return -1;
        return DRAIN[r][Math.max(0, tier(engine, prayerLevel))];
    }

    /** The tier's display name, or null. */
    public static String name(int engine, int prayerLevel) {
        int r = row(engine), t = tier(engine, prayerLevel);
        return r < 0 || t < 0 ? null : NAMES[r][t];
    }

    /** Tier levels for a test: {tier one, tier two, tier three}, or null. */
    public static int[] levels(int engine) {
        int r = row(engine);
        return r < 0 ? null : new int[]{LEVELS[r][1], LEVELS[r][2], LEVELS[r][3]};
    }
}
