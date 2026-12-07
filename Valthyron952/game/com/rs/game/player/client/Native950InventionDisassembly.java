package com.rs.game.player.client;

import com.google.gson.Gson;
import com.rs.game.player.Player;
import com.rs.utils.data.parsers.items.pojos.ItemDisassembleData;
import com.rs.utils.data.parsers.items.pojos.ItemDisassembleData.Component;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Current disassembly data from the RS3 wiki (Bucket {@code disassembly}, fetched 27 Sep 2026; 12,419 bulk rows plus four pinned rare-relic rows)
 * joined by page -> infobox item id -> exact 950 cache name, items the wiki marks not disassembleable dropped).
 * It replaces the 910 table wherever the wiki has a row (the 910 table stays the fallback for the rest): the wiki
 * adds ~3,200 items the 910 table never had and corrects ~2,000 rows whose material counts or weights changed
 * (e.g. rune platebody now 20 materials, not 8).
 *
 * <p>Row: n materials per action, q items consumed, xp, base junk %, normal materials as integer weights (rolled
 * against their sum; some are fractional, wiki Disassemble#Material distribution), specials as (material, chance %, quantity). Wiki
 * Disassemble#Special materials: specials at 100% are always given; the others are one roll across them, so at
 * most one "sometimes" special per disassembly (crystal equipment: crystal 85 / Seren 15 / faceted 15 of 115).
 */
public final class Native950InventionDisassembly {
    /** Invention master cape: "increases the chance of receiving uncommon and rare materials by 20%". */
    static final int[] MASTER_CAPES = {36356, 36358};

    static final class Row {
        int id; String name; int n, q; double xp, junk; String cat; boolean pinned;
        double[][] m; double[][] s;
    }

    private static Map<Integer, Row> rows;

    private Native950InventionDisassembly() {}

    static synchronized Map<Integer, Row> rows() {
        if (rows != null) return rows;
        Map<Integer, Row> out = new HashMap<>();
        try (Reader r = Native950InventionPins.reader("invention-disassembly-wiki-950.json")) {
            for (Row row : new Gson().fromJson(r, Row[].class)) {
                if (row.n < 1 || row.n > 1000 || row.q < 1 || row.q > 10000 || !(row.junk >= 0) || row.junk > 100 || row.m == null || row.m.length == 0)
                    throw new IllegalStateException("Invalid wiki disassembly row " + row.id);
                for (double[] w : row.m) if (w[0] < 0 || w[0] >= Native950Invention.MATERIAL_SLOTS || !(w[1] > 0)) throw new IllegalStateException("Invalid material in " + row.id);
                if (row.s == null) row.s = new double[0][];
                if (out.put(row.id, row) != null) throw new IllegalStateException("Duplicate wiki disassembly row " + row.id);
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        rows = Collections.unmodifiableMap(out);
        return rows;
    }

    public static int size() { return rows().size(); }

    static Row row(int id) { return rows().get(id); }

    /** The wiki row as the legacy data shape (normal weights as fractions, always-specials as chance 1). */
    static ItemDisassembleData data(int id, String cacheName) {
        Row row = row(id);
        if (row == null || cacheName == null || !cacheName.equals(row.name) || row.pinned && !Native950InventionPins.item(id)) return null;
        // Rare relic pages guarantee one rare component. Their displayed frequencies total1984/2000;
        // use those numerators as relative weights, without inventing a missing material or junk outcome.
        double total = 0;
        for (double[] w : row.m) total += w[1];
        List<Component> comps = new ArrayList<>();
        for (double[] s : row.s) if (s[1] >= 100) comps.add(new Component(Native950Invention.materialName((int) s[0]), (int) s[0], (int) s[2], 1.0));
        for (double[] w : row.m) comps.add(new Component(Native950Invention.materialName((int) w[0]), (int) w[0], 1, w[1] / total));
        return new ItemDisassembleData(row.n, row.q, row.xp, row.junk, comps.toArray(new Component[0]));
    }

    /** The "sometimes" specials of this item: one roll out of 100 across all of them. */
    static void rollSpecials(int id, Random random, int[] earned) {
        Row row = row(id);
        if (row == null) return;
        double point = random.nextDouble() * 100, cumulative = 0;
        for (double[] s : row.s) {
            if (s[1] >= 100) continue;
            cumulative += s[1];
            if (point < cumulative) { earned[(int) s[0]] = Math.addExact(earned[(int) s[0]], (int) s[2]); return; }
        }
    }

    /**
     * BIG8P2 invention: wiki Disassemble#Limitations - "Disassemble cannot be used at the following locations ... 'You can't
     * disassemble items here.'" Built for the places this server has: a Dungeoneering run in Daemonheim, the PvP
     * Wilderness, the Barrows tunnels/crypts (region 55,151), the Castle Wars arena (37,48) and the Rune Essence mine
     * (45,75). The other listed minigames (Barbarian Assault, Clan Wars, Soul Wars, Flash Powder Factory, Stealing
     * Creation, Great Orb Project, New Varrock, Serenity posts, underwater) are not reachable natively.
     */
    static final int[] RESTRICTED_REGIONS = {(55 << 8) | 151, (37 << 8) | 48, (45 << 8) | 75};

    public static boolean restricted(Player p) {
        if (p == null) return false;
        if (Native950Wilderness.contains(p)) return true;
        for (int r : RESTRICTED_REGIONS) if (p.getRegionId() == r) return true;
        try { return Native950Dungeoneering.interrupted(p); } catch (RuntimeException unavailable) { return false; }
    }

    public static boolean masterCape(Player p) {
        if (p == null || p.getEquipment() == null) return false;
        com.rs.game.item.Item cape = p.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_CAPE);
        if (cape == null) return false;
        for (int id : MASTER_CAPES) if (cape.getId() == id) return true;
        return false;
    }

    /** Uncommon or rare material (the master cape's 20% applies to these). */
    static boolean boosted(int material) {
        Native950InventionPerkData.MaterialDef d = Native950InventionPerkData.material(material);
        return d != null && (d.category == Native950InventionPerkData.CATEGORY_UNCOMMON || d.category == Native950InventionPerkData.CATEGORY_RARE);
    }
}
