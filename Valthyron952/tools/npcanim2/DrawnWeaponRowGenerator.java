package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.Charset;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Stream npcanim2: produce the candidate attack-animation rows for every PLACED creature that
 * actually fights today and swings silently, where the cache identifies its weapon through the
 * model it is drawn holding. Applies every gate a shipped row must clear, including the
 * legacy-frame-on-animaya check {@link Native950NpcCombatAnimations#compatibleWithRender} that the
 * catalogue applies to the inherited animation and the round-4 table bypasses.
 *
 * Usage: DrawnWeaponRowGenerator &lt;cache&gt; &lt;candidates.tsv&gt;
 */
public final class DrawnWeaponRowGenerator {
    private DrawnWeaponRowGenerator() { }

    static final int P_WEAPON_STRUCT = 2816, P_ATTACK_SEQ = 2914, P_BLOCK_SEQ = 2917, P_ITEM_STRUCT = 686;

    static Integer structParam(int struct, int key) {
        RS3GeneralRequirementMap map;
        try { map = RS3GeneralRequirementMap.getMap(struct); } catch (RuntimeException broken) { return null; }
        if (map == null || map.getValues() == null) return null;
        Object value = map.getValues().get(Long.valueOf(key));
        return value instanceof Integer ? (Integer) value : null;
    }

    static Integer npcParam(NPCDefinitions d, int key) {
        if (d == null || d.clientScriptData == null) return null;
        Object value = d.clientScriptData.get(Integer.valueOf(key));
        return value instanceof Integer ? (Integer) value : null;
    }

    static boolean attackable(NPCDefinitions d) {
        if (d == null || d.menuOptions == null) return false;
        for (String option : d.menuOptions) if ("Attack".equalsIgnoreCase(option)) return true;
        return false;
    }

    static final Map<Integer, TreeSet<Integer>> STRUCTS_BY_MODEL = new HashMap<Integer, TreeSet<Integer>>();
    static final Map<String, int[]> CARRIER_ID = new HashMap<String, int[]>();
    static final Map<String, String> CARRIER_NAME = new HashMap<String, String>();

    static void indexItems() {
        int items = com.rs.utils.Utils.getItemDefinitionsSize();
        for (int id = 0; id < items; id++) {
            ItemDefinitions item;
            try { item = ItemDefinitions.getItemDefinitions(id); } catch (RuntimeException broken) { continue; }
            if (item == null || item.getName() == null || "null".equals(item.getName())) continue;
            Object raw = item.clientScriptData == null ? null : item.clientScriptData.get(Integer.valueOf(P_ITEM_STRUCT));
            if (!(raw instanceof Integer)) continue;
            int struct = ((Integer) raw).intValue();
            if (structParam(struct, P_ATTACK_SEQ) == null) continue;
            int[] models = { item.maleEquip1, item.femaleEquip1, item.maleEquip2, item.femaleEquip2 };
            for (int model : models) {
                if (model < 0) continue;
                Integer key = Integer.valueOf(model);
                TreeSet<Integer> set = STRUCTS_BY_MODEL.get(key);
                if (set == null) { set = new TreeSet<Integer>(); STRUCTS_BY_MODEL.put(key, set); }
                set.add(Integer.valueOf(struct));
                String carrierKey = model + "/" + struct;
                if (!CARRIER_ID.containsKey(carrierKey)) {
                    CARRIER_ID.put(carrierKey, new int[] { id, model });
                    CARRIER_NAME.put(carrierKey, item.getName().trim());
                }
            }
        }
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        indexItems();

        Map<Integer, Integer> placements = new TreeMap<Integer, Integer>();
        File[] tables = new File("resources/native950").listFiles();
        if (tables != null) for (File table : tables) {
            if (table.getName().endsWith("-npcs-950.tsv")) readTable(table, placements);
        }
        readSpawns(new File("data/npcs/spawns.json"), placements);

        List<Object[]> out = new ArrayList<Object[]>();
        for (Map.Entry<Integer, Integer> entry : placements.entrySet()) {
            int id = entry.getKey().intValue();
            NPCDefinitions d;
            try { d = NPCDefinitions.getNPCDefinitions(id); } catch (RuntimeException broken) { continue; }
            if (!attackable(d) || d.models == null) continue;
            if (Native950NpcAttackAnimations.row(id) != null) continue;      // round 4 already ships it

            // Every weapon struct the creature's own drawn models reach.
            TreeSet<Integer> structs = new TreeSet<Integer>();
            TreeSet<Integer> attacks = new TreeSet<Integer>();
            String carrierKey = null;
            for (int model : d.models) {
                TreeSet<Integer> reached = STRUCTS_BY_MODEL.get(Integer.valueOf(model));
                if (reached == null) continue;
                for (Integer struct : reached) {
                    structs.add(struct);
                    Integer attack = structParam(struct.intValue(), P_ATTACK_SEQ);
                    if (attack != null) attacks.add(attack);
                    if (carrierKey == null) carrierKey = model + "/" + struct;
                }
            }
            if (structs.size() != 1 || attacks.size() != 1) continue;        // ambiguous: refuse

            int struct = structs.first().intValue();
            Integer attack = structParam(struct, P_ATTACK_SEQ);
            Integer block = structParam(struct, P_BLOCK_SEQ);
            if (attack == null || block == null) continue;

            Integer declared = npcParam(d, P_WEAPON_STRUCT);
            String route;
            if (declared == null) route = "drawn-model";
            else if (declared.intValue() == struct) route = "param2816+drawn-model";
            else continue;                                                    // the two cache routes disagree

            Native950NpcCombatCatalog.Resolution resolution;
            try { resolution = Native950NpcCombatCatalog.inspectRunningCache(id); }
            catch (RuntimeException broken) { continue; }
            String fights = resolution.profile == null
                    ? "NO:" + (resolution.reason == null ? "refused" : resolution.reason) : "yes";
            if (resolution.profile != null && resolution.profile.attackAnimation() >= 0) continue;  // already animates

            boolean compatibleAttack = Native950NpcCombatAnimations.compatibleWithRender(d.renderEmote, attack.intValue());
            boolean compatibleBlock = Native950NpcCombatAnimations.compatibleWithRender(d.renderEmote, block.intValue());

            int[] carrier = CARRIER_ID.get(carrierKey);
            out.add(new Object[] { entry.getValue(), Integer.valueOf(id), d.name.trim(),
                    Integer.valueOf(struct), attack, block,
                    Integer.valueOf(carrier == null ? -1 : carrier[0]), CARRIER_NAME.get(carrierKey),
                    Integer.valueOf(carrier == null ? -1 : carrier[1]), route, fights,
                    Boolean.valueOf(compatibleAttack), Boolean.valueOf(compatibleBlock),
                    Integer.valueOf(d.renderEmote), Integer.valueOf(d.combatLevel),
                    resolution.profile == null ? "-" : styleName(resolution.profile.attackStyle) });
        }
        Collections.sort(out, new Comparator<Object[]>() {
            @Override public int compare(Object[] a, Object[] b) {
                int byCount = ((Integer) b[0]).intValue() - ((Integer) a[0]).intValue();
                return byCount != 0 ? byCount : ((Integer) a[1]).intValue() - ((Integer) b[1]).intValue();
            }
        });
        PrintWriter writer = new PrintWriter(args[1], "ISO-8859-1");
        writer.println("# stream npcanim2 candidates: PLACED attackable creatures with no round-4 row and no");
        writer.println("# animation today, whose drawn models reach EXACTLY ONE weapon struct.");
        writer.println("placements\tnpcId\tname\tstruct\tattackSeq\tblockSeq\titemId\titemName\tmodel"
                + "\troute\tfights\tcompatibleAttack\tcompatibleBlock\trenderEmote\tcombatLevel\tstyle");
        int shippable = 0, shippablePlacements = 0;
        for (Object[] row : out) {
            StringBuilder line = new StringBuilder();
            for (int i = 0; i < row.length; i++) { if (i > 0) line.append('\t'); line.append(row[i]); }
            writer.println(line);
            if ("yes".equals(row[10]) && Boolean.TRUE.equals(row[11])) {
                shippable++; shippablePlacements += ((Integer) row[0]).intValue();
            }
        }
        writer.println("# candidates: " + out.size() + "   of those fighting today AND render-compatible: "
                + shippable + " ids / " + shippablePlacements + " placements");
        writer.close();
        System.out.println("candidates=" + out.size() + " shippable=" + shippable
                + " shippablePlacements=" + shippablePlacements);
    }

    static String styleName(int style) {
        return style == Native950CombatStyles.RANGED ? "RANGED"
                : style == Native950CombatStyles.MAGIC ? "MAGIC"
                : style == Native950CombatStyles.MELEE ? "MELEE" : "style" + style;
    }

    private static void readTable(File file, Map<Integer, Integer> placements) throws Exception {
        BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(file), Charset.forName("ISO-8859-1")));
        try {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                try { add(placements, Integer.parseInt(line.substring(0, tab).trim())); }
                catch (NumberFormatException notARow) { /* header */ }
            }
        } finally { reader.close(); }
    }

    private static void readSpawns(File file, Map<Integer, Integer> placements) throws Exception {
        if (!file.isFile()) return;
        StringBuilder text = new StringBuilder();
        BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(file), Charset.forName("ISO-8859-1")));
        try {
            for (String line; (line = reader.readLine()) != null; ) text.append(line).append('\n');
        } finally { reader.close(); }
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("\"npcId\"\\s*:\\s*(-?\\d+)").matcher(text.toString());
        while (matcher.find()) add(placements, Integer.parseInt(matcher.group(1)));
    }

    private static void add(Map<Integer, Integer> placements, int id) {
        if (id < 0) return;
        Integer key = Integer.valueOf(id);
        Integer previous = placements.get(key);
        placements.put(key, Integer.valueOf(previous == null ? 1 : previous.intValue() + 1));
    }
}
