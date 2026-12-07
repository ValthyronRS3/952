package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * The port's traders and services (RS3 wiki "The Trader", "The Black Marketeer", "The Barmaid", "Player-owned port"
 * sections Rerolls and reset / A Barmaid's Tip, fetched 27 Sep 2026).
 *
 * <ul>
 *   <li>The Trader: one offer a day - a trade good for a port resource (he may ask for resources the player cannot
 *       reach yet); stock and unit prices are the wiki table (15 bones/spices, 10 plate/lacquer/chi, 5 pearls/koi).</li>
 *   <li>The Black Marketeer: port resources for coins at the wiki prices (chimes 200 ... azure 1,800 each), one
 *       resource at a time from the unlocked regions, seven offers a week (weekly reset, Wednesday 00:00 UTC);
 *       instant dry dock repairs at 20,000 coins per hour of repairs left.</li>
 *   <li>The Barmaid's gossip: on Thursdays, a Barmaid's Tip voyage of the focused region into the third standard slot.</li>
 *   <li>Adventurer rerolls (random-event reward): new visiting adventurers; those at sea keep their voyages.</li>
 * </ul>
 * APPROXIMATION: the Black Marketeer's offer size is not published - 1,000 chimes or 500 of a resource per offer.
 */
public final class Native950PortTraders {
    private Native950PortTraders() { }

    static final int[] TRADER_STOCK = {0, 15, 10, 15, 10, 10, 5, 5};
    /** Resource units per trade good, by good 1..7 and resource 2..9 (wiki table). */
    static final int[][] TRADER_PRICE = {
        {}, {0, 0, 4583, 3437, 2750, 2291, 1718, 1375, 1100, 859}, {0, 0, 3333, 2500, 2000, 1666, 1250, 1000, 800, 625},
        {0, 0, 6250, 4687, 3750, 3125, 2343, 1875, 1500, 1171}, {0, 0, 6250, 4687, 3750, 3125, 2343, 1875, 1500, 1171},
        {0, 0, 6250, 4687, 3750, 3125, 2343, 1875, 1500, 1171}, {0, 0, 10000, 7500, 6000, 5000, 3750, 3000, 2400, 1875},
        {0, 0, 10000, 7500, 6000, 5000, 3750, 3000, 2400, 1875}};
    static final int[] BLACK_PRICE = {0, 200, 300, 400, 500, 600, 800, 1000, 1400, 1800};
    static final int COINS = 995, REPAIR_PER_HOUR = 20_000, BLACK_OFFERS_A_WEEK = 7;

    /** Daily offers (called from the reset through {@link #daily}). */
    static void daily(Native950PortState s) {
        s.traderGood = 1 + Native950Port.random.nextInt(7);
        s.traderResource = 2 + Native950Port.random.nextInt(8);
        s.traderStock = TRADER_STOCK[s.traderGood];
        long week = Math.floorDiv(Native950Port.day(Native950Port.now()) - 6, 7);
        if (s.blackWeek != week) { s.blackWeek = week; s.blackOffers = 0; s.blackStock = 0; }
        if (s.blackStock <= 0) nextBlackOffer(s);
    }
    static void nextBlackOffer(Native950PortState s) {
        if (s.blackOffers >= BLACK_OFFERS_A_WEEK) { s.blackResource = 0; s.blackStock = 0; return; }
        s.blackOffers++;
        s.blackResource = 1 + Native950Port.random.nextInt(1 + Native950Port.unlockedRegion(s));
        s.blackStock = s.blackResource == 1 ? 1000 : 500;
    }

    public static String traderOffer(Player p) {
        Native950PortState s = Native950Port.port(p);
        if (s.traderGood < 1 || s.traderStock <= 0) return "The Trader has nothing left to trade today.";
        return "The Trader offers " + Native950PortData.GOODS_NAMES[s.traderGood].toLowerCase() + " for "
                + String.format("%,d", TRADER_PRICE[s.traderGood][s.traderResource]) + " " + Native950PortData.RESOURCE_NAMES[s.traderResource].toLowerCase()
                + " each (" + s.traderStock + " left).";
    }
    public static String traderBuy(Player p, int wanted) {
        Native950PortState s = Native950Port.port(p);
        if (s.traderGood < 1 || s.traderStock <= 0) return "The Trader has nothing left to trade today.";
        int price = TRADER_PRICE[s.traderGood][s.traderResource];
        int room = Native950Port.GOODS_CAP - s.goods[s.traderGood];
        int n = (int) Math.min(Math.min(wanted, s.traderStock), Math.min(room, s.resources[s.traderResource] / price));
        if (room <= 0) return "You cannot store any more " + Native950PortData.GOODS_NAMES[s.traderGood].toLowerCase() + ".";
        if (n <= 0) return "You need " + String.format("%,d", price) + " " + Native950PortData.RESOURCE_NAMES[s.traderResource].toLowerCase() + " for each.";
        s.resources[s.traderResource] -= (long) n * price; s.goods[s.traderGood] += n; s.traderStock -= n;
        Native950Port.save(p);
        return "You trade " + String.format("%,d", (long) n * price) + " " + Native950PortData.RESOURCE_NAMES[s.traderResource].toLowerCase() + " for " + n + " " + Native950PortData.GOODS_NAMES[s.traderGood].toLowerCase() + ".";
    }

    public static String blackOffer(Player p) {
        Native950PortState s = Native950Port.port(p);
        if (s.blackResource < 1 || s.blackStock <= 0) return "Felix has nothing for sale right now; come back after the weekly reset.";
        return "Felix offers " + String.format("%,d", s.blackStock) + " " + Native950PortData.RESOURCE_NAMES[s.blackResource].toLowerCase() + " at "
                + BLACK_PRICE[s.blackResource] + " coins each.";
    }
    public static String blackBuy(Player p, int wanted) {
        Native950PortState s = Native950Port.port(p);
        if (s.blackResource < 1 || s.blackStock <= 0) return "Felix has nothing for sale right now.";
        int price = BLACK_PRICE[s.blackResource];
        long coins = p.getInventory().getAmountOf(COINS);
        int n = (int) Math.min(Math.min(wanted, s.blackStock), coins / price);
        if (n <= 0) return "You need " + price + " coins for each.";
        p.getInventory().deleteItem(COINS, n * price);
        // Buying from the black marketeer bypasses the resource cap (wiki "Player-owned port/Interfaces").
        s.resources[s.blackResource] += n; s.blackStock -= n;
        if (s.blackStock <= 0) nextBlackOffer(s);
        Native950Port.save(p);
        return "You buy " + n + " " + Native950PortData.RESOURCE_NAMES[s.blackResource == 0 ? 1 : s.blackResource].toLowerCase() + " for " + String.format("%,d", (long) n * price) + " coins.";
    }

    /** Felix's instant repairs: 20,000 coins per hour of dry dock left. */
    public static String finishRepairs(Player p, int ship) {
        Native950PortState s = Native950Port.port(p);
        if (ship < 0 || ship >= Native950PortState.SHIPS || s.ships[ship].drydock == 0) return "That ship is not in dry dock.";
        long left = s.ships[ship].drydockUntil - Native950Port.now();
        int hours = (int) Math.max(1, (left + Native950Port.HOUR - 1) / Native950Port.HOUR);
        int cost = hours * REPAIR_PER_HOUR;
        if (p.getInventory().getAmountOf(COINS) < cost) return "Felix wants " + String.format("%,d", cost) + " coins to finish the repairs.";
        p.getInventory().deleteItem(COINS, cost);
        s.ships[ship].drydock = 0; s.ships[ship].drydockUntil = 0;
        Native950Port.save(p);
        return "Felix's men finish the repairs.";
    }

    public static String rerollAdventurers(Player p) {
        Native950PortState s = Native950Port.port(p);
        if (s.adventurerRerollItems <= 0) return "You have no adventurer rerolls. They are earned from random events in your port.";
        s.adventurerRerollItems--; Native950Port.rollVisitors(p, s); Native950Port.save(p);
        return "A new set of adventurers arrives at the bar.";
    }

    /** Thursday gossip: a Barmaid's Tip voyage (type 9) of the focused region replaces the third standard voyage. */
    public static String gossip(Player p) {
        Native950PortState s = Native950Port.port(p);
        long day = Native950Port.day(Native950Port.now());
        if (Math.floorMod(day, 7) != 0) return "Surula has no gossip today. Come back on Thursday.";
        if (s.barmaidTipTaken) return "Surula has already told you today's gossip.";
        int region = Native950Port.focusRegion(s);
        Native950PortData.Voyage tip = null;
        for (Native950PortData.Voyage v : Native950PortData.voyages().values()) if (v.type == Native950PortData.T_BARMAID && v.region() == region) tip = v;
        if (tip == null) return "Surula has no gossip about that region.";
        if (s.standard[2] == 0 && s.voyageRerolls > 0) { /* wiki: an empty slot also keeps its reroll */ }
        s.standard[2] = tip.id; s.barmaidTipTaken = true;
        Native950Port.save(p);
        return "Surula leans in: \"" + tip.description + "\"";
    }

    /** HUD visitors panel (7333): the trader variables travel with the port varps ({@link Native950PortVars}). */
    static void hudVars(Player p, Native950PortState s) { }
}
