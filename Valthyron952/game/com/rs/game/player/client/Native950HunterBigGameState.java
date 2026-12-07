package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.nio.ByteBuffer;
import java.util.LinkedHashMap;
import java.util.Map;

/** Anachronia Big Game Hunter revision37183090: each herd retains its hunts and real-world cooldown. */
public final class Native950HunterBigGameState {
    public static final int TAG = 193;
    private static final int VERSION = 1, ENTRY_BYTES = 14;
    private Native950HunterBigGameState() { }
    static final class State {
        boolean valid = true;
        final Map<String, Native950HunterBigGame.Session> sessions = new LinkedHashMap<>();
    }
    static State decode(byte[] data) {
        State state = new State();
        if (data == null) return state;
        if (data.length < 2 || data[0] != VERSION || (data[1] & 255) > Native950HunterBigGame.dinos().size()
                || data.length != 2 + (data[1] & 255) * ENTRY_BYTES) { state.valid = false; return state; }
        ByteBuffer in = ByteBuffer.wrap(data); in.get(); int count = in.get() & 255;
        for (int i = 0; i < count; i++) {
            int npc = in.getShort() & 65535;
            Native950HunterBigGame.Dino dino = null;
            for (Native950HunterBigGame.Dino candidate : Native950HunterBigGame.dinos().values()) if (candidate.npc == npc) dino = candidate;
            Native950HunterBigGame.Session session = new Native950HunterBigGame.Session();
            session.huntsLeft = in.get() & 255; session.damage = new int[3]; int mask = 0;
            for (int colour = 0; colour < 3; colour++) {
                int rank = in.get() & 255;
                if (rank > 2 || (mask & 1 << rank) != 0) state.valid = false;
                else { mask |= 1 << rank; session.damage[colour] = Native950HunterBigGame.POISON_DAMAGE[rank]; }
            }
            session.hidingUntil = in.getLong();
            if (dino == null || session.huntsLeft > 6 || session.hidingUntil < 0 || (session.huntsLeft == 0) != (session.hidingUntil > 0)) state.valid = false;
            else if (state.sessions.put(dino.name, session) != null) state.valid = false;
        }
        return state;
    }
    static State state(Player player) { return decode(Native950FeatureState.stored(player).get(TAG)); }
    static byte[] encode(Map<String, Native950HunterBigGame.Session> sessions) {
        if (sessions.isEmpty()) return null;
        ByteBuffer out = ByteBuffer.allocate(2 + ENTRY_BYTES * sessions.size()); out.put((byte) VERSION).put((byte) sessions.size());
        for (Map.Entry<String, Native950HunterBigGame.Session> entry : sessions.entrySet()) {
            Native950HunterBigGame.Dino dino = Native950HunterBigGame.dinos().get(entry.getKey());
            Native950HunterBigGame.Session s = entry.getValue();
            if (dino == null || s.damage == null || s.damage.length != 3) throw new IllegalArgumentException("Unknown Big Game herd");
            out.putShort((short) dino.npc).put((byte) s.huntsLeft);
            for (int damage : s.damage) { int rank = -1; for (int i = 0; i < 3; i++) if (Native950HunterBigGame.POISON_DAMAGE[i] == damage) rank = i; out.put((byte) rank); }
            out.putLong(s.hidingUntil);
        }
        byte[] encoded = out.array();
        if (!decode(encoded).valid) throw new IllegalArgumentException("Invalid Big Game herd state");
        return encoded;
    }
    static boolean save(Player player, Map<String, Native950HunterBigGame.Session> sessions) {
        if (!state(player).valid) return false;
        Native950FeatureState.put(player, TAG, encode(sessions)); return true;
    }
}
