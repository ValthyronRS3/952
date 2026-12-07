package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Fourth-pass Cooking combinations that need no station: pie fillings, pizza toppings, the stew and
 * curry chain, potato toppings, the bowl toppings, the kebab chain, chocolate and nettle water.
 * Every level, material and base experience is read from the 950 cache production record of the
 * product; this class only decides which records are ordinary Cooking content and which empty
 * vessels come back.
 */
final class Native950CookingRecipes {
    private Native950CookingRecipes() { }
    private static Object store;
    private static List<Native950Production.Recipe> cached;

    /** Products whose record makes the whole recipe; the cache supplies materials, level and XP. */
    private static final int[] SIMPLE = {
        // pie fillings (each step is a separate record)
        7164, 7166, 7168, 7172, 7174, 7176, 7182, 7184, 7186, 7192, 7194, 7196, 7202, 7204, 7206, 7212, 7214, 7216,
        // pizza toppings
        2297, 44446,
        // stew and curry chain
        1997,
        // baked potato toppings
        6703, 6705, 7054, 7056, 7058, 7060,
        // bowl toppings
        7074, 7072, 7062, 7076, 7064, 1871, 1869, 7080, 7066, 7086, 7068,
        // kebab chain
        1875, 1881, 1885,
        // nettle water and unfermented wine
        4237, 1995,
        // RS wiki pass (26 Sep 2026): milky nettle tea, milky and porcelain cups, the pork pie shell and the
        // three god wines; every one is an ordinary 950 production record
        4240, 4243, 4245, 4246, 28655, 28251, 28252, 28255
    };
    /** RS wiki pass: single-fruit records the wiki cuts with a knife (orange/lemon/lime chunks and slices, watermelon). */
    private static final int[] FRUIT = {2110, 2112, 2104, 2106, 2122, 2124, 5984};
    /**
     * RS wiki {@code {{Infobox Recipe}} ticks} for preparation recipes whose tick count is not the common 2;
     * the ActionManager waits the returned delay and then processes, so a T tick recipe is returned as T-1.
     */
    private static final int[][] TICKS = {
        {2283, 1}, {2297, 1}, {44446, 1}, {2293, 3}, {4237, 1}, {1995, 1}, {1975, 1}, {2110, 1}, {2112, 1},
        {2104, 1}, {2106, 1}, {2122, 1}, {2124, 1}, {7070, 1}, {1977, 1}, {28251, 1}, {28255, 1}
    };
    static final int WIKI_DEFAULT_TICKS = 2;
    /** Wiki experience where it differs from the cache record: Chilli con carne "0" (both recipes). */
    private static final int CHILLI_CON_CARNE = 7062;
    static final int IRON_SPIT = 7225;
    /** Skewering (Skewered rabbit/bird meat/beast/chompy infoboxes): iron spit + raw meat, 0 XP, levels 16/11/21/30. */
    static final int[][] SKEWERS = {{3226, 7224, 16}, {9978, 9984, 11}, {9986, 9992, 21}, {2876, 7230, 30}};
    /** Single-material records the wiki cooks with a knife; the cache record stores no tool param. */
    private static final int[] KNIFE_SINGLES = {1975, 3162};
    private static final int[] KNIFE_ALTERNATIVES = {2118, 2116};
    private static final int KNIFE = 946;
    /** Products whose single 2675 struct lists interchangeable materials; one recipe per material. */
    private static final int[] ALTERNATIVES = {2001, 2009, 2293, 2301, 1897};
    /** Flour + a water container: the empty pot and that exact empty container both come back. */
    private static final int[] WATER = {1937, 1929, 1921};
    private static final int[] EMPTIED = {1935, 1925, 1923};

    static synchronized List<Native950Production.Recipe> appendTo(List<Native950Production.Recipe> base) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return base;
        if (store == Cache.STORE && cached != null) return cached;
        List<Native950Production.Recipe> rows = new ArrayList<Native950Production.Recipe>(base);
        for (int id : SIMPLE) add(rows, product(id, 0));
        for (int id : ALTERNATIVES) for (int choice : alternatives(id)) add(rows, product(id, choice));
        for (int id : KNIFE_SINGLES) add(rows, product(id, 0, KNIFE));
        for (int id : KNIFE_ALTERNATIVES) for (int choice : alternatives(id)) add(rows, product(id, choice, KNIFE));
        // Pitta dough is the only fourth-pass dough: it returns the empty pot and the empty container.
        for (int i = 0; i < WATER.length; i++) {
            Native950Production.Recipe pitta = product(1863, WATER[i]);
            if (pitta != null) add(rows, withReturns(pitta, 1931, EMPTIED[i]));
        }
        wikiPass(rows);
        Native950CookingSkills15.appendRecipes(rows); // SKILLS15 cooking: gnome prepare/mix, bacon stacking, cheesecakes, sushi
        store = Cache.STORE;
        cached = Collections.unmodifiableList(rows);
        return cached;
    }

    /** RS wiki pass (26 Sep 2026): new preparation rows, wiki experience and the wiki tick cadence. */
    private static void wikiPass(List<Native950Production.Recipe> rows) {
        for (int id : FRUIT) add(rows, product(id, 0, KNIFE));
        // Ordinary skewering: the carcass already drops from native jungle spiders.
        add(rows, authored("Spider on stick", 1, 0, new Item[]{new Item(6291,1),new Item(6305,1)},6293));
        // Minced meat (Minced meat infobox: bowl + cooked meat, knife, level 1, 1 XP).
        add(rows, product(7070, 0, KNIFE));
        // Hand-authored where the 950 cache stores no priced record (all values from the named infobox).
        add(rows, authored("Cup of tea (nettle)", 20, 0, new Item[]{new Item(1980, 1), new Item(4239, 1)}, 4242));
        add(rows, authored("Cup of milky tea", 20, 1, new Item[]{new Item(1980, 1), new Item(4240, 1)}, 4243));
        add(rows, authored("Chocolatey milk", 4, 0, new Item[]{new Item(1927, 1), new Item(1975, 1)}, 1977));
        add(rows, authored("Chilli con carne", 9, 0, new Item[]{new Item(7072, 1), new Item(7070, 1)}, CHILLI_CON_CARNE));
        for (int[] skewer : SKEWERS)
            add(rows, authored(Native950Production.name(skewer[1]), skewer[2], 0,
                    new Item[]{new Item(IRON_SPIT, 1), new Item(skewer[0], 1)}, skewer[1]));
        for (int i = 0; i < rows.size(); i++) {
            Native950Production.Recipe r = rows.get(i);
            if (r.skill != Skills.COOKING || !r.label.startsWith("Prepare")) continue;
            int output = r.produced()[0].getId();
            double xp = output == CHILLI_CON_CARNE ? 0 : r.xp;
            int delay = Math.max(0, ticks(output) - 1);
            if (xp != r.xp || delay != r.delay)
                rows.set(i, new Native950Production.Recipe(r.label, r.skill, r.level, xp, r.animation, delay,
                        r.consumed(), r.produced(), r.tools()));
        }
    }

    static int ticks(int output) {
        for (int[] t : TICKS) if (t[0] == output) return t[1];
        return WIKI_DEFAULT_TICKS;
    }

    private static Native950Production.Recipe authored(String name, int level, double xp, Item[] inputs, int output) {
        for (Item input : inputs) if (!Native950CookingAssets.item(input.getId())) return null;
        if (!Native950CookingAssets.item(output)) return null;
        return new Native950Production.Recipe("Prepare: " + name, Skills.COOKING, level, xp, -1, 1, inputs,
                new Item[]{new Item(output, 1)});
    }

    private static void add(List<Native950Production.Recipe> rows, Native950Production.Recipe recipe) {
        if (recipe != null) rows.add(recipe);
    }

    private static int[] alternatives(int id) {
        if (!Native950CookingAssets.item(id)) return new int[0];
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        int struct = 0;
        // Records place their alternative-material struct anywhere in 2675..2684.
        for (int i = 0; i < 10 && struct == 0; i++) struct = d.getCSOpcode(2675 + i, 0);
        if (struct == 0 || !Native950CookingAssets.struct(struct)) return new int[0];
        RS3GeneralRequirementMap map = RS3GeneralRequirementMap.getMap(struct);
        List<Integer> ids = new ArrayList<Integer>();
        for (int n = 0; n < 10; n++) {
            int input = map.getIntValue(2655 + n);
            if (input > 0 && input < 65535) ids.add(Integer.valueOf(input));
        }
        int[] result = new int[ids.size()];
        for (int i = 0; i < result.length; i++) result[i] = ids.get(i).intValue();
        return result;
    }

    /**
     * Builds one recipe from a 950 production record. {@code chosen} selects which material of the
     * record's single alternative struct this recipe uses; 0 means the record has no struct.
     */
    static Native950Production.Recipe product(int id, int chosen, int... extraTools) {
        if (!Native950CookingAssets.item(id)) return null;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (!d.loaded || d.getCSOpcode(2640, 0) != 16 || d.getCSOpcode(2641, 0) != 0) return null;
        int output = d.getCSOpcode(2989, id);
        if (!Native950CookingAssets.item(output)) return null;
        ItemDefinitions reward = ItemDefinitions.getItemDefinitions(output);
        if (reward.getCSOpcode(2696, 0) != 16 || reward.getCSOpcode(2698, 0) != 0) return null;
        int level = d.getCSOpcode(2645, 0), quantity = d.getCSOpcode(2653, 1), xp = reward.getCSOpcode(2697, -1);
        if (level < 1 || level > 120 || quantity < 1 || quantity > 1000 || xp < 0) return null;
        List<Item> ingredients = new ArrayList<Item>();
        for (int i = 0; i < 10; i++) {
            int input = d.getCSOpcode(2655 + i, 0), amount = d.getCSOpcode(2665 + i, 0);
            if (input == 0) continue;
            if (!Native950CookingAssets.item(input) || amount < 1 || amount > 100000) return null;
            ingredients.add(new Item(input, amount));
        }
        int structs = 0;
        for (int i = 0; i < 10; i++) {
            int struct = d.getCSOpcode(2675 + i, 0);
            if (struct == 0) continue;
            if (++structs > 1 || !Native950CookingAssets.struct(struct)) return null;
            RS3GeneralRequirementMap map = RS3GeneralRequirementMap.getMap(struct);
            Item picked = null;
            for (int n = 0; n < 10 && picked == null; n++) {
                int input = map.getIntValue(2655 + n), amount = map.getIntValue(2665 + n);
                if (input == chosen && amount > 0 && amount <= 100000 && Native950CookingAssets.item(input))
                    picked = new Item(input, amount);
            }
            if (picked == null) return null;
            ingredients.add(picked);
        }
        if (structs == 0 && chosen != 0) return null;
        if (ingredients.isEmpty()) return null;
        List<Integer> tools = new ArrayList<Integer>();
        for (int tool : extraTools) {
            if (!Native950CookingAssets.item(tool)) return null;
            tools.add(Integer.valueOf(tool));
        }
        for (int i = 0; i < 3; i++) {
            int tool = d.getCSOpcode(2650 + i, 0);
            if (tool <= 0) continue;
            if (!Native950CookingAssets.item(tool)) return null;
            if (!tools.contains(Integer.valueOf(tool))) tools.add(Integer.valueOf(tool));
        }
        int[] toolIds = new int[tools.size()];
        for (int i = 0; i < toolIds.length; i++) toolIds[i] = tools.get(i).intValue();
        // Item-on-item needs two distinct identities: a lone material with no tool cannot be paired.
        if (ingredients.size() + toolIds.length < 2) return null;
        return new Native950Production.Recipe("Prepare: " + reward.name, Skills.COOKING, level, xp / 10.0, -1, 2,
                ingredients.toArray(new Item[0]), new Item[]{new Item(output, quantity)}, toolIds);
    }

    private static Native950Production.Recipe withReturns(Native950Production.Recipe recipe, int... returns) {
        List<Item> outputs = new ArrayList<Item>(Arrays.asList(recipe.produced()));
        for (int id : returns) {
            if (!Native950CookingAssets.item(id)) return recipe;
            outputs.add(new Item(id, 1));
        }
        return new Native950Production.Recipe(recipe.label, recipe.skill, recipe.level, recipe.xp,
                recipe.animation, recipe.delay, recipe.consumed(), outputs.toArray(new Item[0]), recipe.tools());
    }
}
