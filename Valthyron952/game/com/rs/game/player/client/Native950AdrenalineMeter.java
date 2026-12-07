package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;

import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/**
 * The adrenaline meter's client contract, and the one number three previous rounds refused to
 * invent: what an ordinary swing generates.
 *
 * <h2>Why the refusal is over</h2>
 *
 * The cache row is still silent. The three {@code Basic<nbsp>Attack} rows of this cache
 * ({@link #BASIC_ATTACK_ROWS}) carry {@code 2793}, {@code 2794}, {@code 8170 = 1} and {@code 5542}
 * and <b>no</b> {@code 2800} (gain), {@code 2796} (cooldown) or {@code 2807} (level). Previous
 * rounds were right about that and this class re-asserts it in {@link #verifyCacheBindings()}
 * rather than quietly assuming otherwise.
 *
 * <p>What changed is the sourcing, not the cache. The RS3 wiki is this project's declared source of
 * truth for <em>mechanics</em>, and it publishes the number outright:
 *
 * <ul>
 * <li><b>Basic attacks</b>: "All basic attacks operate on a fixed 1.8 second global cooldown. They
 *     have no level requirements and are single-target abilities." / "Basic attacks are
 *     automatically triggered during combat unless this is toggled off..." / <b>"Like all other
 *     basic abilities, they generate 9% adrenaline per cast."</b></li>
 * <li><b>Adrenaline</b> -&gt; Gaining: <b>"Basic abilities, including basic attacks: +9%, with a
 *     few exceptions (e.g. Adaptive Strike grants 12% instead)"</b>.</li>
 * <li><b>Auto-attack</b>: "With the combat style modernisation update in March 2026, auto-attacks
 *     were removed from the game and replaced by basic attacks, which have the major distinction of
 *     being a type of ability."</li>
 * </ul>
 *
 * So the engine's ordinary swing <em>is</em> the modern basic attack, and its gain is published.
 *
 * <h2>Why that wiki page describes THIS revision</h2>
 *
 * {@link #verifyCacheBindings()} re-derives the fingerprint of the 2 March 2026 Combat Style
 * Modernisation from the cache itself, so the citation cannot be applied to a cache it does not
 * describe: the threshold kind ({@code 2799 == 3}) is <b>gone from melee, ranged and magic and kept
 * on Defence and Constitution</b>, the enhanced kind ({@code 2799 == 2}) is present in melee,
 * ranged and magic, and exactly those three books carry a {@code Basic<nbsp>Attack} row.
 *
 * <h2>What 9% is in this cache's units</h2>
 *
 * Of the 29 rows this cache marks {@code 2799 == 1} (basic), 27 carry {@code 2800 = 90}; the only
 * exceptions are Adaptive Strike ({@code 120}) and the Constitution row Siphon ({@code 0}). That is
 * the Adrenaline page's sentence verbatim, so <b>9% = {@value #BASIC_ATTACK_GAIN} units</b> of the
 * 0..{@value #MAX} meter. The percentage is the wiki's; the unit conversion is the cache's own; and
 * {@link #verifyCacheBindings()} refuses if either stops holding.
 *
 * <h2>The meter itself</h2>
 *
 * varp {@value #VARP}, published by {@link Native950Abilities#refresh(com.rs.game.player.Player)}.
 * {@code 1430:57} ("Toggle Special Attack" - RS3 wiki <i>Adrenaline</i>: "Clicking the adrenaline
 * bar activates the Weapon Special Attack ability") carries varp {@value #VARP} in its own
 * {@code varpTransmit} list, and script {@value #METER_SCRIPT} - wired to the bar by
 * {@value #METER_LOADER} - reads it against the literal {@value #MAX}.
 *
 * <p><b>The repaint path, disassembled (r5 verification).</b> Round 5's implementation said the
 * last link - the client redrawing when the varp changes - could not be shown headlessly. It can,
 * from the client's own authored scripts, and {@link #meter()} now asserts the whole chain rather
 * than only the transmit list. Decoded with {@code tools/verify_950_ui_scripts.py} and the
 * {@code opcodeMap947to950} of {@code protocol-analysis/ui-scripts-950-evidence.json} (950
 * {@code getvar} is opcode {@code 0x5d7}, the 947 {@code 0x1ca}):
 *
 * <pre>
 * 1430:57  varpTransmit=[679]  onVarpTransmit=[8121, self]
 * script 8121: iload 0 ; push 1 ; gosub 8125 ; return          (4 instructions)
 * script 8125: ... iload 0 ; getvar 173824 (= 679&lt;&lt;8) ; push 1000 ; ... ; gosub 8126
 * script 8126: ... push 100 ; scale ... - the percentage the player reads, and the bar fill
 * </pre>
 *
 * So a {@code VARP_LARGE(679, value)} frame makes the client run 8121 on this component, which
 * redraws the meter from varp {@value #VARP} against {@value #MAX}. What is still <em>not</em>
 * proven is only that pixels reach the screen: no client renders in an acceptance.
 */
public final class Native950AdrenalineMeter {
    /** The main action bar; the meter lives on it. */
    public static final int BAR = Native950ActionBar.FACE;
    /** The adrenaline varp and the literal maximum script {@value #METER_SCRIPT} measures it against. */
    public static final int VARP = 679, MAX = Native950AbilityBook.MAX;
    /** "they generate 9% adrenaline per cast" (Basic attacks) = 90 units of the 0..1000 meter. */
    public static final int BASIC_ATTACK_GAIN = 90;
    /** "a fixed 1.8 second global cooldown" (Basic attacks): three game ticks between casts. */
    public static final int BASIC_ATTACK_TICKS = Native950AbilityBook.GLOBAL_TICKS;
    /** The gain every ordinary basic row of this cache carries in struct 2800; the unit anchor. */
    public static final int BASIC_GAIN_PARAM = 2800, KIND_PARAM = 2799, NAME_PARAM = 2794,
            COOLDOWN_PARAM = 2796, LEVEL_PARAM = 2807, TARGETING_PARAM = 8170;
    /** The meter band of 1430: the bar sprite, the special-attack toggle pair and its client toggle. */
    public static final int[] METER_COMPONENTS = {55, 56, 57, 59};
    /** {@value #METER_LOADER} wires {@value #METER_SCRIPT} onto the bar; {@value #METER_SCRIPT} reads the varp. */
    public static final int METER_LOADER = 8110, METER_SCRIPT = 8125;
    /** 1430:57's own {@code onVarpTransmit} hook: the script the client runs when varp 679 changes. */
    public static final int METER_TRANSMIT = 8121;
    public static final int[] METER_SCRIPTS = {METER_LOADER, METER_TRANSMIT, METER_SCRIPT};
    /** The component whose own varpTransmit list names the adrenaline varp. */
    public static final int SPECIAL_COMPONENT = 57;
    public static final String SPECIAL_OPTION = "Toggle Special Attack";
    /** {book type code, enum row, struct} of every {@code Basic<nbsp>Attack} row in this cache. */
    public static final int[][] BASIC_ATTACK_ROWS = {
        {Native950AbilityBook.MELEE, 100, 49531},
        {Native950AbilityBook.RANGED, 100, 52795},
        {Native950AbilityBook.MAGIC, 258, 52777},
    };
    /** The literal the cache stores for the row name: the markup token, not a real space. */
    public static final String BASIC_ATTACK_NAME = "Basic<nbsp>Attack";
    /** The five ability book enums, and which of them the modernisation left thresholds on. */
    public static final int[] BOOK_ENUMS = {Native950AbilityBook.MELEE_ENUM, Native950AbilityBook.DEFENCE_ENUM,
            6737, Native950AbilityBook.RANGED_ENUM, Native950AbilityBook.MAGIC_ENUM};
    /** Books the 2026 update removed the threshold kind from. */
    public static final int[] NO_THRESHOLD_ENUMS = {Native950AbilityBook.MELEE_ENUM,
            Native950AbilityBook.RANGED_ENUM, Native950AbilityBook.MAGIC_ENUM};
    /** Books that kept it ("Defence and Constitution thresholds remain"). */
    public static final int[] THRESHOLD_ENUMS = {Native950AbilityBook.DEFENCE_ENUM, 6737};
    /** The census this cache must still produce, or the wiki citation no longer describes it. */
    public static final int BASIC_ROWS = 29, BASIC_ROWS_AT_NINE_PERCENT = 27;
    /** The two rows the Adrenaline page itself calls out as exceptions, {book enum, row, 2800}. */
    private static final int[][] GAIN_EXCEPTIONS = {{Native950AbilityBook.MELEE_ENUM, 2, 120}, {6737, 15, 0}};
    /** Highest enum row this contract scans; the largest registered row of this cache is 258. */
    private static final int ROW_SCAN = 512;
    private static final String PINS = "/native950/adrenaline-950.properties";
    private static Object verified;

    private Native950AdrenalineMeter() { }

    /** The meter value after one basic attack, clamped to the published scale. */
    public static int afterBasicAttack(int adrenaline) {
        return Math.max(0, Math.min(MAX, adrenaline + BASIC_ATTACK_GAIN));
    }

    /**
     * Re-hashes every pinned definition and re-derives every fact the gain rests on. A cache that
     * moved the meter, changed the unit of a basic's gain, or went back to the pre-modernisation
     * combat model refuses the whole feature rather than applying a number the wiki page no longer
     * covers for it.
     */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("The adrenaline meter requires the paired 950 cache");
        if (verified == Cache.STORE) return;
        pins();
        meter();
        basicAttackRows();
        modernisation();
        gainUnit();
        verified = Cache.STORE;
    }

    /** The meter: 1430:57 transmits on the varp and names the special attack; 8125 reads it against 1000. */
    private static void meter() {
        IComponentDefinitions[] bar = IComponentDefinitions.getInterface(BAR);
        if (bar == null || SPECIAL_COMPONENT >= bar.length || bar[SPECIAL_COMPONENT] == null)
            throw new IllegalStateException("950 component " + BAR + ":" + SPECIAL_COMPONENT + " is absent");
        IComponentDefinitions special = bar[SPECIAL_COMPONENT];
        if (!contains(special.varpTransmitList, VARP))
            throw new IllegalStateException("950 component " + BAR + ":" + SPECIAL_COMPONENT
                    + " no longer transmits on the adrenaline varp " + VARP);
        if (special.ops == null || special.ops.length < 1 || !SPECIAL_OPTION.equals(special.ops[0]))
            throw new IllegalStateException("950 component " + BAR + ":" + SPECIAL_COMPONENT
                    + " no longer carries the option \"" + SPECIAL_OPTION + "\"");
        // r5 verification: the transmit hook is the repaint path. Without it the varp could change on
        // the wire for ever and the player would still see a flat bar, so it is a binding, not a note.
        if (!hookCalls(special.onVarpTransmitHook, METER_TRANSMIT))
            throw new IllegalStateException("950 component " + BAR + ":" + SPECIAL_COMPONENT
                    + " no longer repaints through script " + METER_TRANSMIT
                    + " when varp " + VARP + " changes");
        byte[] reader = Cache.STORE.getIndexes()[12].getFile(METER_SCRIPT, 0);
        byte[] loader = Cache.STORE.getIndexes()[12].getFile(METER_LOADER, 0);
        byte[] transmit = Cache.STORE.getIndexes()[12].getFile(METER_TRANSMIT, 0);
        if (reader == null || loader == null || transmit == null)
            throw new IllegalStateException("950 adrenaline meter scripts are absent");
        // The varp opcode's operand is varp << 8 | kind; the maximum is pushed as a plain literal.
        if (!word(reader, VARP << 8) || !word(reader, MAX))
            throw new IllegalStateException("950 script " + METER_SCRIPT + " no longer reads varp "
                    + VARP + " against " + MAX);
        if (!word(loader, METER_SCRIPT))
            throw new IllegalStateException("950 script " + METER_LOADER + " no longer wires " + METER_SCRIPT);
        if (!word(transmit, METER_SCRIPT))
            throw new IllegalStateException("950 script " + METER_TRANSMIT + " no longer calls " + METER_SCRIPT);
    }

    /** The three Basic Attack rows: present, named, single-target, and carrying no gain of their own. */
    private static void basicAttackRows() {
        for (int[] row : BASIC_ATTACK_ROWS) {
            int book = row[0], index = row[1], struct = row[2];
            if (RS3ClientScriptMap.getMap(Native950AbilityBook.enumOf(book)).getIntValue(index) != struct)
                throw new IllegalStateException("950 book " + book + " row " + index
                        + " is no longer the Basic Attack struct " + struct);
            GeneralRequirementMap p = GeneralRequirementMap.getMap(struct);
            if (!BASIC_ATTACK_NAME.equals(p.getStringValue(NAME_PARAM)))
                throw new IllegalStateException("950 struct " + struct + " is no longer named "
                        + BASIC_ATTACK_NAME);
            if (p.getValue(TARGETING_PARAM) == null || p.getIntValue(TARGETING_PARAM) != 1)
                throw new IllegalStateException("950 struct " + struct + " is no longer single-target");
            // The refusal three rounds made, restated as a gate: the row still publishes no economics,
            // so the 9% below is the wiki's number and never a cache read dressed up as one.
            if (p.getValue(BASIC_GAIN_PARAM) != null || p.getValue(COOLDOWN_PARAM) != null
                    || p.getValue(LEVEL_PARAM) != null)
                throw new IllegalStateException("950 struct " + struct
                        + " now carries its own gain, cooldown or level; re-source the basic attack from the cache");
        }
    }

    /** The 2 March 2026 Combat Style Modernisation fingerprint, so the wiki page fits this cache. */
    private static void modernisation() {
        for (int book : NO_THRESHOLD_ENUMS)
            if (kindCount(book, Native950AbilityBook.ENHANCED) == 0 || kindCount(book, 3) != 0)
                throw new IllegalStateException("950 enum " + book
                        + " is not the post-modernisation book: thresholds=" + kindCount(book, 3)
                        + " enhanced=" + kindCount(book, Native950AbilityBook.ENHANCED));
        for (int book : THRESHOLD_ENUMS)
            if (kindCount(book, 3) == 0)
                throw new IllegalStateException("950 enum " + book + " lost its Defence/Constitution thresholds");
    }

    /** 9% is 90 in this cache: every basic row says so, bar the two the wiki itself calls out. */
    private static void gainUnit() {
        int basics = 0, nineties = 0;
        for (int book : BOOK_ENUMS) {
            RS3ClientScriptMap rows = RS3ClientScriptMap.getMap(book);
            for (int row = 0; row < ROW_SCAN; row++) {
                Object value = rows.getValue(row);
                if (!(value instanceof Integer)) continue;
                GeneralRequirementMap p = GeneralRequirementMap.getMap(((Integer) value).intValue());
                if (!(p.getValue(KIND_PARAM) instanceof Integer)
                        || p.getIntValue(KIND_PARAM) != Native950AbilityBook.BASIC) continue;
                basics++;
                int gain = p.getValue(BASIC_GAIN_PARAM) instanceof Integer ? p.getIntValue(BASIC_GAIN_PARAM) : -1;
                if (gain == BASIC_ATTACK_GAIN) { nineties++; continue; }
                if (exception(book, row, gain)) continue;
                throw new IllegalStateException("950 basic row " + book + ":" + row + " carries gain " + gain
                        + ", so \"9%\" is no longer " + BASIC_ATTACK_GAIN + " units in this cache");
            }
        }
        if (basics != BASIC_ROWS || nineties != BASIC_ROWS_AT_NINE_PERCENT)
            throw new IllegalStateException("950 basic census changed: " + basics + " basics, "
                    + nineties + " at " + BASIC_ATTACK_GAIN);
    }

    private static boolean exception(int book, int row, int gain) {
        for (int[] allowed : GAIN_EXCEPTIONS)
            if (allowed[0] == book && allowed[1] == row && allowed[2] == gain) return true;
        return false;
    }

    private static int kindCount(int book, int kind) {
        RS3ClientScriptMap rows = RS3ClientScriptMap.getMap(book);
        int count = 0;
        for (int row = 0; row < ROW_SCAN; row++) {
            Object value = rows.getValue(row);
            if (!(value instanceof Integer)) continue;
            GeneralRequirementMap p = GeneralRequirementMap.getMap(((Integer) value).intValue());
            if (p.getValue(KIND_PARAM) instanceof Integer && p.getIntValue(KIND_PARAM) == kind) count++;
        }
        return count;
    }

    private static void pins() {
        Properties pins = new Properties();
        try (InputStream in = Native950AdrenalineMeter.class.getResourceAsStream(PINS)) {
            if (in == null) throw new IllegalStateException("Missing 950 adrenaline bindings " + PINS);
            pins.load(in);
        } catch (java.io.IOException failure) { throw new IllegalStateException(failure); }
        if (!"950".equals(pins.getProperty("revision")))
            throw new IllegalStateException("adrenaline bindings are not revision 950");
        int counted = 0;
        for (String key : pins.stringPropertyNames()) {
            if ("revision".equals(key)) continue;
            byte[] raw = file(key);
            if (raw == null || !pins.getProperty(key).equals(sha256(raw)))
                throw new IllegalStateException("Changed 950 adrenaline definition " + key);
            counted++;
        }
        int expected = METER_COMPONENTS.length + METER_SCRIPTS.length + BASIC_ATTACK_ROWS.length + BOOK_ENUMS.length;
        if (counted != expected)
            throw new IllegalStateException("The 950 adrenaline pins are incomplete: " + counted + " of " + expected);
    }

    private static byte[] file(String key) {
        String[] parts = key.split("\\.");
        if (parts.length == 3 && "iface".equals(parts[0]))
            return Cache.STORE.getIndexes()[3].getFile(Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
        if (parts.length == 2 && "script".equals(parts[0]))
            return Cache.STORE.getIndexes()[12].getFile(Integer.parseInt(parts[1]), 0);
        if (parts.length == 2 && "struct".equals(parts[0])) {
            int id = Integer.parseInt(parts[1]);
            return Cache.STORE.getIndexes()[22].getFile(id / 32, id & 31);
        }
        if (parts.length == 2 && "enum".equals(parts[0])) {
            int id = Integer.parseInt(parts[1]);
            return Cache.STORE.getIndexes()[17].getFile(id >>> 8, id & 0xff);
        }
        throw new IllegalStateException("Unexpected adrenaline binding key " + key);
    }

    /** True when the big-endian 32-bit word appears anywhere in a compiled script's bytes. */
    private static boolean word(byte[] data, int value) {
        for (int i = 0; i + 3 < data.length; i++) {
            int seen = ((data[i] & 255) << 24) | ((data[i + 1] & 255) << 16)
                    | ((data[i + 2] & 255) << 8) | (data[i + 3] & 255);
            if (seen == value) return true;
        }
        return false;
    }

    private static boolean contains(int[] values, int value) {
        if (values == null) return false;
        for (int v : values) if (v == value) return true;
        return false;
    }

    /** A component hook is {script, arguments...}; element 0 is the script the client runs. */
    private static boolean hookCalls(Object[] hook, int script) {
        return hook != null && hook.length > 0 && hook[0] instanceof Integer
                && ((Integer) hook[0]).intValue() == script;
    }

    private static String sha256(byte[] raw) {
        try {
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
}
