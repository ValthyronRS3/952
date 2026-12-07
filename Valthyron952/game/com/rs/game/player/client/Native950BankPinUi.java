package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;

/**
 * BIG8P2 bankui: the retail Bank PIN screens the 950 client already has (decoded from the cache 28 Sep 2026).
 *
 * <h2>Entry: interface 13 with the keypad 759 mounted in 13:4</h2>
 * <ul>
 *   <li>Varbit 446 (varp 163 bits 0-2) is the digit being asked for: script 1271 writes "First click the FIRST digit."
 *       .. "Finally, the FOURTH digit." (0-3) or "Please wait..." (4) into 13:11 and the ?/* marks into 13:12-15.</li>
 *   <li>The keypad 759 has ten groups 759:(6+5d) (enum 3556) whose "Select digit" op-1 layer is 759:(10+5d) (enum 3554).
 *       Its onOp 1110 advances 446 locally (at most 3) and reshuffles the pad, so digits 1-3 reach the server as
 *       IF_BUTTON1 on 759:(10+5d).</li>
 *   <li>OpenRS2 2721 (21 Sep 2026 Bank PIN rework, keyboard entry: wiki "The Week Ahead: The Deep Clean ...") removed the
 *       FOURTH-digit pause buttons 13:(5+d) (enum 3555 is empty, interface 13 went from 27 to 18 components): 1110 no
 *       longer advances varbit 446 past 3, so the fourth digit is an ordinary IF_BUTTON1 on 759:(10+5d) as well - the
 *       server then answers. The status text and marks moved to 13:11 / 13:12-15.</li>
 *   <li>13:10 "I don't know it." (pause button under 13:8; 4145 disables it while varc 98 <= 0), 13:17 Close (op1; its
 *       onOp 696 prints "Cancelled." locally). (2691: 13:19 and 13:26.)</li>
 * </ul>
 * <h2>Settings: interface 14 "Bank PIN Settings"</h2>
 * Script 4146 (onLoad / varc 98 / varcstr 2352 transmit on 14:48) draws everything from varc 98 (see
 * {@link Native950BankPin#varc}): the status 14:7, the recovery delay 14:9 ("7 days" when bit 10 is set, else "3
 * days"), and the rows 14:11-14:14 (pause buttons, labels per state: none = Set a PIN / Change recovery delay; active
 * = Change your PIN / Delete your PIN / Change recovery delay; coming soon = Cancel the PIN). The Authenticator rows
 * need varbit 25398 = 1 and stay hidden. 14:18 shows varcstr 2352 ("Messages"), 14:20 "Return to Bank" shows while
 * varbit 45157 = 1, and bit 31 of varc 98 swaps the rows for the confirmation layer 14:22 (question 14:23, buttons
 * 14:30 / 14:41 labelled by 14:34 / 14:45). 14:47 is the frame's Close.
 */
public final class Native950BankPinUi {
    private Native950BankPinUi() { }

    public static final int ENTRY = 13, KEYPAD = 759, SETTINGS = 14;
    static final int ROOT = 1477, CENTRAL = 736, CENTRAL_WRAP = 733;
    static final int KEYPAD_MOUNT = 4, FORGOT = 10, ENTRY_CLOSE = 17, KEYPAD_OP_FIRST = 10, KEYPAD_STRIDE = 5;
    static final int ROW_FIRST = 11, ROW_LAST = 14, RETURN_TO_BANK = 20, CONFIRM_TEXT = 23, CONFIRM_YES = 30, CONFIRM_NO = 41,
            CONFIRM_YES_LABEL = 34, CONFIRM_NO_LABEL = 45, SETTINGS_CLOSE = 47;
    public static final int STAGE_VARBIT = 446, STATE_VARC = 98, MESSAGES_VARCSTR = 2352, FROM_BANK_VARBIT = 45157, SHUFFLE_SCRIPT = 1271;
    static final int CONFIRM_BIT = 1 << 31;

    enum Purpose { UNLOCK, NEW_FIRST, NEW_CONFIRM }
    enum Confirm { NONE, DELETE, CANCEL_DELETION, CANCEL_NEW, DELAY }

    static final class Session {
        int modal; // 0, ENTRY or SETTINGS
        Purpose purpose = Purpose.UNLOCK;
        final int[] digits = new int[4];
        int entered;
        int[] first;
        boolean change, fromBank;
        Runnable onUnlock, returnToBank;
        Confirm confirm = Confirm.NONE;
        WorldTile at;
        long openedAt;
    }
    private static final Object KEY = new Object();

    static Session session(Player p) {
        Object o = p.getTemporaryAttributtes().get(KEY);
        if (o instanceof Session) return (Session) o;
        Session s = new Session();
        p.getTemporaryAttributtes().put(KEY, s);
        return s;
    }
    static Session existing(Player p) { Object o = p.getTemporaryAttributtes().get(KEY); return o instanceof Session ? (Session) o : null; }
    public static boolean isOpen(Player p) { Session s = existing(p); return s != null && s.modal != 0; }
    public static int openInterface(Player p) { Session s = existing(p); return s == null ? 0 : s.modal; }

    static void send(Player p, Native950Packets.Packet packet) { if (p.getRealChannel() != null) p.getRealChannel().write(packet); }

    // ------------------------------------------------------------------ opening

    private static void mount(Player p, Session s, int iface) {
        Native950BankHooks.closeOwnedModals(p);
        send(p, Native950Packets.openSub(ROOT, CENTRAL, iface, false));
        p.getInterfaceManager().registerNativeOpen(iface, ROOT, CENTRAL);
        send(p, Native950Packets.hideInterface(ROOT, CENTRAL_WRAP, false));
        s.modal = iface; s.at = new WorldTile(p); s.openedAt = System.nanoTime();
    }

    /** The keypad; false (with the reason told) when the player is locked out. */
    static boolean openEntry(Player p, Purpose purpose, Runnable onUnlock) {
        long wait = purpose == Purpose.UNLOCK ? Native950BankPin.lockout(p) : 0;
        if (wait > 0) { p.sendMessage(Native950BankPin.waitMessage(wait)); return false; }
        Session s = session(p);
        mount(p, s, ENTRY); // keeps change / fromBank / returnToBank, which the caller set
        s.purpose = purpose; s.entered = 0; s.first = null; s.onUnlock = onUnlock; s.confirm = Confirm.NONE;
        send(p, Native950Packets.varc(STATE_VARC, Native950BankPin.varc(p)));
        send(p, Native950Packets.varbitSmall(STAGE_VARBIT, 0));
        send(p, Native950Packets.openSub(ENTRY, KEYPAD_MOUNT, KEYPAD, true));
        p.getInterfaceManager().registerNativeOpen(KEYPAD, ENTRY, KEYPAD_MOUNT);
        for (int d = 0; d < 10; d++) send(p, Native950Packets.interfaceEvents(KEYPAD, KEYPAD_OP_FIRST + KEYPAD_STRIDE * d, -1, -1, 2));
        send(p, Native950Packets.interfaceEvents(ENTRY, ENTRY_CLOSE, -1, -1, 2));
        if (purpose == Purpose.NEW_FIRST) p.sendMessage(s.change ? "Please enter your new PIN." : "Please choose a four-digit PIN.");
        return true;
    }

    /** The settings screen; asks for the PIN first when one protects the account and it was not entered this session. */
    static void openSettings(Player p, boolean fromBank, Runnable returnToBank) {
        if (Native950BankPin.locked(p)) {
            openEntry(p, Purpose.UNLOCK, () -> openSettings(p, fromBank, returnToBank));
            Session s = existing(p);
            if (s != null) { s.fromBank = fromBank; s.returnToBank = returnToBank; }
            return;
        }
        Session s = session(p);
        mount(p, s, SETTINGS);
        s.fromBank = fromBank; s.returnToBank = returnToBank; s.confirm = Confirm.NONE;
        send(p, Native950Packets.varbitSmall(FROM_BANK_VARBIT, fromBank && returnToBank != null ? 1 : 0));
        publishSettings(p, s);
        send(p, Native950Packets.interfaceEvents(SETTINGS, SETTINGS_CLOSE, -1, -1, 2));
    }

    static void publishSettings(Player p, Session s) {
        String notice = Native950BankPin.takeNotice(p);
        if (notice != null) p.sendMessage(notice);
        int varc = Native950BankPin.varc(p);
        send(p, Native950Packets.varcString(MESSAGES_VARCSTR, Native950BankPin.settingsMessage(p)));
        send(p, Native950Packets.varc(STATE_VARC, s.confirm == Confirm.NONE ? varc : varc | CONFIRM_BIT));
    }

    /** Closes whichever PIN screen is open (walking away, Close, another screen). */
    static void close(Player p) {
        Session s = existing(p);
        if (s == null || s.modal == 0) return;
        int iface = s.modal;
        s.modal = 0; s.confirm = Confirm.NONE; s.onUnlock = null; s.entered = 0;
        if (iface == ENTRY && p.getInterfaceManager().getInterfaceParentId(KEYPAD) == ((ENTRY << 16) | KEYPAD_MOUNT)) {
            send(p, Native950Packets.closeSub(ENTRY, KEYPAD_MOUNT)); p.getInterfaceManager().unregisterNativeOpen(KEYPAD);
        }
        if (p.getInterfaceManager().getInterfaceParentId(iface) == ((ROOT << 16) | CENTRAL)) {
            send(p, Native950Packets.closeSub(ROOT, CENTRAL)); p.getInterfaceManager().unregisterNativeOpen(iface);
            send(p, Native950Packets.hideInterface(ROOT, CENTRAL_WRAP, true));
        }
        if (iface == SETTINGS) send(p, Native950Packets.varbitSmall(FROM_BANK_VARBIT, 0));
    }

    static boolean closeModal(Player p) {
        Session s = existing(p);
        if (s == null || s.modal == 0) return false;
        if (System.nanoTime() - s.openedAt < Native950BankHooks.settleNanos) return true;
        close(p); return true;
    }

    static void tick(Player p) {
        Session s = existing(p);
        if (s == null || s.modal == 0) return;
        if (!p.isActive() || p.hasFinished() || p.isDead() || p.getPlane() != s.at.getPlane() || p.getX() != s.at.getX() || p.getY() != s.at.getY()) close(p);
    }

    // ------------------------------------------------------------------ input

    /** IF_BUTTON input on 13 / 759 / 14. */
    static boolean button(Player p, Native950Actions.InterfaceAction a) {
        int iface = a.interfaceId();
        if (iface != ENTRY && iface != KEYPAD && iface != SETTINGS) return false;
        Session s = existing(p);
        if (s == null || s.modal == 0) return true;
        if (iface == SETTINGS) { if (a.componentId() == SETTINGS_CLOSE && s.modal == SETTINGS) close(p); return true; }
        if (s.modal != ENTRY) return true;
        if (iface == ENTRY) { if (a.componentId() == ENTRY_CLOSE && a.option() == 1) cancelEntry(p, s); return true; }
        int c = a.componentId() - KEYPAD_OP_FIRST;
        if (a.option() != 1 || c < 0 || c % KEYPAD_STRIDE != 0 || c / KEYPAD_STRIDE > 9) return true;
        digit(p, s, c / KEYPAD_STRIDE);
        return true;
    }

    /** Pause-button input (client opcode 101) on 13 / 14. */
    static boolean pause(Player p, Native950Actions.DialogueClickAction a) {
        int iface = a.interfaceId(), c = a.componentId();
        if (iface != ENTRY && iface != SETTINGS) return false;
        Session s = existing(p);
        if (s == null || s.modal != iface) return true;
        if (iface == ENTRY) {
            if (c == FORGOT) forgot(p, s);
            return true;
        }
        if (s.confirm != Confirm.NONE) {
            if (c == CONFIRM_YES) confirmed(p, s, true);
            else if (c == CONFIRM_NO) confirmed(p, s, false);
            return true;
        }
        if (c == RETURN_TO_BANK) {
            Runnable back = s.returnToBank;
            close(p);
            if (back != null) back.run();
            return true;
        }
        if (c >= ROW_FIRST && c <= ROW_LAST) row(p, s, c - ROW_FIRST);
        return true;
    }

    private static void digit(Player p, Session s, int d) {
        if (s.entered >= 4) return;
        s.digits[s.entered++] = d;
        if (s.entered < 4) return;
        send(p, Native950Packets.varbitSmall(STAGE_VARBIT, 4)); // "Please wait..."
        int[] entered = s.digits.clone();
        switch (s.purpose) {
            case UNLOCK: {
                String refusal = Native950BankPin.attempt(p, entered);
                if (refusal == null) {
                    Runnable then = s.onUnlock;
                    close(p);
                    String notice = Native950BankPin.takeNotice(p);
                    if (notice != null) p.sendMessage(notice);
                    if (then != null) then.run();
                    return;
                }
                p.sendMessage(refusal);
                if (Native950BankPin.lockout(p) > 0) { close(p); return; }
                restart(p, s);
                return;
            }
            case NEW_FIRST: {
                String invalid = Native950BankPin.invalidNewPin(entered);
                if (invalid != null) { p.sendMessage(invalid + " Please choose another PIN."); restart(p, s); return; }
                s.first = entered; s.purpose = Purpose.NEW_CONFIRM;
                p.sendMessage("Now please enter the same PIN again to confirm it.");
                restart(p, s);
                return;
            }
            default: {
                if (s.first == null || !java.util.Arrays.equals(s.first, entered)) {
                    p.sendMessage("The PINs you entered did not match. Please choose your PIN again.");
                    s.first = null; s.purpose = Purpose.NEW_FIRST; restart(p, s); return;
                }
                String refusal = s.change ? Native950BankPin.change(p, entered) : Native950BankPin.set(p, entered);
                boolean fromBank = s.fromBank; Runnable back = s.returnToBank;
                close(p);
                if (refusal != null) p.sendMessage(refusal);
                else if (s.change) p.sendMessage("Your Bank PIN has been changed.");
                else p.sendMessage("Your Bank PIN has been set. It will become active " + Native950BankPin.until(Native950BankPin.state(p).effectiveAt)
                        + "; until then you can cancel it from your Bank PIN settings.");
                openSettings(p, fromBank, back);
            }
        }
    }

    /** Next attempt: back to the FIRST digit with a freshly shuffled pad. */
    private static void restart(Player p, Session s) {
        s.entered = 0;
        send(p, Native950Packets.varbitSmall(STAGE_VARBIT, 0));
        send(p, Native950Packets.runClientScript(SHUFFLE_SCRIPT, 1));
    }

    private static void cancelEntry(Player p, Session s) {
        boolean back = s.purpose != Purpose.UNLOCK;
        boolean fromBank = s.fromBank; Runnable ret = s.returnToBank;
        close(p);
        if (back) openSettings(p, fromBank, ret);
    }

    /** 13:10 "I don't know it.": the PIN is deleted once the recovery delay has passed (wiki "Bank PIN"). */
    private static void forgot(Player p, Session s) {
        if (s.purpose != Purpose.UNLOCK) { cancelEntry(p, s); return; }
        close(p);
        int status = Native950BankPin.status(p);
        if (status == Native950BankPin.PENDING_DELETE) {
            p.sendMessage("Your Bank PIN is already due to be deleted " + Native950BankPin.until(Native950BankPin.state(p).effectiveAt)
                    + ". Until then you can still use a deposit box.");
            return;
        }
        String refusal = Native950BankPin.requestDeletion(p);
        if (refusal != null) { p.sendMessage(refusal); return; }
        p.sendMessage("Your Bank PIN will be deleted " + Native950BankPin.until(Native950BankPin.state(p).effectiveAt)
                + ". You can cancel this from your Bank PIN settings if you remember it; until then you can still use a deposit box.");
    }

    private static void row(Player p, Session s, int row) {
        int status = Native950BankPin.status(p);
        switch (status) {
            case Native950BankPin.NONE:
                if (row == 0) { s.change = false; openEntry(p, Purpose.NEW_FIRST, null); }
                else if (row == 1) ask(p, s, Confirm.DELAY);
                return;
            case Native950BankPin.ACTIVE:
            case Native950BankPin.PENDING_DELETE:
                if (row == 0) { s.change = true; openEntry(p, Purpose.NEW_FIRST, null); }
                else if (row == 1) ask(p, s, status == Native950BankPin.ACTIVE ? Confirm.DELETE : Confirm.CANCEL_DELETION);
                else if (row == 2) ask(p, s, Confirm.DELAY);
                return;
            case Native950BankPin.PENDING_SET:
                if (row == 0) ask(p, s, Confirm.CANCEL_NEW);
                return;
            default:
        }
    }

    private static void ask(Player p, Session s, Confirm what) {
        s.confirm = what;
        int delay = Native950BankPin.delayDays(p);
        String question;
        switch (what) {
            case DELETE: question = "Are you sure you want to delete your PIN? It will be deleted after your " + delay + " day recovery delay."; break;
            case CANCEL_DELETION: question = "Do you want to cancel the deletion of your PIN and keep it?"; break;
            case CANCEL_NEW: question = "Are you sure you want to cancel your new PIN?"; break;
            default: question = "Change your recovery delay from " + delay + " days to " + (delay == 7 ? 3 : 7) + " days?";
        }
        send(p, Native950Packets.interfaceText(SETTINGS, CONFIRM_TEXT, question));
        send(p, Native950Packets.interfaceText(SETTINGS, CONFIRM_YES_LABEL, "Yes"));
        send(p, Native950Packets.interfaceText(SETTINGS, CONFIRM_NO_LABEL, "No"));
        publishSettings(p, s);
    }

    private static void confirmed(Player p, Session s, boolean yes) {
        Confirm what = s.confirm;
        s.confirm = Confirm.NONE;
        if (yes) {
            String refusal = null, done = null;
            switch (what) {
                case DELETE:
                    refusal = Native950BankPin.requestDeletion(p);
                    done = "Your Bank PIN will be deleted " + Native950BankPin.until(Native950BankPin.state(p).effectiveAt) + ".";
                    break;
                case CANCEL_DELETION: refusal = Native950BankPin.cancelPending(p); done = "Your Bank PIN will not be deleted."; break;
                case CANCEL_NEW: refusal = Native950BankPin.cancelPending(p); done = "Your new Bank PIN has been cancelled."; break;
                case DELAY: done = "Your recovery delay is now " + Native950BankPin.toggleDelay(p) + " days."; break;
                default:
            }
            p.sendMessage(refusal != null ? refusal : done);
        }
        publishSettings(p, s);
    }
}
