package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * Woodcutting modifiers from the current RS3 wiki (fetched 25 Sep 2026; raw pages in temp/woodcutting/wiki):
 *
 * <ul>
 *   <li><b>Success</b> (Woodcutting, "Mechanics / Buffs"): high-chance multipliers, each followed by a floor -
 *       oaken/willow/maple sentinel outfit 1.05, nature's sentinel outfit 1.07, Ring of Whispers 1.03; Sana's
 *       fyrtorch "+6% chance of successfully cutting logs ... stacks with the Nature's sentinel outfit" is applied
 *       the same way. Invisible levels from a familiar (Beaver: 2) become
 *       {@code floor(boost * floor(10 * (high - low) / 98) / 10)}, added to both chances after the multipliers.</li>
 *   <li><b>Experience</b> (Lumberjack outfit): hat, top, legs and boots 1% each plus a 1% set bonus (5%). The
 *       sentinel pieces inherit only their corresponding previously worn Lumberjack piece, including stored clothing.</li>
 *   <li><b>Extra logs</b>: Seer's headband 1 - "Receive 2 logs instead of 1 when cutting normal trees; grants no
 *       extra experience"; headband 2+ - experience for both logs and "10 extra experience per log when cutting
 *       maple trees". Sana's fyrtorch - "+20% chance of receiving an extra log. This extra log provides
 *       experience."</li>
 *   <li><b>Bird's nests</b> (Bird's nests, "Obtaining"): sentinel outfit +5% / nature's +7%, Brooch of the Gods
 *       +20%. Active tree-shaking scrimshaws add 300% / superior 400%. The strung rabbit foot
 *       and Woodcutting cape have unpublished increases and are not assigned guessed percentages.</li>
 * </ul>
 *
 * Every item id is checked against its 950 cache name before it counts, so a moved id disables its boost rather
 * than granting it to an unrelated item.
 */
public final class Native950WoodcuttingBoosts {
    private Native950WoodcuttingBoosts() { }

    /** Eternal magic tree:635 XP at100-102, +2% from level103 (RS3 Wiki37179114). */
    public static double baseExperience(Player p,Native950WoodcuttingTables.Family family) {
        if(family==null)return 0;
        return family.xp()*(family.logId==58250&&family.is("timed")&&p!=null
                &&p.getSkills().getLevel(com.rs.game.player.Skills.WOODCUTTING)>=103?1.02:1.0);
    }

    static final int RING_OF_WHISPERS = 39431, SANAS_FYRTORCH = 52246, BROOCH_OF_THE_GODS = 50462;
    static final int[] LUMBERJACK = {10941, 10939, 10940, 10933}; // hat, top, legs, boots
    static final int[] LUMBERJACK_ALT = {-1, 10945, -1, -1};      // the second Lumberjack top id
    /** Sentinel pieces by variant: helm, chest, trunks, branch, boots (oaken, willow, maple, nature's). */
    static final int[][] SENTINEL = {
            {39730, 39731, 39732, 39733, 39734}, {39735, 39736, 39737, 39738, 39739},
            {39740, 39741, 39742, 39743, 39744}, {39745, 39746, 39747, 39748, 39749}};
    static final String[] SENTINEL_PREFIX = {"Oaken", "Willow", "Maple", "Nature's"};
    static final String[] SENTINEL_PART = {"helm", "chest", "trunks", "branch", "boots"};
    /** The sentinel piece that stands in for each lumberjack piece (hat, top, legs, boots). */
    static final int[] SENTINEL_FOR_LUMBERJACK = {0, 1, 2, 4};
    static final int[] HEADBAND_1 = {14631, 42481}, HEADBAND_2_PLUS = {14662, 14663, 19763, 42482, 42483, 42484};
    static final int BEAVER = 6808, BEAVER_LEVELS = 2;

    private static final Map<Integer, String> NAMES = new HashMap<>();
    static {
        NAMES.put(RING_OF_WHISPERS, "Ring of Whispers"); NAMES.put(SANAS_FYRTORCH, "Sana's fyrtorch");
        NAMES.put(BROOCH_OF_THE_GODS, "Brooch of the Gods"); NAMES.put(50464, "Brooch of the Gods");
        String[] lj = {"Lumberjack hat", "Lumberjack top", "Lumberjack legs", "Lumberjack boots"};
        for (int i = 0; i < 4; i++) NAMES.put(LUMBERJACK[i], lj[i]);
        NAMES.put(10945, "Lumberjack top");
        for (int v = 0; v < 4; v++) for (int p = 0; p < 5; p++)
            NAMES.put(SENTINEL[v][p], SENTINEL_PREFIX[v] + " sentinel " + SENTINEL_PART[p]);
        for (int id : HEADBAND_1) NAMES.put(id, "Seer's headband 1");
        NAMES.put(14662, "Seer's headband 2"); NAMES.put(14663, "Seer's headband 3"); NAMES.put(19763, "Seer's headband 4");
        NAMES.put(42482, "Seer's headband 2"); NAMES.put(42483, "Seer's headband 3"); NAMES.put(42484, "Seer's headband 4");
    }
    private static final Map<Integer, Boolean> CHECKED = new HashMap<>();

    /** True when this id is still the item the wiki names in the running cache. */
    static synchronized boolean named(int id) {
        Boolean known = CHECKED.get(id);
        if (known != null) return known;
        String expected = NAMES.get(id);
        boolean ok = false;
        try {
            ItemDefinitions def = ItemDefinitions.getItemDefinitions(id);
            ok = expected != null && def != null && expected.equals(def.getName());
        } catch (RuntimeException unavailable) { ok = false; }
        CHECKED.put(id, ok);
        return ok;
    }

    /** Ids whose 950 cache name no longer matches the wiki name (empty when every boost is live). */
    static java.util.List<Integer> drifted() {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        for (int id : new java.util.TreeSet<>(NAMES.keySet())) if (!named(id)) out.add(id);
        return out;
    }

    static boolean wearing(Player p, int id) {
        if (p == null || p.getEquipment() == null || !named(id)) return false;
        for (Item item : p.getEquipment().getItems().getItems()) if (item != null && item.getId() == id) return true;
        return false;
    }

    /** 0 none, 1 one matching base set with optional nature pieces, 2 the full nature set. */
    static int sentinelSet(Player p) {
        int variant = -1;
        boolean natures = true;
        for (int part = 0; part < 5; part++) {
            int worn = -1;
            for (int v = 0; v < 4; v++) if (wearing(p, SENTINEL[v][part])) { worn = v; break; }
            if (worn < 0) return 0;
            if (worn == 3) continue;
            natures = false;
            if (variant >= 0 && variant != worn) return 0;
            variant = worn;
        }
        return natures ? 2 : 1;
    }
    // ------------------------------------------------------------------ success chance

    /** The high-chance multipliers in 1/1000, applied in this order, each followed by a floor. */
    static int[] highMultipliers(Player p) {
        int set = sentinelSet(p);
        int[] out = new int[4]; int n = 0;
        if (set == 2) out[n++] = 1070; else if (set == 1) out[n++] = 1050;
        if (Native950WoodcuttingSkills15Idols.successRate(p)) out[n++] = 1100; // SKILLS15 woodcutting: overgrown idol success rate (Buffs table 1.1)
        if (wearing(p, RING_OF_WHISPERS)) out[n++] = 1030;
        if (wearing(p, SANAS_FYRTORCH)) out[n++] = 1060;
        return java.util.Arrays.copyOf(out, n);
    }

    /** Invisible levels from the summoned familiar (Beaver: 2). */
    static int familiarLevels(Player p) {
        NPC familiar = Native950Familiars.activeNpc(p);
        return familiar != null && !familiar.hasFinished() && familiar.getId() == BEAVER ? BEAVER_LEVELS : 0;
    }

    /** The boosted 1/2560000 roll: {@link Native950WoodcuttingRates#roll} with the wiki buffs. */
    public static int roll(Player p, int chance10000, int ratio10000, int power, int level) {
        return Native950InventionToolPerks.honedWoodcutting(p, Native950WoodcuttingRates.roll(chance10000, ratio10000, power, level, highMultipliers(p), familiarLevels(p)), Native950WoodcuttingRates.DENOMINATOR); // BIG8 invention: Honed
    }

    // ------------------------------------------------------------------ experience

    /** Lumberjack bonus in whole percent: 1 per slot worn (a sentinel piece counts for its slot) + 1 for all four. */
    public static int experiencePercent(Player p) {
        Native950SkillingOutfitHistory.recordWorn(p);
        int pieces = 0;
        for (int slot = 0; slot < 4; slot++) {
            boolean worn = wearing(p, LUMBERJACK[slot]) || LUMBERJACK_ALT[slot] > 0 && wearing(p, LUMBERJACK_ALT[slot]);
            if (Native950SkillingOutfitHistory.wasWorn(p, LUMBERJACK[slot]))
                for (int v = 0; v < 4 && !worn; v++) worn = wearing(p, SENTINEL[v][SENTINEL_FOR_LUMBERJACK[slot]]);
            if (worn) pieces++;
        }
        return pieces + (pieces == 4 ? 1 : 0) + (Native950WoodcuttingSkills15Idols.xpBoost(p) ? 5 : 0); // SKILLS15 woodcutting: idol XP boost +5%
    }

    // ------------------------------------------------------------------ extra logs

    /** 0 = none, 1 = Seer's headband 1, 2 = headband 2 or better. */
    public static int headbandTier(Player p) {
        for (int id : HEADBAND_2_PLUS) if (wearing(p, id)) return 2;
        for (int id : HEADBAND_1) if (wearing(p, id)) return 1;
        return 0;
    }

    /** "10 extra experience per log when cutting maple trees" with headband 2 or better. */
    public static double mapleBonus(Player p, Native950WoodcuttingTables.Family family) {
        return family != null && "maple".equals(family.name) && headbandTier(p) >= 2 ? 10.0 : 0.0;
    }

    public static boolean fyrtorch(Player p) { return wearing(p, SANAS_FYRTORCH); }

    // ------------------------------------------------------------------ bird's nests

    /** Additive nest-chance increase: sentinel 5/7, Brooch 20, active scrimshaw 300/400. */
    public static int nestPercent(Player p) {
        int set = sentinelSet(p);
        return (set == 2 ? 7 : set == 1 ? 5 : 0) + (wearing(p, BROOCH_OF_THE_GODS)||wearing(p,50464) ? 20 : 0) + Native950WoodcuttingScrimshaw.nestPercent(p);
    }
}
