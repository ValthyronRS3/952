package com.rs.game.player.client;

import com.rs.game.item.Item;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.IntUnaryOperator;

/**
 * The fourth-pass Thieving data tables: pickpocket targets, stalls, thievable chests and the
 * weighted loot tables they share. Everything is read from the skill's own TSV resources and every
 * id is checked against {@link Native950ThievingAssets} before it can be used, so a changed cache
 * silently drops the row instead of handing out the wrong item.
 */
public final class Native950ThievingTables {

    private static final Map<String, LootTable> LOOT = new LinkedHashMap<>();
    private static final Map<String, Target> TARGETS = new LinkedHashMap<>();
    private static final Map<Integer, Target> TARGET_BY_NPC = new TreeMap<>();
    private static final Map<String, Stall> STALL_KEYS = new LinkedHashMap<>();
    private static final Map<Integer, Stall> STALL_BY_OBJECT = new TreeMap<>();
    private static final Map<String, Chest> CHESTS = new LinkedHashMap<>();
    private static final Map<Integer, Chest> CHEST_BY_PARENT = new TreeMap<>();

    static {
        for (String[] r : Native950ThievingAssets.rows("thieving-loot-950.tsv")) {
            LootTable table = LOOT.get(r[0]);
            if (table == null) LOOT.put(r[0], table = new LootTable(r[0]));
            table.rows.add(new LootRow(Integer.parseInt(r[1]), Integer.parseInt(r[2]),
                    Integer.parseInt(r[3]), Integer.parseInt(r[4]), r.length > 5 ? r[5].trim() : ""));
        }
        for (String[] r : Native950ThievingAssets.rows("thieving-targets-950.tsv")) {
            Target t = new Target(r);
            TARGETS.put(t.key, t);
            for (int id : t.npcIds) TARGET_BY_NPC.put(id, t);
        }
        for (String[] r : Native950ThievingAssets.rows("thieving-stalls-950.tsv")) {
            Stall s = new Stall(r);
            // One row per object id; the key map keeps the first row of each wiki stall name.
            if (!STALL_KEYS.containsKey(s.key)) STALL_KEYS.put(s.key, s);
            STALL_BY_OBJECT.put(s.fullObjectId, s);
        }
        for (String[] r : Native950ThievingAssets.rows("thieving-chests-950.tsv")) {
            Chest c = new Chest(r);
            CHESTS.put(c.key, c);
            for (int id : c.parentObjectIds) CHEST_BY_PARENT.put(id, c);
        }
    }

    private Native950ThievingTables() {
    }

    private static int[] ints(String csv) {
        String[] parts = csv.split(",");
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) out[i] = Integer.parseInt(parts[i].trim());
        return out;
    }

    /**
     * One row of a weighted loot table. {@code weight == 0} means "always given", unless the row is an
     * independent roll ({@code t:num/den}, the wiki's pre-roll/tertiary rows) or is bundled with the
     * weighted row above it ({@code +}, e.g. a sealed clue and its paired coins).
     */
    public static final class LootRow {
        public final int itemId, min, max, weight, chanceNumerator, chanceDenominator;
        public final boolean withPrevious;
        LootRow(int itemId, int min, int max, int weight) { this(itemId, min, max, weight, ""); }
        LootRow(int itemId, int min, int max, int weight, String mode) {
            this.itemId = itemId; this.min = min; this.max = max;
            withPrevious = "+".equals(mode);
            if (mode.startsWith("t:")) {
                String[] f = mode.substring(2).split("/");
                chanceNumerator = Integer.parseInt(f[0]); chanceDenominator = Integer.parseInt(f[1]);
                if (chanceNumerator <= 0 || chanceDenominator < chanceNumerator) throw new IllegalArgumentException("Bad loot chance " + mode);
            } else {
                if (!mode.isEmpty() && !withPrevious) throw new IllegalArgumentException("Bad loot mode " + mode);
                chanceNumerator = chanceDenominator = 0;
            }
            this.weight = independent() || withPrevious ? 0 : weight;
        }
        public boolean independent() { return chanceDenominator > 0; }
        boolean always() { return weight == 0 && !independent() && !withPrevious; }
        boolean usable() { return Native950ThievingAssets.item(itemId); }
    }

    public static final class LootTable {
        public final String key;
        final List<LootRow> rows = new ArrayList<>();
        LootTable(String key) { this.key = key; }
        public List<LootRow> rows() { return Collections.unmodifiableList(rows); }
        /** Total weight of the rows the running cache still admits. */
        public int weight() {
            int total = 0;
            for (LootRow row : rows) if (row.weight > 0 && row.usable()) total += row.weight;
            return total;
        }
        /**
         * Every guaranteed row, one weighted draw (plus any rows bundled with the drawn one) and every
         * independent roll, using {@code rolls} for all randomisations.
         */
        public Item[] roll(IntUnaryOperator rolls) {
            List<Item> out = new ArrayList<>();
            for (LootRow row : rows) if (row.always() && row.itemId > 0 && row.usable()) out.add(amount(row, rolls));
            int total = weight();
            if (total > 0) {
                int pick = rolls.applyAsInt(total);
                for (int i = 0; i < rows.size(); i++) {
                    LootRow row = rows.get(i);
                    if (row.weight <= 0 || !row.usable()) continue;
                    pick -= row.weight;
                    if (pick < 0) {
                        if (row.itemId > 0) out.add(amount(row, rolls));
                        for (int j = i + 1; j < rows.size() && rows.get(j).withPrevious; j++)
                            if (rows.get(j).itemId > 0 && rows.get(j).usable()) out.add(amount(rows.get(j), rolls));
                        break;
                    }
                }
            }
            for (LootRow row : rows)
                if (row.independent() && row.itemId > 0 && row.usable() && rolls.applyAsInt(row.chanceDenominator) < row.chanceNumerator)
                    out.add(amount(row, rolls));
            return out.toArray(new Item[0]);
        }
        private static Item amount(LootRow row, IntUnaryOperator rolls) {
            int span = Math.max(1, row.max - row.min + 1);
            return new Item(row.itemId, row.min + (span == 1 ? 0 : rolls.applyAsInt(span)));
        }
    }

    /** A pickpocket target group: one wiki row, one or more 950 NPC ids. */
    public static final class Target {
        public final String key, lootTable;
        public final int level, stunTicks, stunBase, stunMax, stunPercentOfBaseLp, boostAttempts, maxTier;
        public final double baseXp, boostPercent;
        public final int[] npcIds;
        Target(String[] r) {
            key = r[0]; level = Integer.parseInt(r[1]); baseXp = Double.parseDouble(r[2]);
            stunTicks = Integer.parseInt(r[3]); stunBase = Integer.parseInt(r[4]); stunMax = Integer.parseInt(r[5]);
            stunPercentOfBaseLp = Integer.parseInt(r[6]); boostPercent = Double.parseDouble(r[7]);
            boostAttempts = Integer.parseInt(r[8]); maxTier = Integer.parseInt(r[9]); lootTable = r[10];
            npcIds = ints(r[11]);
        }
        public LootTable loot() { return LOOT.get(lootTable); }
        public int tier(int thieving, int agility) {
            return Native950ThievingChance.multiLootTier(thieving, agility, level, maxTier);
        }
        /**
         * Wiki "Thieving" #Stunning: "they will be stunned for 5 ticks and take a certain amount of
         * damage based on their base life points" - a flat life-point amount (a range for the H.A.M.
         * rows) plus a percentage of the caught player's own base life points.
         */
        public int stunDamage(int playerBaseLifePoints, IntUnaryOperator rolls) {
            int span = Math.max(1, stunMax - stunBase + 1);
            int flat = stunBase + (span == 1 ? 0 : rolls.applyAsInt(span));
            return flat + (stunPercentOfBaseLp <= 0 ? 0 : Math.max(0, playerBaseLifePoints) * stunPercentOfBaseLp / 100);
        }
    }

    /** A stall: one wiki row per (full, empty) 950 object pair. */
    public static final class Stall {
        public final String key, lootTable;
        public final int level, fullObjectId, emptyObjectId;
        public final double baseXp, respawnSeconds;
        Stall(String[] r) {
            key = r[0]; level = Integer.parseInt(r[1]); baseXp = Double.parseDouble(r[2]);
            respawnSeconds = Double.parseDouble(r[3]); fullObjectId = Integer.parseInt(r[4]);
            emptyObjectId = Integer.parseInt(r[5]); lootTable = r[6];
        }
        public LootTable loot() { return LOOT.get(lootTable); }
        public int respawnTicks() { return Native950ThievingChance.respawnTicks(respawnSeconds); }
    }

    /** A multi-step chest family: the transform parents plus the two rendered states. */
    public static final class Chest {
        public final String key, lootTable;
        public final int level, pickLockObjectId, searchObjectId;
        public final double totalXp, respawnSeconds;
        public final int[] parentObjectIds;
        Chest(String[] r) {
            key = r[0]; level = Integer.parseInt(r[1]); totalXp = Double.parseDouble(r[2]);
            respawnSeconds = Double.parseDouble(r[3]); pickLockObjectId = Integer.parseInt(r[4]);
            searchObjectId = Integer.parseInt(r[5]); lootTable = r[6]; parentObjectIds = ints(r[7]);
        }
        public LootTable loot() { return LOOT.get(lootTable); }
        public int respawnTicks() { return Native950ThievingChance.respawnTicks(respawnSeconds); }
        /** Wiki: steps 1-5 each award x/10 rounded down to 0.1 XP. */
        public double stepXp() { return Math.floor(totalXp / 10.0 * 10.0) / 10.0; }
        /** Wiki: step 6 awards the remainder of x. */
        public double finalStepXp() { return Math.max(0.0, totalXp - 5.0 * stepXp()); }
        /** Wiki: a failed attempt awards x/40 rounded down to 0.1 XP and keeps the progress. */
        public double failXp() { return Math.floor(totalXp / 40.0 * 10.0) / 10.0; }
    }

    public static Target target(int npcId) { return TARGET_BY_NPC.get(npcId); }
    public static Target targetByKey(String key) { return TARGETS.get(key); }
    public static Stall stall(int objectId) { return STALL_BY_OBJECT.get(objectId); }
    public static Stall stallByKey(String key) { return STALL_KEYS.get(key); }
    public static Chest chest(int parentObjectId) { return CHEST_BY_PARENT.get(parentObjectId); }
    public static Chest chestByKey(String key) { return CHESTS.get(key); }
    public static LootTable loot(String key) { return LOOT.get(key); }

    public static Set<Integer> npcIds() { return Collections.unmodifiableSet(TARGET_BY_NPC.keySet()); }
    public static Set<Integer> stallIds() { return Collections.unmodifiableSet(STALL_BY_OBJECT.keySet()); }
    public static Set<Integer> chestParentIds() { return Collections.unmodifiableSet(CHEST_BY_PARENT.keySet()); }
    public static java.util.Collection<Target> targets() { return Collections.unmodifiableCollection(TARGETS.values()); }
    /** One entry per bound stall object id (a wiki stall name can cover several 950 objects). */
    public static java.util.Collection<Stall> stalls() { return Collections.unmodifiableCollection(STALL_BY_OBJECT.values()); }
    public static java.util.Collection<Chest> chests() { return Collections.unmodifiableCollection(CHESTS.values()); }

    /** Every cache id the tables reference, for the pin generator and the startup verification. */
    public static Set<Integer> referencedItems() {
        Set<Integer> ids = new LinkedHashSet<>();
        for (LootTable t : LOOT.values()) for (LootRow r : t.rows) if (r.itemId > 0) ids.add(r.itemId);
        return Collections.unmodifiableSet(ids);
    }

    public static Set<Integer> referencedObjects() {
        Set<Integer> ids = new LinkedHashSet<>();
        for (Stall s : STALL_KEYS.values()) {
            ids.add(s.fullObjectId);
            if (s.emptyObjectId > 0) ids.add(s.emptyObjectId);
        }
        for (Chest c : CHESTS.values()) {
            ids.add(c.pickLockObjectId);
            ids.add(c.searchObjectId);
            for (int id : c.parentObjectIds) ids.add(id);
        }
        return Collections.unmodifiableSet(ids);
    }
}
