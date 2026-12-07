package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * SKILLS15 cooking: gnome cooking (RS3 wiki, fetched 4 Oct 2026 - "Gnome cooking", "Gnome Restaurant" and every dish/step
 * page: Toad crunchies, Half baked crunchy, Unfinished toad crunchy, Raw crunchies/batta/gnomebowl, Half baked batta/bowl,
 * Unfinished fruit batta/worm bowl, Fruit batta, Toad batta, Tangled toads' legs, Fruit Blast, Drunk Dragon, Chocolate
 * Saturday, Mixed saturday (heated), Mixed dragon (garnished), Cocktail shaker, Extra spicy crunchies, Gnome cooker).
 *
 * <ul>
 *   <li>Moulds: Gianne dough on a crunchy tray, batta tin or gnomebowl mould makes the raw mould (0 XP). Baking it on a range
 *       ("Cooking any raw mould provides 30 cooking experience") gives the half baked mould. Range steps are "instant, but
 *       only one can be created at a time" (Half baked crunchy infobox), so a range step cooks exactly one item.</li>
 *   <li>Prepare: the half baked item's cache option "Prepare" (or an ingredient used on it) opens the cache Make-X
 *       categories 9741 (battas), 9742 (crunchies), 9743 (gnomebowls); the half made records 9477-9485, 9558-9563 and
 *       9577-9583 supply level and ingredients. Gnome spice is a tool ("gnome spice (not consumed)", Toad crunchies).
 *       Experience: "Preparing any of the crunchies provides 30 experience", "Preparing any batta provides 40 experience",
 *       "Preparing any gnomebowl provides 50 experience" (Gnome cooking; Tangled toads' legs: "... half made toad bowl,
 *       granting 50 Cooking experience"). The Bucket recipe rows say 0 for these steps; the dish pages' totals (Toad
 *       crunchies "for 100 Cooking experience" = 30 + 30 + 40) agree with the Gnome cooking page, which wins.</li>
 *   <li>Heat: the half made item on a range gives the unfinished item and returns the tray/tin/mould (Unfinished toad
 *       crunchy: output2 Crunchy tray), or the finished dish directly (Toad batta 82 XP, Tangled toads' legs 105 XP).</li>
 *   <li>Finish: equa leaves, gnome spice or chocolate dust (and cream) on the unfinished item (Toad crunchies 40 ... Chocolate
 *       bomb 110 XP).</li>
 *   <li>Cocktails: the shaker's cache option "Mix-cocktail" opens Make-X 9740 (records 9566-9574, "Preparing any cocktail
 *       provides 30 cooking experience"); the mixed item's cache option "Pour" with the garnish and a cocktail glass gives the
 *       cocktail and the shaker back (Fruit Blast: output2 Cocktail shaker); Chocolate Saturday and Drunk Dragon add the
 *       "Add-ingreds" and range-heating steps (their heating "failure result is identical to success").</li>
 *   <li>Burning: every gnome food rolls the same skilling success chart, low 118 high 492 ("All food stops burning at level
 *       38"), into burnt crunchies/batta/gnomebowl; their cache options "Empty Tray", "Empty Tin", "Empty Bowl" give the
 *       tool back.</li>
 *   <li>Gate: "available to members who have completed Aluft Gianne snr. and Blurberry's tutorials". The tutorials are not
 *       native, so the gate is one predicate ({@link #trainingRefusal}) that is open today.</li>
 * </ul>
 * Every id below is checked by name against the 950 cache and pinned in cooking-fourthpass-950.properties.
 */
public final class Native950CookingGnome {
    private Native950CookingGnome() { }

    static final int GIANNE_DOUGH = 2171, CRUNCHY_TRAY = 2165, BATTA_TIN = 2164, GNOMEBOWL_MOULD = 2166;
    static final int RAW_CRUNCHIES = 2202, RAW_BATTA = 2250, RAW_GNOMEBOWL = 2178;
    static final int HALF_BAKED_CRUNCHY = 2201, HALF_BAKED_BATTA = 2249, HALF_BAKED_BOWL = 2177;
    static final int BURNT_CRUNCHIES = 2199, BURNT_BATTA = 2247, BURNT_GNOMEBOWL = 2175;
    static final int GNOME_SPICE = 2169, EQUA_LEAVES = 2128, CHOCOLATE_DUST = 1975, POT_OF_CREAM = 2130;
    static final int COCKTAIL_SHAKER = 2025, COCKTAIL_GLASS = 2026, PINEAPPLE_CHUNKS = 2116;
    static final int SPICY_CRUNCHIES = 2213, EXTRA_SPICY_CRUNCHIES = 52781;
    /** Gnome cooking, "Cooking success chance": chart low 118, high 492 for every gnome food. */
    static final int LOW = 118, HIGH = 492;
    /** INFERRED: the ordinary cooking sequence the station rows use (no frame sounds in the 950 cache). */
    static final int COOK_ANIMATION = 897;
    static final double XP_MOULD = 30, XP_PREP_CRUNCHY = 30, XP_PREP_BATTA = 40, XP_PREP_BOWL = 50, XP_MIX = 30;

    /** One step on a range: {input, output, level, xp x10, burnt (0 = cannot fail), returned tool (0 = none)}. */
    static final int[][] RANGE = {
        {RAW_CRUNCHIES, HALF_BAKED_CRUNCHY, 10, 300, BURNT_CRUNCHIES, 0},
        // Raw batta: the Half baked batta and Fruit batta pages (level 25) win over the Raw batta infobox's 30.
        {RAW_BATTA, HALF_BAKED_BATTA, 25, 300, BURNT_BATTA, 0},
        {RAW_GNOMEBOWL, HALF_BAKED_BOWL, 30, 300, BURNT_GNOMEBOWL, 0},
        {9581, 9582, 10, 0, BURNT_CRUNCHIES, CRUNCHY_TRAY},      // half made toad crunchy -> unfinished
        {9579, 9580, 12, 0, BURNT_CRUNCHIES, CRUNCHY_TRAY},      // spicy
        {9583, 9584, 14, 0, BURNT_CRUNCHIES, CRUNCHY_TRAY},      // worm
        {9577, 9578, 16, 0, BURNT_CRUNCHIES, CRUNCHY_TRAY},      // chocolate chip
        {9478, 9479, 25, 0, BURNT_BATTA, BATTA_TIN},             // fruit batta
        {9482, 2255, 26, 820, BURNT_BATTA, BATTA_TIN},           // Toad batta: "skill1exp = 82.0", output2 Batta tin
        {9480, 9481, 27, 0, BURNT_BATTA, BATTA_TIN},             // worm batta
        {9485, 9486, 28, 0, BURNT_BATTA, BATTA_TIN},             // vegetable batta
        {9483, 9484, 29, 0, BURNT_BATTA, BATTA_TIN},             // cheese and tomato batta
        {9559, 9560, 30, 0, BURNT_GNOMEBOWL, GNOMEBOWL_MOULD},   // worm bowl
        {9561, 9562, 35, 0, BURNT_GNOMEBOWL, GNOMEBOWL_MOULD},   // vegetable bowl
        {9558, 2187, 40, 1050, BURNT_GNOMEBOWL, GNOMEBOWL_MOULD},// Tangled toads' legs: "skill1exp = 105", mould returned
        {9563, 9564, 42, 0, BURNT_GNOMEBOWL, GNOMEBOWL_MOULD},   // chocolate bowl
        {9576, 2092, 32, 1300, 0, 0},                            // Mixed dragon (garnished) -> Drunk Dragon, 130 XP
        {9572, 9573, 33, 0, 0, 0},                               // Mixed saturday (poured) -> (heated)
    };

    /** A one-step combination: {base, product, level, xp x10, tool (not consumed, 0 = none), ingredients...}. */
    static final int[][] FINISH = {
        {9582, 2217, 10, 400, 0, EQUA_LEAVES},                   // Toad crunchies 40
        {9580, 2213, 12, 420, GNOME_SPICE},                      // Spicy crunchies 42 (tool: gnome spice)
        {9584, 2205, 14, 440, GNOME_SPICE},                      // Worm crunchies 44 (tool: gnome spice)
        {9578, 2209, 16, 460, 0, CHOCOLATE_DUST},                // Chocchip crunchies 46
        {9479, 2277, 25, 800, GNOME_SPICE},                      // Fruit batta 80 (tool: gnome spice)
        {9481, 2253, 27, 840, 0, EQUA_LEAVES},                   // Worm batta 84
        {9486, 2281, 28, 860, 0, EQUA_LEAVES},                   // Vegetable batta 86
        {9484, 2259, 29, 880, 0, EQUA_LEAVES},                   // Cheese+tom batta 88
        {9560, 2191, 30, 900, 0, EQUA_LEAVES},                   // Worm hole 90
        {9562, 2195, 35, 950, 0, EQUA_LEAVES},                   // Veg ball 95
        {9564, 2185, 42, 1100, 0, CHOCOLATE_DUST, POT_OF_CREAM, POT_OF_CREAM}, // Chocolate bomb 110
        {9575, 9576, 32, 0, 0, PINEAPPLE_CHUNKS, POT_OF_CREAM},  // Mixed dragon (poured) + chunks + cream -> garnished
        {9573, 2074, 33, 1400, 0, CHOCOLATE_DUST, POT_OF_CREAM}, // Chocolate Saturday 140
        {SPICY_CRUNCHIES, EXTRA_SPICY_CRUNCHIES, 12, 0, 0, GNOME_SPICE}, // Extra spicy crunchies: "consuming the spice"
        {CRUNCHY_TRAY, RAW_CRUNCHIES, 10, 0, 0, GIANNE_DOUGH},   // Raw crunchies
        {BATTA_TIN, RAW_BATTA, 25, 0, 0, GIANNE_DOUGH},          // Raw batta (level: see RANGE)
        {GNOMEBOWL_MOULD, RAW_GNOMEBOWL, 30, 0, 0, GIANNE_DOUGH},// Raw gnomebowl
    };

    /** Pour: {mixed, product, level, xp x10, garnishes...}; a cocktail glass is consumed and the shaker comes back. */
    static final int[][] POUR = {
        {9568, 2084, 6, 200, 2106},                    // Fruit Blast: lemon slices
        {9569, 2048, 8, 400, 2122, 2116, 2112},        // Pineapple Punch: lime chunks, pineapple chunks, orange slices
        {9566, 2054, 18, 800, 2124, 2116},             // Wizard Blizzard: lime slices, pineapple chunks
        {9567, 2080, 20, 900, 2124, EQUA_LEAVES},      // Short Green Guy: lime slices, equa leaves
        {9570, 2064, 37, 1500, 2124, 2104, 2110, EQUA_LEAVES}, // Blurberry Special: lime slices, lemon chunks, orange chunks, equa
        {9571, 9572, 33, 0},                           // Mixed saturday -> (poured)
        {9574, 9575, 32, 0},                           // Mixed dragon -> (poured)
    };

    /** The cache production records each half baked item's "Prepare" Make-X offers, and the shaker's cocktails. */
    static final int[] PREPARE_CRUNCHY = {9581, 9579, 9583, 9577}, PREPARE_BATTA = {9478, 9482, 9480, 9485, 9483},
            PREPARE_BOWL = {9559, 9561, 9558, 9563}, MIX = {9568, 9569, 9566, 9567, 9574, 9571, 9570};
    /** Wiki ticks: 2 per prepared item (Half made choc chip crunchy and Mixed sgg: 1). */
    static int prepTicks(int product) { return product == 9577 || product == 9567 ? 1 : 2; }

    // ------------------------------------------------------------------ gate

    /**
     * Gnome cooking: "available to members who have completed Aluft Gianne snr. and Blurberry's tutorials". Both tutorials are
     * native ({@link Native950CookingGnomeTraining}); food steps need Aluft's, cocktail steps Blurberry's.
     */
    static String trainingRefusal(Player player) { return Native950CookingGnomeTraining.foodRefusal(player); }

    static String cocktailRefusal(Player player) { return Native950CookingGnomeTraining.cocktailRefusal(player); }

    /** The tutorial gate for a step that starts from {@code itemId}. */
    static String refusal(Player player, int itemId) { return cocktail(itemId) ? cocktailRefusal(player) : trainingRefusal(player); }

    static boolean cocktail(int itemId) {
        if (itemId == COCKTAIL_SHAKER || itemId == COCKTAIL_GLASS || (itemId >= 9566 && itemId <= 9576)) return true;
        for (int[] row : POUR) if (row[0] == itemId || row[1] == itemId) return true;
        return false;
    }

    // ------------------------------------------------------------------ recipes for the shared production list

    /** Half made and mixed cocktail recipes from their cache records (level 2645, ingredients 2655/2665). */
    static void appendTo(List<Native950Production.Recipe> rows) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return;
        for (int id : PREPARE_CRUNCHY) add(rows, record(id, XP_PREP_CRUNCHY, "Prepare: "));
        for (int id : PREPARE_BATTA) add(rows, record(id, XP_PREP_BATTA, "Prepare: "));
        for (int id : PREPARE_BOWL) add(rows, record(id, XP_PREP_BOWL, "Prepare: "));
        for (int id : MIX) add(rows, record(id, XP_MIX, "Mix: "));
    }

    private static void add(List<Native950Production.Recipe> rows, Native950Production.Recipe r) { if (r != null) rows.add(r); }

    static Native950Production.Recipe record(int id, double xp, String prefix) {
        if (!Native950CookingAssets.item(id)) return null;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (!d.loaded || d.getCSOpcode(2640, 0) != 16) return null;
        int level = d.getCSOpcode(2645, 0);
        if (level < 1 || level > 120) return null;
        List<Item> inputs = new ArrayList<Item>();
        boolean spice = false;
        for (int i = 0; i < 10; i++) {
            int input = d.getCSOpcode(2655 + i, 0), amount = d.getCSOpcode(2665 + i, 0);
            if (input <= 0) continue;
            if (!Native950CookingAssets.item(input) || amount < 1 || amount > 28) return null;
            if (input == GNOME_SPICE) { spice = true; continue; }
            inputs.add(new Item(input, amount));
        }
        if (inputs.isEmpty()) return null;
        Native950Production.Recipe recipe = new Native950Production.Recipe(prefix + d.name, Skills.COOKING, level, xp, -1,
                Math.max(0, prepTicks(id) - 1), inputs.toArray(new Item[0]), new Item[]{new Item(id, 1)},
                spice ? new int[]{GNOME_SPICE} : new int[0]);
        return recipe.withGate(prefix.startsWith("Mix") ? Native950CookingGnome::cocktailRefusal : Native950CookingGnome::trainingRefusal);
    }

    static List<Native950Production.Recipe> recipes(int[] products) {
        List<Native950Production.Recipe> found = new ArrayList<Native950Production.Recipe>();
        for (Native950Production.Recipe r : Native950Production.recipes())
            if (r.skill == Skills.COOKING && r.produced().length == 1)
                for (int p : products) if (r.produced()[0].getId() == p) found.add(r);
        return found;
    }

    // ------------------------------------------------------------------ backpack options

    public static boolean handlesItem(int itemId, String option) {
        String op = normal(option);
        if (op == null) return false;
        if (op.equals("prepare")) return itemId == HALF_BAKED_CRUNCHY || itemId == HALF_BAKED_BATTA || itemId == HALF_BAKED_BOWL;
        if (op.equals("mix cocktail")) return itemId == COCKTAIL_SHAKER;
        if (op.equals("pour")) return pour(itemId) != null;
        if (op.equals("add ingreds")) return finish(itemId, -1) != null && (itemId == 9575 || itemId == 9573);
        if (op.equals("empty tray")) return itemId == BURNT_CRUNCHIES;
        if (op.equals("empty tin")) return itemId == BURNT_BATTA;
        if (op.equals("empty bowl")) return itemId == BURNT_GNOMEBOWL;
        return false;
    }

    /** Runs a backpack option; false when it was refused. */
    public static boolean item(Player player, int slot, int itemId, String option) {
        if (player == null || !player.isNative950() || !handlesItem(itemId, option)) return false;
        Item held = slot < 0 || slot >= 28 ? null : player.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId) return false;
        String op = normal(option);
        if (op.startsWith("empty")) {
            int tool = itemId == BURNT_CRUNCHIES ? CRUNCHY_TRAY : itemId == BURNT_BATTA ? BATTA_TIN : GNOMEBOWL_MOULD;
            if (!Native950Skilling.exchangeSlot(player, slot, itemId, 1, new Item[]{new Item(tool, 1)})) {
                player.sendMessage("You need more backpack space to do that."); return false;
            }
            return true;
        }
        String refusal = refusal(player, itemId);
        if (refusal != null) { player.sendMessage(refusal); return false; }
        if (op.equals("prepare") || op.equals("mix cocktail")) {
            int[] products = itemId == HALF_BAKED_CRUNCHY ? PREPARE_CRUNCHY : itemId == HALF_BAKED_BATTA ? PREPARE_BATTA
                    : itemId == HALF_BAKED_BOWL ? PREPARE_BOWL : MIX;
            Native950ProductionMenu menu = player.getInterfaceManager().getNative950ProductionMenu();
            List<Native950Production.Recipe> recipes = recipes(products);
            if (menu == null || recipes.isEmpty()) return false;
            menu.open(op.equals("prepare") ? "Choose what to prepare" : "Choose a cocktail to mix", recipes);
            return true;
        }
        if (op.equals("pour")) return pour(player, slot, pour(itemId));
        return combine(player, slot, finish(itemId, -1));
    }

    // ------------------------------------------------------------------ item on item

    /** A gnome one-step combination: one item is a FINISH base or a POUR mix, the other one of its ingredients or tool. */
    public static boolean pair(int a, int b) {
        if (a == b) return false;
        return finish(a, b) != null || finish(b, a) != null || pourPair(a, b) || pourPair(b, a);
    }

    public static boolean use(Player player, int aSlot, int bSlot) {
        if (player == null || !player.isNative950()) return false;
        Item a = player.getInventory().getItem(aSlot), b = player.getInventory().getItem(bSlot);
        if (a == null || b == null) return false;
        String refusal = refusal(player, cocktail(a.getId()) ? a.getId() : b.getId());
        if (refusal != null) { player.sendMessage(refusal); return false; }
        int[] row = finish(a.getId(), b.getId());
        if (row != null) return combine(player, aSlot, row);
        row = finish(b.getId(), a.getId());
        if (row != null) return combine(player, bSlot, row);
        if (pourPair(a.getId(), b.getId())) return pour(player, aSlot, pour(a.getId()));
        if (pourPair(b.getId(), a.getId())) return pour(player, bSlot, pour(b.getId()));
        return false;
    }

    static int[] finish(int base, int other) {
        for (int[] row : FINISH) {
            if (row[0] != base) continue;
            if (other < 0) return row;
            if (row[4] != 0 && row[4] == other) return row;
            for (int i = 5; i < row.length; i++) if (row[i] == other) return row;
        }
        return null;
    }

    static int[] pour(int mixed) {
        for (int[] row : POUR) if (row[0] == mixed) return row;
        return null;
    }

    private static boolean pourPair(int mixed, int other) {
        int[] row = pour(mixed);
        if (row == null) return false;
        if (other == COCKTAIL_GLASS) return true;
        for (int i = 4; i < row.length; i++) if (row[i] == other) return true;
        return false;
    }

    /** One instant combination: the base in {@code slot} plus every ingredient becomes the product. */
    static boolean combine(Player player, int slot, int[] row) {
        if (row == null || !Native950Production.Recipe.ready(player)) return false;
        if (!level(player, row[2])) return false;
        if (row[4] != 0 && !player.getInventory().containsItem(row[4], 1)) {
            player.sendMessage("You need " + article(row[4]) + " to do that."); return false; // APPROX (wiki silent): message
        }
        List<Item> consumed = new ArrayList<Item>();
        consumed.add(new Item(row[0], 1));
        for (int i = 5; i < row.length; i++) merge(consumed, row[i]);
        for (Item need : consumed) if (!player.getInventory().containsItem(need.getId(), need.getAmount())) {
            player.sendMessage("You don't have all the ingredients you need for this."); return false; // APPROX (wiki silent)
        }
        Item[] produced = {new Item(row[1], 1)};
        Item held = player.getInventory().getItem(slot);
        if (held == null || held.getId() != row[0]) return false;
        if (!Native950Skilling.exchange(player, consumed.toArray(new Item[0]), produced)) {
            player.sendMessage("You need more backpack space to do that."); return false;
        }
        award(player, null, consumed.toArray(new Item[0]), produced, row[3] / 10.0, row[2]);
        return true;
    }

    /** Pour a mixed cocktail: garnishes + a cocktail glass are used and the cocktail shaker comes back. */
    static boolean pour(Player player, int slot, int[] row) {
        if (row == null || !Native950Production.Recipe.ready(player)) return false;
        if (!level(player, row[2])) return false;
        List<Item> consumed = new ArrayList<Item>();
        consumed.add(new Item(row[0], 1));
        consumed.add(new Item(COCKTAIL_GLASS, 1));
        for (int i = 4; i < row.length; i++) merge(consumed, row[i]);
        for (Item need : consumed) if (!player.getInventory().containsItem(need.getId(), need.getAmount())) {
            player.sendMessage(need.getId() == COCKTAIL_GLASS ? "You need a cocktail glass to pour this into."
                    : "You don't have all the ingredients you need for this."); return false; // APPROX (wiki silent)
        }
        Item held = player.getInventory().getItem(slot);
        if (held == null || held.getId() != row[0]) return false;
        Item[] produced = {new Item(row[1], 1), new Item(COCKTAIL_SHAKER, 1)};
        if (!Native950Skilling.exchange(player, consumed.toArray(new Item[0]), produced)) {
            player.sendMessage("You need more backpack space to do that."); return false;
        }
        award(player, null, consumed.toArray(new Item[0]), produced, row[3] / 10.0, row[2]);
        return true;
    }

    // ------------------------------------------------------------------ range steps

    static int[] rangeStep(int input) {
        for (int[] row : RANGE) if (row[0] == input) return row;
        return null;
    }

    public static boolean stationInput(int itemId) { return rangeStep(itemId) != null; }

    /**
     * One range step for the gnome item {@code itemId} at {@code object} (item-on-station): instant, one item. Fires refuse it
     * (every step's facility is Range); the cooking cape stops the burn, the tier-2 Fort kitchen raises the chart values.
     */
    public static boolean cook(Player player, WorldObject object, int itemId) {
        int[] row = rangeStep(itemId);
        if (player == null || row == null || !Native950Cooking.isCookingObject(object)) return false;
        if (Native950CookingTable.isFire(object)) { player.sendMessage(Native950Cooking.CANNOT_COOK_ON_FIRE); return false; }
        if (!Native950CooksAssistant.mayUseStation(player, object)) { player.sendMessage(Native950CooksAssistant.STATION_REFUSAL); return false; }
        String refusal = refusal(player, itemId);
        if (refusal != null) { player.sendMessage(refusal); return false; }
        if (!Native950Production.Recipe.ready(player) || !Native950Woodcutting.current(object) || !Native950Woodcutting.inReach(player, object))
            return false;
        if (!level(player, row[2])) return false;
        if (!player.getInventory().containsItem(itemId, 1)) return false;
        boolean burnt = row[4] > 0 && burnChance(player, object) > random.getAsDouble() * 100;
        Item[] consumed = {new Item(itemId, 1)};
        Item[] produced = burnt ? new Item[]{new Item(row[4], 1)}
                : row[5] > 0 ? new Item[]{new Item(row[1], 1), new Item(row[5], 1)} : new Item[]{new Item(row[1], 1)};
        if (!Native950Skilling.exchange(player, consumed, produced)) {
            player.sendMessage("You need more backpack space to continue cooking."); return false;
        }
        player.setNextAnimation(new Animation(COOK_ANIMATION));
        player.faceObject(object);
        if (burnt) { player.sendMessage("Oops! You accidentally burn the food."); return true; } // APPROX (wiki silent): generic line
        double base = row[3] / 10.0;
        if (base > 0) {
            Native950ProductionGloves.award(player, Skills.COOKING, Native950CookingBoosts.experience(player, object, base));
            Native950SkillingPets.experience(player, Skills.COOKING, base);
            if (!Native950DndEffigy.filling(player, Skills.COOKING)) Native950CookingBoosts.fillUrn(player, row[2], base);
        }
        player.addFoodCooked();
        Native950AchievementEvents.produced(player, Skills.COOKING, consumed, produced);
        player.sendMessage("You successfully cook the food."); // APPROX (wiki silent): the generic Cooking line
        return true;
    }

    /** Percent chance to burn at this station: chart 118/492, cooking cape 0, tier-2 Fort kitchen 3% on low/high. */
    static double burnChance(Player player, WorldObject object) {
        if (Native950CookingTable.cape(player)) return 0;
        boolean kitchen = Native950Cooking.fortKitchen(player);
        int low = kitchen ? Native950CookingTable.fortKitchen(LOW) : LOW, high = kitchen ? Native950CookingTable.fortKitchen(HIGH) : HIGH;
        return 100 * (1 - Native950CookingTable.successChance(low, high, player.getSkills().getLevel(Skills.COOKING)));
    }

    /** Tests pin the burn roll; production uses Math.random. */
    static java.util.function.DoubleSupplier random = Math::random;

    // ------------------------------------------------------------------ helpers

    private static void award(Player player, WorldObject station, Item[] consumed, Item[] produced, double xp, int level) {
        if (xp > 0) {
            Native950ProductionGloves.award(player, Skills.COOKING, xp * (100 + Native950CookingBoosts.outfitPercent(player)) / 100.0);
            Native950SkillingPets.experience(player, Skills.COOKING, xp);
        }
        Native950AchievementEvents.produced(player, Skills.COOKING, consumed, produced);
    }

    private static boolean level(Player player, int level) {
        if (player.getSkills().getLevel(Skills.COOKING) >= level) return true;
        player.sendMessage("You need a Cooking level of " + level + " to make this."); // APPROX (wiki silent): Cooking's level line
        return false;
    }

    private static void merge(List<Item> items, int id) {
        for (int i = 0; i < items.size(); i++) if (items.get(i).getId() == id) { items.set(i, new Item(id, items.get(i).getAmount() + 1)); return; }
        items.add(new Item(id, 1));
    }

    private static String article(int id) {
        String name = Native950Production.name(id).toLowerCase(Locale.ROOT);
        return (name.matches("^[aeiou].*") ? "an " : "a ") + name;
    }

    private static String normal(String option) {
        return option == null ? null : option.trim().replace('-', ' ').toLowerCase(Locale.ROOT);
    }

    /** Every item id this class uses, for the pin file and the name check. */
    static List<Integer> ids() {
        List<Integer> ids = new ArrayList<Integer>();
        for (int[][] table : new int[][][]{RANGE, FINISH, POUR}) for (int[] row : table) {
            ids.add(row[0]); ids.add(row[1]);
            if (table == RANGE) { if (row[4] > 0) ids.add(row[4]); if (row[5] > 0) ids.add(row[5]); }
            else if (table == FINISH) { if (row[4] > 0) ids.add(row[4]); for (int i = 5; i < row.length; i++) ids.add(row[i]); }
            else for (int i = 4; i < row.length; i++) ids.add(row[i]);
        }
        for (int[] set : new int[][]{PREPARE_CRUNCHY, PREPARE_BATTA, PREPARE_BOWL, MIX}) for (int id : set) ids.add(id);
        ids.add(GNOME_SPICE); ids.add(COCKTAIL_GLASS); ids.add(COCKTAIL_SHAKER);
        return Collections.unmodifiableList(new ArrayList<Integer>(new java.util.TreeSet<Integer>(ids)));
    }
}
