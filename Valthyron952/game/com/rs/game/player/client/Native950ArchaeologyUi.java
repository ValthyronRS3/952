package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

/**
 * BIG8 PASS 2 Archaeology: the one owner of the Archaeology retail windows mounted in the central modal host
 * (1477:736 inside the 1477:733 wrapper, sized by script 11145 exactly like the lodestone network). Each window is a
 * {@link Screen}: the cache's own scripts draw it from the varps/varbits the screen publishes, and the server only
 * receives the buttons the screen enables with IF_SETEVENTS. Screens: relic powers 691, collections 656, artefact information 694, research 693,
 * dig sites map 667, certificate of qualification 664.
 *
 * <p>Shared-file seams (Native950Interactions, one marked line each): {@link #handle} from the interface-button router,
 * {@link #closeModal} from CLOSE_MODAL (with the same 1.5 s settle grace as the shop and material catalogue), and
 * {@link #tick} from afterMovement (a replaced or unmounted window forgets its state).</p>
 */
public final class Native950ArchaeologyUi {
    static final int ROOT = 1477, HOST = 736, WRAPPER = 733;
    private static final Object KEY = new Object();

    /** One retail window. */
    interface Screen {
        int face();
        int width();
        int height();
        /** Varps/varbits/events the window reads; called on open and after every change. */
        void publish(Player p, View v);
        /** An enabled button of this window; return true when consumed. */
        boolean button(Player p, View v, Native950Actions.InterfaceAction a);
        /** The window's own close component (op 1), -1 when it has none. */
        int closeComponent();
        default void tick(Player p, View v) { }
        /** Mount point: the central modal (735 in wrapper 732) or the large panel (730 in wrapper 728, like the boss log). */
        default int host() { return HOST; }
        default int wrapper() { return WRAPPER; }
    }

    /** Per-player open-window state; screens keep their selection here. */
    static final class View {
        final Screen screen; final Channel channel; final long opened;
        int selected = -1, selectedSlot = -1, tab = 0, page = 0;
        Object data;
        View(Player p, Screen s) { screen = s; channel = p.getRealChannel(); opened = com.rs.utils.Utils.currentTimeMillis(); }
        void write(Object packet) { if (channel != null && channel.isActive()) channel.write(packet); }
    }

    private Native950ArchaeologyUi() { }

    static View view(Player p) { Object v = p == null ? null : p.getTemporaryAttributtes().get(KEY); return v instanceof View ? (View) v : null; }
    static boolean live(Player p) {
        return p != null && p.isNative950() && p.isActive() && !p.hasFinished() && !p.isDead() && p.getRealChannel() != null && p.getRealChannel().isActive();
    }
    public static boolean isOpen(Player p, int face) {
        View v = view(p);
        return v != null && v.screen.face() == face && live(p) && v.channel == p.getRealChannel()
                && p.getInterfaceManager().getInterfaceParentId(face) == (ROOT << 16 | v.screen.host());
    }
    /** Mounts {@code s}; false (and nothing sent) when the player has no live native client. */
    static boolean open(Player p, Screen s) {
        if (!live(p)) return false;
        Native950MaterialTransfer.close(p); Native950ArchaeologyStorageUi.close(p); close(p);
        View v = new View(p, s); p.getTemporaryAttributtes().put(KEY, v);
        p.resetWalkSteps(); p.setRouteEvent(null);
        if (s.host() == HOST) {
            v.write(Native950Packets.runClientScript(11145, s.width(), s.height() + 16, 0, 0, ROOT << 16 | WRAPPER));
            v.write(Native950Packets.runClientScript(11145, s.width(), s.height(), 0, 0, ROOT << 16 | HOST));
        } else v.write(Native950Packets.runClientScript(11145, s.width(), s.height(), 0, 0, ROOT << 16 | s.wrapper())); // mounting onto the wrapper itself breaks frame sizing (see Native950Beasts)
        v.write(Native950Packets.openSub(ROOT, s.host(), s.face(), s.host() != HOST));
        p.getInterfaceManager().registerNativeOpen(s.face(), ROOT, s.host());
        v.write(Native950Packets.hideInterface(ROOT, s.wrapper(), false));
        if (s.closeComponent() >= 0) v.write(Native950Packets.interfaceEvents(s.face(), s.closeComponent(), -1, -1, 2));
        s.publish(p, v);
        v.write(Native950Packets.runClientScript(1364));
        return true;
    }
    /** Retire only the expected controller when another feature replaced the same face. */
    static void forget(Player p, Screen expected) { View v = view(p); if (v != null && v.screen == expected) p.getTemporaryAttributtes().remove(KEY); }
    public static void close(Player p) {
        View v = view(p);
        if (v == null) return;
        p.getTemporaryAttributtes().remove(KEY);
        boolean mounted = v.channel == p.getRealChannel() && v.channel != null && v.channel.isActive()
                && p.getInterfaceManager().getInterfaceParentId(v.screen.face()) == (ROOT << 16 | v.screen.host());
        if (!mounted) return;
        p.getInterfaceManager().unregisterNativeOpen(v.screen.face());
        v.write(Native950Packets.closeSub(ROOT, v.screen.host()));
        v.write(Native950Packets.hideInterface(ROOT, v.screen.wrapper(), true));
        if (v.screen.host() == HOST) {
            v.write(Native950Packets.runClientScript(11145, 512, 352, 0, 0, ROOT << 16 | WRAPPER));
            v.write(Native950Packets.runClientScript(8389));
        }
        v.write(Native950Packets.runClientScript(1364));
    }
    /** Interface-button seam: true when an Archaeology window consumed the click (forged clicks on a closed window too). */
    public static boolean handle(Player p, Native950Actions.InterfaceAction a) {
        View v = view(p);
        if (v == null || a.interfaceId() != v.screen.face()) return false;
        if (!isOpen(p, v.screen.face())) { close(p); return true; }
        if (a.componentId() == v.screen.closeComponent()) { close(p); return true; }
        v.screen.button(p, v, a);
        return true;
    }
    /** CLOSE_MODAL seam: the client's own settle echo right after an open is ignored (see the shop / catalogue). */
    public static boolean closeModal(Player p) {
        View v = view(p);
        if (v == null) return false;
        if (!isOpen(p, v.screen.face())) { close(p); return false; }
        if (com.rs.utils.Utils.currentTimeMillis() - v.opened >= 1500) close(p);
        return true;
    }
    /** Per-tick seam: a window the client or another feature replaced forgets its state. */
    public static void tick(Player p) {
        View v = view(p);
        if (v != null && !isOpen(p, v.screen.face())) p.getTemporaryAttributtes().remove(KEY);
        else if (v != null) v.screen.tick(p, v);
        if (p == null || !p.isNative950()) return;
        if (p.getTemporaryAttributtes().get(SYNCED) == null) {
            // Once per session: the vars other Archaeology windows and the map's multilocs read (relics, research, studied scenery).
            p.getTemporaryAttributtes().put(SYNCED, Boolean.TRUE);
            try { Native950ArchaeologyRelics.refresh(p); Native950ArchaeologyRelicsUi.sync(p); Native950ArchaeologyResearch.syncStudied(p); Native950ArchaeologyMysteries.login(p); Native950ArchaeologyResearchUi.sync(p); } catch (RuntimeException unavailable) { }
        }
        Native950ArchaeologyFixate.sync(p);
        varbit(p, Native950ArchaeologyResearchData.WRITING_VARBIT, Native950ArchaeologyBoosts.fullMaster(p) ? 1 : 0); // strange writing shows in the master outfit
    }
    private static final Object SYNCED = new Object();
    /** Re-publishes the open window of this face after a state change. */
    static void refresh(Player p, int face) { View v = view(p); if (v != null && isOpen(p, face)) v.screen.publish(p, v); }

    /*
     * Vars are written straight to the native channel (VARP_LARGE), like the boss log, Beasts and the action bar: the
     * 947 binding table behind VarsManager.sendVar drops every Archaeology varp (9212/9213 collections, 9297-9300 and
     * 11740-11741 research, 9308-9314/11743/12086 relics) as "not bound in the 947 table". The server copy is kept in
     * VarsManager; the client copy is tracked per channel so a relog re-sends and an unchanged value is not repeated.
     * A varbit publishes its whole base varp (domain 0 only), which also carries any sibling bits set elsewhere.
     */
    private static final Object SENT = new Object();
    private static final class Sent { final Channel channel; final java.util.Map<Integer, Integer> values = new java.util.HashMap<>(); final java.util.Map<Integer, Long> longs = new java.util.HashMap<>(); Sent(Channel c) { channel = c; } }
    /** The next publish of every varp is sent again, even if the value is unchanged. */
    static void forgetSent(Player p) { if (p != null) p.getTemporaryAttributtes().remove(SENT); }
    static void varp(Player p, int id, int value) {
        try { p.getVarsManager().setVar(id, value); } catch (RuntimeException noStore) { return; }
        publish(p, id, p.getVarsManager().getValue(id));
    }
    static void varbit(Player p, int id, int value) {
        com.rs.cache.loaders.VarBitDefinitions d;
        try { d = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(id); p.getVarsManager().setVarBit(id, value); } catch (RuntimeException noStore) { return; }
        if (d == null || d.baseVar < 0 || d.varDomain != 0) return;
        publish(p, d.baseVar, p.getVarsManager().getValue(d.baseVar));
    }
    /**
     * A varp the cache declares 64-bit (type 110). The client keeps the type of the value it was sent, and a
     * script reading an int-sent long varp aborts the client. VarsManager keeps the low 32 bits.
     */
    static void varpLong(Player p, int id, long value) {
        try { p.getVarsManager().setVar(id, (int) value); } catch (RuntimeException noStore) { return; }
        Sent s = sent(p);
        if (s == null) return;
        Long before = s.longs.put(id, value);
        if (before != null && before == value) return;
        s.channel.write(Native950Packets.varpLong(id, value));
        Native950Leagues.varpSent(p, id);
    }
    private static Sent sent(Player p) {
        Channel c = p == null ? null : p.getRealChannel();
        if (c == null || !c.isActive() || !p.isNative950()) return null;
        Object o = p.getTemporaryAttributtes().get(SENT);
        Sent s = o instanceof Sent && ((Sent) o).channel == c ? (Sent) o : null;
        if (s == null) { s = new Sent(c); p.getTemporaryAttributtes().put(SENT, s); }
        return s;
    }
    private static void publish(Player p, int varp, int value) {
        Sent s = sent(p);
        if (s == null) return;
        Channel c = s.channel;
        Integer before = s.values.put(varp, value);
        if (before != null && before == value) return;
        c.write(Native950Packets.varp(varp, value));
        Native950Leagues.varpSent(p, varp);
        // Interface 1431 rebuilds its gem from these varps, and that script always picks the red one.
        if (varp == 12314 || varp == 3680 || varp == 3814 || varp == 3711 || varp == 4334 || varp == 6501)
            Native950Leagues.ribbonLater(p);
    }
}
