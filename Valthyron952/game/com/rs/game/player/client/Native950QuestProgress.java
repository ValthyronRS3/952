package com.rs.game.player.client;

import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Per-character native quest state: one row per started quest, keyed by the public quest key the
 * 950 cache's own quest enum (2252) assigns - the same key {@link Native950QuestCatalog} indexes by
 * and the same number quest param 1345 repeats inside each definition. Cook's Assistant is key 1.
 *
 * <p>Each row carries two numbers:</p>
 * <ul>
 *   <li><b>stage</b> - the value of the quest's own varp/varbit, exactly as the cache definition
 *       describes it. A definition's op3/op4 row names the value that means "started" and the value
 *       that means "completed" ({@code varp 2492 {started=1, completed=2}} for Cook's Assistant), and
 *       the client treats anything at or above the completed value as finished. The stage is
 *       therefore a cache-defined number, never an invented internal step id. The old 910
 *       {@code QuestManager} stage numbers are a different, unrelated scale and are never copied here.</li>
 *   <li><b>flags</b> - a small server-side bitfield for sub-state the cache does <em>not</em> publish
 *       a varbit for. For Cook's Assistant that is which of the three ingredients the cook has already
 *       been handed; a scan of all 61,889 varbit definitions in index 2 archive 69 found <b>no</b>
 *       varbit whose base varp is 2492, so retail's partial-handover state has no binding on this
 *       cache and is held here instead (see reports/cooks-assistant.md).</li>
 * </ul>
 *
 * <p>Quest state is not skill progress, but it shares the character's save. It is appended to the
 * consolidated version-5 block of {@link Native950SkillProgress} as a length-prefixed trailing
 * section rather than given a new save section, because {@code Native950SaveStore} has no
 * per-section fallback: a brand-new section that failed to decode would fail the entire profile.
 * Inside version 5 the field-granular policy applies - a bad row is dropped on its own and every
 * other row, and every other skill's block, survives.</p>
 */
public final class Native950QuestProgress {
    private Native950QuestProgress() { }

    /**
     * Rows per character. QUESTS100 foundation: 512 is above the 363 catalogue keys (highest key 371), so a registered
     * key can never reach the cap. A save that needs more than {@link #NARROW_QUESTS} rows or a flag
     * word above {@link #NARROW_FLAGS} is written in skill-progress layout 7 (u16 count, s32 flags);
     * every other save keeps the historical narrow layout byte for byte.
     */
    public static final int MAX_QUESTS = 512;
    /** The historical narrow quest block: u8 row count up to 64, u8 flags. */
    public static final int NARROW_QUESTS = 64, NARROW_FLAGS = 255;
    /** The largest public quest key the cache's quest enum uses; {@link Native950QuestCatalog} rejects more. */
    public static final int MAX_KEY = 65534;
    /**
     * Upper bound on a saved stage. The largest "completed" value in the whole 950 catalogue is
     * 524,288 (one varbit row); this ceiling is the next power of two above it, so every quest the
     * cache describes fits and a corrupt word still cannot be mistaken for a real stage.
     */
    public static final int MAX_STAGE = 1048576;
    /**
     * Server-side sub-state is 31 non-negative bits per quest (a negative word is corruption). Bit 30
     * is reserved by {@link Native950QuestRewards#DELIVERED} for quests built on {@link Native950QuestBase}.
     */
    public static final int MAX_FLAGS = Integer.MAX_VALUE;
    /** Ints per saved row: key, stage, flags. */
    public static final int ROW = 3;

    private static final String STATE_KEY = "native950.quests.progress";

    /** Flat rows of {key, stage, flags}, strictly ascending by key. Never null. */
    private static int[] state(Player player) {
        if (player == null) throw new IllegalArgumentException("Player required");
        Object prior = player.getTemporaryAttributtes().get(STATE_KEY);
        if (prior instanceof int[] && ((int[]) prior).length % ROW == 0) return (int[]) prior;
        int[] created = new int[0];
        Object raced = player.getTemporaryAttributtes().putIfAbsent(STATE_KEY, created);
        return raced instanceof int[] && ((int[]) raced).length % ROW == 0 ? (int[]) raced : created;
    }

    private static void store(Player player, int[] rows) {
        player.getTemporaryAttributtes().put(STATE_KEY, rows);
    }

    private static int indexOf(int[] rows, int key) {
        for (int i = 0; i < rows.length; i += ROW) if (rows[i] == key) return i;
        return -1;
    }

    /** The quest's cache-defined stage value, or 0 when the character has never started it. */
    public static int stage(Player player, int key) {
        if (player == null || key < 0 || key > MAX_KEY) return 0;
        int[] rows = state(player);
        int at = indexOf(rows, key);
        return at < 0 ? 0 : rows[at + 1];
    }

    /** The quest's server-side sub-state bits, or 0 when the character has never started it. */
    public static int flags(Player player, int key) {
        if (player == null || key < 0 || key > MAX_KEY) return 0;
        int[] rows = state(player);
        int at = indexOf(rows, key);
        return at < 0 ? 0 : rows[at + 2];
    }

    /**
     * Writes both numbers for one quest. A row whose stage and flags are both zero is removed, so an
     * untouched or reset character saves nothing at all. Refuses out-of-range input rather than
     * clamping it, because every caller is server code with a cache-derived value.
     */
    public static void set(Player player, int key, int stage, int flags) {
        if (player == null) throw new IllegalArgumentException("Player required");
        if (key < 0 || key > MAX_KEY) throw new IllegalArgumentException("Invalid quest key " + key);
        if (stage < 0 || stage > MAX_STAGE) throw new IllegalArgumentException("Invalid quest stage " + stage);
        if (flags < 0 || flags > MAX_FLAGS) throw new IllegalArgumentException("Invalid quest flags " + flags);
        int[] rows = state(player);
        int at = indexOf(rows, key);
        if (stage == 0 && flags == 0) {
            if (at < 0) return;
            int[] shorter = new int[rows.length - ROW];
            System.arraycopy(rows, 0, shorter, 0, at);
            System.arraycopy(rows, at + ROW, shorter, at, rows.length - at - ROW);
            store(player, shorter);
            return;
        }
        if (at >= 0) { rows[at + 1] = stage; rows[at + 2] = flags; return; }
        if (rows.length / ROW >= MAX_QUESTS) throw new IllegalStateException("Too many started quests");
        int insert = rows.length;
        for (int i = 0; i < rows.length; i += ROW) if (rows[i] > key) { insert = i; break; }
        int[] longer = new int[rows.length + ROW];
        System.arraycopy(rows, 0, longer, 0, insert);
        longer[insert] = key; longer[insert + 1] = stage; longer[insert + 2] = flags;
        System.arraycopy(rows, insert, longer, insert + ROW, rows.length - insert);
        store(player, longer);
    }

    /** Removes every trace of one quest; used by the development reset route. */
    public static void clear(Player player, int key) { set(player, key, 0, 0); }

    /** Save snapshot; always bounded and strictly ascending. */
    public static int[] snapshot(Player player) { return validateSnapshot(state(player)); }

    public static void restore(Player player, int[] rows) {
        if (player == null) return;
        store(player, validateSnapshot(rows));
    }

    /**
     * True when these rows cannot be written in the historical narrow block (more than
     * {@link #NARROW_QUESTS} rows or a flag word above {@link #NARROW_FLAGS}); the save then uses
     * skill-progress layout 7. Only such a save changes format.
     */
    public static boolean needsWideRows(int[] rows) {
        if (rows == null) return false;
        if (rows.length / ROW > NARROW_QUESTS) return true;
        for (int i = 2; i < rows.length; i += ROW) if (rows[i] > NARROW_FLAGS) return true;
        return false;
    }

    /**
     * Death seam (FRAMEWORK P14): {@code Entity.reset(true)} empties the temporary attributes the rows
     * live in; {@code Native950PotionEffects.snapshotAcrossReset} carries them across the reset exactly
     * as it carries the feature envelope, so a legacy death path can never checkpoint zero quest rows.
     */
    public static Object snapshotAcrossReset(Player player) {
        return player == null ? null : player.getTemporaryAttributtes().get(STATE_KEY);
    }

    public static void restoreAfterReset(Player player, Object kept) {
        if (player != null && kept instanceof int[] && ((int[]) kept).length % ROW == 0) player.getTemporaryAttributtes().put(STATE_KEY, kept);
    }

    /**
     * Bounded validation for the saved block. Structurally impossible input (a null array or a length
     * that is not a whole number of rows) becomes an empty progress; an individual row that is out of
     * range or out of order is <b>dropped on its own</b> and every other row survives. More valid rows
     * than {@link #MAX_QUESTS} are CLAMPED to the first {@code MAX_QUESTS} (QUESTS100 foundation: this
     * used to wipe every row). Nothing here ever throws, because a throw out of the save decoder fails
     * the whole character.
     */
    public static int[] validateSnapshot(int[] rows) {
        if (rows == null || rows.length % ROW != 0) return new int[0];
        List<int[]> kept = new ArrayList<>();
        int previousKey = -1;
        for (int i = 0; i < rows.length && kept.size() < MAX_QUESTS; i += ROW) {
            int key = rows[i], stage = rows[i + 1], flags = rows[i + 2];
            if (key <= previousKey || key > MAX_KEY) continue;
            if (stage < 0 || stage > MAX_STAGE || flags < 0 || flags > MAX_FLAGS) continue;
            if (stage == 0 && flags == 0) continue;
            previousKey = key;
            kept.add(new int[] {key, stage, flags});
        }
        int[] out = new int[kept.size() * ROW];
        for (int i = 0; i < kept.size(); i++) {
            out[i * ROW] = kept.get(i)[0];
            out[i * ROW + 1] = kept.get(i)[1];
            out[i * ROW + 2] = kept.get(i)[2];
        }
        return out;
    }
}
