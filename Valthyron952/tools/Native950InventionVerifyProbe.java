package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.InventionDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.utils.data.parsers.misc.PerkGenerationDataParser;
import com.rs.utils.data.parsers.misc.pojos.PerkGenerationData.PerkComponent;
import java.nio.file.Paths;

/** VERIFY-stage read-only probe: material remap, tech-tree gating, and manufacture/blueprint cross-checks. */
public final class Native950InventionVerifyProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        String what = a.length > 1 ? a[1] : "all";
        if (what.equals("all") || what.equals("remap")) remap();
        if (what.equals("all") || what.equals("tech")) tech();
        if (what.equals("all") || what.equals("energy")) energy();
        if (what.equals("all") || what.equals("options")) options();
        System.exit(0);
    }

    static void remap() {
        PerkGenerationDataParser.init();
        PerkComponent[] comps = PerkGenerationDataParser.DATA.getComps();
        System.out.println("=== 910 perkGenerationData rows = " + comps.length + " ; 950 enum 10742 size = "
                + ClientScriptMap.getMap(10742).getSize() + " ===");
        System.out.println("950idx | 950 cache name                 | mapped 910 row | 910 name                       | match | xp");
        for (int m = 0; m < ClientScriptMap.getMap(10742).getSize(); m++) {
            int row = Native950InventionGizmos.perkRow(m);
            String cacheName = InventionDefinitions.getMaterialName(m);
            String dataName = row < 0 ? "(none)" : comps[row].getName();
            boolean ok = row >= 0 && cacheName.equalsIgnoreCase(dataName);
            System.out.printf("%6d | %-30s | %14d | %-30s | %-5s | %s%n", m, cacheName, row, dataName,
                    row < 0 ? "n/a" : (ok ? "OK" : "**MISMATCH**"), row < 0 ? "-" : String.valueOf(comps[row].getXp()));
        }
        // which 910 rows are never reachable
        boolean[] used = new boolean[comps.length];
        for (int m = 0; m < ClientScriptMap.getMap(10742).getSize(); m++) { int r = Native950InventionGizmos.perkRow(m); if (r >= 0) used[r] = true; }
        StringBuilder unused = new StringBuilder();
        for (int i = 0; i < used.length; i++) if (!used[i]) unused.append(i).append('=').append(comps[i].getName()).append("  ");
        System.out.println("910 rows never mapped: " + (unused.length() == 0 ? "(none)" : unused.toString()));
    }

    static void tech() {
        ClientScriptMap map = ClientScriptMap.getMap(10743);
        int gated = 0;
        System.out.println("=== blueprints with DB c13/c14/c15 set (tech-tree / currency gating) ===");
        for (int i = 0; i < map.getSize(); i++) {
            InventionDefinitions d = InventionDefinitions.getData(map.getIntValue(i));
            Object c13 = d.getDataInIndex(13), c14 = d.getDataInIndex(14), c15 = d.getDataInIndex(15), c16 = d.getDataInIndex(16);
            if (c13 == null && c14 == null && c15 == null) continue;
            gated++;
            System.out.println("  index " + i + " row " + map.getIntValue(i) + " lvl " + d.getDataInIndex(9)
                    + "  c13=" + c13 + " c14=" + c14 + " c15=" + c15 + " c16=" + c16 + "  " + d.getDataInIndex(1));
        }
        System.out.println("  total tech-tree gated = " + gated);
        int priced = 0;
        System.out.println("=== blueprints with a c16 shop price ===");
        for (int i = 0; i < map.getSize(); i++) {
            InventionDefinitions d = InventionDefinitions.getData(map.getIntValue(i));
            if (d.getDataInIndex(16) == null) continue;
            priced++;
            System.out.println("  index " + i + " lvl " + d.getDataInIndex(9) + " c16=" + d.getDataInIndex(16) + "  " + d.getDataInIndex(1));
        }
        System.out.println("  blueprints with a c16 shop price = " + priced);
    }

    static void options() {
        System.out.println("=== cache inventory options for the router-dispatched items ===");
        for (int id : new int[]{36388, 39659, 36719, 36721, 36723, 36720, 36722, 36724}) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            StringBuilder sb = new StringBuilder();
            if (d != null && d.inventoryOptions != null)
                for (String o : d.inventoryOptions) sb.append('[').append(o).append(']');
            System.out.println("  " + id + " " + (d == null ? "(missing)" : d.name) + "  options=" + sb);
        }
    }

    static void energy() {
        System.out.println("=== divine energies referenced by the fourth-pass table ===");
        for (int id : new int[]{29313, 29314, 31312, 38622}) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println("  " + id + " -> " + (d == null ? "(missing)" : d.name));
        }
    }
}
