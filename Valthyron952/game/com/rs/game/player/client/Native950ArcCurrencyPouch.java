package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * big8 PASS 2 (arc): the currency pouch window, so chimes, taijitu and uncharted isle supplies show where the wiki
 * says they live ("automatically added into the currency pouch and cannot be taken out", <i>Chimes</i>).
 *
 * <p><b>Cache evidence.</b> The backpack icon strip 1473:9 expands enum 5136; its actor whose DB row is <b>1013</b>
 * ("Currencies", tooltip "Select this to open your Currency Pouch.") authors two ops: "Check Currency Pouch" (server
 * flag 0 - client-local) and "View All Currency" (flag 1 - sent to the server). Nothing armed that actor, so it was
 * rendered and inert. The window is interface <b>1790</b> (tabs Standard / Distractions and Diversions / Minigames /
 * Premium / Seasonal switched client-side by script 3525; cells built by script 3523 from the currency DB rows, each
 * balance read by script 14966 currency_pouch_value_get): chimes = varp 6528, taijitu = varp 6529, uncharted isle
 * supplies = varbit 33126 - all published by {@link Native950ArcVars}. Close is 1790:18 (op "Close", onOp 29).
 *
 * <p>The strip slot is derived as {@link Native950MoneyPouchUi#packSlot} does for the money pouch: the actor is
 * whichever enum-5136 row is DB row 1013, child 1 (the clickable background). This file only opens and closes the
 * window; every other feature's currency appears in it as soon as that feature publishes its own varp.
 */
final class Native950ArcCurrencyPouch {
    static final int STRIP_INTERFACE = 1473, STRIP_COMPONENT = 9, CURRENCIES_ROW = 1013;
    static final int INTERFACE = 1790, ROOT = 1477, HOST = 736, WRAPPER = 733, CLOSE = 18;
    static final int OP_CHECK = 1, OP_VIEW_ALL = 2, EVENT_MASK = (1 << OP_CHECK) | (1 << OP_VIEW_ALL);

    private static final Map<Player, Long> OPEN = new WeakHashMap<>();

    private Native950ArcCurrencyPouch() { }

    /** The enum-5136 actor whose row is 1013, packed as the strip's wire slot; -1 when this cache has none. */
    static int slot() {
        try {
            if (Cache.STORE == null) return -1;
            ClientScriptMap strip = ClientScriptMap.getMap(Native950MoneyPouchUi.STRIP_ENUM);
            if (strip == null) return -1;
            for (int actor = 0; actor < 32; actor++) {
                Object row = strip.getValue(actor);
                if (row instanceof Integer && (Integer) row == CURRENCIES_ROW) return Native950MoneyPouchUi.packSlot(actor, 1);
            }
        } catch (RuntimeException unreadable) { return -1; }
        return -1;
    }

    /** At login: the Currencies actor's two ops submit clicks. */
    static void arm(Player p) {
        Channel c = p == null ? null : p.getRealChannel();
        int slot = slot();
        if (c == null || slot < 0) return;
        c.write(Native950Packets.interfaceEvents(STRIP_INTERFACE, STRIP_COMPONENT, slot, slot, EVENT_MASK));
    }

    static boolean isOpen(Player p) {
        return OPEN.containsKey(p) && p.getInterfaceManager().getInterfaceParentId(INTERFACE) == ((ROOT << 16) | HOST);
    }

    static boolean open(Player p) {
        Channel c = p.getRealChannel();
        if (c == null) return false;
        close(p);
        Native950ArcVars.publish(p, true);
        c.write(Native950Packets.runClientScript(11145, 550, 416, 0, 0, (ROOT << 16) | WRAPPER));
        c.write(Native950Packets.runClientScript(11145, 550, 400, 0, 0, (ROOT << 16) | HOST));
        c.write(Native950Packets.openSub(ROOT, HOST, INTERFACE, false));
        p.getInterfaceManager().registerNativeOpen(INTERFACE, ROOT, HOST);
        c.write(Native950Packets.hideInterface(ROOT, WRAPPER, false));
        // Repeat the cache-authored frame setup with the explicit central-window slot.
        // Its onLoad uses -1 (infer slot); that does not reliably build chrome on a server-mounted screen.
        c.write(Native950Packets.runClientScript(8420, (INTERFACE << 16) | 1, (INTERFACE << 16) | 17,
                (INTERFACE << 16) | 2, (INTERFACE << 16) | CLOSE, "Currencies", 21218, 1007));
        c.write(Native950Packets.interfaceEvents(INTERFACE, CLOSE, -1, -1, 2));
        c.write(Native950Packets.runClientScript(1364));
        OPEN.put(p, System.nanoTime());
        Native950CurrencyPouch.opened(p); // CURRENCYPOUCH: balances, favourites and armed cells
        return true;
    }

    static void close(Player p) {
        if (OPEN.remove(p) == null) return;
        Native950CurrencyPouchInput.cancel(p);
        Channel c = p.getRealChannel();
        if (c != null && p.getInterfaceManager().getInterfaceParentId(INTERFACE) == ((ROOT << 16) | HOST)) {
            c.write(Native950Packets.closeSub(ROOT, HOST));
            c.write(Native950Packets.hideInterface(ROOT, WRAPPER, true));
            c.write(Native950Packets.runClientScript(11145, 512, 352, 0, 0, (ROOT << 16) | WRAPPER));
            c.write(Native950Packets.runClientScript(8389));
            c.write(Native950Packets.runClientScript(1364));
        }
        p.getInterfaceManager().unregisterNativeOpen(INTERFACE);
    }

    static boolean closeModal(Player p) { return closeModal(p, System.nanoTime()); }
    static boolean closeModal(Player p, long now) {
        Long opened = OPEN.get(p);
        if (opened == null || !isOpen(p)) return false;
        // Replacing an old central window can echo CLOSE_MODAL while this one settles.
        if (now - opened >= 1_500_000_000L) close(p);
        return true;
    }

    /** The strip's Currencies actor and the window's own Close. */
    static boolean button(Player p, Native950Actions.InterfaceAction a) {
        if (a == null) return false;
        if (a.interfaceId() == STRIP_INTERFACE && a.componentId() == STRIP_COMPONENT) {
            int slot = slot();
            if (slot < 0 || a.slot() != slot || a.itemId() != -1) return false;
            // CURRENCYPOUCH: "Check Currency Pouch" is client-local (DB row 1013 op flag 0; scripts 9906 -> 5388 toggle the
            // backpack popup 1473:12). Only "View All Currency" opens the full window; a Check that still arrives refreshes data.
            if (a.option() == OP_VIEW_ALL) open(p); else if (a.option() == OP_CHECK) Native950CurrencyPouch.publish(p, false);
            return true;
        }
        if (a.interfaceId() != INTERFACE) return false;
        if (a.componentId() == CLOSE && a.option() == 1 && a.itemId() == -1) close(p);
        return true; // tabs and cells are client-side (script 3525); nothing else is armed
    }

    /** Walking away or another window replacing it drops the server's record. */
    static void tick(Player p) {
        if (OPEN.containsKey(p) && p.getInterfaceManager().getInterfaceParentId(INTERFACE) != ((ROOT << 16) | HOST)) OPEN.remove(p);
    }
}
