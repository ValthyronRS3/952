package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.nio.ByteBuffer;
import java.util.function.LongSupplier;

/**
 * BIG8P2 bankui: the Bank PIN rules (RS3 wiki "Bank PIN" and "Bank" section Bank PIN, fetched 28 Sep 2026).
 *
 * <ul>
 *   <li>A PIN is four digits; "4,4,4,4 (4 same digits), 3,4,5,6 (4 digits in sequence) and 8,7,6,5 (in reverse
 *       sequence) cannot be used".</li>
 *   <li>"Once set, the bank PIN will take 7 days to be activated. The Bank PIN may also be cancelled before it is put
 *       to use." The delay is the recovery delay: "a delay before setting up and removing a bank PIN takes effect ...
 *       Both the set up and removal actions can be cancelled before the recovery delay is over, which by default is
 *       seven days long"; "It will take either 3 or 7 days to be removed, depending on what you have set as your
 *       recovery delay".</li>
 *   <li>"The bank stays unlocked until the player logs out or loses their connection." "After 6 hours, the Bank PIN
 *       will need to be entered again even if the player doesn't log out." "By default, your PIN is remembered for 10
 *       minutes upon logout."</li>
 *   <li>"After two failed attempts to enter the bank PIN, the system locks the player out for 10 seconds ... After
 *       another failed attempt the system locks the player out for 15 seconds. Once four fail attempts are made, the
 *       player must wait 10 minutes before trying again."</li>
 * </ul>
 * Persisted in bankui save tag {@link #TAG} (101); a save without it has no PIN. Wall-clock time (the delays are days
 * and survive restarts); tests pin {@link #clock}.
 */
public final class Native950BankPin {
    private Native950BankPin() { }

    public static final int TAG = 101, VERSION = 1;
    public static final int NONE = 0, ACTIVE = 1, PENDING_SET = 2, PENDING_DELETE = 3;
    public static final long SECOND = 1000L, MINUTE = 60 * SECOND, HOUR = 60 * MINUTE, DAY = 24 * HOUR;
    public static final long SESSION_LIMIT = 6 * HOUR, LOGOUT_GRACE = 10 * MINUTE, HEARTBEAT = MINUTE;
    /** Tests pin time; the live server uses the wall clock. */
    static volatile LongSupplier clock = System::currentTimeMillis;
    private static final Object KEY = new Object();

    static final class State {
        int status = NONE, pin = -1, delayDays = 7, failures;
        long effectiveAt, lockedUntil, unlockedAt, heartbeat;
        /** Session only: the PIN was entered this session (or within the logout grace). */
        boolean unlocked, derived;
        String notice; // one-shot message for a transition noticed lazily
    }

    static long now() { return clock.getAsLong(); }

    static State state(Player p) {
        Object o = p.getTemporaryAttributtes().get(KEY);
        if (o instanceof State) return (State) o;
        State s = decode(Native950FeatureState.stored(p).get(TAG));
        p.getTemporaryAttributtes().put(KEY, s);
        return s;
    }

    static State decode(byte[] raw) {
        State s = new State();
        if (raw == null || raw.length != 1 + 1 + 2 + 1 + 1 + 8 * 4 || raw[0] != VERSION) return s;
        ByteBuffer b = ByteBuffer.wrap(raw);
        b.get();
        int status = b.get(), pin = b.getShort(), delay = b.get(), failures = b.get();
        long effective = b.getLong(), locked = b.getLong(), unlockedAt = b.getLong(), heartbeat = b.getLong();
        if (status < NONE || status > PENDING_DELETE || (status != NONE && (pin < 0 || pin > 9999)) || (delay != 3 && delay != 7)
                || failures < 0 || failures > 4) return s;
        s.status = status; s.pin = status == NONE ? -1 : pin; s.delayDays = delay; s.failures = failures;
        s.effectiveAt = effective; s.lockedUntil = locked; s.unlockedAt = unlockedAt; s.heartbeat = heartbeat;
        return s;
    }

    static byte[] encode(State s) {
        if (s.status == NONE && s.delayDays == 7 && s.failures == 0 && s.lockedUntil == 0) return null;
        ByteBuffer b = ByteBuffer.allocate(1 + 1 + 2 + 1 + 1 + 8 * 4);
        b.put((byte) VERSION).put((byte) s.status).putShort((short) (s.status == NONE ? 0 : s.pin)).put((byte) s.delayDays)
                .put((byte) s.failures).putLong(s.effectiveAt).putLong(s.lockedUntil).putLong(s.unlockedAt).putLong(s.heartbeat);
        return b.array();
    }

    static void save(Player p, State s) { Native950FeatureState.put(p, TAG, encode(s)); }

    /** A new session (login): the next access re-reads tag 101 and re-derives the logout grace. */
    static void forgetSession(Player p) { p.getTemporaryAttributtes().remove(KEY); }

    /** Applies elapsed delays (activation / deletion) and derives the session unlock once per session. */
    static State current(Player p) {
        State s = state(p);
        long now = now();
        boolean changed = false;
        if (s.status == PENDING_SET && now >= s.effectiveAt) {
            s.status = ACTIVE; s.effectiveAt = 0; s.unlocked = false; s.unlockedAt = 0; changed = true;
            s.notice = "Your Bank PIN is now active. You will need to enter it to use your bank.";
        } else if (s.status == PENDING_DELETE && now >= s.effectiveAt) {
            s.status = NONE; s.pin = -1; s.effectiveAt = 0; s.failures = 0; s.lockedUntil = 0; s.unlocked = false; s.unlockedAt = 0; changed = true;
            s.notice = "Your Bank PIN has now been deleted.";
        }
        if (!s.derived) {
            s.derived = true;
            // "By default, your PIN is remembered for 10 minutes upon logout."
            s.unlocked = required(s) && s.unlockedAt > 0 && now - s.heartbeat <= LOGOUT_GRACE && now - s.unlockedAt < SESSION_LIMIT;
        }
        if (changed) save(p, s);
        return s;
    }

    static boolean required(State s) { return s.status == ACTIVE || s.status == PENDING_DELETE; }

    /** True when the bank (and what the PIN protects) needs the PIN entered before it opens. */
    public static boolean locked(Player p) {
        if (p == null) return false;
        State s = current(p);
        if (!required(s)) return false;
        if (s.unlocked && now() - s.unlockedAt >= SESSION_LIMIT) { s.unlocked = false; save(p, s); }
        return !s.unlocked;
    }

    public static int status(Player p) { return current(p).status; }
    public static int delayDays(Player p) { return current(p).delayDays; }

    /** Refreshes the logout-grace heartbeat while unlocked (called about once a minute). */
    static void heartbeat(Player p) {
        State s = state(p);
        if (!s.unlocked || !required(s)) return;
        long now = now();
        if (now - s.heartbeat >= HEARTBEAT) { s.heartbeat = now; save(p, s); }
    }

    /** Remaining lockout in milliseconds (0 = may try). */
    static long lockout(Player p) { long left = current(p).lockedUntil - now(); return left > 0 ? left : 0; }

    /** A PIN the wiki forbids: four equal digits, or four digits in ascending / descending sequence. */
    static String invalidNewPin(int[] d) {
        if (d == null || d.length != 4) return "Your PIN must have four digits.";
        for (int x : d) if (x < 0 || x > 9) return "Your PIN must have four digits.";
        if (d[0] == d[1] && d[1] == d[2] && d[2] == d[3]) return "Your PIN cannot be four of the same digit.";
        boolean up = true, down = true;
        for (int i = 1; i < 4; i++) { if (d[i] != d[i - 1] + 1) up = false; if (d[i] != d[i - 1] - 1) down = false; }
        if (up || down) return "Your PIN cannot be four digits in sequence.";
        return null;
    }

    static int pack(int[] d) { return d[0] * 1000 + d[1] * 100 + d[2] * 10 + d[3]; }

    /** Result of an entered PIN: null = correct; otherwise the refusal (lockouts applied and persisted). */
    static String attempt(Player p, int[] digits) {
        State s = current(p);
        long now = now();
        if (!required(s)) return null;
        if (now < s.lockedUntil) return waitMessage(s.lockedUntil - now);
        if (digits != null && digits.length == 4 && pack(digits) == s.pin) {
            s.failures = 0; s.lockedUntil = 0; s.unlocked = true; s.unlockedAt = now; s.heartbeat = now;
            save(p, s);
            return null;
        }
        s.failures++;
        String message;
        if (s.failures >= 4) {
            s.lockedUntil = now + 10 * MINUTE; s.failures = 0;
            message = "The PIN you entered was incorrect. You have entered an incorrect PIN four times; please wait 10 minutes before trying again.";
        } else if (s.failures == 3) {
            s.lockedUntil = now + 15 * SECOND;
            message = "The PIN you entered was incorrect. Please wait 15 seconds before trying again.";
        } else if (s.failures == 2) {
            s.lockedUntil = now + 10 * SECOND;
            message = "The PIN you entered was incorrect. Please wait 10 seconds before trying again; use the cancel option if you made a mistake.";
        } else message = "The PIN you entered was incorrect.";
        save(p, s);
        return message;
    }

    static String waitMessage(long millis) {
        long seconds = (millis + 999) / 1000;
        if (seconds >= 60) { long minutes = (seconds + 59) / 60; return "You must wait " + minutes + " minute" + (minutes == 1 ? "" : "s") + " before trying your PIN again."; }
        return "You must wait " + seconds + " second" + (seconds == 1 ? "" : "s") + " before trying your PIN again.";
    }

    /** "Set a PIN": pending for the recovery delay. */
    static String set(Player p, int[] digits) {
        State s = current(p);
        String invalid = invalidNewPin(digits);
        if (invalid != null) return invalid;
        if (s.status != NONE) return "You already have a Bank PIN.";
        s.status = PENDING_SET; s.pin = pack(digits); s.effectiveAt = now() + s.delayDays * DAY; s.failures = 0; s.lockedUntil = 0;
        save(p, s);
        return null;
    }

    /** "Change your PIN" (the current PIN was entered this session). */
    static String change(Player p, int[] digits) {
        State s = current(p);
        String invalid = invalidNewPin(digits);
        if (invalid != null) return invalid;
        if (!required(s)) return "You do not have an active Bank PIN to change.";
        if (!s.unlocked) return "You must enter your current PIN first.";
        if (pack(digits) == s.pin) return "That is already your PIN.";
        s.pin = pack(digits);
        save(p, s);
        return null;
    }

    /** "Delete your PIN" / "I don't know it": deletion after the recovery delay. */
    static String requestDeletion(Player p) {
        State s = current(p);
        if (s.status == PENDING_DELETE) return "Your Bank PIN is already due to be deleted " + until(s.effectiveAt) + ".";
        if (s.status != ACTIVE) return "You do not have an active Bank PIN.";
        s.status = PENDING_DELETE; s.effectiveAt = now() + s.delayDays * DAY;
        save(p, s);
        return null;
    }

    /** Cancels a pending deletion (the PIN stays) or a pending new PIN (no PIN remains). */
    static String cancelPending(Player p) {
        State s = current(p);
        if (s.status == PENDING_DELETE) { s.status = ACTIVE; s.effectiveAt = 0; save(p, s); return null; }
        if (s.status == PENDING_SET) { s.status = NONE; s.pin = -1; s.effectiveAt = 0; save(p, s); return null; }
        return "There is nothing pending to cancel.";
    }

    /** "Change recovery delay": 7 days <-> 3 days. */
    static int toggleDelay(Player p) {
        State s = current(p);
        s.delayDays = s.delayDays == 7 ? 3 : 7;
        save(p, s);
        return s.delayDays;
    }

    /** Varc 98 as scripts 4145/4146 read it: bits 0-1 state (0 none, 1 active, 2 deletion pending, 3 coming soon), bit 10 = 7-day delay. */
    static int varc(Player p) {
        State s = current(p);
        int state = s.status == ACTIVE ? 1 : s.status == PENDING_DELETE ? 2 : s.status == PENDING_SET ? 3 : 0;
        return state | (s.delayDays == 7 ? 1 << 10 : 0);
    }

    static String until(long at) {
        long left = Math.max(0, at - now());
        long days = left / DAY, hours = (left % DAY + HOUR - 1) / HOUR;
        if (hours == 24) { days++; hours = 0; }
        if (days == 0 && hours == 0) return "very soon";
        return "in " + (days > 0 ? days + " day" + (days == 1 ? "" : "s") : "") + (days > 0 && hours > 0 ? " and " : "")
                + (hours > 0 ? hours + " hour" + (hours == 1 ? "" : "s") : "");
    }

    /** The PIN settings messages box (varcstr 2352). */
    static String settingsMessage(Player p) {
        State s = current(p);
        switch (s.status) {
            case PENDING_SET: return "Your new PIN will become active " + until(s.effectiveAt) + ". You can cancel it before then.";
            case PENDING_DELETE: return "Your PIN will be deleted " + until(s.effectiveAt) + ". Choose 'Delete your PIN' to cancel the deletion.";
            case ACTIVE: return "Your PIN is needed the first time you use your bank each session.";
            default: return "You do not have a Bank PIN. A PIN protects your bank if someone else learns your password.";
        }
    }

    /** One-shot notice of a lazily applied transition, or null. */
    static String takeNotice(Player p) { State s = current(p); String n = s.notice; s.notice = null; return n; }
}
