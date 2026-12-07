package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * Fourth-pass Mining tables (revision 950). Every rock, pickaxe, gem table, ore box and geode row is loaded from the
 * TSV files under {@code resources/native950/mining-*-950.tsv}; every cache identity they name is SHA-256 pinned in
 * {@code mining-fourthpass-950.properties} and verified against the selected read-only cache before use.
 *
 * <p>Wiki sources are quoted in the header of each TSV; the loader itself performs no gameplay decisions beyond the
 * lookups needed by {@link Native950Mining}, so it stays unit-testable without a cache.</p>
 */
public final class Native950MiningData {

    /** A threshold that the player can never reach ("{{NA}}" in the wiki tables). */
    public static final int NEVER = Integer.MAX_VALUE;

    private static final Properties PINS = pins();
    private static final List<Rock> ROCKS = readRocks();
    private static final Map<String, Rock> ROCKS_BY_NAME = indexRockNames();
    private static final Map<String, Rock> ROCKS_BY_KEY = indexRockKeys();
    private static final Map<String, List<Drop>> GEMS = readGems();
    private static final List<Pickaxe> PICKAXES = readPickaxes();
    private static final Map<Integer, Pickaxe> PICKAXES_BY_ITEM = indexPickaxes();
    private static final List<OreBoxTier> BOXES = readBoxes();
    private static final List<OreBoxItem> BOX_ITEMS = readBoxItems();
    private static final Map<Integer, OreBoxItem> BOX_ITEMS_BY_ID = indexBoxItems();
    private static final Map<Integer, List<Drop>> GEODES = readGeodes();
    private static final java.util.Set<Integer> OUTPUTS = outputs();

    private static Object verifiedStore;
    private static final Map<String, Boolean> VERIFIED = new HashMap<String, Boolean>();

    private Native950MiningData() { }

    // ------------------------------------------------------------------ rows

    /** One rock family: the wiki's core/miscellaneous rock statistics plus its levelling thresholds. */
    public static final class Rock {
        public final String key;
        public final String[] cacheNames;
        public final int level;
        public final int durability;
        public final int hardness;
        public final double xpMultiplier;
        public final boolean core;
        /** Item id for a fixed output, -1 when {@link #gemKey} or {@link #essence} decides the output. */
        public final int outputItem;
        public final String gemKey;
        public final boolean essence;
        /** SKILLS15 mining: "NONE" output (Lava Flow Mine crust: the progress bar summons the Liquid Gold Nymph). */
        public final boolean noOutput;
        public final int quantity;
        public final int crit5, crit10, rockertunity5, rockertunity6, double5, double10;
        public final int geode5, geode10, geode15;
        /** 'S' sedimentary, 'I' igneous, '-' no geodes. */
        public final char geodeType;
        public final boolean staminaDrain;
        public final boolean rockertunity;

        Rock(String[] c) {
            key = c[0];
            cacheNames = c[1].toLowerCase(Locale.ROOT).split("\\|");
            level = Integer.parseInt(c[2]);
            durability = Integer.parseInt(c[3]);
            hardness = Integer.parseInt(c[4]);
            xpMultiplier = Double.parseDouble(c[5]);
            core = "Y".equalsIgnoreCase(c[6]);
            noOutput = "NONE".equals(c[7]);
            if (c[7].startsWith("GEMS:")) { outputItem = -1; gemKey = c[7].substring(5); essence = false; }
            else if ("ESSENCE".equals(c[7])) { outputItem = -1; gemKey = null; essence = true; }
            else if (noOutput) { outputItem = -1; gemKey = null; essence = false; }
            else { outputItem = Integer.parseInt(c[7]); gemKey = null; essence = false; }
            quantity = Integer.parseInt(c[8]);
            crit5 = threshold(c[9]); crit10 = threshold(c[10]);
            rockertunity5 = threshold(c[11]); rockertunity6 = threshold(c[12]);
            double5 = threshold(c[13]); double10 = threshold(c[14]);
            geode5 = threshold(c[15]); geode10 = threshold(c[16]); geode15 = threshold(c[17]);
            geodeType = c[18].charAt(0);
            staminaDrain = "Y".equalsIgnoreCase(c[19]);
            rockertunity = "Y".equalsIgnoreCase(c[20]);
            if (level < 1 || durability < 1 || hardness < 0 || xpMultiplier <= 0 || quantity < 1)
                throw new IllegalStateException("Invalid mining rock row " + key);
        }

        /** RS3 Mining#Critical swing chance: base 10/15/20 % plus the rock's (non-stacking) +5 or +10 %. */
        public double criticalChance(int miningLevel) {
            double base = miningLevel >= 85 ? 0.20 : miningLevel >= 59 ? 0.15 : 0.10;
            double rock = miningLevel >= crit10 ? 0.10 : miningLevel >= crit5 ? 0.05 : 0.0;
            return base + rock;
        }

        /** RS3 Mining#Double ore chance, in percent. */
        public int doubleOrePercent(int miningLevel) {
            return miningLevel >= double10 ? 10 : miningLevel >= double5 ? 5 : 0;
        }

        /** RS3 Mining#Rockertunity multiplier: x4 base, x5/x6 at the rock's thresholds. */
        public int rockertunityMultiplier(int miningLevel) {
            return miningLevel >= rockertunity6 ? 6 : miningLevel >= rockertunity5 ? 5 : 4;
        }

        /** Template:Geode Chance, in percent; 0 when this rock drops no geodes. */
        public int geodePercent(int miningLevel) {
            if (geodeType == '-') return 0;
            return miningLevel >= geode15 ? 15 : miningLevel >= geode10 ? 10 : miningLevel >= geode5 ? 5 : 0;
        }

        public int geodeItem() { return geodeType == 'I' ? 44817 : geodeType == 'S' ? 44816 : -1; }
    }

    /** A weighted, level-gated output row (gem rocks, sandstone/granite weights, geode contents). */
    public static final class Drop {
        public final String key;
        public final int itemId;
        public final int weight;
        public final int unlockLevel;
        public final int minAmount, maxAmount;

        Drop(String key, int itemId, int weight, int unlockLevel, int minAmount, int maxAmount) {
            this.key = key; this.itemId = itemId; this.weight = weight; this.unlockLevel = unlockLevel;
            this.minAmount = minAmount; this.maxAmount = maxAmount;
            if (weight < 1 || minAmount < 1 || maxAmount < minAmount) throw new IllegalStateException("Invalid drop row " + itemId);
        }
    }

    /** Module:MiningPicks/Data row plus the 950 swing sequence that names the tool. */
    public static final class Pickaxe {
        public final int itemId;
        public final String name;
        public final int level, minDamage, maxDamage, penetration, sequenceId, familyBase;
        public final boolean toolbelt;

        Pickaxe(String[] c) {
            itemId = Integer.parseInt(c[0]); name = c[1]; level = Integer.parseInt(c[2]);
            minDamage = Integer.parseInt(c[3]); maxDamage = Integer.parseInt(c[4]);
            penetration = Integer.parseInt(c[5]); sequenceId = Integer.parseInt(c[6]);
            familyBase = Integer.parseInt(c[7]); toolbelt = "Y".equalsIgnoreCase(c[8]);
            if (level < 1 || minDamage < 1 || maxDamage < minDamage || penetration < 0)
                throw new IllegalStateException("Invalid pickaxe row " + itemId);
        }
    }

    /** Ore boxes wiki page: which tier of ore a box holds and the Smithing level that makes it. */
    public static final class OreBoxTier {
        public final int itemId;
        public final String name;
        public final int smithingLevel, tier, previousBox;

        OreBoxTier(String[] c) {
            itemId = Integer.parseInt(c[0]); name = c[1]; smithingLevel = Integer.parseInt(c[2]);
            tier = Integer.parseInt(c[3]); previousBox = "-".equals(c[4]) ? -1 : Integer.parseInt(c[4]);
        }
    }

    /** One ore or stone spirit an ore box can hold. */
    public static final class OreBoxItem {
        public final int itemId;
        public final boolean spirit;
        public final int tier, capacityLevel;
        public final boolean fixedCapacity;
        /** Stone spirit consumed when this ore is mined; -1 for spirits themselves. */
        public final int spiritItem;

        OreBoxItem(String[] c) {
            itemId = Integer.parseInt(c[0]); spirit = "SPIRIT".equalsIgnoreCase(c[1]);
            tier = Integer.parseInt(c[2]); capacityLevel = Integer.parseInt(c[3]);
            fixedCapacity = "Y".equalsIgnoreCase(c[4]);
            spiritItem = "-".equals(c[5]) ? -1 : Integer.parseInt(c[5]);
        }

        /** Ore boxes hold 100 of each item, 120 once the item's Mining level is reached (silver/gold/platinum stay at 100). */
        public int capacity(int miningLevel) {
            if(spirit)return Integer.MAX_VALUE; // Stone spirits have stack capacity, independent of ore limits.
            return fixedCapacity || miningLevel < capacityLevel ? 100 : 120;
        }
    }

    // --------------------------------------------------------------- lookups

    public static List<Rock> rocks() { return ROCKS; }

    public static Rock rock(String cacheName) {
        return cacheName == null ? null : ROCKS_BY_NAME.get(cacheName.toLowerCase(Locale.ROOT));
    }

    public static Rock rockByKey(String key) { return key == null ? null : ROCKS_BY_KEY.get(key); }

    public static List<Drop> gems(String key) {
        List<Drop> rows = key == null ? null : GEMS.get(key);
        return rows == null ? Collections.<Drop>emptyList() : rows;
    }

    public static List<Pickaxe> pickaxes() { return PICKAXES; }

    public static Pickaxe pickaxe(int itemId) { return PICKAXES_BY_ITEM.get(itemId); }

    public static List<OreBoxTier> boxes() { return BOXES; }

    public static OreBoxTier box(int itemId) {
        for (OreBoxTier box : BOXES) if (box.itemId == itemId) return box;
        return null;
    }

    public static List<OreBoxItem> boxItems() { return BOX_ITEMS; }

    public static OreBoxItem boxItem(int itemId) { return BOX_ITEMS_BY_ID.get(itemId); }

    public static List<Drop> geodeRows(int geodeItem) {
        List<Drop> rows = GEODES.get(geodeItem);
        return rows == null ? Collections.<Drop>emptyList() : rows;
    }

    public static boolean isGeode(int itemId) { return GEODES.containsKey(itemId); }

    /** Every item a Mining action, ore box or geode can put into a backpack. */
    public static boolean isOutput(int itemId) { return OUTPUTS.contains(itemId); }

    /**
     * Weighted pick honouring the wiki's level unlocks: rows the player cannot reach are dropped and the remaining
     * weights are renormalised ("the chance is higher if the mining level isn't high enough for all of the gems").
     */
    public static Drop roll(List<Drop> rows, int level, java.util.Random random) {
        int total = 0;
        for (Drop row : rows) if (level >= row.unlockLevel) total += row.weight;
        if (total <= 0) return null;
        int pick = random.nextInt(total);
        for (Drop row : rows) {
            if (level < row.unlockLevel) continue;
            pick -= row.weight;
            if (pick < 0) return row;
        }
        return null;
    }

    // ------------------------------------------------------------ cache pins

    /** SHA-256 pin check for one cache identity; false when the pin is absent or the bytes changed. */
    public static synchronized boolean verify(String kind, int id, int index, int shift) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        if (verifiedStore != Cache.STORE) { verifiedStore = Cache.STORE; VERIFIED.clear(); }
        String key = kind + "." + id;
        Boolean cached = VERIFIED.get(key);
        if (cached != null) return cached;
        boolean valid = false;
        String expected = PINS.getProperty(key);
        if (expected != null) {
            try {
                byte[] bytes = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
                if (bytes != null) valid = expected.equals(hex(MessageDigest.getInstance("SHA-256").digest(bytes)));
            } catch (Exception invalid) {
                valid = false;
            }
        }
        VERIFIED.put(key, valid);
        return valid;
    }

    public static boolean verifiedItem(int id) { return verify("item", id, 19, 8); }
    public static boolean verifiedObject(int id) { return verify("object", id, 16, 8); }
    public static boolean verifiedSequence(int id) { return verify("sequence", id, 20, 7); }

    /**
     * Startup check: every pinned identity still hashes to its recorded value and still carries the name/shape the
     * tables assume. Throws with the offending id so a cache swap cannot silently change Mining behaviour.
     */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("Fourth-pass Mining tables require the current 950 cache");
        for (String key : PINS.stringPropertyNames()) {
            int split = key.indexOf('.');
            String kind = key.substring(0, split);
            int id = Integer.parseInt(key.substring(split + 1));
            boolean ok = "item".equals(kind) ? verifiedItem(id)
                    : "object".equals(kind) ? verifiedObject(id)
                    : "sequence".equals(kind) && verifiedSequence(id);
            if (!ok) throw new IllegalStateException("Changed 950 mining binding " + key);
        }
        for (Pickaxe pickaxe : PICKAXES) {
            if (!verifiedItem(pickaxe.itemId) || !verifiedSequence(pickaxe.sequenceId))
                throw new IllegalStateException("Unpinned mining pickaxe " + pickaxe.itemId);
            ItemDefinitions item = ItemDefinitions.getItemDefinitions(pickaxe.itemId);
            if (!pickaxe.name.equals(item.getName()))
                throw new IllegalStateException("Renamed mining pickaxe " + pickaxe.itemId + " -> " + item.getName());
            AnimationDefinitions sequence = AnimationDefinitions.getAnimationDefinitions(pickaxe.sequenceId);
            Pickaxe held = pickaxe(sequence.leftHandItem);
            if (held == null || held.familyBase != pickaxe.familyBase)
                throw new IllegalStateException("Mining sequence " + pickaxe.sequenceId + " does not hold the "
                        + pickaxe.name + " family");
        }
        for (Rock rock : ROCKS) {
            int placed = 0;
            for (String name : rock.cacheNames) placed += objectsNamed(name);
            if (placed == 0) throw new IllegalStateException("No pinned 950 object for mining rock " + rock.key);
        }
        for (OreBoxItem item : BOX_ITEMS)
            if (!verifiedItem(item.itemId)) throw new IllegalStateException("Unpinned ore box item " + item.itemId);
        for (int geode : GEODES.keySet())
            if (!verifiedItem(geode)) throw new IllegalStateException("Unpinned geode " + geode);
    }

    /** Number of pinned object definitions carrying this rock name; used by the binding check above. */
    private static int objectsNamed(String name) {
        int found = 0;
        for (String key : PINS.stringPropertyNames()) {
            if (!key.startsWith("object.")) continue;
            int id = Integer.parseInt(key.substring(7));
            if (!verifiedObject(id)) continue;
            ObjectDefinitions definitions = ObjectDefinitions.getObjectDefinitions(id);
            if (definitions != null && definitions.name != null
                    && definitions.name.toLowerCase(Locale.ROOT).equals(name)) found++;
        }
        return found;
    }

    // ----------------------------------------------------------- table input

    private static int threshold(String value) {
        return "-".equals(value) ? NEVER : Integer.parseInt(value);
    }

    private static String hex(byte[] digest) {
        StringBuilder out = new StringBuilder();
        for (byte b : digest) out.append(String.format("%02x", b & 255));
        return out.toString();
    }

    private static List<String[]> table(String resource, int columns) {
        List<String[]> rows = new ArrayList<String[]>();
        try (InputStream in = Native950MiningData.class.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException("Missing mining table " + resource);
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] cells = line.split("\t", -1);
                if (cells.length != columns)
                    throw new IllegalStateException(resource + " row has " + cells.length + " of " + columns + " columns: " + line);
                rows.add(cells);
            }
        } catch (IOException unreadable) {
            throw new ExceptionInInitializerError(unreadable);
        }
        return rows;
    }

    private static Properties properties(String resource) {
        Properties result = new Properties();
        try (InputStream in = Native950MiningData.class.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException("Missing mining pins " + resource);
            result.load(in);
            return result;
        } catch (IOException unreadable) {
            throw new ExceptionInInitializerError(unreadable);
        }
    }

    private static List<Rock> readRocks() {
        List<Rock> rows = new ArrayList<Rock>();
        for (String[] cells : table("/native950/mining-rocks-950.tsv", 21)) rows.add(new Rock(cells));
        for (String[] cells : table("/native950/mining-skills15-rocks-950.tsv", 21)) rows.add(new Rock(cells)); // SKILLS15 mining
        return Collections.unmodifiableList(rows);
    }

    /** Fourth-pass pins plus the SKILLS15 additions (new rocks, Lava Flow Mine, secondary drops). */
    private static Properties pins() {
        Properties all = properties("/native950/mining-fourthpass-950.properties");
        Properties extra = properties("/native950/mining-skills15-950.properties");
        for (String key : extra.stringPropertyNames()) {
            String old = all.getProperty(key);
            if (old != null && !old.equals(extra.getProperty(key))) throw new IllegalStateException("Conflicting mining pin " + key);
            all.setProperty(key, extra.getProperty(key));
        }
        return all;
    }

    private static Map<String, Rock> indexRockNames() {
        Map<String, Rock> map = new LinkedHashMap<String, Rock>();
        for (Rock rock : ROCKS)
            for (String name : rock.cacheNames)
                if (map.put(name, rock) != null) throw new IllegalStateException("Duplicate mining rock name " + name);
        return Collections.unmodifiableMap(map);
    }

    private static Map<String, Rock> indexRockKeys() {
        Map<String, Rock> map = new LinkedHashMap<String, Rock>();
        for (Rock rock : ROCKS)
            if (map.put(rock.key, rock) != null) throw new IllegalStateException("Duplicate mining rock key " + rock.key);
        return Collections.unmodifiableMap(map);
    }

    private static Map<String, List<Drop>> readGems() {
        Map<String, List<Drop>> map = new LinkedHashMap<String, List<Drop>>();
        for (String[] cells : table("/native950/mining-gems-950.tsv", 4)) {
            Drop drop = new Drop(cells[0], Integer.parseInt(cells[1]), Integer.parseInt(cells[2]), Integer.parseInt(cells[3]), 1, 1);
            List<Drop> rows = map.get(drop.key);
            if (rows == null) map.put(drop.key, rows = new ArrayList<Drop>());
            rows.add(drop);
        }
        for (Map.Entry<String, List<Drop>> entry : map.entrySet())
            entry.setValue(Collections.unmodifiableList(entry.getValue()));
        return Collections.unmodifiableMap(map);
    }

    private static List<Pickaxe> readPickaxes() {
        List<Pickaxe> rows = new ArrayList<Pickaxe>();
        for (String[] cells : table("/native950/mining-pickaxes-950.tsv", 9)) rows.add(new Pickaxe(cells));
        // Best first: the strongest usable pickaxe wins inside each of the equipped/tool belt/backpack groups.
        Collections.sort(rows, new java.util.Comparator<Pickaxe>() {
            @Override public int compare(Pickaxe a, Pickaxe b) {
                if (a.maxDamage != b.maxDamage) return b.maxDamage - a.maxDamage;
                if (a.penetration != b.penetration) return b.penetration - a.penetration;
                if (a.minDamage != b.minDamage) return b.minDamage - a.minDamage;
                return a.itemId - b.itemId;
            }
        });
        return Collections.unmodifiableList(rows);
    }

    private static Map<Integer, Pickaxe> indexPickaxes() {
        Map<Integer, Pickaxe> map = new LinkedHashMap<Integer, Pickaxe>();
        for (Pickaxe pickaxe : PICKAXES)
            if (map.put(pickaxe.itemId, pickaxe) != null)
                throw new IllegalStateException("Duplicate pickaxe row " + pickaxe.itemId);
        return Collections.unmodifiableMap(map);
    }

    private static List<OreBoxTier> readBoxes() {
        List<OreBoxTier> rows = new ArrayList<OreBoxTier>();
        for (String[] cells : table("/native950/mining-oreboxes-950.tsv", 5)) rows.add(new OreBoxTier(cells));
        return Collections.unmodifiableList(rows);
    }

    private static List<OreBoxItem> readBoxItems() {
        List<OreBoxItem> rows = new ArrayList<OreBoxItem>();
        for (String[] cells : table("/native950/mining-orebox-items-950.tsv", 6)) rows.add(new OreBoxItem(cells));
        return Collections.unmodifiableList(rows);
    }

    private static Map<Integer, OreBoxItem> indexBoxItems() {
        Map<Integer, OreBoxItem> map = new LinkedHashMap<Integer, OreBoxItem>();
        for (OreBoxItem item : BOX_ITEMS)
            if (map.put(item.itemId, item) != null) throw new IllegalStateException("Duplicate ore box item " + item.itemId);
        return Collections.unmodifiableMap(map);
    }

    private static Map<Integer, List<Drop>> readGeodes() {
        Map<Integer, List<Drop>> map = new LinkedHashMap<Integer, List<Drop>>();
        for (String[] cells : table("/native950/mining-geodes-950.tsv", 5)) {
            int geode = Integer.parseInt(cells[0]);
            Drop drop = new Drop(Integer.toString(geode), Integer.parseInt(cells[1]), Integer.parseInt(cells[4]), 1,
                    Integer.parseInt(cells[2]), Integer.parseInt(cells[3]));
            List<Drop> rows = map.get(geode);
            if (rows == null) map.put(geode, rows = new ArrayList<Drop>());
            rows.add(drop);
        }
        for (Map.Entry<Integer, List<Drop>> entry : map.entrySet())
            entry.setValue(Collections.unmodifiableList(entry.getValue()));
        return Collections.unmodifiableMap(map);
    }

    private static java.util.Set<Integer> outputs() {
        java.util.Set<Integer> ids = new java.util.LinkedHashSet<Integer>();
        for (Rock rock : ROCKS) {
            if (rock.outputItem != -1) ids.add(rock.outputItem);
            if (rock.essence) ids.addAll(Arrays.asList(1436, 7936));
            if (rock.gemKey != null) for (Drop drop : gems(rock.gemKey)) ids.add(drop.itemId);
            if (rock.geodeItem() != -1) { ids.add(rock.geodeItem()); ids.add(44818); }
        }
        for (OreBoxItem item : BOX_ITEMS) ids.add(item.itemId);
        ids.add(52319); // SKILLS15 mining: enriched calcified fungus (the enriched moulding guard row is built by id, not listed)
        for (OreBoxTier box : BOXES) ids.add(box.itemId);
        for (Map.Entry<Integer, List<Drop>> entry : GEODES.entrySet()) {
            ids.add(entry.getKey());
            for (Drop drop : entry.getValue()) ids.add(drop.itemId);
        }
        return Collections.unmodifiableSet(ids);
    }
}
