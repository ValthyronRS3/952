package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Stream combat2, round 2. One question, asked of the whole cache: does an NPC definition on this
 * revision carry a parameter that could be the creature's ATTACK PROJECTILE graphic?
 *
 * <p>The packet is derived (reports/r2-combat2-projanim-evidence.md); the only thing still missing
 * before a projectile can be emitted is a per-creature graphic id that this revision can be shown
 * to hold. The authored 910-era {@code combatDefs.json} carries an {@code attackProjectile} on
 * eleven rows, but a 910 id landing on a valid 950 graphic definition proves nothing - that is the
 * animation-family trap the brief forbids.</p>
 *
 * <p>So this probe measures a candidate the way param 641 was measured: it walks every NPC
 * definition, records every clientScriptData key, and splits each key's presence by the
 * definition's own combat class (param 26: 1 melee, 2 ranged, 3 magic, 17 necromancy). A parameter
 * that really held an attack projectile would appear on the ranged and magic creatures and be
 * absent from the melee ones, and every one of its values would resolve to a graphic definition.
 * The output is the elimination trail: for each key, how many definitions of each class carry it,
 * the value range, and how many values are ids the cache's graphic index actually defines.</p>
 *
 * <p>Writes nothing but its output file; no world, no session.</p>
 *
 * Usage: ProjectileParamScan &lt;cache&gt; &lt;out.tsv&gt;
 */
public final class ProjectileParamScan {
    private ProjectileParamScan() { }

    private static final class Key {
        int melee, ranged, magic, necro, other;
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        int integers, nonIntegers, graphicResolvable, inGraphicRange;
        final Set<Integer> sampleNpcs = new TreeSet<Integer>();
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) throw new IllegalArgumentException("Usage: ProjectileParamScan <cache> <out.tsv>");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int graphics = com.rs.utils.Utils.getGraphicDefinitionsSize();
        Map<Integer, Key> keys = new TreeMap<Integer, Key>();
        int scanned = 0, withClass = 0;
        for (int id = 0; id < 40000; id++) {
            NPCDefinitions definition;
            try { definition = NPCDefinitions.getNPCDefinitions(id); } catch (RuntimeException broken) { continue; }
            if (definition == null || definition.clientScriptData == null || definition.name == null) continue;
            if (!hasAttack(definition)) continue;
            scanned++;
            Object combatClass = definition.clientScriptData.get(26);
            int klass = combatClass instanceof Integer ? ((Integer) combatClass).intValue() : 0;
            if (klass != 0) withClass++;
            for (Map.Entry<Integer, Object> entry : definition.clientScriptData.entrySet()) {
                Key key = keys.get(entry.getKey());
                if (key == null) keys.put(entry.getKey(), key = new Key());
                if (klass == 1) key.melee++; else if (klass == 2) key.ranged++;
                else if (klass == 3) key.magic++; else if (klass == 17) key.necro++; else key.other++;
                if (key.sampleNpcs.size() < 4) key.sampleNpcs.add(id);
                if (!(entry.getValue() instanceof Integer)) { key.nonIntegers++; continue; }
                int value = ((Integer) entry.getValue()).intValue();
                key.integers++;
                key.min = Math.min(key.min, value); key.max = Math.max(key.max, value);
                if (value >= 0 && value < graphics) {
                    key.inGraphicRange++;
                    try {
                        if (com.rs.cache.loaders.GraphicDefinitions.getGraphicDefinitions(value) != null)
                            key.graphicResolvable++;
                    } catch (RuntimeException broken) { /* not a graphic */ }
                }
            }
        }
        PrintWriter out = new PrintWriter(new FileWriter(args[1]));
        try {
            out.println("# combat2 round 2: every NPC-definition parameter on this revision, split by the");
            out.println("# definition's own combat class (param 26), asked whether it could be an attack");
            out.println("# projectile graphic id. A projectile parameter would be carried by the ranged and");
            out.println("# magic creatures and absent from the melee ones, and every value would resolve to a");
            out.println("# graphic definition. Graphic index size on this cache: " + graphics + ".");
            out.println("# attackable NPC definitions scanned: " + scanned + " (" + withClass + " carry param 26)");
            out.println("param\tmelee\tranged\tmagic\tnecro\tnoClass\tintegers\tnonIntegers\tmin\tmax"
                    + "\tinGraphicRange\tresolvesToGraphic\tsampleNpcs");
            for (Map.Entry<Integer, Key> entry : keys.entrySet()) {
                Key k = entry.getValue();
                out.println(entry.getKey() + "\t" + k.melee + "\t" + k.ranged + "\t" + k.magic + "\t" + k.necro
                        + "\t" + k.other + "\t" + k.integers + "\t" + k.nonIntegers
                        + "\t" + (k.integers == 0 ? "-" : String.valueOf(k.min))
                        + "\t" + (k.integers == 0 ? "-" : String.valueOf(k.max))
                        + "\t" + k.inGraphicRange + "\t" + k.graphicResolvable + "\t" + k.sampleNpcs);
            }
        } finally { out.close(); }
        System.out.println("scanned " + scanned + " attackable NPC definitions, " + keys.size()
                + " distinct parameters -> " + args[1]);
    }

    private static boolean hasAttack(NPCDefinitions definition) {
        if (definition.menuOptions != null) for (String option : definition.menuOptions)
            if ("Attack".equalsIgnoreCase(option)) return true;
        return false;
    }
}
