package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;

/**
 * The Slayer skill's own cache pins and the wiki-sourced retail tables that the native layer reads.
 *
 * <p>All four tables ship as tab separated resources beside this class' pin file so the values stay
 * auditable: {@code slayer-categories-950.tsv} (cache enum 1563), {@code slayer-monsters-950.tsv}
 * (npc id to category, Slayer level and base XP), {@code slayer-assignments-950.tsv} (the retail
 * {@code Module:Slayer assignments/*} weights and amounts) and {@code slayer-masters-950.tsv}
 * plus {@code slayer-gear-950.tsv}. Nonassignable encounter gates live in
 * {@code slayer-level-requirements-950.tsv} and do not grant task credit or XP.
 * Every row is bounds-validated once at class initialisation;
 * an out-of-range row fails loudly rather than silently changing gameplay.
 */
public final class Native950SlayerAssets {
    private Native950SlayerAssets() { }

    /** Retail points cap; a task completed below it still pays out in full ([[Slayer points]]). */
    public static final int POINT_CAP = 64000;
    /** Retail block/prefer slot count (1 per 50 quest points to 400) - fixed until quest points exist. */
    public static final int BLOCK_SLOTS = 8;
    static final int MAX_AMOUNT = 10000;

    private static final Properties PINS = loadPins();
    private static final Map<Integer, String> CATEGORIES = loadCategories();
    private static final Map<Integer, Monster> MONSTERS = loadMonsters();
    /** Wiki level gates for nonassignable quest, encounter and guild targets. */
    private static final Map<Integer, Integer> LEVEL_REQUIREMENTS = loadLevelRequirements();
    private static final Map<Integer, Master> MASTERS = loadMasters();
    private static final Map<Integer, List<Assignment>> ASSIGNMENTS = loadAssignments();
    private static final Map<Integer, Gear> GEAR = loadGear();
    /** npccombat (round 6): task category -> further creature families that credit it. */
    private static final Map<Integer, Set<Integer>> CREDIT_ALIASES = loadCreditAliases();

    private static Object store;
    private static final Map<String, Boolean> VERIFIED = new HashMap<>();

    /** One assignable creature id: its cache category plus the wiki Slayer level and base XP. */
    public static final class Monster {
        public final int npcId, categoryId, slayerLevel, baseXpTimes10;
        public final String cacheName, xpSource;
        Monster(int npcId, String cacheName, int categoryId, int slayerLevel, int baseXpTimes10, String xpSource) {
            this.npcId = npcId; this.cacheName = cacheName; this.categoryId = categoryId;
            this.slayerLevel = slayerLevel; this.baseXpTimes10 = baseXpTimes10; this.xpSource = xpSource;
        }
        /** Wiki base XP handed to {@code Skills.addXp}; the account rate is applied inside Skills.
         * Kept fractional - the wiki values are tenths (Banshee 29.2, Crawling hand 7.6) and
         * truncating them would quietly under-pay every kill. */
        public double baseXp() { return baseXpTimes10 / 10.0; }
    }

    /** One row of a master's retail assignment table. */
    public static final class Assignment {
        public final int masterNpcId, categoryId, weight, minAmount, maxAmount, combatRequirement, slayerRequirement;
        public final boolean questGated;
        public final String categoryName;
        Assignment(int masterNpcId, int categoryId, String categoryName, int weight, int minAmount, int maxAmount,
                int combatRequirement, int slayerRequirement, boolean questGated) {
            this.masterNpcId = masterNpcId; this.categoryId = categoryId; this.categoryName = categoryName;
            this.weight = weight; this.minAmount = minAmount; this.maxAmount = maxAmount;
            this.combatRequirement = combatRequirement; this.slayerRequirement = slayerRequirement;
            this.questGated = questGated;
        }
    }

    /** One Slayer master: requirements, point rate and the retail map pin. */
    public static final class Master {
        public final int npcId, combatRequirement, slayerRequirement, pointsPerTask, spawnX, spawnY, spawnPlane;
        public final boolean addSpawn, enabled;
        public final String name, quest;
        Master(int npcId, String name, int combatRequirement, int slayerRequirement, int pointsPerTask,
                int spawnX, int spawnY, int spawnPlane, boolean addSpawn, boolean enabled, String quest) {
            this.npcId = npcId; this.name = name; this.combatRequirement = combatRequirement;
            this.slayerRequirement = slayerRequirement; this.pointsPerTask = pointsPerTask;
            this.spawnX = spawnX; this.spawnY = spawnY; this.spawnPlane = spawnPlane;
            this.addSpawn = addSpawn; this.enabled = enabled; this.quest = quest;
        }
        /** Turael and Spria never pay points or advance the streak ([[Slayer Masters]]). */
        public boolean novice() { return pointsPerTask == 0; }
        /** Base rate, x5 on every tenth task and x15 on every fiftieth ([[Slayer points]]). */
        public int points(int streak) {
            if (pointsPerTask <= 0 || streak < 5) return 0;
            return pointsPerTask * (streak % 50 == 0 ? 15 : streak % 10 == 0 ? 5 : 1);
        }
    }

    /** Protective and finishing equipment a category needs ([[Slayer equipment]]). */
    public static final class Gear {
        public final int categoryId;
        public final String categoryName, message;
        public final int[] protective, finishing;
        Gear(int categoryId, String categoryName, int[] protective, int[] finishing, String message) {
            this.categoryId = categoryId; this.categoryName = categoryName;
            this.protective = protective; this.finishing = finishing; this.message = message;
        }
    }

    // ------------------------------------------------------------------ lookups

    public static Monster monster(int npcId) { return MONSTERS.get(npcId); }
    public static Master master(int npcId) { return MASTERS.get(npcId); }
    public static Gear gear(int categoryId) { return GEAR.get(categoryId); }
    public static Map<Integer, Master> masters() { return MASTERS; }
    public static Map<Integer, Monster> monsters() { return MONSTERS; }
    public static Map<Integer, String> categories() { return CATEGORIES; }
    public static String categoryName(int categoryId) { return CATEGORIES.get(categoryId); }
    public static boolean isCategory(int categoryId) { return CATEGORIES.containsKey(categoryId); }
    public static List<Assignment> assignments(int masterNpcId) {
        List<Assignment> rows = ASSIGNMENTS.get(masterNpcId);
        return rows == null ? Collections.<Assignment>emptyList() : rows;
    }
    public static Assignment assignment(int masterNpcId, int categoryId) {
        for (Assignment row : assignments(masterNpcId)) if (row.categoryId == categoryId) return row;
        return null;
    }

    /**
     * npccombat (round 6): every creature family whose kills count toward a task of
     * {@code taskCategory} - the task's own category plus the families
     * {@code npccombat-slayer-credit-950.tsv} names for it (abyssal demons: the masters assign
     * category 180 while every abyssal demon carries family 42).
     */
    public static Set<Integer> creditingCategories(int taskCategory) {
        Set<Integer> result = new TreeSet<>();
        result.add(taskCategory);
        Set<Integer> extra = CREDIT_ALIASES.get(taskCategory);
        if (extra != null) result.addAll(extra);
        return Collections.unmodifiableSet(result);
    }
    /** True when a kill of a creature in {@code creatureCategory} counts toward a {@code taskCategory} task. */
    public static boolean credits(int taskCategory, int creatureCategory) {
        if (taskCategory == creatureCategory) return true;
        Set<Integer> extra = CREDIT_ALIASES.get(taskCategory);
        return extra != null && extra.contains(creatureCategory);
    }

    /** The creature's cache category, preferring the live definition's param 50 over the table. */
    public static int categoryOf(int npcId, NPCDefinitions definition) {
        Object param = definition == null || definition.clientScriptData == null ? null : definition.clientScriptData.get(50);
        if (param instanceof Integer && CATEGORIES.containsKey((Integer)param)) return (Integer)param;
        Monster row = MONSTERS.get(npcId);
        return row == null ? 0 : row.categoryId;
    }

    /** Wiki Slayer level requirement for an id; 0 when the creature is not level gated. */
    public static int slayerLevel(int npcId) {
        Monster row = MONSTERS.get(npcId);
        if (row != null) return row.slayerLevel;
        Integer level = LEVEL_REQUIREMENTS.get(npcId);
        return level == null ? 0 : level;
    }
    /** Wiki base Slayer XP for an id; 0 when the wiki documents none (see reports/slayer.md). */
    public static double baseXp(int npcId) {
        Monster row = MONSTERS.get(npcId);
        return row == null ? 0 : row.baseXp();
    }

    // --------------------------------------------------------------- pin checks

    static String binding(String key) { return PINS.getProperty(key); }

    public static synchronized boolean verified(String kind, int id) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly() || id < 1) return false;
        if (store != Cache.STORE) { store = Cache.STORE; VERIFIED.clear(); }
        String key = kind + "." + id;
        Boolean cached = VERIFIED.get(key);
        if (cached != null) return cached;
        boolean valid = false;
        String expected = binding(key);
        if (expected != null) try {
            int index = "item".equals(kind) ? 19 : "npc".equals(kind) ? 18 : "enum".equals(kind) ? 17 : -1;
            int shift = index == 18 ? 7 : 8;
            if (index > 0) {
                byte[] raw = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
                if (raw != null) {
                    StringBuilder hash = new StringBuilder();
                    for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
                    valid = expected.equals(hash.toString());
                }
            }
        } catch (Exception unavailable) { valid = false; }
        VERIFIED.put(key, valid);
        return valid;
    }

    /** Every pinned id re-hashed against the running cache; used by the preflight and the tests. */
    public static boolean verifyAll() {
        for (String kind : new String[] {"enum", "item", "npc"})
            for (int id : ids(kind)) if (!verified(kind, id)) return false;
        return true;
    }

    /** The first pinned id that no longer matches the running cache, or null. */
    public static String firstUnverified() {
        for (String kind : new String[] {"enum", "item", "npc"})
            for (int id : ids(kind)) if (!verified(kind, id)) return kind + "." + id;
        return null;
    }

    public static Set<Integer> ids(String prefix) {
        Set<Integer> ids = new TreeSet<>();
        for (String key : PINS.stringPropertyNames())
            if (key.startsWith(prefix + ".")) ids.add(Integer.parseInt(key.substring(prefix.length() + 1)));
        return Collections.unmodifiableSet(ids);
    }

    // ------------------------------------------------------------------ loading

    private static Properties loadPins() {
        Properties p = new Properties();
        try (InputStream in = Native950SlayerAssets.class.getResourceAsStream("/native950/slayer-assets-950.properties")) {
            if (in == null) throw new IllegalStateException("Missing950 Slayer asset pins");
            p.load(in);
            if (!"1".equals(p.getProperty("format")) || !"950".equals(p.getProperty("revision")))
                throw new IllegalStateException("Unexpected950 Slayer asset pin format");
            return p;
        } catch (IOException broken) { throw new IllegalStateException(broken); }
    }

    private static List<String[]> table(String name, int columns) {
        List<String[]> rows = new ArrayList<>();
        try (InputStream in = Native950SlayerAssets.class.getResourceAsStream("/native950/" + name)) {
            if (in == null) throw new IllegalStateException("Missing950 Slayer table " + name);
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] parts = line.split("\t", -1);
                if (parts.length != columns) throw new IllegalStateException("Malformed950 Slayer row in " + name + ": " + line);
                rows.add(parts);
            }
        } catch (IOException broken) { throw new IllegalStateException(broken); }
        if (rows.isEmpty()) throw new IllegalStateException("Empty950 Slayer table " + name);
        return rows;
    }

    private static Map<Integer, String> loadCategories() {
        Map<Integer, String> result = new LinkedHashMap<>();
        for (String[] row : table("slayer-categories-950.tsv", 2)) {
            int id = number(row[0], 1, 65535, "category id");
            if (row[1].isEmpty() || row[1].length() > 64) throw new IllegalStateException("Invalid950 Slayer category name " + row[1]);
            if (result.put(id, row[1]) != null) throw new IllegalStateException("Duplicate950 Slayer category " + id);
        }
        return Collections.unmodifiableMap(result);
    }

    private static Map<Integer, Monster> loadMonsters() {
        Map<Integer, Monster> result = new LinkedHashMap<>();
        for (String[] row : table("slayer-monsters-950.tsv", 6)) {
            int npcId = number(row[0], 1, 100000, "monster id");
            int category = number(row[2], 1, 65535, "monster category");
            int level = number(row[3], 1, 120, "monster Slayer level");
            int xp10 = number(row[4], 0, 1000000, "monster Slayer XP");
            if (!CATEGORIES.containsKey(category)) throw new IllegalStateException("Unknown950 Slayer category " + category);
            if (result.put(npcId, new Monster(npcId, row[1], category, level, xp10, row[5])) != null)
                throw new IllegalStateException("Duplicate950 Slayer monster " + npcId);
        }
        return Collections.unmodifiableMap(result);
    }

    private static Map<Integer, Integer> loadLevelRequirements() {
        Map<Integer, Integer> result = new LinkedHashMap<>();
        for (String[] row : table("slayer-level-requirements-950.tsv", 4)) {
            int npcId = number(row[0], 1, 100000, "level requirement NPC id");
            int level = number(row[2], 1, 120, "encounter Slayer level");
            if (row[1].isEmpty() || row[3].isEmpty())
                throw new IllegalStateException("Missing950 Slayer encounter identity/source " + npcId);
            if (MONSTERS.containsKey(npcId))
                throw new IllegalStateException("Duplicate950 Slayer monster/encounter level " + npcId);
            if (result.put(npcId, level) != null)
                throw new IllegalStateException("Duplicate950 Slayer encounter level " + npcId);
        }
        return Collections.unmodifiableMap(result);
    }

    private static Map<Integer, Master> loadMasters() {
        Map<Integer, Master> result = new LinkedHashMap<>();
        for (String[] row : table("slayer-masters-950.tsv", 11)) {
            int npcId = number(row[0], 1, 100000, "master id");
            Master master = new Master(npcId, row[1], number(row[2], 0, 200, "master combat"),
                    number(row[3], 0, 120, "master Slayer"), number(row[4], 0, 1000, "master points"),
                    number(row[5], 0, 20000, "master x"), number(row[6], 0, 20000, "master y"),
                    number(row[7], 0, 3, "master plane"), "1".equals(row[8]), "1".equals(row[9]), row[10]);
            if (result.put(npcId, master) != null) throw new IllegalStateException("Duplicate950 Slayer master " + npcId);
        }
        return Collections.unmodifiableMap(result);
    }

    private static Map<Integer, List<Assignment>> loadAssignments() {
        Map<Integer, List<Assignment>> result = new LinkedHashMap<>();
        for (String[] row : table("slayer-assignments-950.tsv", 9)) {
            int masterId = number(row[0], 1, 100000, "assignment master");
            int category = number(row[1], 1, 65535, "assignment category");
            int weight = number(row[3], 1, 10000, "assignment weight");
            int min = number(row[4], 1, MAX_AMOUNT, "assignment minimum");
            int max = number(row[5], 1, MAX_AMOUNT, "assignment maximum");
            if (max < min) throw new IllegalStateException("Inverted950 Slayer amount range for category " + category);
            if (!MASTERS.containsKey(masterId)) throw new IllegalStateException("Unknown950 Slayer master " + masterId);
            if (!CATEGORIES.containsKey(category)) throw new IllegalStateException("Unknown950 Slayer category " + category);
            List<Assignment> rows = result.get(masterId);
            if (rows == null) result.put(masterId, rows = new ArrayList<>());
            for (Assignment existing : rows)
                if (existing.categoryId == category) throw new IllegalStateException("Duplicate950 Slayer assignment " + masterId + "/" + category);
            rows.add(new Assignment(masterId, category, row[2], weight, min, max,
                    number(row[6], 0, 200, "assignment combat"), number(row[7], 0, 120, "assignment Slayer"),
                    "1".equals(row[8])));
        }
        Map<Integer, List<Assignment>> frozen = new LinkedHashMap<>();
        for (Map.Entry<Integer, List<Assignment>> entry : result.entrySet())
            frozen.put(entry.getKey(), Collections.unmodifiableList(entry.getValue()));
        return Collections.unmodifiableMap(frozen);
    }

    private static Map<Integer, Gear> loadGear() {
        Map<Integer, Gear> result = new LinkedHashMap<>();
        for (String[] row : table("slayer-gear-950.tsv", 5)) {
            int category = number(row[0], 1, 65535, "gear category");
            if (!CATEGORIES.containsKey(category)) throw new IllegalStateException("Unknown950 Slayer gear category " + category);
            int[] protective = itemList(row[2]), finishing = itemList(row[3]);
            if (protective.length == 0 && finishing.length == 0)
                throw new IllegalStateException("Empty950 Slayer gear row for category " + category);
            if (row[4].isEmpty() || row[4].length() > 160) throw new IllegalStateException("Invalid950 Slayer gear message");
            if (result.put(category, new Gear(category, row[1], protective, finishing, row[4])) != null)
                throw new IllegalStateException("Duplicate950 Slayer gear category " + category);
        }
        return Collections.unmodifiableMap(result);
    }

    private static Map<Integer, Set<Integer>> loadCreditAliases() {
        Map<Integer, Set<Integer>> result = new LinkedHashMap<>();
        for (String[] row : table("npccombat-slayer-credit-950.tsv", 3)) {
            int task = number(row[0], 1, 65535, "credited task category");
            int family = number(row[1], 1, 65535, "crediting creature category");
            if (!CATEGORIES.containsKey(task) || !CATEGORIES.containsKey(family) || task == family || row[2].isEmpty())
                throw new IllegalStateException("Invalid950 Slayer credit row " + task + "/" + family);
            Set<Integer> families = result.get(task);
            if (families == null) result.put(task, families = new TreeSet<>());
            if (!families.add(family)) throw new IllegalStateException("Duplicate950 Slayer credit row " + task + "/" + family);
        }
        Map<Integer, Set<Integer>> frozen = new LinkedHashMap<>();
        for (Map.Entry<Integer, Set<Integer>> entry : result.entrySet())
            frozen.put(entry.getKey(), Collections.unmodifiableSet(entry.getValue()));
        return Collections.unmodifiableMap(frozen);
    }

    private static int[] itemList(String csv) {
        if (csv.isEmpty() || "-".equals(csv)) return new int[0];
        String[] parts = csv.split(",");
        if (parts.length > 16) throw new IllegalStateException("Too many950 Slayer gear items");
        int[] ids = new int[parts.length];
        for (int i = 0; i < parts.length; i++) ids[i] = number(parts[i].trim(), 1, 200000, "gear item");
        return ids;
    }

    private static int number(String text, int low, int high, String what) {
        int value;
        try { value = Integer.parseInt(text.trim()); }
        catch (NumberFormatException bad) { throw new IllegalStateException("Non-numeric950 Slayer " + what + ": " + text); }
        if (value < low || value > high) throw new IllegalStateException("Out-of-range950 Slayer " + what + ": " + value);
        return value;
    }

    /** Every category that at least one enabled master can assign. */
    public static Set<Integer> assignableCategories() {
        Set<Integer> result = new TreeSet<>();
        for (Master master : MASTERS.values())
            if (master.enabled) for (Assignment row : assignments(master.npcId)) result.add(row.categoryId);
        return Collections.unmodifiableSet(result);
    }

    /** Master rows whose retail spawn tile should be appended to the world by the population hook. */
    public static List<Master> spawnableMasters() {
        List<Master> result = new ArrayList<>();
        for (Master master : MASTERS.values()) if (master.enabled && master.addSpawn) result.add(master);
        return Collections.unmodifiableList(result);
    }

    static String describe() {
        return CATEGORIES.size() + " categories, " + MONSTERS.size() + " monsters, " + MASTERS.size() + " masters, "
                + count(ASSIGNMENTS) + " assignment rows, " + GEAR.size() + " gear rows, "
                + (PINS.size() - 2) + " cache pins";
    }
    private static int count(Map<Integer, List<Assignment>> rows) {
        int total = 0;
        for (List<Assignment> list : rows.values()) total += list.size();
        return total;
    }
}
