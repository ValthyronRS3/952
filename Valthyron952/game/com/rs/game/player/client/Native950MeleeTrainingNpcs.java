package com.rs.game.player.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * RuneScape Wiki life points and Defence levels for the creatures the melee training guides name.
 *
 * <p>The 950 cache does not store a creature's life points or Defence level - it stores the armour
 * rating (param 2865), accuracy (29) and maximum hit (641) only - so the server has always taken
 * those two numbers from the authored {@code combatDefs.json} / {@code npcstats.json} rows, which
 * disagree with the wiki. Combat experience is life points / 20 (Experience, Combat experience) and
 * hit chance divides by armour + f(Defence) (Hit chance), so both wrong numbers show up directly in
 * training. This table restores the wiki values.</p>
 *
 * <p>Each row was matched to its cache identity by param 2865, which equals the wiki {@code armour}
 * field exactly, and a row is only applied when the live definition still reports that value, so a
 * changed or re-used NPC id silently falls back to the authored stats. Rows come from the December
 * 2024 revisions of each monster page, the era of this cache.</p>
 */
public final class Native950MeleeTrainingNpcs {
    private static final Map<Integer, Row> ROWS;

    static {
        Map<Integer, Row> rows = new LinkedHashMap<Integer, Row>();
        try (InputStream in = Native950MeleeTrainingNpcs.class
                .getResourceAsStream("/native950/melee-training-npcs-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing 950 melee training creature table");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isEmpty() || line.charAt(0) == '#' || line.startsWith("id\t")) continue;
                String[] parts = line.split("\t", -1);
                // The seventh column is optional: it is the wiki's own published `experience`
                // field, present only where it disagrees with lifepoints/20 (see the TSV header).
                if (parts.length != 6 && parts.length != 7)
                    throw new IllegalStateException("Malformed training creature row: " + line);
                double published = parts.length == 7 && !parts[6].isEmpty()
                        ? Double.parseDouble(parts[6]) : 0.0D;
                Row row = new Row(Integer.parseInt(parts[0]), parts[1], Integer.parseInt(parts[2]),
                        Integer.parseInt(parts[3]), Integer.parseInt(parts[4]), parts[5], published);
                if (row.lifePoints < 10 || row.lifePoints % 10 != 0 || row.defence < 1 || row.defence > 200
                        || row.armour < 0 || row.publishedExperience < 0 || row.publishedExperience > 100000)
                    throw new IllegalStateException("Invalid training creature row: " + line);
                if (rows.put(row.npcId, row) != null)
                    throw new IllegalStateException("Duplicate training creature row: " + row.npcId);
            }
        } catch (IOException broken) { throw new ExceptionInInitializerError(broken); }
        ROWS = Collections.unmodifiableMap(rows);
    }

    private Native950MeleeTrainingNpcs() { }

    public static Map<Integer, Row> rows() { return ROWS; }

    /** Every listed creature must still be the pinned definition and still report its armour rating. */
    public static void verifyCacheBindings() {
        if (com.rs.cache.Cache.STORE == null || !com.rs.cache.Cache.isFlatReadOnly())
            throw new IllegalStateException("950 melee training creatures require the paired read-only cache");
        for (Row row : ROWS.values()) {
            if (!Native950MeleeAssets.pin("npc." + row.npcId))
                throw new IllegalStateException("Changed 950 training creature definition " + row.npcId);
            com.rs.cache.loaders.NPCDefinitions definition =
                    com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(row.npcId);
            Object armour = definition == null || definition.clientScriptData == null ? null
                    : definition.clientScriptData.get(2865);
            if (!(armour instanceof Integer) || (Integer) armour != row.armour)
                throw new IllegalStateException("950 training creature " + row.npcId
                        + " no longer reports armour " + row.armour);
            if (definition.name == null || !definition.name.trim().equals(row.name))
                throw new IllegalStateException("Renamed 950 training creature " + row.npcId);
        }
    }

    /** The wiki row for this creature when the live definition still reports its armour rating. */
    public static Row match(int npcId, Integer cacheArmour) {
        Row row = ROWS.get(npcId);
        return row != null && cacheArmour != null && cacheArmour == row.armour ? row : null;
    }

    /**
     * The whole-kill combat experience the wiki publishes for this creature, or 0 when the page
     * does not disagree with the derived lifepoints/20. Merge round 2: exactly one row uses it.
     */
    public static double publishedExperience(int npcId) {
        Row row = ROWS.get(npcId);
        if (row == null || row.publishedExperience <= 0) return 0.0D;
        com.rs.cache.loaders.NPCDefinitions definition =
                com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(npcId);
        Object armour = definition == null || definition.clientScriptData == null ? null
                : definition.clientScriptData.get(2865);
        // Same guard as match(...): a re-used or changed id falls back to the derived value.
        return (armour instanceof Integer) && (Integer) armour == row.armour ? row.publishedExperience : 0.0D;
    }

    public static final class Row {
        public final int npcId, lifePoints, defence, armour;
        public final String name, wikiVersion;
        /** The wiki's own `experience` field, or 0 when it equals lifepoints/20. */
        public final double publishedExperience;
        Row(int npcId, String name, int lifePoints, int defence, int armour, String wikiVersion,
                double publishedExperience) {
            this.npcId = npcId; this.name = name; this.lifePoints = lifePoints;
            this.defence = defence; this.armour = armour; this.wikiVersion = wikiVersion;
            this.publishedExperience = publishedExperience;
        }
        /** Engine health is one tenth of the displayed life points. */
        public int engineHitpoints() { return lifePoints / 10; }
        /** Combat experience the whole kill is worth (Experience, Combat experience). */
        public double combatExperience() {
            return publishedExperience > 0 ? publishedExperience : lifePoints / 20.0D;
        }
    }
}
