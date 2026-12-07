package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * av-araxxor (BOSS AV pass): the retail Araxxor encounter interface <b>1515</b>, per battle member. Evidence (pinned in
 * {@code bosses/araxxor/hud-pins.properties}, decoded with {@code Valthyron952/tools/verify_950_components.py} and
 * {@code temp/big8p2/data/cs2scan.py}):
 * <ul>
 *   <li><b>Darkness</b>: 1515:12 is a filled full-size rectangle whose {@code varcTransmit} is [4280] with
 *       {@code onVarcTransmit} 10096: varc 4280 = 1 starts timer 10097 fading its transparency to 75 (dark), any other
 *       value fades it back to 255. The server only writes varc 4280.</li>
 *   <li><b>Dodge</b>: 1515:31..34 carry the cache ops "Dodge-Right", "Dodge-Left", "Dodge-Down", "Dodge-Up" (option mask 2,
 *       keyboard keys 97/96/99/98 = the arrow keys) with arrow sprites 22097/21194/18782/23779; their layer 1515:16 is
 *       shown by script 10098(0) and hidden by 10098(1). A click or an arrow key arrives as IF_BUTTON op 1.</li>
 *   <li><b>Path bar</b>: 1515:18 (hidden in the cache) holds 1515:20, onLoad 10102; script 10104(mode) picks the bar:
 *       mode &gt; 0 = "Burn: n%" counting down {@code mode} seconds (orange), -1 = "Acidity level: n%" from varc 4274
 *       (green), -1337 = "Wall health: n%" from varc 4275 (blue); 10105 redraws it from those varcs every client cycle.</li>
 *   <li><b>Buff row</b>: 1515:19 with icons 1515:21 (sprite 12332), 23 (12324), 24 (12315); their mouse-over tooltip
 *       10109 prints "Spider minions will back up their leader: N left." (varc 4276), "N acid is in the pool and should be
 *       dealt with via absorption." (varc 4277) and "Spider minons on the roof can still heal Araxxor for N health
 *       points." (varc 4278). Its onLoad (10093 on 1515:13) hides 16, 18, 21, 23 and 24 and shows 19.</li>
 *   <li><b>Where it mounts</b>: through the shared foundation, {@code Native950BossPresentation.overlay(p, 1515, open)}
 *       (an IFACE row): the HUD Overlays slot, enum 7716 key 1005 -&gt; struct 21302 ("HUD Overlays", 3503 = wrapper
 *       1477:637, 3505 = attach 1477:639) - the slot the 910 engine calls MINIGAME_HUD. INFERRED: the 910 Araxxor used a
 *       full-screen overlay slot the 950 frame no longer names (LIVE check 1 in the report).</li>
 * </ul>
 * Only battle members are ever written to (the foundation refuses anyone else); every write is skipped when the player's
 * transport is not attached. The foundation also closes the overlay when a player stops being a member of the battle.
 */
final class Native950BAraxxorHud {
    static final int IFACE = 1515, ROOT = 1477, ATTACH = 640, WRAP = 638;
    static final int DARK_VARC = 4280, ACID_VARC = 4274, WALL_VARC = 4275, SPIDERS_VARC = 4276, POOL_VARC = 4277, ROOF_VARC = 4278;
    static final int DODGE_SCRIPT = 10098, BAR_SCRIPT = 10104, BAR_ACID = -1, BAR_WALL = -1337;
    static final int DODGE_LAYER = 16, BAR = 18, BUFF_ROW = 19, SPIDERS_ICON = 21, POOL_ICON = 23, ROOF_ICON = 24;
    /** Components in chargeDirection order: 0 right, 1 left, 2 down, 3 up (the cache ops Dodge-Right/-Left/-Down/-Up). */
    static final int[] DODGE = {31, 32, 33, 34};
    static final String PINS = "/native950/bosses/araxxor/hud-pins.properties";

    private static final class State {
        boolean dark, dodge, barShown; int barMode = Integer.MIN_VALUE;
        final Map<Integer, Integer> varcs = new java.util.HashMap<Integer, Integer>();
        final Map<Integer, Boolean> hidden = new java.util.HashMap<Integer, Boolean>();
    }
    private static final Map<Player, State> OPEN = new WeakHashMap<Player, State>();

    private Native950BAraxxorHud() { }

    static void verify() { Native950QuestPinFile.verify(PINS); }

    /** This player's 1515 state while the foundation still has 1515 mounted for them; stale state is dropped. */
    private static State state(Player p) {
        State s = p == null ? null : OPEN.get(p);
        if (s != null && Native950BossHud.shownOverlay(p) != IFACE) { OPEN.remove(p); s = null; }
        return s;
    }
    static synchronized boolean isOpen(Player p) { return state(p) != null; }

    private static boolean write(Player p, Native950Packets.Packet... packets) {
        if (p == null || !p.isNative950() || p.getRealChannel() == null || !Native950PacketDispatcher.isTransportAttached(p.getRealChannel())) return false;
        for (Native950Packets.Packet packet : packets) p.getRealChannel().write(packet);
        return true;
    }

    /** Mounts 1515 in the HUD Overlays slot (foundation overlay) with the darkness cleared (idempotent). */
    static synchronized void open(Player p) {
        if (p == null || state(p) != null) return;
        if (!write(p, Native950Packets.varc(DARK_VARC, 0))) return;
        Native950BossPresentation.overlay(p, IFACE, true);
        if (Native950BossHud.shownOverlay(p) != IFACE) return;
        State s = new State(); s.varcs.put(DARK_VARC, 0); OPEN.put(p, s);
    }

    /** Clears the darkness and removes 1515 (idempotent). */
    static synchronized void close(Player p) {
        State s = p == null ? null : OPEN.remove(p);
        if (s == null) return;
        write(p, Native950Packets.varc(DARK_VARC, 0));
        if (Native950BossHud.shownOverlay(p) == IFACE) Native950BossPresentation.overlay(p, IFACE, false);
    }

    static synchronized void darkness(Player p, boolean on) {
        State s = state(p); if (s == null || s.dark == on) return;
        if (write(p, Native950Packets.varc(DARK_VARC, on ? 1 : 0))) { s.dark = on; s.varcs.put(DARK_VARC, on ? 1 : 0); }
    }

    static synchronized void dodge(Player p, boolean show) {
        State s = state(p); if (s == null || s.dodge == show) return;
        if (write(p, Native950Packets.runClientScript(DODGE_SCRIPT, show ? 0 : 1))) s.dodge = show;
    }

    /** Shows the path bar in {@code mode} (seconds of burn, {@link #BAR_ACID} or {@link #BAR_WALL}) or hides it. */
    static synchronized void bar(Player p, int mode, boolean shown) {
        State s = state(p); if (s == null) return;
        if (shown && s.barMode != mode && write(p, Native950Packets.runClientScript(BAR_SCRIPT, mode))) s.barMode = mode;
        if (s.barShown != shown && write(p, Native950Packets.hideInterface(IFACE, BAR, !shown))) s.barShown = shown;
    }

    static synchronized void varc(Player p, int id, int value) {
        State s = state(p); if (s == null) return;
        Integer old = s.varcs.get(id); if (old != null && old == value) return;
        if (write(p, Native950Packets.varc(id, value))) s.varcs.put(id, value);
    }

    static synchronized void icon(Player p, int component, boolean shown) {
        State s = state(p); if (s == null) return;
        Boolean was = s.hidden.get(component); if (was != null && was == !shown) return;
        if (write(p, Native950Packets.hideInterface(IFACE, component, !shown))) s.hidden.put(component, !shown);
    }

    static synchronized boolean dark(Player p) { State s = state(p); return s != null && s.dark; }
    static synchronized boolean dodgeShown(Player p) { State s = state(p); return s != null && s.dodge; }

    /** The charge direction (0 right, 1 left, 2 down, 3 up) a 1515 dodge click names, or -1. */
    static int dodgeDirection(Player p, Native950Actions.InterfaceAction a) {
        if (a == null || a.interfaceId() != IFACE || a.option() != 1 || !isOpen(p)) return -1;
        for (int i = 0; i < DODGE.length; i++) if (DODGE[i] == a.componentId()) return i;
        return -1;
    }
}
