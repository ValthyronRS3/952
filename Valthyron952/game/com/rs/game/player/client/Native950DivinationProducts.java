package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * The thirteen native Divination weave grids, decoded from the 950 cache.
 *
 * Every row is a production record with {@code param 2640 == 26} (Divination). The grid membership
 * itself is the native Make-X catalogue (categories 7814..7825 for pale..incandescent and 3300 for
 * elder, already present in {@code production-ui-catalog-950.properties}); the TSV beside this class
 * only says which product belongs to which weave energy, so a changed catalogue cannot silently
 * change what the skill offers.
 *
 * Deviations from {@link Native950CraftingAssets#product} that this family requires:
 *  - sub-category param 2641 is NOT required to be zero (boons use 62, attuned portents 6,
 *    god-remnant transmutes 61);
 *  - a product may carry an input slot with an item but amount 0 (the four locators): the amount
 *    then comes from its alternative struct, whose first entry is that same item;
 *  - a row may have no direct input at all and take everything from the struct (all boons, and the
 *    raw-fish / ore rows whose primary material is interchangeable);
 *  - {@code param 2653 > 1} is stored per single output for the three charm rows, so their inputs
 *    and experience must be multiplied by the output count. Every such row is asserted against the
 *    value the wiki calculator publishes, and any other row with 2653 > 1 is refused outright.
 */
final class Native950DivinationProducts {

    /** Weave energy -> ordered product ids, exactly as the TSV records them. */
    private static final Map<Integer, int[]> ROWS = rows();
    /** Products whose recipe unlocks a boon flag instead of yielding the item. */
    private static final int BOON_SUBCATEGORY = 62;
    /** Rows whose cache params are stored per single output; value is the wiki total experience. */
    private static final Map<Integer, double[]> PER_UNIT_ROWS = perUnit();
    private static volatile Object cachedStore;
    private static Map<Integer, List<Native950Production.Recipe>> cached;

    private Native950DivinationProducts() { }

    private static Map<Integer, double[]> perUnit() {
        Map<Integer, double[]> m = new LinkedHashMap<>();
        // product -> {output count, total experience, total primary energy, total secondary charm}
        m.put(12159, new double[]{10, 134.0, 250, 20});
        m.put(12160, new double[]{10, 154.0, 750, 30});
        m.put(12163, new double[]{10, 174.0, 1500, 20});
        return Collections.unmodifiableMap(m);
    }

    private static Map<Integer, int[]> rows() {
        Map<Integer, List<Integer>> parsed = new LinkedHashMap<>();
        try (InputStream in = Native950DivinationProducts.class.getResourceAsStream("/native950/divination-weave-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing divination-weave-950.tsv");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] parts = line.split("\t");
                if (parts.length < 2) throw new IllegalStateException("Malformed weave row: " + line);
                int energy = Integer.parseInt(parts[0].trim()), product = Integer.parseInt(parts[1].trim());
                if (energy < 1 || energy > 65534 || product < 1 || product > 65534) throw new IllegalStateException("Invalid weave row: " + line);
                List<Integer> list = parsed.get(energy);
                if (list == null) parsed.put(energy, list = new ArrayList<>());
                if (list.contains(product)) throw new IllegalStateException("Duplicate weave row: " + line);
                list.add(product);
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        Map<Integer, int[]> result = new LinkedHashMap<>();
        for (Map.Entry<Integer, List<Integer>> e : parsed.entrySet()) {
            int[] ids = new int[e.getValue().size()];
            for (int i = 0; i < ids.length; i++) ids[i] = e.getValue().get(i);
            result.put(e.getKey(), ids);
        }
        return Collections.unmodifiableMap(result);
    }

    static Set<Integer> weaveEnergies() { return ROWS.keySet(); }

    private static double[][] chronicle;
    /** Divination experience per offered chronicle fragment, indexed by level 1..99. */
    static synchronized double chronicleXp(int level, boolean toRift) {
        if (chronicle == null) {
            double[][] table = new double[100][2];
            try (InputStream in = Native950DivinationProducts.class.getResourceAsStream("/native950/divination-chronicle-xp-950.tsv")) {
                if (in == null) throw new IllegalStateException("Missing divination-chronicle-xp-950.tsv");
                BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                String line;
                int seen = 0;
                while ((line = reader.readLine()) != null) {
                    if (line.isEmpty() || line.charAt(0) == '#') continue;
                    String[] parts = line.split("\t");
                    if (parts.length != 3) throw new IllegalStateException("Malformed chronicle row: " + line);
                    int l = Integer.parseInt(parts[0].trim());
                    if (l < 1 || l > 99) throw new IllegalStateException("Chronicle row out of range: " + line);
                    table[l][0] = Double.parseDouble(parts[1].trim());
                    table[l][1] = Double.parseDouble(parts[2].trim());
                    if (table[l][0] <= 0 || table[l][1] <= 0) throw new IllegalStateException("Chronicle row is not positive: " + line);
                    seen++;
                }
                if (seen != 99) throw new IllegalStateException("Expected 99 chronicle rows, found " + seen);
            } catch (java.io.IOException e) {
                throw new IllegalStateException(e);
            }
            chronicle = table;
        }
        int l = level < 1 ? 1 : level > 99 ? 99 : level;
        return chronicle[l][toRift ? 0 : 1];
    }

    private static List<String[]> spawns;
    /** Divination-owned NPC spawn rows (npcId, x, y, plane); see divination-elder-spawns-950.tsv. */
    static synchronized List<String[]> spawnRows() {
        if (spawns != null) return spawns;
        List<String[]> rows = new ArrayList<>();
        try (InputStream in = Native950DivinationProducts.class.getResourceAsStream("/native950/divination-elder-spawns-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing divination-elder-spawns-950.tsv");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] parts = line.split("\t");
                if (parts.length != 4) throw new IllegalStateException("Malformed Divination spawn row: " + line);
                rows.add(parts);
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        spawns = Collections.unmodifiableList(rows);
        return spawns;
    }

    /** Every item id any weave row touches (products, rewards, inputs, alternatives), for the item catalogue. */
    static Set<Integer> allItems() {
        Set<Integer> ids = new LinkedHashSet<>();
        for (Map.Entry<Integer, int[]> e : ROWS.entrySet()) {
            ids.add(e.getKey());
            for (int product : e.getValue()) {
                ids.add(product);
                if (Cache.STORE == null || !Cache.isFlatReadOnly() || !Native950DivinationAssets.item(product)) continue;
                ItemDefinitions d = ItemDefinitions.getItemDefinitions(product);
                ids.add(d.getCSOpcode(2989, product));
                for (int i = 0; i < 10; i++) { int id = d.getCSOpcode(2655 + i, 0); if (id > 0) ids.add(id); }
                for (int i = 0; i < 10; i++) {
                    int struct = d.getCSOpcode(2675 + i, 0);
                    if (struct == 0 || !Native950DivinationAssets.pin("struct", struct)) continue;
                    RS3GeneralRequirementMap map = RS3GeneralRequirementMap.getMap(struct);
                    for (int n = 0; n < 10; n++) { int id = map.getIntValue(2655 + n); if (id > 0) ids.add(id); }
                }
            }
        }
        return ids;
    }

    static boolean isBoon(int product) {
        if (!Native950DivinationAssets.item(product)) return false;
        return ItemDefinitions.getItemDefinitions(product).getCSOpcode(2641, -1) == BOON_SUBCATEGORY;
    }

    /** Recipes offered by weaving the given energy, in the cache's grid order. Never null. */
    static synchronized List<Native950Production.Recipe> forEnergy(int energyId) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return Collections.emptyList();
        if (cachedStore != Cache.STORE || cached == null) { cached = new LinkedHashMap<>(); cachedStore = Cache.STORE; }
        List<Native950Production.Recipe> known = cached.get(energyId);
        if (known != null) return known;
        int[] products = ROWS.get(energyId);
        if (products == null) return Collections.emptyList();
        List<Native950Production.Recipe> list = new ArrayList<>();
        for (int product : products) {
            Native950Production.Recipe recipe = recipe(product);
            if (recipe == null) throw new IllegalStateException("Unreadable Divination weave row " + energyId + "/" + product);
            list.add(recipe);
        }
        list = Collections.unmodifiableList(list);
        cached.put(energyId, list);
        return list;
    }

    static Native950Production.Recipe recipe(int product) {
        if (!Native950DivinationAssets.item(product)) return null;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(product);
        if (d.getCSOpcode(2640, -1) != Skills.DIVINATION + 1) return null;
        int level = d.getCSOpcode(2645, 0), outputs = d.getCSOpcode(2653, 1), xp10 = d.getCSOpcode(2697, -1);
        if (level < 1 || level > 120 || outputs < 1 || outputs > 1000 || xp10 < 0) return null;
        int reward = d.getCSOpcode(2989, product);
        if (reward != product && !Native950DivinationAssets.item(reward)) return null;
        if (ItemDefinitions.getItemDefinitions(reward).getCSOpcode(2696, -1) != Skills.DIVINATION + 1) return null;

        // Direct inputs first; an amount of zero marks a slot whose real amount lives in its struct.
        LinkedHashMap<Integer, Integer> inputs = new LinkedHashMap<>();
        for (int i = 0; i < 10; i++) {
            int id = d.getCSOpcode(2655 + i, 0), amount = d.getCSOpcode(2665 + i, 0);
            if (id == 0) continue;
            if (!Native950DivinationAssets.item(id) || amount < 0 || amount > 100000) return null;
            if (inputs.put(id, amount) != null) return null;
        }
        // Alternative structs: the first entry is the canonical material and carries the real amount.
        LinkedHashMap<Integer, int[]> families = new LinkedHashMap<>();
        for (int i = 0; i < 10; i++) {
            int struct = d.getCSOpcode(2675 + i, 0);
            if (struct == 0) continue;
            if (!Native950DivinationAssets.pin("struct", struct)) return null;
            RS3GeneralRequirementMap map = RS3GeneralRequirementMap.getMap(struct);
            List<Integer> choices = new ArrayList<>();
            int canonical = 0, amount = 0;
            for (int n = 0; n < 10; n++) {
                int id = map.getIntValue(2655 + n), count = map.getIntValue(2665 + n);
                if (id == 0) continue;
                if (!Native950DivinationAssets.item(id) || count < 1 || count > 100000) return null;
                if (canonical == 0) { canonical = id; amount = count; }
                else if (count != amount) return null; // every choice in a family costs the same
                choices.add(id);
            }
            if (canonical == 0 || choices.size() < 2) return null;
            Integer existing = inputs.get(canonical);
            if (existing != null && existing != 0 && existing != amount) return null;
            inputs.put(canonical, amount);
            int[] ids = new int[choices.size()];
            for (int n = 0; n < ids.length; n++) ids[n] = choices.get(n);
            if (families.put(canonical, ids) != null) return null;
        }
        if (inputs.isEmpty()) return null;

        int multiplier = 1;
        if (outputs > 1) {
            double[] expected = PER_UNIT_ROWS.get(product);
            // Any other family storing a batch output would need its own wiki cross-check first.
            if (expected == null || expected[0] != outputs) return null;
            multiplier = outputs;
            if (Math.abs(xp10 / 10.0 * multiplier - expected[1]) > 0.0001) return null;
        }

        List<Item> consumed = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : inputs.entrySet()) {
            long amount = (long) e.getValue() * multiplier;
            if (amount < 1 || amount > Integer.MAX_VALUE) return null;
            consumed.add(new Item(e.getKey(), (int) amount));
        }
        for (int tool = 2650; tool <= 2652; tool++) if (d.getCSOpcode(tool, 0) > 0) return null; // no weave uses a tool

        Native950Production.Recipe recipe = new Native950Production.Recipe("Weave", Skills.DIVINATION, level,
                xp10 / 10.0 * multiplier, WEAVE_ANIMATION, weaveTicks(product),
                consumed.toArray(new Item[0]), new Item[]{new Item(reward, outputs)});
        for (Map.Entry<Integer, int[]> family : families.entrySet())
            recipe = recipe.withAlternatives(family.getKey(), family.getValue());
        return recipe;
    }

    /**
     * SKILLS15 divination: the weave sequence 21248 (1180 ms) with its spot animation 4249 (seq 21249, 1180 ms, frame sounds
     * 11894 at f1 and 39216 at f19), the 910 port's DivinationTransmute pair. Graded INFERRED: the legacy binding, the equal
     * durations and the spot's Divination-family sound; no 950 production param names a weave sequence. (Before: -1, silent.)
     * Ticks per woven item come from the wiki recipe Bucket ("ticks": 4 for most rows, 3 for some transmutations, 1 for
     * locators, 10 for boons) in divination-weave-ticks-950.tsv; WEAVE_DELAY is only the fallback for an unlisted row.
     */
    static final int WEAVE_ANIMATION = 21248, WEAVE_SPOT = 4249;
    static final int WEAVE_DELAY = 4;
    private static Map<Integer, Integer> ticks;
    static synchronized int weaveTicks(int product) {
        if (ticks == null) {
            Map<Integer, Integer> m = new HashMap<>();
            try (InputStream in = Native950DivinationProducts.class.getResourceAsStream("/native950/divination-weave-ticks-950.tsv")) {
                if (in == null) throw new IllegalStateException("Missing divination-weave-ticks-950.tsv");
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String line; (line = r.readLine()) != null; ) {
                    if (line.isEmpty() || line.startsWith("#")) continue;
                    String[] c = line.split("	");
                    int id = Integer.parseInt(c[1]), t = Integer.parseInt(c[2]);
                    if (t < 1 || t > 20) throw new IllegalStateException("Invalid weave ticks " + line);
                    m.merge(id, t, Math::max);
                }
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
            ticks = m;
        }
        Integer t = ticks.get(product);
        return t == null ? WEAVE_DELAY : t;
    }
}
