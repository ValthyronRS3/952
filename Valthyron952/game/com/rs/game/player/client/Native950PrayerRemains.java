package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The 950 remains catalogue: every buryable bone and scatterable ash, its base Prayer experience
 * (cache item param 238 divided by ten) and what may be done with it. Rows come from
 * resources/native950/prayer-remains-950.tsv; each one is admitted only when the pinned definition
 * still decodes with the expected first inventory option.
 */
public final class Native950PrayerRemains {
    /** Ash spot animations, one per surface/dungeon ash tier, as used by the 910 AshScattering table. */
    private static final Map<Integer, Integer> ASH_GRAPHICS = new LinkedHashMap<>();
    static {
        ASH_GRAPHICS.put(20264, 56); ASH_GRAPHICS.put(20266, 47); ASH_GRAPHICS.put(20268, 40);
        ASH_GRAPHICS.put(33260, 40); ASH_GRAPHICS.put(34159, 40);
        ASH_GRAPHICS.put(22308, 56); ASH_GRAPHICS.put(22310, 47); ASH_GRAPHICS.put(22312, 40);
        ASH_GRAPHICS.put(32945, 40);
    }

    public static final class Row {
        public final int id, xp10, bonemeal;
        public final boolean ash, altar, ecto, powder, dungeon;
        public final String name;
        Row(String[] fields) {
            id = Integer.parseInt(fields[0]);
            ash = "ash".equals(fields[1]);
            xp10 = Integer.parseInt(fields[2]);
            bonemeal = Integer.parseInt(fields[3]);
            altar = "1".equals(fields[4]);
            ecto = "1".equals(fields[5]);
            powder = "1".equals(fields[6]);
            dungeon = "1".equals(fields[7]);
            name = fields[8];
            if (id < 1 || id > 65534 || xp10 < 1 || xp10 > 100000 || bonemeal < 0 || bonemeal > 65534
                    || (!ash && !"bone".equals(fields[1])) || (ecto && !ash && bonemeal == 0)
                    || (powder && ash) || name.isEmpty())
                throw new IllegalArgumentException("Invalid Prayer remains row " + id);
        }
        /** Wiki/cache base experience for one bury or scatter. The account rate stays inside Skills. */
        public double experience() { return xp10 / 10.0; }
        /** Offering the same remains at an ordinary altar is 150% of the base experience. */
        public double altarExperience(int percent) { return experience() * percent / 100.0; }
        /** Worshipping at the Ectofuntus is 400% of the base experience. */
        public double ectofuntusExperience() { return experience() * 4.0; }
        public String option() { return ash ? "Scatter" : "Bury"; }
        public int animation() { return ash ? 445 : 827; }
        public int graphic() { Integer value = ASH_GRAPHICS.get(id); return value == null ? -1 : value; }
    }

    private static final Map<Integer, Row> ROWS = new LinkedHashMap<>();
    private static final Map<Integer, Row> BY_BONEMEAL = new LinkedHashMap<>();
    static {
        for (String[] fields : Native950PrayerAssets.rows("prayer-remains-950.tsv")) {
            Row row = new Row(fields);
            if (ROWS.put(row.id, row) != null) throw new IllegalStateException("Duplicate Prayer remains row " + row.id);
            if (row.bonemeal != 0 && !BY_BONEMEAL.containsKey(row.bonemeal)) BY_BONEMEAL.put(row.bonemeal, row);
        }
    }

    private Native950PrayerRemains() { }

    public static List<Row> rows() { return Collections.unmodifiableList(new ArrayList<>(ROWS.values())); }
    /** The table row, without any cache check: used only for table-level assertions and tests. */
    public static Row table(int id) { return ROWS.get(id); }

    /** The row for an id whose pinned 950 definition still carries the expected Bury/Scatter option. */
    public static Row verified(int id) {
        Row row = ROWS.get(id);
        if (row == null || Cache.STORE == null || !Cache.isFlatReadOnly()) return null;
        ItemDefinitions definition = Native950PrayerAssets.item(id, row.option());
        if (definition == null) return null;
        if (row.ash && !Native950PlayerEffects.isVerifiedGraphic(row.graphic())) return null;
        if (!Native950PrayerAssets.pin("sequence", row.animation())) return null;
        // The cache stores the base experience for every row but Colossal bone; keep the table honest.
        Object stored = definition.clientScriptData == null ? null : definition.clientScriptData.get(238);
        if (stored instanceof Integer && (Integer) stored != row.xp10) return null;
        if (!(stored instanceof Integer) && id != 60333) return null;
        return row;
    }

    /**
     * The row an offering awards. With the read-only cache open this is the fully verified row, so
     * every live route still needs the pinned definition; the cache-less JUnit route (which supplies
     * the catalogue identity itself, and can never reach the public entry points because those load
     * the definition from the cache first) falls back to the table.
     */
    static Row offering(int id) {
        return Cache.STORE != null && Cache.isFlatReadOnly() ? verified(id) : ROWS.get(id);
    }

    /** The remains a pot of bonemeal was ground from, for the Ectofuntus worship experience. */
    public static Row fromBonemeal(int bonemealId) {
        Row row = BY_BONEMEAL.get(bonemealId);
        return row == null || !Native950PrayerAssets.pin("item", bonemealId) ? null : row;
    }

    /** Every pot of bonemeal the Ectofuntus table can produce, in table order. */
    public static List<Integer> bonemealIds() { return Collections.unmodifiableList(new ArrayList<>(BY_BONEMEAL.keySet())); }

    public static Native950ItemCatalog.Entry entry(int id) {
        Row row = verified(id);
        return row == null ? null : Native950PrayerAssets.entry(id, row.option());
    }

    /** Bonemeal pots and buckets of slime are ordinary carried items with no ported inventory option. */
    public static Native950ItemCatalog.Entry carriedEntry(int id) {
        if (BY_BONEMEAL.containsKey(id) || id == Native950Ectofuntus.SLIME || id == Native950Ectofuntus.ECTO_TOKEN)
            return Native950PrayerAssets.entry(id, null);
        return null;
    }

    static void verifyCacheBindings() {
        int verified = 0;
        for (Row row : ROWS.values()) if (Native950PrayerRemains.verified(row.id) != null) verified++;
        if (verified != ROWS.size()) throw new IllegalStateException("Changed 950 Prayer remains table: "
                + verified + " of " + ROWS.size() + " rows still decode");
    }
}
