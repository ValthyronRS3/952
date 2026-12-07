package com.rs.game.player.client;

import com.rs.game.ForceMovement;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.HashMap;
import java.util.Map;

/**
 * SKILLS15 agility pass (4 Oct 2026): per-obstacle data the current RS3 wiki publishes and the earlier passes approximated or
 * missed. Rows live in {@code resources/native950/agility-skills15-950.tsv}; every row carries its evidence column.
 * <ul>
 * <li><b>Published success charts.</b> Obstacle pages carry DropLog/Jagex success charts ("Success chance",
 *     {@code {{DropLogProject|success=yes|jagex=yes}}}) for the Barbarian Outpost ropeswing/log/ledge, the Wilderness
 *     ridge/ropeswing/log/stones, the Burthorpe log beam and low wall, the advanced Gnome signpost, the advanced Barbarian
 *     balance beam, the six Ape Atoll obstacles and every Agility Pyramid obstacle (with the desert amulet 2 variant). They
 *     replace the linear "75% at the requirement" ramp the previous passes used (APPROX) for those obstacles.</li>
 * <li><b>Gates.</b> Quests that became native since the earlier passes: The Grand Tree (Tree shortcut, Shortcuts: "The Grand
 *     Tree quest is required."), Ghosts Ahoy (Port Phasmatys low wall: "Requires completion of the Ghosts Ahoy quest."),
 *     Creature of Fenkenstrain (Werewolf trapdoor: the ring of charos is required whether or not the quest is done; "Wearing
 *     ring of charos would let the players open the trap door"). Ape Atoll: "Familiars and pets cannot be used on this course."</li>
 * <li><b>Failure consequences</b> (falls into the Barbarian/Wilderness pits, the Wilderness stones failing only on the third
 *     stone), the transcript chat messages, and the Dojo Mojo lap roll ("Agility differs slightly in that the chance is
 *     generated upon completing a course lap").</li>
 * </ul>
 */
public final class Native950AgilitySkills15 {
    private Native950AgilitySkills15() { }

    /** New course ids (lap-counter slots 22/23 were spare; Native950AgilityProgress.SLOTS = 24). */
    public static final int PENGUIN = 22, SKULLBALL = 23;
    /** Quest catalogue keys (enum 2252; Native950QuestModuleTable rows): The Grand Tree 56, Ghosts Ahoy 53, Creature of Fenkenstrain 26. */
    static final int THE_GRAND_TREE = 56, GHOSTS_AHOY = 53, CREATURE_OF_FENKENSTRAIN = 26;
    /** dumps/items.txt: 27094 "Desert amulet 2", 27095 "Desert amulet 3", 27096 "Desert amulet 4". */
    static final int[] DESERT_AMULET_2_PLUS = { 27094, 27095, 27096 };
    /** dumps/items.txt: 4202 "Ring of charos", 6465 "Ring of charos (a)", 15016 "Ring of charos (a)(i)". */
    static final int[] RINGS_OF_CHAROS = { 4202, 6465, 15016 };
    /** Key of the Agility Pyramid stone-block floor trigger row (no scenery object). */
    static final int STONE_BLOCK = -10;

    private static final Map<Long, int[]> CHARTS = new HashMap<>(), AMULETS = new HashMap<>(), LANDS = new HashMap<>();
    private static final Map<String, String> MESSAGES = new HashMap<>();
    private static final Map<Integer, Integer> PET_TICKS = new HashMap<>();
    static {
        for (String[] r : Native950AgilityAssets.rows("agility-skills15-950.tsv")) {
            switch (r[0]) {
                case "CHART": CHARTS.put(key(i(r[1]), i(r[2])), new int[] { i(r[3]), i(r[4]) }); break;
                case "AMULET": AMULETS.put(key(i(r[1]), i(r[2])), new int[] { i(r[3]), i(r[4]), i(r[5]), i(r[6]) }); break;
                case "MSG": MESSAGES.put(i(r[1]) + ":" + i(r[2]) + ":" + r[3], r[4]); break;
                case "LAND": LANDS.put(key(i(r[1]), i(r[2])), new int[] { i(r[3]), i(r[4]), i(r[5]) }); break;
                case "PET": PET_TICKS.put(i(r[1]), i(r[2])); break;
                default: throw new IllegalStateException("Unknown agility-skills15 row kind " + r[0]);
            }
        }
    }
    private static int i(String s) { return Integer.parseInt(s.trim()); }
    static long key(int course, int id) { return ((long) course << 32) ^ (id & 0xffffffffL); }

    // ---- success charts ----------------------------------------------------------------------------------------------

    /** Module:Skilling success chart, clamped to 0..1 ("Strictly constrain probabilities to be between 0 and 1"). */
    static double chart(int level, int low, int high) {
        return Math.max(0, Math.min(1, Native950AgilityFailure.chartSuccess(level, low, high)));
    }

    static boolean wearingDesertAmulet(Player p) {
        Item neck = p == null || p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_AMULET);
        if (neck == null) return false;
        for (int id : DESERT_AMULET_2_PLUS) if (neck.getId() == id) return true;
        return false;
    }

    /** The published success chance of this obstacle at the player's current Agility level, or NaN when none is published. */
    static double success(Player p, int course, int id) {
        int level = p.getSkills().getLevel(Skills.AGILITY);
        int[] amulet = AMULETS.get(key(course, id));
        if (amulet != null && wearingDesertAmulet(p)) {
            // Module:Skilling success chart bonus_interp: base + bonus - base * bonus.
            double base = chart(level, amulet[0], amulet[1]), bonus = chart(level, amulet[2], amulet[3]);
            return base + bonus - base * bonus;
        }
        int[] c = CHARTS.get(key(course, id));
        return c == null ? Double.NaN : chart(level, c[0], c[1]);
    }
    static double success(Player p, Native950AgilityCourses.Obstacle row) { return row == null ? Double.NaN : success(p, row.course, row.id); }
    static boolean hasChart(int course, int id) { return CHARTS.containsKey(key(course, id)); }

    /**
     * The hop at which a multi-hop obstacle rolls its failure instead of at the start: Wilderness Agility Course stepping
     * stones "The players can only fail on the third stone". 0 = roll at the start as before.
     */
    static int failHop(Native950AgilityCourses.Obstacle row) {
        return row != null && row.course == Native950AgilityCourses.WILDERNESS && row.id == 64699 ? 3 : 0;
    }

    // ---- failure preventers ------------------------------------------------------------------------------------------

    /**
     * Toadflax incense sticks (Agility #Preventing failure: "Toadflax incense sticks have a 12.5% per potency (up to 50% at maximum
     * potency) chance to prevent failure"). The roll is Firemaking's (Native950FiremakingIncense.agilityFailureSaved, announced in
     * temp/skills15/status/firemaking.md, landing on b/firemaking): called directly since the two branches merged (SKILLS15 coordinator).
     */
    /** Test seam: replaces the Firemaking roll when set. */
    static java.util.function.Predicate<Player> incenseHook;
    /** SKILLS15 coordinator: a direct call since b/firemaking and b/agility merged (the branch looked the method up by name). */
    static synchronized boolean incenseSaves(Player p) {
        if (incenseHook != null) return p != null && incenseHook.test(p);
        return p != null && Native950FiremakingIncense.agilityFailureSaved(p);
    }

    /** A failure the course engines rolled is cancelled by a failure preventer (incense; the cape is checked by the callers). */
    static boolean saved(Player p) { return incenseSaves(p); }

    // ---- messages, landings, gates ------------------------------------------------------------------------------------

    /** Transcript text for an obstacle phase (start, success, fail, level), or null. */
    static String message(Native950AgilityCourses.Obstacle row, String phase) {
        return row == null ? null : MESSAGES.get(row.course + ":" + row.id + ":" + phase);
    }
    static void send(Player p, Native950AgilityCourses.Obstacle row, String phase) {
        String text = message(row, phase);
        if (text != null) p.sendMessage(text);
    }

    /** Where a failed obstacle drops the player (pit / ground), or null to stay on the entry tile. */
    static WorldTile landing(Native950AgilityCourses.Obstacle row) {
        int[] t = row == null ? null : LANDS.get(key(row.course, row.id));
        return t == null ? null : new WorldTile(t[0], t[1], t[2]);
    }

    /**
     * The ordered-lap stage to keep after a fall: Barbarian Outpost balancing ledge "it is necessary to redo the obstacle net
     * to reattempt the balancing ledge", so the lap goes back to "log balance done"; every other fall keeps the lap position.
     */
    static int stageAfterFall(Native950AgilityCourses.Obstacle row, int current) {
        if (row.course == Native950AgilityCourses.BARBARIAN && row.id == 2302) return Math.min(current, row.stage - 2);
        return current;
    }

    static boolean questDone(Player p, int key) {
        return !Native950QuestRegistry.implemented(key) || Native950QuestRegistry.status(p, key) == 2;
    }

    static boolean wearingCharos(Player p) { return Native950AgilitySkills11.wearing(p, RINGS_OF_CHAROS); }

    /** Bar Crawl (miniquest) catalogue key (Native950QuestModuleTable 279 = Native950QBarCrawl.KEY) and the Barbarian Outpost entrance pipe. */
    static final int BAR_CRAWL = 279, BARBARIAN_PIPE = 20210;

    /** A refusal for a SKILLS15 rule, or null. Called first from Native950AgilitySkills11.refusal. */
    static String refusal(Player p, Native950AgilityCourses.Obstacle row) {
        if (p == null || row == null) return null;
        if (row.course == Native950AgilityCourses.BARBARIAN && row.id == BARBARIAN_PIPE && row.level >= 35 && !questDone(p, BAR_CRAWL)) {
            // Barbarian Outpost Agility Course: "Access to the course requires the completion of the Bar Crawl (miniquest) and 35
            // Agility (boostable) to squeeze through the obstacle pipe". The outpost gate is Native950QBarCrawl's (guards); the
            // inward pipe row (35) is the course's own gate. APPROX (wiki silent): local refusal text.
            return "You need to have completed the Bar Crawl miniquest to use the Barbarian Outpost Agility Course.";
        }
        if (row.course == Native950AgilityCourses.SHORTCUT) {
            if ((row.id == 68953 || row.id == 68954) && !questDone(p, THE_GRAND_TREE))
                return "You need to have completed The Grand Tree to use this shortcut."; // local text (Shortcuts: "The Grand Tree quest is required.")
            if (row.id == 91472 && !questDone(p, GHOSTS_AHOY))
                return "You need to have completed Ghosts Ahoy to use this shortcut."; // local text (Shortcuts: "Requires completion of the Ghosts Ahoy quest.")
        }
        if (row.course == Native950AgilityCourses.WEREWOLF && row.id == Native950AgilitySkills11.TRAPDOOR) {
            // Werewolf Agility Course: "To access the Agility course, the player has to wear a ring of charos to be allowed to
            // climb-down the trapdoor"; the ring is the Creature of Fenkenstrain reward (quest gate enforced while native).
            if (!wearingCharos(p) || !questDone(p, CREATURE_OF_FENKENSTRAIN))
                return "The werewolf guarding the trapdoor will not let you pass without a ring of charos."; // local text
        }
        if (row.course == Native950AgilityCourses.APE_ATOLL && row.stage >= 0 && (p.getFamiliar() != null || p.getPet() != null))
            return "You can't take a follower onto this course."; // local text (Ape Atoll Agility Course: "Familiars and pets cannot be used on this course.")
        return null;
    }

    /** The wiki's own "below level" text for an obstacle, or null to use the generic Agility refusal. */
    static String levelRefusal(Native950AgilityCourses.Obstacle row) { return message(row, "level"); }

    // ---- laps and the skilling pet ----------------------------------------------------------------------------------

    /** Estimated lap ticks T for the Dojo Mojo roll of a course (APPROX rows in the TSV), or 0 when the course rolls elsewhere. */
    static int petTicks(int course) { Integer t = PET_TICKS.get(course); return t == null ? 0 : t; }

    /** Called from Native950AgilityProgress.recordLap for every completed lap (and per Brimhaven ticket). */
    static void lapCompleted(Player p, int course) {
        int t = petTicks(course);
        if (t > 0 && p != null) Native950SkillingPets.agilityLap(p, t);
    }

    /**
     * The lap-completion chat text. Burthorpe Agility Course (Transcript:Burthorpe Agility Course #Completing the course):
     * "You have completed one lap of the course." on the first lap ever and "You have completed [2/3] laps of the course." on the
     * second and third; the transcript lists nothing after that. Other courses keep the caller's text (no transcript).
     */
    static String lapMessage(Player p, int course, String fallback) {
        if (course != Native950AgilityCourses.BURTHORPE) return fallback;
        int laps = Native950AgilityProgress.laps(p, course);
        if (laps == 1) return "You have completed one lap of the course.";
        if (laps == 2 || laps == 3) return "You have completed " + laps + " laps of the course.";
        return null;
    }

    // ---- force movement presentation ----------------------------------------------------------------------------------

    /**
     * Obstacles the 950 client shows as an exact move (force movement) instead of a teleport after the sequence: rope swings
     * (751), jumps (2586), wall climb-overs (4853), monkey bars (16069) and rock/cliffside climbs (3378) on one plane within 8 tiles. The sequences and
     * their frame sounds are CACHE-PROVEN (SkillFx probe); the pairing with an exact move is the 910 handlers'
     * (BarbarianOutpostAgility/WildernessCourseAgility/BurthopeAgility/ApeAtollAgility: setNextForceMovement) - INFERRED.
     */
    static boolean forced(Native950AgilityCourses.Obstacle row) {
        // Hefin Agility Course: the five scenery obstacles are long authored sequences (24587, 25011, 25014, 25015, 25016,
        // 2.4-4.5 s, all with frame sounds) during which the player travels 12-29 tiles; shown as one exact move over the
        // row's duration instead of a pop at the end (INFERRED path: straight line).
        if (row != null && row.course == Native950AgilityCourses.HEFIN && row.id > 0 && row.movement == Native950AgilityCourses.CLIMB) return true;
        if (row == null || row.movement != Native950AgilityCourses.CLIMB || row.entry.getPlane() != row.end.getPlane()) return false;
        if (row.animation != 751 && row.animation != 2586 && row.animation != 4853 && row.animation != 16069 && row.animation != 3378) return false;
        int dx = Math.abs(row.end.getX() - row.entry.getX()), dy = Math.abs(row.end.getY() - row.entry.getY());
        return dx + dy > 0 && Math.max(dx, dy) <= 8;
    }

    /** The rope swing waits one tick on the rope before swinging (910: new ForceMovement(player, 1, toTile, 3, dir)). */
    static int forceDelay(Native950AgilityCourses.Obstacle row) { return row.animation == 751 ? 1 : 0; }

    /** Arrival tick of the exact move: the row's duration, never earlier than the start delay + 1. */
    static int forceArrival(Native950AgilityCourses.Obstacle row) { return Math.max(forceDelay(row) + 1, row.duration); }

    /**
     * Rope loc animation 497 played on the rope itself while the player swings (910: World.sendObjectAnimation(player,
     * object, new Animation(497)) for the Barbarian, Wilderness, Burthorpe and Ape Atoll ropes). INFERRED; sequence 497 exists
     * in index 20 (35 frames). Only the rope scenery ("Swing-on"/"Swing" options), not monkey bars.
     */
    static int locAnimation(Native950AgilityCourses.Obstacle row) {
        if (row == null || row.animation != 751) return -1;
        return "Swing-on".equalsIgnoreCase(row.option) || "Swing".equalsIgnoreCase(row.option) ? 497 : -1;
    }

    /** Compass constant of a move for ForceMovement (the native adapter converts it to the 14-bit angle). */
    static int direction(WorldTile from, WorldTile to) {
        int dx = Integer.signum(to.getX() - from.getX()), dy = Integer.signum(to.getY() - from.getY());
        if (Math.abs(to.getX() - from.getX()) >= Math.abs(to.getY() - from.getY()) * 2) dy = 0;
        else if (Math.abs(to.getY() - from.getY()) >= Math.abs(to.getX() - from.getX()) * 2) dx = 0;
        if (dx == 0) return dy >= 0 ? ForceMovement.NORTH : ForceMovement.SOUTH;
        if (dy == 0) return dx > 0 ? ForceMovement.EAST : ForceMovement.WEST;
        return dx > 0 ? dy > 0 ? ForceMovement.NORTH_EAST : ForceMovement.SOUTH_EAST : dy > 0 ? ForceMovement.NORTH_WEST : ForceMovement.SOUTH_WEST;
    }

    /** One exact move from {@code from} (reached after {@code delay} ticks) to {@code to} (after {@code arrive} ticks). */
    static ForceMovement exactMove(WorldTile from, int delay, WorldTile to, int arrive) {
        int dir = direction(from, to);
        return delay > 0 ? new ForceMovement(new WorldTile(from), delay, new WorldTile(to), arrive, dir)
                : new ForceMovement(new WorldTile(to), arrive, dir);
    }
}
