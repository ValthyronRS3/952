package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.content.Pots;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * The easy Global league tasks: each one finishes when the named action happens.
 * A skill level listed beside the task does not finish it. Counters are the cache's own completion
 * steps, so the task list can show the running total.
 */
public final class Native950LeaguesGlobal {
    private static final int LOGS = 1511, OAK = 1521, SHRIMP = 317, ANCHOVY = 321, HERRING = 345;
    private static final int GUAM = 199, TARROMIN = 203;
    private static final int COOKED_SHRIMP = 315, COOKED_MEAT = 2142, COOKED_CHICKEN = 2140;
    private static final int CABBAGE = 1965, ONION = 1957, BAKED_POTATO = 6701;
    private static final int CLUE_TAG = 323, EASY_CLUE_TAG = 324, CLUE_COUNT_TAG = 326, MEDIUM_CLUE_TAG = 328, HARD_CLUE_TAG = 333, ELITE_CLUE_TAG = 338, MASTER_CLUE_TAG = 342;
    private static final int[] ELEGANT_TOP = {10400, 10404, 10408, 10412, 10416, 10420, 10424, 10428, 10432, 10436};
    private static final int[] ELEGANT_LEGS = {10402, 10406, 10410, 10414, 10418, 10422, 10426, 10430, 10434, 10438};
    private static final Object PRAYER_SEEN = new Object();
    /** Raw fish from the cooking table. Meat, pies and sinew are not in this list. */
    private static final int[] FISH = {
            3142, 3150, 317, 321, 327, 331, 335, 341, 345, 349, 353, 359, 363, 371, 377, 383, 389, 395,
            2148, 3379, 5001, 7944, 7989, 7991, 7993, 10138, 13435, 15264, 15270, 19947, 21520, 30076,
            34727, 40287, 40289, 40291, 42249, 42256, 42265, 51306, 55302, 60684};
    /** Shared easy-casket rewards: the general clue collection, not the unique or common tables. */
    private static final int[] GENERAL = {
            3827, 3828, 3829, 3830, 3831, 3832, 3833, 3834, 3835, 3836, 3837, 3838,
            7329, 7330, 7331, 10326, 10327, 10476, 19152, 19157, 19162,
            19467, 19475, 19476, 19477, 19478, 19479, 19480,
            19600, 19601, 19602, 19603, 19604, 19605, 19606, 19607, 19608, 19609, 19610, 19611,
            19621, 19623, 35450, 41801, 41802, 41803, 41804, 41815};
    private static final Set<Integer> POTIONS = new HashSet<>(), ATTACK = new HashSet<>(), NECROMANCY = new HashSet<>();
    private static final Set<Integer> BOMBS = new HashSet<>(Arrays.asList(
            48951, 48952, 48953, 48954, 48955, 48956, 48957, 48958, 48959));
    private static final Set<Integer> POWERBURSTS = new HashSet<>(Arrays.asList(
            49055, 49063, 49071, 49087, 49095, 49103, 49104, 49105, 49106, 49107, 49108,
            49111, 49112, 49113, 49114, 50880, 50888, 50889));
    /** Sections of the Anachronia course finished at least once. Bits 0 and 6 are the level 30 pair. */
    private static final int ANACHRONIA_TAG = 348, RAKSHA_TAG = 349, MOLE_TAG = 351, VORAGO_TAG = 352;
    /** Private counters for the multi-id Black Stone Dragon and Ambassador tasks. */
    private static final int BLACK_STONE_TAG = 353, AMBASSADOR_TAG = 354;
    /** Private counters for multi-id boss repeats. A byte holds the longest of these (100). */
    private static final int GREGOROVIC_TAG = 356, HELWYR_TAG = 357, VINDICTA_TAG = 358, SEIRYU_TAG = 359;
    private static final int AMASCUT_TAG = 360, NAKATRA_TAG = 361, ZEMOUREGAL_TAG = 362;
    /** Goblins killed inside Goblin Village toward the next raider boss. Reset when one spawns. */
    private static final int GOBLIN_VILLAGE_TAG = 363;
    private static final String GOBLIN_BOSS = "native950-goblin-boss";
    private static final int[] GOBLIN_BOSSES = {15953, 15954, 15955};
    private static final Set<Integer> PRAYER = new HashSet<>(), SUPER_ATTACK = new HashSet<>(), FOUR_DOSE = new HashSet<>();
    private static final Set<Integer> ANTIFIRE = new HashSet<>();
    /** Free-to-play lodestone network components. A members stone is not one of these. */
    private static final int[] FREE_LODESTONES = {10, 12, 14, 15, 16, 17, 18, 20, 21, 33};
    static {
        Arrays.sort(FISH);
        Arrays.sort(GENERAL);
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                Native950LeaguesGlobal.class.getResourceAsStream("/native950/herblore-doses-950.tsv"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] row = line.split("\t");
                if (row.length < 5) continue;
                String family = row[0].toLowerCase(Locale.ROOT);
                String[] doses = row[4].split(",");
                for (String token : doses) {
                    int id = Integer.parseInt(token.trim());
                    POTIONS.add(id);
                    if (family.equals("attack")) ATTACK.add(id);
                    if (family.equals("necromancy")) NECROMANCY.add(id);
                    if (family.equals("prayer")) PRAYER.add(id);
                    if (family.equals("super attack")) SUPER_ATTACK.add(id);
                    if (family.equals("antifire")) ANTIFIRE.add(id);
                }
                if (row[1].equalsIgnoreCase("vial") && "4".equals(row[2]) && doses.length >= 4)
                    FOUR_DOSE.add(Integer.parseInt(doses[doses.length - 1].trim()));
            }
        } catch (Exception failure) {
            throw new ExceptionInInitializerError(failure);
        }
    }

    private Native950LeaguesGlobal() { }

    /** One successful chop. Extra logs from one swing still count as that one tree. */
    public static void chopped(Player player, int log, int quantity) {
        if (log <= 0 || quantity <= 0) return;
        add(player, 4237, 1);
        add(player, 4238, 1);
        add(player, 4239, 1);
        if (log == LOGS) { add(player, 4240, 1); add(player, 4241, 1); }
        if (log == OAK) add(player, 4242, 1);
        if (log == 1519) add(player, 4243, 1);
        if (log == 24121 && player != null && wilderness(player.getX(), player.getY(), player.getPlane()))
            add(player, 4808, 1);
        if (player != null && tirannwn(player.getX(), player.getY(), player.getPlane())) {
            if (log == 1513) add(player, 4771, 1);
            if (log == 29556) add(player, 4781, 1);
        }
        if (log == 10810) add(player, 4178, 1);
    }

    /** One log lit on a fire. */
    public static void burnedLog(Player player, int log) {
        if (log <= 0) return;
        add(player, 4244, 1);
        add(player, 4245, 1);
        add(player, 4246, 1);
        add(player, 4247, 1);
        if (log == 1519) add(player, 4403, 1);
        if (log == 1517) add(player, 4404, 1);
        if (log == 1515) add(player, 4471, 1);
        if (log == 1513) add(player, 4524, 1);
        if (log == 29556) add(player, 4525, 1);
        if (log == 21600) add(player, 4728, 1);
        if (log == 1513 || log == 40338) Native950MasterClues.skill(player, Native950MasterClues.BURN_MAGIC);
        if (log == 29556) Native950MasterClues.skill(player, Native950MasterClues.BURN_ELDER);
    }

    /** Food that burned on a range or a fire, including meat burned on purpose. */
    public static void burnedFood(Player player) { add(player, 4254, 1); }

    /** Runes taken from an altar. Combination runes are mist, dust, mud, smoke, steam and lava. */
    public static void crafted(Player player, int rune, int amount) {
        if (amount <= 0) return;
        add(player, 4390, amount);
        add(player, 4391, amount);
        add(player, 4392, amount);
        if (rune >= 4694 && rune <= 4699) add(player, 4389, 1);
        if (rune == 58450) add(player, 4084, amount);
        if (rune == 560) add(player, 4751, amount);
        if (rune == 9075) add(player, 4164, amount);
        if (rune == 566) claim(player, 4149);
    }

    /** One fishing catch. {@code amount} is how many of that fish landed. */
    public static void fished(Player player, int fish, int amount) {
        if (fish <= 0 || amount <= 0) return;
        add(player, 4255, 1);
        add(player, 4256, 1);
        add(player, 4257, 1);
        if (fish == SHRIMP) { add(player, 4248, 1); add(player, 4249, amount); }
        if (fish == ANCHOVY) add(player, 4250, 1);
        if (fish == HERRING) add(player, 4251, 1);
        if (fish == 349) add(player, 4379, amount);
        if (fish == 377) add(player, 4376, amount);
        if (fish == 331) add(player, 4378, amount);
        if (fish == 371) add(player, 4377, amount);
        if (fish == 383) add(player, 4458, amount);
        if (fish == 15264) claim(player, 4516);
        if (fish == 15270) add(player, 4513, amount);
        if (fish == 35721 || fish == 35722 || fish == 35723) claim(player, 5082);
        if (fish == 40295) claim(player, 4134);
        if (fish == 383 && player != null && player.getPlane() == 0 && player.getX() >= 3467 && player.getX() <= 3498
                && player.getY() >= 3173 && player.getY() <= 3203)
            add(player, 4729, amount);
    }

    /** One bone buried. Ashes are scattered, so they are not this task. */
    public static void buried(Player player, int item) {
        add(player, 4258, 1);
        add(player, 4259, 1);
        if (item == 534) add(player, 4383, 1);
        if (item == 536) add(player, 4384, 1);
        if (item == 18832) claim(player, 4116);
    }

    /** A prayer just switched on. Soul Split is the curse; the normal book does not have it. */
    public static void prayed(Player player) {
        if (player == null || player.getPrayer() == null) return;
        if (player.getPrayer().isAncientCurses()) {
            if (player.getPrayer().usingPrayer(1, 30)) add(player, 4518, 1);
            return;
        }
        if (player.getPrayer().usingPrayer(0, Native950PrayerTiers.THICK_SKIN)) add(player, 4260, 1);
        int level = player.getSkills().getLevel(Skills.PRAYER);
        boolean strength = player.getPrayer().usingPrayer(0, Native950PrayerTiers.BURST_OF_STRENGTH) && level >= 13;
        boolean reflexes = player.getPrayer().usingPrayer(0, Native950PrayerTiers.CLARITY_OF_THOUGHT) && level >= 16;
        if (strength && reflexes) add(player, 4333, 1);
        if (player.getPrayer().usingPrayer(0, 13)) add(player, 4385, 1);
    }

    /** Material added to a compost bin. */
    public static void composted(Player player) { add(player, 4278, 1); }

    /** One hunter creature, including an impling. */
    public static void hunted(Player player) { add(player, 4338, 1); add(player, 4339, 1); add(player, 4340, 1); }

    /** One green salamander taken from a net trap. */
    public static void salamander(Player player, String creature) {
        if (creature != null && creature.equalsIgnoreCase("Green salamander")) add(player, 4718, 1);
        if (creature != null && creature.equalsIgnoreCase("Black salamander")) add(player, 4799, 1);
        if (creature != null && creature.equalsIgnoreCase("Azure skillchompa")) add(player, 4189, 1);
        if (player != null && isafdar(player.getX(), player.getY(), player.getPlane())) {
            if (creature != null && creature.equalsIgnoreCase("Pawya")) add(player, 4755, 1);
            if (creature != null && creature.equalsIgnoreCase("Grenwall")) add(player, 4769, 1);
            if (creature != null && creature.equalsIgnoreCase("Crystal skillchompa")) add(player, 5080, 1);
        }
    }

    /** One impling caught. A baby impling also finishes its own task. */
    public static void impling(Player player, String name) {
        add(player, 4335, 1);
        add(player, 4336, 1);
        add(player, 4337, 1);
        if (name == null) return;
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.startsWith("baby")) add(player, 4334, 1);
        if (lower.contains("gourmet")) add(player, 4386, 1);
        if (lower.contains("spirit")) add(player, 4460, 1);
        if (lower.contains("dragon")) add(player, 4519, 1);
        if (lower.contains("kingly")) add(player, 4520, 1);
        if (lower.equals("crystal impling")) claim(player, 4778);
    }

    /** A free sample taken from a shop. */
    public static void freeItem(Player player) { add(player, 4286, 1); }

    /** One grimy herb cleaned, by hand, by Zahur, by the cape, or as it was harvested. */
    public static void cleaned(Player player, int grimy, int amount) {
        if (grimy <= 0 || amount <= 0 || Native950Production.cleaning(grimy) == null) return;
        add(player, 4301, amount);
        add(player, 4302, amount);
        add(player, 4303, amount);
        add(player, 4304, amount);
        if (grimy == GUAM) add(player, 4299, amount);
        if (grimy == TARROMIN) add(player, 4300, amount);
        if (grimy == 207) add(player, 4362, amount);
        if (grimy == 211) add(player, 4363, amount);
        if (grimy == 215) add(player, 4436, amount);
        if (grimy == 2485) add(player, 4437, amount);
        if (grimy == 217) add(player, 4438, amount);
        if (grimy == 48243) add(player, 4439, amount);
    }

    /** One unburnt item taken off a range or a fire. */
    public static void cooked(Player player, int raw, int product) {
        if (product == COOKED_SHRIMP || product == COOKED_MEAT || product == COOKED_CHICKEN) {
            add(player, 4252, 1);
            add(player, 4253, 1);
        }
        if (Arrays.binarySearch(FISH, raw) >= 0) { add(player, 4320, 1); add(player, 4321, 1); add(player, 4322, 1); }
        if (product == 2309) add(player, 4323, 1);
        if (product == 2301) add(player, 4380, 1);
        if (product == 2003) add(player, 4381, 1);
        if (product == 1897) add(player, 4382, 1);
        if ((product == 3228 || product == 7223) && player != null
                && tirannwn(player.getX(), player.getY(), player.getPlane()))
            claim(player, 4744);
        if (raw == 383 || raw == 15270 || raw == 42249) Native950MasterClues.skill(player, Native950MasterClues.COOK);
    }

    /** Food eaten from the backpack. A topped potato is not the plain baked potato. */
    public static void eaten(Player player, int item) {
        if (item == CABBAGE) add(player, 4281, 1);
        if (item == ONION) add(player, 4283, 1);
        if (item == BAKED_POTATO) add(player, 4282, 1);
    }

    /** A dose drunk. Only the ordinary strength potion counts, not a super or a grand dose. */
    public static void drank(Player player, Pots.Pot potion) {
        if (potion == Pots.Pot.STRENGTH_POTION || potion == Pots.Pot.STRENGTH_FLASK) add(player, 4296, 1);
    }

    /** A potion mixed. Guthix rest is the four ordinary doses, not the super. */
    public static void brewed(Player player, int item, int amount) {
        if (amount > 0 && (item == 4417 || item == 4419 || item == 4421 || item == 4423)) add(player, 4160, 1);
    }

    /** One lap of any agility course. */
    public static void lapped(Player player) { add(player, 4309, 1); add(player, 4310, 1); add(player, 4311, 1); add(player, 4312, 1); }

    /** One Slayer task finished. Being assigned a task does not count. */
    public static void slayer(Player player) {
        add(player, 4341, 1);
        add(player, 4342, 1);
        add(player, 4343, 1);
        add(player, 4344, 1);
    }

    /** One Reaper assignment turned in. Being given the assignment does not count. */
    public static void reaper(Player player) {
        if (player == null) return;
        add(player, 4463, 1);
        add(player, 4464, 1);
        add(player, 4465, 1);
    }

    /** A master Treasure Trail finished. Lower tiers do not call this. */
    public static void masterClue(Player player) {
        add(player, 4477, 1);
        add(player, 4478, 1);
        add(player, 4479, 1);
        anyClue(player);
    }

    /** An elite Treasure Trail finished. Easy, medium and hard clues do not call this. */
    public static void eliteClue(Player player) {
        add(player, 4473, 1);
        add(player, 4474, 1);
        add(player, 4475, 1);
        anyClue(player);
    }

    /** A hard Treasure Trail finished. Easy and medium clues do not call this. */
    public static void hardClue(Player player) {
        add(player, 4415, 1);
        add(player, 4416, 1);
        add(player, 4417, 1);
        anyClue(player);
    }

    /** A medium Treasure Trail finished. Easy clues do not call this. */
    public static void mediumClue(Player player) {
        add(player, 4411, 1);
        add(player, 4412, 1);
        add(player, 4413, 1);
        add(player, 4414, 1);
        anyClue(player);
    }

    /** An easy Treasure Trail finished. */
    public static void easyClue(Player player) {
        add(player, 4352, 1);
        add(player, 4353, 1);
        add(player, 4354, 1);
        anyClue(player);
    }

    /** One finished clue of any tier this world can complete. Five hundred is a later task. */
    private static void anyClue(Player player) {
        if (player == null) return;
        byte[] raw = Native950FeatureState.stored(player).get(CLUE_COUNT_TAG);
        int count = raw == null || raw.length < 2 ? 0 : ((raw[0] & 255) << 8) | (raw[1] & 255);
        if (count >= 250) return;
        count++;
        try { Native950FeatureState.put(player, CLUE_COUNT_TAG, new byte[]{(byte) (count >>> 8), (byte) count}); }
        catch (IllegalArgumentException full) { return; }
        boolean claimed = false;
        if (count >= 100 && Native950Leagues.claimAchievement(player, 437)) claimed = true;
        if (count >= 250 && Native950Leagues.claimAchievement(player, 438)) claimed = true;
        if (claimed) Native950Leagues.recount(player);
    }

    /** A spell teleport that paid a law rune. A lodestone does not count. */
    public static void lawTeleport(Player player) { add(player, 4388, 1); }

    /** A Wave spell that was actually cast. Selecting it does not count. */
    public static void wave(Player player, String spell) {
        if (spell != null && spell.endsWith(" Wave")) add(player, 4470, 1);
    }

    /** An elemental Surge spell that was actually cast. The movement ability does not count. */
    public static void surgeSpell(Player player, String spell) {
        if ("Air Surge".equals(spell) || "Water Surge".equals(spell) || "Earth Surge".equals(spell) || "Fire Surge".equals(spell))
            add(player, 4523, 1);
    }

    /** Crumble Undead, after its runes were paid. */
    public static void crumbleUndead(Player player, String spell) {
        if ("Crumble Undead".equals(spell) && Native950Leagues.claimAchievement(player, 4087)) Native950Leagues.recount(player);
    }

    /** A demonic throne built at a furniture workbench. */
    public static void demonicThrone(Player player) { add(player, 4200, 1); }

    /** A base level from experience. A temporary boost does not count. */
    public static void levelled(Player player, int skill) {
        if (player == null) return;
        if (reached(player, skill) || experienced(player, skill)) Native950Leagues.recount(player);
    }

    /** Every listed level, once, for a character who already has the experience. */
    public static void levels(Player player) {
        if (player == null) return;
        boolean claimed = false;
        for (int skill = 0; skill < Skills.SKILL_COUNT; skill++)
            claimed |= reached(player, skill) || experienced(player, skill);
        if (claimed) Native950Leagues.recount(player);
    }

    private static boolean reached(Player player, int skill) {
        int level = player.getSkills().getLevelForXp(skill);
        boolean claimed = false;
        if (skill == Skills.ATTACK && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2426);
        if (skill == Skills.DEFENCE && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2449);
        if (skill == Skills.HITPOINTS && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2437);
        if (skill == Skills.COOKING && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2501);
        if (skill == Skills.CRAFTING && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2516);
        if (skill == Skills.CRAFTING && level >= 110) claimed |= Native950Leagues.claimAchievement(player, 3183);
        if (skill == Skills.AGILITY && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2239);
        if (skill == Skills.CONSTRUCTION && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2485);
        if (skill == Skills.DUNGEONEERING && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2557);
        if (skill == Skills.DUNGEONEERING && level >= 120) claimed |= Native950Leagues.claimAchievement(player, 2560);
        if (skill == Skills.DIVINATION && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2540);
        if (skill == Skills.FARMING && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2584);
        if (skill == Skills.FARMING && level >= 120) claimed |= Native950Leagues.claimAchievement(player, 2587);
        if (skill == Skills.FIREMAKING && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2658);
        if (skill == Skills.FIREMAKING && level >= 110) claimed |= Native950Leagues.claimAchievement(player, 3187);
        if (skill == Skills.FISHING && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2671);
        if (skill == Skills.FLETCHING && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2692);
        if (skill == Skills.FLETCHING && level >= 110) claimed |= Native950Leagues.claimAchievement(player, 3191);
        if (skill == Skills.HERBLORE && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2705);
        if (skill == Skills.HERBLORE && level >= 120) claimed |= Native950Leagues.claimAchievement(player, 2708);
        if (skill == Skills.HUNTER && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2721);
        if (skill == Skills.INVENTION && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2737);
        if (skill == Skills.INVENTION && level >= 120) claimed |= Native950Leagues.claimAchievement(player, 2740);
        if (skill == Skills.MAGIC && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2760);
        if (skill == Skills.MINING && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2780);
        if (skill == Skills.MINING && level >= 110) claimed |= Native950Leagues.claimAchievement(player, 3197);
        if (skill == Skills.NECROMANCY && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 3343);
        if (skill == Skills.NECROMANCY && level >= 120) claimed |= Native950Leagues.claimAchievement(player, 3346);
        if (skill == Skills.PRAYER && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2806);
        if (skill == Skills.RANGE && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2461);
        if (skill == Skills.RUNECRAFTING && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2822);
        if (skill == Skills.RUNECRAFTING && level >= 110) claimed |= Native950Leagues.claimAchievement(player, 3201);
        if (skill == Skills.SLAYER && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2843);
        if (skill == Skills.SLAYER && level >= 120) claimed |= Native950Leagues.claimAchievement(player, 2846);
        if (skill == Skills.SMITHING && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2867);
        if (skill == Skills.SMITHING && level >= 110) claimed |= Native950Leagues.claimAchievement(player, 3203);
        if (skill == Skills.STRENGTH && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2473);
        if (skill == Skills.SUMMONING && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2888);
        if (skill == Skills.THIEVING && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2907);
        if (skill == Skills.WOODCUTTING && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2928);
        if (skill == Skills.WOODCUTTING && level >= 110) claimed |= Native950Leagues.claimAchievement(player, 3209);
        if (skill == Skills.ARCHAEOLOGY && level >= 99) claimed |= Native950Leagues.claimAchievement(player, 2252);
        if (skill == Skills.ARCHAEOLOGY && level >= 120) claimed |= Native950Leagues.claimAchievement(player, 2255);
        return claimed;
    }

    /** Fifty million experience in that skill, and two hundred million in any one skill. */
    private static final int[] FIFTY_MILLION = {
            4547, 4550, 4549, 4548, 4551, 4537, 4552, 4528, 4542, 4533, 4532, 4531, 4529, 4540, 4536,
            4534, 4526, 4541, 4539, 4530, 4538, 4535, 4527, 4553, 4543, 4545, 4544, 4546, 4554};

    /** Experience was committed. Fifty million and two hundred million are checked after the skill total changes. */
    public static void gained(Player player, int skill) {
        if (experienced(player, skill)) Native950Leagues.recount(player);
    }

    public static boolean experienced(Player player, int skill) {
        if (player == null || skill < 0 || skill >= FIFTY_MILLION.length) return false;
        double xp = player.getSkills().getXp(skill);
        boolean claimed = false;
        if (xp >= 50_000_000) claimed = Native950Leagues.claimAchievement(player, FIFTY_MILLION[skill]);
        if (xp >= 200_000_000) claimed |= Native950Leagues.claimAchievement(player, 4560);
        return claimed;
    }

    /** A gilded altar placed in a chapel. A marble altar does not count. */
    public static void gildedAltar(Player player) { add(player, 4181, 1); }

    /** A rope tied onto an unfinished mithril grapple. */
    public static void grappled(Player player) { add(player, 4402, 1); }

    /** A bullseye lantern lit. An oil lamp or a candle does not count. */
    public static void lantern(Player player) { add(player, 4387, 1); }

    /** Every free-to-play lodestone is active. Opening the network does not count. */
    public static void lodestones(Player player) {
        if (player == null) return;
        for (int component : FREE_LODESTONES) {
            Native950Lodestones.Destination stone = Native950Lodestones.byComponent(component);
            if (stone == null || player.getVarsManager().getBitValue(stone.unlockVarbit) < stone.unlockValue) return;
        }
        if (Native950Leagues.claimAchievement(player, 1948)) Native950Leagues.recount(player);
    }

    /** A weapon special that was admitted and paid for. A refused click does not count. */
    public static void specialAttack(Player player) { add(player, 4462, 1); }

    /** The health of a fully grown fruit tree was checked. */
    public static void checkedFruit(Player player) { add(player, 4375, 1); }

    /**
     * One easy clue step solved. The cache task is a Treasure Trail hidey-hole, and this world has
     * none, so the same task finishes when a step of an easy trail is solved.
     */
    public static void clueStep(Player player) { add(player, 443, 1); }

    /**
     * One item taken from an easy reward casket. Unique and common rewards are not the general log.
     * Ten different general rewards finish the task, and the set is kept on the character.
     */
    public static void clueItem(Player player, int item) { clueItem(player, item, 0); }

    /** log 0 keeps easy, medium and hard uniques. log 1 is an elite casket. log 2 is a master casket. */
    static void clueItem(Player player, int item, int log) {
        if (player == null) return;
        if (Arrays.binarySearch(GENERAL, item) >= 0) {
            int count = remember(player, CLUE_TAG, item);
            if (count >= 10) add(player, 4356, 1);
            if (count >= 25) add(player, 4357, 1);
            if (count >= 50) add(player, 4358, 1);
        }
        if (log == 1) {
            if (Native950EliteRewards.unique(item)) {
                int count = remember(player, ELITE_CLUE_TAG, item);
                if (count >= 5) add(player, 4481, 1);
                if (count >= 10) add(player, 4482, 1);
                if (count >= 20) add(player, 4483, 1);
                if (count >= 35) add(player, 4484, 1);
            }
        } else if (log == 2) {
            if (Native950MasterRewards.unique(item)) {
                int count = remember(player, MASTER_CLUE_TAG, item);
                if (count >= 5) add(player, 4485, 1);
                if (count >= 10) add(player, 4486, 1);
                if (count >= 15) add(player, 4487, 1);
                if (count >= 30) add(player, 4488, 1);
            }
        } else {
            if (Native950ClueRewards.easyUnique(item)) {
                int count = remember(player, EASY_CLUE_TAG, item);
                if (count >= 5) add(player, 4419, 1);
                if (count >= 10) add(player, 4420, 1);
                if (count >= 25) add(player, 4421, 1);
                if (count >= 50) add(player, 4422, 1);
            }
            if (Native950MediumRewards.unique(item)) {
                int count = remember(player, MEDIUM_CLUE_TAG, item);
                if (count >= 5) add(player, 4423, 1);
                if (count >= 10) add(player, 4424, 1);
                if (count >= 25) add(player, 4425, 1);
                if (count >= 50) add(player, 4426, 1);
            }
            if (Native950HardRewards.unique(item)) {
                int count = remember(player, HARD_CLUE_TAG, item);
                if (count >= 5) add(player, 4427, 1);
                if (count >= 10) add(player, 4428, 1);
                if (count >= 25) add(player, 4429, 1);
                if (count >= 75) add(player, 4430, 1);
            }
        }
        if (clueShowcase(item)) add(player, 4561, 1);
    }

    /** A dye, a Third Age piece, or a Second Age piece taken from any clue casket. */
    private static boolean clueShowcase(int item) {
        if (item == 33294 || item == 33296 || item == 33298 || item == 36274 || item == 41887) return true;
        for (int id : Native950HardRewards.THIRD) if (id == item) return true;
        for (int id : Native950EliteRewards.DRUIDIC) if (id == item) return true;
        for (int id : Native950MasterRewards.SECOND) if (id == item) return true;
        return false;
    }

    /** Worn gear just changed. A full set is every piece on at once, and an upgraded piece does not count. */
    public static void equipped(Player player) {
        if (player == null) return;
        if (worn(player, Equipment.SLOT_HAT, 1153) && worn(player, Equipment.SLOT_CHEST, 1115)
                && (worn(player, Equipment.SLOT_LEGS, 1067) || worn(player, Equipment.SLOT_LEGS, 1081))
                && worn(player, Equipment.SLOT_SHIELD, 1191))
            add(player, 4348, 1);
        if (worn(player, Equipment.SLOT_HAT, 12936) && worn(player, Equipment.SLOT_CHEST, 1135)
                && worn(player, Equipment.SLOT_LEGS, 1099) && worn(player, Equipment.SLOT_HANDS, 1065))
            add(player, 4349, 1);
        if (worn(player, Equipment.SLOT_HAT, 25845) && worn(player, Equipment.SLOT_CHEST, 25847)
                && worn(player, Equipment.SLOT_LEGS, 25849))
            add(player, 4350, 1);
        if (worn(player, Equipment.SLOT_HAT, 25835) && worn(player, Equipment.SLOT_CHEST, 25837)
                && worn(player, Equipment.SLOT_LEGS, 25839))
            add(player, 4351, 1);
        if (metal(player, 45458, 45462, 45460, 45461, 45465)) add(player, 4394, 1);
        if (metal(player, 45485, 45489, 45487, 45488, 45492)) add(player, 4395, 1);
        if (metal(player, 45512, 45516, 45514, 45515, 45519)) add(player, 4396, 1);
        if (metal(player, 45539, 45543, 45541, 45542, 45546)) add(player, 4397, 1);
        if (metal(player, 45655, 45717, 45686, 45686, 45748)) add(player, 4522, 1);
        if (metal(player, 57265, 57327, 57358, 57358, 57296)) add(player, 4559, 1);
        if (worn(player, Equipment.SLOT_HAT, 45955) || worn(player, Equipment.SLOT_CHEST, 45970)
                || worn(player, Equipment.SLOT_LEGS, 45975) || worn(player, Equipment.SLOT_HANDS, 45960)
                || worn(player, Equipment.SLOT_FEET, 45965))
            add(player, 4105, 1);
        if (worn(player, Equipment.SLOT_HAT, 45955) && worn(player, Equipment.SLOT_CHEST, 45970)
                && worn(player, Equipment.SLOT_LEGS, 45975) && worn(player, Equipment.SLOT_HANDS, 45960)
                && worn(player, Equipment.SLOT_FEET, 45965))
            add(player, 4558, 1);
        if (worn(player, Equipment.SLOT_WEAPON, 49566) || worn(player, Equipment.SLOT_WEAPON, 49568)
                || worn(player, Equipment.SLOT_WEAPON, 49569))
            claim(player, 4077);
        if (worn(player, Equipment.SLOT_WEAPON, 48103) || worn(player, Equipment.SLOT_WEAPON, 51472))
            claim(player, 4074);
        if (worn(player, Equipment.SLOT_WEAPON, 48007) || worn(player, Equipment.SLOT_WEAPON, 48009))
            claim(player, 4082);
        if (wearing(player, 20553) || wearing(player, 20554) || wearing(player, 20555) || wearing(player, 20556) || wearing(player, 20557)
                || wearing(player, 35044) || wearing(player, 35045) || wearing(player, 35046) || wearing(player, 35047) || wearing(player, 35048))
            claim(player, 4450);
        if (wearing(player, 28617) || wearing(player, 28619) || wearing(player, 28621) || wearing(player, 28623))
            claim(player, 4102);
        if ((wearing(player, 25195) || wearing(player, 32280)) && wearing(player, 25196) && wearing(player, 25197)
                && wearing(player, 25198) && wearing(player, 25199))
            claim(player, 4451);
        if (wearing(player, 8844) || wearing(player, 8845) || wearing(player, 8846) || wearing(player, 8847)
                || wearing(player, 8848) || wearing(player, 8849) || wearing(player, 8850) || wearing(player, 20072))
            claim(player, 4090);
        if (wearing(player, 20072)) claim(player, 5015);
        if (named(player, "bandos chestplate") && named(player, "bandos tassets") && named(player, "bandos boots") && named(player, "bandos gloves"))
            claim(player, 4109);
        if (named(player, "armadyl helmet") && named(player, "armadyl chestplate") && named(player, "armadyl chainskirt")
                && named(player, "armadyl boots") && named(player, "armadyl gloves"))
            claim(player, 4110);
        if (named(player, "hood of subjugation") && named(player, "garb of subjugation") && named(player, "gown of subjugation")
                && named(player, "gloves of subjugation") && named(player, "boots of subjugation"))
            claim(player, 4111);
        if (nexArmour(player)) claim(player, 4112);
        if (anyPiece(player, "ahrim's staff", "dharok's greataxe", "guthan's warspear", "karil's crossbow",
                "torag's hammer", "verac's flail", "akrisae's war mace", "linza's hammer"))
            claim(player, 4715);
        if (anyPiece(player, "ahrim's hood", "ahrim's robe top", "ahrim's robe skirt", "dharok's helm", "dharok's platebody",
                "dharok's platelegs", "guthan's helm", "guthan's platebody", "guthan's chainskirt", "karil's coif",
                "karil's top", "karil's skirt", "torag's helm", "torag's platebody", "torag's platelegs", "verac's helm",
                "verac's brassard", "verac's plateskirt", "akrisae's hood", "akrisae's robe top", "akrisae's robe skirt",
                "linza's helm", "linza's cuirass", "linza's greaves", "linza's shield"))
            claim(player, 4716);
        if (piece(player, "salve amulet (e)")) claim(player, 4717);
        if (barrowsSet(player, "ahrim's hood", "ahrim's robe top", "ahrim's robe skirt", "ahrim's staff")) claim(player, 4722);
        if (barrowsSet(player, "dharok's helm", "dharok's platebody", "dharok's platelegs", "dharok's greataxe")) claim(player, 4723);
        if (barrowsSet(player, "guthan's helm", "guthan's platebody", "guthan's chainskirt", "guthan's warspear")) claim(player, 4724);
        if (barrowsSet(player, "torag's helm", "torag's platebody", "torag's platelegs", "torag's hammer")) claim(player, 4725);
        if (barrowsSet(player, "verac's helm", "verac's brassard", "verac's plateskirt", "verac's flail")) claim(player, 4726);
        if (barrowsSet(player, "karil's coif", "karil's top", "karil's skirt", "karil's crossbow")) claim(player, 4727);
        if (barrowsSet(player, "linza's helm", "linza's cuirass", "linza's greaves", "linza's hammer", "linza's shield")) claim(player, 4736);
        if (barrowsSet(player, "akrisae's hood", "akrisae's robe top", "akrisae's robe skirt", "akrisae's war mace")) claim(player, 4737);
        if (piece(player, "noxious scythe")) claim(player, 4733);
        if (piece(player, "noxious staff")) claim(player, 4734);
        if (piece(player, "noxious longbow")) claim(player, 4735);
        if (piece(player, "malevolent kiteshield")) claim(player, 4738);
        if (piece(player, "merciless kiteshield")) claim(player, 4739);
        if (piece(player, "vengeful kiteshield")) claim(player, 4740);
        if (slayerHelmet(player)) claim(player, 4461);
        if (anyPiece(player, "chaotic rapier", "chaotic longsword", "chaotic maul", "chaotic staff", "chaotic crossbow",
                "chaotic claw", "chaotic spear", "chaotic kiteshield"))
            claim(player, 4814);
        if (piece(player, "saradomin cape") || piece(player, "guthix cape") || piece(player, "zamorak cape"))
            claim(player, 4792);
        if (piece(player, "statius's warhammer")) claim(player, 4798);
        if (piece(player, "hellfire bow")) claim(player, 4806);
        if (piece(player, "eldritch crossbow")) claim(player, 4820);
        if (anyPiece(player, "arcane spirit shield", "divine spirit shield", "elysian spirit shield", "spectral spirit shield"))
            claim(player, 4821);
        if (anyPiece(player, "ruinous rapier", "ruinous maul", "ruinous staff", "ruinous crossbow"))
            claim(player, 5087);
        if (piece(player, "iban's staff")) claim(player, 4754);
        if (piece(player, "crystal bow")) claim(player, 4768);
        if (piece(player, "crystal halberd")) claim(player, 4766);
        if (piece(player, "crystal shield")) claim(player, 4767);
        if (piece(player, "dark bow")) claim(player, 4764);
        if (piece(player, "blightbound crossbow")) claim(player, 5085);
        if (anyPiece(player, "berserker ring", "warrior ring", "seers' ring", "archers' ring")) claim(player, 4184);
        if (piece(player, "granite shield")) claim(player, 4171);
        if (piece(player, "helm of neitiznot")) claim(player, 4169);
        if (piece(player, "omni guard")) claim(player, 4692);
        if (piece(player, "soulbound lantern")) claim(player, 4693);
        if (piece(player, "khopesh of the kharidian")) claim(player, 5021);
        if (piece(player, "khopesh of tumeken") || piece(player, "khopesh of elidinis")) claim(player, 5022);
        if (hide(player, 12943, 2499, 2493, 2487)) add(player, 4398, 1);
        if (hide(player, 12950, 2501, 2495, 2489)) add(player, 4399, 1);
        if (robes(player, 25825, 25827, 25831)) add(player, 4400, 1);
        if (robes(player, 4089, 4091, 4093)) add(player, 4401, 1);
        if (robes(player, 10051, 10049, 10047) || robes(player, 10045, 10043, 10041) || robes(player, 10039, 10037, 10035))
            add(player, 4172, 1);
        if (oneOf(player, Equipment.SLOT_CHEST, ELEGANT_TOP) && oneOf(player, Equipment.SLOT_LEGS, ELEGANT_LEGS))
            add(player, 4431, 1);
        if (hide(player, 12957, 2503, 2497, 2491)) add(player, 4468, 1);
        if (hide(player, 24388, 24382, 24379, 24376)) add(player, 4469, 1);
        if (metal(player, 46591, 46617, 46604, 46604, 46630)) add(player, 4466, 1);
        if (oneOf(player, Equipment.SLOT_HAT, new int[]{46383, 46385})
                && oneOf(player, Equipment.SLOT_CHEST, new int[]{46435, 46437})
                && oneOf(player, Equipment.SLOT_LEGS, new int[]{46409, 46411})
                && oneOf(player, Equipment.SLOT_SHIELD, new int[]{46461, 46463}))
            add(player, 4467, 1);
        if (worn(player, Equipment.SLOT_FEET, 21787)) add(player, 4803, 1);
        if (worn(player, Equipment.SLOT_FEET, 21790)) add(player, 4804, 1);
        if (worn(player, Equipment.SLOT_FEET, 21793)) add(player, 4805, 1);
        Item hat = player.getEquipment().getItem(Equipment.SLOT_HAT);
        if (hat != null && name(hat.getId()).endsWith("dragon mask")) add(player, 4433, 1);
        Item weapon = player.getEquipment().getItem(Equipment.SLOT_WEAPON);
        int held = weapon == null ? -1 : weapon.getId();
        if (held == 9177) add(player, 4365, 1);
        if (held == 851) add(player, 4366, 1);
        if (held == 857) add(player, 4440, 1);
        if (held == 861) add(player, 4441, 1);
        if (held == 10280 || held == 10282 || held == 10284 || held == 4827) add(player, 4432, 1);
        if (held == 1393 || held == 1395 || held == 1397 || held == 1399 || held == 41885) add(player, 4405, 1);
        if (held == 1401 || held == 1403 || held == 1405 || held == 1407 || held == 3054 || held == 6563 || held == 11738)
            add(player, 4406, 1);
        Native950LeaguesDraynor.outfit(player);
        Native950LeaguesVarrock.equipped(player);
    }

    /** One rock emptied. Ten copper or tin counts the ore; five times counts the swings. Clay is not an ore. */
    public static void mined(Player player, int item, int quantity) {
        if (quantity <= 0) return;
        String name = name(item);
        if (name.equals("copper ore")) { add(player, 4226, 1); add(player, 4227, quantity); }
        if (name.equals("tin ore")) { add(player, 4228, 1); add(player, 4229, quantity); }
        if (name.equals("clay")) add(player, 4233, 1);
        if (name.endsWith("ore")) { add(player, 4234, 1); add(player, 4235, 1); add(player, 4236, 1); }
        if (name.equals("orichalcite ore")) add(player, 4453, quantity);
        if (name.equals("drakolith")) add(player, 4454, quantity);
        if (name.equals("necrite ore")) add(player, 4455, quantity);
        if (name.equals("phasmatite")) { add(player, 4456, quantity); add(player, 4719, quantity); }
        if (name.equals("mithril ore")) add(player, 4371, quantity);
        if (name.equals("adamantite ore")) add(player, 4372, quantity);
        if (name.equals("runite ore")) add(player, 4373, quantity);
        if (name.equals("banite ore")) add(player, 4505, quantity);
        if (name.equals("dark animica") || name.equals("light animica")) add(player, 4506, quantity);
        if (primalOre(name)) add(player, 4817, quantity);
        if (player != null && name.equals("soft clay") && Native950CrystalTools.inPrifddinas(player))
            add(player, 4756, quantity);
        if (player != null && name.equals("light animica") && isafdar(player.getX(), player.getY(), player.getPlane()))
            add(player, 4780, quantity);
    }

    /** Ore taken with a rune pickaxe. Clay is not ore, and a lower pickaxe does not count. */
    public static void runePick(Player player, int ore, int pickaxe) {
        if (pickaxe != 45548 && pickaxe != 46942 && pickaxe != 46945 && pickaxe != 46948 && pickaxe != 20785) return;
        if (!name(ore).endsWith("ore")) return;
        add(player, 4370, 1);
    }

    /** One fletching product. Shafts and the oak shortbow finish on the first one; bronze bolts add up to 50. */
    public static void fletched(Player player, int item, int amount) {
        if (amount <= 0) return;
        String name = name(item);
        if (name.equals("shaft")) {
            add(player, 4306, 1);
            add(player, 4307, amount);
            if (amount >= 35) add(player, 4446, 1);
        }
        if (name.equals("oak shortbow (unstrung)")) add(player, 4305, 1);
        if (name.equals("bronze bolts")) add(player, 4308, amount);
        if (item == 886) add(player, 4368, amount);
        if (item == 9140) add(player, 4369, amount);
        if (item == 62) add(player, 4367, amount);
        if (item == 68) add(player, 4443, amount);
        if (item == 9452) add(player, 4444, amount);
        if (item == 890) add(player, 4447, amount);
        if (item == 892) add(player, 4448, amount);
        if (item == 9342) add(player, 4449, amount);
        if (item == 9185) add(player, 4445, 1);
        if (item == 4160 || item == 13280) add(player, 4442, 1);
        if (item == 25483) add(player, 4494, amount);
        if (item == 47549) add(player, 4495, amount);
        if (item == 29736) add(player, 4496, amount);
        if (item == 58253) add(player, 4500, 1);
        if (item == 58036) add(player, 4499, amount);
        if (item == 811) add(player, 4501, amount);
        if (item == 53043 || item == 53055 || item == 53060 || item == 53065) claim(player, 4086);
    }

    /** Herbs taken from a patch, counted before an outfit cleans them. */
    public static void harvested(Player player, int grimy, int amount) {
        if (amount <= 0) return;
        if (grimy == 201) add(player, 4318, amount);
        if (grimy == 203) add(player, 4319, amount);
        if (grimy == 207) add(player, 4364, amount);
        if (grimy == 213) add(player, 4457, amount);
        if (grimy == 2485) add(player, 4508, amount);
        if (grimy == 21626) add(player, 4509, amount);
        if (grimy == 48582) add(player, 4511, amount);
        if (grimy == 58971) add(player, 4512, amount);
        if (grimy == 48243) claim(player, 4075);
    }

    /** One wisp harvest that actually gave a memory. A double memory is still one harvest. */
    public static void memory(Player player) { add(player, 4264, 1); add(player, 4265, 1); add(player, 4266, 1); }

    /** Produce handed to a tool leprechaun and returned as notes. */
    public static void noted(Player player) { add(player, 4279, 1); }

    /** A kill the player was credited for. */
    public static void killed(Player player, NPC npc) {
        if (npc == null) return;
        if (npc.getId() == 15953 || npc.getId() == 15954 || npc.getId() == 15955) {
            claim(player, 323);
            player.getTemporaryAttributtes().remove(GOBLIN_BOSS);
        }
        villageGoblin(player, npc);
        String creature = npc.getName() == null ? "" : npc.getName().toLowerCase(Locale.ROOT);
        if (creature.equals("werewolf") && morytania(npc.getX(), npc.getY(), npc.getPlane())) claim(player, 4708);
        if ((npc.getId() == 1220 || npc.getId() == 1223) && morytania(npc.getX(), npc.getY(), npc.getPlane())) add(player, 4710, 1);
        if (npc.getPlane() == 0 && npc.getX() >= 3396 && npc.getX() <= 3453 && npc.getY() >= 3536 && npc.getY() <= 3579)
            claim(player, 853);
        if (creature.equals("gargoyle")) add(player, 4720, 1);
        if (creature.equals("aberrant spectre")) add(player, 4721, 1);
        if (creature.equals("abyssal demon")) add(player, 4730, 1);
        if (creature.equals("celestial dragon")) add(player, 4732, 1);
        if (creature.equals("ripper demon")) add(player, 4811, 1);
        if (creature.equals("tormented demon")) add(player, 5072, 1);
        if (fremennik(npc.getX(), npc.getY(), npc.getPlane()) && creature.contains("troll") && !creature.contains("tormented"))
            claim(player, 4157);
        if (wilderness(npc.getX(), npc.getY(), npc.getPlane())) {
            if (creature.equals("black unicorn")) claim(player, 4787);
            if (creature.equals("green dragon")) add(player, 4790, 1);
            if (creature.equals("fetid zombie")) add(player, 4794, 1);
            if (creature.equals("bound skeleton")) add(player, 4795, 1);
            if (creature.equals("lava strykewyrm") && npc.getPlane() == 0 && npc.getX() >= 3005 && npc.getX() <= 3095
                    && npc.getY() >= 3775 && npc.getY() <= 3850)
                add(player, 4812, 1);
            if (creature.equals("hydrix dragon")) add(player, 4815, 1);
            if (creature.equals("abyssal lord")) add(player, 4816, 1);
        }
        killed(player, npc.getName());
    }

    /** A kill the player was credited for. */
    public static void killed(Player player, String name) {
        if (name == null) return;
        String creature = name.toLowerCase(Locale.ROOT);
        if (creature.equals("chicken")) add(player, 4285, 1);
        if (creature.equals("imp")) add(player, 4284, 1);
        if (creature.endsWith(" dinosaur")) add(player, 4080, 1);
        if (creature.equals("orikalka") || creature.equals("pthentraken") || creature.equals("rathis")) {
            claim(player, 2972);
            add(player, 2978, 1);
        }
    }

    /** Resting started by Listen to on a musician. */
    public static void listened(Player player) { add(player, 4289, 1); }

    /** A finished potion from the herblore dose table. An unfinished potion does not count. */
    public static void potion(Player player, int item, int amount) {
        if (amount <= 0) return;
        if (BOMBS.contains(item)) add(player, 4490, amount);
        if (POWERBURSTS.contains(item)) add(player, 4489, amount);
        String made = name(item);
        if (made.startsWith("perfect juju")) claim(player, 4434);
        if (made.startsWith("overload (")) add(player, 4492, amount);
        if (made.startsWith("spiritual prayer")) claim(player, 4493);
        if (made.startsWith("elder overload salve")) add(player, 4555, amount);
        if (!POTIONS.contains(item)) return;
        add(player, 4293, amount);
        add(player, 4294, amount);
        add(player, 4295, amount);
        if (ANTIFIRE.contains(item)) add(player, 4435, amount);
        if (ATTACK.contains(item)) add(player, 4297, amount);
        if (NECROMANCY.contains(item)) add(player, 4298, amount);
        if (PRAYER.contains(item)) add(player, 4359, amount);
        if (SUPER_ATTACK.contains(item)) add(player, 4361, amount);
        if (FOUR_DOSE.contains(item)) add(player, 4360, 1);
    }

    /** A pot filled from a flour bin. */
    public static void flour(Player player) { add(player, 4324, 1); }

    /** One bone offered at an altar. A burial or a scatter does not count. */
    public static void offered(Player player, int item) {
        Native950PrayerRemains.Row row = Native950PrayerRemains.verified(item);
        if (row == null || row.ash) return;
        add(player, 4325, 1);
        add(player, 4326, 1);
        add(player, 4327, 1);
    }

    /** One ash scattered. An altar offering does not count. */
    public static void scattered(Player player) {
        add(player, 4328, 1);
        add(player, 4329, 1);
        add(player, 4330, 1);
    }

    /** One pile of searing ashes scattered. */
    public static void searingAshes(Player player) { add(player, 5086, 1); }

    /** One sedimentary geode opened. Igneous and metamorphic geodes do not count. */
    public static void geode(Player player, int item) {
        if (item == 44816) add(player, 4317, 1);
        if (item == 44817) add(player, 4374, 1);
        if (item == 44818) add(player, 4507, 1);
    }

    /** One flax picked from a flax plant. */
    public static void flax(Player player) { add(player, 4345, 1); }

    /** Wheat picked from a field. */
    public static void wheat(Player player) { add(player, 4290, 1); }

    /** One successful pickpocket. A man or woman also counts toward that pair. */
    public static void picked(Player player, String key) {
        add(player, 4271, 1);
        add(player, 4272, 1);
        add(player, 4273, 1);
        if ("MAN".equals(key) || "WOMAN".equals(key)) {
            add(player, 4267, 1);
            add(player, 4268, 1);
        }
    }

    /** A crystal geode shaken out of a crystal tree. */
    public static void crystalGeode(Player player) { add(player, 4603, 1); }

    /** An avocado seed planted in a bush patch. */
    public static void avocado(Player player) { add(player, 4510, 1); }

    /** One seed planted in a farming patch. */
    public static void planted(Player player) {
        add(player, 4275, 1);
        add(player, 4276, 1);
        add(player, 4277, 1);
    }

    /** One successful rake stroke on a farming patch. */
    public static void raked(Player player) { add(player, 4274, 1); }

    /** A rock prospected. */
    public static void prospected(Player player) { add(player, 4291, 1); }

    /** Prayer points restored by one altar use. Fifty or more in that one use finishes the task. */
    public static void restored(Player player, int gained) {
        if (gained >= 50) add(player, 4331, 1);
        if (gained >= 500) add(player, 4332, 1);
    }

    /** A free sample returned to its shop. */
    public static void returned(Player player) { add(player, 4287, 1); }

    /** An item sold to a shop. */
    public static void sold(Player player) { add(player, 4288, 1); }

    /** Prayer points have just reached zero. */
    public static void prayerEmpty(Player player) { add(player, 4261, 1); }

    /**
     * Remembers the last prayer-point total and finishes the empty-prayer task on the drop to zero.
     * A player who logs in already empty does not finish it until points are used down to zero.
     */
    public static void observePrayer(Player player) {
        if (player == null || player.getPrayer() == null) return;
        int points = player.getPrayer().getPrayerpoints();
        Object prior = player.getTemporaryAttributtes().get(PRAYER_SEEN);
        if (prior instanceof Integer && ((Integer) prior).intValue() > 0 && points <= 0) prayerEmpty(player);
        player.getTemporaryAttributtes().put(PRAYER_SEEN, Integer.valueOf(points));
    }

    /** One item spun. Bowstring and a ball of wool are the two tasks. */
    public static void spun(Player player, int item, int amount) {
        if (amount <= 0) return;
        if (item == 1777) add(player, 4346, amount);
        if (item == 1759) add(player, 4347, amount);
    }

    /** One successful theft from a stall. */
    public static void stall(Player player) {
        add(player, 4269, 1);
        add(player, 4270, 1);
    }

    /** The skill guide was opened. */
    public static void skillGuide(Player player) { add(player, 4292, 1); }

    /**
     * One finished smithing project. A bronze-bar product is a bronze item. A weapon or a piece of
     * armour counts toward the metal piece total, by how many that project made.
     */
    public static void smithed(Player player, int item, int bar, int amount) {
        if (amount <= 0) return;
        if (bar == 2349) add(player, 4232, 1);
        if (weaponOrArmour(item)) { add(player, 4313, amount); add(player, 4314, amount); add(player, 4315, amount); add(player, 4316, amount); }
        if (item == 45539 || item == 45540) Native950MasterClues.skill(player, Native950MasterClues.SMITH_HELM);
        if (item == 47071 || item == 47872 || item == 57389) add(player, 4503, amount);
        if (item == 57389) add(player, 4504, amount);
        if (item == 57172) add(player, 4502, 1);
        if (player != null && weaponOrArmour(item) && name(item).startsWith("necronium")
                && morytania(player.getX(), player.getY(), player.getPlane()))
            claim(player, 5077);
    }

    /** Bronze bars produced by smelting. Forging an item from bars does not count. */
    public static void smelted(Player player, int item, int amount) {
        if (amount <= 0) return;
        if (item == 2349) {
            add(player, 4230, amount);
            add(player, 4231, amount);
        }
        if (item == 57435) add(player, 4818, amount);
    }

    private static boolean weaponOrArmour(int item) {
        try {
            ItemDefinitions definition = ItemDefinitions.getItemDefinitions(item);
            if (definition == null) return false;
            int slot = definition.equipSlot;
            return slot == Equipment.SLOT_HAT || slot == Equipment.SLOT_WEAPON || slot == Equipment.SLOT_CHEST
                    || slot == Equipment.SLOT_SHIELD || slot == Equipment.SLOT_LEGS || slot == Equipment.SLOT_HANDS
                    || slot == Equipment.SLOT_FEET;
        } catch (RuntimeException missing) { return false; }
    }

    private static String name(int id) {
        try {
            ItemDefinitions definition = ItemDefinitions.getItemDefinitions(id);
            return definition == null || definition.getName() == null ? "" : definition.getName().toLowerCase(Locale.ROOT);
        } catch (RuntimeException missing) { return ""; }
    }

    private static boolean worn(Player player, int slot, int id) {
        return Native950AchievementEveryday.worn(player, slot, id);
    }

    private static boolean metal(Player player, int helm, int body, int legs, int skirt, int shield) {
        return worn(player, Equipment.SLOT_HAT, helm) && worn(player, Equipment.SLOT_CHEST, body)
                && (worn(player, Equipment.SLOT_LEGS, legs) || worn(player, Equipment.SLOT_LEGS, skirt))
                && worn(player, Equipment.SLOT_SHIELD, shield);
    }

    private static boolean hide(Player player, int coif, int body, int chaps, int vambraces) {
        return worn(player, Equipment.SLOT_HAT, coif) && worn(player, Equipment.SLOT_CHEST, body)
                && worn(player, Equipment.SLOT_LEGS, chaps) && worn(player, Equipment.SLOT_HANDS, vambraces);
    }

    private static boolean robes(Player player, int hat, int top, int legs) {
        return worn(player, Equipment.SLOT_HAT, hat) && worn(player, Equipment.SLOT_CHEST, top)
                && worn(player, Equipment.SLOT_LEGS, legs);
    }

    private static boolean oneOf(Player player, int slot, int[] ids) {
        for (int id : ids) if (worn(player, slot, id)) return true;
        return false;
    }

    /** Remembers one new reward id. Returns the size of the set, or 0 when the id was already kept. */
    private static int remember(Player player, int tag, int item) {
        int[] seen = clueSeen(player, tag);
        for (int id : seen) if (id == item) return 0;
        int[] next = Arrays.copyOf(seen, seen.length + 1);
        next[seen.length] = item;
        byte[] raw = new byte[next.length * 2];
        for (int i = 0; i < next.length; i++) {
            raw[i * 2] = (byte) (next[i] >>> 8);
            raw[i * 2 + 1] = (byte) next[i];
        }
        try { Native950FeatureState.put(player, tag, raw); }
        catch (IllegalArgumentException full) { return 0; }
        return next.length;
    }

    private static int[] clueSeen(Player player, int tag) {
        byte[] raw = Native950FeatureState.stored(player).get(tag);
        if (raw == null || raw.length < 2 || (raw.length & 1) != 0) return new int[0];
        int[] ids = new int[raw.length / 2];
        for (int i = 0; i < ids.length; i++) ids[i] = ((raw[i * 2] & 255) << 8) | (raw[i * 2 + 1] & 255);
        return ids;
    }

    private static void add(Player player, int achievement, int amount) {
        try { Native950AchievementEvents.add(player, achievement, 0, amount); }
        catch (RuntimeException ignored) { }
    }

    private static void claim(Player player, int achievement) {
        if (Native950Leagues.claimAchievement(player, achievement)) Native950Leagues.recount(player);
    }

    /** One Anachronia agility section, indexed G, F, E, D, C, B, A. */
    public static void anachroniaSection(Player player, int section) {
        if (player == null || section < 0 || section > 6) return;
        byte[] saved = Native950FeatureState.stored(player).get(ANACHRONIA_TAG);
        int bits = saved != null && saved.length == 1 ? saved[0] & 255 : 0;
        int next = bits | (1 << section);
        if (next != bits) {
            try { Native950FeatureState.put(player, ANACHRONIA_TAG, new byte[] {(byte) next}); }
            catch (IllegalArgumentException full) { return; }
        }
        if ((next & 65) == 65) claim(player, 4070);
        if ((next & 34) == 34) claim(player, 4071);
        if ((next & 20) == 20) claim(player, 4076);
    }

    /** The Anachronia overgrown idol, after its last chop. */
    public static void anachroniaIdol(Player player) { claim(player, 4073); }

    /** Quick Traps bought from Irwinsson. */
    public static void quickTraps(Player player) { claim(player, 4072); }

    /** The Very Good Baiter title bought from Irwinsson. */
    public static void veryGoodBaiter(Player player) { claim(player, 5012); }

    /** A Double Surge or Double Escape codex read. */
    public static void doubleMovement(Player player) { claim(player, 4078); }

    /** One Raksha kill. The one-kill task is immediate; twenty-five complete the longer task. */
    public static void raksha(Player player) {
        claim(player, 2944);
        byte[] saved = Native950FeatureState.stored(player).get(RAKSHA_TAG);
        int kills = saved != null && saved.length == 1 ? saved[0] & 255 : 0;
        if (kills >= 25) return;
        int next = kills + 1;
        try { Native950FeatureState.put(player, RAKSHA_TAG, new byte[] {(byte) next}); }
        catch (IllegalArgumentException full) { return; }
        if (next >= 25) claim(player, 2947);
    }

    /** The Crafting Guild door, on the way in. */
    public static void craftingGuild(Player player) { claim(player, 4094); }

    /** Egil rated a finished ceremonial sword. */
    public static void ceremonialSword(Player player) { claim(player, 4097); }

    /** A luminite injector activated inside the Artisans' Workshop. */
    public static void luminiteInjector(Player player) { claim(player, 4452); }

    /** Respect reached the workshop cap. */
    public static void workshopRespect(Player player) { claim(player, 4100); }

    /** The Royale Cannon bought from Egil. */
    public static void royaleCannon(Player player) { claim(player, 4104); }

    /** Starbloom picked from the flower patch south of Falador. */
    public static void starbloom(Player player) { claim(player, 4103); }

    /** Witch's House finished. */
    public static void witchsHouse(Player player) { claim(player, 119); }

    /** One Giant Mole kill. Twenty-five complete the longer task. */
    public static void giantMole(Player player) {
        claim(player, 1287);
        counted(player, MOLE_TAG, 25, 1290);
    }

    /** One Vorago kill. Ten complete the longer task. */
    public static void vorago(Player player) {
        claim(player, 1418);
        counted(player, VORAGO_TAG, 10, 1420);
    }

    private static void counted(Player player, int tag, int target, int achievement) {
        byte[] saved = Native950FeatureState.stored(player).get(tag);
        int count = saved != null && saved.length == 1 ? saved[0] & 255 : 0;
        if (count >= target) return;
        int next = count + 1;
        try { Native950FeatureState.put(player, tag, new byte[] {(byte) next}); }
        catch (IllegalArgumentException full) { return; }
        if (next >= target) claim(player, achievement);
    }

    /** One finished lap of the Burthorpe Agility Course. */
    public static void burthorpeLap(Player player) { claim(player, 4088); }

    /** The Warriors' Guild gate, on the way in. */
    public static void warriorsGuild(Player player) { claim(player, 4089); }

    /** A herb picked from the Troll Stronghold herb patch. */
    public static void trollHerb(Player player) { claim(player, 4099); }

    /** Malevolence, Desolation, Affliction and Ruination are all learned. */
    public static void praesul(Player player) { claim(player, 4114); }

    /**
     * One God Wars kill. The four generals, Nex and Nex, Angel of Death each have their own task.
     * Every one of those kills also counts toward 100 and 250.
     */
    public static void godWars(Player player, String key) {
        if (key == null) return;
        switch (key) {
            case "general-graardor": claim(player, 1619); break;
            case "commander-zilyana": claim(player, 1664); break;
            case "kril-tsutsaroth": claim(player, 1649); break;
            case "kree-arra": claim(player, 1634); break;
            case "nex": claim(player, 1357); add(player, 1361, 1); break;
            case "nex-angel-of-death": claim(player, 1367); add(player, 1369, 1); break;
            default: return;
        }
        add(player, 4106, 1);
        add(player, 4107, 1);
    }

    /** One Barrows chest after all six brothers, one Araxxi kill, or one Rise of the Six clear. */
    public static void morytaniaBoss(Player player, String key) {
        if (key == null) return;
        switch (key) {
            case "barrows-brothers": claim(player, 1252); add(player, 1256, 1); break;
            case "araxxor": claim(player, 1241); add(player, 1245, 1); break;
            case "rise-of-the-six": claim(player, 1385); add(player, 1387, 1); break;
            default: return;
        }
    }

    /** Araxxi died while the fight had started at 300% enrage. */
    public static void araxxiEnrage(Player player) { claim(player, 1251); }

    /** An araxyte pheromone rolled into Araxxi's corpse rewards. */
    public static void pheromone(Player player) { claim(player, 4741); }

    /** Brother Tranquillity's boat to Mos Le'Harmless. */
    public static void mosLeHarmless(Player player) { claim(player, 4712); }

    /** Brother Tranquillity's boat to Harmony Island. */
    public static void harmony(Player player) { claim(player, 4713); }

    /** Radiant energy taken from a radiant wisp. */
    public static void radiant(Player player, int amount) { add(player, 4731, amount); }

    /** A successful theft from the Darkmeyer potion stall. */
    public static void darkmeyerPotion(Player player) { claim(player, 5079); }

    /** One finished lap of the Wilderness Agility Course. */
    public static void wildernessLap(Player player) { add(player, 4791, 1); }

    /** A completed crossing of the Wilderness wall. */
    public static void wildernessWall(Player player) { claim(player, 4785); }

    /** Arrival beside a Runecrafting altar through an Abyss rift. */
    public static void abyssAltar(Player player) { claim(player, 4793); }

    /** Dragon bones offered at a Wilderness chaos altar. */
    public static void chaosAltar(Player player) { claim(player, 4788); }

    /**
     * One Chaos Elemental, King Black Dragon, Corporeal Beast, or Flesh-hatcher Mhekarnahz kill.
     * The longer counts share that kill. Their extra cache flags stay unset.
     */
    public static void wildernessBoss(Player player, String key) {
        if (key == null) return;
        switch (key) {
            case "chaos-elemental": claim(player, 1260); add(player, 1263, 1); break;
            case "king-black-dragon": claim(player, 1332); add(player, 1335, 1); break;
            case "corporeal-beast": claim(player, 1268); add(player, 1272, 1); break;
            case "flesh-hatcher-mhekarnahz": claim(player, 4870); add(player, 4873, 1); break;
            case "solak": add(player, 1395, 1); add(player, 1397, 1); break;
            default: return;
        }
    }

    /**
     * One recorded kill of a boss whose key is that boss alone.
     * Repeat counts that name more than one creature use a private counter. Their extra cache flags stay unset.
     */
    public static void recordedBoss(Player player, String key) {
        if (key == null) return;
        switch (key) {
            case "queen-black-dragon": claim(player, 1375); add(player, 1379, 1); break;
            case "dagannoth-kings": claim(player, 1277); add(player, 1281, 1); break;
            case "kalphite-queen": claim(player, 1324); add(player, 1327, 1); break;
            case "kalphite-king": claim(player, 1315); add(player, 1318, 1); break;
            case "hermod": claim(player, 3299); add(player, 3303, 1); break;
            case "rasial": claim(player, 3306); add(player, 3310, 1); break;
            case "the-magister": claim(player, 1350); break;
            case "telos": claim(player, 1401); break;
            case "twin-furies": claim(player, 1713); break;
            case "gregorovic": claim(player, 1684); counted(player, GREGOROVIC_TAG, 50, 1688); break;
            case "helwyr": claim(player, 1698); counted(player, HELWYR_TAG, 50, 1702); break;
            case "vindicta-gorvek": claim(player, 1728); counted(player, VINDICTA_TAG, 100, 1734); break;
            case "amascut": claim(player, 4044); counted(player, AMASCUT_TAG, 5, 4045); break;
            case "nakatra": claim(player, 3485); counted(player, NAKATRA_TAG, 10, 3487); break;
            case "zemouregal-vorkath": claim(player, 3411); counted(player, ZEMOUREGAL_TAG, 10, 3413); break;
            default: return;
        }
    }

    /** Telos died at this enrage. Each threshold is that kill, not a running total of enrage. */
    public static void telosEnrage(Player player, int enrage) {
        if (enrage >= 100) claim(player, 1411);
        if (enrage >= 500) claim(player, 1413);
        if (enrage >= 1000) claim(player, 1415);
        if (enrage >= 4000) claim(player, 5025);
    }

    /** One Seiryu kill. Five complete the longer task. */
    public static void seiryu(Player player) {
        claim(player, 1481);
        counted(player, SEIRYU_TAG, 5, 1482);
    }

    /** The player entered their own house from the Rellekka house portal. */
    public static void rellekkaHouse(Player player) { claim(player, 4163); }

    /** The astral altar switched the book to Lunar. */
    public static void lunarBook(Player player) { claim(player, 4154); }

    /** Moonclan Teleport landed. Tele-group Moonclan is a different spell. */
    public static void moonclan(Player player) { claim(player, 4162); }

    /** Fertile Soil changed a farming patch. */
    public static void fertileSoil(Player player) { claim(player, 4180); }

    /** Spellbook Swap cast from the Lunar book. */
    public static void spellbookSwap(Player player) { claim(player, 4193); }

    /** Sparkling energy taken from a sparkling wisp. */
    public static void sparkling(Player player, int amount) { add(player, 4176, amount); }

    /** One Black Stone Dragon kill. Five complete the longer task. */
    public static void blackStoneDragon(Player player) {
        claim(player, 1537);
        counted(player, BLACK_STONE_TAG, 5, 1538);
    }

    /** One Ambassador kill. Five complete the longer task. */
    public static void ambassador(Player player) {
        claim(player, 1600);
        counted(player, AMBASSADOR_TAG, 5, 1601);
    }

    /** One finished lap of the Hefin Agility Course. */
    public static void hefinLap(Player player) { add(player, 4762, 1); }

    /** Incandescent energy taken from an incandescent wisp. */
    public static void incandescent(Player player, int amount) { add(player, 4763, amount); }

    /** A log added to the everlasting bonfire in the Tower of Voices. */
    public static void towerBonfire(Player player) { claim(player, 4748); }

    /** The player entered their own house from the Prifddinas house portal. */
    public static void prifHouse(Player player) { claim(player, 4752); }

    /** One cleansing crystal consumed on the Corrupted Seren Stone. */
    public static void cleansingCrystal(Player player) { add(player, 4761, 1); }

    /** Lord Amlodd's lamp after 15 of each shadow core. */
    public static void shadowCores(Player player) { claim(player, 2021); }

    /** The hundredth corrupted ore smelted for Lady Trahaearn. */
    public static void corruptedOre(Player player) { claim(player, 2040); }

    /** Four elven clans are watching the player at once. */
    public static void elvenSuspicion(Player player) { claim(player, 4777); }

    /** The weekly offering poured for Teelee. */
    public static void groveOffering(Player player) { claim(player, 5084); }

    private static boolean wearing(Player player, int id) {
        if (player == null || player.getEquipment() == null) return false;
        for (Item item : player.getEquipment().getItems().getItems()) if (item != null && item.getId() == id) return true;
        return false;
    }

    private static boolean morytania(int x, int y, int plane) {
        return Native950LeagueGates.regionAt(x, y, plane) == 9;
    }

    private static boolean wilderness(int x, int y, int plane) {
        return Native950LeagueGates.regionAt(x, y, plane) == 11;
    }

    private static boolean tirannwn(int x, int y, int plane) {
        return Native950LeagueGates.regionAt(x, y, plane) == 10;
    }

    private static boolean fremennik(int x, int y, int plane) {
        return Native950LeagueGates.regionAt(x, y, plane) == 4;
    }

    /** Tirannwn outside the Prifddinas city floors. */
    private static boolean isafdar(int x, int y, int plane) {
        return tirannwn(x, y, plane) && !Native950CrystalTools.inPrifddinas(new com.rs.game.WorldTile(x, y, plane));
    }

    private static boolean primalOre(String name) {
        return name.equals("novite ore") || name.equals("bathus ore") || name.equals("marmaros ore")
                || name.equals("kratonium ore") || name.equals("fractite ore") || name.equals("zephyrium ore")
                || name.equals("argonite ore") || name.equals("katagon ore") || name.equals("gorgonite ore")
                || name.equals("promethium ore");
    }

    private static boolean anyPiece(Player player, String... names) {
        for (String name : names) if (piece(player, name)) return true;
        return false;
    }

    private static boolean barrowsSet(Player player, String... names) {
        for (String name : names) if (!piece(player, name)) return false;
        return true;
    }

    /** The plain piece, a degraded charge, or its augmented form. A broken piece does not count. */
    private static boolean piece(Player player, String name) {
        if (player == null || player.getEquipment() == null) return false;
        for (Item item : player.getEquipment().getItems().getItems()) if (item != null) {
            String worn = name(item.getId());
            if (worn.contains("(broken)")) continue;
            if (worn.equals(name) || worn.startsWith(name + " ") || worn.equals("augmented " + name)
                    || worn.startsWith("augmented " + name + " ")) return true;
        }
        return false;
    }

    private static boolean slayerHelmet(Player player) {
        if (player == null || player.getEquipment() == null) return false;
        for (Item item : player.getEquipment().getItems().getItems()) if (item != null) {
            String worn = name(item.getId());
            if (!worn.contains("(broken)") && worn.contains("slayer helmet")) return true;
        }
        return false;
    }

    /** The plain piece or its augmented form, charged or not. */
    private static boolean named(Player player, String piece) {
        if (player == null || player.getEquipment() == null) return false;
        for (Item item : player.getEquipment().getItems().getItems()) if (item != null) {
            String worn = name(item.getId());
            if (worn.equals(piece) || worn.startsWith("augmented " + piece)) return true;
        }
        return false;
    }

    /** Dance, inside the Falador party room. */
    public static void partyDance(Player player) {
        if (player != null && player.getPlane() == 0 && player.getX() >= 3037 && player.getX() <= 3056
                && player.getY() >= 3372 && player.getY() <= 3385)
            claim(player, 4093);
    }

    /** Pray at Bandos's remains in the Goblin Village crater. */
    public static void bandosRemains(Player player, WorldObject object) {
        if (object != null && object.getId() == 88557 && object.getX() == 2969 && object.getY() == 3484 && object.getPlane() == 0)
            claim(player, 4092);
    }

    /** Sit on one of the four sittable benches. */
    public static boolean bench(WorldObject object, int option) {
        if (object == null || option != 1) return false;
        int id = object.getId();
        return id >= 124739 && id <= 124742;
    }

    /** Sit down on the bench seat (not the path in front). Tiffy Time completes only beside Sir Tiffy. */
    public static void sitBench(Player player, WorldObject object) {
        if (player == null || object == null) return;
        if (player.getPlane() != object.getPlane() || Math.abs(player.getX() - object.getX()) > 2
                || Math.abs(player.getY() - object.getY()) > 2) {
            player.sendMessage("You can't reach that.");
            return;
        }
        boolean tiffy = object.getPlane() == 0 && Math.abs(object.getX() - 2997) <= 2 && Math.abs(object.getY() - 3373) <= 2;
        if (!player.isResting()) {
            String refusal = Native950AgilityRest.sitOnBench(player, object);
            if (refusal != null) { player.sendMessage(refusal); return; }
        }
        if (tiffy) claim(player, 3163);
    }

    /** Remove a raider boss that was still alive when its owner left. */
    public static void goblinLogout(Player player) {
        if (player == null) return;
        Object live = player.getTemporaryAttributtes().remove(GOBLIN_BOSS);
        if (live instanceof NPC) Native950Dnd.despawnNpc((NPC) live);
    }

    /** Fifteen Goblin kills inside the village spawn Brokeface, Lumpnose or Stinkears. */
    private static void villageGoblin(Player player, NPC npc) {
        if (player == null || npc == null || npc.getPlane() != 0) return;
        String creature = npc.getName() == null ? "" : npc.getName().toLowerCase(Locale.ROOT);
        if (!creature.equals("goblin")) return;
        if (npc.getX() < 2948 || npc.getX() > 2966 || npc.getY() < 3489 || npc.getY() > 3514) return;
        Object live = player.getTemporaryAttributtes().get(GOBLIN_BOSS);
        if (live instanceof NPC && !((NPC) live).hasFinished() && !((NPC) live).isDead()) return;
        byte[] saved = Native950FeatureState.stored(player).get(GOBLIN_VILLAGE_TAG);
        int count = saved != null && saved.length == 1 ? saved[0] & 255 : 0;
        if (count < 15) {
            count++;
            try { Native950FeatureState.put(player, GOBLIN_VILLAGE_TAG, new byte[] {(byte) count}); }
            catch (IllegalArgumentException full) { return; }
        }
        if (count < 15) return;
        int id = GOBLIN_BOSSES[com.rs.utils.Utils.random(GOBLIN_BOSSES.length)];
        int x = player.getX(), y = player.getY(), plane = player.getPlane();
        int[][] spots = {{x + 1, y}, {x - 1, y}, {x, y + 1}, {x, y}};
        NPC boss = null;
        for (int[] spot : spots) {
            try {
                boss = Native950Dnd.spawnNpc(id, new WorldTile(spot[0], spot[1], plane), 4);
                break;
            } catch (RuntimeException failed) { boss = null; }
        }
        if (boss == null) return;
        boss.setSpawned(true);
        boss.setTarget(player);
        player.getTemporaryAttributtes().put(GOBLIN_BOSS, boss);
        try { Native950FeatureState.put(player, GOBLIN_VILLAGE_TAG, new byte[] {0}); }
        catch (IllegalArgumentException full) { }
        player.sendMessage(boss.getName() + " appears.");
    }

    private static boolean nexArmour(Player player) {
        if (player == null || player.getEquipment() == null) return false;
        for (Item item : player.getEquipment().getItems().getItems()) if (item != null) {
            String worn = name(item.getId());
            if (worn.contains("torva full helm") || worn.contains("torva platebody") || worn.contains("torva platelegs")
                    || worn.contains("pernix cowl") || worn.contains("pernix body") || worn.contains("pernix chaps")
                    || worn.contains("virtus mask") || worn.contains("virtus robe top") || worn.contains("virtus robe legs"))
                return true;
        }
        return false;
    }
}
