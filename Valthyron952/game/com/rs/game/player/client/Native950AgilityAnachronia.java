package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * Section and island-lap bookkeeping for the Anachronia Agility Course.
 *
 * <p>Anachronia Agility Course (RS3 wiki): the course is 52 obstacles in seven sections. Every
 * obstacle pays 22 experience. "Finishing a section (in any direction) gives additional experience
 * depending on the section (168 on the level 30 sections, 518 on the level 50 sections, 1,124 on the
 * level 70 sections, and 1,500 on the level 85 section)" and "Completing the entire lap of the seven
 * sections around the island will yield an additional 21,736 experience for a total of 28,000
 * experience for the entire lap". "Accidentally repeating an obstacle will not reset the progress",
 * so progress is a set of traversed obstacles rather than an ordered stage counter.</p>
 *
 * <p>Sections are indexed 0..6 in island (object id) order: G, F, E, D, C, B, A. Both the per-section
 * obstacle set and the set of finished sections are transient, exactly like the ordered lap state of
 * every other course; only the completed-lap counter is saved.</p>
 */
public final class Native950AgilityAnachronia {
    private Native950AgilityAnachronia() { }

    /** Obstacles per section, in island order G, F, E, D, C, B, A (ids 113687..113738). */
    static final int[] SIZE = { 8, 6, 8, 8, 8, 8, 6 };
    /** Agility level each section requires. */
    static final int[] LEVEL = { 30, 50, 70, 85, 70, 50, 30 };
    /** Experience for finishing a section in either direction. */
    static final double[] BONUS = { 168, 518, 1124, 1500, 1124, 518, 168 };
    /** Experience for an island lap of all seven sections. */
    public static final double ISLAND_BONUS = 21736;
    static final String[] NAME = { "G", "F", "E", "D", "C", "B", "A" };
    public static final int SECTIONS = 7, OBSTACLES = 52;
    /** The shared success chart of every obstacle (Anachronia Agility Course "Success chance"). */
    public static final int SUCCESS_LOW = 200, SUCCESS_HIGH = 240, SUCCESS_REQUIREMENT = 30;
    /** Guaranteed codex pages for a full island lap. */
    public static final int CODEX_PAGE = 47925, CODEX_PAGES_PER_LAP = 10;

    private static final Object STATE_KEY = new Object();

    /** Section that owns an island-lap obstacle index, or -1 when the index is out of range. */
    public static int section(int obstacle) {
        if (obstacle < 0 || obstacle >= OBSTACLES) return -1;
        int first = 0;
        for (int section = 0; section < SECTIONS; section++) {
            if (obstacle < first + SIZE[section]) return section;
            first += SIZE[section];
        }
        return -1;
    }

    /** First island-lap obstacle index of a section. */
    public static int firstObstacle(int section) {
        int first = 0;
        for (int index = 0; index < section; index++) first += SIZE[index];
        return first;
    }

    public static int level(int section) { return section < 0 || section >= SECTIONS ? 99 : LEVEL[section]; }
    public static double bonus(int section) { return section < 0 || section >= SECTIONS ? 0 : BONUS[section]; }
    /** SKILLS15 agility: the section bonus actually paid by the last traverse (collector's insignia applied), else the base bonus. */
    static final Object SECTION_REWARD = new Object();
    static double sectionReward(Player player, int section) { Object v = player.getTemporaryAttributtes().remove(SECTION_REWARD); return v instanceof Double ? (Double) v : bonus(section); }

    /** state[0..6] = obstacle bits of each unfinished section, state[7] = finished-section bits. */
    private static int[] state(Player player) {
        if (player == null) throw new IllegalArgumentException("Player required");
        Object prior = player.getTemporaryAttributtes().get(STATE_KEY);
        if (prior instanceof int[] && ((int[]) prior).length == SECTIONS + 1) return (int[]) prior;
        int[] created = new int[SECTIONS + 1];
        Object raced = player.getTemporaryAttributtes().putIfAbsent(STATE_KEY, created);
        return raced instanceof int[] && ((int[]) raced).length == SECTIONS + 1 ? (int[]) raced : created;
    }

    /** Obstacles of this section traversed since it was last finished (bit 0 = the section's first). */
    public static int sectionProgress(Player player, int section) {
        return section < 0 || section >= SECTIONS ? 0 : state(player)[section];
    }

    /** Sections finished since the last island lap. */
    public static int lapProgress(Player player) { return state(player)[SECTIONS]; }

    public static void reset(Player player) { Native950AchievementAgility.resetIsland(player); int[] bits = state(player); for (int i = 0; i < bits.length; i++) bits[i] = 0; }

    /**
     * Records one traversed obstacle and returns the bonus experience it earned on top of the
     * obstacle's own 22: a section bonus when it completed the section and the island bonus on top of
     * that when it completed the seventh section.
     */
    public static double traverse(Player player, int obstacle) {
        Native950AgilityCodices.deliverPending(player);
        int section = section(obstacle);
        if (section < 0) return 0;
        int[] bits = state(player);
        int complete = (1 << SIZE[section]) - 1;
        bits[section] |= 1 << (obstacle - firstObstacle(section));
        if (bits[section] != complete) return 0;
        bits[section] = 0;
        bits[SECTIONS] |= 1 << section;
        double reward = Native950AgilitySkills11P2.lapBonus(player, BONUS[section]); // SKILLS15 agility: Anachronia patch 21 Oct 2019 "The collector's insignia now works with Anachronia agility training, with XP bonuses triggered at the end of each of the seven segments."
        player.getTemporaryAttributtes().put(SECTION_REWARD, reward); // SKILLS15 agility: the boosted section drop for Native950AgilityBoosts.course
        Native950SkillingPets.anachroniaSection(player);
        player.sendMessage("You complete section " + NAME[section] + " of the Anachronia Agility Course.");
        Native950LeaguesGlobal.anachroniaSection(player, section);
        if (bits[SECTIONS] != (1 << SECTIONS) - 1) return reward;
        if (!Native950AgilityCodices.completedLap(player)) return reward;
        bits[SECTIONS] = 0;
        reward += Native950AgilitySkills11P2.lapBonus(player,ISLAND_BONUS);
        player.addLapsRan();
        Native950AgilityProgress.recordLap(player, Native950AgilityCourses.ANACHRONIA);
        player.sendMessage("You have completed a full lap of the Anachronia Agility Course.");
        return reward;
    }
}
