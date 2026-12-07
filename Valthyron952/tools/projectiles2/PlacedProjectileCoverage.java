package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;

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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Stream projectiles2 (TOP50 round 4). Answers the coverage question in the terms a player
 * experiences it: of the creatures that are actually PLACED in this server's world, how many can
 * fight at range at all, and how many of those now show a projectile.
 *
 * <p>The denominator is not "creatures with a RANGE/MAGE row in combatDefs.json" - that counts
 * creatures the combat catalogue refuses and never builds a profile for. It is the set of placed
 * ids for which {@link Native950NpcCombatCatalog#inspectRunningCache(int)} actually produces a
 * profile whose style is RANGED or MAGIC, i.e. the creatures that really do attack from seven
 * tiles in the live game.</p>
 *
 * <p>Placements are counted from every {@code resources/native950/*-npcs-950.tsv} table plus
 * {@code data/npcs/spawns.json}, the two sources the world population reads.</p>
 *
 * <p><b>The count is an UPPER BOUND.</b> In a region a city or dungeon table takes over, the two
 * sources are alternatives rather than additions - {@link Native950Cities#suppresses} refuses every
 * legacy {@code spawns.json} row there, and with the overlay off the table's own rows are the ones
 * that do not place - so a creature listed in both is counted twice. Measured on this tree: 254 of
 * the 1,366 ranged/magic placements are legacy rows inside one of the 120 regions a city or dungeon
 * table owns, and the four elemental wizards 2709-2712 are counted as eight when the world holds
 * four. Applying the suppression per region would make this exact; it is deliberately not done here
 * because the figure is used to RANK the remaining groups, which the double count does not change.</p>
 *
 * <p>Read-only: boots the flat cache, writes one report, opens no world and no session.</p>
 *
 * Usage: PlacedProjectileCoverage &lt;cache&gt; &lt;out.txt&gt;
 */
public final class PlacedProjectileCoverage {
    private PlacedProjectileCoverage() { }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) throw new IllegalArgumentException("Usage: PlacedProjectileCoverage <cache> <out.txt>");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Map<Integer, Integer> placements = new TreeMap<Integer, Integer>();
        File resources = new File("resources/native950");
        File[] tables = resources.listFiles();
        if (tables != null) for (File table : tables) {
            if (!table.getName().endsWith("-npcs-950.tsv")) continue;
            readTable(table, placements);
        }
        readSpawns(new File("data/npcs/spawns.json"), placements);

        List<int[]> ranged = new ArrayList<int[]>();   // {placements, npcId, style, hasProjectile}
        Map<Integer, String> names = new LinkedHashMap<Integer, String>();
        int placedIds = 0, placedTotal = 0;
        for (Map.Entry<Integer, Integer> entry : placements.entrySet()) {
            placedIds++; placedTotal += entry.getValue().intValue();
            int id = entry.getKey().intValue();
            Native950NpcCombatCatalog.Resolution resolution;
            try { resolution = Native950NpcCombatCatalog.inspectRunningCache(id); }
            catch (RuntimeException broken) { continue; }
            if (resolution.profile == null) continue;
            int style = resolution.profile.attackStyle;
            if (style != Native950CombatStyles.RANGED && style != Native950CombatStyles.MAGIC) continue;
            NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(id);
            names.put(Integer.valueOf(id), definition == null || definition.name == null ? "?" : definition.name.trim());
            ranged.add(new int[] { entry.getValue().intValue(), id, style,
                    resolution.profile.attackProjectile() > 0 ? resolution.profile.attackProjectile() : 0 });
        }
        Collections.sort(ranged, new Comparator<int[]>() {
            @Override public int compare(int[] a, int[] b) { return b[0] != a[0] ? b[0] - a[0] : a[1] - b[1]; }
        });

        PrintWriter out = new PrintWriter(args[1], "ISO-8859-1");
        out.println("# stream projectiles2 round 4: projectile coverage over the creatures this world actually places.");
        out.println("# placed ids (all kinds): " + placedIds + "   placements: " + placedTotal);
        int withIds = 0, withPlacements = 0, withoutIds = 0, withoutPlacements = 0, totalPlacements = 0;
        out.println("placements\tnpcId\tname\tstyle\tprojectile");
        for (int[] row : ranged) {
            totalPlacements += row[0];
            if (row[3] > 0) { withIds++; withPlacements += row[0]; } else { withoutIds++; withoutPlacements += row[0]; }
            out.println(row[0] + "\t" + row[1] + "\t" + names.get(Integer.valueOf(row[1]))
                    + "\t" + (row[2] == Native950CombatStyles.RANGED ? "RANGED" : "MAGIC")
                    + "\t" + (row[3] > 0 ? String.valueOf(row[3]) : "-"));
        }
        out.println("# placed creatures the catalogue gives a RANGED or MAGIC profile: " + ranged.size()
                + " ids over " + totalPlacements + " placements");
        out.println("# with a verified projectile:    " + withIds + " ids / " + withPlacements + " placements");
        out.println("# without a verified projectile: " + withoutIds + " ids / " + withoutPlacements + " placements");
        out.close();
        System.out.println("placedIds=" + placedIds + " placements=" + placedTotal
                + " rangedOrMagicIds=" + ranged.size() + " rangedOrMagicPlacements=" + totalPlacements
                + " withProjectileIds=" + withIds + " withProjectilePlacements=" + withPlacements
                + " withoutIds=" + withoutIds + " withoutPlacements=" + withoutPlacements);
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
                catch (NumberFormatException notARow) { /* header or comment */ }
            }
        } finally { reader.close(); }
    }

    /** The spawn file is a flat list of objects; only the npcId occurrences are needed here. */
    private static void readSpawns(File file, Map<Integer, Integer> placements) throws Exception {
        if (!file.isFile()) return;
        StringBuilder text = new StringBuilder();
        BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(file), Charset.forName("ISO-8859-1")));
        try {
            for (String line; (line = reader.readLine()) != null; ) text.append(line).append('\n');
        } finally { reader.close(); }
        String body = text.toString();
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("\"npcId\"\\s*:\\s*(-?\\d+)").matcher(body);
        while (matcher.find()) add(placements, Integer.parseInt(matcher.group(1)));
    }

    private static void add(Map<Integer, Integer> placements, int id) {
        if (id < 0) return;
        Integer key = Integer.valueOf(id);
        Integer previous = placements.get(key);
        placements.put(key, Integer.valueOf(previous == null ? 1 : previous.intValue() + 1));
    }
}
