package com.rs.game.player.client;

import com.google.gson.GsonBuilder;
import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Read-only audit of placed Slayer variants, including cache evidence for missing combat rows. */
public final class Slayer120CoverageProbe {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();
        NPCStatsDataParser.init();
        Native950World.getInstance().execute(() -> {
            NPCSpawnsDataParser.init();
            Map<Integer, Integer> counts = Native950PlacedCreatureIndex.placementCounts();
            List<Map<String, Object>> rows = new ArrayList<>();
            int supported = 0, missing = 0;
            for (Native950SlayerAssets.Monster monster : Native950SlayerAssets.monsters().values()) {
                if (!counts.containsKey(monster.npcId)) continue;
                int id = monster.npcId;
                byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
                if (raw == null) continue;
                NPCDefinitions d = NPCDefinitions.decodeStrict947(id, raw, null);
                if (!Native950PlacedCreatureIndex.attackable(id)) continue;
                Native950NpcCombatCatalog.Resolution r = Native950PlacedCreatureIndex.resolution(id);
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", id); row.put("name", d.name); row.put("combat_level", d.combatLevel);
                row.put("slayer_level", monster.slayerLevel); row.put("category", monster.categoryId);
                row.put("placements", counts.get(id)); row.put("supported", r != null && r.profile != null);
                row.put("refusal", r == null ? "resolution unavailable" : r.reason);
                row.put("params", d.clientScriptData); row.put("sha256", Native950NativeCombatRows.hash(raw));
                row.put("transform", d.transformTo != null); row.put("size", d.size);
                com.rs.game.npc.combat.NPCCombatDefinition legacy = NPCCombatDefinitionsDataParser.getDefinitions().get(id);
                row.put("inherited_style", legacy == null ? null : legacy.attackStyle);
                rows.add(row);
                if (r != null && r.profile != null) supported++; else missing++;
            }
            Files.write(Paths.get(args[1]), new GsonBuilder().setPrettyPrinting().create().toJson(rows).getBytes(StandardCharsets.UTF_8));
            System.out.println("SLAYER120 placed_attackable_variants=" + rows.size() + " supported=" + supported + " refused=" + missing);
            if (args.length > 2) {
                int gates = 0;
                for (String line : Files.readAllLines(Paths.get(args[2]), StandardCharsets.UTF_8)) {
                    if (line.isEmpty() || line.startsWith("npcId\t") || line.startsWith("#")) continue;
                    String[] cells = line.split("\t");
                    int id = Integer.parseInt(cells[0]), expected = Integer.parseInt(cells[2]);
                    int actual = Native950Slayer.requiredLevel(id, cells[1]);
                    if (actual != expected) throw new AssertionError("Wiki Slayer gate " + id + ": expected " + expected + ", actual " + actual);
                    gates++;
                }
                System.out.println("SLAYER120 wiki_gate_variants_verified=" + gates);
            }
            return null;
        }).get(600, TimeUnit.SECONDS);
        System.exit(0);
    }
}
