package com.rs.game.player.client;

import com.rs.game.player.Player;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

/**
 * Per-quest sub-state that does not fit a quest row's 31 flag bits (counters, which of N parts are
 * done, a random selection), kept in ONE feature tag for every quest so the 64-field feature envelope
 * is never exhausted by quests.
 *
 * <p><b>Tag.</b> {@link #TAG} = 34: the tags in use by constant scan of the whole tree (and the live
 * Valthyron952 tree, read-only) are 1-22 and 24-33; 23 is an unexplained gap that an older build may have
 * written (unknown tags survive load/save, so reusing a gap could misread legacy bytes), so the next free
 * tag after the allocated block is taken.
 *
 * <p><b>Layout</b> (version 1): u8 version, u16 row count, rows strictly ascending by key
 * {@code {u16 quest key, u8 length 1..MAX_VALUE_BYTES, bytes}}. A row with no bytes is removed. The whole
 * field is bounded by {@link Native950FeatureState#MAX_FIELD_BYTES}.
 *
 * <p><b>Order of writes.</b> {@link #prepare} builds the new envelope and throws when it would not fit;
 * call it BEFORE any other mutation (items, stage), then {@link #commit} inside the same transaction
 * (typically the {@code commit} callback of a {@link Native950QuestExchange}), exactly as
 * {@code Native950DeathLedger} prepares its field. {@link #commit} never installs a stale envelope: when any
 * feature write happened between the two calls (another stream's tag, another quest's row), it re-applies only
 * this quest's row onto the envelope the player holds now, so no other write is reverted.
 *
 * <p><b>Other versions.</b> A tag-34 field whose version byte is not {@link #VERSION} (written by a later build)
 * is kept on load and saved back byte for byte, exactly like an unknown feature tag; this build never reads or
 * rewrites it ({@link #get} answers null, {@link #prepare} refuses, {@link #set} returns false). Only a
 * structurally corrupt version-1 field is dropped at load.
 */
public final class Native950QuestAux {
    public static final int TAG = 34, VERSION = 1, MAX_VALUE_BYTES = 64;
    private Native950QuestAux() { }

    /** This quest's bytes, or null when none are stored. The copy may be modified freely. */
    public static byte[] get(Player player, int key) {
        if (player == null) return null;
        byte[] raw = Native950FeatureState.stored(player).get(TAG);
        if (raw == null || !readable(raw)) return null;
        byte[] value = decode(raw).get(key);
        return value == null ? null : value.clone();
    }

    /** A prepared write: the envelope it was built from, this quest's row, and the envelope to install. */
    public static final class Prepared {
        final Native950FeatureState base, next; final int key; final byte[] value;
        private Prepared(Native950FeatureState base, Native950FeatureState next, int key, byte[] value) { this.base = base; this.next = next; this.key = key; this.value = value; }
        /** The envelope {@link #commit} installs when nothing else was written in between. */
        public Native950FeatureState envelope() { return next; }
    }

    /**
     * This quest's bytes replaced (null or empty removes them) in the player's feature envelope, checked against
     * every bound now; nothing is recorded until {@link #commit}.
     *
     * @throws IllegalArgumentException for a bad key, more than {@link #MAX_VALUE_BYTES} bytes, an envelope that
     *                                  would exceed its field or total bounds, or a stored field of another version
     */
    public static Prepared prepare(Player player, int key, byte[] value) {
        if (player == null) throw new IllegalArgumentException("Player required");
        if (key < 0 || key > Native950QuestProgress.MAX_KEY) throw new IllegalArgumentException("Invalid quest key " + key);
        if (value != null && value.length > MAX_VALUE_BYTES) throw new IllegalArgumentException("Quest sub-state over " + MAX_VALUE_BYTES + " bytes");
        byte[] row = value == null || value.length == 0 ? null : value.clone();
        Native950FeatureState current = Native950FeatureState.stored(player);
        return new Prepared(current, apply(current, key, row), key, row);
    }

    /** {@code state} with this quest's row replaced; throws when the stored field is another version or the result is too large. */
    private static Native950FeatureState apply(Native950FeatureState state, int key, byte[] row) {
        byte[] raw = state.get(TAG);
        if (raw != null && !readable(raw)) throw new IllegalArgumentException("Quest sub-state kept from another build (version " + (raw.length == 0 ? -1 : raw[0] & 255) + ")");
        TreeMap<Integer, byte[]> rows = raw == null ? new TreeMap<Integer, byte[]>() : decode(raw);
        if (row == null) rows.remove(key); else rows.put(key, row.clone());
        return state.with(TAG, rows.isEmpty() ? null : encode(rows));
    }

    /**
     * Records a prepared write; never throws. When the player's envelope is still the one {@link #prepare} read, the
     * prepared envelope is installed; otherwise only this quest's row is re-applied onto the current envelope, so a
     * feature write made in between (another stream's tag, another quest's row) is never reverted.
     *
     * @return false (nothing recorded, logged) only when that re-application no longer fits the envelope's bounds
     */
    public static boolean commit(Player player, Prepared prepared) {
        if (player == null || prepared == null) return false;
        Native950FeatureState current = Native950FeatureState.stored(player);
        if (current == prepared.base) { prepared.next.commit(player); return true; }
        try { apply(current, prepared.key, prepared.value).commit(player); return true; }
        catch (IllegalArgumentException full) {
            System.err.println("[Valthyron952] quest sub-state for quest " + prepared.key + " not recorded: " + full.getMessage());
            return false;
        }
    }

    /** prepare + commit; false (nothing changed) when the envelope is full, the value too long, or the field another version. */
    public static boolean set(Player player, int key, byte[] value) {
        Prepared prepared;
        try { prepared = prepare(player, key, value); } catch (IllegalArgumentException full) { return false; }
        return commit(player, prepared);
    }

    /** Removes this quest's bytes (the development reset). */
    public static void clear(Player player, int key) { set(player, key, null); }

    /**
     * Load-time check used by {@link Native950FeatureState}'s decoder: a structurally corrupt version-1 field is
     * dropped (never fatal); a field of another version is kept opaque and saved back unchanged, like an unknown tag.
     */
    public static boolean validSaved(byte[] data) {
        if (data != null && data.length > 0 && (data[0] & 255) != VERSION) return data.length <= Native950FeatureState.MAX_FIELD_BYTES;
        try { decodeStrict(data); return true; } catch (IOException bad) { return false; }
    }

    /** True for a version-1 field (the only layout this build reads or rewrites). */
    static boolean readable(byte[] raw) { return raw != null && raw.length > 0 && (raw[0] & 255) == VERSION; }

    static byte[] encode(Map<Integer, byte[]> rows) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(VERSION);
            out.writeShort(rows.size());
            for (Map.Entry<Integer, byte[]> row : rows.entrySet()) {
                out.writeShort(row.getKey());
                out.writeByte(row.getValue().length);
                out.write(row.getValue());
            }
            out.flush();
            return bytes.toByteArray();
        } catch (IOException impossible) { throw new AssertionError(impossible); }
    }

    /** Lenient decode for a field already validated at load: an unreadable field reads as empty. */
    static TreeMap<Integer, byte[]> decode(byte[] raw) {
        try { return decodeStrict(raw); } catch (IOException bad) { return new TreeMap<Integer, byte[]>(); }
    }

    static TreeMap<Integer, byte[]> decodeStrict(byte[] raw) throws IOException {
        if (raw == null) throw new IOException("Missing quest sub-state");
        if (raw.length > Native950FeatureState.MAX_FIELD_BYTES) throw new IOException("Quest sub-state field too large");
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw));
        if (in.readUnsignedByte() != VERSION) throw new IOException("Unknown quest sub-state version");
        int count = in.readUnsignedShort();
        TreeMap<Integer, byte[]> rows = new TreeMap<Integer, byte[]>();
        int previous = -1;
        for (int i = 0; i < count; i++) {
            int key = in.readUnsignedShort(), length = in.readUnsignedByte();
            if (key <= previous || key > Native950QuestProgress.MAX_KEY || length < 1 || length > MAX_VALUE_BYTES)
                throw new IOException("Invalid quest sub-state row " + key);
            byte[] value = new byte[length];
            in.readFully(value);
            rows.put(key, value);
            previous = key;
        }
        if (in.available() != 0) throw new IOException("Trailing quest sub-state bytes");
        return rows;
    }

    /** Debug text for the development command. */
    static String describe(Player player, int key) {
        byte[] raw = player == null ? null : Native950FeatureState.stored(player).get(TAG);
        if (raw != null && !readable(raw)) return "sub-state kept from another build";
        byte[] value = get(player, key);
        return value == null ? "no sub-state" : value.length + " sub-state byte(s) " + Arrays.toString(value);
    }
}
