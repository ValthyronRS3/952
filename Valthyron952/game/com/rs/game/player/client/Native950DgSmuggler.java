package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The Smuggler's shop (RuneScape Wiki, <i>Shop (Smuggler)</i>): "selling resources used to create weapons, armour, tools, and
 * other finished items in exchange of rusty coins. The smuggler's shop is not available on low complexity ... Completing the
 * elite Daemonheim achievements will give a 10% discount from the Smuggler."
 *
 * <p>The retail screen is interface 956 in the central modal slot. The client builds the list itself (script 2260): the
 * "Resources:" enum 2987 then the "Tools:" enum 2988 (2995/2996 on free worlds), one child of 956:3 per item in that order,
 * with the ops Info, Buy 1, Buy 5, Buy 10, Buy 50, Buy 250 and Examine. It prints each price with script 2262:
 * {@code cost x param 1046 / 100}, less a tenth when varbit 20536 is set (the elite achievements). The server charges
 * exactly that, so every price matches the wiki's stock table (novite ore 525, promethium ore 102,000, sagewort seed 2,250
 * with no param 1046 = 100%; elite 473 for novite ore).</p>
 *
 * <p>Selling is not built: the 950 screen says "Right-click on an item in the shop or your inventory", but how the backpack
 * gets its sell options while 956 is open is not proven from this cache.</p>
 */
final class Native950DgSmuggler {
    private Native950DgSmuggler() { }
    static final int SHOP = 956, LIST = 3, CLOSE = 9, RESOURCES = 2987, TOOLS = 2988, PRICE_PARAM = 1046, ELITE_VARBIT = 20536;
    static final int RUSTY_COINS = Native950DgLoot.RUSTY_COINS;
    static final int[] AMOUNTS = {0, 0, 1, 5, 10, 50, 250};
    /** Ops 1-6 and 10 on every list child. */
    static final int LIST_EVENTS = 2 | 4 | 8 | 16 | 32 | 64 | 1024;

    private static List<Integer> stock;
    /** The client's list: resources then tools, in enum key order. */
    static synchronized List<Integer> stock() {
        if (stock != null) return stock;
        List<Integer> out = new ArrayList<Integer>();
        for (int id : new int[]{RESOURCES, TOOLS}) {
            RS3ClientScriptMap m = RS3ClientScriptMap.getMap(id);
            if (m == null) throw new IllegalStateException("Smuggler shop enum " + id + " is missing");
            for (Map.Entry<Long, Object> e : new TreeMap<Long, Object>(m.getValues()).entrySet()) out.add((Integer) e.getValue());
        }
        stock = Collections.unmodifiableList(out);
        return stock;
    }
    /** The Smuggler's stock is Daemonheim-only (purged on leaving); false when the cache enums are unavailable. */
    static boolean sells(int itemId) {
        try { return stock().contains(itemId); } catch (RuntimeException noCache) { return false; }
    }
    static int price(Player p, int itemId) {
        ItemDefinitions d = Native950CacheItems.definition(itemId);
        if (d == null) return -1;
        Object param = d.clientScriptData == null ? null : d.clientScriptData.get(PRICE_PARAM);
        int percent = param instanceof Integer ? (Integer) param : 100;
        int price = (int) ((long) d.getValue() * percent / 100);
        if (Native950DgTasks.eliteComplete(p)) price -= price / 10;
        return Math.max(1, price);
    }

    /** The Smuggler's Trade option. */
    static void open(Player p) {
        Native950DgFloor f = Native950DgFloor.of(p);
        if (f == null || !f.contains(p)) return;
        if (!f.high) { p.sendMessage("Smuggler: Sorry, but I don't have anything to sell."); return; }
        stock();
        Native950DgPartyUi.openCentral(p, SHOP);
        int elite = Native950DgTasks.eliteComplete(p) ? 1 : 0;
        try { p.getVarsManager().setVarBit(ELITE_VARBIT, elite); } catch (RuntimeException unknown) { }
        if (p.getRealChannel() != null) {
            p.getRealChannel().write(Native950Packets.varbitSmall(ELITE_VARBIT, elite));
            p.getRealChannel().write(Native950Packets.interfaceEvents(SHOP, LIST, 0, stock.size() - 1, LIST_EVENTS));
            p.getRealChannel().write(Native950Packets.interfaceEvents(SHOP, CLOSE, -1, -1, 2));
        }
    }
    static boolean handle(Player p, Native950Actions.InterfaceAction a) {
        if (a.interfaceId() != SHOP) return false;
        Native950DgPartyUi.View v = Native950DgPartyUi.existing(p);
        if (v == null || v.modal != SHOP) return true;
        if (a.componentId() == CLOSE) { Native950DgPartyUi.closeCentral(p); return true; }
        if (a.componentId() != LIST) return true;
        int slot = a.slot();
        if (slot < 0 || slot >= stock().size()) return true;
        int item = stock.get(slot);
        ItemDefinitions d = Native950CacheItems.definition(item);
        String name = d == null ? "That item" : d.name;
        int option = a.option();
        if (option == 1) { p.sendMessage(name + ": currently costs " + price(p, item) + " rusty coins."); return true; }
        if (option == 10) { String ex = Native950ItemExamines.byId(item); p.sendMessage(ex == null ? name + "." : ex); return true; }
        if (option >= 2 && option <= 6) p.sendMessage(buy(p, item, AMOUNTS[option]));
        return true;
    }
    /** Buys up to {@code wanted}: as many as the rusty coins and (for an item that does not stack) the free slots allow. */
    static String buy(Player p, int item, int wanted) {
        Native950DgFloor f = Native950DgFloor.of(p);
        if (f == null || !f.high) return "The Smuggler has nothing to sell.";
        ItemDefinitions d = Native950CacheItems.definition(item);
        int price = price(p, item);
        if (d == null || price <= 0) return "The Smuggler does not sell that.";
        int coins = p.getInventory().getNumberOf(RUSTY_COINS);
        int amount = (int) Math.min(wanted, coins / price);
        if (amount <= 0) return "You don't have enough rusty coins to buy that!";
        boolean stacks = d.isStackable();
        int free = p.getInventory().getFreeSlots();
        if (!stacks) amount = Math.min(amount, free);
        else if (!p.getInventory().containsItem(item, 1) && free == 0 && p.getInventory().getNumberOf(RUSTY_COINS) > (long) amount * price) amount = 0;
        if (amount <= 0) return "You don't have enough space in your backpack.";
        p.getInventory().deleteItem(RUSTY_COINS, amount * price);
        if (!p.getInventory().addItem(item, amount)) { p.getInventory().addItem(RUSTY_COINS, amount * price); return "You don't have enough space in your backpack."; }
        return amount < wanted ? "You don't have enough rusty coins to buy that many; you buy " + amount + "." : "You buy " + (amount == 1 ? "a " + d.name.toLowerCase() : amount + " x " + d.name) + ".";
    }
}
