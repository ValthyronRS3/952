package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/**
 * SKILLS15 coordinator: the retail Make-X progress window (interface 1251) that RS3 shows for every production run
 * (fletching, cooking, crafting, smithing, herblore, ...). It was never opened by the native server before this pass:
 * the Make-X choose window 1370/1371 closed and the run happened "blind".
 *
 * <p>Protocol, derived from the 950 client scripts bound to 1251 (pinned in {@code production-progress-950.properties}):
 * <ul>
 * <li>varp 1175 = the product item id (script 7092 draws its icon and name; -1/0 = nothing);</li>
 * <li>varc 2228 = total items of the run, varc 2229 = items remaining (script 7095 draws "made/total" as
 *     {@code (2228 - 2229) + "/" + 2228} and the bar as {@code (2228 - 2229) * 100 / 2228}; 2229 below zero or 2228 == 0
 *     switches the Cancel button to Done via 7098);</li>
 * <li>varc 5831 - varc 2227 = game ticks per item (7095: seconds left = {@code (5831 - 2227) * 30 * 2229 / 50}, 30 client
 *     cycles per tick, 50 cycles per second); the server publishes 5831 = ticks per item and 2227 = 0;</li>
 * <li>varp 1176 / 1177 = experience gained so far in tenths, primary and secondary skill (7101/7102 print them with one
 *     decimal next to the tools icon 207; component 6 for 1177 is hidden until a second skill pays).</li>
 * <li>Cancel 1251:32, Done 1251:34 and the frame's Close 1251:38 are op1 buttons (7096 -> 7098 client side); the server
 *     stops the production action and closes the window on any of them.</li>
 * </ul>
 * The window is mounted in the same central host as the Make-X window (root 1477, host 736) and is walkable: moving,
 * another action or logout closes it through {@link Native950ProductionAction#stop}.
 */
final class Native950ProductionProgress {
    static final int WINDOW = 1251, CANCEL = 32, DONE = 34, CLOSE = 38;
    static final int PRODUCT_VARP = 1175, XP_VARP = 1176, XP2_VARP = 1177;
    static final int TOTAL_VARC = 2228, REMAINING_VARC = 2229, TICKS_VARC = 5831, TICK_OFFSET_VARC = 2227;
    private static final Object KEY = new Object();
    private static Object verifiedStore;

    private Native950ProductionProgress() { }

    static synchronized void verify() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("Native Make-X progress requires the paired 950 cache");
        if (verifiedStore == Cache.STORE) return;
        Properties pins = new Properties();
        try (InputStream input = Native950ProductionProgress.class.getResourceAsStream("/native950/production-progress-950.properties")) {
            if (input == null) throw new IllegalStateException("Missing 950 Make-X progress bindings");
            pins.load(input);
            int checked = 0;
            for (String key : pins.stringPropertyNames()) if (key.startsWith("pin.")) {
                String[] parts = key.split("\\.");
                int index = Integer.parseInt(parts[1]), group = Integer.parseInt(parts[2]), file = Integer.parseInt(parts[3]);
                byte[] raw = Cache.STORE.getIndexes()[index].getFile(group, file);
                if (raw == null) throw new IllegalStateException("Missing 950 Make-X progress binding " + key);
                StringBuilder hash = new StringBuilder();
                for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
                if (!hash.toString().equals(pins.getProperty(key))) throw new IllegalStateException("Changed 950 Make-X progress binding " + key);
                checked++;
            }
            if (checked < 50) throw new IllegalStateException("Make-X progress pins incomplete: " + checked);
            verifiedStore = Cache.STORE;
        } catch (java.io.IOException | java.security.NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }

    /** The run this player's window shows, or null. */
    static Native950ProductionAction shown(Player player) {
        Object o = player == null ? null : player.getTemporaryAttributtes().get(KEY);
        if (!(o instanceof Native950ProductionAction)) return null;
        Native950ProductionAction shown = (Native950ProductionAction) o;
        // Self-healing: a run that ended without its stop() (replaced outside the ActionManager) must not keep the window.
        com.rs.game.player.actions.Action current = player.getActionManager().getAction();
        if (current != null && current != shown) { player.getTemporaryAttributtes().remove(KEY); close(player, null, shown); return null; }
        return shown;
    }

    private static Channel channel(Player player) {
        if (player == null || !player.isNative950() || player.hasFinished()) return null;
        Channel channel = player.getRealChannel();
        return Native950PacketDispatcher.isTransportAttached(channel) ? channel : null;
    }

    /** Opens the window for a run of {@code total} items of {@code product} taking {@code ticksPerItem} game ticks each. */
    static boolean open(Player player, Native950ProductionAction owner, int product, int total, int ticksPerItem) {
        Channel channel = channel(player);
        if (channel == null || owner == null || total < 1) return false;
        verify();
        Native950ProductionAction previous = shown(player);
        if (previous != null && previous != owner) close(player, previous);
        player.getTemporaryAttributtes().put(KEY, owner);
        channel.write(Native950Packets.varp(PRODUCT_VARP, product > 0 ? product : -1));
        channel.write(Native950Packets.varp(XP_VARP, 0));
        channel.write(Native950Packets.varp(XP2_VARP, 0));
        channel.write(Native950Packets.varc(TICK_OFFSET_VARC, 0));
        channel.write(Native950Packets.varc(TICKS_VARC, Math.max(1, ticksPerItem)));
        channel.write(Native950Packets.varc(TOTAL_VARC, total));
        channel.write(Native950Packets.varc(REMAINING_VARC, total));
        int root = Native950ProductionInterface.ROOT, host = Native950ProductionInterface.HOST, wrapper = Native950ProductionInterface.WRAPPER;
        channel.write(Native950Packets.runClientScript(11145, 512, 352, 0, 0, (root << 16) | wrapper));
        channel.write(Native950Packets.runClientScript(11145, 512, 334, 0, 0, (root << 16) | host));
        channel.write(Native950Packets.openSub(root, host, WINDOW, true));
        player.getInterfaceManager().registerNativeOpen(WINDOW, root, host);
        channel.write(Native950Packets.hideInterface(root, wrapper, false));
        channel.write(Native950Packets.interfaceEvents(WINDOW, CANCEL, -1, -1, 2));
        channel.write(Native950Packets.interfaceEvents(WINDOW, DONE, -1, -1, 2));
        channel.write(Native950Packets.interfaceEvents(WINDOW, CLOSE, -1, -1, 2));
        channel.write(Native950Packets.runClientScript(1364));
        return true;
    }

    /** After each product: items remaining and the experience gained so far (tenths), per skill. */
    static void progress(Player player, Native950ProductionAction owner, int remaining, double xpGained, double secondaryXpGained) {
        Channel channel = channel(player);
        if (channel == null || shown(player) != owner) return;
        channel.write(Native950Packets.varc(REMAINING_VARC, Math.max(0, remaining)));
        channel.write(Native950Packets.varp(XP_VARP, tenths(xpGained)));
        channel.write(Native950Packets.varp(XP2_VARP, tenths(secondaryXpGained)));
    }

    static int tenths(double xp) { return xp <= 0 || !Double.isFinite(xp) ? 0 : (int) Math.min(Integer.MAX_VALUE, Math.round(xp * 10.0)); }

    /** Closes the window if {@code owner} (or any run when null) is the one shown. */
    static void close(Player player, Native950ProductionAction owner) {
        Object o = player == null ? null : player.getTemporaryAttributtes().get(KEY);
        Native950ProductionAction current = o instanceof Native950ProductionAction ? (Native950ProductionAction) o : null;
        if (current == null || (owner != null && current != owner)) return;
        player.getTemporaryAttributtes().remove(KEY);
        close(player, owner, current);
    }

    private static void close(Player player, Native950ProductionAction owner, Native950ProductionAction current) {
        Channel channel = channel(player);
        if (channel == null) return;
        int root = Native950ProductionInterface.ROOT, host = Native950ProductionInterface.HOST, wrapper = Native950ProductionInterface.WRAPPER;
        channel.write(Native950Packets.closeSub(root, host));
        player.getInterfaceManager().unregisterNativeOpen(WINDOW);
        channel.write(Native950Packets.hideInterface(root, wrapper, true));
        channel.write(Native950Packets.varc(REMAINING_VARC, -1));
        channel.write(Native950Packets.varc(TOTAL_VARC, 0));
        channel.write(Native950Packets.varp(PRODUCT_VARP, -1));
        channel.write(Native950Packets.runClientScript(11145, 512, 352, 0, 0, (root << 16) | wrapper));
        channel.write(Native950Packets.runClientScript(8389));
        channel.write(Native950Packets.runClientScript(1364));
    }

    /** Cancel / Done / Close on the window: stop the run it shows. Returns true when the click was the window's. */
    static boolean handle(Player player, Native950Actions.InterfaceAction action) {
        if (action == null || action.interfaceId() != WINDOW) return false;
        int component = action.componentId();
        if (component != CANCEL && component != DONE && component != CLOSE) return true;
        Native950ProductionAction current = shown(player);
        if (current != null && player.getActionManager().getAction() == current) player.getActionManager().forceStop();
        else close(player, null);
        return true;
    }
}
