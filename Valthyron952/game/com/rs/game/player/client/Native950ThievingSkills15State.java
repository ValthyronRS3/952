package com.rs.game.player.client;

import com.rs.game.player.Player;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * SKILLS15 thieving: the skill's new saved state, feature tag 390 (the thieving agent's reserved range 390-394).
 *
 * <p>Layout v1: byte version (1), int flags, then the lock-out block: 8 Prifddinas clan rows (byte strikes, long
 * real-time unlock millis, long strike-decay millis), 4 Rogues' Castle floors (int remaining logged-in ticks), 2 Arc
 * islands (byte catches, long real-time unlock millis, long last-catch millis), then the Thieves' Guild hanky block (int points held, int points
 * redeemed this week, int the week index (Wednesday 00:00 UTC weeks) they were redeemed in). Unknown future versions are kept byte-exact and read as empty (nothing is granted from them).
 */
final class Native950ThievingSkills15State {
    static final int TAG = 390, VERSION = 1;
    /** Flag bits. */
    static final int PP_TALKED = 1; // GUILD_TALKED = 2 lives in Native950ThievingSkills15Guild

    static final class State {
        int flags;
        final int[] clanStrikes = new int[8];
        final long[] clanUnlock = new long[8], clanDecay = new long[8];
        final int[] floorTicks = new int[4];
        final int[] islandCatches = new int[2];
        final long[] islandUnlock = new long[2], islandDecay = new long[2];
        int hanky, redeemed, redeemedWeek = -1;
        boolean foreign;
    }

    private Native950ThievingSkills15State() { }

    static State read(Player p) {
        byte[] raw = Native950FeatureState.stored(p).get(TAG);
        State s = new State();
        if (raw == null) return s;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw))) {
            if (in.readUnsignedByte() != VERSION) { s.foreign = true; return s; }
            s.flags = in.readInt();
            for (int i = 0; i < 8; i++) { s.clanStrikes[i] = in.readUnsignedByte(); s.clanUnlock[i] = in.readLong(); s.clanDecay[i] = in.readLong(); }
            for (int i = 0; i < 4; i++) s.floorTicks[i] = in.readInt();
            for (int i = 0; i < 2; i++) { s.islandCatches[i] = in.readUnsignedByte(); s.islandUnlock[i] = in.readLong(); s.islandDecay[i] = in.readLong(); }
            s.hanky = in.readInt(); s.redeemed = in.readInt(); s.redeemedWeek = in.readInt();
            if (in.available() != 0) { State bad = new State(); bad.foreign = true; return bad; }
        } catch (IOException | RuntimeException malformed) { State bad = new State(); bad.foreign = true; return bad; }
        return s;
    }

    static void write(Player p, State s) {
        if (s.foreign) return; // never overwrite a field this build cannot read
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(); DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(VERSION); out.writeInt(s.flags);
            for (int i = 0; i < 8; i++) { out.writeByte(Math.max(0, Math.min(255, s.clanStrikes[i]))); out.writeLong(s.clanUnlock[i]); out.writeLong(s.clanDecay[i]); }
            for (int i = 0; i < 4; i++) out.writeInt(Math.max(0, s.floorTicks[i]));
            for (int i = 0; i < 2; i++) { out.writeByte(Math.max(0, Math.min(255, s.islandCatches[i]))); out.writeLong(s.islandUnlock[i]); out.writeLong(s.islandDecay[i]); }
            out.writeInt(Math.max(0, s.hanky)); out.writeInt(Math.max(0, s.redeemed)); out.writeInt(s.redeemedWeek);
            Native950FeatureState.put(p, TAG, bytes.toByteArray());
        } catch (IOException impossible) { throw new IllegalStateException(impossible); }
    }

    static int flags(Player p) { return read(p).flags; }
    static void setFlag(Player p, int flag) { State s = read(p); if ((s.flags & flag) != 0) return; s.flags |= flag; write(p, s); }
}
