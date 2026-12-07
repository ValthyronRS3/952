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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Stream npcanim2. Round 4 sourced a creature's attack sequence from NPC parameter 2816, the
 * weapon-family struct, and stopped where a creature does not carry one - which is most of them.
 * This sweep measures a SECOND cache route to the same struct and calibrates it before anything is
 * shipped from it.
 *
 * <p>A creature that wields a weapon is drawn holding it: its definition's {@code models} array
 * contains the very worn model an item definition publishes in {@code maleEquip1/femaleEquip1/
 * maleEquip2/femaleEquip2}. Mapping that model back to the items that wear it, and taking those
 * items' own parameter 686 (the weapon struct the shipped player weapon tables read), reaches the
 * same struct - and therefore the same 2914 attack sequence - without parameter 2816.</p>
 *
 * <p>Part 1 <b>calibrates</b>: over every attackable definition that carries BOTH 2816 and a worn
 * weapon model, does the model route return the same attack sequence the 2816 route does? Part 2
 * applies the calibrated route to every placed attackable creature and ranks what is left by
 * placement count.</p>
 *
 * Usage: WeaponModelSweep &lt;cache&gt; &lt;calibration.tsv&gt; &lt;placed-census.tsv&gt;
 */
public final class WeaponModelSweep {
    private WeaponModelSweep() { }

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

    /** Every weapon struct (a struct publishing 2914) reachable from the items wearing one model. */
    static Map<Integer, TreeSet<Integer>> STRUCTS_BY_MODEL = new HashMap<Integer, TreeSet<Integer>>();
    /** A readable carrier item per (model, struct), for the evidence column. */
    static Map<String, String> CARRIER = new HashMap<String, String>();

    static void indexItems() {
        int items = com.rs.utils.Utils.getItemDefinitionsSize();
        for (int id = 0; id < items; id++) {
            ItemDefinitions item;
            try { item = ItemDefinitions.getItemDefinitions(id); } catch (RuntimeException broken) { continue; }
            if (item == null || item.getName() == null || "null".equals(item.getName())) continue;
            Object raw = item.clientScriptData == null ? null : item.clientScriptData.get(Integer.valueOf(P_ITEM_STRUCT));
            if (!(raw instanceof Integer)) continue;
            int struct = ((Integer) raw).intValue();
            if (structParam(struct, P_ATTACK_SEQ) == null) continue;   // not a weapon family
            int[] models = { item.maleEquip1, item.femaleEquip1, item.maleEquip2, item.femaleEquip2 };
            for (int model : models) {
                if (model < 0) continue;
                Integer key = Integer.valueOf(model);
                TreeSet<Integer> set = STRUCTS_BY_MODEL.get(key);
                if (set == null) { set = new TreeSet<Integer>(); STRUCTS_BY_MODEL.put(key, set); }
                set.add(Integer.valueOf(struct));
                String carrierKey = model + "/" + struct;
                if (!CARRIER.containsKey(carrierKey)) CARRIER.put(carrierKey, item.getName().trim() + "#" + id);
            }
        }
    }

    /** The attack sequences the creature's own models resolve to, and the structs behind them. */
    static final class ModelWeapon {
        final TreeSet<Integer> structs = new TreeSet<Integer>();
        final TreeSet<Integer> attacks = new TreeSet<Integer>();
        final TreeSet<String> carriers = new TreeSet<String>();
    }

    static ModelWeapon fromModels(NPCDefinitions d) {
        ModelWeapon out = new ModelWeapon();
        if (d == null || d.models == null) return out;
        for (int model : d.models) {
            TreeSet<Integer> structs = STRUCTS_BY_MODEL.get(Integer.valueOf(model));
            if (structs == null) continue;
            for (Integer struct : structs) {
                out.structs.add(struct);
                Integer attack = structParam(struct.intValue(), P_ATTACK_SEQ);
                if (attack != null) out.attacks.add(attack);
                String carrier = CARRIER.get(model + "/" + struct);
                if (carrier != null) out.carriers.add(carrier + "@model" + model);
            }
        }
        return out;
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        indexItems();
        System.out.println("worn models mapping to a weapon struct = " + STRUCTS_BY_MODEL.size());

        // ---------------- part 1: calibration ----------------
        int npcs = com.rs.utils.Utils.getNPCDefinitionsSize();
        int withBoth = 0, agree = 0, disagree = 0, ambiguous = 0;
        PrintWriter cal = new PrintWriter(args[1], "ISO-8859-1");
        cal.println("# stream npcanim2 calibration: every attackable 950 definition carrying BOTH parameter 2816");
        cal.println("# (the weapon-family struct) AND a worn weapon model. 'modelAttacks' is the set of 2914");
        cal.println("# sequences the creature's own models resolve to; 'paramAttack' is the one 2816 publishes.");
        cal.println("npcId\tname\tparamStruct\tparamAttack\tmodelStructs\tmodelAttacks\tverdict\tcarriers");
        for (int id = 0; id < npcs; id++) {
            NPCDefinitions d;
            try { d = NPCDefinitions.getNPCDefinitions(id); } catch (RuntimeException broken) { continue; }
            if (!attackable(d)) continue;
            Integer struct = npcParam(d, P_WEAPON_STRUCT);
            if (struct == null) continue;
            Integer paramAttack = structParam(struct.intValue(), P_ATTACK_SEQ);
            if (paramAttack == null) continue;
            ModelWeapon model = fromModels(d);
            if (model.attacks.isEmpty()) continue;
            withBoth++;
            String verdict;
            if (model.attacks.size() > 1) { verdict = "AMBIGUOUS"; ambiguous++; }
            else if (model.attacks.first().intValue() == paramAttack.intValue()) { verdict = "AGREE"; agree++; }
            else { verdict = "DISAGREE"; disagree++; }
            cal.println(id + "\t" + d.name + "\t" + struct + "\t" + paramAttack + "\t" + model.structs
                    + "\t" + model.attacks + "\t" + verdict + "\t" + model.carriers);
        }
        cal.println("# carrying both routes: " + withBoth + "   AGREE " + agree + "   DISAGREE " + disagree
                + "   AMBIGUOUS (model names >1 attack sequence) " + ambiguous);
        cal.close();
        System.out.println("calibration: both=" + withBoth + " agree=" + agree + " disagree=" + disagree
                + " ambiguous=" + ambiguous);

        // ---------------- part 2: placed census ----------------
        Map<Integer, Integer> placements = new TreeMap<Integer, Integer>();
        File resources = new File("resources/native950");
        File[] tables = resources.listFiles();
        if (tables != null) for (File table : tables) {
            if (!table.getName().endsWith("-npcs-950.tsv")) continue;
            readTable(table, placements);
        }
        readSpawns(new File("data/npcs/spawns.json"), placements);

        List<Object[]> rows = new ArrayList<Object[]>();
        Map<Integer, String> names = new LinkedHashMap<Integer, String>();
        int placedIds = 0, placedAttackable = 0, fighting = 0, animating = 0, silent = 0;
        int silentPlacements = 0, animatingPlacements = 0;
        for (Map.Entry<Integer, Integer> entry : placements.entrySet()) {
            int id = entry.getKey().intValue();
            int count = entry.getValue().intValue();
            placedIds++;
            NPCDefinitions d;
            try { d = NPCDefinitions.getNPCDefinitions(id); } catch (RuntimeException broken) { continue; }
            if (!attackable(d)) continue;
            placedAttackable++;
            Native950NpcCombatCatalog.Resolution resolution;
            try { resolution = Native950NpcCombatCatalog.inspectRunningCache(id); }
            catch (RuntimeException broken) { continue; }
            String refusal = resolution.profile == null
                    ? (resolution.reason == null ? "refused" : resolution.reason) : "";
            int effectiveAttack = resolution.profile == null ? -1 : resolution.profile.attackAnimation();
            Integer struct = npcParam(d, P_WEAPON_STRUCT);
            Integer paramAttack = struct == null ? null : structParam(struct.intValue(), P_ATTACK_SEQ);
            Integer paramBlock = struct == null ? null : structParam(struct.intValue(), P_BLOCK_SEQ);
            ModelWeapon model = fromModels(d);
            names.put(Integer.valueOf(id), d.name == null ? "?" : d.name.trim());
            if (resolution.profile != null) {
                fighting++;
                if (effectiveAttack >= 0) { animating++; animatingPlacements += count; }
                else { silent++; silentPlacements += count; }
            }
            rows.add(new Object[] { Integer.valueOf(count), Integer.valueOf(id), d.name,
                    resolution.profile == null ? "-" : styleName(resolution.profile.attackStyle),
                    Integer.valueOf(effectiveAttack), struct, paramAttack, paramBlock,
                    model.structs.isEmpty() ? "-" : model.structs.toString(),
                    model.attacks.isEmpty() ? "-" : model.attacks.toString(),
                    model.carriers.isEmpty() ? "-" : model.carriers.toString(), refusal });
        }
        Collections.sort(rows, new Comparator<Object[]>() {
            @Override public int compare(Object[] a, Object[] b) {
                int byCount = ((Integer) b[0]).intValue() - ((Integer) a[0]).intValue();
                return byCount != 0 ? byCount : ((Integer) a[1]).intValue() - ((Integer) b[1]).intValue();
            }
        });
        PrintWriter out = new PrintWriter(args[2], "ISO-8859-1");
        out.println("# stream npcanim2: every PLACED attackable creature, ranked by placement count, with the");
        out.println("# attack sequence the engine would actually play today (effectiveAttack, -1 = stands rigid),");
        out.println("# and both cache routes to a weapon family: parameter 2816 and the creature's worn models.");
        out.println("# placed ids of every kind: " + placedIds + "   placed attackable: " + placedAttackable);
        out.println("# of those the catalogue gives a profile: " + fighting
                + "   animating today: " + animating + " (" + animatingPlacements + " placements)"
                + "   silent: " + silent + " (" + silentPlacements + " placements)");
        out.println("placements\tnpcId\tname\tstyle\teffectiveAttack\tparamStruct\tparamAttack\tparamBlock"
                + "\tmodelStructs\tmodelAttacks\tmodelCarriers\trefusal");
        for (Object[] row : rows) {
            StringBuilder line = new StringBuilder();
            for (int i = 0; i < row.length; i++) {
                if (i > 0) line.append('\t');
                line.append(row[i] == null ? "-" : String.valueOf(row[i]));
            }
            out.println(line);
        }
        out.close();
        System.out.println("placedIds=" + placedIds + " placedAttackable=" + placedAttackable
                + " fighting=" + fighting + " animating=" + animating + "/" + animatingPlacements
                + " silent=" + silent + "/" + silentPlacements);

        // The headline the round is judged on: silent placed fighters that a cache route could fix.
        int fixableIds = 0, fixablePlacements = 0;
        for (Object[] row : rows) {
            if (((Integer) row[4]).intValue() >= 0) continue;          // already animates
            if ("-".equals(row[3])) continue;                           // no profile: cannot animate anyway
            boolean hasParam = row[6] != null && !"-".equals(String.valueOf(row[6]));
            boolean hasModel = !"-".equals(row[9]) && String.valueOf(row[9]).indexOf(',') < 0;
            if (!hasParam && !hasModel) continue;
            fixableIds++; fixablePlacements += ((Integer) row[0]).intValue();
        }
        System.out.println("silent fighters a cache route could source: " + fixableIds + " ids / "
                + fixablePlacements + " placements");
    }

    static String styleName(int style) {
        if (style == Native950CombatStyles.RANGED) return "RANGED";
        if (style == Native950CombatStyles.MAGIC) return "MAGIC";
        if (style == Native950CombatStyles.MELEE) return "MELEE";
        return "style" + style;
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
