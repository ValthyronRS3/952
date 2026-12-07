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
 * Per-creature RS3 wiki corrections for the authored {@code data/npcs/combatDefs.json} /
 * {@code npcstats.json} rows the catalogue admits: life points, attack style, the aggression flag,
 * the melee maximum hit, and the wiki's "never become tolerant" set.
 *
 * <p>The previous pass (<i>reports/top50-combatdata-2026-09-20.md</i>) measured the damage but did
 * not repair it: over the 352 ranged/magic rows with a wiki row, the authored life points agreed
 * with the wiki for 81, the style for 296 and the aggression flag for 272, and the 1,561
 * authored-unit melee rows kept a maximum hit the wiki contradicts. Those disagreements are listed
 * per row in {@code reports/top50-combatdata-rangedmagic-audit-2026-09-20.tsv}; this table fixes
 * them one row at a time.</p>
 *
 * <p><b>Nothing here is applied on the wiki's word alone.</b> Every row had to survive three gates
 * when {@code tools/combat2/build_rows.py} generated it, and survives a fourth at runtime:</p>
 * <ol>
 *   <li>exactly one {@code infobox_monster} bucket row claims that NPC id - a creature with several
 *       wiki versions sharing one id is refused, because the pin ids inside wiki map tables can be
 *       stale and identity has to come from the infobox;</li>
 *   <li>that row's {@code armour} equals the definition's cache param 2865 and its
 *       {@code combat_level} equals the definition's combat level. The wiki armour field and the
 *       cache param are the same number, so this is the cache corroborating the wiki row - the
 *       identity guard {@link Native950MeleeTrainingNpcs} already uses;</li>
 *   <li>the melee maximum hit is taken from the <i>cache's own</i> melee max-hit store (param 641,
 *       life points x10) and only where the wiki figure independently agrees with it to the wiki's
 *       rounding. Two sources or nothing; there is no blanket rescale of legacy data;</li>
 *   <li>{@link #match} re-checks the armour rating and combat level against the live definition on
 *       every resolve, and {@link #verifyCacheBindings()} re-hashes every listed definition once per
 *       cache. A changed or re-used id silently falls back to the authored row.</li>
 * </ol>
 *
 * <p>The <b>style</b> correction stays one-directional: only RANGE/MAGE rows the wiki calls melee
 * are demoted, because {@link Native950NpcCombatProfile#attackStyle} selects the attack <i>reach</i>
 * (one tile for melee, seven otherwise) and a demotion only ever shortens it. Promoting a melee row
 * would hand a giant spider a seven-tile reach, and nothing on this revision publishes a
 * per-creature reach.</p>
 *
 * <p>The wiki's {@code primary_attack_style} is not a reach at all, it is the combat-triangle
 * <b>damage type</b> - RS3 giant spiders and scorpions deal Ranged-typed damage and ghosts deal
 * Magic-typed damage while all of them still walk up and bite. Round 2 splits the two: the
 * {@code damageType} column promotes {@link Native950NpcCombatProfile#damageType} while the reach
 * stays exactly what the authored row shipped. A promotion needs the same two independent sources
 * the melee maximum hit needs - the wiki's damage type <i>and</i> the cache's own combat class
 * (param 26, pinned and re-checked) - and is skipped when the authored Ranged/Magic level it would
 * attack with is zero, so it can never drop a creature out of the catalogue. The handful that fail
 * those gates are listed in {@code reports/r2-combat2-refusals.tsv}; every promotion is listed with
 * its evidence in {@code reports/r2-combat2-damagetype.tsv}.</p>
 *
 * <p>Table: {@code resources/native950/combat2-rows-950.tsv} (wiki page per row).
 * Pins: {@code resources/native950/combat2-950.properties}.</p>
 */
public final class Native950CombatRowCorrections {

    /** One corrected creature. A field is "absent" when the generator found nothing to correct. */
    public static final class Row {
        public final int npcId, armour, combatLevel;
        /** Displayed life points, or 0 when the authored value stands. */
        public final int lifePoints;
        /** Corrected {@link Native950CombatStyles} constant, or -1. */
        public final int style;
        /** Corrected aggression flag, or null when the authored flag stands. */
        public final Boolean aggressive;
        /** Wiki melee maximum hit in life points, or 0; {@link #param641} is the cache store for it. */
        public final int meleeMaxHit, param641;
        /**
         * Corrected combat-triangle damage type ({@link Native950CombatStyles}), or -1. Never the
         * reach: the creature keeps the authored row's attack style, and so its reach.
         */
        public final int damageType;
        /** Cache param 26 (combat class) that corroborated {@link #damageType}, or -1. */
        public final int combatClass;
        /**
         * The style the authored row shipped with, and so the reach the creature keeps: a damage
         * type correction must never move it. MELEE reaches one tile, RANGE/MAGE seven.
         */
        public final int authoredStyle;
        public final String name, wikiPage, tolerancePage;
        Row(int npcId, String name, int lifePoints, int style, Boolean aggressive, int meleeMaxHit,
                int param641, int armour, int combatLevel, String wikiPage, String tolerancePage,
                int damageType, int combatClass, int authoredStyle) {
            this.npcId = npcId; this.name = name; this.lifePoints = lifePoints; this.style = style;
            this.aggressive = aggressive; this.meleeMaxHit = meleeMaxHit; this.param641 = param641;
            this.armour = armour; this.combatLevel = combatLevel; this.wikiPage = wikiPage;
            this.tolerancePage = tolerancePage; this.damageType = damageType; this.combatClass = combatClass;
            this.authoredStyle = authoredStyle;
        }
        /** The reach class this creature ends up with: the demotion when there is one, else authored. */
        public int reachStyle() { return style >= 0 ? style : authoredStyle; }
        /** One tile for a melee-reach creature, the engine's ordinary seven otherwise. */
        public int reach() { return reachStyle() == Native950CombatStyles.MELEE ? 1 : 7; }
        /** Engine health is one tenth of the displayed life points. */
        public int engineHitpoints() { return lifePoints / 10; }
        /**
         * Engine-HP melee maximum hit from the cache store: param 641 is life points x10 and the
         * wire carries engine HP x10, so param/100. Integer division floors, so the engine never
         * exceeds the retail figure.
         */
        public int engineMaxHit() { return param641 / 100; }
        /** True when the wiki places this creature in the never-become-tolerant set. */
        public boolean neverTolerant() { return !tolerancePage.isEmpty(); }
    }

    private static final Map<Integer, Row> ROWS;
    static {
        Map<Integer, Row> rows = new LinkedHashMap<Integer, Row>();
        try (InputStream in = Native950CombatRowCorrections.class
                .getResourceAsStream("/native950/combat2-rows-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing 950 combat row correction table");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isEmpty() || line.charAt(0) == '#' || line.startsWith("id\t")) continue;
                String[] p = line.split("\t", -1);
                if (p.length != 14) throw new IllegalStateException("Malformed combat row correction: " + line);
                int style = styleConstant(p[4]);
                int damageType = styleConstant(p[12]);
                Boolean aggressive = p[5].isEmpty() ? null
                        : "true".equals(p[5]) ? Boolean.TRUE : "false".equals(p[5]) ? Boolean.FALSE : null;
                if (!p[5].isEmpty() && aggressive == null)
                    throw new IllegalStateException("Invalid aggression flag: " + line);
                // A damage type is only ever a ranged or magic promotion, and is worthless without
                // the cache combat class that corroborated it: the pair travels together or not at all.
                if ((damageType >= 0) != (!p[13].isEmpty())
                        || damageType == Native950CombatStyles.MELEE)
                    throw new IllegalStateException("Invalid damage type correction: " + line);
                int authoredStyle = styleConstant(p[2]);
                if (authoredStyle < 0) throw new IllegalStateException("Missing authored style: " + line);
                Row row = new Row(Integer.parseInt(p[0]), p[1], number(p[3]), style, aggressive,
                        number(p[6]), number(p[7]), number(p[8]), number(p[9]), p[10], p[11],
                        damageType, p[13].isEmpty() ? -1 : Integer.parseInt(p[13]), authoredStyle);
                if (row.damageType >= 0 && row.combatClass != cacheCombatClass(row.damageType))
                    throw new IllegalStateException("Damage type does not match its combat class: " + line);
                // A demotion and a promotion are mutually exclusive by construction: the wiki types
                // the damage once, and MELEE is a style correction while RANGE/MAGE is a damage type.
                if (row.damageType >= 0 && row.style >= 0)
                    throw new IllegalStateException("A row cannot both demote the style and retype the damage: " + line);
                // armour -1 marks a row that carries only the never-tolerant flag: the definition
                // has no armour rating to guard on, so match(...) refuses it for combat fields.
                if (style == -2 || damageType == -2 || authoredStyle == -2
                        || row.npcId < 0 || row.lifePoints < 0 || row.lifePoints > 100000000
                        || row.meleeMaxHit < 0 || row.param641 < 0 || row.armour < -1 || row.combatLevel < -1
                        || row.name.isEmpty() || (row.lifePoints > 0 && row.lifePoints < 10)
                        || (row.meleeMaxHit > 0) != (row.param641 > 0)
                        || (row.param641 > 0 && row.engineMaxHit() < 1))
                    throw new IllegalStateException("Invalid combat row correction: " + line);
                if (rows.put(row.npcId, row) != null)
                    throw new IllegalStateException("Duplicate combat row correction: " + row.npcId);
            }
        } catch (IOException broken) { throw new ExceptionInInitializerError(broken); }
        ROWS = Collections.unmodifiableMap(rows);
    }

    private static int number(String text) { return text.isEmpty() ? 0 : Integer.parseInt(text); }

    private static int styleConstant(String text) {
        return text.isEmpty() ? -1 : "MELEE".equals(text) ? Native950CombatStyles.MELEE
                : "RANGE".equals(text) ? Native950CombatStyles.RANGED
                : "MAGE".equals(text) ? Native950CombatStyles.MAGIC : -2;
    }

    /** Cache param 26 values: 1 melee, 2 ranged, 3 magic (17 necromancy has no engine style). */
    static int cacheCombatClass(int style) {
        return style == Native950CombatStyles.MELEE ? 1 : style == Native950CombatStyles.RANGED ? 2
                : style == Native950CombatStyles.MAGIC ? 3 : -1;
    }

    private static Properties pins;
    private static Object verifiedStore;
    /** Counted, never thrown: a creature whose live definition no longer matches its corrected row. */
    private static volatile int staleMatches;

    private Native950CombatRowCorrections() { }

    public static Map<Integer, Row> rows() { return ROWS; }

    /** The raw row, ignoring the live cache. Use {@link #match} for anything that affects combat. */
    public static Row row(int npcId) { return ROWS.get(npcId); }

    /**
     * The correction for this creature, or null when there is none or the live definition no longer
     * carries the armour rating and combat level that corroborated the wiki row. A mismatch is
     * counted rather than thrown, so a newly placed creature degrades to its authored row instead
     * of taking the region drain down with it.
     */
    public static Row match(int npcId, Integer cacheArmour, int cacheCombatLevel) {
        Row row = ROWS.get(npcId);
        if (row == null) return null;
        if (row.armour >= 0 && cacheArmour != null && cacheArmour.intValue() == row.armour
                && cacheCombatLevel == row.combatLevel)
            return row;
        // A never-tolerant-only row has no combat corrections and nothing to guard: not a drift.
        if (row.armour >= 0) staleMatches++;
        return null;
    }

    /** Creatures the wiki says never become tolerant ("Aggressiveness"); see the table's last column. */
    public static boolean neverTolerant(int npcId) {
        Row row = ROWS.get(npcId);
        return row != null && row.neverTolerant();
    }

    /** How many resolves fell back to the authored row because the live definition had drifted. */
    public static int staleMatches() { return staleMatches; }

    /** Every corrected definition must still be the pinned file and still report its armour and level. */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("950 combat row corrections require the paired read-only cache");
        if (verifiedStore == Cache.STORE) return;
        if (pins == null) {
            Properties loaded = new Properties();
            try (InputStream in = Native950CombatRowCorrections.class
                    .getResourceAsStream("/native950/combat2-950.properties")) {
                if (in == null) throw new IllegalStateException("Missing combat2-950 pins");
                loaded.load(in);
            } catch (IOException broken) { throw new IllegalStateException(broken); }
            pins = loaded;
        }
        if (pins.size() != ROWS.size())
            throw new IllegalStateException("combat2-950 pins do not match the corrected rows");
        for (Row row : ROWS.values()) {
            String expected = pins.getProperty("npc." + row.npcId);
            if (expected == null) throw new IllegalStateException("Missing combat2-950 pin for " + row.npcId);
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(row.npcId >>> 7, row.npcId & 127);
            if (raw == null || !expected.equals(hash(raw)))
                throw new IllegalStateException("Changed 950 corrected definition " + row.npcId);
            NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(row.npcId);
            if (definition == null || definition.name == null || !definition.name.trim().equals(row.name))
                throw new IllegalStateException("Renamed 950 corrected NPC " + row.npcId);
            if (row.combatLevel >= 0 && definition.combatLevel != row.combatLevel)
                throw new IllegalStateException("950 corrected NPC " + row.npcId + " level changed");
            if (row.armour >= 0) requireParam(definition, row.npcId, 2865, row.armour);
            if (row.param641 > 0) requireParam(definition, row.npcId, 641, row.param641);
            // The cache's own combat class is the second source behind every damage-type promotion;
            // if it moves, the promotion has lost half its evidence.
            if (row.combatClass >= 0) requireParam(definition, row.npcId, 26, row.combatClass);
        }
        verifiedStore = Cache.STORE;
    }

    private static void requireParam(NPCDefinitions definition, int npcId, int key, int expected) {
        Object value = definition.clientScriptData == null ? null : definition.clientScriptData.get(key);
        if (!(value instanceof Integer) || ((Integer) value).intValue() != expected)
            throw new IllegalStateException("950 corrected NPC " + npcId + " param " + key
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
