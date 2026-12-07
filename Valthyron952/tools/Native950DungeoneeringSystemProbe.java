package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.utils.Utils;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Fourth-pass Dungeoneering audit probe 4 (system feasibility).
 *
 * Answers the questions the audit report needs that the earlier three probes did not cover:
 *   1. Do the 910 Dungeoneering interfaces (933/938/940/942/944/945/947/949/993/116/91/1178/131)
 *      still exist in the 950 cache, and how many components do they have?
 *   2. Which enums in the 950 cache carry Daemonheim floor / theme / complexity / prestige data?
 *   3. Does the wiki's Level XP curve ceil(60*e^(0.05*level)) reproduce the published table?
 *   4. Do the 910 DungeonConstants START_ROOM chunk sources still hold Daemonheim room templates
 *      in the 950 cache map index, i.e. is the procedural room library present at all?
 *   5. Daemonheim resource-node / tool / food identities with their struct params (level, xp).
 *   6. Tokens / reward shop / ring-of-kinship identities with pins.
 */
public final class Native950DungeoneeringSystemProbe {
    private Native950DungeoneeringSystemProbe() { }
    static final Map<String,String> pins = new LinkedHashMap<String,String>();

    static String sha(byte[] b) throws Exception {
        StringBuilder h = new StringBuilder();
        for (byte v : MessageDigest.getInstance("SHA-256").digest(b)) h.append(String.format("%02x", v & 255));
        return h.toString();
    }
    static void pin(String kind, int id, int index, int shift) throws Exception {
        byte[] b = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
        pins.put(kind + "." + id, b == null ? "MISSING" : sha(b));
    }
    static String opts(String[] a) {
        StringBuilder sb = new StringBuilder();
        if (a != null) for (String s : a) if (s != null && !"null".equals(s)) { if (sb.length() > 0) sb.append('/'); sb.append(s); }
        return sb.length() == 0 ? "-" : sb.toString();
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));

        // ---------------------------------------------------------------- 1. interfaces
        System.out.println("=== 910 DUNGEONEERING INTERFACES IN THE 950 CACHE  id|components|note");
        System.out.println("interfaceDefinitionsSize=" + Utils.getInterfaceDefinitionsSize());
        int[] legacyIfs = {91, 116, 131, 933, 934, 938, 939, 940, 941, 942, 943, 944, 945, 946,
                947, 948, 949, 950, 951, 952, 993, 1178, 1370, 1371};
        for (int id : legacyIfs) {
            String note;
            int count = -1;
            try {
                count = Utils.getInterfaceDefinitionsComponentsSize(id);
                IComponentDefinitions[] comps = IComponentDefinitions.getInterface(id);
                int nonNull = 0, withScript = 0;
                if (comps != null) for (IComponentDefinitions c : comps) {
                    if (c == null) continue;
                    nonNull++;
                    if (c.onOptHook != null || c.onClickHook != null) withScript++;
                }
                note = "decoded=" + nonNull + " hooked=" + withScript;
            } catch (Throwable t) { note = "DECODE-FAIL " + t.getClass().getSimpleName() + ":" + t.getMessage(); }
            System.out.println(id + "|" + count + "|" + note);
        }

        // ---------------------------------------------------------------- 2. enums
        System.out.println();
        System.out.println("=== ENUM SWEEP index17 full range for Daemonheim floor/theme/complexity/prestige/size");
        String[] needles = {"Frozen", "Abandoned", "Furnished", "Occult", "Warped", "Complexity",
                "complexity", "Daemonheim", "Prestige", "Kinship", "Gorajan", "Small", "Medium", "Large",
                "Floor", "floor", "Dungeoneering"};
        int scanned = 0, hits = 0;
        for (int enumId = 0; enumId < 30000; enumId++) {
            ClientScriptMap map;
            try { map = ClientScriptMap.getMap(enumId); } catch (Throwable t) { continue; }
            if (map == null || map.getValues() == null || map.getValues().isEmpty()) continue;
            scanned++;
            if (map.getSize() > 400) continue;               // skip the giant name tables
            StringBuilder flat = new StringBuilder();
            for (Map.Entry<Long,Object> e : map.getValues().entrySet()) {
                if (flat.length() > 4000) break;
                flat.append(e.getKey()).append('=').append(e.getValue()).append(' ');
            }
            String text = flat.toString();
            int matched = 0;
            for (String n : needles) if (text.contains(n)) matched++;
            if (matched < 2) continue;
            hits++;
            System.out.println("enum " + enumId + " size=" + map.getSize() + " keyType=" + map.keyType
                    + " valueType=" + map.valueType + " : " + (text.length() > 700 ? text.substring(0, 700) + "..." : text));
        }
        System.out.println("enums scanned=" + scanned + " hits=" + hits);

        // ---------------------------------------------------------------- 3. level xp curve
        System.out.println();
        System.out.println("=== WIKI LEVEL-XP CURVE CHECK  level|ceil(60*e^(0.05L))|wikiPublished|match");
        int[] sample = {1, 2, 5, 10, 20, 30, 40, 50, 60, 70, 80, 90, 99, 100, 110, 120};
        int[] published = {64, 67, 78, 99, 164, 269, 444, 731, 1206, 1987, 3276, 5402, 8471, 8905, 14682, 24206};
        boolean all = true;
        for (int i = 0; i < sample.length; i++) {
            int computed = (int) Math.ceil(60.0 * Math.exp(0.05 * sample[i]));
            boolean ok = computed == published[i];
            all &= ok;
            System.out.println(sample[i] + "|" + computed + "|" + published[i] + "|" + ok);
        }
        System.out.println("curve reproduces published table for every sampled level: " + all);
        System.out.println("=== FLOOR LEVEL REQUIREMENT CHECK  floor|2*floor-1|wikiBandStart");
        int[] bandFloor = {1, 11, 12, 17, 18, 29, 30, 35, 36, 47, 48, 60};
        int[] bandLevel = {1, 21, 23, 33, 35, 57, 59, 69, 71, 93, 95, 119};
        boolean bandsOk = true;
        for (int i = 0; i < bandFloor.length; i++) {
            int computed = 2 * bandFloor[i] - 1;
            bandsOk &= computed == bandLevel[i];
            System.out.println(bandFloor[i] + "|" + computed + "|" + bandLevel[i] + "|" + (computed == bandLevel[i]));
        }
        System.out.println("floor level requirement = 2*floor-1 holds for every wiki band edge: " + bandsOk);

        // ---------------------------------------------------------------- 4. room template library
        System.out.println();
        System.out.println("=== 910 START_ROOM CHUNK SOURCES IN 950 MAP INDEX  chunk|mapSquare|terrainGroup|locGroup|present");
        // DungeonConstants.START_ROOMS, frozen theme: chunkX 14, chunkY 624/626/630/632 (tile 112,4992..)
        // Room templates for every theme live in the Daemonheim template map squares; probe the
        // whole chunkX 0..63 x chunkY 600..700 band for present terrain/location groups.
        // Map archives are numeric: archiveId = regionX | regionY<<7 (Utils.getMapArchiveId).
        // The Daemonheim template band is regionX 0..15, regionY 62..96 (tile y 3968..6207).
        int presentTerrain = 0, presentLocs = 0, squares = 0;
        StringBuilder rows = new StringBuilder();
        for (int rx = 0; rx <= 15; rx++) {
            for (int ry = 60; ry <= 100; ry++) {
                int archiveId = rx | (ry << 7);
                boolean t = Cache.STORE.getIndexes()[5].fileExists(archiveId, 3);
                boolean l = Cache.STORE.getIndexes()[5].fileExists(archiveId, 0);
                squares++;
                if (t) presentTerrain++;
                if (l) presentLocs++;
                if (t || l) rows.append("region ").append((rx << 8) | ry).append(" (").append(rx).append(',')
                        .append(ry).append(") tiles x=").append(rx * 64).append("..").append(rx * 64 + 63)
                        .append(" y=").append(ry * 64).append("..").append(ry * 64 + 63)
                        .append(" archive=").append(archiveId).append(" terrain=").append(t)
                        .append(" locs=").append(l).append('\n');
            }
        }
        System.out.print(rows);
        System.out.println("map squares probed=" + squares + " terrainPresent=" + presentTerrain + " locsPresent=" + presentLocs);
        System.out.println("=== 910 START_ROOM CHUNKS  chunk|tileOrigin|region|terrain|locs|interactiveLocCount");
        int[][] startChunks = {{14, 624}, {14, 626}, {14, 628}, {14, 630}, {14, 632}};
        for (int[] c : startChunks) {
            int tx = c[0] * 8, ty = c[1] * 8;
            int rx = tx >> 6, ry = ty >> 6, archiveId = rx | (ry << 7);
            System.out.println("(" + c[0] + "," + c[1] + ")|(" + tx + "," + ty + ")|" + ((rx << 8) | ry)
                    + "|" + Cache.STORE.getIndexes()[5].fileExists(archiveId, 3)
                    + "|" + Cache.STORE.getIndexes()[5].fileExists(archiveId, 0) + "|archive=" + archiveId);
        }
        System.out.println("=== 910 DUNGEONCONSTANTS ROOM TEMPLATE BANDS: chunk source presence per theme");
        // DungeonConstants room chunk sources: theme blocks live at chunkX 0..63, chunkY spread over
        // the template squares. Report which template map squares hold terrain at all in 950.
        for (int ry = 60; ry <= 100; ry++) {
            StringBuilder line = new StringBuilder("regionY " + ry + " (tileY " + (ry * 64) + "): ");
            int present = 0;
            for (int rx = 0; rx <= 15; rx++)
                if (Cache.STORE.getIndexes()[5].fileExists(rx | (ry << 7), 3)) { line.append(rx).append(' '); present++; }
            if (present > 0) System.out.println(line);
        }

        // ---------------------------------------------------------------- 5. resource/tool params
        System.out.println();
        System.out.println("=== DAEMONHEIM RESOURCE OBJECTS  id|name|opts|param2645(level)|param2697(xp*10)");
        int[] resourceObjects = {
            49705, 49707, 49709, 49711, 49713, 49715, 49717, 49719, 49721, 49723,   // trees block 1
            49766, 49768, 49770, 49772, 49774, 49776, 49778, 49780, 49782, 49784,   // rocks block 1
            49866, 49922, 49345, 49348, 49265, 49268, 49297, 50076, 49971, 49972,
            49934, 49937, 50035, 50191, 50195, 50205, 50342, 50346, 50350, 51156, 48496, 53124
        };
        for (int id : resourceObjects) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            if (d == null) { System.out.println(id + "|<ABSENT>"); continue; }
            System.out.println(id + "|" + d.name + "|" + opts(d.options) + "|"
                    + "-" + "|" + "-");
        }

        System.out.println();
        System.out.println("=== DAEMONHEIM ITEMS  id|name|opts|stack|equip|2645(level)|2697(xp*10)|2653(out)|2655(in)");
        int[] items = {
            17630, 17632, 17634, 17636, 17638, 17640, 17642, 17644, 17646, 17648,  // ores
            17650, 17652, 17654, 17656, 17658, 17660, 17662, 17664, 17666, 17668,  // bars
            17682, 17684, 17686, 17688, 17690, 17692, 17694, 17696, 17698, 17700,  // branches
            17797, 17799, 17801, 17803, 17805, 17807, 17809, 17811, 17813, 17815,  // raw fish
            18159, 18161, 18163, 18165, 18167, 18169, 18171, 18173, 18175, 18177,  // cooked fish
            16295, 16297, 16299, 16301, 16303, 16305, 16307, 16309, 16311, 16313, 16315,  // pickaxes
            16361, 16363, 16365, 16367, 16369, 16371, 16373, 16375, 16377, 16379, 16381,  // hatchets
            17678, 17776, 17796, 17489, 18829, 18201, 17819, 17821, 17448, 17374, 17375,
            15707, 30824, 37411, 15706, 18508, 18509, 18510, 19709, 19710,
            32747, 32748, 32749, 32750
        };
        for (int id : items) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            if (d == null) { System.out.println(id + "|<ABSENT>"); continue; }
            System.out.println(id + "|" + d.getName() + "|" + opts(d.inventoryOptions) + "|"
                    + d.isStackable() + "|" + d.getEquipSlot() + "|" + d.getCSOpcode(2645, -1) + "|"
                    + d.getCSOpcode(2697, -1) + "|" + d.getCSOpcode(2653, -1) + "|" + d.getCSOpcode(2655, -1));
            pin("item", id, 19, 8);
        }

        // ---------------------------------------------------------------- 6. NPCs used by a bounded run
        System.out.println();
        System.out.println("=== DAEMONHEIM NPCs  id|name|cb|size|opts|combat");
        int[] npcs = {88, 9712, 9711, 9713, 11226, 2859,
                10157, 10158, 10159, 10160, 10161, 10162, 10163, 10164, 10165, 10166, 10167,   // ice spiders
                10225, 10226, 10227, 10228, 10229, 10230, 10231, 10232, 10233, 10234, 10235,   // ice warriors
                10480, 10481, 10482, 10483, 10484, 10485, 10486,                               // giant rats
                10496, 10497, 10498, 10499, 10500, 10501, 10502, 10503, 10504, 10505,          // dungeon spiders
                10246, 10247, 10248, 10249, 10250, 10251, 10252, 10253, 10254,                 // forgotten warriors
                10706, 10707, 10708, 10709, 10710, 10711, 10712,                               // hill giants
                10236, 10237, 10238, 10239, 10240, 10241, 10242,                               // hobgoblins
                10762, 10763, 10764, 10765, 10766, 10767, 10768, 10769};                       // ice giants
        for (int id : npcs) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            if (d == null) { System.out.println(id + "|<ABSENT>"); continue; }
            String combat;
            try {
                Native950NpcCombatProfile p = Native950NpcCombatCatalog.fromRunningCache(id);
                combat = p == null ? "NO-PROFILE" : "hp=" + p.hp + " maxHit=" + p.maxHit
                        + " att=" + p.attackLevel + " def=" + p.defenceLevel + " speed=" + p.attackSpeed;
            } catch (Throwable t) { combat = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage(); }
            System.out.println(id + "|" + d.getName() + "|" + d.combatLevel + "|" + d.size + "|"
                    + opts(d.menuOptions) + "|" + combat);
            pin("npc", id, 18, 7);
        }

        // ---------------------------------------------------------------- struct probe for floor data
        System.out.println();
        System.out.println("=== STRUCT SWEEP for Daemonheim floor/complexity structs (params 2645/2697 absent means not a skilling struct)");
        int structHits = 0;
        for (int structId = 0; structId < 30000 && structHits < 40; structId++) {
            RS3GeneralRequirementMap m;
            try { m = RS3GeneralRequirementMap.getMap(structId); } catch (Throwable t) { continue; }
            if (m == null || m.getValues() == null || m.getValues().isEmpty()) continue;
            String flat = m.getValues().toString();
            if (!flat.contains("Frozen") && !flat.contains("Daemonheim") && !flat.contains("Warped")
                    && !flat.contains("Occult") && !flat.contains("Furnished")) continue;
            structHits++;
            System.out.println("struct " + structId + " : " + (flat.length() > 400 ? flat.substring(0, 400) + "..." : flat));
        }
        System.out.println("struct hits=" + structHits);

        System.out.println();
        System.out.println("=== PINS");
        for (Map.Entry<String,String> e : pins.entrySet()) System.out.println(e.getKey() + "=" + e.getValue());
    }
}
