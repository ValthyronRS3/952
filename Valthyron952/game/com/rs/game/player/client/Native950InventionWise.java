package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.nio.ByteBuffer;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * The Wise perk (RS3 wiki "Wise"): "+1% per rank additional experience, up to 50,000 XP per day ... The 50,000
 * experience cap is not affected by rank and is shared across all items". The bonus is added to the base amount
 * of each ordinary (non-reward) award; reward XP ({@code Skills.addNative950RewardXp}) never reaches this hook.
 *
 * <p>Saved in Native950FeatureState tag 75 (BIG8 invention range 75-79): version byte, UTC epoch day, bonus
 * experience already granted that day (in tenths). Old saves without the tag start the day at zero.
 */
public final class Native950InventionWise {
    public static final int TAG = 75, VERSION = 1, DAILY_CAP = 50000;
    static java.util.function.LongSupplier clockDay = () -> LocalDate.now(ZoneOffset.UTC).toEpochDay();

    private Native950InventionWise() {}

    static long[] read(Player p) {
        byte[] raw = Native950FeatureState.stored(p).get(TAG);
        if (raw == null || raw.length != 13 || raw[0] != VERSION) return new long[]{clockDay.getAsLong(), 0};
        ByteBuffer b = ByteBuffer.wrap(raw, 1, 12);
        long day = b.getLong();
        int tenths = b.getInt();
        if (day != clockDay.getAsLong() || tenths < 0) return new long[]{clockDay.getAsLong(), 0};
        return new long[]{day, tenths};
    }

    static void write(Player p, long day, int tenths) {
        Native950FeatureState.put(p, TAG, ByteBuffer.allocate(13).put((byte) VERSION).putLong(day).putInt(tenths).array());
    }

    /** Experience granted today by Wise, in whole XP. */
    public static double gainedToday(Player p) { return read(p)[1] / 10.0; }

    /** The extra experience Wise adds to an ordinary award of {@code exp} (0 when the perk is absent or capped). */
    public static double bonus(Player p, int skill, double exp) {
        if (p == null || !p.isNative950() || !(exp > 0)) return 0;
        int rank;
        try { rank = Native950InventionPerks.rank(p, Native950InventionPerks.WISE); }
        catch (RuntimeException unavailable) { return 0; } // no cache in unit fixtures: never block an award
        if (rank <= 0) return 0;
        long[] today = read(p);
        int room = DAILY_CAP * 10 - (int) today[1];
        if (room <= 0) return 0;
        int tenths = (int) Math.min(room, Math.floor(exp * 0.01 * rank * 10));
        if (tenths <= 0) return 0;
        try { write(p, today[0], (int) today[1] + tenths); } catch (IllegalArgumentException full) { return 0; }
        return tenths / 10.0;
    }
}
