package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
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
 * The {@code data/npcs/combatDefs.json} rows whose {@code maxHit} is authored in <b>displayed
 * life-point units</b> (the RS3 wiki max hit), unlike every other legacy row, which is in the
 * engine's old-HP units. This is the #11 "max-hit unit defect": {@code Native950MeleeCombat}
 * treated every {@code profile.maxHit} as engine HP and rolled it through the classic old-HP
 * chain ({@code maxHit/10}, then {@code x10}), so the Feral dinosaur's 1224 (its wiki max hit in
 * life points) produced hits of up to 1220 engine HP - 12,200 displayed life points - instead of
 * the wiki's 1,224.
 *
 * <p>The unit is a property of the row's <i>source</i>, never of its magnitude: a row is
 * normalised only when it is declared here. {@link Native950NpcCombatCatalog} takes the engine max
 * hit for a declared row from the cache's own max-hit store - NPC client-script param 641 (melee),
 * 643 (ranged) or 965 (magic), each the wiki max hit times ten - divides by a hundred to reach
 * engine HP, and marks the profile {@code exactMaxHit} so the combat loop rolls it directly.
 * Legacy rows and the Restless Ghost warlock adapter are untouched. Where the cache value is
 * unusable the row says {@code source=wiki} and the authored life-point figure is divided by ten.
 *
 * <p>Rows live in {@code resources/native950/combatdata-rows-950.tsv} (with the wiki page each
 * number came from and the cache/wiki disagreements recorded); the definition pins live in
 * {@code combatdata-950.properties}. {@link #verifyCacheBindings()} re-hashes every declared
 * definition and re-reads params 14, 26 and the source param before any row is used.
 */
public final class Native950CombatDataRows {

    /** One declared life-point-unit row. */
    public static final class Row {
        public final int npcId, style, sourceParam, paramValue, attackTicks14, combatClass26;
        public final int authoredLifePoints, wikiMaxHit, wikiLifePoints, wikiLevel;
        public final String name, wikiPage;
        Row(int npcId, String name, int style, int sourceParam, int paramValue, int attackTicks14, int combatClass26,
                int authoredLifePoints, int wikiMaxHit, int wikiLifePoints, int wikiLevel, String wikiPage) {
            this.npcId = npcId; this.name = name; this.style = style; this.sourceParam = sourceParam;
            this.paramValue = paramValue; this.attackTicks14 = attackTicks14; this.combatClass26 = combatClass26;
            this.authoredLifePoints = authoredLifePoints; this.wikiMaxHit = wikiMaxHit;
            this.wikiLifePoints = wikiLifePoints; this.wikiLevel = wikiLevel; this.wikiPage = wikiPage;
        }
        /** True when the engine value comes from a cache param (641/643/965); false for {@code source=wiki}. */
        public boolean fromCache() { return sourceParam > 0; }
        /**
         * Engine-HP max hit: the largest hit not exceeding the retail figure. A cache param is
         * life points x10, so param/100; a wiki figure is life points, so lp/10. Integer division
         * floors, so a 1224-LP max hit lands as 122 engine HP (1,220 displayed), never above.
         */
        public int engineMaxHit() { return fromCache() ? paramValue / 100 : authoredLifePoints / 10; }
        /** The displayed life points a maximum hit lands as on the client (engine HP x10). */
        public int displayedMaxHit() { return engineMaxHit() * 10; }
    }

    private static final Map<Integer, Row> ROWS;
    static {
        Map<Integer, Row> rows = new LinkedHashMap<Integer, Row>();
        try (InputStream in = Native950CombatDataRows.class.getResourceAsStream("/native950/combatdata-rows-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing 950 combat data row table");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isEmpty() || line.charAt(0) == '#' || line.startsWith("id\t")) continue;
                String[] p = line.split("\t", -1);
                if (p.length != 12) throw new IllegalStateException("Malformed combat data row: " + line);
                int style = "MELEE".equals(p[2]) ? Native950CombatStyles.MELEE : "RANGE".equals(p[2]) ? Native950CombatStyles.RANGED
                        : "MAGE".equals(p[2]) ? Native950CombatStyles.MAGIC : -1;
                int source = "wiki".equals(p[3]) ? 0 : Integer.parseInt(p[3]);
                Row row = new Row(Integer.parseInt(p[0]), p[1], style, source, Integer.parseInt(p[4]), Integer.parseInt(p[5]),
                        Integer.parseInt(p[6]), Integer.parseInt(p[7]), Integer.parseInt(p[8]), Integer.parseInt(p[9]),
                        Integer.parseInt(p[10]), p[11]);
                int expectedParam = style == Native950CombatStyles.MELEE ? 641 : style == Native950CombatStyles.RANGED ? 643 : 965;
                if (style < 0 || (source != 0 && source != expectedParam) || row.npcId < 0 || row.paramValue < 0
                        || row.paramValue > 10000000 || row.attackTicks14 < 1 || row.attackTicks14 > 100
                        || row.combatClass26 < 0 || row.authoredLifePoints < 10 || row.authoredLifePoints > 1000000
                        || row.wikiMaxHit < 0 || row.wikiLifePoints < 10 || row.wikiLevel < 0 || row.name.isEmpty()
                        || row.engineMaxHit() < 1)
                    throw new IllegalStateException("Invalid combat data row: " + line);
                if (rows.put(row.npcId, row) != null) throw new IllegalStateException("Duplicate combat data row: " + row.npcId);
            }
        } catch (IOException broken) { throw new ExceptionInInitializerError(broken); }
        ROWS = Collections.unmodifiableMap(rows);
    }

    private static Properties pins;
    private static Object verifiedStore;

    private Native950CombatDataRows() { }

    public static Map<Integer, Row> rows() { return ROWS; }

    /** The declared row, or null: this NPC's combatDefs.json max hit is in engine units like every legacy row. */
    public static Row row(int npcId) { return ROWS.get(npcId); }

    /** True when this NPC's combatDefs.json max hit is in displayed life-point units. */
    public static boolean isDeclared(int npcId) { return ROWS.containsKey(npcId); }

    /** Every declared definition must still be the pinned file and still report its params 14/26 and max-hit store. */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("950 combat data rows require the paired read-only cache");
        if (verifiedStore == Cache.STORE) return;
        if (pins == null) {
            Properties loaded = new Properties();
            try (InputStream in = Native950CombatDataRows.class.getResourceAsStream("/native950/combatdata-950.properties")) {
                if (in == null) throw new IllegalStateException("Missing combatdata-950 pins");
                loaded.load(in);
            } catch (IOException broken) { throw new IllegalStateException(broken); }
            pins = loaded;
        }
        if (pins.size() != ROWS.size())
            throw new IllegalStateException("combatdata-950 pins do not match the declared rows");
        for (Row row : ROWS.values()) {
            String expected = pins.getProperty("npc." + row.npcId);
            if (expected == null) throw new IllegalStateException("Missing combatdata-950 pin for " + row.npcId);
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(row.npcId >>> 7, row.npcId & 127);
            if (raw == null || !expected.equals(hash(raw)))
                throw new IllegalStateException("Changed 950 combat data definition " + row.npcId);
            NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(row.npcId);
            if (definition == null || definition.name == null || !definition.name.trim().equals(row.name))
                throw new IllegalStateException("Renamed 950 combat data NPC " + row.npcId);
            if (definition.combatLevel != row.wikiLevel)
                throw new IllegalStateException("950 combat data NPC " + row.npcId + " level changed");
            requireParam(definition, row.npcId, 14, row.attackTicks14);
            requireParam(definition, row.npcId, 26, row.combatClass26);
            if (row.fromCache()) requireParam(definition, row.npcId, row.sourceParam, row.paramValue);
        }
        verifiedStore = Cache.STORE;
    }

    private static void requireParam(NPCDefinitions definition, int npcId, int key, int expected) {
        Object value = definition.clientScriptData == null ? null : definition.clientScriptData.get(key);
        if (!(value instanceof Integer) || (Integer) value != expected)
            throw new IllegalStateException("950 combat data NPC " + npcId + " param " + key
                    + " changed; expected " + expected + " got " + value);
    }

    private static String hash(byte[] data) {
        try {
            StringBuilder out = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) out.append(String.format("%02x", b & 255));
            return out.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
}
