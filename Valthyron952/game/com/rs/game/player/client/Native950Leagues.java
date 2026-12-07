package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Leagues II: Equilibrium, played as its own world.
 *
 * <p>World 2 (31.214.141.202) is this league. Its characters are stored apart from world 1, and the league stays switched
 * off on world 1. The 950 client already contains the league: varp 12314 = 2 selects
 * "Leagues II: Equilibrium" (dbtable 326, row 19883) and opens its interfaces, and varp 13521 is that league's points.
 *
 * <p>What this implements, from the cache and the RS3 wiki "Equilibrium League": the tutorial task (10 points, awarded
 * when the first relic is actually claimed), the 209 tasks that name a skill beside an action. Reaching that skill
 * does not complete them. The action has to set the completion bit, and the points are paid from that bit.
 * a 5x base experience rate with the relic tier rate (5, then 8, 12 and 16) multiplied on top,
 * run energy no longer draining once
 * that first tier is open, and a permanent relic choice per tier. A blessing choice is recorded from the Blessings
 * page once that tier's blessing tasks are done. The blessing's combat numbers are not applied in a fight.
 * Relic effects beyond the tier's experience rate are not implemented: the tasks that need
 * a specific action stay open until that action exists. The Regions tab is the cache's map.
 * Misthalin and Havenhythe start unlocked. Further regions are chosen there. A locked
 * region refuses the step or teleport into it. A rock closes every tile a step can cross,
 * and the Port Sarim stone wall stays closed, until both sides are unlocked.
 *
 * <p>The ribbon button "View Leagues" opens the cache's task, relic, blessing and reward pages in the large
 * central window. The tracker's icon strip opens those same pages, and the hiscores icon opens the league
 * hiscores in the browser. Tasks whose achievement the server already completes have their league varbit set from that
 * achievement. The Activity Tracker shows up to five incomplete tasks for the area the player is standing in.
 * Tutorial Island is not run on this world.
 */
public final class Native950Leagues {
    /** {@code -Dvalthyron952.leagues=equilibrium}, set only on the world 2 process. */
    static final String PROPERTY = "valthyron952.leagues";
    static final int LEAGUE_VARP = 12314, EQUILIBRIUM = 2, POINTS_VARP = 13521;
    /** "Progress through the Leagues tutorial to unlock your first relic." Set once that relic is claimed. */
    static final int TUTORIAL_VARBIT = 58537, TUTORIAL_POINTS = 10;
    /** "Harvest a memory from a pale wisp" and the 10-memory follow-up. 59668 is 4 bits wide (0-15). */
    private static final int PALE_MEMORY = 58721, PALE_TEN = 58722, PALE_COUNT = 59668;
    /** varp 12324 bits 8-23: how many league tasks the client shows as complete. */
    private static final int COMPLETED_VARBIT = 58389;
    /** Character file field. Varp values are rebuilt on every login, so the relic choice has to live here. */
    private static final int SAVE_TAG = 321;
    private static final int REJUVENATED = 61617;
    private static final int REJUVENATED_BONUS_TAG = 322;
    private static final Object RIBBON_KEY = new Object();
    /**
     * Script 20136 tests one bit of this varp per locality id. Script 20133 requires every locality
     * of a region to be set before that region draws as unlocked. The cache declares it 64-bit (type
     * 110): it is sent with VARP_LONG, because the client closes when a script reads it as a long
     * after an int VARP_LARGE.
     */
    private static final int REGION_VARP = 12327;
    /** Script 20137. Script 8284 draws the Regions tab when this bit is 0. */
    private static final int REGIONS_TAB = 58370;
    /** varp 12324 bits 0-7. How many regions have been chosen beyond the two starters. */
    private static final int REGIONS_CHOSEN = 58388;
    /** League column 25: Misthalin (8) and Havenhythe (5). */
    private static final int STARTER_REGIONS = (1 << 5) | (1 << 8);
    /** Enum 9287. A new region slot opens at each of these completed-task counts. */
    // Temporary low thresholds for testing. Retail / previous: {50, 150, 275, 400}.
    private static final int[] REGION_SLOT = {5, 15, 30, 50};
    private static final Object REGION_KEY = new Object();
    /** Set once, when Karamja's unlock reward is given. Dropping or selling those items does not clear it. */
    private static final Object KARAMJA_REWARD = new Object();
    /** Locality ids from each region's enum. Index is the region id script 20196 stores. */
    private static final int[][] REGION_BITS = {
            {}, {33}, {3, 8, 22, 30, 26, 32, 38}, {11, 25, 40}, {7, 17, 24}, {36},
            {4, 5, 15, 16, 28, 29, 31, 20, 39}, {6}, {1, 2, 21, 27, 35, 34, 18, 19},
            {9, 37}, {13, 23}, {14, 12}};
    private static final String[] REGION_NAME = {
            "", "Anachronia", "Asgarnia", "Kharidian Desert", "Fremennik Province", "Havenhythe",
            "Kandarin", "Karamja", "Misthalin", "Morytania", "Tirannwn", "Wilderness"};

    // Temporary low thresholds for testing. Retail / previous: {10, 750, 1750, 3500, 6000, 12000, 20000}.
    private static final int[] TIER_POINTS = {10, 500, 1000, 1500, 2000, 2500, 3000};
    /** Primary varbit of each option, in tier order. Setting it is what the client treats as "this relic is chosen". */
    private static final int[][] RELICS = {
            {61522, 61526, 61583}, {61532, 58429, 61558}, {58466, 58467, 58468},
            {61618, 61584, 61593}, {58373, 58462, 61602}, {61609, 61617}, {61621, 61622, 58509}};
    /**
     * Leagues II relic rows of dbtable 329, in {@link #RELICS} order. Column 10 lists each effect as
     * (varbit, value, toggleable, text). Script 20144 shows a relic as chosen when its first toggleable
     * effect is on, or when every effect has reached its value, so the whole column is written.
     */
    private static final int[][] RELIC_ROWS = {
            {19560, 19562, 19561}, {19563, 19564, 19565}, {19566, 19567, 19568},
            {19571, 19569, 19570}, {19572, 19573, 19574}, {19575, 19576}, {19577, 19578, 19579}};
    private static final int RELIC_EFFECTS = 10;
    private static final String[][] RELIC_NAMES = {
            {"Endless Harvest", "Golden Touch", "Survivalist"},
            {"Animal Wrangler", "Superheated", "Divine Druid"},
            {"Nature's Network", "Assassin's Insight", "Voidwalker"},
            {"Crystal Grace", "Transmutation", "Antiquarian"},
            {"Clue Connoisseur", "Production Master", "Devout"},
            {"Perkfection", "Rejuvenated"},
            {"Infernal Fire", "Naragi Edict", "Icyenic Faith"}};
    static final int RELIC_TIERS = 7, BLESSING_TIERS = 8;
    /** varp 12324 bits 24-31. Script 20945 reads this as blessing tasks completed. */
    private static final int BLESSING_TASKS = 61497;
    /** Script 15321 prints the achievement description, which is where a league task's text lives. */
    private static final int TASK_TEXT = 20806;
    /** varp 12351: the locality the league panel lists. Its ids are the task list's locality ids. */
    private static final int TASK_AREA = 12351;
    /** The tracker window's content slot. Normally interface 1855; on this world the league panel 1361. */
    private static final int HUD = 1477, HUD_SLOT = 388, PANEL = 1361, TRACKER = 1855;
    private static final Object LOCALITY_KEY = new Object();
    /** Nearest lodestone within 120 tiles, mapped onto the task list's locality ids. */
    private static final int AREA_REACH = 120 * 120;
    private static final int[] AREAS = {
            3233, 3221, 0, 1, 3105, 3298, 0, 21, 3214, 3376, 0, 2, 3067, 3505, 0, 27,
            2967, 3403, 0, 3, 3011, 3215, 0, 22, 2899, 3544, 0, 8, 2878, 3442, 0, 30,
            2689, 3482, 0, 4, 2811, 3449, 0, 4, 2634, 3348, 0, 5, 2529, 3094, 0, 28,
            2532, 2871, 0, 15, 2366, 3479, 0, 20, 2761, 3147, 0, 6, 3297, 3184, 0, 11,
            3214, 2954, 0, 11, 3216, 2716, 0, 25, 3517, 3515, 0, 9, 2712, 3677, 0, 7,
            2088, 3911, 0, 24, 2254, 3149, 0, 13, 2208, 3360, 0, 13, 3143, 3635, 0, 14,
            3298, 3525, 0, 34, 5431, 2338, 0, 33, 1084, 1768, 1, 35, 3461, 1519, 0, 36};
    // Temporary low thresholds for testing. Retail / previous: {1, 3, 5, 9, 12, 16, 20, 26}.
    private static final int[] BLESSING_NEED = {1, 2, 3, 4, 5, 6, 7, 8};
    private static final String[][] BLESSING_NAMES = {
            {"Adrenaline Junkie", "Big Boned", "Teragard's Aegis"},
            {"Abyssal Cinders", "Barkscales", "Striking Light"},
            {"Avernic Rampage", "Eternal Sustenance", "Steadfast Will"},
            {"Demon's Mark", "Splash Zone", "Sacred Fervor"},
            {"Havoc Born", "True Equilibrium", "Higher Power"},
            {"Unholy Critual", "Tearing Thorns", "Lord of Light"},
            {"Perfidious", "Envenomed", "Tempered Heart"},
            {"Chaotic Insight", "Power Archive", "Genesis Essence"}};
    /** Effect varbits for the chosen blessing, in pairs. These mark the choice. Combat does not read them yet. */
    private static final int[][][] BLESSING_EFFECT = {
            {{61637, 500, 61638, 150}, {61652, 1, 61653, 1}, {61646, 1, 61647, 1}},
            {{61639, 15, 61642, 5}, {61643, 10, 61640, 5}, {61644, 1, 61645, 1, 61672, 15}},
            {{61655, 50}, {61641, 1, 61670, 1}, {61648, 1}},
            {{61669, 1}, {61674, 30, 61675, 5}, {58477, 30, 58489, 30, 58500, 30, 58504, 30}},
            {{61656, 20, 61657, 250, 61658, 25}, {61676, 1}, {61649, 1}},
            {{61660, 150, 61661, 500, 61654, 1, 61662, 500}, {61659, 1, 61663, 1, 61664, 1}, {61650, 1, 61651, 1, 61677, 1}},
            {{61673, 1}, {61665, 1, 61666, 1}, {61671, 60}},
            {{61667, 2}, {61668, 1}, {61684, 1}}};

    private static final class LevelTask {
        final int varbit, points;
        final int[] skill, level;
        LevelTask(int varbit, int points, int[] skill, int[] level) {
            this.varbit = varbit; this.points = points; this.skill = skill; this.level = level;
        }
    }

    private static volatile List<LevelTask> tasks;
    private static volatile List<Goal> goalRows;
    private static volatile List<AchievementTask> achievementTasks;
    private static volatile List<AreaTask> areaRows;
    private static volatile Map<Integer, Integer> achievementVarbits;
    /** Points a completed task shows on the banner, keyed by achievement id. */
    private static final Map<Integer, Integer> TASK_POINTS = new HashMap<Integer, Integer>();

    /** achievement, completion varbit, points, rule. {@code bit} rows are completed by their action. */
    private static final String[] GOAL_ROWS = {
            "4206\t58664\t10\tfirst",
            "4207\t58665\t10\tany:5",
            "4208\t58666\t10\tany:10",
            "4209\t58667\t10\tany:20",
            "4210\t58668\t30\tany:50",
            "4220\t58678\t10\ttotal:50",
            "4221\t58679\t10\ttotal:100",
            "4222\t58680\t30\ttotal:500",
            "4223\t58681\t80\ttotal:1000",
            "4242\t58701\t0\tbit",
            "4251\t58710\t0\tbit",
            "4282\t58743\t0\tbit",
            "4697\t58640\t0\tbit",
            "4612\t59113\t0\tbit",
            "4388\t59405\t0\tbit"};

    private Native950Leagues() { }

    public static boolean enabled() { return "equilibrium".equals(System.getProperty(PROPERTY)); }

    /** Before the interface bootstrap, so the client's league hooks read the league id on load. */
    public static void prepare(Player player) {
        if (!enabled() || player == null) return;
        restore(player);
        Native950LeaguesGlobal.levels(player);
        Native950LeaguesMisthalin.prepare(player); // Dig Site + Temple at Senntisten (Misthalin starter auto-completes)
        Native950ArchaeologyUi.varp(player, LEAGUE_VARP, EQUILIBRIUM);
        // Script 189 runs on a management-tab click. It treats this varp as a database row and
        // returns immediately when the value is -1. The client's default 0 is row 0, which has
        // none of the columns that script reads, and that is what kills the client on Regions.
        Native950ArchaeologyUi.varp(player, 8745, -1);
        refresh(player);
        Native950LeagueRelics.supply(player);
        // Script 21047 runs when interface 1409 loads if this selection is not already 0, then reads
        // database row -1 and closes the client. The whole parent varp has to be published; a small
        // varbit packet does not replace a value the client already holds.
        Native950ArchaeologyUi.varbit(player, 58391, 0);
        // The client can overwrite 8745 while it finishes logging in. Resend that one varp, not the
        // whole league set: sending every task varp again is what stalled the login and the window.
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                if (!enabled() || player == null || !player.isActive() || player.hasFinished()) return;
                io.netty.channel.Channel channel = player.getRealChannel();
                if (channel == null || !channel.isActive()) return;
                channel.write(com.rs.network.protocol.modern950.Native950Packets.varp(8745, -1));
                channel.write(com.rs.network.protocol.modern950.Native950Packets.varp(LEAGUE_VARP, EQUILIBRIUM));
                // That varp transmit runs the ribbon script again, which paints the red gem. Repaint after it.
                ribbonLater(player);
            }
        }, 2);
    }

    /**
     * The ribbon's resting gem is interface 1431 component 11. Script 20124 always returns the
     * Leagues I sprite 36301, and the mouse-leave hook stores that sprite, so a one-shot graphic
     * goes red again on the next hover. Script 20446 clears those hooks, then 1093 paints the
     * Leagues II resting sprite 36304. This waits a tick so it runs after the varp hook that
     * rebuilt the red gem.
     */
    static void ribbonLater(Player player) {
        if (!enabled() || player == null) return;
        if (player.getTemporaryAttributtes().put(RIBBON_KEY, Boolean.TRUE) != null) return;
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                player.getTemporaryAttributtes().remove(RIBBON_KEY);
                if (!enabled() || !player.isActive() || player.hasFinished()) return;
                io.netty.channel.Channel channel = player.getRealChannel();
                if (channel == null || !channel.isActive()) return;
                int component = (1431 << 16) | 11;
                channel.write(com.rs.network.protocol.modern950.Native950Packets.runClientScript(20446, component));
                channel.write(com.rs.network.protocol.modern950.Native950Packets.runClientScript(1093, component, 36304));
            }
        }, 1);
    }

    /**
     * Sends every league varp to the client again. The login copy can land before the client has finished
     * its own var setup, so the window sends them once more when it opens.
     */
    static void republish(Player player) {
        if (!enabled() || player == null) return;
        Native950ArchaeologyUi.forgetSent(player);
        Native950ArchaeologyUi.varp(player, LEAGUE_VARP, EQUILIBRIUM);
        Native950ArchaeologyUi.varp(player, 8745, -1);
        refresh(player);
        Native950LeagueRelics.supply(player);
    }

    /** After experience is committed. Skill goals complete here, and the points varp follows. */
    public static void onExperience(Player player) { if (enabled()) refresh(player); }

 /**
     * League world account rate. World 1 keeps {@code Settings.GLOBAL_XP_RATE}.
     * The relic tier rate multiplies this.
     */
    public static final int BASE_XP = 5;

    /**
     * Wiki tier passives, applied on top of {@link #BASE_XP}: 5x from the tutorial, then 8 / 12 / 16
     * at the tier-2 / tier-4 / tier-6 point thresholds ({@link #TIER_POINTS}).
     */
    public static int xpMultiplier(Player player) {
        if (!enabled()) return 1;
        int points = points(player);
        if (points >= TIER_POINTS[5]) return 16;
        if (points >= TIER_POINTS[3]) return 12;
        if (points >= TIER_POINTS[1]) return 8;
        return points >= TUTORIAL_POINTS ? 5 : 1;
    }

    /** What a league award actually pays: the 5x base, then the relic tier. */
    public static int totalXpMultiplier(Player player) {
        return enabled() ? BASE_XP * xpMultiplier(player) : 1;
    }

    static int points(Player player) { return Math.max(0, player.getVarsManager().getValue(POINTS_VARP)); }

    private static void refresh(Player player) {
        completeRelics(player);
        boolean tutorial = relicChosen(player, 0);
        Native950ArchaeologyUi.varbit(player, TUTORIAL_VARBIT, tutorial ? 1 : 0);
        int points = tutorial ? TUTORIAL_POINTS : 0;
        // These rows name a skill next to an action (equip, cast, harvest, and the rest). The skill is a
        // requirement of the action. It must not set the completion bit. Points are paid once the action has.
        for (LevelTask task : tasks())
            if (player.getVarsManager().getBitValue(task.varbit) != 0) points += task.points;
        int done = player.getVarsManager().getBitValue(TUTORIAL_VARBIT) != 0 ? 1 : 0;
        for (LevelTask task : tasks()) if (player.getVarsManager().getBitValue(task.varbit) != 0) done++;
        for (Goal goal : goals()) {
            if ("bit".equals(goal.rule)) continue;
            if (met(player, goal)) {
                if (player.getVarsManager().getBitValue(goal.varbit) == 0) queue(player, goal.achievement);
                Native950ArchaeologyUi.varbit(player, goal.varbit, 1);
            }
            if (player.getVarsManager().getBitValue(goal.varbit) != 0) {
                points += goal.points;
                done++;
            }
        }
        int combat = player.getSkills().getCombatLevelWithSummoning();
        if (combat >= 5 && player.getVarsManager().getBitValue(58673) == 0) {
            queue(player, 4215);
            Native950ArchaeologyUi.varbit(player, 58673, 1);
        }
        if (combat >= 10 && player.getVarsManager().getBitValue(58674) == 0) {
            queue(player, 4216);
            Native950ArchaeologyUi.varbit(player, 58674, 1);
        }
        if (combat >= 50) milestone(player, 4217, 58675);
        if (combat >= 100) milestone(player, 4218, 58676);
        int best = bestLevel(player);
        if (best >= 30) milestone(player, 4562, 59635);
        if (best >= 40) milestone(player, 4563, 59636);
        if (best >= 60) milestone(player, 4564, 59637);
        if (best >= 70) milestone(player, 4565, 59638);
        if (best >= 80) milestone(player, 4566, 59639);
        int ordinary = lowestOrdinary(player);
        if (ordinary >= 5) milestone(player, 4211, 58669);
        if (ordinary >= 10) milestone(player, 4212, 58670);
        if (ordinary >= 20) milestone(player, 4213, 58671);
        if (ordinary >= 30) milestone(player, 4569, 59642);
        if (ordinary >= 40) milestone(player, 4570, 59643);
        if (ordinary >= 50) milestone(player, 4214, 58672);
        if (ordinary >= 60) milestone(player, 4571, 59644);
        if (ordinary >= 70) milestone(player, 4572, 59645);
        if (ordinary >= 80) milestone(player, 4573, 59646);
        if (ordinary >= 90) milestone(player, 4574, 59647);
        if (ordinary >= 95) milestone(player, 4575, 59648);
        if (best >= 90) milestone(player, 4567, 59640);
        if (best >= 95) milestone(player, 4568, 59641);
        if (totalLevel(player) >= 2000) milestone(player, 4224, 58682);
        if (Native950LevelUp.maxTotalLevel(player.getSkills())) milestone(player, 4225, 58683);
        int combatCap = Native950LevelUp.combatLevel(
                com.rs.game.player.Skills.getLevelCap(com.rs.game.player.Skills.ATTACK),
                com.rs.game.player.Skills.getLevelCap(com.rs.game.player.Skills.STRENGTH),
                com.rs.game.player.Skills.getLevelCap(com.rs.game.player.Skills.RANGE),
                com.rs.game.player.Skills.getLevelCap(com.rs.game.player.Skills.MAGIC),
                com.rs.game.player.Skills.getLevelCap(com.rs.game.player.Skills.NECROMANCY),
                com.rs.game.player.Skills.getLevelCap(com.rs.game.player.Skills.DEFENCE),
                com.rs.game.player.Skills.getLevelCap(com.rs.game.player.Skills.HITPOINTS),
                com.rs.game.player.Skills.getLevelCap(com.rs.game.player.Skills.PRAYER),
                com.rs.game.player.Skills.getLevelCap(com.rs.game.player.Skills.SUMMONING));
        if (combat >= combatCap) milestone(player, 4219, 58677);
        for (AchievementTask task : achievementTasks()) {
            if (player.getVarsManager().getBitValue(task.varbit) != 0) {
                points += task.points;
                done++;
            }
        }
        Native950ArchaeologyUi.varp(player, POINTS_VARP, points);
        completed(player, points);
        Native950ArchaeologyUi.varpLong(player, REGION_VARP, localityMask(regionsOf(player)));
        Native950ArchaeologyUi.varbit(player, REGIONS_TAB, 0);
        int blessings = 0;
        for (AreaTask task : areaTasks())
            if (task.category == 1 && player.getVarsManager().getBitValue(task.varbit) != 0) blessings++;
        storeBit(player, REGIONS_CHOSEN, Integer.bitCount(regionsOf(player) & ~STARTER_REGIONS));
        storeBit(player, COMPLETED_VARBIT, done);
        storeBit(player, BLESSING_TASKS, blessings);
        // 58406, 61498 and 61499 share varp 12332, and 58388, 58389 and 61497 share varp 12324.
        // Script 20244 runs on either. It leaves the bars blank while 61498 is 0, and it calls a
        // blessing tier open while 61499 is 0. Store every bit, send 12332, then send 12324.
        blessingProgress(player);
        relicProgress(player);
        Native950ArchaeologyUi.varp(player, 12331, player.getVarsManager().getValue(12331));
        Native950ArchaeologyUi.varp(player, 12332, player.getVarsManager().getValue(12332));
        Native950ArchaeologyUi.varp(player, 12324, player.getVarsManager().getValue(12324));
        pinTracker(player);
        remember(player);
    }

    /**
     * Script 20952. Thresholds are {@link #BLESSING_NEED}.
     * Before the first, 61499 is 15 and 1668 is 0. After the last, 1668 and 61498 are 255.
     * 61499 stays 15 until a blessing tier is actually open, which is what stops the header saying one is ready.
     * Varbits 61502-61509 are what script 20142 reads before it will enable Activate on a blessing tier.
     */
    private static void blessingProgress(Player player) {
        int have = player.getVarsManager().getBitValue(BLESSING_TASKS);
        int previous = 0;
        boolean open = false;
        for (int tier = 0; tier < BLESSING_NEED.length; tier++) {
            int need = BLESSING_NEED[tier];
            if (!open && have < need) {
                storeBit(player, 61499, tier == 0 ? 15 : tier - 1);
                Native950ArchaeologyUi.varbit(player, 1668, previous);
                storeBit(player, 61498, need);
                open = true;
            }
            previous = need;
        }
        if (!open) {
            storeBit(player, 61499, BLESSING_NEED.length - 1);
            Native950ArchaeologyUi.varbit(player, 1668, 255);
            storeBit(player, 61498, 255);
        }
        // Script 20140. A tier that already has a blessing stays at 0, so the header does not
        // keep saying one is ready, and script 20244 draws the blessing bar instead of the icon.
        int next = 0;
        while (next < BLESSING_NEED.length && blessingChosen(player, next)) next++;
        for (int tier = 0; tier < 10; tier++) {
            int available = tier == next && tier < BLESSING_NEED.length && have >= BLESSING_NEED[tier] ? 1 : 0;
            Native950ArchaeologyUi.varbit(player, 61502 + tier, available);
        }
    }

    /**
     * Script 20147 fills varbits 58404, 58405 and 58406 from the points varp and {@link #TIER_POINTS}.
     * The header draws the task bar from these.
     * Before the first threshold, 58404 is 63 and 58405 is 1048575. After the last, 58405 and 58406 are 1048575.
     */
    static void relicProgress(Player player) {
        int[] thresholds = TIER_POINTS;
        int points = points(player);
        int tier = 0;
        while (tier < thresholds.length && points >= thresholds[tier]) tier++;
        int need = tier == 0 ? 63 : tier - 1;
        int have = tier == 0 || tier >= thresholds.length ? 1048575 : thresholds[tier - 1];
        int next = tier >= thresholds.length ? 1048575 : thresholds[tier];
        // 58405 shares a varp with 58404. 58406 shares varp 12332 with the blessing bar.
        // refresh() sends each of those varps once, after every bit is stored.
        storeBit(player, 58405, have);
        storeBit(player, 58404, need);
        storeBit(player, 58406, next);
        // Script 20140. Activate stays disabled while the tier's varbit is 0.
        // A tier that already has a relic stays at 0, so that tier cannot be activated again.
        int open = 0;
        while (open < TIER_POINTS.length && relicChosen(player, open)) open++;
        for (int slot = 0; slot < 10; slot++) {
            int available = slot == open && points >= TIER_POINTS[slot] ? 1 : 0;
            Native950ArchaeologyUi.varbit(player, 58410 + slot, available);
        }
    }

    /** Writes a varbit into its varp without telling the client. {@link #refresh} sends the shared header varps. */
    private static void storeBit(Player player, int id, int value) {
        player.getVarsManager().setVarBit(id, value);
    }

    private static final Object POPUP_KEY = new Object();

    /** A league task just completed. The banner is sent at the end of {@link #refresh}, once the points total is new. */
    private static void queue(Player player, int achievement) {
        Object held = player.getTemporaryAttributtes().get(POPUP_KEY);
        @SuppressWarnings("unchecked")
        List<Integer> pending = held instanceof List ? (List<Integer>) held : new ArrayList<Integer>();
        if (!pending.contains(achievement)) pending.add(achievement);
        player.getTemporaryAttributtes().put(POPUP_KEY, pending);
    }

    /**
     * The green "League task complete!" banner (interface 1853, the task-complete slot).
     * The name is the achievement's own name. The last line is the points just earned and the new total.
     */
    private static void completed(Player player, int total) {
        Object held = player.getTemporaryAttributtes().remove(POPUP_KEY);
        if (!(held instanceof List)) return;
        @SuppressWarnings("unchecked")
        List<Integer> pending = (List<Integer>) held;
        achievementTasks();
        for (int achievement : pending) {
            Native950AchievementDefinitions.Definition defined = Native950AchievementDefinitions.get(achievement);
            String name = achievement == 443 ? "Solve an easy clue step."
                    : defined == null || defined.name.isEmpty()
                    ? (defined == null || defined.description.isEmpty() ? "League task" : defined.description)
                    : defined.name;
            Integer award = TASK_POINTS.get(achievement);
            String detail = award != null && award > 0 ? "<col=66FF66>+" + award + "</col>  " + total : Integer.toString(total);
            Native950AchievementPopup.notice(player, "League task complete!", name, detail);
        }
    }

    private static final Object REDRAW_KEY = new Object();
    private static final Map<Integer, int[]> WATCHED = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * The varps that carry progress for the tasks listed under one locality. The list draws its "(6/10)" text
     * once and keeps it, so a change to any of these means the list has to be drawn again.
     */
    private static int[] watched(int where) {
        return WATCHED.computeIfAbsent(where, key -> {
            java.util.TreeSet<Integer> out = new java.util.TreeSet<>();
            for (AreaTask task : areaTasks()) {
                if (task.locality != key) continue;
                Native950AchievementDefinitions.Definition d = Native950AchievementDefinitions.get(task.achievement);
                if (d == null) continue;
                for (Native950AchievementDefinitions.Condition c : d.completion) {
                    for (int id : c.ids) {
                        if (c.kind == Native950AchievementDefinitions.Kind.VARP
                                || c.kind == Native950AchievementDefinitions.Kind.VARP_BITS) out.add(id);
                        else if (c.kind == Native950AchievementDefinitions.Kind.VARBIT
                                || c.kind == Native950AchievementDefinitions.Kind.VARBIT_BITS) {
                            try {
                                com.rs.cache.loaders.VarBitDefinitions def =
                                        com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(id);
                                if (def != null && def.baseVar >= 0) out.add(def.baseVar);
                            } catch (RuntimeException ignored) { }
                        }
                    }
                }
            }
            int[] ids = new int[out.size()];
            int at = 0;
            for (int id : out) ids[at++] = id;
            return ids;
        });
    }

    /**
     * A varp was just sent to the client. When it carries progress for a task in the list, the list is drawn
     * again one tick later, so a burst of changes costs one redraw.
     */
    public static void varpSent(Player player, int varp) {
        if (!enabled() || player == null) return;
        Object where = player.getTemporaryAttributtes().get(LOCALITY_KEY);
        if (!(where instanceof Integer) || java.util.Arrays.binarySearch(watched((Integer) where), varp) < 0) return;
        if (player.getTemporaryAttributtes().put(REDRAW_KEY, Boolean.TRUE) != null) return;
        com.rs.game.tasks.WorldTasksManager.schedule(new com.rs.game.tasks.WorldTask() {
            @Override public void run() {
                player.getTemporaryAttributtes().remove(REDRAW_KEY);
                redraw(player);
            }
        }, 1);
    }

    private static void redraw(Player player) {
        io.netty.channel.Channel channel = player.getRealChannel();
        if (channel == null || !channel.isActive()) return;
        Object where = player.getTemporaryAttributtes().get(LOCALITY_KEY);
        if (player.getInterfaceManager().getInterfaceParentId(PANEL) == ((HUD << 16) | HUD_SLOT) && where instanceof Integer)
            channel.write(com.rs.network.protocol.modern950.Native950Packets.varp(TASK_AREA, (Integer) where));
        Native950ActivityTracker tracker = Native950ActivityTracker.of(player);
        if (tracker != null) tracker.redraw();
    }

    /**
     * A league task's counter moved. The client prints this as
     * "League Task updated: Pickpocket from a man or woman 10 times. (2/10)".
     * Login does not come through here, so a saved counter is not announced again.
     */
    static void progressed(Player player, int achievement, int current, int target) {
        if (!enabled() || player == null || target <= 0 || current <= 0) return;
        if (achievementVarbits().get(achievement) == null) return;
        Native950AchievementDefinitions.Definition defined = Native950AchievementDefinitions.get(achievement);
        String name = defined == null || defined.name.isEmpty()
                ? (defined == null || defined.description.isEmpty() ? "League task" : defined.description)
                : defined.name;
        player.sendMessage("League Task updated: " + name + " (" + Math.min(current, target) + "/" + target + ")");
    }

    /**
     * An achievement the cache lists as a league task just reached its target. The league varbit is what the task
     * list reads; the points are added by {@link #refresh}.
     */
    static boolean claimAchievement(Player player, int achievement) {
        if (!enabled() || player == null) return false;
        Integer varbit = achievementVarbits().get(achievement);
        if (varbit == null) {
            Integer area = areaVarbit(achievement);
            if (area != null && actionTask(area)) varbit = area;
        }
        if (varbit == null || player.getVarsManager().getBitValue(varbit) != 0) return false;
        Native950ArchaeologyUi.varbit(player, varbit, 1);
        queue(player, achievement);
        return true;
    }

    static void recount(Player player) { if (enabled()) refresh(player); }

    /**
     * A pale memory was actually taken from the spring, including one the scrimshaw converted.
     * The league row reads varbit 58721; the "10 memories" row reads the counter 59668 and completes at 10.
     */
    static void harvestedPaleMemory(Player player, int memories) {
        if (!enabled() || player == null || memories <= 0) return;
        boolean finished = false;
        if (player.getVarsManager().getBitValue(PALE_MEMORY) == 0) {
            Native950ArchaeologyUi.varbit(player, PALE_MEMORY, 1);
            queue(player, 4262);
            finished = true;
        }
        int count = player.getVarsManager().getBitValue(PALE_COUNT);
        int next = Math.min(15, count + memories);
        if (next != count) {
            Native950ArchaeologyUi.varbit(player, PALE_COUNT, next);
            int shown = Math.min(next, 10);
            if (shown != Math.min(count, 10) && player.getVarsManager().getBitValue(PALE_TEN) == 0)
                progressed(player, 4263, shown, 10);
        }
        if (next >= 10 && player.getVarsManager().getBitValue(PALE_TEN) == 0) {
            Native950ArchaeologyUi.varbit(player, PALE_TEN, 1);
            queue(player, 4263);
            finished = true;
        }
        if (finished) refresh(player);
    }

    /**
     * Puts a saved relic, blessing and completed task back into the varps.
     * A login builds those varps empty, which is why the first-relic chat was opening again.
     * Golden Touch and Survivalist can also be recognised from the item they leave behind.
     */
    private static void restore(Player player) {
        byte[] data = Native950FeatureState.stored(player).get(SAVE_TAG);
        if (data != null && data.length > 0) {
            try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
                int version = in.readUnsignedByte();
                if (version >= 1 && version <= 6) {
                    for (int tier = 0; tier < RELICS.length; tier++) {
                        int option = in.readUnsignedByte();
                        if (option >= 1 && option <= RELICS[tier].length)
                            applyRelicEffects(player, tier, option - 1);
                    }
                    for (int tier = 0; tier < BLESSING_EFFECT.length; tier++) {
                        int option = in.readUnsignedByte();
                        if (option < 1 || option > BLESSING_EFFECT[tier].length) continue;
                        int[] effect = BLESSING_EFFECT[tier][option - 1];
                        for (int i = 0; i < effect.length; i += 2)
                            Native950ArchaeologyUi.varbit(player, effect[i], effect[i + 1]);
                    }
                    int pale = in.readUnsignedByte();
                    if (pale > 0) Native950ArchaeologyUi.varbit(player, PALE_COUNT, Math.min(15, pale));
                    int count = in.readUnsignedShort();
                    for (int i = 0; i < count; i++) {
                        int bit = in.readUnsignedShort();
                        // Saves from before this check stored the skill requirement as the completion.
                        if (version < 3 && actionTask(bit)) continue;
                        Native950ArchaeologyUi.varbit(player, bit, 1);
                    }
                    if (version >= 2) regionsOf(player, in.readInt());
                    if (version >= 4) {
                        int toggles = in.readUnsignedByte();
                        for (int i = 0; i < toggles; i++) {
                            int bit = in.readUnsignedShort();
                            int state = in.readUnsignedByte();
                            if (state == TOGGLE_ON || state == TOGGLE_OFF) Native950ArchaeologyUi.varbit(player, bit, state);
                        }
                    }
                    if (version >= 5 && in.readUnsignedByte() != 0) markKaramjaReward(player);
                    if (version >= 6) {
                        int bonusTier = in.readUnsignedByte(), bonusOption = in.readUnsignedByte();
                        if (bonusTier >= 1 && bonusTier <= 5 && bonusOption >= 1 && bonusOption <= RELICS[bonusTier - 1].length)
                            applyRelicEffects(player, bonusTier - 1, bonusOption - 1);
                    }
                }
            } catch (Exception ignored) { }
        }
        restoreRejuvenatedBonus(player);
        // A Karamja unlock from before this reward was recorded still pays once. The flag is then saved,
        // so a later login does not replace a dropped or sold ring.
        if ((regionsOf(player) & (1 << 7)) != 0 && !karamjaRewardGiven(player)) {
            String granted = grantRegionItems(player, 7);
            markKaramjaReward(player);
            if (granted.length() > 0) player.sendMessage(granted.substring(1));
        }
        if (relicChosen(player, 0)) return;
        if (Native950LeagueRelics.owns(player, Native950LeagueRelics.BOOTS))
            Native950ArchaeologyUi.varbit(player, 61526, 1);
        else if (Native950LeagueRelics.owns(player, Native950LeagueRelics.BAG)
                || Native950LeagueRelics.owns(player, Native950LeagueRelics.PICKAXE)
                || Native950LeagueRelics.owns(player, Native950LeagueRelics.HATCHET)
                || Native950LeagueRelics.owns(player, Native950LeagueRelics.HARPOON))
            Native950ArchaeologyUi.varbit(player, 61583, 1);
    }

    /** Writes the relic choice and completed tasks into the character file. Points are rebuilt from these on login. */
    private static void remember(Player player) {
        try {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(raw);
            out.writeByte(6);
            for (int tier = 0; tier < RELICS.length; tier++) {
                int option = 0;
                for (int i = 0; i < RELICS[tier].length; i++)
                    if (player.getVarsManager().getBitValue(RELICS[tier][i]) != 0) option = i + 1;
                out.writeByte(option);
            }
            for (int tier = 0; tier < BLESSING_EFFECT.length; tier++) {
                int option = 0;
                for (int i = 0; i < BLESSING_EFFECT[tier].length; i++) {
                    int[] effect = BLESSING_EFFECT[tier][i];
                    if (effect.length >= 2 && player.getVarsManager().getBitValue(effect[0]) != 0) option = i + 1;
                }
                out.writeByte(option);
            }
            out.writeByte(Math.min(15, player.getVarsManager().getBitValue(PALE_COUNT)));
            List<Integer> done = new ArrayList<Integer>();
            for (LevelTask task : tasks())
                if (player.getVarsManager().getBitValue(task.varbit) != 0) done.add(task.varbit);
            for (Goal goal : goals())
                if (player.getVarsManager().getBitValue(goal.varbit) != 0) done.add(goal.varbit);
            for (AchievementTask task : achievementTasks())
                if (player.getVarsManager().getBitValue(task.varbit) != 0) done.add(task.varbit);
            if (player.getVarsManager().getBitValue(PALE_MEMORY) != 0) done.add(PALE_MEMORY);
            if (player.getVarsManager().getBitValue(PALE_TEN) != 0) done.add(PALE_TEN);
            out.writeShort(done.size());
            for (int bit : done) out.writeShort(bit);
            out.writeInt(regionsOf(player));
            List<int[]> toggles = chosenToggles(player);
            out.writeByte(toggles.size());
            for (int[] toggle : toggles) { out.writeShort(toggle[0]); out.writeByte(toggle[1]); }
            out.writeByte(karamjaRewardGiven(player) ? 1 : 0);
            int[] bonus = rejuvenatedBonus(player);
            out.writeByte(bonus == null ? 0 : bonus[0] + 1);
            out.writeByte(bonus == null ? 0 : bonus[1] + 1);
            out.flush();
            Native950FeatureState.put(player, SAVE_TAG, raw.toByteArray());
        } catch (Exception ignored) { }
    }

    /** Two Continue pages, then the Relics page, until the first relic exists. Activate claims it. */
    public static void welcome(Player player) {
        if (!enabled() || player == null || relicChosen(player, 0)) return;
        welcomeLater(player, 0);
    }

    /** Login can still be settling. Wait until a chat box can open, then introduce the league. */
    private static void welcomeLater(final Player player, final int attempt) {
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                if (!enabled() || !player.isActive() || player.hasFinished() || relicChosen(player, 0)) return;
                if (busy(player) || player.getDialogueManager() == null
                        || player.getDialogueManager().getDialogue() != null) {
                    if (attempt < 10) welcomeLater(player, attempt + 1);
                    return;
                }
                player.getDialogueManager().startDialogue(new com.rs.game.player.dialogue.Dialogue() {
                    @Override public void start() {
                        stage = 0;
                        sendDialogue("Leagues II: Equilibrium.",
                                "Complete tasks to earn points.",
                                "Experience is 5x, and later relic tiers multiply that.");
                    }

                    @Override public void run(int interfaceId, int componentId) {
                        if (stage == 0) {
                            stage = 1;
                            sendDialogue("Your first relic is permanent.",
                                    "Activate claims the relic in the centre.",
                                    "You can look through the others first.");
                            return;
                        }
                        end();
                        openRelics(player, 0);
                    }

                    @Override public void finish() { }
                });
            }
        }, 1);
    }

    /** The chat has finished. Open the Relics page once the central window is free. */
    private static void openRelics(final Player player, final int attempt) {
        if (!enabled() || !player.isActive() || player.hasFinished() || relicChosen(player, 0)) return;
        if (busy(player)) {
            if (attempt < 10) WorldTasksManager.schedule(new WorldTask() {
                @Override public void run() { openRelics(player, attempt + 1); }
            }, 1);
            return;
        }
        if (!Native950LeaguesUi.openPage(player, "relics") && attempt < 10)
            WorldTasksManager.schedule(new WorldTask() {
                @Override public void run() { openRelics(player, attempt + 1); }
            }, 1);
    }

    private static boolean busy(Player player) {
        return player.isLocked() || player.closeInterfaceLocked || player.isDead()
                || player.isNative950ForceMovementActive() || player.getNextWorldTile() != null;
    }

    /**
     * Up to five incomplete Equilibrium tasks for the locality the player is standing in, easiest first.
     * Global tasks fill any row the area itself does not. The old generic goals stay in the managed list so a
     * character who already had them pinned gets those rows replaced.
     */
    private static void pinTracker(Player player) {
        int where = locality(player.getX(), player.getY(), player.getPlane());
        player.getTemporaryAttributtes().put(LOCALITY_KEY, where);
        // Script 20283 redraws the league panel (interface 1361) when this varp changes.
        Native950ArchaeologyUi.varp(player, TASK_AREA, where);
        Native950ArchaeologyUi.varbit(player, TASK_TEXT, 1);
        Native950ActivityTracker tracker = Native950ActivityTracker.of(player);
        if (tracker == null) return;
        List<AreaTask> rows = areaTasks();
        List<Goal> goals = goals();
        int[] managed = new int[rows.size() + goals.size()];
        for (int i = 0; i < rows.size(); i++) managed[i] = rows.get(i).achievement;
        for (int i = 0; i < goals.size(); i++) managed[rows.size() + i] = goals.get(i).achievement;
        tracker.showManaged(managed, pick(player, where));
    }

    /**
     * Puts the league panel where the Activity Tracker's list sits: points bars, the tasks of the area you are in,
     * and the icon strip. Returns false when the HUD slot is not ready yet.
     */
    public static boolean dock(Player player) {
        if (!enabled() || player == null) return false;
        io.netty.channel.Channel channel = player.getRealChannel();
        if (channel == null || !channel.isActive()) return false;
        com.rs.game.player.content.InterfaceManager ui = player.getInterfaceManager();
        if (ui.getInterfaceParentId(PANEL) == ((HUD << 16) | HUD_SLOT)) {
            armTracker(player);
            return true;
        }
        int holder = ui.getInterfaceParentId(TRACKER);
        if (holder != -1 && holder != ((HUD << 16) | HUD_SLOT)) return false;
        pinTracker(player);
        if (holder != -1) {
            channel.write(com.rs.network.protocol.modern950.Native950Packets.closeSub(HUD, HUD_SLOT));
            ui.unregisterNativeOpen(TRACKER);
        } else if (ui.containsInterfaceAtParent(HUD, HUD_SLOT)) {
            return false;
        }
        channel.write(com.rs.network.protocol.modern950.Native950Packets.openSub(HUD, HUD_SLOT, PANEL, true));
        ui.registerNativeOpen(PANEL, HUD, HUD_SLOT);
        armTracker(player);
        return true;
    }

    /**
     * The icon strip is built by the client's onLoad of interface 1361 component 24.
     * The event mask is sent with the open, then again a tick later so it is still set after that script.
     */
    private static void armTracker(final Player player) {
        Native950LeaguesUi.armTracker(player.getRealChannel());
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                if (!enabled() || !player.isActive() || player.hasFinished()) return;
                Native950LeaguesUi.armTracker(player.getRealChannel());
            }
        }, 1);
    }

    /** Back to the plain Activity Tracker. */
    private static boolean undock(Player player) {
        io.netty.channel.Channel channel = player.getRealChannel();
        com.rs.game.player.content.InterfaceManager ui = player.getInterfaceManager();
        if (channel == null || !channel.isActive() || ui.getInterfaceParentId(PANEL) != ((HUD << 16) | HUD_SLOT)) return false;
        channel.write(com.rs.network.protocol.modern950.Native950Packets.closeSub(HUD, HUD_SLOT));
        ui.unregisterNativeOpen(PANEL);
        Native950ActivityTracker tracker = Native950ActivityTracker.of(player);
        if (tracker != null) tracker.bootstrap();
        return true;
    }

    /** Called after a committed step. Repins only when the nearest area has changed. */
    static void moved(Player player) {
        if (!enabled() || player == null) return;
        int where = locality(player.getX(), player.getY(), player.getPlane());
        Object previous = player.getTemporaryAttributtes().get(LOCALITY_KEY);
        if (previous instanceof Integer && ((Integer) previous).intValue() == where) return;
        pinTracker(player);
    }

    /** Locality id used by the task list, or 0 when no lodestone is within 120 tiles. */
    static int locality(int x, int y, int plane) {
        int best = Integer.MAX_VALUE, id = 0;
        for (int i = 0; i < AREAS.length; i += 4) {
            if (AREAS[i + 2] != plane) continue;
            int dx = x - AREAS[i], dy = y - AREAS[i + 1];
            int distance = dx * dx + dy * dy;
            if (distance < best) { best = distance; id = AREAS[i + 3]; }
        }
        return best <= AREA_REACH ? id : 0;
    }

    /** The achievements {@link #pinTracker} would show for a tile. Used by the league checks. */
    static int[] preview(Player player, int x, int y, int plane) {
        return pick(player, locality(x, y, plane));
    }

    private static int[] pick(Player player, int where) {
        int[] picked = new int[5];
        int count = take(player, where, picked, 0);
        if (count < picked.length && where != 0) count = take(player, 0, picked, count);
        if (count == picked.length) return picked;
        int[] trimmed = new int[count];
        System.arraycopy(picked, 0, trimmed, 0, count);
        return trimmed;
    }

    private static int take(Player player, int where, int[] picked, int count) {
        List<AreaTask> rows = areaTasks();
        for (int tier = 1; tier <= 8 && count < picked.length; tier++) {
            for (int i = 0; i < rows.size() && count < picked.length; i++) {
                AreaTask task = rows.get(i);
                if (task.locality != where || task.tier != tier) continue;
                if (player.getVarsManager().getBitValue(task.varbit) != 0) continue;
                boolean seen = false;
                for (int slot = 0; slot < count; slot++) if (picked[slot] == task.achievement) seen = true;
                if (!seen) picked[count++] = task.achievement;
            }
        }
        return count;
    }

    private static boolean met(Player player, Goal goal) {
        if ("first".equals(goal.rule)) {
            for (int skill = 0; skill < com.rs.game.player.Skills.SKILL_NAME.length; skill++) {
                int level = player.getSkills().getLevelForXp(skill);
                if (level > (skill == com.rs.game.player.Skills.HITPOINTS ? 10 : 1)) return true;
            }
            return false;
        }
        if (goal.rule.startsWith("any:")) return bestLevel(player) >= Integer.parseInt(goal.rule.substring(4));
        if (goal.rule.startsWith("total:")) return totalLevel(player) >= Integer.parseInt(goal.rule.substring(6));
        return false;
    }

    /** A skill milestone. The points come from the achievement row once this bit is set. */
    private static void milestone(Player player, int achievement, int bit) {
        if (player.getVarsManager().getBitValue(bit) != 0) return;
        queue(player, achievement);
        Native950ArchaeologyUi.varbit(player, bit, 1);
    }

    /** The lowest skill that is not Invention, Archaeology or Necromancy. */
    private static int lowestOrdinary(Player player) {
        int lowest = Integer.MAX_VALUE;
        for (int skill = 0; skill < com.rs.game.player.Skills.SKILL_COUNT; skill++) {
            if (skill == com.rs.game.player.Skills.INVENTION || skill == com.rs.game.player.Skills.ARCHAEOLOGY
                    || skill == com.rs.game.player.Skills.NECROMANCY) continue;
            lowest = Math.min(lowest, player.getSkills().getLevelForXp(skill));
        }
        return lowest;
    }

    private static int bestLevel(Player player) {
        int best = 1;
        for (int skill = 0; skill < com.rs.game.player.Skills.SKILL_NAME.length; skill++)
            best = Math.max(best, player.getSkills().getLevelForXp(skill));
        return best;
    }

    private static int totalLevel(Player player) {
        int total = 0;
        for (int skill = 0; skill < com.rs.game.player.Skills.SKILL_NAME.length; skill++)
            total += player.getSkills().getLevelForXp(skill);
        return total;
    }

    /** {@code ;;nxt leagues} and {@code ;;nxt leagues relic <1-3>}. */
    public static String command(Player player, String[] parts) {
        if (!enabled()) return "This is world 1. Leagues II: Equilibrium is world 2, and it keeps its own characters.";
        if (parts.length >= 5 && "relic".equals(parts[2]) && "rejuvenated".equalsIgnoreCase(parts[3]))
            return claimRejuvenatedBonus(player, parts[4], parts.length >= 6 ? parts[5] : "");
        if (parts.length >= 3 && "relic".equals(parts[2])) return chooseRelic(player, parts.length >= 4 ? parts[3] : "");
        if (parts.length >= 3 && "resetrelics".equals(parts[2])) return resetRelics(player);
        if (parts.length >= 3 && "tracker".equals(parts[2])) {
            if (undock(player)) return "The Activity Tracker is back. ;;nxt leagues tracker again brings the league panel.";
            return dock(player) ? "The league panel is on your tracker." : "The tracker is not ready yet.";
        }
        if (parts.length >= 3 && "status".equals(parts[2])) return areaStatus(player);
        if (parts.length >= 3 && Native950LeaguesUi.pageNamed(parts[2]) >= 0) {
            if (!Native950LeaguesUi.openPage(player, parts[2])) return "That page could not be opened.";
            return "Leagues II: Equilibrium, " + parts[2] + ".";
        }
        int open = nextTier(player);
        StringBuilder text = new StringBuilder("Leagues II: Equilibrium. " + points(player) + " points, " + totalXpMultiplier(player) + "x experience.");
        if (open < 0) text.append(" Every relic tier is chosen.");
        else if (open > 0 && points(player) < TIER_POINTS[open]) text.append(" Tier ").append(open + 1).append(" opens at ").append(TIER_POINTS[open]).append(" points.");
        else text.append(" Tier ").append(open + 1).append(" (").append(TIER_POINTS[open]).append(" points) is open: ;;nxt leagues relic <1-")
                .append(RELIC_NAMES[open].length).append("> for ").append(String.join(", ", RELIC_NAMES[open])).append('.');
        text.append(" A relic choice is permanent. Tier 1 effects apply to the relic that was chosen.");
        text.append(" ;;nxt leagues status lists which tasks in this area are hooked.");
        return text.toString();
    }

    /**
     * Done, hooked, or still open, for the area the player is standing in.
     * Hooked means the server completes it from the action. Open means the task is listed and nothing finishes it yet.
     */
    static String areaStatus(Player player) {
        return areaStatus(player, locality(player.getX(), player.getY(), player.getPlane()));
    }

    static String areaStatus(Player player, int where) {
        if (player == null) return "No league area is close enough.";
        if (where == 0) return "No league area is close enough. Stand in Lumbridge and use ;;nxt leagues status.";
        StringBuilder done = new StringBuilder();
        StringBuilder hooked = new StringBuilder();
        StringBuilder open = new StringBuilder();
        int doneCount = 0, hookedCount = 0, openCount = 0;
        for (AreaTask task : areaTasks()) {
            if (task.locality != where) continue;
            Native950AchievementDefinitions.Definition defined = Native950AchievementDefinitions.get(task.achievement);
            String name = defined == null || defined.description.isEmpty()
                    ? (defined == null || defined.name.isEmpty() ? "Task " + task.achievement : defined.name)
                    : defined.description;
            if (player.getVarsManager().getBitValue(task.varbit) != 0) {
                done.append(name).append("; ");
                doneCount++;
            } else if (Native950LeaguesLumbridge.hooked(task.achievement)
                    || Native950LeaguesDraynor.hooked(task.achievement)
                    || Native950LeaguesEdgeville.hooked(task.achievement)
                    || Native950LeaguesVarrock.hooked(task.achievement)
                    || Native950LeaguesAnachronia.hooked(task.achievement)
                    || Native950LeaguesKaramja.hooked(task.achievement)
                    || Native950LeaguesDesert.hooked(task.achievement)) {
                hooked.append(name).append("; ");
                hookedCount++;
            } else {
                open.append(name).append("; ");
                openCount++;
            }
        }
        String place = where == 1 ? "Lumbridge" : where == 6 ? "Karamja" : where == 11 ? "Kharidian Desert" : "This area";
        return place + ": " + doneCount + " done, " + hookedCount + " hooked, " + openCount + " open. "
                + "Done: " + (doneCount == 0 ? "none; " : done)
                + "Hooked: " + (hookedCount == 0 ? "none; " : hooked)
                + "Open: " + (openCount == 0 ? "none." : open);
    }

    /**
     * Development reset. Clears every relic choice so the tiers can be claimed again.
     * League points, tasks and any items a relic already handed over stay where they are.
     */
    static String resetRelics(Player player) {
        if (!enabled()) return "This is world 1. Leagues II: Equilibrium is world 2, and it keeps its own characters.";
        if (player == null) return "No character is loaded.";
        for (int tier = 0; tier < RELICS.length; tier++)
            for (int option = 0; option < RELICS[tier].length; option++) {
                int[] effect = relicEffect(tier, option);
                for (int i = 0; i < effect.length; i += 2)
                    if (player.getVarsManager().getBitValue(effect[i]) != 0)
                        Native950ArchaeologyUi.varbit(player, effect[i], 0);
            }
        refresh(player);
        if (!Native950LeaguesUi.relicsCleared(player)) {
            Native950ArchaeologyUi.varbit(player, 58407, 0);
            Native950ArchaeologyUi.varbit(player, 58408, 0);
        }
        return "Relic choices cleared. Tier 1 can be claimed again. Points and tasks are unchanged.";
    }

    private static String chooseRelic(Player player, String pick) {
        refresh(player);
        int tier = nextTier(player);
        if (tier < 0) return "Every relic tier is already chosen.";
        if (tier > 0 && points(player) < TIER_POINTS[tier])
            return "Tier " + (tier + 1) + " opens at " + TIER_POINTS[tier] + " points. You have " + points(player) + ".";
        int option;
        try { option = Integer.parseInt(pick) - 1; } catch (NumberFormatException bad) { option = -1; }
        if (option < 0 || option >= RELICS[tier].length)
            return "Use ;;nxt leagues relic <1-" + RELICS[tier].length + "> for " + String.join(", ", RELIC_NAMES[tier]) + ".";
        return finishRelicClaim(player, tier, option);
    }

    private static String finishRelicClaim(Player player, int tier, int option) {
        applyRelicEffects(player, tier, option);
        Native950LeagueRelics.applyTierPassives(player, tier);
        refresh(player);
        Native950LeagueRelics.supply(player);
        if (tier == 5 && RELICS[tier][option] == REJUVENATED && rejuvenatedBonus(player) == null)
            return "Tier 6: Rejuvenated. Pick a bonus relic from tiers 1-5: ;;nxt leagues relic rejuvenated <tier> <option>.";
        return "Tier " + (tier + 1) + ": " + RELIC_NAMES[tier][option] + ". This choice is permanent.";
    }

    private static void applyRelicEffects(Player player, int tier, int option) {
        int[] effect = relicEffect(tier, option);
        for (int i = 0; i < effect.length; i += 2)
            Native950ArchaeologyUi.varbit(player, effect[i], effect[i + 1]);
        Native950LeagueRelics.applyTierPassives(player, tier);
    }

    private static String claimRejuvenatedBonus(Player player, String tierText, String optionText) {
        if (!enabled() || player == null) return "Leagues are not running on this world.";
        if (player.getVarsManager().getBitValue(REJUVENATED) == 0)
            return "Choose Rejuvenated as your tier 6 relic first.";
        if (rejuvenatedBonus(player) != null) return "Your Rejuvenated bonus relic is already chosen.";
        int tier, option;
        try { tier = Integer.parseInt(tierText) - 1; option = Integer.parseInt(optionText) - 1; } catch (NumberFormatException bad) { tier = -1; option = -1; }
        if (tier < 0 || tier >= 5 || option < 0 || option >= RELICS[tier].length)
            return "Use ;;nxt leagues relic rejuvenated <tier 1-5> <option>. Options: " + String.join(", ", RELIC_NAMES[tier < 0 || tier >= 5 ? 0 : tier]) + ".";
        applyRelicEffects(player, tier, option);
        storeRejuvenatedBonus(player, tier, option);
        refresh(player);
        remember(player);
        Native950LeagueRelics.supply(player);
        return "Rejuvenated bonus: tier " + (tier + 1) + " " + RELIC_NAMES[tier][option] + ".";
    }

    private static int[] rejuvenatedBonus(Player player) {
        byte[] data = Native950FeatureState.stored(player).get(REJUVENATED_BONUS_TAG);
        if (data == null || data.length < 2 || data[0] < 1 || data[1] < 1) return null;
        int tier = data[0] - 1, option = data[1] - 1;
        if (tier < 0 || tier >= 5 || option < 0 || option >= RELICS[tier].length) return null;
        return new int[] {tier, option};
    }

    private static void storeRejuvenatedBonus(Player player, int tier, int option) {
        try {
            Native950FeatureState.put(player, REJUVENATED_BONUS_TAG, new byte[] {(byte) (tier + 1), (byte) (option + 1)});
        } catch (Exception ignored) { }
    }

    private static void restoreRejuvenatedBonus(Player player) {
        int[] bonus = rejuvenatedBonus(player);
        if (bonus == null || player.getVarsManager().getBitValue(REJUVENATED) == 0) return;
        applyRelicEffects(player, bonus[0], bonus[1]);
    }

    /** The tier the Relics page opens on: the next one still unchosen. */
    static int relicTier(Player player) {
        int next = nextTier(player);
        return next < 0 ? RELICS.length - 1 : next;
    }

    static int relicOptions(int tier) {
        if (tier < 0 || tier >= RELICS.length) return 0;
        return RELICS[tier].length;
    }

    /** The tier the Blessings page opens on: the next one still unchosen. */
    static int blessingTier(Player player) {
        for (int tier = 0; tier < BLESSING_EFFECT.length; tier++)
            if (!blessingChosen(player, tier)) return tier;
        return 0;
    }

    /** Relics-tab Activate. {@code tier} and {@code option} are the carousel position, starting at 0. */
    static String claimRelic(Player player, int tier, int option) {
        refresh(player);
        int next = nextTier(player);
        if (next < 0) return "Every relic tier is already chosen.";
        if (tier < 0 || tier >= RELICS.length || option < 0 || option >= RELICS[tier].length)
            return "That relic is not on this page.";
        if (tier != next) {
            if (relicChosen(player, tier)) return "Tier " + (tier + 1) + " already has a relic. That choice is permanent.";
            return "Tier " + (tier + 1) + " opens at " + TIER_POINTS[tier] + " points. You have " + points(player) + ".";
        }
        return finishRelicClaim(player, tier, option);
    }

    /**
     * Blessings-tab Activate. Records the centred blessing once its task count is met.
     * The combat effect described on the page is not applied in a fight.
     */
    static String claimBlessing(Player player, int tier, int option) {
        if (!enabled() || player == null) return "Leagues are not running on this world.";
        refresh(player);
        if (tier < 0 || tier >= BLESSING_EFFECT.length || option < 0 || option >= BLESSING_EFFECT[tier].length)
            return "That blessing is not on this page.";
        if (blessingChosen(player, tier))
            return "Tier " + (tier + 1) + " already has a blessing. That choice is permanent.";
        int have = player.getVarsManager().getBitValue(BLESSING_TASKS);
        if (have < BLESSING_NEED[tier])
            return "Tier " + (tier + 1) + " opens after " + BLESSING_NEED[tier] + " blessing tasks. You have " + have + ".";
        int[] effect = BLESSING_EFFECT[tier][option];
        for (int i = 0; i < effect.length; i += 2)
            Native950ArchaeologyUi.varbit(player, effect[i], effect[i + 1]);
        refresh(player);
        return "Tier " + (tier + 1) + ": " + BLESSING_NAMES[tier][option]
                + ". This choice is permanent. Its combat effect is not applied in fights yet.";
    }

    private static boolean blessingChosen(Player player, int tier) {
        for (int[] effect : BLESSING_EFFECT[tier])
            if (effect.length >= 2 && player.getVarsManager().getBitValue(effect[0]) != 0) return true;
        return false;
    }

    /**
     * Regions-tab Unlock. Starters are Misthalin and Havenhythe. The first chosen region is Karamja,
     * then one more slot at each completed-task count in {@link #REGION_SLOT}.
     */
    static String unlockRegion(Player player, int region) {
        if (!enabled() || player == null) return "Leagues are not running on this world.";
        if (region < 1 || region >= REGION_NAME.length) return "That is not a region on this map.";
        int have = regionsOf(player);
        if ((have & (1 << region)) != 0) return REGION_NAME[region] + " is already unlocked. That choice is permanent.";
        int spent = Integer.bitCount(have & ~STARTER_REGIONS);
        if (spent == 0 && region != 7) return "Karamja is the first region you can unlock.";
        int tasks = player.getVarsManager().getBitValue(COMPLETED_VARBIT);
        int slots = 0;
        for (int need : REGION_SLOT) if (tasks >= need) slots++;
        if (spent >= slots) {
            if (slots >= REGION_SLOT.length) return "Every region slot is already used.";
            return "The next region slot opens at " + REGION_SLOT[slots] + " completed tasks. You have " + tasks + ".";
        }
        regionsOf(player, have | (1 << region));
        if (region == 1) Native950QRaksha.completeForLeague(player);
        String granted = "";
        if (region == 7 && !karamjaRewardGiven(player)) {
            granted = grantRegionItems(player, 7);
            markKaramjaReward(player);
        }
        refresh(player);
        return REGION_NAME[region] + " is unlocked. This choice is permanent." + granted;
    }

    private static boolean karamjaRewardGiven(Player player) {
        return Boolean.TRUE.equals(player.getTemporaryAttributtes().get(KARAMJA_REWARD));
    }

    private static void markKaramjaReward(Player player) {
        player.getTemporaryAttributtes().put(KARAMJA_REWARD, Boolean.TRUE);
    }

    /**
     * The "Items granted" list on the Karamja region page. The ring is the charged TokKul-Zo
     * from The Elder Kiln. Called only when that reward has not been recorded yet.
     */
    private static String grantRegionItems(Player player, int region) {
        if (region != 7) return "";
        int[] items = {23643, 35111, 4446};
        String[] names = {"a TokKul-Zo", "a dragon-mithril key", "a steel key ring"};
        List<String> given = new ArrayList<String>();
        boolean banked = false;
        for (int i = 0; i < items.length; i++) {
            if (Native950LeagueRelics.owns(player, items[i])) continue;
            if (!Native950Skilling.giveItem(player, items[i], 1)) {
                Native950LeagueRelics.bank(player, new Item(items[i], 1));
                banked = true;
            }
            given.add(names[i]);
        }
        if (given.isEmpty()) return "";
        String list = given.size() == 1 ? given.get(0)
                : given.size() == 2 ? given.get(0) + " and " + given.get(1)
                : given.get(0) + ", " + given.get(1) + " and " + given.get(2);
        return " You receive " + list + "." + (banked ? " What did not fit was sent to your bank." : "");
    }

    /** True when this Equilibrium region is one the player has unlocked, including the two starters. */
    static boolean regionOpen(Player player, int region) {
        return region > 0 && region < REGION_NAME.length && (regionsOf(player) & (1 << region)) != 0;
    }

    static String regionName(int region) {
        return region > 0 && region < REGION_NAME.length ? REGION_NAME[region] : "that region";
    }

    private static int regionsOf(Player player) {
        Object value = player.getTemporaryAttributtes().get(REGION_KEY);
        return (value instanceof Integer ? (Integer) value : STARTER_REGIONS) | STARTER_REGIONS;
    }

    private static void regionsOf(Player player, int regions) {
        player.getTemporaryAttributtes().put(REGION_KEY, regions | STARTER_REGIONS);
    }

    /** The varp 12327 mask script 20136 tests. The varp is 64-bit, so locality ids 32-40 are their own bits. */
    private static long localityMask(int regions) {
        long mask = 0;
        for (int region = 1; region < REGION_BITS.length; region++) {
            if ((regions & (1 << region)) == 0) continue;
            for (int bit : REGION_BITS[region]) mask |= 1L << bit;
        }
        return mask;
    }

    /** The first tier with no option chosen yet, or -1 when every tier has one. */
    private static int nextTier(Player player) {
        for (int tier = 0; tier < RELICS.length; tier++) if (!relicChosen(player, tier)) return tier;
        return -1;
    }

    private static boolean relicChosen(Player player, int tier) {
        for (int bit : RELICS[tier]) if (player.getVarsManager().getBitValue(bit) != 0) return true;
        return false;
    }

    /** Effect varbits and values of one relic, in pairs, from its dbtable 329 row. */
    static int[] relicEffect(int tier, int option) {
        try {
            Effect[] rows = relicRows(tier, option);
            if (rows != null) {
                int[] effect = new int[rows.length * 2];
                for (int i = 0; i < rows.length; i++) { effect[i * 2] = rows[i].varbit; effect[i * 2 + 1] = rows[i].value; }
                for (int i = 0; i < effect.length; i += 2) if (effect[i] == RELICS[tier][option]) return effect;
            }
        } catch (RuntimeException ignored) { }
        return new int[] {RELICS[tier][option], RELICS[tier][option] == 58373 ? 31 : 1};
    }

    /**
     * Toggleable effect states. Script 20265 ticks a box only when its varbit is 1, and script 20144
     * still counts the relic as chosen while any toggleable varbit is non-zero. Every toggle varbit is
     * 2 bits wide, so off is 2 and 0 stays "relic not chosen".
     */
    static final int TOGGLE_ON = 1, TOGGLE_OFF = 2;

    /** One tuple of dbtable 329 column 10. */
    static final class Effect {
        final int varbit, value;
        final boolean toggleable;
        final String text;
        Effect(int varbit, int value, boolean toggleable, String text) {
            this.varbit = varbit; this.value = value; this.toggleable = toggleable; this.text = text;
        }
    }

    private static final Map<Integer, Effect[]> RELIC_ROW_CACHE = new java.util.concurrent.ConcurrentHashMap<Integer, Effect[]>();

    /** Column 10 of one relic row, in row order. Script 20265 numbers the checkboxes with this row index. */
    static Effect[] relicRows(int tier, int option) {
        if (tier < 0 || tier >= RELIC_ROWS.length || option < 0 || option >= RELIC_ROWS[tier].length) return null;
        int row = RELIC_ROWS[tier][option];
        Effect[] cached = RELIC_ROW_CACHE.get(row);
        if (cached != null) return cached;
        Effect[] read = dbColumnEffects(row, RELIC_EFFECTS);
        if (read != null) RELIC_ROW_CACHE.put(row, read);
        return read;
    }

    /**
     * Each (varbit, value, toggleable, text) tuple of one dbrow column. The value is at least 1.
     * DBRow cannot decode the varbit type (209) this column uses, so the row is read here.
     */
    private static Effect[] dbColumnEffects(int rowId, int column) {
        byte[] bytes = com.rs.cache.Cache.STORE.getIndexes()[2].getFile(41, rowId);
        if (bytes == null) return null;
        java.nio.ByteBuffer in = java.nio.ByteBuffer.wrap(bytes);
        for (;;) {
            int op = in.get() & 255;
            if (op == 0) return null;
            if (op == 4) { while ((in.get() & 0x80) != 0) { } continue; }
            if (op != 3) return null;
            in.get();
            for (int index = in.get() & 255; index != 255; index = in.get() & 255) {
                int[] types = new int[in.get() & 255];
                for (int i = 0; i < types.length; i++) types[i] = smallSmart(in);
                int rows = smallSmart(in);
                Effect[] effects = index == column ? new Effect[rows] : null;
                for (int row = 0; row < rows; row++) {
                    int[] ints = new int[3];
                    String text = "";
                    for (int cell = 0; cell < types.length; cell++) {
                        int type = types[cell];
                        if (type == 35 || type == 49 || type == 56 || type == 71) { in.getLong(); continue; }
                        if (type == 36) {
                            int start = in.position();
                            while (in.get() != 0) { }
                            if (effects != null && cell == 3)
                                text = new String(bytes, start, in.position() - start - 1, StandardCharsets.ISO_8859_1);
                            continue;
                        }
                        if (type == 50) { in.get(); in.getInt(); in.getInt(); in.getInt(); continue; }
                        int value = in.getInt();
                        if (cell < 3) ints[cell] = value;
                    }
                    if (effects != null)
                        effects[row] = new Effect(ints[0] & 0xffff, Math.max(1, ints[1]), ints[2] == 1, text);
                }
                if (effects != null) return effects;
            }
        }
    }

    /**
     * A Relics-page checkbox. {@code row} is the checkbox's slot, which script 20265 gives as the
     * effect's row in column 10. Only a chosen relic's toggles change; the page draws the others
     * from their defaults.
     */
    static String toggleRelicEffect(Player player, int tier, int option, int row) {
        if (!enabled() || player == null) return null;
        if (tier < 0 || tier >= RELICS.length || option < 0 || option >= RELICS[tier].length) return null;
        Effect[] rows = relicRows(tier, option);
        if (rows == null || row < 0 || row >= rows.length || !rows[row].toggleable) return null;
        if (player.getVarsManager().getBitValue(RELICS[tier][option]) == 0)
            return "Activate " + RELIC_NAMES[tier][option] + " before changing its effects.";
        Effect effect = rows[row];
        int next = player.getVarsManager().getBitValue(effect.varbit) == TOGGLE_ON ? TOGGLE_OFF : TOGGLE_ON;
        Native950ArchaeologyUi.varbit(player, effect.varbit, next);
        remember(player);
        return RELIC_NAMES[tier][option] + ": " + (next == TOGGLE_ON ? "enabled" : "disabled") + " - " + effect.text;
    }

    /** Varbit and state of every toggle on the chosen relics, so the save can restore them. */
    private static List<int[]> chosenToggles(Player player) {
        List<int[]> out = new ArrayList<int[]>();
        for (int tier = 0; tier < RELICS.length; tier++)
            for (int option = 0; option < RELICS[tier].length; option++) {
                if (player.getVarsManager().getBitValue(RELICS[tier][option]) == 0) continue;
                Effect[] rows = relicRows(tier, option);
                if (rows == null) continue;
                for (Effect effect : rows) {
                    if (!effect.toggleable) continue;
                    int state = player.getVarsManager().getBitValue(effect.varbit);
                    if (state == TOGGLE_ON || state == TOGGLE_OFF) out.add(new int[] {effect.varbit, state});
                }
            }
        return out;
    }

    private static int smallSmart(java.nio.ByteBuffer in) {
        int peek = in.get(in.position()) & 255;
        return peek < 128 ? in.get() & 255 : (in.getShort() & 0xffff) - 0x8000;
    }

    /** A relic claimed with only its first varbit is completed, so the Relics page shows it as chosen. */
    private static void completeRelics(Player player) {
        for (int tier = 0; tier < RELICS.length; tier++) {
            boolean any = false;
            for (int option = 0; option < RELICS[tier].length; option++) {
                if (player.getVarsManager().getBitValue(RELICS[tier][option]) == 0) continue;
                any = true;
                int[] effect = relicEffect(tier, option);
                for (int i = 0; i < effect.length; i += 2)
                    if (player.getVarsManager().getBitValue(effect[i]) < effect[i + 1])
                        Native950ArchaeologyUi.varbit(player, effect[i], effect[i + 1]);
            }
            if (any) Native950LeagueRelics.applyTierPassives(player, tier);
        }
    }

    /** True when this completion bit belongs to an action that also names a skill. */
    private static boolean actionTask(int varbit) {
        for (LevelTask task : tasks()) if (task.varbit == varbit) return true;
        return false;
    }

    private static List<LevelTask> tasks() {
        List<LevelTask> loaded = tasks;
        if (loaded != null) return loaded;
        synchronized (Native950Leagues.class) {
            if (tasks != null) return tasks;
            List<LevelTask> next = new ArrayList<LevelTask>();
            InputStream in = Native950Leagues.class.getResourceAsStream("/native950/equilibrium-level-tasks.tsv");
            if (in == null) throw new IllegalStateException("Missing equilibrium-level-tasks.tsv");
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.isEmpty() || line.charAt(0) == '#') continue;
                    String[] fields = line.split("\t");
                    String[] reqs = fields[2].split(",");
                    int[] skill = new int[reqs.length], level = new int[reqs.length];
                    for (int i = 0; i < reqs.length; i++) {
                        String[] pair = reqs[i].split(":");
                        skill[i] = Integer.parseInt(pair[0]);
                        level[i] = Integer.parseInt(pair[1]);
                    }
                    next.add(new LevelTask(Integer.parseInt(fields[0]), Integer.parseInt(fields[1]), skill, level));
                }
            } catch (Exception failure) {
                throw new IllegalStateException("Unreadable equilibrium-level-tasks.tsv", failure);
            }
            if (next.size() != 209) throw new IllegalStateException("Expected 209 level tasks, found " + next.size());
            tasks = next;
            return next;
        }
    }

    private static final class Goal {
        final int achievement, varbit, points;
        final String rule;
        Goal(int achievement, int varbit, int points, String rule) {
            this.achievement = achievement; this.varbit = varbit; this.points = points; this.rule = rule;
        }
    }

    private static List<Goal> goals() {
        List<Goal> loaded = goalRows;
        if (loaded != null) return loaded;
        synchronized (Native950Leagues.class) {
            if (goalRows != null) return goalRows;
            List<Goal> next = new ArrayList<Goal>();
            for (String line : GOAL_ROWS) {
                String[] fields = line.split("\t");
                int achievement = Integer.parseInt(fields[0]);
                int worth = Integer.parseInt(fields[2]);
                next.add(new Goal(achievement, Integer.parseInt(fields[1]), worth, fields[3]));
                TASK_POINTS.put(achievement, worth);
            }
            goalRows = next;
            return next;
        }
    }

    private static final class AchievementTask {
        final int varbit, points;
        AchievementTask(int varbit, int points) { this.varbit = varbit; this.points = points; }
    }

    private static Map<Integer, Integer> achievementVarbits() {
        achievementTasks();
        return achievementVarbits;
    }

    private static List<AchievementTask> achievementTasks() {
        List<AchievementTask> loaded = achievementTasks;
        if (loaded != null) return loaded;
        synchronized (Native950Leagues.class) {
            if (achievementTasks != null) return achievementTasks;
            List<AchievementTask> next = new ArrayList<AchievementTask>();
            Map<Integer, Integer> byAchievement = new HashMap<Integer, Integer>();
            InputStream in = Native950Leagues.class.getResourceAsStream("/native950/equilibrium-achievement-tasks.tsv");
            if (in == null) throw new IllegalStateException("Missing equilibrium-achievement-tasks.tsv");
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.isEmpty() || line.charAt(0) == '#') continue;
                    String[] fields = line.split("\t");
                    int achievement = Integer.parseInt(fields[0]);
                    int varbit = Integer.parseInt(fields[1]);
                    int worth = Integer.parseInt(fields[2]);
                    next.add(new AchievementTask(varbit, worth));
                    byAchievement.put(achievement, varbit);
                    TASK_POINTS.put(achievement, worth);
                }
            } catch (Exception failure) {
                throw new IllegalStateException("Unreadable equilibrium-achievement-tasks.tsv", failure);
            }
            if (next.isEmpty()) throw new IllegalStateException("No achievement league tasks");
            achievementVarbits = byAchievement;
            achievementTasks = next;
            return next;
        }
    }

    private static final class AreaTask {
        final int achievement, varbit, locality, tier, category;
        AreaTask(int achievement, int varbit, int locality, int tier, int category) {
            this.achievement = achievement; this.varbit = varbit; this.locality = locality;
            this.tier = tier; this.category = category;
        }
    }

    private static Integer areaVarbit(int achievement) {
        for (AreaTask task : areaTasks()) if (task.achievement == achievement) return task.varbit;
        return null;
    }

    private static List<AreaTask> areaTasks() {
        List<AreaTask> loaded = areaRows;
        if (loaded != null) return loaded;
        synchronized (Native950Leagues.class) {
            if (areaRows != null) return areaRows;
            List<AreaTask> next = new ArrayList<AreaTask>();
            InputStream in = Native950Leagues.class.getResourceAsStream("/native950/equilibrium-area-tasks.tsv");
            if (in == null) throw new IllegalStateException("Missing equilibrium-area-tasks.tsv");
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.isEmpty() || line.charAt(0) == '#') continue;
                    String[] fields = line.split("\t");
                    next.add(new AreaTask(Integer.parseInt(fields[0]), Integer.parseInt(fields[1]),
                            Integer.parseInt(fields[2]), Integer.parseInt(fields[3]), Integer.parseInt(fields[4])));
                }
            } catch (Exception failure) {
                throw new IllegalStateException("Unreadable equilibrium-area-tasks.tsv", failure);
            }
            if (next.isEmpty()) throw new IllegalStateException("No area league tasks");
            for (AreaTask task : next) {
                if (TASK_POINTS.containsKey(task.achievement)) continue;
                for (LevelTask level : tasks())
                    if (level.varbit == task.varbit) TASK_POINTS.put(task.achievement, level.points);
            }
            areaRows = next;
            return next;
        }
    }
}
