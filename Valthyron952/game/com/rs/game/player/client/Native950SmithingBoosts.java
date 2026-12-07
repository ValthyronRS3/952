package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

import java.io.*;
import java.util.*;

/**
 * SKILLS11 Smithing modifiers, each from the current RS3 wiki (raw pages in temp/skills11/wiki, fetched 28 Sep 2026):
 * <ul>
 *   <li><b>Double bar chance</b> (Smithing): "At specific Smithing levels unique to each bar type, players unlock a 10%
 *       chance of smelting an extra bar ... Extra bars do not grant additional Smithing experience, and will be
 *       automatically deposited to the player's metal bank" with the message "You manage to make 1 extra bar! It has been
 *       sent to your metal bank." (primal: 5 extra bars, "They've been sent to your metal bank."). Levels from the table
 *       (smithing-metals-950.tsv doubleBar); silver, gold and platinum have none.</li>
 *   <li><b>Modified blacksmith's helmet</b>: "+1% chance for double bars when smelting (excluding masterwork alloy bars)".</li>
 *   <li><b>Varrock armour</b> (Template:Varrock armour): 4% bronze/iron/steel (1), 3% mithril/adamant (2), 2%
 *       rune/orikalkum/necronium (3), 1% bane/elder rune (4) - both an extra smelted bar and double progress per strike;
 *       a higher armour keeps the lower tiers' benefits. "Wearing the blacksmith's top provides the same bonuses as the
 *       highest tier of Varrock armour owned by the player" (Blacksmith's outfit).</li>
 *   <li><b>Crystal hammer</b>: "+1% chance for double progress when smithing any core metal".</li>
 *   <li><b>Blacksmith's outfit</b>: "Each piece equipped provides a 1% experience boost to Smithing. When all five pieces
 *       are worn there is an additional 1% set bonus"; smelting gauntlets count as owned gloves while at least one other piece is worn (Smelting gauntlets).</li>
 *   <li><b>Smelting gauntlets</b> (Smithing "Smelting bars"): "all bars will be automatically deposited into the metal bank";
 *       the blacksmith's gloves give the same benefit if the gauntlets are owned.</li>
 *   <li><b>Smithing cape</b> perk: "whenever reheating an unfinished smithing item, the next strike generates +5 base progress".</li>
 *   <li><b>Smithing autoheater</b>: "upon reaching 0% heat, the auto-heater will consume 5 coal from the metal bank to set the
 *       heat back to 30%" (Smithing: "taken from the player's inventory or ore box" - metal bank first, then backpack).</li>
 *   <li><b>Ring of forging</b>: "decrease the amount of iron ore to smelt an iron bar from two to one ... After smelting 140
 *       bars, the ring will disintegrate. The rings themselves do not carry charges; rather, the charges are associated with
 *       the player's account" - the account counter is FeatureState tag 145.</li>
 * </ul>
 * Every id is checked against its 2721 cache name before it has any effect.
 */
public final class Native950SmithingBoosts {
    private Native950SmithingBoosts() { }
    /** FeatureState tag 145 (SKILLS11 smithing range 145-149): version 1, ring of forging charges used (0-139). */
    public static final int TAG = 145;
    static final int HELMET = 25195, TOP = 25196, APRON = 25197, BOOTS = 25198, GLOVES = 25199, MODIFIED_HELMET = 32280;
    static final int SMELTING_GAUNTLETS = 776, RING_OF_FORGING = 2568, IRON_ORE = 440, IRON_BAR = 2351, COAL = 453;
    static final int[] CAPES = {9795, 9796, 34280, 34281}, CRYSTAL_HAMMERS = {32640, 32641};
    static final int AUTOHEATER = 47069, ADVANCED_AUTOHEATER = 47871;
    /** Smithing cape: "+5 base progress" on the next strike after reheating. */
    static final int CAPE_BASE_PROGRESS = 5;
    /** Double bar chance (Smithing): 10% at the metal's milestone. Chances below are in tenths of a percent. */
    static final int DOUBLE_BAR = 100, HELMET_DOUBLE_BAR = 10, CRYSTAL_DOUBLE_PROGRESS = 10;
    /** Ring of forging: "After smelting 140 bars, the ring will disintegrate". */
    static final int RING_CHARGES = 140;
    /** Autoheater: 5 coal for 30% of the maximum heat. */
    static final int AUTOHEAT_COAL = 5, AUTOHEAT_PERCENT = 30;
    /** Varrock armour percent by tier (index 0 = armour 1) and the bars each tier covers. */
    static final int[] VARROCK_PERCENT = {4, 3, 2, 1};
    static final int[][] VARROCK_BARS = {{2349, 2351, 2353}, {2359, 2361}, {2363, 44838, 44840}, {44842, 44844}};
    /** Core metals (Wiki Bars / Smithing): includes primal despite its separate Metal bank UI group. */
    static final int[] CORE_BARS = {2349, 2351, 2353, 2359, 2361, 2363, 44838, 44840, 44842, 44844, 57435};

    private static final Map<Integer, String> NAMES = new HashMap<>();
    static {
        NAMES.put(HELMET, "Blacksmith's helmet"); NAMES.put(TOP, "Blacksmith's top"); NAMES.put(APRON, "Blacksmith's apron");
        NAMES.put(BOOTS, "Blacksmith's boots"); NAMES.put(GLOVES, "Blacksmith's gloves"); NAMES.put(MODIFIED_HELMET, "Modified blacksmith's helmet");
        NAMES.put(SMELTING_GAUNTLETS, "Smelting gauntlets"); NAMES.put(RING_OF_FORGING, "Ring of forging"); NAMES.put(IRON_ORE, "Iron ore");
        NAMES.put(IRON_BAR, "Iron bar"); NAMES.put(COAL, "Coal"); NAMES.put(9795, "Smithing cape"); NAMES.put(9796, "Smithing cape (t)");
        NAMES.put(34280, "Hooded smithing cape"); NAMES.put(34281, "Hooded smithing cape (t)"); NAMES.put(32640, "Crystal hammer"); NAMES.put(32641, "Crystal hammer");
        NAMES.put(AUTOHEATER, "Smithing autoheater"); NAMES.put(ADVANCED_AUTOHEATER, "Advanced smithing autoheater");
        NAMES.put(50806, "Orthen furnace core"); NAMES.put(19670, "Scroll of efficiency"); NAMES.put(44837, "Luminite injector"); // SKILLS11P2
        for (int t = 0; t < 4; t++) for (int id : Native950MiningBoosts.VARROCK[t]) NAMES.put(id, "Varrock armour " + (t + 1));
    }
    private static final Map<Integer, Boolean> CHECKED = new HashMap<>();
    /** Rolls in [0,1000); replaceable so acceptance programs can pin the RNG. */
    static Random random = new Random();

    static synchronized boolean named(int id) {
        Boolean known = CHECKED.get(id);
        if (known != null) return known;
        boolean ok;
        try { ItemDefinitions d = ItemDefinitions.getItemDefinitions(id); ok = NAMES.containsKey(id) && d != null && NAMES.get(id).equals(d.getName()); }
        catch (RuntimeException unavailable) { ok = false; }
        CHECKED.put(id, ok);
        return ok;
    }
    /** Ids whose cache name drifted from the wiki name (empty when every boost is live). */
    static List<Integer> drifted() { List<Integer> out = new ArrayList<>(); for (int id : new TreeSet<>(NAMES.keySet())) if (!named(id)) out.add(id); return out; }

    static boolean wearing(Player p, int... ids) {
        if (p == null || p.getEquipment() == null) return false;
        for (Item item : p.getEquipment().getItems().getItems()) if (item != null) for (int id : ids) if (item.getId() == id && named(id)) return true;
        return false;
    }
    static boolean carrying(Player p, int... ids) {
        if (p == null || p.getInventory() == null) return false;
        for (int id : ids) if (named(id) && p.getInventory().containsItem(id, 1)) return true;
        return wearing(p, ids);
    }
    static boolean owns(Player p, int id) {
        if (carrying(p, id)) return true;
        try { return named(id) && p.getBank() != null && p.getBank().containsItem(id, 1); } catch (RuntimeException none) { return false; }
    }
    private static int roll() { return random.nextInt(1000); }
    /** SKILLS11P2: an equipped item whose cache name matches (items outside the NAMES table). */
    static boolean equipped(Player p, int id, String name) {
        if (p == null || p.getEquipment() == null) return false;
        for (Item item : p.getEquipment().getItems().getItems()) if (item != null && item.getId() == id) {
            try { return name.equals(ItemDefinitions.getItemDefinitions(id).getName()); } catch (RuntimeException e) { return false; }
        }
        return false;
    }
    /** SKILLS11P2: owned anywhere the player keeps items (backpack, worn, bank), for the reward shop's "do not own". */
    static boolean ownsNamed(Player p, int id) {
        if (p == null) return false;
        if (p.getInventory() != null && p.getInventory().containsItem(id, 1)) return true;
        if (p.getEquipment() != null) for (Item item : p.getEquipment().getItems().getItems()) if (item != null && item.getId() == id) return true;
        try { return p.getBank() != null && p.getBank().containsItem(id, 1); } catch (RuntimeException none) { return false; }
    }

    // ------------------------------------------------------------------ experience

    /** One percent per piece, plus one for all five; gauntlets inherit owned gloves only with another piece. */
    public static int outfitPercent(Player p) {
        Native950SkillingOutfitHistory.recordWorn(p);
        int pieces = 0;
        if (wearing(p, HELMET, MODIFIED_HELMET)) pieces++;
        if (wearing(p, TOP)) pieces++;
        if (wearing(p, APRON)) pieces++;
        if (wearing(p, BOOTS)) pieces++;
        if (wearing(p, GLOVES) || pieces > 0 && wearing(p, SMELTING_GAUNTLETS) && Native950SkillingOutfitHistory.wasOwned(p, GLOVES)) pieces++;
        return pieces + (pieces == 5 ? 1 : 0);
    }
    /** Awarded Smithing experience for {@code base}: base x (1 + outfit%). */
    public static double experience(Player p, double base) { return base * (100 + outfitPercent(p) + Native950SmithingSkills15Core.percent(p)) / 100.0; } // SKILLS15 smithing: Furnace Core buff +5%

    // ------------------------------------------------------------------ Varrock armour

    /** Effective Varrock armour tier: worn armour, or the highest owned one while the blacksmith's top is worn. */
    static int varrockTier(Player p) {
        int tier = Native950MiningBoosts.varrockTier(p);
        if (tier == 0 && wearing(p, TOP)) for (int t = 3; t >= 0 && tier == 0; t--) for (int id : Native950MiningBoosts.VARROCK[t]) if (owns(p, id) || Native950SkillingOutfitHistory.wasOwned(p, id)) { tier = t + 1; break; }
        return tier;
    }
    /** Varrock armour chance (tenths of a percent) for this bar, 0 when the armour does not cover it. */
    static int varrockChance(Player p, int bar) {
        int tier = varrockTier(p);
        for (int t = 0; t < tier; t++) for (int b : VARROCK_BARS[t]) if (b == bar) return VARROCK_PERCENT[t] * 10;
        return 0;
    }

    /** Rapid doubles every ordinary hammer swing's heat loss, regardless of whether its progress roll succeeds. */
    static int rapidHeatLoss(Player p,int ordinary){
        Item tool=Native950InventionSkillDevices.tool(p,com.rs.game.player.Skills.SMITHING);
        return tool!=null&&Native950InventionPerks.toolRank(p,tool,Native950InventionPerks.RAPID)>0?ordinary*2:ordinary;
    }

    // ------------------------------------------------------------------ forging

    static boolean capePerk(Player p) { return wearing(p, CAPES); }
    /** Double progress chance (tenths of a percent): Varrock armour and the active crystal hammer (including a powered augmented hammer). */
    static int doubleProgressChance(Player p, int bar) {
        int chance = varrockChance(p, bar);
        // Perfect juju grants progress, not XP or reduced heat; the original strike owns both.
        if (Native950HerbloreJuju.active(p,com.rs.game.player.content.Pots.Effects.PERFECT_SMITHING_JUJU)) chance += 50;
        boolean core = false; for (int b : CORE_BARS) core |= b == bar;
        if (core && Native950SmithingHammer.bonus(p)) chance += CRYSTAL_DOUBLE_PROGRESS;
        return chance;
    }
    static int doubleProgress(Player p, int bar, int gain) {
        int chance = doubleProgressChance(p, bar);
        if (chance > 0 && roll() < chance) { p.sendFilteredMessage("You perform a masterful strike, doubling the progress of this hammer swing."); return gain * 2; }
        return gain;
    }
    /** The autoheater in the backpack or pocket slot refills 30% heat at 0% for 5 coal (metal bank, then backpack). */
    static boolean autoheat(Player p, Native950SmithingProject project) {
        if (project == null || project.heat > 0 || !carrying(p, AUTOHEATER, ADVANCED_AUTOHEATER)) return false;
        // SKILLS11P2: the advanced autoheater's overheat mode spends 50 coal for 60% heat (Advanced smithing autoheater).
        boolean over = carrying(p, ADVANCED_AUTOHEATER) && Native950SmithingMasterwork.overheat(p);
        int coal = over ? Native950SmithingMasterwork.OVERHEAT_COAL : AUTOHEAT_COAL, percent = over ? Native950SmithingMasterwork.OVERHEAT_PERCENT : AUTOHEAT_PERCENT;
        boolean paid = Native950MetalBank.debit(p, COAL, coal) || named(COAL) && p.getInventory().containsItem(COAL, coal)
                && Native950Skilling.exchange(p, new Item[]{new Item(COAL, coal)}, new Item[0])
                || Native950OreBoxStorage.consume(p,COAL,coal);
        if (!paid) return false;
        project.heat = Math.max(1, project.maximumHeat * percent / 100);
        Native950DgTasks.mark(p,570,1);
        Native950AchievementSmithing.heated(p,project,0,false);
        p.sendFilteredMessage("Your autoheater reheats your unfinished item."); // APPROX (wiki silent on the exact text)
        return true;
    }

    // ------------------------------------------------------------------ smelting

    /** Double bar chance in tenths of a percent for a bar at the player's level (0 where the wiki lists none). */
    static int doubleBarChance(Player p, int bar) {
        if (p == null) return 0;
        Native950SmithingMetals.Metal metal = Native950SmithingMetals.forBar(bar);
        // Crafting bars have no level milestone, but the modified helmet still grants its one percent.
        if (metal == null && bar != 2355 && bar != 2357 && bar != 59210) return 0;
        int chance = metal != null && p.getSkills().getLevel(com.rs.game.player.Skills.SMITHING) >= metal.doubleBar ? DOUBLE_BAR : 0;
        if (wearing(p, MODIFIED_HELMET)) chance += HELMET_DOUBLE_BAR;
        return chance + varrockChance(p, bar);
    }
    /**
     * Superheated: "When smelting ores, you always gain double the bars. There is a 3% chance to gain a bonus 50 bars."
     * The extra bars do not grant Smithing experience. The doubled bars go to the backpack first. Every bonus bar
     * from the 50-bar proc goes to the metal bank.
     */
    static int superheatedBars(Player p, int bar, int quantity) {
        if (!Native950LeagueRelics.superheated(p) || quantity < 1 || !oreBar(bar)) return 0;
        int jackpot = 0;
        for (int i = 0; i < quantity; i++) if (roll() < 30) jackpot += 50;
        int doubled = placeBars(p, bar, quantity);
        boolean inMetalBank = jackpot > 0 && Native950MetalBank.credit(p, bar, jackpot);
        int banked = inMetalBank ? jackpot : jackpot > 0 ? placeBars(p, bar, jackpot) : 0;
        if (doubled + banked <= 0) return 0;
        if (inMetalBank) p.sendMessage("<col=00ff00>Superheated doubles the bars and sends " + jackpot + " more to your metal bank.</col>");
        else if (jackpot > 0) p.sendMessage("<col=00ff00>Superheated doubles the bars and grants " + jackpot + " more.</col>");
        else p.sendFilteredMessage("Superheated doubles the bars.");
        return doubled + banked;
    }
    /** The invention materials a finished smithing item would have given if it had been disassembled. No Invention experience. */
    static void smithingMaterials(Player p, int itemId) {
        if (!Native950LeagueRelics.superheated(p) || itemId < 1) return;
        com.rs.utils.data.parsers.items.pojos.ItemDisassembleData data = Native950Invention.disassembly(itemId);
        if (data == null) return;
        int[] stock = Native950Invention.materials(p);
        int[] add = Native950Invention.roll(data, new java.util.Random(), Native950InventionResearch.tier(p), Native950InventionDisassembly.masterCape(p), false);
        int lost = Native950Invention.addCapped(stock, add);
        Native950Invention.restoreMaterials(p, stock);
        p.sendFilteredMessage("Superheated recovers the invention materials from the finished item.");
        if (lost > 0) p.sendMessage(lost + " of those materials did not fit in the component pouch.");
    }
    /** A furnace bar smelted from ore. Cannonballs, ingots and masterwork alloy are not that effect. */
    private static boolean oreBar(int bar) {
        if (bar == 2 || Native950SmithingMasterwork.alloy(bar)) return false;
        if (Native950SmithingMetals.forBar(bar) != null) return true;
        return bar == 2355 || bar == 2357 || bar == 59210 || bar == 9467 || bar == 26123 || bar == 57435;
    }
    /** Backpack first, then the metal bank, then the bank. Returns how many landed. */
    private static int placeBars(Player p, int id, int amount) {
        int left = amount;
        while (left > 0 && p.getInventory().addItem(id, 1)) left--;
        if (left > 0 && Native950MetalBank.material(id) && Native950MetalBank.credit(p, id, left)) return amount;
        if (left > 0 && p.getBank() != null) { p.getBank().addItem(new Item(id, left), false); return amount; }
        return amount - left;
    }
    /** Rolls the double bar; the extra batch goes straight to the metal bank with the wiki message. Returns bars added. */
    static int doubleBars(Player p, int bar, int quantity) {
        int chance = doubleBarChance(p, bar);
        if (chance <= 0 || roll() >= chance || !Native950MetalBank.credit(p, bar, quantity)) return 0;
        String text = quantity == 1 ? "You manage to make 1 extra bar! It has been sent to your metal bank."
                : "You manage to make " + quantity + " extra bars! They've been sent to your metal bank.";
        p.sendMessage("<col=00ff00>" + text + "</col>");
        return quantity;
    }
    /** Smelting gauntlets worn, or blacksmith's gloves worn while the gauntlets are owned. */
    static boolean depositsBars(Player p) { return wearing(p, SMELTING_GAUNTLETS) || wearing(p, GLOVES) && owns(p, SMELTING_GAUNTLETS); }

    static boolean ringWorn(Player p) {
        Item ring = p == null || p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_RING);
        return ring != null && ring.getId() == RING_OF_FORGING && named(RING_OF_FORGING) && named(IRON_ORE) && named(IRON_BAR);
    }
    /** The furnace recipe to use for one bar: the iron bar takes one iron ore while a ring of forging is worn. */
    static Native950Production.Recipe smeltRecipe(Player p, Native950Production.Recipe recipe) {
        if (recipe == null || recipe.produced().length == 0 || recipe.produced()[0].getId() != IRON_BAR || !ringWorn(p)) return recipe;
        Item[] in = recipe.consumed();
        if (in.length != 1 || in[0].getId() != IRON_ORE || in[0].getAmount() != 2) return recipe;
        return new Native950Production.Recipe(recipe.label, recipe.skill, recipe.level, recipe.xp, recipe.animation, recipe.delay,
                new Item[]{new Item(IRON_ORE, 1)}, recipe.produced(), recipe.tools()).withMetalBank();
    }
    /** Charges used on the account (0-139). */
    public static int ringCharges(Player p) {
        byte[] raw = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        return raw == null || !validSaved(raw) ? 0 : raw[1] & 255;
    }
    /** Tag 145 payload: version byte 1 then ring charges used 1-139. */
    public static boolean validSaved(byte[] raw) { return raw != null && raw.length == 2 && raw[0] == 1 && (raw[1] & 255) >= 1 && (raw[1] & 255) < RING_CHARGES; }

    /**
     * Everything that follows one committed smelted batch: double bar to the metal bank, smelting-gauntlet
     * deposit, and the outfit's extra experience (the base XP is paid by the recipe).
     */
    static void smelted(Player p, Native950Production.Recipe used, Native950Production.Recipe original) {
        if (p == null || used == null || used.produced().length == 0) return;
        Item bar = used.produced()[0];
        // The committed recipe now awards the outfit and brawling effects together exactly once.
        int extra = doubleBars(p, bar.getId(), bar.getAmount());
        if (depositsBars(p)) Native950MetalBank.deposit(p, bar.getId(), bar.getAmount(), false);
        int heated = superheatedBars(p, bar.getId(), bar.getAmount());
        Native950LeaguesGlobal.smelted(p, bar.getId(), bar.getAmount() + extra + heated);
    }
}
