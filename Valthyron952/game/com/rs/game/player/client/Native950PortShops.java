package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;

/**
 * The port traders' retail screens (BIG8 pass 2, replacing pass 1's chatbox menus; RS3 wiki "The Black Marketeer" (the
 * "Black Market interface"), "The Trader" (shop "Trade goods"), fetched 28 Sep 2026). Both are drawn by the client
 * from the port variables; the server only answers the buttons:
 *
 * <ul>
 *   <li>Black Market (interface 941, script 7344): the offer is varbits 17462 (resource) / 17463 (units), the prices
 *       enum 7162 (chimes 200 .. azure 1,800 coins - the wiki's), buttons 6/7/8/9/10 = Buy 1/5/10/50/all, 21 = Finish
 *       repairs ("Finish repairs for [varp 3417 x 20]k": the dry dock hours of every ship being repaired), 27 Close.</li>
 *   <li>The Trader (interface 1028, script 9574): varbits 21322 (good, 11..17), 21323 (units), 21324 (resource wanted);
 *       the client computes the unit price (script 9575: 550,000 / 400,000 / 750,000 / 1,200,000 by good over
 *       120..640 by resource - pass 1's wiki table exactly); buttons 6/7/8/9 = Buy 1/5/10/all, 21 Close.</li>
 * </ul>
 */
public final class Native950PortShops {
    private Native950PortShops() { }

    public static final int BLACK_MARKET = 941, TRADER = 1028;
    static final int[] MARKET_BUY = {6, 7, 8, 9, 10}, MARKET_AMOUNTS = {1, 5, 10, 50, Integer.MAX_VALUE};
    static final int[] TRADER_BUY = {6, 7, 8, 9}, TRADER_AMOUNTS = {1, 5, 10, Integer.MAX_VALUE};

    static void bindEvents(Player p, int iface) {
        if (iface == BLACK_MARKET) { for (int c : MARKET_BUY) Native950PortUi.events(p, BLACK_MARKET, c, -1, -1, 2); Native950PortUi.events(p, BLACK_MARKET, 21, -1, -1, 2); Native950PortUi.events(p, BLACK_MARKET, 27, -1, -1, 2); }
        if (iface == TRADER) { for (int c : TRADER_BUY) Native950PortUi.events(p, TRADER, c, -1, -1, 2); Native950PortUi.events(p, TRADER, 21, -1, -1, 2); }
    }
    /** Dry dock hours left over every ship in repair (varp 3417 while the Black Market is open). */
    static int repairHours(Native950PortState s) {
        int hours = 0;
        for (Native950PortState.Ship sh : s.ships) if (sh.drydock != 0) hours += (int) Math.max(1, (sh.drydockUntil - Native950Port.now() + Native950Port.HOUR - 1) / Native950Port.HOUR);
        return hours;
    }
    static void refresh(Player p, Native950PortState s, int iface) {
        if (iface != BLACK_MARKET) return;
        int hours = repairHours(s);
        Native950PortVars.send(p, 3417, hours);
        Native950PortUi.hide(p, BLACK_MARKET, 26, hours == 0);
    }

    /** A button of the open Black Market / Trader; returns the chat message or null. */
    static String button(Player p, int iface, Native950Actions.InterfaceAction a) {
        int c = a.componentId();
        if (iface == BLACK_MARKET) {
            for (int i = 0; i < MARKET_BUY.length; i++) if (c == MARKET_BUY[i]) return Native950PortTraders.blackBuy(p, MARKET_AMOUNTS[i]);
            if (c == 21) {
                Native950PortState s = Native950Port.port(p);
                StringBuilder out = new StringBuilder(); boolean any = false;
                for (int i = 0; i < Native950PortState.SHIPS; i++) if (s.ships[i].drydock != 0) { any = true; out.append(Native950PortTraders.finishRepairs(p, i)).append(' '); }
                return any ? out.toString().trim() : "None of your ships are in dry dock.";
            }
            if (c == 27) { Native950PortUi.close(p); return null; }
        }
        if (iface == TRADER) {
            for (int i = 0; i < TRADER_BUY.length; i++) if (c == TRADER_BUY[i]) return Native950PortTraders.traderBuy(p, TRADER_AMOUNTS[i]);
            if (c == 21) { Native950PortUi.close(p); return null; }
        }
        return null;
    }
}
