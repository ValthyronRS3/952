package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * BIG8P2 invention: native bonus experience (RS3 wiki "Bonus experience": "an amount of experience that ... is given
 * in addition to experience gained normally, doubling it until the bonus experience is used up"). The spring cleaner's
 * research mode pays into these per-skill pools; each ordinary award then draws up to its own size from the pool.
 * Stored in tenths in feature tag 79 ({@link Native950InventionDeviceState}).
 */
public final class Native950InventionBonusXp {
    /** "The maximum amount of bonus experience a player can accumulate in one skill is 100,000,000." */
    static final long MAX_TENTHS = 1_000_000_000L;

    private Native950InventionBonusXp() {}

    public static double pool(Player p, int skill) {
        if (p == null || skill < 0 || skill >= 30) return 0;
        return Native950InventionDeviceState.of(p).bonusTenths[skill] / 10.0;
    }

    public static void add(Player p, int skill, double xp) {
        if (p == null || skill < 0 || skill >= 30 || !(xp > 0)) return;
        Native950InventionDeviceState s = Native950InventionDeviceState.of(p);
        s.bonusTenths[skill] = Math.min(MAX_TENTHS, s.bonusTenths[skill] + Math.round(xp * 10));
        Native950InventionDeviceState.save(p);
    }

    /** The extra experience an ordinary award of {@code exp} draws from the pool (the pool shrinks by as much). */
    public static double draw(Player p, int skill, double exp) {
        if (p == null || !p.isNative950() || skill < 0 || skill >= 30 || !(exp > 0)) return 0;
        Native950InventionDeviceState s;
        try { s = Native950InventionDeviceState.of(p); } catch (RuntimeException unavailable) { return 0; }
        if (s.bonusTenths[skill] <= 0) return 0;
        long want = (long) Math.floor(exp * 10), take = Math.min(want, s.bonusTenths[skill]);
        if (take <= 0) return 0;
        s.bonusTenths[skill] -= take;
        try { Native950InventionDeviceState.save(p); } catch (IllegalArgumentException full) { return 0; }
        return take / 10.0;
    }
}
