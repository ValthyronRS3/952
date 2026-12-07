package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Drop cleaners: the [[Bonecrusher]], [[Herbicide]] and [[Seedicide]] (RS3 wiki, fetched 27 Sep 2026).
 *
 * <p>While one is in the backpack, worn in the pocket slot, or on the Slayer tool belt (after the
 * 500-point [[Slayer Rewards]] Learn unlock), selected unnoted bones, grimy herbs and seeds dropped by a
 * native kill are destroyed for the published experience instead of landing on the floor: the bury XP,
 * twice the cleaning XP and twice the planting XP respectively. Herbs the player cannot clean are left
 * alone; seeds above the player's Farming level are destroyed without experience. Nothing is destroyed
 * until the player has chosen their settings. The purchased, enabled Herbicide collector stores
 * unburned herbs in a carried Herb bag or the backpack. Rows are {@code drop-cleaners-950.tsv}.
 *
 * <p>APPROXIMATION: bonecrusher/seedicide settings are chosen
 * per wiki table section through chatbox pages. Herbicide uses native interface 1006 individual choices.
 * Persisted in feature tag {@link #TAG}.
 */
public final class Native950DropCleaners {
    public static final int TAG = 48, VERSION = 1, BYTES = 17;
    public static final int BONECRUSHER = 18337, HERBICIDE = 19675, SEEDICIDE = 31188;
    /** [[Slayer Rewards]] Learn tab price for each tool belt attachment. */
    public static final int LEARN_COST = 500;

    public enum Kind {
        BONE(BONECRUSHER, Skills.PRAYER, "Bonecrusher", "crushes", new String[]{"normal_bones", "animal_bones", "dragon_bones"},
                new String[]{"Normal bones", "Animal bones", "Dragon bones"}),
        HERB(HERBICIDE, Skills.HERBLORE, "Herbicide", "burns", new String[]{"band0", "band1", "band2", "band3", "band4"},
                new String[]{"Guam to harralander", "Ranarr to wergali", "Avantoe to snapdragon", "Cadantine to torstol", "Fellstalk"}),
        SEED(SEEDICIDE, Skills.FARMING, "Seedicide", "destroys", new String[]{"vegetable_seeds", "hops_seeds", "flower_seeds",
                "herb_seeds", "bush_seeds", "tree_seeds", "fruit_tree_seeds", "herblore_habitat_seeds", "other_seeds"},
                new String[]{"Vegetable seeds", "Hops seeds", "Flower seeds", "Herb seeds", "Bush seeds", "Tree seeds",
                        "Fruit tree seeds", "Herblore Habitat seeds", "Other seeds"});
        public final int item, skill;
        public final String name, verb;
        final String[] keys;
        public final String[] labels;
        Kind(int item, int skill, String name, String verb, String[] keys, String[] labels) {
            this.item = item; this.skill = skill; this.name = name; this.verb = verb; this.keys = keys; this.labels = labels;
        }
        public int categories() { return keys.length; }
        int bit() { return 1 << ordinal(); }
        static Kind of(int item) { for (Kind k : values()) if (k.item == item) return k; return null; }
    }

    public static final class Row {
        public final Kind kind;
        public final int item, level, category;
        public final double xp;
        public final String name;
        Row(Kind kind, int item, int level, double xp, int category, String name) {
            this.kind = kind; this.item = item; this.level = level; this.xp = xp; this.category = category; this.name = name;
        }
    }

    private static final Map<Integer, Row> ROWS = load();
    private Native950DropCleaners() { }

    public static Row row(int itemId) { return ROWS.get(itemId); }
    public static List<Row> rows() { return Collections.unmodifiableList(new ArrayList<>(ROWS.values())); }

    private static Map<Integer, Row> load() {
        Map<Integer, Row> out = new LinkedHashMap<>();
        try (InputStream in = Native950DropCleaners.class.getResourceAsStream("/native950/drop-cleaners-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing drop-cleaners-950.tsv");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] f = line.split("\t");
                if (f.length != 6) throw new IllegalStateException("Invalid drop cleaner row: " + line);
                Kind kind = "bone".equals(f[0]) ? Kind.BONE : "herb".equals(f[0]) ? Kind.HERB : "seed".equals(f[0]) ? Kind.SEED : null;
                int item = Integer.parseInt(f[1]), level = Integer.parseInt(f[2]);
                double xp = Double.parseDouble(f[3]);
                int category = kind == Kind.HERB ? herbBand(level) : indexOf(kind == null ? new String[0] : kind.keys, f[4]);
                if (kind == null || item < 1 || level < 1 || level > 120 || !(xp > 0) || xp > 10000 || category < 0)
                    throw new IllegalStateException("Invalid drop cleaner row: " + line);
                if (out.put(item, new Row(kind, item, level, xp, category, f[5])) != null)
                    throw new IllegalStateException("Duplicate drop cleaner item " + item);
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        return Collections.unmodifiableMap(out);
    }
    static int herbBand(int level) { return level <= 20 ? 0 : level <= 41 ? 1 : level <= 59 ? 2 : level <= 75 ? 3 : 4; }
    private static int indexOf(String[] keys, String key) { for (int i = 0; i < keys.length; i++) if (keys[i].equals(key)) return i; return -1; }

    /** Cache identity check: every row names the pinned 950 item. */
    public static void verifyCacheBindings() {
        for (Kind k : Kind.values()) {
            com.rs.cache.loaders.ItemDefinitions d = Native950CacheItems.definition(k.item);
            if (d == null || !k.name.equals(d.name)) throw new IllegalStateException("Changed 950 drop cleaner " + k.item);
        }
        for (Row r : ROWS.values()) {
            com.rs.cache.loaders.ItemDefinitions d = Native950CacheItems.definition(r.item);
            if (d == null || d.name == null || !d.name.equalsIgnoreCase(r.name) || d.certTemplateId >= 0)
                throw new IllegalStateException("Changed 950 drop cleaner row " + r.item + " " + r.name);
        }
    }

    // ---- persisted state: version, learned belt unlocks, one selection mask per cleaner.
    static int[] state(Player p) {
        byte[] raw = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        int[] s = new int[4];
        if (raw == null || !Native950Herbicide.validSaved(raw)) return s;
        ByteBuffer b = ByteBuffer.wrap(raw, 1, BYTES - 1);
        s[0] = b.getInt() & 7;
        for (Kind k : Kind.values()) s[1 + k.ordinal()] = b.getInt() & ((1 << k.categories()) - 1);
        return s;
    }
    static void store(Player p, int[] s) {
        if (Native950Herbicide.saveLegacy(p, s)) return;
        boolean empty = s[0] == 0 && s[1] == 0 && s[2] == 0 && s[3] == 0;
        Native950FeatureState.put(p, TAG, empty ? null : ByteBuffer.allocate(BYTES).put((byte) VERSION)
                .putInt(s[0]).putInt(s[1]).putInt(s[2]).putInt(s[3]).array());
    }
    public static boolean learned(Player p, Kind k) { return (state(p)[0] & k.bit()) != 0; }
    public static int selection(Player p, Kind k) { return state(p)[1 + k.ordinal()]; }
    public static boolean selected(Player p, Kind k, int category) { return (selection(p, k) & (1 << category)) != 0; }
    static void setSelection(Player p, Kind k, int mask) {
        if (k == Kind.HERB && Native950Herbicide.selectBands(p, mask)) return;
        int[] s = state(p); s[1 + k.ordinal()] = mask & ((1 << k.categories()) - 1); store(p, s);
    }
    public static void toggle(Player p, Kind k, int category) {
        if (category < 0 || category >= k.categories()) return;
        setSelection(p, k, selection(p, k) ^ (1 << category));
    }
    public static void selectAll(Player p, Kind k, boolean on) { setSelection(p, k, on ? (1 << k.categories()) - 1 : 0); }

    /** [[Slayer Rewards]] Learn: "Learn how to attach the bonecrusher/herbicide/seedicide to your tool belt" (500 points). */
    static String learn(Player p, Kind k) {
        if (learned(p, k)) return "You already know how to attach the " + k.name.toLowerCase() + " to your tool belt.";
        if (!p.getNative950Slayer().spend(LEARN_COST)) return "This ability costs " + LEARN_COST + " Slayer points.";
        int[] s = state(p); s[0] |= k.bit(); store(p, s);
        return "You learn how to attach the " + k.name.toLowerCase() + " to your tool belt. Use it on your tool belt from your backpack.";
    }
    /** Tool belt admission for the three Slayer belt rows; null for other tools. */
    static String beltRefusal(Player p, int itemId) {
        Kind k = Kind.of(itemId);
        if (k == null) return null;
        return learned(p, k) ? null : "You need to learn how to attach the " + k.name.toLowerCase()
                + " to your tool belt from a Slayer master first (" + LEARN_COST + " Slayer points).";
    }

    /** Backpack, pocket slot, or the Slayer belt. It has no effect from the bank. */
    public static boolean carried(Player p, Kind k) {
        try {
            if (p.getInventory() != null && p.getInventory().containsItem(k.item, 1)) return true;
            Item pocket = p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_POCKET);
            if (pocket != null && pocket.getId() == k.item) return true;
        } catch (RuntimeException unavailable) { return false; }
        return learned(p, k) && Native950Toolbelt.has(p, k.item);
    }

    /**
     * Called for each item of a native kill drop before it is placed. True when the item was destroyed
     * (and experience awarded where the level allows); the caller then places nothing.
     */
    public static boolean consume(Player p, Item item) {
        if (p == null || !p.isNative950() || p.hasFinished() || item == null || item.getAmount() < 1) return false;
        if (Native950PrayerAttuned.consumeAsh(p, item)) return true; // SKILLS11P2 prayer: attuned ectoplasmator scatters demonic ashes
        if (Native950HerbloreBag.index(item.getId()) >= 0) return Native950Herbicide.consume(p, item);
        Row r = ROWS.get(item.getId());
        if (r == null || !selected(p, r.kind, r.category) || !carried(p, r.kind)) return false;
        int level = p.getSkills().getLevelForXp(r.kind.skill);
        // Herbicide: "It only destroys herbs that the player has the Herblore level to clean."
        if (r.kind == Kind.HERB && level < r.level) return false;
        double xp = r.kind == Kind.BONE || level >= r.level ? r.xp * item.getAmount() : 0;
        boolean rider = r.kind == Kind.BONE && Native950PrayerEquipment.dragonRider(p, item.getId()); // SKILLS11 prayer: Dragon Rider amulet x2
        if (rider) xp *= 2;
        if (r.kind == Kind.BONE) Native950PrayerEquipment.buried(p, item.getId(), item.getAmount()); // SKILLS11 prayer: bone necklaces
        if (xp > 0) {
            p.getSkills().addXp(r.kind.skill, xp);
            if (r.kind == Kind.BONE && !rider) Native950InventionSupportDevices.sanctified(p, r.xp, false, item.getAmount()); // BIG8P2 invention: auto-sanctifier
            // Seedicide: "Experience gained from Seedicide can result in gaining the Farming pet".
            if (r.kind == Kind.SEED) Native950SkillingPets.experience(p, r.kind.skill, xp);
        }
        if(r.kind==Kind.BONE)Native950DgTasks.mark(p,570,1);
        p.sendFilteredMessage("Your " + r.kind.name.toLowerCase() + " " + r.kind.verb + " the "
                + r.name.toLowerCase() + (item.getAmount() > 1 ? " (" + item.getAmount() + ")" : "") + ".");
        return true;
    }

    public static boolean handlesOption(int itemId, String option) {
        return Kind.of(itemId) != null && ("Settings".equalsIgnoreCase(option) || "Inspect".equalsIgnoreCase(option));
    }
    public static void openSettings(Player p, int itemId) {
        Kind k = Kind.of(itemId);
        if (p == null || k == null) return;
        if (k == Kind.HERB) { Native950HerbicideUi.open(p); return; }
        p.getDialogueManager().startDialogue(new Native950DropCleanerDialogue(k));
    }
}
