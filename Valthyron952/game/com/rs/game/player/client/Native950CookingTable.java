package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * The fourth-pass Cooking data tables. Every row's level and base experience are read from the
 * 950 cache production record of the product (params 2645 and 2697); the skill-owned TSVs supply
 * only what the cache does not store: the burn-stop levels published by the RS wiki, the station
 * kind, the per-item tick cadence and any extra returned output.
 */
public final class Native950CookingTable {
    /** Which station kind a row may be cooked on. */
    public enum Station { ANY, RANGE, FIRE }

    /** The station the player is actually standing at. */
    public enum Kind { RANGE, FIRE, LUMBRIDGE }

    /** Lumbridge Castle's "Cook-o-Matic 25" range; the only range with its own burn-stop levels. */
    public static final int LUMBRIDGE_RANGE = 114;
    public static final int COOKING_GAUNTLETS = 775;
    /** Player-lit fires (bonfires) award a tenth more Cooking experience than any other station. */
    public static final double BONFIRE_BONUS = 0.10;
    /** Rows that never stop burning keep a small residual chance; see reports/cooking.md. */
    public static final int NEVER_STOP_VIRTUAL_LEVEL = 100;
    public static final double NEVER_STOP_FLOOR = 1.0;

    public static final class Row {
        public final int raw, product, burnt, level, ticks;
        /** The cache production record this row's level and experience come from; usually the product. */
        public final int record;
        public final double xp;
        public final int stopRange, stopGauntlets, stopFire, stopFireGauntlets, stopLumbridge;
        public final Station station;
        public final int[] extra;
        public final String note;
        /** RS wiki pass: experience on a fire when the wiki prices it differently (beltfish 165 vs 180). */
        public final double fireXp;
        /** Published skilling-success chart (0/0 = none); {@link #chartRangeOnly} limits it to ranges. */
        public final int low, high;
        public final boolean chartRangeOnly;
        /** noreduce: gauntlets/cape/Lumbridge do not apply; always: always burns; capefails: the cape does not help. */
        public final boolean noReduce, always, capeFails;
        /** The production record's secondary requirement (params 2641/2646), 0/0 when none. */
        public final int gateType, gateId;
        Row(int raw, int product, int burnt, int record, int level, double xp, Station station, int ticks,
            int stopRange, int stopGauntlets, int stopFire, int stopFireGauntlets, int stopLumbridge,
            int[] extra, String note) {
            this(raw, product, burnt, record, level, xp, xp, station, ticks, stopRange, stopGauntlets, stopFire,
                    stopFireGauntlets, stopLumbridge, extra, note, 0, 0, false, false, false, false, 0, 0);
        }
        Row(int raw, int product, int burnt, int record, int level, double xp, double fireXp, Station station, int ticks,
            int stopRange, int stopGauntlets, int stopFire, int stopFireGauntlets, int stopLumbridge,
            int[] extra, String note, int low, int high, boolean chartRangeOnly, boolean noReduce, boolean always,
            boolean capeFails, int gateType, int gateId) {
            this.raw = raw; this.product = product; this.burnt = burnt; this.record = record;
            this.level = level; this.xp = xp; this.fireXp = fireXp;
            this.station = station; this.ticks = ticks; this.stopRange = stopRange;
            this.stopGauntlets = stopGauntlets; this.stopFire = stopFire;
            this.stopFireGauntlets = stopFireGauntlets; this.stopLumbridge = stopLumbridge;
            this.extra = extra.clone(); this.note = note;
            this.low = low; this.high = high; this.chartRangeOnly = chartRangeOnly;
            this.noReduce = noReduce; this.always = always; this.capeFails = capeFails;
            this.gateType = gateType; this.gateId = gateId;
        }
        public boolean burns() { return burnt > 0; }
        public boolean charted() { return high > 0; }
        /** Base experience at this station kind (only beltfish differs on a fire). */
        public double xp(Kind kind) { return kind == Kind.FIRE ? fireXp : xp; }
        public int[] extra() { return extra.clone(); }
        public Item[] outputs(boolean burned) {
            List<Item> items = new ArrayList<Item>();
            items.add(new Item(burned ? burnt : product, 1));
            for (int id : extra) items.add(new Item(id, 1));
            return items.toArray(new Item[0]);
        }
        /** The published level at which this food stops burning at that station; 0 = it never does. */
        public int stop(Kind kind, boolean gauntlets) {
            if (kind == Kind.LUMBRIDGE) {
                int base = stopLumbridge > 0 ? stopLumbridge : stopRange;
                return gauntlets ? lower(base, stopGauntlets) : base;
            }
            if (kind == Kind.FIRE) return gauntlets ? stopFireGauntlets : stopFire;
            return gauntlets ? stopGauntlets : stopRange;
        }
        private static int lower(int a, int b) {
            if (a == 0) return b;
            if (b == 0) return a;
            return Math.min(a, b);
        }
    }

    public static final class Churn {
        public final int record, input, product, returns, level, ticks;
        public final double xp;
        public final String note;
        Churn(int record, int input, int product, int returns, int level, double xp, int ticks, String note) {
            this.record = record; this.input = input; this.product = product; this.returns = returns;
            this.level = level; this.xp = xp; this.ticks = ticks; this.note = note;
        }
        public Item[] outputs() {
            return returns > 0 ? new Item[]{new Item(product, 1), new Item(returns, 1)}
                               : new Item[]{new Item(product, 1)};
        }
    }

    private static Object store;
    private static List<Row> rows;
    private static List<Churn> churns;

    private Native950CookingTable() { }

    public static synchronized List<Row> rows() {
        load();
        return rows;
    }

    public static synchronized List<Churn> churns() {
        load();
        return churns;
    }

    private static void load() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) {
            rows = Collections.emptyList(); churns = Collections.emptyList(); return;
        }
        if (store == Cache.STORE && rows != null) return;
        List<Row> loaded = new ArrayList<Row>();
        for (String[] line : Native950CookingAssets.table("cooking-foods-950.tsv")) {
            Row row = row(line);
            if (row != null) loaded.add(row);
        }
        List<Churn> dairy = new ArrayList<Churn>();
        for (String[] line : Native950CookingAssets.table("cooking-churn-950.tsv")) {
            Churn churn = churn(line);
            if (churn != null) dairy.add(churn);
        }
        rows = Collections.unmodifiableList(loaded);
        churns = Collections.unmodifiableList(dairy);
        store = Cache.STORE;
    }

    private static Row row(String[] line) {
        int raw = Native950CookingAssets.number(line, 0);
        int product = Native950CookingAssets.number(line, 1);
        int burnt = Native950CookingAssets.number(line, 2);
        if (!Native950CookingAssets.item(raw) || !Native950CookingAssets.item(product)) return null;
        if (burnt > 0 && !Native950CookingAssets.item(burnt)) return null;
        if (!Native950CookingAssets.sequence(897)) return null;
        int via = Native950CookingAssets.number(line, 11);
        // via < 0 names the production record this row borrows (the row's own product has none).
        int recordId = via < 0 ? -via : product;
        if (!Native950CookingAssets.item(recordId)) return null;
        ItemDefinitions record = ItemDefinitions.getItemDefinitions(recordId);
        if (!record.loaded || record.getCSOpcode(2640, 0) != 16) return null;
        if (via == 0) { if (record.getCSOpcode(2655, 0) != raw) return null; }
        else if (via > 0) {
            if (!Native950CookingAssets.struct(via) || record.getCSOpcode(2675, 0) != via) return null;
            RS3GeneralRequirementMap map = RS3GeneralRequirementMap.getMap(via);
            boolean found = false;
            for (int n = 0; n < 10 && !found; n++) found = map.getIntValue(2655 + n) == raw;
            if (!found) return null;
        }
        int level = record.getCSOpcode(2645, 0);
        int xp10 = record.getCSOpcode(2697, -1);
        if (level < 1 || level > 120 || xp10 < 0 || record.getCSOpcode(2653, 1) != 1) return null;
        Station station = station(Native950CookingAssets.text(line, 3));
        int ticks = Native950CookingAssets.number(line, 4);
        if (station == null || ticks < 1 || ticks > 20) return null;
        int stopRange = Native950CookingAssets.number(line, 5);
        int stopGauntlets = stop(line, 6, stopRange);
        int stopFire = stop(line, 7, stopRange);
        int stopFireGauntlets = line.length > 8 && isDefault(line[8])
                ? Row.lower(stopFire, stopGauntlets) : Native950CookingAssets.number(line, 8);
        int stopLumbridge = Native950CookingAssets.number(line, 9);
        List<Integer> extra = new ArrayList<Integer>();
        String extraText = Native950CookingAssets.text(line, 10);
        if (!extraText.isEmpty() && !extraText.equals("-")) for (String part : extraText.split(";")) {
            int id = Integer.parseInt(part.trim());
            if (!Native950CookingAssets.item(id)) return null;
            extra.add(Integer.valueOf(id));
        }
        int[] extras = new int[extra.size()];
        for (int i = 0; i < extras.length; i++) extras[i] = extra.get(i).intValue();
        // RS wiki pass (26 Sep 2026): the current wiki wins over the cache record's experience.
        double xp = decimal(line, 12, xp10 / 10.0);
        double fireXp = decimal(line, 13, xp);
        if (xp < 0 || xp > 10000 || fireXp < 0 || fireXp > 10000) return null;
        int low = 0, high = 0;
        boolean rangeOnly = false;
        String chart = Native950CookingAssets.text(line, 14);
        if (!chart.isEmpty() && !chart.equals("-")) {
            String[] parts = chart.split("/");
            low = Integer.parseInt(parts[0].trim()); high = Integer.parseInt(parts[1].trim());
            rangeOnly = parts.length > 2 && "range".equalsIgnoreCase(parts[2].trim());
            if (low < 0 || high <= low || high > 2550) return null;
        }
        String flags = "," + Native950CookingAssets.text(line, 15).replace(" ", "").toLowerCase(Locale.ROOT) + ",";
        int gateType = record.getCSOpcode(2641, 0), gateId = gateType == 0 ? 0 : record.getCSOpcode(2646, 0);
        return new Row(raw, product, burnt, recordId, level, xp, fireXp, station, ticks,
                stopRange, stopGauntlets, stopFire, stopFireGauntlets, stopLumbridge, extras,
                Native950CookingAssets.text(line, 16), low, high, rangeOnly, flags.contains(",noreduce,"),
                flags.contains(",always,"), flags.contains(",capefails,"), gateType, gateId);
    }

    private static double decimal(String[] line, int column, double fallback) {
        if (column >= line.length || isDefault(line[column])) return fallback;
        return Double.parseDouble(line[column].trim());
    }

    private static Churn churn(String[] line) {
        int recordId = Native950CookingAssets.number(line, 0);
        int input = Native950CookingAssets.number(line, 1);
        int product = Native950CookingAssets.number(line, 2);
        int returns = Native950CookingAssets.number(line, 3);
        int ticks = Native950CookingAssets.number(line, 4);
        if (!Native950CookingAssets.item(recordId) || !Native950CookingAssets.item(input)
                || !Native950CookingAssets.item(product)) return null;
        if (returns > 0 && !Native950CookingAssets.item(returns)) return null;
        if (ticks < 1 || ticks > 20) return null;
        ItemDefinitions record = ItemDefinitions.getItemDefinitions(recordId);
        if (!record.loaded || record.getCSOpcode(2640, 0) != 16 || record.getCSOpcode(2655, 0) != input) return null;
        int level = record.getCSOpcode(2645, 0);
        int xp10 = record.getCSOpcode(2697, -1);
        if (level < 1 || level > 120 || xp10 < 0) return null;
        return new Churn(recordId, input, product, returns, level, xp10 / 10.0, ticks,
                Native950CookingAssets.text(line, 5));
    }

    private static boolean isDefault(String value) {
        String trimmed = value.trim();
        return trimmed.isEmpty() || trimmed.equals("-");
    }

    private static int stop(String[] line, int column, int fallback) {
        if (column >= line.length || isDefault(line[column])) return fallback;
        return Native950CookingAssets.number(line, column);
    }

    private static Station station(String value) {
        if ("any".equalsIgnoreCase(value)) return Station.ANY;
        if ("range".equalsIgnoreCase(value)) return Station.RANGE;
        if ("fire".equalsIgnoreCase(value)) return Station.FIRE;
        return null;
    }

    public static List<Row> forRaw(int rawId) {
        List<Row> found = new ArrayList<Row>();
        for (Row row : rows()) if (row.raw == rawId) found.add(row);
        return found;
    }

    public static Row forProduct(int productId) {
        for (Row row : rows()) if (row.product == productId) return row;
        return null;
    }

    public static Churn churnFor(int recordId) {
        for (Churn churn : churns()) if (churn.record == recordId) return churn;
        return null;
    }

    /** Classifies a live station object; fires, campfires, bonfires and sulphur pits burn hotter. */
    public static Kind kind(WorldObject object) {
        if (object == null) return Kind.FIRE;
        if (object.getId() == LUMBRIDGE_RANGE) return Kind.LUMBRIDGE;
        return isFire(object) ? Kind.FIRE : Kind.RANGE;
    }

    public static boolean isFire(WorldObject object) {
        if (object == null) return false;
        if (Native950Firemaking.isFireObject(object)) return true;
        ObjectDefinitions d = object.getDefinitions();
        String name = d.name == null ? "" : d.name.toLowerCase(Locale.ROOT);
        return name.contains("fire") || name.contains("campfire") || name.contains("sulphur")
                || name.contains("bonfire") || name.contains("pyre");
    }

    public static boolean gauntlets(Player player) {
        return player != null && player.getEquipment() != null
                && player.getEquipment().getGlovesId() == COOKING_GAUNTLETS;
    }

    /** A Cooking cape (any tier) prevents burning; see reports/cooking.md for the exact wiki wording. */
    public static boolean cape(Player player) {
        return Native950SkillcapePerks.cooking(player);
    }

    /**
     * Linear burn interpolation anchored on the wiki burn-stop level for this exact station.
     * Foods that never stop burning use a virtual stop level with a small residual floor.
     */
    public static double burnChance(Row row, int level, Kind kind, boolean gauntlets, boolean cape) {
        return burnChance(row, level, kind, gauntlets, cape, false);
    }

    /**
     * SKILLS15 cooking: {@code fortKitchen} is the tier-2 Fort Forinthry kitchen. Cooking ("Preventing burning"): "Cooking in a
     * tier 2 kitchen in Fort Forinthry reduces burn chance by 3%, by increasing the low and high values. This applies fairly
     * early so is subject to integer rounding, making it much less effective than expected." A charted food therefore rolls
     * with floor(low x 103 / 100) and floor(high x 103 / 100). APPROX (wiki silent): a food without a published chart keeps
     * the linear model and has its burn chance scaled by 0.97.
     */
    public static double burnChance(Row row, int level, Kind kind, boolean gauntlets, boolean cape, boolean fortKitchen) {
        if (row == null || !row.burns()) return 0;
        if (row.always) return 100;
        if (row.noReduce) { gauntlets = false; cape = false; fortKitchen = false; if (kind == Kind.LUMBRIDGE) kind = Kind.RANGE; }
        if (cape && !row.capeFails) return 0;
        // RS wiki pass: a published skilling-success chart replaces the linear model (the gauntlets affect
        // none of the charted foods). On the Lumbridge range the published cook-o-matic stop still applies,
        // whichever of the two burns less.
        if (row.charted() && (!row.chartRangeOnly || kind != Kind.FIRE)) {
            int low = fortKitchen ? fortKitchen(row.low) : row.low, high = fortKitchen ? fortKitchen(row.high) : row.high;
            double charted = 100 * (1 - successChance(low, high, level));
            if (kind == Kind.LUMBRIDGE && row.stopLumbridge > 0)
                charted = Math.min(charted, linear(row, level, row.stopLumbridge, 50));
            return clamp(charted);
        }
        return fortKitchen ? linearBurn(row, level, kind, gauntlets) * 0.97 : linearBurn(row, level, kind, gauntlets);
    }

    /** The kitchen's integer-rounded 3% increase of a chart value. */
    static int fortKitchen(int value) { return value * 103 / 100; }

    private static double linearBurn(Row row, int level, Kind kind, boolean gauntlets) {
        int stop = row.stop(kind, gauntlets);
        double base = kind == Kind.FIRE ? 55 : 50;
        if (stop > 0) {
            if (level >= stop) return 0;
            if (stop <= row.level) return 0;
            return clamp(base - base * (level - row.level) / (double) (stop - row.level));
        }
        int virtual = Math.max(NEVER_STOP_VIRTUAL_LEVEL, row.level + 1);
        return Math.max(NEVER_STOP_FLOOR, clamp(base - base * (level - row.level) / (double) (virtual - row.level)));
    }

    private static double linear(Row row, int level, int stop, double base) {
        if (level >= stop || stop <= row.level) return 0;
        return clamp(base - base * (level - row.level) / (double) (stop - row.level));
    }

    /**
     * The wiki skilling success function ("Skilling success chance"): interpolate(level) =
     * low + floor((high - low) * (level - 1) / 98), success = interpolate / 255.0001. An interpolated value of
     * 255 or more is treated as certain: that is exactly where the published no-burn levels sit (nettle tea
     * 78/412 reaches 255 at its infobox stop level 53, 251 at 52), the remaining 1 in 2,550,001 is not modelled.
     */
    public static double successChance(int low, int high, int level) {
        int value = low + (int) Math.floor((high - low) * (level - 1) / 98.0);
        if (value >= 255) return 1;
        return Math.max(0, Math.min(1, value / 255.0001));
    }

    private static double clamp(double value) { return Math.max(0, Math.min(100, value)); }
}
