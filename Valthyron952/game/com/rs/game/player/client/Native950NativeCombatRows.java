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
 * Stream {@code npccombat} (round 6): native, wiki-authored combat rows for placed creatures.
 *
 * <p>Two holes this closes (survey defects D5 and the data half of D3):</p>
 * <ul>
 *   <li>creatures a pinned wiki table places whose id the 910 data never described - the Lumbridge
 *       goblins 11232-11240, giant rats 20500/20501, giant spider 20499, swamp frogs 27733 - had no
 *       combat row at all, so a player clicking Attack was told "Combat is not available for that
 *       creature yet";</li>
 *   <li>the early-game creatures whose wiki maximum is below the engine's 10-life-point damage unit
 *       (Man 8, Chicken 15, Rat 4) kept the 910 figure on the old-HP roll and landed 100 LP.</li>
 * </ul>
 *
 * <p>A row here is <b>authoritative</b> for the numbers it carries - it is the RS3
 * {@code {{Infobox Monster}}} line of the creature, checked against every figure the 950 cache also
 * stores. {@link #verifyCacheBindings()} re-hashes each definition against
 * {@code npccombat-950.properties} and re-reads its name, combat level, attack speed (param 14),
 * accuracy (29/4/3 by damage type), armour (2865), combat class (26) and the max-hit store
 * (641/643/965), once per cache. A drifted definition refuses the whole table rather than letting a
 * creature fight with numbers this revision no longer agrees with.</p>
 *
 * <p>Table: {@code resources/native950/npccombat-rows-950.tsv}. Pins:
 * {@code resources/native950/npccombat-950.properties}. Evidence:
 * {@code reports/r6-npccombat-audit-2026-09-22.md} and {@code reports/r6-npccombat-2026-09-22.md}.</p>
 */
public final class Native950NativeCombatRows {

    private Native950NativeCombatRows() { }

    public static final String TABLE = "/native950/npccombat-rows-950.tsv";
    public static final String PINS = "/native950/npccombat-950.properties";

    /** One native row. Levels and life points are the wiki's; accuracy/armour/speed the cache's. */
    public static final class Row {
        public final int npcId, level, reach, damage, lifePoints, maxHitLifePoints, maxStore;
        public final int attack, ranged, magic, defence, accuracyParam, accuracy, armour, speed, combatClass;
        public final boolean aggressive;
        public final String name, wikiPage, notes;
        Row(int npcId, String name, int level, int reach, int damage, int lifePoints, int maxHitLifePoints,
                int maxStore, int attack, int ranged, int magic, int defence, int accuracyParam, int accuracy,
                int armour, int speed, int combatClass, boolean aggressive, String wikiPage, String notes) {
            this.npcId = npcId; this.name = name; this.level = level; this.reach = reach; this.damage = damage;
            this.lifePoints = lifePoints; this.maxHitLifePoints = maxHitLifePoints; this.maxStore = maxStore;
            this.attack = attack; this.ranged = ranged; this.magic = magic; this.defence = defence;
            this.accuracyParam = accuracyParam; this.accuracy = accuracy; this.armour = armour; this.speed = speed;
            this.combatClass = combatClass; this.aggressive = aggressive; this.wikiPage = wikiPage; this.notes = notes;
        }
        /** Engine hit points; the client shows ten times this as life points. */
        public int engineHitpoints() { return lifePoints / 10; }
        /**
         * Engine max hit: the floor every cache-store row already uses (72 LP lands as 7), lifted to
         * one unit so a creature the wiki says can hit is never disarmed by the 10-LP unit.
         */
        public int engineMaxHit() { return Math.max(1, maxHitLifePoints / 10); }
        /** The reach style string the inherited combat definition format uses. */
        String styleName() { return reach == Native950CombatStyles.RANGED ? "RANGE" : reach == Native950CombatStyles.MAGIC ? "MAGE" : "MELEE"; }

        /**
         * The combat definition the catalogue resolves with. With an inherited row from a SAFE 910
         * identity, its animation ids and death/respawn delays are kept (they were verified against
         * this cache and the creature's render set by the catalogue as before); every number is this
         * row's. Otherwise the animations are -1 and the delays the ordinary 1 and 60.
         */
        public NPCCombatDefinition combat(NPCCombatDefinition inherited) {
            int attackAnim = inherited == null ? -1 : inherited.getAttackAnim();
            int defenceAnim = inherited == null ? -1 : inherited.getDefenceAnim();
            int deathAnim = inherited == null ? -1 : inherited.getDeathAnim();
            int deathDelay = inherited == null ? 1 : inherited.getDeathDelay();
            int respawnDelay = inherited == null ? 60 : inherited.getRespawnDelay();
            // Cows 81 and 14997-14999 stand on BAS 4289 (animaya skeleton 4956, stand 32197,
            // walk 32204). The inherited 910 sequences are legacy frames, so the catalogue
            // drops them. These three clips are the rest of that skeleton that carry a cow
            // vocal: 32198 swings (vocal at cycle 1, hoof at 42, impact at 49; 60 cycles,
            // the old attack's length), 32201 flinches (vocal only, cycle 4, 30 cycles),
            // 32199 dies (vocal at cycle 4, body impact at 48, 120 cycles).
            if (npcId == 81 || npcId == 14997 || npcId == 14998 || npcId == 14999) {
                attackAnim = 32198;
                defenceAnim = 32201;
                deathAnim = 32199;
            }
            // Edgeville monk 7727 stands on BAS 4 (stand 808, walk 819), the old human
            // frame set. 422, 425 and 836 are that set's punch, block and death, already
            // bound for the humans who use them. Combat-class sequence 27982 is a later
            // frame group and does not belong on this model.
            if (npcId == 7727) {
                attackAnim = 422;
                defenceAnim = 425;
                deathAnim = 836;
                deathDelay = 2;
            }
            // Metal dragons are not a safe 910 identity, so the inherited sequences never arrive
            // and the catalogue would swing them with animation -1. Bronze, iron, steel and mithril
            // stand on BAS 1851 (stand 14251). 13158, 13163 and 13159 are that skeleton's bite,
            // flinch and death, the same clips the 910 combat row named, and they are already in
            // the 950 animation catalogue. Adamant and rune stand on BAS 1852 (stand 12248);
            // 12252, 12251 and 12250 are that skeleton's bite, flinch and death.
            if (npcId == 1590 || npcId == 1591 || npcId == 1592 || npcId == 5363) {
                attackAnim = 13158;
                defenceAnim = 13163;
                deathAnim = 13159;
            }
            if (npcId == 53 || npcId == 21135 || npcId == 21136) {
                attackAnim = 12252;
                defenceAnim = 12251;
                deathAnim = 12250;
            }
            return snakeClips(npcId, new NPCCombatDefinition(engineHitpoints(), attackAnim, defenceAnim, deathAnim, speed,
                    deathDelay, respawnDelay, maxHitLifePoints, styleName(), -1, -1,
                    aggressive ? "AGGRESSIVE" : "PASSIVE"));
        }

        /** The stat row: the wiki's four levels. Affinities are read from the cache by the catalogue. */
        public NPCStats stats() {
            return new NPCStats(attack, ranged, magic, defence, 0, 0, 0, 0);
        }
    }

    /**
     * Bite 275, flinch 276 and death 278. Snake 128 and Snake 1479 stand on sequence 277
     * (skeleton 340, the same skeleton as walk 274). A revision-474 client named these three
     * clips for those two ids, and the 950 sequences still bind that skeleton. Desert snake
     * 1874 and bush snakes 2489 and 2490 stand on 277 as well, so a missing clip is filled
     * rather than left at -1. A clip the row already names is left alone.
     */
    static NPCCombatDefinition snakeClips(int npcId, NPCCombatDefinition combat) {
        if (combat == null || !snakeRig(npcId)) return combat;
        if (combat.getAttackAnim() >= 0 && combat.getDefenceAnim() >= 0 && combat.getDeathAnim() >= 0)
            return combat;
        int attack = combat.getAttackAnim() >= 0 ? combat.getAttackAnim() : 275;
        int block = combat.getDefenceAnim() >= 0 ? combat.getDefenceAnim() : 276;
        int death = combat.getDeathAnim() >= 0 ? combat.getDeathAnim() : 278;
        String aggro = combat.getAggressivenessType() == com.rs.game.npc.combat.NPCCombatDefinitionConstants.AGRESSIVE
                ? "AGGRESSIVE" : "PASSIVE";
        return new NPCCombatDefinition(combat.getHitpoints(), attack, block, death, combat.getAttackDelay(),
                combat.getDeathDelay(), combat.getRespawnDelay(), combat.getMaxHit(), combat.attackStyle,
                combat.getAttackGfx(), combat.getAttackProjectile(), aggro);
    }

    /** Creatures that stand on the snake rig (sequence 277, skeleton 340). */
    static boolean snakeRig(int npcId) {
        return npcId == 128 || npcId == 1479 || npcId == 1874 || npcId == 2489 || npcId == 2490 || npcId == 4343;
    }

    private static final Map<Integer, Row> ROWS = load();
    private static volatile Object verifiedStore;
    private static volatile Properties pins;

    /** Every row, in table order. */
    public static Map<Integer, Row> rows() { return ROWS; }

    /** The native row for this creature, or null. */
    public static Row row(int npcId) { return ROWS.get(Integer.valueOf(npcId)); }

    private static int style(String text, String line) {
        if ("MELEE".equals(text)) return Native950CombatStyles.MELEE;
        if ("RANGE".equals(text)) return Native950CombatStyles.RANGED;
        if ("MAGE".equals(text)) return Native950CombatStyles.MAGIC;
        throw new IllegalStateException("Unknown style in npccombat row: " + line);
    }

    private static Map<Integer, Row> load() {
        Map<Integer, Row> rows = new LinkedHashMap<Integer, Row>();
        try (InputStream in = Native950NativeCombatRows.class.getResourceAsStream(TABLE)) {
            if (in == null) throw new IllegalStateException("Missing 950 npccombat row table");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] p = line.split("\t", -1);
                // The trailing notes column is optional (an empty last cell may be trimmed by editors).
                if (p.length != 19 && p.length != 20) throw new IllegalStateException("Malformed npccombat row: " + line);
                int reach = style(p[3], line), damage = style(p[4], line);
                Row row = new Row(Integer.parseInt(p[0]), p[1], Integer.parseInt(p[2]), reach, damage,
                        Integer.parseInt(p[5]), Integer.parseInt(p[6]), Integer.parseInt(p[7]),
                        Integer.parseInt(p[8]), Integer.parseInt(p[9]), Integer.parseInt(p[10]), Integer.parseInt(p[11]),
                        Integer.parseInt(p[12]), Integer.parseInt(p[13]), Integer.parseInt(p[14]),
                        Integer.parseInt(p[15]), Integer.parseInt(p[16]), "yes".equals(p[17]), p[18], p.length > 19 ? p[19] : "");
                int expectedStore = damage == Native950CombatStyles.MELEE ? 641 : damage == Native950CombatStyles.RANGED ? 643 : 965;
                int expectedAccuracy = damage == Native950CombatStyles.MELEE ? 29 : damage == Native950CombatStyles.RANGED ? 4 : 3;
                int expectedClass = damage + 1;
                int damageLevel = damage == Native950CombatStyles.MELEE ? row.attack
                        : damage == Native950CombatStyles.RANGED ? row.ranged : row.magic;
                if (row.npcId <= 0 || row.name.isEmpty() || row.wikiPage.isEmpty() || row.level < 1
                        || !("yes".equals(p[17]) || "no".equals(p[17]))
                        || row.lifePoints < 10 || row.lifePoints > 10000000 || row.lifePoints % 10 != 0
                        || row.maxHitLifePoints < 1 || row.maxHitLifePoints > 1000000
                        || row.maxStore != expectedStore || row.accuracyParam != expectedAccuracy
                        || row.combatClass != expectedClass
                        // A melee-reach creature may deal ranged/magic-typed damage (giant spiders
                        // bite for ranged damage); a distance reach must deal its own type.
                        || (reach != Native950CombatStyles.MELEE && reach != damage)
                        || damageLevel < 1 || row.defence < 1 || row.attack < 0 || row.ranged < 0 || row.magic < 0
                        || row.accuracy < 0 || row.armour < 0 || row.speed < 1 || row.speed > 100)
                    throw new IllegalStateException("Invalid npccombat row: " + line);
                if (rows.put(Integer.valueOf(row.npcId), row) != null)
                    throw new IllegalStateException("Duplicate npccombat row for " + row.npcId);
            }
        } catch (IOException broken) {
            throw new IllegalStateException(broken);
        }
        return Collections.unmodifiableMap(rows);
    }

    /**
     * Re-reads every row against the running cache: the raw index-18 definition against its pin,
     * the name, the combat level and parameters 14, 26, 2865, the accuracy parameter and the max-hit
     * store. Throws on the first disagreement; the catalogue then refuses the creature rather than
     * fighting with numbers this revision does not agree with.
     */
    public static synchronized void verifyCacheBindings() {
        if (ROWS.isEmpty()) return;
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("950 npccombat rows require the paired read-only cache");
        if (verifiedStore == Cache.STORE) return;
        if (pins == null) {
            Properties loaded = new Properties();
            try (InputStream in = Native950NativeCombatRows.class.getResourceAsStream(PINS)) {
                if (in == null) throw new IllegalStateException("Missing npccombat-950 pins");
                loaded.load(in);
            } catch (IOException broken) { throw new IllegalStateException(broken); }
            if (!"950".equals(loaded.getProperty("revision")))
                throw new IllegalStateException("npccombat-950 pins are not revision 950");
            pins = loaded;
        }
        for (Row row : ROWS.values()) {
            String pin = pins.getProperty("npc." + row.npcId);
            if (pin == null) throw new IllegalStateException("Missing npccombat-950 pin for NPC " + row.npcId);
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(row.npcId >>> 7, row.npcId & 127);
            if (raw == null || !pin.equals(hash(raw)))
                throw new IllegalStateException("Changed 950 npccombat creature definition " + row.npcId);
            NPCDefinitions npc = NPCDefinitions.getNPCDefinitions(row.npcId);
            if (npc == null || npc.name == null || !npc.name.trim().equals(row.name))
                throw new IllegalStateException("Renamed 950 npccombat creature " + row.npcId);
            if (npc.combatLevel != row.level)
                throw new IllegalStateException("950 creature " + row.npcId + " is level " + npc.combatLevel
                        + ", the row says " + row.level);
            requireParam(row.npcId, npc, 14, row.speed);
            requireParam(row.npcId, npc, 26, row.combatClass);
            requireParam(row.npcId, npc, 2865, row.armour);
            requireParam(row.npcId, npc, row.accuracyParam, row.accuracy);
            Object store = npc.clientScriptData == null ? null : npc.clientScriptData.get(Integer.valueOf(row.maxStore));
            if (!(store instanceof Integer) || ((Integer) store).intValue() / 10 != row.maxHitLifePoints)
                throw new IllegalStateException("950 creature " + row.npcId + " max-hit store " + row.maxStore
                        + " is " + store + ", the row says " + row.maxHitLifePoints + " life points");
        }
        verifiedStore = Cache.STORE;
    }

    private static volatile Object failedStore;

    /**
     * True when every row still matches the running cache; the boolean form the catalogue uses at run
     * time. A failure is logged once and remembered per cache, so a drifted table is not re-hashed on
     * every creature inspection.
     */
    public static boolean verified() {
        if (Cache.STORE != null && failedStore == Cache.STORE) return false;
        try { verifyCacheBindings(); return true; }
        catch (RuntimeException drifted) {
            failedStore = Cache.STORE;
            System.err.println("[Valthyron952] npccombat native rows refused for this cache: " + drifted.getMessage());
            return false;
        }
    }

    private static void requireParam(int npcId, NPCDefinitions npc, int key, int expected) {
        Object value = npc.clientScriptData == null ? null : npc.clientScriptData.get(Integer.valueOf(key));
        if (!(value instanceof Integer) || ((Integer) value).intValue() != expected)
            throw new IllegalStateException("950 creature " + npcId + " parameter " + key + " is "
                    + value + ", the row says " + expected);
    }

    static String hash(byte[] data) {
        try {
            StringBuilder out = new StringBuilder(64);
            for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) out.append(String.format("%02x", b & 255));
            return out.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
}
