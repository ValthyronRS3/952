package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Fourth-pass Construction product table.
 *
 * <p>Level, build ticks, tools, fixed inputs and alternative-material structs always come from the 950
 * cache ({@code 2645}, {@code 5446}, {@code 2650..2652}, {@code 2655+n}/{@code 2665+n}, {@code 2675+n}).
 * Experience comes from {@code resources/native950/construction-fourthpass-950.tsv}: rows marked
 * {@code cache} are re-checked against the item's {@code 2697} param at load time, rows marked
 * {@code wiki} carry the RS3 wiki {@code Infobox Recipe} {@code skill1exp} because the post-rework
 * furniture items carry no XP param at all (see reports/construction.md &sect;"Where furniture XP lives").
 */
public final class Native950ConstructionTables {
    private Native950ConstructionTables() { }

    public enum Family { FURNITURE, PLANK, REFINED, FRAME, MASONRY, PROTEAN }

    /** Nail grades in the order retail draws them: lowest grade first (Nails#Construction use). */
    static final int[] NAIL_IDS = { 4819, 4820, 1539, 4821, 4822, 4823, 4824 };
    /** stat_random low/high pair per nail grade, aligned with NAIL_IDS (Nails, Skilling success chart). */
    private static final int[][] NAIL_ROLL = { {64,200}, {96,300}, {128,400}, {144,450}, {160,500}, {192,600}, {224,700} };
    /** The 11th consecutive bend is a guaranteed success (Nails#Construction use). */
    public static final int MAX_CONSECUTIVE_BENDS = 10;

    /** Construction levels at which furniture built from this plank becomes 20% / 50% faster. */
    private static final int[][] SPEED = { {960,20,60}, {8778,50,70}, {8780,60,80}, {8782,85,99}, {63190,0,0} };

    /** Hidden level boosts at a furniture workbench (Furniture workbench). */
    static final int CRYSTAL_SAW = 9625;
    static final int[] CRYSTAL_SAW_PRIFDDINAS = { 32633, 32634 };
    static final int[] SCULPTING_CHISEL = { 26573, 26574, 26575, 26576, 32271 };

    public static final class Row {
        public final int itemId, level, ticks, plank, nailAmount, nailStruct;
        public final double xp;
        public final String xpSource, name;
        public final Family family;
        public final Native950Production.Recipe recipe;
        Row(int itemId, Family family, double xp, String xpSource, String name, int level, int ticks,
            int plank, int nailAmount, int nailStruct, Native950Production.Recipe recipe) {
            this.itemId = itemId; this.family = family; this.xp = xp; this.xpSource = xpSource; this.name = name;
            this.level = level; this.ticks = ticks; this.plank = plank; this.nailAmount = nailAmount;
            this.nailStruct = nailStruct; this.recipe = recipe;
        }
        public boolean usesNails() { return nailAmount > 0; }
    }

    private static Object store;
    private static List<Row> cached;
    private static Map<Native950Production.Recipe, Row> byRecipe;
    private static Map<Integer, Set<Integer>> plansByProduct;

    public static synchronized List<Row> rows() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return Collections.emptyList();
        if (store == Cache.STORE && cached != null) return cached;
        store = Cache.STORE;
        List<Row> list = new ArrayList<Row>();
        Map<Native950Production.Recipe, Row> index = new LinkedHashMap<Native950Production.Recipe, Row>();
        for (String[] columns : Native950ConstructionAssets.rows("construction-fourthpass-950.tsv")) {
            if (columns.length < 5) continue;
            Row row = build(columns);
            if (row == null) continue;
            list.add(row);
            index.put(row.recipe, row);
        }
        cached = Collections.unmodifiableList(list);
        byRecipe = Collections.unmodifiableMap(index);
        plansByProduct = loadPlans();
        return cached;
    }

    private static Row build(String[] columns) {
        int id;
        double xp;
        try {
            id = Integer.parseInt(columns[0]);
            xp = Double.parseDouble(columns[2]);
        } catch (NumberFormatException malformed) {
            return null;
        }
        Family family;
        try {
            family = Family.valueOf(columns[1]);
        } catch (IllegalArgumentException unknown) {
            return null;
        }
        String source = columns[3];
        if (!"wiki".equals(source) && !"cache".equals(source)) return null;
        if (xp <= 0 || xp > 100000 || !Native950ConstructionAssets.item(id)) return null;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        int level = d.getCSOpcode(2645, 0);
        if (d.getCSOpcode(2640, 0) != 22 || level < 1 || level > 120) return null;
        // A cache-sourced row must still agree with the cache; a drifted table is rejected, never used.
        if ("cache".equals(source) && Math.abs(d.getCSOpcode(2697, 0) / 10.0 - xp) > 0.0001) return null;

        List<Item> inputs = new ArrayList<Item>();
        Map<Integer, int[]> alternatives = new LinkedHashMap<Integer, int[]>();
        int nailAmount = 0, nailStruct = 0, plank = 0;
        for (int i = 0; i < 10; i++) {
            int item = d.getCSOpcode(2655 + i, 0), amount = d.getCSOpcode(2665 + i, 0);
            if (item > 0) {
                if (!Native950ConstructionAssets.item(item)) return null;
                // The gold sink and the four gold piles ask for 1,000,000 to 100,000,000 coins; a
                // stackable input may therefore run to a full stack, an unstackable one never past a
                // backpack's worth of slots.
                int limit = ItemDefinitions.getItemDefinitions(item).isStackable() ? 2000000000 : 10000;
                if (amount < 1 || amount > limit) return null;
                inputs.add(new Item(item, amount));
                for (int[] speed : SPEED) if (speed[0] == item) plank = item;
            }
            int struct = d.getCSOpcode(2675 + i, 0);
            if (struct > 0) {
                if (!Native950ConstructionAssets.pin("struct", struct)) return null;
                RS3GeneralRequirementMap map = RS3GeneralRequirementMap.getMap(struct);
                // Draw the lowest grade first, exactly as retail picks the top-left-most nail stack.
                LinkedHashSet<Integer> ordered = new LinkedHashSet<Integer>();
                int required = 0;
                for (int grade : NAIL_IDS)
                    for (int n = 0; n < 10; n++)
                        if (map.getIntValue(2655 + n) == grade && map.getIntValue(2665 + n) > 0
                                && Native950ConstructionAssets.item(grade)) {
                            if (required == 0) required = map.getIntValue(2665 + n);
                            if (map.getIntValue(2665 + n) == required) ordered.add(grade);
                        }
                if (ordered.isEmpty() || required < 1 || required > 10000) return null;
                int canonical = ordered.iterator().next();
                inputs.add(new Item(canonical, required));
                int[] choices = new int[ordered.size()];
                int n = 0;
                for (int grade : ordered) choices[n++] = grade;
                alternatives.put(canonical, choices);
                nailAmount = required;
                nailStruct = struct;
            }
        }
        if (inputs.isEmpty()) return null;
        List<Integer> tools = new ArrayList<Integer>();
        for (int i = 0; i < 3; i++) {
            int tool = d.getCSOpcode(2650 + i, 0);
            if (tool > 0) {
                if (!Native950ConstructionAssets.item(tool)) return null;
                tools.add(tool);
            }
        }
        int[] toolIds = new int[tools.size()];
        for (int i = 0; i < toolIds.length; i++) toolIds[i] = tools.get(i);
        int ticks = ticks(d.getCSOpcode(5446, -1), columns.length > 5 ? columns[5] : null);
        if (ticks < 1) return null;
        int count = Math.max(1, d.getCSOpcode(2653, 0));
        if (count > 10000) return null;
        int animation = family == Family.FURNITURE && Native950ConstructionAssets.pin("sequence", 3683) ? 3683 : -1;
        // A protean plank "produces no output other than XP" since the 24 July 2023 redesign
        // (RS3 wiki, Protean plank). The cache still names a product item per level band; it is kept
        // as the row's identity and its name, but nothing is added to the backpack.
        Item[] produced = family == Family.PROTEAN ? new Item[0] : new Item[] { new Item(id, count) };
        Native950Production.Recipe recipe = new Native950Production.Recipe(label(family) + d.name,
                Skills.CONSTRUCTION, level, xp, animation, ticks,
                inputs.toArray(new Item[0]), produced, toolIds);
        for (Map.Entry<Integer, int[]> alternative : alternatives.entrySet())
            recipe = recipe.withAlternatives(alternative.getKey(), alternative.getValue());
        return new Row(id, family, xp, source, d.name, level, ticks, plank, nailAmount, nailStruct, recipe);
    }

    private static String label(Family family) {
        switch (family) {
            case PLANK: case REFINED: case MASONRY: return "Cut: ";
            case FRAME: return "Frame: ";
            case PROTEAN: return "Protean: ";
            default: return "Furniture: ";
        }
    }

    /**
     * Base build time. Cache param {@code 5446} is authoritative where it is present (10 ticks for a
     * plank-built piece of furniture, 5 for the rest, 2/4/12 for planks/refined planks/frames, exactly
     * matching the wiki). The 20 protean rows and the stone wall segment carry no {@code 5446} at all;
     * for those the TSV's sixth column holds the wiki's own {@code ticks} field (8 and 4). A row with
     * neither is rejected rather than given an invented duration.
     */
    private static int ticks(int cacheTicks, String wikiTicks) {
        if (cacheTicks >= 1 && cacheTicks <= 100) return cacheTicks;
        if (wikiTicks == null || wikiTicks.isEmpty()) return 0;
        try {
            int ticks = Integer.parseInt(wikiTicks.trim());
            return ticks >= 1 && ticks <= 100 ? ticks : 0;
        } catch (NumberFormatException malformed) {
            return 0;
        }
    }

    /**
     * Per-completion build time with the level-gated speed milestones of Construction training:
     * 20% faster and 50% faster at plank-type-specific Construction levels. Only plank-built furniture
     * has milestones; every other family keeps its cache tick count.
     */
    public static int delay(Row row, int level) {
        if (row == null) return 1;
        if (row.family != Family.FURNITURE || row.plank == 0) return row.ticks;
        for (int[] speed : SPEED) {
            if (speed[0] != row.plank) continue;
            if (speed[2] > 0 && level >= speed[2]) return Math.max(1, row.ticks / 2);
            if (speed[1] > 0 && level >= speed[1]) return Math.max(1, (int) Math.round(row.ticks * 0.8));
            return row.ticks;
        }
        return row.ticks;
    }

    /**
     * stat_random success roll out of 256 for fitting one nail of this grade at this Construction level.
     * A roll of 256 or more never bends, which is why every grade above bronze eventually stops bending
     * (Nails#Construction use). Returns 0 for an item that is not a nail.
     */
    public static int nailSuccess(int level, int nailId) {
        for (int i = 0; i < NAIL_IDS.length; i++) {
            if (NAIL_IDS[i] != nailId) continue;
            int low = NAIL_ROLL[i][0], high = NAIL_ROLL[i][1];
            int bounded = Math.min(Math.max(level, 1), 99);
            return Math.max(1, (int) Math.floor(low + (bounded - 1) * (high - low) / 98.0));
        }
        return 0;
    }

    public static boolean isNail(int id) {
        for (int nail : NAIL_IDS) if (nail == id) return true;
        return false;
    }

    /** Hidden Construction level boost for the level check at a furniture workbench, never for XP. */
    public static int hiddenBoost(Player player) {
        if (player == null) return 0;
        int saw = 0;
        for (int id : CRYSTAL_SAW_PRIFDDINAS) if (equipped(player, id)) saw = 5;
        if (saw == 0 && (player.getInventory().containsItem(CRYSTAL_SAW, 1) || equipped(player, CRYSTAL_SAW))) saw = 3;
        if (saw == 0) return 0;
        for (int id : SCULPTING_CHISEL) if (player.getInventory().containsItem(id, 1) || equipped(player, id)) return saw + 1;
        return saw;
    }

    private static boolean equipped(Player player, int id) {
        return player.getEquipment() != null && player.getEquipment().getItems() != null
                && player.getEquipment().getItems().containsOne(new Item(id, 1));
    }

    public static synchronized Row row(Native950Production.Recipe recipe) {
        rows();
        return byRecipe == null ? null : byRecipe.get(recipe);
    }

    public static synchronized Row row(int itemId) {
        for (Row row : rows()) if (row.itemId == itemId) return row;
        return null;
    }

    private static Map<Integer, Set<Integer>> loadPlans() {
        Map<Integer, Set<Integer>> result = new LinkedHashMap<Integer, Set<Integer>>();
        for (String[] columns : Native950ConstructionAssets.rows("construction-plans-950.tsv")) {
            if (columns.length < 2) continue;
            int plan, product;
            try {
                plan = Integer.parseInt(columns[0]);
                product = Integer.parseInt(columns[1]);
            } catch (NumberFormatException malformed) {
                continue;
            }
            if (!Native950ConstructionAssets.item(plan)) continue;
            Set<Integer> plans = result.get(product);
            if (plans == null) result.put(product, plans = new LinkedHashSet<Integer>());
            plans.add(plan);
        }
        return Collections.unmodifiableMap(result);
    }

    /** Furniture-plan items that unlock this product; empty when the product needs no plan. */
    public static synchronized Set<Integer> plans(int productId) {
        rows();
        if (plansByProduct == null) return Collections.emptySet();
        Set<Integer> plans = plansByProduct.get(productId);
        return plans == null ? Collections.<Integer>emptySet() : plans;
    }

    public static synchronized Set<Integer> allPlans() {
        rows();
        Set<Integer> all = new LinkedHashSet<Integer>();
        if (plansByProduct != null) for (Set<Integer> plans : plansByProduct.values()) all.addAll(plans);
        return Collections.unmodifiableSet(all);
    }
}
