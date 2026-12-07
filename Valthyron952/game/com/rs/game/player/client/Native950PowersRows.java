package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.player.Player;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/**
 * The two facts about the Powers book that five rounds of action-bar work argued about without
 * ever settling, both now derived from the 950 cache by {@code tools/powers_row_slots.py}
 * (output: {@code reports/r5-abardrag-round2-powers-slot-derivation.txt}).
 *
 * <h2>1. The dynamic slot of an ability row IS the ability's enum row</h2>
 *
 * <p>A Powers ability row is a <b>dynamic</b> child of its page's grid (1449:1, 1450:3, 1456:1,
 * 1459:1, 1880:1 - script 8435), so it authors no event mask of its own and the client keys the
 * mask the server sends by <em>(component hash, dynamic slot)</em> (accessor 0x1401a1070: outer key
 * {@code ([inst+0x18] << 16) | [inst+0x1a]}, inner key {@code [inst+0x1c]}). Until this round
 * nothing proved that the slot the server arms - the ability's row in the book enum - is the slot
 * the client files the row under. If it were not, no mask value could ever have worked and neither
 * a click nor a drag could reach the server. The cache answers it outright:
 *
 * <ul>
 * <li><b>Script {@value #PAGE_LOADER}</b>, the page loader every Powers page reaches through its
 *     authored {@code onLoad [8422, <page>:7, <page>:8, <page>:11, <n>]}, ends with
 *     {@code for (i = 0; i < }{@value #ROWS}{@code ; i++) cc_create(<grid>, <type>, i)} over the
 *     page's four stacked grids. The children are a dense, pre-created <b>0..{@value #LAST_ROW}</b>
 *     and there are no others.</li>
 * <li><b>Script {@value #LIST_FILLER}</b>, the list filler (8423 -&gt; 564 -&gt; 8426), walks the
 *     same counter and, for each {@code i}, does {@code cc_find(<grid>, i)} and then
 *     {@code enum(0, 73, <book enum>, i)}: the ability drawn in child {@code i} is the one at
 *     <b>enum key {@code i}</b>. Rows whose enum value is -1, or which the player has not unlocked,
 *     leave the child hidden - and the counter still advances, so the mapping never shifts.</li>
 * </ul>
 *
 * <p>So {@code IF_SETEVENTS(<grid>, row, row, mask)} reaches exactly the component the player sees,
 * and {@code IF_SETEVENTS(<grid>, 0, }{@value #LAST_ROW}{@code , 0)} clears exactly the children
 * that exist. Both scripts are SHA-256 pinned here, so a cache that changed the indexing refuses the
 * feature instead of arming the wrong slot.
 *
 * <h2>2. An ordinary attack is a basic ability in this revision, and generates 9% adrenaline</h2>
 *
 * <p>Refused four times as "no cache row states a gain for the Basic Attack", which is true of the
 * struct and beside the point. This cache is <b>post Combat Style Modernisation</b>, and the cache
 * says so itself: Hurricane's cost is 250 (25%) and Overpower's 600 (60%) - the modernisation's own
 * numbers, down from the threshold/ultimate costs - and every basic row carries 2800 = 90, the
 * modernisation's "basic abilities now generate 9% adrenaline by default (increased from 8%)". In
 * that game the auto-attack no longer exists: it was "fully replaced" by the <b>Basic Attack</b>,
 * which this cache carries as enum {@value #MELEE_ENUM} row {@value #BASIC_ATTACK_ROW} (struct
 * {@value #BASIC_ATTACK_STRUCT}), and which the wiki describes as "a subcategory of basic
 * abilities... Like all other basic abilities, they generate 9% adrenaline per cast"
 * (runescape.wiki/w/Basic_attacks; runescape.wiki/w/Combat_Style_Modernisation).
 *
 * <p>The row itself authors no 2798 and no 2800 - the client reads no cost and no gain from it,
 * because the basic attack is not cast from the book - so the number comes from the wiki and is the
 * same 90 the cache authors on every other basic row. {@link #BASIC_ATTACK_GAIN} is that value, and
 * {@link #creditBasicAttack(Player)} pays it once per main-hand swing that is not an ability.
 *
 * <p><b>Stated approximations.</b> Only the main-hand swing is paid: the modernised basic attack is
 * one ability on one global cooldown ("individual weapon speeds are no longer functionally
 * relevant"), while this engine still models per-weapon speeds and a separate off-hand swing, so
 * paying the off-hand too would pay twice for one retail cast. No attack-rate scaling and no
 * off-hand reduction are applied, because those belonged to the auto-attack this revision replaced
 * and the wiki no longer publishes their values.
 */
public final class Native950PowersRows {
    private static final String PINS = "/native950/abardrag-950.properties";
    // Script8423 opcode073d is inclusive (i <= 265). Cache2721 adds Sanguine offering at row265.
    /** The number of dynamic children script {@value #PAGE_LOADER} pre-creates on every Powers grid. */
    public static final int ROWS = 266;
    /** The last dynamic slot that exists, so the clear range is {@code 0..}{@value #LAST_ROW}. */
    public static final int LAST_ROW = ROWS - 1;
    /** The Powers page loader (cc_create) and the list filler (cc_find + enum), both pinned. */
    public static final int PAGE_LOADER = 8423, LIST_FILLER = 8426;
    /** The melee book enum and the Basic Attack row this cache carries in it. */
    public static final int MELEE_ENUM = 10147, BASIC_ATTACK_ROW = 100, BASIC_ATTACK_STRUCT = 49531;
    /** The cache's name for that row; the cache stores a literal {@code <nbsp>} inside it. */
    public static final String BASIC_ATTACK_NAME = "Basic<nbsp>Attack";
    /** 9% on the 0..{@link Native950AbilityBook#MAX} scale every other basic row uses. */
    public static final int BASIC_ATTACK_GAIN = 90;
    /** The modernisation markers this cache carries: struct, param, value. */
    static final int[][] MODERN = {{14685, 2798, 250}, {14686, 2798, 600}, {14700, 2800, 90}};
    private static Object verified;

    private Native950PowersRows() { }

    /**
     * Pays the Basic Attack's 9% for one main-hand swing that was not an ability. Silent when the
     * bar is already full, so a capped player does not get a varp per swing.
     */
    public static void creditBasicAttack(Player player) {
        if (player == null || !player.isNative950() || player.hasFinished() || player.isDead()) return;
        if (player.getRealChannel() == null || !player.getRealChannel().isActive()) return;
        // Never create an owner from a swing: an unattached player simply does not generate.
        if (!Native950Abilities.attached(player)) return;
        int now = Native950Abilities.adrenaline(player);
        if (now >= Native950AbilityBook.MAX) return;
        Native950Abilities.setAdrenaline(player, Math.min(Native950AbilityBook.MAX, now + BASIC_ATTACK_GAIN));
    }

    /**
     * Re-derives every cache fact this class states and re-hashes every definition it depends on.
     * A cache that moved the Powers row indexing, renamed the Basic Attack row, authored a gain on
     * it, or lost the modernisation costs refuses the action bar instead of arming the wrong slot
     * or paying an unauthored number.
     */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("The Powers rows require the paired 950 cache");
        if (verified == Cache.STORE) return;
        Properties pins = new Properties();
        try (InputStream in = Native950PowersRows.class.getResourceAsStream(PINS)) {
            if (in == null) throw new IllegalStateException("Missing 950 abardrag bindings " + PINS);
            pins.load(in);
        } catch (java.io.IOException failure) { throw new IllegalStateException(failure); }
        if (!"950".equals(pins.getProperty("revision")))
            throw new IllegalStateException("abardrag bindings are not revision 950");
        int counted = 0;
        for (String key : pins.stringPropertyNames()) {
            if ("revision".equals(key)) continue;
            byte[] raw = file(key);
            if (raw == null || !pins.getProperty(key).equals(sha256(raw)))
                throw new IllegalStateException("Changed 950 abardrag definition " + key);
            counted++;
        }
        // Both scripts and every struct the derivation names must be present, or the derivation is
        // not the one that was checked.
        if (counted != 2 + 1 + 1 + MODERN.length)
            throw new IllegalStateException("The 950 abardrag pins are incomplete: " + counted);
        if (RS3ClientScriptMap.getMap(MELEE_ENUM).getIntValue(BASIC_ATTACK_ROW) != BASIC_ATTACK_STRUCT)
            throw new IllegalStateException("950 enum " + MELEE_ENUM + " row " + BASIC_ATTACK_ROW
                    + " is no longer the Basic Attack struct " + BASIC_ATTACK_STRUCT);
        GeneralRequirementMap basic = GeneralRequirementMap.getMap(BASIC_ATTACK_STRUCT);
        if (basic.getIntValue(2793) != BASIC_ATTACK_ROW || !BASIC_ATTACK_NAME.equals(basic.getStringValue(2794)))
            throw new IllegalStateException("950 struct " + BASIC_ATTACK_STRUCT + " is no longer row "
                    + BASIC_ATTACK_ROW + " \"" + BASIC_ATTACK_NAME + "\"");
        if (param(basic, 2800) != 0)
            throw new IllegalStateException("950 struct " + BASIC_ATTACK_STRUCT + " now authors its own"
                    + " adrenaline gain " + param(basic, 2800) + "; use the cache value, not the wiki's 9%");
        for (int[] marker : MODERN)
            if (param(GeneralRequirementMap.getMap(marker[0]), marker[1]) != marker[2])
                throw new IllegalStateException("950 struct " + marker[0] + " param " + marker[1]
                        + " is no longer " + marker[2] + ": this cache is not the modernised one the"
                        + " Basic Attack's 9% was read for");
        verified = Cache.STORE;
    }

    private static int param(GeneralRequirementMap map, int key) {
        Object value = map == null ? null : map.getValue(key);
        return value instanceof Integer ? (Integer) value : 0;
    }

    private static byte[] file(String key) {
        String[] parts = key.split("\\.");
        if (parts.length != 2) throw new IllegalStateException("Unexpected abardrag binding key " + key);
        int id = Integer.parseInt(parts[1]);
        if ("script".equals(parts[0])) return Cache.STORE.getIndexes()[12].getFile(id, 0);
        if ("enum".equals(parts[0])) return Cache.STORE.getIndexes()[17].getFile(id >> 8, id & 255);
        if ("struct".equals(parts[0])) return Cache.STORE.getIndexes()[22].getFile(id >> 5, id & 31);
        throw new IllegalStateException("Unexpected abardrag binding key " + key);
    }

    private static String sha256(byte[] raw) {
        try {
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
}
