package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.npc.combat.NPCCombatDefinition;
import com.rs.utils.data.parsers.npcs.pojos.NPCStats;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Stream {@code npcanim} (TOP50 round 4): combat and stat rows for PLACED creatures the inherited
 * {@code data/npcs/*.json} has neither for, so they stand inert where a player expects a fight.
 *
 * <p>{@code tools/npcanim/PlacedCreatureSweep.java} walked all 4,349 placed creature ids: 1,203
 * are attackable and 455 of those are refused by {@link Native950NpcCombatCatalog}, 317 of them
 * with "missing authored combat row". The live session log the user produced named three of them -
 * {@code NPC combat unavailable id=6050 / 6051 / 839}, all <b>Desert wolf</b>.</p>
 *
 * <p>A row is supplied only where the RS3 wiki publishes the creature's statistics <i>and</i> every
 * figure this table carries that the 950 cache also stores agrees with the cache:
 * {@link #verifyCacheBindings()} re-hashes each creature's raw definition and re-reads its name,
 * its combat level and parameters 14 (attack speed), 641 (melee max hit, life points x10) and
 * 2849-2852 (the four affinities) once per cache, so a wiki figure that disagrees with this
 * revision cannot ship silently and a moved definition loses the row instead of inventing a fight.
 * The wiki's accuracy and armour were checked against parameters 29 and 2865 by hand when the row
 * was authored (Desert wolf: 113 and 171, both agreeing) but they are <b>not</b> columns of this
 * table and are <b>not</b> re-checked at runtime - the catalogue reads both straight from the cache,
 * so there is no authored figure that could drift away from it.</p>
 *
 * <p>The engine max hit is taken from the cache's own store rather than from the wiki text, exactly
 * as {@link Native950CombatDataRows} does for a declared life-point row, and the profile is marked
 * {@code exactMaxHit}.</p>
 *
 * <p>Table: {@code resources/native950/npcanim-combat-rows-950.tsv}.
 * Pins: {@code resources/native950/npcanim-rows-950.properties}.</p>
 */
public final class Native950PlacedCombatRows {

    private Native950PlacedCombatRows() { }

    /** One supplied creature row. */
    public static final class Row {
        public final int npcId, level, lifePoints, attack, defence, ranged, magic;
        public final int maxHitLifePoints, param641, speed;
        public final int affWeakness, affMagic, affMelee, affRanged;
        public final boolean aggressive;
        public final String name, style, wikiPage;
        Row(int npcId, String name, String style, int level, int lifePoints, int attack, int defence,
                int ranged, int magic, int maxHitLifePoints, int param641, int speed, boolean aggressive,
                int affWeakness, int affMagic, int affMelee, int affRanged, String wikiPage) {
            this.npcId = npcId; this.name = name; this.style = style; this.level = level;
            this.lifePoints = lifePoints; this.attack = attack; this.defence = defence;
            this.ranged = ranged; this.magic = magic; this.maxHitLifePoints = maxHitLifePoints;
            this.param641 = param641; this.speed = speed; this.aggressive = aggressive;
            this.affWeakness = affWeakness; this.affMagic = affMagic; this.affMelee = affMelee;
            this.affRanged = affRanged; this.wikiPage = wikiPage;
        }
        /** Engine hit points; the wire and the client show ten times this as life points. */
        public int engineHitpoints() { return lifePoints / 10; }
        /** Engine max hit, from the cache's own melee store (life points x10), as a declared row does. */
        public int engineMaxHit() { return param641 / 100; }
    }

    private static final Map<Integer, Row> ROWS;
    static {
        Map<Integer, Row> rows = new LinkedHashMap<Integer, Row>();
        try (InputStream in = Native950PlacedCombatRows.class
                .getResourceAsStream("/native950/npcanim-combat-rows-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing 950 placed combat row table");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] p = line.split("\t", -1);
                if (p.length != 18) throw new IllegalStateException("Malformed 950 placed combat row: " + line);
                Row row = new Row(Integer.parseInt(p[0]), p[1], p[2], Integer.parseInt(p[3]),
                        Integer.parseInt(p[4]), Integer.parseInt(p[5]), Integer.parseInt(p[6]),
                        Integer.parseInt(p[7]), Integer.parseInt(p[8]), Integer.parseInt(p[9]),
                        Integer.parseInt(p[10]), Integer.parseInt(p[11]), "yes".equals(p[12]),
                        Integer.parseInt(p[13]), Integer.parseInt(p[14]), Integer.parseInt(p[15]),
                        Integer.parseInt(p[16]), p[17]);
                if (row.npcId <= 0 || row.name.isEmpty() || row.wikiPage.isEmpty()
                        || !("MELEE".equals(row.style) || "RANGE".equals(row.style) || "MAGE".equals(row.style))
                        || row.level <= 0 || row.lifePoints < 10 || row.lifePoints > 10000000
                        || row.attack <= 0 || row.defence <= 0 || row.ranged <= 0 || row.magic <= 0
                        || row.maxHitLifePoints <= 0 || row.param641 <= 0 || row.speed < 1 || row.speed > 100
                        || row.param641 != row.maxHitLifePoints * 10 || row.engineMaxHit() < 1
                        || row.engineHitpoints() < 1)
                    throw new IllegalStateException("Invalid 950 placed combat row: " + line);
                if (rows.put(Integer.valueOf(row.npcId), row) != null)
                    throw new IllegalStateException("Duplicate 950 placed combat row for " + row.npcId);
            }
        } catch (IOException broken) {
            throw new IllegalStateException(broken);
        }
        ROWS = Collections.unmodifiableMap(rows);
    }

    private static volatile Object verifiedStore;
    private static volatile Properties pins;

    /** Every supplied row, in table order. */
    public static Map<Integer, Row> rows() { return ROWS; }

    /** The supplied row for this creature, or null when none is authored here. */
    public static Row row(int npcId) { return ROWS.get(Integer.valueOf(npcId)); }

    /**
     * The combat definition for this creature when the inherited table has none, else
     * {@code inherited}. A row here NEVER overrides an inherited row: this table only fills holes.
     */
    public static NPCCombatDefinition combat(int npcId, NPCCombatDefinition inherited) {
        if (inherited != null) return inherited;
        Row row = ROWS.get(Integer.valueOf(npcId));
        if (row == null) return null;
        verifyCacheBindings();
        // The animation ids stay -1 here: the optional per-row attack/block animation is
        // Native950NpcAttackAnimations' business and is applied on the profile, not in this row.
        return new NPCCombatDefinition(row.engineHitpoints(), -1, -1, -1, row.speed, 1, 60,
                row.maxHitLifePoints, row.style, -1, -1, row.aggressive ? "AGGRESSIVE" : "PASSIVE");
    }

    /** The stat row for this creature when the inherited table has none, else {@code inherited}. */
    public static NPCStats stats(int npcId, NPCStats inherited) {
        if (inherited != null) return inherited;
        Row row = ROWS.get(Integer.valueOf(npcId));
        if (row == null) return null;
        verifyCacheBindings();
        return new NPCStats(row.attack, row.ranged, row.magic, row.defence,
                row.affWeakness, row.affMelee, row.affRanged, row.affMagic);
    }

    /**
     * Re-reads every creature this table supplies against the running cache: the raw index-18
     * definition against its pin, the name, the combat level, and parameters 14, 641, 2849, 2850,
     * 2851 and 2852. Any disagreement refuses the feature rather than fighting with numbers the
     * revision does not agree with.
     */
    public static synchronized void verifyCacheBindings() {
        if (ROWS.isEmpty()) return;
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("950 placed combat rows require the paired read-only cache");
        if (verifiedStore == Cache.STORE) return;
        if (pins == null) {
            Properties loaded = new Properties();
            try (InputStream in = Native950PlacedCombatRows.class
                    .getResourceAsStream("/native950/npcanim-rows-950.properties")) {
                if (in == null) throw new IllegalStateException("Missing npcanim-rows-950 pins");
                loaded.load(in);
            } catch (IOException broken) { throw new IllegalStateException(broken); }
            pins = loaded;
        }
        for (Row row : ROWS.values()) {
            String pin = pins.getProperty("npc." + row.npcId);
            if (pin == null) throw new IllegalStateException("Missing npcanim-rows-950 pin for NPC " + row.npcId);
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(row.npcId >>> 7, row.npcId & 127);
            if (raw == null || !pin.equals(hash(raw)))
                throw new IllegalStateException("Changed 950 placed-row creature definition " + row.npcId);
            NPCDefinitions npc = NPCDefinitions.getNPCDefinitions(row.npcId);
            if (npc == null || npc.name == null || !npc.name.trim().equals(row.name))
                throw new IllegalStateException("Renamed 950 placed-row creature " + row.npcId);
            if (npc.combatLevel != row.level)
                throw new IllegalStateException("950 creature " + row.npcId + " is level " + npc.combatLevel
                        + ", the wiki row says " + row.level);
            requireParam(row.npcId, npc, 14, row.speed);
            requireParam(row.npcId, npc, 641, row.param641);
            requireParam(row.npcId, npc, 2849, row.affWeakness);
            requireParam(row.npcId, npc, 2850, row.affMagic);
            requireParam(row.npcId, npc, 2851, row.affMelee);
            requireParam(row.npcId, npc, 2852, row.affRanged);
        }
        verifiedStore = Cache.STORE;
    }

    private static void requireParam(int npcId, NPCDefinitions npc, int key, int expected) {
        Object value = npc.clientScriptData == null ? null : npc.clientScriptData.get(Integer.valueOf(key));
        if (!(value instanceof Integer) || ((Integer) value).intValue() != expected)
            throw new IllegalStateException("950 creature " + npcId + " parameter " + key + " is "
                    + value + ", the wiki row says " + expected);
    }

    private static String hash(byte[] data) {
        try {
            StringBuilder out = new StringBuilder(64);
            for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) out.append(String.format("%02x", b & 255));
            return out.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
}
