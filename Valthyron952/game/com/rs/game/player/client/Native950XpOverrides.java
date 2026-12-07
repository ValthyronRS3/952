package com.rs.game.player.client;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Wiki XP overrides for production recipes.
 *
 * <p>The cache's production record (item param 2697) is per-item and, for a handful of rows,
 * disagrees with the RS3 wiki's per-action experience. This table carries the wiki figure for
 * every such row and is consulted by the shared production path, so the game pays what the wiki
 * documents instead of what the cache happened to store.
 *
 * <p>Data: {@code /native950/xp-overrides-950.tsv}, {@code skillId<TAB>itemId<TAB>experience}.
 */
public final class Native950XpOverrides {
    public static final String RESOURCE = "/native950/xp-overrides-950.tsv";
    private static final Map<Long, Double> XP = load();

    private Native950XpOverrides() { }

    private static long key(int skill, int itemId) { return ((long) skill << 32) | (itemId & 0xffffffffL); }

    /** The wiki experience for this skill and product, or {@code fallback} when none is recorded. */
    public static double xp(int skill, int itemId, double fallback) {
        Double value = XP.get(key(skill, itemId));
        return value == null ? fallback : value;
    }

    public static int size() { return XP.size(); }

    /** Out-of-range rows are dropped, never thrown on. */
    private static Map<Long, Double> load() {
        Map<Long, Double> out = new HashMap<Long, Double>();
        InputStream stream = Native950XpOverrides.class.getResourceAsStream(RESOURCE);
        if (stream == null) return Collections.emptyMap();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] parts = line.split("\t");
                if (parts.length < 3) continue;
                try {
                    int skill = Integer.parseInt(parts[0].trim());
                    int itemId = Integer.parseInt(parts[1].trim());
                    double xp = Double.parseDouble(parts[2].trim());
                    if (skill < 0 || skill > 28 || itemId < 1 || itemId > 65534 || !(xp >= 0) || xp > 100000) continue;
                    out.put(key(skill, itemId), xp);
                } catch (NumberFormatException malformed) {
                    // A bad row is dropped; the cache value stays in force for that recipe.
                }
            }
        } catch (java.io.IOException failure) {
            throw new IllegalStateException("Cannot read XP overrides", failure);
        }
        return Collections.unmodifiableMap(out);
    }
}
