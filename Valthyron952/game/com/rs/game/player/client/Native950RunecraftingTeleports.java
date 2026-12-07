package com.rs.game.player.client;

import com.rs.game.WorldTile;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * ;;nxt runecrafting &lt;name&gt; destinations.
 *
 * The thirteen mysterious-ruins rows reuse the gateway's own outside arrival tile, so the developer
 * always lands on the tile the temple exit uses. The remaining rows are the verified free approach
 * tiles from reports/runecrafting-anchors.tsv: the walk-in Astral and Ourania altars, the Time altar
 * (its ruins have no world placement in this cache), the soul charger and the Abyss inner ring.
 */
public final class Native950RunecraftingTeleports {
    private static final Map<String,WorldTile> EXTRA = extra();

    private Native950RunecraftingTeleports() { }

    private static Map<String,WorldTile> extra() {
        Map<String,WorldTile> map = new LinkedHashMap<>();
        map.put("astral", new WorldTile(2156, 3863, 0));   // Astral altar 17010 at 2157,3863
        map.put("ourania", new WorldTile(3314, 4810, 0));  // Ourania altar 26847 at 3315,4810
        map.put("time", new WorldTile(3614, 4904, 0));     // Time altar 132584 at 3614,4905
        map.put("charger", new WorldTile(1956, 6687, 0));  // Soul charger 109428 at 1956,6688
        map.put("abyss", new WorldTile(3038, 4834, 0));    // Abyss inner ring, beside rift 7171
        return map;
    }

    public static WorldTile tile(String name) {
        if (name == null) return null;
        String key = name.trim().toLowerCase(Locale.ROOT);
        for (Native950RunecraftingTravel.Gateway gateway : Native950RunecraftingTravel.Gateway.values())
            if (gateway.name().toLowerCase(Locale.ROOT).equals(key)) return gateway.outside();
        WorldTile extra = EXTRA.get(key);
        return extra == null ? null : new WorldTile(extra);
    }

    public static String names() {
        StringBuilder out = new StringBuilder();
        for (Native950RunecraftingTravel.Gateway gateway : Native950RunecraftingTravel.Gateway.values())
            out.append(out.length() == 0 ? "" : " | ").append(gateway.name().toLowerCase(Locale.ROOT));
        for (String key : EXTRA.keySet()) out.append(" | ").append(key);
        return out.toString();
    }

    public static int count() { return Native950RunecraftingTravel.Gateway.values().length + EXTRA.size(); }
}
