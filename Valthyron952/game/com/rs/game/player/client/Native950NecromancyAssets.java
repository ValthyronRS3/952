package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.security.MessageDigest;
import java.util.*;

/**
 * Paired-cache boundary for Necromancy (skill 28). Every identity this skill uses is SHA-256
 * pinned in {@code resources/native950/necromancy-fourthpass-950.properties} and re-verified
 * against the running cache before use; the production rows themselves are decoded from the
 * cache records, never from an authored table.
 *
 * <p>Record families, all confirmed by {@code tools/necromancy/NecromancyRecordProbe.java}:</p>
 * <ul>
 *   <li><b>Soul-forge upgrades</b> - production category 2640 = 14 (Smithing) or 11 (Crafting)
 *       with family 2641 = 62 and unlock 2646 in 300..313. 2646 is an unlock identifier, not a
 *       level: 300..304 are Death Skull and Deathwarden tiers 20..60, 305..307 Death Skull
 *       tiers 70..90, 308/310/312 Deathwarden tiers 70/80/90 and 309/311/313 Deathdealer.</li>
 *   <li><b>Unensouled bars</b> - category 14 with family 2641 = 29; here 2646 <i>is</i> the
 *       Necromancy level (20, 60, 80) and 2645 the Smithing level (1).</li>
 *   <li><b>Ghostly ink and ritual candles</b> - category 29 rows that carry a 5446 tick count.</li>
 *   <li><b>Glyph drawing and light placement</b> - category 29 rows without 5446: items
 *       55638..55661 (glyphs) and 55662..55666 (light sources).</li>
 * </ul>
 *
 * <p>Equipment classes. The 950 cache marks Necromancy equipment with two params of its own:
 * <b>8897 = 1</b> on armour and <b>8898 = 1</b> on weapons. Across the cache's 19,886 wearable
 * rows these never co-occur with the melee/ranged/magic/hybrid armour flags 2821/2822/2823/2824
 * or with the weapon flags 2825/2826/2827 - the classes are mutually exclusive. Necromancy
 * weapons state accuracy in 8879 and damage in 8881 (not the 3267/641 the other classes use),
 * off-hand conduits carry 8899 = 1, and 8901 is the armour's Necromancy affinity slot, the
 * fourth member of the 2866/2867/2868 melee/ranged/magic trio.</p>
 */
public final class Native950NecromancyAssets {
    /** The Necromancy armour class flag; 2821..2824 are melee, ranged, magic and hybrid. */
    public static final int PARAM_NECROMANCY_ARMOUR = 8897;
    /** The Necromancy weapon class flag; 2825..2827 are melee, ranged and magic. */
    public static final int PARAM_NECROMANCY_WEAPON = 8898;
    /** Conjuration conduit flag, carried by the off-hand skull lantern. */
    public static final int PARAM_CONDUIT = 8899;
    /** Necromancy weapon accuracy and damage (x10 life points); armour affinity. */
    public static final int PARAM_ACCURACY = 8879, PARAM_DAMAGE = 8881, PARAM_AFFINITY = 8901;
    /** Soul-forge upgrade unlock identifiers (param 2646) and the unensouled-bar family. */
    public static final int UNLOCK_FIRST = 300, UNLOCK_LAST = 313, FAMILY_UPGRADE = 62, FAMILY_BAR = 29;
    /** Production category the whole skill owns. */
    public static final int CATEGORY_NECROMANCY = 29;
    /** Furnace smelting sequence, shared with {@link Native950Smelting}. */
    public static final int SMELT_ANIMATION = 32626;

    private static Properties pins;
    private static Object store;
    private static final Map<String, Boolean> verified = new HashMap<String, Boolean>();
    private static List<Native950Production.Recipe> upgrades, bars, crafts;
    private static List<Component> components;

    private Native950NecromancyAssets() { }

    static synchronized boolean pin(String kind, int id, int index, int shift) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly() || id < 0) return false;
        if (pins == null) {
            pins = new Properties();
            try (InputStream in = Native950NecromancyAssets.class
                    .getResourceAsStream("/native950/necromancy-fourthpass-950.properties")) {
                if (in == null) throw new IllegalStateException("Missing 950 Necromancy bindings");
                pins.load(in);
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        }
        if (store != Cache.STORE) { store = Cache.STORE; verified.clear(); upgrades = bars = crafts = null; components = null; }
        String key = kind + "." + id;
        if (!verified.containsKey(key)) {
            boolean valid = false;
            String expected = pins.getProperty(key);
            if (expected != null) try {
                byte[] raw = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
                if (raw != null) {
                    StringBuilder hex = new StringBuilder();
                    for (byte v : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", v & 255));
                    valid = expected.equals(hex.toString());
                }
            } catch (Exception absent) { valid = false; }
            verified.put(key, valid);
        }
        return verified.get(key);
    }

    /** Every pinned Necromancy record must still hash to the value recorded in the properties file. */
    public static synchronized void verifyAll() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return;
        pin("item", 55502, 19, 8);
        if (!"950".equals(pins.getProperty("revision")))
            throw new IllegalStateException("Necromancy bindings are not revision 950");
        for (String key : pins.stringPropertyNames()) {
            if ("revision".equals(key)) continue;
            int split = key.indexOf('.');
            String kind = key.substring(0, split);
            int id = Integer.parseInt(key.substring(split + 1));
            if (!pin(kind, id, index(kind), shift(kind)))
                throw new IllegalStateException("Changed 950 Necromancy asset: " + key);
        }
    }
    private static int index(String kind) {
        return "item".equals(kind) ? 19 : "npc".equals(kind) ? 18 : "object".equals(kind) ? 16
                : "sequence".equals(kind) ? 20 : "struct".equals(kind) ? 22 : -1;
    }
    private static int shift(String kind) {
        return "npc".equals(kind) || "sequence".equals(kind) ? 7 : "struct".equals(kind) ? 5 : 8;
    }

    /** A pinned, decodable, base (non certificate) item row. */
    public static boolean item(int id) {
        if (id < 1 || id > 65534 || !pin("item", id, 19, 8)) return false;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        return d.loaded && d.name != null && !"null".equalsIgnoreCase(d.name)
                && d.certTemplateId < 0 && d.lendTemplateId < 0 && d.bindTemplateId < 0 && d.shardTemplateId < 0;
    }
    public static boolean npc(int id) { return pin("npc", id, 18, 7); }
    public static boolean object(int id) { return pin("object", id, 16, 8); }
    public static boolean sequence(int id) { return pin("sequence", id, 20, 7); }
    public static boolean struct(int id) { return pin("struct", id, 22, 5); }

    /** Soul-forge Death Skull, Deathwarden and Deathdealer upgrades, decoded from the cache. */
    public static synchronized List<Native950Production.Recipe> forgeUpgrades() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return Collections.emptyList();
        pin("item", 55502, 19, 8);
        if (upgrades != null) return upgrades;
        List<Native950Production.Recipe> list = new ArrayList<Native950Production.Recipe>();
        for (String key : new TreeSet<String>(pins.stringPropertyNames())) {
            if (!key.startsWith("item.")) continue;
            int id = Integer.parseInt(key.substring(5));
            if (!item(id)) continue;
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            int category = d.getCSOpcode(2640, -1), family = d.getCSOpcode(2641, -1), unlock = d.getCSOpcode(2646, -1);
            if (family != FAMILY_UPGRADE || unlock < UNLOCK_FIRST || unlock > UNLOCK_LAST) continue;
            if (category != 14 && category != 11) continue;
            Native950Production.Recipe recipe = decode(d, category == 14 ? Skills.SMITHING : Skills.CRAFTING,
                    "Upgrade", -1, Math.max(1, Math.min(20, d.getCSOpcode(5446, 5))));
            if (recipe != null) list.add(recipe);
        }
        upgrades = Collections.unmodifiableList(list);
        return upgrades;
    }

    /** Lesser, regular and greater unensouled bars: Smithing 1 at any furnace, gated on Necromancy. */
    public static synchronized List<Native950Production.Recipe> unensouledBars() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return Collections.emptyList();
        pin("item", 55502, 19, 8);
        if (bars != null) return bars;
        List<Native950Production.Recipe> list = new ArrayList<Native950Production.Recipe>();
        for (int id : new int[]{55602, 55604, 55606}) {
            if (!item(id)) continue;
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            if (d.getCSOpcode(2640, -1) != 14 || d.getCSOpcode(2641, -1) != FAMILY_BAR) continue;
            int necromancy = d.getCSOpcode(2646, -1);
            if (necromancy < 1 || necromancy > 120) continue;
            int level = d.getCSOpcode(2645, 0), xp = d.getCSOpcode(2697, -1);
            if (level < 1 || level > 120 || xp < 0) continue;
            List<Item> inputs = new ArrayList<Item>();
            boolean valid = true;
            for (int slot = 0; slot < 10 && valid; slot++) {
                int structId = d.getCSOpcode(2675 + slot, 0);
                if (structId == 0) continue;
                if (!struct(structId)) { valid = false; break; }
                RS3GeneralRequirementMap map = RS3GeneralRequirementMap.getMap(structId);
                int ingredient = map.getIntValue(2656), amount = map.getIntValue(2666);
                // The paired metal-bank record repeats the backpack identity in 7763.
                if (ingredient < 1 || amount < 1 || amount > 28 || map.getIntValue(7763) != ingredient
                        || !item(ingredient)) { valid = false; break; }
                inputs.add(new Item(ingredient, amount));
            }
            if (!valid || inputs.isEmpty() || !sequence(SMELT_ANIMATION)) continue;
            Native950Production.Recipe recipe = new Native950Production.Recipe("Smelt: " + d.getName(),
                    Skills.SMITHING, level, xp / 10.0D, SMELT_ANIMATION, 3,
                    inputs.toArray(new Item[0]), new Item[]{new Item(id, Math.max(1, d.getCSOpcode(2653, 1)))});
            list.add(recipe);
            necromancyGate.put(recipe, necromancy);
        }
        bars = Collections.unmodifiableList(list);
        return bars;
    }
    private static final Map<Native950Production.Recipe, Integer> necromancyGate =
            new IdentityHashMap<Native950Production.Recipe, Integer>();
    /** The Necromancy level a smelting row needs on top of its Smithing level, or 0. */
    public static int necromancyLevel(Native950Production.Recipe recipe) {
        Integer gate = necromancyGate.get(recipe);
        return gate == null ? 0 : gate;
    }

    /** Ghostly ink and ritual candle Make-X rows (category 29 with a tick count). */
    public static synchronized List<Native950Production.Recipe> inksAndCandles() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return Collections.emptyList();
        pin("item", 55502, 19, 8);
        if (crafts != null) return crafts;
        List<Native950Production.Recipe> list = new ArrayList<Native950Production.Recipe>();
        for (int id : new int[]{55595, 55596, 55597, 55635, 55636}) {
            if (!item(id)) continue;
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            if (d.getCSOpcode(2640, -1) != CATEGORY_NECROMANCY || d.getCSOpcode(5446, -1) < 1) continue;
            Native950Production.Recipe recipe = decode(d, Skills.NECROMANCY, "Craft", -1,
                    Math.max(1, Math.min(20, d.getCSOpcode(5446, 2))));
            if (recipe != null) list.add(recipe);
        }
        crafts = Collections.unmodifiableList(list);
        return crafts;
    }

    /**
     * Decodes one production record into a recipe: level 2645, experience 2697/10 from the
     * record's own reward row, backpack inputs 2655..2664 with amounts 2665..2674, and
     * alternative-ingredient structs 2675..2684. An alternative struct lists the canonical
     * material in 2655 and its substitutes in 2656.. ; only pinned substitutes are admitted,
     * which excludes the augmented (Invention) copies of a previous tier.
     */
    private static Native950Production.Recipe decode(ItemDefinitions d, int skill, String group,
            int animation, int delay) {
        int output = d.getCSOpcode(2989, d.getId());
        if (!item(output)) return null;
        ItemDefinitions reward = ItemDefinitions.getItemDefinitions(output);
        int category = d.getCSOpcode(2640, -1);
        if (reward.getCSOpcode(2696, -1) != category) return null;
        int level = d.getCSOpcode(2645, 0), quantity = d.getCSOpcode(2653, 1), xp = reward.getCSOpcode(2697, -1);
        if (level < 1 || level > 120 || quantity < 1 || quantity > 1000 || xp < 0) return null;
        List<Item> ingredients = new ArrayList<Item>();
        List<int[]> families = new ArrayList<int[]>();
        for (int slot = 0; slot < 10; slot++) {
            int input = d.getCSOpcode(2655 + slot, 0), amount = d.getCSOpcode(2665 + slot, 0);
            if (input == 0) continue;
            if (!item(input) || amount < 1 || amount > 100000) return null;
            ingredients.add(new Item(input, amount));
        }
        for (int slot = 0; slot < 10; slot++) {
            int structId = d.getCSOpcode(2675 + slot, 0);
            if (structId == 0) continue;
            if (!struct(structId)) return null;
            RS3GeneralRequirementMap map = RS3GeneralRequirementMap.getMap(structId);
            int canonical = map.getIntValue(2655), amount = map.getIntValue(2665);
            if (canonical < 1 || amount < 1 || amount > 100000 || !item(canonical)) return null;
            List<Integer> choices = new ArrayList<Integer>();
            for (int n = 1; n < 10; n++) {
                int substitute = map.getIntValue(2655 + n);
                if (substitute > 0 && map.getIntValue(2665 + n) == amount && item(substitute)) choices.add(substitute);
            }
            ingredients.add(new Item(canonical, amount));
            if (!choices.isEmpty()) {
                int[] family = new int[choices.size() + 1];
                family[0] = canonical;
                for (int n = 0; n < choices.size(); n++) family[n + 1] = choices.get(n);
                families.add(family);
            }
        }
        if (ingredients.isEmpty()) return null;
        if (animation != -1 && !sequence(animation)) return null;
        Native950Production.Recipe recipe = new Native950Production.Recipe(group + ": " + reward.getName(),
                skill, level, xp / 10.0D, animation, delay, ingredients.toArray(new Item[0]),
                new Item[]{new Item(output, quantity)});
        for (int[] family : families) {
            int[] alternatives = new int[family.length - 1];
            System.arraycopy(family, 1, alternatives, 0, alternatives.length);
            recipe = recipe.withAlternatives(family[0], alternatives);
        }
        return recipe;
    }

    /**
     * One ritual-site component: a glyph or a light source. The name, creature pair, durability
     * and alteration effect come from {@code resources/native950/necromancy-glyphs-950.tsv};
     * the level, experience and ink cost are read back out of the cache record and the TSV's
     * copies are cross-checked against them at load, so the two can never drift apart.
     */
    public static final class Component {
        public final String name, effect;
        public final int record, activeNpc, depletedNpc, level, durability, sourceItem;
        public final double xp;
        public final boolean light;
        public final Item[] inks;
        Component(String name, int record, int activeNpc, int depletedNpc, int level, double xp,
                int durability, boolean light, int sourceItem, String effect, Item[] inks) {
            this.name = name; this.record = record; this.activeNpc = activeNpc; this.depletedNpc = depletedNpc;
            this.level = level; this.xp = xp; this.durability = durability; this.light = light;
            this.sourceItem = sourceItem; this.effect = effect; this.inks = inks;
        }
        @Override public String toString() { return name + "(" + record + ", level " + level + ")"; }
    }

    /** Glyphs then light sources, in the TSV's order. */
    public static synchronized List<Component> components() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return Collections.emptyList();
        pin("item", 55502, 19, 8);
        if (components != null) return components;
        List<Component> list = new ArrayList<Component>();
        try (InputStream in = Native950NecromancyAssets.class
                .getResourceAsStream("/native950/necromancy-glyphs-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing 950 Necromancy glyph table");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            for (String line; (line = reader.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] cell = line.split("\t", -1);
                // The alteration-effect column is optional: foundational glyphs have no effect.
                if (cell.length < 8) throw new IllegalStateException("Malformed Necromancy component row: " + line);
                String name = cell[0];
                boolean light = "light".equalsIgnoreCase(cell[1]);
                int record = Integer.parseInt(cell[2]), active = Integer.parseInt(cell[3]),
                        depleted = Integer.parseInt(cell[4]), level = Integer.parseInt(cell[5]);
                double xp = Double.parseDouble(cell[6]);
                int durability = Integer.parseInt(cell[7]);
                String effect = cell.length < 9 || cell[8].isEmpty() ? null : cell[8];
                if (!item(record) || !npc(active) || !npc(depleted) || durability < 1 || durability > 43)
                    throw new IllegalStateException("Unpinned Necromancy component: " + name);
                ItemDefinitions d = ItemDefinitions.getItemDefinitions(record);
                if (d.getCSOpcode(2640, -1) != CATEGORY_NECROMANCY)
                    throw new IllegalStateException("Not a Necromancy record: " + record);
                int cacheLevel = d.getCSOpcode(2645, -1), cacheXp = d.getCSOpcode(2697, -1);
                if (cacheLevel != level || Math.abs(cacheXp / 10.0D - xp) > 1.0e-9D)
                    throw new IllegalStateException("Necromancy component drifted from the cache: " + name
                            + " level " + cacheLevel + " xp " + cacheXp / 10.0D);
                List<Item> inks = new ArrayList<Item>();
                int source = 0;
                for (int slot = 0; slot < 10; slot++) {
                    int input = d.getCSOpcode(2655 + slot, 0), amount = d.getCSOpcode(2665 + slot, 0);
                    if (input == 0) continue;
                    if (!item(input) || amount < 1 || amount > 1000)
                        throw new IllegalStateException("Unpinned Necromancy component input: " + input);
                    inks.add(new Item(input, amount));
                    if (source == 0) source = input;
                }
                if (inks.isEmpty()) throw new IllegalStateException("Necromancy component has no cost: " + name);
                list.add(new Component(name, record, active, depleted, level, xp, durability, light,
                        light ? source : 0, effect, inks.toArray(new Item[0])));
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        components = Collections.unmodifiableList(list);
        return components;
    }

    /** The component with this name, or null. */
    public static Component component(String name) {
        for (Component component : components()) if (component.name.equalsIgnoreCase(name)) return component;
        return null;
    }
}
