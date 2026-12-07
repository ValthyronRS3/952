package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;

/**
 * Raw 950 definition pins and the cache-derived Ranged weapon/ammunition tables of the fourth pass,
 * plus the wiki-sourced ammunition compatibility rules.
 *
 * <p>{@code ranged-weapons-950.tsv} and {@code ranged-ammunition-950.tsv} are generated straight
 * from the paired read-only cache by {@code tools/RangedFourthPassProbe.java};
 * {@code ranged-fourthpass-950.properties} holds a SHA-256 of every one of those definitions plus
 * the ten ranged weapon structs, their nine attack/block sequences and the three Ava's devices.
 * {@code ranged-ammunition-rules-950.tsv} is hand written from the RuneScape Wiki: the cache stores
 * no arrow/bolt discriminator and no weapon-to-ammunition link, so that file carries the kind
 * overrides, the exclusive weapon/ammunition pairs and the recovery exceptions.</p>
 */
public final class Native950RangedAssets {
    /** One documented weapon row; the runtime resolves weapons generically and only cross-checks these. */
    public static final class Weapon {
        public final int id, hand, struct, speed, range, tier, accuracy, damage643, projectile,
                attackAnimation, blockAnimation;
        public final String name, family, requirements;
        Weapon(int id, String name, int hand, int struct, String family, int speed, int range, int tier,
                int accuracy, int damage643, int projectile, int attackAnimation, int blockAnimation,
                String requirements) {
            this.id = id; this.name = name; this.hand = hand; this.struct = struct; this.family = family;
            this.speed = speed; this.range = range; this.tier = tier; this.accuracy = accuracy;
            this.damage643 = damage643; this.projectile = projectile;
            this.attackAnimation = attackAnimation; this.blockAnimation = blockAnimation;
            this.requirements = requirements;
        }
    }
    /** One documented slot-13 ammunition row. */
    public static final class Ammunition {
        public final int id, tier, damage643, projectile, flag31;
        public final String name, kind, requirements;
        Ammunition(int id, String name, String kind, int tier, int damage643, int projectile, int flag31,
                String requirements) {
            this.id = id; this.name = name; this.kind = kind; this.tier = tier; this.damage643 = damage643;
            this.projectile = projectile; this.flag31 = flag31; this.requirements = requirements;
        }
    }

    private static final Properties PINS = new Properties();
    private static final List<Weapon> WEAPONS;
    private static final List<Ammunition> AMMUNITION;
    /** Ammunition id -> the kind the wiki gives it when the cache name does not say so. */
    private static final Map<Integer, String> KIND_OVERRIDES = new LinkedHashMap<Integer, String>();
    /** Weapon id -> the only ammunition ids it fires. */
    private static final Map<Integer, Set<Integer>> ONLY = new LinkedHashMap<Integer, Set<Integer>>();
    /** Ammunition id -> the only weapon ids that fire it. */
    private static final Map<Integer, Set<Integer>> RESTRICT = new LinkedHashMap<Integer, Set<Integer>>();
    /** Ammunition ids that are never recovered after a shot, and those always recovered. */
    private static final Set<Integer> NEVER_RECOVERED = new TreeSet<Integer>();
    private static final Set<Integer> ALWAYS_RECOVERED = new TreeSet<Integer>();

    private static Object store;
    private static final Map<String, Boolean> checked = new HashMap<String, Boolean>();
    private static boolean allVerified;

    static {
        try (InputStream pins = Native950RangedAssets.class.getResourceAsStream("/native950/ranged-fourthpass-950.properties")) {
            if (pins == null) throw new IllegalStateException("Missing 950 Ranged pins");
            PINS.load(pins);
        } catch (IOException broken) { throw new ExceptionInInitializerError(broken); }
        List<Weapon> weapons = new ArrayList<Weapon>();
        for (String[] row : table("/native950/ranged-weapons-950.tsv", 14))
            weapons.add(new Weapon(Integer.parseInt(row[0]), row[1], hand(row[2]), Integer.parseInt(row[3]),
                    row[4], Integer.parseInt(row[5]), Integer.parseInt(row[6]), Integer.parseInt(row[7]),
                    Integer.parseInt(row[8]), Integer.parseInt(row[9]), Integer.parseInt(row[10]),
                    Integer.parseInt(row[11]), Integer.parseInt(row[12]), row[13]));
        List<Ammunition> ammunition = new ArrayList<Ammunition>();
        for (String[] row : table("/native950/ranged-ammunition-950.tsv", 8))
            ammunition.add(new Ammunition(Integer.parseInt(row[0]), row[1], row[2], Integer.parseInt(row[3]),
                    Integer.parseInt(row[4]), Integer.parseInt(row[5]), Integer.parseInt(row[6]), row[7]));
        WEAPONS = Collections.unmodifiableList(weapons);
        AMMUNITION = Collections.unmodifiableList(ammunition);
        for (String[] row : table("/native950/ranged-ammunition-rules-950.tsv", 4)) {
            int id = Integer.parseInt(row[1]);
            String rule = row[0], value = row[2];
            if ("family".equals(rule)) KIND_OVERRIDES.put(id, value);
            else if ("only".equals(rule)) ONLY.put(id, ids(value));
            else if ("restrict".equals(rule)) RESTRICT.put(id, ids(value));
            else if ("recover".equals(rule)) {
                if ("never".equals(value)) NEVER_RECOVERED.add(id);
                else if ("always".equals(value)) ALWAYS_RECOVERED.add(id);
                else throw new IllegalStateException("Unknown 950 Ranged recovery policy: " + value);
            } else throw new IllegalStateException("Unknown 950 Ranged ammunition rule: " + rule);
        }
    }

    private Native950RangedAssets() { }

    private static int hand(String label) {
        return "off".equals(label) ? Native950MeleeFormulas.OFF_HAND
                : "two".equals(label) ? Native950MeleeFormulas.TWO_HAND : Native950MeleeFormulas.MAIN_HAND;
    }

    private static Set<Integer> ids(String list) {
        Set<Integer> out = new TreeSet<Integer>();
        for (String part : list.split(",")) if (!part.trim().isEmpty()) out.add(Integer.valueOf(part.trim()));
        if (out.isEmpty()) throw new IllegalStateException("Empty 950 Ranged ammunition rule list");
        return Collections.unmodifiableSet(out);
    }

    private static List<String[]> table(String resource, int columns) {
        List<String[]> rows = new ArrayList<String[]>();
        try (InputStream in = Native950RangedAssets.class.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException("Missing 950 Ranged table " + resource);
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isEmpty() || line.charAt(0) == '#' || line.startsWith("id\t") || line.startsWith("rule\t")) continue;
                String[] parts = line.split("\t", -1);
                if (parts.length != columns) throw new IllegalStateException("Malformed 950 Ranged row: " + line);
                rows.add(parts);
            }
        } catch (IOException broken) { throw new IllegalStateException("Unreadable 950 Ranged table " + resource, broken); }
        return rows;
    }

    public static List<Weapon> weapons() { return WEAPONS; }
    public static List<Ammunition> ammunition() { return AMMUNITION; }

    /** The wiki kind of an ammunition id when the cache name does not carry it, otherwise null. */
    public static String kindOverride(int ammoId) { return KIND_OVERRIDES.get(ammoId); }
    /** The only ammunition ids this weapon fires, or null when it takes its whole family. */
    public static Set<Integer> onlyAmmunition(int weaponId) { return ONLY.get(weaponId); }
    /** The only weapons that fire this ammunition, or null when every weapon of its kind does. */
    public static Set<Integer> restrictedTo(int ammoId) { return RESTRICT.get(ammoId); }
    public static boolean neverRecovered(int ammoId) { return NEVER_RECOVERED.contains(ammoId); }
    public static boolean alwaysRecovered(int ammoId) { return ALWAYS_RECOVERED.contains(ammoId); }

    /** SHA-256 check of one pinned definition. Index shifts: item 19/8, struct 22/5, sequence 20/7. */
    public static synchronized boolean pin(String key) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        if (store != Cache.STORE) { store = Cache.STORE; checked.clear(); allVerified = false; }
        Boolean known = checked.get(key);
        if (known != null) return known;
        String expected = PINS.getProperty(key), actual = "missing";
        int separator = key.indexOf('.');
        if (expected == null || separator < 0) { checked.put(key, Boolean.FALSE); return false; }
        String kind = key.substring(0, separator);
        int id;
        try { id = Integer.parseInt(key.substring(separator + 1)); }
        catch (NumberFormatException invalid) { checked.put(key, Boolean.FALSE); return false; }
        int index = "item".equals(kind) ? 19 : "struct".equals(kind) ? 22 : "sequence".equals(kind) ? 20 : -1;
        int shift = index == 22 ? 5 : index == 19 ? 8 : 7;
        if (index > 0) {
            try {
                byte[] raw = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
                if (raw != null) actual = hash(raw);
            } catch (RuntimeException unreadable) { actual = "unreadable"; }
        }
        boolean valid = expected.equals(actual);
        checked.put(key, valid);
        return valid;
    }

    /** Every pin plus a structural re-read of both tables and of the rule ids against the live cache. */
    public static synchronized void verifyAll() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("950 Ranged tables require the paired read-only cache");
        if (store == Cache.STORE && allVerified) return;
        for (String key : PINS.stringPropertyNames())
            if (!pin(key)) throw new IllegalStateException("Changed 950 Ranged definition " + key);
        if (WEAPONS.isEmpty() || AMMUNITION.isEmpty()) throw new IllegalStateException("Empty 950 Ranged tables");
        for (Weapon row : WEAPONS) {
            ItemDefinitions definition = Native950CacheItems.definition(row.id);
            if (definition == null || !definition.loaded || !row.name.equals(definition.getName().trim()))
                throw new IllegalStateException("Renamed 950 ranged weapon " + row.id);
            if (definition.getCSOpcode(2826, 0) != 1 || definition.getCSOpcode(686, -1) != row.struct
                    || definition.getCSOpcode(4, 0) != row.accuracy || definition.getCSOpcode(643, 0) != row.damage643
                    || definition.getCSOpcode(14, -1) != row.speed || definition.getCSOpcode(13, -1) != row.range)
                throw new IllegalStateException("Changed 950 ranged weapon parameters " + row.id);
        }
        for (Ammunition row : AMMUNITION) {
            ItemDefinitions definition = Native950CacheItems.definition(row.id);
            if (definition == null || !definition.loaded || !row.name.equals(definition.getName().trim()))
                throw new IllegalStateException("Renamed 950 ranged ammunition " + row.id);
            if (definition.getEquipSlot() != 13 || definition.getCSOpcode(2940, -1) != row.projectile
                    || definition.getCSOpcode(643, 0) != row.damage643)
                throw new IllegalStateException("Changed 950 ranged ammunition parameters " + row.id);
        }
        // Every id named by the hand-written rules must still be one of the two generated rosters.
        for (Integer id : KIND_OVERRIDES.keySet()) requireAmmunition(id);
        for (Map.Entry<Integer, Set<Integer>> entry : ONLY.entrySet()) {
            requireWeapon(entry.getKey());
            for (Integer ammo : entry.getValue()) requireAmmunition(ammo);
        }
        for (Map.Entry<Integer, Set<Integer>> entry : RESTRICT.entrySet()) {
            requireAmmunition(entry.getKey());
            for (Integer weapon : entry.getValue()) requireWeapon(weapon);
        }
        // A recovery rule may name a thrown weapon (the chinchompas) as well as slot-13 ammunition.
        for (Integer id : NEVER_RECOVERED) requireShot(id);
        for (Integer id : ALWAYS_RECOVERED) requireShot(id);
        allVerified = true;
    }

    private static void requireWeapon(int id) {
        for (Weapon row : WEAPONS) if (row.id == id) return;
        throw new IllegalStateException("950 Ranged rule names an unknown weapon " + id);
    }
    private static void requireShot(int id) {
        for (Ammunition row : AMMUNITION) if (row.id == id) return;
        for (Weapon row : WEAPONS) if (row.id == id) return;
        throw new IllegalStateException("950 Ranged rule names an unknown projectile source " + id);
    }
    private static void requireAmmunition(int id) {
        for (Ammunition row : AMMUNITION) if (row.id == id) return;
        throw new IllegalStateException("950 Ranged rule names an unknown ammunition " + id);
    }

    /** Lower-cased cache name, used by the generic arrow/bolt classification. */
    static String lower(String name) { return name == null ? "" : name.toLowerCase(Locale.ROOT); }

    /**
     * A legacy poisoned variant. The 950 cache carries no poison flag - param 31 marks untradeable
     * and bound rows (Kayle's chargebow, the Dungeoneering "(b)" arrows, clan arrows), not poison -
     * so the name suffix the wiki itself uses is the only evidence. "Weapon poison is now a buff
     * rather than an item property" ({@code Weapon poison}), so these rows never fight.
     */
    public static boolean legacyPoisoned(String name) {
        String value = lower(name).trim();
        return value.endsWith("(p)") || value.endsWith("(p+)") || value.endsWith("(p++)");
    }

    private static String hash(byte[] data) {
        try {
            StringBuilder out = new StringBuilder();
            for (byte value : MessageDigest.getInstance("SHA-256").digest(data))
                out.append(String.format("%02x", value & 255));
            return out.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
}
