package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.player.Player;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;

/**
 * Stream death2 (#7 round 2): the gravestone tier table, read from the cache rather than typed in.
 *
 * <h2>Where every column comes from</h2>
 * <ul>
 * <li><b>name</b> - enum <b>1099</b> keyed by tier: 0 "Memorial plaque", 1 "Flag", 2 "Small gravestone",
 *     3 "Ornate gravestone", 4 "Font of Life", 5 "Stele", 6-10 the four god symbols plus Armadyl,
 *     11 "Ancient symbol", 12 "Angel of Death", 13 "Royal dwarven gravestone", 14/15 the Halloween statues.
 *     This is exactly the wiki "Gravestone" #Types of gravestones table, in the same order.</li>
 * <li><b>description</b> - enum <b>1100</b>, the shop blurb the client prints.</li>
 * <li><b>cost</b> - enum <b>1101</b>: 0 / 50 / 500 / 5,000 / 50,000 x8 / 500,000 x2 / 0 / 0 coins. Identical
 *     to the wiki's Cost column, so the tier prices are retail, not local approximations.</li>
 * <li><b>intact NPC</b> - enum <b>1098</b> (no entry for tier 0). Each family is intact, +1 "broken",
 *     +2 "collapsing", every one publishing Inspect/Repair/Bless exactly like the family the previous pass
 *     already uses. Tier 0 resolves to NPC <b>6565</b>: it is the only Inspect/Repair/Bless family outside
 *     enum 1098 whose param 356 is 175, the Memorial plaque's own 1:45 duration, which is what identifies it.</li>
 * <li><b>duration</b> - NPC param <b>356</b> on the intact form, in hundredths of a minute, which is how the
 *     client's own shop script 687 reads it (<code>value/100</code> minutes and
 *     <code>scale(value%100, 100, 60)</code> seconds). 175 -&gt; 1:45, 200 -&gt; 2:00, 225 -&gt; 2:15,
 *     250 -&gt; 2:30, 275 -&gt; 2:45, 300 -&gt; 3:00: the wiki's Duration column, exactly.</li>
 * <li><b>claim reduction</b> - the switch table of client script <b>687</b> (the shop entry renderer), whose
 *     14 cases print "Reduces reclaim costs by N%": tier 0 -&gt; none, 1-2 -&gt; 1%, 3 -&gt; 2%, 4-11 -&gt; 3%,
 *     12 -&gt; 4%, 13 -&gt; 5%, and tiers 14/15 fall to the default with no reduction. Again the wiki's
 *     Claim reduction column, exactly.</li>
 * </ul>
 *
 * <h2>Which tiers this tree can sell</h2>
 * The wiki gates every tier above the default behind a quest, bought from Father Aereck in Lumbridge Church
 * (after The Restless Ghost) or Blasidar the sculptor in Keldagrim (after The Giant Dwarf). Only The
 * Restless Ghost exists in this tree, so only tiers 1-3 are {@link #available}; 4-13 need The Giant Dwarf,
 * King of the Dwarves, Land of the Goblins, Temple of Ikov or Desert Treasure, and 14/15 need Noumenon
 * Favour or spooky tokens. Their rows are still read and pinned so a later quest stream only raises the gate.
 */
public final class Native950GravestoneTiers {
    public static final int MAX_TIER = 15, DEFAULT_TIER = 0, DEFAULT_MARKER = 6565;
    /** The highest tier this tree can sell: The Restless Ghost unlocks 1-3 and nothing unlocks 4+. */
    public static final int MAX_AVAILABLE_TIER = 3;
    /** enum ids: name, description, cost, intact NPC. */
    public static final int NAME_ENUM = 1099, TEXT_ENUM = 1100, COST_ENUM = 1101, NPC_ENUM = 1098;
    /** NPC param holding the initial duration in hundredths of a minute (client script 687). */
    public static final int DURATION_PARAM = 356;
    private static final String PINS = "/native950/death2-950.properties";
    /** Claim reduction per tier, from client script 687's switch table. */
    private static final int[] REDUCTION = { 0, 1, 1, 2, 3, 3, 3, 3, 3, 3, 3, 3, 4, 5, 0, 0 };

    private static Object store;
    private static List<Tier> tiers = Collections.emptyList();
    private Native950GravestoneTiers() { }

    public static final class Tier {
        public final int key, marker, broken, collapsing, cost, ticks, reductionPercent;
        public final String name, description;
        Tier(int key, int marker, int cost, int ticks, int reductionPercent, String name, String description) {
            this.key = key; this.marker = marker; this.broken = marker + 1; this.collapsing = marker + 2;
            this.cost = cost; this.ticks = ticks; this.reductionPercent = reductionPercent;
            this.name = name; this.description = description;
        }
        /** The wiki prints the duration as m:ss; one tick is 0.6 seconds. */
        public String duration() {
            int seconds = ticks * 3 / 5, minutes = seconds / 60, rest = seconds % 60;
            return minutes + ":" + (rest < 10 ? "0" : "") + rest;
        }
        public boolean available() { return key >= 1 && key <= MAX_AVAILABLE_TIER; }
    }

    // ------------------------------------------------------------------ cache table

    public static synchronized List<Tier> tiers() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return Collections.emptyList();
        if (store == Cache.STORE) return tiers;
        List<Tier> loaded = load();
        tiers = Collections.unmodifiableList(loaded);
        store = Cache.STORE;
        return tiers;
    }

    private static List<Tier> load() {
        verifyCacheBindings();
        RS3ClientScriptMap names = RS3ClientScriptMap.getMap(NAME_ENUM);
        RS3ClientScriptMap texts = RS3ClientScriptMap.getMap(TEXT_ENUM);
        RS3ClientScriptMap costs = RS3ClientScriptMap.getMap(COST_ENUM);
        RS3ClientScriptMap markers = RS3ClientScriptMap.getMap(NPC_ENUM);
        if (names == null || texts == null || costs == null || markers == null)
            throw new IllegalStateException("Missing 950 gravestone tier enums");
        List<Tier> loaded = new ArrayList<Tier>();
        for (int key = 0; key <= MAX_TIER; key++) {
            Object name = names.getValue(key), text = texts.getValue(key), cost = costs.getValue(key);
            Object marker = key == DEFAULT_TIER ? Integer.valueOf(DEFAULT_MARKER) : markers.getValue(key);
            if (!(name instanceof String) || !(text instanceof String) || !(cost instanceof Integer) || !(marker instanceof Integer))
                throw new IllegalStateException("950 gravestone tier " + key + " is incomplete");
            int intact = ((Integer) marker).intValue(), coins = ((Integer) cost).intValue();
            if (coins < 0 || coins > 1000000) throw new IllegalStateException("950 gravestone tier " + key + " cost out of range");
            int hundredths = duration(intact);
            // Hundredths of a minute -> engine ticks: 0.6 seconds per tick, so ticks = hundredths*60/100/0.6.
            int ticks = hundredths * 60 / 100 * 1000 / 600;
            if (ticks < 1 || ticks > Native950Gravestones.BLESS_TICKS)
                throw new IllegalStateException("950 gravestone tier " + key + " duration out of range: " + hundredths);
            forms(intact);
            loaded.add(new Tier(key, intact, coins, ticks, REDUCTION[key], (String) name, (String) text));
        }
        return loaded;
    }

    private static int duration(int intact) {
        NPCDefinitions definition = npc(intact);
        Object value = definition.clientScriptData == null ? null : definition.clientScriptData.get(Integer.valueOf(DURATION_PARAM));
        if (!(value instanceof Integer)) throw new IllegalStateException("950 gravestone marker " + intact + " has no param " + DURATION_PARAM);
        int hundredths = ((Integer) value).intValue();
        if (hundredths < 100 || hundredths > 500) throw new IllegalStateException("950 gravestone marker " + intact + " param " + DURATION_PARAM + " = " + hundredths);
        return hundredths;
    }

    /** Every tier family must publish the same Inspect/Repair/Bless contract the router relies on. */
    private static void forms(int intact) {
        expect(intact, "Inspect", null, "Bless");
        expect(intact + 1, "Inspect", "Repair", "Bless");
        expect(intact + 2, "Inspect", "Repair", "Bless");
    }
    private static void expect(int id, String option1, String option3, String option4) {
        NPCDefinitions d = npc(id);
        String[] options = d.menuOptions == null ? new String[5] : d.menuOptions;
        if (d.size != 1 || options.length < 5 || !Objects.equals(option1, options[0]) || options[1] != null
                || !Objects.equals(option3, options[2]) || !Objects.equals(option4, options[3]) || options[4] != null
                || d.transformTo != null || d.name == null)
            throw new IllegalStateException("950 NPC " + id + " no longer matches the gravestone contract: " + d.name + " " + Arrays.toString(options));
    }
    private static NPCDefinitions npc(int id) {
        byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
        if (raw == null) throw new IllegalStateException("Missing 950 NPC " + id);
        return NPCDefinitions.decodeStrict947(id, raw, null);
    }

    private static Object verified;

    /** Every pinned enum, NPC and item definition must still hash to what this stream recorded. */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("Gravestone tiers require the paired 950 cache");
        if (verified == Cache.STORE) return;
        Properties pins = new Properties();
        try (InputStream in = Native950GravestoneTiers.class.getResourceAsStream(PINS)) {
            if (in == null) throw new IllegalStateException("Missing 950 death2 bindings " + PINS);
            pins.load(in);
        } catch (java.io.IOException failure) { throw new IllegalStateException(failure); }
        if (!"950".equals(pins.getProperty("revision"))) throw new IllegalStateException("death2 bindings are not revision 950");
        for (String key : pins.stringPropertyNames()) {
            if ("revision".equals(key)) continue;
            int split = key.indexOf('.');
            if (split < 0) throw new IllegalStateException("Unexpected death2 binding key " + key);
            String kind = key.substring(0, split);
            // The gravestone timer HUD shares this stream's pin file and verifies its own kinds.
            if (Native950GraveTimerHud.ownsPin(kind)) continue;
            int id = Integer.parseInt(key.substring(split + 1));
            byte[] raw;
            if ("npc".equals(kind)) raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            else if ("item".equals(kind)) raw = Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255);
            else if ("enum".equals(kind)) raw = Cache.STORE.getIndexes()[17].getFile(id >>> 8, id & 255);
            else throw new IllegalStateException("Unexpected death2 binding kind " + kind);
            if (raw == null || !pins.getProperty(key).equals(sha256(raw)))
                throw new IllegalStateException("Changed 950 death2 definition " + key);
        }
        verified = Cache.STORE;
    }
    private static String sha256(byte[] raw) {
        try {
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }

    // ------------------------------------------------------------------ lookups

    public static Tier tier(int key) {
        List<Tier> table = tiers();
        return key < 0 || key >= table.size() ? null : table.get(key);
    }

    /** The character's own tier, falling back to the default when the saved key is out of range. */
    public static Tier of(Player player) {
        Tier chosen = tier(player == null ? DEFAULT_TIER : Native950DeathExtras.tier(player));
        return chosen != null ? chosen : tier(DEFAULT_TIER);
    }

    /** Tiers this tree can actually sell, in table order. */
    public static List<Tier> available() {
        List<Tier> out = new ArrayList<Tier>();
        for (Tier tier : tiers()) if (tier.available()) out.add(tier);
        return out;
    }

    /** The tier's claim reduction applied to a reclaim fee, rounding in the player's favour. */
    public static int reduce(int fee, int reductionPercent) {
        if (fee < 0 || reductionPercent < 0 || reductionPercent > 100) throw new IllegalArgumentException("Invalid claim reduction");
        long kept = (long) fee * (100 - reductionPercent) / 100;
        return (int) Math.max(0, Math.min(fee, kept));
    }

    // ------------------------------------------------------------------ inscriptions

    /**
     * Wiki "Gravestone" #Types of gravestones, <b>Text</b> column, one row per tier key, each paired with
     * the cache name enum 1099 publishes for that key so a table that ever disagrees with the cache falls
     * back to the default wording instead of printing another tier's epitaph. {@code {name}} is the dead
     * character, {@code {minutes}} the elapsed minutes the two "In loving memory" rows print, and
     * {@code {His}} the possessive the royal dwarven row uses.
     *
     * <p>The Halloween statues (keys 14 and 15) are in a separate wiki table that has no Text column, so
     * they deliberately have no row here and read as the default "In memory of" plaque. Stated, not
     * invented. Keys 4-15 are unreachable while {@link #MAX_AVAILABLE_TIER} is 3; the table is complete
     * anyway so a later quest stream only has to raise that gate.
     */
    private static final String[][] INSCRIPTIONS = {
        { "Memorial plaque", "In memory of {name}, who died here." },
        { "Flag", "In memory of {name}, who died here." },
        { "Small gravestone", "In loving memory of our dear friend {name}, who died in this place {minutes} ago." },
        { "Ornate gravestone", "In loving memory of our dear friend {name}, who died in this place {minutes} ago." },
        { "Font of Life", "In your travels, pause awhile to remember {name}, who passed away at this spot." },
        { "Stele", "In your travels, pause awhile to remember {name}, who passed away at this spot." },
        { "Symbol of Saradomin", "{name}, an enlightened servant of Saradomin, perished in this place." },
        { "Symbol of Zamorak", "{name}, a most bloodthirsty follower of Zamorak, perished in this place." },
        { "Symbol of Guthix", "{name}, who walked with the Balance of Guthix, perished in this place." },
        { "Symbol of Bandos", "{name}, a vicious warrior dedicated to Bandos, perished in this place." },
        { "Symbol of Armadyl", "{name}, a follower of the Law of Armadyl, perished in this place." },
        { "Ancient symbol", "{name}, servant of the Unknown Power, perished in this place." },
        { "Angel of Death", "Ye frail mortals who gaze upon this sight, forget not the fate of {name}, once mighty, now surrendered to the inescapable grasp of destiny. Requiescat in pace." },
        { "Royal dwarven gravestone", "Here lies {name}, friend of dwarves. Great in life, glorious in death. {His} name lives on in song and story." },
    };

    /** The default plaque's wording: what an undocumented tier reads as. */
    public static final String DEFAULT_INSCRIPTION = INSCRIPTIONS[DEFAULT_TIER][1];

    /**
     * The inscription another character reads off a grave of this tier. {@code tierName} is the name the
     * cache published for the grave that was bought - a tier whose name no longer matches this table's
     * row reads as the default plaque instead of another tier's epitaph. {@code minutes} is the elapsed
     * time measured from the grave's own starting timer; {@code male} only selects His/Her.
     */
    public static String inscription(int key, String tierName, String display, int minutes, boolean male) {
        String text = key >= 0 && key < INSCRIPTIONS.length && INSCRIPTIONS[key][0].equals(tierName)
                ? INSCRIPTIONS[key][1] : DEFAULT_INSCRIPTION;
        int elapsed = Math.max(0, minutes);
        return text.replace("{name}", display == null ? "" : display)
                .replace("{minutes}", elapsed + " minute" + (elapsed == 1 ? "" : "s"))
                .replace("{His}", male ? "His" : "Her");
    }

    /** The cache name this table expects for a tier key, for the tests and the report. */
    static String inscriptionName(int key) { return key >= 0 && key < INSCRIPTIONS.length ? INSCRIPTIONS[key][0] : null; }

    /** How many tier keys the wiki documents an inscription for (the two Halloween statues have none). */
    static int inscriptionRows() { return INSCRIPTIONS.length; }
}
