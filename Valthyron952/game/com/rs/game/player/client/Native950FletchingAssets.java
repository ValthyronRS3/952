package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Paired-cache boundary for the 950 Fletching production records (param 2640 == 19).
 *
 * <p>It differs from {@link Native950CraftingAssets#product} in the four ways the Fletching
 * record family needs:
 * <ul>
 * <li>the record's own param 2697 wins over the reward item's, so the alias "Arrow shaft"
 *     records (34672, 34673, 63267, 34674, 41378, 63268, 34675, 34676, 34677) keep the base XP
 *     of their own wood instead of the 5 XP stored on item 52;</li>
 * <li>a record carrying param 2686 stores <em>per item</em> XP and <em>per item</em> input
 *     amounts, so both are multiplied by the batch size in param 2653 (15 arrows, 10 bolts...);</li>
 * <li>a missing param 2697 is zero XP rather than a rejection (bakriminel bolt shafts, sagaie
 *     shafts);</li>
 * <li>every alternative struct in 2675..2684 is registered as a real interchangeable family
 *     (any feather, bowstring or fungal bowstring) instead of picking one preferred item.</li>
 * </ul>
 *
 * <p>A record with a secondary requirement (param 2641) is admitted only when the caller declares
 * exactly the 2641/2646 pair the record stores, so quest and unlock gated rows can never slip in
 * ungated. Every id is SHA-256 pinned in this skill's own
 * {@code resources/native950/fletching-fourthpass-950.properties}.
 */
public final class Native950FletchingAssets {
    /** 950 production category for Fletching (param 2640). */
    public static final int CATEGORY = 19;
    private static Properties pins;
    private static Object store;
    private static final Map<String, Boolean> verified = new HashMap<String, Boolean>();

    private Native950FletchingAssets() { }

    static synchronized boolean pin(String kind, int id, int index, int shift) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly() || id < 0) return false;
        if (pins == null) {
            pins = new Properties();
            try (InputStream in = Native950FletchingAssets.class.getResourceAsStream("/native950/fletching-fourthpass-950.properties")) {
                if (in == null) throw new IllegalStateException("Missing 950 Fletching asset bindings");
                pins.load(in);
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        }
        if (store != Cache.STORE) { store = Cache.STORE; verified.clear(); }
        String key = kind + "." + id;
        Boolean cached = verified.get(key);
        if (cached == null) {
            boolean valid = false;
            String expected = pins.getProperty(key);
            if (expected != null) try {
                byte[] bytes = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
                if (bytes != null) {
                    StringBuilder hex = new StringBuilder();
                    for (byte b : MessageDigest.getInstance("SHA-256").digest(bytes)) hex.append(String.format("%02x", b & 255));
                    valid = expected.equals(hex.toString());
                }
            } catch (Exception absent) { valid = false; }
            cached = Boolean.valueOf(valid);
            verified.put(key, cached);
        }
        return cached.booleanValue();
    }

    private static int index(String kind) {
        return kind.equals("item") ? 19 : kind.equals("sequence") ? 20 : kind.equals("struct") ? 22 : -1;
    }

    private static int shift(String kind) {
        return kind.equals("item") ? 8 : kind.equals("sequence") ? 7 : kind.equals("struct") ? 5 : -1;
    }

    /** Every pinned Fletching id must still hash to the bytes this branch was written against. */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return;
        pin("item", 52, 19, 8);
        Native950FletchingProjects.verifyCacheBindings();
        Native950FletchingKnife.verifyCacheBindings();
        for (String key : pins.stringPropertyNames()) {
            int dot = key.indexOf('.');
            if (dot < 0) continue;
            String kind = key.substring(0, dot);
            int index = index(kind);
            if (index < 0) throw new IllegalStateException("Unknown 950 Fletching binding kind: " + key);
            if (!pin(kind, Integer.parseInt(key.substring(dot + 1)), index, shift(kind)))
                throw new IllegalStateException("Changed 950 Fletching asset: " + key);
        }
    }

    /** True when the id is a pinned, ordinary (non-noted, non-lent) backpack item. */
    public static boolean item(int id) {
        if (id < 1 || id > 65534 || !pin("item", id, 19, 8)) return false;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        return d.loaded && d.name != null && !"null".equalsIgnoreCase(d.name) && d.certTemplateId < 0
                && d.lendTemplateId < 0 && d.bindTemplateId < 0 && d.shardTemplateId < 0;
    }

    /** Pin check used by the shared production registry for rows this skill owns. */
    public static boolean itemPinned(int id) {
        return item(id);
    }

    /** Every material, product, tool and animation of a Fletching row is pinned in this file. */
    public static boolean verifiedRecipe(Native950Production.Recipe recipe) {
        for (Item item : recipe.consumed()) if (!item(item.getId())) return false;
        for (int id : recipe.alternativeIds()) if (!item(id)) return false;
        for (Item item : recipe.produced()) if (!item(item.getId())) return false;
        for (int tool : recipe.tools()) if (!item(tool)) return false;
        return recipe.animation == -1 || pin("sequence", recipe.animation, 20, 7);
    }

    /**
     * Builds one recipe from the 950 record on {@code displayId}.
     *
     * @param reward   the real product of a display-only proxy record, or 0 for the record's own
     * @param gateType the record's param 2641 the caller expects (0 for an ungated record)
     * @param gateId   the record's param 2646 the caller expects (0 for an ungated record)
     */
    public static Native950Production.Recipe product(int displayId, int reward, int animation, int delay,
                                                     int gateType, int gateId, int[] extraTools) {
        return product(displayId, reward, animation, delay, gateType, gateId, extraTools, Double.NaN);
    }

    /** The same, with the wiki's experience per action replacing the record's where the table supplies one. */
    public static Native950Production.Recipe product(int displayId, int reward, int animation, int delay,
                                                     int gateType, int gateId, int[] extraTools, double xpOverride) {
        if (!item(displayId) || delay < 0 || (animation != -1 && !pin("sequence", animation, 20, 7))) return null;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(displayId);
        if (d.getCSOpcode(2640, 0) != CATEGORY) return null;
        // Quest/unlock gated records are only ever admitted for the exact pair the caller declared.
        if (d.getCSOpcode(2641, 0) != gateType || d.getCSOpcode(2646, 0) != gateId) return null;
        // Most proxy records name their real reward in 2989; record 25480 ("Pearl bolt tips",
        // value 1, no GE category, no inventory option) does not, so the table supplies item 46.
        int output = reward > 0 ? reward : d.getCSOpcode(2989, displayId);
        if (!item(output)) return null;
        ItemDefinitions product = ItemDefinitions.getItemDefinitions(output);
        if (product.getCSOpcode(2698, 0) != 0) return null;
        int level = d.getCSOpcode(2645, 0), quantity = d.getCSOpcode(2653, 1);
        if (level < 1 || level > 120 || quantity < 1 || quantity > 1000) return null;
        // Param 2686 marks a record whose XP and input amounts are stored per produced item.
        boolean perItem = d.getCSOpcode(2686, Integer.MIN_VALUE) != Integer.MIN_VALUE;
        int tenths = d.getCSOpcode(2697, product.getCSOpcode(2697, -1));
        if (tenths < 0) tenths = 0;
        int factor = perItem ? quantity : 1;
        double xp = Double.isNaN(xpOverride) ? tenths / 10.0 * factor : xpOverride;
        List<Item> ingredients = new ArrayList<Item>();
        for (int i = 0; i < 10; i++) {
            int input = d.getCSOpcode(2655 + i, 0), amount = d.getCSOpcode(2665 + i, 0);
            if (input == 0) continue;
            if (!item(input) || amount < 1 || amount > 100000 / factor) return null;
            ingredients.add(new Item(input, amount * factor));
        }
        List<int[]> families = new ArrayList<int[]>();
        for (int i = 0; i < 10; i++) {
            int struct = d.getCSOpcode(2675 + i, 0);
            if (struct == 0) continue;
            if (!pin("struct", struct, 22, 5)) return null;
            RS3GeneralRequirementMap map = RS3GeneralRequirementMap.getMap(struct);
            int canonical = 0, required = 0;
            List<Integer> choices = new ArrayList<Integer>();
            for (int n = 0; n < 10; n++) {
                int input = map.getIntValue(2655 + n), amount = map.getIntValue(2665 + n);
                if (input < 1 || input > 65534) continue;
                if (amount < 1 || amount > 100000 / factor || !item(input)) return null;
                if (canonical == 0) { canonical = input; required = amount; }
                // withAlternatives swaps one id for another at the same amount; a member that
                // needs a different amount (2 golden bamboo for 5 bamboo) cannot be expressed.
                if (amount == required) choices.add(Integer.valueOf(input));
            }
            if (canonical == 0) return null;
            ingredients.add(new Item(canonical, required * factor));
            int[] family = new int[choices.size()];
            for (int n = 0; n < family.length; n++) family[n] = choices.get(n).intValue();
            families.add(family);
        }
        if (ingredients.isEmpty()) return null;
        Set<Integer> tools = new LinkedHashSet<Integer>();
        for (int i = 0; i < 3; i++) { int tool = d.getCSOpcode(2650 + i, 0); if (tool > 0) tools.add(Integer.valueOf(tool)); }
        if (extraTools != null) for (int tool : extraTools) if (tool > 0) tools.add(Integer.valueOf(tool));
        for (Integer tool : tools) if (!item(tool.intValue())) return null;
        int[] toolIds = new int[tools.size()];
        int at = 0;
        for (Integer tool : tools) toolIds[at++] = tool.intValue();
        String label = "Fletch: " + product.name + " [" + displayId + "]";
        Native950Production.Recipe recipe = new Native950Production.Recipe(label, Skills.FLETCHING, level, xp,
                animation, delay, ingredients.toArray(new Item[0]), new Item[] { new Item(output, quantity) }, toolIds);
        for (int[] family : families) {
            if (family.length < 2) continue;
            int[] others = new int[family.length - 1];
            System.arraycopy(family, 1, others, 0, others.length);
            recipe = recipe.withAlternatives(family[0], others);
        }
        return recipe;
    }
}
