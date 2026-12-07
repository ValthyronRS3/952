package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.utils.Utils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Feature tag 19: the timed potion effects that retail keeps across logout and death.
 *
 * <p>The wiki states the timers are real-time ("Prayer renewal": "The effect timer depletes while
 * logged out"; "Extreme cooking potion": "Extreme potion timer can no longer be extended by logging
 * out and back in again"), so every entry is an absolute epoch-millisecond expiry, 0 when inactive.
 * Tick-based {@code Player} timers (overload, prayer renewal) and the tick-based buffs in
 * {@link Native950PotionBuffs} are converted at capture using the engine's declared tick length
 * ({@code Native950TickScheduler.TICK_MILLIS} = 600 ms, {@code Settings.WORLD_CYCLE_TIME}) and back
 * at restore; the wall-clock ones (antifire, super antifire, poison immunity, adrenaline cooldown,
 * charming, harvest, spirit attraction, juju) are copied as they are.
 *
 * <p>Version 1 was one fixed 54-byte block. Version 2 keeps those 54 bytes byte for byte and appends
 * a bounded, self-describing list of the buffs this round added, so one tag still carries every
 * timed potion effect:
 *
 * <pre>
 * byte version=2 | long overloadExpiry | byte overloadTier | long renewalExpiry | int renewalTotal
 * | long antifireExpiry | long superAntifireExpiry | long poisonImmunityExpiry | long adrenalineCooldownExpiry
 * | byte extraCount (0..40)
 * | extraCount x { byte kind (1..7) | byte detail | long expiry | short amount }
 * </pre>
 *
 * <p>{@code kind} and {@code detail} are on-disk codes owned by {@link Native950PotionBuffs}
 * (stamina, summoning renewal, timed skilling boost + skill, charming, harvest, spirit attraction,
 * juju + juju code). Decoding is fail-closed: a wrong length, an unknown version, an out-of-range
 * kind, detail, amount or timestamp, or a duplicated (kind, detail) pair drops the whole tag and
 * nothing else, exactly as version 1 did.
 */
public final class Native950PotionTimers {

    public static final int TAG = 19;
    static final int VERSION_1 = 1, VERSION = 2;
    /** The fixed prefix both versions share, version byte included. */
    static final int LENGTH = 54;
    static final int MAX_EXTRAS = 40, EXTRA_LENGTH = 12;
    /** 1 January 2100: any later expiry is corrupt, not a potion. */
    static final long MAX_TIMESTAMP = 4102444800000L;
    static final int MAX_RENEWAL_TOTAL = 5000;

    private Native950PotionTimers() { }

    /** One timed buff added after version 1: {@link Native950PotionBuffs} owns the codes. */
    public static final class Extra {
        public final int kind, detail, amount;
        public final long expiry;

        public Extra(int kind, int detail, long expiry, int amount) {
            this.kind = kind; this.detail = detail; this.expiry = expiry; this.amount = amount;
        }

        @Override public String toString() { return "Extra(" + kind + "," + detail + "," + expiry + "," + amount + ")"; }
    }

    public static final class Record {
        public long overloadExpiry, renewalExpiry, antifireExpiry, superAntifireExpiry, poisonImmunityExpiry, adrenalineCooldownExpiry;
        public int overloadTier, renewalTotal;
        public List<Extra> extras = Collections.emptyList();

        public boolean empty() {
            return overloadExpiry == 0 && renewalExpiry == 0 && antifireExpiry == 0 && superAntifireExpiry == 0
                    && poisonImmunityExpiry == 0 && adrenalineCooldownExpiry == 0 && extras.isEmpty();
        }

        public Extra extra(int kind, int detail) {
            for (Extra e : extras) if (e.kind == kind && e.detail == detail) return e;
            return null;
        }
    }

    /** The live timers as an absolute-time record; null when nothing is running. */
    public static byte[] capture(Player p) {
        long now = Utils.currentTimeMillis();
        Record r = new Record();
        if (p.getOverloadDelay() > 0) {
            r.overloadExpiry = now + tickMillis(p.getOverloadDelay());
            r.overloadTier = Native950PotionEffects.overloadTier(p);
        }
        if (p.getPrayerRenewalDelay() > 0) {
            r.renewalExpiry = now + tickMillis(p.getPrayerRenewalDelay());
            r.renewalTotal = Math.min(MAX_RENEWAL_TOTAL, Math.max(0, Native950PotionEffects.renewalTotal(p)));
        }
        r.antifireExpiry = future(p.getFireImmune(), now);
        r.superAntifireExpiry = future(p.getSuperAntiFire(), now);
        r.poisonImmunityExpiry = future(p.getPoisonImmune(), now);
        r.adrenalineCooldownExpiry = future(Native950PotionEffects.adrenalineCooldownExpiry(p), now);
        List<Extra> extras = Native950PotionBuffs.capture(p);
        r.extras = extras.size() > MAX_EXTRAS ? extras.subList(0, MAX_EXTRAS) : extras;
        return r.empty() ? null : encode(r);
    }

    static long tickMillis(int ticks) {
        return (long) ticks * com.rs.cores.Native950TickScheduler.TICK_MILLIS;
    }

    private static long future(long expiry, long now) {
        return expiry > now && expiry <= MAX_TIMESTAMP ? expiry : 0;
    }

    /** Re-arms every timer that has not expired while the player was away. */
    public static void restore(Player p, byte[] raw) {
        Record r;
        try { r = decode(raw); } catch (IOException invalid) { return; }
        if (r == null) return;
        long now = Utils.currentTimeMillis();
        if (r.overloadExpiry > now) Native950PotionEffects.resumeOverload(p, r.overloadTier, ticks(r.overloadExpiry - now));
        if (r.renewalExpiry > now && r.renewalTotal > 0)
            Native950PotionEffects.resumeRenewal(p, r.renewalTotal, ticks(r.renewalExpiry - now));
        if (r.antifireExpiry > now) p.addFireImmune(r.antifireExpiry - now);
        if (r.superAntifireExpiry > now) p.addSuperAntiFire(r.superAntifireExpiry - now);
        if (r.poisonImmunityExpiry > now && r.poisonImmunityExpiry > p.getPoisonImmune()) p.setPoisonImmune(r.poisonImmunityExpiry);
        if (r.adrenalineCooldownExpiry > now) Native950PotionEffects.setAdrenalineCooldownExpiry(p, r.adrenalineCooldownExpiry);
        Native950PotionBuffs.restore(p, r.extras);
        Native950PotionEffects.rearmWarnings(p);
    }

    static int ticks(long millis) {
        return (int) Math.min(Native950PotionEffects.MAX_TIMER_TICKS,
                Math.max(1, (millis + com.rs.cores.Native950TickScheduler.TICK_MILLIS - 1) / com.rs.cores.Native950TickScheduler.TICK_MILLIS));
    }

    public static void validateSaved(byte[] raw) throws IOException {
        if (decode(raw) == null) throw new IOException("Invalid potion timer record");
    }

    static byte[] encode(Record r) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(LENGTH + 1 + r.extras.size() * EXTRA_LENGTH);
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(VERSION);
            out.writeLong(r.overloadExpiry); out.writeByte(r.overloadTier);
            out.writeLong(r.renewalExpiry); out.writeInt(r.renewalTotal);
            out.writeLong(r.antifireExpiry); out.writeLong(r.superAntifireExpiry);
            out.writeLong(r.poisonImmunityExpiry); out.writeLong(r.adrenalineCooldownExpiry);
            out.writeByte(r.extras.size());
            for (Extra e : r.extras) {
                out.writeByte(e.kind); out.writeByte(e.detail); out.writeLong(e.expiry); out.writeShort(e.amount);
            }
            byte[] raw = bytes.toByteArray();
            decode(raw);
            return raw;
        } catch (IOException invalid) {
            throw new IllegalArgumentException(invalid);
        }
    }

    static Record decode(byte[] raw) throws IOException {
        if (raw == null) return null;
        if (raw.length < LENGTH) throw new IOException("Potion timer record length " + raw.length);
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw));
        int version = in.readUnsignedByte();
        if (version != VERSION_1 && version != VERSION) throw new IOException("Potion timer record version " + version);
        if (version == VERSION_1 && raw.length != LENGTH) throw new IOException("Potion timer record length " + raw.length);
        Record r = new Record();
        r.overloadExpiry = stamp(in.readLong()); r.overloadTier = in.readUnsignedByte();
        r.renewalExpiry = stamp(in.readLong()); r.renewalTotal = in.readInt();
        r.antifireExpiry = stamp(in.readLong()); r.superAntifireExpiry = stamp(in.readLong());
        r.poisonImmunityExpiry = stamp(in.readLong()); r.adrenalineCooldownExpiry = stamp(in.readLong());
        if (r.overloadTier < Native950PotionEffects.OVERLOAD || r.overloadTier > Native950PotionEffects.ELDER)
            throw new IOException("Potion timer overload tier " + r.overloadTier);
        if (r.renewalTotal < 0 || r.renewalTotal > MAX_RENEWAL_TOTAL) throw new IOException("Potion timer renewal total " + r.renewalTotal);
        if (r.overloadExpiry == 0 && r.overloadTier != 0) throw new IOException("Potion timer tier without overload");
        if ((r.renewalExpiry == 0) != (r.renewalTotal == 0)) throw new IOException("Potion timer renewal without total");
        if (version == VERSION) r.extras = decodeExtras(raw, in);
        return r;
    }

    private static List<Extra> decodeExtras(byte[] raw, DataInputStream in) throws IOException {
        if (raw.length < LENGTH + 1) throw new IOException("Potion timer record length " + raw.length);
        int count = in.readUnsignedByte();
        if (count > MAX_EXTRAS) throw new IOException("Potion timer extras " + count);
        if (raw.length != LENGTH + 1 + count * EXTRA_LENGTH) throw new IOException("Potion timer record length " + raw.length);
        List<Extra> extras = new ArrayList<Extra>(count);
        for (int i = 0; i < count; i++) {
            int kind = in.readUnsignedByte(), detail = in.readUnsignedByte();
            long expiry = stamp(in.readLong());
            int amount = in.readUnsignedShort();
            if (kind < 1 || kind > Native950PotionBuffs.MAX_KIND) throw new IOException("Potion timer extra kind " + kind);
            if (expiry == 0) throw new IOException("Potion timer extra without an expiry");
            if (amount > MAX_RENEWAL_TOTAL) throw new IOException("Potion timer extra amount " + amount);
            if (!validDetail(kind, detail)) throw new IOException("Potion timer extra detail " + detail + " for kind " + kind);
            for (Extra seen : extras)
                if (seen.kind == kind && seen.detail == detail) throw new IOException("Duplicate potion timer extra " + kind + "/" + detail);
            extras.add(new Extra(kind, detail, expiry, amount));
        }
        return Collections.unmodifiableList(extras);
    }

    private static boolean validDetail(int kind, int detail) {
        if (kind == Native950PotionBuffs.KIND_TIMED_BOOST) return detail < com.rs.game.player.Skills.SKILL_COUNT;
        if (kind == Native950PotionBuffs.KIND_JUJU) return detail < Native950PotionBuffs.jujuCodeCount();
        return detail == 0;
    }

    private static long stamp(long value) throws IOException {
        if (value < 0 || value > MAX_TIMESTAMP) throw new IOException("Potion timer timestamp " + value);
        return value;
    }
}
