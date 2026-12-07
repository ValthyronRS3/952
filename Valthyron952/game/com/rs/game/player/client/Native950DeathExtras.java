package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.io.*;

/**
 * Stream death2 (#7 round 2): the small, bounded death state that is NOT an escrow row.
 *
 * <p>Feature tag <b>20</b> (the next free tag after 19; state it in the merge notes). Four fields:
 * <ul>
 * <li><b>tier</b> - the gravestone the character has bought, as the cache's own tier key
 *     (enum 1099 / 1101 / 1098; 0 = the default Memorial plaque). See {@link Native950GravestoneTiers}.</li>
 * <li><b>Death's deal</b> - one armed single-use charge. Wiki "Death's deal": "When bought, the next time
 *     the player dies, the cost to reclaim items from death, or the degradation of degradable armour and
 *     weapons will be reduced by 50%."</li>
 * <li><b>powder of item protection</b> - the deadline of the scattered 30-minute buff. Wiki "Powder of item
 *     protection": "protects one extra item when using the Protect Item prayer for 30 minutes when
 *     scattered"; "The buff is not lost on death", so the deadline is absolute wall-clock time and survives
 *     the character checkpoint.</li>
 * <li><b>fury shark</b> - the deadline of the one-minute protect-item buff. Wiki "Fury shark": "consuming a
 *     fury shark gives a one minute passive effect ... where one worn item or item in a player's inventory
 *     will be protected in the event they die."</li>
 * </ul>
 *
 * <p>Everything is validated on decode; an unreadable field is reported and treated as absent rather than
 * being allowed to change what a death keeps.
 */
public final class Native950DeathExtras {
    public static final int TAG = 20;
    private static final int VERSION = 1, LENGTH = 19;
    private static final long MAX_TIMESTAMP = 253402300799999L;
    static final int DEAL_ARMED = 1;
    private Native950DeathExtras() { }

    public static final class State {
        public final int tier, flags;
        public final long powderDeadline, furyDeadline;
        public State(int tier, int flags, long powderDeadline, long furyDeadline) {
            if (tier < 0 || tier > Native950GravestoneTiers.MAX_TIER || flags < 0 || flags > DEAL_ARMED
                    || powderDeadline < 0 || powderDeadline > MAX_TIMESTAMP
                    || furyDeadline < 0 || furyDeadline > MAX_TIMESTAMP)
                throw new IllegalArgumentException("Invalid death extras");
            this.tier = tier; this.flags = flags;
            this.powderDeadline = powderDeadline; this.furyDeadline = furyDeadline;
        }
        public boolean dealArmed() { return (flags & DEAL_ARMED) != 0; }
        public State withTier(int next) { return new State(next, flags, powderDeadline, furyDeadline); }
        public State withDeal(boolean armed) { return new State(tier, armed ? DEAL_ARMED : 0, powderDeadline, furyDeadline); }
        public State withPowder(long deadline) { return new State(tier, flags, deadline, furyDeadline); }
        public State withFury(long deadline) { return new State(tier, flags, powderDeadline, deadline); }
        boolean isDefault() { return tier == 0 && flags == 0 && powderDeadline == 0 && furyDeadline == 0; }
    }

    public static final State DEFAULT = new State(0, 0, 0, 0);

    public static byte[] encode(State state) {
        if (state == null || state.isDefault()) return null;
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(VERSION); out.writeByte(state.tier); out.writeByte(state.flags);
            out.writeLong(state.powderDeadline); out.writeLong(state.furyDeadline);
            out.close();
            return bytes.toByteArray();
        } catch (IOException impossible) { throw new AssertionError(impossible); }
    }

    public static State decode(byte[] raw) {
        if (raw == null) return DEFAULT;
        if (raw.length != LENGTH || raw[0] != VERSION) throw new IllegalArgumentException("Invalid death extras record");
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw));
            in.readUnsignedByte();
            int tier = in.readUnsignedByte(), flags = in.readUnsignedByte();
            long powder = in.readLong(), fury = in.readLong();
            return new State(tier, flags, powder, fury);
        } catch (IOException invalid) { throw new IllegalArgumentException("Truncated death extras", invalid); }
    }

    /** The stored state, or the default when the field is absent. A corrupt field throws. */
    public static State read(Player player) {
        return decode(Native950FeatureState.stored(player).get(TAG));
    }

    /** The stored state, or the default when the field is absent OR unreadable (read-only callers). */
    public static State readSafely(Player player) {
        try { return read(player); } catch (IllegalArgumentException invalid) { return DEFAULT; }
    }

    public static void write(Player player, State state) {
        Native950FeatureState.put(player, TAG, encode(state));
    }

    public static int tier(Player player) { return readSafely(player).tier; }
}
