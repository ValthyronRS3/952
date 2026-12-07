package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntFunction;

/**
 * Round 6 stream vitals: the RS3 wiki's own per-item death rule.
 *
 * <p>RS3 wiki "Items Kept on Death", section Death behaviour: every item follows one of several
 * behaviours when a player dies with it - reclaimable; "Items that are always kept outside the
 * Wilderness" ("These items are free to reclaim, meaning they add no additional cost"); "Items that are
 * always kept" ("even when death happens inside the Wilderness. Like those always kept outside the
 * Wilderness, these items add nothing to the reclaim cost"); "Items that only exist in safe death
 * areas" ("These items are always kept"); items that are never kept; items that drop. The wiki
 * publishes the rule per item as the {@code kept_on_death} field of its {@code infobox_item} Bucket
 * (values {@code reclaimable}, {@code always}, {@code alwaysinclwild}, {@code safe}, {@code never},
 * {@code dropped}), and the page adds: "many stackable items, such as coins, are always kept,
 * including most basic items, such as low level armour, runes, seeds, food, and quest and
 * untradeable items".
 *
 * <p>The table is {@code resources/native950/kept-on-death-950.tsv}, derived by
 * {@code tools/vitals/derive_kept_on_death.py}: identity from the wiki infobox, every id name-verified
 * against the 950 cache dump, the file SHA-256 pinned in {@code vitals-950.properties}. A row is used
 * only when the LIVE cache still names that id the same way, so a later cache that reuses an id cannot
 * inherit a stale rule.
 *
 * <p><b>What the death policy does with it.</b> {@link #keptFree} is true for {@code alwaysinclwild}
 * and {@code safe} everywhere and for {@code always} outside the Wilderness. Such an item is never a
 * death candidate: it is not escrowed, not counted toward the three protected stacks and adds nothing
 * to the reclaim fee. {@code never} and {@code dropped} are NOT acted on: both destroy or drop an item,
 * and the escrow's standing rule is that it never destroys what it holds; they keep today's policy and
 * are listed as deferred in the report. <b>r6 deathrules</b> (user decision: death follows the wiki) acts on
 * every class through {@link Native950DeathRules#disposition}: never-kept items are destroyed, drop-on-death
 * items go to the ground, and a banknote follows the item it notes.
 */
public final class Native950KeptOnDeath {
    public static final String RESOURCE = "/native950/kept-on-death-950.tsv";
    public static final String PINS = "/native950/vitals-950.properties";
    public static final String PIN_KEY = "resource.kept-on-death-950.tsv";

    /** The wiki's kept_on_death values. */
    public enum Rule {
        RECLAIMABLE("reclaimable"), ALWAYS("always"), ALWAYS_INCL_WILD("alwaysinclwild"),
        NEVER("never"), SAFE("safe"), DROPPED("dropped");
        public final String wiki;
        Rule(String wiki) { this.wiki = wiki; }
        static Rule of(String value) {
            for (Rule rule : values()) if (rule.wiki.equals(value)) return rule;
            throw new IllegalArgumentException("Unknown kept_on_death value " + value);
        }
    }

    static final class Row {
        final int id; final Rule rule; final String name;
        Row(int id, Rule rule, String name) { this.id = id; this.rule = rule; this.name = name; }
    }

    private static volatile Map<Integer, Row> table;
    private static final Map<Integer, Boolean> liveNameMatches = new ConcurrentHashMap<>();
    private static volatile Object liveStore;

    private Native950KeptOnDeath() { }

    /** True when the wiki keeps this item for free on a death here, so it is never a death candidate. */
    public static boolean keptFree(int itemId, int baseId, boolean wilderness) {
        Rule rule = rule(itemId);
        if (rule == null && baseId != itemId) rule = rule(baseId);
        return keptFree(rule, wilderness);
    }

    /** The pure decision: always-kept outside the Wilderness, always-kept everywhere, safe-area items. */
    public static boolean keptFree(Rule rule, boolean wilderness) {
        if (rule == null) return false;
        switch (rule) {
            case ALWAYS_INCL_WILD: case SAFE: return true;
            case ALWAYS: return !wilderness;
            default: return false;
        }
    }

    /** The verified wiki rule for this id on the running cache, or null (absent, or renamed since). */
    public static Rule rule(int itemId) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return null;
        if (liveStore != Cache.STORE) { liveNameMatches.clear(); liveStore = Cache.STORE; }
        return rule(itemId, id -> {
            ItemDefinitions definition = Native950CacheItems.definition(id);
            return definition == null ? null : definition.getName();
        });
    }

    /** Package-visible for tests: the table's rule when {@code cacheName} still names the id the same. */
    static Rule rule(int itemId, IntFunction<String> cacheName) {
        Row row = table().get(itemId);
        if (row == null) return null;
        Boolean matches = liveNameMatches.get(itemId);
        if (matches == null) {
            String live;
            try { live = cacheName.apply(itemId); } catch (RuntimeException unavailable) { live = null; }
            matches = live != null && live.equals(row.name);
            if (!matches) System.out.println("[Valthyron952] kept-on-death row " + itemId + " (" + row.name
                    + ") no longer matches the cache name " + live + "; today's policy applies");
            liveNameMatches.put(itemId, matches);
        }
        return matches ? row.rule : null;
    }

    /** Test hook: forget cached name checks (a test supplies its own names). */
    static void resetLiveChecks() { liveNameMatches.clear(); liveStore = null; }

    /** Rows loaded from the pinned resource. */
    public static int size() { return table().size(); }

    static Map<Integer, Row> table() {
        Map<Integer, Row> loaded = table;
        if (loaded != null) return loaded;
        synchronized (Native950KeptOnDeath.class) {
            if (table == null) table = load();
            return table;
        }
    }

    private static Map<Integer, Row> load() {
        byte[] bytes = read(RESOURCE);
        String pinned = pins().getProperty(PIN_KEY);
        if (pinned == null || !pinned.equals(sha256(bytes)))
            throw new IllegalStateException("The kept-on-death table does not match its pin " + PIN_KEY);
        Map<Integer, Row> rows = new HashMap<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] cells = line.split("\t", -1);
                if (cells.length != 3) throw new IllegalStateException("Invalid kept-on-death row: " + line);
                int id = Integer.parseInt(cells[0]);
                if (id < 0 || id > Native950ItemCatalog.MAX_ITEM_ID || rows.containsKey(id))
                    throw new IllegalStateException("Invalid or duplicate kept-on-death id " + id);
                rows.put(id, new Row(id, Rule.of(cells[1]), cells[2]));
            }
        } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        return Collections.unmodifiableMap(rows);
    }

    static java.util.Properties pins() {
        java.util.Properties pins = new java.util.Properties();
        try (InputStream in = Native950KeptOnDeath.class.getResourceAsStream(PINS)) {
            if (in == null) throw new IllegalStateException("Missing " + PINS);
            pins.load(in);
        } catch (IOException failure) { throw new IllegalStateException(failure); }
        return pins;
    }

    static byte[] read(String resource) {
        try (InputStream in = Native950KeptOnDeath.class.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException("Missing " + resource);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[65536]; int n;
            while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
            return out.toByteArray();
        } catch (IOException failure) { throw new IllegalStateException(failure); }
    }

    static String sha256(byte[] raw) {
        try {
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
}
