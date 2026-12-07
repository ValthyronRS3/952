package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * War's Retreat per-player feature state (FeatureState tag 392).
 *
 * <p>Layout v1: version, campfireTier (0..7), westIndex, eastIndex, marksHourStartMs, marksHourEarned, flags.
 */
public final class Native950WarsRetreatState {
    public static final int TAG = 392, VERSION = 1;
    /** Campfire tiers: 0 regular .. 7 eternal magic. */
    public static final int CAMPFIRE_MAX = 7;
    /** Portal transform indices; 0 = unset/unattuned sentinel until first attune. */
    public static final int PORTAL_UNSET = 0;
    /** Flags reserved for future shop unlocks that are not pure kill-threshold auto-unlocks. */
    public static final int FLAG_NONE = 0;

    public int campfireTier;
    public int westIndex = PORTAL_UNSET;
    public int eastIndex = PORTAL_UNSET;
    public long marksHourStartMs;
    public int marksHourEarned;
    public int flags;

    private Native950WarsRetreatState() {}

    public static boolean validSaved(byte[] data) {
        if (data == null) return true;
        try {
            decode(data);
            return true;
        } catch (IllegalArgumentException bad) {
            return false;
        }
    }

    public static Native950WarsRetreatState of(Player p) {
        byte[] raw = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        if (raw == null) return new Native950WarsRetreatState();
        try {
            return decode(raw);
        } catch (IllegalArgumentException bad) {
            return new Native950WarsRetreatState();
        }
    }

    public static Native950WarsRetreatState decode(byte[] data) {
        if (data == null || data.length == 0) return new Native950WarsRetreatState();
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            int version = in.readUnsignedByte();
            if (version != VERSION) throw new IllegalArgumentException("Unsupported Wars Retreat state version " + version);
            Native950WarsRetreatState s = new Native950WarsRetreatState();
            s.campfireTier = in.readUnsignedByte();
            s.westIndex = in.readUnsignedByte();
            s.eastIndex = in.readUnsignedByte();
            s.marksHourStartMs = in.readLong();
            s.marksHourEarned = in.readInt();
            s.flags = in.readInt();
            if (in.available() != 0) throw new IllegalArgumentException("Trailing Wars Retreat state");
            if (s.campfireTier < 0 || s.campfireTier > CAMPFIRE_MAX) throw new IllegalArgumentException("campfireTier");
            if (s.westIndex < 0 || s.westIndex > 255 || s.eastIndex < 0 || s.eastIndex > 255)
                throw new IllegalArgumentException("portal index");
            if (s.marksHourEarned < 0 || s.marksHourStartMs < 0) throw new IllegalArgumentException("marks hour");
            return s;
        } catch (IOException failure) {
            throw new IllegalArgumentException("Invalid Wars Retreat state", failure);
        }
    }

    public byte[] encode() {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(24);
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(VERSION);
            out.writeByte(Math.max(0, Math.min(CAMPFIRE_MAX, campfireTier)));
            out.writeByte(Math.max(0, Math.min(255, westIndex)));
            out.writeByte(Math.max(0, Math.min(255, eastIndex)));
            out.writeLong(Math.max(0L, marksHourStartMs));
            out.writeInt(Math.max(0, marksHourEarned));
            out.writeInt(flags);
            return bytes.toByteArray();
        } catch (IOException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    public void commit(Player p) {
        if (p == null) return;
        Native950FeatureState.put(p, TAG, encode());
    }
}
