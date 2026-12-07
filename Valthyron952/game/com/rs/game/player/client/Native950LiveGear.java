package com.rs.game.player.client;

import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * What a simulated player wears. Every table row is a current-cache item id chosen by name from the
 * paired 950 cache (temp/livebots/out/gear.tsv); each worn piece is re-resolved through
 * {@link Native950EquipmentTypes} at spawn time and dropped unless it is wearable, sits in the expected
 * slot and the persona's levels meet its requirements, so a table typo can never withhold a body.
 */
final class Native950LiveGear {
    private Native950LiveGear() { }

    static final int HEAD = 0, CAPE = 1, NECK = 2, WEAPON = 3, BODY = 4, SHIELD = 5, LEGS = 7, HANDS = 9, FEET = 10, RING = 12, AMMO = 13;
    /** Quiver stack size for a ranged loadout (native combat refuses a bow with an empty quiver). */
    static final int AMMO_STACK = 2000;
    static final int SLOTS = 19;
    /** Armour row: tier, head, body, legs, hands, feet, shield (0 = none). */
    private static final int[] ARMOUR_SLOTS = {HEAD, BODY, LEGS, HANDS, FEET, SHIELD};

    private static final int[][] MELEE_ARMOUR = {
            {1, 1155, 1117, 1075, 0, 0, 1189}, {10, 1153, 1115, 1067, 0, 0, 1191}, {20, 45458, 45462, 45460, 0, 0, 45465},
            {25, 1165, 1125, 1077, 0, 0, 1195}, {30, 45485, 45489, 45487, 0, 0, 45492}, {40, 45512, 45516, 45514, 0, 0, 45519},
            {50, 45539, 45543, 45541, 0, 0, 45546}, {60, 11335, 14479, 4087, 0, 11732, 24365}, {60, 11335, 3140, 4087, 0, 11732, 0},
            {60, 0, 26140, 26136, 0, 11732, 0}, {70, 25022, 11724, 11726, 25025, 11728, 25019}, {70, 4716, 4720, 4722, 0, 11732, 0},
            {70, 4724, 4728, 4730, 0, 11732, 0}, {70, 4745, 4749, 4751, 0, 11732, 0}, {70, 4753, 4757, 4759, 0, 11732, 0},
            {80, 20135, 20139, 20143, 24977, 24983, 0}, {90, 30005, 30008, 30011, 40320, 21787, 0},
            {92, 46038, 46053, 46058, 46043, 46048, 0}};
    private static final int[][] RANGED_ARMOUR = {
            {1, 1167, 1129, 1095, 1063, 1061, 0}, {20, 1167, 1133, 1097, 1063, 1061, 0}, {40, 12936, 1135, 1099, 1065, 6328, 0},
            {50, 12936, 2499, 2493, 2487, 6328, 0}, {55, 0, 2501, 2495, 2489, 6328, 0}, {60, 0, 2503, 2497, 2491, 6328, 0},
            {60, 10374, 10370, 10372, 10368, 6328, 0}, {60, 10382, 10378, 10380, 10376, 6328, 0}, {60, 10390, 10386, 10388, 10384, 6328, 0},
            {70, 4732, 4736, 4738, 0, 6328, 0}, {70, 11718, 11720, 11722, 25016, 25010, 0}, {80, 20147, 20151, 20155, 24974, 24989, 0},
            {85, 26346, 26347, 26348, 0, 21790, 0}, {90, 29854, 29857, 29860, 40320, 21790, 0}, {92, 43155, 43158, 43161, 40320, 21790, 0},
            {92, 56128, 56114, 56132, 40320, 21790, 0}};
    private static final int[][] MAGIC_ARMOUR = {
            {1, 579, 577, 1011, 0, 10689, 0}, {1, 2900, 2906, 2908, 2902, 2904, 0}, {1, 2910, 2916, 2918, 2912, 2914, 0},
            {1, 2920, 2926, 2928, 2922, 2924, 0}, {1, 2930, 2936, 2938, 2932, 2934, 0}, {30, 25825, 25827, 25831, 0, 0, 0},
            {40, 3385, 3387, 3389, 0, 0, 0}, {50, 4089, 4091, 4093, 4095, 4097, 0}, {55, 6918, 6916, 6924, 6922, 6920, 0},
            {70, 4708, 4712, 4714, 0, 25004, 0}, {70, 24992, 24995, 24998, 25007, 25004, 25001}, {80, 20159, 20163, 20167, 24980, 24986, 0},
            {90, 28608, 28611, 28614, 40320, 21793, 0}, {92, 43166, 43169, 43172, 40320, 21793, 0}, {95, 53375, 53378, 53381, 40320, 53384, 0}};
    private static final int[][] NECRO_ARMOUR = {
            {1, 55341, 55342, 55343, 55344, 55345, 0}, {20, 55346, 55348, 55350, 55352, 55354, 0},
            {30, 55356, 55358, 55360, 55362, 55364, 0}, {40, 55366, 55368, 55370, 55372, 55374, 0},
            {50, 55376, 55378, 55380, 55382, 55384, 0}, {60, 55386, 55388, 55390, 55392, 55394, 0},
            {70, 55396, 55398, 55400, 55402, 55404, 0}, {80, 55410, 55412, 55414, 55416, 55418, 0},
            {90, 55424, 55426, 55428, 55430, 55432, 0}, {95, 55488, 55490, 55492, 55494, 55496, 0}};

    /** Weapon row: tier, main hand, off hand (0 = none). */
    private static final int[][] MELEE_WEAPONS = {
            {1, 1321, 0}, {1, 1277, 0}, {10, 1323, 0}, {20, 45447, 0}, {25, 1327, 0}, {30, 45474, 0}, {40, 45501, 0},
            {50, 45528, 0}, {50, 45538, 0}, {50, 45530, 0}, {55, 4153, 0}, {60, 4587, 0}, {60, 1305, 0}, {60, 1377, 0},
            {60, 7158, 0}, {70, 4151, 20072}, {70, 4151, 0}, {70, 4718, 0}, {70, 4726, 0}, {70, 4755, 0}, {75, 11730, 0},
            {75, 11694, 0}, {75, 11696, 0}, {80, 18349, 25991}, {80, 18351, 0}, {80, 18353, 0}, {82, 40312, 40316},
            {85, 37090, 37095}, {85, 37070, 0}, {90, 26579, 26583}, {90, 26587, 26591}, {90, 31725, 0}, {92, 37640, 0},
            {92, 49970, 0}, {95, 52053, 52057}};
    private static final int[][] RANGED_WEAPONS = {
            {1, 841, 0}, {10, 843, 0}, {20, 849, 0}, {40, 853, 0}, {50, 9185, 0}, {70, 4734, 0}, {70, 857, 0},
            {75, 25037, 0}, {80, 18357, 25995}, {80, 861, 0}, {80, 24338, 0}, {90, 28437, 28441}, {90, 31733, 0},
            {92, 37632, 0}, {92, 47470, 0}, {95, 53338, 0}};
    private static final int[][] MAGIC_WEAPONS = {
            {1, 1381, 0}, {1, 1387, 0}, {1, 1383, 0}, {1, 1385, 0}, {30, 1391, 0}, {30, 3053, 0}, {40, 1401, 0},
            {40, 1405, 0}, {50, 4675, 0}, {60, 6914, 0}, {70, 4710, 0}, {75, 22494, 0}, {75, 15486, 0}, {77, 21777, 0},
            {80, 18355, 0}, {80, 25654, 25664}, {90, 28617, 28621}, {90, 31729, 0}, {92, 39574, 39579}, {95, 51772, 0},
            {95, 57162, 57158}};
    private static final int[][] NECRO_WEAPONS = {
            {1, 55502, 55503}, {20, 55504, 55506}, {30, 55508, 55510}, {40, 55512, 55514}, {50, 55516, 55518},
            {60, 55520, 55522}, {70, 55524, 55526}, {80, 55532, 55534}, {90, 55540, 55542}, {95, 55480, 55482}};

    /** Skillcape (untrimmed, trimmed) by skill index; 0 where the cache has no wearable form. */
    private static final int[][] SKILLCAPES = new int[Native950LivePersona.SKILL_COUNT][];
    static {
        int[][] rows = {{Skills.ATTACK, 9747, 9748}, {Skills.STRENGTH, 9750, 9751}, {Skills.DEFENCE, 9753, 9754},
                {Skills.RANGE, 9757, 9757}, {Skills.PRAYER, 9759, 9760}, {Skills.MAGIC, 9762, 9763},
                {Skills.RUNECRAFTING, 9765, 9766}, {Skills.HITPOINTS, 9768, 9769}, {Skills.AGILITY, 9771, 9772},
                {Skills.HERBLORE, 9774, 9775}, {Skills.THIEVING, 9777, 9778}, {Skills.CRAFTING, 9780, 9781},
                {Skills.FLETCHING, 9783, 9784}, {Skills.SLAYER, 9786, 9787}, {Skills.CONSTRUCTION, 9789, 9790},
                {Skills.MINING, 9792, 9793}, {Skills.SMITHING, 9795, 9796}, {Skills.FISHING, 9798, 9799},
                {Skills.COOKING, 9801, 9802}, {Skills.FIREMAKING, 9804, 9805}, {Skills.WOODCUTTING, 9807, 9808},
                {Skills.FARMING, 9810, 9811}, {Skills.HUNTER, 9948, 9949}, {Skills.SUMMONING, 12169, 12170},
                {Skills.DUNGEONEERING, 18508, 18509}, {Skills.DIVINATION, 29185, 29186}};
        for (int[] row : rows) SKILLCAPES[row[0]] = new int[]{row[1], row[2]};
    }
    private static final int[] MAX_CAPES = {20767, 20767, 20767, 32151, 53863};
    private static final int[] COMP_CAPES = {20771, 20771, 20769, 32153, 53868};
    private static final int[] OTHER_CAPES = {6570, 6570, 23659, 31610, 31611, 52501, 52502, 52503, 6568, 1052, 9813,
            10499, 20068, 2412, 2413, 2414, 19748, 15345, 14641, 14642};
    private static final int[] MELEE_NECKS = {1704, 10362, 6585, 1725, 1478, 25028, 31872, 32703, 50465};
    private static final int[] RANGED_NECKS = {1704, 10362, 6585, 15126, 25034, 31875, 50465};
    private static final int[] MAGIC_NECKS = {1704, 10362, 6585, 1727, 25031, 31875, 50465};
    private static final int[] NECRO_NECKS = {1704, 6585, 31875, 50465, 31872};
    private static final int[] CASUAL_NECKS = {1704, 1731, 1718, 1724, 9470, 21526};
    private static final int[] FANCY_HATS = {1050, 1050, 1037, 13101, 8950, 6856, 6858, 6860, 6862, 11021, 2631, 7325, 30412};
    private static final int[] PARTYHATS = {1038, 1040, 1042, 1044, 1046, 1048};
    /** Skilling outfits: head, body, legs, hands, feet. */
    private static final int[][] OUTFITS = {
            {10941, 10939, 10940, 0, 10933}, {20789, 20791, 20790, 20787, 20788}, {24427, 24428, 24429, 0, 24430},
            {25195, 25196, 25197, 25199, 25198}, {25180, 25181, 25182, 0, 25183}, {29865, 29866, 29867, 29869, 29868},
            {13613, 13614, 13617, 0, 0}, {21446, 21447, 21448, 0, 21450}, {0, 31346, 0, 0, 31343},
            {34215, 34216, 34217, 34218, 34219}, {0, 49937, 49938, 0, 49940}};
    private static final int[] OUTFIT_SKILL = {Skills.WOODCUTTING, Skills.MINING, Skills.FISHING, Skills.SMITHING,
            Skills.COOKING, Skills.DIVINATION, Skills.RUNECRAFTING, Skills.CONSTRUCTION, Skills.FARMING, Skills.FISHING,
            Skills.ARCHAEOLOGY};
    /** Everyday clothes for new characters: body, legs, feet. */
    private static final int[][] CLOTHES = {{5030, 5036, 0}, {5030, 5042, 0}, {426, 0, 0}, {5030, 5048, 0},
            {10748, 5036, 0}, {6107, 0, 0}, {1005, 5036, 1061}, {1757, 5042, 1061}, {577, 1011, 0}};

    /**
     * A complete worn layout for this persona, every piece already checked against the cache and the
     * persona's levels. Index = equipment slot, 0 = empty.
     */
    static int[] loadout(Native950LivePersona persona, Random r) {
        int[] worn = new int[SLOTS];
        Native950LivePersona.Archetype type = persona.archetype;
        boolean skillerLook = type == Native950LivePersona.Archetype.SKILLER || (type != Native950LivePersona.Archetype.NEWCOMER && r.nextInt(100) < 9);
        if (skillerLook && outfit(persona, r, worn)) {
            if (r.nextInt(100) < 45) weapon(persona, r, worn);
        } else if (type == Native950LivePersona.Archetype.NEWCOMER && r.nextInt(100) < 45) {
            int[] clothes = CLOTHES[r.nextInt(CLOTHES.length)];
            put(persona, worn, BODY, clothes[0]); put(persona, worn, LEGS, clothes[1]); put(persona, worn, FEET, clothes[2]);
            if (r.nextInt(100) < 60) weapon(persona, r, worn);
        } else {
            armour(persona, r, worn);
            weapon(persona, r, worn);
        }
        cape(persona, r, worn);
        neck(persona, r, worn);
        fashion(persona, r, worn);
        resolveConflicts(persona, worn);
        return worn;
    }

    private static int[][] armourTable(Native950LivePersona.Style style) {
        switch (style) { case RANGED: return RANGED_ARMOUR; case MAGIC: return MAGIC_ARMOUR; case NECRO: return NECRO_ARMOUR; default: return MELEE_ARMOUR; }
    }
    private static int[][] weaponTable(Native950LivePersona.Style style) {
        switch (style) { case RANGED: return RANGED_WEAPONS; case MAGIC: return MAGIC_WEAPONS; case NECRO: return NECRO_WEAPONS; default: return MELEE_WEAPONS; }
    }
    private static int weaponSkill(Native950LivePersona.Style style) {
        switch (style) { case RANGED: return Skills.RANGE; case MAGIC: return Skills.MAGIC; case NECRO: return 28; default: return Skills.ATTACK; }
    }

    /** The best rows the persona can wear, with a realistic chance of being a tier or two behind. */
    private static int[] choose(int[][] table, int level, Random r) {
        List<int[]> usable = new ArrayList<>();
        for (int[] row : table) if (row[0] <= level) usable.add(row);
        if (usable.isEmpty()) return null;
        int bestTier = usable.get(usable.size() - 1)[0];
        int roll = r.nextInt(100);
        int targetTier = bestTier;
        if (roll >= 55) {
            List<Integer> tiers = new ArrayList<>();
            for (int[] row : usable) if (!tiers.contains(row[0])) tiers.add(row[0]);
            int back = roll < 85 ? 1 : 2;
            targetTier = tiers.get(Math.max(0, tiers.size() - 1 - back));
        }
        List<int[]> candidates = new ArrayList<>();
        for (int[] row : usable) if (row[0] == targetTier) candidates.add(row);
        return candidates.get(r.nextInt(candidates.size()));
    }

    private static void armour(Native950LivePersona persona, Random r, int[] worn) {
        int[] row = choose(armourTable(persona.style), persona.level(Skills.DEFENCE), r);
        if (row == null) return;
        for (int i = 0; i < ARMOUR_SLOTS.length; i++) {
            if (ARMOUR_SLOTS[i] == HEAD && r.nextInt(100) < 18) continue;      // plenty of players hide or skip their helm
            if (ARMOUR_SLOTS[i] == SHIELD && r.nextInt(100) < 25) continue;
            put(persona, worn, ARMOUR_SLOTS[i], row[1 + i]);
        }
        // Mixed sets: borrow a piece from one tier down now and then.
        if (r.nextInt(100) < 20) {
            int[] other = choose(armourTable(persona.style), Math.max(1, row[0] - 10), r);
            if (other != null) { int i = 1 + r.nextInt(3); put(persona, worn, ARMOUR_SLOTS[i], other[1 + i]); }
        }
    }

    private static void weapon(Native950LivePersona persona, Random r, int[] worn) {
        int[] row = choose(weaponTable(persona.style), persona.level(weaponSkill(persona.style)), r);
        if (row == null) return;
        if (put(persona, worn, WEAPON, row[1]) && row[2] > 0) put(persona, worn, SHIELD, row[2]);
        if (persona.style == Native950LivePersona.Style.RANGED && worn[WEAPON] > 0) quiver(persona, worn);
    }
    /** Arrows for a bow, bolts for a crossbow; the Seren godbow conjures its own. */
    static void quiver(Native950LivePersona persona, int[] worn) {
        Native950EquipmentTypes.Type weapon = Native950EquipmentTypes.resolve(worn[WEAPON]);
        if (weapon == null || weapon.name == null || weapon.name.contains("Seren godbow")) return;
        boolean bolts = weapon.name.toLowerCase(java.util.Locale.ROOT).contains("crossbow");
        int level = persona.level(Skills.RANGE);
        int[] options = bolts ? new int[]{level >= 50 ? 9144 : 0, level >= 30 ? 9142 : 0, 877} : new int[]{level >= 50 ? 892 : 0, level >= 30 ? 888 : 0, 882};
        for (int id : options) if (put(persona, worn, AMMO, id)) return;
    }

    private static boolean outfit(Native950LivePersona persona, Random r, int[] worn) {
        List<Integer> options = new ArrayList<>();
        for (int i = 0; i < OUTFITS.length; i++) if (persona.level(OUTFIT_SKILL[i]) >= 30) options.add(i);
        if (options.isEmpty()) return false;
        int[] set = OUTFITS[options.get(r.nextInt(options.size()))];
        int[] slots = {HEAD, BODY, LEGS, HANDS, FEET};
        boolean any = false;
        for (int i = 0; i < slots.length; i++) any |= put(persona, worn, slots[i], set[i]);
        return any;
    }

    private static void cape(Native950LivePersona persona, Random r, int[] worn) {
        switch (persona.archetype) {
            case COMPLETIONIST: put(persona, worn, CAPE, COMP_CAPES[r.nextInt(COMP_CAPES.length)]); return;
            case MAXED: if (r.nextInt(100) < 85) { put(persona, worn, CAPE, MAX_CAPES[r.nextInt(MAX_CAPES.length)]); return; } break;
            default: break;
        }
        int nineties = persona.nineties();
        if (nineties > 0 && r.nextInt(100) < 80) {
            List<Integer> mastered = new ArrayList<>();
            for (int skill = 0; skill < Native950LivePersona.SKILL_COUNT; skill++)
                if (persona.level(skill) >= 99 && SKILLCAPES[skill] != null) mastered.add(skill);
            if (!mastered.isEmpty()) {
                int[] capes = SKILLCAPES[mastered.get(r.nextInt(mastered.size()))];
                if (put(persona, worn, CAPE, nineties > 1 ? capes[1] : capes[0])) return;
            }
        }
        int chance = persona.archetype == Native950LivePersona.Archetype.NEWCOMER ? 15 : 55;
        if (r.nextInt(100) < chance) put(persona, worn, CAPE, OTHER_CAPES[r.nextInt(OTHER_CAPES.length)]);
    }

    private static void neck(Native950LivePersona persona, Random r, int[] worn) {
        if (r.nextInt(100) < 25) return;
        int[] pool;
        if (persona.archetype == Native950LivePersona.Archetype.NEWCOMER || persona.archetype == Native950LivePersona.Archetype.SKILLER) pool = CASUAL_NECKS;
        else switch (persona.style) {
            case RANGED: pool = RANGED_NECKS; break;
            case MAGIC: pool = MAGIC_NECKS; break;
            case NECRO: pool = NECRO_NECKS; break;
            default: pool = MELEE_NECKS;
        }
        // Wealthier accounts reach further down each list (the late entries are the expensive ones).
        int reach = Math.max(1, (int) Math.ceil(pool.length * Math.min(1.0, 0.35 + persona.wealth)));
        put(persona, worn, NECK, pool[r.nextInt(reach)]);
    }

    private static void fashion(Native950LivePersona persona, Random r, int[] worn) {
        if (persona.fashion < 0.82) return;
        int hat = persona.wealth > 0.9 && r.nextInt(100) < 35 ? PARTYHATS[r.nextInt(PARTYHATS.length)] : FANCY_HATS[r.nextInt(FANCY_HATS.length)];
        int previous = worn[HEAD];
        worn[HEAD] = 0;
        if (!put(persona, worn, HEAD, hat)) worn[HEAD] = previous;
    }

    /** Places a piece only if the paired cache can render it in that slot and the persona may wear it. */
    static boolean put(Native950LivePersona persona, int[] worn, int slot, int id) {
        if (id <= 0) return false;
        Native950EquipmentTypes.Type type;
        try { type = Native950EquipmentTypes.resolve(id); } catch (RuntimeException unavailable) { return false; }
        if (type == null || type.slot != slot || !type.genderSupported(persona.male)) return false;
        for (Map.Entry<Integer, Integer> requirement : type.requirements.entrySet()) {
            int skill = requirement.getKey();
            if (skill < 0 || skill >= Native950LivePersona.SKILL_COUNT || persona.level(skill) < requirement.getValue()) return false;
        }
        worn[slot] = id;
        return true;
    }

    /** The appearance encoder refuses a body when a worn piece hides another worn piece (two-handers, hoods). */
    private static void resolveConflicts(Native950LivePersona persona, int[] worn) {
        for (int pass = 0; pass < 3; pass++) {
            boolean changed = false;
            for (int slot = 0; slot < SLOTS; slot++) {
                if (worn[slot] <= 0) continue;
                Native950EquipmentTypes.Type type = Native950EquipmentTypes.resolve(worn[slot]);
                if (type == null) { worn[slot] = 0; changed = true; continue; }
                for (int hidden : new int[]{type.hide1, type.hide2}) {
                    if (hidden < 0 || hidden >= SLOTS || hidden == slot || worn[hidden] <= 0) continue;
                    // Keep the main piece (weapon, body, cape) and drop what it covers.
                    worn[hidden] = 0; changed = true;
                }
            }
            if (!changed) return;
        }
    }

    /** Ids worn in slot order; for diagnostics and the acceptance wardrobe-diversity check. */
    static String describe(int[] worn) { return Arrays.toString(worn); }
}
