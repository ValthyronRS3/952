package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;

/**
 * The 910 -&gt; 950 <b>identity</b> remap for legacy {@code data/npcs/spawns.json} rows that
 * {@link Native950IdValidity} refuses.
 *
 * <p>The validity gate answers one question - <em>does this id still mean what the 910 data
 * meant?</em> - and refuses everything else. That refusal is right: NPC 42 is a Sheep in the 910
 * cache and "Bill" in the 950 one, and spawning it would put the wrong creature on the tile.
 * Nothing here loosens that gate. This table answers a <b>different</b> question about the same
 * rows: <em>which creature did the 910 row mean, and what is that creature's id in THIS cache?</em>
 *
 * <p>Every row of {@link #TABLE} carries four pieces of evidence, assembled by
 * {@code tools/npcwiki/RemapTableGenerator.java} and re-checked here at boot:</p>
 * <ol>
 *   <li>the 910 definition's own name;</li>
 *   <li>what the RS3 wiki calls that creature today - the old title is kept as a redirect, so
 *       "Tribesman" resolves to "Wandering warrior";</li>
 *   <li>a wiki <b>infobox</b> publishing the target id under that name, never a map pin, which
 *       can be years stale;</li>
 *   <li>the installed 950 cache decoding the target id to exactly that name, with its raw bytes
 *       SHA-256 pinned in {@link #PINS}.</li>
 * </ol>
 *
 * <p>Most rows are an <b>identity</b> remap ({@code legacyId == targetId}): the creature was
 * renamed or re-worded between the revisions and the gate, which compares only names and fields,
 * could not tell that from a repurpose. The wiki can, and says so.</p>
 *
 * <p>Fail-closed: a pin that no longer matches, a target that no longer decodes, or a name that
 * drifted throws at verification time rather than spawning something else. An unmapped id is
 * {@link #NONE} and stays refused, exactly as before.</p>
 */
public final class Native950NpcRemap {

    public static final String TABLE = "/native950/npc-remap-950.tsv";
    public static final String PINS = "/native950/npc-remap-950.properties";
    /** Round-3 supplement (stream spawns3), kept separate so {@link #TABLE} stays generator output. */
    public static final String SUPPLEMENT_TABLE = "/native950/npc-remap-spawns3-950.tsv";
    public static final String SUPPLEMENT_PINS = "/native950/npc-remap-spawns3-950.properties";
    /** Every (table, pins) pair this class reads, in order; each is held to the same rules. */
    private static final String[][] SOURCES = {{TABLE, PINS}, {SUPPLEMENT_TABLE, SUPPLEMENT_PINS}};
    /** Answer for a legacy id this table does not resolve: the row stays refused. */
    public static final int NONE = -1;

    private static final Object LOCK = new Object();
    private static Object store;
    private static Map<Integer, Integer> targets;
    private static Map<Integer, String> names;
    private static Map<Integer, String> evidence;
    private static Properties pins;
    private static boolean verified;
    /** Legacy ids already reported once, so a busy region logs each rescue a single time. */
    private static final Set<Integer> reported = new LinkedHashSet<Integer>();
    private static int rescued;

    private Native950NpcRemap() { }

    // ------------------------------------------------------------------ loading

    private static void load() {
        Map<Integer, Integer> map = new TreeMap<Integer, Integer>();
        Map<Integer, String> name = new TreeMap<Integer, String>();
        Map<Integer, String> why = new LinkedHashMap<Integer, String>();
        Properties loaded = new Properties();
        for (String[] source : SOURCES) {
        try (InputStream in = Native950NpcRemap.class.getResourceAsStream(source[1])) {
            if (in == null) throw new IllegalStateException("Missing 950 NPC remap pins " + source[1]);
            Properties part = new Properties();
            part.load(in);
            if (!"950".equals(part.getProperty("revision")))
                throw new IllegalStateException("The NPC remap pins are not revision 950: " + source[1]);
            for (String key : part.stringPropertyNames())
                if (!"revision".equals(key) && loaded.setProperty(key, part.getProperty(key)) != null)
                    throw new IllegalStateException("Duplicate remap pin " + key + " in " + source[1]);
            loaded.setProperty("revision", "950");
        } catch (java.io.IOException failure) {
            throw new IllegalStateException("Cannot read " + source[1], failure);
        }
        }
        if (!"950".equals(loaded.getProperty("revision")))
            throw new IllegalStateException("The NPC remap pins are not revision 950");
        for (String[] source : SOURCES) {
        try (InputStream in = Native950NpcRemap.class.getResourceAsStream(source[0])) {
            if (in == null) throw new IllegalStateException("Missing 950 NPC remap table " + source[0]);
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            for (String line; (line = reader.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] cell = line.split("\t");
                if (cell.length != 7) throw new IllegalStateException("Malformed remap row: " + line);
                int legacyId = Integer.parseInt(cell[0]), targetId = Integer.parseInt(cell[1]);
                if (legacyId < 0 || legacyId > 65534 || targetId < 0 || targetId > 65534)
                    throw new IllegalStateException("Remap id outside the wire range: " + line);
                // A row that rescued an id the gate already allows would be a silent override.
                if (Native950IdValidity.get().verdict(Native950IdValidity.Kind.NPC, legacyId).isSafe())
                    throw new IllegalStateException("Remap row for an already safe id: " + line);
                if (map.put(Integer.valueOf(legacyId), Integer.valueOf(targetId)) != null)
                    throw new IllegalStateException("Duplicate remap row for legacy id " + legacyId);
                name.put(Integer.valueOf(targetId), cell[3]);
                why.put(Integer.valueOf(legacyId), cell[4] + " (" + cell[6] + ")");
            }
        } catch (java.io.IOException failure) {
            throw new IllegalStateException("Cannot read " + source[0], failure);
        }
        }
        for (Integer targetId : name.keySet())
            if (loaded.getProperty("npc." + targetId) == null)
                throw new IllegalStateException("Remap target " + targetId + " is not pinned");
        for (String key : loaded.stringPropertyNames()) {
            if ("revision".equals(key)) continue;
            if (!key.startsWith("npc."))
                throw new IllegalStateException("Unexpected remap binding key: " + key);
            if (!name.containsKey(Integer.valueOf(key.substring(4))))
                throw new IllegalStateException("Remap pin names an id no row maps to: " + key);
        }
        pins = loaded;
        targets = Collections.unmodifiableMap(map);
        names = Collections.unmodifiableMap(name);
        evidence = Collections.unmodifiableMap(why);
        verified = false;
    }

    private static void ensureLoaded() {
        if (targets == null || store != Cache.STORE) {
            load();
            store = Cache.STORE;
        }
    }

    // ------------------------------------------------------------------ questions

    /**
     * The 950 id the legacy id's creature has in this cache, or {@link #NONE}. Safe to call from
     * any thread and before the cache is open (it answers {@link #NONE} then, so nothing is
     * rescued on evidence that has not been checked).
     */
    public static int target(int legacyId) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return NONE;
        synchronized (LOCK) {
            ensureLoaded();
            if (!verified) return NONE;
            Integer targetId = targets.get(Integer.valueOf(legacyId));
            return targetId == null ? NONE : targetId.intValue();
        }
    }

    /** The 950 cache name of a remap target, or null. */
    public static String cacheName(int targetId) {
        synchronized (LOCK) {
            ensureLoaded();
            return names.get(Integer.valueOf(targetId));
        }
    }

    /** The wiki page and evidence sentence behind a legacy id's rescue, for the log. */
    public static String evidence(int legacyId) {
        synchronized (LOCK) {
            ensureLoaded();
            return evidence.get(Integer.valueOf(legacyId));
        }
    }

    /**
     * True when this id is a creature the remap places. Such an NPC reaches the roster on the
     * remap's own, stricter evidence - a wiki infobox plus a pinned 950 definition - rather than
     * on the generic 910-name comparison, exactly as a pinned Fishing spot does.
     */
    public static boolean isTarget(int npcId) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        synchronized (LOCK) {
            ensureLoaded();
            return verified && names.containsKey(Integer.valueOf(npcId));
        }
    }

    /** Every legacy id this table rescues. */
    public static Set<Integer> legacyIds() {
        synchronized (LOCK) {
            ensureLoaded();
            return Collections.unmodifiableSet(new LinkedHashSet<Integer>(targets.keySet()));
        }
    }

    public static int size() {
        synchronized (LOCK) {
            ensureLoaded();
            return targets.size();
        }
    }

    /** How many spawn rows this table has rescued since boot. */
    public static int rescuedCount() { synchronized (LOCK) { return rescued; } }

    /**
     * Counts one rescue and names it in the log the first time that legacy id is rescued.
     * Called by the data-spawn path once it has decided to place the remapped creature.
     */
    static void recordRescue(int legacyId, int targetId) {
        synchronized (LOCK) {
            rescued++;
            if (!reported.add(Integer.valueOf(legacyId))) return;
        }
        System.out.println("[Valthyron952] spawn remapped: npc " + legacyId + " -> " + targetId
                + " " + cacheName(targetId) + " [[" + evidence(legacyId) + "]]");
    }

    // ------------------------------------------------------------------ verification

    /**
     * Every target still hashes to its pin and still decodes to the name the table records.
     * Until this has run and passed, {@link #target} answers {@link #NONE}: an unverified remap
     * is exactly the silent substitution the validity gate exists to prevent.
     */
    public static void verifyCacheBindings() {
        if ("false".equalsIgnoreCase(System.getProperty("valthyron.native.verifyCache"))) {
            System.out.println("[Valthyron952] NPC remap pins skipped for this cache. Remap stays off.");
            return;
        }
        synchronized (LOCK) {
            if (Cache.STORE == null || !Cache.isFlatReadOnly())
                throw new IllegalStateException("The NPC remap needs the paired read-only 950 cache");
            ensureLoaded();
            if (verified) return;
            for (Map.Entry<Integer, String> entry : names.entrySet()) {
                int id = entry.getKey().intValue();
                byte[] raw;
                try {
                    raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
                } catch (RuntimeException absent) {
                    throw new IllegalStateException("Missing 950 remap identity npc." + id, absent);
                }
                if (raw == null) throw new IllegalStateException("Missing 950 remap identity npc." + id);
                if (!pins.getProperty("npc." + id).equalsIgnoreCase(sha256(raw)))
                    throw new IllegalStateException("950 remap cache drift: npc." + id);
                NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(id);
                if (definition == null || definition.decodeFailure != null
                        || !entry.getValue().equals(definition.name))
                    throw new IllegalStateException("950 remap name drift: npc." + id
                            + " expected '" + entry.getValue() + "'");
            }
            verified = true;
        }
    }

    private static String sha256(byte[] data) {
        try {
            StringBuilder hex = new StringBuilder();
            for (byte value : MessageDigest.getInstance("SHA-256").digest(data))
                hex.append(String.format("%02x", value & 255));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
