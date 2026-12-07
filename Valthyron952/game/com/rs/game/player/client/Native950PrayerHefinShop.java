package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongSupplier;

/**
 * SKILLS11P2 prayer: the Hefin monks' cleansing crystals (RS3 wiki "Cleansing crystal", fetched 29 Sep 2026): "It can be
 * purchased from Hefin monks for 110,000 each ... The store refill rate for cleansing crystals is approximately 1 every 10
 * seconds with a maximum store quantity of 30." Hefin monk 20270/20271 (dumps/npcs.txt 2721) carry the cache option
 * "Trade with"; the two other Hefin monk definitions (21545/21546) have no options.
 *
 * <p>Not bound to the retail shop interface: the native store roster ({@code shops-950.json} + its pin rounds) is a
 * shared system this pass does not extend, so the "Trade with" option opens a chat menu with the wiki price and the wiki
 * stock (30, +1 every 10 seconds, world-shared). APPROX: the menu wording; the stock timer is in memory.
 */
public final class Native950PrayerHefinShop {
    private Native950PrayerHefinShop() { }

    public static final int[] MONKS = { 20270, 20271 };
    public static final int CRYSTAL = Native950PrayerCleansing.CRYSTAL, COINS = 995, PRICE = 110000, MAX_STOCK = 30;
    public static final long RESTOCK_MILLIS = 10000L;

    static LongSupplier clock = System::currentTimeMillis;
    private static int stock = MAX_STOCK;
    private static long restockFrom = -1;

    public static boolean handles(NPC npc, int option) {
        if (npc == null || option < 1 || option > 5) return false;
        boolean monk = false;
        for (int id : MONKS) if (npc.getId() == id) monk = true;
        return monk && "Trade with".equals(npc.getNative950MenuOption(option));
    }

    /** Current world stock after the lazy 10-second refill. */
    public static synchronized int stock() {
        long now = clock.getAsLong();
        if (restockFrom < 0 || stock >= MAX_STOCK) { restockFrom = now; return stock; }
        long gained = (now - restockFrom) / RESTOCK_MILLIS;
        if (gained > 0) { stock = (int) Math.min(MAX_STOCK, stock + gained); restockFrom += gained * RESTOCK_MILLIS; }
        return stock;
    }

    static synchronized void reset() { stock = MAX_STOCK; restockFrom = -1; }

    public static void interact(Player p, NPC npc, int option) {
        if (!handles(npc, option) || p == null) return;
        List<Native950ProductionMenu.Choice> choices = new ArrayList<>();
        for (int n : new int[] { 1, 5, 10 })
            choices.add(new Native950ProductionMenu.Choice("Buy " + n + " cleansing crystal" + (n == 1 ? "" : "s") + " ("
                    + String.format("%,d", (long) n * PRICE) + " coins)", () -> buy(p, n)));
        Native950ProductionMenu menu = p.getInterfaceManager().getNative950ProductionMenu();
        if (menu != null) menu.openChoices("Cleansing crystals: " + stock() + " in stock", choices);
    }

    /** Buys up to {@code amount} crystals at 110,000 each; returns how many were bought. */
    public static synchronized int buy(Player p, int amount) {
        int n = Math.min(amount, stock());
        if (n <= 0) { p.sendMessage("The monks have no cleansing crystals left. Come back later."); return 0; } // APPROX text
        long coins = p.getInventory().items.getNumberOf(COINS);
        n = (int) Math.min(n, coins / PRICE);
        if (n <= 0) { p.sendMessage("You need 110,000 coins for a cleansing crystal."); return 0; } // APPROX text
        if (!Native950Skilling.exchange(p, new Item[] { new Item(COINS, n * PRICE) }, new Item[] { new Item(CRYSTAL, n) })) {
            p.sendMessage("You do not have enough backpack space."); return 0; // APPROX text
        }
        stock -= n;
        if (stock < MAX_STOCK && restockFrom < 0) restockFrom = clock.getAsLong();
        return n;
    }
}
