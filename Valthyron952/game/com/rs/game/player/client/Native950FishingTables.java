package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

/**
 * Fourth-pass Fishing data: the wiki catch table, the wiki spot roster and the extra natural spot spawns,
 * all read from this skill's own resources and pinned against the selected 950 cache.
 *
 * <p>Three resources are owned here and by nothing else:
 * <ul>
 *   <li>{@code native950/fishing-fish-950.tsv} - one row per catchable thing (level, base XP, lowchance,
 *       highchance, any Strength/Agility side XP, the great white shark toggle).</li>
 *   <li>{@code native950/fishing-spots-950.tsv} - one row per (NPC id, menu slot): the tool role, the bait
 *       alternatives in priority order, the animation, the cadence and the fish attempt order.</li>
 *   <li>{@code native950/fishing-spawns-950.tsv} - extra natural spot tiles for the sites the 910 roster misses.</li>
 * </ul>
 *
 * <p>Every id in all three is SHA-256 pinned in {@code native950/fishing-fourthpass-950.properties} (raw
 * definition bytes; item index 19 shift 8, npc 18 shift 7, sequence 20 shift 7) and checked by
 * {@link #verifyCacheBindings()} at preflight. A row is only ever used when its pin still matches AND the live
 * 950 definition still offers the row's exact menu option, so a repurposed or renamed id cannot quietly become a
 * different spot: that is the identity check {@link #pinnedSpot(int)} performs for the handful of wiki-attributed
 * ids the generic {@code Native950IdValidity} table calls repurposed or renamed.
 */
public final class Native950FishingTables {

    /** One catchable thing at a spot. Values are the wiki's; the cache stores no Fishing level, XP or catch rate. */
    public static final class Catch {
        public final String key;
        public final int itemId, level, low, high;
        public final double xp;
        /** Parallel arrays of the extra skills a catch also trains (Barbarian Fishing): id, level needed, XP. */
        public final int[] extraSkill, extraLevel;
        public final double[] extraXp;
        public final boolean greatWhiteToggle;
        public final String wiki;
        Catch(String key, int itemId, int level, double xp, int low, int high,
              int[] extraSkill, int[] extraLevel, double[] extraXp, boolean greatWhiteToggle, String wiki) {
            this.key = key; this.itemId = itemId; this.level = level; this.xp = xp;
            this.low = low; this.high = high; this.extraSkill = extraSkill; this.extraLevel = extraLevel;
            this.extraXp = extraXp; this.greatWhiteToggle = greatWhiteToggle; this.wiki = wiki;
        }
        /** Highest extra-skill requirement this catch also needs (Strength/Agility for the barbarian methods). */
        boolean skillsAllow(Player player) {
            for (int i = 0; i < extraSkill.length; i++)
                if (player.getSkills().getLevel(extraSkill[i]) < extraLevel[i]) return false;
            return true;
        }
    }

    /** One bait alternative at a spot: the bait item (0 = none) and the fish it makes available, in attempt order. */
    public static final class Mode {
        public final int bait;
        public final Catch[] fish;
        Mode(int bait, Catch[] fish) { this.bait = bait; this.fish = fish; }
    }

    /** One (NPC id, menu slot) fishing method. */
    public static final class Spot {
        public final int npcId, slot, tool, animation, delay, baitReturn;
        public final String option, role, site, wiki;
        public final boolean noRodOMatic;
        public final Mode[] modes;
        /** Fish attempted instead of {@link #modes} when barehanded fishing is learned and active; may be empty. */
        public final Catch[] barehand;
        Spot(int npcId, int slot, String option, String role, int tool, int animation, int delay,
             Mode[] modes, Catch[] barehand, int baitReturn, boolean noRodOMatic, String site, String wiki) {
            this.npcId = npcId; this.slot = slot; this.option = option; this.role = role; this.tool = tool;
            this.animation = animation; this.delay = delay; this.modes = modes; this.barehand = barehand;
            this.baitReturn = baitReturn; this.noRodOMatic = noRodOMatic; this.site = site; this.wiki = wiki;
        }
        public int key() { return Native950FishingTables.key(npcId, slot); }
        /** Lowest Fishing level any fish here needs; the level refusal message quotes it. */
        public int lowestLevel() {
            int lowest = Integer.MAX_VALUE;
            for (Mode mode : modes) for (Catch fish : mode.fish) lowest = Math.min(lowest, fish.level);
            for (Catch fish : barehand) lowest = Math.min(lowest, fish.level);
            return lowest == Integer.MAX_VALUE ? 1 : lowest;
        }
        @Override public String toString() { return "fishingSpot[" + npcId + "/" + slot + " " + option + " @ " + site + "]"; }
    }

    /** One extra natural spot tile. Same shape and the same gates as a {@code spawns.json} row. */
    public static final class SpawnRow {
        public final int npcId, x, y, plane;
        public final String site, wiki;
        SpawnRow(int npcId, int x, int y, int plane, String site, String wiki) {
            this.npcId = npcId; this.x = x; this.y = y; this.plane = plane; this.site = site; this.wiki = wiki;
        }
        public int regionId() { return ((x >> 6) << 8) + (y >> 6); }
    }

    private static final Properties PINS = properties();
    private static final Map<String, Catch> FISH = fish();
    private static final Map<Integer, Spot> SPOTS = spots();
    private static final Map<Integer, List<SpawnRow>> SPAWNS = spawns();
    /** Cached pin results, invalidated whenever a different cache store is installed. */
    private static final Map<String, Boolean> VERIFIED = new HashMap<String, Boolean>();
    private static Object store;
    private static final Object FLAGS_KEY = new Object();

    private Native950FishingTables() { }

    public static int key(int npcId, int slot) { return (npcId << 3) | (slot & 7); }

    /** The method a (spot NPC, menu slot) pair offers, or null. Identity is not checked here. */
    public static Spot row(int npcId, int slot) { return SPOTS.get(Integer.valueOf(key(npcId, slot))); }

    public static Catch fish(String key) { return FISH.get(key); }

    /** SKILLS15 fishing: a table catch at another availability level and chance (the Deep Sea Fishing swarm's rows). */
    static Catch derived(Catch base, int level, int low, int high) {
        return new Catch(base.key + "@" + level, base.itemId, level, base.xp, low, high, base.extraSkill, base.extraLevel,
                base.extraXp, false, base.wiki);
    }

    public static java.util.Collection<Spot> rows() { return Collections.unmodifiableCollection(SPOTS.values()); }

    // ------------------------------------------------------------------ identity

    /** SHA-256 of the raw 950 definition bytes against this skill's pin file. */
    public static synchronized boolean verified(String kind, int id) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly() || id < 1) return false;
        if (store != Cache.STORE) { store = Cache.STORE; VERIFIED.clear(); }
        String name = kind + "." + id;
        Boolean before = VERIFIED.get(name);
        if (before != null) return before.booleanValue();
        boolean valid = false;
        String expected = PINS.getProperty(name);
        if (expected != null) try {
            valid = expected.equals(hash(kind, id));
        } catch (Exception unavailable) { valid = false; }
        VERIFIED.put(name, Boolean.valueOf(valid));
        return valid;
    }

    /** Pinned here, or already pinned by the third-pass fishing/cooking asset file. */
    static boolean pinnedItem(int id) {
        return (verified("item", id) || Native950FishingCookingAssets.verified("item", id))
                && Native950CacheItems.entry(id) != null;
    }

    static boolean pinnedSequence(int id) {
        return verified("sequence", id) || Native950FishingCookingAssets.verified("sequence", id);
    }

    static String hash(String kind, int id) throws Exception {
        int index = kind.equals("item") ? 19 : kind.equals("npc") ? 18 : 20;
        int shift = kind.equals("item") ? 8 : 7;
        byte[] raw = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
        if (raw == null) return null;
        StringBuilder text = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) text.append(String.format("%02x", Integer.valueOf(b & 255)));
        return text.toString();
    }

    /** True when the table knows this NPC id at all. */
    public static boolean spotCandidate(int npcId) {
        for (int slot = 1; slot <= 5; slot++) if (SPOTS.containsKey(Integer.valueOf(key(npcId, slot)))) return true;
        return false;
    }

    /**
     * Identity for a table spot id: the pin still matches and the live 950 definition still carries the exact
     * menu option this table expects in that slot. This is what lets the wiki-attributed ids that
     * {@code Native950IdValidity} reports as repurposed or renamed (the karambwan spots 1176-1178, the Ashdale
     * minnow spot 19298 and the Prifddinas waterfall spots 21778-21780) be used: their 910 name changed, their
     * behaviour did not, and the option text proves it. It is never a blanket bypass - an id with no table row,
     * or whose option text moved, still fails.
     */
    public static boolean pinnedSpot(int npcId) {
        if (!spotCandidate(npcId) || !verified("npc", npcId)) return false;
        NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(npcId);
        return verifiedSpot(npcId, definition);
    }

    /** Population/spawn gate: a usable, pinned definition whose menu still matches every table row it has. */
    public static boolean verifiedSpot(int npcId, NPCDefinitions definition) {
        if (!spotCandidate(npcId) || !verified("npc", npcId) || definition == null || definition.decodeFailure != null
                || definition.transformTo != null || definition.models == null || definition.models.length == 0
                || definition.size < 1 || definition.size > 255) return false;
        boolean any = false;
        for (int slot = 1; slot <= 5; slot++) {
            Spot spot = row(npcId, slot);
            if (spot == null) continue;
            if (!menuMatches(definition, slot, spot.option)) return false;
            any = true;
        }
        return any;
    }

    /** Otto Godblessed is not a spot; he is pinned and gated the same way, by name and Talk-to option. */
    public static boolean verifiedOtto(int npcId, NPCDefinitions definition) {
        return npcId == OTTO_NPC && verified("npc", npcId) && definition != null && definition.decodeFailure == null
                && definition.transformTo == null && definition.models != null && definition.models.length > 0
                && definition.size >= 1 && definition.size <= 255
                && "Otto Godblessed".equalsIgnoreCase(definition.name)
                && menuMatches(definition, 1, "Talk to");
    }

    static boolean menuMatches(NPCDefinitions definition, int slot, String option) {
        if (definition == null || definition.menuOptions == null || slot < 1 || slot > definition.menuOptions.length) return false;
        String live = definition.menuOptions[slot - 1];
        return live != null && live.equalsIgnoreCase(option);
    }

    public static final int OTTO_NPC = 2725;
    public static final int BARBARIAN_ROD = 11323;
    public static final int KARAMBWANJI = 3150, VESSEL_EMPTY = 3157, VESSEL_FULL = 3159;

    // ------------------------------------------------------------------ tools

    /** Wielded/alternative tools per role, with the wiki highchance multiplier (Module:Fishing chance calculator). */
    /** Substitute tool ids per role, in the order they are preferred when several are held. */
    static int[] substitutes(String role) {
        if ("ROD".equals(role) || "FLYROD".equals(role) || "BARBROD".equals(role))
            return new int[] { 42276, 42278, 35719, 35720, 36959, 50153, 36953 }; // BIG8 invention: + augmented Tavia's fishing rod
        if ("HARPOON".equals(role)) return new int[] { 60101, 60103, 50153, 36953, 10129, 14109, 14101, 29664, 29656 };
        if ("NET".equals(role)) return new int[] { 50153, 36953, 20891 };
        if ("BIGNET".equals(role)) return new int[] { 50153, 36953, 20892 };
        if ("CAGE".equals(role) || "POT".equals(role)) return new int[] { 50153, 36953 };
        return new int[0];
    }

    /** Wiki highchance multiplier of a substitute tool in its role; 1.0 when the tool grants no bonus. */
    static double toolBonus(int itemId) {
        switch (itemId) {
            case 42276: case 42278: return 1.14;           // Tavia's fishing rod / augmented (BIG8 invention)
            case 35719: case 35720: case 36959: return 1.08; // crystal fishing rod / augmented
            case 60101: case 60103: return 1.09;           // dragon harpoon / augmented
            case 63581: return 1.09;                        // Harpoon of the pious, the same bonus as the dragon harpoon
            case 50153: return 1.04;                       // enhanced fishing rod-o-matic
            case 36953: return 1.03;                       // fishing rod-o-matic
            default: return 1.0;
        }
    }

    /** Fishing level a substitute tool itself needs (cache param 771 where the definition carries one). */
    static int toolLevel(int itemId) {
        switch (itemId) {
            case 10129: return 35;                                   // barb-tail harpoon (771=35)
            case 60101: case 60103: return 60;                       // dragon harpoon (771=60)
            case 20892: return 16;                                   // big cast net (771=16)
            case 14109: case 14101: case 29664: case 29656: return 40; // sacred/volatile clay harpoons
            default: return 1;
        }
    }

    static boolean isRodOMatic(int itemId) { return itemId == 36953 || itemId == 50153; }

    /**
     * The tool this player will fish with at {@code spot}, or -1 when none is usable. The row's own tool wins;
     * otherwise the first substitute whose role, pin and Fishing level all allow it. A substitute counts from the
     * backpack, the tool belt or the equipped slots, exactly as the player would expect from a wielded tool.
     */
    public static int usableTool(Player player, Spot spot) {
        if (spot.tool == 0) return 0;
        if ("HARPOON".equals(spot.role) && Native950LeagueRelics.holds(player, Native950LeagueRelics.HARPOON)) return Native950LeagueRelics.HARPOON;
        int level = player.getSkills().getLevel(Skills.FISHING);
        // SKILLS15 fishing: a held tool that improves the catch is used before the plain one on the tool belt - Tavia's
        // fishing rod: "Wielding the rod increases the success rate by 14% while fishing at a spot that requires a rod";
        // the crystal rod, dragon harpoon and rod-o-matics likewise. Before, a belted rod hid every one of these bonuses.
        for (int substitute : substitutes(spot.role)) {
            if (toolBonus(substitute) <= 1.0 || spot.noRodOMatic && isRodOMatic(substitute)) continue;
            if (level >= toolLevel(substitute) && pinnedItem(substitute) && holds(player, substitute)) return substitute;
        }
        if (holds(player, spot.tool)) return spot.tool;
        for (int substitute : substitutes(spot.role)) {
            if (spot.noRodOMatic && isRodOMatic(substitute)) continue;
            if (level < toolLevel(substitute) || !pinnedItem(substitute) || !holds(player, substitute)) continue;
            return substitute;
        }
        return -1;
    }

    static boolean holds(Player player, int itemId) {
        if (player.getInventory().containsItem(itemId, 1) || Native950Toolbelt.has(player, itemId)) return true;
        // Wielded fishing tools occupy the main hand (rods, harpoons, rod-o-matics) or the off-hand (cast nets).
        return worn(player, com.rs.game.player.Equipment.SLOT_WEAPON) == itemId
                || worn(player, com.rs.game.player.Equipment.SLOT_SHIELD) == itemId;
    }

    private static int worn(Player player, int slot) {
        com.rs.game.item.Item item = player.getEquipment().getItem(slot);
        return item == null ? -1 : item.getId();
    }

    // ------------------------------------------------------------------ saved flags

    public static final int FLAG_ROD_LEARNED = 1, FLAG_BAREHAND_LEARNED = 2, FLAG_BAREHAND_ACTIVE = 4, FLAG_GWS = 8;
    public static final int FLAG_MASK = 15;

    public static int flags(Player player) {
        if (player == null) return 0;
        Object saved = player.getTemporaryAttributtes().get(FLAGS_KEY);
        return saved instanceof Integer ? (((Integer) saved).intValue() & FLAG_MASK) : 0;
    }

    public static void restoreFlags(Player player, int flags) {
        if (player == null) return;
        player.getTemporaryAttributtes().put(FLAGS_KEY, Integer.valueOf(validateFlags(flags)));
    }

    /** Bounded save validation: only the four documented bits may ever be set. */
    public static int validateFlags(int flags) {
        if ((flags & ~FLAG_MASK) != 0) throw new IllegalArgumentException("Invalid Fishing flags " + flags);
        return flags;
    }

    static void setFlag(Player player, int bit, boolean on) {
        restoreFlags(player, on ? (flags(player) | bit) : (flags(player) & ~bit));
    }

    public static boolean has(Player player, int bit) {
        if((flags(player)&bit)==0)return false;
        return bit!=FLAG_GWS||!Native950GameSettings.has(player,41544)||Native950GameSettings.enabled(player,41544);
    }

    // ------------------------------------------------------------------ spawns

    /** The extra spot tiles this table adds to one region, never null. */
    public static List<SpawnRow> spawnRows(int regionId) {
        List<SpawnRow> rows = SPAWNS.get(Integer.valueOf(regionId));
        return rows == null ? Collections.<SpawnRow>emptyList() : rows;
    }

    /**
     * One-line hook for {@code Native950World.spawnRegion}: the region's 910 rows plus this skill's extra spot
     * tiles, as the same row type, so every later gate (validity, definition, tile, wander) is unchanged.
     *
     * <p>A wiki tile the 910 roster already carries for the same spot id is skipped: the two rows would
     * otherwise both pass every gate and stand two identical spots on one square (Meiyerditch 7636 and the
     * karambwan spot 1177 are the tiles where the two sources overlap).
     */
    public static List<NPCSpawnsDataParser.Native950Spawn> withFishingSpawns(
            int regionId, List<NPCSpawnsDataParser.Native950Spawn> rows) {
        List<SpawnRow> extra = spawnRows(regionId);
        if (extra.isEmpty()) return rows;
        List<NPCSpawnsDataParser.Native950Spawn> merged =
                new ArrayList<NPCSpawnsDataParser.Native950Spawn>(rows.size() + extra.size());
        merged.addAll(rows);
        for (SpawnRow row : extra)
            if (!alreadyPlaced(rows, row))
                merged.add(NPCSpawnsDataParser.native950Row(row.npcId, row.x, row.y, row.plane, 0, false));
        return merged;
    }

    /** True when the 910 roster already places this exact spot id on this exact tile. */
    static boolean alreadyPlaced(List<NPCSpawnsDataParser.Native950Spawn> rows, SpawnRow row) {
        for (NPCSpawnsDataParser.Native950Spawn existing : rows)
            if (existing.npcId == row.npcId && existing.x == row.x && existing.y == row.y
                    && existing.plane == row.plane) return true;
        return false;
    }

    // ------------------------------------------------------------------ preflight

    /**
     * Fails closed when anything the tables name is missing from, or different in, the selected 950 cache.
     * Called once from {@code Native950CachePreflight}; the per-action paths re-check the same pins cheaply.
     */
    public static void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("Fishing requires the selected 950 cache");
        for (Catch fish : FISH.values())
            if (!pinnedItem(fish.itemId))
                throw new IllegalStateException("Unavailable 950 Fishing catch item " + fish.itemId + " (" + fish.key + ")");
        for (Spot spot : SPOTS.values()) {
            if (!verified("npc", spot.npcId))
                throw new IllegalStateException("Unpinned 950 Fishing spot npc " + spot.npcId);
            if (!verifiedSpot(spot.npcId, NPCDefinitions.getNPCDefinitions(spot.npcId)))
                throw new IllegalStateException("950 Fishing spot " + spot.npcId + " no longer offers " + spot.option);
            if (!pinnedSequence(spot.animation))
                throw new IllegalStateException("Unpinned 950 Fishing animation " + spot.animation);
            if (spot.tool != 0 && !pinnedItem(spot.tool))
                throw new IllegalStateException("Unavailable 950 Fishing tool " + spot.tool);
            if (spot.baitReturn != 0 && !pinnedItem(spot.baitReturn))
                throw new IllegalStateException("Unavailable 950 Fishing bait container " + spot.baitReturn);
            for (Mode mode : spot.modes)
                if (mode.bait != 0 && !pinnedItem(mode.bait))
                    throw new IllegalStateException("Unavailable 950 Fishing bait " + mode.bait);
            for (int substitute : substitutes(spot.role))
                if (PINS.getProperty("item." + substitute) == null)
                    throw new IllegalStateException("Unpinned 950 Fishing tool substitute " + substitute);
        }
        if (!verifiedOtto(OTTO_NPC, NPCDefinitions.getNPCDefinitions(OTTO_NPC)))
            throw new IllegalStateException("Unavailable 950 Otto Godblessed " + OTTO_NPC);
        for (List<SpawnRow> rows : SPAWNS.values())
            for (SpawnRow row : rows)
                if (row.npcId != OTTO_NPC && !spotCandidate(row.npcId))
                    throw new IllegalStateException("Fishing spawn row names an unknown spot " + row.npcId);
    }

    // ------------------------------------------------------------------ loading

    private static Properties properties() {
        Properties pins = new Properties();
        InputStream in = Native950FishingTables.class.getResourceAsStream("/native950/fishing-fourthpass-950.properties");
        if (in == null) throw new IllegalStateException("Missing 950 fourth-pass Fishing pins");
        try { pins.load(in); } catch (IOException broken) { throw new IllegalStateException(broken); }
        finally { close(in); }
        return pins;
    }

    private static Map<String, Catch> fish() {
        Map<String, Catch> table = new LinkedHashMap<String, Catch>();
        for (String[] cells : read("/native950/fishing-fish-950.tsv", 9)) {
            String key = cells[0];
            if (table.containsKey(key)) throw new IllegalStateException("Duplicate Fishing catch key " + key);
            List<Integer> skills = new ArrayList<Integer>(), levels = new ArrayList<Integer>();
            List<Double> xps = new ArrayList<Double>();
            if (!"-".equals(cells[6])) for (String extra : cells[6].split(",")) {
                String[] parts = extra.split(":");
                if (parts.length != 3) throw new IllegalStateException("Bad Fishing extra-skill cell " + extra);
                skills.add(Integer.valueOf(skill(parts[0])));
                levels.add(Integer.valueOf(Integer.parseInt(parts[1])));
                xps.add(Double.valueOf(Double.parseDouble(parts[2])));
            }
            int[] skillIds = new int[skills.size()], skillLevels = new int[levels.size()];
            double[] skillXp = new double[xps.size()];
            for (int i = 0; i < skillIds.length; i++) {
                skillIds[i] = skills.get(i).intValue();
                skillLevels[i] = levels.get(i).intValue();
                skillXp[i] = xps.get(i).doubleValue();
            }
            table.put(key, new Catch(key, Integer.parseInt(cells[1]), Integer.parseInt(cells[2]),
                    Double.parseDouble(cells[3]), Integer.parseInt(cells[4]), Integer.parseInt(cells[5]),
                    skillIds, skillLevels, skillXp, "gws".equals(cells[7]), cells[8]));
        }
        return Collections.unmodifiableMap(table);
    }

    private static int skill(String name) {
        if ("STRENGTH".equals(name)) return Skills.STRENGTH;
        if ("AGILITY".equals(name)) return Skills.AGILITY;
        throw new IllegalStateException("Fishing table names an unsupported side skill " + name);
    }

    private static Map<Integer, Spot> spots() {
        Map<Integer, Spot> table = new TreeMap<Integer, Spot>();
        for (String[] cells : read("/native950/fishing-spots-950.tsv", 13)) {
            int npcId = Integer.parseInt(cells[0]), slot = Integer.parseInt(cells[1]);
            if (slot < 1 || slot > 5) throw new IllegalStateException("Fishing spot slot out of range: " + slot);
            List<Mode> modes = new ArrayList<Mode>();
            for (String mode : cells[7].split("\\|")) {
                int colon = mode.indexOf(':');
                if (colon < 1) throw new IllegalStateException("Bad Fishing mode cell " + mode);
                modes.add(new Mode(Integer.parseInt(mode.substring(0, colon)), catches(mode.substring(colon + 1))));
            }
            Catch[] barehand = "-".equals(cells[8]) ? new Catch[0] : catches(cells[8]);
            Spot spot = new Spot(npcId, slot, cells[2], cells[3], Integer.parseInt(cells[4]),
                    Integer.parseInt(cells[5]), Integer.parseInt(cells[6]), modes.toArray(new Mode[modes.size()]),
                    barehand, Integer.parseInt(cells[9]), "nomatic".equals(cells[10]), cells[11], cells[12]);
            if (table.put(Integer.valueOf(spot.key()), spot) != null)
                throw new IllegalStateException("Duplicate Fishing spot row " + npcId + "/" + slot);
        }
        return Collections.unmodifiableMap(table);
    }

    private static Catch[] catches(String list) {
        String[] keys = list.split(",");
        Catch[] fish = new Catch[keys.length];
        for (int i = 0; i < keys.length; i++) {
            fish[i] = FISH.get(keys[i]);
            if (fish[i] == null) throw new IllegalStateException("Fishing spot names an unknown catch " + keys[i]);
        }
        return fish;
    }

    private static Map<Integer, List<SpawnRow>> spawns() {
        Map<Integer, List<SpawnRow>> table = new TreeMap<Integer, List<SpawnRow>>();
        for (String[] cells : read("/native950/fishing-spawns-950.tsv", 6)) {
            SpawnRow row = new SpawnRow(Integer.parseInt(cells[0]), Integer.parseInt(cells[1]),
                    Integer.parseInt(cells[2]), Integer.parseInt(cells[3]), cells[4], cells[5]);
            if (row.plane < 0 || row.plane > 3 || row.x < 0 || row.y < 0)
                throw new IllegalStateException("Fishing spawn row out of range: " + row.npcId);
            Integer region = Integer.valueOf(row.regionId());
            List<SpawnRow> bucket = table.get(region);
            if (bucket == null) table.put(region, bucket = new ArrayList<SpawnRow>());
            bucket.add(row);
        }
        for (Map.Entry<Integer, List<SpawnRow>> entry : table.entrySet())
            entry.setValue(Collections.unmodifiableList(entry.getValue()));
        return Collections.unmodifiableMap(table);
    }

    private static List<String[]> read(String resource, int columns) {
        InputStream in = Native950FishingTables.class.getResourceAsStream(resource);
        if (in == null) throw new IllegalStateException("Missing 950 Fishing table " + resource);
        List<String[]> rows = new ArrayList<String[]>();
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new InputStreamReader(in, "ISO-8859-1"));
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                if (line.length() == 0 || line.charAt(0) == '#') continue;
                String[] cells = line.split("\t", -1);
                if (cells.length != columns)
                    throw new IllegalStateException(resource + ": expected " + columns + " columns, got "
                            + cells.length + " in \"" + line + "\"");
                for (int i = 0; i < cells.length; i++) cells[i] = cells[i].trim();
                rows.add(cells);
            }
        } catch (IOException broken) {
            throw new IllegalStateException(broken);
        } finally { close(reader); }
        if (rows.isEmpty()) throw new IllegalStateException("Empty 950 Fishing table " + resource);
        return rows;
    }

    private static void close(java.io.Closeable stream) {
        if (stream != null) try { stream.close(); } catch (IOException ignored) { }
    }

    /** Diagnostic only: the table sizes the report and the acceptance program quote. */
    public static String summary() {
        int spawnRows = 0;
        for (List<SpawnRow> rows : SPAWNS.values()) spawnRows += rows.size();
        return FISH.size() + " catches, " + SPOTS.size() + " spot rows, " + spawnRows + " spawn rows in "
                + SPAWNS.size() + " regions";
    }
}
