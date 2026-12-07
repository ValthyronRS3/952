package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntSupplier;

/**
 * Tier 1 Equilibrium relics: the items they grant, and the effects that can run on the existing
 * gathering, thieving and agility actions. Endless Harvest follows a fishing spot that moves a
 * short way, waits beside a stump until the tree returns, and keeps an archaeology time sprite on
 * the spot being excavated. The feather's prayer offer is 25% of a small prayer lamp, the published rate.
 */
public final class Native950LeagueRelics {
    static final int BOOTS = 59632, HATCHET = 63579, PICKAXE = 63580, HARPOON = 63581, FEATHER = 63582, BAG = 63588;
    static final int POUCH = 63584, MUSHROOM = 59634, SKULL = 59635, CONDUIT = 59636, VOID_SHARD = 63587;
    static final int TIARA = 63590, TRANSMUTER = 63589;
    private static final int ENDLESS = 61522, GOLDEN = 61526, SURVIVAL = 61583, SUPERHEATED = 58429, COOK_FISH = 58438, ANIMAL = 61532, ANACHRONIA_BABY = 61546;
    private static final int DRUID = 61558, NATURE = 58466, ASSASSIN = 58467, VOID = 58468;
    private static final int CRYSTAL_GRACE = 61618, TRANSMUTATION = 61584, ANTIQUARIAN = 61593;
    private static final int CLUE_CONNOISSEUR = 58373, PRODUCTION_MASTER = 58462, DEVOUT = 61602, PERKFECTION = 61609, REJUVENATED = 61617;
    static final int BRIEFCASE = 63592, BROOCH = 63591, DEVOUT_POUCH = 63593, ETHEREAL_SCROLL = 63594, TOOLBOX = 63595;
    private static final int CLUE_TT_3X = 61601, CLUE_GLOBETROTTER_3X = 61600, CLUE_EXTRA_CASKET = 58457, CLUE_MIN_STEPS = 58458;
    private static final int CLUE_MAX_ROLLS = 58459, CLUE_HIDEY_FULL = 61606, CLUE_SEALED_2X = 58510, CLUE_UNLIMITED_SEALED = 47971;
    private static final int PROD_NEVER_BURN = 58461, PROD_INFINITE_URNS = 58463, PROD_PORTABLE = 58464, PROD_SPIRIT_SPAWN = 58465, PROD_MASTERWORK_1 = 61599;
    private static final int PERK_JUNK_TOGGLE = 61609, PERK_MATS_10X = 61612, PERK_NO_CHARGE = 58470, PERK_MACHINE_CAP = 61608;
    private static final int PERK_MACHINE_FAST = 58473, PERK_MACHINE_INV1 = 61610, PERK_HELPFUL = 61607;
    private static final int INV_XP_4X = 61635;
    private static final int BRIEFCASE_TAG = 396, YAK_STORAGE_TAG = 397, SCROLL_LAST_TAG = 398;
    private static final Object DEVOUT_YAK_ACTIVE = new Object();
    private static final int YAK_SLOTS = 32;
    private static final int[] PRODUCTION_SKILLS = {Skills.CONSTRUCTION, Skills.COOKING, Skills.CRAFTING, Skills.FLETCHING, Skills.HERBLORE, Skills.SMITHING};
    private static final int[] SEALED_CLUES = {42006, 42007, 42008, 42009, 42010};
    private static final int[] HIDEY_TELEPORTS = {3223, 3225, 0, 2959, 3439, 0, 3288, 3190, 0};
    private static final Object DEVOUT_XP_TICK = new Object();
    private static final int TRANS_BANK = 61586, CRYSTAL_ESSENCE_BIT = 61585, RUNE_TRIPLE = 61587, RUNE_MAX = 61588;
    private static final int NECRO_GLYPHS = 61589, LIGHTS_NO_ING = 61590, DRAGON_BONE_XP = 61591;
    private static final int MONOLITH_1000 = 61592, AUTO_MATERIALS = 61594, CHRONOTE_10X = 58421, HALF_RESTORE = 58420;
    private static final int SOIL_SCREENER = 58428, ANCIENT_CASKET = 61595, SPRITE_FOCUS = 61581, FIXATE_NO_CAP = 61596;
    private static final int LORE_20 = 61597, DIVINE_GEODE_EXCAV = 61598;
    private static final int RARE_MULT = 58513, INV_MATS = 61630, DG_TOKEN_MULT = 409, BOSSES_FREE = 61634;
    /** Tier 1 passives (any Tier 1 relic claimed). */
    private static final int FARM_GROW_5X = 58515, RUN_ENERGY = 58516, ARCH_SHOP = 58517, RITUAL_SOULS = 58531, BOSS_RESPAWN = 61631;
    /** Tier 2 passives (any Tier 2 relic claimed). */
    private static final int THALER_10X = 58514, SLAYER_REAPER_5X = 58523, REPUTATION_5X = 61632, LORE_30 = 61633;
    private static final int ANCIENT_CASKET_ITEM = 49958, DRAGON_BONES = 536;
    /** Golden Touch: banked herb / secondary bundles from chests and safes. */
    private static final int[] THIEVING_HERBS = {199, 201, 203, 205, 207, 209, 211, 213, 215, 217, 219, 2485, 3049, 3051};
    private static final int[] THIEVING_SECONDARIES = {221, 223, 225, 231, 235, 239, 241, 245, 247, 9736};
    static final double TRANSMUTE_XP = 10;
    /** Wiki: Convergence / Divergence transmute up to 10 items per cast. */
    static final int TRANSMUTE_BATCH = 10;
    private static Map<Integer, int[]> transmuteLadders;
    private static final Object CRYSTAL_ESSENCE_WINDOW = new Object();
    private static final Object SLAYER_AMOUNT = new Object();
    private static final int DIVINE_CHARGE = 36390, CRYSTAL_ESSENCE = 63585, CLUE_BOX = 41986;
    /** Wiki Divine geode (Equilibrium): Open / Open-all -> 5-15 noted Archaeology materials, equal 1/45. */
    static final int DIVINE_GEODE = 63586;
    /**
     * Wiki Divine geode loot table (fetched 17 Oct 2026): every published Archaeology material except the two
     * Campus tutorial mats (Imperial iron, Purpleheart wood). Each row is 5-15 noted at 1/45.
     */
    private static final int[] DIVINE_GEODE_MATERIALS = {
            49466, 49506, 49446, 49468, 61707, 49508, 61699, 49496, 50686, 61703,
            49498, 49486, 50688, 49500, 50690, 49488, 49502, 50692, 49448, 49450,
            49504, 49510, 61701, 49490, 49452, 49476, 49478, 50694, 49454, 49470,
            49456, 49458, 49492, 49472, 49460, 61705, 49512, 49462, 49480, 49482,
            49494, 49464, 49474, 49484, 49514};
    /** Sealed clues, easy through master. Every shard pays 1-3 of one tier. */
    private static final int[] SEALED = {42006, 42007, 42008, 42009, 42010};
    /** Pale through incandescent. The value-1 copies of the same names are not the divination energies. */
    private static final int[] ENERGIES = {29313, 29314, 29315, 29316, 29317, 29318, 29319, 29320, 29321, 29322, 29323, 29324};
    private static final int[] FLASKS = {32843, 23191};
    private static final int[] GEMS = {1623, 1621, 1619, 1617, 1631};
    private static final int[] STONES = {
            44799, 44800, 44801, 44804, 44802, 44803, 44805, 44807, 44808, 44806,
            44809, 44810, 44811, 44812, 44813, 44814, 44815, 57174, 59209};
    /** Wiki Void shard invention table: 22 uncommon, then 8/100 of the 33 rare. Slots match divine-blessing-materials. */
    private static final int[] UNCOMMON_PARTS = {24, 25, 27, 28, 30, 31, 32, 34, 35, 36, 37, 38, 39, 40, 41, 42, 33, 29, 23, 26, 22, 79};
    private static final int[] RARE_PARTS = {
            52, 43, 46, 47, 48, 49, 50, 51, 53, 54, 55, 56, 58, 59, 60, 61, 63, 65, 66, 67,
            44, 57, 62, 45, 70, 69, 71, 72, 74, 73, 64, 80, 81};
    /** {id, min, max}. noted() leaves the stackable ammunition as itself. 36 rows, one each inside the dragon group. */
    private static final int[][] DRAGON = {
            {25932, 1, 1}, {7158, 1, 1}, {11212, 10, 60}, {11237, 20, 120}, {1377, 1, 1}, {25776, 1, 1},
            {29540, 1, 1}, {14484, 1, 1}, {25555, 1, 1}, {1215, 1, 1}, {25707, 1, 1}, {11230, 10, 60},
            {25916, 10, 60}, {3204, 1, 1}, {6739, 1, 1}, {1305, 1, 1}, {25740, 1, 1}, {1434, 1, 1},
            {25689, 1, 1}, {15259, 1, 1}, {4587, 1, 1}, {25758, 1, 1}, {1249, 1, 1}, {29543, 10, 60},
            {29544, 10, 60}, {29534, 1, 1}, {29537, 1, 1}, {11732, 1, 1}, {3140, 1, 1}, {11335, 1, 1},
            {1149, 1, 1}, {14479, 1, 1}, {4087, 1, 1}, {4585, 1, 1}, {24365, 1, 1}, {1187, 1, 1}};
    /** 7 binding contracts and 79 pouches. Each is 1-5, noted. */
    private static final int[] FAMILIARS = {
            49408, 49417, 49402, 49411, 49405, 49420, 49414,
            19622, 12059, 12009, 12049, 12055, 12063, 12091, 60472, 12065, 12021, 12818,
            12780, 12798, 12814, 12073, 12087, 12071, 12101, 12103, 12105, 12107, 12095,
            12097, 12099, 12075, 12816, 12041, 12061, 12007, 12035, 12027, 12077, 12531,
            12812, 12784, 12810, 12023, 12085, 12037, 12015, 12045, 12079, 12123, 12031,
            12029, 12033, 12057, 14623, 12792, 12069, 12011, 12081, 12782, 12794, 12013,
            12802, 12804, 12806, 12025, 52825, 31328, 12017, 12788, 34852, 12776, 12083,
            31410, 31412, 31414, 31416, 12039, 32829, 12786, 12089, 12796, 12822, 12093, 12790, 36060};
    private static final int[] PORTERS = {29275, 29277, 29279, 29281, 29283, 29285};
    private static final int[] GRIMY = {199, 201, 203, 205, 207, 3049, 12174, 209, 14836, 211, 213, 3051, 215, 2485, 217, 219};
    private static final int[] CHARMS = {12158, 12159, 12160, 12163};
    private static final int[] CLEAN_HERB = {249, 251, 253, 255, 257, 259, 261, 263, 265, 267, 269, 2481, 2998, 3000, 12172};
    private static final int[] UNFINISHED = {91, 93, 95, 97, 99, 101, 103, 105, 107, 109, 111, 2483, 3002, 3004, 12181};
    /** Toggleable effects. Endless Harvest's bank and Golden Touch's feathers are also the relics' chosen bits. */
    private static final int BANK_TOGGLE = 61522, UPGRADE_TOGGLE = 61523, FEATHER_TOGGLE = 61526;
    /** Retail furnace make-x stops at 28. Superheated raises that continuous smelt to 60. */
    private static final int SMELT_CAP = 28, SUPERHEATED_SMELT_CAP = 60;
    private static final int[] CEREMONIAL_BARS = {2349, 2351, 2353, 2359, 2361, 2363};
    private static final int COINS = 995, BAG_TAG = 391, VOID_TAG = 392, POUCH_TAG = 393, BAG_TYPES = 3, BAG_EACH = 150;
    /** Thera's pouch: every grimy herb and charm type, wiki-silent capacity so each stack tops out at a short. */
    private static final int POUCH_EACH = 32000;
    /** Clock-aligned windows from the Voidwalker page: one roll per minute, one shard per three minutes. */
    private static final long VOID_MINUTE = 60_000L, VOID_TRIO = 180_000L;
    private static final Object BOOT_TICKS = new Object();
    /** Wiki Goldenhawk boots: Agility XP every 10 ticks (6 s); base is 1/6 of a small agility lamp. */
    static final int BOOT_INTERVAL = 10;

    /** 0-99. A roll under 10 upgrades a gathered fish, ore or log. The acceptance test pins it. */
    static IntSupplier upgradeRoll = () -> ThreadLocalRandom.current().nextInt(100);


    private Native950LeagueRelics() { }

    public static boolean endlessHarvest(Player player) { return chosen(player, ENDLESS); }
    public static boolean goldenTouch(Player player) { return chosen(player, GOLDEN); }
    public static boolean survivalist(Player player) { return chosen(player, SURVIVAL); }
    /** Animal Wrangler. The bank checkbox is the same bit as the choice. */
    public static boolean animalWrangler(Player player) { return chosen(player, ANIMAL); }
    public static boolean wranglerBank(Player player) { return toggledOn(player, ANIMAL); }
    /** The Anachronia-baby checkbox. Off is 2, so the relic stays chosen. */
    public static boolean anachroniaBabies(Player player) { return toggledOn(player, ANACHRONIA_BABY); }
    /** Superheated. Doubling smelted bars is always on; it is not one of the relic's checkboxes. */
    public static boolean superheated(Player player) { return chosen(player, SUPERHEATED); }
    /** The burn-logs checkbox. Off is 2, so the relic stays chosen. */
    public static boolean burnLogs(Player player) { return toggledOn(player, SUPERHEATED); }
    /** The cook-fish checkbox. */
    public static boolean cookFish(Player player) { return toggledOn(player, COOK_FISH); }
    /** Divine Druid. The unfinished-potion checkbox is the same bit as the choice. */
    public static boolean divineDruid(Player player) { return chosen(player, DRUID); }
    public static boolean unfinishedPotions(Player player) { return toggledOn(player, DRUID); }
    public static boolean naturesNetwork(Player player) { return chosen(player, NATURE); }
    public static boolean assassinsInsight(Player player) { return chosen(player, ASSASSIN); }
    public static boolean voidwalker(Player player) { return chosen(player, VOID); }
    public static boolean crystalGrace(Player player) { return chosen(player, CRYSTAL_GRACE); }
    public static boolean transmutation(Player player) { return chosen(player, TRANSMUTATION); }
    /** Relics page checkbox: Low/High Alchemy become Divine Convergence / Divergence. */
    public static boolean transmutationSpells(Player player) { return toggledOn(player, TRANSMUTATION); }
    public static boolean antiquarian(Player player) { return chosen(player, ANTIQUARIAN); }
    public static boolean clueConnoisseur(Player player) { return chosen(player, CLUE_CONNOISSEUR); }
    public static boolean productionMaster(Player player) { return chosen(player, PRODUCTION_MASTER); }
    public static boolean devout(Player player) { return chosen(player, DEVOUT); }
    public static boolean perkfection(Player player) { return chosen(player, PERKFECTION); }
    public static boolean rejuvenated(Player player) { return chosen(player, REJUVENATED); }
    public static boolean perkfectionNoJunk(Player player) { return perkfection(player) && toggledOn(player, PERK_JUNK_TOGGLE); }
    static boolean brooch(Player player) { return productionMaster(player) && holds(player, BROOCH); }
    public static boolean transmutationBank(Player player) { return toggledOn(player, TRANS_BANK); }
    public static boolean bossesSkipKc(Player player) { return effect(player, BOSSES_FREE); }
    public static int inventionMatsTier(Player player) { return !Native950Leagues.enabled() || player == null ? 0 : player.getVarsManager().getBitValue(INV_MATS); }
    public static int dgTokenMultiplier(Player player) {
        if (!Native950Leagues.enabled() || player == null) return 1;
        int mult = player.getVarsManager().getBitValue(DG_TOKEN_MULT);
        return mult > 0 ? mult : 1;
    }
    public static int rareDropMultiplier(Player player) {
        if (!Native950Leagues.enabled() || player == null) return 1;
        int mult = player.getVarsManager().getBitValue(RARE_MULT);
        return mult > 1 ? mult : 1;
    }
    /** Relic effect varbit at least its claimed value (toggle or passive). */
    static boolean effect(Player player, int bit) {
        return Native950Leagues.enabled() && player != null && player.getVarsManager().getBitValue(bit) != 0;
    }

    /** Wiki: All Farming crops grow 5x faster. */
    public static int farmingGrowthSpeed(Player player) {
        return effect(player, FARM_GROW_5X) ? 5 : 1;
    }
    /** Wiki: Run energy rapidly replenishes to 100%. */
    public static boolean rapidRunEnergy(Player player) {
        return effect(player, RUN_ENERGY);
    }
    /** Wiki: Archaeology Guild Shop needs no qualification. */
    public static boolean archaeologyShopOpen(Player player) {
        return effect(player, ARCH_SHOP);
    }
    /** Wiki: Necromancy ritual souls +400% (5x total). */
    public static int ritualSoulMultiplier(Player player) {
        if (!effect(player, RITUAL_SOULS)) return 1;
        int bit = player.getVarsManager().getBitValue(RITUAL_SOULS);
        return bit >= 100 ? 1 + bit / 100 : 5;
    }
    /** Wiki: Boss instance respawn timers are faster (about half). */
    public static int bossRespawnTicks(Player player, int ticks) {
        if (ticks < 1 || !effect(player, BOSS_RESPAWN)) return ticks;
        return Math.max(1, ticks / 2);
    }
    /** Wiki: Thaler quantity 10x (tier 2). */
    public static int thalerMultiplier(Player player) {
        if (!effect(player, THALER_10X)) return 1;
        int bit = player.getVarsManager().getBitValue(THALER_10X);
        return bit > 1 ? bit : 10;
    }
    /** Wiki: Slayer / Reaper points 5x when completing tasks. */
    public static int slayerPointsMultiplier(Player player) {
        return effect(player, SLAYER_REAPER_5X) ? 5 : 1;
    }
    /** Wiki: Heart / Menaphos / Farming reputation +400% (5x). */
    public static int reputationMultiplier(Player player) {
        return effect(player, REPUTATION_5X) ? 5 : 1;
    }
    /** Wiki: Archaeology lore pages 30% more common (tier 2). */
    public static int loreDenominator(Player player, int denominator) {
        if (denominator < 1 || !effect(player, LORE_30)) return denominator;
        return Math.max(1, (int) Math.round(denominator * 0.7D));
    }
    /**
     * Survivalist doubles yield without awarding XP for the extra. Returns the amount of that yield
     * that should count toward experience (the pre-double amount).
     */
    public static int survivalistXpAmount(Player player, int skill, int yieldedAmount, int baseAmount) {
        if (yieldedAmount < 1 || baseAmount < 1) return Math.max(0, yieldedAmount);
        if (!survivalist(player) || !gathering(skill) || yieldedAmount <= baseAmount) return yieldedAmount;
        return baseAmount;
    }
    /** Animal Wrangler: guaranteed Hunter catch, except marasamaw plants. */
    public static boolean hunterGuaranteed(Player player, boolean marasamaw) {
        return animalWrangler(player) && !marasamaw;
    }
    /** Animal Wrangler: PoF buyers pay 1.7x a healthy adolescent's base beans. */
    public static double farmBuyerBeanFactor(Player player) {
        return animalWrangler(player) ? 1.7D : 1.0D;
    }
    /** Divine Druid: weave energy cost halved (rounded down, at least 1). */
    public static int weaveEnergyCost(Player player, int cost) {
        if (cost < 1 || !divineDruid(player)) return cost;
        return Math.max(1, cost / 2);
    }
    /** Divine Druid: familiar interact skill boosts are tripled. */
    public static int familiarSkillBoost(Player player, int baseLevel, int boostPercent) {
        int boosted = baseLevel + 1 + baseLevel * boostPercent / 100;
        if (!divineDruid(player) || boosted <= baseLevel) return boosted;
        return baseLevel + (boosted - baseLevel) * 3;
    }
    /** Thera's pouch in backpack while Divine Druid is chosen. */
    public static boolean theraHeld(Player player) {
        return divineDruid(player) && holds(player, POUCH);
    }
    /** Wiki: Thera replaces spirit shards and empty pouches when infusing. */
    public static boolean theraWaives(Player player, int itemId) {
        return theraHeld(player) && (itemId == Native950Summoning.SHARDS || itemId == Native950Summoning.EMPTY_POUCH);
    }
    /** Charms (and other pouch-stored items) available from Thera's pouch storage. */
    public static int theraStored(Player player, int itemId) {
        if (!theraHeld(player) || itemId < 1) return 0;
        Pouch pouch = pouch(player);
        for (int i = 0; i < pouch.count; i++) if (pouch.ids[i] == itemId) return Math.max(0, pouch.amounts[i]);
        return 0;
    }
    /** Remove materials from Thera storage after a successful infusion that used them. */
    public static void theraTake(Player player, int itemId, int amount) {
        if (!theraHeld(player) || amount < 1) return;
        Pouch pouch = pouch(player);
        for (int i = 0; i < pouch.count && amount > 0; i++) {
            if (pouch.ids[i] != itemId || pouch.amounts[i] < 1) continue;
            int take = Math.min(amount, pouch.amounts[i]);
            pouch.amounts[i] -= take;
            amount -= take;
        }
        pouch.compact();
        savePouch(player, pouch);
    }
    /**
     * Strip waived shard/empty-pouch costs; charm shortfall is left for {@link #theraCommitInfuse}
     * after the backpack exchange succeeds. Returns null when Thera storage cannot cover a shortfall.
     */
    public static Item[] theraInfuseInputs(Player player, Item[] inputs) {
        if (!theraHeld(player) || inputs == null) return inputs;
        List<Item> kept = new ArrayList<>();
        for (Item item : inputs) {
            if (item == null) continue;
            if (theraWaives(player, item.getId())) continue;
            int stored = theraStored(player, item.getId());
            int fromBag = 0;
            for (Item held : player.getInventory().items.getItems())
                if (held != null && held.getId() == item.getId()) fromBag += held.getAmount();
            int needFromPouch = Math.max(0, item.getAmount() - fromBag);
            if (needFromPouch > stored) return null;
            int remain = item.getAmount() - needFromPouch;
            if (remain > 0) kept.add(new Item(item.getId(), remain));
        }
        return kept.toArray(new Item[0]);
    }
    /** After a successful Summoning infusion exchange, debit Thera storage for charm shortfall. */
    public static void theraCommitInfuse(Player player, Item[] originalInputs, Item[] bagOnly) {
        if (!theraHeld(player) || originalInputs == null || bagOnly == null) return;
        Map<Integer, Integer> bagNeed = new HashMap<>();
        for (Item item : bagOnly) if (item != null) bagNeed.merge(item.getId(), item.getAmount(), Integer::sum);
        for (Item item : originalInputs) {
            if (item == null || theraWaives(player, item.getId())) continue;
            int fromPouch = item.getAmount() - bagNeed.getOrDefault(item.getId(), 0);
            if (fromPouch > 0) theraTake(player, item.getId(), fromPouch);
        }
    }
    /** Bars one furnace action may smelt. */
    public static int smeltCap(Player player) { return superheated(player) ? SUPERHEATED_SMELT_CAP : SMELT_CAP; }
    /** Ceremonial sword metal 0-5: bronze, iron, steel, mithril, adamant, rune. */
    public static int ceremonialBar(int metal) {
        return metal >= 0 && metal < CEREMONIAL_BARS.length ? CEREMONIAL_BARS[metal] : -1;
    }

    /** Endless Harvest's "sent to your bank" toggle. */
    public static boolean endlessBanking(Player player) { return toggledOn(player, BANK_TOGGLE); }

    private static boolean chosen(Player player, int bit) {
        return Native950Leagues.enabled() && player != null && player.getVarsManager().getBitValue(bit) != 0;
    }

    /** A toggleable relic effect that is chosen and ticked on the Relics page. */
    public static boolean toggledOn(Player player, int bit) {
        return Native950Leagues.enabled() && player != null
                && player.getVarsManager().getBitValue(bit) == Native950Leagues.TOGGLE_ON;
    }

    /** Login and a fresh claim. A missing relic item is returned; nothing already carried or banked is duplicated. */
    public static void supply(Player player) {
        if (!Native950Leagues.enabled() || player == null) return;
        if (goldenTouch(player)) give(player, BOOTS);
        if (survivalist(player)) { give(player, BAG); give(player, PICKAXE); give(player, HATCHET); give(player, HARPOON); }
        if (divineDruid(player)) give(player, POUCH);
        if (naturesNetwork(player)) give(player, MUSHROOM);
        if (assassinsInsight(player)) give(player, SKULL);
        if (voidwalker(player)) give(player, CONDUIT);
        if (crystalGrace(player)) give(player, TIARA);
        if (transmutation(player)) give(player, TRANSMUTER);
        if (bossesSkipKc(player)) Native950Toolbelt.unlockAll(player);
        if (antiquarian(player)) antiquarianOnClaim(player);
        if (clueConnoisseur(player)) give(player, BRIEFCASE);
        if (productionMaster(player)) give(player, BROOCH);
        if (devout(player)) { give(player, DEVOUT_POUCH); give(player, ETHEREAL_SCROLL); }
        if (perkfection(player)) { give(player, TOOLBOX); perkfectionOnClaim(player); }
    }

    /** Tier 6 Perkfection: unlock every dwarven and cave goblin technology-tree blueprint for discovery. */
    static void perkfectionOnClaim(Player player) {
        if (!perkfection(player)) return;
        Native950InventionTechTree.leagueUnlockAll(player);
        boolean[] flags = Native950InventionDiscovery.leagueDiscoverAll(player);
        if (flags != null) player.sendMessage("Perkfection unlocks every dwarven and cave goblin blueprint for discovery.");
    }

    /** Carried or worn, which is what a tool has to be to swing. The bank does not count. */
    static boolean holds(Player player, int id) {
        if (player == null) return false;
        if (player.getInventory().containsItem(id, 1)) return true;
        Item weapon = player.getEquipment().getItem(Equipment.SLOT_WEAPON);
        Item shield = player.getEquipment().getItem(Equipment.SLOT_SHIELD);
        return weapon != null && weapon.getId() == id || shield != null && shield.getId() == id;
    }

    /** Wiki: Deities' Transmuter must be in the backpack to cast Convergence / Divergence. */
    static boolean backpackTransmuter(Player player) {
        return player != null && player.getInventory() != null && player.getInventory().containsItem(TRANSMUTER, 1);
    }

    /** Wiki: infinite nature runes while the Transmuter is in the backpack or pocket. */
    static boolean carriesTransmuter(Player player) {
        if (backpackTransmuter(player)) return true;
        if (player == null || player.getEquipment() == null) return false;
        Item pocket = player.getEquipment().getItem(Equipment.SLOT_POCKET);
        return pocket != null && pocket.getId() == TRANSMUTER;
    }

    private static void give(Player player, int id) {
        if (owns(player, id)) return;
        ItemDefinitions def = ItemDefinitions.getItemDefinitions(id);
        String name = def != null && def.getName() != null ? def.getName() : ("item " + id);
        if (Native950Skilling.giveItem(player, id, 1)) {
            player.sendMessage("Your relic grants you " + name + ".");
            return;
        }
        if (player.getInventory().addItem(id, 1)) {
            player.sendMessage("Your relic grants you " + name + ".");
            return;
        }
        if (player.getBank() != null) {
            player.getBank().addItem(new Item(id, 1), true);
            if (owns(player, id)) {
                player.sendMessage("Your relic banks " + name + ".");
                return;
            }
        }
        player.sendMessage("Your relic could not grant " + name + ". Make room in your backpack or bank, then relog.");
    }

    static boolean owns(Player player, int id) {
        if (player.getInventory().containsItem(id, 1)) return true;
        for (int slot = 0; slot <= Equipment.SLOT_WINGS; slot++) {
            Item worn = player.getEquipment().getItem(slot);
            if (worn != null && worn.getId() == id) return true;
        }
        return player.getBank() != null && player.getBank().getItem(id) != null;
    }

    /** Doubled and possibly upgraded. {@code banked} means it is already in the bank. */
    public static final class Yield {
        public final int id, amount;
        public final boolean banked;
        Yield(int id, int amount, boolean banked) { this.id = id; this.amount = amount; this.banked = banked; }
    }

    public static Yield yield(Player player, int skill, int id, int amount) {
        if (!Native950Leagues.enabled() || player == null || id <= 0 || amount <= 0) return new Yield(id, amount, false);
        int next = id;
        int count = amount;
        if (survivalist(player) && gathering(skill)) count *= 2;
        if (toggledOn(player, UPGRADE_TOGGLE) && (skill == Skills.FISHING || skill == Skills.MINING || skill == Skills.WOODCUTTING)
                && upgradeRoll.getAsInt() < 10) {
            int up = nextTier(skill, id);
            if (up > 0) next = up;
        }
        if (skill == Skills.MINING || skill == Skills.FISHING || skill == Skills.WOODCUTTING || skill == Skills.ARCHAEOLOGY)
            druidGather(player);
        if (endlessBanking(player) && gathering(skill) || wranglerBank(player) && skill == Skills.FISHING) {
            bank(player, new Item(next, count));
            return new Yield(next, count, true);
        }
        return new Yield(next, count, false);
    }

    private static final int[] CLEAN_HERBS = {249, 251, 253, 255, 257, 2998, 12172, 259, 261, 263, 3000, 265, 2481, 267, 269};
    private static final int[] BONUS_SEEDS = {5291, 5292, 5293, 5294, 5295, 5296, 5297, 5298, 5299, 5300, 5301, 5302, 5303, 5304, 5312, 5313, 5314, 5315, 5316, 5283, 5284, 5285, 5286, 5287, 5288, 5289};
    private static final int[] WOOD_SPIRITS = {54915, 54916, 54917, 54918, 54919, 54920, 54921, 54922, 54923, 54924, 58255};

    /**
     * Animal Wrangler: a caught fish, a captured hunter creature or a gathered farm animal can send a
     * clean herb, a wood spirit or a seed to the bank. Fishing and hunter also have a small chance of a baby animal.
     */
    public static void wranglerBonus(Player player, String source) {
        if (!animalWrangler(player) || player == null || player.getBank() == null) return;
        if (ThreadLocalRandom.current().nextInt(100) < 33) {
            int id = bonusSupply();
            if (id > 0) {
                bank(player, new Item(id, 1));
                player.sendMessage("Animal Wrangler sends a bonus to your bank.");
            }
        }
        if (("fish".equals(source) || "hunter".equals(source)) && ThreadLocalRandom.current().nextInt(100) < 2) {
            int baby = bonusAnimal(anachroniaBabies(player));
            if (baby > 0) {
                bank(player, new Item(baby, 1));
                player.sendMessage("Animal Wrangler sends a farm animal to your bank.");
            }
        }
    }

    private static int bonusSupply() {
        int roll = ThreadLocalRandom.current().nextInt(3);
        int[] table = roll == 0 ? CLEAN_HERBS : roll == 1 ? WOOD_SPIRITS : BONUS_SEEDS;
        for (int i = 0; i < table.length; i++) {
            int id = table[ThreadLocalRandom.current().nextInt(table.length)];
            if (namedItem(id)) return id;
        }
        return -1;
    }

    private static int bonusAnimal(boolean anachronia) {
        List<Native950PofData.Breed> pool = new ArrayList<Native950PofData.Breed>();
        for (Native950PofData.Breed breed : Native950PofData.BREEDS) {
            if (breed.unchecked.length == 0) continue;
            boolean root = breed.species >= Native950PofData.FROG;
            if (!root || anachronia) pool.add(breed);
        }
        if (pool.isEmpty()) return -1;
        Native950PofData.Breed breed = pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
        int id = breed.unchecked[0];
        return namedItem(id) ? id : -1;
    }

    private static boolean namedItem(int id) {
        try {
            ItemDefinitions def = ItemDefinitions.getItemDefinitions(id);
            return def != null && def.name != null && def.name.length() > 0 && !"null".equalsIgnoreCase(def.name);
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    private static boolean gathering(int skill) {
        return skill == Skills.ARCHAEOLOGY || skill == Skills.FARMING || skill == Skills.FISHING
                || skill == Skills.MINING || skill == Skills.WOODCUTTING;
    }

    static void bank(Player player, Item item) {
        if (player.getBank() != null && item != null && item.getAmount() > 0) player.getBank().addItem(item, false);
    }

    static void bankAll(Player player, List<Item> items) {
        if (items == null) return;
        for (Item item : items) bank(player, item);
    }

    /**
     * Cooks fish just caught. The Cooking level is not required and the fish does not burn.
     * Each fish pays its range Cooking experience.
     */
    public static void cookCaught(Player player, int raw, int amount) {
        if (!cookFish(player) || raw <= 0 || amount < 1 || player.getInventory() == null) return;
        java.util.List<Native950CookingTable.Row> rows = Native950CookingTable.forRaw(raw);
        Native950CookingTable.Row cook = null;
        for (Native950CookingTable.Row row : rows) if (row.product > 0 && row.product != row.burnt) { cook = row; break; }
        if (cook == null || Native950CacheItems.definition(cook.product) == null) return;
        int have = Math.min(amount, player.getInventory().getNumberOf(raw));
        int cooked = 0;
        for (int i = 0; i < have; i++) {
            if (!Native950Skilling.exchange(player, new Item[]{new Item(raw, 1)}, new Item[]{new Item(cook.product, 1)})) break;
            cooked++;
        }
        if (cooked < 1) return;
        double xp = cook.xp(Native950CookingTable.Kind.RANGE) * cooked;
        if (xp > 0) Native950ProductionGloves.award(player, Skills.COOKING, xp);
        player.sendFilteredMessage(cooked == 1 ? "Superheated cooks the fish." : "Superheated cooks " + cooked + " fish.");
    }

    /**
     * Wiki Endless Harvest: "uses the same tables as the Polishing perk". One tier up, or -1 at the top /
     * when the resource is not on that table.
     */
    static int nextTier(int skill, int id) {
        return Native950InventionToolPerks.polishUpgrade(skill, id);
    }

    /** Noted, tripled, and coins multiplied by 100. Stackable coins stay as coins. */
    public static Item[] stolen(Player player, Item[] loot) {
        if (!goldenTouch(player) || loot == null) return loot;
        Item[] out = new Item[loot.length];
        for (int i = 0; i < loot.length; i++) {
            Item item = loot[i];
            if (item == null) { out[i] = null; continue; }
            int amount = item.getId() == COINS ? item.getAmount() * 100 : item.getAmount() * 3;
            out[i] = new Item(noted(item.getId()), amount);
        }
        return out;
    }

    static int noted(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (d == null || d.isNoted() || d.isStackable()) return id;
        int note = d.getCertId();
        ItemDefinitions n = note > 0 ? ItemDefinitions.getItemDefinitions(note) : null;
        return n != null && n.isNoted() && n.getCertId() == id ? note : id;
    }

    /** +200% lap experience, and 10,000 coins for each Agility level. */
    public static double lap(Player player, double bonus) {
        if (!goldenTouch(player) || bonus <= 0) return bonus;
        int level = Math.max(1, player.getSkills().getLevelForXp(Skills.AGILITY));
        int coins = 10000 * level;
        if (player.getInventory().getFreeSlots() > 0 || player.getInventory().containsItem(COINS, 1)) player.getInventory().addItem(COINS, coins);
        else bank(player, new Item(COINS, coins));
        player.sendMessage("Golden Touch pays " + coins + " coins for the lap.");
        return bonus * 3;
    }

    /** One feather each time Agility or Thieving experience is awarded. Retail's chance is not published, so this pays every award. */
    public static void feather(Player player) {
        if (!toggledOn(player, FEATHER_TOGGLE)) return;
        if (player.getInventory().getFreeSlots() > 0 || player.getInventory().containsItem(FEATHER, 1)) player.getInventory().addItem(FEATHER, 1);
        else bank(player, new Item(FEATHER, 1));
    }

    /**
     * Goldenhawk boots (wiki): Agility XP every 10 ticks while running, skilling, or using ultimate abilities.
     * Base XP is 1/6 of a small agility lamp, before league multipliers.
     */
    public static void bootTick(Player player) {
        if (player == null || !wearing(player, BOOTS)) return;
        if (player.getNextRunDirection() == -1 && !bootSkilling(player)) return;
        if (Native950AgilityBoosts.brawling(player)) return;
        bootPulse(player);
    }

    /** True while the player is mid-skilling action (production / gather) with boots worn. */
    private static boolean bootSkilling(Player player) {
        return player.getActionManager() != null && player.getActionManager().getAction() != null;
    }

    /** One activation tick once the boots are already eligible (running / skilling / worn). Package for acceptance. */
    static void bootPulse(Player player) {
        Object v = player.getTemporaryAttributtes().get(BOOT_TICKS);
        int ticks = (v instanceof Integer ? (Integer) v : 0) + 1;
        if (ticks < BOOT_INTERVAL) { player.getTemporaryAttributtes().put(BOOT_TICKS, ticks); return; }
        player.getTemporaryAttributtes().put(BOOT_TICKS, 0);
        player.getSkills().addXp(Skills.AGILITY, bootXp(player.getSkills().getLevelForXp(Skills.AGILITY)));
    }

    /** Pulse goldenhawk boots when non-Agility XP is awarded (skilling) or on combat ultimate XP. */
    public static void bootOnXp(Player player, int skill) {
        if (player == null || !wearing(player, BOOTS) || skill == Skills.AGILITY) return;
        if (Native950AgilityBoosts.brawling(player)) return;
        bootPulse(player);
    }

    /** Wiki table: floor(small lamp / 6). */
    static double bootXp(int level) {
        return Math.floor(Native950XpLamps.reward(Skills.AGILITY, Math.max(1, Math.min(120, level)), 0) / 6.0D);
    }

    private static boolean wearing(Player player, int id) {
        Item feet = player.getEquipment().getItem(Equipment.SLOT_FEET);
        return feet != null && feet.getId() == id;
    }

    static boolean handlesItem(int id, String option) {
        if (option == null) return false;
        if (id == BAG && (option.equalsIgnoreCase("Fill") || option.equalsIgnoreCase("Empty") || option.equalsIgnoreCase("Inspect"))) return true;
        // Thera's summoning pouch: Fill/Empty/Inspect for grimy herbs and charms; Rub teleports to large obelisks.
        if (id == POUCH && (option.equalsIgnoreCase("Fill") || option.equalsIgnoreCase("Empty") || option.equalsIgnoreCase("Inspect")
                || option.equalsIgnoreCase("Rub"))) return true;
        if (id == FEATHER && (option.equalsIgnoreCase("Offer-1") || option.equalsIgnoreCase("Offer-All") || option.equalsIgnoreCase("Offer-X"))) return true;
        if (id == VOID_SHARD && (option.equalsIgnoreCase("Open") || option.equalsIgnoreCase("Open-all"))) return true;
        if (id == DIVINE_GEODE && (option.equalsIgnoreCase("Open") || option.equalsIgnoreCase("Open-all"))) return true;
        if ((id == MUSHROOM || id == SKULL || id == CONDUIT) && !option.equalsIgnoreCase("Drop") && !option.equalsIgnoreCase("Examine")) return true;
        if (id == BRIEFCASE && (option.equalsIgnoreCase("Rub") || option.equalsIgnoreCase("Open") || option.equalsIgnoreCase("Fill")
                || option.equalsIgnoreCase("Empty") || option.equalsIgnoreCase("Inspect"))) return true;
        if (id == DEVOUT_POUCH && (option.equalsIgnoreCase("Fill") || option.equalsIgnoreCase("Empty") || option.equalsIgnoreCase("Inspect")
                || option.equalsIgnoreCase("Bank") || option.equalsIgnoreCase("Note") || option.equalsIgnoreCase("Unnote")
                || option.equalsIgnoreCase("Summon"))) return true;
        if (id == ETHEREAL_SCROLL && option.equalsIgnoreCase("Repeat")) return true;
        if (id == TOOLBOX && !option.equalsIgnoreCase("Drop") && !option.equalsIgnoreCase("Examine")) return true;
        return (id == BOOTS || id == HATCHET || id == PICKAXE || id == HARPOON || id == BAG || id == POUCH || id == MUSHROOM || id == SKULL || id == CONDUIT
                || id == TIARA || id == TRANSMUTER || id == BRIEFCASE || id == BROOCH || id == DEVOUT_POUCH || id == ETHEREAL_SCROLL || id == TOOLBOX)
                && option.equalsIgnoreCase("Destroy");
    }

    static void item(Player player, int slot, int id, String option) {
        Item held = player.getInventory().getItem(slot);
        if (held == null || held.getId() != id) return;
        if (id == VOID_SHARD) { openShards(player, slot, option.equalsIgnoreCase("Open-all") ? held.getAmount() : 1); return; }
        if (id == DIVINE_GEODE) { openGeodes(player, slot, option.equalsIgnoreCase("Open-all")); return; }
        if (id == MUSHROOM || id == SKULL || id == CONDUIT) {
            Native950JewelleryTeleports.item(player, slot, false, id, "Rub");
            return;
        }
        if (id == BRIEFCASE) { briefcase(player, slot, option); return; }
        if (id == DEVOUT_POUCH) { devoutPouch(player, slot, option); return; }
        if (id == ETHEREAL_SCROLL && option.equalsIgnoreCase("Repeat")) { repeatUnnote(player); return; }
        if (id == TOOLBOX) {
            if (option.equalsIgnoreCase("Destroy")) {
                player.getInventory().deleteItem(id, 1);
                player.sendMessage("You destroy it. Log in again and another is returned, since the Sage is not on this world.");
                return;
            }
            Native950JewelleryTeleports.item(player, slot, false, id, "Rub");
            return;
        }
        if (option.equalsIgnoreCase("Destroy")) {
            player.getInventory().deleteItem(id, 1);
            player.sendMessage("You destroy it. Log in again and another is returned, since the Sage is not on this world.");
            return;
        }
        if (id == FEATHER) { offer(player, slot, option.equalsIgnoreCase("Offer-1") ? 1 : Math.min(200, held.getAmount())); return; }
        if (id == POUCH) {
            if (option.equalsIgnoreCase("Rub")) {
                Native950JewelleryTeleports.item(player, slot, false, id, "Rub");
                return;
            }
            if (option.equalsIgnoreCase("Inspect")) { inspectPouch(player); return; }
            if (option.equalsIgnoreCase("Empty")) { emptyPouch(player); return; }
            fillPouch(player);
            return;
        }
        if (option.equalsIgnoreCase("Inspect")) { inspect(player); return; }
        if (option.equalsIgnoreCase("Empty")) { empty(player); return; }
        fill(player);
    }

    /** 25% of a small prayer lamp, before the league multiplier that addXp applies. Offer-All and Offer-X stop at 200 so one click cannot overflow. */
    private static void offer(Player player, int slot, int count) {
        Item held = player.getInventory().getItem(slot);
        if (held == null || held.getId() != FEATHER || count < 1) return;
        count = Math.min(count, held.getAmount());
        int level = Math.max(1, player.getSkills().getLevelForXp(Skills.PRAYER));
        double each = Native950XpLamps.reward(Skills.PRAYER, level, 0) * 0.25;
        player.getInventory().deleteItem(FEATHER, count);
        player.getSkills().addXp(Skills.PRAYER, each * count);
        player.sendMessage("You offer " + count + " goldenhawk feather" + (count == 1 ? "" : "s") + ".");
    }

    private static void fill(Player player) {
        Bag bag = bag(player);
        int moved = 0;
        for (int slot = 0; slot < 28; slot++) {
            Item item = player.getInventory().getItem(slot);
            if (item == null || !storable(item.getId())) continue;
            int id = plain(item.getId());
            int room = bag.room(id);
            if (room <= 0) continue;
            int take = Math.min(room, item.getAmount());
            player.getInventory().deleteItem(item.getId(), take);
            bag.add(id, take);
            moved += take;
        }
        save(player, bag);
        player.sendMessage(moved > 0 ? "The bag takes " + moved + "." : "The bag only holds 150 each of three kinds of logs, raw fish or ore.");
    }

    private static void empty(Player player) {
        Bag bag = bag(player);
        int returned = 0;
        for (int i = 0; i < bag.count; i++) {
            while (bag.amounts[i] > 0 && player.getInventory().getFreeSlots() > 0) {
                player.getInventory().addItem(bag.ids[i], 1);
                bag.amounts[i]--;
                returned++;
            }
        }
        bag.compact();
        save(player, bag);
        player.sendMessage(returned > 0 ? "You empty " + returned + " from the bag." : "The bag is empty.");
    }

    private static void inspect(Player player) {
        Bag bag = bag(player);
        if (bag.types() == 0) { player.sendMessage("The bag is empty. It holds 150 each of any 3 logs, raw fish or ore."); return; }
        StringBuilder text = new StringBuilder("The bag holds");
        for (int i = 0; i < bag.count; i++) if (bag.amounts[i] > 0)
            text.append(' ').append(bag.amounts[i]).append(' ').append(ItemDefinitions.getItemDefinitions(bag.ids[i]).getName().toLowerCase(Locale.ROOT)).append(',');
        player.sendMessage(text.substring(0, text.length() - 1) + ".");
    }

    private static boolean storable(int id) {
        int plain = plain(id);
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(plain);
        if (d == null || d.getName() == null) return false;
        String name = d.getName().toLowerCase(Locale.ROOT);
        return name.equals("logs") || name.endsWith(" logs") || name.startsWith("raw ")
                || name.endsWith(" ore") || name.equals("coal") || name.equals("clay")
                || name.equals("rune essence") || name.equals("pure essence");
    }

    private static int plain(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (d != null && d.isNoted() && d.getCertId() > 0) return d.getCertId();
        return id;
    }

    private static Bag bag(Player player) {
        byte[] data = Native950FeatureState.stored(player).get(BAG_TAG);
        Bag bag = new Bag();
        if (data == null) return bag;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            if (in.readByte() != 1) return bag;
            int n = in.readByte();
            for (int i = 0; i < n && i < BAG_TYPES; i++) { bag.ids[i] = in.readInt(); bag.amounts[i] = in.readShort(); }
            bag.count = Math.min(BAG_TYPES, n);
        } catch (Exception ignored) { return new Bag(); }
        return bag;
    }

    private static void save(Player player, Bag bag) {
        try {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(raw);
            out.writeByte(1);
            int n = bag.types();
            out.writeByte(n);
            for (int i = 0; i < bag.count; i++) if (bag.amounts[i] > 0) { out.writeInt(bag.ids[i]); out.writeShort(bag.amounts[i]); }
            Native950FeatureState.put(player, BAG_TAG, raw.toByteArray());
        } catch (Exception ignored) { }
    }

    /** Thera's summoning pouch (wiki): stores grimy herbs and Summoning charms. */
    private static void fillPouch(Player player) {
        Pouch pouch = pouch(player);
        int moved = 0;
        for (int slot = 0; slot < 28; slot++) {
            Item item = player.getInventory().getItem(slot);
            if (item == null || !pouchStore(item.getId())) continue;
            int id = plain(item.getId());
            int room = pouch.room(id);
            if (room <= 0) continue;
            int take = Math.min(room, item.getAmount());
            player.getInventory().deleteItem(item.getId(), take);
            pouch.add(id, take);
            moved += take;
        }
        savePouch(player, pouch);
        player.sendMessage(moved > 0 ? "The pouch takes " + moved + "." : "The pouch only holds grimy herbs and Summoning charms.");
    }

    private static void emptyPouch(Player player) {
        Pouch pouch = pouch(player);
        int returned = 0;
        for (int i = 0; i < pouch.count; i++) {
            while (pouch.amounts[i] > 0 && player.getInventory().getFreeSlots() > 0) {
                player.getInventory().addItem(pouch.ids[i], 1);
                pouch.amounts[i]--;
                returned++;
            }
        }
        pouch.compact();
        savePouch(player, pouch);
        player.sendMessage(returned > 0 ? "You empty " + returned + " from the pouch." : "The pouch is empty.");
    }

    private static void inspectPouch(Player player) {
        Pouch pouch = pouch(player);
        if (pouch.types() == 0) { player.sendMessage("The pouch is empty. It holds grimy herbs and Summoning charms."); return; }
        StringBuilder text = new StringBuilder("The pouch holds");
        for (int i = 0; i < pouch.count; i++) if (pouch.amounts[i] > 0)
            text.append(' ').append(pouch.amounts[i]).append(' ').append(ItemDefinitions.getItemDefinitions(pouch.ids[i]).getName().toLowerCase(Locale.ROOT)).append(',');
        player.sendMessage(text.substring(0, text.length() - 1) + ".");
    }

    private static boolean pouchStore(int id) {
        int plain = plain(id);
        if (grimyHerb(plain)) return true;
        for (int charm : CHARMS) if (charm == plain) return true;
        return false;
    }

    private static Pouch pouch(Player player) {
        byte[] data = Native950FeatureState.stored(player).get(POUCH_TAG);
        Pouch pouch = new Pouch();
        if (data == null) return pouch;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            if (in.readByte() != 1) return pouch;
            int n = in.readUnsignedByte();
            for (int i = 0; i < n && pouch.count < pouch.ids.length; i++) {
                int id = in.readInt(), amount = in.readInt();
                if (amount > 0 && pouchStore(id)) { pouch.ids[pouch.count] = id; pouch.amounts[pouch.count] = Math.min(POUCH_EACH, amount); pouch.count++; }
            }
        } catch (Exception ignored) { return new Pouch(); }
        return pouch;
    }

    private static void savePouch(Player player, Pouch pouch) {
        try {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(raw);
            out.writeByte(1);
            int n = pouch.types();
            out.writeByte(n);
            for (int i = 0; i < pouch.count; i++) if (pouch.amounts[i] > 0) { out.writeInt(pouch.ids[i]); out.writeInt(pouch.amounts[i]); }
            Native950FeatureState.put(player, POUCH_TAG, raw.toByteArray());
        } catch (Exception ignored) { }
    }

    /** One grimy herb and one charm, banked, about one gather in eight. */
    static void druidGather(Player player) {
        if (!divineDruid(player) || ThreadLocalRandom.current().nextInt(8) != 0) return;
        bank(player, new Item(GRIMY[ThreadLocalRandom.current().nextInt(GRIMY.length)], 1));
        bank(player, new Item(CHARMS[ThreadLocalRandom.current().nextInt(CHARMS.length)], 1));
        player.sendMessage("Divine Druid sets a grimy herb and a charm aside in your bank.");
    }

    /** The clean herb a cleaning recipe just made, or the unfinished potion when that checkbox is on. */
    static int unfinished(int clean) {
        for (int i = 0; i < CLEAN_HERB.length; i++) if (CLEAN_HERB[i] == clean) return UNFINISHED[i];
        return clean;
    }

    /** The rest of that grimy herb, in the same action. Unfinished potions replace the clean herb when the checkbox is on. */
    static void cleaned(Player player, Native950Production.Recipe recipe, Item[] inputs) {
        if (!divineDruid(player) || recipe == null || recipe.produced().length == 0) return;
        int made = recipe.produced()[0].getId();
        int out = unfinishedPotions(player) ? unfinished(made) : made;
        if (out != made && player.getInventory().containsItem(made, 1)) {
            player.getInventory().deleteItem(made, 1);
            if (!player.getInventory().addItem(out, 1)) bank(player, new Item(out, 1));
        }
        int grimy = 0;
        if (inputs != null) for (Item input : inputs) if (input != null && grimyHerb(input.getId())) { grimy = input.getId(); break; }
        int extra = grimy > 0 ? player.getInventory().getAmountOf(grimy) : 0;
        if (extra < 1) return;
        player.getInventory().deleteItem(grimy, extra);
        if (!player.getInventory().addItem(out, extra)) bank(player, new Item(out, extra));
        player.sendMessage("Divine Druid cleans the rest of the herbs at once.");
    }

    private static boolean grimyHerb(int id) { for (int herb : GRIMY) if (herb == id) return true; return false; }

    /** Half the time, an extra pouch. Always ten of that familiar's scrolls. Neither grants extra experience. */
    static void pouchCrafted(Player player, Native950Production.Recipe recipe) {
        if (!divineDruid(player) || recipe == null || recipe.produced().length == 0) return;
        boolean shards = false;
        for (Item input : recipe.consumed()) if (input != null && input.getId() == Native950Summoning.SHARDS) shards = true;
        if (!shards || recipe.produced()[0].getAmount() != 1) return;
        int pouch = recipe.produced()[0].getId();
        if (ThreadLocalRandom.current().nextInt(2) == 0) {
            bank(player, new Item(pouch, 1));
            player.sendMessage("Divine Druid banks an extra pouch.");
        }
        int scroll = Native950Summoning.scrollFor(pouch);
        if (scroll > 0) {
            bank(player, new Item(scroll, 10));
            player.sendMessage("Divine Druid banks 10 scrolls.");
        }
    }

    /**
     * Wiki Voidwalker (Equilibrium League): a 1/3 chance the first time experience is gained in each
     * one-minute window. A shard closes the rest of that three-minute window. The next window can pay
     * again immediately, which is how two shards can land on either side of the boundary.
     */
    public static void voidShard(Player player) {
        if (!voidwalker(player)) return;
        long now = System.currentTimeMillis();
        long minute = now / VOID_MINUTE, trio = now / VOID_TRIO;
        long[] window = voidWindow(player);
        if (window[0] == minute) return;
        window[0] = minute;
        if (window[1] == trio) { saveVoidWindow(player, window); return; }
        saveVoidWindow(player, window);
        if (ThreadLocalRandom.current().nextInt(3) != 0) return;
        window[1] = trio;
        saveVoidWindow(player, window);
        if (player.getInventory().getFreeSlots() > 0) player.getInventory().addItem(VOID_SHARD, 1);
        else bank(player, new Item(VOID_SHARD, 1));
        player.sendMessage("A void shard is awarded.");
    }

    /** [minute already rolled, trio that last paid a shard]. -1 means none yet. */
    private static long[] voidWindow(Player player) {
        byte[] data = Native950FeatureState.stored(player).get(VOID_TAG);
        if (data == null || data.length != 17 || data[0] != 1) return new long[] {-1, -1};
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            in.readByte();
            return new long[] {in.readLong(), in.readLong()};
        } catch (Exception ignored) { return new long[] {-1, -1}; }
    }

    private static void saveVoidWindow(Player player, long[] window) {
        try {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(raw);
            out.writeByte(1);
            out.writeLong(window[0]);
            out.writeLong(window[1]);
            Native950FeatureState.put(player, VOID_TAG, raw.toByteArray());
        } catch (Exception ignored) { }
    }

    /**
     * Wiki Divine geode: Open / Open-all. Needs a free backpack slot; pays 5-15 noted materials from
     * {@link #DIVINE_GEODE_MATERIALS}. Open-all stops when the backpack cannot take another reward.
     */
    private static void openGeodes(Player player, int slot, boolean all) {
        Item held = player.getInventory().getItem(slot);
        if (held == null || held.getId() != DIVINE_GEODE) return;
        if (player.getInventory().getFreeSlots() < 1) {
            player.sendMessage("You need at least one free space in your backpack to open this geode.");
            return;
        }
        int remaining = all ? held.getAmount() : 1;
        while (remaining-- > 0) {
            if (!openOneGeode(player, slot)) return;
            if (!all) return;
            held = player.getInventory().getItem(slot);
            if (held == null || held.getId() != DIVINE_GEODE) {
                slot = firstGeode(player);
                if (slot < 0) return;
            }
        }
    }

    private static int firstGeode(Player player) {
        for (int i = 0; i < 28; i++) {
            Item item = player.getInventory().getItem(i);
            if (item != null && item.getId() == DIVINE_GEODE) return i;
        }
        return -1;
    }

    private static boolean openOneGeode(Player player, int slot) {
        Item held = player.getInventory().getItem(slot);
        if (held == null || held.getId() != DIVINE_GEODE) return false;
        if (player.getInventory().getFreeSlots() < 1) {
            player.sendMessage("Geodes can only be opened when you have space for spirit shards in your inventory.");
            return false;
        }
        int material = DIVINE_GEODE_MATERIALS[roll(DIVINE_GEODE_MATERIALS.length)];
        int amount = between(5, 15);
        int pay = noted(material);
        player.getInventory().deleteItem(DIVINE_GEODE, 1);
        player.getInventory().addItem(pay, amount);
        player.sendMessage("You break your divine geode open to find: " + amount + " x " + Native950Production.name(material) + ".");
        return true;
    }

    /**
     * Wiki Void shard: every open pays 1-3 sealed clues of one random tier, then one of the eight
     * reward groups (components, familiars, divination, dragon equipment, goldenhawk feathers,
     * crystal essence, divine geodes, blessed fire spirit loot). Shards cannot be opened in Daemonheim.
     */
    private static void openShards(Player player, int slot, int count) {
        Item held = player.getInventory().getItem(slot);
        if (held == null || held.getId() != VOID_SHARD || count < 1) return;
        if (player.isNative950() && Native950Dungeoneering.run(player) != null) {
            player.sendMessage("You cannot open a void shard in Daemonheim.");
            return;
        }
        count = Math.min(count, held.getAmount());
        player.getInventory().deleteItem(VOID_SHARD, count);
        String one = null;
        for (int i = 0; i < count; i++) one = openOne(player);
        player.sendMessage(count == 1 ? "The void shard opens into " + one + "."
                : "The void shards open. Rewards went to your backpack, material storage, or bank.");
    }

    private static String openOne(Player player) {
        int tier = SEALED[roll(SEALED.length)], clues = between(1, 3);
        give(player, tier, clues, false);
        return clues + " x " + Native950Production.name(tier) + " and " + category(player);
    }

    /** Equal 1/8 across the eight published groups. */
    private static String category(Player player) {
        switch (roll(8)) {
            case 0: return components(player);
            case 1: return pay(player, FAMILIARS[roll(FAMILIARS.length)], between(1, 5), true);
            case 2: return roll(2) == 0
                    ? pay(player, DIVINE_CHARGE, between(10, 20), false)
                    : pay(player, ENERGIES[roll(ENERGIES.length)], between(150, 300), false);
            case 3: int[] row = DRAGON[roll(DRAGON.length)]; return pay(player, row[0], between(row[1], row[2]), true);
            case 4: return pay(player, FEATHER, between(1, 3), false);
            case 5: return pay(player, CRYSTAL_ESSENCE, between(3, 10), false);
            case 6: return pay(player, DIVINE_GEODE, between(1, 5), false);
            default: return blessed(player);
        }
    }

    /** 92/100 uncommon, 8/100 rare, 16 components into the invention pouch. */
    private static String components(Player player) {
        int[] pool = roll(100) < 8 ? RARE_PARTS : UNCOMMON_PARTS;
        int slot = pool[roll(pool.length)];
        int[] stock = Native950Invention.materials(player), add = new int[stock.length];
        add[slot] = 16;
        int lost = Native950Invention.addCapped(stock, add);
        Native950Invention.restoreMaterials(player, stock);
        return (16 - lost) + " x " + Native950Invention.materialName(slot) + (lost > 0 ? " (material storage is full)" : "");
    }

    /** Equal 1/6: coins, charms, flasks, stone spirits, uncut gems, or another clue. */
    private static String blessed(Player player) {
        switch (roll(6)) {
            case 0: return pay(player, COINS, between(10000, 100000), false);
            case 1: return pay(player, CHARMS[roll(CHARMS.length)], between(4, 12), false);
            case 2: return pay(player, FLASKS[roll(FLASKS.length)], between(10, 20), true);
            case 3: return pay(player, STONES[roll(STONES.length)], between(5, 15), false);
            case 4: return pay(player, GEMS[roll(GEMS.length)], between(3, 10), true);
            default:
                if (roll(6) == 0) return pay(player, CLUE_BOX, 1, false);
                return pay(player, SEALED[roll(SEALED.length)], between(1, 3), false);
        }
    }

    private static String pay(Player player, int id, int amount, boolean asNote) {
        give(player, id, amount, asNote);
        return amount + " x " + Native950Production.name(id);
    }

    private static void give(Player player, int id, int amount, boolean asNote) {
        if (amount < 1 || id <= 0) return;
        int pay = asNote ? noted(id) : id;
        ItemDefinitions def = ItemDefinitions.getItemDefinitions(pay);
        boolean stack = def != null && (def.isStackable() || def.isNoted());
        if (stack && (player.getInventory().containsItem(pay, 1) || player.getInventory().getFreeSlots() > 0)
                || !stack && player.getInventory().getFreeSlots() >= Math.min(amount, 28))
            player.getInventory().addItem(pay, amount);
        else bank(player, new Item(pay, amount));
    }

    private static int roll(int bound) { return ThreadLocalRandom.current().nextInt(bound); }
    private static int between(int min, int max) { return min + roll(max - min + 1); }

    /** Crystal Grace: multiply altar rune output when the triple effect is active. */
    public static int runeMultiplier(Player player, int runes) {
        if (!crystalGrace(player) || !effect(player, RUNE_TRIPLE) || runes < 1) return runes;
        return runes * 3;
    }

    /** Crystal Grace: use the top multiplier step for this altar when the max effect is active. */
    public static int maxRuneOutput(Player player, int essence, int level, int altarLevel, int[] multipliers) {
        if (!crystalGrace(player) || !effect(player, RUNE_MAX) || multipliers == null || multipliers.length == 0)
            return com.rs.game.player.content.RuneCrafting.getRuneOutput(essence, level, altarLevel, multipliers);
        int cap = multipliers[multipliers.length - 1];
        for (int step : multipliers) if (level >= altarLevel + step) cap = step;
        return essence * cap;
    }

    /** Crystal Grace / prayer relic: extra Prayer XP per dragon bones bury/offer (wiki base 72). */
    public static double dragonBoneBonusXp(Player player, int itemId, double base) {
        if (!crystalGrace(player) || !effect(player, DRAGON_BONE_XP) || itemId != DRAGON_BONES || base <= 0) return base;
        return base + 72;
    }

    /** Crystal Grace: one crystal essence per minute of skill XP (61585). */
    public static void crystalEssenceOnXp(Player player) {
        if (!crystalGrace(player) || !effect(player, CRYSTAL_ESSENCE_BIT)) return;
        long minute = System.currentTimeMillis() / VOID_MINUTE;
        Object v = player.getTemporaryAttributtes().get(CRYSTAL_ESSENCE_WINDOW);
        if (v instanceof Long && (Long) v == minute) return;
        player.getTemporaryAttributtes().put(CRYSTAL_ESSENCE_WINDOW, minute);
        if (player.getInventory().getFreeSlots() > 0 || player.getInventory().containsItem(CRYSTAL_ESSENCE, 1))
            player.getInventory().addItem(CRYSTAL_ESSENCE, 1);
        else bank(player, new Item(CRYSTAL_ESSENCE, 1));
    }

    public static boolean bypassMagicLevel(Player player) {
        return crystalGrace(player) && (holds(player, TIARA) || wearing(player, TIARA));
    }

    /** Tier 3/4 passive: invention materials on kill (61630: 1 = 10%/8, 2 = 20%/12, 3 = 20%/20). */
    public static void inventionKillMats(Player player) {
        int tier = inventionMatsTier(player);
        if (tier < 1 || player == null) return;
        int chance = tier >= 3 ? 20 : tier >= 2 ? 20 : 10;
        int amount = tier >= 3 ? 20 : tier >= 2 ? 12 : 8;
        if (roll(100) >= chance) return;
        int[] stock = Native950Invention.materials(player), add = new int[stock.length];
        add[UNCOMMON_PARTS[roll(UNCOMMON_PARTS.length)]] = amount;
        Native950Invention.addCapped(stock, add);
        Native950Invention.restoreMaterials(player, stock);
        player.sendMessage("Equilibrium sends invention materials to your storage.");
    }

    public static int monolithEnergy(Player player, int limit) {
        return antiquarian(player) && effect(player, MONOLITH_1000) ? Math.max(limit, 1000) : limit;
    }

    public static int chronoteMult(Player player, int chronotes) {
        if (player == null || chronotes < 1 || !Native950Leagues.enabled()) return chronotes;
        // Tier 1 passive sets 58421=5; Antiquarian raises it to 10. No Antiquarian gate required.
        int mult = player.getVarsManager().getBitValue(CHRONOTE_10X);
        return mult > 1 ? chronotes * mult : chronotes;
    }

    /**
     * Tier passives from the Equilibrium Relics page. Applied whenever a relic of that tier is claimed
     * (wiki: "After choosing a relic from a tier, that tier's passive effects are also activated").
     */
    public static void applyTierPassives(Player player, int tier) {
        if (!Native950Leagues.enabled() || player == null || tier < 0) return;
        if (tier == 0) {
            Native950ArchaeologyUi.varbit(player, FARM_GROW_5X, 1);
            Native950ArchaeologyUi.varbit(player, RUN_ENERGY, 1);
            Native950ArchaeologyUi.varbit(player, ARCH_SHOP, 1);
            if (player.getVarsManager().getBitValue(CHRONOTE_10X) < 5)
                Native950ArchaeologyUi.varbit(player, CHRONOTE_10X, 5);
            Native950ArchaeologyUi.varbit(player, RITUAL_SOULS, 400);
            Native950ArchaeologyUi.varbit(player, BOSS_RESPAWN, 1);
            inventionTutorialPassive(player);
        } else if (tier == 1) {
            Native950ArchaeologyUi.varbit(player, THALER_10X, 10);
            if (player.getVarsManager().getBitValue(RARE_MULT) < 2)
                Native950ArchaeologyUi.varbit(player, RARE_MULT, 2);
            Native950ArchaeologyUi.varbit(player, SLAYER_REAPER_5X, 1);
            Native950ArchaeologyUi.varbit(player, REPUTATION_5X, 1);
            Native950ArchaeologyUi.varbit(player, LORE_30, 1);
        }
    }

    /** Invention tutorial auto-complete, level 5, toolbelt Invention tools, tutorial blueprints. */
    static void inventionTutorialPassive(Player player) {
        if (player == null || player.getSkills() == null) return;
        Native950InventionTutorial.set(player, Native950InventionTutorial.DONE);
        double need = Skills.getXPForLevel(Skills.INVENTION, 5);
        if (player.getSkills().getXp(Skills.INVENTION) < need)
            player.getSkills().setXp(Skills.INVENTION, need);
        Native950Toolbelt.unlockAll(player);
        try {
            Native950InventionTechTree.leagueUnlockAll(player);
            Native950InventionDiscovery.leagueDiscoverAll(player);
        } catch (Throwable ignored) { }
    }

    /** Golden Touch: bank a random grimy herb and secondary after cracking a chest or safe. */
    public static void thievingHerbBundle(Player player) {
        if (!goldenTouch(player) || player == null || player.getBank() == null) return;
        if (roll(100) >= 25) return;
        bank(player, new Item(THIEVING_HERBS[roll(THIEVING_HERBS.length)], 1 + roll(2)));
        bank(player, new Item(THIEVING_SECONDARIES[roll(THIEVING_SECONDARIES.length)], 1 + roll(3)));
        player.sendMessage("Golden Touch banks a herb and secondary ingredients.");
    }

    public static boolean halfRestoreMaterials(Player player) {
        return antiquarian(player) && effect(player, HALF_RESTORE);
    }

    public static void antiquarianOnClaim(Player player) {
        if (!antiquarian(player)) return;
        if (effect(player, SOIL_SCREENER)) {
            Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(player);
            if (s.autoScreener < 1) { s.autoScreener = 1; Native950ArchaeologyState.store(player, s); }
        }
        unlockArchaeologyRelics(player);
    }

    /** All monolith powers after the tutorial when Antiquarian is chosen. */
    static void unlockArchaeologyRelics(Player player) {
        if (!antiquarian(player) || Native950ArchaeologyState.progress(player).qualification < Native950ArchaeologyState.INTERN) return;
        Native950ArchaeologyState.Relics r = Native950ArchaeologyState.relics(player);
        long all = (1L << Native950ArchaeologyRelics.powers().size()) - 1;
        if (r.unlocked == all) return;
        r.unlocked = all;
        Native950ArchaeologyState.storeRelics(player, r);
    }

    static void autoStoreExcavationMaterial(Player player, Item item) {
        if (!antiquarian(player) || !effect(player, AUTO_MATERIALS) || item == null || item.getAmount() < 1) return;
        int slot = Native950Archaeology.materialSlot(item.getId());
        if (slot < 0) return;
        int[] stock = Native950Archaeology.materials(player);
        stock[slot] = (int) Math.min((long) Integer.MAX_VALUE, (long) stock[slot] + item.getAmount());
        Native950Archaeology.restoreMaterials(player, stock);
        item.setAmount(0);
    }

    static boolean rollExcavationGeode(Player player) {
        return antiquarian(player) && effect(player, DIVINE_GEODE_EXCAV) && roll(100) < 5;
    }

    static void spriteFocusOnDiscovery(Player player) {
        if (antiquarian(player) && effect(player, SPRITE_FOCUS)) Native950ArchaeologyTimeSprites.setFocus(player, 100);
    }

    static double loreXpBonus(Player player, double xp) {
        return antiquarian(player) && effect(player, LORE_20) ? xp * 1.2 : xp;
    }

    static Item ancientCasketReward(Player player) {
        return antiquarian(player) && effect(player, ANCIENT_CASKET) ? new Item(ANCIENT_CASKET_ITEM, 1) : null;
    }

    static int prevTier(int skill, int id) {
        int out = transmuteStep(id, false);
        if (out > 0) return out;
        for (int probe = 1; probe < 30000; probe++) if (nextTier(skill, probe) == id) return probe;
        return -1;
    }

    /**
     * Wiki Transmutation: Divine Convergence ({@code upgrade=false}) downgrades one tier;
     * Divine Divergence ({@code upgrade=true}) upgrades one tier. {@code target} may be noted.
     */
    static Item transmuteProduct(Player player, int target, boolean upgrade) {
        int plain = plain(target);
        int out = transmuteStep(plain, upgrade);
        return out > 0 && out != plain ? new Item(out, 1) : null;
    }

    /** Messages for using an item on the Deities' Transmuter. */
    static void previewTransmute(Player player, int itemId) {
        if (player == null) return;
        int plain = plain(itemId);
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(plain);
        String name = d != null && d.getName() != null ? d.getName() : "that";
        int up = transmuteStep(plain, true), down = transmuteStep(plain, false);
        if (up < 1 && down < 1) {
            player.sendMessage("The Deities' Transmuter cannot change " + name + ".");
            return;
        }
        if (up > 0) player.sendMessage("Divine Divergence would turn " + name + " into "
                + Native950Production.name(up) + ".");
        if (down > 0) player.sendMessage("Divine Convergence would turn " + name + " into "
                + Native950Production.name(down) + ".");
    }

    static boolean handlesTransmuterUse(int a, int b) {
        return a == TRANSMUTER && b != TRANSMUTER || b == TRANSMUTER && a != TRANSMUTER;
    }

    /**
     * Older / Daemonheim / pre-release copies of the same resource. Looked up as the wiki surface id
     * so Convergence and Divergence still work on stacks that use the alternate id.
     */
    private static final int[][] TRANSMUTE_ALIASES = {
            {32945, 33260}, // Tortured ashes (Daemonheim copy -> surface)
            {18830, 18832}, // Frost dragon bones
            {60679, 60684}, // Raw giant crayfish
            {44318, 5312}, // Acorn
            {55235, 55594}, {55236, 55595}, {55237, 55596}, // Ghostly ink
            {55245, 55634}, {55238, 55636}, // Ritual candles
            {20851, 57175}, {20852, 57177}, {27241, 57179}, {27243, 57181}, {27245, 57183},
            {20853, 57185}, {27249, 57187}, {27251, 57189}, {27253, 57191}, {27255, 57193}, // DG-tier ores -> freemen
    };

    /** One step along a published wiki ladder, or -1 at either end / when unknown. */
    static int transmuteStep(int id, boolean upgrade) {
        if (id <= 0) return -1;
        int canonical = transmuteCanonical(id);
        int[] ladder = transmuteLadders().get(Integer.valueOf(canonical));
        if (ladder == null) return -1;
        for (int i = 0; i < ladder.length; i++) {
            if (ladder[i] != canonical) continue;
            int next = upgrade ? i + 1 : i - 1;
            return next >= 0 && next < ladder.length ? ladder[next] : -1;
        }
        return -1;
    }

    static int transmuteCanonical(int id) {
        for (int[] pair : TRANSMUTE_ALIASES) if (pair[0] == id) return pair[1];
        return id;
    }

    private static synchronized Map<Integer, int[]> transmuteLadders() {
        if (transmuteLadders != null) return transmuteLadders;
        Map<Integer, int[]> index = new HashMap<Integer, int[]>();
        InputStream stream = Native950LeagueRelics.class.getResourceAsStream("/native950/league-transmutation-950.tsv");
        if (stream == null) throw new IllegalStateException("Missing league-transmutation-950.tsv");
        try (BufferedReader in = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] parts = line.split("\t", 2);
                if (parts.length < 2) continue;
                String[] cells = parts[1].split(",");
                int[] ladder = new int[cells.length];
                for (int i = 0; i < cells.length; i++) ladder[i] = Integer.parseInt(cells[i].trim());
                for (int id : ladder) index.put(Integer.valueOf(id), ladder);
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        // Alias ids share the surface ladder so either form can be cast.
        for (int[] pair : TRANSMUTE_ALIASES) {
            int[] ladder = index.get(Integer.valueOf(pair[1]));
            if (ladder != null) index.put(Integer.valueOf(pair[0]), ladder);
        }
        transmuteLadders = Collections.unmodifiableMap(index);
        return transmuteLadders;
    }

    /**
     * Wiki bank-noted toggle: remove the inventory product from the cast, then deposit its noted form.
     */
    static void transmuteBank(Player player, Item product) {
        if (!transmutation(player) || !transmutationBank(player) || product == null || product.getAmount() < 1) return;
        int id = product.getId(), amount = product.getAmount();
        if (player.getInventory() == null || !player.getInventory().containsItem(id, amount)) return;
        player.getInventory().deleteItem(id, amount);
        bank(player, new Item(noted(id), amount));
    }

    /** One memory converted: a porter or a divine charge, about one time in ten. */
    static void druidConvert(Player player) {
        if (!divineDruid(player) || ThreadLocalRandom.current().nextInt(10) != 0) return;
        int id = ThreadLocalRandom.current().nextInt(PORTERS.length + 1) == 0 ? DIVINE_CHARGE : PORTERS[ThreadLocalRandom.current().nextInt(PORTERS.length)];
        bank(player, new Item(id, 1));
        player.sendMessage("Divine Druid banks a " + Native950Production.name(id) + ".");
    }

    /** After a master assigns a task, offer the minimum or the maximum. */
    static void slayerAssigned(Player player, Native950Slayer.State state) {
        if (!assassinsInsight(player) || state == null || !state.hasTask()) return;
        Native950SlayerAssets.Assignment row = Native950SlayerAssets.assignment(state.masterNpcId(), state.categoryId());
        if (row == null || row.minAmount >= row.maxAmount) return;
        player.getTemporaryAttributtes().put(SLAYER_AMOUNT, new int[] {state.categoryId(), state.masterNpcId(), state.remaining(), row.minAmount, row.maxAmount});
    }

    // ------------------------------------------------------------------ Tier 5 Clue Connoisseur

    public static int clueTrailSteps(Player player, int min, int maxExclusive, int rolled) {
        if (!clueConnoisseur(player) || !effect(player, CLUE_MIN_STEPS)) return rolled;
        return min;
    }

    public static int clueRewardRolls(Player player, int rolled) {
        if (!clueConnoisseur(player) || !effect(player, CLUE_MAX_ROLLS)) return rolled;
        return 5;
    }

    public static boolean clueExtraCasket(Player player) {
        return clueConnoisseur(player) && effect(player, CLUE_EXTRA_CASKET);
    }

    public static int clueSealedCap(Player player) {
        return clueConnoisseur(player) && effect(player, CLUE_UNLIMITED_SEALED) ? Integer.MAX_VALUE : 25;
    }

    public static boolean clueSealedDrop(Player player, int roll, long denominator, long numerator) {
        if (denominator <= 0 || numerator <= 0) return false;
        long threshold = numerator;
        if (clueConnoisseur(player) && effect(player, CLUE_SEALED_2X)) {
            int mult = Math.max(2, player.getVarsManager().getBitValue(CLUE_SEALED_2X));
            threshold = Math.min(denominator, numerator * mult);
        }
        return roll < threshold;
    }

    public static int cluePointsMultiplier(Player player) {
        if (!clueConnoisseur(player) || !effect(player, CLUE_TT_3X)) return 1;
        return 3;
    }

    public static boolean clueHideyFull(Player player) {
        return clueConnoisseur(player) && effect(player, CLUE_HIDEY_FULL);
    }

    // ------------------------------------------------------------------ Tier 5 Production Master

    public static int productionLevel(Player player, int skill, int level) {
        if (!productionMaster(player) || player == null) return level;
        for (int s : PRODUCTION_SKILLS) if (s == skill) return level + 6;
        return level;
    }

    public static boolean neverBurnFood(Player player) {
        return productionMaster(player) && effect(player, PROD_NEVER_BURN);
    }

    public static boolean infiniteUrns(Player player) {
        return productionMaster(player) && effect(player, PROD_INFINITE_URNS) && brooch(player);
    }

    public static boolean portableBrooch(Player player) {
        return productionMaster(player) && effect(player, PROD_PORTABLE) && brooch(player);
    }

    public static boolean masterworkOneAction(Player player) {
        return productionMaster(player) && effect(player, PROD_MASTERWORK_1) && brooch(player);
    }

    /** When batch processing is active, one tick may consume the whole remaining stack (capped). */
    public static int productionBatchSize(Player player, Native950Production.Recipe recipe, int requested) {
        if (!productionMaster(player) || player == null || recipe == null || requested < 2) return requested;
        for (int s : PRODUCTION_SKILLS) if (s == recipe.skill) {
            int cap = 10000;
            Item[] consumed = recipe.consumed();
            if (consumed != null && consumed.length > 0) {
                int id = consumed[0].getId();
                cap = player.getInventory().getAmountOf(id);
            }
            return Math.min(requested, Math.max(1, cap));
        }
        return requested;
    }

    public static boolean productionBatchTick(Player player, Native950Production.Recipe recipe) {
        return productionMaster(player) && recipe != null && productionBatchSize(player, recipe, 2) > 1;
    }

    public static void productionSpiritRoll(Player player, int skill) {
        if (!portableBrooch(player) || !effect(player, PROD_SPIRIT_SPAWN) || roll(50) != 0) return;
        if (skill == Skills.COOKING || skill == Skills.SMITHING || skill == Skills.CRAFTING)
            Native950SerenSpirit.xp(player, skill, 1);
    }

    // ------------------------------------------------------------------ Tier 5 Devout

    public static boolean devoutScrollFree(Player player) {
        return devout(player) && effect(player, 61603);
    }

    public static double devoutSpellSave(Player player, double cost) {
        if (!devout(player) || !effect(player, 61604)) return cost;
        return cost * 0.1;
    }

    public static double devoutFamiliarDamage(Player player) {
        if (!devout(player) || !effect(player, 61605) || player == null) return 1;
        int sum = player.getSkills().getLevelForXp(Skills.SUMMONING);
        return 1 + Math.min(5, sum / 20.0);
    }

    public static void devoutXpPulse(Player player) {
        if (!devout(player) || !effect(player, DEVOUT)) return;
        Object v = player.getTemporaryAttributtes().get(DEVOUT_XP_TICK);
        int ticks = (v instanceof Integer ? (Integer) v : 0) + 1;
        if (ticks < 10) { player.getTemporaryAttributtes().put(DEVOUT_XP_TICK, ticks); return; }
        player.getTemporaryAttributtes().put(DEVOUT_XP_TICK, 0);
        player.getSkills().addXp(Skills.SUMMONING, 10);
    }

    public static double devoutFamiliarXpBonus(Player player, double xp) {
        if (!devout(player) || !effect(player, DEVOUT) || xp <= 0) return xp;
        devoutXpPulse(player);
        return xp * 1.1;
    }

    // ------------------------------------------------------------------ Tier 6 Perkfection

    public static int disassembleMaterialMultiplier(Player player) {
        if (!perkfection(player) || !effect(player, PERK_MATS_10X)) return 1;
        int v = player.getVarsManager().getBitValue(PERK_MATS_10X);
        return v >= 10 ? 10 : Math.max(1, v);
    }

    public static boolean noAugmentChargeDrain(Player player) {
        return perkfection(player) && effect(player, PERK_NO_CHARGE);
    }

    public static int machineCapacityMultiplier(Player player) {
        return perkfection(player) && effect(player, PERK_MACHINE_CAP) ? 10 : 1;
    }

    public static int machineSpeedMultiplier(Player player) {
        return perkfection(player) && effect(player, PERK_MACHINE_FAST) ? 10 : 1;
    }

    public static boolean machineInventionOne(Player player) {
        return perkfection(player) && effect(player, PERK_MACHINE_INV1);
    }

    public static double helpfulPerkBoost(Player player) {
        return perkfection(player) && effect(player, PERK_HELPFUL) ? 1.2 : 1.0;
    }

    public static double inventionXpMultiplier(Player player) {
        if (!Native950Leagues.enabled() || player == null || !effect(player, INV_XP_4X)) return 1;
        return 4;
    }

    private static void briefcase(Player player, int slot, String option) {
        if (option.equalsIgnoreCase("Rub")) {
            if (!clueHideyFull(player)) {
                player.sendMessage("You have no hidey-holes unlocked in your league regions yet.");
                return;
            }
            player.setNextWorldTile(new com.rs.game.WorldTile(HIDEY_TELEPORTS[0], HIDEY_TELEPORTS[1], HIDEY_TELEPORTS[2]));
            player.sendMessage("Uri's briefcase folds space toward a nearby hidey-hole.");
            return;
        }
        if (option.equalsIgnoreCase("Open") || option.equalsIgnoreCase("Fill")) fillBriefcase(player);
        else if (option.equalsIgnoreCase("Empty")) emptyBriefcase(player);
        else inspectBriefcase(player);
    }

    private static void fillBriefcase(Player player) {
        Briefcase box = briefcase(player);
        int moved = 0;
        for (int slot = 0; slot < 28; slot++) {
            Item item = player.getInventory().getItem(slot);
            if (item == null || !briefcaseStore(item.getId())) continue;
            int take = Math.min(item.getAmount(), box.room(item.getId()));
            if (take <= 0) continue;
            player.getInventory().deleteItem(item.getId(), take);
            box.add(item.getId(), take);
            moved += take;
        }
        saveBriefcase(player, box);
        player.sendMessage(moved > 0 ? "The briefcase stores " + moved + " clue item(s)." : "The briefcase only holds sealed clues and reward caskets.");
    }

    private static void emptyBriefcase(Player player) {
        Briefcase box = briefcase(player);
        int returned = 0;
        for (int i = 0; i < box.count; i++) while (box.amounts[i] > 0 && player.getInventory().getFreeSlots() > 0) {
            player.getInventory().addItem(box.ids[i], 1);
            box.amounts[i]--;
            returned++;
        }
        box.compact();
        saveBriefcase(player, box);
        player.sendMessage(returned > 0 ? "You take " + returned + " item(s) from the briefcase." : "The briefcase is empty.");
    }

    private static void inspectBriefcase(Player player) {
        Briefcase box = briefcase(player);
        if (box.types() == 0) { player.sendMessage("The briefcase is empty."); return; }
        StringBuilder text = new StringBuilder("The briefcase holds");
        for (int i = 0; i < box.count; i++) if (box.amounts[i] > 0)
            text.append(' ').append(box.amounts[i]).append(' ').append(ItemDefinitions.getItemDefinitions(box.ids[i]).getName().toLowerCase(Locale.ROOT)).append(',');
        player.sendMessage(text.substring(0, text.length() - 1) + ".");
    }

    private static boolean briefcaseStore(int id) {
        if (id == Native950Clues.CASKET || id == Native950Clues.SEALED) return true;
        for (int sealed : SEALED_CLUES) if (id == sealed) return true;
        return false;
    }

    private static Briefcase briefcase(Player player) {
        byte[] data = Native950FeatureState.stored(player).get(BRIEFCASE_TAG);
        Briefcase box = new Briefcase();
        if (data == null) return box;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            if (in.readByte() != 1) return box;
            int n = in.readByte();
            for (int i = 0; i < n && i < 8; i++) { box.ids[i] = in.readInt(); box.amounts[i] = in.readShort(); }
            box.count = Math.min(8, n);
        } catch (Exception ignored) { return new Briefcase(); }
        return box;
    }

    private static void saveBriefcase(Player player, Briefcase box) {
        try {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(raw);
            out.writeByte(1);
            int n = box.types();
            out.writeByte(n);
            for (int i = 0; i < box.count; i++) if (box.amounts[i] > 0) { out.writeInt(box.ids[i]); out.writeShort(box.amounts[i]); }
            Native950FeatureState.put(player, BRIEFCASE_TAG, raw.toByteArray());
        } catch (Exception ignored) { }
    }

    private static void devoutPouch(Player player, int slot, String option) {
        if (option.equalsIgnoreCase("Summon")) {
            player.sendMessage("You summon the Devout Yak. Use Bank, Note, or Unnote on items while it is with you.");
            player.getTemporaryAttributtes().put(DEVOUT_YAK_ACTIVE, Boolean.TRUE);
            return;
        }
        if (option.equalsIgnoreCase("Bank")) {
            if (player.getBank() == null) return;
            player.getBank().openBank();
            return;
        }
        if (option.equalsIgnoreCase("Note")) {
            player.sendMessage("Select an item in your backpack to note into the yak.");
            return;
        }
        if (option.equalsIgnoreCase("Unnote")) {
            player.sendMessage("Select a noted item in your backpack to unnote into the yak.");
            return;
        }
        if (option.equalsIgnoreCase("Inspect")) inspectYak(player);
        else if (option.equalsIgnoreCase("Empty")) emptyYak(player);
        else fillYak(player);
    }

    private static void repeatUnnote(Player player) {
        byte[] data = Native950FeatureState.stored(player).get(SCROLL_LAST_TAG);
        if (data == null || data.length < 6) { player.sendMessage("You have not unnoted anything yet."); return; }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            int id = in.readInt(), amount = in.readShort();
            if (player.getInventory().getFreeSlots() < 1) return;
            player.getInventory().addItem(id, amount);
            player.sendMessage("The scroll repeats your last unnote.");
        } catch (Exception ignored) { }
    }

    static void rememberLastUnnote(Player player, int id, int amount) {
        if (!devout(player) || id <= 0 || amount < 1) return;
        try {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(raw);
            out.writeInt(id);
            out.writeShort(Math.min(32000, amount));
            Native950FeatureState.put(player, SCROLL_LAST_TAG, raw.toByteArray());
        } catch (Exception ignored) { }
    }

    private static void fillYak(Player player) {
        Yak yak = yak(player);
        int moved = 0;
        for (int slot = 0; slot < 28; slot++) {
            Item item = player.getInventory().getItem(slot);
            if (item == null) continue;
            int take = Math.min(item.getAmount(), yak.room());
            if (take <= 0) continue;
            player.getInventory().deleteItem(item.getId(), take);
            yak.add(item.getId(), take);
            moved += take;
        }
        saveYak(player, yak);
        player.sendMessage(moved > 0 ? "The Devout Yak carries " + moved + " item(s)." : "The yak cannot carry any more (32 slots).");
    }

    private static void emptyYak(Player player) {
        Yak yak = yak(player);
        int returned = 0;
        for (int i = 0; i < yak.count; i++) while (yak.amounts[i] > 0 && player.getInventory().getFreeSlots() > 0) {
            player.getInventory().addItem(yak.ids[i], 1);
            yak.amounts[i]--;
            returned++;
        }
        yak.compact();
        saveYak(player, yak);
        player.sendMessage(returned > 0 ? "You take " + returned + " item(s) from the yak." : "The yak carries nothing.");
    }

    private static void inspectYak(Player player) {
        Yak yak = yak(player);
        player.sendMessage(yak.count == 0 ? "The Devout Yak is empty (32 slots)." : "The Devout Yak holds " + yak.count + " stack(s).");
    }

    private static Yak yak(Player player) {
        byte[] data = Native950FeatureState.stored(player).get(YAK_STORAGE_TAG);
        Yak yak = new Yak();
        if (data == null) return yak;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            if (in.readByte() != 1) return yak;
            int n = in.readByte();
            for (int i = 0; i < n && i < YAK_SLOTS; i++) { yak.ids[i] = in.readInt(); yak.amounts[i] = in.readShort(); }
            yak.count = Math.min(YAK_SLOTS, n);
        } catch (Exception ignored) { return new Yak(); }
        return yak;
    }

    private static void saveYak(Player player, Yak yak) {
        try {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(raw);
            out.writeByte(1);
            int n = 0;
            for (int i = 0; i < yak.count; i++) if (yak.amounts[i] > 0) n++;
            out.writeByte(n);
            for (int i = 0; i < yak.count; i++) if (yak.amounts[i] > 0) { out.writeInt(yak.ids[i]); out.writeShort(yak.amounts[i]); }
            Native950FeatureState.put(player, YAK_STORAGE_TAG, raw.toByteArray());
        } catch (Exception ignored) { }
    }

    /** The next click after the assignment message. Closing the box keeps the rolled amount. */
    public static boolean chooseSlayerAmount(Player player) {
        Object pending = player == null ? null : player.getTemporaryAttributtes().get(SLAYER_AMOUNT);
        if (!(pending instanceof int[])) return false;
        player.getTemporaryAttributtes().remove(SLAYER_AMOUNT);
        final int[] offer = (int[]) pending;
        player.getDialogueManager().startDialogue(new Dialogue() {
            @Override public void start() {
                sendOptionsDialogue("Assassin's Insight", "Minimum (" + offer[3] + ").", "Maximum (" + offer[4] + ").");
            }
            @Override public void run(int interfaceId, int componentId) {
                end();
                Native950Slayer.State state = player.getNative950Slayer();
                if (state == null || state.categoryId() != offer[0] || state.masterNpcId() != offer[1] || state.remaining() != offer[2]) return;
                int amount = componentId == OPTION_2 ? offer[4] : offer[3];
                state.set(offer[0], offer[1], amount);
                player.sendMessage("Your assignment is now " + amount + " " + Native950Slayer.categoryLabel(offer[0]) + ".");
            }
            @Override public void finish() { }
        });
        return true;
    }

    private static final class Bag {
        final int[] ids = new int[BAG_TYPES];
        final int[] amounts = new int[BAG_TYPES];
        int count;
        int types() { int n = 0; for (int i = 0; i < count; i++) if (amounts[i] > 0) n++; return n; }
        int room(int id) {
            for (int i = 0; i < count; i++) if (ids[i] == id) return Math.max(0, BAG_EACH - amounts[i]);
            return types() < BAG_TYPES ? BAG_EACH : 0;
        }
        void add(int id, int amount) {
            for (int i = 0; i < count; i++) if (ids[i] == id) { amounts[i] += amount; return; }
            ids[count] = id; amounts[count] = amount; count++;
        }
        void compact() {
            int w = 0;
            for (int i = 0; i < count; i++) if (amounts[i] > 0) { ids[w] = ids[i]; amounts[w] = amounts[i]; w++; }
            count = w;
        }
    }

    private static final class Briefcase {
        final int[] ids = new int[8];
        final int[] amounts = new int[8];
        int count;
        int types() { int n = 0; for (int i = 0; i < count; i++) if (amounts[i] > 0) n++; return n; }
        int room(int id) {
            for (int i = 0; i < count; i++) if (ids[i] == id) return Math.max(0, 32000 - amounts[i]);
            return count < ids.length ? 32000 : 0;
        }
        void add(int id, int amount) {
            for (int i = 0; i < count; i++) if (ids[i] == id) { amounts[i] += amount; return; }
            ids[count] = id; amounts[count] = amount; count++;
        }
        void compact() {
            int w = 0;
            for (int i = 0; i < count; i++) if (amounts[i] > 0) { ids[w] = ids[i]; amounts[w] = amounts[i]; w++; }
            count = w;
        }
    }

    private static final class Yak {
        final int[] ids = new int[YAK_SLOTS];
        final int[] amounts = new int[YAK_SLOTS];
        int count;
        int room() { return count < YAK_SLOTS ? 32000 : 0; }
        void add(int id, int amount) {
            ids[count] = id; amounts[count] = amount; count++;
        }
        void compact() {
            int w = 0;
            for (int i = 0; i < count; i++) if (amounts[i] > 0) { ids[w] = ids[i]; amounts[w] = amounts[i]; w++; }
            count = w;
        }
    }

    private static final class Pouch {
        final int[] ids = new int[GRIMY.length + CHARMS.length];
        final int[] amounts = new int[GRIMY.length + CHARMS.length];
        int count;
        int types() { int n = 0; for (int i = 0; i < count; i++) if (amounts[i] > 0) n++; return n; }
        int room(int id) {
            for (int i = 0; i < count; i++) if (ids[i] == id) return Math.max(0, POUCH_EACH - amounts[i]);
            return count < ids.length ? POUCH_EACH : 0;
        }
        void add(int id, int amount) {
            for (int i = 0; i < count; i++) if (ids[i] == id) { amounts[i] += amount; return; }
            ids[count] = id; amounts[count] = amount; count++;
        }
        void compact() {
            int w = 0;
            for (int i = 0; i < count; i++) if (amounts[i] > 0) { ids[w] = ids[i]; amounts[w] = amounts[i]; w++; }
            count = w;
        }
    }
}
